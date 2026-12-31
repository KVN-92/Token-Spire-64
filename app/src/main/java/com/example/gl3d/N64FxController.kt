package com.example.gl3d

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Global live visual tuning bridge read safely by OpenGL threads & FX controllers.
 */
object N64VisualTuning {
    @Volatile var fogStrength: Float = 0.72f
    @Volatile var textureVibrancy: Float = 0.90f
    @Volatile var particleIntensity: Float = 1.0f
    @Volatile var cameraShakeScale: Float = 1.0f
}

enum class N64ParticleKind {
    SPARK, STAR, CONFETTI, SMOKE, RING
}

data class N64Particle3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val gravity: Float,
    val size: Float,
    val color: GlColor,
    val kind: N64ParticleKind,
    val age: Float,
    val maxLife: Float,
    val spinDeg: Float,
    val spinSpeed: Float
)

data class FloatingScorePopup(
    val id: Long,
    val text: String,
    val nx: Float, // 0..1 screen X
    val ny: Float, // 0..1 screen Y
    val color: Color,
    val big: Boolean,
    val age: Float,
    val maxLife: Float
)

/**
 * Unified, thread-safe 3D Particle Burst, Impact Camera Shake, and Floating Score Popup controller
 * shared across all 13 real-time 3D arcade mini-games and boss arenas!
 */
class N64FxController {
    private val mutableParticles = ArrayList<N64Particle3D>(128)
    private val mutablePopups = ArrayList<FloatingScorePopup>(24)
    private var nextPopupId = 1L

    @Volatile var renderParticles: List<N64Particle3D> = emptyList()
        private set

    @Volatile var shakeAmount: Float = 0f
        private set

    @Volatile var hitFlashAlpha: Float = 0f
        private set

    @Volatile var hitFlashColor: GlColor = GlColor.Gold
        private set

    // Triggers lightweight Compose popup overlay recomposition only when popups are alive
    var popupTick by mutableLongStateOf(0L)
        private set

    @Volatile var activePopups: List<FloatingScorePopup> = emptyList()
        private set

    fun emitHit(
        x: Float,
        y: Float,
        z: Float,
        color: GlColor = GlColor.Gold,
        popupText: String? = null,
        popupColor: Color = Color(0xFFFFD116),
        screenNx: Float = 0.5f,
        screenNy: Float = 0.42f,
        shake: Float = 0.14f,
        count: Int = 10,
        bigPopup: Boolean = false
    ) {
        val scale = N64VisualTuning.particleIntensity.coerceIn(0f, 1.8f)
        val n = (count * scale).roundToInt().coerceIn(0, 36)
        for (i in 0 until n) {
            val angle = Random.nextFloat() * 6.283f
            val elev = (Random.nextFloat() - 0.15f) * 3.6f
            val spd = 1.6f + Random.nextFloat() * 3.8f
            val kind = when {
                i % 4 == 0 -> N64ParticleKind.STAR
                i % 5 == 0 -> N64ParticleKind.CONFETTI
                else -> N64ParticleKind.SPARK
            }
            addParticle(
                N64Particle3D(
                    x = x,
                    y = y,
                    z = z,
                    vx = cos(angle) * spd,
                    vy = elev + 1.4f,
                    vz = sin(angle) * spd * 0.7f,
                    gravity = if (kind == N64ParticleKind.CONFETTI) -3.4f else -8.5f,
                    size = if (kind == N64ParticleKind.STAR) 0.17f else 0.12f,
                    color = if (i % 3 == 0) GlColor.White else color,
                    kind = kind,
                    age = 0f,
                    maxLife = 0.36f + Random.nextFloat() * 0.34f,
                    spinDeg = Random.nextFloat() * 360f,
                    spinSpeed = (Random.nextFloat() - 0.5f) * 680f
                )
            )
        }
        // Expanding 3D impact shockwave ring!
        if (scale > 0.1f) {
            addParticle(
                N64Particle3D(
                    x = x, y = y, z = z,
                    vx = 0f, vy = 0f, vz = 0f, gravity = 0f,
                    size = 0.30f, color = color, kind = N64ParticleKind.RING,
                    age = 0f, maxLife = 0.28f, spinDeg = 0f, spinSpeed = 0f
                )
            )
        }
        addShake(shake)
        if (!popupText.isNullOrBlank()) {
            addPopup(popupText, screenNx, screenNy, popupColor, bigPopup)
        }
    }

