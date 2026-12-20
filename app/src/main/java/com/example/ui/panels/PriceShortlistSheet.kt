package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CurrencyOption
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.UnitFormat
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.VermilionAccent

private enum class ExportTrigger {
  SAVE_PNG,
  SHARE_PNG,
  SAVE_PDF,
  SHARE_PDF,
}

@Composable
fun PriceShortlistSheetContent(
  project: LayoutProject,
  currency: CurrencyOption,
  customCurrencySymbol: String,
  activeCurrencySymbol: String,
  detectedCurrencyInfo: String,
  unit: MeasurementUnit,
  onSelectCurrency: (CurrencyOption, String?) -> Unit,
  onDetectDeviceCurrency: () -> Unit,
  onUpdateObjectPrice: (String, Double) -> Unit,
  onSavePricedPng: (includeSpaces: Boolean, includePriceShortlist: Boolean) -> Unit,
  onSharePricedPng: (includeSpaces: Boolean, includePriceShortlist: Boolean) -> Unit,
  onSavePricedPdf: (includeSpaces: Boolean, includePriceShortlist: Boolean) -> Unit,
  onSharePricedPdf: (includeSpaces: Boolean, includePriceShortlist: Boolean) -> Unit,
  onClose: () -> Unit,
) {
  val totalCost = project.objects.sumOf { it.price }
  val pricedCount = project.objects.count { it.price > 0.0 }
  var includeSpaces by remember { mutableStateOf(true) }
  var pendingTrigger by remember { mutableStateOf<ExportTrigger?>(null) }

  fun dispatchExport(trigger: ExportTrigger, includePriceShortlist: Boolean) {
    when (trigger) {
      ExportTrigger.SAVE_PNG -> onSavePricedPng(includeSpaces, includePriceShortlist)
      ExportTrigger.SHARE_PNG -> onSharePricedPng(includeSpaces, includePriceShortlist)
      ExportTrigger.SAVE_PDF -> onSavePricedPdf(includeSpaces, includePriceShortlist)
      ExportTrigger.SHARE_PDF -> onSharePricedPdf(includeSpaces, includePriceShortlist)
    }
  }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .heightIn(max = 680.dp)
        .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Default.IosShare, contentDescription = null, tint = VermilionAccent)
        Column {
          Text("Export or Share", style = MaterialTheme.typography.titleMedium)
          Text(
            "${project.name} · Photo (PNG), PDF & Price Shortlist ($pricedCount priced)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(onClick = onClose, modifier = Modifier.testTag("export_sheet_close_button")) {
        Icon(Icons.Default.Close, contentDescription = "Close Export or Share")
      }
    }

    // Primary Layout Photo / PDF Export Card (with Spaces between Objects)
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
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
            Text("Layout Photo (PNG) or PDF", style = MaterialTheme.typography.titleSmall)
            Text(
              "Includes spaces between objects & asks before adding Price Shortlist",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = includeSpaces,
            onCheckedChange = { includeSpaces = it },
            modifier = Modifier.testTag("export_include_spaces_switch"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { pendingTrigger = ExportTrigger.SAVE_PNG },
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
            modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("save_priced_png_button"),
          ) {
            Icon(Icons.Default.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save Photo", color = Color.White, maxLines = 1)
          }
          OutlinedButton(
            onClick = { pendingTrigger = ExportTrigger.SHARE_PNG },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("share_priced_png_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share Photo", maxLines = 1)
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { pendingTrigger = ExportTrigger.SAVE_PDF },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("save_priced_pdf_button"),
          ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save PDF", maxLines = 1)
          }
          OutlinedButton(
            onClick = { pendingTrigger = ExportTrigger.SHARE_PDF },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("share_priced_pdf_button"),
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Share PDF", maxLines = 1)
          }
        }
      }
    }

    HorizontalDivider()

    // Scrollable Price Shortlist & Currency Editor
    Column(
      modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Currency selector row
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            if (detectedCurrencyInfo.isNotBlank()) "Price Shortlist Currency · Auto: $detectedCurrencyInfo"
            else "Price Shortlist Currency",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = onDetectDeviceCurrency,
            modifier = Modifier.testTag("detect_currency_button"),
          ) {
            Text("Auto-Detect", style = MaterialTheme.typography.labelSmall)
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CurrencyOption.entries.forEach { option ->
            FilterChip(
              selected = currency == option,
              onClick = { onSelectCurrency(option, null) },
              label = { Text(option.label) },
              modifier = Modifier.testTag("currency_${option.name.lowercase()}"),
            )
          }
        }

        if (currency == CurrencyOption.CUSTOM) {
          OutlinedTextField(
            value = customCurrencySymbol,
            onValueChange = { onSelectCurrency(CurrencyOption.CUSTOM, it.take(4)) },
            label = { Text("Custom Currency Symbol (e.g. C$, CHF, Rs)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_currency_input"),
          )
        }
      }

      // Total Estimate Banner
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = ClearanceGreen.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ClearanceGreen.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              "Estimated Project Total",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              "${project.objects.size} items · ${UnitFormat.formatRoomSizeBadge(project.room.widthIn, project.room.lengthIn, unit)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = UnitFormat.formatPrice(totalCost, activeCurrencySymbol),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = ClearanceGreen,
            modifier = Modifier.testTag("price_shortlist_total"),
          )
        }
      }

      // Itemized List
      if (project.objects.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            "No furniture or fixtures in this layout yet. Place objects in the room to build your price shortlist.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }
      } else {
        project.objects.forEachIndexed { idx, obj ->
          PriceShortlistRow(
            indexNum = idx + 1,
            obj = obj,
            unit = unit,
            currencySymbol = activeCurrencySymbol,
            onPriceChange = { newPrice -> onUpdateObjectPrice(obj.id, newPrice) },
          )
        }
      }
      Spacer(Modifier.height(6.dp))
    }
  }

  pendingTrigger?.let { trigger ->
    AlertDialog(
      onDismissRequest = { pendingTrigger = null },
      title = { Text("Include Price Shortlist?") },
      text = {
        Text(
          "Your layout export${if (includeSpaces) " includes spaces between objects" else ""}. Do you also want the itemized Price Shortlist (${UnitFormat.formatPrice(totalCost, activeCurrencySymbol)}) included?",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            pendingTrigger = null
            dispatchExport(trigger, includePriceShortlist = true)
          },
          colors = ButtonDefaults.buttonColors(containerColor = VermilionAccent),
          modifier = Modifier.testTag("confirm_include_price_shortlist"),
        ) {
          Text("Include Price Shortlist", color = Color.White)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = {
            pendingTrigger = null
            dispatchExport(trigger, includePriceShortlist = false)
          },
          modifier = Modifier.testTag("confirm_layout_only_export"),
        ) {
          Text("Layout Only")
        }
      },
    )
  }
}

