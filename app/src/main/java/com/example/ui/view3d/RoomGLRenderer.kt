package com.example.ui.view3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.CameraPreset
import com.example.model.ClearanceGap
import com.example.model.ClearanceMode
import com.example.model.DoorSwingType
import com.example.model.EasyDesignState
import com.example.model.LayoutObject
import com.example.model.ObjectClearances
import com.example.model.PairwiseGap
import com.example.model.RoomConfig
import com.example.model.ShutterConfig
import com.example.model.WallSide
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class RoomGLRenderer(
  private val isDarkThemeProvider: () -> Boolean,
) : GLSurfaceView.Renderer {

  @Volatile var state: EasyDesignState = EasyDesignState()
  @Volatile var clearancesMap: Map<String, ObjectClearances> = emptyMap()
  @Volatile var wallEndingsMap: Map<String, ObjectClearances> = emptyMap()
  @Volatile var pairwiseGaps: List<PairwiseGap> = emptyList()
  @Volatile var objectToOthersGaps: List<PairwiseGap> = emptyList()

  // Orbit camera parameters (in feet, 1 unit = 12 inches)
  @Volatile var azimuthDeg: Float = 38f
  @Volatile var elevationDeg: Float = 34f
  @Volatile var distanceFt: Float = 15f
  @Volatile var targetX: Float = 0f
  @Volatile var targetY: Float = 2.8f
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
  private var uMvpLoc = 0
  private var uColorLoc = 0
  private var uUseLightLoc = 0
  private var uLightDirLoc = 0

  private lateinit var cubeVertexBuffer: FloatBuffer
  private lateinit var cubeIndexBuffer: ShortBuffer
  private lateinit var edgeVertexBuffer: FloatBuffer
  private var dynamicLineBuffer: FloatBuffer = createFloatBuffer(FloatArray(4096 * 6))

  fun applyCameraPreset(preset: CameraPreset, room: RoomConfig, shutter: ShutterConfig) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val wh = room.wallHeightIn / 12f
    val maxSpan = max(rw, rl)
    when (preset) {
      CameraPreset.ISOMETRIC -> {
        azimuthDeg = 38f
        elevationDeg = 34f
        distanceFt = (maxSpan * 1.75f).coerceAtLeast(10f)
        targetX = 0f
        targetY = wh * 0.35f
        targetZ = 0f
      }
      CameraPreset.TOP_DOWN -> {
        azimuthDeg = 0f
        elevationDeg = 86f
        distanceFt = (maxSpan * 1.6f).coerceAtLeast(10f)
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
        distanceFt = (maxSpan * 1.55f).coerceAtLeast(9f)
        targetX = 0f
        targetY = wh * 0.35f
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
    uMvpLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
    uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
    uUseLightLoc = GLES20.glGetUniformLocation(programId, "uUseLight")
    uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")

    cubeVertexBuffer = createFloatBuffer(UNIT_CUBE_VERTICES)
    cubeIndexBuffer = createShortBuffer(UNIT_CUBE_INDICES)
    edgeVertexBuffer = createFloatBuffer(UNIT_CUBE_EDGES)
  }

  private val matrixLock = Any()
  private val invVpMatrixSnapshot = FloatArray(16)
  private var snapshotWidth = 1
  private var snapshotHeight = 1

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    viewportWidth = max(1, width)
    viewportHeight = max(1, height)
    synchronized(matrixLock) {
      snapshotWidth = viewportWidth
      snapshotHeight = viewportHeight
    }
    GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
    Matrix.perspectiveM(projMatrix, 0, 48f, aspect, 0.2f, 250f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val dark = isDarkThemeProvider()
    if (dark) {
      GLES20.glClearColor(0.098f, 0.098f, 0.106f, 1f) // #19191B
    } else {
      GLES20.glClearColor(0.984f, 0.984f, 0.984f, 1f) // #FBFBFB
    }
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    GLES20.glUseProgram(programId)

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

    GLES20.glUniform3f(uLightDirLoc, 0.45f, 0.82f, 0.35f)

    val current = state
    val room = current.room
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f

    // 1. Floor slab
    val floorColor =
      if (dark) floatArrayOf(0.085f, 0.085f, 0.092f, 1f) else floatArrayOf(0.995f, 0.995f, 0.995f, 1f)
    drawBox(
      cx = 0f,
      cy = -0.04f,
      cz = 0f,
      sx = rw,
      sy = 0.08f,
      sz = rl,
      fillColor = floorColor,
      edgeColor = if (dark) floatArrayOf(0.24f, 0.24f, 0.26f, 1f) else floatArrayOf(0.84f, 0.84f, 0.86f, 1f),
      lit = true,
      drawEdges = true,
    )

    // 2. Floor grid lines (12-inch architectural model grid)
    drawFloorGrid(room, dark)

    // 2b. Subtle floor-plane scale-model shadows beneath objects
    GLES20.glDepthMask(false)
    val shadowAlpha = if (dark) 0.26f else 0.09f
    val shadowColor = floatArrayOf(0f, 0f, 0f, shadowAlpha)
    val noEdge = floatArrayOf(0f, 0f, 0f, 0f)
    for (obj in current.objects) {
      val ox = obj.xIn / 12f - rw / 2f + (obj.effectiveWidthIn / 12f) / 2f
      val oz = obj.yIn / 12f - rl / 2f + (obj.effectiveDepthIn / 12f) / 2f
      val sx = obj.effectiveWidthIn / 12f
      val sz = obj.effectiveDepthIn / 12f
      val elevOffset = (obj.elevationIn / 12f) * 0.06f + 0.08f
      drawBox(
        cx = ox + elevOffset,
        cy = 0.005f,
        cz = oz + elevOffset,
        sx = sx * 1.02f,
        sy = 0.008f,
        sz = sz * 1.02f,
        fillColor = shadowColor,
        edgeColor = noEdge,
        lit = false,
        drawEdges = false,
      )
    }
    GLES20.glDepthMask(true)

    // 3. Placed Objects (opaque architectural model pass with crisp EdgesGeometry-style outlines)
    for (obj in current.objects) {
      val isSelected =
        if (current.isSpaceViewActive) obj.id in current.spaceSelectedIds
        else obj.id == current.selectedObjectId
      val hasOverlap = clearancesMap[obj.id]?.hasOverlap == true
      val base = parseColorArray(obj.color)
      val ox = obj.xIn / 12f - rw / 2f + (obj.effectiveWidthIn / 12f) / 2f
      val oz = obj.yIn / 12f - rl / 2f + (obj.effectiveDepthIn / 12f) / 2f
      val sx = obj.effectiveWidthIn / 12f
      val sy = obj.heightIn / 12f
      val sz = obj.effectiveDepthIn / 12f
      val cy = obj.elevationIn / 12f + sy / 2f

      val edge =
        when {
          hasOverlap -> floatArrayOf(0.878f, 0.310f, 0.200f, 1f)
          isSelected -> floatArrayOf(0.878f, 0.310f, 0.200f, 1f) // #E04F33 Vermilion
          else -> floatArrayOf(base[0] * 0.42f, base[1] * 0.42f, base[2] * 0.42f, 1f)
        }
      val fill =
        if (isSelected) {
          floatArrayOf(
            min(1f, base[0] * 1.14f),
            min(1f, base[1] * 1.14f),
            min(1f, base[2] * 1.14f),
            0.96f,
          )
        } else {
          floatArrayOf(base[0], base[1], base[2], 0.94f)
        }

      drawBox(cx = ox, cy = cy, cz = oz, sx = sx, sy = sy, sz = sz, fillColor = fill, edgeColor = edge, lit = true, drawEdges = true)
    }

    // 3b. Space View / Overall Space / Double-Tap Revealed Spaces / Clearance Mode 3D laser gap lines
    if (current.isSpaceViewActive) {
      if (current.spaceSelectedIds.size == 1) {
        clearancesMap[current.spaceSelectedIds.first()]?.let { single ->
          drawClearances3D(listOf(single), room)
        }
      } else if (pairwiseGaps.isNotEmpty()) {
        drawPairwiseGaps3D(pairwiseGaps, room)
      }
    } else if (current.isOverallSpaceActive && clearancesMap.isNotEmpty()) {
      drawClearances3D(clearancesMap.values, room)
    } else {
      if (objectToOthersGaps.isNotEmpty() && current.clearanceMode != ClearanceMode.TO_WALLS) {
        drawPairwiseGaps3D(objectToOthersGaps, room)
      }
      when (current.clearanceMode) {
        ClearanceMode.OFF -> Unit
        ClearanceMode.SELECTED -> {
          val selId = current.selectedObjectId
          if (selId != null && selId !in current.revealedSpaceObjectIds) {
            clearancesMap[selId]?.let { drawClearances3D(listOf(it), room) }
          }
        }
        ClearanceMode.TO_WALLS -> {
          val selId = current.selectedObjectId
          if (selId != null) {
            wallEndingsMap[selId]?.let { drawClearances3D(listOf(it), room) }
          }
        }
        ClearanceMode.ALL_GAPS -> {
          if (clearancesMap.isNotEmpty()) drawClearances3D(clearancesMap.values, room)
        }
      }
    }

    // 4. Shutter / Door opening visual
    drawShutter3D(current.shutter, room)

    // 5. Room walls — opaque back walls first, then semi-transparent front/cutaway walls
    val wallDefs = buildWallSegments(room, current.shutter, camX, camZ)
    val opaqueWalls = wallDefs.filter { !it.isFrontCutaway }
    val cutawayWalls = wallDefs.filter { it.isFrontCutaway }

    val solidWallColor =
      if (dark) floatArrayOf(0.184f, 0.184f, 0.184f, 0.96f) else floatArrayOf(0.935f, 0.935f, 0.945f, 0.96f)
    val solidWallEdge =
      if (dark) floatArrayOf(0.32f, 0.32f, 0.34f, 1f) else floatArrayOf(0.75f, 0.75f, 0.78f, 1f)

    for (seg in opaqueWalls) {
      drawBox(seg.cx, seg.cy, seg.cz, seg.sx, seg.sy, seg.sz, solidWallColor, solidWallEdge, lit = true, drawEdges = true)
    }

    // Semi-transparent cutaway pass (don't write to depth buffer so interior stays crystal clear)
    GLES20.glDepthMask(false)
    val cutawayColor =
      if (dark) floatArrayOf(0.24f, 0.24f, 0.26f, 0.14f) else floatArrayOf(0.75f, 0.75f, 0.78f, 0.16f)
    val cutawayEdge =
      if (dark) floatArrayOf(0.45f, 0.45f, 0.48f, 0.32f) else floatArrayOf(0.55f, 0.55f, 0.58f, 0.32f)
    for (seg in cutawayWalls) {
      drawBox(seg.cx, seg.cy, seg.cz, seg.sx, seg.sy, seg.sz, cutawayColor, cutawayEdge, lit = false, drawEdges = true)
    }
    GLES20.glDepthMask(true)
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

    val nearPoint = floatArrayOf(ndcX, ndcY, -1f, 1f)
    val farPoint = floatArrayOf(ndcX, ndcY, 1f, 1f)
    val nearWorld = FloatArray(4)
    val farWorld = FloatArray(4)

    Matrix.multiplyMV(nearWorld, 0, inv, 0, nearPoint, 0)
    Matrix.multiplyMV(farWorld, 0, inv, 0, farPoint, 0)
    if (nearWorld[3] == 0f || farWorld[3] == 0f) return null

    val ox = nearWorld[0] / nearWorld[3]
    val oy = nearWorld[1] / nearWorld[3]
    val oz = nearWorld[2] / nearWorld[3]

    val fx = farWorld[0] / farWorld[3]
    val fy = farWorld[1] / farWorld[3]
    val fz = farWorld[2] / farWorld[3]

    return floatArrayOf(ox, oy, oz, fx - ox, fy - oy, fz - oz)
  }

  fun pickObjectAtScreen(touchX: Float, touchY: Float): String? {
    val ray = screenRay(touchX, touchY) ?: return null
    val ox = ray[0]
    val oy = ray[1]
    val oz = ray[2]
    val dx = ray[3]
    val dy = ray[4]
    val dz = ray[5]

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

      val hitT = intersectRayAabb(ox, oy, oz, dx, dy, dz, minX, minY, minZ, maxX, maxY, maxZ)
      if (hitT != null && hitT < closestT) {
        closestT = hitT
        closestId = obj.id
      }
    }
    return closestId
  }

  fun screenToPlaneRoomInches(touchX: Float, touchY: Float, planeYFt: Float): Pair<Float, Float>? {
    val ray = screenRay(touchX, touchY) ?: return null
    val ox = ray[0]
    val oy = ray[1]
    val oz = ray[2]
    val dx = ray[3]
    val dy = ray[4]
    val dz = ray[5]
    if (kotlin.math.abs(dy) < 1e-4f) return null
    val t = (planeYFt - oy) / dy
    if (t <= 0f) return null

    val hitXFt = ox + t * dx
    val hitZFt = oz + t * dz
    val current = state
    val rw = current.room.widthIn / 12f
    val rl = current.room.lengthIn / 12f
    return ((hitXFt + rw / 2f) * 12f) to ((hitZFt + rl / 2f) * 12f)
  }

  private fun intersectRayAabb(
    ox: Float,
    oy: Float,
    oz: Float,
    dx: Float,
    dy: Float,
    dz: Float,
    minX: Float,
    minY: Float,
    minZ: Float,
    maxX: Float,
    maxY: Float,
    maxZ: Float,
  ): Float? {
    var tMin = 0f
    var tMax = 1000f

    val axes =
      arrayOf(
        Triple(ox, dx, minX to maxX),
        Triple(oy, dy, minY to maxY),
        Triple(oz, dz, minZ to maxZ),
      )
    for ((o, d, bounds) in axes) {
      if (kotlin.math.abs(d) < 1e-6f) {
        if (o < bounds.first || o > bounds.second) return null
      } else {
        var t1 = (bounds.first - o) / d
        var t2 = (bounds.second - o) / d
        if (t1 > t2) {
          val tmp = t1
          t1 = t2
          t2 = tmp
        }
        tMin = max(tMin, t1)
        tMax = min(tMax, t2)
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
    val isFrontCutaway: Boolean,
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
    val t = 0.25f // 3 inch wall thickness
    val list = mutableListOf<WallSegment>()

    // Helper for a wall along X or Z, possibly with shutter cutout
    fun addWall(side: WallSide) {
      // Determine if camera is outside looking inward through this wall
      val isCutaway =
        when (side) {
          WallSide.FRONT -> camZ > rl / 2f
          WallSide.BACK -> camZ < -rl / 2f
          WallSide.LEFT -> camX < -rw / 2f
          WallSide.RIGHT -> camX > rw / 2f
        }

      val hasShutter = shutter.wall == side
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

  private fun drawShutter3D(shutter: ShutterConfig, room: RoomConfig) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val off = shutter.offsetIn / 12f
    val sw = shutter.widthIn / 12f
    val sh = shutter.heightIn / 12f

    val frameColor = floatArrayOf(0.85f, 0.47f, 0.02f, 0.85f)
    val frameEdge = floatArrayOf(0.55f, 0.25f, 0.0f, 1f)
    val isGlass =
      shutter.swingType == DoorSwingType.GLASS_SWING ||
        shutter.swingType == DoorSwingType.DOUBLE_SLIDER
    val panelColor =
      if (isGlass) floatArrayOf(0.05f, 0.56f, 0.82f, 0.28f)
      else floatArrayOf(0.96f, 0.62f, 0.04f, 0.28f)
    val panelEdge =
      if (isGlass) floatArrayOf(0.01f, 0.42f, 0.68f, 0.85f)
      else frameColor

    when (shutter.wall) {
      WallSide.FRONT, WallSide.BACK -> {
        val z = if (shutter.wall == WallSide.FRONT) rl / 2f + 0.12f else -rl / 2f - 0.12f
        val cx = -rw / 2f + off + sw / 2f
        // Threshold sill
        drawBox(cx, 0.03f, z, sw, 0.06f, 0.26f, frameColor, frameEdge, lit = false, drawEdges = true)
        // Top lintel bar
        drawBox(cx, sh - 0.08f, z, sw, 0.16f, 0.26f, frameColor, frameEdge, lit = false, drawEdges = true)
        when (shutter.swingType) {
          DoorSwingType.ARCHWAY -> Unit // Open archway has no leaf
          DoorSwingType.ROLL_UP -> {
            val panelH = sh * 0.22f
            drawBox(cx, sh - panelH / 2f, z, sw * 0.96f, panelH, 0.14f, panelColor, panelEdge, lit = false, drawEdges = true)
          }
          DoorSwingType.DOUBLE_SWING, DoorSwingType.DOUBLE_SLIDER -> {
            val halfW = sw * 0.47f
            val offsetZ = if (shutter.swingType == DoorSwingType.DOUBLE_SLIDER) 0.05f else 0f
            drawBox(cx - sw * 0.245f, sh * 0.47f, z - offsetZ, halfW, sh * 0.94f, 0.07f, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(cx + sw * 0.245f, sh * 0.47f, z + offsetZ, halfW, sh * 0.94f, 0.07f, panelColor, panelEdge, lit = false, drawEdges = true)
          }
          DoorSwingType.BI_FOLD -> {
            val foldW = sw * 0.22f
            drawBox(cx - sw * 0.36f, sh * 0.47f, z, foldW, sh * 0.94f, 0.08f, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(cx - sw * 0.12f, sh * 0.47f, z + 0.06f, foldW, sh * 0.94f, 0.08f, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(cx + sw * 0.12f, sh * 0.47f, z, foldW, sh * 0.94f, 0.08f, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(cx + sw * 0.36f, sh * 0.47f, z + 0.06f, foldW, sh * 0.94f, 0.08f, panelColor, panelEdge, lit = false, drawEdges = true)
          }
          else -> {
            drawBox(cx, sh * 0.47f, z, sw * 0.96f, sh * 0.94f, 0.08f, panelColor, panelEdge, lit = false, drawEdges = true)
          }
        }
      }
      WallSide.LEFT, WallSide.RIGHT -> {
        val x = if (shutter.wall == WallSide.LEFT) -rw / 2f - 0.12f else rw / 2f + 0.12f
        val cz = -rl / 2f + off + sw / 2f
        drawBox(x, 0.03f, cz, 0.26f, 0.06f, sw, frameColor, frameEdge, lit = false, drawEdges = true)
        drawBox(x, sh - 0.08f, cz, 0.26f, 0.16f, sw, frameColor, frameEdge, lit = false, drawEdges = true)
        when (shutter.swingType) {
          DoorSwingType.ARCHWAY -> Unit
          DoorSwingType.ROLL_UP -> {
            val panelH = sh * 0.22f
            drawBox(x, sh - panelH / 2f, cz, 0.14f, panelH, sw * 0.96f, panelColor, panelEdge, lit = false, drawEdges = true)
          }
          DoorSwingType.DOUBLE_SWING, DoorSwingType.DOUBLE_SLIDER -> {
            val halfW = sw * 0.47f
            val offsetX = if (shutter.swingType == DoorSwingType.DOUBLE_SLIDER) 0.05f else 0f
            drawBox(x - offsetX, sh * 0.47f, cz - sw * 0.245f, 0.07f, sh * 0.94f, halfW, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(x + offsetX, sh * 0.47f, cz + sw * 0.245f, 0.07f, sh * 0.94f, halfW, panelColor, panelEdge, lit = false, drawEdges = true)
          }
          DoorSwingType.BI_FOLD -> {
            val foldW = sw * 0.22f
            drawBox(x, sh * 0.47f, cz - sw * 0.36f, 0.08f, sh * 0.94f, foldW, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(x + 0.06f, sh * 0.47f, cz - sw * 0.12f, 0.08f, sh * 0.94f, foldW, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(x, sh * 0.47f, cz + sw * 0.12f, 0.08f, sh * 0.94f, foldW, panelColor, panelEdge, lit = false, drawEdges = true)
            drawBox(x + 0.06f, sh * 0.47f, cz + sw * 0.36f, 0.08f, sh * 0.94f, foldW, panelColor, panelEdge, lit = false, drawEdges = true)
          }
          else -> {
            drawBox(x, sh * 0.47f, cz, 0.08f, sh * 0.94f, sw * 0.96f, panelColor, panelEdge, lit = false, drawEdges = true)
          }
        }
      }
    }
  }

  private fun drawFloorGrid(room: RoomConfig, dark: Boolean) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val verts = mutableListOf<Float>()
    val y = 0.008f

    // 1-ft lines along width & length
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
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniform1i(uUseLightLoc, 0)
    if (dark) {
      GLES20.glUniform4f(uColorLoc, 0.28f, 0.36f, 0.48f, 0.65f)
    } else {
      GLES20.glUniform4f(uColorLoc, 0.72f, 0.77f, 0.84f, 0.75f)
    }

    GLES20.glDisableVertexAttribArray(aNormalLoc)
    GLES20.glEnableVertexAttribArray(aPositionLoc)
    GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 12, dynamicLineBuffer)
    GLES20.glLineWidth(1.5f)
    GLES20.glDrawArrays(GLES20.GL_LINES, 0, arr.size / 3)
  }

  private fun drawPairwiseGaps3D(gaps: List<PairwiseGap>, room: RoomConfig) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val y = 0.28f
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniform1i(uUseLightLoc, 0)
    GLES20.glDisableVertexAttribArray(aNormalLoc)
    GLES20.glEnableVertexAttribArray(aPositionLoc)

    for (gap in gaps) {
      if (gap.isOverlapping) continue
      val x1 = gap.startX / 12f - rw / 2f
      val z1 = gap.startY / 12f - rl / 2f
      val x2 = gap.endX / 12f - rw / 2f
      val z2 = gap.endY / 12f - rl / 2f
      val arr = floatArrayOf(x1, y, z1, x2, y, z2, x1, 0.02f, z1, x1, y, z1, x2, 0.02f, z2, x2, y, z2)
      dynamicLineBuffer.clear()
      dynamicLineBuffer.put(arr)
      dynamicLineBuffer.position(0)
      when {
        gap.gapIn >= 30f -> GLES20.glUniform4f(uColorLoc, 0.063f, 0.639f, 0.498f, 1f)
        gap.gapIn >= 24f -> GLES20.glUniform4f(uColorLoc, 0.851f, 0.467f, 0.024f, 1f)
        else -> GLES20.glUniform4f(uColorLoc, 0.878f, 0.310f, 0.200f, 1f)
      }
      GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 12, dynamicLineBuffer)
      GLES20.glLineWidth(5f)
      GLES20.glDrawArrays(GLES20.GL_LINES, 0, 6)
    }
  }

  private fun drawClearances3D(clearancesList: Collection<ObjectClearances>, room: RoomConfig) {
    val rw = room.widthIn / 12f
    val rl = room.lengthIn / 12f
    val y = 0.22f
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniform1i(uUseLightLoc, 0)
    GLES20.glDisableVertexAttribArray(aNormalLoc)
    GLES20.glEnableVertexAttribArray(aPositionLoc)

    for (clearances in clearancesList) {
      for (gap: ClearanceGap in clearances.all) {
        if (gap.distanceIn <= 0) continue
        val x1 = gap.startX / 12f - rw / 2f
        val z1 = gap.startY / 12f - rl / 2f
        val x2 = gap.endX / 12f - rw / 2f
        val z2 = gap.endY / 12f - rl / 2f
        val arr = floatArrayOf(x1, y, z1, x2, y, z2)
        dynamicLineBuffer.clear()
        dynamicLineBuffer.put(arr)
        dynamicLineBuffer.position(0)
        when {
          gap.distanceIn >= 30 -> GLES20.glUniform4f(uColorLoc, 0.063f, 0.639f, 0.498f, 0.95f)
          gap.distanceIn >= 24 -> GLES20.glUniform4f(uColorLoc, 0.851f, 0.467f, 0.024f, 0.95f)
          else -> GLES20.glUniform4f(uColorLoc, 0.878f, 0.310f, 0.200f, 0.95f)
        }
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 12, dynamicLineBuffer)
        GLES20.glLineWidth(4f)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
      }
    }
  }

  private fun drawBox(
    cx: Float,
    cy: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    fillColor: FloatArray,
    edgeColor: FloatArray,
    lit: Boolean,
    drawEdges: Boolean,
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, cx, cy, cz)
    Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

    GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniform4fv(uColorLoc, 1, fillColor, 0)
    GLES20.glUniform1i(uUseLightLoc, if (lit) 1 else 0)

    cubeVertexBuffer.position(0)
    GLES20.glEnableVertexAttribArray(aPositionLoc)
    GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 24, cubeVertexBuffer)

    cubeVertexBuffer.position(3)
    GLES20.glEnableVertexAttribArray(aNormalLoc)
    GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, 24, cubeVertexBuffer)

    cubeIndexBuffer.position(0)
    GLES20.glDrawElements(GLES20.GL_TRIANGLES, UNIT_CUBE_INDICES.size, GLES20.GL_UNSIGNED_SHORT, cubeIndexBuffer)

    if (drawEdges) {
      GLES20.glUniform1i(uUseLightLoc, 0)
      GLES20.glUniform4fv(uColorLoc, 1, edgeColor, 0)
      GLES20.glDisableVertexAttribArray(aNormalLoc)
      edgeVertexBuffer.position(0)
      GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, 12, edgeVertexBuffer)
      GLES20.glLineWidth(2.2f)
      GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24)
    }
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

  private fun createFloatBuffer(data: FloatArray): FloatBuffer {
    return ByteBuffer.allocateDirect(data.size * 4)
      .order(ByteOrder.nativeOrder())
      .asFloatBuffer()
      .apply {
        put(data)
        position(0)
      }
  }

  private fun createShortBuffer(data: ShortArray): ShortBuffer {
    return ByteBuffer.allocateDirect(data.size * 2)
      .order(ByteOrder.nativeOrder())
      .asShortBuffer()
      .apply {
        put(data)
        position(0)
      }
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

  private fun compileShader(type: Int, src: String): Int {
    return GLES20.glCreateShader(type).also { shader ->
      GLES20.glShaderSource(shader, src)
      GLES20.glCompileShader(shader)
    }
  }

  companion object {
    private const val VERTEX_SHADER =
      """
      uniform mat4 uMvpMatrix;
      uniform int uUseLight;
      uniform vec3 uLightDir;
      attribute vec4 aPosition;
      attribute vec3 aNormal;
      varying float vLight;
      void main() {
        gl_Position = uMvpMatrix * aPosition;
        if (uUseLight == 1) {
          float diff = max(dot(normalize(aNormal), normalize(uLightDir)), 0.0);
          vLight = 0.62 + 0.38 * diff;
        } else {
          vLight = 1.0;
        }
      }
      """

    private const val FRAGMENT_SHADER =
      """
      precision mediump float;
      uniform vec4 uColor;
      varying float vLight;
      void main() {
        gl_FragColor = vec4(uColor.rgb * vLight, uColor.a);
      }
      """

    // 24 vertices (4 per face) with position (3) + normal (3)
    private val UNIT_CUBE_VERTICES =
      floatArrayOf(
        // Front (+Z)
        -0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
        0.5f, -0.5f, 0.5f, 0f, 0f, 1f,
        0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
        -0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
        // Back (-Z)
        0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
        -0.5f, -0.5f, -0.5f, 0f, 0f, -1f,
        -0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
        0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
        // Left (-X)
        -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
        -0.5f, -0.5f, 0.5f, -1f, 0f, 0f,
        -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,
        -0.5f, 0.5f, -0.5f, -1f, 0f, 0f,
        // Right (+X)
        0.5f, -0.5f, 0.5f, 1f, 0f, 0f,
        0.5f, -0.5f, -0.5f, 1f, 0f, 0f,
        0.5f, 0.5f, -0.5f, 1f, 0f, 0f,
        0.5f, 0.5f, 0.5f, 1f, 0f, 0f,
        // Top (+Y)
        -0.5f, 0.5f, 0.5f, 0f, 1f, 0f,
        0.5f, 0.5f, 0.5f, 0f, 1f, 0f,
        0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
        -0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
        // Bottom (-Y)
        -0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
        0.5f, -0.5f, -0.5f, 0f, -1f, 0f,
        0.5f, -0.5f, 0.5f, 0f, -1f, 0f,
        -0.5f, -0.5f, 0.5f, 0f, -1f, 0f,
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
        // Bottom face
        -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f,
        0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f,
        0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f,
        -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, -0.5f,
        // Top face
        -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
        0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f,
        0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
        -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f,
        // Verticals
        -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f,
        0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f,
        0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f,
        -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f,
      )
  }
}
