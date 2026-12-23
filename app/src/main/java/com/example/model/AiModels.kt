package com.example.model

import java.util.UUID

enum class AiProviderType(
  val label: String,
  val shortLabel: String,
  val defaultBaseUrl: String,
  val defaultModel: String,
  val apiKeyHint: String,
  val docsHint: String,
) {
  NONE(
    label = "Offline (No AI)",
    shortLabel = "Offline",
    defaultBaseUrl = "",
    defaultModel = "",
    apiKeyHint = "",
    docsHint = "",
  ),
  GEMINI(
    label = "Google Gemini",
    shortLabel = "Gemini",
    defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
    defaultModel = "gemini-2.5-flash",
    apiKeyHint = "Gemini API Key (AIza...)",
    docsHint = "Get a free key at aistudio.google.com/apikey",
  ),
  CLAUDE(
    label = "Anthropic Claude",
    shortLabel = "Claude",
    defaultBaseUrl = "https://api.anthropic.com/v1/messages",
    defaultModel = "claude-sonnet-4-20250514",
    apiKeyHint = "Anthropic API Key (sk-ant-...)",
    docsHint = "Get a key at console.anthropic.com/settings/keys",
  ),
  OPENROUTER_FREE(
    label = "OpenRouter (Free / Key)",
    shortLabel = "OpenRouter",
    defaultBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
    defaultModel = "openrouter/free",
    apiKeyHint = "OpenRouter API Key (sk-or-v1-...)",
    docsHint = "Get a free key at openrouter.ai/keys",
  ),
  GROQ(
    label = "Groq",
    shortLabel = "Groq",
    defaultBaseUrl = "https://api.groq.com/openai/v1/chat/completions",
    defaultModel = "llama-3.3-70b-versatile",
    apiKeyHint = "Groq API Key (gsk_...)",
    docsHint = "Get a fast key at console.groq.com/keys",
  ),
  OPENAI(
    label = "OpenAI",
    shortLabel = "OpenAI",
    defaultBaseUrl = "https://api.openai.com/v1/chat/completions",
    defaultModel = "gpt-4o-mini",
    apiKeyHint = "OpenAI API Key (sk-...)",
    docsHint = "Get a key at platform.openai.com/api-keys",
  ),
  TOGETHER(
    label = "Together AI",
    shortLabel = "Together",
    defaultBaseUrl = "https://api.together.xyz/v1/chat/completions",
    defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
    apiKeyHint = "Together API Key",
    docsHint = "Get a key at api.together.ai/settings/api-keys",
  ),
  CUSTOM(
    label = "Custom / Local",
    shortLabel = "Custom",
    defaultBaseUrl = "http://10.0.2.2:11434/v1/chat/completions",
    defaultModel = "",
    apiKeyHint = "API Key (optional for local)",
    docsHint = "Ollama, LM Studio, or any OpenAI-compatible /v1/chat/completions server",
  );

  val presetModels: List<Pair<String, String>>
    get() =
      when (this) {
        GEMINI ->
          listOf(
            "gemini-2.5-flash" to "Gemini 2.5 Flash (Fast & Smart)",
            "gemini-2.5-pro" to "Gemini 2.5 Pro (Best Spatial)",
            "gemini-2.0-flash" to "Gemini 2.0 Flash",
          )
        CLAUDE ->
          listOf(
            "claude-sonnet-4-20250514" to "Claude Sonnet 4 (Recommended)",
            "claude-3-7-sonnet-20250219" to "Claude 3.7 Sonnet",
            "claude-3-5-haiku-20241022" to "Claude 3.5 Haiku (Fast)",
          )
        OPENROUTER_FREE -> OpenRouterFreeCatalog.freeModels
        GROQ ->
          listOf(
            "llama-3.3-70b-versatile" to "Llama 3.3 70B",
            "qwen/qwen3-32b" to "Qwen 3 32B",
          )
        OPENAI ->
          listOf(
            "gpt-4o-mini" to "GPT-4o mini (Fast)",
            "gpt-4o" to "GPT-4o (High Quality)",
            "o4-mini" to "o4-mini (Reasoning)",
          )
        TOGETHER ->
          listOf(
            "meta-llama/Llama-3.3-70B-Instruct-Turbo" to "Llama 3.3 70B Turbo",
            "Qwen/Qwen2.5-72B-Instruct-Turbo" to "Qwen 2.5 72B Turbo",
          )
        CUSTOM, NONE -> emptyList()
      }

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

enum class AiApplyMode {
  REPLACE,
  ADD,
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

data class AiProfile(
  val id: String = UUID.randomUUID().toString(),
  val displayName: String = "",
  val providerType: AiProviderType = AiProviderType.GEMINI,
  val baseUrl: String = providerType.defaultBaseUrl,
  val modelId: String = providerType.defaultModel,
  val customApiKey: String = "",
  val lastTestOk: Boolean? = null,
  val lastTestNote: String = "",
) {
  fun effectiveLabel(): String {
    if (displayName.isNotBlank()) return displayName.trim()
    val shortModel = modelId.substringAfterLast('/').ifBlank { "default" }
    return "${providerType.shortLabel} · $shortModel"
  }

  fun toAiConfig(): AiConfig =
    AiConfig(
      providerType = providerType,
      baseUrl = baseUrl,
      modelId = modelId,
      customApiKey = customApiKey,
    )

  fun hasUsableKey(): Boolean = toAiConfig().hasUsableKey()

  companion object {
    fun fromAiConfig(config: AiConfig, displayName: String = "", id: String = UUID.randomUUID().toString()): AiProfile =
      AiProfile(
        id = id,
        displayName = displayName,
        providerType = config.providerType,
        baseUrl = config.baseUrl,
        modelId = config.modelId,
        customApiKey = config.customApiKey,
      )
  }
}

data class AiChatMessage(
  val id: String = UUID.randomUUID().toString(),
  val isUser: Boolean,
  val text: String,
  val suggestedObjects: List<LayoutObject>? = null,
  val suggestedRoom: RoomConfig? = null,
  val suggestedTitle: String? = null,
  val isError: Boolean = false,
  val providerLabel: String? = null,
  val applyMode: AiApplyMode = AiApplyMode.REPLACE,
  val layoutHealthNote: String? = null,
)

data class AiLayoutResponse(
  val explanation: String,
  val suggestedObjects: List<LayoutObject>?,
  val suggestedRoom: RoomConfig?,
  val suggestedTitle: String?,
  val applyMode: AiApplyMode = AiApplyMode.REPLACE,
  val layoutHealthNote: String? = null,
)
