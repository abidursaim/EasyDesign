package com.example.ui.view3d

import com.example.model.DoorSwingType
import com.example.model.LayoutObject
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.WallSide
import kotlin.math.max
import kotlin.math.min

/**
 * Procedural 3D architectural geometry builders for furniture, fixtures, corrugated roll-up
 * shutters, and glazed/panel doors. Every object respects its exact bounding footprint (`xIn`,
 * `yIn`, `effectiveWidthIn`, `effectiveDepthIn`, `heightIn`, `elevationIn`).
 */
internal object Room3DModels {

  typealias BoxDrawer =
    (
      cx: Float,
      cy: Float,
      cz: Float,
      sx: Float,
      sy: Float,
      sz: Float,
      fillColor: FloatArray,
      edgeColor: FloatArray,
      texId: Int,
      lit: Boolean,
      drawEdges: Boolean,
      uvScale: Float,
    ) -> Unit

  typealias CylinderDrawer =
    (
      cx: Float,
      cy: Float,
      cz: Float,
      radius: Float,
      length: Float,
      alongX: Boolean,
      fillColor: FloatArray,
      texId: Int,
    ) -> Unit

  fun drawFurnitureObject(
    obj: LayoutObject,
    room: RoomConfig,
    baseRgb: FloatArray,
    isSelected: Boolean,
    hasOverlap: Boolean,
    textures: Room3DTextures,
    drawBox: BoxDrawer,
  ) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val sx = obj.effectiveWidthIn / 12f
    val sy = obj.heightIn / 12f
    val sz = obj.effectiveDepthIn / 12f
    val minX = obj.xIn / 12f - rw / 2f
    val minZ = obj.yIn / 12f - rl / 2f
    val cx = minX + sx / 2f
    val cz = minZ + sz / 2f
    val baseY = obj.elevationIn / 12f

    val edgeColor =
      when {
        hasOverlap -> floatArrayOf(0.878f, 0.250f, 0.160f, 1f)
        isSelected -> floatArrayOf(0.878f, 0.310f, 0.200f, 1f)
        else -> floatArrayOf(baseRgb[0] * 0.42f, baseRgb[1] * 0.42f, baseRgb[2] * 0.42f, 0.85f)
      }
    val brighten = if (isSelected) 1.12f else 1f
    val bodyTint = floatArrayOf(min(1f, baseRgb[0] * brighten), min(1f, baseRgb[1] * brighten), min(1f, baseRgb[2] * brighten), 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    val lower = obj.name.lowercase()
    val cat = obj.category.lowercase()
    val facingX = sz > sx * 1.15f // Tall/vertical item rotated along Z faces toward room center along X

    when {
      lower.contains("glass") || lower.contains("showcase") || lower.contains("counter") && !lower.contains("cashier") -> {
        drawGlassShowcase(cx, baseY, cz, sx, sy, sz, baseRgb, isSelected, hasOverlap, textures.whiteTexId, drawBox)
      }
      lower.contains("wall shelf") || lower.contains("loft") || (cat.contains("overhead") && !lower.contains("pegboard")) -> {
        drawOpenShelfUnit(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, facingX, shelves = 1, dividers = 2, texId = textures.whiteTexId, drawBox = drawBox)
      }
      lower.contains("shelfed almirah") || lower.contains("wall rack") || lower.contains("rack") -> {
        val shelves = max(2, (sy / 1.35f).toInt().coerceAtMost(5))
        drawOpenShelfUnit(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, facingX, shelves = shelves, dividers = 1, texId = textures.walnutWoodTexId, drawBox = drawBox)
      }
      lower.contains("almirah") || lower.contains("cabinet") || lower.contains("wardrobe") -> {
        drawWalnutCabinet(cx, baseY, cz, sx, sy, sz, baseRgb, isSelected, hasOverlap, facingX, textures, drawBox)
      }
      lower.contains("cashier") -> {
        drawCashierCounter(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, facingX, textures, drawBox)
      }
      lower.contains("desk") || lower.contains("table") -> {
        drawTableOrDesk(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, textures.oakWoodTexId, drawBox)
      }
      lower.contains("stool") -> {
        drawStool(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, textures.oakWoodTexId, drawBox)
      }
      lower.contains("chair") -> {
        drawChair(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, facingX, textures.whiteTexId, drawBox)
      }
      lower.contains("bench") -> {
        drawBench(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, facingX, textures.oakWoodTexId, drawBox)
      }
      lower.contains("computer") || lower.contains("pos") -> {
        drawComputerPos(cx, baseY, cz, sx, sy, sz, isSelected, hasOverlap, textures.brushedMetalTexId, textures.whiteTexId, drawBox)
      }
      lower.contains("fridge") || lower.contains("cooler") -> {
        drawApplianceFridge(cx, baseY, cz, sx, sy, sz, bodyTint, edgeColor, facingX, textures, drawBox)
      }
      else -> {
        val plinthH = min(0.14f, sy * 0.12f)
        if (baseY <= 0.05f && sy > 0.4f) {
          drawBox(cx, baseY + plinthH / 2f, cz, sx * 0.94f, plinthH, sz * 0.94f, floatArrayOf(0.28f, 0.28f, 0.30f, 1f), noEdge, textures.whiteTexId, true, false, 1f)
          drawBox(cx, baseY + plinthH + (sy - plinthH) / 2f, cz, sx, sy - plinthH, sz, bodyTint, edgeColor, textures.whiteTexId, true, true, 1f)
        } else {
          drawBox(cx, baseY + sy / 2f, cz, sx, sy, sz, bodyTint, edgeColor, textures.whiteTexId, true, true, 1f)
        }
      }
    }
  }

