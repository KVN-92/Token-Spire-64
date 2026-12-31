package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.N64SoundEngine
import com.example.audio.VoiceSpeaker
import com.example.gl3d.N64GlViewport
import com.example.gl3d.N64SceneRenderers
import com.example.model.ArcadeGameType
import com.example.model.ComputedSynergyModifiers
import com.example.model.EliteMutator
import com.example.model.EliteWarden
import com.example.model.GameTuningConfig
import com.example.ui.components.CurvedCrtFrame
import com.example.ui.components.MenuSfxStyle
import com.example.ui.components.N64ArcadeButton
import com.example.ui.components.N64BeveledPanel
import com.example.ui.components.N64CharacterPortrait
import com.example.ui.components.N64DialogueBanner
import com.example.ui.components.N64MarqueePlaque
import com.example.ui.theme.ChompingBombRed
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.N64CabinetPlum
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.N64ShelfViolet
import com.example.ui.theme.TikiJungleOrange
import com.example.ui.theme.WarmPaperCream
import com.example.ui.theme.WitchGlitchLime
import com.example.viewmodel.TokenSpireScreen
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Full-screen Curved CRT Cabinet Gameplay Arena with Rareware "Context Sensitive!" badge,
 * live 3D Elite Mini-Boss Warden sabotage attacks on ELITE nodes, and pause freeze.
 */
