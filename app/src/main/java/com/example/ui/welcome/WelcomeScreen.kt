package com.example.ui.welcome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.CurrencyOption
import com.example.model.MeasurementUnit
import com.example.model.ThemeMode
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.LogoArrowBlue
import com.example.ui.theme.LogoSageTeal
import com.example.ui.theme.VermilionAccent
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
  hasExistingProjects: Boolean,
  measurementUnit: MeasurementUnit,
  currency: CurrencyOption,
  customCurrencySymbol: String,
  detectedCurrencyInfo: String,
  themeMode: ThemeMode,
  autoBackupEnabled: Boolean,
  isAiConfigured: Boolean,
  aiProviderLabel: String,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onSelectCurrency: (CurrencyOption, String?) -> Unit,
  onDetectCurrency: () -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleAutoBackup: (Boolean) -> Unit,
  onOpenAiSetup: () -> Unit,
  onGoToDashboard: () -> Unit,
  onCreateFirstProject: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pageCount = 5
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
  val scope = rememberCoroutineScope()

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    Column(
      modifier =
        Modifier
          .align(Alignment.Center)
          .widthIn(max = 580.dp)
          .fillMaxSize()
          .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Bar: Brand + Version + Skip
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Image(
              painter = painterResource(R.drawable.app_logo),
              contentDescription = "EasyDesign Logo",
              modifier = Modifier.size(22.dp).clip(RoundedCornerShape(5.dp)),
            )
            Text(
              "EasyDesign · v${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        if (pagerState.currentPage < pageCount - 1) {
          TextButton(
            onClick = onGoToDashboard,
            modifier = Modifier.testTag("welcome_skip_button"),
          ) {
            Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      Spacer(Modifier.height(6.dp))

      // Swipeable Onboarding Pages
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
      ) { page ->
        Column(
          modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (page) {
            0 -> WelcomePagePrivacyHero()
            1 -> WelcomePageFeatures()
            2 ->
              WelcomePagePreferences(
                measurementUnit = measurementUnit,
                currency = currency,
                customCurrencySymbol = customCurrencySymbol,
                detectedCurrencyInfo = detectedCurrencyInfo,
                themeMode = themeMode,
                onSelectUnit = onSelectUnit,
                onSelectCurrency = onSelectCurrency,
                onDetectCurrency = onDetectCurrency,
                onSelectThemeMode = onSelectThemeMode,
              )
            3 ->
              WelcomePageVaultAndUpdates(
                autoBackupEnabled = autoBackupEnabled,
                onToggleAutoBackup = onToggleAutoBackup,
              )
            else ->
              WelcomePageOptionalAi(
                hasExistingProjects = hasExistingProjects,
                isAiConfigured = isAiConfigured,
                aiProviderLabel = aiProviderLabel,
                onOpenAiSetup = onOpenAiSetup,
              )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      // Page Step Indicator
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(pageCount) { index ->
          val active = pagerState.currentPage == index
          Box(
            modifier =
              Modifier
                .padding(horizontal = 3.dp)
                .height(6.dp)
                .width(if (active) 24.dp else 8.dp)
                .background(
                  color = if (active) VermilionAccent else MaterialTheme.colorScheme.outline,
                  shape = RoundedCornerShape(3.dp),
                ),
          )
        }
      }

      // Bottom Navigation Buttons
      if (pagerState.currentPage < pageCount - 1) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (pagerState.currentPage > 0) {
            OutlinedButton(
              onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.height(48.dp).testTag("welcome_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Back")
            }
          }
          Button(
            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
            modifier = Modifier.weight(1f).height(48.dp).testTag("welcome_next_button"),
          ) {
            Text(
              if (pagerState.currentPage == 2) "Save & Continue" else "Next",
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
              Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (hasExistingProjects) {
            Button(
              onClick = onGoToDashboard,
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("welcome_get_started_button"),
            ) {
              Text("Back to Projects Dashboard", style = MaterialTheme.typography.titleSmall, color = Color.White)
              Spacer(Modifier.width(8.dp))
              Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
            OutlinedButton(
              onClick = onCreateFirstProject,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("welcome_create_project_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Create a New Project", style = MaterialTheme.typography.labelLarge)
            }
          } else {
            Button(
              onClick = onCreateFirstProject,
              shape = RoundedCornerShape(8.dp),
              colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("welcome_create_project_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Create Your First Project", style = MaterialTheme.typography.titleSmall, color = Color.White)
            }
            OutlinedButton(
              onClick = onGoToDashboard,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("welcome_get_started_button"),
            ) {
              Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Go to Dashboard (100% Offline)", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WelcomePagePrivacyHero() {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      WelcomeBlueprintGraphic(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(132.dp)
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp)),
      )
      Text(
        "Precision 2D & 3D Planning, Privacy-First by Design",
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        "Design shops, rooms, houses, offices, and kitchens completely offline. Your floor plans, prices, and keys never leave your device unless you explicitly choose to share or call your own AI provider.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }

  WelcomeFeatureCard(
    icon = Icons.Default.Shield,
    accent = ClearanceGreen,
    title = "Zero Trackers & Zero Cloud Accounts",
    body = "No sign-in, no Firebase, no analytics SDKs, and no telemetry. Android automatic cloud backup is disabled so private layouts stay local.",
  )
  WelcomeFeatureCard(
    icon = Icons.Default.CloudOff,
    accent = VermilionAccent,
    title = "Zero Bundled APIs or Credentials",
    body = "EasyDesign ships with no hidden developer keys. Every core drafting, 3D cutaway, measurement, and export feature runs offline.",
  )
}

@Composable
private fun WelcomePageFeatures() {
  Text(
    "What You Can Build",
    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
  )
  Text(
    "Draft accurately, inspect tight walkways, and share client-ready cost sheets.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
  WelcomeFeatureCard(
    icon = Icons.Default.CompareArrows,
    accent = VermilionAccent,
    title = "2D Floor Plan, 3D Cutaway & Select 2+",
    body = "Switch cleanly between full-width 2D, 3D, and Split views. Use Select 2+ to measure gaps between multiple objects, pick Overall/Nearest/Endings/All, or double-tap any item to edit.",
  )
  WelcomeFeatureCard(
    icon = Icons.Default.DoorFront,
    accent = ClearanceAmber,
    title = "11 Door, Slider & Shutter Opening Types",
    body = "Customize shop entrances with normal sideways doors (In/Out), double swing, slider, double glass slider, roll-up shutter, glass shop door, bi-fold, or open archway.",
  )
  WelcomeFeatureCard(
    icon = Icons.Default.ReceiptLong,
    accent = ClearanceGreen,
    title = "Export or Share (PNG/PDF) & Price Shortlist",
    body = "Export or share crisp 2D layouts as PNG or A4 PDF with spaces between objects—and choose whether to attach your local-currency Price Shortlist—or export DXF, OBJ, and SVG.",
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomePagePreferences(
  measurementUnit: MeasurementUnit,
  currency: CurrencyOption,
  customCurrencySymbol: String,
  detectedCurrencyInfo: String,
  themeMode: ThemeMode,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onSelectCurrency: (CurrencyOption, String?) -> Unit,
  onDetectCurrency: () -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
) {
  Text(
    "Set Your Preferences",
    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
  )
  Text(
    "All settings stay strictly on-device and can be changed anytime.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  // Measurement Unit
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Measurement Unit", style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MeasurementUnit.entries.forEach { unit ->
          FilterChip(
            selected = measurementUnit == unit,
            onClick = { onSelectUnit(unit) },
            label = { Text(unit.shortLabel) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.testTag("welcome_unit_${unit.name.lowercase()}"),
          )
        }
      }
    }
  }

  // Currency
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Currency", style = MaterialTheme.typography.titleSmall)
          if (detectedCurrencyInfo.isNotBlank()) {
            Text(
              "Detected: $detectedCurrencyInfo",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        OutlinedButton(
          onClick = onDetectCurrency,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.height(48.dp).testTag("welcome_detect_currency_button"),
        ) {
          Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("Auto-Detect", style = MaterialTheme.typography.labelSmall)
        }
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CurrencyOption.entries.filter { it != CurrencyOption.CUSTOM }.forEach { opt ->
          FilterChip(
            selected = currency == opt,
            onClick = { onSelectCurrency(opt, opt.symbol) },
            label = { Text("${opt.name} (${opt.symbol})") },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.testTag("welcome_currency_${opt.name.lowercase()}"),
          )
        }
        if (currency == CurrencyOption.CUSTOM) {
          FilterChip(
            selected = true,
            onClick = { onSelectCurrency(CurrencyOption.CUSTOM, customCurrencySymbol) },
            label = { Text("Custom ($customCurrencySymbol)") },
            shape = RoundedCornerShape(8.dp),
          )
        }
      }
    }
  }

  // Appearance
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Appearance", style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ThemeMode.entries.forEach { mode ->
          FilterChip(
            selected = themeMode == mode,
            onClick = { onSelectThemeMode(mode) },
            label = { Text(mode.label) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.testTag("welcome_theme_${mode.name.lowercase()}"),
          )
        }
      }
    }
  }
}

@Composable
private fun WelcomePageVaultAndUpdates(
  autoBackupEnabled: Boolean,
  onToggleAutoBackup: (Boolean) -> Unit,
) {
  Text(
    "Local Vault & Safe Updates",
    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
  )
  Text(
    "You control your backups and when EasyDesign touches the network.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  WelcomeFeatureCard(
    icon = Icons.Default.Lock,
    accent = ClearanceGreen,
    title = "AES-256 Encrypted Local Vault",
    body = "Access Backup & Vault from the Dashboard three-dot menu. Export plain JSON or AES-256-GCM encrypted backups protected with your own passphrase.",
  )

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Default.Backup, contentDescription = null, tint = VermilionAccent, modifier = Modifier.size(20.dp))
        Column {
          Text("Enable Local Auto-Backup", style = MaterialTheme.typography.titleSmall)
          Text(
            "Saves local recovery snapshots automatically without uploading anything.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Switch(
        checked = autoBackupEnabled,
        onCheckedChange = onToggleAutoBackup,
        modifier = Modifier.testTag("welcome_autobackup_switch"),
      )
    }
  }

  WelcomeFeatureCard(
    icon = Icons.Default.SystemUpdate,
    accent = MaterialTheme.colorScheme.primary,
    title = "Opt-In In-App Auto-Updates",
    body = "EasyDesign never phones home automatically unless you enable update checks in About -> App Updates and configure your GitHub repository.",
  )
}

@Composable
private fun WelcomePageOptionalAi(
  hasExistingProjects: Boolean,
  isAiConfigured: Boolean,
  aiProviderLabel: String,
  onOpenAiSetup: () -> Unit,
) {
  Text(
    "Optional AI Space Architect",
    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
  )
  Text(
    "Stay 100% offline forever—or connect your own key for layout advice and quick room generation.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (isAiConfigured) ClearanceGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          if (isAiConfigured) Icons.Default.VerifiedUser else Icons.Default.AutoAwesome,
          contentDescription = null,
          tint = if (isAiConfigured) ClearanceGreen else VermilionAccent,
          modifier = Modifier.size(22.dp),
        )
        Column {
          Text(
            if (isAiConfigured) "Connected: $aiProviderLabel" else "Add Your Own AI Model (Optional)",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            if (isAiConfigured) {
              "A moveable, removable AI button will appear at the bottom-right corner of the workspace showing live progress."
            } else {
              "Supports OpenRouter (:free models), Groq, OpenAI, Together AI, or local Ollama. Your API key clears from the input box on save and is never shared."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedButton(
        onClick = onOpenAiSetup,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("welcome_ai_setup_button"),
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VermilionAccent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (isAiConfigured) "Manage AI Provider" else "Add AI Model (OpenRouter / Custom)")
      }
    }
  }

  WelcomeFeatureCard(
    icon = Icons.Default.Shield,
    accent = ClearanceGreen,
    title = if (hasExistingProjects) "Ready to Continue" else "Ready to Design",
    body = "EasyDesign uses low-token prompts, asks brief clarifying questions when needed, and works identically offline without an AI key.",
  )
}

@Composable
private fun WelcomeFeatureCard(
  icon: ImageVector,
  accent: Color,
  title: String,
  body: String,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier.size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
          body,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun WelcomeBlueprintGraphic(modifier: Modifier = Modifier) {
  val wallColor = MaterialTheme.colorScheme.onBackground
  val gridColor = MaterialTheme.colorScheme.outline
  val surfaceColor = MaterialTheme.colorScheme.surface
  Canvas(modifier = modifier) {
    val step = 22f
    var x = step
    while (x < size.width) {
      var y = step
      while (y < size.height) {
        drawCircle(color = gridColor, radius = 1.4f, center = Offset(x, y))
        y += step
      }
      x += step
    }

    val padX = size.width * 0.12f
    val padY = size.height * 0.14f
    val rw = size.width - padX * 2f
    val rh = size.height - padY * 2f

    drawRect(color = surfaceColor, topLeft = Offset(padX, padY), size = Size(rw, rh))
    drawRect(
      color = wallColor,
      topLeft = Offset(padX, padY),
      size = Size(rw, rh),
      style = Stroke(width = 3f),
    )

    val c1 = LogoSageTeal
    val c1Left = padX + rw * 0.08f
    val c1Top = padY + rh * 0.56f
    val c1W = rw * 0.44f
    val c1H = rh * 0.26f
    drawRect(color = c1.copy(alpha = 0.28f), topLeft = Offset(c1Left, c1Top), size = Size(c1W, c1H))
    drawRect(
      color = VermilionAccent,
      topLeft = Offset(c1Left, c1Top),
      size = Size(c1W, c1H),
      style = Stroke(width = 2.6f),
    )

    val c2 = VermilionAccent
    val c2Left = padX + rw * 0.62f
    val c2Top = padY + rh * 0.10f
    val c2W = rw * 0.30f
    val c2H = rh * 0.28f
    drawRect(color = c2.copy(alpha = 0.20f), topLeft = Offset(c2Left, c2Top), size = Size(c2W, c2H))
    drawRect(color = c2, topLeft = Offset(c2Left, c2Top), size = Size(c2W, c2H), style = Stroke(width = 2f))

    val laserY = c1Top + c1H / 2f
    drawLine(
      color = LogoArrowBlue,
      start = Offset(c1Left + c1W, laserY),
      end = Offset(padX + rw, laserY),
      strokeWidth = 2.2f,
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
    )
    drawCircle(color = LogoArrowBlue, radius = 3.5f, center = Offset(c1Left + c1W, laserY))
    drawCircle(color = LogoArrowBlue, radius = 3.5f, center = Offset(padX + rw, laserY))

    drawLine(
      color = ClearanceAmber,
      start = Offset(padX + rw * 0.25f, padY + rh),
      end = Offset(padX + rw * 0.68f, padY + rh),
      strokeWidth = 5f,
    )
  }
}
