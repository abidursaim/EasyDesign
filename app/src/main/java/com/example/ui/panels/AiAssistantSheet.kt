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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AiChatMessage
import com.example.model.AiConfig
import com.example.model.AiProviderType
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.VermilionAccent

@Composable
fun AiAssistantSheetContent(
  activeProject: LayoutProject?,
  aiConfig: AiConfig,
  freeModels: List<Pair<String, String>>,
  messages: List<AiChatMessage>,
  isLoading: Boolean,
  testStatus: String?,
  onUpdateConfig: (AiConfig) -> Unit,
  onRemoveProvider: () -> Unit,
  onTestConnection: () -> Unit,
  onRefreshFreeModels: () -> Unit,
  onSendPrompt: (String) -> Unit,
  onClearChat: () -> Unit,
  onApplyToActive: (List<LayoutObject>, RoomConfig?) -> Unit,
  onCreateNewProject: (String?, ProjectCategory, List<LayoutObject>, RoomConfig?) -> Unit,
  onClose: () -> Unit,
  initialTab: Int = 0,
  aiLiveStatus: String? = null,
  aiLiveElapsedSec: Int = 0,
  showFloatingAiButton: Boolean = true,
  onToggleFloatingAiButton: (Boolean) -> Unit = {},
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

  Column(modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp, max = 650.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Default.AutoAwesome,
          contentDescription = null,
          tint = VermilionAccent,
          modifier = Modifier.size(20.dp),
        )
        Text("AI Space Architect", style = MaterialTheme.typography.titleMedium)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (messages.isNotEmpty() && selectedTab == 0) {
          IconButton(onClick = onClearChat) {
            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear AI chat", modifier = Modifier.size(20.dp))
          }
        }
        IconButton(onClick = onClose, modifier = Modifier.testTag("ai_close_button")) {
          Icon(Icons.Default.Close, contentDescription = "Close AI", modifier = Modifier.size(20.dp))
        }
      }
    }

    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Architect") },
        modifier = Modifier.testTag("ai_tab_chat"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = {
          Text(if (aiConfig.isProviderSelected()) "Provider & Key" else "Add Provider")
        },
        modifier = Modifier.testTag("ai_tab_provider"),
      )
      Tab(
        selected = selectedTab == 2,
        onClick = { selectedTab = 2 },
        text = { Text("Setup Manual") },
        modifier = Modifier.testTag("ai_tab_manual"),
      )
    }

    when (selectedTab) {
      0 ->
        AiChatTab(
          activeProject = activeProject,
          aiConfig = aiConfig,
          messages = messages,
          isLoading = isLoading,
          aiLiveStatus = aiLiveStatus,
          aiLiveElapsedSec = aiLiveElapsedSec,
          showFloatingAiButton = showFloatingAiButton,
          onToggleFloatingAiButton = onToggleFloatingAiButton,
          onSendPrompt = onSendPrompt,
          onOpenProviderTab = { selectedTab = 1 },
          onOpenManualTab = { selectedTab = 2 },
          onApplyToActive = onApplyToActive,
          onCreateNewProject = onCreateNewProject,
        )
      1 ->
        AiProviderSettingsTab(
          aiConfig = aiConfig,
          freeModels = freeModels,
          isLoading = isLoading,
          testStatus = testStatus,
          onUpdateConfig = onUpdateConfig,
          onSavedNavigateToPrompt = { selectedTab = 0 },
          onRemoveProvider = onRemoveProvider,
          onTestConnection = onTestConnection,
          onRefreshFreeModels = onRefreshFreeModels,
          onOpenManualTab = { selectedTab = 2 },
        )
      else ->
        AiManualTab(
          onOpenProviderTab = { selectedTab = 1 },
          onSelectPreset = { provider ->
            onUpdateConfig(
              aiConfig.copy(
                providerType = provider,
                baseUrl = provider.defaultBaseUrl,
                modelId = provider.defaultModel,
              )
            )
            selectedTab = 1
          },
        )
    }
  }
}

