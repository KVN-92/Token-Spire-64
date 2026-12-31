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
import com.example.physics.FixedTimestepLoop
import com.example.physics.N64PhysicsSolvers
import com.example.physics.RigidBody3D
import com.example.physics.SwipeVelocityTracker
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
 * 9. TURBO-PUCK AIR HOCKEY (120Hz Rigid-Body Impulse Solver + Warm Rareware Rink!)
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

    val playerRadius = (0.086f * modifiers.paddleAndReachScale).coerceIn(0.07f, 0.135f)
    val physicsLoop = remember { FixedTimestepLoop() }
    val playerBody = remember { RigidBody3D(x = 0.5f, z = 0.80f, mass = 8.0f, radius = playerRadius, restitution = 0.96f) }
    val aiBody = remember { RigidBody3D(x = 0.5f, z = 0.15f, mass = 8.0f, radius = 0.080f, restitution = 0.92f) }
    val puckBody = remember { RigidBody3D(x = 0.5f, z = 0.52f, vx = 0.30f, vz = 0.44f, mass = 1.0f, radius = 0.046f, restitution = 0.94f) }

    var ticketX by remember { mutableFloatStateOf(0.32f) }
    var ticketY by remember { mutableFloatStateOf(0.48f) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val snap = remember { HockeyRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.playerX = playerBody.x; snap.playerY = playerBody.z
        snap.aiX = aiBody.x; snap.aiY = aiBody.z
        snap.puckX = puckBody.x; snap.puckY = puckBody.z
        snap.ticketX = ticketX; snap.ticketY = ticketY
        snap.ticketActive = ticketActive == 1
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var ticketRespawn = 0f
        var hitSoundCooldown = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                if (hitSoundCooldown > 0f) hitSoundCooldown = (hitSoundCooldown - rawDt).coerceAtLeast(0f)

                val scaledDt = rawDt * tuning.globalGameSpeed *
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

                playerBody.radius = playerRadius
                val pSpeed = tuning.hockeyPuckSpeed
                val aiSpeed = (0.62f + (zoneDifficulty - 1) * 0.12f + if (isElite) 0.16f else 0f) * tuning.hockeyAiSkill

                physicsLoop.advance(scaledDt) { dt ->
                    // AI Goalie mallet with real velocity for momentum transfer
                    val desiredAiX = if (puckBody.z < 0.60f) puckBody.x.coerceIn(0.16f, 0.84f) else 0.5f
                    val prevAiX = aiBody.x
                    val prevAiZ = aiBody.z
                    aiBody.x += (desiredAiX - aiBody.x).coerceIn(-aiSpeed * dt, aiSpeed * dt)
                    val targetAiZ = if (puckBody.z < 0.42f) 0.21f else 0.14f
                    aiBody.z += (targetAiZ - aiBody.z) * 4.5f * dt
                    aiBody.vx = (aiBody.x - prevAiX) / dt
                    aiBody.vz = (aiBody.z - prevAiZ) / dt

                    // Smooth kinetic air-cushion glide + speed cap
                    puckBody.x += puckBody.vx * pSpeed * dt
                    puckBody.z += puckBody.vz * pSpeed * dt
                    val iceDrag = (1f - 0.14f * dt).coerceIn(0.95f, 1f)
                    puckBody.vx *= iceDrag
                    puckBody.vz *= iceDrag
                    val maxSpd = 1.85f
                    val curSpd = puckBody.speedXZ
                    if (curSpd > maxSpd) {
                        puckBody.vx *= maxSpd / curSpd
                        puckBody.vz *= maxSpd / curSpd
                    }
                    playerBody.vx *= (1f - 8f * dt).coerceIn(0.75f, 1f)
                    playerBody.vz *= (1f - 8f * dt).coerceIn(0.75f, 1f)

                    // Side rail elastic bounces
                    if (puckBody.x < 0.07f) {
                        puckBody.x = 0.07f; puckBody.vx = abs(puckBody.vx) * 0.94f
                        if (hitSoundCooldown <= 0f) { hitSoundCooldown = 0.07f; N64SoundEngine.playPaddleBounce() }
                    }
                    if (puckBody.x > 0.93f) {
                        puckBody.x = 0.93f; puckBody.vx = -abs(puckBody.vx) * 0.94f
                        if (hitSoundCooldown <= 0f) { hitSoundCooldown = 0.07f; N64SoundEngine.playPaddleBounce() }
                    }

                    // Top goal (AI's net: X in 0.28..0.72)
                    if (puckBody.z < 0.06f) {
                        if (puckBody.x in 0.28f..0.72f) {
                            goalsScored += 1
                            val pts = 260
                            score += pts
                            onScoreDelta?.invoke(pts)
                            bannerText = "GOOOAAAL!! +$pts PTS!"
                            fx.emitJackpotConfetti((puckBody.x - 0.5f) * 7.2f, 0.8f, -5.6f, "GOOOAAAL +$pts!!", 0.5f, 0.24f)
                            N64SoundEngine.playJackpotFanfare()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            puckBody.x = 0.5f; puckBody.z = 0.56f; puckBody.vx = (Random.nextFloat() - 0.5f) * 0.45f; puckBody.vz = 0.44f
                        } else {
                            puckBody.z = 0.06f; puckBody.vz = abs(puckBody.vz) * 0.94f
                            if (hitSoundCooldown <= 0f) { hitSoundCooldown = 0.07f; N64SoundEngine.playPaddleBounce() }
                        }
                    }

                    // Bottom goal (Player's net)
                    if (puckBody.z > 0.94f) {
                        if (puckBody.x in 0.28f..0.72f) {
                            if (!tuning.godMode) score = (score - 45).coerceAtLeast(0)
                            bannerText = "AI SCORED! SMASH BACK!"
                            fx.emitExplosion(0f, 0.6f, 5.4f, "AI GOAL! -45", Color(0xFFFF4D4D), 0.5f, 0.72f)
                            N64SoundEngine.playBombHiss()
                            puckBody.x = 0.5f; puckBody.z = 0.45f; puckBody.vx = (Random.nextFloat() - 0.5f) * 0.45f; puckBody.vz = -0.44f
                        } else {
                            puckBody.z = 0.94f; puckBody.vz = -abs(puckBody.vz) * 0.94f
                            if (hitSoundCooldown <= 0f) { hitSoundCooldown = 0.07f; N64SoundEngine.playPaddleBounce() }
                        }
                    }

                    // Exact rigid-body impulse collision: Player Mallet <-> Puck!
                    if (N64PhysicsSolvers.solveCircleCircleImpulse(playerBody, puckBody, restitution = 1.04f)) {
                        // Ensure minimum crisp rebound feel even on gentle blocks
                        if (puckBody.speedXZ < 0.72f) {
                            val sp = puckBody.speedXZ.coerceAtLeast(0.01f)
                            puckBody.vx = puckBody.vx / sp * 0.78f
                            puckBody.vz = puckBody.vz / sp * 0.78f
                        }
                        if (hitSoundCooldown <= 0f) {
                            hitSoundCooldown = 0.10f
                            score += 30
                            onScoreDelta?.invoke(30)
                            fx.emitHit((puckBody.x - 0.5f) * 7.2f, 0.4f, (puckBody.z - 0.5f) * 12.2f, GlColor.Cyan, "+30 SLAP!", KazooElectricCyan, puckBody.x, puckBody.z, shake = 0.12f, count = 9)
                            N64SoundEngine.playSkeePocket()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }

                    // Exact rigid-body impulse collision: AI Mallet <-> Puck!
                    if (N64PhysicsSolvers.solveCircleCircleImpulse(aiBody, puckBody, restitution = 0.98f)) {
                        if (puckBody.vz < 0.45f) puckBody.vz = 0.58f
                        if (hitSoundCooldown <= 0f) {
                            hitSoundCooldown = 0.10f
                            fx.emitHit((puckBody.x - 0.5f) * 7.2f, 0.4f, (puckBody.z - 0.5f) * 12.2f, GlColor.BombRed, null, CollectibleTokenGold, puckBody.x, puckBody.z, shake = 0.08f, count = 6)
                            N64SoundEngine.playPaddleBounce()
                        }
                    }
                }

                // Floating Golden Ticket
                if (ticketActive == 1 && hypot(puckBody.x - ticketX, puckBody.z - ticketY) < 0.10f + modifiers.ticketMagnetRadius * 0.25f) {
                    ticketActive = 0; ticketRespawn = 3.5f
                    goldenTickets += 1; score += 110; onScoreDelta?.invoke(110); onGoldenTicketCaught?.invoke()
                    fx.emitJackpotConfetti((ticketX - 0.5f) * 7.2f, 0.8f, (ticketY - 0.5f) * 12.2f, "+1 TICKET!", ticketX, ticketY)
                    N64SoundEngine.playGoldenTicketCatch()
                } else if (ticketActive == 0) {
                    ticketRespawn -= scaledDt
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
                        playerBody.x = (playerBody.x + dx).coerceIn(0.10f, 0.90f)
                        playerBody.z = (playerBody.z + dy).coerceIn(0.54f, 0.90f)
                        playerBody.vx = (dx * 22f).coerceIn(-1.6f, 1.6f)
                        playerBody.vz = (dy * 22f).coerceIn(-1.6f, 1.6f)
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
                    clearColor = GlColor(0.14f, 0.12f, 0.22f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 11.4f + shy,
                    eyeZ = 8.4f,
                    centerX = shx * 0.5f,
                    centerY = shy * 0.4f,
                    centerZ = 0.4f,
                    fogColor = GlColor(0.24f, 0.20f, 0.30f),
                    fogStart = 13f,
                    fogEnd = 34f
                )
                ctx.setPointLight(0, toWx(snap.puckX), 1.5f, toWz(snap.puckY), GlColor.WarmLantern, radius = 6.5f)
                ctx.setPointLight(1, 0f, 3.2f, -4.5f, GlColor.BanjoCobalt, radius = 9.0f)

                // Warm Storybook Air-Hockey Rink Floor + Brass Arch + Side Bumpers + Goal Gates
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(rinkW + 0.4f, 0.5f, rinkL + 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.20f, 0.34f, 0.52f), GlColor.Cyan, 0.65f, N64Pattern.CHECKER_TILE, reflectivity = 0.22f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.8f, -6.2f)
                ctx.scale(rinkW * 0.56f, 2.5f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Brass, GlColor.WarmLantern, 0.9f, N64Pattern.HONEYCOMB_BRASS)
                ctx.pop()
                ctx.drawLightBeam(0f, 2.8f, -4.5f, radius = 2.0f, height = 6.0f, tiltDeg = 0f, color = GlColor.WarmSunbeam)
                ctx.push()
                ctx.translate(0f, -0.05f, 0f)
                ctx.scale(1.65f, 0.10f, 1.65f)
                ctx.drawMesh(ctx.meshes.torus, GlColor.KazooieRed, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.26f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.14f, toWz(0.04f))
                ctx.scale(3.1f, 0.32f, 0.25f)
                ctx.drawMesh(ctx.meshes.box, GlColor.VictoryGreen, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.32f)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (rinkW * 0.5f + 0.18f), 0.15f, 0f)
                    ctx.scale(0.32f, 0.55f, rinkL + 0.4f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.7f, N64Pattern.WOODGRAIN)
                    ctx.pop()
                }

                if (snap.ticketActive) {
                    val tx = toWx(snap.ticketX); val tz = toWz(snap.ticketY)
                    ctx.drawContactShadow(tx, -0.07f, tz, 0.46f, 0.46f, 0.42f)
                    ctx.push()
                    ctx.translate(tx, 0.48f, tz)
                    ctx.scale(0.68f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                val ax = toWx(snap.aiX); val az = toWz(snap.aiY)
                ctx.drawContactShadow(ax, -0.07f, az, 0.72f, 0.72f, 0.55f)
                ctx.push()
                ctx.translate(ax, 0.16f, az)
                ctx.scale(0.92f)
                N64CharacterRigs.draw3DHockeyMallet(ctx, GlColor.KazooieRed, isAi = true, eyeScale = tuning.googlyEyeScale)
                ctx.pop()

                val px = toWx(snap.playerX); val pz = toWz(snap.playerY)
                val pScale = 0.96f * modifiers.paddleAndReachScale.coerceAtMost(1.35f)
                ctx.drawContactShadow(px, -0.07f, pz, 0.74f * pScale, 0.74f * pScale, 0.56f)
                ctx.push()
                ctx.translate(px, 0.16f, pz)
                ctx.scale(pScale)
                N64CharacterRigs.draw3DHockeyMallet(ctx, GlColor.BanjoCobalt, isAi = false, eyeScale = tuning.googlyEyeScale)
                ctx.pop()

                val pkx = toWx(snap.puckX); val pkz = toWz(snap.puckY)
                ctx.drawContactShadow(pkx, -0.07f, pkz, 0.50f, 0.50f, 0.58f)
                ctx.push()
                ctx.translate(pkx, 0.12f, pkz)
                ctx.scale(0.46f, 0.16f, 0.46f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.JiggyGold, GlColor.White, 1.0f, N64Pattern.METALLIC, emissive = 0.34f)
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
    @Volatile var ballRotX: Float = 0f
    @Volatile var inFlight: Boolean = false
    @Volatile var onFire: Boolean = false
    @Volatile var ticketX: Float = 0.5f
    @Volatile var ticketActive: Boolean = true
}

/**
 * 10. HOOPS-HOOPSTER 64 (120Hz Parabolic 3D Basketball Physics + Backboard/Rim Bounces!)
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
    var readyX by remember { mutableFloatStateOf(0.5f) }
    var inFlight by remember { mutableIntStateOf(0) }
    var ticketX by remember { mutableFloatStateOf(0.5f) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val physicsLoop = remember { FixedTimestepLoop() }
    val swipeTracker = remember { SwipeVelocityTracker() }
    val ball = remember { RigidBody3D(x = 0.5f, y = 0f, z = 0.86f, radius = 0.045f) }
    val rimBounced = remember { booleanArrayOf(false) }

    val snap = remember { HoopsRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT
    val rimRadius = (0.125f * tuning.hoopsRimRadiusScale * modifiers.paddleAndReachScale).coerceIn(0.085f, 0.24f)

    fun resetShot() {
        inFlight = 0
        rimBounced[0] = false
        ball.x = readyX; ball.y = 0f; ball.z = 0.86f
        ball.vx = 0f; ball.vy = 0f; ball.vz = 0f
        ball.rotX = 0f; ball.angVx = 0f
    }

    fun syncSnap() {
        snap.hoopX = hoopX
        snap.ballX = if (inFlight == 1) ball.x else readyX
        snap.ballY = if (inFlight == 1) ball.z else 0.86f
        snap.ballHeight = if (inFlight == 1) ball.y.coerceAtLeast(0f) else 0f
        snap.ballRotX = ball.rotX
        snap.inFlight = inFlight == 1
        snap.onFire = streak >= 3
        snap.ticketX = ticketX
        snap.ticketActive = ticketActive == 1
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var clock = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                val scaledDt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                clock += scaledDt

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                val moveAmp = if (zoneDifficulty >= 2 || isElite || streak >= 2) 0.26f else 0.10f
                val moveSpd = (1.35f + (zoneDifficulty - 1) * 0.35f + if (isElite) 0.4f else 0f) * tuning.hoopsBackboardSpeed
                hoopX = 0.5f + sin(clock * moveSpd) * moveAmp
                ticketX = (hoopX + sin(clock * 2.1f) * 0.16f).coerceIn(0.22f, 0.78f)

                if (inFlight == 1) {
                    physicsLoop.advance(scaledDt) { dt ->
                        if (inFlight != 1) return@advance
                        N64PhysicsSolvers.stepParabolicProjectile(ball, gravityY = 7.4f, airDrag = 0.08f, dt = dt)

                        // Backboard bank bounce!
                        if (ball.z <= 0.16f && ball.vz < 0f && abs(ball.x - hoopX) < 0.24f && ball.y in 1.2f..3.6f) {
                            ball.z = 0.165f
                            ball.vz = abs(ball.vz) * 0.42f
                            ball.vx = (hoopX - ball.x) * 0.55f
                            N64SoundEngine.playPaddleBounce()
                        }

                        // Descending through rim plane (y near 1.65..2.35, z near 0.20..0.30)
                        if (ball.z in 0.17f..0.31f && ball.vy < 0f && ball.y <= 2.05f) {
                            val distRim = abs(ball.x - hoopX)
                            val hxW = (hoopX - 0.5f) * 7.4f
                            val hzW = (0.20f - 0.5f) * 12.6f
                            if (distRim <= rimRadius && !(bossShieldActive && Random.nextFloat() < 0.25f)) {
                                streak += 1
                                val mult = if (streak >= 3) 2 else 1
                                val isSwish = distRim <= rimRadius * 0.5f && !rimBounced[0]
                                val pts = (if (isSwish) 190 else 135) * mult
                                score += pts
                                onScoreDelta?.invoke(pts)
                                shotBanner = if (streak >= 3) "ON FIRE ${streak}x SWISH!! +$pts" else if (isSwish) "NOTHING BUT NET! +$pts" else "BANK BUCKET! +$pts"
                                if (ticketActive == 1 && abs(ball.x - ticketX) <= rimRadius * 1.45f) {
                                    ticketActive = 0; goldenTickets += 1; score += 90
                                    onScoreDelta?.invoke(90); onGoldenTicketCaught?.invoke()
                                    fx.emitJackpotConfetti(hxW, 2.5f, hzW, "SWISH +1 TICKET!!", hoopX, 0.30f)
                                    N64SoundEngine.playGoldenTicketCatch()
                                } else if (isSwish || streak >= 3) {
                                    fx.emitJackpotConfetti(hxW, 2.4f, hzW, if (streak >= 3) "ON FIRE +$pts!!" else "SWISH +$pts!!", hoopX, 0.32f)
                                    N64SoundEngine.playJackpotFanfare()
                                } else {
                                    fx.emitHit(hxW, 2.4f, hzW, GlColor.Orange, "BUCKET +$pts!", CollectibleTokenGold, hoopX, 0.32f, shake = 0.14f, count = 12)
                                    N64SoundEngine.playSkeePocket()
                                }
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                resetShot()
                                if (Random.nextFloat() < 0.45f) ticketActive = 1
                            } else if (!rimBounced[0] && distRim <= rimRadius * 1.48f) {
                                // Realistic rim iron clang + upward pop bounce!
                                rimBounced[0] = true
                                ball.vy = abs(ball.vy) * 0.46f + 1.1f
                                ball.vx += (ball.x - hoopX) * 2.2f
                                ball.vz = 0.25f
                                shotBanner = "RIM CLANG!!"
                                fx.emitHit(hxW, 2.4f, hzW, GlColor.Chrome, "CLANG!", Color(0xFFFF6D5A), hoopX, 0.34f, shake = 0.11f, count = 6)
                                N64SoundEngine.playPaddleBounce()
                            }
                        }

                        if (ball.y < -0.15f || ball.z < 0.04f || ball.z > 1.05f) {
                            if (!rimBounced[0]) shotBanner = "AIRBALL! FLICK HIGHER!"
                            streak = 0
                            resetShot()
                        }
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
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (inFlight == 0) {
                                swipeTracker.begin(offset.x, offset.y, System.nanoTime() / 1_000_000L)
                                readyX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.22f, 0.78f)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (inFlight == 0) swipeTracker.addSample(change.position.x, change.position.y, System.nanoTime() / 1_000_000L)
                        },
                        onDragEnd = {
                            if (inFlight == 0) {
                                val sv = swipeTracker.computeVelocity(size.width.toFloat(), size.height.toFloat(), System.nanoTime() / 1_000_000L)
                                if (sv.vyNorm > 0.16f) {
                                    val aimX = sv.vxNorm * (if (mirrorFlip) -0.35f else 0.35f)
                                    val power = (sv.vyNorm * 0.45f).coerceIn(0.28f, 1.05f)
                                    ball.x = readyX; ball.y = 0.2f; ball.z = 0.86f
                                    ball.vx = aimX.coerceIn(-0.75f, 0.75f)
                                    ball.vz = -(0.62f + power * 0.44f)
                                    ball.vy = 3.65f + power * 1.45f
                                    ball.angVx = -420f
                                    rimBounced[0] = false
                                    inFlight = 1
                                    N64SoundEngine.playClawGrab()
                                }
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
                    clearColor = GlColor(0.32f, 0.62f, 0.90f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 48f,
                    eyeX = shx,
                    eyeY = 3.2f + shy,
                    eyeZ = 10.6f,
                    centerX = shx * 0.5f,
                    centerY = 1.6f + shy * 0.4f,
                    centerZ = -2.2f,
                    fogColor = GlColor(0.92f, 0.80f, 0.64f),
                    fogStart = 14f,
                    fogEnd = 36f
                )
                ctx.drawSkyDome(t, GlColor(0.24f, 0.58f, 0.92f), GlColor(1.0f, 0.86f, 0.62f), cloudPuffs = 4)
                val hx = toWx(snap.hoopX)
                val hz = toWz(0.20f)
                ctx.setPointLight(0, hx, 3.6f, hz + 0.5f, if (snap.onFire) GlColor.Orange else GlColor.WarmLantern, radius = 9f)

                ctx.push()
                ctx.translate(0f, -0.4f, 0f)
                ctx.scale(courtW + 1.0f, 0.5f, courtL + 1.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 3.0f, -6.4f)
                ctx.scale(courtW + 2.4f, 7.2f, 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Cream, GlColor.Gold, 0.4f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 1.0f, -3.5f)
                ctx.scale(courtW * 0.58f, 4.0f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Brass, GlColor.Cream, 0.9f, N64Pattern.HONEYCOMB_BRASS)
                ctx.pop()

                ctx.drawLightBeam(hx, 3.8f, hz + 0.1f, radius = 1.8f, height = 5.5f, tiltDeg = 0f, color = if (snap.onFire) GlColor(1.0f, 0.72f, 0.22f, 0.16f) else GlColor.WarmSunbeam)
                ctx.push()
                ctx.translate(hx, 3.1f, hz - 0.65f)
                ctx.scale(2.8f, 1.9f, 0.20f)
                ctx.drawMesh(ctx.meshes.box, GlColor.GlassCyan, GlColor.Gold, 0.9f, N64Pattern.NEON_CRT, reflectivity = 0.35f)
                ctx.pop()
                ctx.push()
                ctx.translate(hx, 2.75f, hz - 0.50f)
                ctx.scale(0.95f, 0.72f, 0.08f)
                ctx.drawMesh(ctx.meshes.box, GlColor.KazooieRed, GlColor.Gold, 0.9f)
                ctx.pop()
                ctx.push()
                ctx.translate(hx, 2.35f, hz + 0.15f)
                ctx.scale(0.95f, 0.22f, 0.95f)
                ctx.drawMesh(ctx.meshes.thickTorus, if (snap.onFire) GlColor.JiggyGold else GlColor.Orange, GlColor.Cream, 1.0f, emissive = if (snap.onFire) 0.45f else 0.1f)
                ctx.pop()
                ctx.push()
                ctx.translate(hx, 1.80f, hz + 0.15f)
                ctx.rotate(180f, 1f, 0f, 0f)
                ctx.scale(0.75f, 0.95f, 0.75f)
                ctx.drawMesh(ctx.meshes.taperedCyl, GlColor.Cream, GlColor.Cyan, 0.4f, N64Pattern.CHECKER_TILE)
                ctx.pop()

                if (snap.ticketActive) {
                    ctx.push()
                    ctx.translate(toWx(snap.ticketX), 2.95f, hz + 0.6f)
                    ctx.scale(0.62f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                val bx = toWx(snap.ballX)
                val bz = toWz(snap.ballY)
                ctx.drawHeightShadow(bx, -0.12f, bz, snap.ballHeight, baseRadius = 0.66f, baseAlpha = 0.64f)
                ctx.push()
                ctx.translate(bx, 0.75f + snap.ballHeight, bz)
                ctx.rotate(snap.ballRotX, 1f, 0f, 0f)
                ctx.scale(0.54f)
                ctx.drawMesh(
                    ctx.meshes.sphere,
                    if (snap.onFire) GlColor.JiggyGold else GlColor(1.0f, 0.95f, 0.90f),
                    GlColor.KazooieRed,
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
                    val bx = readyX * size.width
                    val by = size.height * 0.84f
                    drawLine(KazooElectricCyan.copy(alpha = 0.55f), Offset(bx, by), Offset(bx, by - size.height * 0.16f), strokeWidth = 5f)
                }
            }
        }
    }
}

