package com.example.ui.welcome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.VermilionAccent

@Composable
fun WelcomeScreen(
  hasExistingProjects: Boolean,
  onStartWithProjects: () -> Unit,
  onCreateFirstProject: () -> Unit,
  modifier: Modifier = Modifier,
) {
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
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Spacer(Modifier.height(4.dp))

        // Top studio pill badge
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = VermilionAccent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, VermilionAccent.copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Default.Architecture,
                contentDescription = null,
                tint = VermilionAccent,
                modifier = Modifier.size(15.dp),
              )
              Text(
                "PlanCraft Studio · v1.2.0",
                style = MaterialTheme.typography.labelMedium,
                color = VermilionAccent,
              )
            }
          }
        }

        // Architectural Hero Blueprint Illustration Card
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            WelcomeBlueprintGraphic(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(148.dp)
                  .background(MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp)),
            )
            Text(
              "Design Shops, Rooms & Houses with Studio Precision",
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              "Draft accurate 2D floor plans, inspect spaces in real-time 3D, check exact furniture clearances, generate AI layouts, and export directly to CAD.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // 3 Feature Highlights
        WelcomeFeatureRow(
          icon = Icons.Default.ViewInAr,
          accent = VermilionAccent,
          title = "Synced 2D Blueprint & 3D Model",
          description =
            "Snap objects to walls & grids in 2D, resize roll-up shutters interactively, or long-press items in 3D with haptic vibration to reposition.",
        )
        WelcomeFeatureRow(
          icon = Icons.Default.CompareArrows,
          accent = ClearanceGreen,
          title = "Space View & Multi-Unit Rulers",
          description =
            "Select one or multiple items in Space View to measure live clearances in ft/in, inches, cm, or meters.",
        )
        WelcomeFeatureRow(
          icon = Icons.Default.AutoAwesome,
          accent = ClearanceAmber,
          title = "Free AI Architect, CAD & AES-256 Vault",
          description =
            "Plan spaces using built-in Free AI or your custom OpenRouter/provider API key, export .DXF/.OBJ/.SVG for CAD, and toggle encrypted backups.",
        )
      }

      Spacer(Modifier.height(12.dp))

      // Bottom CTA buttons
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onStartWithProjects,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("welcome_get_started_button"),
        ) {
          Text(
            if (hasExistingProjects) "Explore Projects Dashboard" else "Start with Starter Projects",
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
          )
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
          shape = RoundedCornerShape(50),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("welcome_create_project_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Create a Custom Project", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun WelcomeFeatureRow(
  icon: ImageVector,
  accent: Color,
  title: String,
  description: String,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
          description,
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
    // Dot-matrix background grid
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

    // Room floor & crisp architectural outline
    drawRect(color = surfaceColor, topLeft = Offset(padX, padY), size = Size(rw, rh))
    drawRect(
      color = wallColor,
      topLeft = Offset(padX, padY),
      size = Size(rw, rh),
      style = Stroke(width = 3f),
    )

    // Counter (Cobalt)
    val c1 = Color(0xFF0284C7)
    val c1Left = padX + rw * 0.08f
    val c1Top = padY + rh * 0.56f
    val c1W = rw * 0.44f
    val c1H = rh * 0.26f
    drawRect(color = c1.copy(alpha = 0.18f), topLeft = Offset(c1Left, c1Top), size = Size(c1W, c1H))
    drawRect(
      color = VermilionAccent,
      topLeft = Offset(c1Left, c1Top),
      size = Size(c1W, c1H),
      style = Stroke(width = 2.6f),
    )

    // Almirah (Walnut)
    val c2 = Color(0xFF92400E)
    val c2Left = padX + rw * 0.62f
    val c2Top = padY + rh * 0.10f
    val c2W = rw * 0.30f
    val c2H = rh * 0.28f
    drawRect(color = c2.copy(alpha = 0.22f), topLeft = Offset(c2Left, c2Top), size = Size(c2W, c2H))
    drawRect(color = c2, topLeft = Offset(c2Left, c2Top), size = Size(c2W, c2H), style = Stroke(width = 2f))

    // Laser clearance line between Counter and Right Wall
    val laserY = c1Top + c1H / 2f
    drawLine(
      color = VermilionAccent,
      start = Offset(c1Left + c1W, laserY),
      end = Offset(padX + rw, laserY),
      strokeWidth = 2.2f,
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
    )
    drawCircle(color = VermilionAccent, radius = 3.5f, center = Offset(c1Left + c1W, laserY))
    drawCircle(color = VermilionAccent, radius = 3.5f, center = Offset(padX + rw, laserY))

    // Front shutter highlight
    drawLine(
      color = ClearanceAmber,
      start = Offset(padX + rw * 0.25f, padY + rh),
      end = Offset(padX + rw * 0.68f, padY + rh),
      strokeWidth = 5f,
    )
  }
}
