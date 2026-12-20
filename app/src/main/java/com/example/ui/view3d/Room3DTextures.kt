package com.example.ui.view3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates seamless procedural architectural textures once on the GL thread so the 3D cutaway
 * renders with tactile concrete floors, warm oak thresholds, walnut wood-grain cabinets, and matte
 * plaster walls without bundling large image assets.
 */
internal class Room3DTextures {
  var concreteLightTexId: Int = 0
    private set
  var concreteDarkTexId: Int = 0
    private set
  var plasterLightTexId: Int = 0
    private set
  var plasterDarkTexId: Int = 0
    private set
  var oakWoodTexId: Int = 0
    private set
  var walnutWoodTexId: Int = 0
    private set
  var brushedMetalTexId: Int = 0
    private set
  var whiteTexId: Int = 0
    private set

  fun init() {
    whiteTexId = uploadBitmap(createSolidBitmap(Color.WHITE))
    concreteLightTexId = uploadBitmap(createConcreteBitmap(dark = false))
    concreteDarkTexId = uploadBitmap(createConcreteBitmap(dark = true))
    plasterLightTexId = uploadBitmap(createPlasterBitmap(dark = false))
    plasterDarkTexId = uploadBitmap(createPlasterBitmap(dark = true))
    oakWoodTexId = uploadBitmap(createWoodBitmap(baseColor = 0xFFC59B6D.toInt(), grainColor = 0xFF9C7245.toInt(), plankSeams = true))
    walnutWoodTexId = uploadBitmap(createWoodBitmap(baseColor = 0xFF7B573C.toInt(), grainColor = 0xFF4F3420.toInt(), plankSeams = false))
    brushedMetalTexId = uploadBitmap(createBrushedMetalBitmap())
  }

  private fun uploadBitmap(bmp: Bitmap): Int {
    val ids = IntArray(1)
    GLES20.glGenTextures(1, ids, 0)
    val texId = ids[0]
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
    GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
    bmp.recycle()
    return texId
  }

  private fun createSolidBitmap(color: Int): Bitmap =
    Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

  private fun createConcreteBitmap(dark: Boolean): Bitmap {
    val size = 256
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val base = if (dark) Color.rgb(66, 70, 76) else Color.rgb(198, 201, 204)
    canvas.drawColor(base)

    val rng = Random(if (dark) 42 else 17)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Soft cloudy mottled patches mimicking troweled polished concrete
    for (i in 0 until 85) {
      val cx = rng.nextFloat() * size
      val cy = rng.nextFloat() * size
      val r = 18f + rng.nextFloat() * 48f
      val lighten = rng.nextBoolean()
      val alpha = 10 + rng.nextInt(18)
      paint.color =
        if (dark) {
          if (lighten) Color.argb(alpha, 105, 110, 118) else Color.argb(alpha, 42, 46, 52)
        } else {
          if (lighten) Color.argb(alpha, 232, 234, 235) else Color.argb(alpha, 145, 150, 156)
        }
      canvas.drawCircle(cx, cy, r, paint)
      // Wrap edges for seamless tiling
      if (cx + r > size) canvas.drawCircle(cx - size, cy, r, paint)
      if (cx - r < 0) canvas.drawCircle(cx + size, cy, r, paint)
      if (cy + r > size) canvas.drawCircle(cx, cy - size, r, paint)
      if (cy - r < 0) canvas.drawCircle(cx, cy + size, r, paint)
    }

    // Subtle aggregate micro-speckles
    for (i in 0 until 1200) {
      val x = rng.nextFloat() * size
      val y = rng.nextFloat() * size
      val d = if (rng.nextBoolean()) 18 else -18
      val r = (Color.red(base) + d).coerceIn(0, 255)
      val g = (Color.green(base) + d).coerceIn(0, 255)
      val b = (Color.blue(base) + d).coerceIn(0, 255)
      paint.color = Color.argb(40, r, g, b)
      canvas.drawRect(x, y, x + 2f, y + 2f, paint)
    }

    // Soft glossy reflection wash
    paint.shader =
      LinearGradient(
        0f,
        0f,
        size.toFloat(),
        size.toFloat(),
        Color.argb(if (dark) 18 else 26, 255, 255, 255),
        Color.argb(if (dark) 16 else 18, 0, 0, 0),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
    return bmp
  }

  private fun createPlasterBitmap(dark: Boolean): Bitmap {
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val base = if (dark) Color.rgb(66, 68, 72) else Color.rgb(236, 230, 218)
    canvas.drawColor(base)

    val rng = Random(if (dark) 101 else 29)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until 45) {
      val cx = rng.nextFloat() * size
      val cy = rng.nextFloat() * size
      val r = 10f + rng.nextFloat() * 28f
      paint.color =
        if (dark) Color.argb(12, 92, 96, 102)
        else if (rng.nextBoolean()) Color.argb(14, 248, 244, 236) else Color.argb(12, 206, 198, 184)
      canvas.drawCircle(cx, cy, r, paint)
    }
    return bmp
  }

