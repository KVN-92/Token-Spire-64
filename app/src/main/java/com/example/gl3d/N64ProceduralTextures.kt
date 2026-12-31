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
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Procedural Banjo-Kazooie / Banjo-Tooie / Conker's Bad Fur Day hand-painted N64 texture bank.
 * Authentic chunky 64x64 painterly brushwork softened with bilinear filtering + mipmaps,
 * plus a Conker-style spherical MatCap reflection map for gleaming brass, chrome, and gold!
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
    const val GRASS_DIRT = 13
    const val MOSSY_STONE = 14
    const val HONEYCOMB_BRASS = 15
    const val SKY_CLOUDS = 16
    const val WATER_RIPPLE = 17
    const val MATCAP_ENV = 18
    const val COUNT = 19
}

/**
 * Generates chunky 64x64 Rareware-style painted procedural bitmaps in memory and uploads them
 * to OpenGL ES 2.0 textures—giving every 3D floor, booth, bumper, ball, character, and sky
 * genuine Banjo/Conker N64 painted surface detail with zero APK bloat.
 */
class N64TextureBank {
    private val texIds = IntArray(N64Pattern.COUNT)
    private var initialized = false

    fun init() {
        if (initialized) return
        GLES20.glGenTextures(N64Pattern.COUNT, texIds, 0)
        upload(N64Pattern.SOLID, buildSolidWhite(), repeat = true)
        upload(N64Pattern.MALL_CARPET, buildStorybookCarpet(), repeat = true)
        upload(N64Pattern.WOODGRAIN, buildHoneyOakWoodgrain(), repeat = true)
        upload(N64Pattern.CHECKER_TILE, buildTavernCheckerTile(), repeat = true)
        upload(N64Pattern.NEON_CRT, buildWarmCrtPhosphor(), repeat = true)
        upload(N64Pattern.METALLIC, buildHammeredBrass(), repeat = true)
        upload(N64Pattern.BRICK_WALL, buildTerracottaBricks(), repeat = true)
        upload(N64Pattern.MUSHROOM_SPOTS, buildMushroomSpots(), repeat = true)
        upload(N64Pattern.BASKETBALL, buildBasketballLeather(), repeat = true)
        upload(N64Pattern.CARNIVAL_STRIPES, buildCarnivalStripes(), repeat = true)
        upload(N64Pattern.STARFIELD, buildStarfield(), repeat = true)
        upload(N64Pattern.SHADOW_BLOB, buildShadowBlob(), repeat = false)
        upload(N64Pattern.VELVET_PLUSH, buildVelvetPlush(), repeat = true)
        upload(N64Pattern.GRASS_DIRT, buildSpiralMountainGrass(), repeat = true)
        upload(N64Pattern.MOSSY_STONE, buildMossyCobble(), repeat = true)
        upload(N64Pattern.HONEYCOMB_BRASS, buildHoneycombBrass(), repeat = true)
        upload(N64Pattern.SKY_CLOUDS, buildSkyClouds(), repeat = true)
        upload(N64Pattern.WATER_RIPPLE, buildWaterRipples(), repeat = true)
        upload(N64Pattern.MATCAP_ENV, buildRarewareMatCap(), repeat = false)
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
     * Cozy late-90s Rareware storybook arcade rug (64x64 painterly weave with warm golden stars,
     * honey diamonds, and cheerful retro confetti that softly blurs under N64 bilinear filtering!).
     */
    private fun buildStorybookCarpet(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(218, 198, 178))

        val rng = Random(1998)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Chunky hand-painted tapestry brush strokes
        for (i in 0 until 85) {
            paint.color = if (i % 2 == 0) Color.argb(46, 255, 240, 210) else Color.argb(52, 110, 62, 36)
            val x = rng.nextFloat() * s
            val y = rng.nextFloat() * s
            c.drawCircle(x, y, 2.2f + rng.nextFloat() * 3.5f, paint)
        }

        // Playful warm storybook diamonds & golden arcade stars
        val palette = intArrayOf(
            Color.rgb(255, 215, 70),
            Color.rgb(240, 96, 68),
            Color.rgb(75, 185, 255),
            Color.rgb(122, 224, 112)
        )
        for (i in 0 until 12) {
            paint.color = palette[i % palette.size]
            val cx = (i % 4) * 16f + 8f + rng.nextFloat() * 4f - 2f
            val cy = (i / 4) * 21f + 9f + rng.nextFloat() * 4f - 2f
            when (i % 3) {
                0 -> {
                    paint.style = Paint.Style.FILL
                    val p = Path().apply {
                        moveTo(cx, cy - 4.5f)
                        lineTo(cx + 4.2f, cy)
                        lineTo(cx, cy + 4.5f)
                        lineTo(cx - 4.2f, cy)
                        close()
                    }
                    c.drawPath(p, paint)
                }
                1 -> {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 2.1f
                    c.drawCircle(cx, cy, 3.6f, paint)
                }
                else -> {
                    paint.style = Paint.Style.FILL
                    c.drawCircle(cx, cy, 2.4f, paint)
                }
            }
        }
        return bmp
    }