    fun emitExplosion(
        x: Float,
        y: Float,
        z: Float,
        popupText: String = "KABOOM!!",
        popupColor: Color = Color(0xFFFF5238),
        screenNx: Float = 0.5f,
        screenNy: Float = 0.40f
    ) {
        emitHit(
            x = x, y = y, z = z,
            color = GlColor.Orange,
            popupText = popupText,
            popupColor = popupColor,
            screenNx = screenNx,
            screenNy = screenNy,
            shake = 0.36f,
            count = 18,
            bigPopup = true
        )
        val scale = N64VisualTuning.particleIntensity.coerceIn(0f, 1.8f)
        val smokeN = (7 * scale).roundToInt().coerceIn(0, 14)
        for (i in 0 until smokeN) {
            val a = Random.nextFloat() * 6.283f
            val spd = 0.7f + Random.nextFloat() * 1.9f
            addParticle(
                N64Particle3D(
                    x = x, y = y, z = z,
                    vx = cos(a) * spd, vy = 1.1f + Random.nextFloat() * 1.6f, vz = sin(a) * spd * 0.6f,
                    gravity = 0.4f, size = 0.22f + Random.nextFloat() * 0.14f,
                    color = if (i % 2 == 0) GlColor.BombRed else GlColor.Gold,
                    kind = N64ParticleKind.SMOKE, age = 0f, maxLife = 0.55f,
                    spinDeg = 0f, spinSpeed = 120f
                )
            )
        }
        hitFlashAlpha = 0.32f
        hitFlashColor = GlColor.Orange
    }

    fun emitJackpotConfetti(
        x: Float = 0f,
        y: Float = 1.2f,
        z: Float = 0f,
        popupText: String = "JACKPOT!!",
        screenNx: Float = 0.5f,
        screenNy: Float = 0.32f
    ) {
        val colors = listOf(GlColor.Gold, GlColor.Magenta, GlColor.Cyan, GlColor.VictoryGreen, GlColor.Orange)
        val scale = N64VisualTuning.particleIntensity.coerceIn(0f, 1.8f)
        val n = (28 * scale).roundToInt().coerceIn(0, 56)
        for (i in 0 until n) {
            val a = Random.nextFloat() * 6.283f
            val spd = 1.2f + Random.nextFloat() * 4.4f
            addParticle(
                N64Particle3D(
                    x = x + (Random.nextFloat() - 0.5f) * 0.8f,
                    y = y,
                    z = z + (Random.nextFloat() - 0.5f) * 0.5f,
                    vx = cos(a) * spd,
                    vy = 2.6f + Random.nextFloat() * 3.8f,
                    vz = sin(a) * spd * 0.7f,
                    gravity = -4.2f,
                    size = if (i % 3 == 0) 0.22f else 0.16f,
                    color = colors[i % colors.size],
                    kind = if (i % 3 == 0) N64ParticleKind.STAR else N64ParticleKind.CONFETTI,
                    age = 0f,
                    maxLife = 0.75f + Random.nextFloat() * 0.55f,
                    spinDeg = Random.nextFloat() * 360f,
                    spinSpeed = (Random.nextFloat() - 0.5f) * 760f
                )
            )
        }
        addShake(0.32f)
        hitFlashAlpha = 0.28f
        hitFlashColor = GlColor.Gold
        addPopup(popupText, screenNx, screenNy, Color(0xFFFFD116), big = true)
    }

    fun addShake(amount: Float) {
        val scaled = amount * N64VisualTuning.cameraShakeScale.coerceIn(0f, 2f)
        shakeAmount = (shakeAmount + scaled).coerceAtMost(0.55f)
    }

    fun addPopup(
        text: String,
        screenNx: Float = 0.5f,
        screenNy: Float = 0.42f,
        color: Color = Color(0xFFFFD116),
        big: Boolean = false
    ) {
        if (mutablePopups.size >= 14) {
            mutablePopups.removeAt(0)
        }
        mutablePopups.add(
            FloatingScorePopup(
                id = nextPopupId++,
                text = text,
                nx = screenNx.coerceIn(0.14f, 0.86f),
                ny = screenNy.coerceIn(0.16f, 0.78f),
                color = color,
                big = big,
                age = 0f,
                maxLife = if (big) 0.95f else 0.72f
            )
        )
    }

    private fun addParticle(p: N64Particle3D) {
        if (mutableParticles.size >= 110) {
            mutableParticles.removeAt(0)
        }
        mutableParticles.add(p)
    }

    /**
     * Advance all 3D particles, camera shake decay, and floating popups (call on main frame loop).
     */
    fun step(dt: Float) {
        if (shakeAmount > 0.001f) {
            shakeAmount = (shakeAmount - dt * 1.45f).coerceAtLeast(0f)
        } else {
            shakeAmount = 0f
        }
        if (hitFlashAlpha > 0.001f) {
            hitFlashAlpha = (hitFlashAlpha - dt * 1.6f).coerceAtLeast(0f)
        } else {
            hitFlashAlpha = 0f
        }

        if (mutableParticles.isNotEmpty()) {
            val iter = mutableParticles.listIterator()
            while (iter.hasNext()) {
                val p = iter.next()
                val nextAge = p.age + dt
                if (nextAge >= p.maxLife) {
                    iter.remove()
                } else {
                    val drag = if (p.kind == N64ParticleKind.CONFETTI) 0.96f else 0.99f
                    val nvx = p.vx * drag
                    val nvy = p.vy + p.gravity * dt
                    val nvz = p.vz * drag
                    iter.set(
                        p.copy(
                            x = p.x + nvx * dt,
                            y = p.y + nvy * dt,
                            z = p.z + nvz * dt,
                            vx = nvx,
                            vy = nvy,
                            vz = nvz,
                            age = nextAge,
                            spinDeg = p.spinDeg + p.spinSpeed * dt
                        )
                    )
                }
            }
            renderParticles = mutableParticles.toList()
        } else if (renderParticles.isNotEmpty()) {
            renderParticles = emptyList()
        }

        if (mutablePopups.isNotEmpty()) {
            val pIter = mutablePopups.listIterator()
            while (pIter.hasNext()) {
                val pop = pIter.next()
                val nextAge = pop.age + dt
                if (nextAge >= pop.maxLife) {
                    pIter.remove()
                } else {
                    pIter.set(pop.copy(age = nextAge, ny = pop.ny - dt * 0.14f))
                }
            }
            activePopups = mutablePopups.toList()
            popupTick++
        } else if (activePopups.isNotEmpty()) {
            activePopups = emptyList()
            popupTick++
        }
    }

