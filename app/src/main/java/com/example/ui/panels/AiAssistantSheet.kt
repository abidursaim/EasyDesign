package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiApplyMode
import com.example.model.AiChatMessage
import com.example.model.AiConfig
import com.example.model.AiProfile
import com.example.model.AiProviderType
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.ProjectCategory
import com.example.model.RoomConfig
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.VermilionAccent

@Composable
fun AiAssistantSheetContent(
  activeProject: LayoutProject?,
  aiConfig: AiConfig,
  savedProfiles: List<AiProfile> = emptyList(),
  activeProfileId: String? = null,
  freeModels: List<Pair<String, String>>,
  messages: List<AiChatMessage>,
  isLoading: Boolean,
  testStatus: String?,
  onSwitchProfile: (String) -> Unit = {},
  onSwitchOffline: () -> Unit = {},
  onSaveProfile: (AiProfile, Boolean) -> Unit = { _, _ -> },
  onDeleteProfile: (String) -> Unit = {},
  onTestProfile: (AiProfile) -> Unit = {},
  onUpdateConfig: (AiConfig) -> Unit,
  onRemoveProvider: () -> Unit,
  onTestConnection: () -> Unit,
  onRefreshFreeModels: () -> Unit,
  onSendPrompt: (String) -> Unit,
  onClearChat: () -> Unit,
  onApplyToActive: (List<LayoutObject>, RoomConfig?, AiApplyMode) -> Unit,
  onCreateNewProject: (String?, ProjectCategory, List<LayoutObject>, RoomConfig?) -> Unit,
  onClose: () -> Unit,
  initialTab: Int = 0,
  aiLiveStatus: String? = null,
  aiLiveElapsedSec: Int = 0,
  showFloatingAiButton: Boolean = true,
  onToggleFloatingAiButton: (Boolean) -> Unit = {},
) {
  var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
  var preselectedProvider by remember { mutableStateOf<AiProviderType?>(null) }

  Column(modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp, max = 680.dp)) {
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
          Text(
            if (savedProfiles.isNotEmpty()) "My AIs (${savedProfiles.size})"
            else "Add AI"
          )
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
          savedProfiles = savedProfiles,
          activeProfileId = activeProfileId,
          messages = messages,
          isLoading = isLoading,
          aiLiveStatus = aiLiveStatus,
          aiLiveElapsedSec = aiLiveElapsedSec,
          showFloatingAiButton = showFloatingAiButton,
          onSwitchProfile = onSwitchProfile,
          onSwitchOffline = onSwitchOffline,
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
          savedProfiles = savedProfiles,
          activeProfileId = activeProfileId,
          preselectedProvider = preselectedProvider,
          freeModels = freeModels,
          isLoading = isLoading,
          testStatus = testStatus,
          onSwitchProfile = onSwitchProfile,
          onSwitchOffline = onSwitchOffline,
          onSaveProfile = onSaveProfile,
          onDeleteProfile = onDeleteProfile,
          onTestProfile = onTestProfile,
          onRemoveAllProviders = onRemoveProvider,
          onRefreshFreeModels = onRefreshFreeModels,
          onSavedNavigateToPrompt = {
            preselectedProvider = null
            selectedTab = 0
          },
          onOpenManualTab = { selectedTab = 2 },
        )
      else ->
        AiManualTab(
          onOpenProviderTab = { selectedTab = 1 },
          onSelectPreset = { preset ->
            preselectedProvider = preset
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
  savedProfiles: List<AiProfile>,
  activeProfileId: String?,
  messages: List<AiChatMessage>,
  isLoading: Boolean,
  aiLiveStatus: String?,
  aiLiveElapsedSec: Int,
  showFloatingAiButton: Boolean,
  onSwitchProfile: (String) -> Unit,
  onSwitchOffline: () -> Unit,
  onToggleFloatingAiButton: (Boolean) -> Unit,
  onSendPrompt: (String) -> Unit,
  onOpenProviderTab: () -> Unit,
  onOpenManualTab: () -> Unit,
  onApplyToActive: (List<LayoutObject>, RoomConfig?, AiApplyMode) -> Unit,
  onCreateNewProject: (String?, ProjectCategory, List<LayoutObject>, RoomConfig?) -> Unit,
) {
  var promptText by remember { mutableStateOf("") }
  val isProviderSelected = aiConfig.isProviderSelected()
  val hasUsableConfig = aiConfig.hasUsableKey()
  val activeProfile = savedProfiles.firstOrNull { it.id == activeProfileId }

  if (!isProviderSelected) {
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (savedProfiles.isNotEmpty()) {
        SavedAiSwitcherRow(
          savedProfiles = savedProfiles,
          activeProfileId = activeProfileId,
          onSwitchProfile = onSwitchProfile,
          onSwitchOffline = onSwitchOffline,
          onAddOrManage = onOpenProviderTab,
        )
      }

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
              if (savedProfiles.isNotEmpty()) "Offline Mode · ${savedProfiles.size} Saved AI${if (savedProfiles.size == 1) "" else "s"} Ready"
              else "Privacy-First · No AI Key Bundled",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Text(
            "EasyDesign works 100% offline with zero accounts, zero bundled APIs, and zero remote tracking. All 2D/3D drafting, Space View clearances, Price Shortlist, PNG/PDF & CAD exports stay private on your device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            if (savedProfiles.isNotEmpty()) "Tap any saved AI chip above to resume, or add another provider (Gemini, Claude, OpenRouter, Groq, OpenAI, Custom)."
            else "Add Google Gemini, Anthropic Claude, OpenRouter (free :free tier), Groq, OpenAI, or a local server using your own key.",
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
        Text(
          if (savedProfiles.isNotEmpty()) "Manage Saved AIs / Add New"
          else "Add AI (Gemini / Claude / OpenRouter)",
          color = Color.White,
        )
      }

      OutlinedButton(
        onClick = onOpenManualTab,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_open_manual_button"),
      ) {
        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("View Setup Guide (Gemini, Claude & More)")
      }
    }
    return
  }

  Column(
    modifier = Modifier.fillMaxWidth().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Quick Saved AI Switcher Row
    SavedAiSwitcherRow(
      savedProfiles = savedProfiles,
      activeProfileId = activeProfileId,
      onSwitchProfile = onSwitchProfile,
      onSwitchOffline = onSwitchOffline,
      onAddOrManage = onOpenProviderTab,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        "Active: ${activeProfile?.effectiveLabel() ?: "${aiConfig.providerType.shortLabel} · ${aiConfig.modelId}"}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(8.dp))
      FilterChip(
        selected = showFloatingAiButton,
        onClick = { onToggleFloatingAiButton(!showFloatingAiButton) },
        label = { Text(if (showFloatingAiButton) "Bubble On" else "Bubble Off", style = MaterialTheme.typography.labelSmall) },
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_floating_ai_chip"),
      )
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
            "Paste your ${aiConfig.providerType.label} API key in My AIs to start chatting.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
          )
          Spacer(Modifier.width(8.dp))
          OutlinedButton(
            onClick = onOpenProviderTab,
            shape = RoundedCornerShape(50),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Add Key")
          }
        }
      }
    }

    val suggestions = listOf(
      "Organize current layout & fix overlaps",
      "Add display shelf + stool cleanly",
      "Audit clearances & door swing",
      "Design efficient shop with 30\" aisle",
      "Create cozy bedroom & study",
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
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(s, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }

    val chatScrollState = rememberScrollState()
    LaunchedEffect(messages.size, isLoading) {
      chatScrollState.animateScrollTo(chatScrollState.maxValue)
    }

    Column(
      modifier = Modifier.weight(1f, fill = false).heightIn(min = 120.dp, max = 280.dp).verticalScroll(chatScrollState),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (messages.isEmpty() && !isLoading) {
        Text(
          if (activeProject != null) {
            "Target space: ${activeProject.name} (${activeProject.objects.size} objects). Ask AI to organize, add items, fix overlaps, or audit door clearance."
          } else {
            "New Space Mode: Describe your shop, bedroom, house, or office and AI will generate your first layout."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 10.dp),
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                if (msg.isUser) "You" else (msg.providerLabel ?: aiConfig.providerType.shortLabel),
                style = MaterialTheme.typography.labelSmall,
                color = if (msg.isError) ClearanceRed else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (!msg.isUser && !msg.isError && !msg.layoutHealthNote.isNullOrBlank()) {
                val hasIssue = msg.layoutHealthNote.contains("overlap", ignoreCase = true) &&
                  !msg.layoutHealthNote.contains("0 overlaps", ignoreCase = true)
                Surface(
                  shape = RoundedCornerShape(50),
                  color = (if (hasIssue) ClearanceAmber else ClearanceGreen).copy(alpha = 0.14f),
                ) {
                  Text(
                    msg.layoutHealthNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasIssue) ClearanceAmber else ClearanceGreen,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
            Text(msg.text, style = MaterialTheme.typography.bodySmall)
            val items = msg.suggestedObjects
            if (!items.isNullOrEmpty()) {
              HorizontalDivider()
              Text(
                (if (msg.applyMode == AiApplyMode.ADD) "Additions Ready: " else "Suggested Plan: ") +
                  "${items.size} items (${items.joinToString { it.name }})",
                style = MaterialTheme.typography.labelSmall,
                color = ClearanceGreen,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeProject != null) {
                  Button(
                    onClick = { onApplyToActive(items, msg.suggestedRoom, msg.applyMode) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
                    modifier = Modifier.heightIn(min = 48.dp),
                  ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (msg.applyMode == AiApplyMode.ADD) "Add to Room" else "Apply to Room", color = Color.White)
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
                    modifier = Modifier.heightIn(min = 48.dp),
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
                    modifier = Modifier.heightIn(min = 48.dp),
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
                aiLiveStatus?.ifBlank { "Working with ${aiConfig.providerType.shortLabel}..." }
                  ?: "Working with ${aiConfig.providerType.shortLabel}...",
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

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = promptText,
        onValueChange = { promptText = it },
        placeholder = { Text("Ask AI to organize, add items, or plan...") },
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

@Composable
private fun SavedAiSwitcherRow(
  savedProfiles: List<AiProfile>,
  activeProfileId: String?,
  onSwitchProfile: (String) -> Unit,
  onSwitchOffline: () -> Unit,
  onAddOrManage: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilterChip(
      selected = activeProfileId == null,
      onClick = onSwitchOffline,
      label = { Text("Offline", style = MaterialTheme.typography.labelSmall) },
      leadingIcon =
        if (activeProfileId == null) {
          { Icon(Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(14.dp)) }
        } else null,
      modifier = Modifier.heightIn(min = 48.dp).testTag("ai_switch_offline"),
    )
    savedProfiles.forEach { profile ->
      val selected = profile.id == activeProfileId
      FilterChip(
        selected = selected,
        onClick = { onSwitchProfile(profile.id) },
        label = {
          Text(
            profile.effectiveLabel(),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon =
          if (selected) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
          } else null,
        modifier = Modifier.heightIn(min = 48.dp).testTag("ai_switch_${profile.id}"),
      )
    }
    OutlinedButton(
      onClick = onAddOrManage,
      shape = RoundedCornerShape(50),
      modifier = Modifier.heightIn(min = 48.dp).testTag("ai_switcher_add_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = "Add AI", modifier = Modifier.size(14.dp))
      Spacer(Modifier.width(4.dp))
      Text("Add", style = MaterialTheme.typography.labelSmall)
    }
  }
}
