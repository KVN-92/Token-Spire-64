package com.example.ui.games

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.audio.N64SoundEngine
import com.example.gl3d.GlColor
import com.example.gl3d.N64CharacterRigs
import com.example.gl3d.N64FloatingPopupsOverlay
import com.example.gl3d.N64FxController
import com.example.gl3d.N64GlViewport
import com.example.gl3d.N64Pattern
import com.example.model.ComputedSynergyModifiers
import com.example.model.EliteMutator
import com.example.model.GameTuningConfig
import com.example.ui.components.EyeMood
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.N64CabinetPlum
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.WarmPaperCream
import com.example.ui.theme.WitchGlitchLime
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class BrickKind(val rigCode: Int) {
    STANDARD(0), TNT_EXPLOSIVE(1), ARMORED_MOVING(2), GOLDEN_PINATA(3), MULTIBALL_CAPSULE(4)
}

private data class BrickItem(
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val kind: BrickKind,
    var hp: Int,
    var vx: Float = 0f
)

private data class BallItem(var x: Float, var y: Float, var vx: Float, var vy: Float, var stuckOffset: Float? = null)
private data class FloatingTicket(var x: Float, var y: Float, val vy: Float = 0.24f)
private data class PaddleLaser(var x: Float, var y: Float)

private class BrickRenderSnapshot {
    @Volatile var paddleX: Float = 0.5f
    @Volatile var paddleW: Float = 0.24f
    @Volatile var shielded: Boolean = false
    @Volatile var bricks: List<BrickItem> = emptyList()
    @Volatile var balls: List<BallItem> = emptyList()
    @Volatile var tickets: List<FloatingTicket> = emptyList()
    @Volatile var lasers: List<PaddleLaser> = emptyList()
    @Volatile var bumpers: List<Offset> = emptyList()
}

/**
 * 1. CHOMP-BRICK BREAKER (Real-Time OpenGL ES 2.0 3D Edition!)
 */
