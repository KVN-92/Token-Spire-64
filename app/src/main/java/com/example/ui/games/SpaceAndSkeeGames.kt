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

private data class SkeePocket(val x: Float, val y: Float, val radius: Float, val points: Int, val color: GlColor)

private class SkeeRenderSnapshot {
    @Volatile var ballX: Float = 0.5f
    @Volatile var ballY: Float = 0.88f
    @Volatile var ballActive: Boolean = false
    @Volatile var gateX: Float = 0.5f
    @Volatile var passedGate: Boolean = false
    @Volatile var midTicketX: Float = 0.35f
    @Volatile var midTicketActive: Boolean = true
    @Volatile var pockets: List<SkeePocket> = emptyList()
}

/**
 * 4. CHATTER-MOUTH SKEE ROLL (Real-Time OpenGL ES 2.0 3D Boardwalk Ramp Edition!)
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

    var ballActive by remember { mutableIntStateOf(0) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.88f) }
    var ballVx by remember { mutableFloatStateOf(0f) }
    var ballVy by remember { mutableFloatStateOf(0f) }
    var ballSpin by remember { mutableFloatStateOf(0f) }
    var passedDoubleGate by remember { mutableIntStateOf(0) }
    var gateX by remember { mutableFloatStateOf(0.5f) }
    var midTicketX by remember { mutableFloatStateOf(0.35f) }
    var midTicketActive by remember { mutableIntStateOf(1) }

    val rScale = (tuning.skeeRingRadiusScale * modifiers.paddleAndReachScale).coerceIn(0.65f, 1.85f)
    val pockets = remember(rScale) {
        listOf(
            SkeePocket(0.50f, 0.14f, 0.056f * rScale, 1000, GlColor.Gold),
            SkeePocket(0.27f, 0.18f, 0.054f * rScale, 500, GlColor.Magenta),
            SkeePocket(0.73f, 0.18f, 0.054f * rScale, 500, GlColor.Magenta),
            SkeePocket(0.50f, 0.28f, 0.068f * rScale, 250, GlColor.Cyan),
            SkeePocket(0.50f, 0.41f, 0.082f * rScale, 100, GlColor.VictoryGreen)
        )
    }
    val snap = remember { SkeeRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.ballX = ballX
        snap.ballY = ballY
        snap.ballActive = ballActive == 1
        snap.gateX = gateX
        snap.passedGate = passedDoubleGate == 1
        snap.midTicketX = midTicketX
        snap.midTicketActive = midTicketActive == 1
        snap.pockets = pockets
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var animClock = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                animClock += dt * (if (isElite) 5.2f else 4f)

                gateX = 0.5f + sin(animClock * 0.85f) * 0.25f

                if (ballActive == 1) {
                    ballX += ballVx * dt
                    ballY += ballVy * dt
                    ballVx += ballSpin * dt * 1.4f
                    ballVy += 0.58f * dt

                    val depth = ((0.92f - ballY) / 0.84f).coerceIn(0f, 1f)
                    val leftWall = 0.12f + depth * 0.09f
                    val rightWall = 0.88f - depth * 0.09f
                    if (ballX < leftWall) { ballX = leftWall; ballVx = abs(ballVx) * 0.7f }
                    if (ballX > rightWall) { ballX = rightWall; ballVx = -abs(ballVx) * 0.7f }

                    if (passedDoubleGate == 0 && ballY in 0.50f..0.58f && abs(ballX - gateX) < 0.12f) {
                        passedDoubleGate = 1
                        fx.emitHit((gateX - 0.5f) * 6.2f, 0.6f, (0.54f - 0.5f) * 13.0f, GlColor.VictoryGreen, "2x GATE!!", Color(0xFF47FF9C), gateX, 0.50f, shake = 0.12f, count = 12, bigPopup = true)
                        N64SoundEngine.playPaddleBounce()
                    }

                    if (midTicketActive == 1 && hypot(ballX - midTicketX, ballY - 0.63f) < 0.09f + modifiers.ticketMagnetRadius * 0.3f) {
                        midTicketActive = 0
                        goldenTickets += 1
                        score += 90
                        onScoreDelta?.invoke(90)
                        onGoldenTicketCaught?.invoke()
                        fx.emitJackpotConfetti((midTicketX - 0.5f) * 6.2f, 0.8f, (0.63f - 0.5f) * 13.0f, "+1 TICKET!", midTicketX, 0.58f)
                        N64SoundEngine.playGoldenTicketCatch()
                    }

                    if (ballY < 0.46f && ballVy > -0.38f) {
                        val hit = pockets.firstOrNull { p -> hypot(ballX - p.x, ballY - p.y) <= p.radius }
                        if (hit != null && !(bossShieldActive && Random.nextFloat() < 0.25f)) {
                            val mult = if (passedDoubleGate == 1) 2 else 1
                            val gained = hit.points * mult
                            score += gained
                            onScoreDelta?.invoke(gained)
                            val px = (hit.x - 0.5f) * 6.2f
                            val pz = (hit.y - 0.5f) * 13.0f
                            if (hit.points >= 500) {
                                fx.emitJackpotConfetti(px, 0.9f, pz, "BULLSEYE +$gained!!", hit.x, hit.y + 0.12f)
                                N64SoundEngine.playJackpotFanfare()
                            } else {
                                fx.emitHit(px, 0.6f, pz, hit.color, "+$gained PTS!", CollectibleTokenGold, hit.x, hit.y + 0.12f, shake = 0.15f, count = 12)
                                N64SoundEngine.playSkeePocket()
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            finishBallRoll(bossMode, ballsLeft - 1, { ballsLeft = it }, {
                                ballActive = 0; ballX = 0.5f; ballY = 0.88f; passedDoubleGate = 0
                                midTicketActive = 1; midTicketX = Random.nextDouble(0.28, 0.72).toFloat()
                            }, { onRoundComplete(score, goldenTickets) })
                        }
                    }

                    if (ballY < 0.04f || (ballY > 0.94f && ballVy > 0f)) {
                        score += 50
                        onScoreDelta?.invoke(50)
                        N64SoundEngine.playPaddleBounce()
                        finishBallRoll(bossMode, ballsLeft - 1, { ballsLeft = it }, {
                            ballActive = 0; ballX = 0.5f; ballY = 0.88f; passedDoubleGate = 0
                            midTicketActive = 1; midTicketX = Random.nextDouble(0.28, 0.72).toFloat()
                        }, { onRoundComplete(score, goldenTickets) })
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
                midLabel = "SKEE-BALLS: $ballsLeft",
                rightLabel = if (passedDoubleGate == 1) "2x ACTIVE! • ${goldenTickets}T" else "SWIPE UP! • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip) {
                    var dragDx = 0f
                    var dragDy = 0f
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragDx = 0f; dragDy = 0f
                            if (ballActive == 0) ballX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.22f, 0.78f)
                        },
                        onDrag = { change, drag -> change.consume(); dragDx += drag.x; dragDy += drag.y },
                        onDragEnd = {
                            if (ballActive == 0 && dragDy < -30f) {
                                val upSpeed = (-dragDy / size.height.coerceAtLeast(1)).coerceIn(0.25f, 0.95f)
                                val sideRatio = (dragDx / size.width.coerceAtLeast(1)) * (if (mirrorFlip) -1f else 1f)
                                ballVy = -(0.88f + upSpeed * 0.78f) * tuning.skeeSwipePowerScale
                                ballVx = sideRatio * 0.55f
                                ballSpin = sideRatio * 1.15f * tuning.skeeSpinCurveScale
                                ballActive = 1
                                N64SoundEngine.playClawGrab()
                            }
                        }
                    )
                }
        ) {
            // LIVE OPENGL ES 2.0 3D WOODGRAIN SKEE-BALL ALLEY!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val laneW = 6.2f
                val laneL = 13.0f
                fun toWx(nx: Float) = (nx - 0.5f) * laneW
                fun toWz(ny: Float) = (ny - 0.5f) * laneL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.08f, 0.04f, 0.18f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 7.4f + shy,
                    eyeZ = 10.6f,
                    centerX = shx * 0.5f,
                    centerY = 0.2f + shy * 0.4f,
                    centerZ = -0.8f,
                    fogColor = GlColor(0.14f, 0.06f, 0.25f),
                    fogStart = 12f,
                    fogEnd = 30f
                )

                // Wooden 3D Alley Ramp + Carnival Striped Backboard + Skylight Arch + Side Rails
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(laneW, 0.5f, laneL + 1.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 1.45f, -(laneL * 0.5f + 0.55f))
                ctx.scale(laneW + 1.0f, 3.2f, 0.45f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.95f, 0.88f, 0.96f), GlColor.Gold, 0.5f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.8f, -1.5f)
                ctx.scale(laneW * 0.56f, 3.0f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (laneW * 0.5f + 0.24f), 0.15f, 0f)
                    ctx.scale(0.36f, 0.65f, laneL + 1.0f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Magenta, GlColor.Gold, 0.7f, N64Pattern.NEON_CRT)
                    ctx.pop()
                }

                // Glowing 3D Chattering Target Pockets at the far ramp end!
                snap.pockets.forEach { p ->
                    val px = toWx(p.x)
                    val pz = toWz(p.y)
                    val pr = p.radius * laneW * 1.15f
                    ctx.drawContactShadow(px, -0.07f, pz, pr * 1.1f, pr * 1.1f, 0.48f)
                    ctx.push()
                    ctx.translate(px, 0.10f, pz)
                    ctx.scale(pr, 0.26f, pr)
                    ctx.drawMesh(ctx.meshes.thickTorus, p.color, GlColor.Cream, 1.0f, N64Pattern.NEON_CRT, emissive = 0.22f)
                    ctx.pop()
                    ctx.push()
                    ctx.translate(px, 0.36f, pz - pr * 0.7f)
                    N64CharacterRigs.drawGooglyEyes3D(ctx, spacing = 0.34f * tuning.googlyEyeScale, radius = 0.14f * tuning.googlyEyeScale, mood = if (p.points >= 1000) EyeMood.HAPPY else EyeMood.CHEEKY)
                    ctx.pop()
                }

                // Roving 3D 2x Neon Gate Arch
                ctx.push()
                ctx.translate(toWx(snap.gateX), 0.32f, toWz(0.54f))
                ctx.scale(1.4f, 0.28f, 0.28f)
                ctx.drawMesh(ctx.meshes.box, if (snap.passedGate) GlColor.VictoryGreen else GlColor.Cyan, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.35f)
                ctx.pop()

                // Mid-Ramp Fluttering 3D Golden Ticket + Contact Shadow
                if (snap.midTicketActive) {
                    val tx = toWx(snap.midTicketX); val tz = toWz(0.63f)
                    ctx.drawContactShadow(tx, -0.07f, tz, 0.45f, 0.45f, 0.44f)
                    ctx.push()
                    ctx.translate(tx, 0.55f, tz)
                    ctx.scale(0.68f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Gleaming Metallic 3D Skee-Ball rolling up the ramp + Grounded Contact Shadow!
                val bx = toWx(snap.ballX); val bz = toWz(snap.ballY)
                ctx.drawContactShadow(bx, -0.07f, bz, 0.42f, 0.42f, 0.62f)
                ctx.push()
                ctx.translate(bx, 0.34f, bz)
                if (snap.ballActive) ctx.rotate(-t * 360f, 1f, 0f, 0f)
                ctx.scale(0.36f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Orange, GlColor.Gold, 1.0f, N64Pattern.METALLIC)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            if (ballActive == 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bx = ballX * size.width
                    val by = ballY * size.height
                    drawLine(
                        color = KazooElectricCyan.copy(alpha = 0.55f),
                        start = Offset(bx, by),
                        end = Offset(bx, by - size.height * 0.16f),
                        strokeWidth = 5f
                    )
                }
            }
        }
    }
}

private inline fun finishBallRoll(
    bossMode: Boolean,
    ballsLeft: Int,
    updateBalls: (Int) -> Unit,
    resetBall: () -> Unit,
    onDone: () -> Unit
) {
    if (!bossMode && ballsLeft <= 0) {
        updateBalls(0)
        onDone()
    } else {
        updateBalls(ballsLeft.coerceAtLeast(1))
        resetBall()
    }
}
