package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.audio.N64SoundEngine
import com.example.audio.VoiceSpeaker
import com.example.gl3d.N64GlViewport
import com.example.gl3d.N64SceneRenderers
import com.example.model.ActiveRunState
import com.example.model.ArcadeCatalog
import com.example.model.MallWorldTheme
import com.example.model.MapNode
import com.example.model.NodeType
import com.example.model.OwnedRelic
import com.example.ui.components.EyeMood
import com.example.ui.components.MenuSfxStyle
import com.example.ui.components.N64ArcadeButton
import com.example.ui.components.N64BeveledPanel
import com.example.ui.components.N64DialogueBanner
import com.example.ui.components.N64MarqueePlaque
import com.example.ui.components.drawGooglyEyes
import com.example.ui.components.drawSpinning3DToken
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
import com.example.viewmodel.TokenSpireUiState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MallMapScreen(
    state: TokenSpireUiState,
    run: ActiveRunState,
    isNodeReachable: (MapNode) -> Boolean,
    onSelectNode: (MapNode) -> Unit,
    onUseInstantConsumable: (String) -> Unit,
    onDismissIntercom: () -> Unit,
    onBackToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        N64SoundEngine.playMenuCancel()
        onBackToLobby()
    }
    val worldTheme = MallWorldTheme.forZone(run.zone)
    var inspectedRelic by remember { mutableStateOf<OwnedRelic?>(null) }

    val infinite = rememberInfiniteTransition(label = "token_spin")
    val spinPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "coin_spin"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        // First-Person POV Header: Clink's Token Pouch + Ticket Strip + Lanyard Pins + Consumables
        FirstPersonLanyardHud(
            run = run,
            spinPhase = spinPhase,
            eyeScale = state.tuning.googlyEyeScale,
            onInspectRelic = {
                N64SoundEngine.playMenuMove()
                inspectedRelic = it
            },
            onTapConsumable = onUseInstantConsumable
        )

        Spacer(Modifier.height(6.dp))

        // World Marquee Header
        N64MarqueePlaque(
            title = "WORLD ${run.zone}: ${worldTheme.title.uppercase()}",
            subtitle = "${worldTheme.subtitle}  •  CLIMB UP TO ${worldTheme.bossType.bossName.uppercase()}",
            accentColor = worldAccentColor(worldTheme),
            modifier = Modifier.fillMaxWidth()
        )

        if (state.showGlitcheldaIntercom) {
            Spacer(Modifier.height(6.dp))
            N64DialogueBanner(
                speakerName = "Madam Glitchelda (Mall Intercom)",
                speaker = VoiceSpeaker.GLITCHELDA,
                line = worldTheme.glitcheldaRhyme,
                accentColor = WitchGlitchLime,
                eyeScale = state.tuning.googlyEyeScale,
                onDismiss = onDismissIntercom
            )
        }

        Spacer(Modifier.height(6.dp))

        // Live 3D Perspective Mall Floor Diorama + Strictly Bottom-Up Climbing Pathway!
        BottomUp3DMallWalkway(
            run = run,
            worldTheme = worldTheme,
            eyeScale = state.tuning.googlyEyeScale,
            isNodeReachable = isNodeReachable,
            onSelectNode = { node ->
                N64SoundEngine.playMenuConfirm()
                onSelectNode(node)
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }

    inspectedRelic?.let { owned ->
        val def = ArcadeCatalog.relicById(owned.id)
        if (def != null) {
            AlertDialog(
                onDismissRequest = { inspectedRelic = null },
                containerColor = N64CabinetPlum,
                title = {
                    Text(
                        text = "${def.name}${if (owned.upgraded) "+" else ""}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CollectibleTokenGold
                    )
                },
                text = {
                    Text(
                        text = if (owned.upgraded) def.upgradedDesc else def.desc,
                        style = MaterialTheme.typography.bodyLarge,
                        color = WarmPaperCream
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        N64SoundEngine.playMenuConfirm()
                        inspectedRelic = null
                    }) {
                        Text("NICE!", style = MaterialTheme.typography.headlineSmall, color = KazooElectricCyan)
                    }
                }
            )
        }
    }
}

