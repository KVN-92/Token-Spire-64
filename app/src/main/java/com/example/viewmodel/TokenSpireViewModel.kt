package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicMood
import com.example.audio.N64SoundEngine
import com.example.gl3d.N64VisualTuning
import com.example.data.MetaProgressEntity
import com.example.data.RunHistoryEntity
import com.example.data.TokenSpireDatabase
import com.example.data.TokenSpireRepository
import com.example.model.ActiveRunState
import com.example.model.ArcadeCatalog
import com.example.model.ArcadeGameType
import com.example.model.BossMascotType
import com.example.model.ComputedSynergyModifiers
import com.example.model.ConsumableDef
import com.example.model.EliteMutator
import com.example.model.EliteWarden
import com.example.model.GameTuningConfig
import com.example.model.MallWorldTheme
import com.example.model.MapNode
import com.example.model.MysteryChoice
import com.example.model.MysteryEventDef
import com.example.model.NodeType
import com.example.model.OwnedRelic
import com.example.model.PayoutTier
import com.example.model.RelicDef
import com.example.model.RelicRarity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

data class CabinetPayoutSummary(
    val nodeId: String?,
    val gameType: ArcadeGameType,
    val isElite: Boolean,
    val mutator: EliteMutator,
    val warden: EliteWarden? = null,
    val isSandboxTest: Boolean,
    val score: Int,
    val targetScore: Int,
    val tier: PayoutTier,
    val baseTickets: Int,
    val goldenTicketsCaught: Int,
    val totalTicketsAwarded: Int,
    val bonusEliteRelic: RelicDef? = null
)

sealed interface TokenSpireScreen {
    data object Lobby : TokenSpireScreen
    data object VipKiosk : TokenSpireScreen
    data object Compendium : TokenSpireScreen
    data object MallMap : TokenSpireScreen
    data class CabinetBriefing(
        val nodeId: String?,
        val gameType: ArcadeGameType,
        val isElite: Boolean,
        val mutator: EliteMutator,
        val warden: EliteWarden? = null,
        val isSandboxTest: Boolean = false
    ) : TokenSpireScreen
    data class ActiveCabinet(
        val nodeId: String?,
        val gameType: ArcadeGameType,
        val isElite: Boolean,
        val mutator: EliteMutator,
        val warden: EliteWarden? = null,
        val zoneDifficulty: Int,
        val isSandboxTest: Boolean = false,
        val attemptKey: Int = 1
    ) : TokenSpireScreen
    data class ActiveBoss(
        val nodeId: String?,
        val bossType: BossMascotType,
        val zoneDifficulty: Int,
        val isSandboxTest: Boolean = false,
        val attemptKey: Int = 1
    ) : TokenSpireScreen
    data class TicketDispenserPayout(val summary: CabinetPayoutSummary) : TokenSpireScreen
    data class EliteRelicDraft(
        val nodeId: String?,
        val warden: EliteWarden,
        val choices: List<RelicDef>,
        val bonusTickets: Int
    ) : TokenSpireScreen
    data class BossRelicDraft(
        val nodeId: String?,
        val bossType: BossMascotType,
        val choices: List<RelicDef>,
        val earnedTickets: Int
    ) : TokenSpireScreen
    data class PrizeCounterShop(
        val nodeId: String,
        val shelfRelics: List<RelicDef>,
        val shelfConsumables: List<ConsumableDef>,
        val soldRelicIds: Set<String> = emptySet(),
        val soldConsumableSlots: Set<Int> = emptySet(),
        val quarterBought: Boolean = false,
        val kachingLine: String = "Kchk-grrr! Touch the glass with greasy pizza fingers and prices double!"
    ) : TokenSpireScreen
    data class FoodCourtRest(val nodeId: String) : TokenSpireScreen
    data class MysteryEncounter(
        val nodeId: String,
        val event: MysteryEventDef,
        val resolvedOutcome: String? = null
    ) : TokenSpireScreen
    data class Zone3VictoryChoice(
        val finalScore: Long,
        val stampsEarned: Int
    ) : TokenSpireScreen
    data class VillainGloatGameOver(
        val finalScore: Long,
        val zoneReached: Int,
        val stampsEarned: Int,
        val gloatRhyme: String
    ) : TokenSpireScreen
}

data class TokenSpireUiState(
    val screen: TokenSpireScreen = TokenSpireScreen.Lobby,
    val activeRun: ActiveRunState? = null,
    val meta: MetaProgressEntity = MetaProgressEntity(),
    val topRuns: List<RunHistoryEntity> = emptyList(),
    val tuning: GameTuningConfig = GameTuningConfig.DEFAULT,
    val selectedAscension: Int = 0,
    val irisWipeKey: Int = 0,
    val debugMenuOpen: Boolean = false,
    val showGlitcheldaIntercom: Boolean = true,
    val isMuted: Boolean = false
) {
    val unlockedVipSet: Set<String>
        get() = meta.unlockedVipPerksCsv.split(",").filter { it.isNotBlank() }.toSet()

    val discoveredRelicSet: Set<String>
        get() = meta.discoveredRelicsCsv.split(",").filter { it.isNotBlank() }.toSet()

    val computedModifiers: ComputedSynergyModifiers
        get() = ArcadeCatalog.computeModifiers(
            ownedRelics = activeRun?.relics.orEmpty(),
            activeConsumables = activeRun?.activePreGameConsumables.orEmpty(),
            unlockedVipPerks = unlockedVipSet
        )
}

private data class LocalUiOverlay(
    val screen: TokenSpireScreen = TokenSpireScreen.Lobby,
    val selectedAscension: Int = 0,
    val irisWipeKey: Int = 0,
    val debugMenuOpen: Boolean = false,
    val showGlitcheldaIntercom: Boolean = true,
    val isMuted: Boolean = false
)

class TokenSpireViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TokenSpireRepository(
        TokenSpireDatabase.getInstance(application).dao()
    )

    private val overlayFlow = MutableStateFlow(LocalUiOverlay())

    val uiState: StateFlow<TokenSpireUiState> = combine(
        repository.activeRunFlow,
        repository.metaProgressFlow,
        repository.topRunsFlow,
        repository.tuningConfigFlow,
        overlayFlow
    ) { run, meta, history, tuning, overlay ->
        N64SoundEngine.musicVolume = tuning.musicVolume
        N64SoundEngine.sfxVolume = tuning.sfxVolume
        N64SoundEngine.voicePitchMultiplier = tuning.voicePitchScale
        N64VisualTuning.fogStrength = tuning.fogStrength
        N64VisualTuning.textureVibrancy = tuning.textureVibrancy
        N64VisualTuning.particleIntensity = tuning.particleIntensity
        N64VisualTuning.cameraShakeScale = tuning.cameraShakeScale
        TokenSpireUiState(
            screen = overlay.screen,
            activeRun = run,
            meta = meta,
            topRuns = history,
            tuning = tuning,
            selectedAscension = overlay.selectedAscension.coerceIn(0, meta.maxUnlockedAscension),
            irisWipeKey = overlay.irisWipeKey,
            debugMenuOpen = overlay.debugMenuOpen,
            showGlitcheldaIntercom = overlay.showGlitcheldaIntercom,
            isMuted = overlay.isMuted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TokenSpireUiState()
    )

    init {
        N64SoundEngine.setMood(MusicMood.LOBBY_MARIMBA)
    }

    fun toggleMute() {
        val next = !N64SoundEngine.isMuted
        N64SoundEngine.isMuted = next
        overlayFlow.update { it.copy(isMuted = next) }
    }

    fun setDebugMenuOpen(open: Boolean) {
        overlayFlow.update { it.copy(debugMenuOpen = open) }
    }

    fun selectAscension(level: Int) {
        val max = uiState.value.meta.maxUnlockedAscension
        overlayFlow.update { it.copy(selectedAscension = level.coerceIn(0, max)) }
    }

    fun dismissIntercom() {
        overlayFlow.update { it.copy(showGlitcheldaIntercom = false) }
    }

    fun navigateToLobby() {
        N64SoundEngine.setMood(MusicMood.LOBBY_MARIMBA)
        triggerScreen(TokenSpireScreen.Lobby)
    }

    fun navigateToVipKiosk() = triggerScreen(TokenSpireScreen.VipKiosk)
    fun navigateToCompendium() = triggerScreen(TokenSpireScreen.Compendium)

    fun resumeSavedRun() {
        val run = uiState.value.activeRun ?: return
        syncMapMood(run.zone)
        triggerScreen(TokenSpireScreen.MallMap)
    }

    fun startNewRun() {
        val snap = uiState.value
        val tuning = snap.tuning
        val perks = snap.unlockedVipSet
        val startQ = tuning.startingQuarters + (if ("vip_extra_quarter" in perks) 1 else 0)
        val startT = (tuning.startingTickets + (if ("vip_starter_tickets" in perks) 60 else 0) - snap.selectedAscension * 10).coerceAtLeast(15)
        val starterRelics = if ("vip_starter_relic" in perks) {
            val common = ArcadeCatalog.relics.filter { it.rarity == RelicRarity.COMMON }.random()
            discoverRelic(common.id)
            listOf(OwnedRelic(common.id, upgraded = false))
        } else emptyList()

        val newRun = ActiveRunState(
            zone = 1,
            ascensionLevel = snap.selectedAscension,
            endlessActive = false,
            currentRow = -1,
            currentNodeId = null,
            quarters = startQ,
            maxQuarters = startQ,
            tickets = startT,
            totalScore = 0L,
            nodes = ArcadeCatalog.generateZoneMap(zone = 1),
            relics = starterRelics,
            consumables = listOf("slow_mo_soda"),
            layawayRelicId = null
        )
        viewModelScope.launch {
            repository.saveActiveRun(newRun)
            overlayFlow.update { it.copy(showGlitcheldaIntercom = true) }
            syncMapMood(1)
            triggerScreen(TokenSpireScreen.MallMap)
        }
    }

    fun isNodeReachable(node: MapNode, run: ActiveRunState): Boolean {
        if (node.cleared) return false
        if (run.currentRow == -1) return node.row == 0
        val current = run.nodes.find { it.id == run.currentNodeId } ?: return node.row == run.currentRow + 1
        return node.id in current.nextIds
    }

    fun selectMapNode(node: MapNode) {
        val run = uiState.value.activeRun ?: return
        if (!isNodeReachable(node, run)) return

        when (node.type) {
            NodeType.CABINET, NodeType.ELITE_CABINET -> {
                val game = node.gameType ?: ArcadeGameType.BRICK_BREAKER
                val isElite = node.type == NodeType.ELITE_CABINET
                val assignedWarden = if (isElite) node.warden ?: EliteWarden.entries.random() else null
                triggerScreen(
                    TokenSpireScreen.CabinetBriefing(
                        nodeId = node.id,
                        gameType = game,
                        isElite = isElite,
                        mutator = node.mutator,
                        warden = assignedWarden
                    )
                )
            }
            NodeType.PRIZE_COUNTER -> {
                N64SoundEngine.setMood(MusicMood.SHOP_KACHING)
                openPrizeCounter(node.id, run)
            }
            NodeType.FOOD_COURT -> {
                triggerScreen(TokenSpireScreen.FoodCourtRest(node.id))
            }
            NodeType.MYSTERY_EVENT -> {
                val ev = ArcadeCatalog.mysteryEvents.random()
                triggerScreen(TokenSpireScreen.MysteryEncounter(node.id, ev))
            }
            NodeType.ZONE_BOSS -> {
                N64SoundEngine.setMood(MusicMood.BOSS_DANGER)
                val boss = MallWorldTheme.forZone(run.zone).bossType
                triggerScreen(
                    TokenSpireScreen.ActiveBoss(
                        nodeId = node.id,
                        bossType = boss,
                        zoneDifficulty = run.zone + run.ascensionLevel
                    )
                )
            }
        }
    }

    fun togglePreGameConsumable(consumableId: String) {
        val run = uiState.value.activeRun ?: return
        if (consumableId == "pizza_bite") {
            // Instant Quarter restore!
            val idx = run.consumables.indexOf(consumableId)
            if (idx >= 0) {
                val updatedCons = run.consumables.toMutableList().also { it.removeAt(idx) }
                val updated = run.copy(
                    quarters = (run.quarters + 2).coerceAtMost(run.maxQuarters),
                    consumables = updatedCons
                )
                N64SoundEngine.playGoldenTicketCatch()
                persistRun(updated)
            }
            return
        }
        val active = run.activePreGameConsumables.toMutableList()
        if (consumableId in active) active.remove(consumableId) else active.add(consumableId)
        persistRun(run.copy(activePreGameConsumables = active))
    }

    fun zoomIntoCabinetFromBriefing(briefing: TokenSpireScreen.CabinetBriefing) {
        val run = uiState.value.activeRun
        // Consume toggled pre-game consumables
        if (run != null && !briefing.isSandboxTest && run.activePreGameConsumables.isNotEmpty()) {
            val remaining = run.consumables.toMutableList()
            run.activePreGameConsumables.forEach { used ->
                val i = remaining.indexOf(used)
                if (i >= 0) remaining.removeAt(i)
            }
            persistRun(run.copy(consumables = remaining))
        }
        N64SoundEngine.setMood(MusicMood.CABINET_ACTION)
        triggerScreen(
            TokenSpireScreen.ActiveCabinet(
                nodeId = briefing.nodeId,
                gameType = briefing.gameType,
                isElite = briefing.isElite,
                mutator = briefing.mutator,
                warden = briefing.warden,
                zoneDifficulty = (run?.zone ?: 1) + (run?.ascensionLevel ?: 0),
                isSandboxTest = briefing.isSandboxTest
            )
        )
    }

    fun computeTargetScoreFor(gameType: ArcadeGameType, zoneDifficulty: Int, isElite: Boolean): Int {
        val t = uiState.value.tuning
        val base = when (gameType) {
            ArcadeGameType.BRICK_BREAKER -> t.brickTargetScore
            ArcadeGameType.WHACK_A_BOT -> t.whackTargetScore
            ArcadeGameType.SPACE_INVADER -> t.spaceTargetScore
            ArcadeGameType.SKEE_BALL -> t.skeeTargetScore
            ArcadeGameType.CLAW_MACHINE -> t.clawTargetScore
            ArcadeGameType.RHYTHM_TAPPER -> t.rhythmTargetScore
            ArcadeGameType.PINBALL_TABLE -> t.pinballTargetScore
            ArcadeGameType.SHOOTING_GALLERY -> t.galleryTargetScore
            ArcadeGameType.AIR_HOCKEY -> t.hockeyTargetScore
            ArcadeGameType.BASKETBALL_HOOPS -> t.hoopsTargetScore
            ArcadeGameType.TOWER_STACKER -> t.stackerTargetScore
            ArcadeGameType.CYCLONE_STOPPER -> t.cycloneTargetScore
            ArcadeGameType.COIN_PUSHER -> t.pusherTargetScore
            ArcadeGameType.ARCADE_HOPPER -> t.hopperTargetScore
            ArcadeGameType.FRUIT_SLICE -> t.fruitTargetScore
            ArcadeGameType.PLINKO_DROP -> t.plinkoTargetScore
            ArcadeGameType.RING_TOSS -> t.ringTargetScore
            ArcadeGameType.KEY_MASTER -> t.keyTargetScore
            ArcadeGameType.ARCADE_FISHING -> t.fishingTargetScore
            ArcadeGameType.LASER_DODGE -> t.laserTargetScore
        }
        val zoneScale = 1.0f + (zoneDifficulty - 1).coerceAtLeast(0) * 0.22f
        val eliteScale = if (isElite) 1.25f else 1.0f
        return (base * zoneScale * eliteScale).roundToInt().coerceAtLeast(100)
    }

    fun onCabinetFinished(
        active: TokenSpireScreen.ActiveCabinet,
        score: Int,
        targetScore: Int,
        goldenTicketsCaught: Int
    ) {
        val snap = uiState.value
        val t = snap.tuning
        val mods = snap.computedModifiers
        val effectiveScore = if (t.godMode && score < targetScore) targetScore else score
        val ratio = effectiveScore.toFloat() / targetScore.coerceAtLeast(1).toFloat()

        val tier = when {
            ratio < 1.0f -> PayoutTier.FAILED
            ratio >= 2.0f -> PayoutTier.JACKPOT
            ratio >= 1.55f -> PayoutTier.GOLD
            ratio >= 1.25f -> PayoutTier.SILVER
            else -> PayoutTier.BRONZE
        }

        val tierMult = when (tier) {
            PayoutTier.FAILED -> 0.0f
            PayoutTier.BRONZE -> 1.0f
            PayoutTier.SILVER -> t.silverMultiplier
            PayoutTier.GOLD -> t.goldMultiplier
            PayoutTier.JACKPOT -> t.jackpotMultiplier
        }

        val baseTickets = if (tier == PayoutTier.FAILED) 0 else t.baseTicketReward
        val caughtBonus = goldenTicketsCaught * 12
        val eliteTicketBounty = if (tier != PayoutTier.FAILED && active.isElite) 45 else 0
        val totalAwarded = if (tier == PayoutTier.FAILED) {
            caughtBonus
        } else {
            (((baseTickets * tierMult + caughtBonus + eliteTicketBounty) * mods.ticketPayoutMult * active.mutator.ticketBonusMult)).roundToInt()
        }

        if (tier == PayoutTier.FAILED) N64SoundEngine.playQuarterLost() else N64SoundEngine.playJackpotFanfare()

        triggerScreen(
            TokenSpireScreen.TicketDispenserPayout(
                CabinetPayoutSummary(
                    nodeId = active.nodeId,
                    gameType = active.gameType,
                    isElite = active.isElite,
                    mutator = active.mutator,
                    warden = active.warden,
                    isSandboxTest = active.isSandboxTest,
                    score = effectiveScore,
                    targetScore = targetScore,
                    tier = tier,
                    baseTickets = baseTickets,
                    goldenTicketsCaught = goldenTicketsCaught,
                    totalTicketsAwarded = totalAwarded,
                    bonusEliteRelic = null
                )
            )
        )
    }

    fun tearOffTicketsAndAdvance(summary: CabinetPayoutSummary) {
        N64SoundEngine.playTicketTear()
        if (summary.isSandboxTest) {
            val run = uiState.value.activeRun
            if (run != null) {
                syncMapMood(run.zone)
                triggerScreen(TokenSpireScreen.MallMap)
            } else {
                navigateToLobby()
            }
            return
        }

        val run = uiState.value.activeRun ?: run { navigateToLobby(); return }
        val failed = summary.tier == PayoutTier.FAILED && !uiState.value.tuning.godMode
        val quarterLoss = if (failed) (if (summary.isElite) 2 else 1) else 0
        val nextQuarters = run.quarters - quarterLoss

        if (nextQuarters <= 0) {
            triggerVillainGloat(run.copy(totalScore = run.totalScore + summary.score))
            return
        }

        val updatedNodes = markNodeCleared(run.nodes, summary.nodeId)
        val nodeRow = run.nodes.find { it.id == summary.nodeId }?.row ?: run.currentRow

        val updatedRun = run.copy(
            currentRow = nodeRow,
            currentNodeId = summary.nodeId ?: run.currentNodeId,
            quarters = nextQuarters.coerceAtMost(run.maxQuarters),
            tickets = run.tickets + summary.totalTicketsAwarded,
            totalScore = run.totalScore + summary.score,
            nodes = updatedNodes,
            activePreGameConsumables = emptyList()
        )
        persistRun(updatedRun)

        // Defeating an Elite Warden drops a 1-of-3 Rare Relic Draft + bonus tickets!
        if (summary.isElite && !failed) {
            val ownedIds = updatedRun.relics.map { it.id }.toSet()
            val rarePool = ArcadeCatalog.relics.filter { it.rarity == RelicRarity.RARE && it.id !in ownedIds }.shuffled()
            val fallbackPool = ArcadeCatalog.relics.filter { it.rarity != RelicRarity.BOSS && it.id !in ownedIds && it !in rarePool }.shuffled()
            val choices = (rarePool + fallbackPool).ifEmpty { ArcadeCatalog.relics.filter { it.rarity != RelicRarity.BOSS }.shuffled() }.take(3)
            triggerScreen(
                TokenSpireScreen.EliteRelicDraft(
                    nodeId = summary.nodeId,
                    warden = summary.warden ?: EliteWarden.BARON_VON_FLIPPER,
                    choices = choices,
                    bonusTickets = 45
                )
            )
            return
        }

        syncMapMood(updatedRun.zone)
        triggerScreen(TokenSpireScreen.MallMap)
    }

    fun pickEliteRelicAndReturnToMap(relic: RelicDef) {
        val run = uiState.value.activeRun ?: run { navigateToLobby(); return }
        discoverRelic(relic.id)
        N64SoundEngine.playJackpotFanfare()
        val newMaxQ = run.maxQuarters + relic.maxQuarterBonus
        val updated = run.copy(
            maxQuarters = newMaxQ,
            quarters = (run.quarters + relic.maxQuarterBonus).coerceAtMost(newMaxQ),
            relics = run.relics + OwnedRelic(relic.id, upgraded = false)
        )
        persistRun(updated)
        syncMapMood(updated.zone)
        triggerScreen(TokenSpireScreen.MallMap)
    }

    fun spendQuarterToRetryCabinet(summary: CabinetPayoutSummary) {
        if (summary.isSandboxTest) {
            triggerScreen(
                TokenSpireScreen.ActiveCabinet(
                    nodeId = null,
                    gameType = summary.gameType,
                    isElite = summary.isElite,
                    mutator = summary.mutator,
                    warden = summary.warden,
                    zoneDifficulty = 1,
                    isSandboxTest = true,
                    attemptKey = Random.nextInt(2, 99999)
                )
            )
            return
        }
        val run = uiState.value.activeRun ?: return
        val nextQ = if (uiState.value.tuning.godMode) run.quarters else run.quarters - 1
        if (nextQ <= 0) {
            triggerVillainGloat(run)
            return
        }
        val updated = run.copy(
            quarters = nextQ,
            tickets = run.tickets + summary.goldenTicketsCaught * 12
        )
        persistRun(updated)
        N64SoundEngine.setMood(MusicMood.CABINET_ACTION)
        triggerScreen(
            TokenSpireScreen.ActiveCabinet(
                nodeId = summary.nodeId,
                gameType = summary.gameType,
                isElite = summary.isElite,
                mutator = summary.mutator,
                warden = summary.warden,
                zoneDifficulty = updated.zone + updated.ascensionLevel,
                isSandboxTest = false,
                attemptKey = Random.nextInt(2, 99999)
            )
        )
    }

    fun onBossFinished(
        active: TokenSpireScreen.ActiveBoss,
        cleared: Boolean,
        totalScore: Int,
        goldenTicketsCaught: Int
    ) {
        val snap = uiState.value
        val won = cleared || snap.tuning.godMode
        if (active.isSandboxTest) {
            if (won) N64SoundEngine.playJackpotFanfare() else N64SoundEngine.playQuarterLost()
            val run = snap.activeRun
            if (run != null) {
                syncMapMood(run.zone)
                triggerScreen(TokenSpireScreen.MallMap)
            } else navigateToLobby()
            return
        }

        val run = snap.activeRun ?: return
        if (!won) {
            val nextQ = run.quarters - 2
            if (nextQ <= 0) {
                triggerVillainGloat(run.copy(totalScore = run.totalScore + totalScore))
            } else {
                // Allow retry or retreat with Quarter penalty
                persistRun(run.copy(quarters = nextQ))
                N64SoundEngine.playQuarterLost()
                triggerScreen(
                    active.copy(attemptKey = active.attemptKey + 1)
                )
            }
            return
        }

        N64SoundEngine.playJackpotFanfare()
        val bossTickets = ((snap.tuning.baseTicketReward * 2.4f + goldenTicketsCaught * 15) * snap.computedModifiers.ticketPayoutMult).roundToInt()
        val ownedIds = run.relics.map { it.id }.toSet()
        val bossPool = ArcadeCatalog.relics.filter { it.rarity == RelicRarity.BOSS && it.id !in ownedIds }
            .ifEmpty { ArcadeCatalog.relics.filter { it.id !in ownedIds } }
            .ifEmpty { ArcadeCatalog.relics }
            .shuffled()
            .take(3)

        val healedRun = run.copy(
            quarters = (run.quarters + 2).coerceAtMost(run.maxQuarters),
            tickets = run.tickets + bossTickets,
            totalScore = run.totalScore + totalScore,
            activePreGameConsumables = emptyList()
        )
        persistRun(healedRun)
        triggerScreen(
            TokenSpireScreen.BossRelicDraft(
                nodeId = active.nodeId,
                bossType = active.bossType,
                choices = bossPool,
                earnedTickets = bossTickets
            )
        )
    }

    fun pickBossRelicAndRideEscalator(relic: RelicDef) {
        val run = uiState.value.activeRun ?: return
        discoverRelic(relic.id)
        val newMaxQ = run.maxQuarters + relic.maxQuarterBonus
        val withRelic = run.copy(
            maxQuarters = newMaxQ,
            quarters = (run.quarters + relic.maxQuarterBonus).coerceAtMost(newMaxQ),
            relics = run.relics + OwnedRelic(relic.id, upgraded = false)
        )

        if (withRelic.zone == 3 && !withRelic.endlessActive) {
            // Beat Zone 3 Mother CRT / Glitchelda Mecha!
            val stampsEarned = 3 + withRelic.ascensionLevel
            val meta = uiState.value.meta
            val nextMaxAsc = maxOf(meta.maxUnlockedAscension, (withRelic.ascensionLevel + 1).coerceAtMost(10))
            viewModelScope.launch {
                repository.saveMetaProgress(
                    meta.copy(
                        mallStamps = meta.mallStamps + stampsEarned,
                        maxUnlockedAscension = nextMaxAsc,
                        bestEndlessZone = maxOf(meta.bestEndlessZone, 3)
                    )
                )
                repository.saveActiveRun(withRelic)
            }
            triggerScreen(
                TokenSpireScreen.Zone3VictoryChoice(
                    finalScore = withRelic.totalScore,
                    stampsEarned = stampsEarned
                )
            )
            return
        }

        // Escalator to next Mall World!
        val nextZone = withRelic.zone + 1
        val nextRun = withRelic.copy(
            zone = nextZone,
            currentRow = -1,
            currentNodeId = null,
            nodes = ArcadeCatalog.generateZoneMap(nextZone),
            shopRerollCount = 0
        )
        viewModelScope.launch {
            val meta = uiState.value.meta
            if (nextZone > meta.bestEndlessZone) {
                repository.saveMetaProgress(meta.copy(bestEndlessZone = nextZone))
            }
            repository.saveActiveRun(nextRun)
            overlayFlow.update { it.copy(showGlitcheldaIntercom = true) }
            syncMapMood(nextZone)
            triggerScreen(TokenSpireScreen.MallMap)
        }
    }

    fun enterEndlessEscalator() {
        val run = uiState.value.activeRun ?: return
        val nextZone = 4
        val endlessRun = run.copy(
            zone = nextZone,
            endlessActive = true,
            currentRow = -1,
            currentNodeId = null,
            nodes = ArcadeCatalog.generateZoneMap(nextZone)
        )
        persistRun(endlessRun)
        overlayFlow.update { it.copy(showGlitcheldaIntercom = true) }
        syncMapMood(nextZone)
        triggerScreen(TokenSpireScreen.MallMap)
    }

    fun claimVictoryAndFinishRun() {
        val run = uiState.value.activeRun ?: run { navigateToLobby(); return }
        viewModelScope.launch {
            repository.recordCompletedRun(
                RunHistoryEntity(
                    victory = true,
                    zoneReached = run.zone,
                    ascensionLevel = run.ascensionLevel,
                    finalScore = run.totalScore,
                    ticketsCollected = run.tickets,
                    relicCount = run.relics.size,
                    summaryNote = "Toppled Glitchelda's Mecha-CRT!"
                )
            )
            repository.clearActiveRun()
            navigateToLobby()
        }
    }

    // --- KA-CHING'S FULL-SERVICE PRIZE COUNTER ---

    private fun openPrizeCounter(nodeId: String, run: ActiveRunState, customQuip: String? = null) {
        val ownedIds = run.relics.map { it.id }.toSet()
        val pool = ArcadeCatalog.relics
            .filter { it.rarity != RelicRarity.BOSS && it.id !in ownedIds && it.id != run.layawayRelicId }
            .ifEmpty { ArcadeCatalog.relics }
            .shuffled()
            .take(3)
        val cons = ArcadeCatalog.consumables.shuffled().take(2)
        triggerScreen(
            TokenSpireScreen.PrizeCounterShop(
                nodeId = nodeId,
                shelfRelics = pool,
                shelfConsumables = cons,
                kachingLine = customQuip ?: "Ka-chk-hmph! You've got ${run.tickets} crinkly tickets. Buy shiny junk or scram!"
            )
        )
    }

    fun relicTicketCost(relic: RelicDef): Int {
        val base = uiState.value.tuning.shopRelicBaseCost
        val ascTax = 1.0f + (uiState.value.activeRun?.ascensionLevel ?: 0) * 0.06f
        val discount = 1.0f - uiState.value.computedModifiers.shopDiscountRatio
        return (base * relic.rarity.shopMultiplier * ascTax * discount).roundToInt().coerceAtLeast(15)
    }

    fun buyShopRelic(shop: TokenSpireScreen.PrizeCounterShop, relic: RelicDef, fromLayaway: Boolean = false) {
        val run = uiState.value.activeRun ?: return
        val cost = relicTicketCost(relic)
        if (run.tickets < cost) return
        discoverRelic(relic.id)
        N64SoundEngine.playGoldenTicketCatch()
        val newMaxQ = run.maxQuarters + relic.maxQuarterBonus
        val updated = run.copy(
            tickets = run.tickets - cost,
            maxQuarters = newMaxQ,
            quarters = (run.quarters + relic.maxQuarterBonus).coerceAtMost(newMaxQ),
            relics = run.relics + OwnedRelic(relic.id, false),
            layawayRelicId = if (fromLayaway) null else run.layawayRelicId
        )
        persistRun(updated)
        overlayFlow.update {
            it.copy(
                screen = shop.copy(
                    soldRelicIds = shop.soldRelicIds + relic.id,
                    kachingLine = "Ka-CHING! Enjoy '${relic.name}'—no refunds, only stingy pawn buybacks!"
                )
            )
        }
    }

    fun toggleLayawayRelic(shop: TokenSpireScreen.PrizeCounterShop, relic: RelicDef) {
        val run = uiState.value.activeRun ?: return
        val nextLayaway = if (run.layawayRelicId == relic.id) null else relic.id
        persistRun(run.copy(layawayRelicId = nextLayaway))
        overlayFlow.update {
            it.copy(
                screen = shop.copy(
                    kachingLine = if (nextLayaway != null) {
                        "Locked '${relic.name}' in my dusty Layaway box! It'll wait at future shops!"
                    } else "Took '${relic.name}' off Layaway. Make up your mind, lanyard-kid!"
                )
            )
        }
    }

    fun buyShopConsumable(shop: TokenSpireScreen.PrizeCounterShop, slotIdx: Int, item: ConsumableDef) {
        val run = uiState.value.activeRun ?: return
        if (run.consumables.size >= 3 && item.id != "pizza_bite") return
        val cost = (uiState.value.tuning.shopConsumableCost * (1f - uiState.value.computedModifiers.shopDiscountRatio)).roundToInt().coerceAtLeast(10)
        if (run.tickets < cost) return
        N64SoundEngine.playTicketClick()
        val updated = if (item.id == "pizza_bite") {
            run.copy(
                tickets = run.tickets - cost,
                quarters = (run.quarters + 2).coerceAtMost(run.maxQuarters)
            )
        } else {
            run.copy(
                tickets = run.tickets - cost,
                consumables = run.consumables + item.id
            )
        }
        persistRun(updated)
        overlayFlow.update {
            it.copy(
                screen = shop.copy(
                    soldConsumableSlots = shop.soldConsumableSlots + slotIdx,
                    kachingLine = "Gulp down that '${item.name}'—don't spill blueberry slush on my counter!"
                )
            )
        }
    }

    fun buyExtraQuarter(shop: TokenSpireScreen.PrizeCounterShop) {
        val run = uiState.value.activeRun ?: return
        if (shop.quarterBought) return
        val cost = (uiState.value.tuning.shopQuarterCost * (1f - uiState.value.computedModifiers.shopDiscountRatio)).roundToInt().coerceAtLeast(15)
        if (run.tickets < cost) return
        N64SoundEngine.playGoldenTicketCatch()
        val expandMax = if (run.quarters >= run.maxQuarters) 1 else 0
        val updated = run.copy(
            tickets = run.tickets - cost,
            maxQuarters = run.maxQuarters + expandMax,
            quarters = run.quarters + 1
        )
        persistRun(updated)
        overlayFlow.update {
            it.copy(
                screen = shop.copy(
                    quarterBought = true,
                    kachingLine = "One shiny 3D Gold Quarter! Clink looks way too smug eating that."
                )
            )
        }
    }

    fun pullShopRerollLever(shop: TokenSpireScreen.PrizeCounterShop) {
        val run = uiState.value.activeRun ?: return
        val rerollCost = uiState.value.tuning.shopRerollBaseCost + run.shopRerollCount * 15
        if (run.tickets < rerollCost) return
        N64SoundEngine.playClawGrab()
        val updated = run.copy(
            tickets = run.tickets - rerollCost,
            shopRerollCount = run.shopRerollCount + 1
        )
        persistRun(updated)
        openPrizeCounter(shop.nodeId, updated, "CLANK-WHIRR! Fresh stock spun up! Next reroll costs ${rerollCost + 15} tickets!")
    }

    fun crankMysteryGachaCapsule(shop: TokenSpireScreen.PrizeCounterShop) {
        val run = uiState.value.activeRun ?: return
        val gachaCost = (uiState.value.tuning.shopGachaCost * (1f - uiState.value.computedModifiers.shopDiscountRatio)).roundToInt().coerceAtLeast(15)
        if (run.tickets < gachaCost) return
        val ownedIds = run.relics.map { it.id }.toSet()
        val prize = ArcadeCatalog.relics.filter { it.rarity != RelicRarity.BOSS && it.id !in ownedIds }
            .ifEmpty { ArcadeCatalog.relics }
            .random()
        discoverRelic(prize.id)
        N64SoundEngine.playJackpotFanfare()
        val newMaxQ = run.maxQuarters + prize.maxQuarterBonus
        val updated = run.copy(
            tickets = run.tickets - gachaCost,
            maxQuarters = newMaxQ,
            quarters = (run.quarters + prize.maxQuarterBonus).coerceAtMost(newMaxQ),
            relics = run.relics + OwnedRelic(prize.id, false)
        )
        persistRun(updated)
        overlayFlow.update {
            it.copy(
                screen = shop.copy(
                    kachingLine = "POP-BOING! Gacha capsule cracked open: '${prize.name}'! Lucky little menace..."
                )
            )
        }
    }

    fun pawnOwnedRelic(shop: TokenSpireScreen.PrizeCounterShop, owned: OwnedRelic) {
        val run = uiState.value.activeRun ?: return
        val def = ArcadeCatalog.relicById(owned.id) ?: return
        val refund = (relicTicketCost(def) * uiState.value.tuning.pawnRefundRatio).roundToInt().coerceAtLeast(15)
        val idx = run.relics.indexOfFirst { it.id == owned.id && it.upgraded == owned.upgraded }
        if (idx < 0) return
        val nextRelics = run.relics.toMutableList().also { it.removeAt(idx) }
        val nextMaxQ = (run.maxQuarters - def.maxQuarterBonus).coerceAtLeast(1)
        val updated = run.copy(
            tickets = run.tickets + refund,
            maxQuarters = nextMaxQ,
            quarters = run.quarters.coerceAtMost(nextMaxQ),
            relics = nextRelics
        )
        N64SoundEngine.playTicketTear()
        persistRun(updated)
        overlayFlow.update {
            it.copy(
                screen = shop.copy(
                    kachingLine = "Shredded '${def.name}' into +$refund crinkly tickets! Pleasure fleecing ya!"
                )
            )
        }
    }

    fun leavePrizeCounter(nodeId: String) {
        advanceNonCombatNode(nodeId)
    }

    // --- SLOTH'S FOOD COURT & MYSTERY EVENTS ---

    fun restEatPizzaSlice(nodeId: String) {
        val run = uiState.value.activeRun ?: return
        N64SoundEngine.playGoldenTicketCatch()
        val healed = run.copy(quarters = (run.quarters + 2).coerceAtMost(run.maxQuarters))
        persistRun(healed)
        advanceNonCombatNode(nodeId, healed)
    }

    fun restOverclockRelic(nodeId: String, relicId: String) {
        val run = uiState.value.activeRun ?: return
        N64SoundEngine.playJackpotFanfare()
        val upgradedList = run.relics.map { r ->
            if (r.id == relicId && !r.upgraded) r.copy(upgraded = true) else r
        }
        val updated = run.copy(relics = upgradedList)
        persistRun(updated)
        advanceNonCombatNode(nodeId, updated)
    }

    fun pickMysteryChoice(encounter: TokenSpireScreen.MysteryEncounter, choice: MysteryChoice) {
        val run = uiState.value.activeRun ?: return
        val nextQ = (run.quarters + choice.deltaQuarters).coerceAtMost(run.maxQuarters)
        if (nextQ <= 0 && !uiState.value.tuning.godMode) {
            triggerVillainGloat(run)
            return
        }
        var nextRelics = run.relics
        if (choice.grantRandomRelic) {
            val owned = nextRelics.map { it.id }.toSet()
            val pick = ArcadeCatalog.relics.filter { it.rarity != RelicRarity.BOSS && it.id !in owned }
                .ifEmpty { ArcadeCatalog.relics }.random()
            discoverRelic(pick.id)
            nextRelics = nextRelics + OwnedRelic(pick.id, false)
        }
        if (choice.upgradeRandomRelic) {
            val idx = nextRelics.indexOfFirst { !it.upgraded }
            if (idx >= 0) {
                nextRelics = nextRelics.toMutableList().also { list ->
                    list[idx] = list[idx].copy(upgraded = true)
                }
            }
        }
        var nextCons = run.consumables
        if (choice.grantRandomConsumable && nextCons.size < 3) {
            nextCons = nextCons + ArcadeCatalog.consumables.filter { it.id != "pizza_bite" }.random().id
        }
        val updated = run.copy(
            quarters = nextQ.coerceAtLeast(1),
            tickets = (run.tickets + choice.deltaTickets).coerceAtLeast(0),
            relics = nextRelics,
            consumables = nextCons
        )
        N64SoundEngine.playGoldenTicketCatch()
        persistRun(updated)
        overlayFlow.update {
            it.copy(screen = encounter.copy(resolvedOutcome = choice.outcomeSummary))
        }
    }

    fun finishMysteryEncounter(nodeId: String) {
        advanceNonCombatNode(nodeId)
    }

    // --- VIP STAMP KIOSK ---

    fun unlockVipPerk(perkId: String, cost: Int) {
        val meta = uiState.value.meta
        val set = uiState.value.unlockedVipSet.toMutableSet()
        if (perkId in set || meta.mallStamps < cost) return
        set += perkId
        N64SoundEngine.playJackpotFanfare()
        viewModelScope.launch {
            repository.saveMetaProgress(
                meta.copy(
                    mallStamps = meta.mallStamps - cost,
                    unlockedVipPerksCsv = set.joinToString(",")
                )
            )
        }
    }

    // --- LIVE DEBUG & SANDBOX STUDIO ---

    fun updateTuning(transform: (GameTuningConfig) -> GameTuningConfig) {
        val next = transform(uiState.value.tuning)
        N64SoundEngine.musicVolume = next.musicVolume
        N64SoundEngine.sfxVolume = next.sfxVolume
        N64SoundEngine.voicePitchMultiplier = next.voicePitchScale
        N64VisualTuning.fogStrength = next.fogStrength
        N64VisualTuning.textureVibrancy = next.textureVibrancy
        N64VisualTuning.particleIntensity = next.particleIntensity
        N64VisualTuning.cameraShakeScale = next.cameraShakeScale
        viewModelScope.launch {
            repository.saveTuningConfig(next)
        }
    }

    fun resetAllTuningToFactory() {
        updateTuning { GameTuningConfig.DEFAULT }
    }

    fun debugLaunchCabinet(gameType: ArcadeGameType, zone: Int, mutator: EliteMutator) {
        overlayFlow.update { it.copy(debugMenuOpen = false) }
        N64SoundEngine.setMood(MusicMood.CABINET_ACTION)
        triggerScreen(
            TokenSpireScreen.ActiveCabinet(
                nodeId = null,
                gameType = gameType,
                isElite = mutator != EliteMutator.NONE,
                mutator = mutator,
                warden = if (mutator != EliteMutator.NONE) EliteWarden.entries.random() else null,
                zoneDifficulty = zone,
                isSandboxTest = true
            )
        )
    }

    fun debugLaunchElite(gameType: ArcadeGameType, warden: EliteWarden, zone: Int, mutator: EliteMutator) {
        overlayFlow.update { it.copy(debugMenuOpen = false) }
        N64SoundEngine.setMood(MusicMood.BOSS_DANGER)
        triggerScreen(
            TokenSpireScreen.ActiveCabinet(
                nodeId = null,
                gameType = gameType,
                isElite = true,
                mutator = if (mutator == EliteMutator.NONE) EliteMutator.HYPER_OVERCLOCK else mutator,
                warden = warden,
                zoneDifficulty = zone,
                isSandboxTest = true
            )
        )
    }

    fun debugLaunchBoss(bossType: BossMascotType, zone: Int) {
        overlayFlow.update { it.copy(debugMenuOpen = false) }
        N64SoundEngine.setMood(MusicMood.BOSS_DANGER)
        triggerScreen(
            TokenSpireScreen.ActiveBoss(
                nodeId = null,
                bossType = bossType,
                zoneDifficulty = zone,
                isSandboxTest = true
            )
        )
    }

    fun debugAdjustRunResources(deltaTickets: Int = 0, deltaQuarters: Int = 0, deltaStamps: Int = 0) {
        if (deltaStamps != 0) {
            val meta = uiState.value.meta
            viewModelScope.launch {
                repository.saveMetaProgress(meta.copy(mallStamps = (meta.mallStamps + deltaStamps).coerceAtLeast(0)))
            }
        }
        val run = uiState.value.activeRun ?: return
        val newMax = maxOf(run.maxQuarters, run.quarters + deltaQuarters)
        persistRun(
            run.copy(
                tickets = (run.tickets + deltaTickets).coerceAtLeast(0),
                maxQuarters = newMax.coerceAtLeast(1),
                quarters = (run.quarters + deltaQuarters).coerceAtLeast(1)
            )
        )
    }

    fun debugToggleRelicOnRun(relicId: String, upgraded: Boolean) {
        val run = uiState.value.activeRun ?: return
        discoverRelic(relicId)
        val existingIdx = run.relics.indexOfFirst { it.id == relicId }
        val nextRelics = if (existingIdx >= 0) {
            val cur = run.relics[existingIdx]
            if (cur.upgraded == upgraded) {
                run.relics.toMutableList().also { it.removeAt(existingIdx) }
            } else {
                run.relics.toMutableList().also { it[existingIdx] = OwnedRelic(relicId, upgraded) }
            }
        } else {
            run.relics + OwnedRelic(relicId, upgraded)
        }
        persistRun(run.copy(relics = nextRelics))
    }

    fun debugGrantConsumable(consId: String) {
        val run = uiState.value.activeRun ?: return
        val next = (run.consumables + consId).takeLast(3)
        persistRun(run.copy(consumables = next))
    }

    fun debugInstantClearCurrentScreen() {
        overlayFlow.update { it.copy(debugMenuOpen = false) }
        when (val scr = uiState.value.screen) {
            is TokenSpireScreen.ActiveCabinet -> {
                val target = computeTargetScoreFor(scr.gameType, scr.zoneDifficulty, scr.isElite)
                onCabinetFinished(scr, score = target * 2 + 150, targetScore = target, goldenTicketsCaught = 4)
            }
            is TokenSpireScreen.CabinetBriefing -> {
                val target = computeTargetScoreFor(scr.gameType, uiState.value.activeRun?.zone ?: 1, scr.isElite)
                onCabinetFinished(
                    TokenSpireScreen.ActiveCabinet(scr.nodeId, scr.gameType, scr.isElite, scr.mutator, scr.warden, 1, scr.isSandboxTest),
                    score = target * 2 + 150,
                    targetScore = target,
                    goldenTicketsCaught = 4
                )
            }
            is TokenSpireScreen.ActiveBoss -> {
                onBossFinished(scr, cleared = true, totalScore = 4500, goldenTicketsCaught = 6)
            }
            else -> Unit
        }
    }

    // --- INTERNAL HELPERS ---

    private fun advanceNonCombatNode(nodeId: String, overrideRun: ActiveRunState? = null) {
        val run = overrideRun ?: uiState.value.activeRun ?: return
        val nodeRow = run.nodes.find { it.id == nodeId }?.row ?: run.currentRow
        val updated = run.copy(
            currentRow = nodeRow,
            currentNodeId = nodeId,
            nodes = markNodeCleared(run.nodes, nodeId)
        )
        persistRun(updated)
        syncMapMood(updated.zone)
        triggerScreen(TokenSpireScreen.MallMap)
    }

    private fun markNodeCleared(nodes: List<MapNode>, nodeId: String?): List<MapNode> {
        if (nodeId == null) return nodes
        return nodes.map { if (it.id == nodeId) it.copy(cleared = true) else it }
    }

    private fun triggerVillainGloat(failedRun: ActiveRunState) {
        N64SoundEngine.setMood(MusicMood.GLITCHELDA_GLOAT)
        val stampsEarned = (failedRun.zone).coerceAtLeast(1)
        val rhymes = listOf(
            "Out of quarters, out of luck—inside my mall you're good and stuck! Nye-heh-heh!",
            "Your lanyard jingles, yet your score went SPLAT / Take these pity Mall Stamps and scram, you brat!",
            "Zero tokens in your sassy little sack / Sweep those polygons out and don't come back!"
        )
        viewModelScope.launch {
            val meta = uiState.value.meta
            repository.saveMetaProgress(meta.copy(mallStamps = meta.mallStamps + stampsEarned))
            repository.recordCompletedRun(
                RunHistoryEntity(
                    victory = false,
                    zoneReached = failedRun.zone,
                    ascensionLevel = failedRun.ascensionLevel,
                    finalScore = failedRun.totalScore,
                    ticketsCollected = failedRun.tickets,
                    relicCount = failedRun.relics.size,
                    summaryNote = "Roasted by Madam Glitchelda in Zone ${failedRun.zone}"
                )
            )
            repository.clearActiveRun()
        }
        triggerScreen(
            TokenSpireScreen.VillainGloatGameOver(
                finalScore = failedRun.totalScore,
                zoneReached = failedRun.zone,
                stampsEarned = stampsEarned,
                gloatRhyme = rhymes.random()
            )
        )
    }

    private fun discoverRelic(id: String) {
        val meta = uiState.value.meta
        val set = uiState.value.discoveredRelicSet.toMutableSet()
        if (id !in set) {
            set += id
            viewModelScope.launch {
                repository.saveMetaProgress(meta.copy(discoveredRelicsCsv = set.joinToString(",")))
            }
        }
    }

    private fun persistRun(run: ActiveRunState) {
        viewModelScope.launch {
            repository.saveActiveRun(run)
        }
    }

    private fun syncMapMood(zone: Int) {
        val mood = when (MallWorldTheme.forZone(zone)) {
            MallWorldTheme.NEON_PLAZA -> MusicMood.MAP_NEON_PLAZA
            MallWorldTheme.FOOD_JUNGLE -> MusicMood.MAP_FOOD_JUNGLE
            MallWorldTheme.ASTRO_DOME -> MusicMood.MAP_ASTRO_DOME
        }
        N64SoundEngine.setMood(mood)
    }

    private fun triggerScreen(next: TokenSpireScreen) {
        overlayFlow.update {
            it.copy(
                screen = next,
                irisWipeKey = it.irisWipeKey + 1
            )
        }
    }
}
