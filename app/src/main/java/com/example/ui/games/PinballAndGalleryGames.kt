package com.example.ui.games

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.example.physics.FixedTimestepLoop
import com.example.physics.N64PhysicsSolvers
import com.example.physics.RigidBody3D
import com.example.ui.components.N64ArcadeButton
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.MascotBerryMagenta
import com.example.ui.theme.N64NightIndigo
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

private data class PinBallSnap(val x: Float, val y: Float)
private data class PinBumper(val x: Float, val y: Float, val color: GlColor, var flash: Float = 0f)
private data class DropTarget(val x: Float, val y: Float, var down: Boolean = false)

private class PinballRenderSnapshot {
    @Volatile var balls: List<PinBallSnap> = emptyList()
    @Volatile var bumpers: List<PinBumper> = emptyList()
    @Volatile var targets: List<DropTarget> = emptyList()
    @Volatile var leftFlipTimer: Float = 0f
    @Volatile var rightFlipTimer: Float = 0f
    @Volatile var ticketX: Float = 0.5f
    @Volatile var ticketY: Float = 0.52f
    @Volatile var ticketActive: Boolean = true
}

/**
 * 7. BUMPER-CASTLE PINBALL (120Hz Rigid-Body Bumper & Swept-Flipper Solver + Warm Rareware Castle Table!)
 */