@Composable
private fun AiChatTab(
  activeProject: LayoutProject?,
  aiConfig: AiConfig,
  messages: List<AiChatMessage>,
  isLoading: Boolean,
  aiLiveStatus: String?,
  aiLiveElapsedSec: Int,
  showFloatingAiButton: Boolean,
  onToggleFloatingAiButton: (Boolean) -> Unit,
  onSendPrompt: (String) -> Unit,
  onOpenProviderTab: () -> Unit,
  onOpenManualTab: () -> Unit,
  onApplyToActive: (List<LayoutObject>, RoomConfig?) -> Unit,
  onCreateNewProject: (String?, ProjectCategory, List<LayoutObject>, RoomConfig?) -> Unit,
) {
  var promptText by remember { mutableStateOf("") }
  val isProviderSelected = aiConfig.isProviderSelected()
  val hasUsableConfig = aiConfig.hasUsableKey()

  if (!isProviderSelected) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Default.CloudOff,
              contentDescription = null,
              tint = ClearanceGreen,
              modifier = Modifier.size(22.dp),
            )
            Text(
              "Privacy-First · No AI Key Bundled",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Text(
            "EasyDesign works 100% offline with zero accounts, zero bundled APIs, zero trackers, and zero remote credentials. All 2D/3D drafting, Space View clearances, Price Shortlist, PNG/PDF & CAD exports stay private on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            "Want optional AI room planning? Add OpenRouter (supports free :free models with your own free key) or another OpenAI-compatible provider.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Button(
        onClick = onOpenProviderTab,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_add_provider_button"),
      ) {
        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Add AI Provider (OpenRouter / Custom)", color = Color.White)
      }

      OutlinedButton(
        onClick = onOpenManualTab,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_open_manual_button"),
      ) {
        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("View OpenRouter & Provider Guide")
      }
    }
    return
  }

  Column(
    modifier = Modifier.fillMaxWidth().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Active provider status pill
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        onClick = onOpenProviderTab,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            Icons.Default.Key,
            contentDescription = null,
            tint = if (hasUsableConfig) ClearanceGreen else VermilionAccent,
            modifier = Modifier.size(14.dp),
          )
          Text(
            "${aiConfig.providerType.label} · ${aiConfig.modelId.ifBlank { "No model" }}",
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
      if (!hasUsableConfig) {
        OutlinedButton(onClick = onOpenManualTab, shape = RoundedCornerShape(8.dp)) {
          Text("Key Guide", style = MaterialTheme.typography.labelSmall)
        }
      } else {
        FilterChip(
          selected = showFloatingAiButton,
          onClick = { onToggleFloatingAiButton(!showFloatingAiButton) },
          label = { Text(if (showFloatingAiButton) "Bubble On" else "Show Bubble", style = MaterialTheme.typography.labelSmall) },
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.testTag("toggle_floating_ai_chip"),
        )
      }
    }

    if (!hasUsableConfig) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = VermilionAccent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            "Paste your ${aiConfig.providerType.label} API key in Provider & Key to start chatting.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(8.dp))
          OutlinedButton(onClick = onOpenProviderTab, shape = RoundedCornerShape(50)) {
            Text("Add Key")
          }
        }
      }
    }

    // Quick Prompt Chips
    val suggestions = listOf(
      "Design an efficient shop layout with 30\" walkway clearance",
      "Optimize current layout & fix tight gaps",
      "Critique furniture placement and door swing clearance",
      "Generate a cozy bedroom & study layout",
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      suggestions.forEach { s ->
        Surface(
          onClick = { promptText = s },
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(
            s,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Chat Transcript
    val chatScrollState = rememberScrollState()
    LaunchedEffect(messages.size, isLoading) {
      chatScrollState.animateScrollTo(chatScrollState.maxValue)
    }

    Column(
      modifier = Modifier.weight(1f, fill = false).heightIn(min = 140.dp, max = 300.dp).verticalScroll(chatScrollState),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (messages.isEmpty() && !isLoading) {
        Text(
          if (activeProject != null) {
            "Target space: ${activeProject.name} (${activeProject.objects.size} objects). Ask AI to generate, rearrange, or audit clearances."
          } else {
            "New Space Mode: Describe your shop, bedroom, house, or office and AI will generate your first project layout."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 12.dp),
        )
      }
      messages.forEach { msg ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color =
            when {
              msg.isError -> ClearanceRed.copy(alpha = 0.10f)
              msg.isUser -> MaterialTheme.colorScheme.primaryContainer
              else -> MaterialTheme.colorScheme.surfaceVariant
            },
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              if (msg.isUser) "You" else aiConfig.providerType.label,
              style = MaterialTheme.typography.labelSmall,
              color = if (msg.isError) ClearanceRed else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(msg.text, style = MaterialTheme.typography.bodySmall)
            val items = msg.suggestedObjects
            if (!items.isNullOrEmpty()) {
              HorizontalDivider()
              Text(
                "Suggested Plan: ${items.size} items (${items.joinToString { it.name }})",
                style = MaterialTheme.typography.labelSmall,
                color = ClearanceGreen,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeProject != null) {
                  Button(
                    onClick = { onApplyToActive(items, msg.suggestedRoom) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
                  ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Apply to Room", color = Color.White)
                  }
                  OutlinedButton(
                    onClick = {
                      onCreateNewProject(
                        msg.suggestedTitle,
                        activeProject.category,
                        items,
                        msg.suggestedRoom,
                      )
                    },
                    shape = RoundedCornerShape(50),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Project")
                  }
                } else {
                  Button(
                    onClick = {
                      onCreateNewProject(
                        msg.suggestedTitle,
                        ProjectCategory.ROOM,
                        items,
                        msg.suggestedRoom,
                      )
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Create & Open Project", color = Color.White)
                  }
                }
              }
            }
          }
        }
      }
      if (isLoading) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VermilionAccent)
            Column {
              Text(
                aiLiveStatus?.ifBlank { "Working with ${aiConfig.providerType.label}..." }
                  ?: "Working with ${aiConfig.providerType.label}...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                "Elapsed ${aiLiveElapsedSec}s · Real-time status",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Prompt Input Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = promptText,
        onValueChange = { promptText = it },
        placeholder = { Text("Ask AI to plan or optimize...") },
        maxLines = 2,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions =
          KeyboardActions(
            onSend = {
              if (promptText.isNotBlank() && !isLoading) {
                onSendPrompt(promptText)
                promptText = ""
              }
            }
          ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
      )
      Button(
        onClick = {
          onSendPrompt(promptText)
          promptText = ""
        },
        enabled = promptText.isNotBlank() && !isLoading,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
        modifier = Modifier.height(50.dp).testTag("ai_send_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
        } else {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = Color.White)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiProviderSettingsTab(
  aiConfig: AiConfig,
  freeModels: List<Pair<String, String>>,
  isLoading: Boolean,
  testStatus: String?,
  onUpdateConfig: (AiConfig) -> Unit,
  onSavedNavigateToPrompt: () -> Unit,
  onRemoveProvider: () -> Unit,
  onTestConnection: () -> Unit,
  onRefreshFreeModels: () -> Unit,
  onOpenManualTab: () -> Unit,
) {
  val initialProvider =
    if (aiConfig.isProviderSelected()) aiConfig.providerType else AiProviderType.OPENROUTER_FREE
  var provider by remember(aiConfig.providerType) { mutableStateOf(initialProvider) }
  var baseUrl by remember(aiConfig.providerType, aiConfig.baseUrl) {
    mutableStateOf(
      if (aiConfig.isProviderSelected()) aiConfig.baseUrl else initialProvider.defaultBaseUrl
    )
  }
  var modelId by remember(aiConfig.providerType, aiConfig.modelId) {
    mutableStateOf(
      if (aiConfig.isProviderSelected()) aiConfig.modelId else initialProvider.defaultModel
    )
  }
  // Never display a previously saved API key back inside the text field
  var apiKey by remember { mutableStateOf("") }
  var showKey by remember { mutableStateOf(false) }
  val hasStoredKeyForProvider =
    aiConfig.isProviderSelected() && provider == aiConfig.providerType && aiConfig.customApiKey.isNotEmpty()

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      if (aiConfig.isProviderSelected()) "AI Provider Settings" else "Add Optional AI Provider",
      style = MaterialTheme.typography.titleSmall,
    )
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
          label = { Text(p.label) },
          modifier = Modifier.testTag("ai_provider_${p.name.lowercase()}"),
        )
      }
    }

    if (provider == AiProviderType.OPENROUTER_FREE) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = ClearanceGreen.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ClearanceGreen.copy(alpha = 0.35f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            "OpenRouter Free Setup (Recommended)",
            style = MaterialTheme.typography.labelLarge,
            color = ClearanceGreen,
          )
          Text(
            "1. Get a free API key at openrouter.ai/keys  2. Paste sk-or-v1-... below  3. Keep openrouter/free (auto-picks live free models) or tap Sync Live List, then Test Connection.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Free OpenRouter Models", style = MaterialTheme.typography.labelMedium)
        OutlinedButton(
          onClick = onRefreshFreeModels,
          enabled = !isLoading,
          shape = RoundedCornerShape(50),
          modifier = Modifier.testTag("ai_refresh_free_models"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          Text("Sync Live List", style = MaterialTheme.typography.labelSmall)
        }
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        freeModels.forEach { (id, label) ->
          FilterChip(
            selected = modelId == id,
            onClick = { modelId = id },
            label = { Text(label) },
          )
        }
      }
    }

    OutlinedTextField(
      value = baseUrl,
      onValueChange = { baseUrl = it },
      label = { Text("Chat Completions Endpoint URL") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("ai_base_url_input"),
    )

    OutlinedTextField(
      value = modelId,
      onValueChange = { modelId = it },
      label = { Text("Model ID (e.g. openrouter/free)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("ai_model_input"),
    )

    OutlinedTextField(
      value = apiKey,
      onValueChange = { apiKey = it },
      label = {
        Text(
          if (provider == AiProviderType.OPENROUTER_FREE) "OpenRouter API Key (sk-or-v1-...)"
          else "${provider.label} API Key"
        )
      },
      placeholder = {
        if (hasStoredKeyForProvider) {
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

    if (hasStoredKeyForProvider) {
      Text(
        "API key stored privately on device. Input clears automatically after saving.",
        style = MaterialTheme.typography.bodySmall,
        color = ClearanceGreen,
        modifier = Modifier.testTag("ai_key_saved_hint"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Button(
        onClick = {
          val resolvedKey =
            apiKey.trim().ifEmpty {
              if (provider == aiConfig.providerType) aiConfig.customApiKey else ""
            }
          onUpdateConfig(
            AiConfig(
              providerType = provider,
              baseUrl = baseUrl.trim(),
              modelId = modelId.trim(),
              customApiKey = resolvedKey,
            )
          )
          apiKey = ""
          onSavedNavigateToPrompt()
        },
        modifier = Modifier.weight(1f).testTag("ai_save_config_button"),
      ) {
        Text("Save Provider")
      }
      OutlinedButton(
        onClick = {
          val resolvedKey =
            apiKey.trim().ifEmpty {
              if (provider == aiConfig.providerType) aiConfig.customApiKey else ""
            }
          onUpdateConfig(
            AiConfig(
              providerType = provider,
              baseUrl = baseUrl.trim(),
              modelId = modelId.trim(),
              customApiKey = resolvedKey,
            )
          )
          apiKey = ""
          onTestConnection()
        },
        enabled = !isLoading,
        modifier = Modifier.weight(1f).testTag("ai_test_connection_button"),
      ) {
        Text(if (isLoading) "Testing..." else "Test Connection")
      }
    }

    if (aiConfig.isProviderSelected()) {
      OutlinedButton(
        onClick = {
          apiKey = ""
          onRemoveProvider()
        },
        modifier = Modifier.fillMaxWidth().testTag("ai_remove_provider_button"),
      ) {
        Icon(
          Icons.Default.DeleteOutline,
          contentDescription = null,
          tint = ClearanceRed,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Remove AI Provider & Use Offline", color = ClearanceRed)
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

    OutlinedButton(
      onClick = onOpenManualTab,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Read Full Provider & API Key Manual")
    }
  }
}

@Composable
private fun AiManualTab(
  onOpenProviderTab: () -> Unit,
  onSelectPreset: (AiProviderType) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ManualCard(
      title = "1. 100% Offline-First & Zero Bundled Credentials",
      body = """
        EasyDesign ships with no developer API keys, no Firebase dependencies, and no remote tracking:
        • Every core tool (2D/3D floor plans, Space View, Price Shortlist, PNG/PDF & CAD exports, AES-256 Vault) works completely offline.
        • AI Space Architect stays disabled until you explicitly add your own AI provider.
      """.trimIndent(),
    )

    ManualCard(
      title = "2. OpenRouter Free Tier Setup (Recommended)",
      body = """
        OpenRouter gives free access to multiple models via one key:
        • Visit openrouter.ai/keys and generate an API key (sk-or-v1-...).
        • Endpoint: https://openrouter.ai/api/v1/chat/completions
        • Default Model: openrouter/free (auto-routes to an active free model; or tap Sync Live List to pick Gemma 4 / Nemotron / GLM :free models).
      """.trimIndent(),
    )

    ManualCard(
      title = "3. Groq, OpenAI, Together AI & Local Ollama",
      body = """
        • Groq: https://api.groq.com/openai/v1/chat/completions (llama-3.3-70b-versatile)
        • OpenAI: https://api.openai.com/v1/chat/completions (gpt-4o-mini)
        • Together AI: https://api.together.xyz/v1/chat/completions
        • Local / Self-Hosted (Ollama / LM Studio): http://10.0.2.2:11434/v1/chat/completions (no key needed)
        Tap any preset below to pre-fill URL & model:
      """.trimIndent(),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      AiProviderType.selectableProviders().forEach { preset ->
        OutlinedButton(onClick = { onSelectPreset(preset) }, shape = RoundedCornerShape(50)) {
          Text("Use ${preset.label}")
        }
      }
    }

    ManualCard(
      title = "4. Key Storage, Removal & HTTP Error Codes",
      body = """
        • Keys you enter are saved only in private on-device SharedPreferences, excluded from workspace exports, and deleted when you tap "Remove AI Provider".
        • HTTP 401: Key is missing, invalid, or revoked.
        • HTTP 402: Selected model requires credits — choose openrouter/free or another :free model.
        • HTTP 404: Verify endpoint ends with /chat/completions and Model ID is exact.
        • HTTP 429: Free tier rate limit busy — retry in a few seconds or switch to openrouter/free.
      """.trimIndent(),
    )

    Button(onClick = onOpenProviderTab, modifier = Modifier.fillMaxWidth()) {
      Text("Add / Configure AI Provider")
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