@Composable
fun BrickBreakerGame(
    tuning: GameTuningConfig,
    modifiers: ComputedSynergyModifiers,
    zoneDifficulty: Int,
    mutator: EliteMutator,
    targetScore: Int,
    isPaused: Boolean,
    isElite: Boolean = false,
    bossMode: Boolean = false,
    reversedControls: Boolean = false,
    bossShieldActive: Boolean = false,
    onScoreDelta: ((Int) -> Unit)? = null,
    onGoldenTicketCaught: (() -> Unit)? = null,
    onRoundComplete: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var paddleX by remember { mutableFloatStateOf(0.5f) }
    var score by remember { mutableIntStateOf(0) }
    var goldenTickets by remember { mutableIntStateOf(0) }
    var reservesLeft by remember { mutableIntStateOf(tuning.brickStartingBalls + modifiers.extraBallsOrShots) }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges) }
    var timeLeft by remember { mutableFloatStateOf(tuning.brickRoundSeconds) }
    var activeBallCount by remember { mutableIntStateOf(1) }

    val bricks = remember { mutableListOf<BrickItem>() }
    val balls = remember { mutableListOf<BallItem>() }
    val tickets = remember { mutableListOf<FloatingTicket>() }
    val lasers = remember { mutableListOf<PaddleLaser>() }
    val snap = remember { BrickRenderSnapshot() }
    val fx = remember { N64FxController() }

    val bumpers = remember(zoneDifficulty, isElite) {
        if (zoneDifficulty >= 2 || isElite) listOf(Offset(0.28f, 0.50f), Offset(0.72f, 0.50f))
        else listOf(Offset(0.50f, 0.52f))
    }

    fun populateBrickWave() {
        bricks.clear()
        val rows = (4 + (zoneDifficulty - 1).coerceIn(0, 2))
        val cols = 6
        val bw = 0.145f
        val bh = 0.054f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = 0.105f + c * 0.158f
                val cy = 0.11f + r * 0.068f
                val roll = Random.nextFloat()
                val kind = when {
                    roll < tuning.brickPinataChance * 0.55f -> BrickKind.GOLDEN_PINATA
                    roll < tuning.brickPinataChance + 0.12f -> BrickKind.TNT_EXPLOSIVE
                    roll < tuning.brickPinataChance + 0.22f -> BrickKind.MULTIBALL_CAPSULE
                    (isElite && r == rows - 1) || (r == rows - 1 && zoneDifficulty >= 2 && c % 2 == 0) -> BrickKind.ARMORED_MOVING
                    else -> BrickKind.STANDARD
                }
                val hp = if (kind == BrickKind.ARMORED_MOVING) (if (isElite) 3 else 2) else 1
                val vx = when (kind) {
                    BrickKind.GOLDEN_PINATA -> if (Random.nextBoolean()) 0.26f else -0.26f
                    BrickKind.ARMORED_MOVING -> if (c % 2 == 0) 0.15f else -0.15f
                    else -> 0f
                }
                bricks += BrickItem(cx, cy, bw, bh, kind, hp, vx)
            }
        }
    }

    fun spawnActiveBalls() {
        balls.clear()
        val initialSimul = (1 + (modifiers.extraBallsOrShots / 2)).coerceIn(1, 6)
        for (i in 0 until initialSimul) {
            val spread = (i - (initialSimul - 1) * 0.5f) * 0.18f
            balls += BallItem(
                x = (paddleX + spread * 0.3f).coerceIn(0.1f, 0.9f),
                y = 0.83f,
                vx = (0.28f + spread).let { if (it == 0f) 0.22f else it },
                vy = -0.62f
            )
        }
        activeBallCount = balls.size
    }

    val paddleW = (tuning.brickPaddleWidth * modifiers.paddleAndReachScale).coerceIn(0.12f, 0.56f)
    val mirrorFlip = reversedControls || (mutator == EliteMutator.MIRROR_CIRCUIT)

    fun syncSnapshot() {
        snap.paddleX = paddleX
        snap.paddleW = paddleW
        snap.shielded = shieldsLeft > 0
        snap.bricks = bricks.map { it.copy() }
        snap.balls = balls.map { it.copy() }
        snap.tickets = tickets.map { it.copy() }
        snap.lasers = lasers.map { it.copy() }
        snap.bumpers = bumpers
        activeBallCount = balls.size
    }

    LaunchedEffect(Unit) {
        populateBrickWave()
        spawnActiveBalls()
        syncSnapshot()
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var laserCooldown = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)

                val mutatorSpeed = if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.25f else 1.0f
                val slowMult = if (modifiers.slowMoActive) 0.72f else 1.0f
                val bossMult = if (bossMode) tuning.bossOverdriveSpeedMult else 1.0f
                val dt = rawDt * tuning.globalGameSpeed * mutatorSpeed * slowMult * bossMult

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                if (modifiers.laserPaddleEnabled) {
                    laserCooldown -= dt * modifiers.fireAndChargeScale
                    if (laserCooldown <= 0f && lasers.size < 14) {
                        laserCooldown = 0.52f
                        lasers += PaddleLaser(paddleX - paddleW * 0.35f, 0.86f)
                        lasers += PaddleLaser(paddleX + paddleW * 0.35f, 0.86f)
                        N64SoundEngine.playLaserPew()
                    }
                }

                bricks.forEach { b ->
                    if (b.vx != 0f) {
                        b.x += b.vx * dt
                        if (b.x < 0.09f || b.x > 0.91f) {
                            b.x = b.x.coerceIn(0.09f, 0.91f)
                            b.vx = -b.vx
                        }
                    }
                }

                fun damageBrick(target: BrickItem, chain: Boolean = false) {
                    if (bossShieldActive && !chain && Random.nextFloat() < 0.32f) return
                    val wx = (target.x - 0.5f) * 7.6f
                    val wz = (target.y - 0.5f) * 11.2f
                    target.hp -= 1
                    if (target.hp <= 0) {
                        bricks.remove(target)
                        val pts = when (target.kind) {
                            BrickKind.GOLDEN_PINATA -> 140
                            BrickKind.TNT_EXPLOSIVE -> 95
                            BrickKind.ARMORED_MOVING -> 125
                            else -> 60
                        }
                        score += pts
                        onScoreDelta?.invoke(pts)
                        if (target.kind == BrickKind.GOLDEN_PINATA || Random.nextFloat() < tuning.brickTicketDropChance) {
                            tickets += FloatingTicket(target.x, target.y)
                        }
                        if (target.kind == BrickKind.MULTIBALL_CAPSULE && balls.size < 10) {
                            val extra = (1 + modifiers.extraBallsOrShots.coerceAtMost(3))
                            repeat(extra) { idx ->
                                if (balls.size < 10) {
                                    balls += BallItem(target.x, target.y, -0.35f + idx * 0.28f, -0.58f)
                                }
                            }
                            fx.emitJackpotConfetti(wx, 0.7f, wz, "MULTIBALL!!", target.x, target.y)
                            N64SoundEngine.playSpecialBlast()
                        }
                        if (target.kind == BrickKind.TNT_EXPLOSIVE && !chain) {
                            fx.emitExplosion(wx, 0.6f, wz, "TNT BOOM! +$pts", Color(0xFFFF6D2E), target.x, target.y)
                            N64SoundEngine.playExplosion()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val blastR = 0.20f * tuning.brickTntRadius
                            bricks.filter { hypot(it.x - target.x, it.y - target.y) <= blastR }
                                .toList()
                                .forEach { damageBrick(it, chain = true) }
                        } else if (!chain) {
                            val burstCol = when (target.kind) {
                                BrickKind.GOLDEN_PINATA -> GlColor.Gold
                                BrickKind.ARMORED_MOVING -> GlColor.Cyan
                                else -> GlColor.Magenta
                            }
                            fx.emitHit(wx, 0.5f, wz, burstCol, "+$pts", CollectibleTokenGold, target.x, target.y, shake = 0.11f, count = 9)
                            N64SoundEngine.playBrickChomp()
                        }
                    } else {
                        score += 25
                        onScoreDelta?.invoke(25)
                        fx.emitHit(wx, 0.5f, wz, GlColor.Chrome, "CRACK!", KazooElectricCyan, target.x, target.y, shake = 0.08f, count = 6)
                        N64SoundEngine.playPaddleBounce()
                    }
                }

                val laserIter = lasers.iterator()
                while (laserIter.hasNext()) {
                    val l = laserIter.next()
                    l.y -= 1.15f * dt
                    if (l.y < 0.02f) { laserIter.remove(); continue }
                    val hit = bricks.firstOrNull { b -> abs(l.x - b.x) <= b.w * 0.52f && abs(l.y - b.y) <= b.h * 0.55f }
                    if (hit != null) { laserIter.remove(); damageBrick(hit) }
                }

                val ballSpeedScale = tuning.brickBallSpeed * (1f + (zoneDifficulty - 1) * 0.07f)
                val ballIter = balls.iterator()
                while (ballIter.hasNext()) {
                    val ball = ballIter.next()
                    val stuck = ball.stuckOffset
                    if (stuck != null) {
                        ball.x = (paddleX + stuck).coerceIn(0.05f, 0.95f)
                        ball.y = 0.855f
                        continue
                    }
                    ball.x += ball.vx * ballSpeedScale * dt
                    ball.y += ball.vy * ballSpeedScale * dt

                    if (ball.x < 0.035f) { ball.x = 0.035f; ball.vx = abs(ball.vx) }
                    if (ball.x > 0.965f) { ball.x = 0.965f; ball.vx = -abs(ball.vx) }
                    if (ball.y < 0.04f) { ball.y = 0.04f; ball.vy = abs(ball.vy) }

                    if (ball.vy > 0f && ball.y in 0.855f..0.915f && abs(ball.x - paddleX) <= paddleW * 0.56f) {
                        val rel = ((ball.x - paddleX) / (paddleW * 0.5f)).coerceIn(-1f, 1f)
                        if (modifiers.stickyMagnetPaddle && balls.size == 1 && Random.nextFloat() < 0.35f) {
                            ball.stuckOffset = (ball.x - paddleX).coerceIn(-paddleW * 0.3f, paddleW * 0.3f)
                        } else {
                            ball.vx = rel * 0.68f
                            ball.vy = -abs(ball.vy).coerceIn(0.54f, 0.85f)
                        }
                        N64SoundEngine.playPaddleBounce()
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    bumpers.forEach { bmp ->
                        val dx = ball.x - bmp.x
                        val dy = ball.y - bmp.y
                        val dist = hypot(dx, dy)
                        if (dist < 0.062f && dist > 0.001f) {
                            val nx = dx / dist
                            val ny = dy / dist
                            ball.vx = nx * 0.65f
                            ball.vy = ny * 0.68f
                            ball.x = bmp.x + nx * 0.066f
                            ball.y = bmp.y + ny * 0.066f
                            score += 35
                            onScoreDelta?.invoke(35)
                            fx.emitHit((bmp.x - 0.5f) * 7.6f, 0.55f, (bmp.y - 0.5f) * 11.2f, GlColor.Magenta, "+35 BOING!", Color(0xFFFF6FE0), bmp.x, bmp.y, shake = 0.13f, count = 8)
                            N64SoundEngine.playSkeePocket()
                        }
                    }

                    val hitBrick = bricks.firstOrNull { b ->
                        abs(ball.x - b.x) <= (b.w * 0.5f + 0.024f) && abs(ball.y - b.y) <= (b.h * 0.5f + 0.024f)
                    }
                    if (hitBrick != null) {
                        val overlapX = (hitBrick.w * 0.5f + 0.024f) - abs(ball.x - hitBrick.x)
                        val overlapY = (hitBrick.h * 0.5f + 0.024f) - abs(ball.y - hitBrick.y)
                        if (overlapX < overlapY) ball.vx = -ball.vx else ball.vy = -ball.vy
                        damageBrick(hitBrick)
                    }

                    if (ball.y > 0.985f) {
                        if (shieldsLeft > 0 || tuning.godMode) {
                            if (!tuning.godMode) shieldsLeft -= 1
                            ball.y = 0.86f
                            ball.vy = -abs(ball.vy)
                            N64SoundEngine.playPaddleBounce()
                        } else {
                            ballIter.remove()
                        }
                    }
                }

                if (balls.isEmpty()) {
                    reservesLeft -= 1
                    if (reservesLeft > 0 || bossMode) {
                        spawnActiveBalls()
                    } else {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                if (bricks.isEmpty()) {
                    score += 200
                    onScoreDelta?.invoke(200)
                    fx.emitJackpotConfetti(0f, 1.0f, -1.5f, "WAVE CLEAR +200!!", 0.5f, 0.34f)
                    N64SoundEngine.playJackpotFanfare()
                    populateBrickWave()
                }

                val tIter = tickets.iterator()
                while (tIter.hasNext()) {
                    val tk = tIter.next()
                    tk.y += tk.vy * dt
                    if (hypot(tk.x - paddleX, tk.y - 0.88f) < modifiers.ticketMagnetRadius) {
                        tk.x += (paddleX - tk.x) * 6.5f * dt
                        tk.y += (0.88f - tk.y) * 6.5f * dt
                    }
                    if (abs(tk.x - paddleX) <= paddleW * 0.62f && tk.y in 0.82f..0.95f) {
                        tIter.remove()
                        goldenTickets += 1
                        score += 80
                        onScoreDelta?.invoke(80)
                        onGoldenTicketCaught?.invoke()
                        fx.emitHit((paddleX - 0.5f) * 7.6f, 0.65f, (0.86f - 0.5f) * 11.2f, GlColor.Gold, "+1 TICKET!", CollectibleTokenGold, paddleX, 0.76f, shake = 0.14f, count = 12, bigPopup = true)
                        N64SoundEngine.playGoldenTicketCatch()
                    } else if (tk.y > 1.02f) {
                        tIter.remove()
                    }
                }
                syncSnapshot()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "BALLS: $reservesLeft (${activeBallCount}x)",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaNorm = (dragAmount.x / size.width.coerceAtLeast(1)) * (if (mirrorFlip) -1f else 1f)
                        paddleX = (paddleX + deltaNorm).coerceIn(paddleW * 0.5f, 1f - paddleW * 0.5f)
                        balls.forEach { b ->
                            if (b.stuckOffset != null) {
                                b.stuckOffset = null
                                b.vx = deltaNorm * 14f + 0.25f
                                b.vy = -0.66f
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val normX = (offset.x / size.width.coerceAtLeast(1)).let { if (mirrorFlip) 1f - it else it }
                        paddleX = normX.coerceIn(paddleW * 0.5f, 1f - paddleW * 0.5f)
                        balls.forEach { b ->
                            if (b.stuckOffset != null) { b.stuckOffset = null; b.vy = -0.68f }
                        }
                    }
                }
        ) {
            // LIVE OPENGL ES 2.0 3D CHOMP-BRICK ARENA!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val boardW = 7.6f
                val boardH = 11.2f
                fun toWx(nx: Float) = (nx - 0.5f) * boardW
                fun toWz(ny: Float) = (ny - 0.5f) * boardH
                val (sx, sy) = fx.shakeOffset(t)

                ctx.beginFrame(
                    clearColor = GlColor(0.06f, 0.03f, 0.16f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = sx,
                    eyeY = 12.2f + sy,
                    eyeZ = 7.8f,
                    centerX = sx * 0.6f,
                    centerY = sy * 0.4f,
                    centerZ = 0.6f,
                    fogColor = GlColor(0.11f, 0.05f, 0.24f),
                    fogStart = 12f,
                    fogEnd = 30f
                )

                // Recessed 3D arcade table floor + painted brick castle back wall + glowing rails
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(boardW + 0.6f, 0.5f, boardH + 0.8f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.12f, 0.07f, 0.28f), GlColor.Magenta, 0.35f, N64Pattern.MALL_CARPET)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.42f, -(boardH * 0.5f + 0.45f))
                ctx.scale(boardW + 1.2f, 1.3f, 0.45f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.55f, 0.22f, 0.36f), GlColor.Gold, 0.4f, N64Pattern.BRICK_WALL)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.6f, -(boardH * 0.5f + 0.3f))
                ctx.scale(boardW * 0.56f, 2.2f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Gold, GlColor.Cream, 0.85f, N64Pattern.METALLIC)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (boardW * 0.5f + 0.22f), 0.15f, 0f)
                    ctx.scale(0.32f, 0.55f, boardH + 0.8f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Cyan, GlColor.Gold, 0.85f, N64Pattern.NEON_CRT)
                    ctx.pop()
                }

                // Sculpted 3D Monster Bricks, TNT Barrels & Multiball Pods + soft contact shadows
                snap.bricks.forEach { b ->
                    val bx = toWx(b.x); val bz = toWz(b.y)
                    ctx.drawContactShadow(bx, -0.08f, bz, b.w * boardW * 0.56f, b.h * boardH * 0.56f, 0.46f)
                    ctx.push()
                    ctx.translate(bx, 0.26f, bz)
                    ctx.scale(b.w * boardW * 0.54f, 0.58f, b.h * boardH * 0.72f)
                    N64CharacterRigs.draw3DMonsterBrick(ctx, b.kind.rigCode, t + b.x * 3f, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // 3D Mushroom Pinball Bumpers
                snap.bumpers.forEach { bmp ->
                    val bx = toWx(bmp.x); val bz = toWz(bmp.y)
                    ctx.drawContactShadow(bx, -0.08f, bz, 0.65f, 0.65f, 0.55f)
                    ctx.push()
                    ctx.translate(bx, 0.12f, bz)
                    ctx.scale(0.65f)
                    N64CharacterRigs.draw3DMushroomBumper(ctx, GlColor.Magenta, flash = abs(sin(t * 4f)) * 0.2f, timeSec = t)
                    ctx.pop()
                }

                // 3D Paddle Lasers
                snap.lasers.forEach { l ->
                    ctx.push()
                    ctx.translate(toWx(l.x), 0.28f, toWz(l.y))
                    ctx.scale(0.12f, 0.12f, 0.55f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Cyan, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.45f)
                    ctx.pop()
                }

                // Fluttering 3D Winged Golden Tickets
                snap.tickets.forEach { tk ->
                    val tx = toWx(tk.x); val tz = toWz(tk.y)
                    ctx.drawContactShadow(tx, -0.08f, tz, 0.42f, 0.42f, 0.42f)
                    ctx.push()
                    ctx.translate(tx, 0.42f, tz)
                    ctx.scale(0.66f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t + tk.x * 4f, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Chunky 3D Hover Paddle with Googly Eyes & Contact Shadow
                val pwWorld = snap.paddleW * boardW
                val px = toWx(snap.paddleX); val pz = toWz(0.88f)
                ctx.drawContactShadow(px, -0.08f, pz, pwWorld * 0.58f, 0.42f, 0.58f)
                ctx.push()
                ctx.translate(px, 0.26f, pz)
                ctx.push()
                ctx.scale(pwWorld, 0.34f, 0.48f)
                ctx.drawMesh(ctx.meshes.box, if (snap.shielded) GlColor.VictoryGreen else GlColor.Cyan, GlColor.Gold, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.24f, 0.10f)
                ctx.rotate(-35f, 1f, 0f, 0f)
                N64CharacterRigs.drawGooglyEyes3D(ctx, spacing = 0.45f * tuning.googlyEyeScale, radius = 0.17f * tuning.googlyEyeScale, mood = EyeMood.HAPPY)
                ctx.pop()
                ctx.pop()

                // Gleaming Metallic 3D Plasma Balls + Contact Shadows
                snap.balls.forEach { ball ->
                    val bx = toWx(ball.x); val bz = toWz(ball.y)
                    ctx.drawContactShadow(bx, -0.08f, bz, 0.28f, 0.28f, 0.52f)
                    ctx.push()
                    ctx.translate(bx, 0.28f, bz)
                    ctx.scale(0.24f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.White, 1.0f, N64Pattern.METALLIC, emissive = 0.25f)
                    ctx.pop()
                }

                // 3D Sparks, Confetti & Impact Rings!
                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            // Optional Blackout Mutator & Debug Hitbox Wireframe Overlay
            if (mutator == EliteMutator.BLACKOUT_SPOTLIGHT || tuning.showHitboxes) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (tuning.showHitboxes) {
                        snap.bricks.forEach { b ->
                            val bwPx = b.w * size.width
                            val bhPx = b.h * size.height
                            drawRect(WitchGlitchLime, Offset(b.x * size.width - bwPx * 0.5f, b.y * size.height - bhPx * 0.5f), Size(bwPx, bhPx), style = Stroke(2f))
                        }
                    }
                    if (mutator == EliteMutator.BLACKOUT_SPOTLIGHT) {
                        val focusBall = snap.balls.firstOrNull()
                        val focus = if (focusBall != null) Offset(focusBall.x * size.width, focusBall.y * size.height)
                        else Offset(paddleX * size.width, size.height * 0.7f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color(0xDD05020E)),
                                center = focus,
                                radius = size.minDimension * 0.48f
                            )
                        )
                    }
                }
            }
        }
    }
}

