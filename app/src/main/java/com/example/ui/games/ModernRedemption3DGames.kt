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
import androidx.compose.runtime.mutableStateOf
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
import com.example.ui.components.N64ArcadeButton
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.MascotBerryMagenta
import com.example.ui.theme.N64NightIndigo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private data class StackBlock(val centerX: Float, val width: Float, val level: Int, val color: GlColor)

private class StackerRenderSnapshot {
    @Volatile var blocks: List<StackBlock> = emptyList()
    @Volatile var activeX: Float = 0f
    @Volatile var activeW: Float = 2.6f
    @Volatile var activeLevel: Int = 1
}

/**
 * 11. STACKER-TOWER DROP (Modern Redemption Cabinet wrapped in N64 3D!)
 * Gliding neon 3D blocks shear cleanly on overhang—climb high for massive multipliers!
 */
@Composable
fun TowerStackerGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.stackerRoundSeconds) }
    var statusText by remember { mutableStateOf("SLAM WHEN ALIGNED!") }
    var towerHeight by remember { mutableIntStateOf(0) }

    val baseWidth = (2.8f * modifiers.paddleAndReachScale.coerceAtMost(1.35f))
    val stack = remember { mutableListOf<StackBlock>() }
    var activeX by remember { mutableFloatStateOf(-2.0f) }
    var activeW by remember { mutableFloatStateOf(baseWidth) }
    var activeDir by remember { mutableFloatStateOf(1f) }
    val snap = remember { StackerRenderSnapshot() }
    val fx = remember { N64FxController() }
    val palette = listOf(GlColor.Magenta, GlColor.Cyan, GlColor.Gold, GlColor.VictoryGreen, GlColor.Orange)

    fun resetTower() {
        stack.clear()
        stack += StackBlock(0f, baseWidth, 0, GlColor.VelvetPurple)
        activeW = baseWidth
        activeX = -1.8f
        activeDir = 1f
        towerHeight = 0
    }

    fun syncSnap() {
        snap.blocks = stack.map { it.copy() }
        snap.activeX = activeX
        snap.activeW = activeW
        snap.activeLevel = stack.size
    }

    LaunchedEffect(Unit) { resetTower(); syncSnap() }

    fun slamBlock() {
        val prev = stack.lastOrNull() ?: return
        val prevL = prev.centerX - prev.width * 0.5f
        val prevR = prev.centerX + prev.width * 0.5f
        val curL = activeX - activeW * 0.5f
        val curR = activeX + activeW * 0.5f
        val overlapL = max(prevL, curL)
        val overlapR = min(prevR, curR)
        val overlapW = overlapR - overlapL

        val snapTol = 0.22f + modifiers.gripAndTimingBonus * 0.16f
        if (overlapW <= 0.08f && !tuning.godMode) {
            statusText = "TOWER TOPPLED! FRESH STACK!"
            fx.emitExplosion(activeX, stack.size * 0.62f, 0f, "TOPPLED!!", Color(0xFFFF5252), 0.5f, 0.42f)
            N64SoundEngine.playBombHiss()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            resetTower()
            syncSnap()
            return
        }

        val isPerfect = abs(activeX - prev.centerX) <= snapTol || tuning.godMode
        val newW = if (isPerfect) prev.width else overlapW.coerceAtLeast(0.45f)
        val newCx = if (isPerfect) prev.centerX else (overlapL + overlapR) * 0.5f
        val lvl = stack.size
        val blkCol = palette[lvl % palette.size]
        stack += StackBlock(newCx, newW, lvl, blkCol)
        towerHeight = lvl
        activeW = newW
        activeX = if (lvl % 2 == 0) -2.1f else 2.1f

        val pts = (if (isPerfect) 115 else 70) + lvl * 18
        score += pts
        onScoreDelta?.invoke(pts)
        if (isPerfect && lvl % 3 == 0) {
            goldenTickets += 1
            onGoldenTicketCaught?.invoke()
            fx.emitJackpotConfetti(newCx, lvl * 0.62f + 0.4f, 0f, "PERFECT +TICKET!!", 0.5f, 0.36f)
            N64SoundEngine.playGoldenTicketCatch()
            statusText = "PERFECT SNAP + GOLDEN TICKET!! (+$pts)"
        } else {
            fx.emitHit(
                newCx, lvl * 0.62f + 0.25f, 0f,
                color = if (isPerfect) GlColor.Gold else blkCol,
                popupText = if (isPerfect) "PERFECT +$pts!!" else "STACKED +$pts",
                popupColor = if (isPerfect) CollectibleTokenGold else JiggyVictoryGreen,
                screenNx = 0.5f, screenNy = 0.42f,
                shake = if (isPerfect) 0.16f else 0.09f,
                count = if (isPerfect) 14 else 8,
                bigPopup = isPerfect
            )
            N64SoundEngine.playRhythmHit(isPerfect)
            statusText = if (isPerfect) "PERFECT SNAP!! +$pts" else "LOCKED TIER $lvl! +$pts"
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        if (lvl >= 10) {
            score += 300
            onScoreDelta?.invoke(300)
            fx.emitJackpotConfetti(0f, lvl * 0.62f + 0.6f, 0f, "MEGA TOWER +300!!", 0.5f, 0.30f)
            N64SoundEngine.playJackpotFanfare()
            statusText = "MEGA TOWER JACKPOT +300!!"
            resetTower()
        }
        syncSnap()
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.24f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) { onRoundComplete(score, goldenTickets); return@withFrameNanos }
                }

                val slideSpeed = (2.6f + stack.size * 0.28f + (zoneDifficulty - 1) * 0.35f + if (isElite) 0.4f else 0f) * tuning.stackerSlideSpeed
                activeX += activeDir * slideSpeed * dt
                if (activeX > 2.4f) { activeX = 2.4f; activeDir = -1f }
                if (activeX < -2.4f) { activeX = -2.4f; activeDir = 1f }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "HEIGHT: $towerHeight / 10",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val camY = 1.8f + snap.activeLevel * 0.62f
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.06f, 0.04f, 0.17f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = sin(t * 0.5f) * 1.4f + shx,
                    eyeY = camY + 2.4f + shy,
                    eyeZ = 9.2f,
                    centerX = shx * 0.5f,
                    centerY = camY - 0.6f + shy * 0.5f,
                    centerZ = 0f,
                    fogColor = GlColor(0.11f, 0.06f, 0.26f),
                    fogStart = 12f,
                    fogEnd = 30f
                )

                // Starfield atrium backdrop + Vaulted Skylight Arch + Pedestal Base & Contact Shadow
                ctx.push()
                ctx.translate(0f, camY, -5.2f)
                ctx.scale(14f, 16f, 0.2f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.75f, 0.72f, 1.0f), GlColor.Cyan, 0.1f, N64Pattern.STARFIELD, emissive = 0.18f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, -0.55f, 0f)
                ctx.scale(6.2f, 0.45f, 4.2f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.CabinetPlum, GlColor.Cyan, 0.5f, N64Pattern.MALL_CARPET)
                ctx.pop()
                ctx.drawContactShadow(0f, -0.30f, 0f, 2.2f, 1.4f, 0.58f)

                // Stacked 3D Neon Tower Blocks
                snap.blocks.forEach { blk ->
                    ctx.push()
                    ctx.translate(blk.centerX, blk.level * 0.62f, 0f)
                    ctx.scale(blk.width, 0.54f, 1.55f)
                    ctx.drawMesh(ctx.meshes.box, blk.color, GlColor.White, 0.85f, N64Pattern.NEON_CRT, emissive = 0.18f)
                    ctx.pop()
                }

                // Active Gliding 3D Block
                ctx.push()
                ctx.translate(snap.activeX, snap.activeLevel * 0.62f, 0f)
                ctx.scale(snap.activeW, 0.54f, 1.55f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.22f)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = statusText,
                style = MaterialTheme.typography.headlineSmall,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
            )

            N64ArcadeButton(
                onClick = { slamBlock() },
                containerColor = JiggyVictoryGreen,
                contentColor = N64NightIndigo,
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
                    .testTag("stacker_slam_btn")
            ) {
                Text("SLAM 3D BLOCK!", style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

private class CycloneRenderSnapshot {
    @Volatile var orbAngleDeg: Float = 0f
    @Volatile var streak: Int = 0
}

/**
 * 12. CYCLONE-SPIN STOPPER (Modern LED Redemption Jackpot Wheel in Real-Time 3D!)
 */
@Composable
fun CycloneStopperGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.cycloneRoundSeconds) }
    var orbAngle by remember { mutableFloatStateOf(0f) }
    var resultText by remember { mutableStateOf("STOP ON THE GOLD JACKPOT BULB!") }

    val snap = remember { CycloneRenderSnapshot() }
    val fx = remember { N64FxController() }
    val jackpotWindowDeg = (22f + modifiers.gripAndTimingBonus * 16f) * modifiers.paddleAndReachScale.coerceAtMost(1.35f)
    val nearWindowDeg = jackpotWindowDeg * 2.2f

    fun pressStop() {
        // Jackpot bulb sits right at the front-bottom (angle = 90 deg in our XZ circle)
        var diff = abs((orbAngle % 360f) - 90f)
        if (diff > 180f) diff = 360f - diff

        val oRadHit = (orbAngle * PI / 180.0).toFloat()
        val ox = cos(oRadHit) * 2.95f
        val oz = sin(oRadHit) * 2.95f
        if (diff <= jackpotWindowDeg || tuning.godMode) {
            streak += 1
            val mult = (1 + streak).coerceAtMost(5)
            val pts = 175 * mult
            score += pts
            onScoreDelta?.invoke(pts)
            goldenTickets += 1
            onGoldenTicketCaught?.invoke()
            resultText = "JACKPOT BULLSEYE!! ${mult}x (+$pts +TICKET!)"
            fx.emitJackpotConfetti(0f, 1.1f, 2.8f, "JACKPOT +$pts!!", 0.5f, 0.34f)
            N64SoundEngine.playJackpotFanfare()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } else if (diff <= nearWindowDeg) {
            streak = (streak + 1).coerceAtMost(3)
            val pts = 85 * streak
            score += pts
            onScoreDelta?.invoke(pts)
            resultText = "CLOSE HIT! +$pts PTS!"
            fx.emitHit(ox, 0.8f, oz, GlColor.VictoryGreen, "CLOSE +$pts!", JiggyVictoryGreen, 0.5f, 0.44f, shake = 0.14f, count = 12)
            N64SoundEngine.playSkeePocket()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            streak = 0
            resultText = "WHOOPS! MISSED THE WEDGE!"
            fx.emitHit(ox, 0.7f, oz, GlColor.BombRed, "MISSED!", Color(0xFFFF6D5A), 0.5f, 0.46f, shake = 0.11f, count = 7)
            N64SoundEngine.playBombHiss()
        }
        snap.streak = streak
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.24f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) { onRoundComplete(score, goldenTickets); return@withFrameNanos }
                }

                val dir = if (reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT) -1f else 1f
                val degPerSec = (235f + streak * 32f + (zoneDifficulty - 1) * 35f + if (isElite) 45f else 0f) * tuning.cycloneSpinSpeed
                orbAngle = (orbAngle + dir * degPerSec * dt + 360f) % 360f
                snap.orbAngleDeg = orbAngle
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = "FEVER: ${(1 + streak).coerceAtMost(5)}x",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.06f, 0.03f, 0.16f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 7.8f + shy,
                    eyeZ = 7.6f,
                    centerX = shx * 0.5f,
                    centerY = 0.2f + shy * 0.4f,
                    centerZ = 0.4f,
                    fogColor = GlColor(0.11f, 0.05f, 0.26f),
                    fogStart = 11f,
                    fogEnd = 28f
                )

                // Giant Circular 3D Cyclone Wheel Pedestal + Overhead Trophy Spotlight
                ctx.push()
                ctx.translate(0f, -0.45f, 0f)
                ctx.scale(6.8f, 0.55f, 6.8f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.CabinetPlum, GlColor.Cyan, 0.5f, N64Pattern.CHECKER_TILE)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.02f, 0f)
                ctx.scale(3.1f, 0.24f, 3.1f)
                ctx.drawMesh(ctx.meshes.torus, GlColor.Magenta, GlColor.Gold, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.drawContactShadow(0f, -0.14f, 0f, 1.35f, 1.35f, 0.56f)
                ctx.drawLightBeam(0f, 2.8f, 0f, radius = 1.6f, height = 5.6f, tiltDeg = 0f, color = GlColor(1.0f, 0.88f, 0.42f, 0.14f))

                // Center Spinning 3D Golden Token Trophy!
                ctx.push()
                ctx.translate(0f, 1.35f + sin(t * 3.5f) * 0.18f, 0f)
                ctx.scale(1.05f)
                N64CharacterRigs.draw3DGoldenToken(ctx, t, spinSpeed = 110f)
                ctx.pop()

                // 24 Ring LED Bulbs around the wheel (Bulb #6 at 90 deg = JACKPOT WEDGE!)
                for (i in 0 until 24) {
                    val deg = i * 15f
                    val rad = (deg * PI / 180.0).toFloat()
                    val bx = cos(rad) * 2.95f
                    val bz = sin(rad) * 2.95f
                    val isJackpot = (i == 6)
                    val isNear = (i == 5 || i == 7)
                    ctx.push()
                    ctx.translate(bx, if (isJackpot) 0.42f else 0.18f, bz)
                    ctx.scale(if (isJackpot) 0.36f else 0.22f)
                    val bulbCol = when {
                        isJackpot -> GlColor.Gold
                        isNear -> GlColor.VictoryGreen
                        else -> GlColor.Cyan
                    }
                    ctx.drawMesh(if (isJackpot) ctx.meshes.star else ctx.meshes.sphere, bulbCol, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = if (isJackpot) 0.55f else 0.22f)
                    ctx.pop()
                }

                // Blazing Orbiting 3D Plasma Orb + Contact Shadow!
                val oRad = (snap.orbAngleDeg * PI / 180.0).toFloat()
                val ox = cos(oRad) * 2.95f
                val oz = sin(oRad) * 2.95f
                ctx.drawContactShadow(ox, -0.14f, oz, 0.52f, 0.52f, 0.56f)
                ctx.push()
                ctx.translate(ox, 0.65f, oz)
                ctx.scale(0.42f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.BombRed, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.45f)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = resultText,
                style = MaterialTheme.typography.headlineSmall,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
            )

            N64ArcadeButton(
                onClick = { pressStop() },
                containerColor = CollectibleTokenGold,
                contentColor = N64NightIndigo,
                contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(14.dp)
                    .testTag("cyclone_stop_btn")
            ) {
                Text("STOP JACKPOT!!", style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

private data class DeckCoin(var x: Float, var z: Float, val isTicket: Boolean, val isStarChip: Boolean)

private class PusherRenderSnapshot {
    @Volatile var shelfZ: Float = -2.2f
    @Volatile var coins: List<DeckCoin> = emptyList()
}

/**
 * 13. COIN-PUSHER AVALANCHE (Modern Cascade Coin Pusher in Real-Time OpenGL 3D!)
 * Tap Left/Center/Right chutes to rain spinning 3D Gold Quarters & shove piles of coins & Golden Tickets off the lip!
 */
@Composable
fun CoinPusherGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.pusherRoundSeconds) }
    var dropsLeft by remember { mutableIntStateOf(24 + modifiers.extraBallsOrShots * 4) }
    var shelfZ by remember { mutableFloatStateOf(-2.2f) }

    val coins = remember { mutableListOf<DeckCoin>() }
    val snap = remember { PusherRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.shelfZ = shelfZ
        snap.coins = coins.map { it.copy() }
    }

    fun seedDeckCoins() {
        coins.clear()
        repeat(26) { i ->
            coins += DeckCoin(
                x = Random.nextDouble(-2.5, 2.5).toFloat(),
                z = Random.nextDouble(-1.2, 3.2).toFloat(),
                isTicket = (i % 7 == 0),
                isStarChip = (i % 5 == 0 && i % 7 != 0)
            )
        }
    }

    LaunchedEffect(Unit) { seedDeckCoins(); syncSnap() }

    fun dropCoinAtLane(laneNorm: Float) {
        if (dropsLeft <= 0 && !bossMode && !tuning.godMode) return
        if (!bossMode && !tuning.godMode) dropsLeft -= 1
        val flipped = if (mirrorFlip) 1f - laneNorm else laneNorm
        val dropX = ((flipped - 0.5f) * 5.0f).coerceIn(-2.4f, 2.4f)
        val count = (1 + modifiers.extraBallsOrShots / 2).coerceIn(1, 3)
        repeat(count) { idx ->
            coins += DeckCoin(
                x = (dropX + (idx - (count - 1) * 0.5f) * 0.35f).coerceIn(-2.5f, 2.5f),
                z = -2.2f + Random.nextFloat() * 0.45f,
                isTicket = Random.nextFloat() < 0.14f + modifiers.ticketMagnetRadius * 0.18f,
                isStarChip = Random.nextFloat() < 0.25f
            )
        }
        fx.emitHit(dropX, 0.6f, -2.0f, GlColor.Gold, null, CollectibleTokenGold, flipped, 0.30f, shake = 0.05f, count = 5)
        N64SoundEngine.playTicketClick()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        syncSnap()
    }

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
                clock += dt * (2.2f + if (isElite) 0.5f else 0f) * tuning.pusherShelfSpeed

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) { onRoundComplete(score, goldenTickets); return@withFrameNanos }
                }

                val prevShelf = shelfZ
                shelfZ = -1.6f + sin(clock) * 1.45f // oscillates between -3.05 and -0.15
                val pushingForward = shelfZ > prevShelf

                // Pusher shelf shoves coins forward & coins cascade into coins ahead of them!
                if (pushingForward) {
                    val pushDelta = (shelfZ - prevShelf)
                    val frontLip = shelfZ + 1.15f
                    coins.forEach { c ->
                        if (c.z < frontLip + 0.45f) {
                            c.z += pushDelta * 1.25f
                        }
                    }
                    // Chain-shove nearby coins!
                    for (i in coins.indices) {
                        val a = coins[i]
                        for (j in coins.indices) {
                            if (i == j) continue
                            val b = coins[j]
                            val dz = b.z - a.z
                            val dx = abs(b.x - a.x)
                            if (dz in 0.01f..0.72f && dx < 0.78f) {
                                b.z += pushDelta * 0.62f * modifiers.paddleAndReachScale.coerceAtMost(1.35f)
                                b.x = (b.x + (b.x - a.x) * 0.08f * dt).coerceIn(-2.7f, 2.7f)
                            }
                        }
                    }
                }

                // Collect coins & Golden Tickets cascading off the front cliff (z > 3.65)!
                val iter = coins.iterator()
                while (iter.hasNext()) {
                    val c = iter.next()
                    if (c.z > 3.65f) {
                        iter.remove()
                        val pts = when {
                            c.isTicket -> 145
                            c.isStarChip -> 115
                            else -> 55
                        }
                        score += pts
                        onScoreDelta?.invoke(pts)
                        val scrX = ((c.x / 5.4f) + 0.5f).coerceIn(0.15f, 0.85f)
                        if (c.isTicket) {
                            goldenTickets += 1
                            onGoldenTicketCaught?.invoke()
                            fx.emitJackpotConfetti(c.x, 0.4f, 3.65f, "+$pts +TICKET!!", scrX, 0.70f)
                            N64SoundEngine.playGoldenTicketCatch()
                        } else {
                            fx.emitHit(
                                c.x, 0.3f, 3.65f,
                                color = if (c.isStarChip) GlColor.Magenta else GlColor.Gold,
                                popupText = "+$pts!",
                                popupColor = if (c.isStarChip) Color(0xFFFF6FE0) else CollectibleTokenGold,
                                screenNx = scrX, screenNy = 0.74f,
                                shake = 0.07f, count = 7
                            )
                            N64SoundEngine.playSkeePocket()
                        }
                    }
                }

                if (coins.size < 14) {
                    repeat(6) {
                        coins += DeckCoin(Random.nextDouble(-2.3, 2.3).toFloat(), Random.nextDouble(-0.8, 1.5).toFloat(), it == 0, it == 1)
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
                midLabel = "COINS: $dropsLeft",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        dropCoinAtLane(tap.x / size.width.coerceAtLeast(1))
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.08f, 0.04f, 0.17f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 7.4f + shy,
                    eyeZ = 8.4f,
                    centerX = shx * 0.5f,
                    centerY = -0.2f + shy * 0.4f,
                    centerZ = 0.8f,
                    fogColor = GlColor(0.14f, 0.06f, 0.25f),
                    fogStart = 11f,
                    fogEnd = 28f
                )

                // Lower Main Coin Deck Table + Carnival Side Walls + Brass Arch
                ctx.push()
                ctx.translate(0f, -0.35f, 0.4f)
                ctx.scale(6.2f, 0.55f, 7.2f)
                ctx.drawMesh(ctx.meshes.box, GlColor.CabinetPlum, GlColor.Gold, 0.5f, N64Pattern.MALL_CARPET)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 3.35f, 0.45f, 0.4f)
                    ctx.scale(0.45f, 1.5f, 7.4f)
                    ctx.drawMesh(ctx.meshes.box, GlColor(0.95f, 0.88f, 0.96f), GlColor.Gold, 0.55f, N64Pattern.CARNIVAL_STRIPES)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.9f, -3.2f)
                ctx.scale(3.4f, 2.3f, 0.5f)
                ctx.drawMesh(ctx.meshes.archRib, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                ctx.pop()

                // Glowing Front Drop-Cliff Lip!
                ctx.push()
                ctx.translate(0f, -0.05f, 3.85f)
                ctx.scale(6.3f, 0.18f, 0.28f)
                ctx.drawMesh(ctx.meshes.box, GlColor.VictoryGreen, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.35f)
                ctx.pop()

                // Reciprocating Chrome 3D Pusher Shelf!
                ctx.push()
                ctx.translate(0f, 0.28f, snap.shelfZ)
                ctx.scale(5.9f, 0.65f, 2.3f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Chrome, GlColor.Cyan, 1.0f, N64Pattern.METALLIC)
                ctx.pop()

                // 3D Gold Coins, Star Chips & Winged Golden Tickets sliding on the deck + Contact Shadows!
                snap.coins.forEach { c ->
                    ctx.drawContactShadow(c.x, -0.06f, c.z, 0.42f, 0.42f, 0.44f)
                    ctx.push()
                    ctx.translate(c.x, 0.12f, c.z)
                    when {
                        c.isTicket -> {
                            ctx.translate(0f, 0.28f, 0f)
                            ctx.scale(0.55f)
                            N64CharacterRigs.draw3DGoldenTicket(ctx, t + c.x, tuning.googlyEyeScale)
                        }
                        c.isStarChip -> {
                            ctx.rotate(t * 70f, 0f, 1f, 0f)
                            ctx.scale(0.42f, 0.18f, 0.42f)
                            ctx.drawMesh(ctx.meshes.star, GlColor.Magenta, GlColor.Cream, 1.0f, emissive = 0.22f)
                        }
                        else -> {
                            ctx.scale(0.38f, 0.10f, 0.38f)
                            ctx.drawMesh(ctx.meshes.cylinder, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                        }
                    }
                    ctx.pop()
                }

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            // 3 Quick Chute Drop Buttons at bottom
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                N64ArcadeButton(
                    onClick = { dropCoinAtLane(0.20f) },
                    containerColor = MascotBerryMagenta,
                    contentColor = CollectibleTokenGold,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("pusher_drop_left")
                ) { Text("DROP LEFT", style = MaterialTheme.typography.labelLarge) }

                N64ArcadeButton(
                    onClick = { dropCoinAtLane(0.50f) },
                    containerColor = CollectibleTokenGold,
                    contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("pusher_drop_mid")
                ) { Text("DROP MID", style = MaterialTheme.typography.labelLarge) }

                N64ArcadeButton(
                    onClick = { dropCoinAtLane(0.80f) },
                    containerColor = KazooElectricCyan,
                    contentColor = N64NightIndigo,
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("pusher_drop_right")
                ) { Text("DROP RIGHT", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}
