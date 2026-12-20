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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DefaultData
import com.example.model.ObjectPreset
import com.example.model.UnitFormat
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresetsAndCustomPanel(
  customPresets: List<ObjectPreset>,
  currencySymbol: String = "$",
  onAddPreset: (ObjectPreset) -> Unit,
  onDeleteCustomPreset: (String) -> Unit,
  onCreateCustomObject: (
    name: String,
    widthIn: Int,
    depthIn: Int,
    heightIn: Int,
    elevationIn: Int,
    color: String,
    category: String,
    saveAsPreset: Boolean,
    price: Double,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  var nameInput by remember { mutableStateOf("") }
  var useFeet by remember { mutableStateOf(false) }
  var widthInput by remember { mutableStateOf("36") }
  var depthInput by remember { mutableStateOf("18") }
  var heightInput by remember { mutableStateOf("36") }
  var elevationInput by remember { mutableStateOf("0") }
  var categoryInput by remember { mutableStateOf("Custom") }
  var priceInput by remember { mutableStateOf("") }
  var selectedColor by remember { mutableStateOf(DefaultData.swatchPalette.first()) }
  var saveAsPreset by remember { mutableStateOf(true) }

  Column(
    modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text("Quick Starter Presets", style = MaterialTheme.typography.titleMedium)
    Text(
      "Tap any item to place it into the room at its real dimensions.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      DefaultData.builtInPresets.forEach { preset ->
        PresetCard(preset = preset, onAdd = { onAddPreset(preset) }, onDelete = null)
      }
    }

    if (customPresets.isNotEmpty()) {
      HorizontalDivider()
      Text("Saved Custom Presets", style = MaterialTheme.typography.titleMedium)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        customPresets.forEach { preset ->
          PresetCard(
            preset = preset,
            onAdd = { onAddPreset(preset) },
            onDelete = { onDeleteCustomPreset(preset.id) },
          )
        }
      }
    }

    HorizontalDivider()

    Text("Custom Object Creator", style = MaterialTheme.typography.titleMedium)

    OutlinedTextField(
      value = nameInput,
      onValueChange = { nameInput = it },
      label = { Text("Object Name (e.g., Display Rack)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("custom_name_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Dimensions Unit", style = MaterialTheme.typography.bodyMedium)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = !useFeet,
          onClick = {
            if (useFeet) {
              widthInput = ((widthInput.toFloatOrNull() ?: 3f) * 12f).roundToInt().toString()
              depthInput = ((depthInput.toFloatOrNull() ?: 1.5f) * 12f).roundToInt().toString()
              heightInput = ((heightInput.toFloatOrNull() ?: 3f) * 12f).roundToInt().toString()
              useFeet = false
            }
          },
          label = { Text("Inches (in)") },
        )
        FilterChip(
          selected = useFeet,
          onClick = {
            if (!useFeet) {
              widthInput = String.format("%.1f", (widthInput.toFloatOrNull() ?: 36f) / 12f)
              depthInput = String.format("%.1f", (depthInput.toFloatOrNull() ?: 18f) / 12f)
              heightInput = String.format("%.1f", (heightInput.toFloatOrNull() ?: 36f) / 12f)
              useFeet = true
            }
          },
          label = { Text("Feet (ft)") },
        )
      }
    }

    val unitSuffix = if (useFeet) "ft" else "in"
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = widthInput,
        onValueChange = { widthInput = it },
        label = { Text("Width ($unitSuffix)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f).testTag("custom_width_input"),
      )
      OutlinedTextField(
        value = depthInput,
        onValueChange = { depthInput = it },
        label = { Text("Depth ($unitSuffix)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f).testTag("custom_depth_input"),
      )
      OutlinedTextField(
        value = heightInput,
        onValueChange = { heightInput = it },
        label = { Text("Height ($unitSuffix)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f).testTag("custom_height_input"),
      )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = elevationInput,
        onValueChange = { elevationInput = it.filter { c -> c.isDigit() } },
        label = { Text("Elevation (in from floor)") },
        supportingText = { Text("0\" floor, 30\"+ wall-mounted") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(1.2f).testTag("custom_elevation_input"),
      )
      OutlinedTextField(
        value = categoryInput,
        onValueChange = { categoryInput = it },
        label = { Text("Category") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("custom_category_input"),
      )
    }

    OutlinedTextField(
      value = priceInput,
      onValueChange = { raw ->
        val clean = raw.filter { it.isDigit() || it == '.' }
        if (clean.count { it == '.' } <= 1 && clean.length <= 10) {
          priceInput = clean
        }
      },
      label = { Text("Unit Price (Optional)") },
      prefix = { Text(currencySymbol) },
      placeholder = { Text("0") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      modifier = Modifier.fillMaxWidth().testTag("custom_price_input"),
    )

    Text("Color Swatch", style = MaterialTheme.typography.labelMedium)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      DefaultData.swatchPalette.forEach { hex ->
        val swatchColor = UnitFormat.parseHexColor(hex)
        val isChosen = selectedColor == hex
        Box(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .size(40.dp)
              .clip(CircleShape)
              .background(swatchColor)
              .border(
                width = if (isChosen) 3.dp else 1.dp,
                color =
                  if (isChosen) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.outline,
                shape = CircleShape,
              )
              .clickable { selectedColor = hex },
          contentAlignment = Alignment.Center,
        ) {
          if (isChosen) {
            Icon(Icons.Default.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().clickable { saveAsPreset = !saveAsPreset },
    ) {
      Checkbox(checked = saveAsPreset, onCheckedChange = { saveAsPreset = it })
      Text("Save as reusable custom preset", style = MaterialTheme.typography.bodyMedium)
    }

    Button(
      onClick = {
        val mult = if (useFeet) 12f else 1f
        val wIn = ((widthInput.toFloatOrNull() ?: 36f) * mult).roundToInt().coerceIn(2, 600)
        val dIn = ((depthInput.toFloatOrNull() ?: 18f) * mult).roundToInt().coerceIn(2, 600)
        val hIn = ((heightInput.toFloatOrNull() ?: 36f) * mult).roundToInt().coerceIn(2, 240)
        val eIn = (elevationInput.toIntOrNull() ?: 0).coerceIn(0, 200)
        onCreateCustomObject(
          nameInput.ifBlank { "Custom Object" },
          wIn,
          dIn,
          hIn,
          eIn,
          selectedColor,
          categoryInput,
          saveAsPreset,
          priceInput.toDoubleOrNull() ?: 0.0,
        )
        nameInput = ""
        priceInput = ""
      },
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_custom_object_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("Create & Place Object")
    }

    Spacer(Modifier.height(16.dp))
  }
}

@Composable
private fun PresetCard(
  preset: ObjectPreset,
  onAdd: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  Card(
    onClick = onAdd,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("preset_card_${preset.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(UnitFormat.parseHexColor(preset.color))
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(preset.name, style = MaterialTheme.typography.titleSmall)
        val elevTag = if (preset.elevationIn > 0) " · ↑${preset.elevationIn}\" elev" else ""
        Text(
          "${preset.widthIn}\"×${preset.depthIn}\"×${preset.heightIn}\" · ${preset.category}$elevTag",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (onDelete != null) {
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete preset")
        }
      }
      Icon(
        Icons.Default.Add,
        contentDescription = "Add ${preset.name}",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
