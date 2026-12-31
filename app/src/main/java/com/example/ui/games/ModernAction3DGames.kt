package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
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
import com.example.physics.FixedTimestepLoop
import com.example.physics.N64PhysicsSolvers
import com.example.physics.RigidBody3D
import com.example.physics.SwipeVelocityTracker
import com.example.ui.components.EyeMood
import com.example.ui.components.N64ArcadeButton
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.TikiJungleOrange
import com.example.ui.theme.WarmPaperCream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// =================================================================================================
// 14. CROSSY-HOPPER 64 (3D Toy Bumper-Kart Lanes & Animated River Logs!)
// =================================================================================================

private data class HopperMover(var x: Float, val lane: Int, val width: Float, val speed: Float, val isLog: Boolean, val color: GlColor)

private class HopperRenderSnapshot {
    @Volatile var playerX: Float = 0.5f
    @Volatile var playerLane: Int = 0
    @Volatile var hopArc: Float = 0f
    @Volatile var movers: List<HopperMover> = emptyList()
    @Volatile var ticketX: Float = 0.5f
    @Volatile var ticketLane: Int = 3
    @Volatile var ticketActive: Boolean = true
}

@Composable
fun ArcadeHopperGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.hopperRoundSeconds) }
    var crossings by remember { mutableIntStateOf(0) }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges + 1) }

    var playerX by remember { mutableFloatStateOf(0.5f) }
    var playerLane by remember { mutableIntStateOf(0) } // 0=start grass, 1..2=road, 3=median, 4..5=river logs, 6=goal!
    var maxLaneThisCrossing by remember { mutableIntStateOf(0) }
    var hopAnim by remember { mutableFloatStateOf(0f) }
    var ticketX by remember { mutableFloatStateOf(0.45f) }
    var ticketLane by remember { mutableIntStateOf(3) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val movers = remember { mutableListOf<HopperMover>() }
    val snap = remember { HopperRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun laneToWz(lane: Int) = 4.8f - lane * 1.6f
    fun xToWx(nx: Float) = (nx - 0.5f) * 7.6f

    fun populateLanes() {
        movers.clear()
        val spdScale = tuning.hopperTrafficSpeed * (1f + (zoneDifficulty - 1) * 0.14f + crossings * 0.08f)
        // Lane 1 & 2: Toy bumper-karts
        movers += HopperMover(0.18f, 1, 0.16f, 0.28f * spdScale, false, GlColor.KazooieRed)
        movers += HopperMover(0.68f, 1, 0.16f, 0.28f * spdScale, false, GlColor.BanjoCobalt)
        movers += HopperMover(0.32f, 2, 0.18f, -0.34f * spdScale, false, GlColor.TavernAmber)
        movers += HopperMover(0.84f, 2, 0.18f, -0.34f * spdScale, false, GlColor.PlumBerry)
        // Lane 4 & 5: Wooden river logs over animated water
        movers += HopperMover(0.22f, 4, 0.26f, 0.24f * spdScale, true, GlColor.WarmWood)
        movers += HopperMover(0.74f, 4, 0.26f, 0.24f * spdScale, true, GlColor.WarmWood)
        movers += HopperMover(0.18f, 5, 0.25f, -0.26f * spdScale, true, GlColor.HoneyOak)
        movers += HopperMover(0.68f, 5, 0.25f, -0.26f * spdScale, true, GlColor.HoneyOak)
    }

    fun syncSnap() {
        snap.playerX = playerX
        snap.playerLane = playerLane
        snap.hopArc = hopAnim
        snap.movers = movers.map { it.copy() }
        snap.ticketX = ticketX
        snap.ticketLane = ticketLane
        snap.ticketActive = ticketActive == 1
    }

    fun hopPlayer(dxStep: Float, dLane: Int) {
        val dirX = if (mirrorFlip) -dxStep else dxStep
        playerX = (playerX + dirX).coerceIn(0.10f, 0.90f)
        playerLane = (playerLane + dLane).coerceIn(0, 6)
        hopAnim = 1.0f
        N64SoundEngine.playJumpBoing()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        if (playerLane > maxLaneThisCrossing) {
            maxLaneThisCrossing = playerLane
            val pts = 85
            score += pts
            onScoreDelta?.invoke(pts)
            fx.emitHit(xToWx(playerX), 0.7f, laneToWz(playerLane), GlColor.JiggyGold, "+$pts HOP!", CollectibleTokenGold, playerX, 0.76f - playerLane * 0.10f, shake = 0.06f, count = 7)
        }
        if (playerLane >= 6) {
            crossings += 1
            val bonus = 240
            score += bonus
            onScoreDelta?.invoke(bonus)
            fx.emitJackpotConfetti(xToWx(playerX), 1.0f, laneToWz(6), "CROSSING +$bonus!!", playerX, 0.22f)
            N64SoundEngine.playJackpotFanfare()
            playerLane = 0
            maxLaneThisCrossing = 0
            playerX = 0.5f
            ticketActive = 1
            ticketLane = listOf(1, 2, 3, 4, 5).random()
            ticketX = Random.nextDouble(0.24, 0.76).toFloat()
            populateLanes()
        }
        syncSnap()
    }

    LaunchedEffect(Unit) { populateLanes(); syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.24f else 1f) *
                    (if (modifiers.slowMoActive) 0.74f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                if (hopAnim > 0f) hopAnim = (hopAnim - rawDt * 6.5f).coerceAtLeast(0f)

                movers.forEach { m ->
                    m.x += m.speed * dt
                    if (m.speed > 0f && m.x > 1.22f) m.x = -0.22f
                    if (m.speed < 0f && m.x < -0.22f) m.x = 1.22f
                }

                // Golden ticket pickup
                if (ticketActive == 1 && playerLane == ticketLane && abs(playerX - ticketX) < 0.14f + modifiers.ticketMagnetRadius * 0.2f) {
                    ticketActive = 0
                    goldenTickets += 1
                    score += 110
                    onScoreDelta?.invoke(110)
                    onGoldenTicketCaught?.invoke()
                    fx.emitJackpotConfetti(xToWx(ticketX), 0.9f, laneToWz(ticketLane), "+1 TICKET!", ticketX, 0.5f)
                    N64SoundEngine.playGoldenTicketCatch()
                }

                // Road collision check (lanes 1..2)
                var splat = false
                if (playerLane == 1 || playerLane == 2) {
                    val hitKart = movers.any { it.lane == playerLane && abs(it.x - playerX) < it.width * 0.55f }
                    if (hitKart && !(bossShieldActive && Random.nextFloat() < 0.2f)) splat = true
                }
                // River log riding check (lanes 4..5)
                if (playerLane == 4 || playerLane == 5) {
                    val ridingLog = movers.firstOrNull { it.lane == playerLane && abs(it.x - playerX) < it.width * 0.62f * modifiers.paddleAndReachScale.coerceAtMost(1.3f) }
                    if (ridingLog != null) {
                        playerX = (playerX + ridingLog.speed * dt).coerceIn(0.06f, 0.94f)
                    } else if (hopAnim <= 0.1f) {
                        splat = true
                    }
                }

                if (splat) {
                    val wx = xToWx(playerX); val wz = laneToWz(playerLane)
                    if (shieldsLeft > 0 || tuning.godMode) {
                        if (!tuning.godMode) shieldsLeft -= 1
                        playerLane = 0; playerX = 0.5f
                        fx.emitHit(wx, 0.7f, wz, GlColor.Cyan, "SHIELD SAVE!", KazooElectricCyan, 0.5f, 0.6f, shake = 0.12f)
                        N64SoundEngine.playPaddleBounce()
                    } else {
                        score = (score - 60).coerceAtLeast(0)
                        playerLane = 0; playerX = 0.5f
                        fx.emitExplosion(wx, 0.7f, wz, "SPLAT! -60", Color(0xFFFF5252), 0.5f, 0.6f)
                        N64SoundEngine.playBombHiss()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                midLabel = "CROSSINGS: $crossings • SHLD: $shieldsLeft",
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
                        val nx = offset.x / size.width.coerceAtLeast(1)
                        when {
                            nx < 0.27f -> hopPlayer(-0.15f, 0)
                            nx > 0.73f -> hopPlayer(0.15f, 0)
                            else -> hopPlayer(0f, 1)
                        }
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor.StorybookSky,
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 9.2f + shy,
                    eyeZ = 9.4f,
                    centerX = shx * 0.4f,
                    centerY = 0f,
                    centerZ = 0f,
                    fogColor = GlColor(0.92f, 0.84f, 0.66f),
                    fogStart = 15f,
                    fogEnd = 42f
                )
                ctx.drawSkyDome(t, GlColor(0.24f, 0.58f, 0.94f), GlColor(1.0f, 0.88f, 0.64f), cloudPuffs = 4)
                ctx.setPointLight(0, 0f, 4.0f, laneToWz(6), GlColor.JiggyGold, radius = 9f)

                // Draw 7 Storybook Lanes: Grass, Cobble Road, Median, Animated Water River, Golden Finish!
                for (lane in 0..6) {
                    val lz = laneToWz(lane)
                    val (col, pat) = when (lane) {
                        0, 3 -> GlColor.SpiralEmerald to N64Pattern.GRASS_DIRT
                        1, 2 -> GlColor.MossyStone to N64Pattern.MOSSY_STONE
                        4, 5 -> GlColor.PondTurquoise to N64Pattern.WATER_RIPPLE
                        else -> GlColor.JiggyGold to N64Pattern.HONEYCOMB_BRASS
                    }
                    ctx.push()
                    ctx.translate(0f, if (lane == 4 || lane == 5) -0.45f else -0.32f, lz)
                    ctx.scale(9.2f, 0.48f, 1.54f)
                    ctx.drawMesh(ctx.meshes.box, col, GlColor.WarmLantern, 0.45f, pat, uvScale = 2.6f)
                    ctx.pop()
                }

                // Toy Bumper-Karts & Rolling River Logs
                snap.movers.forEach { m ->
                    val wx = xToWx(m.x); val wz = laneToWz(m.lane)
                    if (m.isLog) {
                        ctx.push()
                        ctx.translate(wx, -0.06f + sin(t * 3f + m.x * 5f) * 0.04f, wz)
                        ctx.rotate(90f, 0f, 0f, 1f)
                        ctx.scale(0.36f, m.width * 7.2f, 0.44f)
                        ctx.drawMesh(ctx.meshes.cylinder, m.color, GlColor.WarmLantern, 0.35f, N64Pattern.WOODGRAIN)
                        ctx.pop()
                    } else {
                        ctx.drawContactShadow(wx, -0.06f, wz, 0.72f, 0.52f, 0.54f)
                        ctx.push()
                        ctx.translate(wx, 0.28f, wz)
                        ctx.scale(m.width * 7.0f, 0.48f, 0.85f)
                        ctx.drawMesh(ctx.meshes.box, m.color, GlColor.Gold, 0.85f, N64Pattern.METALLIC)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(wx, 0.62f, wz)
                        ctx.scale(0.55f, 0.34f, 0.66f)
                        ctx.drawMesh(ctx.meshes.hemisphere, GlColor.Cream, GlColor.Gold, 0.9f)
                        ctx.pop()
                    }
                }

                if (snap.ticketActive) {
                    val tx = xToWx(snap.ticketX); val tz = laneToWz(snap.ticketLane)
                    ctx.push()
                    ctx.translate(tx, 0.65f, tz)
                    ctx.scale(0.66f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Hopping 3D Clink Coin Hero!
                val px = xToWx(snap.playerX); val pz = laneToWz(snap.playerLane)
                val jumpY = sin(snap.hopArc * kotlin.math.PI.toFloat()).coerceAtLeast(0f) * 0.95f
                ctx.drawHeightShadow(px, -0.04f, pz, jumpY, baseRadius = 0.52f, baseAlpha = 0.62f)
                ctx.push()
                ctx.translate(px, 0.44f + jumpY, pz)
                ctx.scale(0.56f)
                N64CharacterRigs.draw3DClink(ctx, t, tuning.googlyEyeScale)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp)
            ) {
                N64ArcadeButton(
                    onClick = { hopPlayer(-0.15f, 0) },
                    containerColor = KazooElectricCyan, contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("hopper_left_btn")
                ) { Text("◀ LEFT", style = MaterialTheme.typography.labelLarge) }
                N64ArcadeButton(
                    onClick = { hopPlayer(0f, 1) },
                    containerColor = JiggyVictoryGreen, contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1.4f).height(50.dp).testTag("hopper_up_btn")
                ) { Text("▲ HOP FORWARD!", style = MaterialTheme.typography.headlineSmall) }
                N64ArcadeButton(
                    onClick = { hopPlayer(0.15f, 0) },
                    containerColor = KazooElectricCyan, contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("hopper_right_btn")
                ) { Text("RIGHT ▶", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

// =================================================================================================
// 15. JUICY FRUIT-SLICE 64 (Parabolic 3D Fruit & Honeycomb Tossing + Swipe Blade!)
// =================================================================================================

private data class TossedFruit(
    val body: RigidBody3D,
    val kind: Int, // 0=melon, 1=banana/gold, 2=berry, 3=TNT bomb, 4=golden ticket
    var sliced: Boolean = false
)

private data class FruitSnap(val x: Float, val y: Float, val rotX: Float, val rotY: Float, val kind: Int)

private class FruitRenderSnapshot {
    @Volatile var fruits: List<FruitSnap> = emptyList()
}

@Composable
fun FruitSliceGame(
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
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges + 1) }
    var timeLeft by remember { mutableFloatStateOf(tuning.fruitRoundSeconds) }

    val physicsLoop = remember { FixedTimestepLoop() }
    val fruits = remember { mutableListOf<TossedFruit>() }
    val slashPoints = remember { mutableListOf<Offset>() }
    var slashVersion by remember { mutableIntStateOf(0) }

    val snap = remember { FruitRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.fruits = fruits.filter { !it.sliced }.map { FruitSnap(it.body.x, it.body.y, it.body.rotX, it.body.rotY, it.kind) }
    }

    fun spawnVolley() {
        val count = (2 + Random.nextInt(2) + if (zoneDifficulty >= 2) 1 else 0).coerceAtMost(5)
        repeat(count) {
            val startX = Random.nextDouble(0.18, 0.82).toFloat()
            val vx = ((0.5f - startX) * 0.72f + (Random.nextFloat() - 0.5f) * 0.25f)
            val vy = Random.nextDouble(1.18, 1.56).toFloat()
            val r = Random.nextFloat()
            val kind = when {
                r < 0.11f + modifiers.ticketMagnetRadius * 0.14f -> 4
                r < 0.27f -> 3
                r < 0.54f -> 0
                r < 0.80f -> 1
                else -> 2
            }
            fruits += TossedFruit(
                body = RigidBody3D(
                    x = startX, y = 0.02f, z = 0f,
                    vx = vx, vy = vy, vz = 0f,
                    angVx = Random.nextDouble(-240.0, 240.0).toFloat(),
                    angVy = Random.nextDouble(-240.0, 240.0).toFloat(),
                    radius = 0.082f
                ),
                kind = kind
            )
        }
    }

    fun checkSliceAt(nxRaw: Float, ny: Float) {
        val nx = if (mirrorFlip) 1f - nxRaw else nxRaw
        val yUp = 1f - ny
        val reach = (0.115f * modifiers.paddleAndReachScale).coerceIn(0.09f, 0.20f)
        fruits.filter { !it.sliced }.forEach { f ->
            if (hypot(f.body.x - nx, f.body.y - yUp) <= reach) {
                f.sliced = true
                val wx = (f.body.x - 0.5f) * 7.6f
                val wy = (f.body.y - 0.48f) * 9.8f
                when (f.kind) {
                    3 -> {
                        if (shieldsLeft > 0 || tuning.godMode) {
                            if (!tuning.godMode) shieldsLeft -= 1
                            fx.emitHit(wx, wy, 0.2f, GlColor.Cyan, "SHIELDED!", KazooElectricCyan, nx, ny, shake = 0.14f)
                            N64SoundEngine.playPaddleBounce()
                        } else {
                            combo = 1
                            score = (score - 90).coerceAtLeast(0)
                            fx.emitExplosion(wx, wy, 0.2f, "FIZZ BOMB! -90", Color(0xFFFF4D4D), nx, ny)
                            N64SoundEngine.playExplosion()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                    4 -> {
                        goldenTickets += 1
                        val gained = 140
                        score += gained
                        onScoreDelta?.invoke(gained)
                        onGoldenTicketCaught?.invoke()
                        fx.emitJackpotConfetti(wx, wy, 0.2f, "SLICED +1 TICKET!!", nx, ny)
                        N64SoundEngine.playGoldenTicketCatch()
                    }
                    else -> {
                        if (!(bossShieldActive && Random.nextFloat() < 0.24f)) {
                            val base = if (f.kind == 1) 110 else 80
                            val gained = base * combo.coerceAtMost(4)
                            score += gained
                            combo = (combo + 1).coerceAtMost(4)
                            onScoreDelta?.invoke(gained)
                            val col = if (f.kind == 0) GlColor.VictoryGreen else if (f.kind == 1) GlColor.JiggyGold else GlColor.KazooieRed
                            fx.emitHit(wx, wy, 0.2f, col, "SLICE +$gained (${combo}x)!", CollectibleTokenGold, nx, ny, shake = 0.10f, count = 11, bigPopup = combo >= 3)
                            N64SoundEngine.playBrickChomp()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) { spawnVolley(); syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var volleyTimer = 1.2f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val scaledDt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                volleyTimer -= scaledDt * tuning.fruitTossRate
                if (volleyTimer <= 0f && fruits.count { !it.sliced } < 5) {
                    volleyTimer = (1.35f - zoneDifficulty * 0.12f).coerceAtLeast(0.65f)
                    spawnVolley()
                }

                physicsLoop.advance(scaledDt) { dt ->
                    val iter = fruits.iterator()
                    while (iter.hasNext()) {
                        val f = iter.next()
                        N64PhysicsSolvers.stepParabolicProjectile(f.body, gravityY = 1.48f, airDrag = 0.04f, dt = dt)
                        if (f.sliced || f.body.y < -0.18f) {
                            if (!f.sliced && f.kind != 3) combo = 1
                            iter.remove()
                        }
                    }
                }
                if (slashPoints.size > 12) { slashPoints.removeAt(0); slashVersion++ }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "COMBO: ${combo}x • SHLD: $shieldsLeft",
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
                            slashPoints.clear()
                            slashPoints += offset
                            slashVersion++
                            checkSliceAt(offset.x / size.width.coerceAtLeast(1), offset.y / size.height.coerceAtLeast(1))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            slashPoints += change.position
                            if (slashPoints.size > 14) slashPoints.removeAt(0)
                            slashVersion++
                            checkSliceAt(change.position.x / size.width.coerceAtLeast(1), change.position.y / size.height.coerceAtLeast(1))
                        },
                        onDragEnd = { slashPoints.clear(); slashVersion++ },
                        onDragCancel = { slashPoints.clear(); slashVersion++ }
                    )
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.28f, 0.16f, 0.10f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx, eyeY = 0.2f + shy, eyeZ = 11.8f,
                    centerX = shx * 0.4f, centerY = shy * 0.4f, centerZ = 0f,
                    fogColor = GlColor(0.36f, 0.22f, 0.14f),
                    fogStart = 14f, fogEnd = 34f
                )
                ctx.setPointLight(0, 0f, 3.2f, 3.5f, GlColor.WarmLantern, radius = 11f)

                // Warm Honey-Oak Dojo Cutting Wall Backdrop!
                ctx.push()
                ctx.translate(0f, 0f, -2.5f)
                ctx.scale(11.0f, 13.0f, 0.35f)
                ctx.drawMesh(ctx.meshes.box, GlColor.HoneyOak, GlColor.WarmLantern, 0.35f, N64Pattern.WOODGRAIN, uvScale = 2.8f)
                ctx.pop()

                snap.fruits.forEach { f ->
                    val wx = (f.x - 0.5f) * 7.6f
                    val wy = (f.y - 0.48f) * 9.8f
                    ctx.push()
                    ctx.translate(wx, wy, 0.2f)
                    ctx.rotate(f.rotX, 1f, 0f, 0f)
                    ctx.rotate(f.rotY, 0f, 1f, 0f)
                    when (f.kind) {
                        4 -> {
                            ctx.scale(0.75f)
                            N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                        }
                        3 -> {
                            ctx.scale(0.58f)
                            ctx.drawMesh(ctx.meshes.sphere, GlColor.Charcoal, GlColor.KazooieRed, 0.9f, N64Pattern.METALLIC)
                            ctx.push()
                            ctx.translate(0f, 0.85f, 0f)
                            ctx.scale(0.24f, 0.45f, 0.24f)
                            ctx.drawMesh(ctx.meshes.cylinder, GlColor.KazooieRed, GlColor.JiggyGold, 1.0f, emissive = 0.5f)
                            ctx.pop()
                        }
                        1 -> {
                            ctx.scale(0.45f, 0.78f, 0.45f)
                            ctx.drawMesh(ctx.meshes.capsule, GlColor.JiggyGold, GlColor.Cream, 0.85f, N64Pattern.HONEYCOMB_BRASS, emissive = 0.16f)
                        }
                        0 -> {
                            ctx.scale(0.68f, 0.58f, 0.58f)
                            ctx.drawMesh(ctx.meshes.sphere, GlColor.SpiralEmerald, GlColor.HoneyLeaf, 0.7f, N64Pattern.GRASS_DIRT)
                        }
                        else -> {
                            ctx.scale(0.56f)
                            ctx.drawMesh(ctx.meshes.sphere, GlColor.KazooieRed, GlColor.WarmLantern, 0.85f)
                        }
                    }
                    ctx.pop()
                }
                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            // Live glowing golden slice ribbon!
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _v = slashVersion
                if (slashPoints.size >= 2) {
                    for (i in 1 until slashPoints.size) {
                        val alpha = i.toFloat() / slashPoints.size
                        drawLine(
                            color = CollectibleTokenGold.copy(alpha = alpha * 0.9f),
                            start = slashPoints[i - 1],
                            end = slashPoints[i],
                            strokeWidth = 6f + alpha * 12f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Text(
                text = "SWIPE ACROSS FRUIT! DODGE FIZZ BOMBS!",
                style = MaterialTheme.typography.labelLarge,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
            )
        }
    }
}

// =================================================================================================
// 16. PEG-DROP PLINKO 64 (120Hz Pegboard Impulse Physics + Jackpot Buckets!)
// =================================================================================================

private data class PlinkoPeg(val x: Float, val z: Float, var flash: Float = 0f)
private data class PlinkoPuckSnap(val x: Float, val z: Float)

private class PlinkoRenderSnapshot {
    @Volatile var dropperX: Float = 0.5f
    @Volatile var pucks: List<PlinkoPuckSnap> = emptyList()
    @Volatile var pegs: List<PlinkoPeg> = emptyList()
    @Volatile var ticketX: Float = 0.5f
    @Volatile var ticketZ: Float = 0.48f
    @Volatile var ticketActive: Boolean = true
}

@Composable
fun PlinkoDropGame(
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
    var pucksLeft by remember { mutableIntStateOf(tuning.plinkoBallCount + modifiers.extraBallsOrShots) }
    var dropperX by remember { mutableFloatStateOf(0.5f) }
    var bannerText by remember { mutableStateOf("SLIDE CHUTE & TAP DROP FOR 1000-PT CENTER BUCKET!") }
    var ticketX by remember { mutableFloatStateOf(0.48f) }
    var ticketZ by remember { mutableFloatStateOf(0.48f) }
    var ticketActive by remember { mutableIntStateOf(1) }

    val physicsLoop = remember { FixedTimestepLoop() }
    val pucks = remember { mutableListOf<RigidBody3D>() }
    val pegs = remember {
        mutableListOf<PlinkoPeg>().apply {
            for (row in 0 until 6) {
                val cols = if (row % 2 == 0) 6 else 5
                val z = 0.24f + row * 0.105f
                val span = if (row % 2 == 0) 0.74f else 0.62f
                val startX = (1f - span) * 0.5f
                for (c in 0 until cols) {
                    val x = startX + (c.toFloat() / (cols - 1).coerceAtLeast(1)) * span
                    add(PlinkoPeg(x, z))
                }
            }
        }
    }
    val bucketPts = remember { intArrayOf(100, 250, 1000, 250, 100) }
    val snap = remember { PlinkoRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.dropperX = dropperX
        snap.pucks = pucks.map { PlinkoPuckSnap(it.x, it.z) }
        snap.pegs = pegs.map { it.copy() }
        snap.ticketX = ticketX; snap.ticketZ = ticketZ; snap.ticketActive = ticketActive == 1
    }

    fun dropPuck() {
        if (!bossMode && pucksLeft <= 0) return
        if (!bossMode) pucksLeft -= 1
        pucks += RigidBody3D(
            x = dropperX.coerceIn(0.14f, 0.86f),
            z = 0.12f,
            vx = (Random.nextFloat() - 0.5f) * 0.08f,
            vz = 0.15f,
            radius = 0.032f,
            restitution = (0.72f * tuning.plinkoPegBounce).coerceIn(0.45f, 1.15f)
        )
        N64SoundEngine.playClawGrab()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        syncSnap()
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var pegSoundCooldown = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                if (pegSoundCooldown > 0f) pegSoundCooldown = (pegSoundCooldown - rawDt).coerceAtLeast(0f)
                pegs.forEach { if (it.flash > 0f) it.flash = (it.flash - rawDt * 4.5f).coerceAtLeast(0f) }

                val scaledDt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                physicsLoop.advance(scaledDt) { dt ->
                    val iter = pucks.iterator()
                    while (iter.hasNext()) {
                        val p = iter.next()
                        p.vz += 1.38f * dt
                        p.x += p.vx * dt
                        p.z += p.vz * dt
                        p.vx *= (1f - 0.25f * dt).coerceIn(0.95f, 1f)

                        if (p.x < 0.09f) { p.x = 0.09f; p.vx = abs(p.vx) * 0.72f }
                        if (p.x > 0.91f) { p.x = 0.91f; p.vx = -abs(p.vx) * 0.72f }

                        pegs.forEach { peg ->
                            if (N64PhysicsSolvers.solveCircleStaticPinImpulse(
                                    ball = p,
                                    pinX = peg.x,
                                    pinZ = peg.z,
                                    pinRadius = 0.024f,
                                    restitution = (0.68f * tuning.plinkoPegBounce).coerceIn(0.45f, 1.05f),
                                    kickBoost = 0.06f
                                )
                            ) {
                                peg.flash = 1.0f
                                score += 10
                                onScoreDelta?.invoke(10)
                                if (pegSoundCooldown <= 0f) {
                                    pegSoundCooldown = 0.06f
                                    N64SoundEngine.playPaddleBounce()
                                }
                            }
                        }

                        if (ticketActive == 1 && hypot(p.x - ticketX, p.z - ticketZ) < 0.08f + modifiers.ticketMagnetRadius * 0.2f) {
                            ticketActive = 0
                            goldenTickets += 1; score += 120
                            onScoreDelta?.invoke(120); onGoldenTicketCaught?.invoke()
                            fx.emitJackpotConfetti((ticketX - 0.5f) * 7.0f, 0.7f, (ticketZ - 0.5f) * 11.4f, "+1 TICKET!", ticketX, ticketZ)
                            N64SoundEngine.playGoldenTicketCatch()
                        }

                        if (p.z >= 0.89f) {
                            val bIdx = ((p.x * bucketPts.size).toInt()).coerceIn(0, bucketPts.lastIndex)
                            val pts = if (bossShieldActive && Random.nextFloat() < 0.22f) bucketPts[bIdx] / 2 else bucketPts[bIdx]
                            score += pts
                            onScoreDelta?.invoke(pts)
                            bannerText = if (pts >= 1000) "CENTER JACKPOT +$pts!!" else "LANDED IN +$pts BUCKET!"
                            val wx = (p.x - 0.5f) * 7.0f
                            val wz = (0.88f - 0.5f) * 11.4f
                            if (pts >= 500) {
                                fx.emitJackpotConfetti(wx, 0.8f, wz, "JACKPOT +$pts!!", p.x, 0.82f)
                                N64SoundEngine.playJackpotFanfare()
                            } else {
                                fx.emitHit(wx, 0.5f, wz, GlColor.JiggyGold, "+$pts!", CollectibleTokenGold, p.x, 0.82f, shake = 0.10f, count = 10)
                                N64SoundEngine.playSkeePocket()
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            iter.remove()
                        }
                    }
                }

                if (!bossMode && pucksLeft <= 0 && pucks.isEmpty()) {
                    onRoundComplete(score, goldenTickets)
                    return@withFrameNanos
                }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "PUCKS: $pucksLeft",
                rightLabel = "${goldenTickets}T",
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
                        dropperX = (dropperX + dx).coerceIn(0.14f, 0.86f)
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val boardW = 7.0f; val boardL = 11.4f
                fun toWx(nx: Float) = (nx - 0.5f) * boardW
                fun toWz(nz: Float) = (nz - 0.5f) * boardL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.20f, 0.13f, 0.09f),
                    timeSec = t, aspect = aspect, fovY = 46f,
                    eyeX = shx, eyeY = 10.6f + shy, eyeZ = 8.4f,
                    centerX = shx * 0.4f, centerY = 0f, centerZ = 0.4f,
                    fogColor = GlColor(0.32f, 0.21f, 0.14f),
                    fogStart = 14f, fogEnd = 34f
                )
                ctx.setPointLight(0, toWx(snap.dropperX), 3.0f, toWz(0.12f), GlColor.WarmLantern, radius = 9f)
                ctx.setPointLight(1, 0f, 2.2f, toWz(0.88f), GlColor.JiggyGold, radius = 7.5f)

                // Honey-Oak Pegboard + Brass Frame
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(boardW + 0.6f, 0.45f, boardL + 0.8f)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * (boardW * 0.5f + 0.22f), 0.18f, 0f)
                    ctx.scale(0.36f, 0.65f, boardL + 0.8f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Brass, GlColor.WarmLantern, 0.9f, N64Pattern.HONEYCOMB_BRASS)
                    ctx.pop()
                }

                // Sliding Brass Chute at Top
                ctx.push()
                ctx.translate(toWx(snap.dropperX), 0.42f, toWz(0.10f))
                ctx.scale(0.95f, 0.44f, 0.58f)
                ctx.drawMesh(ctx.meshes.box, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                ctx.pop()

                // 3D Pegs
                snap.pegs.forEach { peg ->
                    val px = toWx(peg.x); val pz = toWz(peg.z)
                    ctx.push()
                    ctx.translate(px, 0.18f, pz)
                    ctx.scale(0.17f, 0.44f, 0.17f)
                    ctx.drawMesh(
                        ctx.meshes.cylinder,
                        if (peg.flash > 0.1f) GlColor.JiggyGold else GlColor.Brass,
                        GlColor.Cream, 0.95f, N64Pattern.METALLIC,
                        emissive = peg.flash * 0.55f
                    )
                    ctx.pop()
                }

                // 5 Bottom Multiplier Buckets!
                val bCols = listOf(GlColor.BanjoCobalt, GlColor.SpiralEmerald, GlColor.JiggyGold, GlColor.SpiralEmerald, GlColor.BanjoCobalt)
                for (i in 0 until 5) {
                    val bx = toWx((i + 0.5f) / 5f)
                    ctx.push()
                    ctx.translate(bx, 0.04f, toWz(0.91f))
                    ctx.scale(1.26f, 0.24f, 0.92f)
                    ctx.drawMesh(ctx.meshes.box, bCols[i], GlColor.Cream, 0.8f, if (i == 2) N64Pattern.HONEYCOMB_BRASS else N64Pattern.NEON_CRT, emissive = if (i == 2) 0.30f else 0.10f)
                    ctx.pop()
                }

                if (snap.ticketActive) {
                    ctx.push()
                    ctx.translate(toWx(snap.ticketX), 0.52f, toWz(snap.ticketZ))
                    ctx.scale(0.64f)
                    N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    ctx.pop()
                }

                // Falling 3D Gold Pucks
                snap.pucks.forEach { p ->
                    val px = toWx(p.x); val pz = toWz(p.z)
                    ctx.drawContactShadow(px, -0.08f, pz, 0.34f, 0.34f, 0.55f)
                    ctx.push()
                    ctx.translate(px, 0.24f, pz)
                    ctx.scale(0.32f, 0.14f, 0.32f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.JiggyGold, GlColor.White, 1.0f, N64Pattern.METALLIC, emissive = 0.28f)
                    ctx.pop()
                }
                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = bannerText,
                style = MaterialTheme.typography.labelLarge,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
            )

            N64ArcadeButton(
                onClick = { dropPuck() },
                enabled = bossMode || pucksLeft > 0,
                containerColor = CollectibleTokenGold,
                contentColor = N64NightIndigo,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).testTag("plinko_drop_btn")
            ) {
                Text(if (bossMode) "DROP GOLD PUCK!" else "DROP PUCK ($pucksLeft LEFT)!", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

// =================================================================================================
// 17. CARNIVAL RING-TOSS 64 (Swipe Velocity + Parabolic 3D Brass Rings onto Wobbling Bottles!)
// =================================================================================================

private data class RingBottle(var x: Float, val z: Float, val pts: Int, val isGold: Boolean, var ringed: Boolean = false)

private class RingTossRenderSnapshot {
    @Volatile var ringX: Float = 0.5f
    @Volatile var ringY: Float = 0.2f
    @Volatile var ringZ: Float = 0.88f
    @Volatile var ringTilt: Float = 0f
    @Volatile var inFlight: Boolean = false
    @Volatile var bottles: List<RingBottle> = emptyList()
}

@Composable
fun RingTossGame(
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
    var ringsLeft by remember { mutableIntStateOf(tuning.ringCount + modifiers.extraBallsOrShots) }
    var aimX by remember { mutableFloatStateOf(0.5f) }
    var inFlight by remember { mutableIntStateOf(0) }
    var bannerText by remember { mutableStateOf("SWIPE UP TO TOSS BRASS RINGS ONTO BOTTLES!") }

    val physicsLoop = remember { FixedTimestepLoop() }
    val swipeTracker = remember { SwipeVelocityTracker() }
    val ringBody = remember { RigidBody3D(x = 0.5f, y = 0.1f, z = 0.88f, radius = 0.06f) }
    val bottles = remember {
        mutableListOf(
            RingBottle(0.26f, 0.42f, 140, false),
            RingBottle(0.50f, 0.42f, 160, false),
            RingBottle(0.74f, 0.42f, 140, false),
            RingBottle(0.36f, 0.26f, 240, false),
            RingBottle(0.64f, 0.26f, 240, false),
            RingBottle(0.50f, 0.14f, 420, true)
        )
    }
    val snap = remember { RingTossRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.ringX = if (inFlight == 1) ringBody.x else aimX
        snap.ringY = if (inFlight == 1) ringBody.y.coerceAtLeast(0f) else 0.15f
        snap.ringZ = if (inFlight == 1) ringBody.z else 0.88f
        snap.ringTilt = ringBody.rotX
        snap.inFlight = inFlight == 1
        snap.bottles = bottles.map { it.copy() }
    }

    fun finishRingThrow() {
        inFlight = 0
        ringBody.x = aimX; ringBody.y = 0.15f; ringBody.z = 0.88f
        ringBody.vx = 0f; ringBody.vy = 0f; ringBody.vz = 0f; ringBody.rotX = 0f
        if (bottles.all { it.ringed }) {
            bottles.forEach { it.ringed = false }
            score += 200; onScoreDelta?.invoke(200)
            fx.emitJackpotConfetti(0f, 1.2f, -2.5f, "RACK CLEAR +200!!", 0.5f, 0.28f)
        }
        if (!bossMode) {
            ringsLeft -= 1
            if (ringsLeft <= 0) onRoundComplete(score, goldenTickets)
        }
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

                // Back golden bottle glides gently!
                val goldSpeed = tuning.ringPegSpeed * (1.2f + (zoneDifficulty - 1) * 0.35f)
                bottles.last().x = 0.5f + sin(clock * goldSpeed) * 0.26f

                if (inFlight == 1) {
                    physicsLoop.advance(scaledDt) { dt ->
                        if (inFlight != 1) return@advance
                        N64PhysicsSolvers.stepParabolicProjectile(ringBody, gravityY = 6.2f, airDrag = 0.10f, dt = dt)

                        if (ringBody.y <= 0.42f && ringBody.vy < 0f) {
                            val catchR = (0.115f * modifiers.paddleAndReachScale).coerceIn(0.085f, 0.19f)
                            val hitBottle = bottles.firstOrNull { !it.ringed && hypot(ringBody.x - it.x, ringBody.z - it.z) <= catchR }
                            if (hitBottle != null && !(bossShieldActive && Random.nextFloat() < 0.22f)) {
                                hitBottle.ringed = true
                                score += hitBottle.pts
                                onScoreDelta?.invoke(hitBottle.pts)
                                bannerText = if (hitBottle.isGold) "GOLD BOTTLE RINGED!! +${hitBottle.pts}!" else "RINGER!! +${hitBottle.pts} PTS!"
                                val wx = (hitBottle.x - 0.5f) * 7.2f; val wz = (hitBottle.z - 0.5f) * 11.4f
                                if (hitBottle.isGold) {
                                    goldenTickets += 1; onGoldenTicketCaught?.invoke()
                                    fx.emitJackpotConfetti(wx, 1.0f, wz, "GOLD +${hitBottle.pts} +1T!!", hitBottle.x, hitBottle.z)
                                    N64SoundEngine.playGoldenTicketCatch()
                                } else {
                                    fx.emitHit(wx, 0.9f, wz, GlColor.JiggyGold, "RINGER +${hitBottle.pts}!", CollectibleTokenGold, hitBottle.x, hitBottle.z, shake = 0.12f, count = 11)
                                    N64SoundEngine.playSkeePocket()
                                }
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                finishRingThrow()
                            } else if (ringBody.y <= 0.02f) {
                                bannerText = "BOUNCED OFF! TRY ADJUSTING FLICK SPEED!"
                                N64SoundEngine.playPaddleBounce()
                                finishRingThrow()
                            }
                        }
                        if (ringBody.z < 0.02f || ringBody.z > 1.05f) finishRingThrow()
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
                midLabel = "RINGS: $ringsLeft",
                rightLabel = "${goldenTickets}T",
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
                                aimX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.18f, 0.82f)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (inFlight == 0) swipeTracker.addSample(change.position.x, change.position.y, System.nanoTime() / 1_000_000L)
                        },
                        onDragEnd = {
                            if (inFlight == 0) {
                                val sv = swipeTracker.computeVelocity(size.width.toFloat(), size.height.toFloat(), System.nanoTime() / 1_000_000L)
                                if (sv.vyNorm > 0.14f) {
                                    val power = (sv.vyNorm * 0.42f).coerceIn(0.22f, 1.05f)
                                    ringBody.x = aimX; ringBody.y = 0.25f; ringBody.z = 0.88f
                                    ringBody.vx = (sv.vxNorm * 0.34f * if (mirrorFlip) -1f else 1f).coerceIn(-0.68f, 0.68f)
                                    ringBody.vz = -(0.46f + power * 0.56f)
                                    ringBody.vy = 2.6f + power * 1.15f
                                    ringBody.angVx = 210f
                                    inFlight = 1
                                    N64SoundEngine.playClawGrab()
                                }
                            }
                        }
                    )
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val boothW = 7.2f; val boothL = 11.4f
                fun toWx(nx: Float) = (nx - 0.5f) * boothW
                fun toWz(nz: Float) = (nz - 0.5f) * boothL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor.StorybookSky,
                    timeSec = t, aspect = aspect, fovY = 46f,
                    eyeX = shx, eyeY = 5.4f + shy, eyeZ = 10.0f,
                    centerX = shx * 0.4f, centerY = 0.6f, centerZ = -1.6f,
                    fogColor = GlColor(0.92f, 0.82f, 0.64f),
                    fogStart = 14f, fogEnd = 38f
                )
                ctx.drawSkyDome(t, GlColor(0.25f, 0.58f, 0.92f), GlColor(1.0f, 0.86f, 0.62f), cloudPuffs = 4)
                ctx.setPointLight(0, 0f, 3.8f, -3.5f, GlColor.WarmLantern, radius = 10f)

                // Wooden Carnival Table + Striped Tent Wall
                ctx.push()
                ctx.translate(0f, -0.35f, -0.8f)
                ctx.scale(boothW + 1.0f, 0.5f, boothL)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 2.4f, -6.2f)
                ctx.scale(boothW + 2.2f, 5.8f, 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Cream, GlColor.Gold, 0.4f, N64Pattern.CARNIVAL_STRIPES)
                ctx.pop()

                // Wobbling Carnival Bottles!
                snap.bottles.forEach { b ->
                    val bx = toWx(b.x); val bz = toWz(b.z)
                    val col = when {
                        b.isGold -> GlColor.JiggyGold
                        b.pts >= 240 -> GlColor.BanjoCobalt
                        else -> GlColor.SpiralEmerald
                    }
                    ctx.drawContactShadow(bx, -0.08f, bz, 0.45f, 0.45f, 0.52f)
                    ctx.push()
                    ctx.translate(bx, 0.52f, bz)
                    ctx.rotate(sin(t * 3.2f + b.x * 8f) * 6f, 0f, 0f, 1f)
                    ctx.scale(0.32f, 1.05f, 0.32f)
                    ctx.drawMesh(ctx.meshes.taperedCyl, col, GlColor.Cream, 0.9f, if (b.isGold) N64Pattern.HONEYCOMB_BRASS else N64Pattern.METALLIC, emissive = if (b.isGold) 0.22f else 0.05f)
                    ctx.pop()
                    if (b.ringed) {
                        ctx.push()
                        ctx.translate(bx, 0.55f, bz)
                        ctx.scale(0.55f, 0.16f, 0.55f)
                        ctx.drawMesh(ctx.meshes.thickTorus, GlColor.JiggyGold, GlColor.White, 1.0f, N64Pattern.METALLIC)
                        ctx.pop()
                    }
                }

                // Tossed 3D Brass Ring + Height Shadow!
                val rx = toWx(snap.ringX); val rz = toWz(snap.ringZ)
                ctx.drawHeightShadow(rx, -0.08f, rz, snap.ringY, baseRadius = 0.52f, baseAlpha = 0.58f)
                ctx.push()
                ctx.translate(rx, 0.22f + snap.ringY, rz)
                ctx.rotate(snap.ringTilt, 1f, 0f, 0f)
                ctx.scale(0.52f, 0.16f, 0.52f)
                ctx.drawMesh(ctx.meshes.thickTorus, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.20f)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = bannerText,
                style = MaterialTheme.typography.labelLarge,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
            )

            if (inFlight == 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = aimX * size.width; val sy = size.height * 0.84f
                    drawLine(CollectibleTokenGold.copy(alpha = 0.65f), Offset(sx, sy), Offset(sx, sy - size.height * 0.15f), strokeWidth = 6f)
                }
            }
        }
    }
}