@Composable
private fun PriceShortlistRow(
  indexNum: Int,
  obj: LayoutObject,
  unit: MeasurementUnit,
  currencySymbol: String,
  onPriceChange: (Double) -> Unit,
) {
  var priceInput by remember(obj.id) {
    mutableStateOf(
      if (obj.price <= 0.0) ""
      else if (obj.price % 1.0 == 0.0) obj.price.toLong().toString()
      else obj.price.toString(),
    )
  }

  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("price_row_${obj.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(24.dp)
            .clip(CircleShape)
            .background(UnitFormat.parseHexColor(obj.color).copy(alpha = 0.22f))
            .border(1.5.dp, UnitFormat.parseHexColor(obj.color), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text("$indexNum", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          obj.name,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          "${obj.category} · ${UnitFormat.formatObjectSizeTag(obj.effectiveWidthIn, obj.effectiveDepthIn, unit)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedTextField(
        value = priceInput,
        onValueChange = { raw ->
          val clean = raw.filter { it.isDigit() || it == '.' }
          val dotCount = clean.count { it == '.' }
          if (dotCount <= 1 && clean.length <= 10) {
            priceInput = clean
            onPriceChange(clean.toDoubleOrNull() ?: 0.0)
          }
        },
        prefix = { Text(currencySymbol, style = MaterialTheme.typography.labelMedium) },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.width(112.dp).testTag("price_input_${obj.id}"),
      )
    }
  }
}