  private fun drawGlassShowcase(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    baseRgb: FloatArray,
    isSelected: Boolean,
    hasOverlap: Boolean,
    whiteTex: Int,
    drawBox: BoxDrawer,
  ) {
    // Solid architectural base plinth
    val plinthH = min(0.28f, sy * 0.18f)
    val glassH = sy - plinthH
    val plinthColor = floatArrayOf(0.84f, 0.87f, 0.90f, 1f)
    val frameEdge =
      when {
        hasOverlap -> floatArrayOf(0.878f, 0.250f, 0.160f, 1f)
        isSelected -> floatArrayOf(0.878f, 0.310f, 0.200f, 1f)
        else -> floatArrayOf(0.42f, 0.68f, 0.84f, 0.92f)
      }
    drawBox(cx, baseY + plinthH / 2f, cz, sx * 0.98f, plinthH, sz * 0.98f, plinthColor, frameEdge, whiteTex, true, true, 1f)

    // Internal opaque floor deck inside display
    val tint =
      floatArrayOf(
        (baseRgb[0] * 0.55f + 0.35f).coerceIn(0f, 1f),
        (baseRgb[1] * 0.55f + 0.35f).coerceIn(0f, 1f),
        (baseRgb[2] * 0.55f + 0.38f).coerceIn(0f, 1f),
        0.92f,
      )
    drawBox(cx, baseY + plinthH + 0.03f, cz, sx * 0.95f, 0.06f, sz * 0.95f, tint, floatArrayOf(0f, 0f, 0f, 0f), whiteTex, true, false, 1f)

    // Mid internal glass shelf
    val shelfColor = floatArrayOf(0.68f, 0.87f, 0.96f, 0.52f)
    drawBox(cx, baseY + plinthH + glassH * 0.48f, cz, sx * 0.94f, 0.04f, sz * 0.94f, shelfColor, frameEdge, whiteTex, false, true, 1f)

    // Sky-blue tinted translucent glass enclosure
    val glassFill =
      floatArrayOf(
        (baseRgb[0] * 0.65f + 0.22f).coerceIn(0f, 1f),
        (baseRgb[1] * 0.65f + 0.30f).coerceIn(0f, 1f),
        (baseRgb[2] * 0.65f + 0.34f).coerceIn(0f, 1f),
        if (isSelected) 0.50f else 0.40f,
      )
    drawBox(cx, baseY + plinthH + glassH / 2f, cz, sx, glassH, sz, glassFill, frameEdge, whiteTex, true, true, 1f)
  }

