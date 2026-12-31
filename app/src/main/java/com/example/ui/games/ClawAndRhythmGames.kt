package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.WitchGlitchLime
import kotlin.math.abs
import kotlin.random.Random

private enum class ClawState { IDLE_SWAY, DROPPING, RETRACTING }

private data class ClawPrize(
    var x: Float,
    var y: Float,
    var vx: Float,
    val points: Int,
    val isGoldenTicket: Boolean,
    val isHeavyDud: Boolean,
    val species: Int, // 0=bear, 1=dino, 2=duck, 3=anvil
    val color: GlColor,
    var grabbed: Boolean = false
)

private class ClawRenderSnapshot {
    @Volatile var gantryX: Float = 0.5f
    @Volatile var clawX: Float = 0.5f
    @Volatile var clawY: Float = 0.24f
    @Volatile var jawOpenDeg: Float = 34f
    @Volatile var prizes: List<ClawPrize> = emptyList()
}

/**
 * 5. GRABBY-PLUSH CRANE (Real-Time OpenGL ES 2.0 3D Articulated Claw & Plush Critters!)
 */
@Composable
fun ClawMachineGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.clawRoundSeconds) }
    var gantryX by remember { mutableFloatStateOf(0.5f) }
    var swayOffset by remember { mutableFloatStateOf(0f) }
    var swayVel by remember { mutableFloatStateOf(0f) }
    var cableLen by remember { mutableFloatStateOf(0.14f) }
    var clawState by remember { mutableStateOf(ClawState.IDLE_SWAY) }
    var statusPopup by remember { mutableStateOf("AIM & DROP!") }

    val prizes = remember { mutableListOf<ClawPrize>() }
    val snap = remember { ClawRenderSnapshot() }
    val fx = remember { N64FxController() }

    fun syncSnap() {
        val cx = (gantryX + swayOffset * tuning.clawSwayAmplitude).coerceIn(0.08f, 0.92f)
        snap.gantryX = gantryX
        snap.clawX = cx
        snap.clawY = 0.12f + cableLen
        snap.jawOpenDeg = when (clawState) {
            ClawState.IDLE_SWAY -> 36f
            ClawState.DROPPING -> 46f
            ClawState.RETRACTING -> 10f
        }
        snap.prizes = prizes.map { it.copy() }
    }

    fun spawnPrizeBay() {
        prizes.clear()
        val colors = listOf(GlColor.Magenta, GlColor.Cyan, GlColor.VictoryGreen, GlColor.Orange)
        for (i in 0 until 9) {
            val row = i / 5
            val isGold = (i == 2 || i == 7)
            val isDud = ((zoneDifficulty >= 2 || isElite) && (i == 4 || (isElite && i == 6)))
            prizes += ClawPrize(
                x = 0.14f + (i % 5) * 0.18f,
                y = if (isGold) 0.56f else (0.72f + row * 0.11f),
                vx = (if (i % 2 == 0) 0.08f else -0.08f) * (1f + (zoneDifficulty - 1) * 0.25f),
                points = when {
                    isGold -> 220
                    isDud -> -40
                    row == 0 -> 185
                    else -> 260
                },
                isGoldenTicket = isGold,
                isHeavyDud = isDud,
                species = if (isDud) 3 else (i % 3),
                color = if (isDud) GlColor.Charcoal else colors[i % colors.size]
            )
        }
    }

    LaunchedEffect(Unit) {
        spawnPrizeBay()
        syncSnap()
    }

    val jawReach = (0.09f * modifiers.paddleAndReachScale).coerceIn(0.06f, 0.20f)
    val effectiveGrip = (tuning.clawBaseGripStrength + modifiers.gripAndTimingBonus).coerceIn(0.35f, 0.99f)
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                val springForce = -swayOffset * 14f
                swayVel = (swayVel + springForce * dt) * 0.95f
                swayOffset = (swayOffset + swayVel * dt).coerceIn(-0.14f, 0.14f)

                val clawHeadX = (gantryX + swayOffset * tuning.clawSwayAmplitude).coerceIn(0.08f, 0.92f)
                val clawHeadY = 0.12f + cableLen

                prizes.forEach { p ->
                    if (p.grabbed) {
                        p.x = clawHeadX
                        p.y = clawHeadY + 0.06f
                    } else {
                        p.x += p.vx * dt
                        if (p.x < 0.10f || p.x > 0.90f) {
                            p.x = p.x.coerceIn(0.10f, 0.90f)
                            p.vx = -p.vx
                        }
                    }
                }

                val dropRate = 0.78f * tuning.clawDropSpeed * modifiers.fireAndChargeScale
                when (clawState) {
                    ClawState.IDLE_SWAY -> Unit
                    ClawState.DROPPING -> {
                        cableLen += dropRate * dt
                        val maxScoop = (1 + modifiers.extraBallsOrShots.coerceAtMost(2))
                        val candidates = prizes.filter { !it.grabbed && abs(it.x - clawHeadX) <= jawReach && abs(it.y - clawHeadY) <= 0.08f }
                        if (candidates.isNotEmpty() || cableLen >= 0.75f) {
                            candidates.take(maxScoop).forEach { it.grabbed = true }
                            if (candidates.isNotEmpty()) {
                                fx.emitHit((clawHeadX - 0.5f) * 7.4f, (0.5f - clawHeadY) * 9.4f, 0.2f, GlColor.Cyan, "SNAGGED!", KazooElectricCyan, clawHeadX, clawHeadY, shake = 0.11f, count = 8)
                                N64SoundEngine.playClawGrab()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            clawState = ClawState.RETRACTING
                        }
                    }
                    ClawState.RETRACTING -> {
                        cableLen -= dropRate * 0.88f * dt
                        if (cableLen in 0.36f..0.40f) {
                            prizes.filter { it.grabbed && !it.isGoldenTicket }.forEach { p ->
                                if (!tuning.godMode && Random.nextFloat() > effectiveGrip + 0.15f) {
                                    p.grabbed = false
                                    p.y = 0.76f
                                    statusPopup = "SLIPPED! UPGRADE GRIP!"
                                    fx.emitHit((clawHeadX - 0.5f) * 7.4f, (0.5f - clawHeadY) * 9.4f, 0.2f, GlColor.BombRed, "SLIPPED!", Color(0xFFFF6D5A), clawHeadX, clawHeadY, shake = 0.10f, count = 6)
                                    N64SoundEngine.playBombHiss()
                                }
                            }
                        }
                        if (cableLen <= 0.14f) {
                            cableLen = 0.14f
                            clawState = ClawState.IDLE_SWAY
                            val hauled = prizes.filter { it.grabbed }
                            if (hauled.isNotEmpty()) {
                                hauled.forEach { p ->
                                    prizes.remove(p)
                                    val hx = (gantryX - 0.5f) * 7.4f
                                    if (p.isHeavyDud && !tuning.godMode) {
                                        score = (score + p.points).coerceAtLeast(0)
                                        statusPopup = "UGH! IRON ANVIL!"
                                        fx.emitExplosion(hx, 2.5f, 0.2f, "IRON ANVIL! -40", Color(0xFFFF5252), gantryX, 0.24f)
                                        N64SoundEngine.playBombHiss()
                                    } else {
                                        score += p.points
                                        onScoreDelta?.invoke(p.points)
                                        if (p.isGoldenTicket) {
                                            goldenTickets += 1
                                            onGoldenTicketCaught?.invoke()
                                            fx.emitJackpotConfetti(hx, 2.6f, 0.2f, "+${p.points} +TICKET!!", gantryX, 0.26f)
                                            N64SoundEngine.playGoldenTicketCatch()
                                        } else {
                                            fx.emitJackpotConfetti(hx, 2.6f, 0.2f, "PLUSH HAUL +${p.points}!", gantryX, 0.26f)
                                            N64SoundEngine.playSkeePocket()
                                        }
                                        statusPopup = "+${p.points} PLUSH HAUL!"
                                    }
                                }
                                if (prizes.count { !it.isHeavyDud } <= 2) spawnPrizeBay()
                            }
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
                midLabel = "GRIP: ${(effectiveGrip * 100).toInt()}%",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(mirrorFlip, clawState) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        if (clawState == ClawState.IDLE_SWAY) {
                            val dx = (drag.x / size.width.coerceAtLeast(1)) * (if (mirrorFlip) -1f else 1f)
                            gantryX = (gantryX + dx).coerceIn(0.12f, 0.88f)
                            swayVel += dx * 16f
                        }
                    }
                }
        ) {
            // LIVE OPENGL ES 2.0 3D GLASS CLAW BAY & ARTICULATED 3-PRONG CRANE!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val wSpan = 7.4f
                val hSpan = 9.4f
                fun toWx(nx: Float) = (nx - 0.5f) * wSpan
                fun toWy(ny: Float) = (0.5f - ny) * hSpan

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.09f, 0.05f, 0.22f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 46f,
                    eyeX = shx,
                    eyeY = 0.2f + shy,
                    eyeZ = 12.2f,
                    centerX = shx * 0.5f,
                    centerY = -0.2f + shy * 0.5f,
                    centerZ = 0f,
                    fogColor = GlColor(0.14f, 0.07f, 0.28f),
                    fogStart = 12f,
                    fogEnd = 28f
                )

                // Back showcase wall + carnival side pillars + plush shelf floor + overhead chrome rail
                ctx.push()
                ctx.translate(0f, 0f, -1.8f)
                ctx.scale(8.4f, 10.6f, 0.3f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.16f, 0.09f, 0.36f), GlColor.Cyan, 0.3f, N64Pattern.CHECKER_TILE)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 4.05f, 0f, -0.5f)
                    ctx.scale(0.55f, 10.4f, 1.4f)
                    ctx.drawMesh(ctx.meshes.box, GlColor(0.95f, 0.88f, 0.96f), GlColor.Gold, 0.55f, N64Pattern.CARNIVAL_STRIPES)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, toWy(0.90f), 0f)
                ctx.scale(8.0f, 0.45f, 3.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.CabinetPlum, GlColor.Gold, 0.4f, N64Pattern.WOODGRAIN)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, toWy(0.08f), 0f)
                ctx.scale(8.0f, 0.24f, 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Cyan, GlColor.White, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                // Soft overhead showcase spotlight sunbeam!
                ctx.drawLightBeam(0f, 1.2f, -0.6f, radius = 2.6f, height = 7.4f, tiltDeg = 0f, color = GlColor(1.0f, 0.90f, 0.55f, 0.09f))

                // Gantry Carriage + Vertical Steel Cable + Articulated 3-Prong 3D Claw!
                val gx = toWx(snap.gantryX)
                val cx = toWx(snap.clawX)
                val cy = toWy(snap.clawY)
                val topY = toWy(0.08f)
                ctx.push()
                ctx.translate(gx, topY, 0.1f)
                ctx.scale(0.95f, 0.45f, 0.65f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Magenta, GlColor.Gold, 0.8f, N64Pattern.METALLIC)
                ctx.pop()
                // Steel cable
                ctx.push()
                ctx.translate((gx + cx) * 0.5f, (topY + cy) * 0.5f, 0.05f)
                ctx.scale(0.08f, abs(topY - cy).coerceAtLeast(0.2f), 0.08f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                // 3-Prong Articulated Steel Claw
                ctx.push()
                ctx.translate(cx, cy, 0.1f)
                N64CharacterRigs.draw3DArticulatedClaw(ctx, openAngle = snap.jawOpenDeg, scale = 1.15f)
                ctx.pop()

                // Sculpted 3D Plush Critters & Floating Golden Tickets + Contact Shadows on Shelf!
                val shelfTopY = toWy(0.90f) + 0.25f
                snap.prizes.forEach { p ->
                    val px = toWx(p.x)
                    if (!p.grabbed) {
                        ctx.drawContactShadow(px, shelfTopY, 0.15f, 0.62f, 0.52f, 0.48f)
                    }
                    ctx.push()
                    ctx.translate(px, toWy(p.y), 0.15f)
                    ctx.scale(0.84f)
                    if (p.isGoldenTicket) {
                        N64CharacterRigs.draw3DGoldenTicket(ctx, t + p.x * 5f, tuning.googlyEyeScale)
                    } else {
                        N64CharacterRigs.draw3DPlushCritter(ctx, p.species, p.color, t + p.x * 4f, tuning.googlyEyeScale)
                    }
                    ctx.pop()
                }

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            N64ArcadeButton(
                onClick = {
                    if (clawState == ClawState.IDLE_SWAY) {
                        clawState = ClawState.DROPPING
                        N64SoundEngine.playPaddleBounce()
                    }
                },
                enabled = clawState == ClawState.IDLE_SWAY,
                containerColor = MascotBerryMagenta,
                contentColor = CollectibleTokenGold,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
                    .testTag("claw_drop_btn")
            ) {
                Text(
                    text = if (clawState == ClawState.IDLE_SWAY) "DROP 3D CLAW! ($statusPopup)" else statusPopup,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
    }
}

private data class BeatGem(val lane: Int, var y: Float, val isGoldenTicketNote: Boolean)

private class RhythmRenderSnapshot {
    @Volatile var gems: List<BeatGem> = emptyList()
    @Volatile var fever: Boolean = false
}

/**
 * 6. KAZOO-BEAT TAPPER (Real-Time OpenGL ES 2.0 3D Concert Fret Highway!)
 */
@Composable
fun RhythmTapperGame(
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
    var judgementText by remember { mutableStateOf("HIT THE MARIMBA BEATS!") }
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges) }
    var timeLeft by remember { mutableFloatStateOf(tuning.rhythmRoundSeconds) }

    val gems = remember { mutableListOf<BeatGem>() }
    val snap = remember { RhythmRenderSnapshot() }
    val fx = remember { N64FxController() }
    val strikeY = 0.82f
    val laneColors = listOf(MascotBerryMagenta, KazooElectricCyan, JiggyVictoryGreen, CollectibleTokenGold)
    val glLaneCols = listOf(GlColor.Magenta, GlColor.Cyan, GlColor.VictoryGreen, GlColor.Gold)

    val perfectWin = (tuning.rhythmPerfectWindow + modifiers.gripAndTimingBonus * 0.045f) * modifiers.paddleAndReachScale.coerceAtMost(1.5f)
    val goodWin = (tuning.rhythmGoodWindow + modifiers.gripAndTimingBonus * 0.06f) * modifiers.paddleAndReachScale.coerceAtMost(1.5f)
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun syncSnap() {
        snap.gems = gems.map { it.copy() }
        snap.fever = streak >= 10
    }

    fun pressFretLane(rawLane: Int) {
        val lane = if (mirrorFlip) 3 - rawLane else rawLane
        val target = gems.filter { it.lane == lane }.minByOrNull { abs(it.y - strikeY) }

        if (target != null && abs(target.y - strikeY) <= goodWin) {
            val isPerfect = abs(target.y - strikeY) <= perfectWin
            gems.remove(target)
            streak += 1
            val feverMult = if (streak >= 10) 2 else 1
            val gained = (if (isPerfect) 95 else 55) * feverMult
            score += gained
            onScoreDelta?.invoke(gained)
            val gx = (lane - 1.5f) * 1.65f
            val gz = (strikeY - 0.5f) * 13.5f
            val scrX = (lane + 0.5f) / 4f
            if (target.isGoldenTicketNote) {
                goldenTickets += 1
                onGoldenTicketCaught?.invoke()
                fx.emitJackpotConfetti(gx, 0.7f, gz, "GOLD BEAT +$gained!!", scrX, 0.62f)
                N64SoundEngine.playGoldenTicketCatch()
                judgementText = "GOLDEN BEAT TICKET!! (${streak}x)"
            } else {
                if (streak == 10) {
                    fx.emitJackpotConfetti(gx, 0.8f, gz, "FEVER 2x!!", scrX, 0.55f)
                } else {
                    fx.emitHit(
                        gx, 0.55f, gz,
                        color = glLaneCols[lane],
                        popupText = if (isPerfect) "PERFECT +$gained!" else "GOOD +$gained",
                        popupColor = if (isPerfect) CollectibleTokenGold else laneColors[lane],
                        screenNx = scrX, screenNy = 0.65f,
                        shake = if (isPerfect) 0.14f else 0.07f,
                        count = if (isPerfect) 12 else 7,
                        bigPopup = isPerfect
                    )
                }
                N64SoundEngine.playRhythmHit(isPerfect)
                judgementText = if (isPerfect) "PERFECT!! ${if (feverMult == 2) "FEVER 2x!" else "${streak}x"}" else "GOOD! ${streak}x"
            }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            if (shieldsLeft > 0 || tuning.godMode) {
                if (!tuning.godMode) shieldsLeft -= 1
                judgementText = "SHIELD SAVED STREAK!"
            } else {
                streak = 0
                judgementText = "WHOOPS! EARLY TAP!"
            }
        }
        syncSnap()
    }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var beatTimer = 0.25f
        var noteCounter = 0
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val speedMult = tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.22f else 1f) *
                    (if (modifiers.slowMoActive) 0.75f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                val dt = rawDt * speedMult

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                val interval = (60f / tuning.rhythmSpawnBpm.coerceAtLeast(60f)).coerceIn(0.28f, 0.85f)
                beatTimer -= dt
                if (beatTimer <= 0f) {
                    beatTimer += interval
                    noteCounter += 1
                    val lane = (noteCounter * 3 + Random.nextInt(4)) % 4
                    val isGold = (noteCounter % 7 == 0)
                    gems += BeatGem(lane, 0.04f, isGold)
                    if ((zoneDifficulty >= 3 || isElite) && noteCounter % 4 == 0) {
                        gems += BeatGem((lane + 2) % 4, 0.04f, false)
                    }
                }

                val scrollSpeed = 0.56f * tuning.rhythmNoteSpeed * (1f + (zoneDifficulty - 1) * 0.08f)
                val iter = gems.iterator()
                while (iter.hasNext()) {
                    val g = iter.next()
                    g.y += scrollSpeed * dt
                    if (g.y > strikeY + goodWin + 0.04f) {
                        iter.remove()
                        if (shieldsLeft > 0 || tuning.godMode) {
                            if (!tuning.godMode) shieldsLeft -= 1
                        } else {
                            streak = 0
                            judgementText = "MISSED BEAT!"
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
                midLabel = if (streak >= 10) "FEVER 2x ($streak)" else "STREAK: ${streak}x",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // LIVE OPENGL ES 2.0 3D PERSPECTIVE CONCERT FRET HIGHWAY!
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val highwayL = 13.5f
                fun laneToX(lane: Int) = (lane - 1.5f) * 1.65f
                fun yToZ(ny: Float) = (ny - 0.5f) * highwayL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.06f, 0.03f, 0.17f),
                    timeSec = t,
                    aspect = aspect,
                    fovY = 48f,
                    eyeX = shx,
                    eyeY = 6.2f + shy,
                    eyeZ = 9.8f,
                    centerX = shx * 0.5f,
                    centerY = 0.2f + shy * 0.4f,
                    centerZ = 0.5f,
                    fogColor = GlColor(0.11f, 0.05f, 0.26f),
                    fogStart = 12f,
                    fogEnd = 30f
                )

                // Concert Fretboard Deck + Stage Skylight Arches + Pulsing Spotlights + 4 Neon Rails
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(7.2f, 0.45f, highwayL + 1.5f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.11f, 0.06f, 0.26f), if (snap.fever) GlColor.Gold else GlColor.Magenta, 0.45f, N64Pattern.CHECKER_TILE)
                ctx.pop()
                for (archZ in listOf(-4.5f, -0.5f)) {
                    ctx.push()
                    ctx.translate(0f, 0.65f, archZ)
                    ctx.scale(3.9f, 2.8f, 0.55f)
                    ctx.drawMesh(ctx.meshes.archRib, if (snap.fever) GlColor.Gold else GlColor.Magenta, GlColor.Cyan, 0.9f, N64Pattern.METALLIC)
                    ctx.pop()
                }
                val beamCol = if (snap.fever) GlColor(1.0f, 0.86f, 0.35f, 0.16f) else GlColor(0.32f, 0.88f, 1.0f, 0.10f)
                ctx.drawLightBeam(-2.6f, 2.5f, -2.5f, radius = 1.6f, height = 6.5f, tiltDeg = -14f, color = beamCol)
                ctx.drawLightBeam(2.6f, 2.5f, -2.5f, radius = 1.6f, height = 6.5f, tiltDeg = 14f, color = beamCol)

                for (l in 0..3) {
                    ctx.push()
                    ctx.translate(laneToX(l), -0.05f, 0f)
                    ctx.scale(0.14f, 0.12f, highwayL + 1.0f)
                    ctx.drawMesh(ctx.meshes.box, glLaneCols[l], GlColor.White, 0.9f, N64Pattern.NEON_CRT, emissive = 0.25f)
                    ctx.pop()
                }

                // Glowing 3D Strike Rings at the strike bar!
                val sz = yToZ(strikeY)
                for (l in 0..3) {
                    ctx.push()
                    ctx.translate(laneToX(l), 0.08f, sz)
                    ctx.scale(0.62f, 0.22f, 0.62f)
                    ctx.drawMesh(ctx.meshes.torus, glLaneCols[l], GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.38f)
                    ctx.pop()
                }

                // Spinning 3D Star Beat Gems & Golden Tickets gliding down the fretboard + Contact Shadows!
                snap.gems.forEach { g ->
                    val gx = laneToX(g.lane); val gz = yToZ(g.y)
                    ctx.drawContactShadow(gx, -0.08f, gz, 0.56f, 0.56f, 0.50f)
                    ctx.push()
                    ctx.translate(gx, 0.42f, gz)
                    if (g.isGoldenTicketNote) {
                        ctx.scale(0.76f)
                        N64CharacterRigs.draw3DGoldenTicket(ctx, t + g.lane, tuning.googlyEyeScale)
                    } else {
                        ctx.rotate(t * 150f, 0f, 1f, 0f)
                        ctx.scale(0.58f, 0.58f, 0.48f)
                        ctx.drawMesh(ctx.meshes.star, glLaneCols[g.lane], GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.25f)
                    }
                    ctx.pop()
                }

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            if (tuning.showHitboxes) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        color = WitchGlitchLime.copy(alpha = 0.35f),
                        topLeft = Offset(0f, (strikeY - perfectWin) * size.height),
                        size = Size(size.width, perfectWin * 2f * size.height),
                        style = Stroke(2f)
                    )
                }
            }

            Text(
                text = judgementText,
                style = MaterialTheme.typography.headlineSmall,
                color = if (streak >= 10) CollectibleTokenGold else KazooElectricCyan,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                val labels = listOf("A", "B", "X", "Y")
                for (lane in 0..3) {
                    N64ArcadeButton(
                        onClick = { pressFretLane(lane) },
                        containerColor = laneColors[lane],
                        contentColor = N64NightIndigo,
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("rhythm_fret_$lane")
                    ) {
                        Text(labels[lane], style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }
    }
}
