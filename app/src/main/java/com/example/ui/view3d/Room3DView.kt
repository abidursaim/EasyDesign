package com.example.ui.view3d

import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val dark = state.isDarkTheme
  val latestDark by rememberUpdatedState(dark)
  val latestState by rememberUpdatedState(state)
  val latestOnSelect by rememberUpdatedState(onSelectObject)
  val latestOnDoubleTap by rememberUpdatedState(onDoubleTapObject)

  val renderer = remember { RoomGLRenderer(isDarkThemeProvider = { latestDark }) }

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

  Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
      factory = { glView },
      modifier = Modifier.fillMaxSize().testTag("room_3d_gl_view"),
    )

    // Slim camera preset pills along Top-Start (non-blocking)
    Row(
      modifier =
        Modifier.align(Alignment.TopStart)
          .padding(horizontal = 8.dp, vertical = 0.dp)
          .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CameraPreset.entries.forEach { preset ->
        val active = state.cameraPreset == preset
        Surface(
          onClick = { onCameraPreset(preset) },
          shape = RoundedCornerShape(6.dp),
          color =
            if (active) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
          border =
            BorderStroke(
              1.dp,
              if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
              else MaterialTheme.colorScheme.outline,
            ),
          modifier = Modifier.testTag("camera_preset_${preset.name.lowercase()}"),
        ) {
          Text(
            text = preset.label,
            style = MaterialTheme.typography.labelSmall,
            color =
              if (active) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}
