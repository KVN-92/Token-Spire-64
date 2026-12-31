package com.example.ui.debug

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.N64SoundEngine
import com.example.model.ArcadeCatalog
import com.example.model.ArcadeGameType
import com.example.model.BossMascotType
import com.example.model.EliteMutator
import com.example.model.EliteWarden
import com.example.model.GameTuningConfig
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
import com.example.viewmodel.TokenSpireUiState
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen On-The-Fly Live Debug & AI Studio Tuning Export Studio.
 * Accessible via the top-bar Wrench icon on every screen (auto-pausing active games).
 */
@Composable
fun DebugTuningDialog(
    state: TokenSpireUiState,
    onUpdateTuning: ((GameTuningConfig) -> GameTuningConfig) -> Unit,
    onResetAll: () -> Unit,
    onLaunchCabinet: (ArcadeGameType, Int, EliteMutator) -> Unit,
    onLaunchElite: (ArcadeGameType, EliteWarden, Int, EliteMutator) -> Unit,
    onLaunchBoss: (BossMascotType, Int) -> Unit,
    onAdjustResources: (tickets: Int, quarters: Int, stamps: Int) -> Unit,
    onToggleRelic: (String, Boolean) -> Unit,
    onGrantConsumable: (String) -> Unit,
    onInstantClearNode: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val t = state.tuning
    val exportReport = remember(t) { t.buildAiStudioExportReport() }

    // Zero-permission SAF .txt file saver (100% Google Play Creator Program compliant!)
    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportReport.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Saved AI Studio Tuning .txt!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = N64NightIndigo,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(3.dp, KazooElectricCyan),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(N64CabinetPlum)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(
                            text = "LIVE DEBUG & AI STUDIO TUNER",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CollectibleTokenGold
                        )
                        Text(
                            text = "Tweaks apply live & auto-save locally across restarts",
                            style = MaterialTheme.typography.labelSmall,
                            color = KazooElectricCyan
                        )
                    }
                    IconButton(
                        onClick = {
                            N64SoundEngine.playMenuCancel()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("close_debug_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Debug Menu", tint = WarmPaperCream)
                    }
                }

                val tabs = listOf("Games & Boss", "Econ & N64", "Sandbox", "Export .txt")
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = N64CabinetPlum,
                    contentColor = CollectibleTokenGold
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = {
                                N64SoundEngine.playMenuMove()
                                selectedTab = idx
                            },
                            text = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("debug_tab_$idx")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> GamesAndBossBalanceTab(t, onUpdateTuning, modifier = Modifier.weight(1f))
                    1 -> EconomyAndVisualsTab(t, onUpdateTuning, modifier = Modifier.weight(1f))
                    2 -> SandboxAndCheatsTab(
                        state = state,
                        onUpdateTuning = onUpdateTuning,
                        onLaunchCabinet = onLaunchCabinet,
                        onLaunchElite = onLaunchElite,
                        onLaunchBoss = onLaunchBoss,
                        onAdjustResources = onAdjustResources,
                        onToggleRelic = onToggleRelic,
                        onGrantConsumable = onGrantConsumable,
                        onInstantClearNode = onInstantClearNode,
                        modifier = Modifier.weight(1f)
                    )
                    3 -> AiStudioExportTab(
                        report = exportReport,
                        onSaveTxtFile = { saveTxtLauncher.launch("token_spire_tuning.txt") },
                        onCopyClipboard = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Token Spire Tuning", exportReport))
                            Toast.makeText(context, "Copied AI Studio Tuning Spec!", Toast.LENGTH_SHORT).show()
                        },
                        onShareTxt = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Token Spire AI Studio Tuning Spec")
                                putExtra(Intent.EXTRA_TEXT, exportReport)
                            }
                            context.startActivity(Intent.createChooser(send, "Share Tuning Spec"))
                        },
                        onResetAll = onResetAll,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GamesAndBossBalanceTab(
    t: GameTuningConfig,
    onUpdate: ((GameTuningConfig) -> GameTuningConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        item {
            SectionCard("1. Chomp-Brick Breaker", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.BRICK_BREAKER) } }) {
                IntSlider("Target Score", t.brickTargetScore, 200..3000) { v -> onUpdate { it.copy(brickTargetScore = v) } }
                FloatSlider("Round Seconds", t.brickRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(brickRoundSeconds = v) } }
                IntSlider("Starting Balls", t.brickStartingBalls, 1..10) { v -> onUpdate { it.copy(brickStartingBalls = v) } }
                FloatSlider("Ball Speed", t.brickBallSpeed, 0.4f..2.2f) { v -> onUpdate { it.copy(brickBallSpeed = v) } }
                FloatSlider("Base Paddle Width", t.brickPaddleWidth, 0.12f..0.48f) { v -> onUpdate { it.copy(brickPaddleWidth = v) } }
                FloatSlider("TNT Blast Radius", t.brickTntRadius, 0.4f..2.2f) { v -> onUpdate { it.copy(brickTntRadius = v) } }
                FloatSlider("Piñata Spawn Chance", t.brickPinataChance, 0f..0.6f) { v -> onUpdate { it.copy(brickPinataChance = v) } }
                FloatSlider("Golden Ticket Drop", t.brickTicketDropChance, 0f..0.8f) { v -> onUpdate { it.copy(brickTicketDropChance = v) } }
            }
        }
        item {
            SectionCard("2. Whack-a-Gremlin Grid", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.WHACK_A_BOT) } }) {
                IntSlider("Target Score", t.whackTargetScore, 200..3000) { v -> onUpdate { it.copy(whackTargetScore = v) } }
                FloatSlider("Round Seconds", t.whackRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(whackRoundSeconds = v) } }
                FloatSlider("Pop-Up Duration", t.whackPopupDuration, 0.5f..2.6f) { v -> onUpdate { it.copy(whackPopupDuration = v) } }
                FloatSlider("Spawn Interval", t.whackSpawnInterval, 0.2f..1.4f) { v -> onUpdate { it.copy(whackSpawnInterval = v) } }
                FloatSlider("Bomb Ratio", t.whackBombRatio, 0f..0.5f) { v -> onUpdate { it.copy(whackBombRatio = v) } }
                FloatSlider("Hard-Hat Ratio", t.whackArmoredRatio, 0f..0.6f) { v -> onUpdate { it.copy(whackArmoredRatio = v) } }
                FloatSlider("Combo Decay Speed", t.whackComboDecayRate, 0.3f..2.2f) { v -> onUpdate { it.copy(whackComboDecayRate = v) } }
            }
        }
        item {
            SectionCard("3. Bug-UFO Blaster", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.SPACE_INVADER) } }) {
                IntSlider("Target Score", t.spaceTargetScore, 200..3000) { v -> onUpdate { it.copy(spaceTargetScore = v) } }
                FloatSlider("Round Seconds", t.spaceRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(spaceRoundSeconds = v) } }
                FloatSlider("UFO March Speed", t.spaceAlienSpeed, 0.4f..2.4f) { v -> onUpdate { it.copy(spaceAlienSpeed = v) } }
                FloatSlider("Auto-Fire Rate", t.spaceAutoFireRate, 0.4f..2.5f) { v -> onUpdate { it.copy(spaceAutoFireRate = v) } }
                FloatSlider("Mega Blast Charge", t.spaceSpecialChargeRate, 0.4f..3.0f) { v -> onUpdate { it.copy(spaceSpecialChargeRate = v) } }
                FloatSlider("Enemy Return Fire", t.spaceEnemyFireRate, 0.2f..2.5f) { v -> onUpdate { it.copy(spaceEnemyFireRate = v) } }
            }
        }
        item {
            SectionCard("4. Chatter-Mouth Skee Roll", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.SKEE_BALL) } }) {
                IntSlider("Target Score", t.skeeTargetScore, 200..3000) { v -> onUpdate { it.copy(skeeTargetScore = v) } }
                IntSlider("Starting Balls", t.skeeBallCount, 3..15) { v -> onUpdate { it.copy(skeeBallCount = v) } }
                FloatSlider("Swipe Power Scale", t.skeeSwipePowerScale, 0.5f..2.0f) { v -> onUpdate { it.copy(skeeSwipePowerScale = v) } }
                FloatSlider("Curve Spin Scale", t.skeeSpinCurveScale, 0.2f..2.4f) { v -> onUpdate { it.copy(skeeSpinCurveScale = v) } }
                FloatSlider("Mouth Ring Size", t.skeeRingRadiusScale, 0.6f..1.8f) { v -> onUpdate { it.copy(skeeRingRadiusScale = v) } }
            }
        }
        item {
            SectionCard("5. Grabby-Plush Crane", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.CLAW_MACHINE) } }) {
                IntSlider("Target Score", t.clawTargetScore, 200..3000) { v -> onUpdate { it.copy(clawTargetScore = v) } }
                FloatSlider("Round Seconds", t.clawRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(clawRoundSeconds = v) } }
                FloatSlider("Pendulum Sway", t.clawSwayAmplitude, 0f..2.2f) { v -> onUpdate { it.copy(clawSwayAmplitude = v) } }
                FloatSlider("Base Grip Strength", t.clawBaseGripStrength, 0.35f..0.99f) { v -> onUpdate { it.copy(clawBaseGripStrength = v) } }
                FloatSlider("Drop/Retract Speed", t.clawDropSpeed, 0.5f..2.4f) { v -> onUpdate { it.copy(clawDropSpeed = v) } }
            }
        }
        item {
            SectionCard("6. Kazoo-Beat Tapper", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.RHYTHM_TAPPER) } }) {
                IntSlider("Target Score", t.rhythmTargetScore, 200..3000) { v -> onUpdate { it.copy(rhythmTargetScore = v) } }
                FloatSlider("Round Seconds", t.rhythmRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(rhythmRoundSeconds = v) } }
                FloatSlider("Gem Scroll Speed", t.rhythmNoteSpeed, 0.4f..2.2f) { v -> onUpdate { it.copy(rhythmNoteSpeed = v) } }
                FloatSlider("Beat Spawn BPM", t.rhythmSpawnBpm, 70f..190f) { v -> onUpdate { it.copy(rhythmSpawnBpm = v) } }
                FloatSlider("PERFECT Window", t.rhythmPerfectWindow, 0.04f..0.18f) { v -> onUpdate { it.copy(rhythmPerfectWindow = v) } }
                FloatSlider("GOOD Window", t.rhythmGoodWindow, 0.09f..0.28f) { v -> onUpdate { it.copy(rhythmGoodWindow = v) } }
            }
        }
        item {
            SectionCard("7. 3D Pinball Table (Classic)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.PINBALL_TABLE) } }) {
                IntSlider("Target Score", t.pinballTargetScore, 200..3000) { v -> onUpdate { it.copy(pinballTargetScore = v) } }
                FloatSlider("Round Seconds", t.pinballRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(pinballRoundSeconds = v) } }
                FloatSlider("Table Gravity", t.pinballGravityScale, 0.5f..2.0f) { v -> onUpdate { it.copy(pinballGravityScale = v) } }
                FloatSlider("Mushroom Bumper Bounce", t.pinballBumperBounce, 0.6f..2.0f) { v -> onUpdate { it.copy(pinballBumperBounce = v) } }
            }
        }
        item {
            SectionCard("8. 3D Shooting Gallery (Classic)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.SHOOTING_GALLERY) } }) {
                IntSlider("Target Score", t.galleryTargetScore, 200..3000) { v -> onUpdate { it.copy(galleryTargetScore = v) } }
                FloatSlider("Round Seconds", t.galleryRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(galleryRoundSeconds = v) } }
                FloatSlider("Duck Track Speed", t.galleryTrackSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(galleryTrackSpeed = v) } }
                FloatSlider("Armored Duck Ratio", t.galleryArmoredChance, 0f..0.7f) { v -> onUpdate { it.copy(galleryArmoredChance = v) } }
            }
        }
        item {
            SectionCard("9. 3D Neon Air Hockey (Classic)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.AIR_HOCKEY) } }) {
                IntSlider("Target Score", t.hockeyTargetScore, 200..3000) { v -> onUpdate { it.copy(hockeyTargetScore = v) } }
                FloatSlider("Round Seconds", t.hockeyRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(hockeyRoundSeconds = v) } }
                FloatSlider("Puck Speed", t.hockeyPuckSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(hockeyPuckSpeed = v) } }
                FloatSlider("AI Bot Skill", t.hockeyAiSkill, 0.4f..2.0f) { v -> onUpdate { it.copy(hockeyAiSkill = v) } }
            }
        }
        item {
            SectionCard("10. 3D Basketball Hoops (Classic)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.BASKETBALL_HOOPS) } }) {
                IntSlider("Target Score", t.hoopsTargetScore, 200..3000) { v -> onUpdate { it.copy(hoopsTargetScore = v) } }
                FloatSlider("Round Seconds", t.hoopsRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(hoopsRoundSeconds = v) } }
                FloatSlider("Moving Backboard Speed", t.hoopsBackboardSpeed, 0.3f..2.2f) { v -> onUpdate { it.copy(hoopsBackboardSpeed = v) } }
                FloatSlider("Rim Forgiveness Scale", t.hoopsRimRadiusScale, 0.6f..1.8f) { v -> onUpdate { it.copy(hoopsRimRadiusScale = v) } }
            }
        }
        item {
            SectionCard("11. 3D Tower Stacker (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.TOWER_STACKER) } }) {
                IntSlider("Target Score", t.stackerTargetScore, 200..3000) { v -> onUpdate { it.copy(stackerTargetScore = v) } }
                FloatSlider("Round Seconds", t.stackerRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(stackerRoundSeconds = v) } }
                FloatSlider("Block Slide Speed", t.stackerSlideSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(stackerSlideSpeed = v) } }
            }
        }
        item {
            SectionCard("12. 3D Cyclone Stopper (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.CYCLONE_STOPPER) } }) {
                IntSlider("Target Score", t.cycloneTargetScore, 200..3000) { v -> onUpdate { it.copy(cycloneTargetScore = v) } }
                FloatSlider("Round Seconds", t.cycloneRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(cycloneRoundSeconds = v) } }
                FloatSlider("LED Ring Spin Speed", t.cycloneSpinSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(cycloneSpinSpeed = v) } }
            }
        }
        item {
            SectionCard("13. 3D Coin Pusher (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.COIN_PUSHER) } }) {
                IntSlider("Target Score", t.pusherTargetScore, 200..3000) { v -> onUpdate { it.copy(pusherTargetScore = v) } }
                FloatSlider("Round Seconds", t.pusherRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(pusherRoundSeconds = v) } }
                FloatSlider("Pusher Shelf Speed", t.pusherShelfSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(pusherShelfSpeed = v) } }
            }
        }
        item {
            SectionCard("14. Crossy-Hopper 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.ARCADE_HOPPER) } }) {
                IntSlider("Target Score", t.hopperTargetScore, 200..3000) { v -> onUpdate { it.copy(hopperTargetScore = v) } }
                FloatSlider("Round Seconds", t.hopperRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(hopperRoundSeconds = v) } }
                FloatSlider("Traffic & Log Speed", t.hopperTrafficSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(hopperTrafficSpeed = v) } }
            }
        }
        item {
            SectionCard("15. Juicy Fruit-Slice 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.FRUIT_SLICE) } }) {
                IntSlider("Target Score", t.fruitTargetScore, 200..3000) { v -> onUpdate { it.copy(fruitTargetScore = v) } }
                FloatSlider("Round Seconds", t.fruitRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(fruitRoundSeconds = v) } }
                FloatSlider("Fruit Toss Rate", t.fruitTossRate, 0.5f..2.2f) { v -> onUpdate { it.copy(fruitTossRate = v) } }
            }
        }
        item {
            SectionCard("16. Peg-Drop Plinko 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.PLINKO_DROP) } }) {
                IntSlider("Target Score", t.plinkoTargetScore, 200..3000) { v -> onUpdate { it.copy(plinkoTargetScore = v) } }
                IntSlider("Starting Pucks", t.plinkoBallCount, 3..15) { v -> onUpdate { it.copy(plinkoBallCount = v) } }
                FloatSlider("Peg Bounciness", t.plinkoPegBounce, 0.5f..1.8f) { v -> onUpdate { it.copy(plinkoPegBounce = v) } }
            }
        }
        item {
            SectionCard("17. Carnival Ring-Toss 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.RING_TOSS) } }) {
                IntSlider("Target Score", t.ringTargetScore, 200..3000) { v -> onUpdate { it.copy(ringTargetScore = v) } }
                IntSlider("Starting Rings", t.ringCount, 4..16) { v -> onUpdate { it.copy(ringCount = v) } }
                FloatSlider("Gold Bottle Speed", t.ringPegSpeed, 0.4f..2.2f) { v -> onUpdate { it.copy(ringPegSpeed = v) } }
            }
        }
        item {
            SectionCard("18. Key-Master Vault 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.KEY_MASTER) } }) {
                IntSlider("Target Score", t.keyTargetScore, 200..3000) { v -> onUpdate { it.copy(keyTargetScore = v) } }
                FloatSlider("Round Seconds", t.keyRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(keyRoundSeconds = v) } }
                FloatSlider("Key Slide Speed", t.keySlideSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(keySlideSpeed = v) } }
            }
        }
        item {
            SectionCard("19. Reel-Em-In Fishing 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.ARCADE_FISHING) } }) {
                IntSlider("Target Score", t.fishingTargetScore, 200..3000) { v -> onUpdate { it.copy(fishingTargetScore = v) } }
                FloatSlider("Round Seconds", t.fishingRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(fishingRoundSeconds = v) } }
                FloatSlider("Fish Pull Strength", t.fishingPullStrength, 0.5f..2.2f) { v -> onUpdate { it.copy(fishingPullStrength = v) } }
            }
        }
        item {
            SectionCard("20. Laser-Vault Dodge 64 (Modern)", onReset = { onUpdate { it.resetCabinet(ArcadeGameType.LASER_DODGE) } }) {
                IntSlider("Target Score", t.laserTargetScore, 200..3000) { v -> onUpdate { it.copy(laserTargetScore = v) } }
                FloatSlider("Round Seconds", t.laserRoundSeconds, 15f..90f) { v -> onUpdate { it.copy(laserRoundSeconds = v) } }
                FloatSlider("Laser Sweep Speed", t.laserBeamSpeed, 0.5f..2.2f) { v -> onUpdate { it.copy(laserBeamSpeed = v) } }
            }
        }
        item {
            SectionCard("Mascot-Machine Bosses & Elite Wardens", onReset = { onUpdate { it.resetBosses() } }) {
                IntSlider("Phase HP Points", t.bossPhaseScoreBase, 250..2200) { v -> onUpdate { it.copy(bossPhaseScoreBase = v) } }
                FloatSlider("Boss Sabotage Cooldown (s)", t.bossSabotageInterval, 3f..18f) { v -> onUpdate { it.copy(bossSabotageInterval = v) } }
                FloatSlider("Elite Warden Sabotage (s)", t.eliteWardenSabotageInterval, 4f..20f) { v -> onUpdate { it.copy(eliteWardenSabotageInterval = v) } }
                FloatSlider("Hex Duration (s)", t.bossGlitchDuration, 0.8f..5.5f) { v -> onUpdate { it.copy(bossGlitchDuration = v) } }
                FloatSlider("Overdrive Speed Mult", t.bossOverdriveSpeedMult, 0.8f..2.0f) { v -> onUpdate { it.copy(bossOverdriveSpeedMult = v) } }
            }
        }
    }
}