    /**
     * Compute damped 3D camera shake offset (x, y) to add cleanly to eye/center in OpenGL!
     */
    fun shakeOffset(timeSec: Float): Pair<Float, Float> {
        val s = shakeAmount
        if (s <= 0.002f) return 0f to 0f
        return (sin(timeSec * 68f) * s) to (cos(timeSec * 57f) * s * 0.85f)
    }

    /**
     * Render all active 3D sparks, tumbling stars, confetti ribbons, smoke puffs, and shockwave rings!
     */
    fun render3D(ctx: N64DrawCtx) {
        val list = renderParticles
        if (list.isEmpty()) return
        for (p in list) {
            val lifeFrac = (1f - p.age / p.maxLife).coerceIn(0f, 1f)
            val col = GlColor(p.color.r, p.color.g, p.color.b, lifeFrac)
            ctx.push()
            ctx.translate(p.x, p.y, p.z)
            when (p.kind) {
                N64ParticleKind.STAR -> {
                    ctx.rotate(p.spinDeg, 0.3f, 1f, 0.5f)
                    ctx.scale(p.size * (0.4f + lifeFrac * 0.9f))
                    ctx.drawMesh(ctx.meshes.star, col, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.45f)
                }
                N64ParticleKind.CONFETTI -> {
                    ctx.rotate(p.spinDeg, 1f, 0.6f, 0.3f)
                    ctx.scale(p.size * 1.35f, p.size * 0.58f, p.size * 0.14f)
                    ctx.drawMesh(ctx.meshes.box, col, GlColor.White, 0.8f, N64Pattern.SOLID, emissive = 0.32f)
                }
                N64ParticleKind.SPARK -> {
                    ctx.rotate(p.spinDeg, 0f, 1f, 1f)
                    ctx.scale(p.size * lifeFrac * 1.25f)
                    ctx.drawMesh(ctx.meshes.octaGem, col, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.55f)
                }
                N64ParticleKind.SMOKE -> {
                    val grow = 1f + (1f - lifeFrac) * 1.35f
                    ctx.scale(p.size * grow)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor(col.r, col.g, col.b, lifeFrac * 0.55f), GlColor.Gold, 0.2f)
                }
                N64ParticleKind.RING -> {
                    val expand = 0.55f + (1f - lifeFrac) * 2.4f
                    ctx.rotate(90f, 1f, 0f, 0f)
                    ctx.scale(p.size * expand, p.size * 0.25f, p.size * expand)
                    ctx.drawMesh(ctx.meshes.torus, GlColor(col.r, col.g, col.b, lifeFrac * 0.85f), GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.6f)
                }
            }
            ctx.pop()
        }
    }
}

/**
 * Crisp outlined N64-style floating score & combo popups layered above any 3D mini-game!
 */
@Composable
fun N64FloatingPopupsOverlay(
    fx: N64FxController,
    modifier: Modifier = Modifier
) {
    // Subscribe to lightweight popup tick
    @Suppress("UNUSED_VARIABLE")
    val tick = fx.popupTick
    val popups = fx.activePopups
    if (popups.isEmpty()) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        Box(modifier = Modifier.fillMaxSize()) {
            popups.forEach { pop ->
                val t = (pop.age / pop.maxLife).coerceIn(0f, 1f)
                val popScale = if (t < 0.18f) {
                    0.55f + (t / 0.18f) * 0.70f
                } else {
                    1.25f - ((t - 0.18f) / 0.82f) * 0.22f
                }
                val alpha = if (t > 0.68f) ((1f - t) / 0.32f).coerceIn(0f, 1f) else 1f
                val style = if (pop.big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge

                Text(
                    text = pop.text,
                    style = style.copy(
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(
                            color = Color(0xEE120726),
                            offset = Offset(4f, 4f),
                            blurRadius = 3f
                        )
                    ),
                    color = pop.color,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pop.nx * wPx - 70f).roundToInt().coerceIn(8, (wPx - 140f).roundToInt().coerceAtLeast(8)),
                                y = (pop.ny * hPx).roundToInt().coerceIn(10, (hPx - 48f).roundToInt().coerceAtLeast(10))
                            )
                        }
                        .graphicsLayer {
                            scaleX = popScale
                            scaleY = popScale
                            this.alpha = alpha
                        }
                )
            }
        }
    }
}