@Composable
fun PinballTableGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.pinballRoundSeconds) }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges + 1) }
    var activeBallCount by remember { mutableIntStateOf(1) }

    var leftFlipTimer by remember { mutableFloatStateOf(0f) }
    var rightFlipTimer by remember { mutableFloatStateOf(0f) }
    var ticketX by remember { mutableFloatStateOf(0.5f) }
    var ticketY by remember { mutableFloatStateOf(0.52f) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val physicsLoop = remember { FixedTimestepLoop() }
    val balls = remember { mutableListOf<RigidBody3D>() }
    val bumpers = remember {
        mutableListOf(
            PinBumper(0.32f, 0.30f, GlColor.KazooieRed),
            PinBumper(0.68f, 0.30f, GlColor.BanjoCobalt),
            PinBumper(0.50f, 0.43f, GlColor.JiggyGold)
        )
    }
    val targets = remember {
        mutableListOf(
            DropTarget(0.28f, 0.14f),
            DropTarget(0.50f, 0.12f),
            DropTarget(0.72f, 0.14f)
        )
    }
    val snap = remember { PinballRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun launchBall(extraSpread: Float = 0f) {
        balls += RigidBody3D(
            x = (0.5f + extraSpread * 0.18f).coerceIn(0.2f, 0.8f),
            z = 0.70f,
            vx = (Random.nextFloat() - 0.5f) * 0.65f + extraSpread * 0.3f,
            vz = -1.18f,
            radius = 0.036f,
            restitution = 0.90f
        )
    }

    fun syncSnap() {
        snap.balls = balls.map { PinBallSnap(it.x, it.z) }
        snap.bumpers = bumpers.map { it.copy() }
        snap.targets = targets.map { it.copy() }
        snap.leftFlipTimer = leftFlipTimer
        snap.rightFlipTimer = rightFlipTimer
        snap.ticketX = ticketX
        snap.ticketY = ticketY
        snap.ticketActive = ticketActive == 1
        activeBallCount = balls.size
    }

    LaunchedEffect(Unit) {
        balls.clear()
        val initCount = (1 + modifiers.extraBallsOrShots / 2).coerceIn(1, 3)
        repeat(initCount) { idx -> launchBall((idx - (initCount - 1) * 0.5f)) }
        syncSnap()
    }

    fun fireFlipper(isLeftRaw: Boolean) {
        val isLeft = if (mirrorFlip) !isLeftRaw else isLeftRaw
        if (isLeft) leftFlipTimer = 0.19f else rightFlipTimer = 0.19f
        N64SoundEngine.playPaddleBounce()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val reach = (0.28f * modifiers.paddleAndReachScale).coerceIn(0.22f, 0.42f)
        balls.forEach { b ->
            val inFlipZone = b.z in 0.74f..0.93f && ((isLeft && b.x < 0.50f + reach * 0.25f) || (!isLeft && b.x > 0.50f - reach * 0.25f))
            if (inFlipZone) {
                b.vz = -(1.18f + Random.nextFloat() * 0.26f) * tuning.pinballBumperBounce
                b.vx = (if (isLeft) 0.42f else -0.42f) + (b.x - 0.5f) * 1.15f
                score += 25
                onScoreDelta?.invoke(25)
                fx.emitHit((b.x - 0.5f) * 7.0f, 0.45f, (b.z - 0.5f) * 12.2f, GlColor.Gold, "+25 FLIP!", CollectibleTokenGold, b.x, b.z, shake = 0.09f, count = 7)
                N64SoundEngine.playSkeePocket()
            }
        }
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var ticketRespawn = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                val scaledDt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.24f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                if (leftFlipTimer > 0f) leftFlipTimer = (leftFlipTimer - rawDt).coerceAtLeast(0f)
                if (rightFlipTimer > 0f) rightFlipTimer = (rightFlipTimer - rawDt).coerceAtLeast(0f)
                bumpers.forEach { if (it.flash > 0f) it.flash = (it.flash - rawDt * 4f).coerceAtLeast(0f) }

                if (ticketActive == 0) {
                    ticketRespawn -= scaledDt
                    if (ticketRespawn <= 0f) {
                        ticketActive = 1
                        ticketX = Random.nextDouble(0.24, 0.76).toFloat()
                        ticketY = Random.nextDouble(0.36, 0.62).toFloat()
                    }
                }

                val gravity = 1.25f * tuning.pinballGravityScale * (if (isElite) 1.12f else 1.0f)
                physicsLoop.advance(scaledDt) { dt ->
                    val iter = balls.iterator()
                    while (iter.hasNext()) {
                        val b = iter.next()
                        b.vz += gravity * dt
                        b.x += b.vx * dt
                        b.z += b.vz * dt

                        if (b.x < 0.08f) { b.x = 0.08f; b.vx = abs(b.vx) * 0.88f }
                        if (b.x > 0.92f) { b.x = 0.92f; b.vx = -abs(b.vx) * 0.88f }
                        if (b.z < 0.06f) { b.z = 0.06f; b.vz = abs(b.vz) * 0.88f }

                        // Solid slanted funnel guide rails into flippers!
                        N64PhysicsSolvers.solveCircleSegmentImpulse(b, 0.08f, 0.73f, 0.24f, 0.85f, thickness = 0.018f, restitution = 0.65f)
                        N64PhysicsSolvers.solveCircleSegmentImpulse(b, 0.92f, 0.73f, 0.76f, 0.85f, thickness = 0.018f, restitution = 0.65f)

                        // Swept articulated 3D flipper collision segments!
                        val lTipZ = if (leftFlipTimer > 0f) 0.79f else 0.88f
                        val rTipZ = if (rightFlipTimer > 0f) 0.79f else 0.88f
                        N64PhysicsSolvers.solveCircleSegmentImpulse(
                            b, 0.24f, 0.85f, 0.44f, lTipZ,
                            segVelX = 0.12f,
                            segVelZ = if (leftFlipTimer > 0f) -1.25f * tuning.pinballBumperBounce else 0f,
                            thickness = 0.022f,
                            restitution = 0.88f
                        )
                        N64PhysicsSolvers.solveCircleSegmentImpulse(
                            b, 0.76f, 0.85f, 0.56f, rTipZ,
                            segVelX = -0.12f,
                            segVelZ = if (rightFlipTimer > 0f) -1.25f * tuning.pinballBumperBounce else 0f,
                            thickness = 0.022f,
                            restitution = 0.88f
                        )

                        // 3D Mushroom Bumpers with static-pin impulse & kick boost!
                        bumpers.forEach { bmp ->
                            if (N64PhysicsSolvers.solveCircleStaticPinImpulse(
                                    ball = b,
                                    pinX = bmp.x,
                                    pinZ = bmp.y,
                                    pinRadius = 0.064f,
                                    restitution = 0.92f,
                                    kickBoost = 0.42f * tuning.pinballBumperBounce
                                )
                            ) {
                                bmp.flash = 1.0f
                                if (!(bossShieldActive && Random.nextFloat() < 0.25f)) {
                                    score += 65
                                    onScoreDelta?.invoke(65)
                                    fx.emitHit((bmp.x - 0.5f) * 7.0f, 0.55f, (bmp.y - 0.5f) * 12.2f, bmp.color, "+65 BOING!", CollectibleTokenGold, bmp.x, bmp.y, shake = 0.14f, count = 10)
                                }
                                N64SoundEngine.playSkeePocket()
                            }
                        }

                        // Top Drop-Targets -> Trigger MULTIBALL when all 3 knocked down!
                        targets.forEach { tg ->
                            if (!tg.down && hypot(b.x - tg.x, b.z - tg.y) < 0.085f) {
                                tg.down = true
                                b.vz = abs(b.vz).coerceAtLeast(0.4f)
                                score += 110
                                onScoreDelta?.invoke(110)
                                fx.emitHit((tg.x - 0.5f) * 7.0f, 0.55f, (tg.y - 0.5f) * 12.2f, GlColor.GlitchLime, "TARGET +110!", KazooElectricCyan, tg.x, tg.y + 0.08f, shake = 0.13f, count = 10)
                                N64SoundEngine.playBrickChomp()
                            }
                        }
                        if (targets.all { it.down }) {
                            targets.forEach { it.down = false }
                            score += 240
                            onScoreDelta?.invoke(240)
                            fx.emitJackpotConfetti(0f, 1.0f, -2.0f, "MULTIBALL +240!!", 0.5f, 0.28f)
                            N64SoundEngine.playSpecialBlast()
                            if (balls.size < 4) launchBall(0.4f)
                        }

                        // Mid-table Floating Golden Ticket
                        if (ticketActive == 1 && hypot(b.x - ticketX, b.z - ticketY) < 0.095f + modifiers.ticketMagnetRadius * 0.25f) {
                            ticketActive = 0
                            ticketRespawn = 3.2f
                            goldenTickets += 1
                            score += 120
                            onScoreDelta?.invoke(120)
                            onGoldenTicketCaught?.invoke()
                            fx.emitJackpotConfetti((ticketX - 0.5f) * 7.0f, 0.8f, (ticketY - 0.5f) * 12.2f, "+1 TICKET!", ticketX, ticketY)
                            N64SoundEngine.playGoldenTicketCatch()
                        }

                        // Center drain check
                        if (b.z > 0.96f) {
                            if (shieldsLeft > 0 || tuning.godMode) {
                                if (!tuning.godMode) shieldsLeft -= 1
                                b.z = 0.78f
                                b.vz = -1.18f
                                N64SoundEngine.playPaddleBounce()
                            } else {
                                iter.remove()
                            }
                        }
                    }

                    // Pinball-to-pinball elastic multiball collisions!
                    for (i in 0 until balls.size) {
                        for (j in i + 1 until balls.size) {
                            N64PhysicsSolvers.solveCircleCircleImpulse(balls[i], balls[j], restitution = 0.92f)
                        }
                    }
                }

                if (balls.isEmpty()) {
                    launchBall()
                    if (!tuning.godMode) score = (score - 40).coerceAtLeast(0)
                }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "BALLS: ${activeBallCount}x • SHLD: $shieldsLeft",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip) {
                    detectTapGestures { offset ->
                        fireFlipper(offset.x < size.width * 0.5f)
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val boardW = 7.0f
                val boardL = 12.2f
                fun toWx(nx: Float) = (nx - 0.5f) * boardW
                fun toWz(ny: Float) = (ny - 0.5f) * boardL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.20f, 0.12f, 0.10f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 11.4f + shy,
                    eyeZ = 8.4f,
                    centerX = shx * 0.5f,
                    centerY = shy * 0.4f,
                    centerZ = 0.6f,
                    fogColor = GlColor(0.32f, 0.20f, 0.15f),
                    fogStart = 13f,
                    fogEnd = 34f
                )
                ctx.setPointLight(0, 0f, 3.0f, -2.0f, GlColor.WarmLantern, radius = 9.5f)
                ctx.setPointLight(1, 0f, 2.2f, 3.8f, GlColor.BanjoCobalt, radius = 7.0f)

                // Slanted 3D Storybook Castle Pinball Table + Brass Arch & Timber Side Rails
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(boardW + 0.5f, 0.5f, boardL + 0.6f)
                ctx.drawMesh(ctx.meshes.box, GlColor.HoneyOak, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.9f, -(boardL * 0.5f + 0.45f))
                ctx.scale(boardW + 1.0f, 2.2f, 0.45f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Terracotta, GlColor.Gold, 0.45f, N64Pattern.BRICK_WALL)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.9f, -(boardL * 0.5f + 0.25f))
                ctx.scale(boardW * 0.56f, 2.4f, 0.55f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Brass, GlColor.WarmLantern, 0.9f, N64Pattern.HONEYCOMB_BRASS)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (boardW * 0.5f + 0.2f), 0.15f, 0f)
                    ctx.scale(0.32f, 0.6f, boardL + 0.6f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Brass, GlColor.WarmLantern, 0.9f, N64Pattern.METALLIC)
                    ctx.pop()
                }

                snap.bumpers.forEach { bmp ->
                    val bx = toWx(bmp.x); val bz = toWz(bmp.y)
                    ctx.drawContactShadow(bx, -0.07f, bz, 0.88f, 0.88f, 0.56f)
                    ctx.push()
                    ctx.translate(bx, 0.12f, bz)
                    ctx.scale(0.82f)
                    N64CharacterRigs.draw3DMushroomBumper(ctx, bmp.color, bmp.flash, t)
                    ctx.pop()
                }

                snap.targets.forEach { tg ->
                    ctx.push()
                    ctx.translate(toWx(tg.x), if (tg.down) -0.05f else 0.30f, toWz(tg.y))
                    ctx.scale(0.85f, if (tg.down) 0.12f else 0.56f, 0.28f)
                    ctx.drawMesh(ctx.meshes.box, if (tg.down) GlColor.Charcoal else GlColor.GlitchLime, GlColor.Gold, 0.9f, emissive = if (tg.down) 0f else 0.25f)
                    ctx.pop()
                }

                if (snap.ticketActive) {
                    val tx = toWx(snap.ticketX); val tz = toWz(snap.ticketY)
                    ctx.drawContactShadow(tx, -0.07f, tz, 0.45f, 0.45f, 0.44f)
                    ctx.push()
                    ctx.translate(tx, 0.52f, tz)
                    ctx.scale(0.68f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Left & Right Articulated 3D Brass Flippers!
                val lAngle = if (snap.leftFlipTimer > 0f) 32f else -24f
                ctx.push()
                ctx.translate(toWx(0.24f), 0.22f, toWz(0.85f))
                ctx.rotate(lAngle, 0f, 1f, 0f)
                ctx.translate(0.75f, 0f, 0f)
                ctx.scale(1.65f, 0.34f, 0.36f)
                ctx.drawMesh(ctx.meshes.box, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                ctx.pop()

                val rAngle = if (snap.rightFlipTimer > 0f) -32f else 24f
                ctx.push()
                ctx.translate(toWx(0.76f), 0.22f, toWz(0.85f))
                ctx.rotate(rAngle, 0f, 1f, 0f)
                ctx.translate(-0.75f, 0f, 0f)
                ctx.scale(1.65f, 0.34f, 0.36f)
                ctx.drawMesh(ctx.meshes.box, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                ctx.pop()

                snap.balls.forEach { b ->
                    val bx = toWx(b.x); val bz = toWz(b.y)
                    ctx.drawContactShadow(bx, -0.07f, bz, 0.34f, 0.34f, 0.58f)
                    ctx.push()
                    ctx.translate(bx, 0.28f, bz)
                    ctx.scale(0.28f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.Chrome, GlColor.White, 1.0f, N64Pattern.METALLIC, emissive = 0.20f)
                    ctx.pop()
                }

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                N64ArcadeButton(
                    onClick = { fireFlipper(true) },
                    containerColor = MascotBerryMagenta,
                    contentColor = CollectibleTokenGold,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("pinball_left_flipper")
                ) { Text("◀ LEFT FLIP", style = MaterialTheme.typography.headlineSmall) }

                N64ArcadeButton(
                    onClick = { fireFlipper(false) },
                    containerColor = KazooElectricCyan,
                    contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("pinball_right_flipper")
                ) { Text("RIGHT FLIP ▶", style = MaterialTheme.typography.headlineSmall) }
            }
        }
    }
}


