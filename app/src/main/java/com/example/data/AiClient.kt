package com.example.data

import android.util.Log
import com.example.domain.GeometryEngine
import com.example.model.AiConfig
import com.example.model.AiLayoutResponse
import com.example.model.AiProviderType
import com.example.model.DefaultData
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.RoomConfig
import com.example.model.UnitFormat
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object AiClient {

  private const val TAG = "AiClient"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L

  private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

  private val primaryBuiltinModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.LOW
        }
      },
    )
  }

  private val fallbackBuiltinModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = ThinkingLevel.MINIMAL
        }
      },
    )
  }

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun generateWithBuiltinFallback(promptText: String): String {
    suspend fun streamFrom(model: GenerativeModel): String {
      val buffer = StringBuilder()
      model.generateContentStream(content { text(promptText) }).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
        }
      }
      return buffer.toString().trim()
    }

    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primaryBuiltinModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary Built-in AI model timed out; falling back to gemini-3.5-flash-lite", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary Built-in AI model hit transient failure; falling back", e)
    }

    return withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackBuiltinModel) }
  }

  suspend fun fetchOpenRouterFreeModels(): Result<List<Pair<String, String>>> =
    withContext(Dispatchers.IO) {
      return@withContext try {
        val req =
          Request.Builder()
            .url("https://openrouter.ai/api/v1/models")
            .get()
            .header("HTTP-Referer", "https://plancraft.app")
            .header("X-Title", "PlanCraft Studio")
            .build()
        client.newCall(req).execute().use { resp ->
          val bodyStr = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            return@use Result.failure(IllegalStateException("OpenRouter models HTTP ${resp.code}"))
          }
          val data = JSONObject(bodyStr).optJSONArray("data") ?: JSONArray()
          val list = mutableListOf<Pair<String, String>>()
          for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id == "openrouter/free" || id.endsWith(":free")) {
              val rawName = item.optString("name", id).ifBlank { id }
              val label =
                if (id == "openrouter/free") "OpenRouter Free Auto-Router (Default)"
                else rawName.removePrefix("Google: ").removePrefix("NVIDIA: ").removePrefix("Z.ai: ")
              list.add(id to label)
            }
          }
          val sorted =
            list.sortedWith(
              compareByDescending<Pair<String, String>> { it.first == "openrouter/free" }.thenBy { it.second }
            )
          if (sorted.isEmpty()) {
            Result.failure(IllegalStateException("No :free models returned by OpenRouter"))
          } else {
            Result.success(sorted)
          }
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(e.message ?: "Could not fetch OpenRouter models"))
      }
    }

  suspend fun testConnection(config: AiConfig): Result<String> =
    withContext(Dispatchers.IO) {
      if (config.providerType == AiProviderType.BUILTIN_FREE) {
        val t0 = System.currentTimeMillis()
        return@withContext try {
          val reply = generateWithBuiltinFallback("Reply with OK.")
          val dt = System.currentTimeMillis() - t0
          if (reply.isBlank()) {
            Result.failure(IllegalStateException("Built-in Free AI returned an empty response."))
          } else {
            Result.success("Connected (${dt}ms · Built-in Free AI) · Replied: \"${reply.take(60)}\"")
          }
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "Built-in Free AI test timed out", e)
          Result.failure(IllegalStateException("Built-in Free AI timed out. Please try again."))
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "Built-in Free AI connection test failed", e)
          Result.failure(IllegalStateException(e.localizedMessage ?: "Built-in Free AI request failed"))
        }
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
      if (apiKey.isEmpty() && !url.contains("localhost") && !url.contains("127.0.0.1") && !url.contains("10.0.2.2")) {
        return@withContext Result.failure(
          IllegalArgumentException(
            if (config.providerType == AiProviderType.OPENROUTER_FREE) {
              "OpenRouter requires a free key from openrouter.ai/keys. Paste it above, or switch to Built-in Free AI (no key needed)."
            } else {
              "API key is required for ${config.providerType.label}. See Setup Manual for details."
            }
          )
        )
      }

      val payload =
        JSONObject().apply {
          put("model", model)
          put("max_tokens", 128)
          put("temperature", 0.0)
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

      val t0 = System.currentTimeMillis()
      executeChatRequest(url, apiKey, payload).map { reply ->
        val dt = System.currentTimeMillis() - t0
        "Connected (${dt}ms) · Model replied: \"${reply.take(60)}\""
      }
    }

  suspend fun generateLayoutAdvice(
    config: AiConfig,
    userPrompt: String,
    project: LayoutProject,
    unit: MeasurementUnit,
  ): Result<AiLayoutResponse> =
    withContext(Dispatchers.IO) {
      val existingJson =
        JSONArray().apply {
          project.objects.forEach { obj ->
            put(
              JSONObject().apply {
                put("name", obj.name)
                put("widthIn", obj.widthIn)
                put("depthIn", obj.depthIn)
                put("heightIn", obj.heightIn)
                put("elevationIn", obj.elevationIn)
                put("xIn", obj.xIn)
                put("yIn", obj.yIn)
                put("rotation", obj.rotation)
                put("category", obj.category)
              }
            )
          }
        }

      val systemPrompt =
        """
        You are PlanCraft AI Space Architect, an expert interior & shop layout planner.
        Coordinates use inches from top-left (xIn=0..widthIn, yIn=0..lengthIn).
        Current unit preference for explanation: ${unit.fullLabel}.
        Keep walkway clearance >= 30 inches near doors/shutters whenever possible.
        If the user asks to design, rearrange, optimize, or add furniture/items, respond with:
        1) Short practical explanation.
        2) A JSON block enclosed in ```json ... ``` matching:
        {
          "title": "Optional project title",
          "room": {"widthIn": ${project.room.widthIn}, "lengthIn": ${project.room.lengthIn}, "wallHeightIn": ${project.room.wallHeightIn}},
          "objects": [
            {"name": "Glass Counter", "widthIn": 48, "depthIn": 20, "heightIn": 36, "elevationIn": 0, "xIn": 8, "yIn": 44, "rotation": 0, "color": "#0284C7", "category": "Display"}
          ]
        }
        Allowed hex colors: ${DefaultData.swatchPalette.joinToString(", ")}.
        Ensure every object fits inside widthIn x lengthIn (xIn + widthIn <= widthIn, yIn + depthIn <= lengthIn) and rotation is 0, 90, 180, or 270.
        If the user only asks for a critique/review without layout changes, omit the JSON block.
        """.trimIndent()

      val contextPrompt =
        """
        Project: "${project.name}" (${project.category.label})
        Room: ${project.room.widthIn}" wide x ${project.room.lengthIn}" long x ${project.room.wallHeightIn}" high (${UnitFormat.formatRoomSizeBadge(project.room.widthIn, project.room.lengthIn, unit)})
        Main Shutter/Door: ${project.shutter.swingType.label} on ${project.shutter.wall.label} wall, width=${project.shutter.widthIn}", offset=${project.shutter.offsetIn}"
        Current Objects: $existingJson

        User Request: $userPrompt
        """.trimIndent()

      if (config.providerType == AiProviderType.BUILTIN_FREE) {
        return@withContext try {
          val combinedPrompt = "$systemPrompt\n\n$contextPrompt"
          val rawReply = generateWithBuiltinFallback(combinedPrompt)
          if (rawReply.isBlank()) {
            Result.failure(IllegalStateException("Built-in Free AI returned an empty response."))
          } else {
            Result.success(parseLayoutReply(rawReply, project.room))
          }
        } catch (e: TimeoutCancellationException) {
          Log.e(TAG, "Built-in Free AI layout generation timed out", e)
          Result.failure(IllegalStateException("AI generation timed out. Please try again."))
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.e(TAG, "Built-in Free AI layout generation failed", e)
          Result.failure(IllegalStateException(e.localizedMessage ?: "Built-in Free AI generation failed."))
        }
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
      if (apiKey.isEmpty() && !url.contains("localhost") && !url.contains("127.0.0.1") && !url.contains("10.0.2.2")) {
        return@withContext Result.failure(
          IllegalArgumentException(
            "Missing API key for ${config.providerType.label}. Add your key in Provider & Key, or switch to Built-in Free AI (zero key required)."
          )
        )
      }

      val payload =
        JSONObject().apply {
          put("model", model)
          put("temperature", 0.35)
          put(
            "messages",
            JSONArray().apply {
              put(JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt)
              })
              put(JSONObject().apply {
                put("role", "user")
                put("content", contextPrompt)
              })
            },
          )
        }

      executeChatRequest(url, apiKey, payload).map { rawReply ->
        parseLayoutReply(rawReply, project.room)
      }
    }

  private fun executeChatRequest(
    url: String,
    apiKey: String,
    payload: JSONObject,
  ): Result<String> {
    return try {
      val reqBuilder =
        Request.Builder()
          .url(url)
          .post(payload.toString().toRequestBody(jsonMediaType))
          .header("Content-Type", "application/json")

      if (apiKey.isNotEmpty()) {
        reqBuilder.header("Authorization", "Bearer $apiKey")
      }
      if (url.contains("openrouter.ai", ignoreCase = true)) {
        reqBuilder.header("HTTP-Referer", "https://plancraft.app")
        reqBuilder.header("X-Title", "PlanCraft Studio")
      }

      client.newCall(reqBuilder.build()).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val apiMsg =
            runCatching {
              JSONObject(bodyStr).optJSONObject("error")?.optString("message")
            }
              .getOrNull()
              ?.takeIf { it.isNotBlank() && it != "null" }
          val hint =
            when (resp.code) {
              401 -> "Unauthorized (401): Check your API key."
              402 -> "Payment required (402): Switch to Built-in Free AI or a :free model."
              404 -> "Not found (404): Verify endpoint ends with /chat/completions and model ID is exact."
              429 -> "Rate limited (429): Free tier busy — wait a few seconds or switch to Built-in Free AI."
              else -> "HTTP ${resp.code}"
            }
          return Result.failure(IllegalStateException(apiMsg?.let { "$hint ($it)" } ?: hint))
        }

        val json = JSONObject(bodyStr)
        val msgObj = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
        val content = extractMessageContent(msgObj)
        if (content.isEmpty()) {
          val hasReasoning = msgObj != null && !msgObj.isNull("reasoning") && msgObj.optString("reasoning").isNotBlank()
          val errMsg =
            if (hasReasoning) {
              "Model used its token budget on reasoning before replying. Retry or pick a non-reasoning model."
            } else {
              "Provider returned an empty response"
            }
          Result.failure(IllegalStateException(errMsg))
        } else {
          Result.success(content)
        }
      }
    } catch (e: Exception) {
      Result.failure(IllegalStateException(e.message ?: "Network request failed"))
    }
  }

  private fun extractMessageContent(msgObj: JSONObject?): String {
    if (msgObj == null || msgObj.isNull("content")) return ""
    val raw = msgObj.opt("content")
    val text =
      when (raw) {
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
    return stripThinkBlocks(text)
  }

  internal fun stripThinkBlocks(rawText: String): String {
    return rawText
      .replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
      .replace(Regex("</?think>", RegexOption.IGNORE_CASE), "")
      .trim()
  }

  internal fun parseLayoutReply(rawText: String, fallbackRoom: RoomConfig): AiLayoutResponse {
    val cleanedText = stripThinkBlocks(rawText)
    val fenceRegex = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```", RegexOption.IGNORE_CASE)
    val match = fenceRegex.find(cleanedText)
    val trailingObjectMatch =
      if (match == null) {
        Regex("(\\{[\\s\\S]*\"objects\"[\\s\\S]*\\})").find(cleanedText)
      } else {
        null
      }
    val jsonCandidate =
      match?.groupValues?.getOrNull(1)
        ?: trailingObjectMatch?.groupValues?.getOrNull(1)
        ?: run {
          val trimmed = cleanedText.trim()
          if (trimmed.startsWith("{") && trimmed.endsWith("}")) trimmed else null
        }

    val explanationText =
      when {
        match != null ->
          cleanedText.replace(match.value, "").trim().ifBlank { "Generated layout plan ready to apply." }
        trailingObjectMatch != null ->
          cleanedText.replace(trailingObjectMatch.value, "").trim().ifBlank { "Generated layout plan ready to apply." }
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

      val arr = root.optJSONArray("objects")
      val parsedObjs =
        if (arr != null && arr.length() > 0) {
          val list = mutableListOf<LayoutObject>()
          for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rawColor = o.optString("color", DefaultData.swatchPalette[i % DefaultData.swatchPalette.size])
            val cleanColor = if (rawColor.startsWith("#") && rawColor.length == 7) rawColor else DefaultData.swatchPalette[i % DefaultData.swatchPalette.size]
            val rawRot = ((o.optInt("rotation", 0) % 360) + 360) % 360
            val snappedRot = ((rawRot + 45) / 90 * 90) % 360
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
              )
            list.add(GeometryEngine.clampObjectToRoom(item, parsedRoom))
          }
          list.takeIf { it.isNotEmpty() }
        } else {
          null
        }

      val title = root.optString("title").ifBlank { null }
      val finalExplanation =
        root.optString("explanation").ifBlank { explanationText }

      AiLayoutResponse(
        explanation = finalExplanation,
        suggestedObjects = parsedObjs,
        suggestedRoom = if (roomJson != null) parsedRoom else null,
        suggestedTitle = title,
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