@Composable
private fun EconomyAndVisualsTab(
    t: GameTuningConfig,
    onUpdate: ((GameTuningConfig) -> GameTuningConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        item {
            SectionCard("Global Speed & Ticket Economy", onReset = { onUpdate { it.resetEconomy() } }) {
                FloatSlider("Global Game Speed", t.globalGameSpeed, 0.35f..2.2f) { v -> onUpdate { it.copy(globalGameSpeed = v) } }
                IntSlider("Starting Quarters", t.startingQuarters, 1..12) { v -> onUpdate { it.copy(startingQuarters = v) } }
                IntSlider("Starting Tickets", t.startingTickets, 0..500) { v -> onUpdate { it.copy(startingTickets = v) } }
                IntSlider("Base Cabinet Payout", t.baseTicketReward, 15..200) { v -> onUpdate { it.copy(baseTicketReward = v) } }
                FloatSlider("Silver Tier Mult", t.silverMultiplier, 1.1f..2.5f) { v -> onUpdate { it.copy(silverMultiplier = v) } }
                FloatSlider("Gold Tier Mult", t.goldMultiplier, 1.2f..3.5f) { v -> onUpdate { it.copy(goldMultiplier = v) } }
                FloatSlider("Jackpot Tier Mult", t.jackpotMultiplier, 1.5f..5.0f) { v -> onUpdate { it.copy(jackpotMultiplier = v) } }
                IntSlider("Shop Relic Base Cost", t.shopRelicBaseCost, 20..250) { v -> onUpdate { it.copy(shopRelicBaseCost = v) } }
                IntSlider("Shop Gacha Cost", t.shopGachaCost, 15..200) { v -> onUpdate { it.copy(shopGachaCost = v) } }
                IntSlider("Shop Extra Quarter", t.shopQuarterCost, 15..200) { v -> onUpdate { it.copy(shopQuarterCost = v) } }
                IntSlider("Shop Reroll Base", t.shopRerollBaseCost, 5..120) { v -> onUpdate { it.copy(shopRerollBaseCost = v) } }
            }
        }
        item {
            SectionCard("N64 3D Graphics, CRT & Voice Grunts", onReset = { onUpdate { it.resetVisualsAndAudio() } }) {
                FloatSlider("Warm Atmospheric Fog", t.fogStrength, 0f..1.0f) { v -> onUpdate { it.copy(fogStrength = v) } }
                FloatSlider("Painted Texture Vibrancy", t.textureVibrancy, 0.2f..1.0f) { v -> onUpdate { it.copy(textureVibrancy = v) } }
                FloatSlider("3D Particle Intensity", t.particleIntensity, 0f..1.8f) { v -> onUpdate { it.copy(particleIntensity = v) } }
                FloatSlider("Impact Camera Shake", t.cameraShakeScale, 0f..2.0f) { v -> onUpdate { it.copy(cameraShakeScale = v) } }
                FloatSlider("Googly Eye Size Scale", t.googlyEyeScale, 0.5f..1.8f) { v -> onUpdate { it.copy(googlyEyeScale = v) } }
                FloatSlider("CRT Scanline Intensity", t.crtScanlineIntensity, 0f..0.55f) { v -> onUpdate { it.copy(crtScanlineIntensity = v) } }
                FloatSlider("CRT Curvature & Bloom", t.crtCurvatureGlow, 0f..1.2f) { v -> onUpdate { it.copy(crtCurvatureGlow = v) } }
                FloatSlider("Marimba/Synth Volume", t.musicVolume, 0f..1.0f) { v -> onUpdate { it.copy(musicVolume = v) } }
                FloatSlider("SFX & Grunts Volume", t.sfxVolume, 0f..1.0f) { v -> onUpdate { it.copy(sfxVolume = v) } }
                FloatSlider("NPC Voice Grunt Pitch", t.voicePitchScale, 0.55f..1.65f) { v -> onUpdate { it.copy(voicePitchScale = v) } }
            }
        }
    }
}

