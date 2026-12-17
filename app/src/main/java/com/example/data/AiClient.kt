package com.example.data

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
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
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

  private val defaultClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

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

      val payload =
        JSONObject().apply {
          put("model", model)
          put("max_tokens", 512)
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
      executeChatRequest(url, apiKey, payload, httpClient, allowReasoningAsReply = true).map { reply ->
        val dt = System.currentTimeMillis() - t0
        "Connected (${dt}ms) · Model replied: \"${reply.take(60)}\""
      }
    }

  suspend fun generateLayoutAdvice(
    config: AiConfig,
    userPrompt: String,
    project: LayoutProject,
    unit: MeasurementUnit,
    httpClient: OkHttpClient = defaultClient,
  ): Result<AiLayoutResponse> =
    withContext(Dispatchers.IO) {
      if (!config.isProviderSelected()) {
        return@withContext Result.failure(
          IllegalStateException("EasyDesign is in Offline Mode. Tap \"Add AI Provider\" to connect OpenRouter or your own AI key.")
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
        You are EasyDesign AI Space Architect, an expert interior & shop layout planner.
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

      val payload =
        JSONObject().apply {
          put("model", model)
          put("temperature", 0.35)
          put("max_tokens", 4096)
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

      executeChatRequest(url, apiKey, payload, httpClient, allowReasoningAsReply = false).map { rawReply ->
        parseLayoutReply(rawReply, project.room)
      }
    }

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
    if (url.contains("openrouter.ai", ignoreCase = true)) {
      reqBuilder.header("HTTP-Referer", OPENROUTER_REFERER)
      reqBuilder.header("X-Title", OPENROUTER_TITLE)
    }
    return reqBuilder.build()
  }

  private fun executeChatRequest(
    url: String,
    apiKey: String,
    payload: JSONObject,
    httpClient: OkHttpClient,
    allowReasoningAsReply: Boolean,
  ): Result<String> {
    return try {
      val request = buildChatRequest(url, apiKey, payload)
      httpClient.newCall(request).execute().use { resp ->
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
              401 -> "Unauthorized (401): Check your API key in AI Provider settings."
              402 -> "Payment required (402): Switch to a :free model (e.g. openrouter/free) or add provider credits."
              404 -> "Not found (404): Verify endpoint ends with /chat/completions and Model ID is exact."
              429 -> "Rate limited (429): Free tier busy — wait a few seconds or choose openrouter/free auto-router."
              else -> "HTTP ${resp.code}"
            }
          return Result.failure(IllegalStateException(apiMsg?.let { "$hint ($it)" } ?: hint))
        }
        parseChatResponse(bodyStr, allowReasoningAsReply)
      }
    } catch (e: Exception) {
      Result.failure(IllegalStateException(e.message ?: "Network request failed"))
    }
  }

  internal fun parseChatResponse(
    bodyStr: String,
    allowReasoningAsReply: Boolean = false,
  ): Result<String> {
    return runCatching {
      val json = JSONObject(bodyStr)
      val msgObj = json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
      val content = extractMessageContent(msgObj)
      if (content.isNotEmpty()) {
        return Result.success(content)
      }
      val reasoningText =
        msgObj?.let { m ->
          listOf("reasoning_content", "reasoning")
            .firstNotNullOfOrNull { key ->
              if (!m.isNull(key)) m.optString(key).takeIf { it.isNotBlank() && it != "null" }
              else null
            }
        }.orEmpty()

      val recoveredJson = extractJsonObjectWithObjects(stripThinkBlocks(reasoningText))
      when {
        recoveredJson != null -> Result.success(recoveredJson)
        allowReasoningAsReply && reasoningText.isNotBlank() ->
          Result.success("OK (reasoning model responded)")
        reasoningText.isNotBlank() ->
          Result.failure(
            IllegalStateException(
              "Model used its token budget on reasoning before replying. Retry or pick a non-reasoning model."
            )
          )
        else -> Result.failure(IllegalStateException("Provider returned an empty response"))
      }
    }.getOrElse { err ->
      Result.failure(IllegalStateException(err.message ?: "Invalid response from AI provider"))
    }
  }

  private fun extractMessageContent(msgObj: JSONObject?): String {
    if (msgObj == null || msgObj.isNull("content")) return ""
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
    return stripThinkBlocks(text)
  }

  internal fun stripThinkBlocks(rawText: String): String {
    return rawText
      .replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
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

  internal fun parseLayoutReply(rawText: String, fallbackRoom: RoomConfig): AiLayoutResponse {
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
