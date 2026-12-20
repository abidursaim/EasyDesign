package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.domain.GeometryEngine
import com.example.model.DoorSwingType
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.UnitFormat
import com.example.model.WallSide
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object PricedLayoutExporter {

  private const val BASE_WIDTH = 1240
  private const val BASE_HEIGHT = 1754
  private const val MARGIN = 64f

  fun renderPricedLayoutPng(
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
  ): ByteArray {
    val objects = project.objects
    val rowHeight = 46f
    val headerAndPlanHeight = 960f
    val tableHeaderAndFooterHeight = 200f
    val neededHeight =
      max(
        BASE_HEIGHT.toFloat(),
        headerAndPlanHeight + tableHeaderAndFooterHeight + objects.size * rowHeight + 80f,
      ).toInt()

    val bitmap = Bitmap.createBitmap(BASE_WIDTH, neededHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawFullSheet(
      canvas = canvas,
      width = BASE_WIDTH.toFloat(),
      height = neededHeight.toFloat(),
      project = project,
      currencySymbol = currencySymbol,
      unit = unit,
      rowsToDraw = objects.mapIndexed { idx, obj -> idx + 1 to obj },
      showPlan = true,
      showTotals = true,
    )
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    bitmap.recycle()
    return out.toByteArray()
  }

  fun renderPricedLayoutPdf(
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
  ): ByteArray {
    val doc = PdfDocument()
    val objects = project.objects
    val indexed = objects.mapIndexed { idx, obj -> idx + 1 to obj }

    // Draw onto crisp 1240x1754 logical coordinates scaled onto standard A4 (595x842)
    val firstPageMaxRows = 12
    val nextPageMaxRows = 28
    val firstSlice = indexed.take(firstPageMaxRows)
    val remaining = indexed.drop(firstPageMaxRows)
    val extraPages =
      if (remaining.isEmpty()) emptyList()
      else remaining.chunked(nextPageMaxRows)

    val pageW = 595
    val pageH = 842
    val scale = pageW.toFloat() / BASE_WIDTH.toFloat()

    run {
      val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
      val page = doc.startPage(pageInfo)
      val canvas = page.canvas
      canvas.save()
      canvas.scale(scale, scale)
      drawFullSheet(
        canvas = canvas,
        width = BASE_WIDTH.toFloat(),
        height = BASE_HEIGHT.toFloat(),
        project = project,
        currencySymbol = currencySymbol,
        unit = unit,
        rowsToDraw = firstSlice,
        showPlan = true,
        showTotals = extraPages.isEmpty(),
      )
      canvas.restore()
      doc.finishPage(page)
    }

    extraPages.forEachIndexed { pageIdx, slice ->
      val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 2).create()
      val page = doc.startPage(pageInfo)
      val canvas = page.canvas
      canvas.save()
      canvas.scale(scale, scale)
      drawContinuationSheet(
        canvas = canvas,
        width = BASE_WIDTH.toFloat(),
        height = BASE_HEIGHT.toFloat(),
        project = project,
        currencySymbol = currencySymbol,
        unit = unit,
        rowsToDraw = slice,
        showTotals = pageIdx == extraPages.lastIndex,
      )
      canvas.restore()
      doc.finishPage(page)
    }

    val out = ByteArrayOutputStream()
    doc.writeTo(out)
    doc.close()
    return out.toByteArray()
  }

  private fun drawFullSheet(
    canvas: Canvas,
    width: Float,
    height: Float,
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
    rowsToDraw: List<Pair<Int, LayoutObject>>,
    showPlan: Boolean,
    showTotals: Boolean,
  ) {
    canvas.drawColor(Color.WHITE)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 34f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#52525B")
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val monoPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 18f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    // Top Accent Header Bar
    val totalCost = project.objects.sumOf { it.price }
    val headerRect = RectF(MARGIN, MARGIN, width - MARGIN, MARGIN + 116f)
    fillPaint.color = Color.parseColor("#F8FAFC")
    canvas.drawRoundRect(headerRect, 18f, 18f, fillPaint)
    strokePaint.color = Color.parseColor("#E4E4E7")
    strokePaint.strokeWidth = 2f
    canvas.drawRoundRect(headerRect, 18f, 18f, strokePaint)

    canvas.drawText("EasyDesign  •  2D Layout & Price Sheet", MARGIN + 26f, MARGIN + 46f, titlePaint)
    val roomDim = UnitFormat.formatRoomSizeBadge(project.room.widthIn, project.room.lengthIn, unit)
    val ceilDim = UnitFormat.formatDimension(project.room.wallHeightIn, unit)
    canvas.drawText(
      "${project.name} (${project.category.label})   •   $roomDim   •   Ceiling $ceilDim",
      MARGIN + 26f,
      MARGIN + 84f,
      subPaint,
    )

    // Total badge on top-right
    val totalStr = UnitFormat.formatPrice(totalCost, currencySymbol)
    val badgeW = max(250f, titlePaint.measureText(totalStr) + 72f)
    val totalBox = RectF(width - MARGIN - badgeW - 18f, MARGIN + 18f, width - MARGIN - 18f, MARGIN + 98f)
    fillPaint.color = Color.parseColor("#0F766E")
    canvas.drawRoundRect(totalBox, 14f, 14f, fillPaint)
    val badgeLblPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCFBF1")
        textSize = 15f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val badgeValPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 28f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }
    canvas.drawText("ESTIMATED TOTAL", totalBox.right - 20f, totalBox.top + 30f, badgeLblPaint)
    canvas.drawText(totalStr, totalBox.right - 20f, totalBox.bottom - 20f, badgeValPaint)

    var cursorY = MARGIN + 140f

    if (showPlan) {
      val planCardH = 720f
      val planCard = RectF(MARGIN, cursorY, width - MARGIN, cursorY + planCardH)
      fillPaint.color = Color.parseColor("#FBFBFB")
      canvas.drawRoundRect(planCard, 18f, 18f, fillPaint)
      strokePaint.color = Color.parseColor("#E4E4E7")
      strokePaint.strokeWidth = 2f
      canvas.drawRoundRect(planCard, 18f, 18f, strokePaint)

      drawFloorPlanIntoBox(
        canvas = canvas,
        bounds = RectF(planCard.left + 84f, planCard.top + 66f, planCard.right - 56f, planCard.bottom - 76f),
        project = project,
        currencySymbol = currencySymbol,
        unit = unit,
      )

      // Overall space summary bar along bottom of floor plan card
      val clearances = GeometryEngine.computeAllClearances(project.objects, project.room)
      val metrics = GeometryEngine.computeOverallSpaceMetrics(project.objects, project.room, clearances)
      val summaryText =
        "Floor: ${UnitFormat.formatArea(metrics.totalAreaSqIn, unit)}   |   " +
          "Occupied: ${UnitFormat.formatArea(metrics.occupiedAreaSqIn, unit)}   |   " +
          "Free: ${UnitFormat.formatArea(metrics.freeAreaSqIn, unit)} (${metrics.freePercent}%)" +
          (metrics.tightestGapIn?.let { "   |   Tightest Gap: ${UnitFormat.formatDimension(it, unit)}" } ?: "")
      subPaint.textSize = 18f
      subPaint.textAlign = Paint.Align.CENTER
      canvas.drawText(summaryText, planCard.centerX(), planCard.bottom - 22f, subPaint)
      subPaint.textAlign = Paint.Align.LEFT

      cursorY += planCardH + 28f
    }

    drawPriceTable(
      canvas = canvas,
      startX = MARGIN,
      startY = cursorY,
      tableWidth = width - MARGIN * 2f,
      rowsToDraw = rowsToDraw,
      totalCount = project.objects.size,
      totalCost = totalCost,
      currencySymbol = currencySymbol,
      unit = unit,
      showTotals = showTotals,
    )

    drawSheetFooter(canvas, width, height, monoPaint)
  }

  private fun drawContinuationSheet(
    canvas: Canvas,
    width: Float,
    height: Float,
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
    rowsToDraw: List<Pair<Int, LayoutObject>>,
    showTotals: Boolean,
  ) {
    canvas.drawColor(Color.WHITE)
    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 28f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val monoPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#52525B")
        textSize = 18f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }
    canvas.drawText("EasyDesign  •  ${project.name} — Price Shortlist (Continued)", MARGIN, MARGIN + 34f, titlePaint)
    drawPriceTable(
      canvas = canvas,
      startX = MARGIN,
      startY = MARGIN + 68f,
      tableWidth = width - MARGIN * 2f,
      rowsToDraw = rowsToDraw,
      totalCount = project.objects.size,
      totalCost = project.objects.sumOf { it.price },
      currencySymbol = currencySymbol,
      unit = unit,
      showTotals = showTotals,
    )
    drawSheetFooter(canvas, width, height, monoPaint)
  }

  private fun drawFloorPlanIntoBox(
    canvas: Canvas,
    bounds: RectF,
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
  ) {
    val room = project.room
    val rwIn = room.widthIn.coerceAtLeast(1).toFloat()
    val rlIn = room.lengthIn.coerceAtLeast(1).toFloat()
    val scale = min(bounds.width() / rwIn, bounds.height() / rlIn)
    val drawnW = rwIn * scale
    val drawnH = rlIn * scale
    val ox = bounds.left + (bounds.width() - drawnW) / 2f
    val oy = bounds.top + (bounds.height() - drawnH) / 2f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    val monoPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }

    // Room floor
    fillPaint.color = Color.WHITE
    canvas.drawRect(ox, oy, ox + drawnW, oy + drawnH, fillPaint)

    // 12" subtle grid
    linePaint.color = Color.parseColor("#E4E4E7")
    linePaint.strokeWidth = 1.2f
    for (ix in 12 until room.widthIn step 12) {
      val x = ox + ix * scale
      canvas.drawLine(x, oy, x, oy + drawnH, linePaint)
    }
    for (iy in 12 until room.lengthIn step 12) {
      val y = oy + iy * scale
      canvas.drawLine(ox, y, ox + drawnW, y, linePaint)
    }

    // Room walls
    linePaint.color = Color.parseColor("#18181B")
    linePaint.strokeWidth = max(3f, scale * 0.42f)
    canvas.drawRect(ox, oy, ox + drawnW, oy + drawnH, linePaint)

    // Top & left dimensions
    monoPaint.color = Color.parseColor("#3F3F46")
    monoPaint.textSize = 20f
    canvas.drawText(UnitFormat.formatDimension(room.widthIn, unit), ox + drawnW / 2f, oy - 16f, monoPaint)
    canvas.save()
    canvas.rotate(-90f, ox - 24f, oy + drawnH / 2f)
    canvas.drawText(UnitFormat.formatDimension(room.lengthIn, unit), ox - 24f, oy + drawnH / 2f + 6f, monoPaint)
    canvas.restore()

    // Shutter / door opening indicator
    val sh = project.shutter
    val off = sh.offsetIn * scale
    val sw = sh.widthIn * scale
    val (sx1, sy1, sx2, sy2) =
      when (sh.wall) {
        WallSide.FRONT -> floatArrayOf(ox + off, oy + drawnH, ox + off + sw, oy + drawnH)
        WallSide.BACK -> floatArrayOf(ox + off, oy, ox + off + sw, oy)
        WallSide.LEFT -> floatArrayOf(ox, oy + off, ox, oy + off + sw)
        WallSide.RIGHT -> floatArrayOf(ox + drawnW, oy + off, ox + drawnW, oy + off + sw)
      }
    linePaint.color = Color.WHITE
    linePaint.strokeWidth = max(5f, scale * 0.6f)
    canvas.drawLine(sx1, sy1, sx2, sy2, linePaint)
    linePaint.color = Color.parseColor("#D97706")
    linePaint.strokeWidth = max(3.5f, scale * 0.45f)
    if (sh.swingType == DoorSwingType.ARCHWAY) {
      linePaint.pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
    }
    canvas.drawLine(sx1, sy1, sx2, sy2, linePaint)
    linePaint.pathEffect = null
    monoPaint.color = Color.parseColor("#B45309")
    monoPaint.textSize = 15f
    val labelOffsetY = if (sh.wall == WallSide.BACK) -12f else 22f
    canvas.drawText(sh.swingType.shortLabel, (sx1 + sx2) / 2f, (sy1 + sy2) / 2f + labelOffsetY, monoPaint)

    // Placed objects with numbered badges and prices
    project.objects.sortedBy { it.elevationIn }.forEachIndexed { _, obj ->
      val indexNum = project.objects.indexOfFirst { it.id == obj.id } + 1
      val left = ox + obj.xIn * scale
      val top = oy + obj.yIn * scale
      val w = obj.effectiveWidthIn * scale
      val h = obj.effectiveDepthIn * scale
      val baseColorInt = safeParseColor(obj.color)

      fillPaint.color =
        Color.argb(
          42,
          Color.red(baseColorInt),
          Color.green(baseColorInt),
          Color.blue(baseColorInt),
        )
      canvas.drawRect(left, top, left + w, top + h, fillPaint)

      linePaint.color = baseColorInt
      linePaint.strokeWidth = 2.4f
      linePaint.pathEffect =
        if (obj.elevationIn > 0) DashPathEffect(floatArrayOf(10f, 6f), 0f) else null
      canvas.drawRect(left, top, left + w, top + h, linePaint)
      linePaint.pathEffect = null

      val cx = left + w / 2f
      val cy = top + h / 2f
      val priceLabel = UnitFormat.formatPrice(obj.price, currencySymbol)
      val tag = "[$indexNum] ${obj.name}"

      if (w >= 54f && h >= 32f) {
        textPaint.color = Color.parseColor("#18181B")
        textPaint.textSize = min(20f, max(12f, min(w, h) * 0.24f))
        val maxChars = max(5, (w / (textPaint.textSize * 0.56f)).toInt())
        val trimmed = if (tag.length > maxChars) tag.take(maxChars - 1) + "…" else tag
        canvas.drawText(trimmed, cx, cy - if (h >= 54f) 4f else -5f, textPaint)
        if (h >= 54f) {
          monoPaint.color = Color.parseColor("#0F766E")
          monoPaint.textSize = min(18f, max(11f, textPaint.textSize * 0.88f))
          val secondLine = if (obj.price > 0.0) priceLabel else UnitFormat.formatObjectSizeTag(obj.effectiveWidthIn, obj.effectiveDepthIn, unit)
          canvas.drawText(secondLine, cx, cy + textPaint.textSize + 2f, monoPaint)
        }
      } else {
        textPaint.color = baseColorInt
        textPaint.textSize = 14f
        canvas.drawText("[$indexNum]", cx, cy + 5f, textPaint)
      }
    }
  }

  private fun drawPriceTable(
    canvas: Canvas,
    startX: Float,
    startY: Float,
    tableWidth: Float,
    rowsToDraw: List<Pair<Int, LayoutObject>>,
    totalCount: Int,
    totalCost: Double,
    currencySymbol: String,
    unit: MeasurementUnit,
    showTotals: Boolean,
  ) {
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val borderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#E4E4E7")
        strokeWidth = 1.5f
      }
    val headPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val cellPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 19f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val boldCellPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 19f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val monoRightPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 19f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }

    // Section title
    val sectionPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        textSize = 24f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("Price Shortlist ($totalCount items)", startX, startY + 24f, sectionPaint)

    var y = startY + 44f
    val headerH = 44f
    fillPaint.color = Color.parseColor("#18181B")
    canvas.drawRoundRect(RectF(startX, y, startX + tableWidth, y + headerH), 10f, 10f, fillPaint)

    val colNum = startX + 20f
    val colName = startX + 82f
    val colCat = startX + tableWidth * 0.46f
    val colDim = startX + tableWidth * 0.62f
    val colPriceRight = startX + tableWidth - 20f

    canvas.drawText("#", colNum, y + 29f, headPaint)
    canvas.drawText("ITEM", colName, y + 29f, headPaint)
    canvas.drawText("CATEGORY", colCat, y + 29f, headPaint)
    canvas.drawText("SIZE (W×D×H)", colDim, y + 29f, headPaint)
    headPaint.textAlign = Paint.Align.RIGHT
    canvas.drawText("PRICE ($currencySymbol)", colPriceRight, y + 29f, headPaint)
    headPaint.textAlign = Paint.Align.LEFT

    y += headerH + 4f
    val rowH = 44f

    if (rowsToDraw.isEmpty()) {
      fillPaint.color = Color.parseColor("#FAFAFA")
      canvas.drawRect(startX, y, startX + tableWidth, y + rowH, fillPaint)
      canvas.drawText("No objects placed in this layout yet.", colName, y + 29f, cellPaint)
      y += rowH
    } else {
      rowsToDraw.forEachIndexed { idx, (num, obj) ->
        fillPaint.color =
          if (idx % 2 == 0) Color.parseColor("#FAFAFA") else Color.WHITE
        canvas.drawRect(startX, y, startX + tableWidth, y + rowH, fillPaint)
        canvas.drawLine(startX, y + rowH, startX + tableWidth, y + rowH, borderPaint)

        // Color dot + index
        fillPaint.color = safeParseColor(obj.color)
        canvas.drawCircle(colNum + 8f, y + rowH / 2f, 7f, fillPaint)
        canvas.drawText("$num", colNum + 24f, y + 29f, boldCellPaint)

        val safeName = if (obj.name.length > 26) obj.name.take(25) + "…" else obj.name
        canvas.drawText(safeName, colName, y + 29f, boldCellPaint)
        canvas.drawText(obj.category, colCat, y + 29f, cellPaint)
        val dimLabel =
          "${UnitFormat.formatDimension(obj.widthIn, unit)} × ${UnitFormat.formatDimension(obj.depthIn, unit)} × ${UnitFormat.formatDimension(obj.heightIn, unit)}"
        canvas.drawText(dimLabel, colDim, y + 29f, cellPaint)
        canvas.drawText(UnitFormat.formatPrice(obj.price, currencySymbol), colPriceRight, y + 29f, monoRightPaint)

        y += rowH
      }
    }

    if (showTotals) {
      y += 10f
      val footerH = 54f
      val footerRect = RectF(startX, y, startX + tableWidth, y + footerH)
      fillPaint.color = Color.parseColor("#ECFEFF")
      canvas.drawRoundRect(footerRect, 12f, 12f, fillPaint)
      borderPaint.color = Color.parseColor("#0F766E")
      borderPaint.strokeWidth = 2f
      canvas.drawRoundRect(footerRect, 12f, 12f, borderPaint)

      boldCellPaint.color = Color.parseColor("#0F766E")
      boldCellPaint.textSize = 22f
      canvas.drawText("FULL PROJECT ESTIMATE ($totalCount items)", colNum, y + 35f, boldCellPaint)
      monoRightPaint.color = Color.parseColor("#0F766E")
      monoRightPaint.textSize = 25f
      canvas.drawText(UnitFormat.formatPrice(totalCost, currencySymbol), colPriceRight, y + 36f, monoRightPaint)
    }
  }

  private fun drawSheetFooter(canvas: Canvas, width: Float, height: Float, paint: Paint) {
    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    paint.color = Color.parseColor("#71717A")
    paint.textSize = 15f
    paint.textAlign = Paint.Align.LEFT
    canvas.drawText("Exported from EasyDesign • All measurements and costs in active workspace units", MARGIN, height - 28f, paint)
    paint.textAlign = Paint.Align.RIGHT
    canvas.drawText(stamp, width - MARGIN, height - 28f, paint)
    paint.textAlign = Paint.Align.LEFT
  }

  private fun safeParseColor(hex: String): Int {
    return try {
      Color.parseColor(if (hex.startsWith("#")) hex else "#$hex")
    } catch (_: Exception) {
      Color.parseColor("#0F766E")
    }
  }
}
