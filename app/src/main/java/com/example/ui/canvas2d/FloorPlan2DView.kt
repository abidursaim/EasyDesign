package com.example.ui.canvas2d

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.ClearanceGap
import com.example.model.ClearanceMode
import com.example.model.Direction
import com.example.model.DoorSwingType
import com.example.model.EasyDesignState
import com.example.model.LayoutObject
import com.example.model.MeasurementUnit
import com.example.model.ObjectClearances
import com.example.model.PairwiseGap
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.UnitFormat
import com.example.model.WallSide
import com.example.ui.theme.ClearanceAmber
import com.example.ui.theme.ClearanceGreen
import com.example.ui.theme.ClearanceRed
import com.example.ui.theme.LogoArrowBlue
import com.example.ui.theme.LogoSlateCharcoal
import com.example.ui.theme.StudioDarkGridMajor
import com.example.ui.theme.StudioDarkGridMinor
import com.example.ui.theme.VermilionAccent
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun FloorPlan2DView(
  state: EasyDesignState,
  clearancesMap: Map<String, ObjectClearances>,
  wallEndingsMap: Map<String, ObjectClearances>,
  pairwiseGaps: List<PairwiseGap>,
  objectToOthersGaps: List<PairwiseGap>,
  onSelectObject: (String?) -> Unit,
  onDoubleTapObject: (String) -> Unit,
  onBeginDrag: () -> Unit,
  onMoveObject: (String, Int, Int) -> Unit,
  onUpdateShutter: ((ShutterConfig) -> ShutterConfig) -> Unit,
  onDraggingChanged: (Boolean) -> Unit,
  onNudgeSelected: (Int, Int) -> Unit,
  onRotateSelected: (String) -> Unit,
  onToggleSnap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val latestState by rememberUpdatedState(state)
  val latestOnDoubleTap by rememberUpdatedState(onDoubleTapObject)

  var canvasSize by remember { mutableStateOf(IntSize.Zero) }
  var lastFittedSize by remember { mutableStateOf(IntSize.Zero) }
  var scalePxPerIn by remember { mutableFloatStateOf(4f) }
  var panOffset by remember { mutableStateOf(Offset(64f, 64f)) }
  var hasInitializedFit by remember { mutableStateOf(false) }

  // Magnetic snap guide lines in inches (null when not actively aligned)
  var snapGuideX by remember { mutableStateOf<Int?>(null) }
  var snapGuideY by remember { mutableStateOf<Int?>(null) }

  fun fitRoomToView(size: IntSize, room: RoomConfig) {
    if (size.width <= 0 || size.height <= 0) return
    val padLeft = 58f
    val padTop = 44f
    val padRight = 20f
    val padBottom = 16f // Dock & inspector live below viewport so canvas uses maximum area
    val availW = (size.width - padLeft - padRight).coerceAtLeast(100f)
    val availH = (size.height - padTop - padBottom).coerceAtLeast(100f)
    val sx = availW / room.widthIn.toFloat()
    val sy = availH / room.lengthIn.toFloat()
    val bestScale = min(sx, sy).coerceIn(1.5f, 28f)
    scalePxPerIn = bestScale
    val roomWpx = room.widthIn * bestScale
    val roomHpx = room.lengthIn * bestScale
    panOffset =
      Offset(
        x = padLeft + (availW - roomWpx) / 2f,
        y = padTop + (availH - roomHpx) / 2f,
      )
    lastFittedSize = size
  }

  LaunchedEffect(canvasSize, state.room.widthIn, state.room.lengthIn) {
    if (canvasSize.width > 0 && canvasSize.height > 0) {
      val sizeChangedSignificantly =
        abs(canvasSize.width - lastFittedSize.width) > 24 ||
          abs(canvasSize.height - lastFittedSize.height) > 24
      if (!hasInitializedFit || sizeChangedSignificantly) {
        fitRoomToView(canvasSize, state.room)
        hasInitializedFit = true
      }
    }
  }

  val textPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      fontFeatureSettings = "tnum"
    }
  }
  val labelPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  }
  val badgeBgPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

  val canvasBg = colorScheme.background
  val floorBg = colorScheme.surface
  val wallStroke = colorScheme.onBackground
  val dotColor = colorScheme.onSurfaceVariant.copy(alpha = if (state.isDarkTheme) 0.16f else 0.14f)
  val crosshairColor = colorScheme.onSurfaceVariant.copy(alpha = if (state.isDarkTheme) 0.25f else 0.22f)
  val minorGridColor = if (state.isDarkTheme) StudioDarkGridMinor else colorScheme.outline.copy(alpha = 0.50f)
  val majorGridColor = if (state.isDarkTheme) StudioDarkGridMajor else colorScheme.outline.copy(alpha = 0.90f)
  val rulerTextColor = colorScheme.onSurfaceVariant.toArgb()
  val shutterColor = colorScheme.tertiary

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(canvasBg)
        .focusable()
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          val step = if (keyEvent.isShiftPressed) 6 else 1
          when (keyEvent.key) {
            Key.DirectionLeft -> {
              onNudgeSelected(-step, 0)
              true
            }
            Key.DirectionRight -> {
              onNudgeSelected(step, 0)
              true
            }
            Key.DirectionUp -> {
              onNudgeSelected(0, -step)
              true
            }
            Key.DirectionDown -> {
              onNudgeSelected(0, step)
              true
            }
            Key.R -> {
              latestState.selectedObjectId?.let { onRotateSelected(it) }
              true
            }
            else -> false
          }
        }
  ) {
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .testTag("floor_plan_2d_canvas")
          .onSizeChanged { newSize -> canvasSize = newSize }
          .pointerInput(Unit) {
            var lastTapTimeMs = 0L
            var lastTapObjId: String? = null
            var lastTapPos = Offset.Zero

            awaitEachGesture {
              val firstDown = awaitFirstDown(requireUnconsumed = false)
              val downScreen = firstDown.position

              val current = latestState
              val s = scalePxPerIn
              val origin = panOffset
              val room = current.room
              val shutter = current.shutter
              val worldX = (downScreen.x - origin.x) / s
              val worldY = (downScreen.y - origin.y) / s

              // Compute shutter screen endpoints for direct handle resizing
              val (shutterStartPx, shutterEndPx) = shutterEndpointsPx(shutter, room, origin, s)
              val distStart = (downScreen - shutterStartPx).getDistance()
              val distEnd = (downScreen - shutterEndPx).getDistance()
              val distSegment = distanceToSegment(downScreen, shutterStartPx, shutterEndPx)

              // 0 = none, 1 = resize start handle, 2 = resize end handle, 3 = slide shutter along wall
              val isSpaceMode = current.isSpaceViewActive
              var shutterDragMode =
                if (!isSpaceMode) {
                  when {
                    distStart <= 34f -> 1
                    distEnd <= 34f -> 2
                    distSegment <= 24f -> 3
                    else -> 0
                  }
                } else {
                  0
                }
              val startShutterOffset = shutter.offsetIn
              val startShutterWidth = shutter.widthIn

              val hitList =
                if (shutterDragMode == 0) {
                  current.objects.filter { obj ->
                    worldX >= obj.xIn &&
                      worldX <= obj.rightIn &&
                      worldY >= obj.yIn &&
                      worldY <= obj.bottomIn
                  }
                } else {
                  emptyList()
                }
              val hitObj =
                hitList.find { it.id == current.selectedObjectId } ?: hitList.lastOrNull()

              var draggingObjId: String? =
                if (shutterDragMode == 0 && !isSpaceMode) hitObj?.id else null
              val startObjX = hitObj?.xIn ?: 0
              val startObjY = hitObj?.yIn ?: 0
              var dragStarted = false
              var totalDragPx = Offset.Zero
              var isMultiTouch = false

              if (hitObj != null && shutterDragMode == 0) {
                onSelectObject(hitObj.id)
              }

              while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) {
                  snapGuideX = null
                  snapGuideY = null
                  if (dragStarted) {
                    onDraggingChanged(false)
                  }
                  if (shutterDragMode == 0 && !isMultiTouch && totalDragPx.getDistance() < 14f) {
                    if (hitObj == null) {
                      if (!isSpaceMode) {
                        onSelectObject(null)
                      }
                      lastTapObjId = null
                    } else if (!isSpaceMode) {
                      val now = System.currentTimeMillis()
                      if (
                        hitObj.id == lastTapObjId &&
                          (now - lastTapTimeMs) <= 340L &&
                          (downScreen - lastTapPos).getDistance() < 64f
                      ) {
                        lastTapObjId = null
                        lastTapTimeMs = 0L
                        latestOnDoubleTap(hitObj.id)
                      } else {
                        lastTapObjId = hitObj.id
                        lastTapTimeMs = now
                        lastTapPos = downScreen
                      }
                    }
                  }
                  break
                }

                if (pressed.size >= 2) {
                  isMultiTouch = true
                  draggingObjId = null
                  shutterDragMode = 0
                  snapGuideX = null
                  snapGuideY = null
                  if (dragStarted) {
                    onDraggingChanged(false)
                    dragStarted = false
                  }
                  // 2-finger pinch zoom allowed; layout box remains locked against 1-finger move
                  val zoomChange = event.calculateZoom()
                  val centroid = event.calculateCentroid()
                  if (zoomChange != 1f) {
                    val oldScale = scalePxPerIn
                    val newScale = (oldScale * zoomChange).coerceIn(1.2f, 36f)
                    val factor = newScale / oldScale
                    panOffset =
                      Offset(
                        x = centroid.x - (centroid.x - panOffset.x) * factor,
                        y = centroid.y - (centroid.y - panOffset.y) * factor,
                      )
                    scalePxPerIn = newScale
                  }
                  event.changes.forEach { if (it.positionChanged()) it.consume() }
                } else if (!isMultiTouch) {
                  val change = pressed.first()
                  val delta = change.position - change.previousPosition
                  totalDragPx += delta
                  if (shutterDragMode != 0) {
                    if (!dragStarted && totalDragPx.getDistance() > 3f) {
                      dragStarted = true
                      onBeginDrag()
                    }
                    val axisDeltaIn =
                      when (shutter.wall) {
                        WallSide.FRONT, WallSide.BACK ->
                          ((change.position.x - downScreen.x) / scalePxPerIn).roundToInt()
                        WallSide.LEFT, WallSide.RIGHT ->
                          ((change.position.y - downScreen.y) / scalePxPerIn).roundToInt()
                      }
                    val wallLen =
                      when (shutter.wall) {
                        WallSide.FRONT, WallSide.BACK -> latestState.room.widthIn
                        WallSide.LEFT, WallSide.RIGHT -> latestState.room.lengthIn
                      }
                    when (shutterDragMode) {
                      1 -> {
                        // Move start edge while keeping end edge fixed
                        val fixedEnd = (startShutterOffset + startShutterWidth).coerceAtMost(wallLen)
                        val newOffset = (startShutterOffset + axisDeltaIn).coerceIn(0, (fixedEnd - 12).coerceAtLeast(0))
                        val newWidth = (fixedEnd - newOffset).coerceIn(12, wallLen)
                        onUpdateShutter { it.copy(offsetIn = newOffset, widthIn = newWidth) }
                      }
                      2 -> {
                        // Resize end edge
                        val maxW = (wallLen - startShutterOffset).coerceAtLeast(12)
                        val newWidth = (startShutterWidth + axisDeltaIn).coerceIn(12, maxW)
                        onUpdateShutter { it.copy(widthIn = newWidth) }
                      }
                      3 -> {
                        // Slide opening along wall
                        val maxOff = (wallLen - startShutterWidth).coerceAtLeast(0)
                        val newOffset = (startShutterOffset + axisDeltaIn).coerceIn(0, maxOff)
                        onUpdateShutter { it.copy(offsetIn = newOffset) }
                      }
                    }
                    change.consume()
                  } else if (draggingObjId != null) {
                    if (!dragStarted && totalDragPx.getDistance() > 3f) {
                      dragStarted = true
                      onBeginDrag()
                      onDraggingChanged(true)
                    }
                    val snapState = latestState
                    val dragObj = snapState.objects.find { it.id == draggingObjId }
                    if (dragObj != null) {
                      val totalWorldDeltaX = (change.position.x - downScreen.x) / scalePxPerIn
                      val totalWorldDeltaY = (change.position.y - downScreen.y) / scalePxPerIn
                      val rawX = startObjX + totalWorldDeltaX
                      val rawY = startObjY + totalWorldDeltaY

                      val baseX =
                        if (snapState.snap1Inch) rawX.roundToInt() else (rawX / 6f).roundToInt() * 6
                      val baseY =
                        if (snapState.snap1Inch) rawY.roundToInt() else (rawY / 6f).roundToInt() * 6

                      val others = snapState.objects.filter { it.id != dragObj.id }
                      val candX = mutableListOf(0, snapState.room.widthIn)
                      val candY = mutableListOf(0, snapState.room.lengthIn)
                      for (o in others) {
                        candX.add(o.xIn)
                        candX.add(o.rightIn)
                        candY.add(o.yIn)
                        candY.add(o.bottomIn)
                      }

                      val effW = dragObj.effectiveWidthIn
                      val effD = dragObj.effectiveDepthIn
                      var finalX = baseX
                      var matchedX: Int? = null
                      for (cx in candX) {
                        if (abs(rawX - cx) <= 1.25f) {
                          finalX = cx
                          matchedX = cx
                          break
                        }
                        if (abs((rawX + effW) - cx) <= 1.25f) {
                          finalX = cx - effW
                          matchedX = cx
                          break
                        }
                      }

                      var finalY = baseY
                      var matchedY: Int? = null
                      for (cy in candY) {
                        if (abs(rawY - cy) <= 1.25f) {
                          finalY = cy
                          matchedY = cy
                          break
                        }
                        if (abs((rawY + effD) - cy) <= 1.25f) {
                          finalY = cy - effD
                          matchedY = cy
                          break
                        }
                      }

                      snapGuideX = matchedX
                      snapGuideY = matchedY
                      onMoveObject(draggingObjId, finalX, finalY)
                    }
                    change.consume()
                  }
                }
              }
            }
          }
    ) {
      val s = scalePxPerIn
      val origin = panOffset
      val room = state.room
      val roomW = room.widthIn * s
      val roomH = room.lengthIn * s

      // 0. Architectural dot-matrix & blueprint crosshair backdrop across full canvas
      drawArchitecturalDotMatrix(
        size = size,
        origin = origin,
        s = s,
        dotColor = dotColor,
        crosshairColor = crosshairColor,
      )

      // 1. Floor surface
      drawRect(
        color = floorBg,
        topLeft = origin,
        size = Size(roomW, roomH),
      )

      // 2. Grid lines (1-inch subtle when zoomed in, 6-inch minor, 12-inch major)
      if (s >= 6f) {
        for (ix in 1 until room.widthIn) {
          if (ix % 6 != 0) {
            val x = origin.x + ix * s
            drawLine(
              color = minorGridColor.copy(alpha = 0.28f),
              start = Offset(x, origin.y),
              end = Offset(x, origin.y + roomH),
              strokeWidth = 0.7f,
            )
          }
        }
        for (iy in 1 until room.lengthIn) {
          if (iy % 6 != 0) {
            val y = origin.y + iy * s
            drawLine(
              color = minorGridColor.copy(alpha = 0.28f),
              start = Offset(origin.x, y),
              end = Offset(origin.x + roomW, y),
              strokeWidth = 0.7f,
            )
          }
        }
      }

      for (ix in 6 until room.widthIn step 6) {
        val x = origin.x + ix * s
        val isFoot = ix % 12 == 0
        drawLine(
          color = if (isFoot) majorGridColor else minorGridColor,
          start = Offset(x, origin.y),
          end = Offset(x, origin.y + roomH),
          strokeWidth = if (isFoot) 1.2f else 0.8f,
        )
      }
      for (iy in 6 until room.lengthIn step 6) {
        val y = origin.y + iy * s
        val isFoot = iy % 12 == 0
        drawLine(
          color = if (isFoot) majorGridColor else minorGridColor,
          start = Offset(origin.x, y),
          end = Offset(origin.x + roomW, y),
          strokeWidth = if (isFoot) 1.2f else 0.8f,
        )
      }

      // 3. Rulers & 1px Perimeter Dimension Ticks along Top & Left Walls
      drawRulers(
        room = room,
        origin = origin,
        s = s,
        unit = state.measurementUnit,
        rulerColor = wallStroke,
        textPaint = textPaint,
        textColor = rulerTextColor,
      )

      // 4. Room Perimeter Walls
      drawRect(
        color = wallStroke,
        topLeft = origin,
        size = Size(roomW, roomH),
        style = Stroke(width = max(3.5f, s * 0.52f)),
      )

      // 5. Main Shutter / Door Opening
      drawShutter2D(
        shutter = state.shutter,
        room = room,
        origin = origin,
        s = s,
        unit = state.measurementUnit,
        floorBg = floorBg,
        shutterColor = shutterColor,
        textPaint = textPaint,
      )

      // 6. Placed Objects (floor items first, elevated items on top)
      val sortedObjects = state.objects.sortedBy { it.elevationIn }
      for (obj in sortedObjects) {
        val isSelected =
          if (state.isSpaceViewActive) obj.id in state.spaceSelectedIds
          else obj.id == state.selectedObjectId
        val hasOverlap = clearancesMap[obj.id]?.hasOverlap == true
        drawLayoutObject2D(
          obj = obj,
          origin = origin,
          s = s,
          unit = state.measurementUnit,
          isSelected = isSelected,
          hasOverlap = hasOverlap,
          selectionColor = VermilionAccent,
          onSurfaceColor = colorScheme.onBackground,
          labelPaint = labelPaint,
          monoPaint = textPaint,
        )
      }

      // 7. Smart Magnetic Snap Guide Lines (flash while dragging into alignment)
      val guideDash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
      snapGuideX?.let { gx ->
        val px = origin.x + gx * s
        drawLine(
          color = VermilionAccent.copy(alpha = 0.78f),
          start = Offset(px, origin.y - 24f),
          end = Offset(px, origin.y + roomH + 24f),
          strokeWidth = 2.2f,
          pathEffect = guideDash,
        )
      }
      snapGuideY?.let { gy ->
        val py = origin.y + gy * s
        drawLine(
          color = VermilionAccent.copy(alpha = 0.78f),
          start = Offset(origin.x - 24f, py),
          end = Offset(origin.x + roomW + 24f, py),
          strokeWidth = 2.2f,
          pathEffect = guideDash,
        )
      }

      // 8. Space View / Overall Space / Double-Tap Revealed Spaces / Clearance Mode
      if (state.isSpaceViewActive) {
        if (state.spaceSelectedIds.size == 1) {
          val onlyId = state.spaceSelectedIds.first()
          clearancesMap[onlyId]?.let { clearances ->
            drawClearancesOverlay(
              clearances = clearances,
              origin = origin,
              s = s,
              unit = state.measurementUnit,
              compact = false,
              badgeBgPaint = badgeBgPaint,
              textPaint = textPaint,
            )
          }
        } else if (state.spaceSelectedIds.size >= 2) {
          drawPairwiseGapsOverlay(
            gaps = pairwiseGaps,
            origin = origin,
            s = s,
            unit = state.measurementUnit,
            badgeBgPaint = badgeBgPaint,
            textPaint = textPaint,
          )
        }
      } else if (state.isOverallSpaceActive) {
        for (obj in state.objects) {
          val clearances = clearancesMap[obj.id] ?: continue
          drawClearancesOverlay(
            clearances = clearances,
            origin = origin,
            s = s,
            unit = state.measurementUnit,
            compact = state.objects.size > 2,
            badgeBgPaint = badgeBgPaint,
            textPaint = textPaint,
          )
        }
      } else {
        // Explicit double-tap revealed gaps to others (works even if ClearanceMode is OFF)
        if (objectToOthersGaps.isNotEmpty() && state.clearanceMode != ClearanceMode.TO_WALLS) {
          drawPairwiseGapsOverlay(
            gaps = objectToOthersGaps,
            origin = origin,
            s = s,
            unit = state.measurementUnit,
            badgeBgPaint = badgeBgPaint,
            textPaint = textPaint,
          )
        }

        when (state.clearanceMode) {
          ClearanceMode.OFF -> Unit
          ClearanceMode.SELECTED -> {
            val selId = state.selectedObjectId
            if (selId != null && selId !in state.revealedSpaceObjectIds) {
              clearancesMap[selId]?.let { clearances ->
                drawClearancesOverlay(
                  clearances = clearances,
                  origin = origin,
                  s = s,
                  unit = state.measurementUnit,
                  compact = false,
                  badgeBgPaint = badgeBgPaint,
                  textPaint = textPaint,
                )
              }
            }
          }
          ClearanceMode.TO_WALLS -> {
            val selId = state.selectedObjectId
            if (selId != null) {
              wallEndingsMap[selId]?.let { wallEndings ->
                drawClearancesOverlay(
                  clearances = wallEndings,
                  origin = origin,
                  s = s,
                  unit = state.measurementUnit,
                  compact = false,
                  badgeBgPaint = badgeBgPaint,
                  textPaint = textPaint,
                )
              }
            }
          }
          ClearanceMode.ALL_GAPS -> {
            for (obj in state.objects) {
              val clearances = clearancesMap[obj.id] ?: continue
              drawClearancesOverlay(
                clearances = clearances,
                origin = origin,
                s = s,
                unit = state.measurementUnit,
                compact = state.objects.size > 2,
                badgeBgPaint = badgeBgPaint,
                textPaint = textPaint,
              )
            }
          }
        }
      }
    }

    // Slim hairline canvas utility pills (Top-Start)
    Row(
      modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 8.dp, vertical = 0.dp),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = { fitRoomToView(canvasSize, state.room) },
        shape = RoundedCornerShape(6.dp),
        color = colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier.testTag("fit_room_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            Icons.Default.CenterFocusStrong,
            contentDescription = "Fit room",
            modifier = Modifier.size(14.dp),
            tint = colorScheme.onSurfaceVariant,
          )
          Text("Fit", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
        }
      }

      Surface(
        onClick = onToggleSnap,
        shape = RoundedCornerShape(6.dp),
        color = if (state.snap1Inch) colorScheme.primaryContainer else colorScheme.surface.copy(alpha = 0.92f),
        border =
          BorderStroke(
            1.dp,
            if (state.snap1Inch) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outline,
          ),
        modifier = Modifier.testTag("snap_toggle_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            Icons.Default.GridOn,
            contentDescription = if (state.snap1Inch) "1 inch snap" else "6 inch snap",
            modifier = Modifier.size(14.dp),
            tint = if (state.snap1Inch) colorScheme.primary else colorScheme.onSurfaceVariant,
          )
          Text(
            if (state.snap1Inch) "1\" Snap" else "6\" Snap",
            style = MaterialTheme.typography.labelSmall,
            color = if (state.snap1Inch) colorScheme.primary else colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private fun DrawScope.drawArchitecturalDotMatrix(
  size: Size,
  origin: Offset,
  s: Float,
  dotColor: Color,
  crosshairColor: Color,
) {
  val spacingIn = if (s < 3f) 12 else 6
  val stepPx = spacingIn * s
  if (stepPx < 10f) return

  val startX = ((origin.x % stepPx) + stepPx) % stepPx
  val startY = ((origin.y % stepPx) + stepPx) % stepPx

  var x = startX
  var colIdx = ((startX - origin.x) / stepPx).roundToInt()
  while (x < size.width) {
    var y = startY
    var rowIdx = ((startY - origin.y) / stepPx).roundToInt()
    while (y < size.height) {
      val isCrosshair = (colIdx % 4 == 0 && rowIdx % 4 == 0)
      if (isCrosshair) {
        val arm = 5f
        drawLine(crosshairColor, Offset(x - arm, y), Offset(x + arm, y), strokeWidth = 1f)
        drawLine(crosshairColor, Offset(x, y - arm), Offset(x, y + arm), strokeWidth = 1f)
      } else {
        drawCircle(color = dotColor, radius = 1.6f, center = Offset(x, y))
      }
      y += stepPx
      rowIdx++
    }
    x += stepPx
    colIdx++
  }
}

private fun DrawScope.drawRulers(
  room: RoomConfig,
  origin: Offset,
  s: Float,
  unit: MeasurementUnit,
  rulerColor: Color,
  textPaint: Paint,
  textColor: Int,
) {
  val roomW = room.widthIn * s
  val roomH = room.lengthIn * s
  val rulerOffset = 18f
  textPaint.color = textColor
  textPaint.textSize = 22f

  // Top horizontal ruler + fine 6" & 12" perimeter ticks
  drawLine(
    color = rulerColor.copy(alpha = 0.40f),
    start = Offset(origin.x, origin.y - rulerOffset),
    end = Offset(origin.x + roomW, origin.y - rulerOffset),
    strokeWidth = 1.5f,
  )
  val majorStep = if (room.widthIn > 180) 24 else 12
  for (ix in 0..room.widthIn step 6) {
    val x = origin.x + ix * s
    val isMajor = ix % majorStep == 0
    val tickTop = if (isMajor) 8f else 4f
    drawLine(
      color = rulerColor.copy(alpha = if (isMajor) 0.70f else 0.35f),
      start = Offset(x, origin.y - rulerOffset - tickTop),
      end = Offset(x, origin.y - rulerOffset + 5f),
      strokeWidth = if (isMajor) 1.6f else 1f,
    )
    if (isMajor && ix < room.widthIn - 6) {
      drawContext.canvas.nativeCanvas.drawText(
        UnitFormat.formatDimension(ix, unit),
        x,
        origin.y - rulerOffset - 13f,
        textPaint,
      )
    }
  }
  run {
    val endX = origin.x + roomW
    drawLine(
      color = rulerColor,
      start = Offset(endX, origin.y - rulerOffset - 9f),
      end = Offset(endX, origin.y - rulerOffset + 5f),
      strokeWidth = 2f,
    )
    drawContext.canvas.nativeCanvas.drawText(
      UnitFormat.formatDimension(room.widthIn, unit),
      endX,
      origin.y - rulerOffset - 13f,
      textPaint,
    )
  }

  // Left vertical ruler + fine 6" & 12" perimeter ticks
  drawLine(
    color = rulerColor.copy(alpha = 0.40f),
    start = Offset(origin.x - rulerOffset, origin.y),
    end = Offset(origin.x - rulerOffset, origin.y + roomH),
    strokeWidth = 1.5f,
  )
  textPaint.textAlign = Paint.Align.RIGHT
  val majorStepY = if (room.lengthIn > 180) 24 else 12
  for (iy in 0..room.lengthIn step 6) {
    val y = origin.y + iy * s
    val isMajor = iy % majorStepY == 0
    val tickLeft = if (isMajor) 8f else 4f
    drawLine(
      color = rulerColor.copy(alpha = if (isMajor) 0.70f else 0.35f),
      start = Offset(origin.x - rulerOffset - tickLeft, y),
      end = Offset(origin.x - rulerOffset + 5f, y),
      strokeWidth = if (isMajor) 1.6f else 1f,
    )
    if (isMajor && iy < room.lengthIn - 6) {
      drawContext.canvas.nativeCanvas.drawText(
        UnitFormat.formatDimension(iy, unit),
        origin.x - rulerOffset - 12f,
        y + 8f,
        textPaint,
      )
    }
  }
  run {
    val endY = origin.y + roomH
    drawLine(
      color = rulerColor,
      start = Offset(origin.x - rulerOffset - 9f, endY),
      end = Offset(origin.x - rulerOffset + 5f, endY),
      strokeWidth = 2f,
    )
    drawContext.canvas.nativeCanvas.drawText(
      UnitFormat.formatDimension(room.lengthIn, unit),
      origin.x - rulerOffset - 12f,
      endY + 8f,
      textPaint,
    )
  }
  textPaint.textAlign = Paint.Align.CENTER
}

private fun DrawScope.drawShutter2D(
  shutter: ShutterConfig,
  room: RoomConfig,
  origin: Offset,
  s: Float,
  unit: MeasurementUnit,
  floorBg: Color,
  shutterColor: Color,
  textPaint: Paint,
) {
  val roomW = room.widthIn * s
  val roomH = room.lengthIn * s
  val off = shutter.offsetIn * s
  val w = shutter.widthIn * s
  val thickness = max(8f, s * 1.1f)
  val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

  val (start, end, inwardNormal) =
    when (shutter.wall) {
      WallSide.FRONT ->
        Triple(
          Offset(origin.x + off, origin.y + roomH),
          Offset(origin.x + off + w, origin.y + roomH),
          Offset(0f, -1f),
        )
      WallSide.BACK ->
        Triple(
          Offset(origin.x + off, origin.y),
          Offset(origin.x + off + w, origin.y),
          Offset(0f, 1f),
        )
      WallSide.LEFT ->
        Triple(
          Offset(origin.x, origin.y + off),
          Offset(origin.x, origin.y + off + w),
          Offset(1f, 0f),
        )
      WallSide.RIGHT ->
        Triple(
          Offset(origin.x + roomW, origin.y + off),
          Offset(origin.x + roomW, origin.y + off + w),
          Offset(-1f, 0f),
        )
    }

  val drawBaseLine = shutter.swingType != DoorSwingType.ARCHWAY
  drawLine(
    color = floorBg,
    start = start,
    end = end,
    strokeWidth = thickness + 4f,
  )

  if (drawBaseLine) {
    drawLine(
      color = shutterColor,
      start = start,
      end = end,
      strokeWidth = max(5f, s * 0.7f),
    )
  } else {
    drawLine(
      color = shutterColor.copy(alpha = 0.65f),
      start = start,
      end = end,
      strokeWidth = 3f,
      pathEffect = dash,
    )
  }

  fun drawSingleSwingLeaf(hinge: Offset, latch: Offset, radius: Float, dirSign: Float, leafColor: Color) {
    val swingTip = hinge + inwardNormal * (radius * dirSign)
    drawLine(color = leafColor, start = hinge, end = swingTip, strokeWidth = 4f)
    val topLeft = Offset(hinge.x - radius, hinge.y - radius)
    val startAngle =
      Math.toDegrees(
          kotlin.math.atan2((latch.y - hinge.y).toDouble(), (latch.x - hinge.x).toDouble())
        )
        .toFloat()
    val tipAngle =
      Math.toDegrees(
          kotlin.math.atan2((swingTip.y - hinge.y).toDouble(), (swingTip.x - hinge.x).toDouble())
        )
        .toFloat()
    var sweep = tipAngle - startAngle
    if (sweep > 180f) sweep -= 360f
    if (sweep < -180f) sweep += 360f
    drawArc(
      color = leafColor.copy(alpha = 0.8f),
      startAngle = startAngle,
      sweepAngle = sweep,
      useCenter = false,
      topLeft = topLeft,
      size = Size(radius * 2f, radius * 2f),
      style = Stroke(width = 2.4f, pathEffect = dash),
    )
  }

  val openFrac = (shutter.openPercent.coerceIn(0, 100)) / 100f
  val mountSign =
    when (shutter.mountSide) {
      com.example.model.ShutterMountSide.INSIDE -> 1f
      com.example.model.ShutterMountSide.OUTSIDE -> -1f
      com.example.model.ShutterMountSide.FLUSH -> 0f
    }
  val mountNormal = inwardNormal * mountSign
  val boxColor =
    Color(shutter.color.r, shutter.color.g, shutter.color.b, 1f).let {
      if (shutter.swingType.isShutterOrGate) it else shutterColor
    }
  val activeLineColor = if (shutter.swingType.isShutterOrGate) shutterColor else shutterColor

  when (shutter.swingType) {
    DoorSwingType.ROLL_UP,
    DoorSwingType.PERFORATED_ROLL_UP,
    DoorSwingType.TRANSPARENT_ROLL_UP,
    DoorSwingType.SECTIONAL_OVERHEAD -> {
      val lineCol =
        when (shutter.swingType) {
          DoorSwingType.TRANSPARENT_ROLL_UP -> LogoArrowBlue
          DoorSwingType.PERFORATED_ROLL_UP -> LogoSlateCharcoal
          else -> activeLineColor
        }
      if (shutter.hasVisibleBox || shutter.swingType == DoorSwingType.SECTIONAL_OVERHEAD) {
        val boxDepthPx =
          if (shutter.swingType == DoorSwingType.SECTIONAL_OVERHEAD && openFrac > 0.05f) {
            min(shutter.heightIn * s * openFrac * 0.45f, 36f * s)
          } else {
            max(6f, shutter.boxDepthIn * s)
          }
        val boxNormal =
          if (shutter.swingType == DoorSwingType.SECTIONAL_OVERHEAD) inwardNormal
          else if (mountSign == 0f) inwardNormal * 0.5f
          else mountNormal
        val p1 = start + boxNormal * boxDepthPx
        val p2 = end + boxNormal * boxDepthPx
        if (shutter.mountSide == com.example.model.ShutterMountSide.FLUSH && shutter.hasVisibleBox) {
          val b1 = start - inwardNormal * (boxDepthPx * 0.5f)
          val b2 = end - inwardNormal * (boxDepthPx * 0.5f)
          drawLine(lineCol, b1, p1, strokeWidth = 2.6f)
          drawLine(lineCol, b2, p2, strokeWidth = 2.6f)
          drawLine(lineCol, b1, b2, strokeWidth = 2.6f, pathEffect = dash)
          drawLine(lineCol, p1, p2, strokeWidth = 2.6f, pathEffect = dash)
        } else {
          drawLine(lineCol, start, p1, strokeWidth = 2.8f)
          drawLine(lineCol, end, p2, strokeWidth = 2.8f)
          val boxStroke =
            if (shutter.boxType == com.example.model.ShutterBoxType.SQUARE_BOX) null else dash
          drawLine(lineCol, p1, p2, strokeWidth = 2.8f, pathEffect = boxStroke)
        }
        // Subtle tint inside hood footprint for inside-mounted boxes so users see interior depth
        if (shutter.mountSide == com.example.model.ShutterMountSide.INSIDE && shutter.hasVisibleBox) {
          val boxPath =
            androidx.compose.ui.graphics.Path().apply {
              moveTo(start.x, start.y)
              lineTo(end.x, end.y)
              lineTo(p2.x, p2.y)
              lineTo(p1.x, p1.y)
              close()
            }
          drawPath(boxPath, color = boxColor.copy(alpha = 0.22f))
        }
      } else {
        // No box / concealed lintel — thin dashed curtain indicator line only
        drawLine(
          color = lineCol.copy(alpha = 0.8f),
          start = start,
          end = end,
          strokeWidth = 3f,
          pathEffect = dash,
        )
      }
      if (shutter.hasWicketDoor && openFrac <= 0.35f) {
        val midPt = (start + end) * 0.5f
        val dir = (end - start) / max(1f, w)
        val wHalf = min(w * 0.24f, 16f * s)
        drawLine(
          color = Color(0xFFD97706),
          start = midPt - dir * wHalf + inwardNormal * 4f,
          end = midPt + dir * wHalf + inwardNormal * 4f,
          strokeWidth = 4f,
        )
      }
    }
    DoorSwingType.COLLAPSIBLE_GATE,
    DoorSwingType.ACCORDION_SECURITY -> {
      val segs = if (shutter.swingType == DoorSwingType.COLLAPSIBLE_GATE) 8 else 6
      val spanFrac = (1f - openFrac * 0.78f).coerceIn(0.22f, 1f)
      val activeEnd = start + (end - start) * spanFrac
      val depth = max(4f, 5f * s)
      val gNormal = if (mountSign == 0f) inwardNormal else mountNormal
      var prev = start
      for (i in 1..segs) {
        val t = i.toFloat() / segs.toFloat()
        val base = start + (activeEnd - start) * t
        val next = if (i % 2 == 1) base + gNormal * depth else base
        drawLine(activeLineColor, prev, next, strokeWidth = 3f)
        prev = next
      }
      if (openFrac > 0.1f) {
        drawLine(activeLineColor.copy(alpha = 0.4f), activeEnd, end, strokeWidth = 2f, pathEffect = dash)
      }
    }
    DoorSwingType.SLIDING -> {
      val mid = (start + end) / 2f
      val slideOff = (end - start) * (0.42f * openFrac)
      val track1 = start + inwardNormal * (2.5f * s) + slideOff
      val track2 = mid + inwardNormal * (2.5f * s) + slideOff
      val track3 = mid - inwardNormal * (2.5f * s)
      val track4 = end - inwardNormal * (2.5f * s)
      drawLine(shutterColor, track1, track2, strokeWidth = 3.8f)
      drawLine(shutterColor, track3, track4, strokeWidth = 3.8f)
    }
    DoorSwingType.DOUBLE_SLIDER -> {
      val q1 = start + (end - start) * 0.28f
      val q2 = start + (end - start) * 0.72f
      val slide = (end - start) * (0.20f * openFrac)
      val glassTint = LogoArrowBlue
      drawLine(glassTint, start + inwardNormal * (2.6f * s), q1 + inwardNormal * (2.6f * s), strokeWidth = 4.2f)
      drawLine(glassTint, q2 + inwardNormal * (2.6f * s), end + inwardNormal * (2.6f * s), strokeWidth = 4.2f)
      drawLine(shutterColor, q1 - inwardNormal * (2.2f * s) - slide, q2 - inwardNormal * (2.2f * s) - slide, strokeWidth = 3.2f)
    }
    DoorSwingType.DOUBLE_SWING -> {
      val mid = (start + end) / 2f
      val half = w / 2f
      val swingSign = if (shutter.mountSide == com.example.model.ShutterMountSide.OUTSIDE) -1f else 1f
      drawSingleSwingLeaf(start, mid, half, swingSign, shutterColor)
      drawSingleSwingLeaf(end, mid, half, swingSign, shutterColor)
    }
    DoorSwingType.GLASS_SWING -> {
      val glassTint = LogoArrowBlue
      val swingSign = if (shutter.mountSide == com.example.model.ShutterMountSide.OUTSIDE) -1f else 1f
      drawSingleSwingLeaf(start, end, w, swingSign, glassTint)
    }
    DoorSwingType.BI_FOLD -> {
      val panels = 4
      val depth = min(w * 0.22f, 9f * s) * (0.35f + 0.65f * openFrac)
      val bNormal = if (mountSign == 0f) inwardNormal else mountNormal
      var prev = start
      for (i in 1..panels) {
        val t = i.toFloat() / panels.toFloat()
        val base = start + (end - start) * t * (1f - openFrac * 0.55f)
        val next = if (i % 2 == 1) base + bNormal * depth else base
        drawLine(shutterColor, prev, next, strokeWidth = 3.6f)
        prev = next
      }
    }
    DoorSwingType.ARCHWAY -> {
      val jambLen = min(8f, max(4f, thickness * 0.9f))
      drawLine(shutterColor, start - inwardNormal * jambLen, start + inwardNormal * jambLen, strokeWidth = 4f)
      drawLine(shutterColor, end - inwardNormal * jambLen, end + inwardNormal * jambLen, strokeWidth = 4f)
    }
    DoorSwingType.INWARD_LEFT,
    DoorSwingType.INWARD_RIGHT,
    DoorSwingType.OUTWARD_LEFT,
    DoorSwingType.OUTWARD_RIGHT -> {
      val isInward =
        shutter.swingType == DoorSwingType.INWARD_LEFT ||
          shutter.swingType == DoorSwingType.INWARD_RIGHT
      val isLeftHinge =
        shutter.swingType == DoorSwingType.INWARD_LEFT ||
          shutter.swingType == DoorSwingType.OUTWARD_LEFT
      val hinge = if (isLeftHinge) start else end
      val latch = if (isLeftHinge) end else start
      val dirSign = if (isInward) 1f else -1f
      drawSingleSwingLeaf(hinge, latch, w, dirSign, shutterColor)
    }
  }

  val labelExtra =
    if (shutter.swingType.isRollUpFamily) {
      " · ${shutter.mountSide.shortLabel} · ${shutter.boxType.shortLabel} · ${shutter.openPercent}%"
    } else if (shutter.swingType != DoorSwingType.ARCHWAY) {
      " · ${shutter.openPercent}%"
    } else {
      ""
    }
  val midLabel = ((start + end) / 2f) - inwardNormal * 20f
  textPaint.color = shutterColor.toArgb()
  textPaint.textSize = 21f
  drawContext.canvas.nativeCanvas.drawText(
    "${shutter.swingType.shortLabel} ${UnitFormat.formatDimension(shutter.widthIn, unit)}$labelExtra",
    midLabel.x,
    midLabel.y + 8f,
    textPaint,
  )

  // Interactive resize endpoint handles on the shutter/door opening
  drawCircle(color = shutterColor, radius = 9f, center = start)
  drawCircle(color = Color.White, radius = 4f, center = start)
  drawCircle(color = shutterColor, radius = 9f, center = end)
  drawCircle(color = Color.White, radius = 4f, center = end)
}

private fun shutterEndpointsPx(
  shutter: ShutterConfig,
  room: RoomConfig,
  origin: Offset,
  s: Float,
): Pair<Offset, Offset> {
  val roomW = room.widthIn * s
  val roomH = room.lengthIn * s
  val off = shutter.offsetIn * s
  val w = shutter.widthIn * s
  return when (shutter.wall) {
    WallSide.FRONT ->
      Offset(origin.x + off, origin.y + roomH) to Offset(origin.x + off + w, origin.y + roomH)
    WallSide.BACK ->
      Offset(origin.x + off, origin.y) to Offset(origin.x + off + w, origin.y)
    WallSide.LEFT ->
      Offset(origin.x, origin.y + off) to Offset(origin.x, origin.y + off + w)
    WallSide.RIGHT ->
      Offset(origin.x + roomW, origin.y + off) to Offset(origin.x + roomW, origin.y + off + w)
  }
}

private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
  val ab = b - a
  val lenSq = ab.x * ab.x + ab.y * ab.y
  if (lenSq <= 0.0001f) return (p - a).getDistance()
  val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / lenSq).coerceIn(0f, 1f)
  val proj = Offset(a.x + t * ab.x, a.y + t * ab.y)
  return (p - proj).getDistance()
}

