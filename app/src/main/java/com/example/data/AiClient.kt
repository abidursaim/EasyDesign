package com.example.data

import com.example.domain.GeometryEngine
import com.example.model.AiApplyMode
import com.example.model.AiChatMessage
import com.example.model.AiConfig
import com.example.model.AiLayoutResponse
import com.example.model.AiProviderType
import com.example.model.DefaultData
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object AiClient {

  private const val OPENROUTER_MODELS_URL = "https://openrouter.ai/api/v1/models"
  private const val OPENROUTER_REFERER = "https://easydesign.app"
  private const val OPENROUTER_TITLE = "EasyDesign Studio"

  private const val PING_MAX_TOKENS = 1024
  private const val PING_RETRY_MAX_TOKENS = 2048
  private const val LAYOUT_OPENROUTER_MAX_TOKENS = 4096
  private const val LAYOUT_STANDARD_MAX_TOKENS = 2400
  private const val LAYOUT_RETRY_MAX_TOKENS = 6144

  private class ReasoningBudgetExhaustedException(message: String) : IllegalStateException(message)

  private class TransientProviderException(message: String, val httpCode: Int = 503) :
    IllegalStateException(message)

  private class UnsupportedParamException(message: String) : IllegalStateException(message)

  private val defaultClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(75, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  internal fun isOpenRouterEndpoint(url: String): Boolean =
    url.contains("openrouter.ai", ignoreCase = true)

  internal fun isOpenRouterAutoModel(modelId: String): Boolean {
    val clean = modelId.trim().lowercase()
    return clean == "openrouter/free" || clean == "openrouter/auto" || clean.endsWith("/auto")
  }

  suspend fun fetchOpenRouterFreeModels(
    modelsUrl: String = OPENROUTER_MODELS_URL,
    httpClient: OkHttpClient = defaultClient,
  ): Result<List<Pair<String, String>>> =
    withContext(Dispatchers.IO) {
      return@withContext try {
        val req =
          Request.Builder()
            .url(modelsUrl)
            .get()
            .header("HTTP-Referer", OPENROUTER_REFERER)
            .header("X-Title", OPENROUTER_TITLE)
            .build()
        httpClient.newCall(req).execute().use { resp ->
          val bodyStr = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            return@use Result.failure(IllegalStateException("OpenRouter models HTTP ${resp.code}"))
          }
          parseOpenRouterModelsJson(bodyStr)
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Could not fetch OpenRouter models"))
      }
    }

  internal fun parseOpenRouterModelsJson(bodyStr: String): Result<List<Pair<String, String>>> {
    return runCatching {
      val data = JSONObject(bodyStr).optJSONArray("data") ?: JSONArray()
      val list = mutableListOf<Pair<String, String>>()
      for (i in 0 until data.length()) {
        val item = data.optJSONObject(i) ?: continue
        val id = item.optString("id").trim()
        if (id.isEmpty() || id.startsWith("~")) continue
        val lowerId = id.lowercase()
        if (lowerId.contains("guard") || lowerId.contains("embed") || lowerId.contains("moderation")) {
          continue
        }
        val outputModalities = item.optJSONObject("architecture")?.optJSONArray("output_modalities")
        if (outputModalities != null && outputModalities.length() > 0) {
          val hasText = (0 until outputModalities.length()).any { idx ->
            outputModalities.optString(idx).equals("text", ignoreCase = true)
          }
          if (!hasText) continue
        }
        if (id == "openrouter/free" || id.endsWith(":free")) {
          val rawName = item.optString("name", id).ifBlank { id }
          val label =
            if (id == "openrouter/free") "OpenRouter Free Auto-Router (Recommended)"
            else {
              rawName
                .removePrefix("Google: ")
                .removePrefix("NVIDIA: ")
                .removePrefix("Z.ai: ")
                .removePrefix("LiquidAI: ")
            }
          list.add(id to label)
        }
      }
      val sorted =
        list.sortedWith(
          compareByDescending<Pair<String, String>> { it.first == "openrouter/free" }.thenBy { it.second }
        )
      if (sorted.isEmpty()) {
        error("No :free models returned by OpenRouter")
      }
      sorted
    }.fold(
      onSuccess = { Result.success(it) },
      onFailure = { Result.failure(IllegalStateException(it.message ?: "Invalid OpenRouter model catalog")) },
    )
  }

  suspend fun testConnection(
    config: AiConfig,
    httpClient: OkHttpClient = defaultClient,
    retryDelayMs: Long = 800L,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      if (!config.isProviderSelected()) {
        return@withContext Result.failure(
          IllegalStateException("Offline Mode active. Add an AI provider (such as OpenRouter) first.")
        )
      }

      val url = config.baseUrl.trim()
      if (!url.startsWith("https://") && !url.startsWith("http://")) {
        return@withContext Result.failure(
          IllegalArgumentException("Endpoint URL must start with https:// or http://")
        )
      }
      val model = config.modelId.trim()
      if (model.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("Model ID cannot be empty"))
      }
      val apiKey = config.effectiveApiKey()
      if (apiKey.isEmpty() && !config.isLocalEndpoint()) {
        return@withContext Result.failure(
          IllegalArgumentException(
            if (config.providerType == AiProviderType.OPENROUTER_FREE) {
              "OpenRouter requires a free API key from openrouter.ai/keys. Paste it above and try again."
            } else {
              "API key is required for ${config.providerType.label}. See Setup Manual for details."
            }
          )
        )
      }

      val t0 = System.currentTimeMillis()
      val pingResult =
        when (config.providerType) {
          AiProviderType.GEMINI ->
            AiProviderProtocols.executeGemini(
              baseUrl = url,
              modelId = model,
              apiKey = apiKey,
              systemPrompt = null,
              history = emptyList(),
              userPrompt = "Reply with OK.",
              maxOutputTokens = 256,
              temperature = 0.0,
              httpClient = httpClient,
              allowThoughtAsReply = true,
            ).map { ParsedChatResult(it.text, it.routedModel) }
          AiProviderType.CLAUDE ->
            AiProviderProtocols.executeClaude(
              baseUrl = url,
              modelId = model,
              apiKey = apiKey,
              systemPrompt = null,
              history = emptyList(),
              userPrompt = "Reply with OK.",
              maxTokens = 256,
              temperature = 0.0,
              httpClient = httpClient,
              allowThinkingAsReply = true,
            ).map { ParsedChatResult(it.text, it.routedModel) }
          else -> {
            val isOpenRouter = isOpenRouterEndpoint(url)
            val payload =
              JSONObject().apply {
                put("model", model)
                put("max_tokens", PING_MAX_TOKENS)
                put("temperature", 0.0)
                if (isOpenRouter) {
                  put("reasoning", JSONObject().put("effort", "low"))
                }
                put(
                  "messages",
                  JSONArray().put(
                    JSONObject().apply {
                      put("role", "user")
                      put("content", "Reply with OK.")
                    }
                  ),
                )
              }
            executeChatRequestWithRetry(
              url = url,
              apiKey = apiKey,
              basePayload = payload,
              httpClient = httpClient,
              allowReasoningAsReply = true,
              retryMaxTokens = PING_RETRY_MAX_TOKENS,
              isAutoModel = isOpenRouter && isOpenRouterAutoModel(model),
              retryDelayMs = retryDelayMs,
            )
          }
        }

      val isOpenRouter = config.providerType != AiProviderType.GEMINI &&
        config.providerType != AiProviderType.CLAUDE &&
        isOpenRouterEndpoint(url)
      pingResult.map { parsed ->
        val dt = System.currentTimeMillis() - t0
        val routedNote =
          if ((isOpenRouter && isOpenRouterAutoModel(model) || config.providerType == AiProviderType.GEMINI || config.providerType == AiProviderType.CLAUDE) &&
            !parsed.routedModel.isNullOrBlank()
          ) {
            " via ${parsed.routedModel}"
          } else {
            ""
          }
        "Connected (${dt}ms)$routedNote · Model replied: \"${parsed.text.take(60)}\""
      }
    }

  suspend fun generateLayoutAdvice(
    config: AiConfig,
    userPrompt: String,
    project: LayoutProject,
    unit: MeasurementUnit,
    httpClient: OkHttpClient = defaultClient,
    onProgress: ((String) -> Unit)? = null,
    retryDelayMs: Long = 800L,
    history: List<AiChatMessage> = emptyList(),
  ): Result<AiLayoutResponse> =
    withContext(Dispatchers.IO) {
      if (!config.isProviderSelected()) {
        return@withContext Result.failure(
          IllegalStateException("EasyDesign is in Offline Mode. Tap \"Add AI Provider\" to connect Gemini, Claude, OpenRouter, or your own key.")
        )
      }

      val url = config.baseUrl.trim()
      if (!url.startsWith("https://") && !url.startsWith("http://")) {
        return@withContext Result.failure(
          IllegalArgumentException("Endpoint URL must start with https:// or http://")
        )
      }
      val model = config.modelId.trim()
      if (model.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("Model ID cannot be empty"))
      }
      val apiKey = config.effectiveApiKey()
      if (apiKey.isEmpty() && !config.isLocalEndpoint()) {
        return@withContext Result.failure(
          IllegalArgumentException(
            "Missing API key for ${config.providerType.label}. Add your key in AI Provider settings."
          )
        )
      }

      val systemPrompt = buildSystemPrompt(project.room, unit)
      val contextPrompt = AiLayoutOrganizer.buildLayoutContextPrompt(project, unit, userPrompt)
      val compactHistory = AiProviderProtocols.buildCompactHistory(history, userPrompt)

      onProgress?.invoke("Connecting to ${config.providerType.shortLabel}...")
      val rawResult: Result<ParsedChatResult> =
        when (config.providerType) {
          AiProviderType.GEMINI -> {
            val first =
              AiProviderProtocols.executeGemini(
                baseUrl = url,
                modelId = model,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                history = compactHistory,
                userPrompt = contextPrompt,
                maxOutputTokens = LAYOUT_OPENROUTER_MAX_TOKENS,
                temperature = 0.25,
                httpClient = httpClient,
                allowThoughtAsReply = false,
                onProgress = onProgress,
              )
            if (first.exceptionOrNull() is AiProviderProtocols.TokenLimitRetryException) {
              onProgress?.invoke("Expanding Gemini token budget & retrying...")
              AiProviderProtocols.executeGemini(
                baseUrl = url,
                modelId = model,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                history = compactHistory,
                userPrompt = "$contextPrompt\nOutput concise answer and complete valid JSON immediately.",
                maxOutputTokens = LAYOUT_RETRY_MAX_TOKENS,
                temperature = 0.2,
                httpClient = httpClient,
                allowThoughtAsReply = false,
                onProgress = onProgress,
              )
            } else {
              first
            }.map { ParsedChatResult(it.text, it.routedModel) }
          }
          AiProviderType.CLAUDE -> {
            val first =
              AiProviderProtocols.executeClaude(
                baseUrl = url,
                modelId = model,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                history = compactHistory,
                userPrompt = contextPrompt,
                maxTokens = LAYOUT_OPENROUTER_MAX_TOKENS,
                temperature = 0.25,
                httpClient = httpClient,
                allowThinkingAsReply = false,
                onProgress = onProgress,
              )
            if (first.exceptionOrNull() is AiProviderProtocols.TokenLimitRetryException) {
              onProgress?.invoke("Expanding Claude token budget & retrying...")
              AiProviderProtocols.executeClaude(
                baseUrl = url,
                modelId = model,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                history = compactHistory,
                userPrompt = "$contextPrompt\nOutput concise answer and complete valid JSON immediately.",
                maxTokens = LAYOUT_RETRY_MAX_TOKENS,
                temperature = 0.2,
                httpClient = httpClient,
                allowThinkingAsReply = false,
                onProgress = onProgress,
              )
            } else {
              first
            }.map { ParsedChatResult(it.text, it.routedModel) }
          }
          else -> {
            val isOpenRouter = isOpenRouterEndpoint(url)
            val isAutoModel = isOpenRouter && isOpenRouterAutoModel(model)
            val messages =
              JSONArray().apply {
                put(JSONObject().apply {
                  put("role", "system")
                  put("content", systemPrompt)
                })
                compactHistory.forEach { turn ->
                  put(JSONObject().apply {
                    put("role", if (turn.isUser) "user" else "assistant")
                    put("content", turn.text)
                  })
                }
                put(JSONObject().apply {
                  put("role", "user")
                  put("content", contextPrompt)
                })
              }
            val payload =
              JSONObject().apply {
                put("model", model)
                put("temperature", 0.25)
                put("max_tokens", if (isOpenRouter) LAYOUT_OPENROUTER_MAX_TOKENS else LAYOUT_STANDARD_MAX_TOKENS)
                if (isOpenRouter) {
                  put("reasoning", JSONObject().put("effort", "low"))
                }
                put("messages", messages)
              }
            executeChatRequestWithRetry(
              url = url,
              apiKey = apiKey,
              basePayload = payload,
              httpClient = httpClient,
              allowReasoningAsReply = false,
              retryMaxTokens = LAYOUT_RETRY_MAX_TOKENS,
              isAutoModel = isAutoModel,
              retryDelayMs = retryDelayMs,
              onProgress = onProgress,
            )
          }
        }

      rawResult.map { parsed ->
        onProgress?.invoke("Organizing & checking clearances...")
        parseLayoutReply(parsed.text, project.room, project)
      }
    }

  internal fun buildSystemPrompt(room: RoomConfig, unit: MeasurementUnit): String =
    AiLayoutOrganizer.buildSystemPrompt(room, unit)

  internal fun buildChatRequest(
    url: String,
    apiKey: String,
    payload: JSONObject,
  ): Request {
    val reqBuilder =
      Request.Builder()
        .url(url)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .header("Content-Type", "application/json")

    if (apiKey.isNotEmpty()) {
      reqBuilder.header("Authorization", "Bearer $apiKey")
    }
    if (isOpenRouterEndpoint(url)) {
      reqBuilder.header("HTTP-Referer", OPENROUTER_REFERER)
      reqBuilder.header("X-Title", OPENROUTER_TITLE)
    }
    return reqBuilder.build()
  }

  private data class ParsedChatResult(
    val text: String,
    val routedModel: String? = null,
  )

  private suspend fun executeChatRequestWithRetry(
    url: String,
    apiKey: String,
    basePayload: JSONObject,
    httpClient: OkHttpClient,
    allowReasoningAsReply: Boolean,
    retryMaxTokens: Int,
    isAutoModel: Boolean,
    retryDelayMs: Long,
    onProgress: ((String) -> Unit)? = null,
  ): Result<ParsedChatResult> {
    var payload = JSONObject(basePayload.toString())
    var retriedUnsupportedParam = false
    var retriedReasoningBudget = false
    var retriedTransient = false

    while (true) {
      val attemptRes = executeSingleChatRequest(url, apiKey, payload, httpClient, allowReasoningAsReply, onProgress)
      if (attemptRes.isSuccess) return attemptRes

      val err = attemptRes.exceptionOrNull()
      when {
        err is UnsupportedParamException && !retriedUnsupportedParam && payload.has("reasoning") -> {
          retriedUnsupportedParam = true
          onProgress?.invoke("Retrying without reasoning parameter...")
          payload = JSONObject(payload.toString()).apply { remove("reasoning") }
        }
        err is ReasoningBudgetExhaustedException && !retriedReasoningBudget -> {
          retriedReasoningBudget = true
          onProgress?.invoke("Expanding token budget & retrying...")
          payload =
            JSONObject(payload.toString()).apply {
              put("max_tokens", retryMaxTokens)
              if (has("reasoning")) remove("reasoning")
              if (!allowReasoningAsReply) {
                val msgs = optJSONArray("messages")
                if (msgs != null) {
                  val updatedMsgs = JSONArray(msgs.toString())
                  updatedMsgs.put(
                    JSONObject().apply {
                      put("role", "user")
                      put(
                        "content",
                        "Output the final concise answer and compact JSON immediately. Minimize internal thinking.",
                      )
                    }
                  )
                  put("messages", updatedMsgs)
                }
              }
            }
          if (retryDelayMs > 0L) delay(retryDelayMs / 2)
        }
        err is TransientProviderException && !retriedTransient && isAutoModel -> {
          retriedTransient = true
          onProgress?.invoke("Auto-router busy (HTTP ${err.httpCode}) · Retrying...")
          if (retryDelayMs > 0L) delay(retryDelayMs)
        }
        else -> return attemptRes
      }
    }
  }

  private fun executeSingleChatRequest(
    url: String,
    apiKey: String,
    payload: JSONObject,
    httpClient: OkHttpClient,
    allowReasoningAsReply: Boolean,
    onProgress: ((String) -> Unit)? = null,
  ): Result<ParsedChatResult> {
    return try {
      val request = buildChatRequest(url, apiKey, payload)
      onProgress?.invoke("Waiting for model reply...")
      httpClient.newCall(request).execute().use { resp ->
        onProgress?.invoke("Reading response...")
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val apiMsg = extractErrorMessage(bodyStr)
          val hint =
            when (resp.code) {
              400 -> "Bad request (400): Model rejected a parameter or prompt format."
              401 -> "Unauthorized (401): Check your API key in AI Provider settings."
              402 -> "Payment required (402): Switch to a :free model (e.g. openrouter/free) or add provider credits."
              404 -> "Not found (404): Verify endpoint ends with /chat/completions and Model ID is exact."
              429 -> "Rate limited (429): Free tier busy — wait a few seconds or choose a specific :free model."
              502, 503, 504 -> "Provider temporarily unavailable (${resp.code}): Retry or pick another :free model."
              else -> "HTTP ${resp.code}"
            }
          val fullMsg = apiMsg?.let { "$hint ($it)" } ?: hint
          if (resp.code == 400 && isReasoningParamError(apiMsg)) {
            return Result.failure(UnsupportedParamException(fullMsg))
          }
          if (resp.code == 429 || resp.code == 502 || resp.code == 503 || resp.code == 504) {
            return Result.failure(TransientProviderException(fullMsg, resp.code))
          }
          return Result.failure(IllegalStateException(fullMsg))
        }
        parseChatResponseDetailed(bodyStr, allowReasoningAsReply)
      }
    } catch (e: Exception) {
      Result.failure(IllegalStateException(e.message ?: "Network request failed"))
    }
  }

  private fun extractErrorMessage(bodyStr: String): String? =
    runCatching {
      val errObj = JSONObject(bodyStr).optJSONObject("error") ?: return@runCatching null
      val msg = errObj.optString("message").takeIf { it.isNotBlank() && it != "null" }
      val raw = errObj.optJSONObject("metadata")?.optString("raw")
        ?.takeIf { it.isNotBlank() && it != "null" }
      listOfNotNull(msg, raw).distinct().joinToString(" · ").ifBlank { null }
    }.getOrNull()

  private fun isReasoningParamError(apiMsg: String?): Boolean {
    if (apiMsg.isNullOrBlank()) return false
    val lower = apiMsg.lowercase()
    return lower.contains("reasoning") ||
      lower.contains("unknown parameter") ||
      lower.contains("extra_forbidden") ||
      lower.contains("unsupported parameter")
  }

  private fun isTransientError(code: Int, message: String): Boolean {
    if (code == 429 || code == 502 || code == 503 || code == 504) return true
    val lower = message.lowercase()
    return lower.contains("rate limit") ||
      lower.contains("overloaded") ||
      lower.contains("temporarily") ||
      lower.contains("provider returned error")
  }

  internal fun parseChatResponse(
    bodyStr: String,
    allowReasoningAsReply: Boolean = false,
  ): Result<String> = parseChatResponseDetailed(bodyStr, allowReasoningAsReply).map { it.text }

  private fun parseChatResponseDetailed(
    bodyStr: String,
    allowReasoningAsReply: Boolean = false,
  ): Result<ParsedChatResult> {
    return runCatching {
      val json = JSONObject(bodyStr)
      val errorObj = json.optJSONObject("error")
      if (errorObj != null) {
        val code = errorObj.optInt("code", 502)
        val msg = extractErrorMessage(bodyStr) ?: "Provider returned an error"
        if (isTransientError(code, msg)) {
          return Result.failure(TransientProviderException("Provider error ($code): $msg", code))
        }
        return Result.failure(IllegalStateException("Provider error ($code): $msg"))
      }

      val routedModel = json.optString("model").takeIf { it.isNotBlank() && it != "null" }
      val choice = json.optJSONArray("choices")?.optJSONObject(0)
      val finishReason = choice?.optString("finish_reason").orEmpty()
      val msgObj = choice?.optJSONObject("message")

      val (content, unclosedThinkReasoning) = extractMessageContentAndThink(msgObj)
      val reasoningText =
        buildString {
          val fromFields =
            msgObj?.let { m ->
              listOf("reasoning_content", "reasoning")
                .firstNotNullOfOrNull { key ->
                  if (!m.isNull(key)) m.optString(key).takeIf { it.isNotBlank() && it != "null" }
                  else null
                }
            }.orEmpty()
          if (fromFields.isNotBlank()) append(fromFields)
          val detailsArr = msgObj?.optJSONArray("reasoning_details")
          if (detailsArr != null) {
            for (i in 0 until detailsArr.length()) {
              val t = detailsArr.optJSONObject(i)?.optString("text").orEmpty()
              if (t.isNotBlank() && t != "null") {
                if (isNotEmpty()) append('\n')
                append(t)
              }
            }
          }
          if (unclosedThinkReasoning.isNotBlank()) {
            if (isNotEmpty()) append('\n')
            append(unclosedThinkReasoning)
          }
        }.trim()

      // If output truncated mid-JSON due to token limit, retry with larger budget
      if (content.isNotEmpty()) {
        val looksLikeTruncatedJson =
          finishReason.equals("length", ignoreCase = true) &&
            (content.contains("```json", ignoreCase = true) || content.contains("\"objects\"")) &&
            extractJsonObjectWithObjects(content) == null
        if (looksLikeTruncatedJson) {
          return Result.failure(
            ReasoningBudgetExhaustedException(
              "Model hit its token limit before finishing the layout JSON. Retry or pick a fast :free model like Gemma 4."
            )
          )
        }
        return Result.success(ParsedChatResult(content, routedModel))
      }

      val recoveredJson = extractJsonObjectWithObjects(stripThinkBlocks(reasoningText))
      when {
        recoveredJson != null -> Result.success(ParsedChatResult(recoveredJson, routedModel))
        allowReasoningAsReply && reasoningText.isNotBlank() ->
          Result.success(ParsedChatResult("OK (reasoning model responded)", routedModel))
        reasoningText.isNotBlank() ->
          Result.failure(
            ReasoningBudgetExhaustedException(
              "Model used its token budget on reasoning before replying. Retry or pick a fast non-reasoning :free model (e.g. Gemma 4)."
            )
          )
        else -> Result.failure(IllegalStateException("Provider returned an empty response"))
      }
    }.getOrElse { err ->
      Result.failure(IllegalStateException(err.message ?: "Invalid response from AI provider"))
    }
  }

  private fun extractMessageContentAndThink(msgObj: JSONObject?): Pair<String, String> {
    if (msgObj == null || msgObj.isNull("content")) return "" to ""
    val raw = msgObj.opt("content")
    val text =
      when (raw) {
        null -> ""
        is String -> raw
        is JSONArray -> {
          buildString {
            for (i in 0 until raw.length()) {
              val part = raw.optJSONObject(i)
              val t = part?.optString("text").orEmpty()
              if (t.isNotBlank() && t != "null") append(t)
            }
          }
        }
        else -> msgObj.optString("content", "")
      }

    // Remove closed <think>...</think> blocks first
    val withoutClosed =
      text.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")

    // Handle unclosed <think> when a reasoning model hits max_tokens mid-thought
    val openIdx = withoutClosed.indexOf("<think>", ignoreCase = true)
    if (openIdx >= 0) {
      val before = withoutClosed.substring(0, openIdx).replace(Regex("</?think>", RegexOption.IGNORE_CASE), "").trim()
      val unclosed = withoutClosed.substring(openIdx + "<think>".length).replace(Regex("</?think>", RegexOption.IGNORE_CASE), "").trim()
      return before to unclosed
    }
    return withoutClosed.replace(Regex("</?think>", RegexOption.IGNORE_CASE), "").trim() to ""
  }

  internal fun stripThinkBlocks(rawText: String): String {
    return rawText
      .replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
      .replace(Regex("<think>[\\s\\S]*$", RegexOption.IGNORE_CASE), "")
      .replace(Regex("</?think>", RegexOption.IGNORE_CASE), "")
      .trim()
  }


  internal fun extractJsonObjectWithObjects(text: String): String? {
    var i = 0
    while (i < text.length) {
      if (text[i] == '{') {
        var depth = 0
        var inString = false
        var escape = false
        var j = i
        while (j < text.length) {
          val ch = text[j]
          if (escape) {
            escape = false
          } else if (ch == '\\' && inString) {
            escape = true
          } else if (ch == '"') {
            inString = !inString
          } else if (!inString) {
            if (ch == '{') depth++
            else if (ch == '}') {
              depth--
              if (depth == 0) {
                val candidate = text.substring(i, j + 1)
                if (candidate.contains("\"objects\"")) {
                  return candidate
                }
                break
              }
            }
          }
          j++
        }
      }
      i++
    }
    return null
  }

  internal fun parseLayoutReply(
    rawText: String,
    fallbackRoom: RoomConfig,
    existingProject: LayoutProject? = null,
  ): AiLayoutResponse {
    val cleanedText = stripThinkBlocks(rawText)
    val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
    val fenceMatches = fenceRegex.findAll(cleanedText).toList()
    val matchedFence =
      fenceMatches.firstOrNull { m ->
        val inner = m.groupValues.getOrNull(1).orEmpty()
        inner.contains("\"objects\"") || inner.trim().startsWith("{")
      }
    val fencedJson =
      matchedFence?.groupValues?.getOrNull(1)?.let { inner ->
        extractJsonObjectWithObjects(inner) ?: inner.trim().takeIf { it.startsWith("{") && it.endsWith("}") }
      }
    val jsonCandidate =
      fencedJson
        ?: extractJsonObjectWithObjects(cleanedText)
        ?: run {
          val trimmed = cleanedText.trim()
          if (trimmed.startsWith("{") && trimmed.endsWith("}")) trimmed else null
        }

    val explanationText =
      when {
        matchedFence != null ->
          cleanedText.replace(matchedFence.value, "").trim().ifBlank { "Generated layout plan ready to apply." }
        jsonCandidate != null ->
          cleanedText.replace(jsonCandidate, "").trim().ifBlank { "Generated layout plan ready to apply." }
        else -> cleanedText.trim()
      }

    if (jsonCandidate == null) {
      return AiLayoutResponse(
        explanation = explanationText,
        suggestedObjects = null,
        suggestedRoom = null,
        suggestedTitle = null,
      )
    }

    return runCatching {
      val root = JSONObject(jsonCandidate)
      val modeRaw = root.optString("mode", "replace").trim().lowercase()
      val applyMode = if (modeRaw == "add" || modeRaw == "append" || modeRaw == "merge") AiApplyMode.ADD else AiApplyMode.REPLACE
      val roomJson = root.optJSONObject("room")
      val parsedRoom =
        if (roomJson != null) {
          RoomConfig(
            widthIn = roomJson.optInt("widthIn", fallbackRoom.widthIn).coerceIn(24, 1200),
            lengthIn = roomJson.optInt("lengthIn", fallbackRoom.lengthIn).coerceIn(24, 1200),
            wallHeightIn = roomJson.optInt("wallHeightIn", fallbackRoom.wallHeightIn).coerceIn(48, 240),
          )
        } else {
          fallbackRoom
        }
      val roomChanged = parsedRoom != fallbackRoom

      val arr = root.optJSONArray("objects")
      val rawObjs =
        if (arr != null && arr.length() > 0) {
          val list = mutableListOf<LayoutObject>()
          for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rawColor = o.optString("color", DefaultData.swatchPalette[i % DefaultData.swatchPalette.size])
            val cleanColor =
              if (rawColor.startsWith("#") && rawColor.length == 7) rawColor
              else DefaultData.swatchPalette[i % DefaultData.swatchPalette.size]
            val rawRot = ((o.optInt("rotation", 0) % 360) + 360) % 360
            val snappedRot = ((rawRot + 45) / 90 * 90) % 360
            val rawPrice = o.optDouble("price", 0.0)
            val item =
              LayoutObject(
                id = UUID.randomUUID().toString(),
                name = o.optString("name", "Item ${i + 1}").ifBlank { "Item ${i + 1}" },
                widthIn = o.optInt("widthIn", 36).coerceIn(4, 480),
                depthIn = o.optInt("depthIn", 20).coerceIn(4, 480),
                heightIn = o.optInt("heightIn", 30).coerceIn(4, parsedRoom.wallHeightIn),
                elevationIn = o.optInt("elevationIn", 0).coerceIn(0, (parsedRoom.wallHeightIn - 6).coerceAtLeast(0)),
                xIn = o.optInt("xIn", 0),
                yIn = o.optInt("yIn", 0),
                rotation = snappedRot,
                color = cleanColor,
                category = o.optString("category", "Custom").ifBlank { "Custom" },
                price = if (rawPrice.isFinite() && rawPrice >= 0.0) rawPrice else 0.0,
              )
            list.add(GeometryEngine.clampObjectToRoom(item, parsedRoom))
          }
          list.takeIf { it.isNotEmpty() }
        } else {
          null
        }

      val sanitized =
        rawObjs?.let { objs ->
          if (existingProject != null) {
            AiLayoutOrganizer.sanitizeAndResolveLayout(
              parsedObjects = objs,
              existingObjects = existingProject.objects,
              room = parsedRoom,
              shutter = existingProject.shutter,
              applyMode = applyMode,
              roomChanged = roomChanged,
            )
          } else {
            AiLayoutOrganizer.sanitizeAndResolveLayout(
              parsedObjects = objs,
              existingObjects = emptyList(),
              room = parsedRoom,
              shutter = ShutterConfig(),
              applyMode = AiApplyMode.REPLACE,
              roomChanged = true,
            )
          }
        }

      val title = root.optString("title").ifBlank { null }
      val finalExplanation =
        root.optString("explanation").ifBlank { explanationText }

      AiLayoutResponse(
        explanation = finalExplanation,
        suggestedObjects = sanitized?.objects,
        suggestedRoom = if (roomJson != null) parsedRoom else null,
        suggestedTitle = title,
        applyMode = if (existingProject != null && applyMode == AiApplyMode.ADD) AiApplyMode.ADD else AiApplyMode.REPLACE,
        layoutHealthNote = sanitized?.healthNote,
      )
    }
      .getOrElse {
        AiLayoutResponse(
          explanation = explanationText,
          suggestedObjects = null,
          suggestedRoom = null,
          suggestedTitle = null,
        )
      }
  }
}