  private fun drawWalnutCabinet(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    baseRgb: FloatArray,
    isSelected: Boolean,
    hasOverlap: Boolean,
    facingX: Boolean,
    textures: Room3DTextures,
    drawBox: BoxDrawer,
  ) {
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    val rimEdge =
      when {
        hasOverlap -> floatArrayOf(0.878f, 0.250f, 0.160f, 1f)
        isSelected -> floatArrayOf(0.878f, 0.310f, 0.200f, 1f)
        else -> floatArrayOf(0.24f, 0.16f, 0.10f, 0.90f)
      }
    // Use warm walnut texture tint blended gently with user-chosen swatch color
    val woodTint =
      floatArrayOf(
        (0.76f + baseRgb[0] * 0.24f).coerceIn(0f, 1f),
        (0.72f + baseRgb[1] * 0.24f).coerceIn(0f, 1f),
        (0.68f + baseRgb[2] * 0.24f).coerceIn(0f, 1f),
        1f,
      )
    val darkKick = floatArrayOf(0.32f, 0.22f, 0.14f, 1f)
    val handleCol = floatArrayOf(0.86f, 0.88f, 0.90f, 1f)
    val plinthH = min(0.24f, sy * 0.08f)

    // Base plinth / toe-kick
    drawBox(cx, baseY + plinthH / 2f, cz, sx * 0.96f, plinthH, sz * 0.96f, darkKick, noEdge, textures.whiteTexId, true, false, 1f)

    // Main wood cabinet carcass
    val bodyH = sy - plinthH
    val bodyY = baseY + plinthH + bodyH / 2f
    drawBox(cx, bodyY, cz, sx, bodyH, sz, woodTint, rimEdge, textures.walnutWoodTexId, true, true, 1.1f)

    // Dual front doors with center seam & twin brushed silver vertical handles
    val doorH = bodyH * 0.92f
    val doorThick = 0.05f
    val handleH = min(0.75f, doorH * 0.22f)
    val handleY = baseY + plinthH + bodyH * 0.48f
    val doorTint = floatArrayOf(woodTint[0] * 0.95f, woodTint[1] * 0.95f, woodTint[2] * 0.95f, 1f)
    if (facingX) {
      val doorFaceX = cx - sx / 2f - doorThick / 2f
      val halfW = sz * 0.46f
      drawBox(doorFaceX, bodyY, cz - sz * 0.245f, doorThick, doorH, halfW, doorTint, rimEdge, textures.walnutWoodTexId, true, true, 1f)
      drawBox(doorFaceX, bodyY, cz + sz * 0.245f, doorThick, doorH, halfW, doorTint, rimEdge, textures.walnutWoodTexId, true, true, 1f)
      drawBox(doorFaceX - 0.035f, handleY, cz - 0.14f, 0.04f, handleH, 0.04f, handleCol, noEdge, textures.brushedMetalTexId, true, false, 1f)
      drawBox(doorFaceX - 0.035f, handleY, cz + 0.14f, 0.04f, handleH, 0.04f, handleCol, noEdge, textures.brushedMetalTexId, true, false, 1f)
    } else {
      val doorFaceZ = cz + sz / 2f + doorThick / 2f
      val halfW = sx * 0.46f
      drawBox(cx - sx * 0.245f, bodyY, doorFaceZ, halfW, doorH, doorThick, doorTint, rimEdge, textures.walnutWoodTexId, true, true, 1f)
      drawBox(cx + sx * 0.245f, bodyY, doorFaceZ, halfW, doorH, doorThick, doorTint, rimEdge, textures.walnutWoodTexId, true, true, 1f)
      drawBox(cx - 0.14f, handleY, doorFaceZ + 0.035f, 0.04f, handleH, 0.04f, handleCol, noEdge, textures.brushedMetalTexId, true, false, 1f)
      drawBox(cx + 0.14f, handleY, doorFaceZ + 0.035f, 0.04f, handleH, 0.04f, handleCol, noEdge, textures.brushedMetalTexId, true, false, 1f)
    }
  }

  private fun drawOpenShelfUnit(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    facingX: Boolean,
    shelves: Int,
    dividers: Int,
    texId: Int,
    drawBox: BoxDrawer,
  ) {
    val t = 0.08f.coerceAtMost(min(sx, min(sy, sz)) * 0.16f)
    val darkBack = floatArrayOf(bodyTint[0] * 0.62f, bodyTint[1] * 0.62f, bodyTint[2] * 0.62f, 1f)
    // Top & bottom boards
    drawBox(cx, baseY + t / 2f, cz, sx, t, sz, bodyTint, edgeColor, texId, true, true, 1f)
    drawBox(cx, baseY + sy - t / 2f, cz, sx, t, sz, bodyTint, edgeColor, texId, true, true, 1f)

    if (facingX) {
      // Back panel (+X), open front (-X)
      drawBox(cx + sx / 2f - t / 2f, baseY + sy / 2f, cz, t, sy, sz, darkBack, edgeColor, texId, true, true, 1f)
      drawBox(cx, baseY + sy / 2f, cz - sz / 2f + t / 2f, sx, sy, t, bodyTint, edgeColor, texId, true, true, 1f)
      drawBox(cx, baseY + sy / 2f, cz + sz / 2f - t / 2f, sx, sy, t, bodyTint, edgeColor, texId, true, true, 1f)
      for (i in 1 until shelves) {
        val hy = baseY + (sy * i) / shelves
        drawBox(cx, hy, cz, sx - t, t * 0.9f, sz - t, bodyTint, edgeColor, texId, true, true, 1f)
      }
      if (dividers >= 2) {
        drawBox(cx, baseY + sy / 2f, cz, sx - t, sy - t, t * 0.9f, bodyTint, edgeColor, texId, true, true, 1f)
      }
    } else {
      // Back panel (-Z), open front (+Z)
      drawBox(cx, baseY + sy / 2f, cz - sz / 2f + t / 2f, sx, sy, t, darkBack, edgeColor, texId, true, true, 1f)
      drawBox(cx - sx / 2f + t / 2f, baseY + sy / 2f, cz, t, sy, sz, bodyTint, edgeColor, texId, true, true, 1f)
      drawBox(cx + sx / 2f - t / 2f, baseY + sy / 2f, cz, t, sy, sz, bodyTint, edgeColor, texId, true, true, 1f)
      for (i in 1 until shelves) {
        val hy = baseY + (sy * i) / shelves
        drawBox(cx, hy, cz, sx - t, t * 0.9f, sz - t, bodyTint, edgeColor, texId, true, true, 1f)
      }
      if (dividers >= 2) {
        drawBox(cx, baseY + sy / 2f, cz, t * 0.9f, sy - t, sz - t, bodyTint, edgeColor, texId, true, true, 1f)
      }
    }
  }

