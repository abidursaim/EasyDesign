package com.example.ui.view3d

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.CameraPreset
import com.example.model.ClearanceGap
import com.example.model.ClearanceMode
import com.example.model.EasyDesignState
import com.example.model.MeasurementUnit
import com.example.model.ObjectClearances
import com.example.model.PairwiseGap
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.UnitFormat
import com.example.model.WallSide
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class RoomGLRenderer(
  private val isDarkThemeProvider: () -> Boolean,
  private val onOverlayUpdated: ((Room3DOverlaySnapshot) -> Unit)? = null,
) : GLSurfaceView.Renderer {

  @Volatile var state: EasyDesignState = EasyDesignState()
  @Volatile var clearancesMap: Map<String, ObjectClearances> = emptyMap()
  @Volatile var wallEndingsMap: Map<String, ObjectClearances> = emptyMap()
  @Volatile var pairwiseGaps: List<PairwiseGap> = emptyList()
  @Volatile var objectToOthersGaps: List<PairwiseGap> = emptyList()

  // Orbit camera parameters (in feet, 1 unit = 12 inches)
  @Volatile var azimuthDeg: Float = 38f
  @Volatile var elevationDeg: Float = 31f
  @Volatile var distanceFt: Float = 15f
  @Volatile var targetX: Float = 0f
  @Volatile var targetY: Float = 2.6f
  @Volatile var targetZ: Float = 0f

  private val viewMatrix = FloatArray(16)
  private val projMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private val invVpMatrix = FloatArray(16)
  private val modelMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)

  private var viewportWidth = 1
  private var viewportHeight = 1

  private var programId = 0
  private var aPositionLoc = 0
  private var aNormalLoc = 0
  private var aUvLoc = 0
  private var uMvpLoc = 0
  private var uModelLoc = 0
  private var uColorLoc = 0
  private var uUseLightLoc = 0
  private var uLightDirLoc = 0
  private var uTexLoc = 0
  private var uUvScaleLoc = 0

  private lateinit var cubeVertexBuffer: FloatBuffer
  private lateinit var cubeIndexBuffer: ShortBuffer
  private lateinit var edgeVertexBuffer: FloatBuffer
  private lateinit var cylVertexBuffer: FloatBuffer
  private var cylVertexCount = 0
  private var dynamicLineBuffer: FloatBuffer = createFloatBuffer(FloatArray(4096 * 3))
  private val textures = Room3DTextures()

  private val matrixLock = Any()
  private val invVpMatrixSnapshot = FloatArray(16)
  private var snapshotWidth = 1
  private var snapshotHeight = 1

  private val wallThickness = 0.32f

  fun applyCameraPreset(preset: CameraPreset, room: RoomConfig, shutter: ShutterConfig) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val wh = room.wallHeightIn / 12f
    val maxSpan = max(rw, rl)
    when (preset) {
      CameraPreset.ISOMETRIC -> {
        azimuthDeg = 38f
        elevationDeg = 31f
        distanceFt = (maxSpan * 1.95f).coerceAtLeast(11.5f)
        targetX = 0f
        targetY = wh * 0.34f
        targetZ = 0f
      }
      CameraPreset.TOP_DOWN -> {
        azimuthDeg = 0f
        elevationDeg = 86f
        distanceFt = (maxSpan * 1.68f).coerceAtLeast(10.5f)
        targetX = 0f
        targetY = 0f
        targetZ = 0f
      }
      CameraPreset.EYE_LEVEL -> {
        azimuthDeg = 12f
        elevationDeg = 4f
        distanceFt = 2.4f
        targetX = 0f
        targetY = 4.6f
        targetZ = -rl * 0.12f
      }
      CameraPreset.FRONT_ENTRANCE -> {
        azimuthDeg =
          when (shutter.wall) {
            WallSide.FRONT -> 0f
            WallSide.RIGHT -> 90f
            WallSide.BACK -> 180f
            WallSide.LEFT -> 270f
          }
        elevationDeg = 22f
        distanceFt = (maxSpan * 1.65f).coerceAtLeast(10f)
        targetX = 0f
        targetY = wh * 0.34f
        targetZ = 0f
      }
    }
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    programId = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
    aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
    aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
    aUvLoc = GLES20.glGetAttribLocation(programId, "aUv")
    uMvpLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
    uModelLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
    uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
    uUseLightLoc = GLES20.glGetUniformLocation(programId, "uUseLight")
    uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
    uTexLoc = GLES20.glGetUniformLocation(programId, "uTexture")
    uUvScaleLoc = GLES20.glGetUniformLocation(programId, "uUvScale")

    cubeVertexBuffer = createFloatBuffer(UNIT_CUBE_VERTICES)
    cubeIndexBuffer = createShortBuffer(UNIT_CUBE_INDICES)
    edgeVertexBuffer = createFloatBuffer(UNIT_CUBE_EDGES)
    val cylData = buildUnitCylinderVertices(segments = 24)
    cylVertexBuffer = createFloatBuffer(cylData)
    cylVertexCount = cylData.size / 8
    textures.init()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    viewportWidth = max(1, width)
    viewportHeight = max(1, height)
    synchronized(matrixLock) {
      snapshotWidth = viewportWidth
      snapshotHeight = viewportHeight
    }
    GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
    Matrix.perspectiveM(projMatrix, 0, 42f, aspect, 0.2f, 260f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val dark = isDarkThemeProvider()
    // Warm architectural studio backdrop matching the diorama render
    if (dark) {
      GLES20.glClearColor(0.102f, 0.114f, 0.129f, 1f) // #1A1D21
    } else {
      GLES20.glClearColor(0.878f, 0.886f, 0.898f, 1f) // #E0E2E5
    }
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    GLES20.glUseProgram(programId)
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    GLES20.glUniform1i(uTexLoc, 0)

    val azRad = Math.toRadians(azimuthDeg.toDouble())
    val elRad = Math.toRadians(elevationDeg.toDouble())
    val cosEl = cos(elRad).toFloat()
    val camX = targetX + distanceFt * cosEl * sin(azRad).toFloat()
    val camY = targetY + distanceFt * sin(elRad).toFloat()
    val camZ = targetZ + distanceFt * cosEl * cos(azRad).toFloat()

    Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)
    synchronized(matrixLock) {
      System.arraycopy(invVpMatrix, 0, invVpMatrixSnapshot, 0, 16)
      snapshotWidth = viewportWidth
      snapshotHeight = viewportHeight
    }

    // Soft overhead-left warm architectural studio key light
    GLES20.glUniform3f(uLightDirLoc, -0.45f, 0.82f, 0.36f)

    val current = state
    val room = current.room
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val wh = room.wallHeightIn / 12f
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)

    // 0. Soft floating studio drop shadow under the concrete diorama slab
    GLES20.glDepthMask(false)
    val slabW = rw + wallThickness * 2f
    val slabL = rl + wallThickness * 2f
    val dropAlpha = if (dark) 0.28f else 0.10f
    drawBox(0.18f, -0.40f, 0.22f, slabW * 1.12f, 0.02f, slabL * 1.12f, floatArrayOf(0f, 0f, 0f, dropAlpha * 0.45f), noEdge, textures.whiteTexId, false, false, 1f)
    drawBox(0.10f, -0.39f, 0.14f, slabW * 1.05f, 0.02f, slabL * 1.05f, floatArrayOf(0f, 0f, 0f, dropAlpha * 0.85f), noEdge, textures.whiteTexId, false, false, 1f)
    GLES20.glDepthMask(true)

    // 1. Concrete foundation slab base
    val slabSideColor = if (dark) floatArrayOf(0.24f, 0.26f, 0.28f, 1f) else floatArrayOf(0.68f, 0.69f, 0.70f, 1f)
    val slabEdge = if (dark) floatArrayOf(0.15f, 0.16f, 0.18f, 0.9f) else floatArrayOf(0.45f, 0.46f, 0.48f, 0.75f)
    drawBox(0f, -0.20f, 0f, slabW, 0.36f, slabL, slabSideColor, slabEdge, textures.concreteDarkTexId, true, true, 1.5f)

    // 1b. Polished concrete interior floor surface
    val floorTex = if (dark) textures.concreteDarkTexId else textures.concreteLightTexId
    drawBox(0f, -0.01f, 0f, rw, 0.04f, rl, floatArrayOf(1f, 1f, 1f, 1f), noEdge, floorTex, true, false, 1.6f)

    // 2. Subtle architectural floor grid lines (kept faint so concrete sheen breathes)
    drawFloorGrid(room, dark)

    // 2b. Soft contact shadows + wall-floor ambient occlusion strips
    GLES20.glDepthMask(false)
    val wallDefs = buildWallSegments(room, current.shutter, camX, camZ)
    val aoColor = floatArrayOf(0f, 0f, 0f, if (dark) 0.22f else 0.10f)
    for (seg in wallDefs.filter { !it.isCutaway }) {
      if (seg.sx > seg.sz) {
        drawBox(seg.cx, 0.016f, seg.cz, seg.sx, 0.01f, seg.sz + 0.55f, aoColor, noEdge, textures.whiteTexId, false, false, 1f)
      } else {
        drawBox(seg.cx, 0.016f, seg.cz, seg.sx + 0.55f, 0.01f, seg.sz, aoColor, noEdge, textures.whiteTexId, false, false, 1f)
      }
    }

    val shadowBase = if (dark) 0.22f else 0.09f
    for (obj in current.objects) {
      val ox = obj.xIn / 12f - rw / 2f + (obj.effectiveWidthIn / 12f) / 2f
      val oz = obj.yIn / 12f - rl / 2f + (obj.effectiveDepthIn / 12f) / 2f
      val sx = obj.effectiveWidthIn / 12f
      val sz = obj.effectiveDepthIn / 12f
      val elevShift = (obj.elevationIn / 12f) * 0.08f + 0.10f
      // Outer soft penumbra + inner contact shadow
      drawBox(ox + elevShift, 0.018f, oz + elevShift, sx * 1.12f, 0.008f, sz * 1.12f, floatArrayOf(0f, 0f, 0f, shadowBase * 0.55f), noEdge, textures.whiteTexId, false, false, 1f)
      drawBox(ox + elevShift * 0.4f, 0.020f, oz + elevShift * 0.4f, sx * 1.03f, 0.008f, sz * 1.03f, floatArrayOf(0f, 0f, 0f, shadowBase), noEdge, textures.whiteTexId, false, false, 1f)
    }
    GLES20.glDepthMask(true)

    // 3. Solid warm matte plaster walls (back walls + shutter wall full-height, non-shutter camera wall cut cleanly)
    val plasterTex = if (dark) textures.plasterDarkTexId else textures.plasterLightTexId
    val wallTint = if (dark) floatArrayOf(0.92f, 0.94f, 0.96f, 1f) else floatArrayOf(0.99f, 0.98f, 0.96f, 1f)
    val wallEdge = if (dark) floatArrayOf(0.32f, 0.34f, 0.38f, 0.9f) else floatArrayOf(0.68f, 0.65f, 0.60f, 0.72f)
    val capTint = if (dark) floatArrayOf(0.36f, 0.38f, 0.42f, 1f) else floatArrayOf(0.96f, 0.95f, 0.92f, 1f)

    for (seg in wallDefs) {
      if (!seg.isCutaway) {
        drawBox(seg.cx, seg.cy, seg.cz, seg.sx, seg.sy, seg.sz, wallTint, wallEdge, plasterTex, true, true, 1.4f)
        // Bright crisp top wall coping rim
        if (seg.sy >= wh * 0.95f) {
          drawBox(seg.cx, seg.cy + seg.sy / 2f + 0.015f, seg.cz, seg.sx, 0.03f, seg.sz, capTint, wallEdge, textures.whiteTexId, true, false, 1f)
        }
      } else {
        // Low architectural cutaway curb along the open side for crisp diorama framing
        val curbH = 0.22f
        drawBox(seg.cx, curbH / 2f, seg.cz, seg.sx, curbH, seg.sz, slabSideColor, wallEdge, plasterTex, true, true, 1f)
      }
    }

    // 4. Corrugated metallic roll-up shutter / realistic door + warm oak threshold strip
    Room3DModels.drawShutterAndThreshold(
      shutter = current.shutter,
      room = room,
      wallThickness = wallThickness,
      textures = textures,
      drawBox = ::drawBox,
      drawCylinder = ::drawCylinder,
    )

    // 5. Placed Objects: opaque furniture first, translucent glass counters/showcases last
    val glassObjects = current.objects.filter { isGlassObject(it.name) }
    val opaqueObjects = current.objects.filter { !isGlassObject(it.name) }

    for (obj in opaqueObjects) {
      val isSelected =
        if (current.isSpaceViewActive) obj.id in current.spaceSelectedIds
        else obj.id == current.selectedObjectId
      val hasOverlap = clearancesMap[obj.id]?.hasOverlap == true
      Room3DModels.drawFurnitureObject(obj, room, parseColorArray(obj.color), isSelected, hasOverlap, textures, ::drawBox)
    }

    // Translucent glass pass
    GLES20.glDepthMask(false)
    for (obj in glassObjects) {
      val isSelected =
        if (current.isSpaceViewActive) obj.id in current.spaceSelectedIds
        else obj.id == current.selectedObjectId
      val hasOverlap = clearancesMap[obj.id]?.hasOverlap == true
      Room3DModels.drawFurnitureObject(obj, room, parseColorArray(obj.color), isSelected, hasOverlap, textures, ::drawBox)
    }
    GLES20.glDepthMask(true)

    // 6. Emit razor-sharp projected 2D overlay snapshot (outer room dimensions + dashed gap arrows)
    emitOverlaySnapshot(current, room, wh, camX, camZ, dark)
  }

  private fun isGlassObject(name: String): Boolean {
    val l = name.lowercase()
    return l.contains("glass") || l.contains("showcase") || (l.contains("counter") && !l.contains("cashier"))
  }

  private fun emitOverlaySnapshot(
    current: EasyDesignState,
    room: RoomConfig,
    wh: Float,
    camX: Float,
    camZ: Float,
    dark: Boolean,
  ) {
    val callback = onOverlayUpdated ?: return
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val unit: MeasurementUnit = current.measurementUnit

    val dimLines = mutableListOf<ProjectedLine>()
    val outerDimColor = if (dark) Color.rgb(203, 213, 225) else Color.rgb(55, 62, 72)
    val heightDimColor = Color.rgb(22, 138, 92)

    // Outer room width arrow along the back top wall edge
    val offsetBackZ = if (camZ >= 0f) -rl / 2f - 0.85f else rl / 2f + 0.85f
    projectSegment3D(
      -rw / 2f, wh + 0.15f, offsetBackZ,
      rw / 2f, wh + 0.15f, offsetBackZ,
      label = UnitFormat.formatDimension(room.widthIn, unit),
      colorArgb = outerDimColor,
      dashed = false,
      bothArrows = true,
      showLabelBackdrop = false,
    )?.let(dimLines::add)

    // Vertical wall height arrow along the back-right corner (green double arrow like screenshot)
    val cornerX = if (camX >= 0f) rw / 2f + 0.82f else -rw / 2f - 0.82f
    val cornerZ = if (camZ >= 0f) -rl / 2f - 0.2f else rl / 2f + 0.2f
    projectSegment3D(
      cornerX, 0f, cornerZ,
      cornerX, wh, cornerZ,
      label = UnitFormat.formatDimension(room.wallHeightIn, unit),
      colorArgb = heightDimColor,
      dashed = false,
      bothArrows = true,
      showLabelBackdrop = false,
    )?.let(dimLines::add)

    // Active clearance / pairwise dashed arrows
    val gapLines = mutableListOf<ProjectedLine>()
    fun addClearances(list: Collection<ObjectClearances>) {
      for (c in list) {
        for (gap: ClearanceGap in c.all) {
          if (gap.distanceIn <= 0) continue
          val x1 = gap.startX / 12f - rw / 2f
          val z1 = gap.startY / 12f - rl / 2f
          val x2 = gap.endX / 12f - rw / 2f
          val z2 = gap.endY / 12f - rl / 2f
          val col = gapColorArgb(gap.distanceIn.toFloat())
          val y = 1.6f.coerceAtMost(wh * 0.4f)
          projectSegment3D(
            x1, y, z1,
            x2, y, z2,
            label = UnitFormat.formatDimension(gap.distanceIn, unit),
            colorArgb = col,
            dashed = true,
            bothArrows = true,
            showLabelBackdrop = true,
          )?.let(gapLines::add)
        }
      }
    }

    fun addPairwise(gaps: List<PairwiseGap>) {
      for (gap in gaps) {
        if (gap.isOverlapping) continue
        val x1 = gap.startX / 12f - rw / 2f
        val z1 = gap.startY / 12f - rl / 2f
        val x2 = gap.endX / 12f - rw / 2f
        val z2 = gap.endY / 12f - rl / 2f
        val col = gapColorArgb(gap.gapIn)
        val y = 1.8f.coerceAtMost(wh * 0.45f)
        projectSegment3D(
          x1, y, z1,
          x2, y, z2,
          label = UnitFormat.formatClearanceCompact(gap.gapIn, unit),
          colorArgb = col,
          dashed = true,
          bothArrows = true,
          showLabelBackdrop = true,
        )?.let(gapLines::add)
      }
    }

    if (current.isSpaceViewActive) {
      if (current.spaceSelectedIds.size == 1) {
        clearancesMap[current.spaceSelectedIds.first()]?.let { addClearances(listOf(it)) }
      } else if (pairwiseGaps.isNotEmpty()) {
        addPairwise(pairwiseGaps)
      }
    } else if (current.isOverallSpaceActive && clearancesMap.isNotEmpty()) {
      addClearances(clearancesMap.values)
    } else {
      if (objectToOthersGaps.isNotEmpty() && current.clearanceMode != ClearanceMode.TO_WALLS) {
        addPairwise(objectToOthersGaps)
      }
      when (current.clearanceMode) {
        ClearanceMode.OFF -> Unit
        ClearanceMode.SELECTED -> {
          val selId = current.selectedObjectId
          if (selId != null && selId !in current.revealedSpaceObjectIds) {
            clearancesMap[selId]?.let { addClearances(listOf(it)) }
          }
        }
        ClearanceMode.TO_WALLS -> {
          val selId = current.selectedObjectId
          if (selId != null) {
            wallEndingsMap[selId]?.let { addClearances(listOf(it)) }
          }
        }
        ClearanceMode.ALL_GAPS -> {
          if (clearancesMap.isNotEmpty()) addClearances(clearancesMap.values)
        }
      }
    }

    callback(Room3DOverlaySnapshot(viewportWidth, viewportHeight, dimLines, gapLines))
  }

  private fun gapColorArgb(distIn: Float): Int =
    when {
      distIn >= 30f -> Color.rgb(16, 138, 86) // Architectural green
      distIn >= 24f -> Color.rgb(217, 119, 6) // Amber
      else -> Color.rgb(185, 42, 34) // Deep architectural red
    }

  private fun projectSegment3D(
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    label: String,
    colorArgb: Int,
    dashed: Boolean,
    bothArrows: Boolean,
    showLabelBackdrop: Boolean,
  ): ProjectedLine? {
    val p1 = projectPoint(x1, y1, z1) ?: return null
    val p2 = projectPoint(x2, y2, z2) ?: return null
    return ProjectedLine(p1.first, p1.second, p2.first, p2.second, label, colorArgb, dashed, bothArrows, showLabelBackdrop)
  }

  private fun projectPoint(x: Float, y: Float, z: Float): Pair<Float, Float>? {
    val clip = FloatArray(4)
    val world = floatArrayOf(x, y, z, 1f)
    Matrix.multiplyMV(clip, 0, vpMatrix, 0, world, 0)
    if (clip[3] <= 0.1f) return null
    val ndcX = clip[0] / clip[3]
    val ndcY = clip[1] / clip[3]
    val sx = (ndcX + 1f) * 0.5f * viewportWidth
    val sy = (1f - ndcY) * 0.5f * viewportHeight
    return sx to sy
  }

  private fun screenRay(touchX: Float, touchY: Float): FloatArray? {
    val inv = FloatArray(16)
    val vw: Int
    val vh: Int
    synchronized(matrixLock) {
      vw = snapshotWidth
      vh = snapshotHeight
      System.arraycopy(invVpMatrixSnapshot, 0, inv, 0, 16)
    }
    if (vw <= 0 || vh <= 0) return null

    val ndcX = (2f * touchX) / vw - 1f
    val ndcY = 1f - (2f * touchY) / vh

    val nearWorld = FloatArray(4)
    val farWorld = FloatArray(4)
    Matrix.multiplyMV(nearWorld, 0, inv, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
    Matrix.multiplyMV(farWorld, 0, inv, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
    if (nearWorld[3] == 0f || farWorld[3] == 0f) return null

    val ox = nearWorld[0] / nearWorld[3]
    val oy = nearWorld[1] / nearWorld[3]
    val oz = nearWorld[2] / nearWorld[3]
    return floatArrayOf(
      ox, oy, oz,
      farWorld[0] / farWorld[3] - ox,
      farWorld[1] / farWorld[3] - oy,
      farWorld[2] / farWorld[3] - oz,
    )
  }

  fun pickObjectAtScreen(touchX: Float, touchY: Float): String? {
    val ray = screenRay(touchX, touchY) ?: return null
    val current = state
    val rw = current.room.widthIn / 12f
    val rl = current.room.lengthIn / 12f
    var closestId: String? = null
    var closestT = Float.MAX_VALUE

    for (obj in current.objects) {
      val minX = obj.xIn / 12f - rw / 2f
      val maxX = minX + obj.effectiveWidthIn / 12f
      val minY = obj.elevationIn / 12f
      val maxY = minY + obj.heightIn / 12f
      val minZ = obj.yIn / 12f - rl / 2f
      val maxZ = minZ + obj.effectiveDepthIn / 12f
      val hitT = intersectRayAabb(ray[0], ray[1], ray[2], ray[3], ray[4], ray[5], minX, minY, minZ, maxX, maxY, maxZ)
      if (hitT != null && hitT < closestT) {
        closestT = hitT
        closestId = obj.id
      }
    }
    return closestId
  }

  private fun intersectRayAabb(
    ox: Float, oy: Float, oz: Float,
    dx: Float, dy: Float, dz: Float,
    minX: Float, minY: Float, minZ: Float,
    maxX: Float, maxY: Float, maxZ: Float,
  ): Float? {
    var tMin = 0f
    var tMax = 1000f
    val axes = arrayOf(Triple(ox, dx, minX to maxX), Triple(oy, dy, minY to maxY), Triple(oz, dz, minZ to maxZ))
    for ((o, d, bounds) in axes) {
      if (kotlin.math.abs(d) < 1e-6f) {
        if (o < bounds.first || o > bounds.second) return null
      } else {
        var t1 = (bounds.first - o) / d
        var t2 = (bounds.second - o) / d
        if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
        tMin = max(tMin, t1)
        tMax = kotlin.math.min(tMax, t2)
        if (tMin > tMax) return null
      }
    }
    return tMin
  }

  private data class WallSegment(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val isCutaway: Boolean,
  )

  private fun buildWallSegments(
    room: RoomConfig,
    shutter: ShutterConfig,
    camX: Float,
    camZ: Float,
  ): List<WallSegment> {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val wh = room.wallHeightIn / 12f
    val t = wallThickness
    val list = mutableListOf<WallSegment>()

    // Determine the single non-shutter camera-facing wall to cut away cleanly
    val isEyeLevel = elevationDeg < 14f && distanceFt < 5f

    fun addWall(side: WallSide) {
      val hasShutter = shutter.wall == side
      val cameraOutsideSide =
        when (side) {
          WallSide.FRONT -> camZ > rl / 2f
          WallSide.BACK -> camZ < -rl / 2f
          WallSide.LEFT -> camX < -rw / 2f
          WallSide.RIGHT -> camX > rw / 2f
        }
      // Keep the shutter/door wall full-height so the signature rolling shutter & entrance show in the cutaway!
      val isCutaway = !isEyeLevel && !hasShutter && cameraOutsideSide

      val wallLenIn =
        when (side) {
          WallSide.FRONT, WallSide.BACK -> room.widthIn
          WallSide.LEFT, WallSide.RIGHT -> room.lengthIn
        }

      if (!hasShutter) {
        when (side) {
          WallSide.FRONT -> list.add(WallSegment(0f, wh / 2f, rl / 2f + t / 2f, rw + t * 2, wh, t, isCutaway))
          WallSide.BACK -> list.add(WallSegment(0f, wh / 2f, -rl / 2f - t / 2f, rw + t * 2, wh, t, isCutaway))
          WallSide.LEFT -> list.add(WallSegment(-rw / 2f - t / 2f, wh / 2f, 0f, t, wh, rl, isCutaway))
          WallSide.RIGHT -> list.add(WallSegment(rw / 2f + t / 2f, wh / 2f, 0f, t, wh, rl, isCutaway))
        }
      } else {
        val off = shutter.offsetIn / 12f
        val sw = shutter.widthIn / 12f
        val sh = shutter.heightIn / 12f
        val total = wallLenIn / 12f
        val rightRem = (total - off - sw).coerceAtLeast(0f)

        when (side) {
          WallSide.FRONT, WallSide.BACK -> {
            val z = if (side == WallSide.FRONT) rl / 2f + t / 2f else -rl / 2f - t / 2f
            if (off > 0.01f) {
              list.add(WallSegment(-rw / 2f + off / 2f, wh / 2f, z, off, wh, t, isCutaway))
            }
            if (rightRem > 0.01f) {
              list.add(WallSegment(-rw / 2f + off + sw + rightRem / 2f, wh / 2f, z, rightRem, wh, t, isCutaway))
            }
            if (wh - sh > 0.01f) {
              list.add(WallSegment(-rw / 2f + off + sw / 2f, sh + (wh - sh) / 2f, z, sw, wh - sh, t, isCutaway))
            }
          }
          WallSide.LEFT, WallSide.RIGHT -> {
            val x = if (side == WallSide.LEFT) -rw / 2f - t / 2f else rw / 2f + t / 2f
            if (off > 0.01f) {
              list.add(WallSegment(x, wh / 2f, -rl / 2f + off / 2f, t, wh, off, isCutaway))
            }
            if (rightRem > 0.01f) {
              list.add(WallSegment(x, wh / 2f, -rl / 2f + off + sw + rightRem / 2f, t, wh, rightRem, isCutaway))
            }
            if (wh - sh > 0.01f) {
              list.add(WallSegment(x, sh + (wh - sh) / 2f, -rl / 2f + off + sw / 2f, t, wh - sh, sw, isCutaway))
            }
          }
        }
      }
    }

    addWall(WallSide.BACK)
    addWall(WallSide.FRONT)
    addWall(WallSide.LEFT)
    addWall(WallSide.RIGHT)
    return list
  }

  private fun drawFloorGrid(room: RoomConfig, dark: Boolean) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val verts = mutableListOf<Float>()
    val y = 0.012f
    for (ix in 0..room.widthIn step 12) {
      val x = ix / 12f - rw / 2f
      verts.addAll(listOf(x, y, -rl / 2f, x, y, rl / 2f))
    }
    for (iz in 0..room.lengthIn step 12) {
      val z = iz / 12f - rl / 2f
      verts.addAll(listOf(-rw / 2f, y, z, rw / 2f, y, z))
    }
    val arr = verts.toFloatArray()
    if (arr.isEmpty()) return
    if (dynamicLineBuffer.capacity() < arr.size) {
      dynamicLineBuffer = createFloatBuffer(arr)
    } else {
      dynamicLineBuffer.clear()
      dynamicLineBuffer.put(arr)
      dynamicLineBuffer.position(0)
    }

    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.whiteTexId)
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform1i(uUseLightLoc, 0)
    GLES20.glUniform1f(uUvScaleLoc, 1f)
    if (dark) {
      GLES20.glUniform4f(uColorLoc, 0.38f, 0.42f, 0.48f, 0.22f)
    } else {
      GLES20.glUniform4f(uColorLoc, 0.48f, 0.52f, 0.56f, 0.16f)
    }

    GLES20.glDisableVertexAttribArray(aNormalLoc)
    GLES20.glDisableVertexAttribArray(aUvLoc)
    GLES20.glEnableVertexAttribArray(aPositionLoc)
    GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 12, dynamicLineBuffer)
    GLES20.glLineWidth(1.2f)
    GLES20.glDrawArrays(GLES20.GL_LINES, 0, arr.size / 3)
  }

  private fun drawBox(
    cx: Float, cy: Float, cz: Float,
    sx: Float, sy: Float, sz: Float,
    fillColor: FloatArray,
    edgeColor: FloatArray,
    texId: Int,
    lit: Boolean,
    drawEdges: Boolean,
    uvScale: Float,
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, cx, cy, cz)
    Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform4fv(uColorLoc, 1, fillColor, 0)
    GLES20.glUniform1i(uUseLightLoc, if (lit) 1 else 0)
    GLES20.glUniform1f(uUvScaleLoc, uvScale)

    cubeVertexBuffer.position(0)
    GLES20.glEnableVertexAttribArray(aPositionLoc)
    GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 32, cubeVertexBuffer)

    cubeVertexBuffer.position(3)
    GLES20.glEnableVertexAttribArray(aNormalLoc)
    GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, 32, cubeVertexBuffer)

    cubeVertexBuffer.position(6)
    GLES20.glEnableVertexAttribArray(aUvLoc)
    GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, 32, cubeVertexBuffer)

    cubeIndexBuffer.position(0)
    GLES20.glDrawElements(GLES20.GL_TRIANGLES, UNIT_CUBE_INDICES.size, GLES20.GL_UNSIGNED_SHORT, cubeIndexBuffer)

    if (drawEdges && edgeColor[3] > 0.01f) {
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.whiteTexId)
      GLES20.glUniform1i(uUseLightLoc, 0)
      GLES20.glUniform4fv(uColorLoc, 1, edgeColor, 0)
      GLES20.glDisableVertexAttribArray(aNormalLoc)
      GLES20.glDisableVertexAttribArray(aUvLoc)
      edgeVertexBuffer.position(0)
      GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 12, edgeVertexBuffer)
      GLES20.glLineWidth(1.8f)
      GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24)
    }
  }

  private fun drawCylinder(
    cx: Float, cy: Float, cz: Float,
    radius: Float,
    length: Float,
    alongX: Boolean,
    fillColor: FloatArray,
    texId: Int,
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, cx, cy, cz)
    if (alongX) {
      Matrix.rotateM(modelMatrix, 0, 90f, 0f, 0f, 1f)
    } else {
      Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
    }
    Matrix.scaleM(modelMatrix, 0, radius, length, radius)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform4fv(uColorLoc, 1, fillColor, 0)
    GLES20.glUniform1i(uUseLightLoc, 1)
    GLES20.glUniform1f(uUvScaleLoc, 1f)

    cylVertexBuffer.position(0)
    GLES20.glEnableVertexAttribArray(aPositionLoc)
    GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 32, cylVertexBuffer)

    cylVertexBuffer.position(3)
    GLES20.glEnableVertexAttribArray(aNormalLoc)
    GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, 32, cylVertexBuffer)

    cylVertexBuffer.position(6)
    GLES20.glEnableVertexAttribArray(aUvLoc)
    GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, 32, cylVertexBuffer)

    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, cylVertexCount)
  }

  private fun parseColorArray(hex: String): FloatArray {
    return try {
      val clean = hex.removePrefix("#")
      val c = clean.toLong(16).toInt()
      floatArrayOf(
        ((c shr 16) and 0xFF) / 255f,
        ((c shr 8) and 0xFF) / 255f,
        (c and 0xFF) / 255f,
        1f,
      )
    } catch (_: Exception) {
      floatArrayOf(0.06f, 0.46f, 0.43f, 1f)
    }
  }

  private fun createFloatBuffer(data: FloatArray): FloatBuffer =
    ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
      put(data)
      position(0)
    }

  private fun createShortBuffer(data: ShortArray): ShortBuffer =
    ByteBuffer.allocateDirect(data.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
      put(data)
      position(0)
    }

  private fun createProgram(vsSource: String, fsSource: String): Int {
    val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
    val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
    return GLES20.glCreateProgram().also { prog ->
      GLES20.glAttachShader(prog, vs)
      GLES20.glAttachShader(prog, fs)
      GLES20.glLinkProgram(prog)
    }
  }

  private fun compileShader(type: Int, src: String): Int =
    GLES20.glCreateShader(type).also { shader ->
      GLES20.glShaderSource(shader, src)
      GLES20.glCompileShader(shader)
    }

  private fun buildUnitCylinderVertices(segments: Int): FloatArray {
    val verts = mutableListOf<Float>()
    val halfH = 0.5f
    fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
      verts.add(x); verts.add(y); verts.add(z)
      verts.add(nx); verts.add(ny); verts.add(nz)
      verts.add(u); verts.add(v)
    }
    for (i in 0 until segments) {
      val a0 = (2.0 * PI * i / segments).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
      val x0 = cos(a0); val z0 = sin(a0)
      val x1 = cos(a1); val z1 = sin(a1)
      val u0 = i.toFloat() / segments
      val u1 = (i + 1).toFloat() / segments
      // Side quad
      push(x0, -halfH, z0, x0, 0f, z0, u0, 0f)
      push(x1, -halfH, z1, x1, 0f, z1, u1, 0f)
      push(x1, halfH, z1, x1, 0f, z1, u1, 1f)
      push(x0, -halfH, z0, x0, 0f, z0, u0, 0f)
      push(x1, halfH, z1, x1, 0f, z1, u1, 1f)
      push(x0, halfH, z0, x0, 0f, z0, u0, 1f)
      // Top cap
      push(0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
      push(x0, halfH, z0, 0f, 1f, 0f, 0.5f + x0 * 0.5f, 0.5f + z0 * 0.5f)
      push(x1, halfH, z1, 0f, 1f, 0f, 0.5f + x1 * 0.5f, 0.5f + z1 * 0.5f)
      // Bottom cap
      push(0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
      push(x1, -halfH, z1, 0f, -1f, 0f, 0.5f + x1 * 0.5f, 0.5f + z1 * 0.5f)
      push(x0, -halfH, z0, 0f, -1f, 0f, 0.5f + x0 * 0.5f, 0.5f + z0 * 0.5f)
    }
    return verts.toFloatArray()
  }

  companion object {
    private const val VERTEX_SHADER =
      """
      uniform mat4 uMvpMatrix;
      uniform mat4 uModelMatrix;
      uniform float uUvScale;
      attribute vec4 aPosition;
      attribute vec3 aNormal;
      attribute vec2 aUv;
      varying vec3 vNormal;
      varying vec2 vUv;
      void main() {
        gl_Position = uMvpMatrix * aPosition;
        vNormal = normalize(mat3(uModelMatrix) * aNormal);
        vUv = aUv * uUvScale;
      }
      """

    private const val FRAGMENT_SHADER =
      """
      precision mediump float;
      uniform vec4 uColor;
      uniform int uUseLight;
      uniform vec3 uLightDir;
      uniform sampler2D uTexture;
      varying vec3 vNormal;
      varying vec2 vUv;
      void main() {
        vec4 texSample = texture2D(uTexture, vUv);
        vec3 base = uColor.rgb * texSample.rgb;
        if (uUseLight == 1) {
          vec3 n = normalize(vNormal);
          vec3 keyDir = normalize(uLightDir);
          vec3 fillDir = normalize(vec3(0.65, 0.35, -0.55));
          float keyDiff = max(dot(n, keyDir), 0.0);
          float fillDiff = max(dot(n, fillDir), 0.0);
          // Warm hemisphere ambient + crisp architectural shading
          float hemi = 0.5 + 0.5 * n.y;
          vec3 ambient = mix(vec3(0.62, 0.61, 0.60), vec3(0.76, 0.77, 0.79), hemi);
          vec3 litColor = base * (ambient + vec3(0.32, 0.31, 0.28) * keyDiff + vec3(0.11, 0.13, 0.16) * fillDiff);
          gl_FragColor = vec4(clamp(litColor, 0.0, 1.0), uColor.a * texSample.a);
        } else {
          gl_FragColor = vec4(base, uColor.a * texSample.a);
        }
      }
      """

    // 24 vertices (4 per face): pos (3) + normal (3) + uv (2)
    private val UNIT_CUBE_VERTICES =
      floatArrayOf(
        // Front (+Z)
        -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f,
        0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 1f, 1f,
        0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f,
        -0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 0f, 0f,
        // Back (-Z)
        0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f,
        -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 1f, 1f,
        -0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f,
        0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0f, 0f,
        // Left (-X)
        -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f,
        -0.5f, -0.5f, 0.5f, -1f, 0f, 0f, 1f, 1f,
        -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f, 0f,
        -0.5f, 0.5f, -0.5f, -1f, 0f, 0f, 0f, 0f,
        // Right (+X)
        0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0f, 1f,
        0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 1f, 1f,
        0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f,
        0.5f, 0.5f, 0.5f, 1f, 0f, 0f, 0f, 0f,
        // Top (+Y)
        -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0f, 1f,
        0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 1f, 1f,
        0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f,
        -0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 0f, 0f,
        // Bottom (-Y)
        -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f,
        0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 1f, 1f,
        0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 1f, 0f,
        -0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 0f, 0f,
      )

    private val UNIT_CUBE_INDICES =
      shortArrayOf(
        0, 1, 2, 0, 2, 3,
        4, 5, 6, 4, 6, 7,
        8, 9, 10, 8, 10, 11,
        12, 13, 14, 12, 14, 15,
        16, 17, 18, 16, 18, 19,
        20, 21, 22, 20, 22, 23,
      )

    private val UNIT_CUBE_EDGES =
      floatArrayOf(
        -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f,
        0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f,
        0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f,
        -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, -0.5f,
        -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
        0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f,
        0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
        -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f,
        -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f,
        0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
        0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f,
        -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
      )
  }
}