private fun DrawScope.drawLayoutObject2D(
  obj: LayoutObject,
  origin: Offset,
  s: Float,
  unit: MeasurementUnit,
  isSelected: Boolean,
  hasOverlap: Boolean,
  selectionColor: Color,
  onSurfaceColor: Color,
  labelPaint: Paint,
  monoPaint: Paint,
) {
  val left = origin.x + obj.xIn * s
  val top = origin.y + obj.yIn * s
  val w = obj.effectiveWidthIn * s
  val h = obj.effectiveDepthIn * s
  val baseColor = UnitFormat.parseHexColor(obj.color)
  val isElevated = obj.elevationIn > 0
  val isTallOrWall = isElevated || obj.heightIn >= 60

  // Architectural soft translucent fill
  drawRect(
    color = baseColor.copy(alpha = if (isElevated) 0.14f else 0.22f),
    topLeft = Offset(left, top),
    size = Size(w, h),
  )

  // Subtle architectural diagonal hatch for tall cabinets / wall-mounted items
  if (isTallOrWall && w > 12f && h > 12f) {
    clipRect(left = left, top = top, right = left + w, bottom = top + h) {
      val step = 18f
      val hatchColor = baseColor.copy(alpha = 0.22f)
      var startX = left - h
      while (startX < left + w + h) {
        drawLine(
          color = hatchColor,
          start = Offset(startX, top + h),
          end = Offset(startX + h, top),
          strokeWidth = 1.4f,
        )
        startX += step
      }
    }
  }

  // Crisp 1.5px architectural border (or 3.5px vermilion selection border)
  val borderColor =
    when {
      hasOverlap -> ClearanceRed
      isSelected -> selectionColor
      else -> baseColor
    }
  val strokeStyle =
    if (isElevated) {
      Stroke(
        width = if (isSelected) 4f else 2.2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
      )
    } else {
      Stroke(width = if (isSelected) 4.2f else 2.2f)
    }
  drawRect(
    color = borderColor,
    topLeft = Offset(left, top),
    size = Size(w, h),
    style = strokeStyle,
  )

  // Subtle corner notch + front edge orientation tick
  val rot = ((obj.rotation % 360) + 360) % 360
  val tickColor = borderColor.copy(alpha = 0.90f)
  val notchLen = min(min(w, h) * 0.22f, 12f)
  when (rot) {
    0 -> {
      drawLine(tickColor, Offset(left + w * 0.28f, top + h - 4f), Offset(left + w * 0.72f, top + h - 4f), strokeWidth = 3.5f)
      drawLine(tickColor, Offset(left + w - notchLen, top), Offset(left + w, top + notchLen), strokeWidth = 2f)
    }
    90 -> {
      drawLine(tickColor, Offset(left + 4f, top + h * 0.28f), Offset(left + 4f, top + h * 0.72f), strokeWidth = 3.5f)
      drawLine(tickColor, Offset(left + w - notchLen, top + h), Offset(left + w, top + h - notchLen), strokeWidth = 2f)
    }
    180 -> {
      drawLine(tickColor, Offset(left + w * 0.28f, top + 4f), Offset(left + w * 0.72f, top + 4f), strokeWidth = 3.5f)
      drawLine(tickColor, Offset(left, top + h - notchLen), Offset(left + notchLen, top + h), strokeWidth = 2f)
    }
    270 -> {
      drawLine(tickColor, Offset(left + w - 4f, top + h * 0.28f), Offset(left + w - 4f, top + h * 0.72f), strokeWidth = 3.5f)
      drawLine(tickColor, Offset(left, top + notchLen), Offset(left + notchLen, top), strokeWidth = 2f)
    }
  }

  // Labels inside box (rotate -90° vertically when object is taller than wide)
  val cx = left + w / 2f
  val cy = top + h / 2f
  val isVertical = h > w * 1.15f
  val spanAlong = if (isVertical) h else w
  val spanAcross = if (isVertical) w else h
  if (spanAlong >= 40f && spanAcross >= 20f) {
    val native = drawContext.canvas.nativeCanvas
    if (isVertical) {
      native.save()
      native.rotate(-90f, cx, cy)
    }
    val titleSize = min(spanAcross * 0.34f, spanAlong * 0.17f).coerceIn(13f, 26f)
    labelPaint.color = onSurfaceColor.toArgb()
    labelPaint.textSize = titleSize
    val maxChars = (spanAlong * 0.88f / (titleSize * 0.54f)).toInt().coerceAtLeast(3)
    val displayName =
      if (obj.name.length > maxChars) obj.name.take((maxChars - 1).coerceAtLeast(2)) + "…"
      else obj.name
    val sizeTag = UnitFormat.formatObjectSizeTag(obj.effectiveWidthIn, obj.effectiveDepthIn, unit)
    val dimText =
      if (isElevated) "$sizeTag ↑${UnitFormat.formatDimension(obj.elevationIn, unit)}"
      else sizeTag
    val dimSize = (titleSize * 0.82f).coerceIn(11f, 20f)

    if (spanAcross >= 38f) {
      native.drawText(
        displayName,
        cx,
        cy - dimSize * 0.32f,
        labelPaint,
      )
      monoPaint.color = onSurfaceColor.copy(alpha = 0.78f).toArgb()
      monoPaint.textSize = dimSize
      native.drawText(dimText, cx, cy + dimSize * 0.92f, monoPaint)
    } else {
      val combined = "$displayName $dimText"
      val line = if (combined.length <= maxChars) combined else displayName
      native.drawText(line, cx, cy + titleSize * 0.35f, labelPaint)
    }
    if (isVertical) {
      native.restore()
    }
  }
}

