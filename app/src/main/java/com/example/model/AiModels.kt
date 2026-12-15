package com.example.model

import com.example.BuildConfig
import java.util.UUID

enum class AiProviderType(
  val label: String,
  val defaultBaseUrl: String,
  val defaultModel: String,
) {
  BUILTIN_FREE(
    label = "Built-in Free AI",
    defaultBaseUrl = "firebase://ai-logic",
    defaultModel = "gemini-4-hydrogen",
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
    label = "Custom Provider",
    defaultBaseUrl = "https://api.example.com/v1/chat/completions",
    defaultModel = "",
  ),
}

object OpenRouterFreeCatalog {
  val freeModels = listOf(
    "openrouter/free" to "OpenRouter Free Auto-Router (Default)",
    "google/gemma-4-31b-it:free" to "Gemma 4 31B (Free)",
    "google/gemma-4-26b-a4b-it:free" to "Gemma 4 26B A4B (Free)",
    "nvidia/nemotron-3-ultra-550b-a55b:free" to "Nemotron 3 Ultra (Free)",
    "z-ai/glm-5.3:free" to "GLM 5.3 (Free)",
  )
}

data class AiConfig(
  val providerType: AiProviderType = AiProviderType.BUILTIN_FREE,
  val baseUrl: String = AiProviderType.BUILTIN_FREE.defaultBaseUrl,
  val modelId: String = AiProviderType.BUILTIN_FREE.defaultModel,
  val customApiKey: String = "",
) {
  fun effectiveApiKey(): String {
    val trimmed = customApiKey.trim()
    if (trimmed.isNotEmpty()) return trimmed
    if (providerType == AiProviderType.OPENROUTER_FREE) {
      val envKey = BuildConfig.OPENROUTER_API_KEY.trim()
      if (envKey.isNotEmpty() && envKey != "MY_OPENROUTER_API_KEY") {
        return envKey
      }
    }
    return ""
  }

  fun hasUsableKey(): Boolean =
    providerType == AiProviderType.BUILTIN_FREE || effectiveApiKey().isNotEmpty()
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