  private fun createWoodBitmap(baseColor: Int, grainColor: Int, plankSeams: Boolean): Bitmap {
    val size = 256
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(baseColor)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rng = Random(baseColor xor 0x5A33)

    // Subtle horizontal plank bands
    val bands = if (plankSeams) 6 else 1
    val bandH = size.toFloat() / bands
    for (b in 0 until bands) {
      val y0 = b * bandH
      val tintShift = (rng.nextInt(17) - 8)
      val cr = (Color.red(baseColor) + tintShift).coerceIn(0, 255)
      val cg = (Color.green(baseColor) + tintShift).coerceIn(0, 255)
      val cb = (Color.blue(baseColor) + tintShift).coerceIn(0, 255)
      paint.color = Color.rgb(cr, cg, cb)
      canvas.drawRect(0f, y0, size.toFloat(), y0 + bandH, paint)

      // Wavy wood grain fibers
      val grainCount = if (plankSeams) 18 else 65
      for (g in 0 until grainCount) {
        val baseY = y0 + (g + rng.nextFloat()) * (bandH / grainCount)
        paint.color =
          Color.argb(
            26 + rng.nextInt(38),
            Color.red(grainColor),
            Color.green(grainColor),
            Color.blue(grainColor),
          )
        paint.strokeWidth = 1f + rng.nextFloat() * 1.8f
        val freq = 0.025f + rng.nextFloat() * 0.025f
        val phase = rng.nextFloat() * 6.28f
        val amp = 1.2f + rng.nextFloat() * 2.2f
        var prevX = 0f
        var prevY = baseY + sin(phase) * amp
        for (x in 16..size step 16) {
          val ny = baseY + sin(x * freq + phase) * amp
          canvas.drawLine(prevX, prevY, x.toFloat(), ny, paint)
          prevX = x.toFloat()
          prevY = ny
        }
      }

      if (plankSeams) {
        paint.color = Color.argb(72, 65, 42, 22)
        paint.strokeWidth = 2f
        canvas.drawLine(0f, y0, size.toFloat(), y0, paint)
      }
    }
    return bmp
  }

  private fun createBrushedMetalBitmap(): Bitmap {
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint()
    paint.shader =
      LinearGradient(
        0f,
        0f,
        0f,
        size.toFloat(),
        intArrayOf(
          Color.rgb(232, 236, 240),
          Color.rgb(176, 182, 188),
          Color.rgb(218, 222, 226),
          Color.rgb(142, 148, 156),
          Color.rgb(198, 204, 210),
        ),
        null,
        Shader.TileMode.REPEAT,
      )
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)

    val rng = Random(77)
    for (i in 0 until 180) {
      val y = rng.nextFloat() * size
      paint.shader = null
      paint.color = if (rng.nextBoolean()) Color.argb(24, 255, 255, 255) else Color.argb(26, 60, 65, 72)
      paint.strokeWidth = 1f
      canvas.drawLine(0f, y, size.toFloat(), y, paint)
    }
    return bmp
  }
}
