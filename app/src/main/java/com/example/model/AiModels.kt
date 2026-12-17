package com.example.model

import java.util.UUID

enum class AiProviderType(
  val label: String,
  val defaultBaseUrl: String,
  val defaultModel: String,
) {
  NONE(
    label = "Offline (No AI)",
    defaultBaseUrl = "",
    defaultModel = "",
  ),
  OPENROUTER_FREE(
    label = "OpenRouter (Free / Key)",
    defaultBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
    defaultModel = "openrouter/free",
  ),
  GROQ(
    label = "Groq",
    defaultBaseUrl = "https://api.groq.com/openai/v1/chat/completions",
    defaultModel = "llama-3.3-70b-versatile",
  ),
  OPENAI(
    label = "OpenAI",
    defaultBaseUrl = "https://api.openai.com/v1/chat/completions",
    defaultModel = "gpt-4o-mini",
  ),
  TOGETHER(
    label = "Together AI",
    defaultBaseUrl = "https://api.together.xyz/v1/chat/completions",
    defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
  ),
  CUSTOM(
    label = "Custom / Local",
    defaultBaseUrl = "http://10.0.2.2:11434/v1/chat/completions",
    defaultModel = "",
  );

  companion object {
    fun selectableProviders(): List<AiProviderType> =
      entries.filter { it != NONE }
  }
}

object OpenRouterFreeCatalog {
  val freeModels = listOf(
    "openrouter/free" to "OpenRouter Free Auto-Router (Recommended)",
    "google/gemma-4-31b-it:free" to "Gemma 4 31B (Free)",
    "google/gemma-4-26b-a4b-it:free" to "Gemma 4 26B A4B (Free)",
    "nvidia/nemotron-3-ultra-550b-a55b:free" to "Nemotron 3 Ultra (Free)",
    "nvidia/nemotron-3.5-super-vl:free" to "Nemotron 3.5 Super VL (Free)",
    "z-ai/glm-5.3:free" to "GLM 5.3 (Free)",
    "liquid/lfm-3-1.7b:free" to "LFM3 1.7B (Free)",
  )
}

data class AiConfig(
  val providerType: AiProviderType = AiProviderType.NONE,
  val baseUrl: String = AiProviderType.NONE.defaultBaseUrl,
  val modelId: String = AiProviderType.NONE.defaultModel,
  val customApiKey: String = "",
) {
  fun isProviderSelected(): Boolean = providerType != AiProviderType.NONE

  fun isLocalEndpoint(): Boolean {
    val lower = baseUrl.trim().lowercase()
    return lower.contains("localhost") || lower.contains("127.0.0.1") || lower.contains("10.0.2.2")
  }

  fun effectiveApiKey(): String = customApiKey.trim()

  fun hasUsableKey(): Boolean =
    isProviderSelected() && (effectiveApiKey().isNotEmpty() || isLocalEndpoint())

  fun isReady(): Boolean =
    isProviderSelected() &&
      baseUrl.trim().let { it.startsWith("https://") || it.startsWith("http://") } &&
      modelId.trim().isNotEmpty() &&
      hasUsableKey()
}

data class AiChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val isUser: Boolean,
  val text: String,
  val suggestedObjects: List<LayoutObject>? = null,
  val suggestedRoom: RoomConfig? = null,
  val suggestedTitle: String? = null,
  val isError: Boolean = false,
)

data class AiLayoutResponse(
  val explanation: String,
  val suggestedObjects: List<LayoutObject>?,
  val suggestedRoom: RoomConfig?,
  val suggestedTitle: String?,
)
