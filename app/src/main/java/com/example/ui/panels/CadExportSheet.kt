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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.CadExporter
import com.example.data.CadFormat
import com.example.data.CadScaleUnit
import com.example.model.LayoutProject
import com.example.ui.theme.VermilionAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CadExportSheetContent(
  projects: List<LayoutProject>,
  initialProjectId: String?,
  onSaveCadFile: (projectId: String, format: CadFormat, scaleUnit: CadScaleUnit) -> Unit,
  onShareCadFile: (projectId: String, format: CadFormat, scaleUnit: CadScaleUnit) -> Unit,
  onClose: () -> Unit,
) {
  var selectedProjectId by remember(initialProjectId) {
    mutableStateOf(initialProjectId ?: projects.firstOrNull()?.id.orEmpty())
  }
  var selectedFormat by remember { mutableStateOf(CadFormat.DXF_2D) }
  var selectedScale by remember { mutableStateOf(CadScaleUnit.INCHES) }

  val targetProject =
    projects.find { it.id == selectedProjectId } ?: projects.firstOrNull()

  val previewSnippet =
    remember(targetProject, selectedFormat, selectedScale) {
      if (targetProject == null) ""
      else CadExporter.export(targetProject, selectedFormat, selectedScale).lines().take(16).joinToString("\n")
    }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(max = 620.dp)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Default.Architecture, contentDescription = null, tint = VermilionAccent)
        Column {
          Text("CAD Export & Save", style = MaterialTheme.typography.titleMedium)
          Text(
            "AutoCAD, LibreCAD, SketchUp, Blender & Illustrator",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Close CAD Export")
      }
    }

    if (projects.size > 1) {
      Text("Project to Export", style = MaterialTheme.typography.labelMedium)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        projects.forEach { proj ->
          FilterChip(
            selected = proj.id == selectedProjectId,
            onClick = { selectedProjectId = proj.id },
            label = { Text("${proj.name} (${proj.category.label})") },
          )
        }
      }
    }

    Text("CAD Format", style = MaterialTheme.typography.labelMedium)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      CadFormat.entries.forEach { fmt ->
        val active = selectedFormat == fmt
        Surface(
          onClick = { selectedFormat = fmt },
          shape = RoundedCornerShape(12.dp),
          color =
            if (active) VermilionAccent.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border =
            BorderStroke(
              width = if (active) 1.5.dp else 1.dp,
              color = if (active) VermilionAccent else MaterialTheme.colorScheme.outline,
            ),
          modifier = Modifier.fillMaxWidth().testTag("cad_format_${fmt.extension}"),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(fmt.label, style = MaterialTheme.typography.titleSmall)
            Text(
              fmt.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    Text("Physical CAD Scale Unit", style = MaterialTheme.typography.labelMedium)
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      CadScaleUnit.entries.forEach { scale ->
        FilterChip(
          selected = selectedScale == scale,
          onClick = { selectedScale = scale },
          label = { Text(scale.label) },
        )
      }
    }

    if (previewSnippet.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Text(
          previewSnippet,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.fillMaxWidth().padding(10.dp),
        )
      }
    }

    if (targetProject != null) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = { onSaveCadFile(targetProject.id, selectedFormat, selectedScale) },
          colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
          modifier = Modifier.weight(1f).testTag("cad_save_file_button"),
        ) {
          Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
          Spacer(Modifier.width(6.dp))
          Text("Save .${selectedFormat.extension.uppercase()}", color = Color.White)
        }
        OutlinedButton(
          onClick = { onShareCadFile(targetProject.id, selectedFormat, selectedScale) },
          modifier = Modifier.weight(1f).testTag("cad_share_file_button"),
        ) {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Share CAD")
        }
      }
    }
  }
}
