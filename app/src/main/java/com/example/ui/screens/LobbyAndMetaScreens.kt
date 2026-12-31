package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.components.N64CharacterPortrait
import com.example.ui.components.N64DialogueBanner
import com.example.ui.components.N64MarqueePlaque
import com.example.ui.components.N64RelicCharmBadge
import com.example.ui.components.N64VictoryConfettiCanvas
import com.example.ui.components.RarewareStorybookBackdrop
import com.example.ui.theme.BanjoCobalt
import com.example.ui.theme.CarnivalCream
import com.example.ui.theme.CartoonInkOutline
import com.example.ui.theme.CarvedHoneyOak
import com.example.ui.theme.ChompingBombRed
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.KazooieCrimson
import com.example.ui.theme.MascotBerryMagenta
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.N64ShelfViolet
import com.example.ui.theme.SpiralEmerald
import com.example.ui.theme.StorybookMahogany
import com.example.ui.theme.TavernAmber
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
    var npcGreetingIndex by remember { mutableIntStateOf(0) }
    val friendlyNpc = ArcadeCatalog.friendlyNpcCheers[npcGreetingIndex % ArcadeCatalog.friendlyNpcCheers.size]

    RarewareStorybookBackdrop(
        topColor = Color(0xFF4F2B1A),
        midColor = StorybookMahogany,
        bottomColor = Color(0xFF1A0D09),
        accentColor = CollectibleTokenGold,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
            ) {
                // TALL IMMERSIVE LIVE 3D RAREWARE ATRIUM HERO STAGE!
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(286.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(CartoonInkOutline)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(3.dp, CollectibleTokenGold, RoundedCornerShape(22.dp))
                    ) {
                        N64GlViewport(
                            modifier = Modifier.fillMaxSize(),
                            fallbackColor = Color(0xFF4D89C9)
                        ) { ctx, t, aspect ->
                            N64SceneRenderers.renderLobbyShowcase(ctx, t, aspect, state.tuning.googlyEyeScale)
                        }

                        // Top-left interactive Friendly NPC Peek Badge!
                        Surface(
                            color = CarvedHoneyOak.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(2.dp, CollectibleTokenGold),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clickable {
                                    N64SoundEngine.playVoiceGrunt(friendlyNpc.speaker, npcGreetingIndex)
                                    npcGreetingIndex = (npcGreetingIndex + 1) % ArcadeCatalog.friendlyNpcCheers.size
                                }
                                .testTag("lobby_npc_peek_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 3.dp, bottom = 3.dp)
                            ) {
                                N64CharacterPortrait(
                                    speaker = friendlyNpc.speaker,
                                    isTalking = false,
                                    eyeScale = state.tuning.googlyEyeScale,
                                    sizeDp = 30.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${friendlyNpc.npcName} • TAP!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CollectibleTokenGold
                                )
                            }
                        }

                        // Top-right 20-Game Roster Pill
                        Surface(
                            color = KazooieCrimson.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.5.dp, CollectibleTokenGold),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "20 GAMES • 3D PHYSICS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CarnivalCream,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        // Warm bottom scrim for marquee contrast
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, StorybookMahogany.copy(alpha = 0.90f))
                                    )
                                )
                        )

                        N64MarqueePlaque(
                            title = "TOKEN SPIRE 64",
                            subtitle = "RAREWARE STORYBOOK 3D MALL ROGUELITE",
                            accentColor = CollectibleTokenGold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }
                }

                // Interactive Friendly Cast + Clink Dialogue Banner!
                item {
                    N64DialogueBanner(
                        speakerName = if (npcGreetingIndex == 0) "Clink (Your Token Pouch)" else "${friendlyNpc.npcName} (${friendlyNpc.roleTag})",
                        speaker = if (npcGreetingIndex == 0) VoiceSpeaker.CLINK else friendlyNpc.speaker,
                        line = if (npcGreetingIndex == 0) {
                            "Wah-hoo! 20 3D arcade cabinets, upgraded Rareware visuals, full ramp physics, and friendly mall pals waiting on the boardwalk! Let's climb to the Boss Throne!"
                        } else friendlyNpc.mapQuip,
                        accentColor = if (npcGreetingIndex == 0) CollectibleTokenGold else TavernAmber,
                        eyeScale = state.tuning.googlyEyeScale,
                        onDismiss = {
                            npcGreetingIndex = (npcGreetingIndex + 1) % (ArcadeCatalog.friendlyNpcCheers.size + 1)
                        }
                    )
                }

                if (state.activeRun != null) {
                    item {
                        val run = state.activeRun
                        N64ArcadeButton(
                            onClick = onResumeRun,
                            containerColor = SpiralEmerald,
                            contentColor = CartoonInkOutline,
                            borderColor = CollectibleTokenGold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resume_run_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "RESUME RUN • ZONE ${run.zone} • ${run.quarters}Q • ${run.tickets} TIX",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                }

                item {
                    N64ArcadeButton(
                        onClick = onStartNewRun,
                        containerColor = KazooieCrimson,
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

                if (state.meta.maxUnlockedAscension > 0) {
                    item {
                        N64BeveledPanel(borderColor = KazooieCrimson, tiltDegrees = -0.35f) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ASCENSION HEAT DIAL: TIER ${state.selectedAscension}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CollectibleTokenGold
                                    )
                                    Text(
                                        text = if (state.selectedAscension == 0) "Cozy Storybook Mall Chill"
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

                // 2-Column Chunky Storybook Meta Cards!
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        N64ArcadeButton(
                            onClick = onOpenVipKiosk,
                            containerColor = Color(0xFF7B441D),
                            contentColor = CollectibleTokenGold,
                            borderColor = CollectibleTokenGold,
                            sfxStyle = MenuSfxStyle.MOVE,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vip_kiosk_button")
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = CollectibleTokenGold)
                            Spacer(Modifier.width(6.dp))
                            Text("VIP STAMPS (${state.meta.mallStamps})", style = MaterialTheme.typography.titleSmall)
                        }
                        N64ArcadeButton(
                            onClick = onOpenCompendium,
                            containerColor = Color(0xFF1A5B85),
                            contentColor = CarnivalCream,
                            borderColor = BanjoCobalt,
                            sfxStyle = MenuSfxStyle.MOVE,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("compendium_button")
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CollectibleTokenGold)
                            Spacer(Modifier.width(6.dp))
                            Text("HALL & PINS", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                item {
                    N64BeveledPanel(borderColor = BanjoCobalt.copy(alpha = 0.78f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show Debug & Tuning Studio Wrench",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmPaperCream
                                )
                                Text(
                                    text = "Tune all 20 games & 3D visuals live + export .txt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmPaperCream.copy(alpha = 0.80f)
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

    RarewareStorybookBackdrop(
        topColor = Color(0xFF5A3318),
        midColor = StorybookMahogany,
        accentColor = CollectibleTokenGold,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp)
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
                    title = "VIP HONEYCOMB KIOSK",
                    subtitle = "${state.meta.mallStamps} GOLDEN STAMPS READY TO REDEEM",
                    accentColor = CollectibleTokenGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            N64DialogueBanner(
                speakerName = "Mimi the Plushie Owl",
                speaker = VoiceSpeaker.MIMI_OWL,
                line = "Hoo-hoo! Trade your hard-earned VIP Stamps for permanent upgrades that carry into every single Mall Run!",
                accentColor = CollectibleTokenGold,
                eyeScale = state.tuning.googlyEyeScale
            )

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(ArcadeCatalog.vipPerks, key = { it.id }) { perk ->
                    val isOwned = perk.id in unlocked
                    val canAfford = state.meta.mallStamps >= perk.stampCost
                    N64BeveledPanel(
                        borderColor = if (isOwned) SpiralEmerald else CollectibleTokenGold,
                        shimmer = isOwned
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            N64RelicCharmBadge(
                                primaryColor = if (isOwned) SpiralEmerald else TavernAmber,
                                discovered = true,
                                eyeScale = state.tuning.googlyEyeScale,
                                sizeDp = 48.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(perk.name, style = MaterialTheme.typography.titleLarge, color = CollectibleTokenGold)
                                Text(perk.desc, style = MaterialTheme.typography.bodyMedium, color = WarmPaperCream.copy(alpha = 0.90f))
                            }
                            Spacer(Modifier.width(10.dp))
                            if (isOwned) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Unlocked", tint = SpiralEmerald, modifier = Modifier.size(34.dp))
                            } else {
                                N64ArcadeButton(
                                    onClick = { onUnlockPerk(perk.id, perk.stampCost) },
                                    enabled = canAfford,
                                    containerColor = CollectibleTokenGold,
                                    contentColor = CartoonInkOutline,
                                    sfxStyle = MenuSfxStyle.SHOP_BELL,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .width(112.dp)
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

    RarewareStorybookBackdrop(
        topColor = Color(0xFF1F4263),
        midColor = StorybookMahogany,
        accentColor = BanjoCobalt,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        N64SoundEngine.playMenuCancel()
                        onBack()
                    },
                    modifier = Modifier.testTag("compendium_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back_lobby), tint = BanjoCobalt)
                }
                Spacer(Modifier.width(4.dp))
                N64MarqueePlaque(
                    title = "HALL OF FAME & PINS",
                    subtitle = "BEST ENDLESS ZONE: ${state.meta.bestEndlessZone} • PINS: ${discovered.size}/${ArcadeCatalog.relics.size}",
                    accentColor = BanjoCobalt,
                    modifier = Modifier.weight(1f)
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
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
                                text = "No completed runs yet! Step onto Neon Carpet Plaza and conquer all 20 3D arcade cabinets!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmPaperCream.copy(alpha = 0.88f)
                            )
                        }
                    }
                } else {
                    items(state.topRuns, key = { it.id }) { run ->
                        N64BeveledPanel(borderColor = if (run.victory) SpiralEmerald else KazooieCrimson) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (run.victory) "VICTORY" else "GAME OVER"} • Zone ${run.zoneReached} (Asc ${run.ascensionLevel})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (run.victory) SpiralEmerald else KazooieCrimson
                                    )
                                    Text(
                                        text = "${run.summaryNote} • ${run.relicCount} Relics",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmPaperCream.copy(alpha = 0.84f)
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
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "ENAMEL LANYARD RELIC COMPENDIUM",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CollectibleTokenGold
                    )
                }

                items(ArcadeCatalog.relics, key = { it.id }) { relic ->
                    val seen = relic.id in discovered
                    N64BeveledPanel(borderColor = if (seen) BanjoCobalt else N64ShelfViolet) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            N64RelicCharmBadge(
                                primaryColor = if (seen) KazooieCrimson else N64ShelfViolet,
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
                                    text = if (seen) relic.desc else "Buy from Ka-Ching's prize tent or defeat a 3D Boss to unlock!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmPaperCream.copy(alpha = 0.82f)
                                )
                            }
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

    RarewareStorybookBackdrop(
        topColor = Color(0xFF47121A),
        midColor = StorybookMahogany,
        accentColor = ChompingBombRed,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            N64MarqueePlaque(
                title = "OUT OF QUARTERS!",
                subtitle = "MADAM GLITCHELDA CLAIMS THE ARCADE!",
                accentColor = ChompingBombRed
            )
            Spacer(Modifier.height(10.dp))
            AsyncImage(
                model = R.drawable.img_glitchelda_intercom_1798726958407,
                contentDescription = stringResource(R.string.cd_glitchelda_portrait),
                placeholder = previewWitch,
                error = previewWitch,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(3.dp, WitchGlitchLime, RoundedCornerShape(22.dp))
            )
            Spacer(Modifier.height(10.dp))
            N64DialogueBanner(
                speakerName = "Madam Glitchelda",
                speaker = VoiceSpeaker.GLITCHELDA,
                line = gloat.gloatRhyme,
                accentColor = WitchGlitchLime,
                eyeScale = eyeScale
            )
            Spacer(Modifier.height(10.dp))
            N64BeveledPanel(borderColor = CollectibleTokenGold) {
                Text(
                    text = "FINAL SCORE: ${gloat.finalScore}  •  ZONE ${gloat.zoneReached}  •  +${gloat.stampsEarned} VIP STAMPS",
                    style = MaterialTheme.typography.labelLarge,
                    color = CollectibleTokenGold
                )
            }
            Spacer(Modifier.height(14.dp))
            N64ArcadeButton(
                onClick = onReturnLobby,
                containerColor = KazooieCrimson,
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gloat_return_lobby_btn")
            ) {
                Text("BACK TO MALL ENTRANCE", style = MaterialTheme.typography.headlineSmall)
            }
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
    RarewareStorybookBackdrop(
        topColor = Color(0xFF1F4E75),
        midColor = StorybookMahogany,
        accentColor = CollectibleTokenGold,
        modifier = modifier
    ) {
        N64VictoryConfettiCanvas()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            N64MarqueePlaque(
                title = "ASTRO-DOME CLEARED!!",
                subtitle = "+${victory.stampsEarned} VIP STAMPS • NEXT ASCENSION UNLOCKED!",
                accentColor = CollectibleTokenGold
            )
            Spacer(Modifier.height(12.dp))
            N64DialogueBanner(
                speakerName = "Clink (Ecstatic Pouch)",
                speaker = VoiceSpeaker.CLINK,
                line = "WAH-HOO!! Madam Glitchelda's Mecha-CRT blew a fuse! Wanna claim your golden victory receipt or ride the Endless Escalator into Zone 4+?",
                accentColor = JiggyVictoryGreen,
                eyeScale = eyeScale
            )
            Spacer(Modifier.height(16.dp))
            N64ArcadeButton(
                onClick = onEnterEndless,
                containerColor = KazooElectricCyan,
                contentColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enter_endless_btn")
            ) {
                Text("RIDE ENDLESS ESCALATOR (ZONE 4+)", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(10.dp))
            N64ArcadeButton(
                onClick = onClaimReceipt,
                containerColor = CollectibleTokenGold,
                contentColor = N64NightIndigo,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claim_victory_btn")
            ) {
                Text("CLAIM VICTORY RECEIPT (${victory.finalScore} PTS)", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