  private fun drawCashierCounter(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    facingX: Boolean,
    textures: Room3DTextures,
    drawBox: BoxDrawer,
  ) {
    val plinthH = 0.22f
    val topH = 0.14f
    val kickColor = floatArrayOf(0.24f, 0.25f, 0.27f, 1f)
    val topColor = floatArrayOf(0.95f, 0.94f, 0.91f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    drawBox(cx, baseY + plinthH / 2f, cz, sx * 0.94f, plinthH, sz * 0.94f, kickColor, noEdge, textures.whiteTexId, true, false, 1f)
    drawBox(cx, baseY + plinthH + (sy - plinthH - topH) / 2f, cz, sx * 0.98f, sy - plinthH - topH, sz * 0.98f, bodyTint, edgeColor, textures.walnutWoodTexId, true, true, 1f)
    drawBox(cx, baseY + sy - topH / 2f, cz, sx * 1.03f, topH, sz * 1.03f, topColor, edgeColor, textures.whiteTexId, true, true, 1f)
    // Raised privacy modesty lip on customer side
    val lipH = 0.35f
    if (facingX) {
      drawBox(cx - sx * 0.44f, baseY + sy + lipH / 2f, cz, 0.08f, lipH, sz * 0.92f, bodyTint, edgeColor, textures.walnutWoodTexId, true, true, 1f)
    } else {
      drawBox(cx, baseY + sy + lipH / 2f, cz + sz * 0.44f, sx * 0.92f, lipH, 0.08f, bodyTint, edgeColor, textures.walnutWoodTexId, true, true, 1f)
    }
  }

  private fun drawTableOrDesk(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    woodTex: Int,
    drawBox: BoxDrawer,
  ) {
    val topH = min(0.14f, sy * 0.12f)
    val legW = min(0.16f, min(sx, sz) * 0.12f)
    val legH = sy - topH
    val legColor = floatArrayOf(0.28f, 0.30f, 0.34f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    drawBox(cx, baseY + sy - topH / 2f, cz, sx, topH, sz, bodyTint, edgeColor, woodTex, true, true, 1f)
    val lx = sx / 2f - legW * 0.7f
    val lz = sz / 2f - legW * 0.7f
    for (dx in floatArrayOf(-lx, lx)) {
      for (dz in floatArrayOf(-lz, lz)) {
        drawBox(cx + dx, baseY + legH / 2f, cz + dz, legW, legH, legW, legColor, noEdge, woodTex, true, false, 1f)
      }
    }
  }

  private fun drawStool(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    woodTex: Int,
    drawBox: BoxDrawer,
  ) {
    val seatH = min(0.14f, sy * 0.16f)
    val legW = 0.09f
    val legH = sy - seatH
    val legColor = floatArrayOf(0.32f, 0.34f, 0.38f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    drawBox(cx, baseY + sy - seatH / 2f, cz, sx, seatH, sz, bodyTint, edgeColor, woodTex, true, true, 1f)
    val lx = sx / 2f - legW * 0.9f
    val lz = sz / 2f - legW * 0.9f
    for (dx in floatArrayOf(-lx, lx)) {
      for (dz in floatArrayOf(-lz, lz)) {
        drawBox(cx + dx, baseY + legH / 2f, cz + dz, legW, legH, legW, legColor, noEdge, woodTex, true, false, 1f)
      }
    }
    // Cross brace
    drawBox(cx, baseY + legH * 0.35f, cz, lx * 2f, 0.05f, 0.05f, legColor, noEdge, woodTex, true, false, 1f)
  }

  private fun drawChair(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    facingX: Boolean,
    whiteTex: Int,
    drawBox: BoxDrawer,
  ) {
    val seatY = baseY + sy * 0.52f
    val seatH = 0.14f
    val legW = 0.09f
    val legH = seatY - baseY - seatH / 2f
    val frameColor = floatArrayOf(0.24f, 0.26f, 0.30f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    drawBox(cx, seatY, cz, sx * 0.95f, seatH, sz * 0.95f, bodyTint, edgeColor, whiteTex, true, true, 1f)
    val lx = sx * 0.38f
    val lz = sz * 0.38f
    for (dx in floatArrayOf(-lx, lx)) {
      for (dz in floatArrayOf(-lz, lz)) {
        drawBox(cx + dx, baseY + legH / 2f, cz + dz, legW, legH, legW, frameColor, noEdge, whiteTex, true, false, 1f)
      }
    }
    val backH = sy * 0.44f
    val backY = seatY + seatH / 2f + backH / 2f
    if (facingX) {
      drawBox(cx + sx * 0.40f, backY, cz, 0.10f, backH, sz * 0.92f, bodyTint, edgeColor, whiteTex, true, true, 1f)
    } else {
      drawBox(cx, backY, cz - sz * 0.40f, sx * 0.92f, backH, 0.10f, bodyTint, edgeColor, whiteTex, true, true, 1f)
    }
  }

  private fun drawBench(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    facingX: Boolean,
    oakTex: Int,
    drawBox: BoxDrawer,
  ) {
    val topH = min(0.16f, sy * 0.20f)
    val legH = sy - topH
    val legColor = floatArrayOf(0.26f, 0.28f, 0.31f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    drawBox(cx, baseY + sy - topH / 2f, cz, sx, topH, sz, bodyTint, edgeColor, oakTex, true, true, 1f)
    if (facingX) {
      drawBox(cx, baseY + legH / 2f, cz - sz * 0.38f, sx * 0.78f, legH, 0.14f, legColor, noEdge, oakTex, true, false, 1f)
      drawBox(cx, baseY + legH / 2f, cz + sz * 0.38f, sx * 0.78f, legH, 0.14f, legColor, noEdge, oakTex, true, false, 1f)
    } else {
      drawBox(cx - sx * 0.38f, baseY + legH / 2f, cz, 0.14f, legH, sz * 0.78f, legColor, noEdge, oakTex, true, false, 1f)
      drawBox(cx + sx * 0.38f, baseY + legH / 2f, cz, 0.14f, legH, sz * 0.78f, legColor, noEdge, oakTex, true, false, 1f)
    }
  }

  private fun drawComputerPos(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    isSelected: Boolean,
    hasOverlap: Boolean,
    metalTex: Int,
    whiteTex: Int,
    drawBox: BoxDrawer,
  ) {
    val edge =
      when {
        hasOverlap -> floatArrayOf(0.878f, 0.250f, 0.160f, 1f)
        isSelected -> floatArrayOf(0.878f, 0.310f, 0.200f, 1f)
        else -> floatArrayOf(0.18f, 0.20f, 0.24f, 1f)
      }
    val metal = floatArrayOf(0.76f, 0.80f, 0.84f, 1f)
    val screen = floatArrayOf(0.14f, 0.18f, 0.24f, 1f)
    val display = floatArrayOf(0.24f, 0.62f, 0.90f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    // Base + stand neck
    drawBox(cx, baseY + 0.04f, cz, sx * 0.45f, 0.08f, sz * 0.45f, metal, edge, metalTex, true, true, 1f)
    drawBox(cx, baseY + sy * 0.32f, cz - sz * 0.1f, 0.10f, sy * 0.50f, 0.10f, metal, noEdge, metalTex, true, false, 1f)
    // Monitor frame + subtle illuminated screen
    drawBox(cx, baseY + sy * 0.68f, cz - sz * 0.05f, sx * 0.82f, sy * 0.62f, 0.09f, screen, edge, whiteTex, true, true, 1f)
    drawBox(cx, baseY + sy * 0.68f, cz - sz * 0.05f + 0.05f, sx * 0.74f, sy * 0.52f, 0.02f, display, noEdge, whiteTex, false, false, 1f)
  }

  private fun drawApplianceFridge(
    cx: Float,
    baseY: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    bodyTint: FloatArray,
    edgeColor: FloatArray,
    facingX: Boolean,
    textures: Room3DTextures,
    drawBox: BoxDrawer,
  ) {
    val handle = floatArrayOf(0.86f, 0.88f, 0.92f, 1f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    drawBox(cx, baseY + sy / 2f, cz, sx, sy, sz, bodyTint, edgeColor, textures.brushedMetalTexId, true, true, 1f)
    // Door split line & vertical handle
    if (facingX) {
      drawBox(cx - sx / 2f - 0.04f, baseY + sy * 0.62f, cz - sz * 0.32f, 0.05f, sy * 0.30f, 0.05f, handle, noEdge, textures.brushedMetalTexId, true, false, 1f)
    } else {
      drawBox(cx + sx * 0.32f, baseY + sy * 0.62f, cz + sz / 2f + 0.04f, 0.05f, sy * 0.30f, 0.05f, handle, noEdge, textures.brushedMetalTexId, true, false, 1f)
    }
  }

  /**
   * Draws the signature metallic corrugated roll-up shutter with cylindrical drum housing, end
   * brackets, side guide channels, bottom bar, and warm oak wood entrance threshold strip (or the
   * corresponding realistic panel/glass/archway door for the other 10 opening types).
   */
  fun drawShutterAndThreshold(
    shutter: ShutterConfig,
    room: RoomConfig,
    wallThickness: Float,
    textures: Room3DTextures,
    drawBox: BoxDrawer,
    drawCylinder: CylinderDrawer,
  ) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val off = shutter.offsetIn / 12f
    val sw = shutter.widthIn / 12f
    val sh = shutter.heightIn / 12f
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)

    val metalLight = floatArrayOf(0.86f, 0.88f, 0.90f, 1f)
    val metalMid = floatArrayOf(0.72f, 0.74f, 0.77f, 1f)
    val metalDark = floatArrayOf(0.56f, 0.59f, 0.62f, 1f)
    val metalEdge = floatArrayOf(0.38f, 0.40f, 0.43f, 0.90f)
    val frameWood = floatArrayOf(0.84f, 0.76f, 0.64f, 1f)
    val thresholdWood = floatArrayOf(0.95f, 0.90f, 0.82f, 1f)
    val glassPanel = floatArrayOf(0.45f, 0.78f, 0.96f, 0.38f)
    val glassEdge = floatArrayOf(0.22f, 0.55f, 0.76f, 0.90f)
    val doorPanel = floatArrayOf(0.76f, 0.60f, 0.44f, 1f)
    val doorEdge = floatArrayOf(0.42f, 0.28f, 0.16f, 0.95f)

    val alongX = shutter.wall == WallSide.FRONT || shutter.wall == WallSide.BACK
    val outwardSign =
      when (shutter.wall) {
        WallSide.FRONT -> 1f
        WallSide.BACK -> -1f
        WallSide.LEFT -> -1f
        WallSide.RIGHT -> 1f
      }

    if (alongX) {
      val wallCenterZ = if (shutter.wall == WallSide.FRONT) rl / 2f + wallThickness / 2f else -rl / 2f - wallThickness / 2f
      val cx = -rw / 2f + off + sw / 2f
      // Warm oak entrance floor threshold strip spanning slightly inside the opening
      val stripDepth = 1.05f
      val stripZ = if (shutter.wall == WallSide.FRONT) rl / 2f - stripDepth * 0.38f else -rl / 2f + stripDepth * 0.38f
      drawBox(cx, 0.025f, stripZ, sw + 0.06f, 0.04f, stripDepth, thresholdWood, floatArrayOf(0.48f, 0.34f, 0.20f, 0.7f), textures.oakWoodTexId, true, true, 1.4f)

      // Side jamb trim frames
      drawBox(cx - sw / 2f + 0.06f, sh / 2f, wallCenterZ, 0.12f, sh, wallThickness + 0.04f, frameWood, metalEdge, textures.oakWoodTexId, true, true, 1f)
      drawBox(cx + sw / 2f - 0.06f, sh / 2f, wallCenterZ, 0.12f, sh, wallThickness + 0.04f, frameWood, metalEdge, textures.oakWoodTexId, true, true, 1f)

      when (shutter.swingType) {
        DoorSwingType.ARCHWAY -> Unit
        DoorSwingType.ROLL_UP -> {
          val drumZ = wallCenterZ + outwardSign * (wallThickness * 0.62f)
          val drumY = sh - 0.12f
          val drumR = 0.42f
          // Brushed steel cylindrical roll-up shutter drum
          drawCylinder(cx, drumY, drumZ, drumR, sw + 0.36f, true, metalLight, textures.brushedMetalTexId)
          // Left & right mounting end-brackets
          drawBox(cx - sw / 2f - 0.16f, drumY, drumZ, 0.14f, drumR * 2.1f, drumR * 2.1f, metalDark, metalEdge, textures.brushedMetalTexId, true, true, 1f)
          drawBox(cx + sw / 2f + 0.16f, drumY, drumZ, 0.14f, drumR * 2.1f, drumR * 2.1f, metalDark, metalEdge, textures.brushedMetalTexId, true, true, 1f)
          // Hanging corrugated shutter curtain (~45% lowered)
          val curtainTop = drumY - drumR * 0.45f
          val curtainH = sh * 0.46f
          val slatCount = 12
          val slatH = curtainH / slatCount
          val slatZ = wallCenterZ + outwardSign * (wallThickness * 0.30f)
          for (s in 0 until slatCount) {
            val sy = curtainTop - (s + 0.5f) * slatH
            val col = if (s % 2 == 0) metalLight else metalMid
            drawBox(cx, sy, slatZ, sw - 0.16f, slatH * 0.96f, if (s % 2 == 0) 0.11f else 0.08f, col, noEdge, textures.brushedMetalTexId, true, false, 1f)
          }
          // Heavy bottom pull bar
          drawBox(cx, curtainTop - curtainH - 0.06f, slatZ, sw - 0.12f, 0.14f, 0.14f, metalDark, metalEdge, textures.brushedMetalTexId, true, true, 1f)
        }
        DoorSwingType.DOUBLE_SWING, DoorSwingType.DOUBLE_SLIDER -> {
          val isGlass = shutter.swingType == DoorSwingType.DOUBLE_SLIDER
          val pCol = if (isGlass) glassPanel else doorPanel
          val pEdge = if (isGlass) glassEdge else doorEdge
          val tex = if (isGlass) textures.whiteTexId else textures.oakWoodTexId
          val halfW = (sw - 0.24f) * 0.49f
          val zOff = if (isGlass) 0.06f else 0f
          drawBox(cx - sw * 0.23f, sh * 0.48f, wallCenterZ - zOff, halfW, sh * 0.96f, 0.08f, pCol, pEdge, tex, true, true, 1f)
          drawBox(cx + sw * 0.23f, sh * 0.48f, wallCenterZ + zOff, halfW, sh * 0.96f, 0.08f, pCol, pEdge, tex, true, true, 1f)
        }
        DoorSwingType.BI_FOLD -> {
          val fw = (sw - 0.24f) / 4f
          for (i in 0 until 4) {
            val fx = cx - (sw - 0.24f) / 2f + fw * (i + 0.5f)
            val zOff = if (i % 2 == 0) -0.05f else 0.06f
            drawBox(fx, sh * 0.48f, wallCenterZ + zOff, fw * 0.96f, sh * 0.96f, 0.08f, doorPanel, doorEdge, textures.oakWoodTexId, true, true, 1f)
          }
        }
        else -> {
          val isGlass = shutter.swingType == DoorSwingType.GLASS_SWING
          val pCol = if (isGlass) glassPanel else doorPanel
          val pEdge = if (isGlass) glassEdge else doorEdge
          val tex = if (isGlass) textures.whiteTexId else textures.oakWoodTexId
          drawBox(cx, sh * 0.48f, wallCenterZ, sw - 0.24f, sh * 0.96f, 0.09f, pCol, pEdge, tex, true, true, 1f)
          // Metallic door handle
          drawBox(cx + (sw * 0.30f), sh * 0.44f, wallCenterZ + outwardSign * 0.08f, 0.08f, 0.36f, 0.06f, metalLight, noEdge, textures.brushedMetalTexId, true, false, 1f)
        }
      }
    } else {
      val wallCenterX = if (shutter.wall == WallSide.LEFT) -rw / 2f - wallThickness / 2f else rw / 2f + wallThickness / 2f
      val cz = -rl / 2f + off + sw / 2f
      // Warm oak entrance floor threshold strip spanning slightly inside the opening
      val stripDepth = 1.05f
      val stripX = if (shutter.wall == WallSide.LEFT) -rw / 2f + stripDepth * 0.38f else rw / 2f - stripDepth * 0.38f
      drawBox(stripX, 0.025f, cz, stripDepth, 0.04f, sw + 0.06f, thresholdWood, floatArrayOf(0.48f, 0.34f, 0.20f, 0.7f), textures.oakWoodTexId, true, true, 1.4f)

      // Side jamb trim frames
      drawBox(wallCenterX, sh / 2f, cz - sw / 2f + 0.06f, wallThickness + 0.04f, sh, 0.12f, frameWood, metalEdge, textures.oakWoodTexId, true, true, 1f)
      drawBox(wallCenterX, sh / 2f, cz + sw / 2f - 0.06f, wallThickness + 0.04f, sh, 0.12f, frameWood, metalEdge, textures.oakWoodTexId, true, true, 1f)

      when (shutter.swingType) {
        DoorSwingType.ARCHWAY -> Unit
        DoorSwingType.ROLL_UP -> {
          val drumX = wallCenterX + outwardSign * (wallThickness * 0.62f)
          val drumY = sh - 0.12f
          val drumR = 0.42f
          // Brushed steel cylindrical roll-up shutter drum
          drawCylinder(drumX, drumY, cz, drumR, sw + 0.36f, false, metalLight, textures.brushedMetalTexId)
          drawBox(drumX, drumY, cz - sw / 2f - 0.16f, drumR * 2.1f, drumR * 2.1f, 0.14f, metalDark, metalEdge, textures.brushedMetalTexId, true, true, 1f)
          drawBox(drumX, drumY, cz + sw / 2f + 0.16f, drumR * 2.1f, drumR * 2.1f, 0.14f, metalDark, metalEdge, textures.brushedMetalTexId, true, true, 1f)
          val curtainTop = drumY - drumR * 0.45f
          val curtainH = sh * 0.46f
          val slatCount = 12
          val slatH = curtainH / slatCount
          val slatX = wallCenterX + outwardSign * (wallThickness * 0.30f)
          for (s in 0 until slatCount) {
            val sy = curtainTop - (s + 0.5f) * slatH
            val col = if (s % 2 == 0) metalLight else metalMid
            drawBox(slatX, sy, cz, if (s % 2 == 0) 0.11f else 0.08f, slatH * 0.96f, sw - 0.16f, col, noEdge, textures.brushedMetalTexId, true, false, 1f)
          }
          drawBox(slatX, curtainTop - curtainH - 0.06f, cz, 0.14f, 0.14f, sw - 0.12f, metalDark, metalEdge, textures.brushedMetalTexId, true, true, 1f)
        }
        DoorSwingType.DOUBLE_SWING, DoorSwingType.DOUBLE_SLIDER -> {
          val isGlass = shutter.swingType == DoorSwingType.DOUBLE_SLIDER
          val pCol = if (isGlass) glassPanel else doorPanel
          val pEdge = if (isGlass) glassEdge else doorEdge
          val tex = if (isGlass) textures.whiteTexId else textures.oakWoodTexId
          val halfW = (sw - 0.24f) * 0.49f
          val xOff = if (isGlass) 0.06f else 0f
          drawBox(wallCenterX - xOff, sh * 0.48f, cz - sw * 0.23f, 0.08f, sh * 0.96f, halfW, pCol, pEdge, tex, true, true, 1f)
          drawBox(wallCenterX + xOff, sh * 0.48f, cz + sw * 0.23f, 0.08f, sh * 0.96f, halfW, pCol, pEdge, tex, true, true, 1f)
        }
        DoorSwingType.BI_FOLD -> {
          val fw = (sw - 0.24f) / 4f
          for (i in 0 until 4) {
            val fz = cz - (sw - 0.24f) / 2f + fw * (i + 0.5f)
            val xOff = if (i % 2 == 0) -0.05f else 0.06f
            drawBox(wallCenterX + xOff, sh * 0.48f, fz, 0.08f, sh * 0.96f, fw * 0.96f, doorPanel, doorEdge, textures.oakWoodTexId, true, true, 1f)
          }
        }
        else -> {
          val isGlass = shutter.swingType == DoorSwingType.GLASS_SWING
          val pCol = if (isGlass) glassPanel else doorPanel
          val pEdge = if (isGlass) glassEdge else doorEdge
          val tex = if (isGlass) textures.whiteTexId else textures.oakWoodTexId
          drawBox(wallCenterX, sh * 0.48f, cz, 0.09f, sh * 0.96f, sw - 0.24f, pCol, pEdge, tex, true, true, 1f)
          drawBox(wallCenterX + outwardSign * 0.08f, sh * 0.44f, cz + (sw * 0.30f), 0.06f, 0.36f, 0.08f, metalLight, noEdge, textures.brushedMetalTexId, true, false, 1f)
        }
      }
    }
  }
}
