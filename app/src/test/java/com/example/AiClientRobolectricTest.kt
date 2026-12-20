package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiClient
import com.example.data.LayoutStorage
import com.example.model.AiConfig
import com.example.model.AiProviderType
import com.example.model.AppScreen
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.viewmodel.EasyDesignViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiClientRobolectricTest {

  private val defaultRoom = RoomConfig(widthIn = 75, lengthIn = 104, wallHeightIn = 96)

  @Test
  fun `ai parseLayoutReply extracts nested room and objects JSON cleanly from fenced and unfenced replies`() {
    val fenced =
      """
      Here is your cozy room layout with a 30" walkway:
      ```json
      {
        "title": "Cozy Bedroom",
        "room": {"widthIn": 120, "lengthIn": 144, "wallHeightIn": 96},
        "objects": [
          {"name": "Bed", "widthIn": 74, "depthIn": 38, "heightIn": 22, "elevationIn": 0, "xIn": 6, "yIn": 6, "rotation": 0, "color": "#10A37F", "category": "Seating", "price": 450},
          {"name": "Desk", "widthIn": 48, "depthIn": 24, "heightIn": 30, "elevationIn": 0, "xIn": 68, "yIn": 96, "rotation": 0, "color": "#2563EB", "category": "Work"}
        ]
      }
      ```
      """.trimIndent()

    val parsedFenced = AiClient.parseLayoutReply(fenced, defaultRoom)
    assertEquals("Cozy Bedroom", parsedFenced.suggestedTitle)
    assertNotNull(parsedFenced.suggestedRoom)
    assertEquals(120, parsedFenced.suggestedRoom!!.widthIn)
    assertEquals(2, parsedFenced.suggestedObjects?.size)
    assertEquals(450.0, parsedFenced.suggestedObjects!![0].price, 0.01)

    val unfenced =
      """
      Consider this compact shop {note: 30in aisle}: {"title": "Mini Shop", "room": {"widthIn": 80, "lengthIn": 100, "wallHeightIn": 96}, "objects": [{"name": "Counter", "widthIn": 40, "depthIn": 20, "heightIn": 36, "elevationIn": 0, "xIn": 10, "yIn": 50, "rotation": 0, "color": "#0284C7", "category": "Display"}]} Enjoy!
      """.trimIndent()
    val parsedUnfenced = AiClient.parseLayoutReply(unfenced, defaultRoom)
    assertEquals("Mini Shop", parsedUnfenced.suggestedTitle)
    assertEquals(1, parsedUnfenced.suggestedObjects?.size)
    assertEquals("Counter", parsedUnfenced.suggestedObjects!![0].name)
  }

  @Test
  fun `app starts in offline mode with zero credentials and supports adding and removing OpenRouter`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = app.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE)
    prefs.edit().clear().commit()

    val vm = EasyDesignViewModel(app)
    assertEquals(AiProviderType.NONE, vm.aiConfig.value.providerType)
    assertFalse(vm.aiConfig.value.isProviderSelected())
    assertFalse(vm.aiConfig.value.hasUsableKey())

    // Sending a prompt in Offline Mode safely explains offline state without network
    vm.sendAiPrompt("Design a compact shoe store")
    assertTrue(vm.aiMessages.value.last().isError)
    assertTrue(vm.aiMessages.value.last().text.contains("Offline Mode"))

    // Legacy BUILTIN_FREE preference migrates safely to Offline Mode
    prefs.edit()
      .putBoolean("ai_user_chosen_provider", true)
      .putString("ai_provider_type", "BUILTIN_FREE")
      .commit()
    assertEquals(AiProviderType.NONE, LayoutStorage(app).loadAiConfig().providerType)

    // Adding OpenRouter persists, and removing it wipes local config & returns to Offline Mode
    vm.updateAiConfig(
      AiConfig(
        providerType = AiProviderType.OPENROUTER_FREE,
        baseUrl = AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
        modelId = "openrouter/free",
        customApiKey = "sk-or-v1-sample-user-key",
      )
    )
    assertEquals(AiProviderType.OPENROUTER_FREE, vm.aiConfig.value.providerType)
    assertEquals("sk-or-v1-sample-user-key", LayoutStorage(app).loadAiConfig().customApiKey)

    vm.removeAiProvider()
    assertEquals(AiProviderType.NONE, vm.aiConfig.value.providerType)
    assertEquals("", LayoutStorage(app).loadAiConfig().customApiKey)
  }

  @Test
  fun `openrouter connection test and layout generation send proper headers and parse reasoning or content`() =
    runBlocking {
      var capturedUrl = ""
      var capturedAuth = ""
      var capturedReferer = ""
      var capturedTitle = ""
      var capturedBody = ""

      val mockClient =
        OkHttpClient.Builder()
          .addInterceptor { chain ->
            val req = chain.request()
            capturedUrl = req.url.toString()
            capturedAuth = req.header("Authorization").orEmpty()
            capturedReferer = req.header("HTTP-Referer").orEmpty()
            capturedTitle = req.header("X-Title").orEmpty()
            val buf = Buffer()
            req.body?.writeTo(buf)
            capturedBody = buf.readUtf8()

            val jsonBody =
              if (capturedBody.contains("Reply with OK.")) {
                """
                {
                  "id": "gen-test-1",
                  "model": "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free",
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": null,
                        "reasoning": "User wants OK confirmation. I will reply OK."
                      }
                    }
                  ]
                }
                """.trimIndent()
              } else {
                """
                {
                  "id": "gen-test-2",
                  "model": "google/gemma-4-31b-it:free",
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": "Placed a counter with 34\" front walkway.\n```json\n{\"title\":\"Shoe Shop\",\"room\":{\"widthIn\":100,\"lengthIn\":120,\"wallHeightIn\":96},\"objects\":[{\"name\":\"Counter\",\"widthIn\":48,\"depthIn\":20,\"heightIn\":36,\"elevationIn\":0,\"xIn\":8,\"yIn\":44,\"rotation\":0,\"color\":\"#0284C7\",\"category\":\"Display\",\"price\":320}]}\n```"
                      }
                    }
                  ]
                }
                """.trimIndent()
              }

            Response.Builder()
              .request(req)
              .protocol(Protocol.HTTP_1_1)
              .code(200)
              .message("OK")
              .body(jsonBody.toResponseBody("application/json".toMediaType()))
              .build()
          }
          .build()

      val openRouterConfig =
        AiConfig(
          providerType = AiProviderType.OPENROUTER_FREE,
          baseUrl = AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
          modelId = "openrouter/free",
          customApiKey = "sk-or-v1-unit-test-key",
        )

      val pingRes = AiClient.testConnection(openRouterConfig, httpClient = mockClient)
      assertTrue(pingRes.isSuccess)
      assertEquals("https://openrouter.ai/api/v1/chat/completions", capturedUrl)
      assertEquals("Bearer sk-or-v1-unit-test-key", capturedAuth)
      assertEquals("https://easydesign.app", capturedReferer)
      assertEquals("EasyDesign Studio", capturedTitle)
      val pingPayload = JSONObject(capturedBody)
      assertEquals(1024, pingPayload.getInt("max_tokens"))
      assertEquals("low", pingPayload.getJSONObject("reasoning").getString("effort"))
      assertTrue(pingRes.getOrThrow().contains("via nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free"))

      val proj = LayoutProject(id = "p1", name = "Test", category = ProjectCategory.SHOP, room = defaultRoom)
      val layoutRes =
        AiClient.generateLayoutAdvice(
          config = openRouterConfig,
          userPrompt = "Design a shoe shop",
          project = proj,
          unit = MeasurementUnit.FT_IN,
          httpClient = mockClient,
        )
      assertTrue(layoutRes.isSuccess)
      val advice = layoutRes.getOrThrow()
      assertEquals("Shoe Shop", advice.suggestedTitle)
      val objs = advice.suggestedObjects!!
      assertEquals(1, objs.size)
      assertEquals("Counter", objs[0].name)
      assertEquals(320.0, objs[0].price, 0.01)
    }

  @Test
  fun `openrouter models parser sorts auto-router first and excludes tilde aliases`() {
    val sampleCatalog =
      """
      {
        "data": [
          {"id": "~recursive/flint-latest:free", "name": "Recursive: Flint Latest (free)"},
          {"id": "meta-llama/llama-guard-4:free", "name": "Llama Guard 4 (free)"},
          {"id": "google/image-only:free", "name": "Image Only (free)", "architecture": {"output_modalities": ["image"]}},
          {"id": "google/gemma-4-31b-it:free", "name": "Google: Gemma 4 31B (free)", "architecture": {"output_modalities": ["text"]}},
          {"id": "openai/gpt-4o", "name": "OpenAI: GPT-4o"},
          {"id": "openrouter/free", "name": "Free Models Router"},
          {"id": "z-ai/glm-5.3:free", "name": "Z.ai: GLM 5.3 (free)"}
        ]
      }
      """.trimIndent()

    val parsed = AiClient.parseOpenRouterModelsJson(sampleCatalog)
    assertTrue(parsed.isSuccess)
    val models = parsed.getOrThrow()
    assertEquals(3, models.size)
    assertEquals("openrouter/free", models[0].first)
    assertTrue(models.any { it.first == "google/gemma-4-31b-it:free" && it.second == "Gemma 4 31B (free)" })
    assertTrue(models.none { it.first.startsWith("~") })
    assertTrue(models.none { it.first == "openai/gpt-4o" })
    assertTrue(models.none { it.first.contains("guard") })
    assertTrue(models.none { it.first.contains("image-only") })
  }

  @Test
  fun `applyAiLayoutToActiveProject creates and opens a project when workspace starts empty`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE).edit().clear().commit()
    val vm = EasyDesignViewModel(app)

    assertTrue(vm.state.value.projects.isEmpty())

    val aiObjects = listOf(
      LayoutObject(
        name = "AI Counter",
        widthIn = 48,
        depthIn = 20,
        heightIn = 36,
        elevationIn = 0,
        xIn = 10,
        yIn = 10,
        rotation = 0,
        color = "#0284C7",
        category = "Display",
      )
    )
    vm.applyAiLayoutToActiveProject(aiObjects, RoomConfig(widthIn = 90, lengthIn = 110, wallHeightIn = 96))

    assertEquals(1, vm.state.value.projects.size)
    assertEquals(AppScreen.EDITOR, vm.state.value.currentScreen)
    assertEquals(1, vm.state.value.objects.size)
    assertEquals("AI Counter", vm.state.value.objects.first().name)
  }

  @Test
  fun `low-token system prompt describes EasyDesign functions and asks clarifying questions`() =
    runBlocking {
      val sys = AiClient.buildSystemPrompt(defaultRoom, MeasurementUnit.FT_IN)
      assertTrue(sys.contains("EasyDesign"))
      assertTrue(sys.contains("door/shutter/archway"))
      assertTrue(sys.contains("low tokens"))
      assertTrue(sys.contains("ask 1-2 short questions"))
      assertTrue(sys.contains("Make layout efficiently"))
      assertTrue(sys.contains("zero overlap"))
      assertTrue(sys.contains(">=30in walkways"))
      assertTrue(sys.contains("tall units flush on walls"))
      assertTrue("System prompt should stay compact (< 700 chars)", sys.length < 700)

      var sentMaxTokens = -1
      var sentReasoningEffort = ""
      val mockClient =
        OkHttpClient.Builder()
          .addInterceptor { chain ->
            val buf = Buffer()
            chain.request().body?.writeTo(buf)
            val json = JSONObject(buf.readUtf8())
            sentMaxTokens = json.getInt("max_tokens")
            sentReasoningEffort = json.optJSONObject("reasoning")?.optString("effort").orEmpty()
            val body =
              """{"choices":[{"message":{"role":"assistant","content":"What room size and key items do you need?"}}]}"""
            Response.Builder()
              .request(chain.request())
              .protocol(Protocol.HTTP_1_1)
              .code(200)
              .message("OK")
              .body(body.toResponseBody("application/json".toMediaType()))
              .build()
          }
          .build()

      val cfg =
        AiConfig(
          providerType = AiProviderType.OPENROUTER_FREE,
          baseUrl = AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
          modelId = "openrouter/free",
          customApiKey = "sk-or-v1-unit",
        )
      val proj = LayoutProject(id = "p2", name = "Shop", category = ProjectCategory.SHOP, room = defaultRoom)
      val res = AiClient.generateLayoutAdvice(cfg, "Help me plan", proj, MeasurementUnit.FT_IN, mockClient, retryDelayMs = 0L)
      assertTrue(res.isSuccess)
      assertEquals(4096, sentMaxTokens)
      assertEquals("low", sentReasoningEffort)
    }

  @Test
  fun `openrouter auto-model retries once on reasoning budget exhaustion and strips unclosed think`() =
    runBlocking {
      val seenMaxTokens = mutableListOf<Int>()
      val seenHasReasoning = mutableListOf<Boolean>()
      var callCount = 0

      val mockClient =
        OkHttpClient.Builder()
          .addInterceptor { chain ->
            callCount++
            val buf = Buffer()
            chain.request().body?.writeTo(buf)
            val reqJson = JSONObject(buf.readUtf8())
            seenMaxTokens.add(reqJson.getInt("max_tokens"))
            seenHasReasoning.add(reqJson.has("reasoning"))

            val body =
              if (callCount == 1) {
                // First call hits token budget inside an unclosed <think> block with empty final reply
                """
                {
                  "model": "qwen/qwen3-235b-a22b:free",
                  "choices": [{
                    "finish_reason": "length",
                    "message": {
                      "role": "assistant",
                      "content": "<think>Let me calculate the exact shop aisle spacing and counter coordinates..."
                    }
                  }]
                }
                """.trimIndent()
              } else {
                """
                {
                  "model": "google/gemma-4-31b-it:free",
                  "choices": [{
                    "finish_reason": "stop",
                    "message": {
                      "role": "assistant",
                      "content": "Efficient shop layout.\n```json\n{\"title\":\"Efficient Shop\",\"room\":{\"widthIn\":120,\"lengthIn\":120,\"wallHeightIn\":96},\"objects\":[{\"name\":\"Cashier Counter\",\"widthIn\":42,\"depthIn\":22,\"heightIn\":40,\"elevationIn\":0,\"xIn\":6,\"yIn\":10,\"rotation\":0,\"color\":\"#0F766E\",\"category\":\"Shop\"}]}\n```"
                    }
                  }]
                }
                """.trimIndent()
              }

            Response.Builder()
              .request(chain.request())
              .protocol(Protocol.HTTP_1_1)
              .code(200)
              .message("OK")
              .body(body.toResponseBody("application/json".toMediaType()))
              .build()
          }
          .build()

      val cfg =
        AiConfig(
          providerType = AiProviderType.OPENROUTER_FREE,
          baseUrl = AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
          modelId = "openrouter/free",
          customApiKey = "sk-or-v1-unit",
        )
      val proj = LayoutProject(id = "p3", name = "Shop", category = ProjectCategory.SHOP, room = defaultRoom)
      val res = AiClient.generateLayoutAdvice(cfg, "Make an efficient shop layout", proj, MeasurementUnit.FT_IN, mockClient, retryDelayMs = 0L)
      assertTrue(res.isSuccess)
      assertEquals(2, callCount)
      assertEquals(listOf(4096, 6144), seenMaxTokens)
      assertEquals(listOf(true, false), seenHasReasoning)
      assertEquals("Efficient Shop", res.getOrThrow().suggestedTitle)
      assertEquals(1, res.getOrThrow().suggestedObjects?.size)
    }

  @Test
  fun `openrouter auto-model recovers from HTTP 400 reasoning rejection and HTTP 200 embedded provider error`() =
    runBlocking {
      var attempt = 0
      val mockClient =
        OkHttpClient.Builder()
          .addInterceptor { chain ->
            attempt++
            val (code, body) =
              when (attempt) {
                1 -> 400 to """{"error":{"message":"Unknown parameter: reasoning","code":400}}"""
                2 -> 200 to """{"error":{"message":"Provider returned error","code":502}}"""
                else -> 200 to """{"choices":[{"message":{"role":"assistant","content":"Ready to help plan your shop."}}]}"""
              }
            Response.Builder()
              .request(chain.request())
              .protocol(Protocol.HTTP_1_1)
              .code(code)
              .message(if (code == 200) "OK" else "Error")
              .body(body.toResponseBody("application/json".toMediaType()))
              .build()
          }
          .build()

      val cfg =
        AiConfig(
          providerType = AiProviderType.OPENROUTER_FREE,
          baseUrl = AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
          modelId = "openrouter/auto",
          customApiKey = "sk-or-v1-unit",
        )
      val proj = LayoutProject(id = "p4", name = "Shop", category = ProjectCategory.SHOP, room = defaultRoom)
      val res = AiClient.generateLayoutAdvice(cfg, "Give tips", proj, MeasurementUnit.FT_IN, mockClient, retryDelayMs = 0L)
      assertTrue(res.isSuccess)
      assertEquals(3, attempt)
      assertEquals("Ready to help plan your shop.", res.getOrThrow().explanation)
    }
}