private enum class BotKind(val rigCode: Int) {
    GREMLIN(0), HARDHAT_ARMORED(1), DECOY_BOMB(2), GOLDEN_COURIER(3)
}

private data class HoleOccupant(val kind: BotKind, var hp: Int, var remainingSec: Float, val maxSec: Float)

private class WhackRenderSnapshot {
    @Volatile var holes: List<HoleOccupant?> = List(9) { null }
}

/**
 * 2. WHACK-A-GREMLIN GRID (Real-Time OpenGL ES 2.0 3D Edition!)
 */
@Composable
fun WhackABotGame(
    tuning: GameTuningConfig,
    modifiers: ComputedSynergyModifiers,
    zoneDifficulty: Int,
    mutator: EliteMutator,
    targetScore: Int,
    isPaused: Boolean,
    isElite: Boolean = false,
    bossMode: Boolean = false,
    reversedControls: Boolean = false,
    bossShieldActive: Boolean = false,
    onScoreDelta: ((Int) -> Unit)? = null,
    onGoldenTicketCaught: (() -> Unit)? = null,
    onRoundComplete: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var score by remember { mutableIntStateOf(0) }
    var goldenTickets by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(1) }
    var comboDecayTimer by remember { mutableFloatStateOf(0f) }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges) }
    var timeLeft by remember { mutableFloatStateOf(tuning.whackRoundSeconds) }

    val holes = remember { Array<HoleOccupant?>(9) { null } }
    val snap = remember { WhackRenderSnapshot() }
    val fx = remember { N64FxController() }

    fun syncSnap() {
        snap.holes = holes.map { it?.copy() }
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var spawnTimer = 0.15f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val speedMult = tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.25f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                val dt = rawDt * speedMult

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                if (combo > 1) {
                    comboDecayTimer -= dt * tuning.whackComboDecayRate
                    if (comboDecayTimer <= 0f) combo = 1
                }

                for (i in 0 until 9) {
                    val occ = holes[i] ?: continue
                    occ.remainingSec -= dt
                    if (occ.remainingSec <= 0f) {
                        if (occ.kind != BotKind.DECOY_BOMB && combo > 1) combo = (combo - 1).coerceAtLeast(1)
                        holes[i] = null
                    }
                }

                spawnTimer -= dt * (1f + (zoneDifficulty - 1) * 0.12f)
                if (spawnTimer <= 0f) {
                    spawnTimer = tuning.whackSpawnInterval.coerceAtLeast(0.18f)
                    val emptyIndices = (0 until 9).filter { holes[it] == null }
                    if (emptyIndices.isNotEmpty()) {
                        val slot = emptyIndices.random()
                        val r = Random.nextFloat()
                        val armoredRatio = (tuning.whackArmoredRatio + if (isElite) 0.15f else 0f).coerceAtMost(0.55f)
                        val kind = when {
                            r < 0.13f + modifiers.ticketMagnetRadius * 0.15f -> BotKind.GOLDEN_COURIER
                            r < 0.13f + tuning.whackBombRatio -> BotKind.DECOY_BOMB
                            r < 0.13f + tuning.whackBombRatio + armoredRatio -> BotKind.HARDHAT_ARMORED
                            else -> BotKind.GREMLIN
                        }
                        val dur = (tuning.whackPopupDuration * (1f + modifiers.gripAndTimingBonus * 0.45f)).coerceAtLeast(0.45f)
                        holes[slot] = HoleOccupant(kind, if (kind == BotKind.HARDHAT_ARMORED) 2 else 1, dur, dur)
                    }
                }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "COMBO: ${combo}x",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(reversedControls, mutator) {
                    detectTapGestures { tap ->
                        val colRaw = ((tap.x / size.width.coerceAtLeast(1)) * 3f).toInt().coerceIn(0, 2)
                        val col = if (reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT) 2 - colRaw else colRaw
                        val row = ((tap.y / size.height.coerceAtLeast(1)) * 3f).toInt().coerceIn(0, 2)
                        val idx = row * 3 + col
                        val occ = holes[idx] ?: return@detectTapGestures

                        val hx = (col - 1) * 2.25f
                        val hz = (row - 1) * 2.35f
                        val scrX = (col + 0.5f) / 3f
                        val scrY = (row + 0.42f) / 3f

                        if (occ.kind == BotKind.DECOY_BOMB) {
                            holes[idx] = null
                            if (shieldsLeft > 0 || tuning.godMode) {
                                if (!tuning.godMode) shieldsLeft -= 1
                                fx.emitHit(hx, 0.8f, hz, GlColor.Cyan, "SHIELDED!", KazooElectricCyan, scrX, scrY, shake = 0.14f)
                                N64SoundEngine.playPaddleBounce()
                            } else {
                                combo = 1
                                score = (score - 90).coerceAtLeast(0)
                                fx.emitExplosion(hx, 0.85f, hz, "BOOM! -90", Color(0xFFFF4B4B), scrX, scrY)
                                N64SoundEngine.playBombHiss()
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            syncSnap()
                            return@detectTapGestures
                        }

                        if (bossShieldActive && Random.nextFloat() < 0.28f) {
                            fx.emitHit(hx, 0.8f, hz, GlColor.Chrome, "ARMORED!", KazooElectricCyan, scrX, scrY, shake = 0.09f)
                            N64SoundEngine.playPaddleBounce()
                            return@detectTapGestures
                        }

                        occ.hp -= 1
                        if (occ.hp <= 0) {
                            val basePts = when (occ.kind) {
                                BotKind.GOLDEN_COURIER -> 140
                                BotKind.HARDHAT_ARMORED -> 125
                                else -> 65
                            }
                            val gained = basePts * combo.coerceAtMost(5)
                            score += gained
                            onScoreDelta?.invoke(gained)
                            combo = (combo + 1).coerceAtMost(5)
                            comboDecayTimer = 1.65f + modifiers.gripAndTimingBonus
                            if (occ.kind == BotKind.GOLDEN_COURIER) {
                                goldenTickets += 1
                                onGoldenTicketCaught?.invoke()
                                fx.emitJackpotConfetti(hx, 1.0f, hz, "+$gained +TICKET!!", scrX, scrY)
                                N64SoundEngine.playGoldenTicketCatch()
                            } else {
                                fx.emitHit(
                                    hx, 0.9f, hz,
                                    color = if (occ.kind == BotKind.HARDHAT_ARMORED) GlColor.Cyan else GlColor.Gold,
                                    popupText = "BONK +$gained (${combo}x)",
                                    popupColor = if (combo >= 4) CollectibleTokenGold else JiggyVictoryGreen,
                                    screenNx = scrX, screenNy = scrY,
                                    shake = 0.14f, count = 11, bigPopup = combo >= 4
                                )
                                N64SoundEngine.playBotWhack()
                            }
                            holes[idx] = null
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            score += 35
                            onScoreDelta?.invoke(35)
                            fx.emitHit(hx, 0.95f, hz, GlColor.Gold, "CLANG! +35", KazooElectricCyan, scrX, scrY, shake = 0.10f, count = 7)
                            N64SoundEngine.playPaddleBounce()
                        }
                        syncSnap()
                    }
                }
        ) {
            // LIVE OPENGL ES 2.0 3D CARNIVAL PIPE-GRID DECK!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (sx, sy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.09f, 0.04f, 0.19f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 44f,
                    eyeX = sx,
                    eyeY = 9.2f + sy,
                    eyeZ = 7.4f,
                    centerX = sx * 0.55f,
                    centerY = 0.2f + sy * 0.45f,
                    centerZ = 0.3f,
                    fogColor = GlColor(0.14f, 0.06f, 0.24f),
                    fogStart = 11f,
                    fogEnd = 27f
                )

                // Beveled wooden/purple 3D whack deck + striped carnival marquee back wall
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(7.6f, 0.55f, 7.8f)
                ctx.drawMesh(ctx.meshes.box, GlColor.CabinetPlum, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.75f, -4.15f)
                ctx.scale(7.8f, 2.2f, 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.95f, 0.90f, 0.98f), GlColor.Gold, 0.5f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.8f, -3.9f)
                ctx.scale(4.1f, 2.3f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                ctx.pop()

                val curHoles = snap.holes
                for (r in 0..2) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val hx = (c - 1) * 2.25f
                        val hz = (r - 1) * 2.35f

                        // Metallic 3D pipe hole collar + soft shadow ring
                        ctx.drawContactShadow(hx, -0.06f, hz, 1.08f, 1.08f, 0.54f)
                        ctx.push()
                        ctx.translate(hx, 0.04f, hz)
                        ctx.scale(0.95f, 0.30f, 0.95f)
                        ctx.drawMesh(ctx.meshes.thickTorus, GlColor.Cyan, GlColor.Gold, 0.9f, N64Pattern.METALLIC)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(hx, -0.02f, hz)
                        ctx.scale(0.75f, 0.12f, 0.75f)
                        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Charcoal, GlColor.Charcoal, 0.1f)
                        ctx.pop()

                        val occ = curHoles.getOrNull(idx)
                        if (occ != null) {
                            val pop = sin((1f - (occ.remainingSec / occ.maxSec).coerceIn(0f, 1f)) * 3.1415f).coerceAtLeast(0.35f)
                            ctx.push()
                            ctx.translate(hx, 0.15f + pop * 0.75f, hz)
                            ctx.scale(0.92f)
                            N64CharacterRigs.draw3DGremlinTarget(
                                ctx = ctx,
                                kind = occ.kind.rigCode,
                                hp = occ.hp,
                                timeSec = t + idx,
                                eyeScale = tuning.googlyEyeScale
                            )
                            ctx.pop()
                        }
                    }
                }

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            if (tuning.showHitboxes) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = size.width / 3f
                    val cellH = size.height / 3f
                    for (r in 0..2) for (c in 0..2) {
                        drawRect(WitchGlitchLime, Offset(c * cellW + 4f, r * cellH + 4f), Size(cellW - 8f, cellH - 8f), style = Stroke(2f))
                    }
                }
            }
        }
    }
}

