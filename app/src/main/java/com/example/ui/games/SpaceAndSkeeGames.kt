package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.components.EyeMood
import com.example.ui.components.N64ArcadeButton
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.N64NightIndigo
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class AlienUfo(var x: Float, var y: Float, var hp: Int, val isDiveBomber: Boolean, val isBonusGoldUfo: Boolean)
private data class PlasmaBolt(var x: Float, var y: Float, val vx: Float, val vy: Float, val friendly: Boolean)
private data class SpaceTicket(var x: Float, var y: Float)

private class SpaceRenderSnapshot {
    @Volatile var shipX: Float = 0.5f
    @Volatile var shipBank: Float = 0f
    @Volatile var shielded: Boolean = true
    @Volatile var ufos: List<AlienUfo> = emptyList()
    @Volatile var bolts: List<PlasmaBolt> = emptyList()
    @Volatile var tickets: List<SpaceTicket> = emptyList()
}

/**
 * 3. BUG-UFO BLASTER (Real-Time OpenGL ES 2.0 3D Arwing + Domed UFO Edition!)
 */
@Composable
fun SpaceInvaderGame(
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
    var shipX by remember { mutableFloatStateOf(0.5f) }
    var score by remember { mutableIntStateOf(0) }
    var goldenTickets by remember { mutableIntStateOf(0) }
    var specialCharge by remember { mutableFloatStateOf(0.55f) }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges + 1) }
    var timeLeft by remember { mutableFloatStateOf(tuning.spaceRoundSeconds) }
    var marchDir by remember { mutableFloatStateOf(1f) }
    var bankDeg by remember { mutableFloatStateOf(0f) }

    val ufos = remember { mutableListOf<AlienUfo>() }
    val bolts = remember { mutableListOf<PlasmaBolt>() }
    val tickets = remember { mutableListOf<SpaceTicket>() }
    val snap = remember { SpaceRenderSnapshot() }
    val fx = remember { N64FxController() }

    fun syncSnap() {
        snap.shipX = shipX
        snap.shipBank = bankDeg
        snap.shielded = shieldsLeft > 0
        snap.ufos = ufos.map { it.copy() }
        snap.bolts = bolts.map { it.copy() }
        snap.tickets = tickets.map { it.copy() }
    }

    fun spawnUfoFormation() {
        ufos.clear()
        val rows = (3 + (zoneDifficulty - 1).coerceIn(0, 1))
        val cols = 5
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val gold = (r == 0 && c == 2)
                ufos += AlienUfo(
                    x = 0.16f + c * 0.17f,
                    y = 0.10f + r * 0.095f,
                    hp = if ((r == 0 && (zoneDifficulty >= 2 || isElite))) 2 else 1,
                    isDiveBomber = (r == rows - 1 && c % 2 == 1 && (zoneDifficulty >= 2 || isElite)),
                    isBonusGoldUfo = gold
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        spawnUfoFormation()
        syncSnap()
    }

    fun triggerMegaBlast() {
        if (specialCharge < 1.0f) return
        specialCharge = 0f
        fx.emitExplosion((shipX - 0.5f) * 7.4f, (0.5f - 0.80f) * 10.6f, 0.3f, "MEGA BLAST!!", CollectibleTokenGold, shipX, 0.68f)
        N64SoundEngine.playSpecialBlast()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        for (i in -4..4) {
            bolts += PlasmaBolt(shipX, 0.80f, i * 0.14f, -1.15f, friendly = true)
        }
        syncSnap()
    }

    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT
    val shipHalfW = (0.068f * modifiers.paddleAndReachScale).coerceIn(0.05f, 0.15f)

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var fireCooldown = 0f
        var enemyFireTimer = 0.9f
        var animClock = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.25f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                animClock += dt * 5f
                bankDeg *= 0.88f

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                fireCooldown -= dt * tuning.spaceAutoFireRate * modifiers.fireAndChargeScale
                if (fireCooldown <= 0f) {
                    fireCooldown = 0.28f
                    val barrels = (1 + modifiers.extraBallsOrShots).coerceIn(1, 7)
                    for (b in 0 until barrels) {
                        val spread = (b - (barrels - 1) * 0.5f) * 0.10f
                        bolts += PlasmaBolt((shipX + spread * 0.25f).coerceIn(0.05f, 0.95f), 0.78f, spread, -1.10f, true)
                    }
                    N64SoundEngine.playLaserPew()
                }

                var hitWall = false
                val marchSpeed = 0.18f * tuning.spaceAlienSpeed * (1f + (zoneDifficulty - 1) * 0.12f)
                ufos.forEach { u ->
                    u.x += marchDir * marchSpeed * dt
                    if (u.isDiveBomber) u.y += sin(animClock + u.x * 5f) * 0.07f * dt
                    if (u.x < 0.08f || u.x > 0.92f) hitWall = true
                }
                if (hitWall) {
                    marchDir = -marchDir
                    ufos.forEach { u ->
                        u.x = u.x.coerceIn(0.08f, 0.92f)
                        u.y = (u.y + 0.025f).coerceAtMost(0.68f)
                    }
                }

                enemyFireTimer -= dt * tuning.spaceEnemyFireRate
                if (enemyFireTimer <= 0f && ufos.isNotEmpty()) {
                    enemyFireTimer = (1.05f - zoneDifficulty * 0.12f).coerceAtLeast(0.45f)
                    val shooter = ufos.random()
                    bolts += PlasmaBolt(shooter.x, shooter.y + 0.04f, 0f, 0.62f, false)
                }

                val bIter = bolts.iterator()
                while (bIter.hasNext()) {
                    val bolt = bIter.next()
                    bolt.x += bolt.vx * dt
                    bolt.y += bolt.vy * dt
                    if (bolt.y < -0.04f || bolt.y > 1.04f || bolt.x < -0.04f || bolt.x > 1.04f) {
                        bIter.remove(); continue
                    }
                    if (bolt.friendly) {
                        val hitUfo = ufos.firstOrNull { u -> abs(bolt.x - u.x) < 0.068f && abs(bolt.y - u.y) < 0.048f }
                        if (hitUfo != null) {
                            bIter.remove()
                            if (!(bossShieldActive && Random.nextFloat() < 0.28f)) {
                                hitUfo.hp -= 1
                                specialCharge = (specialCharge + 0.085f * tuning.spaceSpecialChargeRate * modifiers.fireAndChargeScale).coerceAtMost(1f)
                                if (hitUfo.hp <= 0) {
                                    ufos.remove(hitUfo)
                                    val pts = if (hitUfo.isBonusGoldUfo) 180 else 75
                                    score += pts
                                    onScoreDelta?.invoke(pts)
                                    val ux = (hitUfo.x - 0.5f) * 7.4f
                                    val uy = (0.5f - hitUfo.y) * 10.6f
                                    if (hitUfo.isBonusGoldUfo) {
                                        fx.emitJackpotConfetti(ux, uy, 0.1f, "GOLD UFO +$pts!!", hitUfo.x, hitUfo.y)
                                    } else {
                                        fx.emitHit(ux, uy, 0.1f, GlColor.Cyan, "+$pts", KazooElectricCyan, hitUfo.x, hitUfo.y, shake = 0.11f, count = 10)
                                    }
                                    if (hitUfo.isBonusGoldUfo || Random.nextFloat() < 0.24f) tickets += SpaceTicket(hitUfo.x, hitUfo.y)
                                    N64SoundEngine.playBrickChomp()
                                }
                            }
                        }
                    } else if (abs(bolt.x - shipX) <= shipHalfW && bolt.y in 0.76f..0.88f) {
                        bIter.remove()
                        val sx = (shipX - 0.5f) * 7.4f
                        val sy = (0.5f - 0.82f) * 10.6f
                        if (shieldsLeft > 0 || tuning.godMode) {
                            if (!tuning.godMode) shieldsLeft -= 1
                            fx.emitHit(sx, sy, 0.2f, GlColor.Cyan, "SHIELD!", KazooElectricCyan, shipX, 0.72f, shake = 0.15f)
                            N64SoundEngine.playPaddleBounce()
                        } else {
                            score = (score - 80).coerceAtLeast(0)
                            fx.emitExplosion(sx, sy, 0.2f, "HIT! -80", Color(0xFFFF5252), shipX, 0.72f)
                            N64SoundEngine.playBombHiss()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                }

                if (ufos.isEmpty()) {
                    score += 220
                    onScoreDelta?.invoke(220)
                    fx.emitJackpotConfetti(0f, 1.4f, 0f, "WAVE CLEAR +220!!", 0.5f, 0.30f)
                    N64SoundEngine.playJackpotFanfare()
                    spawnUfoFormation()
                }

                val tIter = tickets.iterator()
                while (tIter.hasNext()) {
                    val tk = tIter.next()
                    tk.y += 0.25f * dt
                    if (hypot(tk.x - shipX, tk.y - 0.82f) < modifiers.ticketMagnetRadius) {
                        tk.x += (shipX - tk.x) * 6.5f * dt
                        tk.y += (0.82f - tk.y) * 6.5f * dt
                    }
                    if (abs(tk.x - shipX) <= shipHalfW * 1.4f && tk.y in 0.74f..0.92f) {
                        tIter.remove()
                        goldenTickets += 1
                        score += 85
                        onScoreDelta?.invoke(85)
                        onGoldenTicketCaught?.invoke()
                        fx.emitHit((shipX - 0.5f) * 7.4f, (0.5f - 0.80f) * 10.6f, 0.3f, GlColor.Gold, "+1 TICKET!", CollectibleTokenGold, shipX, 0.70f, shake = 0.12f, count = 12, bigPopup = true)
                        N64SoundEngine.playGoldenTicketCatch()
                    } else if (tk.y > 1.03f) tIter.remove()
                }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "SHIELDS: $shieldsLeft",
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
                        shipX = (shipX + dx).coerceIn(0.07f, 0.93f)
                        bankDeg = (dx * -420f).coerceIn(-32f, 32f)
                    }
                }
        ) {
            // LIVE OPENGL ES 2.0 3D STARFIGHTER & DOMED BUG-UFO ARENA!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val wSpan = 7.4f
                val hSpan = 10.6f
                fun toWx(nx: Float) = (nx - 0.5f) * wSpan
                fun toWy(ny: Float) = (0.5f - ny) * hSpan

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.03f, 0.02f, 0.11f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 48f,
                    eyeX = (snap.shipX - 0.5f) * 1.1f + shx,
                    eyeY = -1.6f + shy,
                    eyeZ = 13.5f,
                    centerX = shx * 0.5f,
                    centerY = shy * 0.5f,
                    centerZ = 0f,
                    fogColor = GlColor(0.06f, 0.03f, 0.18f),
                    fogStart = 14f,
                    fogEnd = 34f
                )

                // Cosmic scrolling N64 starfield nebula backplate!
                ctx.push()
                ctx.translate(0f, 0f, -5.2f)
                ctx.scale(15.0f, 18.0f, 0.2f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.70f, 0.72f, 0.98f), GlColor.Magenta, 0.1f, N64Pattern.STARFIELD, uvScale = 2.0f, emissive = 0.22f)
                ctx.pop()

                // Deep 3D scrolling neon stars
                for (i in 0..20) {
                    val sx = ((i * 37) % 14) - 7f
                    val sy = ((((i * 23) % 16) - (t * 4f)) % 14f) + 5f
                    ctx.push()
                    ctx.translate(sx, sy - 6f, -3.5f)
                    ctx.scale(0.09f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.Cream, GlColor.Cyan, 1.0f, emissive = 0.4f)
                    ctx.pop()
                }

                // 3D Domed Bug-UFOs
                snap.ufos.forEach { u ->
                    ctx.push()
                    ctx.translate(toWx(u.x), toWy(u.y), 0f)
                    ctx.scale(0.68f)
                    N64CharacterRigs.draw3DBugUfo(ctx, u.isDiveBomber, u.isBonusGoldUfo, t + u.x * 4f, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // 3D Plasma Bolts
                snap.bolts.forEach { b ->
                    ctx.push()
                    ctx.translate(toWx(b.x), toWy(b.y), 0.1f)
                    ctx.scale(0.14f, 0.36f, 0.14f)
                    ctx.drawMesh(ctx.meshes.sphere, if (b.friendly) GlColor.Cyan else GlColor.BombRed, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.5f)
                    ctx.pop()
                }

                // Fluttering 3D Golden Tickets
                snap.tickets.forEach { tk ->
                    ctx.push()
                    ctx.translate(toWx(tk.x), toWy(tk.y), 0.2f)
                    ctx.scale(0.64f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t + tk.x * 5f, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Swept-Wing 3D Starfighter!
                ctx.push()
                ctx.translate(toWx(snap.shipX), toWy(0.82f), 0.2f)
                ctx.scale(0.76f)
                N64CharacterRigs.draw3DStarfighter(ctx, snap.shipBank, snap.shielded, t)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                N64ArcadeButton(
                    onClick = { triggerMegaBlast() },
                    enabled = specialCharge >= 1.0f,
                    containerColor = CollectibleTokenGold,
                    contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("space_mega_blast_btn")
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (specialCharge >= 1.0f) "FIRE MEGA BLAST!!"
                        else "CHARGING BLAST ${(specialCharge * 100).toInt()}%",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }
        }
    }
}

private class SkeeRenderSnapshot {
    @Volatile var ballX: Float = 0f
    @Volatile var ballY: Float = 0f
    @Volatile var ballZ: Float = 0.08f
    @Volatile var ballRotX: Float = 0f
    @Volatile var ballRotZ: Float = 0f
    @Volatile var ballActive: Boolean = false
    @Volatile var ballStopped: Boolean = false
    @Volatile var gateX: Float = 0f
    @Volatile var passedGate: Boolean = false
    @Volatile var midTicketX: Float = -0.14f
    @Volatile var midTicketActive: Boolean = true
    @Volatile var pockets: List<com.example.physics.SkeePocketSpec> = com.example.physics.SkeeBallPhysics.defaultPockets
    @Volatile var targetScale: Float = 1f
}

/**
 * 4. CHATTER-MOUTH SKEE ROLL (120Hz 3D Rigid-Body Physics + Curved Ramp Arc + Rim Bounces + Full Stop!)
 */
@Composable
fun SkeeBallGame(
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
    var ballsLeft by remember { mutableIntStateOf(tuning.skeeBallCount + modifiers.extraBallsOrShots) }

    var ballState by remember { mutableIntStateOf(0) } // 0=ready, 1=rolling/airborne, 2=stopped pause
    var statusBanner by remember { mutableStateOf("FLICK UP! Soft push rolls & stops; brisk flick jumps ramp!") }
    var aimX by remember { mutableFloatStateOf(0f) } // normalized alley x in [-0.34..+0.34]
    var isDragging by remember { mutableIntStateOf(0) }
    var dragPreviewDx by remember { mutableFloatStateOf(0f) }
    var dragPreviewDy by remember { mutableFloatStateOf(0f) }

    var passedDoubleGate by remember { mutableIntStateOf(0) }
    var gateX by remember { mutableFloatStateOf(0f) }
    var midTicketX by remember { mutableFloatStateOf(-0.14f) }
    var midTicketActive by remember { mutableIntStateOf(1) }

    val rScale = (tuning.skeeRingRadiusScale * modifiers.paddleAndReachScale).coerceIn(0.68f, 1.75f)
    val pockets = com.example.physics.SkeeBallPhysics.defaultPockets
    val physicsLoop = remember { com.example.physics.FixedTimestepLoop() }
    val swipeTracker = remember { com.example.physics.SwipeVelocityTracker() }
    val activeBall = remember {
        com.example.physics.RigidBody3D(x = 0f, y = 0f, z = 0.08f, isGrounded = true, isStopped = true)
    }
    val hasLaunchedRamp = remember { booleanArrayOf(false) }
    val stopHoldTimer = remember { floatArrayOf(0f) }
    val stoppedShortOfRamp = remember { booleanArrayOf(false) }

    val snap = remember { SkeeRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    // Alley coordinate projection helpers (shared between physics events and OpenGL viewport!)
    val laneW = 6.2f
    val laneL = 13.4f
    fun alleyToWx(ax: Float) = (ax / com.example.physics.SkeeBallPhysics.ALLEY_HALF_WIDTH) * (laneW * 0.48f)
    fun alleyToWz(az: Float) = (0.50f - az) * laneL
    fun alleyToWy(ay: Float) = ay * 7.8f
    fun alleyToScreenNx(ax: Float) = (0.5f + ax / (com.example.physics.SkeeBallPhysics.ALLEY_HALF_WIDTH * 2.15f)).coerceIn(0.08f, 0.92f)
    fun alleyToScreenNy(az: Float) = (0.92f - az * 0.78f).coerceIn(0.10f, 0.92f)

    fun resetReadyBall(keepBallCount: Boolean = false) {
        if (!keepBallCount) {
            val nextLeft = ballsLeft - 1
            if (!bossMode && nextLeft <= 0) {
                ballsLeft = 0
                onRoundComplete(score, goldenTickets)
                return
            }
            ballsLeft = nextLeft.coerceAtLeast(1)
        }
        ballState = 0
        hasLaunchedRamp[0] = false
        stoppedShortOfRamp[0] = false
        stopHoldTimer[0] = 0f
        activeBall.x = aimX.coerceIn(-0.32f, 0.32f)
        activeBall.y = 0f
        activeBall.z = 0.08f
        activeBall.vx = 0f; activeBall.vy = 0f; activeBall.vz = 0f
        activeBall.rotX = 0f; activeBall.rotZ = 0f
        activeBall.isGrounded = true
        activeBall.isStopped = true
        passedDoubleGate = 0
        midTicketActive = 1
        midTicketX = Random.nextDouble(-0.24, 0.24).toFloat()
    }

    fun syncSnap() {
        snap.ballX = if (ballState == 0) aimX else activeBall.x
        snap.ballY = if (ballState == 0) 0f else activeBall.y
        snap.ballZ = if (ballState == 0) 0.08f else activeBall.z
        snap.ballRotX = activeBall.rotX
        snap.ballRotZ = activeBall.rotZ
        snap.ballActive = ballState == 1
        snap.ballStopped = ballState == 2
        snap.gateX = gateX
        snap.passedGate = passedDoubleGate == 1
        snap.midTicketX = midTicketX
        snap.midTicketActive = midTicketActive == 1
        snap.pockets = pockets
        snap.targetScale = rScale
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var animClock = 0f
        var rimSoundCooldown = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                if (rimSoundCooldown > 0f) rimSoundCooldown = (rimSoundCooldown - rawDt).coerceAtLeast(0f)

                val scaledDt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                animClock += scaledDt * (if (isElite) 4.4f else 3.2f)
                gateX = sin(animClock * 0.85f) * 0.24f

                if (ballState == 2) {
                    stopHoldTimer[0] -= rawDt
                    if (stopHoldTimer[0] <= 0f) {
                        if (!stoppedShortOfRamp[0]) {
                            score += 25
                            onScoreDelta?.invoke(25)
                        }
                        resetReadyBall(keepBallCount = stoppedShortOfRamp[0])
                        statusBanner = "READY! Flick briskly to clear the wooden ramp!"
                    }
                } else if (ballState == 1) {
                    physicsLoop.advance(scaledDt) { fixedDt ->
                        if (ballState != 1) return@advance

                        // Gentle spin curve scaled by tuning while rolling
                        if (activeBall.isGrounded && !hasLaunchedRamp[0]) {
                            activeBall.vx += activeBall.angVz * tuning.skeeSpinCurveScale * 0.04f * fixedDt
                        }

                        val ev = com.example.physics.SkeeBallPhysics.step(
                            ball = activeBall,
                            dt = fixedDt,
                            pockets = pockets,
                            targetScale = rScale,
                            hasLaunchedRamp = hasLaunchedRamp[0]
                        )

                        // Roving 2x Gate near ramp approach
                        if (passedDoubleGate == 0 && activeBall.z in 0.40f..0.52f && abs(activeBall.x - gateX) < 0.125f) {
                            passedDoubleGate = 1
                            statusBanner = "2x GATE ACTIVATED!! LAND A POCKET!"
                            fx.emitHit(
                                alleyToWx(gateX), 0.75f, alleyToWz(0.46f),
                                GlColor.VictoryGreen, "2x GATE!!", Color(0xFF47FF9C),
                                alleyToScreenNx(gateX), alleyToScreenNy(0.46f),
                                shake = 0.10f, count = 12, bigPopup = true
                            )
                            N64SoundEngine.playPaddleBounce()
                        }

                        // Mid-alley Golden Ticket
                        if (midTicketActive == 1 && hypot(activeBall.x - midTicketX, activeBall.z - 0.34f) < 0.095f + modifiers.ticketMagnetRadius * 0.25f) {
                            midTicketActive = 0
                            goldenTickets += 1
                            score += 90
                            onScoreDelta?.invoke(90)
                            onGoldenTicketCaught?.invoke()
                            fx.emitJackpotConfetti(
                                alleyToWx(midTicketX), 0.85f, alleyToWz(0.34f),
                                "+1 TICKET!", alleyToScreenNx(midTicketX), alleyToScreenNy(0.34f)
                            )
                            N64SoundEngine.playGoldenTicketCatch()
                        }

                        when (ev) {
                            is com.example.physics.SkeeStepEvent.RampLaunched -> {
                                hasLaunchedRamp[0] = true
                                statusBanner = "AIRBORNE ARC!! WATCH THE RIM!"
                                fx.emitHit(
                                    alleyToWx(activeBall.x), alleyToWy(activeBall.y) + 0.35f, alleyToWz(activeBall.z),
                                    GlColor.WarmLantern, "WHOOSH!", CollectibleTokenGold,
                                    alleyToScreenNx(activeBall.x), alleyToScreenNy(activeBall.z),
                                    shake = 0.06f, count = 8
                                )
                                N64SoundEngine.playJumpBoing()
                            }
                            is com.example.physics.SkeeStepEvent.RimBounce -> {
                                statusBanner = "RIM BOUNCE!! WILL IT DROP?!"
                                if (rimSoundCooldown <= 0f) {
                                    rimSoundCooldown = 0.12f
                                    fx.emitHit(
                                        alleyToWx(activeBall.x), alleyToWy(activeBall.y) + 0.35f, alleyToWz(activeBall.z),
                                        GlColor.Gold, "CLACK!", CollectibleTokenGold,
                                        alleyToScreenNx(activeBall.x), alleyToScreenNy(activeBall.z),
                                        shake = 0.09f, count = 7
                                    )
                                    N64SoundEngine.playPaddleBounce()
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            is com.example.physics.SkeeStepEvent.RailBounce -> {
                                if (rimSoundCooldown <= 0f) {
                                    rimSoundCooldown = 0.12f
                                    N64SoundEngine.playPaddleBounce()
                                }
                            }
                            is com.example.physics.SkeeStepEvent.PocketScored -> {
                                val pocket = ev.pocket
                                if (!(bossShieldActive && Random.nextFloat() < 0.22f)) {
                                    val mult = if (passedDoubleGate == 1) 2 else 1
                                    val gained = pocket.points * 10 * mult
                                    score += gained
                                    onScoreDelta?.invoke(gained)
                                    statusBanner = if (pocket.isGolden) "CORNER 100 JACKPOT!! +$gained!" else "${pocket.points} PT POCKET!! +$gained!"
                                    val px = alleyToWx(pocket.x)
                                    val pz = alleyToWz(pocket.z)
                                    val py = alleyToWy(com.example.physics.SkeeBallPhysics.scoringBoardHeightAt(pocket.z)) + 0.65f
                                    if (pocket.points >= 50) {
                                        fx.emitJackpotConfetti(px, py, pz, "JACKPOT +$gained!!", alleyToScreenNx(pocket.x), alleyToScreenNy(pocket.z))
                                        N64SoundEngine.playJackpotFanfare()
                                    } else {
                                        fx.emitHit(
                                            px, py, pz,
                                            if (pocket.points >= 30) GlColor.Cyan else GlColor.VictoryGreen,
                                            "+$gained PTS!", CollectibleTokenGold,
                                            alleyToScreenNx(pocket.x), alleyToScreenNy(pocket.z),
                                            shake = 0.14f, count = 12, bigPopup = pocket.points >= 30
                                        )
                                        N64SoundEngine.playSkeePocket()
                                    }
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    statusBanner = "BOSS SHIELD DEFLECTED POCKET!"
                                    N64SoundEngine.playPaddleBounce()
                                }
                                resetReadyBall(keepBallCount = false)
                            }
                            is com.example.physics.SkeeStepEvent.CameToFullStop -> {
                                ballState = 2
                                stopHoldTimer[0] = 0.68f
                                stoppedShortOfRamp[0] = !hasLaunchedRamp[0]
                                statusBanner = if (stoppedShortOfRamp[0]) {
                                    "SOFT ROLL STOPPED! Flick briskly to jump the ramp! (Ball Returned)"
                                } else {
                                    "BALL STOPPED ON DECK! (+25 Consolation)"
                                }
                                fx.emitHit(
                                    alleyToWx(activeBall.x), alleyToWy(activeBall.y) + 0.3f, alleyToWz(activeBall.z),
                                    GlColor.WarmWood, if (stoppedShortOfRamp[0]) "STOPPED!" else "+25",
                                    KazooElectricCyan, alleyToScreenNx(activeBall.x), alleyToScreenNy(activeBall.z),
                                    shake = 0.04f, count = 5
                                )
                            }
                            com.example.physics.SkeeStepEvent.None -> Unit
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
                midLabel = "BALLS: $ballsLeft",
                rightLabel = if (passedDoubleGate == 1) "2x GATE! • ${goldenTickets}T" else "${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip, tuning.skeeSwipePowerScale) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (ballState == 0) {
                                val nowMs = System.nanoTime() / 1_000_000L
                                swipeTracker.begin(offset.x, offset.y, nowMs)
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.18f, 0.82f)
                                aimX = ((nx - 0.5f) * 2f * 0.34f) * (if (mirrorFlip) -1f else 1f)
                                isDragging = 1
                                dragPreviewDx = 0f
                                dragPreviewDy = 0f
                            }
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            if (ballState == 0) {
                                val nowMs = System.nanoTime() / 1_000_000L
                                swipeTracker.addSample(change.position.x, change.position.y, nowMs)
                                dragPreviewDx += drag.x
                                dragPreviewDy += drag.y
                                // Allow gentle horizontal adjustment before upward flick commits
                                if (dragPreviewDy > -36f) {
                                    val dxNorm = (drag.x / size.width.coerceAtLeast(1)) * (if (mirrorFlip) -1f else 1f)
                                    aimX = (aimX + dxNorm * 0.85f).coerceIn(-0.34f, 0.34f)
                                }
                            }
                        },
                        onDragCancel = { isDragging = 0 },
                        onDragEnd = {
                            isDragging = 0
                            if (ballState == 0) {
                                val nowMs = System.nanoTime() / 1_000_000L
                                val measured = swipeTracker.computeVelocity(
                                    arenaWidthPx = size.width.toFloat(),
                                    arenaHeightPx = size.height.toFloat(),
                                    nowMs = nowMs
                                )
                                val adjustedSwipe = if (mirrorFlip) {
                                    measured.copy(vxNorm = -measured.vxNorm)
                                } else measured

                                if (adjustedSwipe.vyNorm > 0.08f || adjustedSwipe.totalDragDist > 0.04f) {
                                    val launched = com.example.physics.SkeeBallPhysics.createBallFromSwipe(
                                        startX = aimX,
                                        swipe = adjustedSwipe,
                                        powerScale = tuning.skeeSwipePowerScale
                                    )
                                    activeBall.x = launched.x
                                    activeBall.y = launched.y
                                    activeBall.z = launched.z
                                    activeBall.vx = launched.vx
                                    activeBall.vy = launched.vy
                                    activeBall.vz = launched.vz
                                    activeBall.angVz = (adjustedSwipe.vxNorm * 0.65f).coerceIn(-1.5f, 1.5f)
                                    activeBall.rotX = 0f
                                    activeBall.rotZ = 0f
                                    activeBall.isGrounded = true
                                    activeBall.isStopped = false
                                    hasLaunchedRamp[0] = false
                                    ballState = 1
                                    statusBanner = if (launched.vz < 0.68f) "GENTLE ROLL..." else "CRISP FLICK!! CLIMBING RAMP!"
                                    N64SoundEngine.playClawGrab()
                                }
                            }
                        }
                    )
                }
        ) {
            // LIVE OPENGL ES 2.0 WARM RAREWARE BOARDWALK 3D SKEE-BALL ALLEY!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.30f, 0.56f, 0.86f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 45f,
                    eyeX = shx + snap.ballX * 0.55f,
                    eyeY = 6.9f + shy,
                    eyeZ = 10.4f,
                    centerX = shx * 0.4f,
                    centerY = 0.55f + shy * 0.3f,
                    centerZ = -1.2f,
                    fogColor = GlColor(0.92f, 0.80f, 0.64f),
                    fogStart = 15f,
                    fogEnd = 42f
                )
                ctx.drawSkyDome(t, GlColor(0.24f, 0.56f, 0.92f), GlColor(1.0f, 0.86f, 0.62f), cloudPuffs = 4)
                ctx.setPointLight(0, 0f, 3.6f, alleyToWz(0.88f), GlColor.WarmLantern, radius = 9.5f)
                ctx.setPointLight(1, alleyToWx(snap.ballX), alleyToWy(snap.ballY) + 1.4f, alleyToWz(snap.ballZ), GlColor.Gold, radius = 5.5f)

                // Flat Honey-Oak Wooden Rolling Alley (z = 0.0 -> RAMP_START_Z)
                val flatLen = laneL * com.example.physics.SkeeBallPhysics.RAMP_START_Z
                ctx.push()
                ctx.translate(0f, -0.30f, alleyToWz(com.example.physics.SkeeBallPhysics.RAMP_START_Z * 0.5f))
                ctx.scale(laneW, 0.52f, flatLen + 0.5f)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()

                // True 3D Curved Wooden Launch Ramp (z = 0.50 -> 0.64)!
                val rampStartWz = alleyToWz(com.example.physics.SkeeBallPhysics.RAMP_START_Z)
                val rampLipWz = alleyToWz(com.example.physics.SkeeBallPhysics.RAMP_LIP_Z)
                val rampLenW = abs(rampStartWz - rampLipWz)
                val rampHeightW = alleyToWy(com.example.physics.SkeeBallPhysics.RAMP_PEAK_Y)
                ctx.push()
                ctx.translate(0f, -0.04f, (rampStartWz + rampLipWz) * 0.5f)
                ctx.scale(laneW * 0.98f, rampHeightW.coerceAtLeast(0.85f), rampLenW)
                ctx.drawMesh(ctx.meshes.curvedRamp, GlColor.HoneyOak, GlColor.WarmLantern, 0.55f, N64Pattern.WOODGRAIN)
                ctx.pop()

                // Sloped Wooden Target Deck Behind Ramp (z = 0.64 -> 0.98)
                val boardMidWz = alleyToWz(0.81f)
                val boardLenW = laneL * (com.example.physics.SkeeBallPhysics.BOARD_BACK_Z - com.example.physics.SkeeBallPhysics.RAMP_LIP_Z)
                ctx.push()
                ctx.translate(0f, 0.36f, boardMidWz)
                ctx.rotate(14f, 1f, 0f, 0f)
                ctx.scale(laneW, 0.52f, boardLenW + 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor.HoneyOak, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()

                // Carnival Striped Backboard + Brass Storybook Skylight Arch + Timber Side Rails
                ctx.push()
                ctx.translate(0f, 2.15f, alleyToWz(1.01f))
                ctx.scale(laneW + 1.1f, 3.6f, 0.48f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Cream, GlColor.Gold, 0.45f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.95f, alleyToWz(0.58f))
                ctx.scale(laneW * 0.58f, 3.1f, 0.56f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Brass, GlColor.WarmLantern, 0.90f, N64Pattern.HONEYCOMB_BRASS)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (laneW * 0.5f + 0.26f), 0.24f, 0f)
                    ctx.scale(0.42f, 0.80f, laneL + 1.2f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.KazooieRed, GlColor.Gold, 0.65f, N64Pattern.WOODGRAIN)
                    ctx.pop()
                }

                // Raised 3D Target Pockets with Real Rim Tori + Cheeky Googly Eyes!
                snap.pockets.forEach { p ->
                    val px = alleyToWx(p.x)
                    val pz = alleyToWz(p.z)
                    val deckY = alleyToWy(com.example.physics.SkeeBallPhysics.scoringBoardHeightAt(p.z))
                    val rimWorldR = (p.rimRadius * snap.targetScale / com.example.physics.SkeeBallPhysics.ALLEY_HALF_WIDTH) * (laneW * 0.48f)
                    val pColor = when {
                        p.isGolden -> GlColor.JiggyGold
                        p.points >= 50 -> GlColor.KazooieRed
                        p.points >= 30 -> GlColor.BanjoCobalt
                        p.points >= 20 -> GlColor.TavernAmber
                        else -> GlColor.SpiralEmerald
                    }
                    // Dark hollow pocket cup inside
                    ctx.push()
                    ctx.translate(px, deckY + 0.02f, pz)
                    ctx.scale(rimWorldR * 0.78f, 0.08f, rimWorldR * 0.78f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.Mahogany, GlColor.Charcoal, 0.1f)
                    ctx.pop()
                    // Raised 3D Rim Torus (matches SkeeBallPhysics rim collision zone!)
                    ctx.push()
                    ctx.translate(px, deckY + 0.18f, pz)
                    ctx.rotate(14f, 1f, 0f, 0f)
                    ctx.scale(rimWorldR, 0.30f, rimWorldR)
                    ctx.drawMesh(
                        ctx.meshes.thickTorus,
                        pColor,
                        GlColor.Cream,
                        0.95f,
                        if (p.isGolden) N64Pattern.HONEYCOMB_BRASS else N64Pattern.METALLIC,
                        emissive = if (p.isGolden) 0.25f else 0.10f
                    )
                    ctx.pop()
                    if (p.isGolden || p.points == 50) {
                        ctx.push()
                        ctx.translate(px, deckY + 0.46f, pz - rimWorldR * 0.75f)
                        N64CharacterRigs.drawGooglyEyes3D(
                            ctx,
                            spacing = 0.30f * tuning.googlyEyeScale,
                            radius = 0.12f * tuning.googlyEyeScale,
                            mood = if (p.isGolden) EyeMood.HAPPY else EyeMood.CHEEKY,
                            timeSec = t
                        )
                        ctx.pop()
                    }
                }

                // Roving 3D 2x Bonus Gate Arch
                ctx.push()
                ctx.translate(alleyToWx(snap.gateX), 0.36f, alleyToWz(0.46f))
                ctx.scale(1.45f, 0.28f, 0.26f)
                ctx.drawMesh(
                    ctx.meshes.box,
                    if (snap.passedGate) GlColor.VictoryGreen else GlColor.BanjoCobalt,
                    GlColor.Gold,
                    0.95f,
                    N64Pattern.NEON_CRT,
                    emissive = 0.30f
                )
                ctx.pop()

                // Mid-Alley 3D Golden Ticket
                if (snap.midTicketActive) {
                    val tx = alleyToWx(snap.midTicketX); val tz = alleyToWz(0.34f)
                    ctx.drawContactShadow(tx, -0.02f, tz, 0.46f, 0.46f, 0.44f)
                    ctx.push()
                    ctx.translate(tx, 0.56f, tz)
                    ctx.scale(0.68f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // 3D Skee-Ball with TRUE Height-Reactive Shadow, Parabolic Arc & 3D Rolling Spin!
                val bx = alleyToWx(snap.ballX)
                val bz = alleyToWz(snap.ballZ)
                val ballFloorNormY = if (snap.ballZ > com.example.physics.SkeeBallPhysics.RAMP_LIP_Z) {
                    com.example.physics.SkeeBallPhysics.scoringBoardHeightAt(snap.ballZ)
                } else {
                    com.example.physics.SkeeBallPhysics.rampHeightAt(snap.ballZ)
                }
                val floorWorldY = alleyToWy(ballFloorNormY)
                val ballWorldY = alleyToWy(snap.ballY)
                ctx.drawHeightShadow(
                    x = bx,
                    floorY = floorWorldY - 0.02f,
                    z = bz,
                    heightAboveFloor = (ballWorldY - floorWorldY).coerceAtLeast(0f),
                    baseRadius = 0.44f,
                    baseAlpha = 0.64f
                )
                ctx.push()
                ctx.translate(bx, ballWorldY + 0.35f, bz)
                ctx.rotate(snap.ballRotX, 1f, 0f, 0f)
                ctx.rotate(snap.ballRotZ, 0f, 0f, 1f)
                ctx.scale(0.36f)
                ctx.drawMesh(
                    ctx.meshes.sphere,
                    if (snap.ballStopped) GlColor.WarmWood else GlColor.Orange,
                    GlColor.Gold,
                    1.0f,
                    N64Pattern.WOODGRAIN,
                    reflectivity = 0.32f
                )
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            // Live physics status readout at top
            Text(
                text = statusBanner,
                style = MaterialTheme.typography.labelLarge,
                color = CollectibleTokenGold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp, start = 10.dp, end = 10.dp)
            )

            // Live Aim & Swipe Power Vector while ready or pulling back!
            if (ballState == 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val startPx = alleyToScreenNx(aimX) * size.width
                    val startPy = size.height * 0.86f
                    val arrowDx = if (isDragging == 1) (dragPreviewDx * (if (mirrorFlip) -0.55f else 0.55f)).coerceIn(-size.width * 0.25f, size.width * 0.25f) else 0f
                    val arrowDy = if (isDragging == 1) dragPreviewDy.coerceIn(-size.height * 0.30f, -size.height * 0.06f) else -size.height * 0.14f
                    drawLine(
                        color = if (isDragging == 1) CollectibleTokenGold.copy(alpha = 0.85f) else KazooElectricCyan.copy(alpha = 0.55f),
                        start = Offset(startPx, startPy),
                        end = Offset(startPx + arrowDx, startPy + arrowDy),
                        strokeWidth = if (isDragging == 1) 8f else 5f
                    )
                }
            }
        }
    }
}