@Composable
private fun FirstPersonLanyardHud(
    run: ActiveRunState,
    spinPhase: Float,
    eyeScale: Float,
    onInspectRelic: (OwnedRelic) -> Unit,
    onTapConsumable: (String) -> Unit
) {
    N64BeveledPanel(
        borderColor = CollectibleTokenGold,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    drawSpinning3DToken(
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.44f,
                        spinPhase = spinPhase
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${run.quarters}/${run.maxQuarters} QUARTERS",
                    style = MaterialTheme.typography.labelLarge,
                    color = CollectibleTokenGold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.ConfirmationNumber,
                    contentDescription = "Tickets",
                    tint = MascotBerryMagenta,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${run.tickets} TIX",
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmPaperCream
                )
            }

            Text(
                text = if (run.endlessActive) "ENDLESS • ${run.totalScore} PTS"
                else if (run.ascensionLevel > 0) "ASC ${run.ascensionLevel} • ${run.totalScore}"
                else "${run.totalScore} PTS",
                style = MaterialTheme.typography.labelMedium,
                color = KazooElectricCyan
            )
        }

        if (run.relics.isNotEmpty() || run.consumables.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                run.relics.forEach { owned ->
                    val def = ArcadeCatalog.relicById(owned.id) ?: return@forEach
                    AssistChip(
                        onClick = { onInspectRelic(owned) },
                        label = {
                            Text(
                                text = "${def.name.take(14)}${if (owned.upgraded) "+" else ""}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                drawGooglyEyes(
                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                    eyeRadius = size.width * 0.24f,
                                    mood = EyeMood.HAPPY,
                                    eyeScale = eyeScale
                                )
                            }
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = N64ShelfViolet,
                            labelColor = WarmPaperCream
                        )
                    )
                }

                run.consumables.forEach { cId ->
                    val cDef = ArcadeCatalog.consumableById(cId) ?: return@forEach
                    AssistChip(
                        onClick = { onTapConsumable(cId) },
                        label = {
                            Text(
                                text = if (cId == "pizza_bite") "EAT: ${cDef.name}" else cDef.name.take(15),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MascotBerryMagenta.copy(alpha = 0.28f),
                            labelColor = CollectibleTokenGold
                        )
                    )
                }
            }
        }
    }
}

/**
 * Strictly Bottom-Up 3D Mall Diorama:
 * - Row 0 (Mall Entrance) sits at the BOTTOM and is immediately framed on open!
 * - Climbing forward smoothly animates the viewport & 3D OpenGL camera UPWARD toward Row 6 Boss!
 * - Includes a live "SNAP TO PATH" quick-return pill whenever the player scrolls away to scout.
 */
