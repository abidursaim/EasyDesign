package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiClient
import com.example.data.LayoutStorage
import com.example.model.AiConfig
import com.example.model.AiProviderType
import com.example.model.ClearanceMode
import com.example.model.EasyDesignState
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V15FeaturesTest {

  @Test
  fun `clearance modes exclude TO_OTHERS and preserve expected order`() {
    assertEquals(
      listOf(
        ClearanceMode.OFF,
        ClearanceMode.SELECTED,
        ClearanceMode.TO_WALLS,
        ClearanceMode.ALL_GAPS,
      ),
      ClearanceMode.entries,
    )
    assertFalse(ClearanceMode.entries.any { it.name == "TO_OTHERS" })
  }

  @Test
  fun `storage persists showFloatingAiButton and tracks ai suggestion count`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE).edit().clear().commit()
    val storage = LayoutStorage(app)

    val hiddenJson = storage.serializeToJson(EasyDesignState(showFloatingAiButton = false), includeUiPrefs = true)
    assertFalse(storage.parseJson(hiddenJson).showFloatingAiButton)

    val shownJson = storage.serializeToJson(EasyDesignState(showFloatingAiButton = true), includeUiPrefs = true)
    assertTrue(storage.parseJson(shownJson).showFloatingAiButton)

    assertEquals(0, storage.getAiSuggestShownCount())
    assertEquals(1, storage.incrementAiSuggestShownCount())
    assertEquals(2, storage.incrementAiSuggestShownCount())
    storage.resetAiSuggestShownCount()
    assertEquals(0, storage.getAiSuggestShownCount())
  }

  @Test
  fun `viewmodel suggests AI twice on fresh install then hides after two dismissals or config`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("easydesign_layout_storage", Context.MODE_PRIVATE).edit().clear().commit()

    val vm1 = EasyDesignViewModel(app)
    assertTrue("Fresh install should suggest optional AI", vm1.shouldShowAiSuggestion.value)
    vm1.dismissAiSuggestion()
    assertFalse(vm1.shouldShowAiSuggestion.value)
    assertEquals(1, LayoutStorage(app).getAiSuggestShownCount())

    // Second launch still suggests once more (total shown < 2)
    val vm2 = EasyDesignViewModel(app)
    assertTrue("Second launch should still suggest optional AI", vm2.shouldShowAiSuggestion.value)
    vm2.dismissAiSuggestion()
    assertFalse(vm2.shouldShowAiSuggestion.value)
    assertEquals(2, LayoutStorage(app).getAiSuggestShownCount())

    // Third launch no longer nags after 2 dismissals
    val vm3 = EasyDesignViewModel(app)
    assertFalse("Third launch should stop suggesting AI after 2 times", vm3.shouldShowAiSuggestion.value)

    // Configuring AI hides suggestion and restores floating AI bubble visibility
    vm3.setShowFloatingAiButton(false)
    assertFalse(vm3.state.value.showFloatingAiButton)
    vm3.updateAiConfig(
      AiConfig(
        providerType = AiProviderType.OPENROUTER_FREE,
        baseUrl = AiProviderType.OPENROUTER_FREE.defaultBaseUrl,
        modelId = "openrouter/free",
        customApiKey = "sk-or-v1-test",
      )
    )
    assertFalse(vm3.shouldShowAiSuggestion.value)
    assertTrue(vm3.state.value.showFloatingAiButton)
  }

  @Test
  fun `ai client reports realtime progress stages via onProgress callback`() = runBlocking {
    val stages = mutableListOf<String>()
    val mockClient =
      OkHttpClient.Builder()
        .addInterceptor { chain ->
          val body =
            """{"choices":[{"message":{"role":"assistant","content":"Need your room dimensions first."}}]}"""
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
    val project =
      LayoutProject(
        id = "p-progress",
        name = "Studio",
        category = ProjectCategory.ROOM,
        room = RoomConfig(100, 120, 96),
      )

    val res =
      AiClient.generateLayoutAdvice(
        config = cfg,
        userPrompt = "Arrange my room",
        project = project,
        unit = MeasurementUnit.FT_IN,
        httpClient = mockClient,
        onProgress = { stage -> stages.add(stage) },
      )
    assertTrue(res.isSuccess)
    assertTrue("Expected at least 2 progress stages, got $stages", stages.size >= 2)
  }
}