@Composable
fun CabinetGameplayScreen(
    active: TokenSpireScreen.ActiveCabinet,
    tuning: GameTuningConfig,
    modifiers: ComputedSynergyModifiers,
    targetScore: Int,
    externalPause: Boolean,
    onFinishCabinet: (score: Int, targetScore: Int, goldenTickets: Int) -> Unit,
    onForfeitToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localPauseModal by remember { mutableStateOf(false) }
    val paused = localPauseModal || externalPause

    // Elite Mini-Boss Warden active sabotage states
    var eliteGlitchActive by remember(active.attemptKey) { mutableStateOf(false) }
    var eliteReversedActive by remember(active.attemptKey) { mutableStateOf(false) }
    var eliteShieldActive by remember(active.attemptKey) { mutableStateOf(false) }
    var eliteBannerText by remember(active.attemptKey) {
        mutableStateOf(active.warden?.let { "${it.wardenName}: ${it.sabotageName} READY!" } ?: "")
    }

    LaunchedEffect(paused, active.attemptKey, active.warden) {
        val warden = active.warden ?: return@LaunchedEffect
        if (!active.isElite || paused) return@LaunchedEffect
        var lastNanos = 0L
        var sabTimer = tuning.eliteWardenSabotageInterval.coerceAtLeast(4.5f)
        var clearTimer = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                if (clearTimer > 0f) {
                    clearTimer -= dt
                    if (clearTimer <= 0f) {
                        eliteGlitchActive = false
                        eliteReversedActive = false
                        eliteShieldActive = false
                        eliteBannerText = "${warden.wardenName} is recharging sabotage..."
                    }
                }
                sabTimer -= dt
                if (sabTimer <= 0f) {
                    sabTimer = tuning.eliteWardenSabotageInterval.coerceAtLeast(4.5f)
                    clearTimer = tuning.bossGlitchDuration.coerceIn(1.2f, 3.8f)
                    when (warden) {
                        EliteWarden.BARON_VON_FLIPPER -> {
                            eliteGlitchActive = true
                            eliteBannerText = "\"${warden.sabotageQuip}\""
                        }
                        EliteWarden.SIR_QUACKS_A_LOT -> {
                            eliteShieldActive = true
                            eliteBannerText = "\"${warden.sabotageQuip}\""
                        }
                        EliteWarden.PUCK_ZILLA_64 -> {
                            eliteGlitchActive = true
                            eliteShieldActive = true
                            eliteBannerText = "\"${warden.sabotageQuip}\""
                        }
                        EliteWarden.CAPTAIN_SLAM_DUNK -> {
                            eliteReversedActive = true
                            eliteBannerText = "\"${warden.sabotageQuip}\""
                        }
                    }
                    N64SoundEngine.playVoiceDialogue(warden.voiceSpeaker, 3)
                    N64SoundEngine.playBossMorphGlitch()
                }
            }
        }
    }

    BackHandler {
        localPauseModal = !localPauseModal
        N64SoundEngine.playPauseJingle(localPauseModal)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .displayCutoutPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        // Top Bezel Strip with Conker-style Context-Sensitive Bulb & Pause (leaves room for floating Mute/Wrench)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 96.dp, bottom = 4.dp)
        ) {
            Surface(
                color = if (active.isElite) Color(0xFF471A14) else N64ShelfViolet,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, if (active.isElite) TikiJungleOrange else CollectibleTokenGold),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = if (active.isElite) TikiJungleOrange else CollectibleTokenGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (active.isSandboxTest) "SANDBOX: ${active.gameType.shortCode}"
                        else if (active.isElite) "ELITE: ${active.gameType.title.uppercase()}"
                        else active.gameType.title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmPaperCream,
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = {
                    localPauseModal = true
                    N64SoundEngine.playPauseJingle(true)
                },
                modifier = Modifier.testTag("cabinet_pause_btn")
            ) {
                Icon(
                    Icons.Default.Pause,
                    contentDescription = stringResource(R.string.cd_pause_game),
                    tint = KazooElectricCyan
                )
            }
        }

        // Compact Live Elite Mini-Boss Warden Face + Dialogue Strip during Elite Encounters!
        if (active.isElite && active.warden != null) {
            N64BeveledPanel(
                borderColor = if (eliteGlitchActive || eliteReversedActive || eliteShieldActive) ChompingBombRed else TikiJungleOrange,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    N64CharacterPortrait(
                        speaker = active.warden.voiceSpeaker,
                        isTalking = eliteGlitchActive || eliteReversedActive || eliteShieldActive,
                        eyeScale = tuning.googlyEyeScale,
                        sizeDp = 44.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ELITE WARDEN: ${active.warden.wardenName.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CollectibleTokenGold
                        )
                        Text(
                            text = eliteBannerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (eliteGlitchActive || eliteReversedActive || eliteShieldActive) ChompingBombRed else WarmPaperCream,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        CurvedCrtFrame(
            scanlineIntensity = tuning.crtScanlineIntensity,
            curvatureGlow = tuning.crtCurvatureGlow,
            glitchActive = eliteGlitchActive,
            reversedControlsActive = eliteReversedActive,
            accentColor = if (active.isElite) TikiJungleOrange else KazooElectricCyan,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            key(active.attemptKey, active.gameType) {
                MountArcadeGame(
                    gameType = active.gameType,
                    tuning = tuning,
                    modifiers = modifiers,
                    zoneDifficulty = active.zoneDifficulty,
                    mutator = active.mutator,
                    targetScore = targetScore,
                    isPaused = paused,
                    isElite = active.isElite,
                    bossMode = false,
                    reversedControls = eliteReversedActive,
                    bossShieldActive = eliteShieldActive,
                    onScoreDelta = null,
                    onGoldenTicketCaught = null,
                    onRoundComplete = { finalScore, ticketsCaught ->
                        onFinishCabinet(finalScore, targetScore, ticketsCaught)
                    }
                )
            }
        }
    }

    if (localPauseModal) {
        RarewarePauseDialog(
            title = "CRT PAUSED (CHEATING ALREADY?)",
            onResume = {
                localPauseModal = false
                N64SoundEngine.playPauseJingle(false)
            },
            onForfeit = {
                localPauseModal = false
                N64SoundEngine.playMenuCancel()
                onForfeitToMap()
            }
        )
    }
}

/**
 * 3-Phase Game-Morphing Oversized 3D Mascot-Machine Boss Fight!
 * Real-time OpenGL ES 2.0 3D Boss Rig in both the Spotlight Intro Card & Boss Arena Header!
 */
@Composable
fun MascotBossArenaScreen(
    active: TokenSpireScreen.ActiveBoss,
    tuning: GameTuningConfig,
    modifiers: ComputedSynergyModifiers,
    externalPause: Boolean,
    onBossComplete: (cleared: Boolean, totalScore: Int, goldenTickets: Int) -> Unit,
    onForfeitBoss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val boss = active.bossType
    var showSpotlightIntro by remember(active.attemptKey) { mutableStateOf(true) }
    var localPauseModal by remember { mutableStateOf(false) }

    var phaseIndex by remember(active.attemptKey) { mutableIntStateOf(0) }
    var phaseProgressPts by remember(active.attemptKey) { mutableIntStateOf(0) }
    var totalBossScore by remember(active.attemptKey) { mutableIntStateOf(0) }
    var goldenTickets by remember(active.attemptKey) { mutableIntStateOf(0) }
    var bossClockLeft by remember(active.attemptKey) { mutableFloatStateOf(92f) }

    var glitchActive by remember { mutableStateOf(false) }
    var reversedControls by remember { mutableStateOf(false) }
    var bossShieldActive by remember { mutableStateOf(false) }
    var activeTaunt by remember(active.attemptKey) { mutableStateOf(boss.introRhyme) }

    val phaseTarget = remember(tuning.bossPhaseScoreBase, active.zoneDifficulty, phaseIndex) {
        (tuning.bossPhaseScoreBase * (1f + (active.zoneDifficulty - 1) * 0.18f + phaseIndex * 0.15f)).roundToInt().coerceAtLeast(250)
    }

    LaunchedEffect(active.attemptKey) {
        showSpotlightIntro = true
        delay(2000L)
        showSpotlightIntro = false
    }

    BackHandler {
        localPauseModal = !localPauseModal
        N64SoundEngine.playPauseJingle(localPauseModal)
    }

    val paused = localPauseModal || externalPause || showSpotlightIntro

    LaunchedEffect(paused, active.attemptKey) {
        if (paused) return@LaunchedEffect
        var lastNanos = 0L
        var sabotageTimer = tuning.bossSabotageInterval
        var effectClearTimer = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                bossClockLeft -= dt * (if (modifiers.slowMoActive) 0.75f else 1f)
                if (bossClockLeft <= 0f) {
                    onBossComplete(false, totalBossScore, goldenTickets)
                    return@withFrameNanos
                }

                if (effectClearTimer > 0f) {
                    effectClearTimer -= dt
                    if (effectClearTimer <= 0f) {
                        glitchActive = false
                        reversedControls = false
                        bossShieldActive = false
                    }
                }

                sabotageTimer -= dt
                if (sabotageTimer <= 0f) {
                    sabotageTimer = tuning.bossSabotageInterval.coerceAtLeast(3.5f)
                    effectClearTimer = tuning.bossGlitchDuration.coerceIn(1.0f, 5.0f)
                    when ((phaseIndex + (bossClockLeft.toInt())) % 3) {
                        0 -> {
                            glitchActive = true
                            activeTaunt = "EAT STATIC, LANYARD-TWIT! Try aiming through 90s VHS snow!"
                        }
                        1 -> {
                            reversedControls = true
                            activeTaunt = "WIRES SWAPPED! Left is right and right is wrong—nye-heh-heh!"
                        }
                        else -> {
                            bossShieldActive = true
                            activeTaunt = "CHROME ARMOR UP! Context-sensitive THAT, coin-pouch!"
                        }
                    }
                    N64SoundEngine.playBossMorphGlitch()
                }
            }
        }
    }

    val currentGame = boss.phaseGames[phaseIndex.coerceIn(0, boss.phaseGames.lastIndex)]

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            // Live 3D Mascot-Machine Boss Header + 3 Phase Bars (leaves room for top-right floating HUD)
            N64BeveledPanel(
                borderColor = ChompingBombRed,
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                modifier = Modifier.padding(end = 96.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(2.dp, CollectibleTokenGold, RoundedCornerShape(10.dp))
                        ) {
                            N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                                N64SceneRenderers.renderBossSpotlight(
                                    ctx = ctx,
                                    bossType = boss,
                                    shieldActive = bossShieldActive,
                                    glitchActive = glitchActive,
                                    timeSec = t,
                                    aspect = aspect,
                                    eyeScale = tuning.googlyEyeScale
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "${boss.bossName.uppercase()} (P${phaseIndex + 1}/3)",
                                style = MaterialTheme.typography.titleSmall,
                                color = CollectibleTokenGold,
                                maxLines = 1
                            )
                            Text(
                                text = "${currentGame.shortCode} • ${bossClockLeft.toInt()}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bossShieldActive) KazooElectricCyan else WarmPaperCream,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(onClick = {
                        localPauseModal = true
                        N64SoundEngine.playPauseJingle(true)
                    }) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause Boss", tint = WarmPaperCream)
                    }
                }

                Spacer(Modifier.height(4.dp))
                val remainingHpFrac = (1f - (phaseProgressPts.toFloat() / phaseTarget)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { remainingHpFrac },
                    color = ChompingBombRed,
                    trackColor = N64NightIndigo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                )
            }

            Spacer(Modifier.height(4.dp))
            N64DialogueBanner(
                speakerName = boss.bossName,
                speaker = boss.voiceSpeaker,
                line = activeTaunt,
                accentColor = ChompingBombRed,
                eyeScale = tuning.googlyEyeScale
            )
            Spacer(Modifier.height(4.dp))

            CurvedCrtFrame(
                scanlineIntensity = tuning.crtScanlineIntensity,
                curvatureGlow = tuning.crtCurvatureGlow,
                glitchActive = glitchActive,
                reversedControlsActive = reversedControls,
                accentColor = ChompingBombRed,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                key(phaseIndex, active.attemptKey) {
                    MountArcadeGame(
                        gameType = currentGame,
                        tuning = tuning,
                        modifiers = modifiers,
                        zoneDifficulty = active.zoneDifficulty,
                        mutator = EliteMutator.NONE,
                        targetScore = phaseTarget,
                        isPaused = paused,
                        isElite = true,
                        bossMode = true,
                        reversedControls = reversedControls,
                        bossShieldActive = bossShieldActive,
                        onScoreDelta = { delta ->
                            if (delta > 0) {
                                totalBossScore += delta
                                phaseProgressPts += delta
                                if (phaseProgressPts >= phaseTarget) {
                                    if (phaseIndex < 2) {
                                        phaseIndex += 1
                                        phaseProgressPts = 0
                                        glitchActive = true
                                        reversedControls = false
                                        bossShieldActive = false
                                        activeTaunt = boss.phaseMorphTaunt
                                        N64SoundEngine.playBossMorphGlitch()
                                    } else {
                                        onBossComplete(true, totalBossScore, goldenTickets)
                                    }
                                }
                            }
                        },
                        onGoldenTicketCaught = { goldenTickets += 1 },
                        onRoundComplete = { _, _ -> }
                    )
                }
            }
        }

        // Theatrical Banjo-Tooie / Conker Live 3D Boss Spotlight Title Card Intro!
        AnimatedVisibility(
            visible = showSpotlightIntro,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(
                color = N64NightIndigo.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(186.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(3.dp, CollectibleTokenGold, RoundedCornerShape(24.dp))
                    ) {
                        N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                            N64SceneRenderers.renderBossSpotlight(
                                ctx = ctx,
                                bossType = boss,
                                shieldActive = false,
                                glitchActive = false,
                                timeSec = t,
                                aspect = aspect,
                                eyeScale = tuning.googlyEyeScale
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    N64MarqueePlaque(
                        title = boss.bossName.uppercase(),
                        subtitle = "\"${boss.titleTag}\"",
                        accentColor = ChompingBombRed
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "3-PHASE MORPHING OVERDRIVE: ${boss.phaseGames.joinToString(" -> ") { it.shortCode }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = KazooElectricCyan,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (localPauseModal) {
        RarewarePauseDialog(
            title = "BOSS PAUSED (NEED A BREATHER, MATE?)",
            onResume = {
                localPauseModal = false
                N64SoundEngine.playPauseJingle(false)
            },
            onForfeit = {
                localPauseModal = false
                N64SoundEngine.playMenuCancel()
                onForfeitBoss()
            }
        )
    }
}

@Composable
private fun MountArcadeGame(
    gameType: ArcadeGameType,
    tuning: GameTuningConfig,
    modifiers: ComputedSynergyModifiers,
    zoneDifficulty: Int,
    mutator: EliteMutator,
    targetScore: Int,
    isPaused: Boolean,
    isElite: Boolean,
    bossMode: Boolean,
    reversedControls: Boolean,
    bossShieldActive: Boolean,
    onScoreDelta: ((Int) -> Unit)?,
    onGoldenTicketCaught: (() -> Unit)?,
    onRoundComplete: (Int, Int) -> Unit
) {
    when (gameType) {
        ArcadeGameType.BRICK_BREAKER -> BrickBreakerGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.WHACK_A_BOT -> WhackABotGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.SPACE_INVADER -> SpaceInvaderGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.SKEE_BALL -> SkeeBallGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.CLAW_MACHINE -> ClawMachineGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.RHYTHM_TAPPER -> RhythmTapperGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.PINBALL_TABLE -> PinballTableGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.SHOOTING_GALLERY -> ShootingGalleryGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.AIR_HOCKEY -> AirHockeyGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.BASKETBALL_HOOPS -> BasketballHoopsGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.TOWER_STACKER -> TowerStackerGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.CYCLONE_STOPPER -> CycloneStopperGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.COIN_PUSHER -> CoinPusherGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.ARCADE_HOPPER -> ArcadeHopperGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.FRUIT_SLICE -> FruitSliceGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.PLINKO_DROP -> PlinkoDropGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.RING_TOSS -> RingTossGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.KEY_MASTER -> KeyMasterGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.ARCADE_FISHING -> ArcadeFishingGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
        ArcadeGameType.LASER_DODGE -> LaserDodgeGame(
            tuning, modifiers, zoneDifficulty, mutator, targetScore, isPaused, isElite, bossMode,
            reversedControls, bossShieldActive, onScoreDelta, onGoldenTicketCaught, onRoundComplete
        )
    }
}

@Composable
private fun RarewarePauseDialog(
    title: String,
    onResume: () -> Unit,
    onForfeit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onResume,
        containerColor = N64CabinetPlum,
        title = {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = CollectibleTokenGold)
        },
        text = {
            Text(
                text = "Clink says: 'Tip: Tap the corner Wrench icon mid-game to tweak physics for any of our 20 cabinets or turn on God Mode. I won't snitch.'",
                style = MaterialTheme.typography.bodyMedium,
                color = WarmPaperCream
            )
        },
        confirmButton = {
            N64ArcadeButton(
                onClick = onResume,
                containerColor = JiggyVictoryGreen,
                contentColor = N64NightIndigo,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("RESUME", style = MaterialTheme.typography.headlineSmall)
            }
        },
        dismissButton = {
            N64ArcadeButton(
                onClick = onForfeit,
                containerColor = Color(0xFF471522),
                contentColor = ChompingBombRed,
                borderColor = ChompingBombRed,
                sfxStyle = MenuSfxStyle.CANCEL,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("EXIT CABINET", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
