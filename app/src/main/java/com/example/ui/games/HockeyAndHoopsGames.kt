package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.KazooElectricCyan
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private class HockeyRenderSnapshot {
    @Volatile var playerX: Float = 0.5f
    @Volatile var playerY: Float = 0.80f
    @Volatile var aiX: Float = 0.5f
    @Volatile var aiY: Float = 0.16f
    @Volatile var puckX: Float = 0.5f
    @Volatile var puckY: Float = 0.5f
    @Volatile var ticketX: Float = 0.35f
    @Volatile var ticketY: Float = 0.48f
    @Volatile var ticketActive: Boolean = true
}

/**
 * 9. TURBO-PUCK AIR HOCKEY (Real-Time OpenGL ES 2.0 3D Neon Rink vs Cheeky Googly AI!)
 */
@Composable
fun AirHockeyGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.hockeyRoundSeconds) }
    var goalsScored by remember { mutableIntStateOf(0) }
    var bannerText by remember { mutableStateOf("SMASH THE PUCK PAST THE AI!") }

    var playerX by remember { mutableFloatStateOf(0.5f) }
    var playerY by remember { mutableFloatStateOf(0.80f) }
    var playerVx by remember { mutableFloatStateOf(0f) }
    var playerVy by remember { mutableFloatStateOf(0f) }
    var aiX by remember { mutableFloatStateOf(0.5f) }
    var aiY by remember { mutableFloatStateOf(0.15f) }
    var puckX by remember { mutableFloatStateOf(0.5f) }
    var puckY by remember { mutableFloatStateOf(0.52f) }
    var puckVx by remember { mutableFloatStateOf(0.32f) }
    var puckVy by remember { mutableFloatStateOf(0.45f) }
    var ticketX by remember { mutableFloatStateOf(0.32f) }
    var ticketY by remember { mutableFloatStateOf(0.48f) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val snap = remember { HockeyRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT
    val playerRadius = (0.088f * modifiers.paddleAndReachScale).coerceIn(0.07f, 0.14f)

    fun syncSnap() {
        snap.playerX = playerX; snap.playerY = playerY
        snap.aiX = aiX; snap.aiY = aiY
        snap.puckX = puckX; snap.puckY = puckY
        snap.ticketX = ticketX; snap.ticketY = ticketY
        snap.ticketActive = ticketActive == 1
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var ticketRespawn = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.25f else 1f) *
                    (if (modifiers.slowMoActive) 0.75f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                // Cheeky AI Goalie tracks puck X with skill scaling
                val aiSpeed = (0.58f + (zoneDifficulty - 1) * 0.12f + if (isElite) 0.16f else 0f) * tuning.hockeyAiSkill
                val desiredAiX = if (puckY < 0.58f) puckX.coerceIn(0.16f, 0.84f) else 0.5f
                val dxAi = desiredAiX - aiX
                aiX += dxAi.coerceIn(-aiSpeed * dt, aiSpeed * dt)
                aiY = if (puckY < 0.42f) (aiY + (0.20f - aiY) * 4f * dt) else (aiY + (0.14f - aiY) * 4f * dt)

                // Move puck
                val pSpeed = tuning.hockeyPuckSpeed
                puckX += puckVx * pSpeed * dt
                puckY += puckVy * pSpeed * dt
                puckVx *= 0.996f
                puckVy *= 0.996f
                playerVx *= 0.85f
                playerVy *= 0.85f

                // Wall bounces
                if (puckX < 0.07f) { puckX = 0.07f; puckVx = abs(puckVx); N64SoundEngine.playPaddleBounce() }
                if (puckX > 0.93f) { puckX = 0.93f; puckVx = -abs(puckVx); N64SoundEngine.playPaddleBounce() }

                // Top goal (AI's net: X in 0.28..0.72)
                if (puckY < 0.06f) {
                    if (puckX in 0.28f..0.72f) {
                        goalsScored += 1
                        val pts = 260
                        score += pts
                        onScoreDelta?.invoke(pts)
                        bannerText = "GOOOAAAL!! +$pts PTS!"
                        fx.emitJackpotConfetti((puckX - 0.5f) * 7.2f, 0.8f, -5.6f, "GOOOAAAL +$pts!!", 0.5f, 0.24f)
                        N64SoundEngine.playJackpotFanfare()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        puckX = 0.5f; puckY = 0.56f; puckVx = (Random.nextFloat() - 0.5f) * 0.5f; puckVy = 0.45f
                    } else {
                        puckY = 0.06f; puckVy = abs(puckVy); N64SoundEngine.playPaddleBounce()
                    }
                }
                // Bottom goal (Player's net)
                if (puckY > 0.94f) {
                    if (puckX in 0.28f..0.72f) {
                        if (!tuning.godMode) score = (score - 45).coerceAtLeast(0)
                        bannerText = "AI SCORED! SMASH BACK!"
                        fx.emitExplosion(0f, 0.6f, 5.4f, "AI GOAL! -45", Color(0xFFFF4D4D), 0.5f, 0.72f)
                        N64SoundEngine.playBombHiss()
                        puckX = 0.5f; puckY = 0.45f; puckVx = (Random.nextFloat() - 0.5f) * 0.5f; puckVy = -0.45f
                    } else {
                        puckY = 0.94f; puckVy = -abs(puckVy); N64SoundEngine.playPaddleBounce()
                    }
                }

                // Player Mallet collision
                val pdx = puckX - playerX
                val pdy = puckY - playerY
                val pdist = hypot(pdx, pdy)
                if (pdist < playerRadius + 0.048f && pdist > 0.001f) {
                    val nx = pdx / pdist; val ny = pdy / pdist
                    val power = (0.95f + hypot(playerVx, playerVy) * 0.45f).coerceIn(0.9f, 1.65f)
                    puckVx = nx * power + playerVx * 0.25f
                    puckVy = ny * power + playerVy * 0.25f
                    puckX = playerX + nx * (playerRadius + 0.055f)
                    puckY = playerY + ny * (playerRadius + 0.055f)
                    score += 30
                    onScoreDelta?.invoke(30)
                    fx.emitHit((puckX - 0.5f) * 7.2f, 0.4f, (puckY - 0.5f) * 12.2f, GlColor.Cyan, "+30 SLAP!", KazooElectricCyan, puckX, puckY, shake = 0.13f, count = 9)
                    N64SoundEngine.playSkeePocket()
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                // AI Mallet collision
                val adx = puckX - aiX
                val ady = puckY - aiY
                val adist = hypot(adx, ady)
                if (adist < 0.125f && adist > 0.001f) {
                    val nx = adx / adist; val ny = ady / adist
                    puckVx = nx * 0.92f
                    puckVy = abs(ny * 0.95f).coerceAtLeast(0.55f)
                    puckX = aiX + nx * 0.135f
                    puckY = aiY + ny * 0.135f
                    fx.emitHit((puckX - 0.5f) * 7.2f, 0.4f, (puckY - 0.5f) * 12.2f, GlColor.BombRed, null, CollectibleTokenGold, puckX, puckY, shake = 0.08f, count = 6)
                    N64SoundEngine.playPaddleBounce()
                }

                // Floating Golden Ticket
                if (ticketActive == 1 && hypot(puckX - ticketX, puckY - ticketY) < 0.10f + modifiers.ticketMagnetRadius * 0.25f) {
                    ticketActive = 0; ticketRespawn = 3.5f
                    goldenTickets += 1; score += 110; onScoreDelta?.invoke(110); onGoldenTicketCaught?.invoke()
                    fx.emitJackpotConfetti((ticketX - 0.5f) * 7.2f, 0.8f, (ticketY - 0.5f) * 12.2f, "+1 TICKET!", ticketX, ticketY)
                    N64SoundEngine.playGoldenTicketCatch()
                } else if (ticketActive == 0) {
                    ticketRespawn -= dt
                    if (ticketRespawn <= 0f) {
                        ticketActive = 1
                        ticketX = Random.nextDouble(0.22, 0.78).toFloat()
                        ticketY = Random.nextDouble(0.32, 0.66).toFloat()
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
                midLabel = "GOALS: $goalsScored",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val dx = (drag.x / size.width.coerceAtLeast(1)) * (if (mirrorFlip) -1f else 1f)
                        val dy = drag.y / size.height.coerceAtLeast(1)
                        playerX = (playerX + dx).coerceIn(0.10f, 0.90f)
                        playerY = (playerY + dy).coerceIn(0.54f, 0.90f)
                        playerVx = dx * 18f
                        playerVy = dy * 18f
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val rinkW = 7.2f
                val rinkL = 12.2f
                fun toWx(nx: Float) = (nx - 0.5f) * rinkW
                fun toWz(ny: Float) = (ny - 0.5f) * rinkL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.04f, 0.04f, 0.14f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 11.4f + shy,
                    eyeZ = 8.4f,
                    centerX = shx * 0.5f,
                    centerY = shy * 0.4f,
                    centerZ = 0.4f,
                    fogColor = GlColor(0.07f, 0.08f, 0.24f),
                    fogStart = 12f,
                    fogEnd = 30f
                )

                // Ice Rink Floor + Center Neon Ring + Arena Arch + Side Bumpers + Goal Gates
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(rinkW + 0.4f, 0.5f, rinkL + 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.11f, 0.15f, 0.34f), GlColor.Cyan, 0.6f, N64Pattern.CHECKER_TILE)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.8f, -6.2f)
                ctx.scale(rinkW * 0.56f, 2.5f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Cyan, GlColor.White, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.drawLightBeam(0f, 2.8f, -4.5f, radius = 2.0f, height = 6.0f, tiltDeg = 0f, color = GlColor(0.32f, 0.88f, 1.0f, 0.10f))
                ctx.push()
                ctx.translate(0f, -0.05f, 0f)
                ctx.scale(1.65f, 0.10f, 1.65f)
                ctx.drawMesh(ctx.meshes.torus, GlColor.Magenta, GlColor.Cyan, 1.0f, N64Pattern.NEON_CRT, emissive = 0.32f)
                ctx.pop()
                // AI Top Goal Frame
                ctx.push()
                ctx.translate(0f, 0.14f, toWz(0.04f))
                ctx.scale(3.1f, 0.32f, 0.25f)
                ctx.drawMesh(ctx.meshes.box, GlColor.VictoryGreen, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.35f)
                ctx.pop()
                // Side Rails
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (rinkW * 0.5f + 0.18f), 0.15f, 0f)
                    ctx.scale(0.30f, 0.52f, rinkL + 0.4f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Cyan, GlColor.Magenta, 0.9f, N64Pattern.NEON_CRT)
                    ctx.pop()
                }

                // Floating Golden Ticket + Contact Shadow
                if (snap.ticketActive) {
                    val tx = toWx(snap.ticketX); val tz = toWz(snap.ticketY)
                    ctx.drawContactShadow(tx, -0.07f, tz, 0.46f, 0.46f, 0.42f)
                    ctx.push()
                    ctx.translate(tx, 0.48f, tz)
                    ctx.scale(0.68f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Cheeky Googly-Eyed 3D AI Striker Mallet + Contact Shadow
                val ax = toWx(snap.aiX); val az = toWz(snap.aiY)
                ctx.drawContactShadow(ax, -0.07f, az, 0.72f, 0.72f, 0.55f)
                ctx.push()
                ctx.translate(ax, 0.16f, az)
                ctx.scale(0.92f)
                N64CharacterRigs.draw3DHockeyMallet(ctx, GlColor.BombRed, isAi = true, eyeScale = tuning.googlyEyeScale)
                ctx.pop()

                // Player Cyan 3D Striker Mallet + Contact Shadow
                val px = toWx(snap.playerX); val pz = toWz(snap.playerY)
                val pScale = 0.96f * modifiers.paddleAndReachScale.coerceAtMost(1.35f)
                ctx.drawContactShadow(px, -0.07f, pz, 0.74f * pScale, 0.74f * pScale, 0.56f)
                ctx.push()
                ctx.translate(px, 0.16f, pz)
                ctx.scale(pScale)
                N64CharacterRigs.draw3DHockeyMallet(ctx, GlColor.Cyan, isAi = false, eyeScale = tuning.googlyEyeScale)
                ctx.pop()

                // Glowing Gold 3D Puck + Contact Shadow
                val pkx = toWx(snap.puckX); val pkz = toWz(snap.puckY)
                ctx.drawContactShadow(pkx, -0.07f, pkz, 0.50f, 0.50f, 0.58f)
                ctx.push()
                ctx.translate(pkx, 0.12f, pkz)
                ctx.scale(0.46f, 0.16f, 0.46f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Gold, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.42f)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = bannerText,
                style = MaterialTheme.typography.titleMedium,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
            )
        }
    }
}

