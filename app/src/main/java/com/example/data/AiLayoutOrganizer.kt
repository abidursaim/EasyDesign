package com.example.data

import com.example.domain.GeometryEngine
import com.example.model.AiApplyMode
import com.example.model.DefaultData
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.MeasurementUnit
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.WallSide

internal object AiLayoutOrganizer {

  data class ClearRect(val x0: Int, val y0: Int, val x1: Int, val y1: Int) {
    fun overlaps(obj: LayoutObject): Boolean =
      obj.elevationIn < 72 &&
        obj.xIn < x1 &&
        obj.rightIn > x0 &&
        obj.yIn < y1 &&
        obj.bottomIn > y0
  }

  data class SanitizedResult(
    val objects: List<LayoutObject>,
    val adjustedCount: Int,
    val healthNote: String,
  )

  fun buildSystemPrompt(room: RoomConfig, unit: MeasurementUnit): String =
    "EasyDesign AI Architect. " +
      "Tools:2D/3D,16 door/shutter/archway types,clearances,PNG/PDF,DXF/OBJ/SVG. " +
      "Coords:in top-left(0..${room.widthIn},0..${room.lengthIn}),${unit.shortLabel}. " +
      "Make layout efficiently: zero overlap,in-bounds,>=30in walkways,clear door swing,tall units flush on walls,keep existing items/prices/colors. " +
      "Use low tokens; be direct. If unclear, ask 1-2 short questions. " +
      "JSON:```json {\"title\":\"\",\"mode\":\"replace|add\",\"room\":{\"widthIn\":${room.widthIn},\"lengthIn\":${room.lengthIn},\"wallHeightIn\":${room.wallHeightIn}},\"objects\":[{\"name\":\"\",\"widthIn\":48,\"depthIn\":20,\"heightIn\":36,\"elevationIn\":0,\"xIn\":0,\"yIn\":0,\"rotation\":0,\"color\":\"#3E7D7B\",\"category\":\"Display\",\"price\":0}]}``` (rot:0/90/180/270). Omit JSON for advice."

  fun doorKeepClearZone(room: RoomConfig, shutter: ShutterConfig, depthIn: Int = 34): ClearRect {
    val d = depthIn.coerceAtMost(minOf(room.widthIn, room.lengthIn) / 2).coerceAtLeast(18)
    val start = shutter.offsetIn.coerceAtLeast(0)
    val end =
      when (shutter.wall) {
        WallSide.FRONT, WallSide.BACK -> (start + shutter.widthIn).coerceAtMost(room.widthIn)
        WallSide.LEFT, WallSide.RIGHT -> (start + shutter.widthIn).coerceAtMost(room.lengthIn)
      }
    return when (shutter.wall) {
      WallSide.FRONT -> ClearRect(start, (room.lengthIn - d).coerceAtLeast(0), end, room.lengthIn)
      WallSide.BACK -> ClearRect(start, 0, end, d.coerceAtMost(room.lengthIn))
      WallSide.LEFT -> ClearRect(0, start, d.coerceAtMost(room.widthIn), end)
      WallSide.RIGHT -> ClearRect((room.widthIn - d).coerceAtLeast(0), start, room.widthIn, end)
    }
  }

