package com.example.gl3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural N64 hand-painted-style surface texture & shading modes.
 * Each ID maps directly to a generated mipmapped GL_TEXTURE_2D uploaded on GL context creation!
 */
object N64Pattern {
    const val SOLID = 0
    const val MALL_CARPET = 1
    const val WOODGRAIN = 2
    const val CHECKER_TILE = 3
    const val NEON_CRT = 4
    const val METALLIC = 5
    const val BRICK_WALL = 6
    const val MUSHROOM_SPOTS = 7
    const val BASKETBALL = 8
    const val CARNIVAL_STRIPES = 9
    const val STARFIELD = 10
    const val SHADOW_BLOB = 11
    const val VELVET_PLUSH = 12
    const val COUNT = 13
}

/**
 * Generates rich, late-90s Rareware N64 painted procedural bitmaps in memory and uploads them
 * to OpenGL ES 2.0 textures—giving every 3D floor, cabinet, bumper, ball, character, and sky
 * genuine tactile painted surface detail with zero APK bloat.
 */
class N64TextureBank {
    private val texIds = IntArray(N64Pattern.COUNT)
    private var initialized = false

    fun init() {
        if (initialized) return
        GLES20.glGenTextures(N64Pattern.COUNT, texIds, 0)
        upload(N64Pattern.SOLID, buildSolidWhite(), repeat = true)
        upload(N64Pattern.MALL_CARPET, buildMallCarpet(), repeat = true)
        upload(N64Pattern.WOODGRAIN, buildWoodgrain(), repeat = true)
        upload(N64Pattern.CHECKER_TILE, buildCheckerTile(), repeat = true)
        upload(N64Pattern.NEON_CRT, buildNeonCrt(), repeat = true)
        upload(N64Pattern.METALLIC, buildMetallicBrass(), repeat = true)
        upload(N64Pattern.BRICK_WALL, buildPaintedBricks(), repeat = true)
        upload(N64Pattern.MUSHROOM_SPOTS, buildMushroomSpots(), repeat = true)
        upload(N64Pattern.BASKETBALL, buildBasketballLeather(), repeat = true)
        upload(N64Pattern.CARNIVAL_STRIPES, buildCarnivalStripes(), repeat = true)
        upload(N64Pattern.STARFIELD, buildStarfield(), repeat = true)
        upload(N64Pattern.SHADOW_BLOB, buildShadowBlob(), repeat = false)
        upload(N64Pattern.VELVET_PLUSH, buildVelvetPlush(), repeat = true)
        initialized = true
    }

    fun getTextureId(pattern: Int): Int {
        val idx = pattern.coerceIn(0, N64Pattern.COUNT - 1)
        return texIds[idx]
    }

