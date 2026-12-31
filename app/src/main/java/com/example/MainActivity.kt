package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.N64SoundEngine
import com.example.ui.components.SpinningIrisWipeOverlay
import com.example.ui.debug.DebugTuningDialog
import com.example.ui.games.CabinetGameplayScreen
import com.example.ui.games.MascotBossArenaScreen
import com.example.ui.screens.ArcadeLobbyScreen
import com.example.ui.screens.BossRelicDraftScreen
import com.example.ui.screens.CabinetBriefingScreen
import com.example.ui.screens.CompendiumAndHallScreen
import com.example.ui.screens.EliteRelicDraftScreen
import com.example.ui.screens.FoodCourtRestScreen
import com.example.ui.screens.MallMapScreen
import com.example.ui.screens.MysteryEncounterScreen
import com.example.ui.screens.PrizeCounterShopScreen
import com.example.ui.screens.TicketDispenserOverlay
import com.example.ui.screens.VillainGloatScreen
import com.example.ui.screens.VipKioskScreen
import com.example.ui.screens.Zone3VictoryChoiceScreen
import com.example.ui.theme.BanjoCobalt
import com.example.ui.theme.CartoonInkOutline
import com.example.ui.theme.CarvedHoneyOak
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.SpiralEmerald
import com.example.ui.theme.StorybookMahogany
import com.example.ui.theme.TokenSpireTheme
import com.example.ui.theme.WarmTimberTrim
import com.example.viewmodel.TokenSpireScreen
import com.example.viewmodel.TokenSpireViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        enterImmersiveMode()
        setContent {
            TokenSpireTheme {
                TokenSpireApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveMode()
        }
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun TokenSpireApp(
    vm: TokenSpireViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val isFullBleedStage = state.screen is TokenSpireScreen.ActiveCabinet ||
        state.screen is TokenSpireScreen.ActiveBoss ||
        state.screen is TokenSpireScreen.MallMap

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = StorybookMahogany,
        topBar = {
            if (!isFullBleedStage) {
                TokenSpireTopBar(
                    isLobby = state.screen is TokenSpireScreen.Lobby,
                    isMuted = state.isMuted,
                    godModeActive = state.tuning.godMode,
                    showDebugWrench = state.tuning.showDebugWrench,
                    onNavigateHome = {
                        N64SoundEngine.playMenuCancel()
                        vm.navigateToLobby()
                    },
                    onToggleMute = {
                        N64SoundEngine.playMenuMove()
                        vm.toggleMute()
                    },
                    onOpenDebug = {
                        N64SoundEngine.playMenuMove()
                        vm.setDebugMenuOpen(true)
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val screen = state.screen) {
                is TokenSpireScreen.Lobby -> {
                    ArcadeLobbyScreen(
                        state = state,
                        onStartNewRun = { vm.startNewRun() },
                        onResumeRun = { vm.resumeSavedRun() },
                        onOpenVipKiosk = { vm.navigateToVipKiosk() },
                        onOpenCompendium = { vm.navigateToCompendium() },
                        onSelectAscension = { vm.selectAscension(it) },
                        onToggleWrenchVisible = { vis ->
                            vm.updateTuning { it.copy(showDebugWrench = vis) }
                        }
                    )
                }
                is TokenSpireScreen.VipKiosk -> {
                    VipKioskScreen(
                        state = state,
                        onUnlockPerk = { id, cost -> vm.unlockVipPerk(id, cost) },
                        onBack = { vm.navigateToLobby() }
                    )
                }
                is TokenSpireScreen.Compendium -> {
                    CompendiumAndHallScreen(
                        state = state,
                        onBack = { vm.navigateToLobby() }
                    )
                }
                is TokenSpireScreen.MallMap -> {
                    val run = state.activeRun
                    if (run != null) {
                        MallMapScreen(
                            state = state,
                            run = run,
                            isNodeReachable = { node -> vm.isNodeReachable(node, run) },
                            onSelectNode = { node -> vm.selectMapNode(node) },
                            onUseInstantConsumable = { cId -> vm.togglePreGameConsumable(cId) },
                            onDismissIntercom = { vm.dismissIntercom() },
                            onBackToLobby = { vm.navigateToLobby() }
                        )
                    } else {
                        vm.navigateToLobby()
                    }
                }
                is TokenSpireScreen.CabinetBriefing -> {
                    val target = vm.computeTargetScoreFor(
                        gameType = screen.gameType,
                        zoneDifficulty = (state.activeRun?.zone ?: 1) + (state.activeRun?.ascensionLevel ?: 0),
                        isElite = screen.isElite
                    )
                    CabinetBriefingScreen(
                        briefing = screen,
                        state = state,
                        targetScore = target,
                        onToggleConsumable = { vm.togglePreGameConsumable(it) },
                        onZoomIntoCrt = { vm.zoomIntoCabinetFromBriefing(screen) },
                        onBackToMap = { vm.resumeSavedRun() }
                    )
                }
                is TokenSpireScreen.ActiveCabinet -> {
                    val target = vm.computeTargetScoreFor(
                        gameType = screen.gameType,
                        zoneDifficulty = screen.zoneDifficulty,
                        isElite = screen.isElite
                    )
                    CabinetGameplayScreen(
                        active = screen,
                        tuning = state.tuning,
                        modifiers = state.computedModifiers,
                        targetScore = target,
                        externalPause = state.debugMenuOpen,
                        onFinishCabinet = { score, tgt, goldTix ->
                            vm.onCabinetFinished(screen, score, tgt, goldTix)
                        },
                        onForfeitToMap = {
                            if (screen.isSandboxTest || state.activeRun == null) vm.navigateToLobby()
                            else vm.resumeSavedRun()
                        }
                    )
                }
                is TokenSpireScreen.ActiveBoss -> {
                    MascotBossArenaScreen(
                        active = screen,
                        tuning = state.tuning,
                        modifiers = state.computedModifiers,
                        externalPause = state.debugMenuOpen,
                        onBossComplete = { cleared, score, goldTix ->
                            vm.onBossFinished(screen, cleared, score, goldTix)
                        },
                        onForfeitBoss = {
                            if (screen.isSandboxTest || state.activeRun == null) vm.navigateToLobby()
                            else vm.resumeSavedRun()
                        }
                    )
                }
                is TokenSpireScreen.TicketDispenserPayout -> {
                    TicketDispenserOverlay(
                        summary = screen.summary,
                        quartersRemaining = state.activeRun?.quarters ?: 1,
                        eyeScale = state.tuning.googlyEyeScale,
                        onTearTicketsAdvance = { vm.tearOffTicketsAndAdvance(screen.summary) },
                        onSpendQuarterRetry = { vm.spendQuarterToRetryCabinet(screen.summary) }
                    )
                }
                is TokenSpireScreen.EliteRelicDraft -> {
                    EliteRelicDraftScreen(
                        draft = screen,
                        eyeScale = state.tuning.googlyEyeScale,
                        onPickRareRelic = { vm.pickEliteRelicAndReturnToMap(it) }
                    )
                }
                is TokenSpireScreen.BossRelicDraft -> {
                    BossRelicDraftScreen(
                        draft = screen,
                        eyeScale = state.tuning.googlyEyeScale,
                        onPickBossRelic = { vm.pickBossRelicAndRideEscalator(it) }
                    )
                }
                is TokenSpireScreen.PrizeCounterShop -> {
                    val run = state.activeRun
                    if (run != null) {
                        PrizeCounterShopScreen(
                            shop = screen,
                            state = state,
                            run = run,
                            relicCostOf = { vm.relicTicketCost(it) },
                            onBuyRelic = { r, fromLayaway -> vm.buyShopRelic(screen, r, fromLayaway) },
                            onToggleLayaway = { r -> vm.toggleLayawayRelic(screen, r) },
                            onBuyConsumable = { idx, c -> vm.buyShopConsumable(screen, idx, c) },
                            onBuyExtraQuarter = { vm.buyExtraQuarter(screen) },
                            onPullReroll = { vm.pullShopRerollLever(screen) },
                            onCrankGacha = { vm.crankMysteryGachaCapsule(screen) },
                            onPawnRelic = { owned -> vm.pawnOwnedRelic(screen, owned) },
                            onLeaveShop = { vm.leavePrizeCounter(screen.nodeId) }
                        )
                    }
                }
                is TokenSpireScreen.FoodCourtRest -> {
                    val run = state.activeRun
                    if (run != null) {
                        FoodCourtRestScreen(
                            run = run,
                            eyeScale = state.tuning.googlyEyeScale,
                            onEatPizza = { vm.restEatPizzaSlice(screen.nodeId) },
                            onOverclockRelic = { rId -> vm.restOverclockRelic(screen.nodeId, rId) }
                        )
                    }
                }
                is TokenSpireScreen.MysteryEncounter -> {
                    val run = state.activeRun
                    if (run != null) {
                        MysteryEncounterScreen(
                            encounter = screen,
                            run = run,
                            eyeScale = state.tuning.googlyEyeScale,
                            onPickChoice = { choice -> vm.pickMysteryChoice(screen, choice) },
                            onContinue = { vm.finishMysteryEncounter(screen.nodeId) }
                        )
                    }
                }
                is TokenSpireScreen.Zone3VictoryChoice -> {
                    Zone3VictoryChoiceScreen(
                        victory = screen,
                        eyeScale = state.tuning.googlyEyeScale,
                        onEnterEndless = { vm.enterEndlessEscalator() },
                        onClaimReceipt = { vm.claimVictoryAndFinishRun() }
                    )
                }
                is TokenSpireScreen.VillainGloatGameOver -> {
                    VillainGloatScreen(
                        gloat = screen,
                        eyeScale = state.tuning.googlyEyeScale,
                        onReturnLobby = { vm.navigateToLobby() }
                    )
                }
            }

            // Floating compact corner controls during full-bleed gameplay & map so 100% of screen is usable!
            if (isFullBleedStage) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .displayCutoutPadding()
                        .padding(top = 4.dp, end = 6.dp)
                ) {
                    if (state.screen is TokenSpireScreen.MallMap) {
                        FloatingTimberControlButton(
                            onClick = {
                                N64SoundEngine.playMenuCancel()
                                vm.navigateToLobby()
                            },
                            testTag = "topbar_home_btn"
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = stringResource(R.string.cd_back_lobby),
                                tint = CollectibleTokenGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    FloatingTimberControlButton(
                        onClick = {
                            N64SoundEngine.playMenuMove()
                            vm.toggleMute()
                        },
                        testTag = "topbar_mute_btn"
                    ) {
                        Icon(
                            imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_mute_toggle),
                            tint = BanjoCobalt,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (state.tuning.showDebugWrench) {
                        FloatingTimberControlButton(
                            onClick = {
                                N64SoundEngine.playMenuMove()
                                vm.setDebugMenuOpen(true)
                            },
                            testTag = "topbar_debug_wrench_btn"
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = stringResource(R.string.cd_debug_menu),
                                tint = CollectibleTokenGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Theatrical N64 Spinning Token Silhouette Iris-Wipe Transition
            SpinningIrisWipeOverlay(
                wipeTriggerKey = state.irisWipeKey,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (state.debugMenuOpen) {
        DebugTuningDialog(
            state = state,
            onUpdateTuning = { vm.updateTuning(it) },
            onResetAll = { vm.resetAllTuningToFactory() },
            onLaunchCabinet = { game, zone, mut -> vm.debugLaunchCabinet(game, zone, mut) },
            onLaunchElite = { game, warden, zone, mut -> vm.debugLaunchElite(game, warden, zone, mut) },
            onLaunchBoss = { boss, zone -> vm.debugLaunchBoss(boss, zone) },
            onAdjustResources = { tix, q, st -> vm.debugAdjustRunResources(tix, q, st) },
            onToggleRelic = { id, up -> vm.debugToggleRelicOnRun(id, up) },
            onGrantConsumable = { vm.debugGrantConsumable(it) },
            onInstantClearNode = { vm.debugInstantClearCurrentScreen() },
            onDismiss = { vm.setDebugMenuOpen(false) }
        )
    }
}

@Composable
private fun FloatingTimberControlButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .clip(CircleShape)
            .background(CarvedHoneyOak.copy(alpha = 0.86f))
            .border(1.5.dp, CollectibleTokenGold.copy(alpha = 0.85f), CircleShape)
    ) {
        content()
    }
}

@Composable
private fun TokenSpireTopBar(
    isLobby: Boolean,
    isMuted: Boolean,
    godModeActive: Boolean,
    showDebugWrench: Boolean,
    onNavigateHome: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenDebug: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(WarmTimberTrim, CarvedHoneyOak, StorybookMahogany)
                )
            )
            .border(1.dp, CollectibleTokenGold.copy(alpha = 0.45f), RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
            .displayCutoutPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isLobby) {
                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier.testTag("topbar_home_btn")
                    ) {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = stringResource(R.string.cd_back_lobby),
                            tint = CollectibleTokenGold
                        )
                    }
                } else {
                    Spacer(Modifier.width(10.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CartoonInkOutline.copy(alpha = 0.45f))
                        .border(1.5.dp, CollectibleTokenGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "TOKEN SPIRE 64",
                        style = MaterialTheme.typography.titleMedium,
                        color = CollectibleTokenGold
                    )
                }
                if (godModeActive) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "[GOD]",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpiralEmerald
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("topbar_mute_btn")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_mute_toggle),
                        tint = BanjoCobalt
                    )
                }

                if (showDebugWrench) {
                    IconButton(
                        onClick = onOpenDebug,
                        modifier = Modifier.testTag("topbar_debug_wrench_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = stringResource(R.string.cd_debug_menu),
                            tint = CollectibleTokenGold
                        )
                    }
                }
            }
        }
    }
}