  fun buildLayoutContextPrompt(
    project: LayoutProject,
    unit: MeasurementUnit,
    userPrompt: String,
  ): String {
    val room = project.room
    val shutter = project.shutter
    val clearZone = doorKeepClearZone(room, shutter)
    val clearances = GeometryEngine.computeAllClearances(project.objects, room)
    val metrics = GeometryEngine.computeOverallSpaceMetrics(project.objects, room, clearances)

    val overlappingPairs = mutableListOf<String>()
    for (i in project.objects.indices) {
      for (j in i + 1 until project.objects.size) {
        val a = project.objects[i]
        val b = project.objects[j]
        if (GeometryEngine.zOverlaps(a, b) && GeometryEngine.xyOverlaps(a, b)) {
          overlappingPairs.add("${a.name}<->${b.name}")
        }
      }
    }

    val doorBlockedItems =
      project.objects
        .filter { clearZone.overlaps(it) }
        .map { it.name }

    val itemsBlock =
      if (project.objects.isEmpty()) {
        "none (empty room)"
      } else {
        project.objects.joinToString("\n") { o ->
          val priceTag = if (o.price > 0.0) " price=${o.price}" else ""
          "- ${o.name} [${o.category}]: size=${o.widthIn}x${o.depthIn}x${o.heightIn}in, " +
            "rot=${o.rotation} (eff=${o.effectiveWidthIn}x${o.effectiveDepthIn}in), " +
            "pos=(${o.xIn},${o.yIn})->(${o.rightIn},${o.bottomIn}), elev=${o.elevationIn}, color=${o.color}$priceTag"
        }
      }

    val warnings =
      buildList {
        if (overlappingPairs.isNotEmpty()) {
          add("OVERLAPS(${overlappingPairs.size}): ${overlappingPairs.take(8).joinToString(", ")}")
        }
        if (doorBlockedItems.isNotEmpty()) {
          add("DOOR_BLOCKED: ${doorBlockedItems.take(6).joinToString(", ")}")
        }
        val tightest = metrics.tightestGapIn
        if (tightest != null && tightest < 30 && project.objects.isNotEmpty()) {
          add("TIGHTEST_GAP: ${tightest}in (<30in walkway)")
        }
      }.joinToString(" | ").ifBlank { "none" }

    return buildString {
      appendLine("SPACE: \"${project.name}\" (${project.category.label}), unit=${unit.shortLabel}")
      appendLine("ROOM: W=${room.widthIn}in x L=${room.lengthIn}in x H=${room.wallHeightIn}in")
      appendLine("WALLS: BACK=(y=0), FRONT=(y=${room.lengthIn}), LEFT=(x=0), RIGHT=(x=${room.widthIn})")
      appendLine(
        "DOOR: ${shutter.swingType.shortLabel} on ${shutter.wall.name} wall, " +
          "${shutter.widthIn}x${shutter.heightIn}in @ offset ${shutter.offsetIn}in (open ${shutter.openPercent}%), " +
          "KEEP_CLEAR=(${clearZone.x0},${clearZone.y0})..(${clearZone.x1},${clearZone.y1})"
      )
      appendLine(
        "METRICS: ${project.objects.size} items, free=${metrics.freePercent}%, " +
          "tightest=${metrics.tightestGapIn?.let { "${it}in" } ?: "n/a"}, warnings=[$warnings]"
      )
      appendLine("ROT_RULE: rot 0/180 => effW=widthIn, effD=depthIn; rot 90/270 => effW=depthIn, effD=widthIn. Always check x+effW<=${room.widthIn} and y+effD<=${room.lengthIn}.")
      appendLine("EXISTING_ITEMS:")
      appendLine(itemsBlock)
      appendLine("TASK_RULES: If organizing/optimizing/fixing, KEEP ALL existing items (do not omit any) and preserve their price/color. If adding items, use \"mode\":\"add\" or include all existing items too. Never overlap floor items or block KEEP_CLEAR.")
      append("USER_REQUEST: $userPrompt")
    }
  }

