package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandAccent
import com.example.ui.theme.ClearanceGreen
import kotlin.math.roundToInt

/**
 * Draggable, removable floating AI bubble placed at the bottom-right corner of the working area.
 * Expands automatically while the AI provider is working to display live progress and elapsed time.
 */
@Composable
fun FloatingAiOverlay(
  visible: Boolean,
  providerLabel: String,
  isAiLoading: Boolean,
  aiLiveStatus: String?,
  aiLiveElapsedSec: Int,
  onOpenAi: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
  bottomClearance: Dp = 12.dp,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(180)),
    exit = fadeOut(tween(150)),
    modifier = modifier.fillMaxSize(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val density = LocalDensity.current
      val marginPx = with(density) { 12.dp.toPx() }
      val maxWidthPx = with(density) { maxWidth.toPx() }
      val maxHeightPx = with(density) { maxHeight.toPx() }

      var bubbleSize by remember { mutableStateOf(IntSize(0, 0)) }
      // Relative drag offset from bottom-right corner (negative values move left / up)
      var offsetX by remember { mutableFloatStateOf(0f) }
      var offsetY by remember { mutableFloatStateOf(0f) }

      val bottomPadPx = with(density) { bottomClearance.toPx() }
      val minX = -(maxWidthPx - bubbleSize.width - marginPx * 2f).coerceAtLeast(0f)
      val minY = -(maxHeightPx - bubbleSize.height - marginPx - bottomPadPx).coerceAtLeast(0f)
      val maxY = (bottomPadPx - marginPx).coerceAtLeast(0f)

      val clampedX = offsetX.coerceIn(minX, 0f)
      val clampedY = offsetY.coerceIn(minY, maxY)

      val pulseTransition = rememberInfiniteTransition(label = "ai_pulse")
      val pulseScale by
        pulseTransition.animateFloat(
          initialValue = 1f,
          targetValue = if (isAiLoading) 1.04f else 1f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(750),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "ai_pulse_scale",
        )

      Surface(
        shape = RoundedCornerShape(10.dp),
        color =
          if (isAiLoading) MaterialTheme.colorScheme.surface
          else BrandAccent,
        border =
          BorderStroke(
            width = if (isAiLoading) 1.5.dp else 1.dp,
            color = if (isAiLoading) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
          ),
        shadowElevation = 6.dp,
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = bottomClearance)
            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
            .onSizeChanged { bubbleSize = it }
            .scale(pulseScale)
            .widthIn(max = 260.dp)
            .pointerInput(maxWidthPx, maxHeightPx, bubbleSize) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                offsetX = (offsetX + dragAmount.x).coerceIn(minX, 0f)
                offsetY = (offsetY + dragAmount.y).coerceIn(minY, maxY)
              }
            }
            .testTag("floating_ai_button"),
      ) {
        Row(
          modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Icon(
            Icons.Default.DragIndicator,
            contentDescription = "Drag to move AI button",
            tint = if (isAiLoading) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp),
          )

          Row(
            modifier =
              Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenAi)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (isAiLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = aiLiveStatus?.ifBlank { "Working..." } ?: "Working...",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "$providerLabel · ${aiLiveElapsedSec}s",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            } else {
              Box(
                modifier =
                  Modifier
                    .size(22.dp)
                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = "Open AI Space Architect",
                  tint = Color.White,
                  modifier = Modifier.size(14.dp),
                )
              }
              val subtitle =
                aiLiveStatus?.takeIf { it.startsWith("Done") || it.startsWith("Error") }
              if (subtitle != null) {
                Column {
                  Text(
                    "AI",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                  )
                  Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      if (subtitle.startsWith("Done")) Color.White.copy(alpha = 0.92f)
                      else Color(0xFFFFD4CC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              } else {
                Text(
                  "AI",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }
          }

          IconButton(
            onClick = onRemove,
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .testTag("floating_ai_remove_button"),
          ) {
            Icon(
              Icons.Default.Close,
              contentDescription = "Remove floating AI button",
              tint = if (isAiLoading) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.9f),
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}
