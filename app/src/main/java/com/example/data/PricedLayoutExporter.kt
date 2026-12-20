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
import com.example.model.ClearanceGap
import com.example.model.Direction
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object PricedLayoutExporter {

  private const val BASE_WIDTH = 1240
  private const val BASE_HEIGHT = 1754
  private const val MARGIN = 64f

  fun renderLayoutPng(
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
    includeSpaces: Boolean = true,
    includePriceShortlist: Boolean = true,
  ): ByteArray {
    val objects = project.objects
    val neededHeight =
      if (includePriceShortlist) {
        val rowHeight = 46f
        val headerAndPlanHeight = 960f
        val tableHeaderAndFooterHeight = 200f
        max(
          BASE_HEIGHT.toFloat(),
          headerAndPlanHeight + tableHeaderAndFooterHeight + objects.size * rowHeight + 80f,
        ).toInt()
      } else {
        BASE_HEIGHT
      }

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
      showTotals = includePriceShortlist,
      includeSpaces = includeSpaces,
      includePriceShortlist = includePriceShortlist,
    )
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    bitmap.recycle()
    return out.toByteArray()
  }

  fun renderLayoutPdf(
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
    includeSpaces: Boolean = true,
    includePriceShortlist: Boolean = true,
  ): ByteArray {
    val doc = PdfDocument()
    try {
      val objects = project.objects
      val indexed = objects.mapIndexed { idx, obj -> idx + 1 to obj }

      val pageW = 595
      val pageH = 842
      val scale = pageW.toFloat() / BASE_WIDTH.toFloat()

      if (!includePriceShortlist) {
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
          rowsToDraw = emptyList(),
          showPlan = true,
          showTotals = false,
          includeSpaces = includeSpaces,
          includePriceShortlist = false,
        )
        canvas.restore()
        doc.finishPage(page)
      } else {
        val firstPageMaxRows = 12
        val nextPageMaxRows = 28
        val firstSlice = indexed.take(firstPageMaxRows)
        val remaining = indexed.drop(firstPageMaxRows)
        val extraPages =
          if (remaining.isEmpty()) emptyList()
          else remaining.chunked(nextPageMaxRows)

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
            includeSpaces = includeSpaces,
            includePriceShortlist = true,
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
      }

      val out = ByteArrayOutputStream()
      doc.writeTo(out)
      return out.toByteArray()
    } finally {
      doc.close()
    }
  }

  fun renderPricedLayoutPng(
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
  ): ByteArray =
    renderLayoutPng(
      project = project,
      currencySymbol = currencySymbol,
      unit = unit,
      includeSpaces = true,
      includePriceShortlist = true,
    )

  fun renderPricedLayoutPdf(
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
  ): ByteArray =
    renderLayoutPdf(
      project = project,
      currencySymbol = currencySymbol,
      unit = unit,
      includeSpaces = true,
      includePriceShortlist = true,
    )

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
    includeSpaces: Boolean,
    includePriceShortlist: Boolean,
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
    canvas.drawRoundRect(headerRect, 14f, 14f, fillPaint)
    strokePaint.color = Color.parseColor("#E4E4E7")
    strokePaint.strokeWidth = 2f
    canvas.drawRoundRect(headerRect, 14f, 14f, strokePaint)

    val titleText =
      when {
        includePriceShortlist -> "EasyDesign  •  2D Layout & Price Shortlist"
        includeSpaces -> "EasyDesign  •  2D Layout & Object Spaces"
        else -> "EasyDesign  •  2D Floor Plan"
      }
    canvas.drawText(titleText, MARGIN + 26f, MARGIN + 46f, titlePaint)
    val roomDim = UnitFormat.formatRoomSizeBadge(project.room.widthIn, project.room.lengthIn, unit)
    val ceilDim = UnitFormat.formatDimension(project.room.wallHeightIn, unit)
    canvas.drawText(
      "${project.name} (${project.category.label})   •   $roomDim   •   Ceiling $ceilDim",
      MARGIN + 26f,
      MARGIN + 84f,
      subPaint,
    )

    if (includePriceShortlist) {
      val totalStr = UnitFormat.formatPrice(totalCost, currencySymbol)
      val badgeW = max(250f, titlePaint.measureText(totalStr) + 72f)
      val totalBox = RectF(width - MARGIN - badgeW - 18f, MARGIN + 18f, width - MARGIN - 18f, MARGIN + 98f)
      fillPaint.color = Color.parseColor("#0F766E")
      canvas.drawRoundRect(totalBox, 12f, 12f, fillPaint)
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
    }

    var cursorY = MARGIN + 140f

    if (showPlan) {
      val planCardH = if (includePriceShortlist) 720f else (height - cursorY - MARGIN - 56f).coerceAtLeast(820f)
      val planCard = RectF(MARGIN, cursorY, width - MARGIN, cursorY + planCardH)
      fillPaint.color = Color.parseColor("#FBFBFB")
      canvas.drawRoundRect(planCard, 14f, 14f, fillPaint)
      strokePaint.color = Color.parseColor("#E4E4E7")
      strokePaint.strokeWidth = 2f
      canvas.drawRoundRect(planCard, 14f, 14f, strokePaint)

      drawFloorPlanIntoBox(
        canvas = canvas,
        bounds = RectF(planCard.left + 84f, planCard.top + 66f, planCard.right - 56f, planCard.bottom - 76f),
        project = project,
        currencySymbol = currencySymbol,
        unit = unit,
        includeSpaces = includeSpaces,
        includePrices = includePriceShortlist,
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

    if (includePriceShortlist) {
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
    }

    drawSheetFooter(canvas, width, height, monoPaint, includePriceShortlist)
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
    drawSheetFooter(canvas, width, height, monoPaint, includePriceShortlist = true)
  }

  private fun drawFloorPlanIntoBox(
    canvas: Canvas,
    bounds: RectF,
    project: LayoutProject,
    currencySymbol: String,
    unit: MeasurementUnit,
    includeSpaces: Boolean,
    includePrices: Boolean,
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
    canvas.drawText("${sh.swingType.shortLabel} ${UnitFormat.formatDimension(sh.widthIn, unit)}", (sx1 + sx2) / 2f, (sy1 + sy2) / 2f + labelOffsetY, monoPaint)

    // Placed objects with vertical-aware centered labels
    project.objects.sortedBy { it.elevationIn }.forEach { obj ->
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
      val isVertical = h > w * 1.15f
      val spanAlong = if (isVertical) h else w
      val spanAcross = if (isVertical) w else h

      val tag = if (includePrices) "[$indexNum] ${obj.name}" else obj.name
      val secondLine =
        if (includePrices && obj.price > 0.0) {
          UnitFormat.formatPrice(obj.price, currencySymbol)
        } else {
          UnitFormat.formatObjectSizeTag(obj.effectiveWidthIn, obj.effectiveDepthIn, unit)
        }

      if (spanAlong >= 44f && spanAcross >= 22f) {
        if (isVertical) {
          canvas.save()
          canvas.rotate(-90f, cx, cy)
        }
        val titleSize = min(22f, max(11f, min(spanAcross * 0.34f, spanAlong * 0.18f)))
        textPaint.color = Color.parseColor("#18181B")
        textPaint.textSize = titleSize
        val maxChars = max(4, ((spanAlong * 0.88f) / (titleSize * 0.56f)).toInt())
        val trimmed = if (tag.length > maxChars) tag.take((maxChars - 1).coerceAtLeast(2)) + "…" else tag

        if (spanAcross >= 40f) {
          canvas.drawText(trimmed, cx, cy - titleSize * 0.28f, textPaint)
          monoPaint.color = if (includePrices && obj.price > 0.0) Color.parseColor("#0F766E") else Color.parseColor("#3F3F46")
          monoPaint.textSize = min(18f, max(10f, titleSize * 0.84f))
          canvas.drawText(secondLine, cx, cy + monoPaint.textSize * 0.96f, monoPaint)
        } else {
          val compactLine = if (("$trimmed $secondLine").length <= maxChars) "$trimmed $secondLine" else trimmed
          canvas.drawText(compactLine, cx, cy + titleSize * 0.35f, textPaint)
        }

        if (isVertical) {
          canvas.restore()
        }
      } else if (includePrices) {
        textPaint.color = baseColorInt
        textPaint.textSize = 14f
        canvas.drawText("[$indexNum]", cx, cy + 5f, textPaint)
      }
    }

    // Spaces between objects and walls
    if (includeSpaces && project.objects.isNotEmpty()) {
      drawExportClearances(canvas, project, ox, oy, scale, unit)
    }
  }

  private fun drawExportClearances(
    canvas: Canvas,
    project: LayoutProject,
    ox: Float,
    oy: Float,
    scale: Float,
    unit: MeasurementUnit,
  ) {
    val clearancesMap = GeometryEngine.computeAllClearances(project.objects, project.room)
    val drawnSegments = mutableSetOf<String>()

    val gapLinePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
      }
    val tickPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
      }
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val pillTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 15f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }

    fun segmentKey(gap: ClearanceGap): String {
      val ax = gap.startX.toInt()
      val ay = gap.startY.toInt()
      val bx = gap.endX.toInt()
      val by = gap.endY.toInt()
      return if (ax < bx || (ax == bx && ay <= by)) "$ax,$ay-$bx,$by" else "$bx,$by-$ax,$ay"
    }

    for (obj in project.objects) {
      val clearances = clearancesMap[obj.id] ?: continue
      for (gap in clearances.all) {
        if (gap.distanceIn <= 0) continue
        val key = segmentKey(gap)
        if (!drawnSegments.add(key)) continue

        val x1 = ox + gap.startX * scale
        val y1 = oy + gap.startY * scale
        val x2 = ox + gap.endX * scale
        val y2 = oy + gap.endY * scale
        val segPx = max(abs(x2 - x1), abs(y2 - y1))
        if (segPx < 16f) continue

        val color =
          when {
            gap.distanceIn >= 30 -> Color.parseColor("#16A34A")
            gap.distanceIn >= 24 -> Color.parseColor("#D97706")
            else -> Color.parseColor("#DC2626")
          }

        gapLinePaint.color = color
        tickPaint.color = color
        canvas.drawLine(x1, y1, x2, y2, gapLinePaint)

        val tickHalf = 5.5f
        when (gap.direction) {
          Direction.LEFT, Direction.RIGHT -> {
            canvas.drawLine(x1, y1 - tickHalf, x1, y1 + tickHalf, tickPaint)
            canvas.drawLine(x2, y2 - tickHalf, x2, y2 + tickHalf, tickPaint)
          }
          Direction.TOP, Direction.BOTTOM -> {
            canvas.drawLine(x1 - tickHalf, y1, x1 + tickHalf, y1, tickPaint)
            canvas.drawLine(x2 - tickHalf, y2, x2 + tickHalf, y2, tickPaint)
          }
        }

        val label = UnitFormat.formatDimension(gap.distanceIn, unit)
        val textW = pillTextPaint.measureText(label)
        val boxW = textW + 16f
        val boxH = pillTextPaint.textSize + 10f
        val mx = (x1 + x2) / 2f
        val my = (y1 + y2) / 2f
        val pillRect = RectF(mx - boxW / 2f, my - boxH / 2f, mx + boxW / 2f, my + boxH / 2f)
        pillPaint.color = color
        canvas.drawRoundRect(pillRect, 8f, 8f, pillPaint)
        canvas.drawText(label, mx, my + pillTextPaint.textSize * 0.34f, pillTextPaint)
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

  private fun drawSheetFooter(
    canvas: Canvas,
    width: Float,
    height: Float,
    paint: Paint,
    includePriceShortlist: Boolean,
  ) {
    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
    paint.color = Color.parseColor("#71717A")
    paint.textSize = 15f
    paint.textAlign = Paint.Align.LEFT
    val footerMsg =
      if (includePriceShortlist) {
        "Exported from EasyDesign • Measurements, object spaces & costs in active units"
      } else {
        "Exported from EasyDesign • Architectural 2D layout & object spaces in active units"
      }
    canvas.drawText(footerMsg, MARGIN, height - 28f, paint)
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
