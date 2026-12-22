package com.example.ui.view3d

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.CameraPreset
import com.example.model.EasyDesignState
import com.example.model.ObjectClearances
import com.example.model.PairwiseGap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun Room3DView(
  state: EasyDesignState,
  clearancesMap: Map<String, ObjectClearances>,
  wallEndingsMap: Map<String, ObjectClearances>,
  pairwiseGaps: List<PairwiseGap>,
  objectToOthersGaps: List<PairwiseGap>,
  onSelectObject: (String?) -> Unit,
  onDoubleTapObject: (String) -> Unit,
  onCameraPreset: (CameraPreset) -> Unit,
  showCameraPresetsOverlay: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val density = LocalDensity.current
  val dark = state.isDarkTheme
  val latestDark by rememberUpdatedState(dark)
  val latestState by rememberUpdatedState(state)
  val latestOnSelect by rememberUpdatedState(onSelectObject)
  val latestOnDoubleTap by rememberUpdatedState(onDoubleTapObject)

  var overlaySnapshot by remember { mutableStateOf(Room3DOverlaySnapshot()) }
  val mainHandler = remember { Handler(Looper.getMainLooper()) }

  val renderer = remember {
    RoomGLRenderer(
      isDarkThemeProvider = { latestDark },
      onOverlayUpdated = { snapshot ->
        mainHandler.post { overlaySnapshot = snapshot }
      },
    )
  }

  val glView = remember {
    var downX = 0f
    var downY = 0f
    var lastX = 0f
    var lastY = 0f
    var lastMidX = 0f
    var lastMidY = 0f
    var lastPinchDist = 0f
    var moved = false
    var multiTouch = false

    // Double-tap state (objects are non-movable in 3D)
    var lastTapTimeMs = 0L
    var lastTapObjId: String? = null
    var lastTapX = 0f
    var lastTapY = 0f

    object : GLSurfaceView(context) {
      override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            downX = event.x
            downY = event.y
            lastX = event.x
            lastY = event.y
            moved = false
            multiTouch = false
          }
          MotionEvent.ACTION_POINTER_DOWN -> {
            if (event.pointerCount >= 2) {
              multiTouch = true
              lastPinchDist =
                hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
              lastMidX = (event.getX(0) + event.getX(1)) / 2f
              lastMidY = (event.getY(0) + event.getY(1)) / 2f
            }
          }
          MotionEvent.ACTION_MOVE -> {
            if (event.pointerCount >= 2) {
              multiTouch = true
              val dist =
                hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
              val midX = (event.getX(0) + event.getX(1)) / 2f
              val midY = (event.getY(0) + event.getY(1)) / 2f

              if (lastPinchDist > 10f && dist > 10f) {
                val scale = lastPinchDist / dist
                renderer.distanceFt = (renderer.distanceFt * scale).coerceIn(2f, 48f)
              }

              val panDx = (midX - lastMidX) * 0.015f
              val panDy = (midY - lastMidY) * 0.015f
              val azRad = Math.toRadians(renderer.azimuthDeg.toDouble())
              val rightX = cos(azRad).toFloat()
              val rightZ = -sin(azRad).toFloat()
              renderer.targetX -= rightX * panDx
              renderer.targetZ -= rightZ * panDx
              renderer.targetY = (renderer.targetY + panDy).coerceIn(-1f, 12f)

              lastPinchDist = dist
              lastMidX = midX
              lastMidY = midY
              requestRender()
            } else if (!multiTouch) {
              val dx = event.x - lastX
              val dy = event.y - lastY
              if (hypot(event.x - downX, event.y - downY) > 14f) {
                moved = true
              }
              renderer.azimuthDeg = (renderer.azimuthDeg - dx * 0.35f) % 360f
              renderer.elevationDeg = (renderer.elevationDeg + dy * 0.3f).coerceIn(-5f, 89f)
              lastX = event.x
              lastY = event.y
              requestRender()
            }
          }
          MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            if (event.actionMasked == MotionEvent.ACTION_UP && !moved && !multiTouch) {
              val tapX = event.x
              val tapY = event.y
              val hitId = renderer.pickObjectAtScreen(tapX, tapY)
              latestOnSelect(hitId)
              if (hitId != null && !latestState.isSpaceViewActive) {
                val now = System.currentTimeMillis()
                if (
                  hitId == lastTapObjId &&
                    (now - lastTapTimeMs) <= 360L &&
                    hypot(tapX - lastTapX, tapY - lastTapY) < 72f
                ) {
                  lastTapObjId = null
                  lastTapTimeMs = 0L
                  latestOnDoubleTap(hitId)
                } else {
                  lastTapObjId = hitId
                  lastTapTimeMs = now
                  lastTapX = tapX
                  lastTapY = tapY
                }
              } else {
                lastTapObjId = null
              }
            }
          }
        }
        return true
      }
    }.apply {
      setEGLContextClientVersion(2)
      setRenderer(renderer)
      renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }
  }

  LaunchedEffect(state, clearancesMap, wallEndingsMap, pairwiseGaps, objectToOthersGaps, dark) {
    renderer.state = state
    renderer.clearancesMap = clearancesMap
    renderer.wallEndingsMap = wallEndingsMap
    renderer.pairwiseGaps = pairwiseGaps
    renderer.objectToOthersGaps = objectToOthersGaps
    glView.requestRender()
  }

  LaunchedEffect(state.cameraPresetTrigger) {
    renderer.applyCameraPreset(state.cameraPreset, state.room, state.shutter)
    glView.requestRender()
  }

  DisposableEffect(lifecycleOwner, glView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> glView.onResume()
        Lifecycle.Event.ON_PAUSE -> glView.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      glView.onPause()
    }
  }

  val labelTextSizePx = with(density) { 11.5.dp.toPx() }
  val arrowSizePx = with(density) { 7.dp.toPx() }
  val dashEffect = remember(density) {
    with(density) { PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f) }
  }
  val labelPaint = remember(labelTextSizePx) {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = labelTextSizePx
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
  }
  val pillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
  val pillBgArgb = if (dark) android.graphics.Color.argb(236, 27, 36, 49) else android.graphics.Color.argb(242, 255, 255, 255)

  Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
      factory = { glView },
      modifier = Modifier.fillMaxSize().testTag("room_3d_gl_view"),
    )

    // Razor-sharp native-DPI projected dimension arrows & dashed clearance lasers
    Canvas(modifier = Modifier.fillMaxSize()) {
      val snap = overlaySnapshot
      if (snap.widthPx <= 1 || snap.heightPx <= 1) return@Canvas
      val sx = size.width / snap.widthPx.toFloat()
      val sy = size.height / snap.heightPx.toFloat()

      for (line in snap.dimensionLines) {
        drawProjectedDimensionLine(line, sx, sy, dashEffect, arrowSizePx, labelPaint, pillPaint, pillBgArgb)
      }
      for (line in snap.gapLines) {
        drawProjectedDimensionLine(line, sx, sy, dashEffect, arrowSizePx, labelPaint, pillPaint, pillBgArgb)
      }
    }

    // Frosted studio camera preset pills along Top-Start (only when not hoisted into the floating editor bar)
    if (showCameraPresetsOverlay) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier =
          Modifier.align(Alignment.TopStart)
            .padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Row(
          modifier =
            Modifier.horizontalScroll(rememberScrollState())
              .padding(horizontal = 4.dp, vertical = 0.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CameraPreset.entries.forEach { preset ->
            val active = state.cameraPreset == preset
            Surface(
              onClick = { onCameraPreset(preset) },
              shape = RoundedCornerShape(7.dp),
              color =
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else Color.Transparent,
              modifier = Modifier.testTag("camera_preset_${preset.name.lowercase()}"),
            ) {
              Text(
                text = preset.label,
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (active) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }
  }
}

private fun DrawScope.drawProjectedDimensionLine(
  line: ProjectedLine,
  scaleX: Float,
  scaleY: Float,
  dashEffect: PathEffect,
  arrowSize: Float,
  labelPaint: Paint,
  pillPaint: Paint,
  pillBgArgb: Int,
) {
  val x1 = line.x1 * scaleX
  val y1 = line.y1 * scaleY
  val x2 = line.x2 * scaleX
  val y2 = line.y2 * scaleY
  val len = hypot(x2 - x1, y2 - y1)
  if (len < 16f) return

  val composeColor = Color(line.colorArgb)
  val strokeW = if (line.dashed) 3.4f else 2.6f

  drawLine(
    color = composeColor,
    start = Offset(x1, y1),
    end = Offset(x2, y2),
    strokeWidth = strokeW,
    cap = StrokeCap.Round,
    pathEffect = if (line.dashed) dashEffect else null,
  )

  val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble()).toFloat()
  drawArrowHead(x2, y2, angle, arrowSize, composeColor)
  if (line.bothArrows) {
    drawArrowHead(x1, y1, angle + Math.PI.toFloat(), arrowSize, composeColor)
  }

  if (line.label.isBlank()) return
  val mx = (x1 + x2) * 0.5f
  val my = (y1 + y2) * 0.5f

  // Slightly offset outer solid dimension label outward (never overlapping the wall)
  val dx = (x2 - x1) / len
  val dy = (y2 - y1) / len
  var perpX = -dy
  var perpY = dx
  if (!line.showLabelBackdrop) {
    if (kotlin.math.abs(dy) > kotlin.math.abs(dx)) {
      if (perpX < 0f) { perpX = -perpX; perpY = -perpY }
    } else {
      if (perpY > 0f) { perpX = -perpX; perpY = -perpY }
    }
  }
  val offsetMag = if (!line.showLabelBackdrop) 22f else 0f
  val tx = mx + perpX * offsetMag
  val ty = my + perpY * offsetMag

  val fm = labelPaint.fontMetrics
  val baseline = ty - (fm.ascent + fm.descent) / 2f
  val textW = labelPaint.measureText(line.label)
  if (line.showLabelBackdrop) {
    val padH = 10f
    val padV = 5f
    val halfH = (fm.descent - fm.ascent) / 2f
    val rect = RectF(tx - textW / 2f - padH, ty - halfH - padV, tx + textW / 2f + padH, ty + halfH + padV)
    pillPaint.style = Paint.Style.FILL
    pillPaint.color = pillBgArgb
    drawContext.canvas.nativeCanvas.drawRoundRect(rect, 10f, 10f, pillPaint)
    pillPaint.style = Paint.Style.STROKE
    pillPaint.strokeWidth = 1.6f
    pillPaint.color = line.colorArgb
    pillPaint.alpha = 110
    drawContext.canvas.nativeCanvas.drawRoundRect(rect, 10f, 10f, pillPaint)
  }
  labelPaint.style = Paint.Style.FILL
  labelPaint.color = line.colorArgb
  drawContext.canvas.nativeCanvas.drawText(line.label, tx, baseline, labelPaint)
}

private fun DrawScope.drawArrowHead(
  tipX: Float,
  tipY: Float,
  angleRad: Float,
  size: Float,
  color: Color,
) {
  val spread = 0.48f
  val p1x = tipX - size * cos(angleRad - spread)
  val p1y = tipY - size * sin(angleRad - spread)
  val p2x = tipX - size * cos(angleRad + spread)
  val p2y = tipY - size * sin(angleRad + spread)
  val path =
    Path().apply {
      moveTo(tipX, tipY)
      lineTo(p1x, p1y)
      lineTo(p2x, p2y)
      close()
    }
  drawPath(path, color = color)
}