@Composable
private fun BottomUp3DMallWalkway(
    run: ActiveRunState,
    worldTheme: MallWorldTheme,
    eyeScale: Float,
    isNodeReachable: (MapNode) -> Boolean,
    onSelectNode: (MapNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val rowHeightDp = 122.dp
    val headerPadDp = 52.dp
    val footerPadDp = 64.dp
    val totalHeightDp = rowHeightDp * 7 + headerPadDp + footerPadDp
    val density = LocalDensity.current

    val reachableIds = remember(run.nodes, run.currentRow, run.currentNodeId) {
        run.nodes.filter { isNodeReachable(it) }.map { it.id }.toSet()
    }

    // Target scroll position that anchors Row 0 at the bottom and climbs upward as you progress!
    val targetRow = (run.currentRow + 1).coerceIn(0, 6)
    val preferredScrollPx = remember(scrollState.maxValue, targetRow, run.currentRow) {
        if (scrollState.maxValue <= 0) 0
        else if (run.currentRow < 0) scrollState.maxValue // Always start cleanly at the bottom entrance!
        else {
            // Row 0 -> fraction 1.0 (bottom); Row 6 -> fraction 0.0 (top)
            val fracFromTop = (1.0f - (targetRow / 6.0f)).coerceIn(0f, 1f)
            (scrollState.maxValue * fracFromTop).roundToInt().coerceIn(0, scrollState.maxValue)
        }
    }

    // Auto-anchor immediately at the bottom entrance on fresh zone/map entry, then glide upward as nodes are cleared!
    var hasInitialAnchored by remember(run.zone) { mutableStateOf(false) }
    LaunchedEffect(run.zone, run.currentRow, run.currentNodeId, scrollState.maxValue) {
        if (scrollState.maxValue > 0) {
            if (!hasInitialAnchored) {
                scrollState.scrollTo(preferredScrollPx)
                hasInitialAnchored = true
            } else {
                scrollState.animateScrollTo(preferredScrollPx)
            }
        }
    }

    val scrollFractionFromTop = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 1f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(N64NightIndigo)
    ) {
        // LAYER 1: Live Hardware-Lit OpenGL ES 2.0 3D Mall Promenade Diorama synced to Scroll!
        N64GlViewport(modifier = Modifier.fillMaxSize()) { ctx, t, aspect ->
            N64SceneRenderers.renderMallDiorama(
                ctx = ctx,
                worldTheme = worldTheme,
                nodes = run.nodes,
                reachableIds = reachableIds,
                scrollFractionFromTop = scrollFractionFromTop,
                timeSec = t,
                aspect = aspect,
                eyeScale = eyeScale
            )
        }

        // Subtle atmospheric readability scrim so 3D cabinets shine AND node labels pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x660B061C),
                            Color(0x380B061C),
                            Color(0x5A0B061C)
                        )
                    )
                )
        )

        // LAYER 2: Interactive Bottom-Up Branching Pathway Overlay
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val rowHeightPx = with(density) { rowHeightDp.toPx() }
            val headerPadPx = with(density) { headerPadDp.toPx() }

            fun nodeCenterPx(node: MapNode): Offset {
                val invertedRow = 6 - node.row // Row 6 Boss at TOP, Row 0 Entrance at BOTTOM!
                val laneNorm = when (node.lane) {
                    0 -> 0.20f
                    1 -> 0.50f
                    else -> 0.80f
                }
                val x = (widthPx * laneNorm).coerceIn(60f, (widthPx - 60f).coerceAtLeast(62f))
                val y = headerPadPx + invertedRow * rowHeightPx + rowHeightPx * 0.50f
                return Offset(x, y)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeightDp)
            ) {
                // Top Escalator Boss Marker
                Surface(
                    color = ChompingBombRed.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(2.dp, CollectibleTokenGold),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "▲ TOP FLOOR ESCALATOR • ${worldTheme.bossType.bossName.uppercase()} ▲",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmPaperCream,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                // Glowing Path Connectors Climbing Upward
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val nodeMap = run.nodes.associateBy { it.id }
                    run.nodes.forEach { fromNode ->
                        val start = nodeCenterPx(fromNode)
                        fromNode.nextIds.forEach { targetId ->
                            val targetNode = nodeMap[targetId] ?: return@forEach
                            val end = nodeCenterPx(targetNode)
                            val activeEdge = (targetNode.id in reachableIds) && (run.currentNodeId == fromNode.id)
                            val clearedEdge = fromNode.cleared && targetNode.cleared
                            drawLine(
                                color = when {
                                    activeEdge -> CollectibleTokenGold
                                    clearedEdge -> JiggyVictoryGreen.copy(alpha = 0.7f)
                                    else -> WarmPaperCream.copy(alpha = 0.36f)
                                },
                                start = start,
                                end = end,
                                strokeWidth = if (activeEdge) 7f else 3.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                            )
                        }
                    }
                }

                // Chunky Glossy 3D-Styled Node Medallions (64dp+ touch targets!)
                run.nodes.forEach { node ->
                    val center = nodeCenterPx(node)
                    val reachable = node.id in reachableIds
                    val isCurrent = run.currentNodeId == node.id
                    val tileWidthDp = if (node.type == NodeType.ZONE_BOSS) 168.dp else 108.dp
                    val tileHeightDp = if (node.type == NodeType.ZONE_BOSS) 82.dp else 78.dp
                    val halfW = with(density) { (tileWidthDp / 2).toPx() }
                    val halfH = with(density) { (tileHeightDp / 2).toPx() }

                    MapNodeCabinetTile(
                        node = node,
                        reachable = reachable,
                        isCurrent = isCurrent,
                        eyeScale = eyeScale,
                        onClick = { onSelectNode(node) },
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (center.x - halfW).roundToInt(),
                                    (center.y - halfH).roundToInt()
                                )
                            }
                            .size(tileWidthDp, tileHeightDp)
                            .testTag("map_node_${node.id}")
                    )
                }

                // Bottom Entrance Anchor Badge (Visible Immediately on Launch!)
                Surface(
                    color = JiggyVictoryGreen.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(2.dp, CollectibleTokenGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = if (run.currentRow < 0) "▲ MALL ENTRANCE — PICK YOUR STARTING CABINET ▲"
                        else "▲ FLOOR ENTRANCE • CLIMBING UPWARD (ROW ${run.currentRow + 1}/7) ▲",
                        style = MaterialTheme.typography.labelMedium,
                        color = N64NightIndigo,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Quick "SNAP TO PATH" Pill if player manually scrolled away to scout ahead!
        if (scrollState.maxValue > 0 && abs(scrollState.value - preferredScrollPx) > 130) {
            N64ArcadeButton(
                onClick = {
                    coroutineScope.launch { scrollState.animateScrollTo(preferredScrollPx) }
                },
                containerColor = CollectibleTokenGold,
                contentColor = N64NightIndigo,
                sfxStyle = MenuSfxStyle.MOVE,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .testTag("snap_to_path_btn")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SNAP TO PATH", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MapNodeCabinetTile(
    node: MapNode,
    reachable: Boolean,
    isCurrent: Boolean,
    eyeScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeAccent = when {
        node.cleared -> JiggyVictoryGreen.copy(alpha = 0.65f)
        node.type == NodeType.ZONE_BOSS -> ChompingBombRed
        node.type == NodeType.ELITE_CABINET -> TikiJungleOrange
        node.type == NodeType.PRIZE_COUNTER -> CollectibleTokenGold
        node.type == NodeType.FOOD_COURT -> JiggyVictoryGreen
        node.type == NodeType.MYSTERY_EVENT -> WitchGlitchLime
        else -> MascotBerryMagenta
    }
    val borderColor = when {
        reachable -> CollectibleTokenGold
        isCurrent -> KazooElectricCyan
        node.type == NodeType.ELITE_CABINET && !node.cleared -> TikiJungleOrange.copy(alpha = 0.7f)
        else -> Color.White.copy(alpha = 0.30f)
    }

    Surface(
        color = if (reachable) N64CabinetPlum.copy(alpha = 0.94f) else N64NightIndigo.copy(alpha = 0.80f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (reachable) 3.dp else 1.5.dp, borderColor),
        shadowElevation = if (reachable) 10.dp else 2.dp,
        modifier = modifier.clickable(enabled = reachable, onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            badgeAccent.copy(alpha = if (reachable) 0.36f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Glossy Circular Medallion with Living Googly Eyes
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(badgeAccent)
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        drawGooglyEyes(
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            eyeRadius = size.width * 0.23f,
                            mood = if (node.type == NodeType.ZONE_BOSS || node.type == NodeType.ELITE_CABINET) EyeMood.ANGRY else EyeMood.CHEEKY,
                            eyeScale = eyeScale
                        )
                    }
                }
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = when (node.type) {
                        NodeType.PRIZE_COUNTER -> Icons.Default.ShoppingCart
                        NodeType.FOOD_COURT -> Icons.Default.LocalPizza
                        NodeType.MYSTERY_EVENT -> Icons.Default.QuestionMark
                        NodeType.ZONE_BOSS, NodeType.ELITE_CABINET -> Icons.Default.Warning
                        NodeType.CABINET -> Icons.Default.SportsEsports
                    },
                    contentDescription = node.type.label,
                    tint = if (reachable) CollectibleTokenGold else WarmPaperCream.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
            }

            val titleText = when (node.type) {
                NodeType.CABINET -> node.gameType?.shortCode ?: "CAB"
                NodeType.ELITE_CABINET -> "ELITE ${node.gameType?.shortCode ?: ""}"
                NodeType.PRIZE_COUNTER -> "KA-CHING SHOP"
                NodeType.FOOD_COURT -> "PIZZA REST"
                NodeType.MYSTERY_EVENT -> "? MYSTERY"
                NodeType.ZONE_BOSS -> "ESCALATOR BOSS"
            }
            Text(
                text = if (node.cleared) "CLEARED ✓" else titleText,
                style = MaterialTheme.typography.labelMedium,
                color = if (reachable) CollectibleTokenGold else WarmPaperCream.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (!node.cleared) {
                val subText = when {
                    node.type == NodeType.ELITE_CABINET && node.warden != null -> node.warden.wardenName.substringBefore(" ")
                    node.gameType != null -> node.gameType.title.substringBefore(" ")
                    else -> null
                }
                if (subText != null) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (node.type == NodeType.ELITE_CABINET) TikiJungleOrange else KazooElectricCyan,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun worldAccentColor(theme: MallWorldTheme): Color = when (theme) {
    MallWorldTheme.NEON_PLAZA -> MascotBerryMagenta
    MallWorldTheme.FOOD_JUNGLE -> TikiJungleOrange
    MallWorldTheme.ASTRO_DOME -> KazooElectricCyan
}
