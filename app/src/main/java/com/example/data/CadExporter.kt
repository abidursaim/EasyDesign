package com.example.data

import com.example.model.DoorSwingType
import com.example.model.LayoutObject
import com.example.model.LayoutProject
import com.example.model.ShutterConfig
import com.example.model.WallSide
import java.util.Locale

enum class CadFormat(
  val label: String,
  val extension: String,
  val mimeType: String,
  val subtitle: String,
) {
  DXF_2D(
    label = "AutoCAD / LibreCAD 2D (.dxf)",
    extension = "dxf",
    mimeType = "application/dxf",
    subtitle = "Layered 2D CAD entities (Walls, Shutter, Furniture, Labels) for AutoCAD, LibreCAD, QCAD, DraftSight, Fusion 360",
  ),
  OBJ_3D(
    label = "3D Geometry (.obj)",
    extension = "obj",
    mimeType = "text/plain",
    subtitle = "3D extruded walls & elevated furniture meshes for Blender, SketchUp, Rhino, FreeCAD",
  ),
  SVG_VECTOR(
    label = "Vector CAD Blueprint (.svg)",
    extension = "svg",
    mimeType = "image/svg+xml",
    subtitle = "Scalable architectural vector plan for Illustrator, Inkscape, CorelDRAW",
  ),
}

enum class CadScaleUnit(
  val label: String,
  val factorFromInches: Float,
  val dxfInsUnits: Int,
  val unitSuffix: String,
) {
  INCHES("Inches (1:1 in)", 1f, 1, "in"),
  CENTIMETERS("Centimeters (cm)", 2.54f, 5, "cm"),
  MILLIMETERS("Millimeters (mm)", 25.4f, 4, "mm"),
  METERS("Meters (m)", 0.0254f, 6, "m"),
}

object CadExporter {

  fun export(
    project: LayoutProject,
    format: CadFormat,
    scaleUnit: CadScaleUnit = CadScaleUnit.INCHES,
  ): String {
    return when (format) {
      CadFormat.DXF_2D -> exportDxf2D(project, scaleUnit)
      CadFormat.OBJ_3D -> exportObj3D(project, scaleUnit)
      CadFormat.SVG_VECTOR -> exportSvg(project, scaleUnit)
    }
  }

  private fun fmt(v: Float): String = String.format(Locale.US, "%.4f", v)

