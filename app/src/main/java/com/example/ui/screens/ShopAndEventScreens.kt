package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.N64SoundEngine
import com.example.audio.VoiceSpeaker
import com.example.gl3d.N64GlViewport
import com.example.gl3d.N64SceneRenderers
import com.example.model.ActiveRunState
import com.example.model.ArcadeCatalog
import com.example.model.ConsumableDef
import com.example.model.EliteMutator
import com.example.model.MysteryChoice
import com.example.model.OwnedRelic
import com.example.model.PayoutTier
import com.example.model.RelicDef
import com.example.ui.components.MenuSfxStyle
import com.example.ui.components.N64ArcadeButton
import com.example.ui.components.N64BeveledPanel
import com.example.ui.components.N64DialogueBanner
import com.example.ui.components.N64MarqueePlaque
import com.example.ui.components.N64RelicCharmBadge
import com.example.ui.components.N64VictoryConfettiCanvas
import com.example.ui.theme.ChompingBombRed
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.MascotBerryMagenta
import com.example.ui.theme.N64CabinetPlum
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.N64ShelfViolet
import com.example.ui.theme.TikiJungleOrange
import com.example.ui.theme.WarmPaperCream
import com.example.viewmodel.CabinetPayoutSummary
import com.example.viewmodel.TokenSpireScreen
import com.example.viewmodel.TokenSpireUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Live 3D Living Arcade Cabinet Exterior Briefing that zooms straight into
 * the full-screen curved CRT arena when the player hits INSERT QUARTER!
 */
