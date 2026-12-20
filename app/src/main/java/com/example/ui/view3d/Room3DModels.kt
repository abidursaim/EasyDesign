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
   * Draws all 16 shutter/door opening types with parametric mount side (`OUTSIDE`, `INSIDE`,
   * `FLUSH`), top box housing (`EXPOSED_DRUM`, `SQUARE_BOX`, `RECESSED_LINTEL`, `NONE`), exact
   * box depth/height, `openPercent` travel, finish color, optional wicket service door, side
   * guide rails, and entrance oak wood threshold strip.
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
    val openFrac = shutter.openPercent.coerceIn(0, 100) / 100f
    val closedFrac = 1f - openFrac
    val boxD = (shutter.boxDepthIn / 12f).coerceIn(0.32f, 1.8f)
    val boxH = (shutter.boxHeightIn / 12f).coerceIn(0.45f, 2.0f)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)

    val cR = shutter.color.r
    val cG = shutter.color.g
    val cB = shutter.color.b
    val metalLight = floatArrayOf(min(1f, cR * 1.07f), min(1f, cG * 1.07f), min(1f, cB * 1.07f), 1f)
    val metalMid = floatArrayOf(cR * 0.90f, cG * 0.90f, cB * 0.90f, 1f)
    val metalDark = floatArrayOf(cR * 0.68f, cG * 0.68f, cB * 0.68f, 1f)
    val metalEdge = floatArrayOf(cR * 0.42f, cG * 0.42f, cB * 0.42f, 0.92f)
    val meshBand = floatArrayOf(cR * 0.55f, cG * 0.58f, cB * 0.62f, 0.42f)
    val clearPoly = floatArrayOf(0.56f, 0.84f, 0.96f, 0.34f)
    val frameWood = floatArrayOf(0.84f, 0.76f, 0.64f, 1f)
    val thresholdWood = floatArrayOf(0.95f, 0.90f, 0.82f, 1f)
    val glassPanel = floatArrayOf(0.45f, 0.78f, 0.96f, 0.38f)
    val glassEdge = floatArrayOf(0.22f, 0.55f, 0.76f, 0.90f)
    val doorPanel = floatArrayOf(0.76f, 0.60f, 0.44f, 1f)
    val doorEdge = floatArrayOf(0.42f, 0.28f, 0.16f, 0.95f)
    val wicketColor = floatArrayOf(cR * 0.78f, cG * 0.78f, cB * 0.78f, 1f)
    val wicketEdge = floatArrayOf(0.82f, 0.46f, 0.12f, 0.95f)

    val alongX = shutter.wall == WallSide.FRONT || shutter.wall == WallSide.BACK
    val outwardSign =
      when (shutter.wall) {
        WallSide.FRONT -> 1f
        WallSide.BACK -> -1f
        WallSide.LEFT -> -1f
        WallSide.RIGHT -> 1f
      }
    val wallCenterN =
      when (shutter.wall) {
        WallSide.FRONT -> rl / 2f + wallThickness / 2f
        WallSide.BACK -> -rl / 2f - wallThickness / 2f
        WallSide.LEFT -> -rw / 2f - wallThickness / 2f
        WallSide.RIGHT -> rw / 2f + wallThickness / 2f
      }
    val centerT = if (alongX) -rw / 2f + off + sw / 2f else -rl / 2f + off + sw / 2f

    // Local coordinates: t = along opening width, y = vertical, n = outward from wall center
    fun localBox(
      tOff: Float,
      y: Float,
      nOff: Float,
      spanW: Float,
      h: Float,
      depth: Float,
      fill: FloatArray,
      edge: FloatArray,
      texId: Int,
      lit: Boolean = true,
      drawEdges: Boolean = true,
      uvScale: Float = 1f,
    ) {
      val nCoord = wallCenterN + outwardSign * nOff
      if (alongX) {
        drawBox(centerT + tOff, y, nCoord, spanW, h, depth, fill, edge, texId, lit, drawEdges, uvScale)
      } else {
        drawBox(nCoord, y, centerT + tOff, depth, h, spanW, fill, edge, texId, lit, drawEdges, uvScale)
      }
    }

    fun localCylinder(
      tOff: Float,
      y: Float,
      nOff: Float,
      radius: Float,
      length: Float,
      fill: FloatArray,
      texId: Int,
    ) {
      val nCoord = wallCenterN + outwardSign * nOff
      if (alongX) {
        drawCylinder(centerT + tOff, y, nCoord, radius, length, true, fill, texId)
      } else {
        drawCylinder(nCoord, y, centerT + tOff, radius, length, false, fill, texId)
      }
    }

    // Mount projection offset along outward normal
    val mountOffsetSign =
      when (shutter.mountSide) {
        com.example.model.ShutterMountSide.OUTSIDE -> 1f
        com.example.model.ShutterMountSide.INSIDE -> -1f
        com.example.model.ShutterMountSide.FLUSH -> 0f
      }
    val curtainN =
      when (shutter.mountSide) {
        com.example.model.ShutterMountSide.OUTSIDE -> wallThickness * 0.34f
        com.example.model.ShutterMountSide.INSIDE -> -wallThickness * 0.38f
        com.example.model.ShutterMountSide.FLUSH -> 0f
      }
    val housingN =
      if (mountOffsetSign == 0f) 0f
      else mountOffsetSign * (wallThickness * 0.50f + boxD * 0.42f)

    // 1. Optional warm oak wood entrance threshold strip inside opening
    if (shutter.hasThresholdStrip) {
      val stripDepth = 1.05f
      val stripNOff = -(wallThickness * 0.5f + stripDepth * 0.38f)
      localBox(
        tOff = 0f,
        y = 0.025f,
        nOff = stripNOff,
        spanW = sw + 0.06f,
        h = 0.04f,
        depth = stripDepth,
        fill = thresholdWood,
        edge = floatArrayOf(0.48f, 0.34f, 0.20f, 0.7f),
        texId = textures.oakWoodTexId,
        lit = true,
        drawEdges = true,
        uvScale = 1.4f,
      )
    }

    // 2. Optional vertical side jamb / guide channels
    if (shutter.hasSideGuides) {
      val guideTex = if (shutter.swingType.isShutterOrGate) textures.brushedMetalTexId else textures.oakWoodTexId
      val guideCol = if (shutter.swingType.isShutterOrGate) metalDark else frameWood
      val guideEdge = if (shutter.swingType.isShutterOrGate) metalEdge else doorEdge
      val guideN = if (shutter.swingType.isShutterOrGate) curtainN else 0f
      val guideDepth = if (shutter.swingType.isShutterOrGate) max(0.18f, wallThickness * 0.45f) else wallThickness + 0.04f
      localBox(-sw / 2f + 0.06f, sh / 2f, guideN, 0.12f, sh, guideDepth, guideCol, guideEdge, guideTex)
      localBox(sw / 2f - 0.06f, sh / 2f, guideN, 0.12f, sh, guideDepth, guideCol, guideEdge, guideTex)
    }

    when (shutter.swingType) {
      DoorSwingType.ARCHWAY -> Unit

      DoorSwingType.ROLL_UP,
      DoorSwingType.PERFORATED_ROLL_UP,
      DoorSwingType.TRANSPARENT_ROLL_UP -> {
        val hasBox = shutter.hasVisibleBox
        val topHeaderY =
          when (shutter.boxType) {
            com.example.model.ShutterBoxType.EXPOSED_DRUM -> {
              val drumR = (min(boxD, boxH) * 0.48f).coerceIn(0.24f, 0.65f)
              val drumY = sh - drumR * 0.32f
              localCylinder(0f, drumY, housingN, drumR, sw + 0.34f, metalLight, textures.brushedMetalTexId)
              localBox(-sw / 2f - 0.14f, drumY, housingN, 0.14f, drumR * 2.05f, drumR * 2.05f, metalDark, metalEdge, textures.brushedMetalTexId)
              localBox(sw / 2f + 0.14f, drumY, housingN, 0.14f, drumR * 2.05f, drumR * 2.05f, metalDark, metalEdge, textures.brushedMetalTexId)
              drumY - drumR * 0.45f
            }
            com.example.model.ShutterBoxType.SQUARE_BOX -> {
              val hoodY = sh - boxH * 0.30f
              localBox(0f, hoodY, housingN, sw + 0.24f, boxH, boxD, metalMid, metalEdge, textures.brushedMetalTexId)
              // Bottom drip lip trim on hood
              localBox(0f, hoodY - boxH * 0.50f, housingN, sw + 0.26f, 0.06f, boxD + 0.04f, metalDark, noEdge, textures.brushedMetalTexId, drawEdges = false)
              hoodY - boxH * 0.50f
            }
            com.example.model.ShutterBoxType.RECESSED_LINTEL -> {
              localBox(0f, sh - 0.08f, 0f, sw, 0.16f, wallThickness + 0.02f, metalDark, metalEdge, textures.brushedMetalTexId)
              sh - 0.16f
            }
            com.example.model.ShutterBoxType.NONE -> sh
          }

        val maxCurtainH = (topHeaderY - 0.06f).coerceAtLeast(0.4f)
        val curtainH = maxCurtainH * closedFrac
        if (curtainH > 0.18f) {
          val slatCount = max(4, (curtainH / 0.28f).toInt().coerceAtMost(24))
          val slatH = curtainH / slatCount
          for (s in 0 until slatCount) {
            val sy = topHeaderY - (s + 0.5f) * slatH
            when (shutter.swingType) {
              DoorSwingType.PERFORATED_ROLL_UP -> {
                val isMesh = s % 2 == 1
                val col = if (isMesh) meshBand else metalLight
                localBox(0f, sy, curtainN, sw - 0.16f, slatH * 0.94f, if (isMesh) 0.05f else 0.10f, col, noEdge, textures.brushedMetalTexId, lit = !isMesh, drawEdges = false)
              }
              DoorSwingType.TRANSPARENT_ROLL_UP -> {
                // Transparent polycarbonate slats with aluminum stiffener ribs
                localBox(0f, sy, curtainN, sw - 0.16f, slatH * 0.88f, 0.05f, clearPoly, noEdge, textures.whiteTexId, lit = false, drawEdges = false)
                localBox(0f, sy - slatH * 0.44f, curtainN, sw - 0.14f, 0.04f, 0.08f, metalLight, noEdge, textures.brushedMetalTexId, drawEdges = false)
              }
              else -> {
                val col = if (s % 2 == 0) metalLight else metalMid
                localBox(0f, sy, curtainN, sw - 0.16f, slatH * 0.96f, if (s % 2 == 0) 0.11f else 0.08f, col, noEdge, textures.brushedMetalTexId, drawEdges = false)
              }
            }
          }
          // Heavy bottom pull bar
          localBox(0f, topHeaderY - curtainH - 0.06f, curtainN, sw - 0.12f, 0.14f, 0.14f, metalDark, metalEdge, textures.brushedMetalTexId)

          // Optional wicket walk-in door when shutter is mostly closed
          if (shutter.hasWicketDoor && openFrac <= 0.35f && sw >= 3.2f && curtainH >= 3.5f) {
            val wkW = min(2.2f, sw * 0.42f)
            val wkH = min(curtainH - 0.4f, 5.2f)
            val wkY = (topHeaderY - curtainH) + wkH * 0.5f + 0.05f
            localBox(0f, wkY, curtainN + (if (mountOffsetSign < 0f) -0.04f else 0.04f), wkW, wkH, 0.12f, wicketColor, wicketEdge, textures.brushedMetalTexId)
            localBox(wkW * 0.34f, wkY - 0.1f, curtainN + (if (mountOffsetSign < 0f) -0.10f else 0.10f), 0.08f, 0.34f, 0.06f, metalLight, noEdge, textures.brushedMetalTexId, drawEdges = false)
          }
        } else if (hasBox || shutter.boxType == com.example.model.ShutterBoxType.NONE) {
          // Fully raised — show bottom pull bar tucked cleanly under top header
          localBox(0f, topHeaderY - 0.08f, curtainN, sw - 0.12f, 0.12f, 0.14f, metalDark, metalEdge, textures.brushedMetalTexId)
        }
      }

      DoorSwingType.SECTIONAL_OVERHEAD -> {
        val trackLen = sh * 0.65f
        val insideZ = -wallThickness * 0.5f - trackLen * 0.5f
        // Horizontal ceiling track rails running inside the shop
        localBox(-sw / 2f + 0.08f, sh - 0.08f, insideZ, 0.08f, 0.08f, trackLen, metalDark, metalEdge, textures.brushedMetalTexId)
        localBox(sw / 2f - 0.08f, sh - 0.08f, insideZ, 0.08f, 0.08f, trackLen, metalDark, metalEdge, textures.brushedMetalTexId)

        if (shutter.boxType == com.example.model.ShutterBoxType.SQUARE_BOX) {
          localBox(0f, sh - boxH * 0.25f, housingN, sw + 0.20f, boxH * 0.72f, boxD, metalMid, metalEdge, textures.brushedMetalTexId)
        }

        // Vertical hanging sectional panels
        val verticalH = (sh - 0.12f) * closedFrac
        if (verticalH > 0.25f) {
          val panelCount = max(1, (verticalH / 1.35f).toInt().coerceAtMost(5))
          val pH = verticalH / panelCount
          for (i in 0 until panelCount) {
            val py = (sh - 0.12f) - (i + 0.5f) * pH
            localBox(0f, py, curtainN, sw - 0.18f, pH * 0.94f, 0.12f, metalLight, metalEdge, textures.brushedMetalTexId)
          }
        }
        // Overhead tucked panels extending horizontally inside the ceiling tracks
        val overheadLen = (sh - 0.12f) * openFrac * 0.65f
        if (overheadLen > 0.25f) {
          val oCount = max(1, (overheadLen / 1.35f).toInt().coerceAtMost(5))
          val oD = overheadLen / oCount
          for (i in 0 until oCount) {
            val pz = -wallThickness * 0.5f - (i + 0.5f) * oD
            localBox(0f, sh - 0.10f, pz, sw - 0.18f, 0.10f, oD * 0.94f, metalMid, metalEdge, textures.brushedMetalTexId)
          }
        }
      }

      DoorSwingType.COLLAPSIBLE_GATE,
      DoorSwingType.ACCORDION_SECURITY -> {
        val spanFrac = (1f - openFrac * 0.78f).coerceIn(0.22f, 1f)
        val activeW = (sw - 0.20f) * spanFrac
        val startT = -sw / 2f + 0.12f
        val barCount = max(4, (activeW / 0.38f).toInt().coerceAtMost(18))
        val step = activeW / barCount
        for (i in 0..barCount) {
          val tOff = startT + i * step
          val depthOff =
            if (shutter.swingType == DoorSwingType.ACCORDION_SECURITY && i % 2 == 1) 0.14f else 0f
          localBox(tOff, sh * 0.49f, curtainN + mountOffsetSign * depthOff, if (shutter.swingType == DoorSwingType.COLLAPSIBLE_GATE) 0.06f else step * 0.85f, sh * 0.96f, if (shutter.swingType == DoorSwingType.COLLAPSIBLE_GATE) 0.09f else 0.05f, if (i % 2 == 0) metalLight else metalDark, metalEdge, textures.brushedMetalTexId)
        }
        // Horizontal lattice tie bars for collapsible grille
        if (shutter.swingType == DoorSwingType.COLLAPSIBLE_GATE) {
          for (hFrac in listOf(0.20f, 0.50f, 0.80f)) {
            localBox(startT + activeW * 0.5f, sh * hFrac, curtainN, activeW, 0.06f, 0.06f, metalDark, noEdge, textures.brushedMetalTexId, drawEdges = false)
          }
        }
        // Top & bottom channel rail tracks
        localBox(0f, sh - 0.06f, curtainN, sw, 0.12f, 0.14f, metalDark, metalEdge, textures.brushedMetalTexId)
        localBox(0f, 0.06f, curtainN, sw, 0.08f, 0.12f, metalDark, metalEdge, textures.brushedMetalTexId)
      }

      DoorSwingType.DOUBLE_SWING, DoorSwingType.DOUBLE_SLIDER -> {
        val isGlass = shutter.swingType == DoorSwingType.DOUBLE_SLIDER
        val pCol = if (isGlass) glassPanel else doorPanel
        val pEdge = if (isGlass) glassEdge else doorEdge
        val tex = if (isGlass) textures.whiteTexId else textures.oakWoodTexId
        val halfW = (sw - 0.24f) * 0.49f
        val nSlide = if (isGlass) 0.06f else 0f
        val slideOff = if (isGlass) sw * 0.18f * openFrac else 0f
        localBox(-sw * 0.23f - slideOff * 0.5f, sh * 0.48f, -nSlide, halfW, sh * 0.96f, 0.08f, pCol, pEdge, tex)
        localBox(sw * 0.23f + slideOff * 0.5f, sh * 0.48f, nSlide, halfW, sh * 0.96f, 0.08f, pCol, pEdge, tex)
      }

      DoorSwingType.BI_FOLD -> {
        val panels = 4
        val activeW = (sw - 0.24f) * (1f - openFrac * 0.55f)
        val fw = activeW / panels
        for (i in 0 until panels) {
          val tOff = -(sw - 0.24f) / 2f + fw * (i + 0.5f)
          val nOff = (if (i % 2 == 0) -0.05f else 0.08f) + mountOffsetSign * (openFrac * 0.18f)
          localBox(tOff, sh * 0.48f, nOff, fw * 0.96f, sh * 0.96f, 0.08f, doorPanel, doorEdge, textures.oakWoodTexId)
        }
      }

      else -> {
        val isGlass = shutter.swingType == DoorSwingType.GLASS_SWING
        val isSlider = shutter.swingType == DoorSwingType.SLIDING
        val pCol = if (isGlass) glassPanel else doorPanel
        val pEdge = if (isGlass) glassEdge else doorEdge
        val tex = if (isGlass) textures.whiteTexId else textures.oakWoodTexId
        val slideShift = if (isSlider) (sw * 0.42f * openFrac) else 0f
        localBox(slideShift, sh * 0.48f, curtainN * 0.45f, sw - 0.24f, sh * 0.96f, 0.09f, pCol, pEdge, tex)
        // Metallic door handle
        localBox(sw * 0.30f + slideShift, sh * 0.44f, curtainN * 0.45f + outwardSign * 0.08f, 0.08f, 0.36f, 0.06f, metalLight, noEdge, textures.brushedMetalTexId, drawEdges = false)
      }
    }
  }
}