  /**
   * Standard AutoCAD R2000 (AC1015) ASCII DXF with HEADER ($INSUNITS), TABLES (LAYER),
   * and ENTITIES (LWPOLYLINE, LINE, TEXT). Coordinates use architectural Y-up.
   */
  fun exportDxf2D(project: LayoutProject, scaleUnit: CadScaleUnit): String {
    val f = scaleUnit.factorFromInches
    val rw = project.room.widthIn * f
    val rl = project.room.lengthIn * f
    val sb = StringBuilder()

    fun pair(code: Int, value: Any) {
      sb.append(code).append('\n').append(value).append('\n')
    }

    // HEADER
    pair(0, "SECTION")
    pair(2, "HEADER")
    pair(9, "\$ACADVER")
    pair(1, "AC1015")
    pair(9, "\$INSUNITS")
    pair(70, scaleUnit.dxfInsUnits)
    pair(0, "ENDSEC")

    // TABLES -> LAYERS
    pair(0, "SECTION")
    pair(2, "TABLES")
    pair(0, "TABLE")
    pair(2, "LAYER")
    pair(70, 4)

    fun layerDef(name: String, colorIndex: Int) {
      pair(0, "LAYER")
      pair(2, name)
      pair(70, 0)
      pair(62, colorIndex)
      pair(6, "CONTINUOUS")
    }
    layerDef("WALLS", 7)
    layerDef("SHUTTER_DOOR", 30)
    layerDef("FURNITURE", 5)
    layerDef("LABELS", 3)
    pair(0, "ENDTAB")
    pair(0, "ENDSEC")

    // ENTITIES
    pair(0, "SECTION")
    pair(2, "ENTITIES")

    fun addClosedRect(layer: String, x0: Float, y0: Float, w: Float, h: Float) {
      pair(0, "LWPOLYLINE")
      pair(8, layer)
      pair(90, 4)
      pair(70, 1) // closed
      val pts = listOf(x0 to y0, (x0 + w) to y0, (x0 + w) to (y0 + h), x0 to (y0 + h))
      for ((px, py) in pts) {
        pair(10, fmt(px))
        pair(20, fmt(py))
      }
    }

    fun addLine(layer: String, x1: Float, y1: Float, x2: Float, y2: Float) {
      pair(0, "LINE")
      pair(8, layer)
      pair(10, fmt(x1))
      pair(20, fmt(y1))
      pair(30, "0.0")
      pair(11, fmt(x2))
      pair(21, fmt(y2))
      pair(31, "0.0")
    }

    fun addText(layer: String, x: Float, y: Float, height: Float, text: String) {
      pair(0, "TEXT")
      pair(8, layer)
      pair(10, fmt(x))
      pair(20, fmt(y))
      pair(30, "0.0")
      pair(40, fmt(height))
      pair(1, text.replace('\n', ' '))
    }

    // Outer & inner wall boundary (4-inch wall thickness)
    val wallT = 4f * f
    addClosedRect("WALLS", 0f, 0f, rw, rl)
    addClosedRect("WALLS", -wallT, -wallT, rw + wallT * 2f, rl + wallT * 2f)

    // Shutter / Door opening (flip Y so plan top = +rl, bottom = 0)
    val sh = project.shutter
    val off = sh.offsetIn * f
    val sw = sh.widthIn * f
    when (sh.wall) {
      WallSide.FRONT -> {
        addLine("SHUTTER_DOOR", off, 0f, off + sw, 0f)
        addLine("SHUTTER_DOOR", off, 0f, off, 6f * f)
        addLine("SHUTTER_DOOR", off + sw, 0f, off + sw, 6f * f)
      }
      WallSide.BACK -> {
        addLine("SHUTTER_DOOR", off, rl, off + sw, rl)
        addLine("SHUTTER_DOOR", off, rl, off, rl - 6f * f)
        addLine("SHUTTER_DOOR", off + sw, rl, off + sw, rl - 6f * f)
      }
      WallSide.LEFT -> {
        val y0 = rl - off - sw
        addLine("SHUTTER_DOOR", 0f, y0, 0f, y0 + sw)
        addLine("SHUTTER_DOOR", 0f, y0, 6f * f, y0)
        addLine("SHUTTER_DOOR", 0f, y0 + sw, 6f * f, y0 + sw)
      }
      WallSide.RIGHT -> {
        val y0 = rl - off - sw
        addLine("SHUTTER_DOOR", rw, y0, rw, y0 + sw)
        addLine("SHUTTER_DOOR", rw, y0, rw - 6f * f, y0)
        addLine("SHUTTER_DOOR", rw, y0 + sw, rw - 6f * f, y0 + sw)
      }
    }

    // Objects
    val labelH = (minOf(rw, rl) * 0.045f).coerceAtLeast(2.5f * f)
    for (obj in project.objects) {
      val ox = obj.xIn * f
      val ow = obj.effectiveWidthIn * f
      val oh = obj.effectiveDepthIn * f
      // Flip Y-axis to CAD Y-up
      val oy = rl - (obj.yIn * f) - oh
      addClosedRect("FURNITURE", ox, oy, ow, oh)
      addText(
        layer = "LABELS",
        x = ox + 1.5f * f,
        y = oy + oh * 0.45f,
        height = labelH.coerceAtMost(oh * 0.35f),
        text = "${obj.name} (${obj.effectiveWidthIn}x${obj.effectiveDepthIn}in)",
      )
    }

    // Room title block text
    addText(
      layer = "LABELS",
      x = 0f,
      y = -wallT - labelH * 1.8f,
      height = labelH,
      text = "${project.name} - ${project.room.widthIn}x${project.room.lengthIn} in (${scaleUnit.unitSuffix})",
    )

    pair(0, "ENDSEC")
    pair(0, "EOF")
    return sb.toString()
  }

  /**
   * Standard Wavefront 3D .OBJ geometry export (Y-up, right-handed) compatible with
   * Blender, SketchUp, Rhino, Fusion 360, FreeCAD.
   */
  fun exportObj3D(project: LayoutProject, scaleUnit: CadScaleUnit): String {
    val f = scaleUnit.factorFromInches
    val rw = project.room.widthIn * f
    val rl = project.room.lengthIn * f
    val wh = project.room.wallHeightIn * f
    val t = 4f * f

    val sb = StringBuilder()
    sb.append("# EasyDesign CAD 3D Export (${project.name})\n")
    sb.append("# Units: ${scaleUnit.label}\n\n")

    var vOffset = 1

    fun addBox(name: String, x0: Float, y0: Float, z0: Float, sx: Float, sy: Float, sz: Float) {
      val clean = name.replace(Regex("[^A-Za-z0-9_]+"), "_")
      sb.append("o $clean\n")
      val x1 = x0 + sx
      val y1 = y0 + sy
      val z1 = z0 + sz
      val verts = listOf(
        Triple(x0, y0, z0),
        Triple(x1, y0, z0),
        Triple(x1, y1, z0),
        Triple(x0, y1, z0),
        Triple(x0, y0, z1),
        Triple(x1, y0, z1),
        Triple(x1, y1, z1),
        Triple(x0, y1, z1),
      )
      for ((vx, vy, vz) in verts) {
        sb.append("v ${fmt(vx)} ${fmt(vy)} ${fmt(vz)}\n")
      }
      val o = vOffset
      sb.append("f ${o + 0} ${o + 3} ${o + 2} ${o + 1}\n") // -Z
      sb.append("f ${o + 4} ${o + 5} ${o + 6} ${o + 7}\n") // +Z
      sb.append("f ${o + 0} ${o + 1} ${o + 5} ${o + 4}\n") // bottom
      sb.append("f ${o + 2} ${o + 3} ${o + 7} ${o + 6}\n") // top
      sb.append("f ${o + 0} ${o + 4} ${o + 7} ${o + 3}\n") // -X
      sb.append("f ${o + 1} ${o + 2} ${o + 6} ${o + 5}\n") // +X
      sb.append('\n')
      vOffset += 8
    }

    // Floor slab
    addBox("Room_Floor", 0f, -t, 0f, rw, t, rl)

    // 4 Perimeter Walls
    addBox("Wall_Back", -t, 0f, -t, rw + t * 2f, wh, t)
    addBox("Wall_Front", -t, 0f, rl, rw + t * 2f, wh, t)
    addBox("Wall_Left", -t, 0f, 0f, t, wh, rl)
    addBox("Wall_Right", rw, 0f, 0f, t, wh, rl)

    // Placed Furniture / Objects
    for ((idx, obj) in project.objects.withIndex()) {
      addBox(
        name = "${idx + 1}_${obj.name}",
        x0 = obj.xIn * f,
        y0 = obj.elevationIn * f,
        z0 = obj.yIn * f,
        sx = obj.effectiveWidthIn * f,
        sy = obj.heightIn * f,
        sz = obj.effectiveDepthIn * f,
      )
    }
    return sb.toString()
  }

