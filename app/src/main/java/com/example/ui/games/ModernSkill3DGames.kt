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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.N64ArcadeButton
import com.example.ui.theme.ChompingBombRed
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.TikiJungleOrange
import com.example.ui.theme.WarmPaperCream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// =================================================================================================
// 18. KEY-MASTER VAULT 64 (2-Stage X/Y Precision Brass Keyhole Prize-Locker!)
// =================================================================================================

private data class VaultLock(val col: Int, val row: Int, val x: Float, val y: Float, val pts: Int, val isGold: Boolean, var unlocked: Boolean = false)

private class KeyMasterRenderSnapshot {
    @Volatile var keyX: Float = 0.2f
    @Volatile var keyY: Float = 0.14f
    @Volatile var stage: Int = 0 // 0=sliding X, 1=rising Y, 2=inserting
    @Volatile var locks: List<VaultLock> = emptyList()
}

@Composable
fun KeyMasterGame(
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
    var timeLeft by remember { mutableFloatStateOf(tuning.keyRoundSeconds) }
    var stage by remember { mutableIntStateOf(0) } // 0=slide X, 1=rise Y
    var keyX by remember { mutableFloatStateOf(0.20f) }
    var keyY by remember { mutableFloatStateOf(0.12f) }
    var dirX by remember { mutableFloatStateOf(1f) }
    var dirY by remember { mutableFloatStateOf(1f) }
    var bannerText by remember { mutableStateOf("STAGE 1: TAP TO LOCK KEY COLUMN (X)!") }

    val locks = remember {
        mutableListOf(
            VaultLock(0, 0, 0.24f, 0.34f, 160, false),
            VaultLock(1, 0, 0.50f, 0.34f, 180, false),
            VaultLock(2, 0, 0.76f, 0.34f, 160, false),
            VaultLock(0, 1, 0.24f, 0.58f, 260, false),
            VaultLock(1, 1, 0.50f, 0.58f, 300, false),
            VaultLock(2, 1, 0.76f, 0.58f, 260, false),
            VaultLock(1, 2, 0.50f, 0.82f, 520, true)
        )
    }
    val snap = remember { KeyMasterRenderSnapshot() }
    val fx = remember { N64FxController() }

    fun syncSnap() {
        snap.keyX = keyX; snap.keyY = keyY; snap.stage = stage
        snap.locks = locks.map { it.copy() }
    }

    fun onTapLock() {
        if (stage == 0) {
            stage = 1
            keyY = 0.14f
            dirY = 1f
            bannerText = "STAGE 2: TAP RIGHT ON A GLOWING KEYHOLE!"
            N64SoundEngine.playMenuMove()
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            val tol = (0.092f * modifiers.paddleAndReachScale).coerceIn(0.068f, 0.16f)
            val hit = locks.firstOrNull { !it.unlocked && abs(it.x - keyX) <= tol && abs(it.y - keyY) <= tol }
            if (hit != null && !(bossShieldActive && Random.nextFloat() < 0.24f)) {
                hit.unlocked = true
                score += hit.pts
                onScoreDelta?.invoke(hit.pts)
                val wx = (hit.x - 0.5f) * 7.2f; val wy = (hit.y - 0.48f) * 8.6f
                if (hit.isGold) {
                    goldenTickets += 1; onGoldenTicketCaught?.invoke()
                    bannerText = "GRAND VAULT UNLOCKED!! +${hit.pts} +1 TICKET!"
                    fx.emitJackpotConfetti(wx, wy, 0.3f, "VAULT +${hit.pts}!!", hit.x, 1f - hit.y)
                    N64SoundEngine.playGoldenTicketCatch()
                } else {
                    bannerText = "CLICK!! PRIZE BOX OPENED +${hit.pts}!"
                    fx.emitHit(wx, wy, 0.3f, GlColor.JiggyGold, "UNLOCKED +${hit.pts}!", CollectibleTokenGold, hit.x, 1f - hit.y, shake = 0.12f, count = 12)
                    N64SoundEngine.playSkeePocket()
                }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (locks.all { it.unlocked }) {
                    locks.forEach { it.unlocked = false }
                    score += 250; onScoreDelta?.invoke(250)
                    fx.emitJackpotConfetti(0f, 1.0f, 0.4f, "ALL VAULTS CLEARED +250!!", 0.5f, 0.3f)
                }
            } else {
                bannerText = "CLINK! MISSED KEYHOLE! TRY AGAIN!"
                N64SoundEngine.playPaddleBounce()
            }
            stage = 0
            keyY = 0.12f
        }
        syncSnap()
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val dt = rawDt * tuning.globalGameSpeed * (if (modifiers.slowMoActive) 0.74f else 1f) * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                val spd = (0.58f + (zoneDifficulty - 1) * 0.12f + if (isElite) 0.14f else 0f) * tuning.keySlideSpeed
                if (stage == 0) {
                    keyX += dirX * spd * dt
                    if (keyX > 0.84f) { keyX = 0.84f; dirX = -1f }
                    if (keyX < 0.16f) { keyX = 0.16f; dirX = 1f }
                } else {
                    keyY += dirY * (spd * 1.10f) * dt
                    if (keyY > 0.88f) { keyY = 0.88f; dirY = -1f }
                    if (keyY < 0.14f) { keyY = 0.14f; dirY = 1f }
                }
                syncSnap()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!bossMode) {
            MiniGameHudBar(
                leftLabel = "SCORE: $score / $targetScore",
                midLabel = if (stage == 0) "ALIGN COLUMN" else "ALIGN HEIGHT!",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures { onTapLock() } }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.20f, 0.12f, 0.08f),
                    timeSec = t, aspect = aspect, fovY = 46f,
                    eyeX = shx, eyeY = 0.2f + shy, eyeZ = 11.4f,
                    centerX = 0f, centerY = 0.2f, centerZ = 0f,
                    fogColor = GlColor(0.32f, 0.20f, 0.14f),
                    fogStart = 14f, fogEnd = 34f
                )
                ctx.setPointLight(0, (snap.keyX - 0.5f) * 7.2f, (snap.keyY - 0.48f) * 8.6f, 2.5f, GlColor.JiggyGold, radius = 6.5f)

                // Brass Vault Showcase Cabinet Backplate
                ctx.push()
                ctx.translate(0f, 0.2f, -1.6f)
                ctx.scale(8.8f, 10.6f, 0.4f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Mahogany, GlColor.Brass, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()

                // 3D Prize Lock Boxes & Keyholes
                snap.locks.forEach { lk ->
                    val wx = (lk.x - 0.5f) * 7.2f; val wy = (lk.y - 0.48f) * 8.6f
                    val boxCol = when {
                        lk.unlocked -> GlColor.Charcoal
                        lk.isGold -> GlColor.JiggyGold
                        lk.row == 1 -> GlColor.BanjoCobalt
                        else -> GlColor.SpiralEmerald
                    }
                    ctx.push()
                    ctx.translate(wx, wy, -0.4f)
                    ctx.scale(if (lk.isGold) 1.65f else 1.32f, 1.12f, 0.9f)
                    ctx.drawMesh(ctx.meshes.box, boxCol, GlColor.Cream, 0.85f, if (lk.isGold) N64Pattern.HONEYCOMB_BRASS else N64Pattern.METALLIC, emissive = if (!lk.unlocked && lk.isGold) 0.28f else 0.08f)
                    ctx.pop()
                    // Dark glowing keyhole target ring on front face
                    ctx.push()
                    ctx.translate(wx, wy, 0.12f)
                    ctx.rotate(90f, 1f, 0f, 0f)
                    ctx.scale(0.32f, 0.10f, 0.32f)
                    ctx.drawMesh(ctx.meshes.thickTorus, if (lk.unlocked) GlColor.Charcoal else GlColor.WarmLantern, GlColor.White, 1.0f, emissive = if (lk.unlocked) 0f else 0.42f)
                    ctx.pop()
                }

                // Articulated 3D Brass Key Carriage!
                val kx = (snap.keyX - 0.5f) * 7.2f; val ky = (snap.keyY - 0.48f) * 8.6f
                ctx.push()
                ctx.translate(kx, ky, 0.65f)
                // Key ring bow
                ctx.push()
                ctx.translate(0f, -0.35f, 0.25f)
                ctx.scale(0.38f, 0.38f, 0.18f)
                ctx.drawMesh(ctx.meshes.thickTorus, GlColor.JiggyGold, GlColor.White, 1.0f, N64Pattern.METALLIC, emissive = 0.25f)
                ctx.pop()
                // Key blade pointing into keyhole
                ctx.push()
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.14f, 0.72f, 0.14f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                ctx.pop()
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

            N64ArcadeButton(
                onClick = { onTapLock() },
                containerColor = if (stage == 0) KazooElectricCyan else CollectibleTokenGold,
                contentColor = N64NightIndigo,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).testTag("key_master_lock_btn")
            ) {
                Text(if (stage == 0) "LOCK COLUMN (X)!" else "INSERT KEY (Y)!!", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

// =================================================================================================
// 19. REEL-EM-IN FISHING 64 (Sunlit Ripple Pond + Tension Bar Physics + Googly 3D Lunkers!)
// =================================================================================================

private class FishingRenderSnapshot {
    @Volatile var phase: Int = 0 // 0=ready, 1=waiting, 2=reeling!
    @Volatile var bobberZ: Float = 0.35f
    @Volatile var bobberBob: Float = 0f
    @Volatile var fishProgress: Float = 0f
    @Volatile var isGoldLunker: Boolean = false
}

@Composable
fun ArcadeFishingGame(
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
    var fishCaught by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableFloatStateOf(tuning.fishingRoundSeconds) }

    var phase by remember { mutableIntStateOf(0) } // 0=idle on dock, 1=waiting for bite, 2=reeling!
    var isHoldingReel by remember { mutableStateOf(false) }
    var lineTension by remember { mutableFloatStateOf(0.35f) }
    var reelProgress by remember { mutableFloatStateOf(0f) }
    var fishIsGold by remember { mutableStateOf(false) }
    var bannerText by remember { mutableStateOf("TAP CAST TO DROP YOUR LINE INTO SPIRAL POND!") }

    val physicsLoop = remember { FixedTimestepLoop() }
    val snap = remember { FishingRenderSnapshot() }
    val fx = remember { N64FxController() }

    fun syncSnap() {
        snap.phase = phase
        snap.bobberZ = 0.25f + reelProgress * 0.52f
        snap.bobberBob = if (phase == 2) (lineTension - 0.4f) else 0f
        snap.fishProgress = reelProgress
        snap.isGoldLunker = fishIsGold
    }

    fun castLine() {
        if (phase != 0) return
        phase = 1
        reelProgress = 0f
        lineTension = 0.35f
        fishIsGold = Random.nextFloat() < (0.28f + modifiers.ticketMagnetRadius * 0.2f)
        bannerText = "BOBBER OUT... WAIT FOR THE SPLASH!"
        N64SoundEngine.playClawGrab()
        syncSnap()
    }

    LaunchedEffect(Unit) { syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        physicsLoop.reset()
        var lastNanos = 0L
        var biteCountdown = 1.1f
        var fightClock = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                val scaledDt = rawDt * tuning.globalGameSpeed * (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)
                fightClock += scaledDt

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                if (phase == 1) {
                    biteCountdown -= scaledDt
                    if (biteCountdown <= 0f) {
                        phase = 2
                        biteCountdown = Random.nextDouble(0.85, 1.65).toFloat()
                        bannerText = if (fishIsGold) "GOLDEN LUNKER BITE!! TAP & HOLD REEL!" else "FISH ON!! KEEP TENSION IN GOLD ZONE!"
                        fx.emitHit(0f, 0.4f, -2.5f, GlColor.PondTurquoise, "SPLASH!!", KazooElectricCyan, 0.5f, 0.38f, shake = 0.14f, count = 12)
                        N64SoundEngine.playJumpBoing()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                } else if (phase == 2) {
                    val fishPull = (0.32f + 0.30f * sin(fightClock * 3.8f).coerceAtLeast(0f)) *
                        tuning.fishingPullStrength * (1f + (zoneDifficulty - 1) * 0.12f)
                    physicsLoop.advance(scaledDt) { dt ->
                        if (phase != 2) return@advance
                        lineTension = N64PhysicsSolvers.stepReelTension(lineTension, fishPull, isHoldingReel, dt)
                        if (lineTension in 0.22f..0.82f) {
                            val pullSpeed = (if (isHoldingReel) 0.44f else 0.12f) * modifiers.fireAndChargeScale
                            reelProgress = (reelProgress + pullSpeed * dt).coerceAtMost(1f)
                        } else if (lineTension > 0.96f) {
                            phase = 0
                            isHoldingReel = false
                            bannerText = "LINE SNAPPED! RELEASE WHEN RED!"
                            N64SoundEngine.playBombHiss()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (lineTension < 0.04f) {
                            reelProgress = (reelProgress - 0.18f * dt).coerceAtLeast(0f)
                        }

                        if (reelProgress >= 1f) {
                            phase = 0
                            isHoldingReel = false
                            fishCaught += 1
                            val pts = if (fishIsGold) 380 else 210
                            score += pts
                            onScoreDelta?.invoke(pts)
                            if (fishIsGold) {
                                goldenTickets += 1; onGoldenTicketCaught?.invoke()
                                bannerText = "HAULED IN GOLDEN LUNKER!! +$pts +1 TICKET!"
                                fx.emitJackpotConfetti(0f, 1.1f, 0.5f, "LUNKER +$pts!!", 0.5f, 0.45f)
                                N64SoundEngine.playGoldenTicketCatch()
                            } else {
                                bannerText = "NICE CATCH!! +$pts PTS! CAST AGAIN!"
                                fx.emitHit(0f, 1.0f, 0.5f, GlColor.JiggyGold, "CAUGHT +$pts!", CollectibleTokenGold, 0.5f, 0.45f, shake = 0.12f, count = 12)
                                N64SoundEngine.playJackpotFanfare()
                            }
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                midLabel = "FISH: $fishCaught",
                rightLabel = "${timeLeft.toInt()}s • ${goldenTickets}T",
                progress = (score.toFloat() / targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(phase) {
                    detectTapGestures(
                        onPress = {
                            if (phase == 0) {
                                castLine()
                            } else if (phase == 2) {
                                isHoldingReel = true
                                tryAwaitRelease()
                                isHoldingReel = false
                            }
                        }
                    )
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor.StorybookSky,
                    timeSec = t, aspect = aspect, fovY = 46f,
                    eyeX = shx, eyeY = 4.6f + shy, eyeZ = 8.6f,
                    centerX = 0f, centerY = 0.3f, centerZ = -2.0f,
                    fogColor = GlColor(0.90f, 0.86f, 0.72f),
                    fogStart = 14f, fogEnd = 42f
                )
                ctx.drawSkyDome(t, GlColor(0.24f, 0.58f, 0.94f), GlColor(1.0f, 0.88f, 0.64f), cloudPuffs = 5)
                ctx.setPointLight(0, 0f, 3.2f, -2.5f, GlColor.WarmLantern, radius = 11f)

                // Shimmering Animated 3D Spiral Pond Water Surface!
                ctx.push()
                ctx.translate(0f, -0.35f, -3.5f)
                ctx.scale(18.0f, 0.35f, 16.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.PondTurquoise, GlColor.Cream, 0.95f, N64Pattern.WATER_RIPPLE, uvScale = 3.2f, reflectivity = 0.42f)
                ctx.pop()

                // Foreground Honey-Oak Fishing Pier Dock
                ctx.push()
                ctx.translate(0f, -0.05f, 4.6f)
                ctx.scale(5.4f, 0.45f, 3.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                ctx.pop()

                // Cozy Spiral Mountain Green Grassy Far Shore + Hills
                ctx.push()
                ctx.translate(0f, 0.25f, -10.5f)
                ctx.scale(18.0f, 1.5f, 4.0f)
                ctx.drawMesh(ctx.meshes.box, GlColor.SpiralEmerald, GlColor.HoneyLeaf, 0.25f, N64Pattern.GRASS_DIRT)
                ctx.pop()

                // Bobbing 3D Fishing Float & Thrashing Fish!
                if (snap.phase >= 1) {
                    val bz = -4.2f + snap.fishProgress * 6.4f
                    val bobY = sin(t * (if (snap.phase == 2) 14f else 4f)) * (if (snap.phase == 2) 0.28f else 0.08f)
                    ctx.push()
                    ctx.translate(sin(t * 7f) * (if (snap.phase == 2) 0.45f else 0.05f), 0.15f + bobY, bz)
                    ctx.scale(0.32f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.KazooieRed, GlColor.White, 0.9f)
                    ctx.pop()

                    if (snap.phase == 2) {
                        val fishX = sin(t * 9f) * 0.55f
                        ctx.push()
                        ctx.translate(fishX, 0.05f + abs(bobY) * 1.4f, bz - 0.35f)
                        ctx.rotate(sin(t * 12f) * 28f, 0f, 1f, 0f)
                        ctx.scale(0.55f, 0.42f, 0.95f)
                        ctx.drawMesh(
                            ctx.meshes.sphere,
                            if (snap.isGoldLunker) GlColor.JiggyGold else GlColor.BanjoCobalt,
                            GlColor.WarmLantern, 0.95f,
                            if (snap.isGoldLunker) N64Pattern.HONEYCOMB_BRASS else N64Pattern.METALLIC
                        )
                        ctx.pop()
                    }
                }
                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(text = bannerText, style = MaterialTheme.typography.labelLarge, color = CollectibleTokenGold)
                if (phase == 2) {
                    // Live Tension Sweet-Spot Gauge!
                    Canvas(modifier = Modifier.fillMaxWidth().height(20.dp).padding(top = 6.dp)) {
                        drawRoundRect(Color(0xFF2B1911), cornerRadius = CornerRadius(8f, 8f))
                        // Green/Gold sweet spot (0.22..0.82)
                        drawRoundRect(
                            color = JiggyVictoryGreen.copy(alpha = 0.55f),
                            topLeft = Offset(size.width * 0.22f, 2f),
                            size = Size(size.width * 0.60f, size.height - 4f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        // Red danger snap zone (0.82..1.0)
                        drawRoundRect(
                            color = ChompingBombRed.copy(alpha = 0.65f),
                            topLeft = Offset(size.width * 0.82f, 2f),
                            size = Size(size.width * 0.18f, size.height - 4f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        val needleX = size.width * lineTension.coerceIn(0f, 1f)
                        drawRoundRect(
                            color = WarmPaperCream,
                            topLeft = Offset((needleX - 5f).coerceIn(0f, size.width - 10f), 0f),
                            size = Size(10f, size.height),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { reelProgress },
                        color = CollectibleTokenGold,
                        trackColor = Color(0xFF2B1911),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp)
                    )
                }
            }

            N64ArcadeButton(
                onClick = { if (phase == 0) castLine() },
                containerColor = when (phase) {
                    0 -> JiggyVictoryGreen
                    1 -> TikiJungleOrange
                    else -> if (isHoldingReel) CollectibleTokenGold else KazooElectricCyan
                },
                contentColor = N64NightIndigo,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).testTag("fishing_action_btn")
            ) {
                Text(
                    text = when (phase) {
                        0 -> "CAST LINE!"
                        1 -> "WAIT FOR BITE..."
                        else -> "PRESS & HOLD SCREEN TO REEL!!"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
    }
}

// =================================================================================================
// 20. LASER-VAULT DODGE 64 (Drag Clink Around 3D Brass Vault Dodging Sweeping Lasers!)
// =================================================================================================

private data class VaultLoot(var x: Float, var z: Float, val isTicket: Boolean)

private class LaserRenderSnapshot {
    @Volatile var playerX: Float = 0.5f
    @Volatile var playerZ: Float = 0.72f
    @Volatile var sweepAngleRad: Float = 0f
    @Volatile var barZ: Float = 0.25f
    @Volatile var loots: List<VaultLoot> = emptyList()
}

@Composable
fun LaserDodgeGame(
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
    var shieldsLeft by remember { mutableIntStateOf(modifiers.shieldCharges + 2) }
    var timeLeft by remember { mutableFloatStateOf(tuning.laserRoundSeconds) }

    var playerX by remember { mutableFloatStateOf(0.5f) }
    var playerZ by remember { mutableFloatStateOf(0.75f) }
    var sweepAngle by remember { mutableFloatStateOf(0.4f) }
    var barZ by remember { mutableFloatStateOf(0.22f) }
    var barDir by remember { mutableFloatStateOf(1f) }
    var invulnTimer by remember { mutableFloatStateOf(0f) }

    val loots = remember { mutableListOf<VaultLoot>() }
    val snap = remember { LaserRenderSnapshot() }
    val fx = remember { N64FxController() }
    val mirrorFlip = reversedControls || mutator == EliteMutator.MIRROR_CIRCUIT

    fun spawnLoot() {
        loots += VaultLoot(
            x = Random.nextDouble(0.16, 0.84).toFloat(),
            z = Random.nextDouble(0.16, 0.84).toFloat(),
            isTicket = Random.nextFloat() < (0.24f + modifiers.ticketMagnetRadius * 0.16f)
        )
    }

    fun syncSnap() {
        snap.playerX = playerX; snap.playerZ = playerZ
        snap.sweepAngleRad = sweepAngle; snap.barZ = barZ
        snap.loots = loots.map { it.copy() }
    }

    LaunchedEffect(Unit) { repeat(3) { spawnLoot() }; syncSnap() }

    LaunchedEffect(isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        var survivalAcc = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) { lastNanos = now; return@withFrameNanos }
                val rawDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                fx.step(rawDt)
                if (invulnTimer > 0f) invulnTimer = (invulnTimer - rawDt).coerceAtLeast(0f)

                val dt = rawDt * tuning.globalGameSpeed *
                    (if (mutator == EliteMutator.HYPER_OVERCLOCK) 1.22f else 1f) *
                    (if (modifiers.slowMoActive) 0.72f else 1f) *
                    (if (bossMode) tuning.bossOverdriveSpeedMult else 1f)

                if (!bossMode) {
                    timeLeft -= rawDt * (if (modifiers.slowMoActive) 0.75f else 1f)
                    if (timeLeft <= 0f) {
                        onRoundComplete(score, goldenTickets)
                        return@withFrameNanos
                    }
                }

                // Passive survival drip points!
                survivalAcc += dt
                if (survivalAcc >= 0.8f) {
                    survivalAcc -= 0.8f
                    score += 20; onScoreDelta?.invoke(20)
                }

                val beamSpd = tuning.laserBeamSpeed * (1f + (zoneDifficulty - 1) * 0.16f + if (isElite) 0.18f else 0f)
                sweepAngle += 0.92f * beamSpd * dt
                barZ += barDir * 0.30f * beamSpd * dt
                if (barZ > 0.86f) { barZ = 0.86f; barDir = -1f }
                if (barZ < 0.14f) { barZ = 0.14f; barDir = 1f }

                // Collect Jiggies & Golden Tickets
                val pickupR = 0.095f + modifiers.ticketMagnetRadius * 0.28f
                val iter = loots.iterator()
                while (iter.hasNext()) {
                    val lt = iter.next()
                    if (hypot(playerX - lt.x, playerZ - lt.z) < pickupR) {
                        iter.remove()
                        val wx = (lt.x - 0.5f) * 7.2f; val wz = (lt.z - 0.5f) * 10.6f
                        if (lt.isTicket) {
                            goldenTickets += 1; score += 150
                            onScoreDelta?.invoke(150); onGoldenTicketCaught?.invoke()
                            fx.emitJackpotConfetti(wx, 0.8f, wz, "+150 +1 TICKET!!", lt.x, lt.z)
                            N64SoundEngine.playGoldenTicketCatch()
                        } else {
                            score += 110; onScoreDelta?.invoke(110)
                            fx.emitHit(wx, 0.7f, wz, GlColor.JiggyGold, "+110 JIGGY!", CollectibleTokenGold, lt.x, lt.z, shake = 0.08f, count = 10)
                            N64SoundEngine.playSkeePocket()
                        }
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                while (loots.size < 3) spawnLoot()

                // Laser collision check: distance to rotating center beam + horizontal sweeping bar!
                if (invulnTimer <= 0f) {
                    val px = playerX - 0.5f; val pz = playerZ - 0.5f
                    val distCenter = hypot(px, pz)
                    val perpDist = abs(px * (-sin(sweepAngle)) + pz * cos(sweepAngle))
                    val hitRotor = distCenter > 0.06f && perpDist < 0.042f
                    val hitBar = abs(playerZ - barZ) < 0.036f
                    if (hitRotor || hitBar) {
                        invulnTimer = 1.0f
                        val wx = (playerX - 0.5f) * 7.2f; val wz = (playerZ - 0.5f) * 10.6f
                        if (shieldsLeft > 0 || tuning.godMode) {
                            if (!tuning.godMode) shieldsLeft -= 1
                            fx.emitHit(wx, 0.7f, wz, GlColor.Cyan, "SHIELD ZAP!", KazooElectricCyan, playerX, playerZ, shake = 0.14f)
                            N64SoundEngine.playPaddleBounce()
                        } else {
                            score = (score - 75).coerceAtLeast(0)
                            fx.emitExplosion(wx, 0.7f, wz, "ZAPPED! -75", Color(0xFFFF4D4D), playerX, playerZ)
                            N64SoundEngine.playBombHiss()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                        val dy = drag.y / size.height.coerceAtLeast(1)
                        playerX = (playerX + dx).coerceIn(0.08f, 0.92f)
                        playerZ = (playerZ + dy).coerceIn(0.08f, 0.92f)
                    }
                }
        ) {
            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                val floorW = 7.2f; val floorL = 10.6f
                fun toWx(nx: Float) = (nx - 0.5f) * floorW
                fun toWz(nz: Float) = (nz - 0.5f) * floorL

                val (shx, shy) = fx.shakeOffset(t)
                ctx.beginFrame(
                    clearColor = GlColor(0.18f, 0.11f, 0.09f),
                    timeSec = t, aspect = aspect, fovY = 46f,
                    eyeX = shx, eyeY = 10.6f + shy, eyeZ = 8.0f,
                    centerX = shx * 0.4f, centerY = 0f, centerZ = 0.2f,
                    fogColor = GlColor(0.28f, 0.18f, 0.14f),
                    fogStart = 13f, fogEnd = 34f
                )
                ctx.setPointLight(0, 0f, 2.2f, 0f, GlColor.KazooieRed, radius = 8.5f)
                ctx.setPointLight(1, toWx(snap.playerX), 2.0f, toWz(snap.playerZ), GlColor.JiggyGold, radius = 6.0f)

                // Glossy Marble & Brass Vault Floor
                ctx.push()
                ctx.translate(0f, -0.35f, 0f)
                ctx.scale(floorW + 0.6f, 0.45f, floorL + 0.6f)
                ctx.drawMesh(ctx.meshes.box, GlColor(0.32f, 0.24f, 0.22f), GlColor.Brass, 0.6f, N64Pattern.CHECKER_TILE, reflectivity = 0.24f)
                ctx.pop()

                // Center Brass Turret Hub + Rotating Crimson 3D Laser Beam
                ctx.push()
                ctx.translate(0f, 0.45f, 0f)
                ctx.scale(0.55f, 0.85f, 0.55f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.KazooieRed, 1.0f, N64Pattern.HONEYCOMB_BRASS)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.42f, 0f)
                ctx.rotate(-snap.sweepAngleRad * 57.2958f, 0f, 1f, 0f)
                ctx.scale(9.4f, 0.16f, 0.16f)
                ctx.drawMesh(ctx.meshes.box, GlColor.KazooieRed, GlColor.JiggyGold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.72f)
                ctx.pop()

                // Sweeping Horizontal Gold-Red Security Laser Bar
                ctx.push()
                ctx.translate(0f, 0.36f, toWz(snap.barZ))
                ctx.scale(floorW + 0.2f, 0.14f, 0.16f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Orange, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.65f)
                ctx.pop()

                // Spawning Floating 3D Jiggies & Golden Tickets
                snap.loots.forEach { lt ->
                    val lx = toWx(lt.x); val lz = toWz(lt.z)
                    ctx.drawContactShadow(lx, -0.08f, lz, 0.42f, 0.42f, 0.46f)
                    ctx.push()
                    ctx.translate(lx, 0.52f + sin(t * 4f + lt.x * 6f) * 0.12f, lz)
                    if (lt.isTicket) {
                        ctx.scale(0.66f)
                        N64CharacterRigs.draw3DGoldenTicket(ctx, t, tuning.googlyEyeScale)
                    } else {
                        ctx.rotate(t * 90f, 0f, 1f, 0f)
                        ctx.scale(0.48f)
                        ctx.drawMesh(ctx.meshes.star, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.HONEYCOMB_BRASS, emissive = 0.28f)
                    }
                    ctx.pop()
                }

                // Player 3D Clink Coin Hero!
                val px = toWx(snap.playerX); val pz = toWz(snap.playerZ)
                ctx.drawContactShadow(px, -0.08f, pz, 0.52f, 0.52f, 0.58f)
                ctx.push()
                ctx.translate(px, 0.44f, pz)
                ctx.scale(0.56f)
                N64CharacterRigs.draw3DClink(ctx, t, tuning.googlyEyeScale)
                ctx.pop()

                fx.render3D(ctx)
            }

            N64FloatingPopupsOverlay(fx = fx)

            Text(
                text = "DRAG CLINK TO DODGE LASERS & GRAB JIGGIES!",
                style = MaterialTheme.typography.labelLarge,
                color = CollectibleTokenGold,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
            )
        }
    }
}
