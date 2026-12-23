package com.example.data

import com.example.model.AiChatMessage
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

internal object AiProviderProtocols {

  private const val ANTHROPIC_VERSION = "2023-06-01"
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  data class ProtocolReply(
    val text: String,
    val routedModel: String? = null,
    val hitTokenLimit: Boolean = false,
  )

  class TokenLimitRetryException(message: String) : IllegalStateException(message)

  data class HistoryTurn(val isUser: Boolean, val text: String)

  fun buildCompactHistory(
    history: List<AiChatMessage>,
    currentUserPrompt: String,
    maxTurns: Int = 6,
    maxCharsPerTurn: Int = 320,
  ): List<HistoryTurn> {
    val cleanCurrent = currentUserPrompt.trim()
    val filtered =
      history
        .filter { !it.isError && it.text.isNotBlank() }
        .let { list ->
          if (list.isNotEmpty() && list.last().isUser && list.last().text.trim() == cleanCurrent) {
            list.dropLast(1)
          } else {
            list
          }
        }
        .takeLast(maxTurns)

    return filtered.map { msg ->
      val summary =
        if (!msg.isUser && !msg.suggestedObjects.isNullOrEmpty()) {
          val names = msg.suggestedObjects.take(6).joinToString(", ") { it.name }
          "${msg.text.trim()} [Plan: ${msg.suggestedObjects.size} items: $names]"
        } else {
          msg.text.trim()
        }
      HistoryTurn(isUser = msg.isUser, text = summary.take(maxCharsPerTurn))
    }
  }

  // --- Google Gemini Native REST API ---

  fun buildGeminiUrl(baseUrl: String, modelId: String): String {
    val withoutQuery = baseUrl.substringBefore('?').trim().trimEnd('/')
    val cleanModel = modelId.trim().removePrefix("models/")
    return when {
      withoutQuery.endsWith(":generateContent", ignoreCase = true) -> withoutQuery
      withoutQuery.contains("/models/", ignoreCase = true) -> "$withoutQuery:generateContent"
      withoutQuery.endsWith("/v1beta", ignoreCase = true) ||
        withoutQuery.endsWith("/v1", ignoreCase = true) ->
        "$withoutQuery/models/$cleanModel:generateContent"
      else -> "$withoutQuery/v1beta/models/$cleanModel:generateContent"
    }
  }

  fun buildGeminiRequest(
    baseUrl: String,
    modelId: String,
    apiKey: String,
    systemPrompt: String?,
    history: List<HistoryTurn>,
    userPrompt: String,
    maxOutputTokens: Int,
    temperature: Double,
  ): Request {
    val contents = JSONArray()
    history.forEach { turn ->
      contents.put(
        JSONObject().apply {
          put("role", if (turn.isUser) "user" else "model")
          put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
        }
      )
    }
    contents.put(
      JSONObject().apply {
        put("role", "user")
        put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
      }
    )

    val payload =
      JSONObject().apply {
        if (!systemPrompt.isNullOrBlank()) {
          put(
            "system_instruction",
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
          )
        }
        put("contents", contents)
        put(
          "generationConfig",
          JSONObject().apply {
            put("temperature", temperature)
            put("maxOutputTokens", maxOutputTokens)
          },
        )
      }

    val url = buildGeminiUrl(baseUrl, modelId)
    val builder =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Content-Type", "application/json")
    if (apiKey.isNotEmpty()) {
      builder.header("x-goog-api-key", apiKey)
    }
    return builder.build()
  }