private fun DrawScope.drawClearancesOverlay(
  clearances: ObjectClearances,
  origin: Offset,
  s: Float,
  unit: MeasurementUnit,
  compact: Boolean,
  badgeBgPaint: Paint,
  textPaint: Paint,
) {
  val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
  for (gap: ClearanceGap in clearances.all) {
    if (gap.distanceIn <= 0) continue
    val p1 = Offset(origin.x + gap.startX * s, origin.y + gap.startY * s)
    val p2 = Offset(origin.x + gap.endX * s, origin.y + gap.endY * s)

    val badgeColor =
      when {
        gap.distanceIn >= 30 -> ClearanceGreen
        gap.distanceIn >= 24 -> ClearanceAmber
        else -> ClearanceRed
      }

    // Laser line
    drawLine(
      color = badgeColor,
      start = p1,
      end = p2,
      strokeWidth = 2.6f,
      pathEffect = dash,
    )

    // Architectural endpoint T-ticks (|--- 41" ---|)
    val tickHalf = 7f
    when (gap.direction) {
      Direction.LEFT, Direction.RIGHT -> {
        drawLine(badgeColor, Offset(p1.x, p1.y - tickHalf), Offset(p1.x, p1.y + tickHalf), strokeWidth = 2.6f)
        drawLine(badgeColor, Offset(p2.x, p2.y - tickHalf), Offset(p2.x, p2.y + tickHalf), strokeWidth = 2.6f)
      }
      Direction.TOP, Direction.BOTTOM -> {
        drawLine(badgeColor, Offset(p1.x - tickHalf, p1.y), Offset(p1.x + tickHalf, p1.y), strokeWidth = 2.6f)
        drawLine(badgeColor, Offset(p2.x - tickHalf, p2.y), Offset(p2.x + tickHalf, p2.y), strokeWidth = 2.6f)
      }
    }

    val mid = (p1 + p2) / 2f
    val label =
      if (compact) UnitFormat.formatDimension(gap.distanceIn, unit)
      else UnitFormat.formatClearance(gap.distanceIn, unit)

    textPaint.textSize = if (compact) 20f else 22f
    textPaint.color = android.graphics.Color.WHITE
    val textW = textPaint.measureText(label)
    val padX = 12f
    val padY = 7f
    val boxW = textW + padX * 2f
    val boxH = textPaint.textSize + padY * 1.4f

    val rect =
      RectF(
        mid.x - boxW / 2f,
        mid.y - boxH / 2f,
        mid.x + boxW / 2f,
        mid.y + boxH / 2f,
      )
    badgeBgPaint.color = badgeColor.toArgb()
    drawContext.canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBgPaint)
    drawContext.canvas.nativeCanvas.drawText(
      label,
      mid.x,
      mid.y + textPaint.textSize * 0.34f,
      textPaint,
    )
  }
}