@Composable
private fun SandboxAndCheatsTab(
    state: TokenSpireUiState,
    onUpdateTuning: ((GameTuningConfig) -> GameTuningConfig) -> Unit,
    onLaunchCabinet: (ArcadeGameType, Int, EliteMutator) -> Unit,
    onLaunchElite: (ArcadeGameType, EliteWarden, Int, EliteMutator) -> Unit,
    onLaunchBoss: (BossMascotType, Int) -> Unit,
    onAdjustResources: (Int, Int, Int) -> Unit,
    onToggleRelic: (String, Boolean) -> Unit,
    onGrantConsumable: (String) -> Unit,
    onInstantClearNode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var testZone by remember { mutableIntStateOf(1) }
    var testMutator by remember { mutableStateOf(EliteMutator.NONE) }
    var testEliteGame by remember { mutableStateOf(ArcadeGameType.PINBALL_TABLE) }
    val t = state.tuning
    val ownedMap = state.activeRun?.relics?.associateBy { it.id }.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        item {
            SectionCard("Live Cheats & Debug Overlays") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("God Mode (Infinite Quarters/Shields)", color = WarmPaperCream)
                    Switch(checked = t.godMode, onCheckedChange = { v -> onUpdateTuning { it.copy(godMode = v) } })
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Show Canvas Hitbox Wireframes", color = WarmPaperCream)
                    Switch(checked = t.showHitboxes, onCheckedChange = { v -> onUpdateTuning { it.copy(showHitboxes = v) } })
                }
                Button(
                    onClick = {
                        N64SoundEngine.playMenuConfirm()
                        onInstantClearNode()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JiggyVictoryGreen, contentColor = N64NightIndigo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debug_instant_clear_btn")
                ) {
                    Text("INSTANT WIN / JACKPOT CURRENT CABINET OR BOSS!", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            SectionCard("Instant 20-Cabinet, Elite Warden & Boss Launcher") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { z ->
                        FilterChip(
                            selected = testZone == z,
                            onClick = {
                                N64SoundEngine.playMenuMove()
                                testZone = z
                            },
                            label = { Text("World $z") }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    EliteMutator.entries.forEach { m ->
                        FilterChip(
                            selected = testMutator == m,
                            onClick = {
                                N64SoundEngine.playMenuMove()
                                testMutator = m
                            },
                            label = { Text(m.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                ArcadeGameType.entries.forEach { game ->
                    Button(
                        onClick = {
                            N64SoundEngine.playMenuConfirm()
                            onLaunchCabinet(game, testZone, testMutator)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (game.isModernCabinet) KazooElectricCyan else MascotBerryMagenta,
                            contentColor = if (game.isModernCabinet) N64NightIndigo else WarmPaperCream
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .testTag("debug_launch_${game.name}")
                    ) {
                        Text(
                            text = "[${game.eraBadge}] ${game.title} (W$testZone)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ELITE WARDEN SANDBOX (PICK GAME):",
                    style = MaterialTheme.typography.labelMedium,
                    color = TikiJungleOrange
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ArcadeGameType.entries.forEach { g ->
                        FilterChip(
                            selected = testEliteGame == g,
                            onClick = {
                                N64SoundEngine.playMenuMove()
                                testEliteGame = g
                            },
                            label = { Text(g.shortCode, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                EliteWarden.entries.forEach { warden ->
                    OutlinedButton(
                        onClick = {
                            N64SoundEngine.playMenuConfirm()
                            onLaunchElite(testEliteGame, warden, testZone, testMutator)
                        },
                        border = BorderStroke(1.5.dp, TikiJungleOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .testTag("debug_launch_elite_${warden.name}")
                    ) {
                        Text(
                            text = "ELITE: ${warden.wardenName} (${testEliteGame.shortCode})",
                            color = TikiJungleOrange,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                BossMascotType.entries.forEach { boss ->
                    OutlinedButton(
                        onClick = {
                            N64SoundEngine.playMenuConfirm()
                            onLaunchBoss(boss, testZone)
                        },
                        border = BorderStroke(1.5.dp, ChompingBombRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .testTag("debug_launch_boss_${boss.name}")
                    ) {
                        Text("FIGHT BOSS: ${boss.bossName}", color = ChompingBombRed, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            SectionCard("Grant Tickets, Quarters & VIP Stamps") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { onAdjustResources(250, 0, 0) }, modifier = Modifier.weight(1f)) { Text("+250 Tix") }
                    Button(onClick = { onAdjustResources(0, 2, 0) }, modifier = Modifier.weight(1f)) { Text("+2 Quarters") }
                    Button(onClick = { onAdjustResources(0, 0, 5) }, modifier = Modifier.weight(1f)) { Text("+5 Stamps") }
                }
            }
        }

        if (state.activeRun != null) {
            item {
                Text("EQUIP / UPGRADE LANYARD RELICS LIVE:", style = MaterialTheme.typography.headlineSmall, color = CollectibleTokenGold)
            }
            items(ArcadeCatalog.relics, key = { it.id }) { relic ->
                val cur = ownedMap[relic.id]
                Surface(color = N64CabinetPlum, shape = RoundedCornerShape(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Text(
                            text = relic.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmPaperCream,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = cur != null && !cur.upgraded,
                            onClick = { onToggleRelic(relic.id, false) },
                            label = { Text("Base") }
                        )
                        Spacer(Modifier.width(6.dp))
                        FilterChip(
                            selected = cur?.upgraded == true,
                            onClick = { onToggleRelic(relic.id, true) },
                            label = { Text("Plus+") }
                        )
                    }
                }
            }
            item {
                SectionCard("Grant Pocket Consumables") {
                    ArcadeCatalog.consumables.forEach { c ->
                        OutlinedButton(
                            onClick = { onGrantConsumable(c.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Text("Grant: ${c.name}", color = KazooElectricCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStudioExportTab(
    report: String,
    onSaveTxtFile: () -> Unit,
    onCopyClipboard: () -> Unit,
    onShareTxt: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.padding(14.dp)
    ) {
        Button(
            onClick = onSaveTxtFile,
            colors = ButtonDefaults.buttonColors(containerColor = JiggyVictoryGreen, contentColor = N64NightIndigo),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_save_txt_btn")
        ) {
            Icon(Icons.Default.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("SAVE AI STUDIO TUNING .TXT FILE", style = MaterialTheme.typography.headlineSmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCopyClipboard,
                border = BorderStroke(1.5.dp, KazooElectricCyan),
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_copy_clipboard_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = KazooElectricCyan)
                Spacer(Modifier.width(6.dp))
                Text("COPY SPEC", color = KazooElectricCyan)
            }
            OutlinedButton(
                onClick = onShareTxt,
                border = BorderStroke(1.5.dp, CollectibleTokenGold),
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_share_txt_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = CollectibleTokenGold)
                Spacer(Modifier.width(6.dp))
                Text("SHARE .TXT", color = CollectibleTokenGold)
            }
        }

        Surface(
            color = N64CabinetPlum,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, N64ShelfViolet),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(contentPadding = PaddingValues(12.dp)) {
                item {
                    Text(
                        text = report,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmPaperCream
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onResetAll,
            border = BorderStroke(1.5.dp, ChompingBombRed),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reset_all_tuning_btn")
        ) {
            Text("RESET ALL SETTINGS TO FACTORY DEFAULTS", color = ChompingBombRed)
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    onReset: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        color = N64CabinetPlum,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, N64ShelfViolet),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = CollectibleTokenGold)
                if (onReset != null) {
                    TextButton(onClick = onReset) {
                        Text("Reset", color = KazooElectricCyan, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun FloatSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = WarmPaperCream)
            Text("%.2f".format(Locale.US, value), style = MaterialTheme.typography.labelMedium, color = KazooElectricCyan)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun IntSlider(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = WarmPaperCream)
            Text("$value", style = MaterialTheme.typography.labelMedium, color = CollectibleTokenGold)
        }
        Slider(
            value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}
