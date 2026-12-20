package com.example.ui.view3d

/**
 * Projected 2D screen-space overlay geometry emitted by [RoomGLRenderer] on each rendered frame
 * so [Room3DView] can paint razor-sharp dashed clearance lasers, arrowheads, and room dimension
 * annotations at native DPI directly on top of the 3D cutaway scene.
 */
data class ProjectedLine(
  val x1: Float,
  val y1: Float,
  val x2: Float,
  val y2: Float,
  val label: String,
  val colorArgb: Int,
  val dashed: Boolean,
  val bothArrows: Boolean = true,
  val showLabelBackdrop: Boolean = true,
)

data class Room3DOverlaySnapshot(
  val widthPx: Int = 1,
  val heightPx: Int = 1,
  val dimensionLines: List<ProjectedLine> = emptyList(),
  val gapLines: List<ProjectedLine> = emptyList(),
)