  /**
   * Scalable 2D Vector CAD Blueprint (.svg) compatible with Illustrator, Inkscape, CorelDRAW.
   */
  fun exportSvg(project: LayoutProject, scaleUnit: CadScaleUnit): String {
    val rw = project.room.widthIn
    val rl = project.room.lengthIn
    val pad = 24
    val vw = rw + pad * 2
    val vh = rl + pad * 2
    val sb = StringBuilder()

    sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
    sb.append(
      """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $vw $vh" width="${fmt(rw * scaleUnit.factorFromInches)}${scaleUnit.unitSuffix}" height="${fmt(rl * scaleUnit.factorFromInches)}${scaleUnit.unitSuffix}">"""
    ).append('\n')
    sb.append("""  <title>${escapeXml(project.name)}</title>""").append('\n')
    sb.append("""  <rect x="0" y="0" width="$vw" height="$vh" fill="#FBFBFB"/>""").append('\n')
    sb.append("""  <g transform="translate($pad,$pad)">""").append('\n')
    sb.append("""    <rect x="0" y="0" width="$rw" height="$rl" fill="#FFFFFF" stroke="#111111" stroke-width="2"/>""").append('\n')

    // Shutter / Door opening indicator
    val sh = project.shutter
    val (sx1, sy1, sx2, sy2) = shutterLineCoords(sh, rw, rl)
    val dashAttrSh = if (sh.swingType == DoorSwingType.ARCHWAY) """ stroke-dasharray="4,3"""" else ""
    sb.append("""    <line x1="$sx1" y1="$sy1" x2="$sx2" y2="$sy2" stroke="#D97706" stroke-width="3"$dashAttrSh/>""").append('\n')
    val smx = (sx1 + sx2) / 2f
    val smy = (sy1 + sy2) / 2f + if (sh.wall == WallSide.BACK) -4f else 6f
    sb.append("""    <text x="${fmt(smx)}" y="${fmt(smy)}" font-family="sans-serif" font-size="3.6" text-anchor="middle" fill="#D97706">${escapeXml(sh.swingType.shortLabel)}</text>""").append('\n')

    // Objects
    for (obj in project.objects) {
      val ow = obj.effectiveWidthIn
      val od = obj.effectiveDepthIn
      val dashAttr = if (obj.elevationIn > 0) """ stroke-dasharray="3,2"""" else ""
      sb.append(
        """    <rect x="${obj.xIn}" y="${obj.yIn}" width="$ow" height="$od" fill="${escapeXml(obj.color)}" fill-opacity="0.20" stroke="${escapeXml(obj.color)}" stroke-width="1.2"$dashAttr/>"""
      ).append('\n')
      val cx = obj.xIn + ow / 2f
      val cy = obj.yIn + od / 2f
      sb.append(
        """    <text x="${fmt(cx)}" y="${fmt(cy)}" font-family="sans-serif" font-size="4.5" text-anchor="middle" dominant-baseline="middle" fill="#111111">${escapeXml(obj.name)}</text>"""
      ).append('\n')
    }

    sb.append("""    <text x="0" y="${rl + 12}" font-family="monospace" font-size="5" fill="#444444">${escapeXml(project.name)} (${rw}" x ${rl}")</text>""").append('\n')
    sb.append("""  </g>""").append('\n')
    sb.append("""</svg>""").append('\n')
    return sb.toString()
  }

  private fun shutterLineCoords(sh: ShutterConfig, rw: Int, rl: Int): List<Int> {
    return when (sh.wall) {
      WallSide.FRONT -> listOf(sh.offsetIn, rl, sh.offsetIn + sh.widthIn, rl)
      WallSide.BACK -> listOf(sh.offsetIn, 0, sh.offsetIn + sh.widthIn, 0)
      WallSide.LEFT -> listOf(0, sh.offsetIn, 0, sh.offsetIn + sh.widthIn)
      WallSide.RIGHT -> listOf(rw, sh.offsetIn, rw, sh.offsetIn + sh.widthIn)
    }
  }

  private fun escapeXml(s: String): String =
    s.replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
}