    /**
     * Iconic Banjo-Kazooie Spiral Mountain carved honey-oak timber planks (64x64)
     * with chunky brushstrokes, dark mahogany seams, grain whorls, and cartoon iron rivets!
     */
    private fun buildHoneyOakWoodgrain(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val plankCount = 4
        val pw = s / plankCount.toFloat()
        val rng = Random(77)

        for (p in 0 until plankCount) {
            val left = p * pw
            val base = 228 - (p % 2) * 18
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(
                left, 0f, left + pw, 0f,
                Color.rgb(base, (base * 0.88f).toInt(), (base * 0.72f).toInt()),
                Color.rgb((base * 0.78f).toInt(), (base * 0.65f).toInt(), (base * 0.50f).toInt()),
                Shader.TileMode.CLAMP
            )
            c.drawRect(left, 0f, left + pw, s.toFloat(), paint)
            paint.shader = null

            // Chunky painterly wood-grain bands
            paint.style = Paint.Style.STROKE
            for (g in 0 until 4) {
                paint.strokeWidth = 1.6f
                paint.color = if (g % 2 == 0) Color.argb(72, 92, 46, 18) else Color.argb(65, 255, 238, 198)
                val gx = left + 2.5f + g * 3.2f
                val path = Path().apply {
                    moveTo(gx, 0f)
                    for (y in 8..s step 8) {
                        lineTo(gx + sin(y * 0.16f + p * 1.9f + g) * 1.8f, y.toFloat())
                    }
                }
                c.drawPath(path, paint)
            }

            // Bold dark ink plank bevel seam
            paint.strokeWidth = 1.8f
            paint.color = Color.argb(175, 52, 24, 10)
            c.drawLine(left + 0.8f, 0f, left + 0.8f, s.toFloat(), paint)

            // Cross seam & chunky brass nails
            val cy = if (p % 2 == 0) 22f else 46f
            c.drawLine(left, cy, left + pw, cy, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(72, 46, 28)
            c.drawCircle(left + 4.5f, cy - 4f, 1.7f, paint)
            c.drawCircle(left + pw - 4.5f, cy + 4f, 1.7f, paint)
            paint.color = Color.argb(170, 255, 242, 200)
            c.drawCircle(left + 4.0f, cy - 4.4f, 0.8f, paint)
            c.drawCircle(left + pw - 5.0f, cy + 3.6f, 0.8f, paint)
        }
        return bmp
    }

    /**
     * Warm Conker Cock-and-Plucker tavern & sunlit mall checker tile (64x64) with hand-painted grout!
     */
    private fun buildTavernCheckerTile(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val step = s / 4f
        for (r in 0 until 4) {
            for (col in 0 until 4) {
                val light = (r + col) % 2 == 0
                val x = col * step
                val y = r * step
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    x, y, x + step, y + step,
                    if (light) Color.rgb(254, 246, 224) else Color.rgb(176, 152, 126),
                    if (light) Color.rgb(232, 214, 182) else Color.rgb(138, 114, 92),
                    Shader.TileMode.CLAMP
                )
                c.drawRect(x, y, x + step, y + step, paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.4f
                paint.color = Color.argb(120, 68, 42, 24)
                c.drawRect(x + 0.7f, y + 0.7f, x + step - 0.7f, y + step - 0.7f, paint)
            }
        }
        return bmp
    }

    /**
     * Warm glowing CRT phosphor scanlines with bright center bloom (64x64).
     */
    private fun buildWarmCrtPhosphor(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            s * 0.5f, s * 0.5f, s * 0.72f,
            Color.rgb(255, 255, 245),
            Color.rgb(205, 214, 225),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint)
        paint.shader = null
        for (y in 0 until s step 4) {
            paint.color = Color.argb(52, 34, 22, 16)
            c.drawRect(0f, y.toFloat(), s.toFloat(), y + 1.4f, paint)
        }
        return bmp
    }