private class HoopsRenderSnapshot {
    @Volatile var hoopX: Float = 0.5f
    @Volatile var ballX: Float = 0.5f
    @Volatile var ballY: Float = 0.86f
    @Volatile var ballHeight: Float = 0f
    @Volatile var inFlight: Boolean = false
    @Volatile var onFire: Boolean = false
    @Volatile var ticketX: Float = 0.5f
    @Volatile var ticketActive: Boolean = true
}

/**
 * 10. HOOPS-HOOPSTER 64 (Real-Time OpenGL ES 2.0 3D Arcade Basketball Shootout!)
 * Swipe UP to launch parabolic 3D basketball shots into the moving backboard & rim!
 */
@Composable
fun BasketballHoopsGame(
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
    var streak by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableFloatStateOf(tuning.hoopsRoundSeconds) }
    var shotBanner by remember { mutableStateOf("SWIPE UP TO SHOOT!") }

    var hoopX by remember { mutableFloatStateOf(0.5f) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.86f) }
    var ballZ by remember { mutableFloatStateOf(0f) } // vertical height arc 0..3.5
    var ballVx by remember { mutableFloatStateOf(0f) }
    var ballVy by remember { mutableFloatStateOf(0f) }
    var ballVz by remember { mutableFloatStateOf(0f) }
    var inFlight by remember { mutableIntStateOf(0) }
    var ticketX by remember { mutableFloatStateOf(0.5f) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val snap = remember { HoopsRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT
    val rimRadius = (0.125f * tuning.hoopsRimRadiusScale * modifiers.paddleAndReachScale).coerceIn(0.085f, 0.24f)

    fun syncSnap() {
        snap.hoopX = hoopX
        snap.ballX = ballX; snap.ballY = ballY; snap.ballHeight = ballZ
        snap.inFlight = inFlight == 1
        snap.onFire = streak >= 3
        snap.ticketX = ticketX
        snap.ticketActive = ticketActive == 1
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var clock = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                clock += dt

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                // Backboard slides in Zone 2+, Elite, or after 2 swishes!
                val moveAmp = if (zoneDifficulty >= 2 || isElite || streak >= 2) 0.26f else 0.10f
                val moveSpd = (1.35f + (zoneDifficulty - 1) * 0.35f + if (isElite) 0.4f else 0f) * tuning.hoopsBackboardSpeed
                hoopX = 0.5f + sin(clock * moveSpd) * moveAmp
                ticketX = (hoopX + sin(clock * 2.1f) * 0.16f).coerceIn(0.22f, 0.78f)

                if (inFlight == 1) {
                    ballX += ballVx * dt
                    ballY += ballVy * dt
                    ballZ += ballVz * dt
                    ballVz -= 7.8f * dt // gravity on vertical arc

                    // Check rim crossing around Y = 0.20..0.28 while descending!
                    if (ballY <= 0.26f && ballVz < 0f) {
                        val distRim = abs(ballX - hoopX)
                        val hxW = (hoopX - 0.5f) * 7.4f
                        val hzW = (0.20f - 0.5f) * 12.6f
                        if (distRim <= rimRadius && !(bossShieldActive && Random.nextFloat() < 0.25f)) {
                            streak += 1
                            val mult = if (streak >= 3) 2 else 1
                            val isSwish = distRim <= rimRadius * 0.5f
                            val pts = (if (isSwish) 190 else 130) * mult
                            score += pts
                            onScoreDelta?.invoke(pts)
                            shotBanner = if (streak >= 3) "ON FIRE ${streak}x SWISH!! +$pts" else if (isSwish) "NOTHING BUT NET! +$pts" else "BANK BUCKET! +$pts"
                            if (ticketActive == 1 && abs(ballX - ticketX) <= rimRadius * 1.45f) {
                                ticketActive = 0
                                goldenTickets += 1
                                score += 90
                                onScoreDelta?.invoke(90)
                                onGoldenTicketCaught?.invoke()
                                fx.emitJackpotConfetti(hxW, 2.5f, hzW, "SWISH +1 TICKET!!", hoopX, 0.30f)
                                N64SoundEngine.playGoldenTicketCatch()
                            } else {
                                if (isSwish || streak >= 3) {
                                    fx.emitJackpotConfetti(hxW, 2.4f, hzW, if (streak >= 3) "ON FIRE +$pts!!" else "SWISH +$pts!!", hoopX, 0.32f)
                                    N64SoundEngine.playJackpotFanfare()
                                } else {
                                    fx.emitHit(hxW, 2.4f, hzW, GlColor.Orange, "BUCKET +$pts!", CollectibleTokenGold, hoopX, 0.32f, shake = 0.14f, count = 12)
                                    N64SoundEngine.playSkeePocket()
                                }
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else {
                            streak = 0
                            shotBanner = "CLANG! OFF THE IRON!"
                            fx.emitHit(hxW, 2.4f, hzW, GlColor.Chrome, "CLANG!", Color(0xFFFF6D5A), hoopX, 0.34f, shake = 0.12f, count = 6)
                            N64SoundEngine.playPaddleBounce()
                        }
                        inFlight = 0
                        ballX = 0.5f; ballY = 0.86f; ballZ = 0f
                        if (Random.nextFloat() < 0.45f) ticketActive = 1
                    } else if (ballY < 0.05f || ballZ < -0.5f) {
                        streak = 0
                        shotBanner = "AIRBALL! SWIPE HARDER!"
                        inFlight = 0
                        ballX = 0.5f; ballY = 0.86f; ballZ = 0f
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
                midLabel = if (streak >= 3) "ON FIRE ${streak}x!" else "STREAK: $streak",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip) {
                    var dx = 0f; var dy = 0f
                    detectDragGestures(
                        onDragStart = { offset ->
                            dx = 0f; dy = 0f
                            if (inFlight == 0) ballX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.22f, 0.78f)
                        },
                        onDrag = { change, drag -> change.consume(); dx += drag.x; dy += drag.y },
                        onDragEnd = {
                            if (inFlight == 0 && dy < -28f) {
                                val aimX = (dx / size.width.coerceAtLeast(1)) * (if (mirrorFlip) -1f else 1f)
                                val power = (-dy / size.height.coerceAtLeast(1)).coerceIn(0.25f, 0.95f)
                                ballVx = aimX * 0.95f
                                ballVy = -(0.72f + power * 0.48f)
                                ballVz = 3.4f + power * 1.4f
                                inFlight = 1
                                N64SoundEngine.playClawGrab()
                            }
                        }
                    )
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val courtW = 7.4f
                val courtL = 12.6f
                fun toWx(nx: Float) = (nx - 0.5f) * courtW
                fun toWz(ny: Float) = (ny - 0.5f) * courtL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.08f, 0.04f, 0.16f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 48f,
                    eyeX = shx,
                    eyeY = 3.2f + shy,
                    eyeZ = 10.6f,
                    centerX = shx * 0.5f,
                    centerY = 1.6f + shy * 0.4f,
                    centerZ = -2.2f,
                    fogColor = GlColor(0.14f, 0.07f, 0.24f),
                    fogStart = 12f,
                    fogEnd = 30f
                )

                // Arcade Court Wood Floor + Carnival Arena Backdrop + Overhead Hoop Spotlight
                ctx.push()
                ctx.translate(0f, -0.4f, 0f)
                ctx.scale(courtW + 1.0f, 0.5f, courtL + 1.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.4f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 3.0f, -6.4f)
                ctx.scale(courtW + 2.4f, 7.2f, 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.92f, 0.80f, 0.88f), GlColor.Gold, 0.4f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 1.0f, -3.5f)
                ctx.scale(courtW * 0.58f, 4.0f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                ctx.pop()

                // Moving 3D Backboard + Orange Rim Torus + White Net Cone!
                val hx = toWx(snap.hoopX)
                val hz = toWz(0.20f)
                ctx.drawLightBeam(hx, 3.8f, hz + 0.1f, radius = 1.8f, height = 5.5f, tiltDeg = 0f, color = if (snap.onFire) GlColor(1.0f, 0.72f, 0.22f, 0.16f) else GlColor.WarmSunbeam)
                ctx.push()
                ctx.translate(hx, 3.1f, hz - 0.65f)
                ctx.scale(2.8f, 1.9f, 0.20f)
                ctx.drawMesh(ctx.meshes.box, GlColor.GlassCyan, GlColor.Magenta, 0.9f, N64Pattern.NEON_CRT)
                ctx.pop()
                // Target square on backboard
                ctx.push()
                ctx.translate(hx, 2.75f, hz - 0.50f)
                ctx.scale(0.95f, 0.72f, 0.08f)
                ctx.drawMesh(ctx.meshes.box, GlColor.BombRed, GlColor.Gold, 0.9f)
                ctx.pop()
                // Thick Orange 3D Rim
                ctx.push()
                ctx.translate(hx, 2.35f, hz + 0.15f)
                ctx.scale(0.95f, 0.22f, 0.95f)
                ctx.drawMesh(ctx.meshes.thickTorus, if (snap.onFire) GlColor.Gold else GlColor.Orange, GlColor.Cream, 1.0f, emissive = if (snap.onFire) 0.45f else 0.1f)
                ctx.pop()
                // Stylized 3D Mesh Net Tapered Cylinder
                ctx.push()
                ctx.translate(hx, 1.80f, hz + 0.15f)
                ctx.rotate(180f, 1f, 0f, 0f)
                ctx.scale(0.75f, 0.95f, 0.75f)
                ctx.drawMesh(ctx.meshes.taperedCyl, GlColor.Cream, GlColor.Cyan, 0.4f, N64Pattern.CHECKER_TILE)
                ctx.pop()

                // Hovering Golden Ticket near Hoop
                if (snap.ticketActive) {
                    ctx.push()
                    ctx.translate(toWx(snap.ticketX), 2.95f, hz + 0.6f)
                    ctx.scale(0.62f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Dynamic Height-Scaled Floor Contact Shadow + Pebbled Leather 3D Basketball!
                val bx = toWx(snap.ballX)
                val bz = toWz(snap.ballY)
                val heightFrac = (snap.ballHeight / 3.8f).coerceIn(0f, 1f)
                ctx.drawContactShadow(bx, -0.12f, bz, 0.64f * (1f - heightFrac * 0.45f), 0.64f * (1f - heightFrac * 0.45f), 0.62f * (1f - heightFrac * 0.52f))
                ctx.push()
                ctx.translate(bx, 0.75f + snap.ballHeight, bz)
                if (snap.inFlight) ctx.rotate(-t * 420f, 1f, 0f, 0f)
                ctx.scale(0.54f)
                ctx.drawMesh(
                    ctx.meshes.sphere,
                    if (snap.onFire) GlColor.Gold else GlColor(1.0f, 0.95f, 0.90f),
                    GlColor.BombRed,
                    0.85f,
                    pattern = N64Pattern.BASKETBALL,
                    emissive = if (snap.onFire) 0.35f else 0.05f
                )
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = shotBanner,
                style = MaterialTheme.typography.headlineSmall,
                color = if (streak >= 3) CollectibleTokenGold else KazooElectricCyan,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
            )

            if (inFlight == 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bx = ballX * size.width
                    val by = size.height * 0.84f
                    drawLine(KazooElectricCyan.copy(alpha = 0.55f), Offset(bx, by), Offset(bx, by - size.height * 0.16f), strokeWidth = 5f)
                }
            }
        }
    }
}