private fun DrawScope.drawPairwiseGapsOverlay(
  gaps: List<PairwiseGap>,
  origin: Offset,
  s: Float,
  unit: MeasurementUnit,
  badgeBgPaint: Paint,
  textPaint: Paint,
) {
  val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
  for (gap in gaps) {
    val p1 = Offset(origin.x + gap.startX * s, origin.y + gap.startY * s)
    val p2 = Offset(origin.x + gap.endX * s, origin.y + gap.endY * s)

    val badgeColor =
      when {
        gap.isOverlapping -> ClearanceRed
        gap.gapIn >= 30f -> ClearanceGreen
        gap.gapIn >= 24f -> ClearanceAmber
        else -> ClearanceRed
      }

    if (!gap.isOverlapping) {
      drawLine(
        color = badgeColor,
        start = p1,
        end = p2,
        strokeWidth = 3f,
        pathEffect = dash,
      )
      drawCircle(color = badgeColor, radius = 5.5f, center = p1)
      drawCircle(color = badgeColor, radius = 5.5f, center = p2)
    }

    val mid = (p1 + p2) / 2f
    val label =
      if (gap.isOverlapping) "Overlap"
      else UnitFormat.formatClearanceCompact(gap.gapIn, unit)

    textPaint.textSize = 22f
    textPaint.color = android.graphics.Color.WHITE
    val textW = textPaint.measureText(label)
    val padX = 14f
    val padY = 8f
    val boxW = textW + padX * 2f
    val boxH = textPaint.textSize + padY * 1.4f

    val rect =
      RectF(
        mid.x - boxW / 2f,
        mid.y - boxH / 2f,
        mid.x + boxW / 2f,
        mid.y + boxH / 2f,
      )
    badgeBgPaint.color = badgeColor.toArgb()
    drawContext.canvas.nativeCanvas.drawRoundRect(rect, 99f, 99f, badgeBgPaint)
    drawContext.canvas.nativeCanvas.drawText(
      label,
      mid.x,
      mid.y + textPaint.textSize * 0.34f,
      textPaint,
    )
  }
}
