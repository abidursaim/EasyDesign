package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DoorSwingType
import com.example.model.MeasurementUnit
import com.example.model.RoomConfig
import com.example.model.ShutterBoxType
import com.example.model.ShutterColor
import com.example.model.ShutterConfig
import com.example.model.ShutterMountSide
import com.example.model.UnitFormat
import com.example.model.WallSide

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomSetupPanel(
  room: RoomConfig,
  shutter: ShutterConfig,
  measurementUnit: MeasurementUnit,
  onSelectUnit: (MeasurementUnit) -> Unit,
  onUpdateRoom: (Int, Int, Int) -> Unit,
  onUpdateShutter: ((ShutterConfig) -> ShutterConfig) -> Unit,
  onExportJson: () -> Unit,
  onImportJson: () -> Unit,
  onClearObjects: () -> Unit,
  onResetDefault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text("Measurement Unit", style = MaterialTheme.typography.titleMedium)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      MeasurementUnit.entries.forEach { unit ->
        FilterChip(
          selected = measurementUnit == unit,
          onClick = { onSelectUnit(unit) },
          label = { Text(unit.fullLabel) },
          modifier = Modifier.testTag("room_unit_${unit.name.lowercase()}"),
        )
      }
    }

    HorizontalDivider()

    Text("Room Dimensions", style = MaterialTheme.typography.titleMedium)

    FeetInchesStepper(
      label = "Room Width",
      totalInches = room.widthIn,
      minInches = 24,
      maxInches = 1200,
      onChange = { newW -> onUpdateRoom(newW, room.lengthIn, room.wallHeightIn) },
      testTagPrefix = "room_width",
    )

    FeetInchesStepper(
      label = "Room Length",
      totalInches = room.lengthIn,
      minInches = 24,
      maxInches = 1200,
      onChange = { newL -> onUpdateRoom(room.widthIn, newL, room.wallHeightIn) },
      testTagPrefix = "room_length",
    )

    FeetInchesStepper(
      label = "Wall Height",
      totalInches = room.wallHeightIn,
      minInches = 48,
      maxInches = 240,
      onChange = { newH -> onUpdateRoom(room.widthIn, room.lengthIn, newH) },
      testTagPrefix = "room_height",
    )

    HorizontalDivider()

    Text("Main Shutter / Door Opening", style = MaterialTheme.typography.titleMedium)

    Text("Wall Placement", style = MaterialTheme.typography.labelMedium)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      WallSide.entries.forEach { side ->
        FilterChip(
          selected = shutter.wall == side,
          onClick = { onUpdateShutter { it.copy(wall = side) } },
          label = { Text(side.label) },
          modifier = Modifier.testTag("shutter_wall_${side.name.lowercase()}"),
        )
      }
    }

    Text("Shutters & Security Gates", style = MaterialTheme.typography.titleSmall)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      DoorSwingType.entries.filter { it.isShutterOrGate }.forEach { swing ->
        FilterChip(
          selected = shutter.swingType == swing,
          onClick = { onUpdateShutter { it.copy(swingType = swing) } },
          label = { Text(swing.label) },
          modifier = Modifier.testTag("shutter_type_${swing.name.lowercase()}"),
        )
      }
    }

    Text("Shop Doors & Openings", style = MaterialTheme.typography.titleSmall)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      DoorSwingType.entries.filter { !it.isShutterOrGate }.forEach { swing ->
        FilterChip(
          selected = shutter.swingType == swing,
          onClick = { onUpdateShutter { it.copy(swingType = swing) } },
          label = { Text(swing.label) },
          modifier = Modifier.testTag("shutter_type_${swing.name.lowercase()}"),
        )
      }
    }

    if (shutter.swingType != DoorSwingType.ARCHWAY) {
      Text("Mount Position", style = MaterialTheme.typography.labelMedium)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ShutterMountSide.entries.forEach { side ->
          FilterChip(
            selected = shutter.mountSide == side,
            onClick = { onUpdateShutter { it.copy(mountSide = side) } },
            label = { Text(side.label) },
            modifier = Modifier.testTag("shutter_mount_${side.name.lowercase()}"),
          )
        }
      }
      if (shutter.mountSide == ShutterMountSide.INSIDE) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
          Text(
            text =
              if (shutter.hasVisibleBox) {
                "Inside mount projects ${UnitFormat.formatClearance(shutter.boxDepthIn, measurementUnit)} into the shop for the top box."
              } else {
                "Mounted on the interior wall face — check tall cabinets beside the opening."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
    }

    if (shutter.swingType.isRollUpFamily) {
      Text("Top Box / Housing", style = MaterialTheme.typography.labelMedium)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ShutterBoxType.entries.forEach { box ->
          FilterChip(
            selected = shutter.boxType == box,
            onClick = { onUpdateShutter { it.copy(boxType = box) } },
            label = { Text(box.label) },
            modifier = Modifier.testTag("shutter_box_${box.name.lowercase()}"),
          )
        }
      }

      if (shutter.hasVisibleBox) {
        InchSliderRow(
          label = "Box Depth (Projection)",
          valueIn = shutter.boxDepthIn,
          unit = measurementUnit,
          range = 4..20,
          onChange = { d -> onUpdateShutter { it.copy(boxDepthIn = d) } },
        )
        InchSliderRow(
          label = "Box Height",
          valueIn = shutter.boxHeightIn,
          unit = measurementUnit,
          range = 6..24,
          onChange = { h -> onUpdateShutter { it.copy(boxHeightIn = h) } },
        )
      }
    }

    if (shutter.swingType != DoorSwingType.ARCHWAY) {
      val isVerticalOpen = shutter.swingType.isRollUpFamily
      val openMax = if (isVerticalOpen) shutter.heightIn else shutter.widthIn
      val openCur = if (isVerticalOpen) shutter.openClearanceHeightIn else shutter.openClearanceWidthIn
      Text("Opens Up To (${shutter.openPercent}% Open)", style = MaterialTheme.typography.labelMedium)
      Text(
        text =
          if (isVerticalOpen) {
            "Clear opening height: ${UnitFormat.formatClearance(openCur, measurementUnit)} of ${UnitFormat.formatClearance(openMax, measurementUnit)}"
          } else {
            "Clear opening width: ${UnitFormat.formatClearance(openCur, measurementUnit)} of ${UnitFormat.formatClearance(openMax, measurementUnit)}"
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(0 to "Closed", 25 to "25%", 50 to "Half", 75 to "75%", 100 to "Full").forEach { (pct, label) ->
          FilterChip(
            selected = kotlin.math.abs(shutter.openPercent - pct) <= 3,
            onClick = { onUpdateShutter { it.copy(openPercent = pct) } },
            label = { Text(label) },
            modifier = Modifier.testTag("shutter_open_$pct"),
          )
        }
      }
      Slider(
        value = shutter.openPercent.toFloat().coerceIn(0f, 100f),
        onValueChange = { pct -> onUpdateShutter { it.copy(openPercent = pct.toInt().coerceIn(0, 100)) } },
        valueRange = 0f..100f,
        modifier = Modifier.testTag("shutter_open_slider"),
      )

      Text("Finish Color", style = MaterialTheme.typography.labelMedium)
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ShutterColor.entries.forEach { sc ->
          val selected = shutter.color == sc
          val swatchColor = Color(sc.r, sc.g, sc.b, 1f)
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .size(34.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                  shape = CircleShape,
                )
                .clickable(role = Role.RadioButton) { onUpdateShutter { it.copy(color = sc) } }
                .testTag("shutter_color_${sc.name.lowercase()}"),
          ) {
            if (selected) {
              Icon(
                Icons.Default.Check,
                contentDescription = "${sc.label} selected",
                modifier = Modifier.size(16.dp),
                tint = if (sc == ShutterColor.WHITE || sc == ShutterColor.SILVER) Color.Black else Color.White,
              )
            }
          }
        }
        Text(
          shutter.color.label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp),
        )
      }

      ShutterToggleRow(
        label = "Side Guide Rails / Jambs",
        checked = shutter.hasSideGuides,
        onCheckedChange = { v -> onUpdateShutter { it.copy(hasSideGuides = v) } },
        testTag = "shutter_guides_switch",
      )
      ShutterToggleRow(
        label = "Entrance Wood Threshold Strip",
        checked = shutter.hasThresholdStrip,
        onCheckedChange = { v -> onUpdateShutter { it.copy(hasThresholdStrip = v) } },
        testTag = "shutter_threshold_switch",
      )
      if (shutter.swingType == DoorSwingType.ROLL_UP || shutter.swingType == DoorSwingType.SECTIONAL_OVERHEAD) {
        ShutterToggleRow(
          label = "Wicket Walk-In Door (When Closed)",
          checked = shutter.hasWicketDoor,
          onCheckedChange = { v -> onUpdateShutter { it.copy(hasWicketDoor = v) } },
          testTag = "shutter_wicket_switch",
        )
      }
    }

    val wallLength =
      when (shutter.wall) {
        WallSide.FRONT, WallSide.BACK -> room.widthIn
        WallSide.LEFT, WallSide.RIGHT -> room.lengthIn
      }
    val maxOffset = (wallLength - shutter.widthIn).coerceAtLeast(1)

    InchSliderRow(
      label = "Shutter Width",
      valueIn = shutter.widthIn,
      unit = measurementUnit,
      range = 12..wallLength.coerceAtLeast(12),
      onChange = { w -> onUpdateShutter { it.copy(widthIn = w) } },
    )

    InchSliderRow(
      label = "Wall Offset",
      valueIn = shutter.offsetIn,
      unit = measurementUnit,
      range = 0..maxOffset,
      onChange = { off -> onUpdateShutter { it.copy(offsetIn = off) } },
    )

    InchSliderRow(
      label = "Opening Height",
      valueIn = shutter.heightIn,
      unit = measurementUnit,
      range = 24..room.wallHeightIn.coerceAtLeast(24),
      onChange = { h -> onUpdateShutter { it.copy(heightIn = h) } },
    )

    HorizontalDivider()

    Text("Layout Data & Reset", style = MaterialTheme.typography.titleMedium)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = onExportJson,
        modifier = Modifier.weight(1f).testTag("export_json_button"),
      ) {
        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Export JSON")
      }
      OutlinedButton(
        onClick = onImportJson,
        modifier = Modifier.weight(1f).testTag("import_json_button"),
      ) {
        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Import JSON")
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = onClearObjects,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.weight(1f).testTag("clear_room_button"),
      ) {
        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Clear Room")
      }
      OutlinedButton(
        onClick = onResetDefault,
        modifier = Modifier.weight(1f).testTag("reset_default_button"),
      ) {
        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Reset Starter")
      }
    }

    Spacer(Modifier.height(16.dp))
  }
}