  fun executeGemini(
    baseUrl: String,
    modelId: String,
    apiKey: String,
    systemPrompt: String?,
    history: List<HistoryTurn>,
    userPrompt: String,
    maxOutputTokens: Int,
    temperature: Double,
    httpClient: OkHttpClient,
    allowThoughtAsReply: Boolean,
    onProgress: ((String) -> Unit)? = null,
  ): Result<ProtocolReply> {
    return try {
      val req =
        buildGeminiRequest(
          baseUrl = baseUrl,
          modelId = modelId,
          apiKey = apiKey,
          systemPrompt = systemPrompt,
          history = history,
          userPrompt = userPrompt,
          maxOutputTokens = maxOutputTokens,
          temperature = temperature,
        )
      onProgress?.invoke("Waiting for Gemini...")
      httpClient.newCall(req).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val apiMsg = extractGenericError(bodyStr)
          val hint =
            when (resp.code) {
              400 -> "Gemini rejected the request (400). Check Model ID (e.g. gemini-2.5-flash)."
              401, 403 -> "Invalid or restricted Gemini API key (${resp.code}). Verify at aistudio.google.com/apikey."
              404 -> "Gemini model not found (404). Try gemini-2.5-flash or gemini-2.0-flash."
              429 -> "Gemini rate limit reached (429). Wait a moment or retry."
              500, 503, 504 -> "Gemini temporarily unavailable (${resp.code}). Please retry."
              else -> "Gemini HTTP ${resp.code}"
            }
          return@use Result.failure(IllegalStateException(apiMsg?.let { "$hint ($it)" } ?: hint))
        }
        parseGeminiResponse(bodyStr, modelId, allowThoughtAsReply)
      }
    } catch (e: Exception) {
      Result.failure(IllegalStateException(e.message ?: "Gemini network request failed"))
    }
  }

  fun parseGeminiResponse(
    bodyStr: String,
    fallbackModel: String,
    allowThoughtAsReply: Boolean = false,
  ): Result<ProtocolReply> {
    return runCatching {
      val json = JSONObject(bodyStr)
      val modelVersion = json.optString("modelVersion").ifBlank { fallbackModel }
      val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
      if (candidate == null) {
        val blockReason = json.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
        val msg =
          if (blockReason.isNotBlank()) "Gemini blocked the request ($blockReason)."
          else "Gemini returned no candidates."
        return Result.failure(IllegalStateException(msg))
      }
      val finishReason = candidate.optString("finishReason").orEmpty()
      val parts = candidate.optJSONObject("content")?.optJSONArray("parts")
      val mainText = StringBuilder()
      val thoughtText = StringBuilder()
      if (parts != null) {
        for (i in 0 until parts.length()) {
          val part = parts.optJSONObject(i) ?: continue
          val text = part.optString("text").orEmpty()
          if (text.isEmpty() || text == "null") continue
          if (part.optBoolean("thought", false)) {
            if (thoughtText.isNotEmpty()) thoughtText.append('\n')
            thoughtText.append(text)
          } else {
            mainText.append(text)
          }
        }
      }
      val cleanMain = AiClient.stripThinkBlocks(mainText.toString())
      val truncatedJson =
        finishReason.equals("MAX_TOKENS", ignoreCase = true) &&
          (cleanMain.contains("\"objects\"") || cleanMain.contains("```json", ignoreCase = true)) &&
          AiClient.extractJsonObjectWithObjects(cleanMain) == null

      when {
        truncatedJson ->
          Result.failure(TokenLimitRetryException("Gemini hit output token limit before finishing JSON."))
        cleanMain.isNotEmpty() ->
          Result.success(ProtocolReply(cleanMain, modelVersion, finishReason.equals("MAX_TOKENS", ignoreCase = true)))
        allowThoughtAsReply && thoughtText.isNotEmpty() ->
          Result.success(ProtocolReply("OK (Gemini responded)", modelVersion))
        thoughtText.isNotEmpty() ->
          Result.failure(TokenLimitRetryException("Gemini used its token budget on thinking before replying."))
        else -> Result.failure(IllegalStateException("Gemini returned an empty response."))
      }
    }.getOrElse { err ->
      Result.failure(IllegalStateException(err.message ?: "Invalid Gemini response"))
    }
  }

  // --- Anthropic Claude Native Messages API ---

  fun buildClaudeUrl(baseUrl: String): String {
    val clean = baseUrl.substringBefore('?').trim().trimEnd('/')
    return when {
      clean.endsWith("/v1/messages", ignoreCase = true) ||
        clean.endsWith("/messages", ignoreCase = true) -> clean
      clean.endsWith("/v1", ignoreCase = true) -> "$clean/messages"
      else -> "$clean/v1/messages"
    }
  }

  fun buildClaudeRequest(
    baseUrl: String,
    modelId: String,
    apiKey: String,
    systemPrompt: String?,
    history: List<HistoryTurn>,
    userPrompt: String,
    maxTokens: Int,
    temperature: Double,
  ): Request {
    // Claude Messages API expects alternating user/assistant turns starting with user
    val normalizedTurns = mutableListOf<HistoryTurn>()
    for (turn in history) {
      if (normalizedTurns.isEmpty() && !turn.isUser) continue
      if (normalizedTurns.isNotEmpty() && normalizedTurns.last().isUser == turn.isUser) {
        val prev = normalizedTurns.removeAt(normalizedTurns.lastIndex)
        normalizedTurns.add(prev.copy(text = "${prev.text}\n${turn.text}"))
      } else {
        normalizedTurns.add(turn)
      }
    }
    if (normalizedTurns.isNotEmpty() && normalizedTurns.last().isUser) {
      val prev = normalizedTurns.removeAt(normalizedTurns.lastIndex)
      normalizedTurns.add(prev.copy(text = "${prev.text}\n\n$userPrompt"))
    } else {
      normalizedTurns.add(HistoryTurn(isUser = true, text = userPrompt))
    }

    val messages = JSONArray()
    normalizedTurns.forEach { turn ->
      messages.put(
        JSONObject().apply {
          put("role", if (turn.isUser) "user" else "assistant")
          put("content", turn.text)
        }
      )
    }

    val payload =
      JSONObject().apply {
        put("model", modelId)
        put("max_tokens", maxTokens)
        put("temperature", temperature)
        if (!systemPrompt.isNullOrBlank()) {
          put("system", systemPrompt)
        }
        put("messages", messages)
      }

    val url = buildClaudeUrl(baseUrl)
    val builder =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Content-Type", "application/json")
        .header("anthropic-version", ANTHROPIC_VERSION)
    if (apiKey.isNotEmpty()) {
      builder.header("x-api-key", apiKey)
    }
    return builder.build()
  }

  fun executeClaude(
    baseUrl: String,
    modelId: String,
    apiKey: String,
    systemPrompt: String?,
    history: List<HistoryTurn>,
    userPrompt: String,
    maxTokens: Int,
    temperature: Double,
    httpClient: OkHttpClient,
    allowThinkingAsReply: Boolean,
    onProgress: ((String) -> Unit)? = null,
  ): Result<ProtocolReply> {
    return try {
      val req =
        buildClaudeRequest(
          baseUrl = baseUrl,
          modelId = modelId,
          apiKey = apiKey,
          systemPrompt = systemPrompt,
          history = history,
          userPrompt = userPrompt,
          maxTokens = maxTokens,
          temperature = temperature,
        )
      onProgress?.invoke("Waiting for Claude...")
      httpClient.newCall(req).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val apiMsg = extractGenericError(bodyStr)
          val hint =
            when (resp.code) {
              400 -> "Claude rejected the request (400). Check Model ID and parameters."
              401, 403 -> "Invalid Anthropic API key (${resp.code}). Verify at console.anthropic.com/settings/keys."
              404 -> "Claude model not found (404). Try claude-sonnet-4-20250514 or claude-3-5-haiku-20241022."
              429 -> "Claude rate limit reached (429). Wait a moment and retry."
              529 -> "Claude API overloaded (529). Please retry in a few seconds."
              else -> "Claude HTTP ${resp.code}"
            }
          return@use Result.failure(IllegalStateException(apiMsg?.let { "$hint ($it)" } ?: hint))
        }
        parseClaudeResponse(bodyStr, modelId, allowThinkingAsReply)
      }
    } catch (e: Exception) {
      Result.failure(IllegalStateException(e.message ?: "Claude network request failed"))
    }
  }

  fun parseClaudeResponse(
    bodyStr: String,
    fallbackModel: String,
    allowThinkingAsReply: Boolean = false,
  ): Result<ProtocolReply> {
    return runCatching {
      val json = JSONObject(bodyStr)
      val errObj = json.optJSONObject("error")
      if (errObj != null) {
        val msg = errObj.optString("message").ifBlank { "Claude returned an error" }
        return Result.failure(IllegalStateException(msg))
      }
      val routedModel = json.optString("model").ifBlank { fallbackModel }
      val stopReason = json.optString("stop_reason").orEmpty()
      val contentArr = json.optJSONArray("content")
      val mainText = StringBuilder()
      var sawThinking = false
      if (contentArr != null) {
        for (i in 0 until contentArr.length()) {
          val block = contentArr.optJSONObject(i) ?: continue
          when (block.optString("type")) {
            "text" -> {
              val t = block.optString("text").orEmpty()
              if (t.isNotEmpty() && t != "null") mainText.append(t)
            }
            "thinking" -> sawThinking = true
          }
        }
      }
      val cleanMain = AiClient.stripThinkBlocks(mainText.toString())
      val truncatedJson =
        stopReason.equals("max_tokens", ignoreCase = true) &&
          (cleanMain.contains("\"objects\"") || cleanMain.contains("```json", ignoreCase = true)) &&
          AiClient.extractJsonObjectWithObjects(cleanMain) == null

      when {
        truncatedJson ->
          Result.failure(TokenLimitRetryException("Claude hit max_tokens before finishing JSON."))
        cleanMain.isNotEmpty() ->
          Result.success(ProtocolReply(cleanMain, routedModel, stopReason.equals("max_tokens", ignoreCase = true)))
        allowThinkingAsReply && sawThinking ->
          Result.success(ProtocolReply("OK (Claude responded)", routedModel))
        else -> Result.failure(IllegalStateException("Claude returned an empty response."))
      }
    }.getOrElse { err ->
      Result.failure(IllegalStateException(err.message ?: "Invalid Claude response"))
    }
  }

  private fun extractGenericError(bodyStr: String): String? =
    runCatching {
      val errObj = JSONObject(bodyStr).optJSONObject("error") ?: return@runCatching null
      val msg = errObj.optString("message").takeIf { it.isNotBlank() && it != "null" }
      val status = errObj.optString("status").takeIf { it.isNotBlank() && it != "null" }
      listOfNotNull(msg, status).distinct().joinToString(" · ").ifBlank { null }
    }.getOrNull()
}
