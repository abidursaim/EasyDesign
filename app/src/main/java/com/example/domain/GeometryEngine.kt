package com.example.domain

import com.example.model.ClearanceGap
import com.example.model.Direction
import com.example.model.LayoutObject
import com.example.model.ObjectClearances
import com.example.model.OverallSpaceMetrics
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.WallSide
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object GeometryEngine {

  fun clampObjectToRoom(obj: LayoutObject, room: RoomConfig): LayoutObject {
    val maxW = room.widthIn.coerceAtLeast(1)
    val maxL = room.lengthIn.coerceAtLeast(1)
    val effW = obj.effectiveWidthIn
    val effD = obj.effectiveDepthIn
    val clampedX = obj.xIn.coerceIn(0, (maxW - effW).coerceAtLeast(0))
    val clampedY = obj.yIn.coerceIn(0, (maxL - effD).coerceAtLeast(0))
    return obj.copy(xIn = clampedX, yIn = clampedY)
  }

  fun clampShutterToRoom(shutter: ShutterConfig, room: RoomConfig): ShutterConfig {
    val wallLength =
      when (shutter.wall) {
        WallSide.FRONT, WallSide.BACK -> room.widthIn
        WallSide.LEFT, WallSide.RIGHT -> room.lengthIn
      }
    val clampedWidth = shutter.widthIn.coerceIn(12, wallLength.coerceAtLeast(12))
    val clampedHeight = shutter.heightIn.coerceIn(24, room.wallHeightIn.coerceAtLeast(24))
    val maxOffset = (wallLength - clampedWidth).coerceAtLeast(0)
    val clampedOffset = shutter.offsetIn.coerceIn(0, maxOffset)
    val clampedBoxDepth = shutter.boxDepthIn.coerceIn(4, 24)
    val clampedBoxHeight = shutter.boxHeightIn.coerceIn(6, 28)
    val clampedOpenPct = shutter.openPercent.coerceIn(0, 100)
    return shutter.copy(
      widthIn = clampedWidth,
      heightIn = clampedHeight,
      offsetIn = clampedOffset,
      boxDepthIn = clampedBoxDepth,
      boxHeightIn = clampedBoxHeight,
      openPercent = clampedOpenPct,
    )
  }

  fun zOverlaps(a: LayoutObject, b: LayoutObject): Boolean {
    return a.elevationIn < b.topZIn && a.topZIn > b.elevationIn
  }

  fun xyOverlaps(a: LayoutObject, b: LayoutObject): Boolean {
    return a.xIn < b.rightIn && a.rightIn > b.xIn && a.yIn < b.bottomIn && a.bottomIn > b.yIn
  }

  fun computeClearances(
    target: LayoutObject,
    allObjects: List<LayoutObject>,
    room: RoomConfig,
  ): ObjectClearances {
    val others = allObjects.filter { it.id != target.id && zOverlaps(target, it) }
    val hasOverlap = others.any { xyOverlaps(target, it) }

    val tLeft = target.xIn
    val tRight = target.rightIn
    val tTop = target.yIn
    val tBottom = target.bottomIn
    val midX = (tLeft + tRight) / 2f
    val midY = (tTop + tBottom) / 2f

    // LEFT: objects whose Y band overlaps target and whose right edge <= tLeft
    var leftDist = tLeft.coerceAtLeast(0)
    var leftTarget = "Left Wall"
    for (other in others) {
      if (other.yIn < tBottom && other.bottomIn > tTop && other.rightIn <= tLeft) {
        val gap = tLeft - other.rightIn
        if (gap < leftDist) {
          leftDist = gap
          leftTarget = other.name
        }
      }
    }
    val leftY = findOverlapBandMid(tTop, tBottom, others, Direction.LEFT, midY)
    val leftGap =
      ClearanceGap(
        direction = Direction.LEFT,
        distanceIn = leftDist,
        startX = tLeft.toFloat(),
        startY = leftY,
        endX = (tLeft - leftDist).toFloat(),
        endY = leftY,
        targetLabel = leftTarget,
      )

    // RIGHT: objects whose Y band overlaps target and whose left edge >= tRight
    var rightDist = (room.widthIn - tRight).coerceAtLeast(0)
    var rightTarget = "Right Wall"
    for (other in others) {
      if (other.yIn < tBottom && other.bottomIn > tTop && other.xIn >= tRight) {
        val gap = other.xIn - tRight
        if (gap < rightDist) {
          rightDist = gap
          rightTarget = other.name
        }
      }
    }
    val rightY = findOverlapBandMid(tTop, tBottom, others, Direction.RIGHT, midY)
    val rightGap =
      ClearanceGap(
        direction = Direction.RIGHT,
        distanceIn = rightDist,
        startX = tRight.toFloat(),
        startY = rightY,
        endX = (tRight + rightDist).toFloat(),
        endY = rightY,
        targetLabel = rightTarget,
      )

    // TOP: objects whose X band overlaps target and whose bottom edge <= tTop
    var topDist = tTop.coerceAtLeast(0)
    var topTarget = "Back Wall"
    for (other in others) {
      if (other.xIn < tRight && other.rightIn > tLeft && other.bottomIn <= tTop) {
        val gap = tTop - other.bottomIn
        if (gap < topDist) {
          topDist = gap
          topTarget = other.name
        }
      }
    }
    val topX = findOverlapBandMid(tLeft, tRight, others, Direction.TOP, midX)
    val topGap =
      ClearanceGap(
        direction = Direction.TOP,
        distanceIn = topDist,
        startX = topX,
        startY = tTop.toFloat(),
        endX = topX,
        endY = (tTop - topDist).toFloat(),
        targetLabel = topTarget,
      )

    // BOTTOM: objects whose X band overlaps target and whose top edge >= tBottom
    var bottomDist = (room.lengthIn - tBottom).coerceAtLeast(0)
    var bottomTarget = "Front Wall"
    for (other in others) {
      if (other.xIn < tRight && other.rightIn > tLeft && other.yIn >= tBottom) {
        val gap = other.yIn - tBottom
        if (gap < bottomDist) {
          bottomDist = gap
          bottomTarget = other.name
        }
      }
    }
    val bottomX = findOverlapBandMid(tLeft, tRight, others, Direction.BOTTOM, midX)
    val bottomGap =
      ClearanceGap(
        direction = Direction.BOTTOM,
        distanceIn = bottomDist,
        startX = bottomX,
        startY = tBottom.toFloat(),
        endX = bottomX,
        endY = (tBottom + bottomDist).toFloat(),
        targetLabel = bottomTarget,
      )

    return ObjectClearances(
      objectId = target.id,
      left = leftGap,
      right = rightGap,
      top = topGap,
      bottom = bottomGap,
      hasOverlap = hasOverlap,
    )
  }

  private fun findOverlapBandMid(
    tStart: Int,
    tEnd: Int,
    others: List<LayoutObject>,
    dir: Direction,
    fallback: Float,
  ): Float {
    val nearest =
      when (dir) {
        Direction.LEFT ->
          others.filter { it.yIn < tEnd && it.bottomIn > tStart && it.rightIn <= tStart }
            .maxByOrNull { it.rightIn }
        Direction.RIGHT ->
          others.filter { it.yIn < tEnd && it.bottomIn > tStart && it.xIn >= tEnd }
            .minByOrNull { it.xIn }
        Direction.TOP ->
          others.filter { it.xIn < tEnd && it.rightIn > tStart && it.bottomIn <= tStart }
            .maxByOrNull { it.bottomIn }
        Direction.BOTTOM ->
          others.filter { it.xIn < tEnd && it.rightIn > tStart && it.yIn >= tEnd }
            .minByOrNull { it.yIn }
      } ?: return fallback

    val (oStart, oEnd) =
      when (dir) {
        Direction.LEFT, Direction.RIGHT -> nearest.yIn to nearest.bottomIn
        Direction.TOP, Direction.BOTTOM -> nearest.xIn to nearest.rightIn
      }
    val overlapStart = max(tStart, oStart)
    val overlapEnd = min(tEnd, oEnd)
    return if (overlapEnd > overlapStart) (overlapStart + overlapEnd) / 2f else fallback
  }

  fun computeAllClearances(
    objects: List<LayoutObject>,
    room: RoomConfig,
  ): Map<String, ObjectClearances> {
    return objects.associate { obj -> obj.id to computeClearances(obj, objects, room) }
  }

  fun computeWallEndings(
    target: LayoutObject,
    room: RoomConfig,
  ): ObjectClearances {
    val tLeft = target.xIn.coerceAtLeast(0)
    val tRight = target.rightIn
    val tTop = target.yIn.coerceAtLeast(0)
    val tBottom = target.bottomIn
    val midX = (tLeft + tRight) / 2f
    val midY = (tTop + tBottom) / 2f

    val leftDist = tLeft
    val rightDist = (room.widthIn - tRight).coerceAtLeast(0)
    val topDist = tTop
    val bottomDist = (room.lengthIn - tBottom).coerceAtLeast(0)

    return ObjectClearances(
      objectId = target.id,
      left =
        ClearanceGap(
          direction = Direction.LEFT,
          distanceIn = leftDist,
          startX = tLeft.toFloat(),
          startY = midY,
          endX = 0f,
          endY = midY,
          targetLabel = "Left Wall",
        ),
      right =
        ClearanceGap(
          direction = Direction.RIGHT,
          distanceIn = rightDist,
          startX = tRight.toFloat(),
          startY = midY,
          endX = room.widthIn.toFloat(),
          endY = midY,
          targetLabel = "Right Wall",
        ),
      top =
        ClearanceGap(
          direction = Direction.TOP,
          distanceIn = topDist,
          startX = midX,
          startY = tTop.toFloat(),
          endX = midX,
          endY = 0f,
          targetLabel = "Back Wall",
        ),
      bottom =
        ClearanceGap(
          direction = Direction.BOTTOM,
          distanceIn = bottomDist,
          startX = midX,
          startY = tBottom.toFloat(),
          endX = midX,
          endY = room.lengthIn.toFloat(),
          targetLabel = "Front Wall",
        ),
      hasOverlap = false,
    )
  }

  fun computeGapsToOthers(
    target: LayoutObject,
    allObjects: List<LayoutObject>,
  ): List<com.example.model.PairwiseGap> {
    return allObjects
      .filter { it.id != target.id }
      .map { other -> computePairwiseGapBetween(target, other) }
  }

  fun computePairwiseGapBetween(
    a: LayoutObject,
    b: LayoutObject,
  ): com.example.model.PairwiseGap {
    val ax: Float
    val bx: Float
    val dx: Int
    when {
      a.rightIn <= b.xIn -> {
        ax = a.rightIn.toFloat()
        bx = b.xIn.toFloat()
        dx = b.xIn - a.rightIn
      }
      b.rightIn <= a.xIn -> {
        ax = a.xIn.toFloat()
        bx = b.rightIn.toFloat()
        dx = a.xIn - b.rightIn
      }
      else -> {
        val midX = (max(a.xIn, b.xIn) + min(a.rightIn, b.rightIn)) / 2f
        ax = midX
        bx = midX
        dx = 0
      }
    }

    val ay: Float
    val by: Float
    val dy: Int
    when {
      a.bottomIn <= b.yIn -> {
        ay = a.bottomIn.toFloat()
        by = b.yIn.toFloat()
        dy = b.yIn - a.bottomIn
      }
      b.bottomIn <= a.yIn -> {
        ay = a.yIn.toFloat()
        by = b.bottomIn.toFloat()
        dy = a.yIn - b.bottomIn
      }
      else -> {
        val midY = (max(a.yIn, b.yIn) + min(a.bottomIn, b.bottomIn)) / 2f
        ay = midY
        by = midY
        dy = 0
      }
    }

    val gapIn = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    return com.example.model.PairwiseGap(
      idA = a.id,
      idB = b.id,
      nameA = a.name,
      nameB = b.name,
      gapIn = gapIn,
      dxIn = dx,
      dyIn = dy,
      startX = ax,
      startY = ay,
      endX = bx,
      endY = by,
      isOverlapping = dx == 0 && dy == 0,
    )
  }

  fun computePairwiseGaps(selected: List<LayoutObject>): List<com.example.model.PairwiseGap> {
    if (selected.size < 2) return emptyList()
    val result = mutableListOf<com.example.model.PairwiseGap>()
    for (i in 0 until selected.size) {
      for (j in i + 1 until selected.size) {
        result.add(computePairwiseGapBetween(selected[i], selected[j]))
      }
    }
    return result
  }

  fun computeOverallSpaceMetrics(
    objects: List<LayoutObject>,
    room: RoomConfig,
    clearancesMap: Map<String, ObjectClearances>,
  ): OverallSpaceMetrics {
    val rw = room.widthIn.coerceAtLeast(1)
    val rl = room.lengthIn.coerceAtLeast(1)
    val totalAreaSqIn = rw * rl

    // Compute exact 2D floor footprint union via scanline interval merge (handles overlaps cleanly)
    var occupiedAreaSqIn = 0
    if (objects.isNotEmpty()) {
      val intervals = ArrayList<Pair<Int, Int>>(objects.size)
      for (y in 0 until rl) {
        intervals.clear()
        for (obj in objects) {
          if (obj.yIn <= y && obj.bottomIn > y) {
            val sX = obj.xIn.coerceIn(0, rw)
            val eX = obj.rightIn.coerceIn(0, rw)
            if (eX > sX) {
              intervals.add(sX to eX)
            }
          }
        }
        if (intervals.isEmpty()) continue
        intervals.sortBy { it.first }
        var curStart = intervals[0].first
        var curEnd = intervals[0].second
        for (i in 1 until intervals.size) {
          val (s, e) = intervals[i]
          if (s <= curEnd) {
            if (e > curEnd) curEnd = e
          } else {
            occupiedAreaSqIn += (curEnd - curStart)
            curStart = s
            curEnd = e
          }
        }
        occupiedAreaSqIn += (curEnd - curStart)
      }
    }

    occupiedAreaSqIn = occupiedAreaSqIn.coerceIn(0, totalAreaSqIn)
    val freeAreaSqIn = (totalAreaSqIn - occupiedAreaSqIn).coerceAtLeast(0)
    val freePercent =
      ((freeAreaSqIn.toDouble() / totalAreaSqIn.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)

    val tightestGapIn =
      clearancesMap.values
        .flatMap { it.all }
        .map { it.distanceIn }
        .filter { it > 0 }
        .minOrNull()

    val overlapCount = clearancesMap.values.count { it.hasOverlap }

    return OverallSpaceMetrics(
      totalAreaSqIn = totalAreaSqIn,
      occupiedAreaSqIn = occupiedAreaSqIn,
      freeAreaSqIn = freeAreaSqIn,
      freePercent = freePercent,
      tightestGapIn = tightestGapIn,
      overlapCount = overlapCount,
    )
  }
}