    /**
     * Hammered Rareware Jiggy brass & brushed gold (64x64).
     */
    private fun buildHammeredBrass(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, s.toFloat(), s.toFloat(),
            intArrayOf(
                Color.rgb(218, 206, 184),
                Color.rgb(255, 250, 228),
                Color.rgb(184, 170, 148),
                Color.rgb(252, 244, 215),
                Color.rgb(210, 198, 176)
            ),
            null,
            Shader.TileMode.REPEAT
        )
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint)
        paint.shader = null
        val rng = Random(64)
        for (i in 0 until 45) {
            paint.color = if (i % 2 == 0) Color.argb(40, 255, 255, 240) else Color.argb(38, 86, 62, 30)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, 2.2f + rng.nextFloat() * 2.4f, paint)
        }
        return bmp
    }

    /**
     * Chunky Banjo-Tooie painted terracotta masonry bricks (64x64) with warm highlight tops & earthy mortar!
     */
    private fun buildTerracottaBricks(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(120, 102, 88))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rows = 4
        val cols = 2
        val rh = s / rows.toFloat()
        val cw = s / cols.toFloat()
        val pad = 1.6f
        val rng = Random(303)

        for (r in 0 until rows) {
            val ox = if (r % 2 == 1) cw * 0.5f else 0f
            for (col in -1..cols) {
                val x = col * cw + ox + pad
                val y = r * rh + pad
                val w = cw - pad * 2f
                val h = rh - pad * 2f
                val v = 225 + rng.nextInt(-22, 18)
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    x, y, x, y + h,
                    Color.rgb((v + 18).coerceAtMost(255), (v + 6).coerceAtMost(255), (v - 6).coerceAtMost(255)),
                    Color.rgb((v - 34).coerceAtLeast(100), (v - 44).coerceAtLeast(90), (v - 48).coerceAtLeast(80)),
                    Shader.TileMode.CLAMP
                )
                c.drawRoundRect(x, y, x + w, y + h, 2.5f, 2.5f, paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.1f
                paint.color = Color.argb(110, 255, 245, 220)
                c.drawLine(x + 2f, y + 1.5f, x + w - 2f, y + 1.5f, paint)
            }
        }
        return bmp
    }

    /**
     * Playful Banjo spotted toadstool bumper texture (64x64).
     */
    private fun buildMushroomSpots(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, s.toFloat(),
            Color.rgb(255, 246, 232),
            Color.rgb(206, 178, 168),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint)
        paint.shader = null
        val spots = listOf(
            Triple(12f, 14f, 6.5f), Triple(34f, 12f, 7.5f), Triple(54f, 18f, 6f),
            Triple(22f, 34f, 8f), Triple(46f, 38f, 7f),
            Triple(11f, 52f, 6.5f), Triple(36f, 54f, 6.5f)
        )
        spots.forEach { (sx, sy, sr) ->
            paint.color = Color.argb(80, 75, 28, 22)
            c.drawCircle(sx + 1f, sy + 1.2f, sr + 0.8f, paint)
            paint.color = Color.rgb(255, 250, 232)
            c.drawCircle(sx, sy, sr, paint)
        }
        return bmp
    }

    /**
     * Pebbled basketball leather with crisp dark rubber seams (64x64).
     */
    private fun buildBasketballLeather(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(245, 232, 215))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(23)
        for (i in 0 until 130) {
            paint.color = if (i % 2 == 0) Color.argb(46, 120, 52, 16) else Color.argb(40, 255, 245, 222)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, 1.3f, paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f
        paint.color = Color.rgb(38, 24, 18)
        c.drawLine(0f, s * 0.5f, s.toFloat(), s * 0.5f, paint)
        c.drawLine(s * 0.5f, 0f, s * 0.5f, s.toFloat(), paint)
        c.drawCircle(s * 0.12f, s * 0.5f, s * 0.32f, paint)
        c.drawCircle(s * 0.88f, s * 0.5f, s * 0.32f, paint)
        return bmp
    }

    /**
     * Festive Witchyworld / Carnival painted red-cream awning stripes (64x64).
     */
    private fun buildCarnivalStripes(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sw = s / 8f
        for (i in 0 until 8) {
            paint.color = if (i % 2 == 0) Color.rgb(255, 248, 232) else Color.rgb(186, 152, 146)
            c.drawRect(i * sw, 0f, (i + 1) * sw, s.toFloat(), paint)
        }
        paint.color = Color.argb(95, 255, 218, 108)
        c.drawRect(0f, 0f, s.toFloat(), 4f, paint)
        c.drawRect(0f, s - 4f, s.toFloat(), s.toFloat(), paint)
        return bmp
    }

    /**
     * Storybook Twilight Starfield for Astro-Dome & Space cabinets (64x64).
     */
    private fun buildStarfield(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, s.toFloat(), s.toFloat(),
            Color.rgb(156, 178, 224),
            Color.rgb(112, 138, 204),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint)
        paint.shader = null
        val rng = Random(6400)
        for (i in 0 until 24) {
            paint.color = if (i % 2 == 0) Color.rgb(255, 252, 220) else Color.rgb(185, 242, 255)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, 1.1f + rng.nextFloat() * 1.4f, paint)
        }
        return bmp
    }

    /**
     * Soft grounded warm-umber contact shadow disc (64x64, Banjo/Conker blob shadow!).
     */
    private fun buildShadowBlob(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            s * 0.5f, s * 0.5f, s * 0.48f,
            intArrayOf(
                Color.argb(232, 28, 16, 10),
                Color.argb(165, 34, 20, 12),
                Color.argb(55, 38, 22, 14),
                Color.argb(0, 38, 22, 14)
            ),
            floatArrayOf(0f, 0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.48f, paint)
        return bmp
    }

    /**
     * Cozy velvet/fur brushstroke texture for Clink, bears, foxes, and plushies (64x64).
     */
    private fun buildVelvetPlush(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(236, 226, 214))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(991)
        for (i in 0 until 150) {
            paint.color = if (i % 2 == 0) Color.argb(44, 255, 252, 240) else Color.argb(44, 88, 52, 34)
            val x = rng.nextFloat() * s
            val y = rng.nextFloat() * s
            val a = rng.nextFloat() * (PI * 2.0).toFloat()
            c.drawLine(x, y, x + cos(a) * 4f, y + sin(a) * 4f, paint)
        }
        return bmp
    }

    /**
     * Authentic Banjo-Kazooie Spiral Mountain painted emerald grass with clover tufts & warm sunlit blades (64x64).
     */
    private fun buildSpiralMountainGrass(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(174, 218, 128))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(199806)
        // Soft earthy moss patches
        for (i in 0 until 18) {
            paint.color = if (i % 2 == 0) Color.argb(60, 232, 250, 146) else Color.argb(56, 78, 134, 58)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, 4f + rng.nextFloat() * 7f, paint)
        }
        // Chunky hand-painted grass tufts & sunny yellow meadow speckles
        paint.strokeWidth = 1.6f
        for (i in 0 until 54) {
            val gx = rng.nextFloat() * s
            val gy = rng.nextFloat() * s
            paint.color = if (i % 3 == 0) Color.argb(120, 248, 255, 170) else Color.argb(105, 58, 114, 46)
            c.drawLine(gx, gy, gx + rng.nextFloat() * 3f - 1.5f, gy - 4.5f, paint)
        }
        for (i in 0 until 6) {
            paint.color = Color.argb(180, 255, 238, 118)
            c.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, 1.8f, paint)
        }
        return bmp
    }

    /**
     * Banjo-Tooie / Spiral Mountain rounded mossy cobblestones with warm amber highlights (64x64).
     */
    private fun buildMossyCobble(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(92, 114, 78)) // mossy crevice grout
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(2000)
        for (row in 0 until 4) {
            val ox = if (row % 2 == 1) 8f else 0f
            for (col in -1..4) {
                val x = col * 16f + ox + 1.5f
                val y = row * 16f + 1.5f
                val shade = 200 + rng.nextInt(-24, 24)
                paint.style = Paint.Style.FILL
                paint.shader = RadialGradient(
                    x + 5f, y + 4f, 10f,
                    Color.rgb((shade + 22).coerceAtMost(255), (shade + 18).coerceAtMost(255), (shade + 8).coerceAtMost(255)),
                    Color.rgb((shade - 36).coerceAtLeast(90), (shade - 38).coerceAtLeast(90), (shade - 42).coerceAtLeast(86)),
                    Shader.TileMode.CLAMP
                )
                c.drawRoundRect(x, y, x + 13f, y + 13f, 5f, 5f, paint)
                paint.shader = null
            }
        }
        return bmp
    }

    /**
     * Rareware Golden Honeycomb Hexagonal Brass Relief (64x64).
     */
    private fun buildHoneycombBrass(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(250, 224, 150))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = 9f
        val dx = 16f
        val dy = 14f
        for (row in -1..5) {
            for (col in -1..4) {
                val cx = col * dx + if (row % 2 == 1) dx * 0.5f else 0f
                val cy = row * dy
                val hex = Path().apply {
                    for (k in 0..5) {
                        val a = (k * 60.0 + 30.0) * PI / 180.0
                        val px = cx + cos(a).toFloat() * (r - 1.4f)
                        val py = cy + sin(a).toFloat() * (r - 1.4f)
                        if (k == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(218, 174, 82)
                c.drawPath(hex, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.6f
                paint.color = Color.rgb(255, 245, 198)
                c.drawPath(hex, paint)
            }
        }
        return bmp
    }

    /**
     * Painted Rareware sunlit sky with puffy storybook cumulus clouds (64x64).
     */
    private fun buildSkyClouds(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, 0f, s.toFloat(),
            Color.rgb(198, 228, 255),
            Color.rgb(255, 246, 222),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), paint)
        paint.shader = null

        val clouds = listOf(
            Triple(14f, 24f, 10f), Triple(22f, 22f, 12f), Triple(31f, 25f, 9f),
            Triple(48f, 38f, 11f), Triple(56f, 36f, 9f), Triple(8f, 44f, 8f)
        )
        clouds.forEach { (cx, cy, cr) ->
            paint.shader = RadialGradient(
                cx, cy - cr * 0.25f, cr,
                Color.argb(235, 255, 254, 248),
                Color.argb(0, 255, 250, 238),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, cr, paint)
        }
        return bmp
    }

    /**
     * Shimmering Rareware Treasure Trove Cove turquoise water caustics (64x64).
     */
    private fun buildWaterRipples(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(138, 222, 238))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val rng = Random(808)
        for (i in 0 until 16) {
            val x = rng.nextFloat() * s
            val y = rng.nextFloat() * s
            val rx = 6f + rng.nextFloat() * 8f
            paint.color = if (i % 2 == 0) Color.argb(135, 255, 255, 248) else Color.argb(95, 58, 152, 185)
            c.drawOval(x - rx, y - rx * 0.45f, x + rx, y + rx * 0.45f, paint)
        }
        return bmp
    }

    /**
     * Conker's Bad Fur Day spherical environment reflection map (MatCap, 64x64):
     * Bright sunny sky dome upper half, golden afternoon horizon ring, warm mahogany floor bounce!
     */
    private fun buildRarewareMatCap(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(s * s)
        val half = (s - 1) * 0.5f
        for (y in 0 until s) {
            val ny = -(y - half) / half // +1 at top, -1 at bottom
            for (x in 0 until s) {
                val nx = (x - half) / half
                val r2 = nx * nx + ny * ny
                val nz = sqrt((1f - r2).coerceAtLeast(0f))

                // Warm sky-to-horizon-to-timber spherical reflection
                val skyT = ((ny + 0.15f) / 1.15f).coerceIn(0f, 1f)
                var r = (0.48f * (1f - skyT) + 0.42f * skyT)
                var g = (0.28f * (1f - skyT) + 0.78f * skyT)
                var b = (0.16f * (1f - skyT) + 1.00f * skyT)

                // Golden horizon sunlight band right around ny ≈ 0.05..0.32
                val horizonBand = (1f - kotlin.math.abs(ny - 0.16f) * 3.8f).coerceIn(0f, 1f)
                r += horizonBand * 0.58f
                g += horizonBand * 0.44f
                b += horizonBand * 0.12f

                // Crisp upper-right sun disc glare (Banjo/Conker gleaming gold glint!)
                val sunDx = nx - 0.34f
                val sunDy = ny - 0.46f
                val sunSpot = (1f - sqrt(sunDx * sunDx + sunDy * sunDy) * 3.1f).coerceIn(0f, 1f)
                val sunGlare = sunSpot * sunSpot * sunSpot
                r += sunGlare * 0.85f
                g += sunGlare * 0.80f
                b += sunGlare * 0.62f

                // Subtle rim sheen near silhouette edge
                val edge = (1f - nz).coerceIn(0f, 1f)
                r += edge * edge * 0.24f
                g += edge * edge * 0.19f
                b += edge * edge * 0.08f

                pixels[y * s + x] = Color.rgb(
                    (r.coerceIn(0f, 1f) * 255f).toInt(),
                    (g.coerceIn(0f, 1f) * 255f).toInt(),
                    (b.coerceIn(0f, 1f) * 255f).toInt()
                )
            }
        }
        bmp.setPixels(pixels, 0, s, 0, 0, s, s)
        return bmp
    }
}