@Composable
fun CabinetBriefingScreen(
    briefing: TokenSpireScreen.CabinetBriefing,
    state: TokenSpireUiState,
    targetScore: Int,
    onToggleConsumable: (String) -> Unit,
    onZoomIntoCrt: () -> Unit,
    onBackToMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        N64SoundEngine.playMenuCancel()
        onBackToMap()
    }
    var zooming by remember { mutableStateOf(false) }
    val zoomScale by animateFloatAsState(
        targetValue = if (zooming) 2.25f else 1.0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "cabinet_zoom"
    )

    LaunchedEffect(zooming) {
        if (zooming) {
            delay(270L)
            onZoomIntoCrt()
        }
    }

    val run = state.activeRun
    val game = briefing.gameType

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F0C42), N64NightIndigo)))
            .padding(14.dp)
    ) {
        N64BeveledPanel(
            borderColor = if (briefing.isElite) TikiJungleOrange else CollectibleTokenGold,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    alpha = (2.3f - zoomScale).coerceIn(0f, 1f)
                }
        ) {
            // LIVE OPENGL 3D ARCADE CABINET OR ELITE WARDEN SPOTLIGHT!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.5.dp, if (briefing.isElite) TikiJungleOrange else KazooElectricCyan, RoundedCornerShape(16.dp))
            ) {
                N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                    if (briefing.isElite && briefing.warden != null) {
                        N64SceneRenderers.renderEliteWardenSpotlight(
                            ctx = ctx,
                            warden = briefing.warden,
                            sabotageActive = true,
                            timeSec = t,
                            aspect = aspect,
                            eyeScale = state.tuning.googlyEyeScale
                        )
                    } else {
                        N64SceneRenderers.renderCabinetExterior(ctx, briefing.isElite, t, aspect, state.tuning.googlyEyeScale)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            N64MarqueePlaque(
                title = if (briefing.isElite && briefing.warden != null) {
                    "ELITE: ${briefing.warden.wardenName.uppercase()}"
                } else game.title.uppercase(),
                subtitle = if (briefing.isElite) {
                    "${game.title.uppercase()}  •  TARGET: $targetScore  •  1-OF-3 RARE RELIC!"
                } else "${game.eraBadge}  •  TARGET SCORE: $targetScore",
                accentColor = if (briefing.isElite) TikiJungleOrange else CollectibleTokenGold
            )

            if (briefing.mutator != EliteMutator.NONE || briefing.warden != null) {
                Spacer(Modifier.height(6.dp))
                Surface(color = TikiJungleOrange.copy(alpha = 0.25f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = buildString {
                            if (briefing.warden != null) append("WARDEN SABOTAGE: ${briefing.warden.sabotageName}  •  ")
                            if (briefing.mutator != EliteMutator.NONE) append("${briefing.mutator.label} (${briefing.mutator.desc})")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TikiJungleOrange,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            N64DialogueBanner(
                speakerName = briefing.warden?.wardenName ?: "${game.shortCode} Cabinet",
                speaker = if (briefing.warden != null) VoiceSpeaker.BOSS_MASCOT else VoiceSpeaker.CABINET_GOOGLY,
                line = briefing.warden?.introQuip ?: game.cabinetQuip,
                accentColor = if (briefing.isElite) TikiJungleOrange else KazooElectricCyan,
                eyeScale = state.tuning.googlyEyeScale
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = game.controlsHint,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmPaperCream,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (run != null && run.consumables.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ACTIVATE POCKET BOOSTS:",
                    style = MaterialTheme.typography.labelMedium,
                    color = CollectibleTokenGold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    run.consumables.distinct().forEach { cId ->
                        val cDef = ArcadeCatalog.consumableById(cId) ?: return@forEach
                        val selected = cId in run.activePreGameConsumables
                        FilterChip(
                            selected = selected,
                            onClick = {
                                N64SoundEngine.playMenuMove()
                                onToggleConsumable(cId)
                            },
                            label = { Text(cDef.name.take(15), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            N64ArcadeButton(
                onClick = { zooming = true },
                containerColor = JiggyVictoryGreen,
                contentColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insert_quarter_zoom_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("INSERT QUARTER & ZOOM INTO CRT!", style = MaterialTheme.typography.headlineSmall)
            }

            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = {
                    N64SoundEngine.playMenuCancel()
                    onBackToMap()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Pick Another Path", color = WarmPaperCream.copy(alpha = 0.80f))
            }
        }
    }
}

/**
 * Dramatic perforated Golden Paper Ticket Dispenser with animated feed & tear-off!
 */
@Composable
fun TicketDispenserOverlay(
    summary: CabinetPayoutSummary,
    quartersRemaining: Int,
    eyeScale: Float,
    onTearTicketsAdvance: () -> Unit,
    onSpendQuarterRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayedTickets by remember(summary) { mutableIntStateOf(0) }
    LaunchedEffect(summary.totalTicketsAwarded) {
        val target = summary.totalTicketsAwarded
        if (target <= 0) {
            displayedTickets = 0
            return@LaunchedEffect
        }
        val steps = 14
        for (i in 1..steps) {
            displayedTickets = ((target * i) / steps.toFloat()).roundToInt()
            N64SoundEngine.playTicketClick()
            delay(40L)
        }
        displayedTickets = target
    }

    val failed = summary.tier == PayoutTier.FAILED

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF210B3D), N64NightIndigo)))
    ) {
        if (!failed) {
            N64VictoryConfettiCanvas()
        }
        N64BeveledPanel(
            borderColor = if (failed) ChompingBombRed else CollectibleTokenGold,
            shimmer = !failed,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(16.dp)
        ) {
            N64MarqueePlaque(
                title = summary.tier.badge,
                subtitle = "SCORE: ${summary.score} / TARGET: ${summary.targetScore}",
                accentColor = if (failed) ChompingBombRed else CollectibleTokenGold
            )

            Spacer(Modifier.height(12.dp))

            // Perforated Golden Paper Ticket Strip Visual
            Surface(
                color = CollectibleTokenGold,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(3.dp, N64NightIndigo),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp)
                ) {
                    Text(
                        text = "=== PERFORATED ARCADE TICKET STRIP ===",
                        style = MaterialTheme.typography.labelSmall,
                        color = N64NightIndigo
                    )
                    Text(
                        text = "+$displayedTickets TICKETS",
                        style = MaterialTheme.typography.displayMedium,
                        color = N64NightIndigo
                    )
                    Text(
                        text = "Mid-Game Winged Tickets: ${summary.goldenTicketsCaught} (+${summary.goldenTicketsCaught * 12})",
                        style = MaterialTheme.typography.bodySmall,
                        color = N64NightIndigo
                    )
                }
            }

            if (summary.bonusEliteRelic != null) {
                Spacer(Modifier.height(10.dp))
                Surface(color = N64ShelfViolet, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = "ELITE BONUS RELIC WON: ${summary.bonusEliteRelic.name}!",
                        style = MaterialTheme.typography.titleSmall,
                        color = JiggyVictoryGreen,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            N64DialogueBanner(
                speakerName = "Clink",
                speaker = VoiceSpeaker.CLINK,
                line = summary.tier.fanfareLine,
                accentColor = if (failed) ChompingBombRed else JiggyVictoryGreen,
                eyeScale = eyeScale
            )

            Spacer(Modifier.height(16.dp))

            if (failed) {
                N64ArcadeButton(
                    onClick = onSpendQuarterRetry,
                    containerColor = CollectibleTokenGold,
                    contentColor = N64NightIndigo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("retry_spend_quarter_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("SPEND 1 QUARTER TO RETRY ($quartersRemaining LEFT)", style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.height(8.dp))
                N64ArcadeButton(
                    onClick = onTearTicketsAdvance,
                    containerColor = Color(0xFF471522),
                    contentColor = ChompingBombRed,
                    borderColor = ChompingBombRed,
                    sfxStyle = MenuSfxStyle.CANCEL,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fail_advance_btn")
                ) {
                    Text(
                        text = "LOSE ${if (summary.isElite) 2 else 1} QUARTER & ADVANCE",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                N64ArcadeButton(
                    onClick = onTearTicketsAdvance,
                    containerColor = if (summary.isElite && !summary.isSandboxTest) TikiJungleOrange else MascotBerryMagenta,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tear_tickets_btn")
                ) {
                    Text(
                        text = if (summary.isElite && !summary.isSandboxTest) {
                            "CLAIM ELITE 1-OF-3 RARE RELIC DRAFT!"
                        } else "RIP! TEAR OFF TICKET STRIP & CLIMB!",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }
        }
    }
}

/**
 * Ka-Ching's Full-Service Prize Counter (CGI Brass Cash Register Portrait, Shelf Relics,
 * Extra Quarter, Paid Reroll Lever, Mystery Gacha Crank, Layaway Lock & Pawn Drawer!).
 */
@Composable
fun PrizeCounterShopScreen(
    shop: TokenSpireScreen.PrizeCounterShop,
    state: TokenSpireUiState,
    run: ActiveRunState,
    relicCostOf: (RelicDef) -> Int,
    onBuyRelic: (RelicDef, Boolean) -> Unit,
    onToggleLayaway: (RelicDef) -> Unit,
    onBuyConsumable: (Int, ConsumableDef) -> Unit,
    onBuyExtraQuarter: () -> Unit,
    onPullReroll: () -> Unit,
    onCrankGacha: () -> Unit,
    onPawnRelic: (OwnedRelic) -> Unit,
    onLeaveShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        N64SoundEngine.playMenuCancel()
        onLeaveShop()
    }
    val discountMult = 1f - state.computedModifiers.shopDiscountRatio
    val rerollCost = state.tuning.shopRerollBaseCost + run.shopRerollCount * 15
    val gachaCost = (state.tuning.shopGachaCost * discountMult).roundToInt().coerceAtLeast(15)
    val quarterCost = (state.tuning.shopQuarterCost * discountMult).roundToInt().coerceAtLeast(15)
    val consCost = (state.tuning.shopConsumableCost * discountMult).roundToInt().coerceAtLeast(10)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF281242), N64NightIndigo)))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        N64MarqueePlaque(
            title = "KA-CHING'S PRIZE COUNTER",
            subtitle = "${run.tickets} TICKETS  •  ${run.quarters}/${run.maxQuarters} GOLD QUARTERS",
            accentColor = CollectibleTokenGold
        )

        Spacer(Modifier.height(6.dp))
        N64DialogueBanner(
            speakerName = "Ka-Ching (Grumpy Register)",
            speaker = VoiceSpeaker.KACHING,
            line = shop.kachingLine,
            accentColor = TikiJungleOrange,
            eyeScale = state.tuning.googlyEyeScale
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 14.dp),
            modifier = Modifier.weight(1f)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    N64ArcadeButton(
                        onClick = onPullReroll,
                        enabled = run.tickets >= rerollCost,
                        containerColor = Color(0xFF1A4369),
                        contentColor = KazooElectricCyan,
                        borderColor = KazooElectricCyan,
                        sfxStyle = MenuSfxStyle.SHOP_BELL,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_reroll_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("REROLL ($rerollCost)", style = MaterialTheme.typography.labelMedium)
                    }
                    N64ArcadeButton(
                        onClick = onCrankGacha,
                        enabled = run.tickets >= gachaCost,
                        containerColor = Color(0xFF5D1A52),
                        contentColor = CollectibleTokenGold,
                        borderColor = MascotBerryMagenta,
                        sfxStyle = MenuSfxStyle.SHOP_BELL,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_gacha_btn")
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GACHA ($gachaCost)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            item {
                N64ArcadeButton(
                    onClick = onBuyExtraQuarter,
                    enabled = !shop.quarterBought && run.tickets >= quarterCost,
                    containerColor = CollectibleTokenGold,
                    contentColor = N64NightIndigo,
                    sfxStyle = MenuSfxStyle.SHOP_BELL,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_buy_quarter_btn")
                ) {
                    Text(
                        text = if (shop.quarterBought) "SHINY 3D GOLD QUARTER SOLD OUT"
                        else "BUY +1 GOLD QUARTER ($quarterCost TIX)",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }

            run.layawayRelicId?.let { layawayId ->
                val layRelic = ArcadeCatalog.relicById(layawayId)
                if (layRelic != null && layawayId !in shop.soldRelicIds) {
                    item {
                        val cost = relicCostOf(layRelic)
                        ShopRelicCard(
                            relic = layRelic,
                            cost = cost,
                            canAfford = run.tickets >= cost,
                            isSold = false,
                            isLayawayLocked = true,
                            eyeScale = state.tuning.googlyEyeScale,
                            onBuy = { onBuyRelic(layRelic, true) },
                            onToggleLayaway = { onToggleLayaway(layRelic) }
                        )
                    }
                }
            }

            item {
                Text("VELVET RELIC SHELF:", style = MaterialTheme.typography.headlineSmall, color = MascotBerryMagenta)
            }

            items(shop.shelfRelics, key = { it.id }) { relic ->
                val cost = relicCostOf(relic)
                val sold = relic.id in shop.soldRelicIds
                val locked = run.layawayRelicId == relic.id
                ShopRelicCard(
                    relic = relic,
                    cost = cost,
                    canAfford = run.tickets >= cost,
                    isSold = sold,
                    isLayawayLocked = locked,
                    eyeScale = state.tuning.googlyEyeScale,
                    onBuy = { onBuyRelic(relic, false) },
                    onToggleLayaway = { onToggleLayaway(relic) }
                )
            }

            item {
                Text("SNACK & CHEAT POCKET (${run.consumables.size}/3):", style = MaterialTheme.typography.headlineSmall, color = KazooElectricCyan)
            }

            items(shop.shelfConsumables.size) { idx ->
                val cons = shop.shelfConsumables[idx]
                val sold = idx in shop.soldConsumableSlots
                val pocketFull = run.consumables.size >= 3 && cons.id != "pizza_bite"
                N64BeveledPanel(borderColor = KazooElectricCyan) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cons.name, style = MaterialTheme.typography.titleMedium, color = WarmPaperCream)
                            Text(cons.desc, style = MaterialTheme.typography.bodySmall, color = WarmPaperCream.copy(alpha = 0.82f))
                        }
                        Spacer(Modifier.width(8.dp))
                        N64ArcadeButton(
                            onClick = { onBuyConsumable(idx, cons) },
                            enabled = !sold && !pocketFull && run.tickets >= consCost,
                            containerColor = KazooElectricCyan,
                            contentColor = N64NightIndigo,
                            sfxStyle = MenuSfxStyle.SHOP_BELL,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.width(96.dp)
                        ) {
                            Text(if (sold) "SOLD" else "$consCost TIX", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (run.relics.isNotEmpty()) {
                item {
                    Text("PAWN / RECYCLE LANYARD RELICS:", style = MaterialTheme.typography.headlineSmall, color = TikiJungleOrange)
                }
                items(run.relics) { owned ->
                    val def = ArcadeCatalog.relicById(owned.id) ?: return@items
                    val refund = (relicCostOf(def) * state.tuning.pawnRefundRatio).roundToInt().coerceAtLeast(15)
                    N64BeveledPanel(borderColor = TikiJungleOrange.copy(alpha = 0.7f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${def.name}${if (owned.upgraded) "+" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmPaperCream,
                                modifier = Modifier.weight(1f)
                            )
                            N64ArcadeButton(
                                onClick = { onPawnRelic(owned) },
                                containerColor = Color(0xFF4F2414),
                                contentColor = TikiJungleOrange,
                                borderColor = TikiJungleOrange,
                                sfxStyle = MenuSfxStyle.SHOP_BELL,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.width(114.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+$refund", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        N64ArcadeButton(
            onClick = onLeaveShop,
            containerColor = JiggyVictoryGreen,
            contentColor = N64NightIndigo,
            sfxStyle = MenuSfxStyle.CANCEL,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_shop_btn")
        ) {
            Text("STEP BACK ONTO MALL CARPET", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun ShopRelicCard(
    relic: RelicDef,
    cost: Int,
    canAfford: Boolean,
    isSold: Boolean,
    isLayawayLocked: Boolean,
    eyeScale: Float,
    onBuy: () -> Unit,
    onToggleLayaway: () -> Unit
) {
    val isShimmer = isLayawayLocked || relic.rarity.name == "RARE" || relic.rarity.name == "BOSS"
    N64BeveledPanel(
        borderColor = if (isLayawayLocked) CollectibleTokenGold else MascotBerryMagenta,
        shimmer = isShimmer && !isSold
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            N64RelicCharmBadge(
                primaryColor = if (isLayawayLocked) CollectibleTokenGold else MascotBerryMagenta,
                discovered = true,
                eyeScale = eyeScale,
                sizeDp = 46.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLayawayLocked) "[LAYAWAY] ${relic.name}" else relic.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isLayawayLocked) CollectibleTokenGold else WarmPaperCream
                )
                Text(relic.desc, style = MaterialTheme.typography.bodySmall, color = WarmPaperCream.copy(alpha = 0.84f))
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                N64ArcadeButton(
                    onClick = onBuy,
                    enabled = !isSold && canAfford,
                    containerColor = MascotBerryMagenta,
                    contentColor = Color.White,
                    sfxStyle = MenuSfxStyle.SHOP_BELL,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.width(96.dp)
                ) {
                    Text(if (isSold) "SOLD" else "$cost TIX", style = MaterialTheme.typography.labelLarge)
                }
                if (!isSold) {
                    TextButton(
                        onClick = {
                            N64SoundEngine.playMenuMove()
                            onToggleLayaway()
                        }
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = CollectibleTokenGold)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (isLayawayLocked) "Unlock" else "Layaway",
                            style = MaterialTheme.typography.labelSmall,
                            color = CollectibleTokenGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FoodCourtRestScreen(
    run: ActiveRunState,
    eyeScale: Float,
    onEatPizza: () -> Unit,
    onOverclockRelic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val upgradable = run.relics.filter { !it.upgraded }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF142D23), N64NightIndigo)))
            .padding(16.dp)
    ) {
        N64MarqueePlaque(
            title = "GOUDA'S PIZZA BOOTH",
            subtitle = "RESTORE QUARTERS OR SOLDER-OVERCLOCK A PIN!",
            accentColor = JiggyVictoryGreen
        )
        Spacer(Modifier.height(10.dp))
        N64DialogueBanner(
            speakerName = "Gouda the Pizza Sloth",
            speaker = VoiceSpeaker.SLOTH_CHEF,
            line = "Yaaawn-muh... Take a breather from those loud 3D cabinets, kid. Chomp a cheesy slice for +2 Quarters, or use my soldering iron to overclock a lanyard pin!",
            accentColor = JiggyVictoryGreen,
            eyeScale = eyeScale
        )
        Spacer(Modifier.height(14.dp))

        N64ArcadeButton(
            onClick = onEatPizza,
            containerColor = JiggyVictoryGreen,
            contentColor = N64NightIndigo,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rest_eat_pizza_btn")
        ) {
            Icon(Icons.Default.LocalPizza, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("CHOMP GIANT PIZZA (+2 QUARTERS -> ${minOf(run.maxQuarters, run.quarters + 2)}/${run.maxQuarters})", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "OR SOLDER-OVERCLOCK A PIN TO + TIER (1.5x POWER):",
            style = MaterialTheme.typography.headlineSmall,
            color = CollectibleTokenGold
        )
        Spacer(Modifier.height(8.dp))

        if (upgradable.isEmpty()) {
            N64BeveledPanel(borderColor = N64ShelfViolet) {
                Text(
                    text = "No un-upgraded lanyard pins right now—enjoy that hot pepperoni slice!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmPaperCream.copy(alpha = 0.80f)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(upgradable, key = { it.id }) { owned ->
                    val def = ArcadeCatalog.relicById(owned.id) ?: return@items
                    N64BeveledPanel(borderColor = CollectibleTokenGold) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${def.name} -> ${def.name}+", style = MaterialTheme.typography.titleMedium, color = CollectibleTokenGold)
                                Text(def.upgradedDesc, style = MaterialTheme.typography.bodySmall, color = WarmPaperCream)
                            }
                            Spacer(Modifier.width(8.dp))
                            N64ArcadeButton(
                                onClick = { onOverclockRelic(owned.id) },
                                containerColor = CollectibleTokenGold,
                                contentColor = N64NightIndigo,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.width(120.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("UPGRADE+", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MysteryEncounterScreen(
    encounter: TokenSpireScreen.MysteryEncounter,
    run: ActiveRunState,
    eyeScale: Float,
    onPickChoice: (MysteryChoice) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ev = encounter.event
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F124A), N64NightIndigo)))
            .padding(18.dp)
    ) {
        N64MarqueePlaque(
            title = ev.title.uppercase(),
            subtitle = "90s MALL BACK-ALLEY ENCOUNTER",
            accentColor = CollectibleTokenGold
        )
        Spacer(Modifier.height(12.dp))
        N64DialogueBanner(
            speakerName = ev.npcName,
            speaker = if (ev.isAnimalNpc) VoiceSpeaker.BADGER_RIVAL else VoiceSpeaker.TALKING_PROP,
            line = encounter.resolvedOutcome ?: ev.chatter,
            accentColor = KazooElectricCyan,
            eyeScale = eyeScale
        )
        Spacer(Modifier.height(16.dp))

        if (encounter.resolvedOutcome == null) {
            ev.choices.forEachIndexed { idx, choice ->
                val affordable = (run.tickets + choice.deltaTickets) >= 0
                N64ArcadeButton(
                    onClick = { onPickChoice(choice) },
                    enabled = affordable,
                    containerColor = MascotBerryMagenta,
                    contentColor = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .testTag("mystery_choice_$idx")
                ) {
                    Text(choice.label, style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            N64ArcadeButton(
                onClick = onContinue,
                containerColor = JiggyVictoryGreen,
                contentColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mystery_continue_btn")
            ) {
                Text("SWEET! BACK TO THE MALL FLOOR", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Composable
fun BossRelicDraftScreen(
    draft: TokenSpireScreen.BossRelicDraft,
    eyeScale: Float,
    onPickBossRelic: (RelicDef) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF28103E), N64NightIndigo)))
    ) {
        N64VictoryConfettiCanvas()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            N64MarqueePlaque(
                title = "${draft.bossType.bossName.uppercase()} TOPPLED!!",
                subtitle = "+2 QUARTERS RESTORED  •  +${draft.earnedTickets} BOSS JACKPOT TICKETS!",
                accentColor = CollectibleTokenGold
            )
            Spacer(Modifier.height(10.dp))
            N64DialogueBanner(
                speakerName = draft.bossType.bossName,
                speaker = VoiceSpeaker.BOSS_MASCOT,
                line = draft.bossType.defeatCry,
                accentColor = ChompingBombRed,
                eyeScale = eyeScale
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "CLAIM 1 BOSS TROPHY PIN FOR YOUR LANYARD:",
                style = MaterialTheme.typography.headlineSmall,
                color = KazooElectricCyan
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(draft.choices, key = { it.id }) { relic ->
                    N64BeveledPanel(borderColor = CollectibleTokenGold, shimmer = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            N64RelicCharmBadge(primaryColor = CollectibleTokenGold, discovered = true, eyeScale = eyeScale, sizeDp = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(relic.name, style = MaterialTheme.typography.headlineSmall, color = CollectibleTokenGold)
                                Text(relic.desc, style = MaterialTheme.typography.bodyMedium, color = WarmPaperCream)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        N64ArcadeButton(
                            onClick = { onPickBossRelic(relic) },
                            containerColor = MascotBerryMagenta,
                            contentColor = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_boss_relic_${relic.id}")
                        ) {
                            Text("CLIP ON & RIDE ESCALATOR UP!", style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Elite Mini-Boss Victory Screen: Live 3D defeated Warden showcase + 1-of-3 Rare Relic Draft!
 */
@Composable
fun EliteRelicDraftScreen(
    draft: TokenSpireScreen.EliteRelicDraft,
    eyeScale: Float,
    onPickRareRelic: (RelicDef) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2D123E), N64NightIndigo)))
    ) {
        N64VictoryConfettiCanvas()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            N64MarqueePlaque(
                title = "ELITE WARDEN DEFEATED!!",
                subtitle = "${draft.warden.wardenName.uppercase()}  •  +${draft.bonusTickets} BONUS TICKETS EARNED!",
                accentColor = TikiJungleOrange
            )
            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, TikiJungleOrange, RoundedCornerShape(16.dp))
            ) {
                N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
                    N64SceneRenderers.renderEliteWardenSpotlight(
                        ctx = ctx,
                        warden = draft.warden,
                        sabotageActive = false,
                        timeSec = t,
                        aspect = aspect,
                        eyeScale = eyeScale
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            N64DialogueBanner(
                speakerName = draft.warden.wardenName,
                speaker = VoiceSpeaker.BOSS_MASCOT,
                line = draft.warden.defeatQuip,
                accentColor = TikiJungleOrange,
                eyeScale = eyeScale
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "CHOOSE 1 OF 3 RARE RELICS FOR YOUR LANYARD:",
                style = MaterialTheme.typography.headlineSmall,
                color = CollectibleTokenGold
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(draft.choices, key = { it.id }) { relic ->
                    N64BeveledPanel(borderColor = TikiJungleOrange, shimmer = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            N64RelicCharmBadge(
                                primaryColor = TikiJungleOrange,
                                discovered = true,
                                eyeScale = eyeScale,
                                sizeDp = 46.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(relic.name, style = MaterialTheme.typography.titleLarge, color = CollectibleTokenGold)
                                Text(relic.desc, style = MaterialTheme.typography.bodySmall, color = WarmPaperCream)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        N64ArcadeButton(
                            onClick = { onPickRareRelic(relic) },
                            containerColor = JiggyVictoryGreen,
                            contentColor = N64NightIndigo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_elite_relic_${relic.id}")
                        ) {
                            Text("CLAIM RARE RELIC & CLIMB!", style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
    }
}
