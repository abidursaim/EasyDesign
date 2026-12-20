package com.example.ui.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ClearanceGap
import com.example.model.DefaultData
import com.example.model.LayoutObject
import com.example.model.MeasurementUnit
import com.example.model.ObjectClearances
import com.example.model.RoomConfig
import com.example.model.UnitFormat
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.VermilionAccent

@Composable
fun ContextualInspectorCard(
  obj: LayoutObject,
  measurementUnit: MeasurementUnit,
  currencySymbol: String,
  isDragging: Boolean,
  onOpenMaximizedEdit: () -> Unit,
  onClose: () -> Unit,
  onRotate90: (String) -> Unit,
  onDelete: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDragging) 0.88f else 1f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    // Slim single-line pill bar while selecting or moving objects; double-tap or tap Tune to maximize
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clickable { onOpenMaximizedEdit() }
          .padding(start = 10.dp, end = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Box(
        modifier =
          Modifier.size(12.dp)
            .clip(CircleShape)
            .background(UnitFormat.parseHexColor(obj.color))
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
      )
      Spacer(Modifier.width(4.dp))
      Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp)) {
        Text(
          text =
            if (obj.price > 0.0) "${obj.name} · ${UnitFormat.formatPrice(obj.price, currencySymbol)}"
            else obj.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${UnitFormat.formatObjectSizeTag(obj.effectiveWidthIn, obj.effectiveDepthIn, measurementUnit)} · Double-tap to edit",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(
        onClick = { onRotate90(obj.id) },
        modifier = Modifier.testTag("mini_rotate_button"),
      ) {
        Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90", modifier = Modifier.size(18.dp))
      }
      IconButton(
        onClick = onOpenMaximizedEdit,
        modifier = Modifier.testTag("inspector_expand_button"),
      ) {
        Icon(
          Icons.Default.Tune,
          contentDescription = "Maximize Edit Sheet",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      IconButton(
        onClick = { onDelete(obj.id) },
        modifier = Modifier.testTag("mini_delete_button"),
      ) {
        Icon(
          Icons.Default.DeleteOutline,
          contentDescription = "Delete object",
          tint = ClearanceRed,
          modifier = Modifier.size(18.dp),
        )
      }
      IconButton(
        onClick = onClose,
        modifier = Modifier.testTag("inspector_close_button"),
      ) {
        Icon(
          Icons.Default.Close,
          contentDescription = "Deselect object",
          modifier = Modifier.size(16.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaximizedObjectEditSheetContent(
  obj: LayoutObject,
  room: RoomConfig,
  clearances: ObjectClearances?,
  measurementUnit: MeasurementUnit,
  currencySymbol: String,
  onUpdateObject: (String, (LayoutObject) -> LayoutObject) -> Unit,
  onUpdatePrice: (String, Double) -> Unit,
  onRotate90: (String) -> Unit,
  onDuplicate: (String) -> Unit,
  onDelete: (String) -> Unit,
  onNudge: (Int, Int) -> Unit,
  onClose: () -> Unit,
) {
  var showSwatches by remember(obj.id) { mutableStateOf(true) }
  var nameText by remember(obj.id, obj.name) { mutableStateOf(obj.name) }
  var priceText by remember(obj.id) {
    mutableStateOf(
      if (obj.price <= 0.0) ""
      else if (obj.price % 1.0 == 0.0) obj.price.toLong().toString()
      else obj.price.toString(),
    )
  }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(max = 680.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Sheet Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(26.dp)
              .clip(CircleShape)
              .background(UnitFormat.parseHexColor(obj.color))
              .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
              .clickable { showSwatches = !showSwatches }
              .testTag("inspector_color_dot"),
        )
        Column {
          Text("Edit Object", style = MaterialTheme.typography.titleMedium)
          Text(
            "${obj.category} · Rotation ${obj.rotation}°",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(
        onClick = onClose,
        modifier = Modifier.testTag("edit_sheet_close_button"),
      ) {
        Icon(Icons.Default.Close, contentDescription = "Close Edit Sheet")
      }
    }

    HorizontalDivider()

    // Name + Unit Price Row
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = nameText,
        onValueChange = { txt ->
          nameText = txt
          if (txt.isNotBlank()) {
            onUpdateObject(obj.id) { it.copy(name = txt) }
          }
        },
        label = { Text("Object Name") },
        singleLine = true,
        modifier = Modifier.weight(1.4f).testTag("inspector_name_input"),
      )
      OutlinedTextField(
        value = priceText,
        onValueChange = { raw ->
          val clean = raw.filter { it.isDigit() || it == '.' }
          if (clean.count { it == '.' } <= 1 && clean.length <= 10) {
            priceText = clean
            onUpdatePrice(obj.id, clean.toDoubleOrNull() ?: 0.0)
          }
        },
        label = { Text("Price") },
        prefix = { Text(currencySymbol) },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f).testTag("inspector_price_input"),
      )
    }

    // Color Swatch Strip
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { showSwatches = !showSwatches },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Finish Color", style = MaterialTheme.typography.labelMedium)
        Icon(
          if (showSwatches) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      AnimatedVisibility(
        visible = showSwatches,
        enter = fadeIn(tween(150)) + expandVertically(tween(150)),
        exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DefaultData.swatchPalette.forEach { hex ->
            val chosen = obj.color.equals(hex, ignoreCase = true)
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(UnitFormat.parseHexColor(hex))
                  .border(
                    width = if (chosen) 2.5.dp else 1.dp,
                    color =
                      if (chosen) MaterialTheme.colorScheme.onSurface
                      else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                  )
                  .clickable { onUpdateObject(obj.id) { it.copy(color = hex) } },
              contentAlignment = Alignment.Center,
            ) {
              if (chosen) {
                Icon(
                  Icons.Default.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }
        }
      }
    }

    if (clearances?.hasOverlap == true) {
      Surface(
        color = ClearanceRed.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ClearanceRed.copy(alpha = 0.3f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Default.Warning, contentDescription = null, tint = ClearanceRed, modifier = Modifier.size(16.dp))
          Text(
            "Overlaps another object at this height",
            style = MaterialTheme.typography.bodySmall,
            color = ClearanceRed,
          )
        }
      }
    }

    // Dimensions Row
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text("Dimensions (Inches)", style = MaterialTheme.typography.labelMedium)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CompactNumberBox(
          label = "W (in)",
          value = obj.widthIn,
          onChange = { v -> onUpdateObject(obj.id) { it.copy(widthIn = v.coerceIn(2, 600)) } },
          modifier = Modifier.weight(1f),
          testTag = "compact_w_input",
        )
        CompactNumberBox(
          label = "D (in)",
          value = obj.depthIn,
          onChange = { v -> onUpdateObject(obj.id) { it.copy(depthIn = v.coerceIn(2, 600)) } },
          modifier = Modifier.weight(1f),
          testTag = "compact_d_input",
        )
        CompactNumberBox(
          label = "H (in)",
          value = obj.heightIn,
          onChange = { v ->
            onUpdateObject(obj.id) { it.copy(heightIn = v.coerceIn(2, room.wallHeightIn.coerceAtLeast(24))) }
          },
          modifier = Modifier.weight(1f),
          testTag = "compact_h_input",
        )
        CompactNumberBox(
          label = "Elev",
          value = obj.elevationIn,
          onChange = { v -> onUpdateObject(obj.id) { it.copy(elevationIn = v.coerceIn(0, room.wallHeightIn)) } },
          modifier = Modifier.weight(1f),
          testTag = "compact_elev_input",
        )
      }
    }

    // Transform & Action Buttons
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { onRotate90(obj.id) },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("inspector_rotate_button"),
      ) {
        Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Rotate 90°", style = MaterialTheme.typography.labelMedium, maxLines = 1)
      }
      OutlinedButton(
        onClick = {
          onDuplicate(obj.id)
          onClose()
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("inspector_duplicate_button"),
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Copy", style = MaterialTheme.typography.labelMedium, maxLines = 1)
      }
      OutlinedButton(
        onClick = {
          onDelete(obj.id)
          onClose()
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ClearanceRed.copy(alpha = 0.45f)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("inspector_delete_button"),
      ) {
        Icon(
          Icons.Default.DeleteOutline,
          contentDescription = null,
          tint = ClearanceRed,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text("Delete", style = MaterialTheme.typography.labelMedium, color = ClearanceRed, maxLines = 1)
      }
    }

    // 4-way Remaining Clearances
    if (clearances != null) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          "Remaining Space Around Object",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          MiniGapChip(clearances.left, measurementUnit, Modifier.weight(1f))
          MiniGapChip(clearances.right, measurementUnit, Modifier.weight(1f))
          MiniGapChip(clearances.top, measurementUnit, Modifier.weight(1f))
          MiniGapChip(clearances.bottom, measurementUnit, Modifier.weight(1f))
        }
      }
    }

    // Precision 1" Nudge + Position
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text("Position", style = MaterialTheme.typography.labelMedium)
        Text(
          "X ${UnitFormat.formatDimension(obj.xIn, measurementUnit)} · Y ${UnitFormat.formatDimension(obj.yIn, measurementUnit)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            "1\" Nudge",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, end = 4.dp),
          )
          NudgePillButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Nudge left", "nudge_left") {
            onNudge(-1, 0)
          }
          NudgePillButton(Icons.Default.KeyboardArrowUp, "Nudge up", "nudge_up") {
            onNudge(0, -1)
          }
          NudgePillButton(Icons.Default.KeyboardArrowDown, "Nudge down", "nudge_down") {
            onNudge(0, 1)
          }
          NudgePillButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Nudge right", "nudge_right") {
            onNudge(1, 0)
          }
        }
      }
    }

    Button(
      onClick = onClose,
      colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("edit_sheet_done_button"),
    ) {
      Icon(Icons.Default.OpenInFull, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Done Editing", color = Color.White)
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun CompactNumberBox(
  label: String,
  value: Int,
  onChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  var text by remember(value) { mutableStateOf(value.toString()) }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
      Text(
        label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      BasicTextField(
        value = text,
        onValueChange = { raw ->
          val clean = raw.filter { it.isDigit() }.take(3)
          text = clean
          clean.toIntOrNull()?.let(onChange)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().testTag(testTag),
      )
    }
  }
}

@Composable
private fun MiniGapChip(
  gap: ClearanceGap,
  unit: MeasurementUnit,
  modifier: Modifier = Modifier,
) {
  val color =
    when {
      gap.distanceIn >= 30 -> ClearanceGreen
      gap.distanceIn >= 24 -> ClearanceAmber
      else -> ClearanceRed
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = color.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        gap.direction.shortLabel,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        UnitFormat.formatDimension(gap.distanceIn, unit),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun NudgePillButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tag: String,
  onClick: () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier.testTag(tag),
  ) {
    Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
  }
}