  fun sanitizeAndResolveLayout(
    parsedObjects: List<LayoutObject>,
    existingObjects: List<LayoutObject>,
    room: RoomConfig,
    shutter: ShutterConfig,
    applyMode: AiApplyMode,
    roomChanged: Boolean,
  ): SanitizedResult {
    // Preserve price/color from existing items when AI omits them on matching names
    val existingByName = existingObjects.associateBy { it.name.trim().lowercase() }
    val enriched =
      parsedObjects.mapIndexed { idx, obj ->
        val matched = existingByName[obj.name.trim().lowercase()]
        val resolvedPrice =
          if (obj.price <= 0.0 && matched != null && matched.price > 0.0) matched.price else obj.price
        val resolvedColor =
          if (obj.color.isBlank() && matched != null) matched.color
          else obj.color.ifBlank { DefaultData.swatchPalette[idx % DefaultData.swatchPalette.size] }
        GeometryEngine.clampObjectToRoom(
          obj.copy(price = resolvedPrice, color = resolvedColor),
          room,
        )
      }

    val effectiveShutter = GeometryEngine.clampShutterToRoom(shutter, room)
    val clearZone = doorKeepClearZone(room, effectiveShutter, depthIn = 30)

    val placed = mutableListOf<LayoutObject>()
    val queue =
      if (applyMode == AiApplyMode.ADD && !roomChanged) {
        existingObjects.map { GeometryEngine.clampObjectToRoom(it, room) }.also { placed.addAll(it) }
        enriched
      } else {
        enriched
      }

    var adjustedCount = 0
    for (candidate in queue) {
      val clamped = GeometryEngine.clampObjectToRoom(candidate, room)
      val collidesWithPlaced =
        placed.any { GeometryEngine.zOverlaps(clamped, it) && GeometryEngine.xyOverlaps(clamped, it) }
      val blocksDoor =
        !roomChanged &&
          candidate.elevationIn == 0 &&
          clearZone.overlaps(clamped) &&
          existingObjects.none { it.name.equals(clamped.name, ignoreCase = true) && clearZone.overlaps(it) }

      if (!collidesWithPlaced && !blocksDoor) {
        placed.add(clamped)
      } else {
        val relocated =
          findFreeSlot(clamped, placed, room, clearZone, avoidDoor = true)
            ?: findFreeSlot(clamped, placed, room, clearZone, avoidDoor = false)
            ?: clamped
        if (relocated.xIn != clamped.xIn || relocated.yIn != clamped.yIn) {
          adjustedCount++
        }
        placed.add(relocated)
      }
    }

    val finalOverlaps = countOverlaps(placed)
    val placedClearances = GeometryEngine.computeAllClearances(placed, room)
    val metrics = GeometryEngine.computeOverallSpaceMetrics(placed, room, placedClearances)
    val healthParts = mutableListOf<String>()
    if (adjustedCount > 0) healthParts.add("Auto-adjusted $adjustedCount item${if (adjustedCount == 1) "" else "s"}")
    healthParts.add(
      if (finalOverlaps == 0) "0 overlaps" else "$finalOverlaps overlap${if (finalOverlaps == 1) "" else "s"} left"
    )
    healthParts.add("${metrics.freePercent}% free")
    return SanitizedResult(
      objects = placed,
      adjustedCount = adjustedCount,
      healthNote = healthParts.joinToString(" · "),
    )
  }

  private fun countOverlaps(objects: List<LayoutObject>): Int {
    var count = 0
    for (i in objects.indices) {
      for (j in i + 1 until objects.size) {
        if (GeometryEngine.zOverlaps(objects[i], objects[j]) && GeometryEngine.xyOverlaps(objects[i], objects[j])) {
          count++
        }
      }
    }
    return count
  }

  private fun findFreeSlot(
    item: LayoutObject,
    placed: List<LayoutObject>,
    room: RoomConfig,
    clearZone: ClearRect,
    avoidDoor: Boolean,
  ): LayoutObject? {
    val maxX = (room.widthIn - item.effectiveWidthIn).coerceAtLeast(0)
    val maxY = (room.lengthIn - item.effectiveDepthIn).coerceAtLeast(0)
    if (maxX == 0 && maxY == 0) return null

    // Try searching outward from the AI's requested position first, then full room scan
    for (step in listOf(6, 2)) {
      var best: LayoutObject? = null
      var bestDistSq = Int.MAX_VALUE
      var y = 0
      while (y <= maxY) {
        var x = 0
        while (x <= maxX) {
          val trial = item.copy(xIn = x, yIn = y)
          val overlapsExisting =
            placed.any { GeometryEngine.zOverlaps(trial, it) && GeometryEngine.xyOverlaps(trial, it) }
          val blocksDoor = avoidDoor && trial.elevationIn == 0 && clearZone.overlaps(trial)
          if (!overlapsExisting && !blocksDoor) {
            val dx = x - item.xIn
            val dy = y - item.yIn
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
              bestDistSq = distSq
              best = trial
            }
          }
          x += step
        }
        y += step
      }
      if (best != null) return best
    }
    return null
  }
}
