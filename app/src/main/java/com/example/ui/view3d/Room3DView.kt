package com.example.ui.view3d

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.VermilionAccent
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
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
  onBeginDrag: () -> Unit,
  onMoveObject: (String, Int, Int) -> Unit,
  onDraggingChanged: (Boolean) -> Unit,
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
  val latestOnBeginDrag by rememberUpdatedState(onBeginDrag)
  val latestOnMove by rememberUpdatedState(onMoveObject)
  val latestOnDraggingChanged by rememberUpdatedState(onDraggingChanged)

  var isDraggingObject3D by remember { mutableStateOf(false) }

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

    // 3D Long-press drag & double-tap state
    var activeDragId: String? = null
    var dragPlaneYFt = 0f
    var grabOffsetXIn = 0f
    var grabOffsetYIn = 0f
    var lastTapTimeMs = 0L
    var lastTapObjId: String? = null
    var lastTapX = 0f
    var lastTapY = 0f

    val vibrator: Vibrator? =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
          ?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }

    fun triggerVibration(view: GLSurfaceView) {
      view.performHapticFeedback(
        HapticFeedbackConstants.LONG_PRESS,
        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
      )
      vibrator?.let { vib ->
        if (vib.hasVibrator()) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
          } else {
            @Suppress("DEPRECATION")
            vib.vibrate(45L)
          }
        }
      }
    }

    object : GLSurfaceView(context) {
      private val longPressRunnable = Runnable {
        if (moved || multiTouch || latestState.isSpaceViewActive) return@Runnable
        val hitId = renderer.pickObjectAtScreen(downX, downY) ?: return@Runnable
        val hitObj = latestState.objects.find { it.id == hitId } ?: return@Runnable
        val planeY = hitObj.elevationIn / 12f
        val hitInches = renderer.screenToPlaneRoomInches(downX, downY, planeY) ?: return@Runnable

        activeDragId = hitId
        dragPlaneYFt = planeY
        grabOffsetXIn = hitInches.first - hitObj.xIn
        grabOffsetYIn = hitInches.second - hitObj.yIn

        triggerVibration(this)
        isDraggingObject3D = true
        latestOnSelect(hitId)
        latestOnBeginDrag()
        latestOnDraggingChanged(true)
        requestRender()
      }

      override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            downX = event.x
            downY = event.y
            lastX = event.x
            lastY = event.y
            moved = false
            multiTouch = false
            activeDragId = null
            removeCallbacks(longPressRunnable)
            postDelayed(longPressRunnable, 360L)
          }
          MotionEvent.ACTION_POINTER_DOWN -> {
            removeCallbacks(longPressRunnable)
            if (activeDragId != null) {
              activeDragId = null
              isDraggingObject3D = false
              latestOnDraggingChanged(false)
            }
            if (event.pointerCount >= 2) {
              multiTouch = true
              lastPinchDist =
                hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
              lastMidX = (event.getX(0) + event.getX(1)) / 2f
              lastMidY = (event.getY(0) + event.getY(1)) / 2f
            }
          }
          MotionEvent.ACTION_MOVE -> {
            val dragId = activeDragId
            if (dragId != null) {
              val hitInches =
                renderer.screenToPlaneRoomInches(event.x, event.y, dragPlaneYFt)
              if (hitInches != null) {
                val rawX = hitInches.first - grabOffsetXIn
                val rawY = hitInches.second - grabOffsetYIn
                val snap1 = latestState.snap1Inch
                val targetX = if (snap1) rawX.roundToInt() else (rawX / 6f).roundToInt() * 6
                val targetY = if (snap1) rawY.roundToInt() else (rawY / 6f).roundToInt() * 6
                latestOnMove(dragId, targetX, targetY)
              }
              requestRender()
            } else if (event.pointerCount >= 2) {
              multiTouch = true
              removeCallbacks(longPressRunnable)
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
                removeCallbacks(longPressRunnable)
              }
              renderer.azimuthDeg = (renderer.azimuthDeg - dx * 0.35f) % 360f
              renderer.elevationDeg = (renderer.elevationDeg + dy * 0.3f).coerceIn(-5f, 89f)
              lastX = event.x
              lastY = event.y
              requestRender()
            }
          }
          MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            removeCallbacks(longPressRunnable)
            if (activeDragId != null) {
              activeDragId = null
              isDraggingObject3D = false
              latestOnDraggingChanged(false)
            } else if (event.actionMasked == MotionEvent.ACTION_UP && !moved && !multiTouch) {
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

    // Minimal hairline camera preset pills along Top-Start
    Surface(
      modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
      shape = RoundedCornerShape(8.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Row(
        modifier =
          Modifier.horizontalScroll(rememberScrollState())
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CameraPreset.entries.forEach { preset ->
          val active = state.cameraPreset == preset
          Surface(
            onClick = { onCameraPreset(preset) },
            shape = RoundedCornerShape(6.dp),
            color =
              if (active) MaterialTheme.colorScheme.background
              else Color.Transparent,
            border =
              if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
            modifier = Modifier.testTag("camera_preset_${preset.name.lowercase()}"),
          ) {
            Text(
              text = preset.label,
              style = MaterialTheme.typography.labelMedium,
              color =
                if (active) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
    }

    // Active 3D drag indicator badge
    AnimatedVisibility(
      visible = isDraggingObject3D,
      enter = fadeIn(tween(120)),
      exit = fadeOut(tween(120)),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = VermilionAccent,
      ) {
        Text(
          text = "Moving in 3D",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
    }
  }
}