@Composable
fun MiniGameHudBar(
    leftLabel: String,
    midLabel: String,
    rightLabel: String,
    progress: Float
) {
    var pulseToggle by remember { mutableIntStateOf(0) }
    LaunchedEffect(leftLabel) { pulseToggle += 1 }
    val scoreScale by animateFloatAsState(
        targetValue = if (pulseToggle % 2 == 0) 1.0f else 1.055f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "hudScorePulse"
    )
    val clampedProgress = progress.coerceIn(0f, 1f)
    val barColor = if (clampedProgress >= 1f) CollectibleTokenGold else JiggyVictoryGreen

    Surface(
        color = N64CabinetPlum,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        border = BorderStroke(1.5.dp, CollectibleTokenGold.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF422274), N64CabinetPlum, Color(0xFF1A0C36))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        shadow = Shadow(Color(0xCC0D0520), Offset(2f, 2f), 2f)
                    ),
                    color = CollectibleTokenGold,
                    modifier = Modifier.graphicsLayer {
                        scaleX = scoreScale
                        scaleY = scoreScale
                    }
                )
                Text(
                    text = midLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        shadow = Shadow(Color(0xCC0D0520), Offset(2f, 2f), 2f)
                    ),
                    color = KazooElectricCyan
                )
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        shadow = Shadow(Color(0xCC0D0520), Offset(2f, 2f), 2f)
                    ),
                    color = WarmPaperCream
                )
            }
            LinearProgressIndicator(
                progress = { clampedProgress },
                color = barColor,
                trackColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
