package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiConfig
import com.example.model.AiProfile
import com.example.model.AiProviderType
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.VermilionAccent
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiProviderSettingsTab(
  aiConfig: AiConfig,
  savedProfiles: List<AiProfile>,
  activeProfileId: String?,
  preselectedProvider: AiProviderType?,
  freeModels: List<Pair<String, String>>,
  isLoading: Boolean,
  testStatus: String?,
  onSwitchProfile: (String) -> Unit,
  onSwitchOffline: () -> Unit,
  onSaveProfile: (AiProfile, Boolean) -> Unit,
  onDeleteProfile: (String) -> Unit,
  onTestProfile: (AiProfile) -> Unit,
  onRemoveAllProviders: () -> Unit,
  onRefreshFreeModels: () -> Unit,
  onSavedNavigateToPrompt: () -> Unit,
  onOpenManualTab: () -> Unit,
) {
  var editingId by remember { mutableStateOf<String?>(null) }
  var provider by remember(preselectedProvider) {
    mutableStateOf(
      preselectedProvider
        ?: if (aiConfig.isProviderSelected()) aiConfig.providerType else AiProviderType.GEMINI
    )
  }
  var displayName by remember { mutableStateOf("") }
  var baseUrl by remember(preselectedProvider) {
    mutableStateOf(
      preselectedProvider?.defaultBaseUrl ?: provider.defaultBaseUrl
    )
  }
  var modelId by remember(preselectedProvider) {
    mutableStateOf(
      preselectedProvider?.defaultModel ?: provider.defaultModel
    )
  }
  // Never display a previously saved API key back inside the text field
  var apiKey by remember { mutableStateOf("") }
  var showKey by remember { mutableStateOf(false) }

  val editingProfile = remember(editingId, savedProfiles) {
    savedProfiles.firstOrNull { it.id == editingId }
  }
  val hasStoredKeyForEditing = editingProfile?.customApiKey?.isNotEmpty() == true

  fun startNewProfile(nextProvider: AiProviderType) {
    editingId = null
    provider = nextProvider
    displayName = ""
    baseUrl = nextProvider.defaultBaseUrl
    modelId = nextProvider.defaultModel
    apiKey = ""
  }

  fun startEditing(profile: AiProfile) {
    editingId = profile.id
    provider = profile.providerType
    displayName = profile.displayName
    baseUrl = profile.baseUrl
    modelId = profile.modelId
    apiKey = ""
  }

  fun buildDraftProfile(): AiProfile {
    val targetId = editingId ?: UUID.randomUUID().toString()
    val resolvedKey = apiKey.trim().ifEmpty { editingProfile?.customApiKey.orEmpty() }
    return AiProfile(
      id = targetId,
      displayName = displayName.trim(),
      providerType = provider,
      baseUrl = baseUrl.trim().ifBlank { provider.defaultBaseUrl },
      modelId = modelId.trim().ifBlank { provider.defaultModel },
      customApiKey = resolvedKey,
      lastTestOk = editingProfile?.takeIf { it.modelId == modelId.trim() && it.baseUrl == baseUrl.trim() }?.lastTestOk,
      lastTestNote = editingProfile?.takeIf { it.modelId == modelId.trim() && it.baseUrl == baseUrl.trim() }?.lastTestNote.orEmpty(),
    )
  }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (savedProfiles.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          "My Saved AIs (${savedProfiles.size})",
          style = MaterialTheme.typography.titleSmall,
        )
        if (activeProfileId != null) {
          OutlinedButton(
            onClick = onSwitchOffline,
            shape = RoundedCornerShape(50),
            modifier = Modifier.heightIn(min = 48.dp).testTag("ai_pause_offline_button"),
          ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Use Offline", style = MaterialTheme.typography.labelSmall)
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        savedProfiles.forEach { profile ->
          val isActive = profile.id == activeProfileId
          SavedAiProfileCard(
            profile = profile,
            isActive = isActive,
            isLoading = isLoading,
            onUse = { onSwitchProfile(profile.id) },
            onTest = { onTestProfile(profile) },
            onEdit = { startEditing(profile) },
            onDelete = {
              if (editingId == profile.id) startNewProfile(AiProviderType.GEMINI)
              onDeleteProfile(profile.id)
            },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        if (editingProfile != null) "Edit ${editingProfile.effectiveLabel()}" else "Add AI Provider",
        style = MaterialTheme.typography.titleSmall,
      )
      if (editingProfile != null) {
        OutlinedButton(
          onClick = { startNewProfile(AiProviderType.GEMINI) },
          shape = RoundedCornerShape(50),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("New AI", style = MaterialTheme.typography.labelSmall)
        }
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      AiProviderType.selectableProviders().forEach { p ->
        FilterChip(
          selected = provider == p,
          onClick = {
            provider = p
            baseUrl = p.defaultBaseUrl
            if (p.defaultModel.isNotEmpty()) modelId = p.defaultModel
          },
          label = { Text(p.shortLabel) },
          modifier = Modifier.heightIn(min = 48.dp).testTag("ai_provider_${p.name.lowercase()}"),
        )
      }
    }

    if (provider.docsHint.isNotBlank()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = ClearanceGreen.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ClearanceGreen.copy(alpha = 0.30f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            provider.label,
            style = MaterialTheme.typography.labelLarge,
            color = ClearanceGreen,
          )
          Text(
            provider.docsHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    val presetModels =
      if (provider == AiProviderType.OPENROUTER_FREE) freeModels else provider.presetModels
    if (presetModels.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          if (provider == AiProviderType.OPENROUTER_FREE) "Free OpenRouter Models" else "Recommended Models",
          style = MaterialTheme.typography.labelMedium,
        )
        if (provider == AiProviderType.OPENROUTER_FREE) {
          OutlinedButton(
            onClick = onRefreshFreeModels,
            enabled = !isLoading,
            shape = RoundedCornerShape(50),
            modifier = Modifier.heightIn(min = 48.dp).testTag("ai_refresh_free_models"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Sync Live List", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        presetModels.forEach { (id, label) ->
          FilterChip(
            selected = modelId == id,
            onClick = { modelId = id },
            label = { Text(label) },
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }
    }

    OutlinedTextField(
      value = displayName,
      onValueChange = { displayName = it },
      label = { Text("Nickname (optional, e.g. Work Gemini)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("ai_profile_name_input"),
    )

    OutlinedTextField(
      value = modelId,
      onValueChange = { modelId = it },
      label = { Text("Model ID") },
      placeholder = { Text(provider.defaultModel.ifBlank { "Enter model ID" }) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("ai_model_input"),
    )

    OutlinedTextField(
      value = apiKey,
      onValueChange = { apiKey = it },
      label = { Text(provider.apiKeyHint.ifBlank { "${provider.label} API Key" }) },
      placeholder = {
        if (hasStoredKeyForEditing) {
          Text("Key saved locally — paste new to replace")
        }
      },
      singleLine = true,
      visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
      trailingIcon = {
        IconButton(onClick = { showKey = !showKey }) {
          Icon(
            if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = "Toggle key visibility",
          )
        }
      },
      modifier = Modifier.fillMaxWidth().testTag("ai_api_key_input"),
    )

    if (hasStoredKeyForEditing) {
      Text(
        "API key stored privately on device. Input clears automatically after saving.",
        style = MaterialTheme.typography.bodySmall,
        color = ClearanceGreen,
        modifier = Modifier.testTag("ai_key_saved_hint"),
      )
    }

    OutlinedTextField(
      value = baseUrl,
      onValueChange = { baseUrl = it },
      label = {
        Text(
          when (provider) {
            AiProviderType.GEMINI -> "Gemini API Base URL"
            AiProviderType.CLAUDE -> "Claude Messages Endpoint URL"
            else -> "Chat Completions Endpoint URL"
          }
        )
      },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("ai_base_url_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = {
          val draft = buildDraftProfile()
          onSaveProfile(draft, true)
          apiKey = ""
          editingId = null
          displayName = ""
          onSavedNavigateToPrompt()
        },
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_save_config_button"),
      ) {
        Text(if (editingProfile != null) "Update & Use" else "Save & Use")
      }
      OutlinedButton(
        onClick = {
          val draft = buildDraftProfile()
          onSaveProfile(draft, true)
          apiKey = ""
          editingId = draft.id
          onTestProfile(draft)
        },
        enabled = !isLoading,
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_test_connection_button"),
      ) {
        Text(if (isLoading) "Testing..." else "Save & Test")
      }
    }

    testStatus?.let { status ->
      val isOk = status.startsWith("OK:")
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = (if (isOk) ClearanceGreen else ClearanceRed).copy(alpha = 0.12f),
        border = BorderStroke(1.dp, (if (isOk) ClearanceGreen else ClearanceRed).copy(alpha = 0.4f)),
      ) {
        Text(
          status,
          style = MaterialTheme.typography.bodySmall,
          color = if (isOk) ClearanceGreen else ClearanceRed,
          modifier = Modifier.fillMaxWidth().padding(10.dp),
        )
      }
    }

    if (savedProfiles.isNotEmpty()) {
      OutlinedButton(
        onClick = {
          apiKey = ""
          editingId = null
          onRemoveAllProviders()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_remove_provider_button"),
      ) {
        Icon(
          Icons.Default.DeleteOutline,
          contentDescription = null,
          tint = ClearanceRed,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Delete All Saved AIs & Keys", color = ClearanceRed)
      }
    }

    OutlinedButton(
      onClick = onOpenManualTab,
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
      Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Read Full Provider & API Key Manual")
    }
  }
}

@Composable
private fun SavedAiProfileCard(
  profile: AiProfile,
  isActive: Boolean,
  isLoading: Boolean,
  onUse: () -> Unit,
  onTest: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color =
      if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border =
      BorderStroke(
        width = if (isActive) 1.5.dp else 1.dp,
        color = if (isActive) VermilionAccent else MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth().testTag("saved_ai_card_${profile.id}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (isActive) {
              Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Active AI",
                tint = ClearanceGreen,
                modifier = Modifier.size(16.dp),
              )
            }
            Text(
              profile.effectiveLabel(),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            "${profile.providerType.label} · ${profile.modelId.ifBlank { "default" }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (profile.customApiKey.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = ClearanceGreen.copy(alpha = 0.14f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.Lock, contentDescription = null, tint = ClearanceGreen, modifier = Modifier.size(12.dp))
              Text("Key", style = MaterialTheme.typography.labelSmall, color = ClearanceGreen)
            }
          }
        }
      }

      if (profile.lastTestOk != null) {
        Text(
          (if (profile.lastTestOk) "Last test OK" else "Last test failed") +
            if (profile.lastTestNote.isNotBlank()) " · ${profile.lastTestNote}" else "",
          style = MaterialTheme.typography.labelSmall,
          color = if (profile.lastTestOk) ClearanceGreen else ClearanceRed,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (isActive) {
          Button(
            onClick = {},
            enabled = false,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(disabledContainerColor = ClearanceGreen.copy(alpha = 0.2f)),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Active", color = ClearanceGreen)
          }
        } else {
          Button(
            onClick = onUse,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
            modifier = Modifier.heightIn(min = 48.dp).testTag("use_ai_button_${profile.id}"),
          ) {
            Text("Use", color = Color.White)
          }
        }
        OutlinedButton(
          onClick = onTest,
          enabled = !isLoading,
          shape = RoundedCornerShape(50),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text("Test")
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_ai_button_${profile.id}")) {
          Icon(Icons.Default.Edit, contentDescription = "Edit ${profile.effectiveLabel()}", modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_ai_button_${profile.id}")) {
          Icon(
            Icons.Default.DeleteOutline,
            contentDescription = "Delete ${profile.effectiveLabel()}",
            tint = ClearanceRed,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun AiManualTab(
  onOpenProviderTab: () -> Unit,
  onSelectPreset: (AiProviderType) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ManualCard(
      title = "1. 100% Offline-First & Multi-AI Switching",
      body = """
        EasyDesign ships with zero bundled API keys or remote trackers:
        • Every 2D/3D design, clearance, Price Shortlist, CAD export, and encrypted backup tool works offline.
        • Add multiple AI providers (Gemini, Claude, OpenRouter, Groq, OpenAI, Together, or local Ollama) and switch between them anytime from the Architect tab.
      """.trimIndent(),
    )

    ManualCard(
      title = "2. Google Gemini API (Recommended)",
      body = """
        Native Gemini REST API support with x-goog-api-key header (key is never placed in URL):
        • Create a key at aistudio.google.com/apikey (AIza...).
        • Endpoint: https://generativelanguage.googleapis.com/v1beta
        • Best models: gemini-2.5-flash (fast), gemini-2.5-pro (complex layouts), gemini-2.0-flash.
      """.trimIndent(),
    )

    ManualCard(
      title = "3. Anthropic Claude API",
      body = """
        Native Claude Messages API support with x-api-key & anthropic-version headers:
        • Create a key at console.anthropic.com/settings/keys (sk-ant-...).
        • Endpoint: https://api.anthropic.com/v1/messages
        • Best models: claude-sonnet-4-20250514, claude-3-7-sonnet-20250219, claude-3-5-haiku-20241022.
      """.trimIndent(),
    )

    ManualCard(
      title = "4. OpenRouter Free, Groq, OpenAI, Together & Ollama",
      body = """
        • OpenRouter: https://openrouter.ai/api/v1/chat/completions (openrouter/free or Sync Live List)
        • Groq: https://api.groq.com/openai/v1/chat/completions (llama-3.3-70b-versatile)
        • OpenAI: https://api.openai.com/v1/chat/completions (gpt-4o-mini)
        • Together AI: https://api.together.xyz/v1/chat/completions
        • Local Ollama / LM Studio: http://10.0.2.2:11434/v1/chat/completions (no key needed)
        Tap any preset below to pre-fill URL & model:
      """.trimIndent(),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      AiProviderType.selectableProviders().forEach { preset ->
        OutlinedButton(
          onClick = { onSelectPreset(preset) },
          shape = RoundedCornerShape(50),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text("Use ${preset.shortLabel}")
        }
      }
    }

    ManualCard(
      title = "5. Security, Storage & Common HTTP Errors",
      body = """
        • API keys are saved only in private on-device storage, never included in workspace backups, and cleared when you delete a profile.
        • HTTP 401/403: Key is invalid, restricted, or revoked.
        • HTTP 402: Switch to a :free model or add provider credits.
        • HTTP 404: Verify endpoint URL and exact Model ID.
        • HTTP 429/529: Rate limit or busy — wait a few seconds or switch to another saved AI.
      """.trimIndent(),
    )

    Button(
      onClick = onOpenProviderTab,
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
      Text("Add / Manage Saved AIs")
    }
  }
}

@Composable
private fun ManualCard(title: String, body: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