    private fun upload(slot: Int, bmp: Bitmap, repeat: Boolean) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[slot])
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            if (bmp.width >= 32) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR
        )
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        if (bmp.width >= 32) {
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        }
        bmp.recycle()
    }

    private fun buildSolidWhite(): Bitmap =
        Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }

    /**
     * Iconic 1990s blacklight arcade carpet with woven purple-indigo fiber noise,
     * floating neon triangles, squiggles, and starburst confetti!
     */
    private fun buildMallCarpet(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(175, 165, 215)) // neutral-bright tintable base so GlColor controls hue!

        val rng = Random(1998)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Subtle woven carpet cross-hatch fibers
        paint.strokeWidth = 2f
        for (i in 0 until 220) {
            paint.color = if (i % 2 == 0) Color.argb(38, 255, 255, 255) else Color.argb(42, 45, 20, 95)
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            c.drawLine(x, y, x + rng.nextFloat() * 14f - 7f, y + rng.nextFloat() * 14f - 7f, paint)
        }

        // 90s geometric neon confetti shapes (triangles, rings, zigzags, stars)
        val palette = intArrayOf(
            Color.rgb(255, 95, 175),
            Color.rgb(65, 245, 255),
            Color.rgb(255, 224, 70),
            Color.rgb(130, 255, 120)
        )
        for (i in 0 until 34) {
            paint.color = palette[i % palette.size]
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            val r = 6f + rng.nextFloat() * 11f
            when (i % 4) {
                0 -> { // Retro triangle
                    paint.style = Paint.Style.FILL
                    val p = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r * 0.9f, cy + r * 0.75f)
                        lineTo(cx - r * 0.9f, cy + r * 0.75f)
                        close()
                    }
                    c.drawPath(p, paint)
                }
                1 -> { // Glowing neon ring
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 3.2f
                    c.drawCircle(cx, cy, r * 0.75f, paint)
                }
                2 -> { // Memphis squiggle
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 3.5f
                    val p = Path().apply {
                        moveTo(cx - r, cy)
                        quadTo(cx - r * 0.3f, cy - r, cx, cy)
                        quadTo(cx + r * 0.3f, cy + r, cx + r, cy)
                    }
                    c.drawPath(p, paint)
                }
                else -> { // 4-point arcade star
                    paint.style = Paint.Style.FILL
                    c.drawCircle(cx, cy, r * 0.35f, paint)
                    paint.strokeWidth = 2.6f
                    c.drawLine(cx - r, cy, cx + r, cy, paint)
                    c.drawLine(cx, cy - r, cx, cy + r, paint)
                }
            }
        }
        return bmp
    }

    /**
     * Warm Banjo-Kazooie Spiral Mountain painted wood planks with grain whorls,
     * dark plank seams, and cartoon iron rivets!
     */
    private fun buildWoodgrain(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val plankCount = 4
        val plankW = size / plankCount.toFloat()
        val rng = Random(77)

        for (p in 0 until plankCount) {
            val left = p * plankW
            val shade = 215 + (p % 2) * 20 - (p / 2) * 10
            paint.shader = LinearGradient(
                left, 0f, left + plankW, 0f,
                Color.rgb(shade, (shade * 0.93f).toInt(), (shade * 0.84f).toInt()),
                Color.rgb((shade * 0.84f).toInt(), (shade * 0.76f).toInt(), (shade * 0.68f).toInt()),
                Shader.TileMode.CLAMP
            )
            c.drawRect(left, 0f, left + plankW, size.toFloat(), paint)
            paint.shader = null

            // Flowing hand-painted wood grain lines
            paint.style = Paint.Style.STROKE
            for (g in 0 until 10) {
                paint.strokeWidth = 1.6f + rng.nextFloat() * 2.2f
                paint.color = if (g % 3 == 0) Color.argb(65, 255, 240, 210) else Color.argb(72, 95, 52, 24)
                val gx = left + 5f + (g + 0.5f) * (plankW - 10f) / 10f
                val path = Path().apply {
                    moveTo(gx, 0f)
                    for (y in 16..size step 16) {
                        val wobble = sin(y * 0.045f + p * 1.7f + g) * 3.8f
                        lineTo(gx + wobble, y.toFloat())
                    }
                }
                c.drawPath(path, paint)
            }

            // Dark plank vertical seam + subtle bevel highlight
            paint.strokeWidth = 4f
            paint.color = Color.argb(150, 58, 28, 12)
            c.drawLine(left + 1.5f, 0f, left + 1.5f, size.toFloat(), paint)
            paint.strokeWidth = 2f
            paint.color = Color.argb(90, 255, 245, 220)
            c.drawLine(left + 4.5f, 0f, left + 4.5f, size.toFloat(), paint)

            // Cross seam & chunky cartoon nails
            val crossY = if (p % 2 == 0) 96f else 184f
            paint.strokeWidth = 3.5f
            paint.color = Color.argb(145, 58, 28, 12)
            c.drawLine(left, crossY, left + plankW, crossY, paint)

            paint.style = Paint.Style.FILL
            for (nx in listOf(left + 14f, left + plankW - 14f)) {
                paint.color = Color.rgb(75, 55, 45)
                c.drawCircle(nx, crossY - 12f, 4.5f, paint)
                c.drawCircle(nx, crossY + 12f, 4.5f, paint)
                paint.color = Color.argb(140, 255, 248, 230)
                c.drawCircle(nx - 1.2f, crossY - 13.2f, 1.8f, paint)
                c.drawCircle(nx - 1.2f, crossY + 10.8f, 1.8f, paint)
            }
        }
        return bmp
    }

    /**
     * Glossy retro checker tile with inner bevel frames and subtle star glint!
     */
    private fun buildCheckerTile(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cells = 4
        val step = size / cells.toFloat()

        for (r in 0 until cells) {
            for (col in 0 until cells) {
                val light = (r + col) % 2 == 0
                val x = col * step
                val y = r * step
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    x, y, x + step, y + step,
                    if (light) Color.rgb(252, 250, 255) else Color.rgb(162, 168, 205),
                    if (light) Color.rgb(220, 224, 242) else Color.rgb(126, 134, 178),
                    Shader.TileMode.CLAMP
                )
                c.drawRect(x, y, x + step, y + step, paint)
                paint.shader = null

                // Crisp beveled grout line
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(110, 40, 35, 78)
                c.drawRect(x + 1.5f, y + 1.5f, x + step - 1.5f, y + step - 1.5f, paint)

                // Gloss diagonal sheen on light tiles
                if (light) {
                    paint.strokeWidth = 4f
                    paint.color = Color.argb(85, 255, 255, 255)
                    c.drawLine(x + 8f, y + 18f, x + 20f, y + 8f, paint)
                }
            }
        }
        return bmp
    }

    /**
     * Glowing CRT phosphor scanline grid with bright warm center glow!
     */
    private fun buildNeonCrt(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            size * 0.5f, size * 0.5f, size * 0.72f,
            Color.rgb(255, 255, 255),
            Color.rgb(185, 205, 235),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        // Phosphor horizontal scanlines + subtle neon grid
        for (y in 0 until size step 4) {
            paint.color = Color.argb(58, 20, 12, 50)
            c.drawRect(0f, y.toFloat(), size.toFloat(), (y + 1.5f), paint)
        }
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(40, 255, 255, 255)
        for (i in 0 until size step 32) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), paint)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), paint)
        }
        return bmp
    }

    /**
     * Brushed N64 gold/brass/chrome sheen with diagonal specular bands!
     */
    private fun buildMetallicBrass(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            intArrayOf(
                Color.rgb(215, 212, 205),
                Color.rgb(255, 255, 248),
                Color.rgb(182, 180, 175),
                Color.rgb(250, 248, 240),
                Color.rgb(205, 202, 195)
            ),
            null,
            Shader.TileMode.REPEAT
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val rng = Random(64)
        paint.strokeWidth = 1.2f
        for (i in 0 until 90) {
            paint.color = if (i % 2 == 0) Color.argb(32, 255, 255, 255) else Color.argb(28, 70, 58, 40)
            val y = rng.nextFloat() * size
            c.drawLine(0f, y, size.toFloat(), y + 10f, paint)
        }
        return bmp
    }

    /**
     * Painted Banjo-style masonry brick texture with warm highlights and recessed mortar!
     */
    private fun buildPaintedBricks(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(132, 122, 145)) // mortar grout

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rows = 4
        val cols = 2
        val rowH = size / rows.toFloat()
        val colW = size / cols.toFloat()
        val pad = 5f
        val rng = Random(303)

        for (r in 0 until rows) {
            val offsetX = if (r % 2 == 1) colW * 0.5f else 0f
            for (col in -1..cols) {
                val x = col * colW + offsetX + pad
                val y = r * rowH + pad
                val w = colW - pad * 2f
                val h = rowH - pad * 2f
                val v = 222 + rng.nextInt(-18, 22)
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    x, y, x, y + h,
                    Color.rgb((v + 18).coerceAtMost(255), (v + 14).coerceAtMost(255), (v + 10).coerceAtMost(255)),
                    Color.rgb((v - 26).coerceAtLeast(120), (v - 30).coerceAtLeast(120), (v - 20).coerceAtLeast(120)),
                    Shader.TileMode.CLAMP
                )
                c.drawRoundRect(x, y, x + w, y + h, 7f, 7f, paint)
                paint.shader = null

                // Top specular paint edge
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(95, 255, 255, 255)
                c.drawLine(x + 8f, y + 4f, x + w - 8f, y + 4f, paint)
            }
        }
        return bmp
    }

    /**
     * Playful Banjo/Rareware spotted toadstool bumper texture (for Pinball bumpers & Jungle mushrooms)!
     */
    private fun buildMushroomSpots(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, size.toFloat(),
            Color.rgb(255, 248, 240),
            Color.rgb(198, 178, 185),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val spots = listOf(
            Triple(44f, 52f, 24f), Triple(132f, 44f, 28f), Triple(216f, 66f, 22f),
            Triple(86f, 134f, 30f), Triple(184f, 146f, 26f),
            Triple(38f, 206f, 24f), Triple(138f, 214f, 25f), Triple(224f, 210f, 20f)
        )
        spots.forEach { (sx, sy, sr) ->
            paint.color = Color.argb(72, 70, 28, 45)
            c.drawCircle(sx + 2f, sy + 3f, sr + 2f, paint)
            paint.color = Color.rgb(255, 252, 236)
            c.drawCircle(sx, sy, sr, paint)
        }
        return bmp
    }

    /**
     * Pebbled basketball leather texture with bold arcade rubber seams!
     */
    private fun buildBasketballLeather(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(245, 235, 225))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(23)

        // Subtle pebble grain dots
        for (i in 0 until 420) {
            paint.color = if (i % 2 == 0) Color.argb(40, 110, 50, 15) else Color.argb(36, 255, 245, 225)
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, 2.2f, paint)
        }

        // Crisp dark basketball ribs
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 8f
        paint.color = Color.rgb(42, 30, 26)
        c.drawLine(0f, size * 0.5f, size.toFloat(), size * 0.5f, paint)
        c.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), paint)
        c.drawCircle(size * 0.12f, size * 0.5f, size * 0.32f, paint)
        c.drawCircle(size * 0.88f, size * 0.5f, size * 0.32f, paint)
        return bmp
    }

    /**
     * Festive carnival stripes for Shooting Gallery booths, Skee-Ball arches, and Prize Counter!
     */
    private fun buildCarnivalStripes(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stripes = 8
        val sw = size / stripes.toFloat()
        for (i in 0 until stripes) {
            paint.color = if (i % 2 == 0) Color.rgb(255, 252, 242) else Color.rgb(188, 174, 198)
            c.drawRect(i * sw, 0f, (i + 1) * sw, size.toFloat(), paint)
        }
        // Subtle painted trim band along top/bottom
        paint.color = Color.argb(70, 255, 228, 130)
        c.drawRect(0f, 0f, size.toFloat(), 14f, paint)
        c.drawRect(0f, size - 14f, size.toFloat(), size.toFloat(), paint)
        return bmp
    }

    /**
     * Deep N64 cosmic nebula & cartoon 4-point starfield for Astro-Dome & Space cabinets!
     */
    private fun buildStarfield(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            Color.rgb(165, 170, 220),
            Color.rgb(120, 145, 210),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val rng = Random(6400)
        // Soft nebula clouds
        for (i in 0 until 6) {
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            val r = 45f + rng.nextFloat() * 55f
            paint.shader = RadialGradient(
                cx, cy, r,
                if (i % 2 == 0) Color.argb(85, 255, 130, 235) else Color.argb(85, 95, 240, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, r, paint)
        }
        paint.shader = null

        // Crisp twinkling stars
        for (i in 0 until 44) {
            val sx = rng.nextFloat() * size
            val sy = rng.nextFloat() * size
            val sr = 1.6f + rng.nextFloat() * 3.8f
            paint.color = when (i % 3) {
                0 -> Color.rgb(255, 255, 255)
                1 -> Color.rgb(255, 242, 165)
                else -> Color.rgb(160, 248, 255)
            }
            c.drawCircle(sx, sy, sr * 0.55f, paint)
            if (sr > 3.6f) {
                paint.strokeWidth = 1.6f
                c.drawLine(sx - sr * 2f, sy, sx + sr * 2f, sy, paint)
                c.drawLine(sx, sy - sr * 2f, sx, sy + sr * 2f, paint)
            }
        }
        return bmp
    }

    /**
     * Soft radial-gradient grounded contact drop shadow disc (Banjo/Conker blob shadow!).
     */
    private fun buildShadowBlob(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            size * 0.5f, size * 0.5f, size * 0.48f,
            intArrayOf(
                Color.argb(235, 14, 6, 30),
                Color.argb(170, 18, 8, 36),
                Color.argb(55, 22, 10, 42),
                Color.argb(0, 22, 10, 42)
            ),
            floatArrayOf(0f, 0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, paint)
        return bmp
    }

    /**
     * Soft tactile velvet & plush fabric texture for Clink, plushies, and characters!
     */
    private fun buildVelvetPlush(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(235, 230, 242))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(991)
        for (i in 0 until 520) {
            paint.color = if (i % 2 == 0) Color.argb(34, 255, 255, 255) else Color.argb(36, 65, 38, 95)
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            val angle = rng.nextFloat() * (PI * 2.0).toFloat()
            c.drawLine(x, y, x + cos(angle) * 5f, y + sin(angle) * 5f, paint)
        }
        return bmp
    }
}
