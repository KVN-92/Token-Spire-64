package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.N64CabinetPlum
import com.example.ui.theme.TokenSpireTheme
import com.example.viewmodel.TokenSpireScreen
import com.example.viewmodel.TokenSpireViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TokenSpireTheme {
                TokenSpireApp()
            }
        }
    }
}

@Composable
fun TokenSpireApp(
    vm: TokenSpireViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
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
private fun TokenSpireTopBar(
    isLobby: Boolean,
    isMuted: Boolean,
    godModeActive: Boolean,
    showDebugWrench: Boolean,
    onNavigateHome: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenDebug: () -> Unit
) {
    Surface(
        color = N64CabinetPlum,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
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
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = "TOKEN SPIRE 64",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CollectibleTokenGold
                )
                if (godModeActive) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "[GOD]",
                        style = MaterialTheme.typography.labelMedium,
                        color = JiggyVictoryGreen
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
                        tint = KazooElectricCyan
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