private data class GalleryTarget(
    var x: Float,
    val row: Int, // 0=top, 1=mid, 2=bottom
    val kind: Int, // 0=duck, 1=armored tin duck, 2=bullseye, 3=TNT bomb, 4=golden ticket
    var hp: Int,
    val vx: Float
)

private class GalleryRenderSnapshot {
    @Volatile var targets: List<GalleryTarget> = emptyList()
}

/**
 * 8. QUACK-SHOT GALLERY (Real-Time OpenGL ES 2.0 3D Carnival Shooting Gallery!)
 * 3 conveyor tiers of sculpted 3D ducks, armored 2-tap tin ducks, bullseyes, dynamite & Golden Tickets!
 */
@Composable
fun ShootingGalleryGame(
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
    var streak by remember { mutableIntStateOf(1) }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges) }
    var timeLeft by remember { mutableFloatStateOf(tuning.galleryRoundSeconds) }

    val targets = remember { mutableListOf<GalleryTarget>() }
    val snap = remember { GalleryRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() { snap.targets = targets.map { it.copy() } }

    fun spawnTarget(row: Int) {
        val dir = if (row % 2 == 0) 1f else -1f
        val startX = if (dir > 0f) -0.06f else 1.06f
        val r = Random.nextFloat()
        val armChance = (tuning.galleryArmoredChance + if (isElite) 0.16f else 0f).coerceAtMost(0.55f)
        val kind = when {
            r < 0.12f + modifiers.ticketMagnetRadius * 0.15f -> 4 // Golden Ticket
            r < 0.28f -> 3 // Dynamite bomb
            r < 0.28f + armChance -> 1 // Armored tin duck
            r < 0.72f -> 0 // Yellow duck
            else -> 2 // Bullseye
        }
        val speed = (0.24f + row * 0.06f) * tuning.galleryTrackSpeed * (1f + (zoneDifficulty - 1) * 0.12f)
        targets += GalleryTarget(startX, row, kind, if (kind == 1) 2 else 1, dir * speed)
    }

    LaunchedEffect(Unit) {
        targets.clear()
        for (r in 0..2) {
            spawnTarget(r)
            targets.last().x = 0.25f + r * 0.22f
        }
        syncSnap()
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var spawnTimer = 0.4f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.24f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                val iter = targets.iterator()
                while (iter.hasNext()) {
                    val tg = iter.next()
                    tg.x += tg.vx * dt
                    if (tg.x < -0.14f || tg.x > 1.14f) iter.remove()
                }

                spawnTimer -= dt
                if (spawnTimer <= 0f && targets.size < 10) {
                    spawnTimer = (0.62f - zoneDifficulty * 0.05f).coerceAtLeast(0.26f)
                    spawnTarget(Random.nextInt(3))
                }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "STREAK: ${streak}x",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip) {
                    detectTapGestures { tap ->
                        val rawNx = tap.x / size.width.coerceAtLeast(1)
                        val nx = if (mirrorFlip) 1f - rawNx else rawNx
                        val ny = tap.y / size.height.coerceAtLeast(1)
                        val tappedRow = when {
                            ny < 0.36f -> 0
                            ny < 0.67f -> 1
                            else -> 2
                        }
                        val hitRadius = (0.12f * modifiers.paddleAndReachScale).coerceIn(0.09f, 0.22f)
                        val hit = targets.filter { it.row == tappedRow }.minByOrNull { abs(it.x - nx) }
                        if (hit != null && abs(hit.x - nx) <= hitRadius) {
                            val rowYs = floatArrayOf(2.45f, 0.2f, -2.05f)
                            val wx = (hit.x - 0.5f) * 7.8f
                            val wy = rowYs[hit.row]
                            if (hit.kind == 3) {
                                targets.remove(hit)
                                if (shieldsLeft > 0 || tuning.godMode) {
                                    if (!tuning.godMode) shieldsLeft -= 1
                                    fx.emitHit(wx, wy, 0.2f, GlColor.Cyan, "SHIELDED!", KazooElectricCyan, hit.x, ny, shake = 0.14f)
                                    N64SoundEngine.playPaddleBounce()
                                } else {
                                    streak = 1
                                    score = (score - 95).coerceAtLeast(0)
                                    fx.emitExplosion(wx, wy, 0.2f, "DYNAMITE! -95", Color(0xFFFF4B4B), hit.x, ny)
                                    N64SoundEngine.playExplosion()
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            } else if (!(bossShieldActive && Random.nextFloat() < 0.25f)) {
                                hit.hp -= 1
                                if (hit.hp <= 0) {
                                    targets.remove(hit)
                                    val basePts = when (hit.kind) {
                                        4 -> 150
                                        1 -> 130
                                        2 -> 105
                                        else -> 75
                                    }
                                    val gained = basePts * streak.coerceAtMost(4)
                                    score += gained
                                    onScoreDelta?.invoke(gained)
                                    streak = (streak + 1).coerceAtMost(4)
                                    if (hit.kind == 4) {
                                        goldenTickets += 1
                                        onGoldenTicketCaught?.invoke()
                                        fx.emitJackpotConfetti(wx, wy, 0.2f, "+$gained +TICKET!!", hit.x, ny)
                                        N64SoundEngine.playGoldenTicketCatch()
                                    } else {
                                        fx.emitHit(
                                            wx, wy, 0.2f,
                                            color = if (hit.kind == 2) GlColor.BombRed else GlColor.Gold,
                                            popupText = "QUACK +$gained (${streak}x)",
                                            popupColor = if (streak >= 3) CollectibleTokenGold else KazooElectricCyan,
                                            screenNx = hit.x, screenNy = ny,
                                            shake = 0.13f, count = 11, bigPopup = streak >= 3
                                        )
                                        N64SoundEngine.playBotWhack()
                                    }
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else {
                                    score += 35
                                    onScoreDelta?.invoke(35)
                                    fx.emitHit(wx, wy, 0.2f, GlColor.Chrome, "TING! +35", KazooElectricCyan, hit.x, ny, shake = 0.10f, count = 7)
                                    N64SoundEngine.playPaddleBounce()
                                }
                            }
                            syncSnap()
                        } else {
                            streak = 1
                            N64SoundEngine.playLaserPew()
                        }
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val wSpan = 7.8f
                fun toWx(nx: Float) = (nx - 0.5f) * wSpan
                val rowYs = floatArrayOf(2.45f, 0.2f, -2.05f)

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.08f, 0.04f, 0.17f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 0.4f + shy,
                    eyeZ = 11.4f,
                    centerX = shx * 0.5f,
                    centerY = 0.2f + shy * 0.5f,
                    centerZ = 0f,
                    fogColor = GlColor(0.16f, 0.06f, 0.22f),
                    fogStart = 12f,
                    fogEnd = 28f
                )

                // Back red-and-cream striped carnival booth tent wall + top marquee canopy
                ctx.push()
                ctx.translate(0f, 0.2f, -2.0f)
                ctx.scale(9.4f, 9.6f, 0.3f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.90f, 0.72f, 0.80f), GlColor.Gold, 0.3f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 4.3f, -0.8f)
                ctx.scale(9.4f, 0.85f, 1.8f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                ctx.pop()

                // 3 Tiered Wooden Carnival Conveyor Shelves
                for (r in 0..2) {
                    ctx.push()
                    ctx.translate(0f, rowYs[r] - 0.65f, -0.2f)
                    ctx.scale(8.8f, 0.38f, 1.4f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.5f, N64Pattern.WOODGRAIN)
                    ctx.pop()
                }

                // Scrolling 3D Carnival Ducks, Bullseyes, TNT & Golden Tickets + Shelf Shadows!
                snap.targets.forEach { tg ->
                    val tx = toWx(tg.x)
                    ctx.drawContactShadow(tx, rowYs[tg.row] - 0.44f, 0.1f, 0.58f, 0.44f, 0.50f)
                    ctx.push()
                    ctx.translate(tx, rowYs[tg.row], 0.1f)
                    if (tg.vx < 0f && tg.kind <= 1) ctx.rotate(180f, 0f, 1f, 0f)
                    ctx.scale(0.92f)
                    N64CharacterRigs.draw3DGalleryTarget(ctx, tg.kind, tg.hp, t + tg.x * 4f, tuning.googlyEyeScale)
                    ctx.pop()
                }

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)
        }
    }
}
