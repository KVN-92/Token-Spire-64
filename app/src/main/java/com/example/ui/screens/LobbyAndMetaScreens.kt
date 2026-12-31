package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.N64SoundEngine
import com.example.audio.VoiceSpeaker
import com.example.gl3d.N64GlViewport
import com.example.gl3d.N64SceneRenderers
import com.example.model.ArcadeCatalog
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
import com.example.ui.theme.WitchGlitchLime
import com.example.viewmodel.TokenSpireScreen
import com.example.viewmodel.TokenSpireUiState

@Composable
fun ArcadeLobbyScreen(
    state: TokenSpireUiState,
    onStartNewRun: () -> Unit,
    onResumeRun: () -> Unit,
    onOpenVipKiosk: () -> Unit,
    onOpenCompendium: () -> Unit,
    onSelectAscension: (Int) -> Unit,
    onToggleWrenchVisible: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A0A3B), N64NightIndigo, Color(0xFF0A051A))
                )
            )
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
        ) {
            // LIVE REAL-TIME OPENGL 3D N64 SHOWCASE STAGE + CHASING-BULB ARCADE MARQUEE!
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(238.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(3.dp, CollectibleTokenGold, RoundedCornerShape(24.dp))
                ) {
                    N64GlViewport(
                        modifier = Modifier.fillMaxSize(),
                        fallbackColor = Color(0xFF210E4B)
                    ) { ctx, t, aspect ->
                        N64SceneRenderers.renderLobbyShowcase(ctx, t, aspect, state.tuning.googlyEyeScale)
                    }

                    // Bottom vignette for crisp logo legibility
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, N64NightIndigo.copy(alpha = 0.88f))
                                )
                            )
                    )

                    N64MarqueePlaque(
                        title = "TOKEN SPIRE 64",
                        subtitle = "RAREWARE-STYLE 3D MALL ARCADE ROGUELITE",
                        accentColor = CollectibleTokenGold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                    )
                }
            }

            // Clink's Pre-Rendered N64 CGI Portrait Dialogue Banner!
            item {
                N64DialogueBanner(
                    speakerName = "Clink (Your Token Pouch)",
                    speaker = VoiceSpeaker.CLINK,
                    line = "Wah-hoo! Madam Glitchelda hijacked the whole mall in glorious 3D! Start at the bottom carpet, climb up to the Escalator Boss, and fleece Ka-Ching's prize booth!",
                    accentColor = CollectibleTokenGold,
                    eyeScale = state.tuning.googlyEyeScale
                )
            }

            if (state.activeRun != null) {
                item {
                    val run = state.activeRun
                    N64ArcadeButton(
                        onClick = onResumeRun,
                        containerColor = JiggyVictoryGreen,
                        contentColor = N64NightIndigo,
                        borderColor = CollectibleTokenGold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resume_run_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "RESUME RUN (ZONE ${run.zone} • ${run.quarters}Q • ${run.tickets} TIX)",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }
            }

            if (state.meta.maxUnlockedAscension > 0) {
                item {
                    N64BeveledPanel(borderColor = MascotBerryMagenta) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ASCENSION HEAT DIAL: TIER ${state.selectedAscension}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MascotBerryMagenta
                                )
                                Text(
                                    text = if (state.selectedAscension == 0) "Standard 90s Mall Chill"
                                    else "+${state.selectedAscension * 22}% Cabinet Targets & Stingier Starting Tickets!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmPaperCream
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        N64SoundEngine.playMenuMove()
                                        onSelectAscension(state.selectedAscension - 1)
                                    },
                                    modifier = Modifier.testTag("ascension_down_btn")
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease Ascension", tint = CollectibleTokenGold)
                                }
                                IconButton(
                                    onClick = {
                                        N64SoundEngine.playMenuMove()
                                        onSelectAscension(state.selectedAscension + 1)
                                    },
                                    modifier = Modifier.testTag("ascension_up_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase Ascension", tint = CollectibleTokenGold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                N64ArcadeButton(
                    onClick = onStartNewRun,
                    containerColor = MascotBerryMagenta,
                    contentColor = Color.White,
                    borderColor = CollectibleTokenGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_run_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.activeRun == null) "INSERT QUARTER — START NEW RUN!" else "START FRESH MALL RUN",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    N64ArcadeButton(
                        onClick = onOpenVipKiosk,
                        containerColor = Color(0xFF4B287B),
                        contentColor = CollectibleTokenGold,
                        borderColor = CollectibleTokenGold,
                        sfxStyle = MenuSfxStyle.MOVE,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vip_kiosk_button")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = CollectibleTokenGold)
                        Spacer(Modifier.width(6.dp))
                        Text("VIP (${state.meta.mallStamps})", style = MaterialTheme.typography.titleSmall)
                    }
                    N64ArcadeButton(
                        onClick = onOpenCompendium,
                        containerColor = Color(0xFF1A3A6E),
                        contentColor = KazooElectricCyan,
                        borderColor = KazooElectricCyan,
                        sfxStyle = MenuSfxStyle.MOVE,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compendium_button")
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = KazooElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("HALL & PINS", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            item {
                N64BeveledPanel(borderColor = KazooElectricCyan.copy(alpha = 0.65f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show Top-Bar Debug & Tuning Wrench",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmPaperCream
                            )
                            Text(
                                text = "Tune all 13 games & 3D visuals live + export .txt",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmPaperCream.copy(alpha = 0.78f)
                            )
                        }
                        Switch(
                            checked = state.tuning.showDebugWrench,
                            onCheckedChange = {
                                N64SoundEngine.playMenuMove()
                                onToggleWrenchVisible(it)
                            },
                            modifier = Modifier.testTag("toggle_debug_wrench_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VipKioskScreen(
    state: TokenSpireUiState,
    onUnlockPerk: (String, Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        N64SoundEngine.playMenuCancel()
        onBack()
    }
    val unlocked = state.unlockedVipSet

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F0E45), N64NightIndigo)))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    N64SoundEngine.playMenuCancel()
                    onBack()
                },
                modifier = Modifier.testTag("vip_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back_lobby), tint = CollectibleTokenGold)
            }
            Spacer(Modifier.width(4.dp))
            N64MarqueePlaque(
                title = "VIP STAMP KIOSK",
                subtitle = "${state.meta.mallStamps} MALL STAMPS READY TO SPEND",
                accentColor = CollectibleTokenGold,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(ArcadeCatalog.vipPerks, key = { it.id }) { perk ->
                val isOwned = perk.id in unlocked
                val canAfford = state.meta.mallStamps >= perk.stampCost
                N64BeveledPanel(borderColor = if (isOwned) JiggyVictoryGreen else CollectibleTokenGold) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        N64RelicCharmBadge(
                            primaryColor = if (isOwned) JiggyVictoryGreen else TikiJungleOrange,
                            discovered = true,
                            eyeScale = state.tuning.googlyEyeScale,
                            sizeDp = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(perk.name, style = MaterialTheme.typography.titleLarge, color = CollectibleTokenGold)
                            Text(perk.desc, style = MaterialTheme.typography.bodyMedium, color = WarmPaperCream.copy(alpha = 0.88f))
                        }
                        Spacer(Modifier.width(10.dp))
                        if (isOwned) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Unlocked", tint = JiggyVictoryGreen, modifier = Modifier.size(32.dp))
                        } else {
                            N64ArcadeButton(
                                onClick = { onUnlockPerk(perk.id, perk.stampCost) },
                                enabled = canAfford,
                                containerColor = CollectibleTokenGold,
                                contentColor = N64NightIndigo,
                                sfxStyle = MenuSfxStyle.SHOP_BELL,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .width(110.dp)
                                    .testTag("unlock_perk_${perk.id}")
                            ) {
                                Text("${perk.stampCost} STMP", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompendiumAndHallScreen(
    state: TokenSpireUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        N64SoundEngine.playMenuCancel()
        onBack()
    }
    val discovered = state.discoveredRelicSet

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF141848), N64NightIndigo)))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    N64SoundEngine.playMenuCancel()
                    onBack()
                },
                modifier = Modifier.testTag("compendium_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back_lobby), tint = KazooElectricCyan)
            }
            Spacer(Modifier.width(4.dp))
            N64MarqueePlaque(
                title = "HALL OF FAME & PINS",
                subtitle = "BEST ENDLESS ZONE: ${state.meta.bestEndlessZone} • PINS: ${discovered.size}/${ArcadeCatalog.relics.size}",
                accentColor = KazooElectricCyan,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    text = "TOP MALL RUN RECEIPTS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CollectibleTokenGold
                )
            }
            if (state.topRuns.isEmpty()) {
                item {
                    N64BeveledPanel(borderColor = N64ShelfViolet) {
                        Text(
                            text = "No completed runs yet! Step onto the bottom of Neon Carpet Plaza and rattle some 3D arcade cabinets!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmPaperCream.copy(alpha = 0.85f)
                        )
                    }
                }
            } else {
                items(state.topRuns, key = { it.id }) { run ->
                    N64BeveledPanel(borderColor = if (run.victory) JiggyVictoryGreen else MascotBerryMagenta) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${if (run.victory) "VICTORY" else "GAME OVER"} • Zone ${run.zoneReached} (Asc ${run.ascensionLevel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (run.victory) JiggyVictoryGreen else MascotBerryMagenta
                                )
                                Text(
                                    text = "${run.summaryNote} • ${run.relicCount} Relics",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmPaperCream.copy(alpha = 0.82f)
                                )
                            }
                            Text(
                                text = "${run.finalScore} PTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = CollectibleTokenGold
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ENAMEL LANYARD RELIC COMPENDIUM",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MascotBerryMagenta
                )
            }

            items(ArcadeCatalog.relics, key = { it.id }) { relic ->
                val seen = relic.id in discovered
                N64BeveledPanel(borderColor = if (seen) KazooElectricCyan else N64ShelfViolet) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        N64RelicCharmBadge(
                            primaryColor = if (seen) MascotBerryMagenta else N64ShelfViolet,
                            discovered = seen,
                            eyeScale = state.tuning.googlyEyeScale,
                            sizeDp = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (seen) "${relic.name} (${relic.rarity.label})" else "??? Undiscovered Mall Charm",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (seen) CollectibleTokenGold else WarmPaperCream
                            )
                            Text(
                                text = if (seen) relic.desc else "Buy from Ka-Ching's register or defeat a 3D Mascot Boss to unlock!",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmPaperCream.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VillainGloatScreen(
    gloat: TokenSpireScreen.VillainGloatGameOver,
    eyeScale: Float,
    onReturnLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        N64SoundEngine.playMenuCancel()
        onReturnLobby()
    }
    val previewWitch = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_glitchelda_intercom_1798726958407)
    } else null

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF28071E), N64NightIndigo)))
            .padding(20.dp)
    ) {
        N64MarqueePlaque(
            title = "OUT OF QUARTERS!",
            subtitle = "MADAM GLITCHELDA CLAIMS THE ARCADE!",
            accentColor = ChompingBombRed
        )
        Spacer(Modifier.height(12.dp))
        AsyncImage(
            model = R.drawable.img_glitchelda_intercom_1798726958407,
            contentDescription = stringResource(R.string.cd_glitchelda_portrait),
            placeholder = previewWitch,
            error = previewWitch,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(22.dp))
                .border(3.dp, WitchGlitchLime, RoundedCornerShape(22.dp))
        )
        Spacer(Modifier.height(12.dp))
        N64DialogueBanner(
            speakerName = "Madam Glitchelda",
            speaker = VoiceSpeaker.GLITCHELDA,
            line = gloat.gloatRhyme,
            accentColor = WitchGlitchLime,
            eyeScale = eyeScale
        )
        Spacer(Modifier.height(12.dp))
        Surface(
            color = N64ShelfViolet,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(2.dp, CollectibleTokenGold)
        ) {
            Text(
                text = "FINAL SCORE: ${gloat.finalScore}  •  ZONE ${gloat.zoneReached}  •  +${gloat.stampsEarned} VIP STAMPS",
                style = MaterialTheme.typography.labelLarge,
                color = CollectibleTokenGold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        N64ArcadeButton(
            onClick = onReturnLobby,
            containerColor = MascotBerryMagenta,
            contentColor = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("gloat_return_lobby_btn")
        ) {
            Text("BACK TO MALL ENTRANCE", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
fun Zone3VictoryChoiceScreen(
    victory: TokenSpireScreen.Zone3VictoryChoice,
    eyeScale: Float,
    onEnterEndless: () -> Unit,
    onClaimReceipt: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF142848), N64NightIndigo)))
    ) {
        N64VictoryConfettiCanvas()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            N64MarqueePlaque(
                title = "ASTRO-DOME CLEARED!!",
                subtitle = "+${victory.stampsEarned} VIP STAMPS • NEXT ASCENSION UNLOCKED!",
                accentColor = CollectibleTokenGold
            )
            Spacer(Modifier.height(14.dp))
            N64DialogueBanner(
                speakerName = "Clink (Ecstatic Pouch)",
                speaker = VoiceSpeaker.CLINK,
                line = "WAH-HOO!! Madam Glitchelda's Mecha-CRT blew a fuse! Wanna claim your golden victory receipt or ride the Endless Escalator into Zone 4+?",
                accentColor = JiggyVictoryGreen,
                eyeScale = eyeScale
            )
            Spacer(Modifier.height(18.dp))
            N64ArcadeButton(
                onClick = onEnterEndless,
                containerColor = KazooElectricCyan,
                contentColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("enter_endless_btn")
            ) {
                Text("RIDE ENDLESS ESCALATOR (ZONE 4+)", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(12.dp))
            N64ArcadeButton(
                onClick = onClaimReceipt,
                containerColor = CollectibleTokenGold,
                contentColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("claim_victory_btn")
            ) {
                Text("CLAIM VICTORY RECEIPT (${victory.finalScore} PTS)", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