@Composable
fun FeetInchesStepper(
  label: String,
  totalInches: Int,
  minInches: Int,
  maxInches: Int,
  onChange: (Int) -> Unit,
  testTagPrefix: String,
) {
  val (ft, rem) = UnitFormat.inchesToFeetAndInches(totalInches)
  var ftText by remember(totalInches) { mutableStateOf(ft.toString()) }
  var inText by remember(totalInches) { mutableStateOf(rem.toString()) }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(12.dp),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(
          "${UnitFormat.formatFtInSpaced(totalInches)} (${totalInches}\")",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = ftText,
          onValueChange = { txt ->
            val filtered = txt.filter { it.isDigit() }.take(3)
            ftText = filtered
            val f = filtered.toIntOrNull() ?: 0
            val i = inText.toIntOrNull() ?: 0
            onChange(UnitFormat.feetAndInchesToTotal(f, i).coerceIn(minInches, maxInches))
          },
          label = { Text("ft") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f).testTag("${testTagPrefix}_ft_input"),
        )
        OutlinedTextField(
          value = inText,
          onValueChange = { txt ->
            val filtered = txt.filter { it.isDigit() }.take(2)
            inText = filtered
            val f = ftText.toIntOrNull() ?: 0
            val i = (filtered.toIntOrNull() ?: 0).coerceIn(0, 11)
            onChange(UnitFormat.feetAndInchesToTotal(f, i).coerceIn(minInches, maxInches))
          },
          label = { Text("in") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(1f).testTag("${testTagPrefix}_in_input"),
        )
        IconButton(
          onClick = { onChange((totalInches - 1).coerceIn(minInches, maxInches)) },
          modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_dec"),
        ) {
          Icon(Icons.Default.Remove, contentDescription = "Decrease $label by 1 inch")
        }
        IconButton(
          onClick = { onChange((totalInches + 1).coerceIn(minInches, maxInches)) },
          modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_inc"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Increase $label by 1 inch")
        }
      }
    }
  }
}

@Composable
private fun InchSliderRow(
  label: String,
  valueIn: Int,
  unit: MeasurementUnit,
  range: IntRange,
  onChange: (Int) -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.bodyMedium)
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = { onChange((valueIn - 1).coerceIn(range.first, range.last)) },
        ) {
          Icon(Icons.Default.Remove, contentDescription = "Decrease $label by 1 inch", modifier = Modifier.size(16.dp))
        }
        Text(
          UnitFormat.formatClearance(valueIn, unit),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        IconButton(
          onClick = { onChange((valueIn + 1).coerceIn(range.first, range.last)) },
        ) {
          Icon(Icons.Default.Add, contentDescription = "Increase $label by 1 inch", modifier = Modifier.size(16.dp))
        }
      }
    }
    Slider(
      value = valueIn.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
      onValueChange = { onChange(it.toInt().coerceIn(range.first, range.last)) },
      valueRange = range.first.toFloat()..range.last.toFloat(),
    )
  }
}

@Composable
private fun ShutterToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
