package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.material.icons.filled.MyLocation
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.audio.N64SoundEngine
import com.example.audio.VoiceSpeaker
import com.example.gl3d.N64GlViewport
import com.example.gl3d.N64SceneRenderers
import com.example.model.ActiveRunState
import com.example.model.ArcadeCatalog
import com.example.model.FriendlyNpcCheer
import com.example.model.MallWorldTheme
import com.example.model.MapNode
import com.example.model.NodeType
import com.example.model.OwnedRelic
import com.example.ui.components.EyeMood
import com.example.ui.components.MenuSfxStyle
import com.example.ui.components.N64ArcadeButton
import com.example.ui.components.N64CharacterPortrait
import com.example.ui.components.N64DialogueBanner
import com.example.ui.components.drawGooglyEyes
import com.example.ui.components.drawSpinning3DToken
import com.example.ui.theme.BanjoCobalt
import com.example.ui.theme.CarnivalCream
import com.example.ui.theme.CartoonInkOutline
import com.example.ui.theme.CarvedHoneyOak
import com.example.ui.theme.ChompingBombRed
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.KazooieCrimson
import com.example.ui.theme.N64CabinetPlum
import com.example.ui.theme.N64ShelfViolet
import com.example.ui.theme.SpiralEmerald
import com.example.ui.theme.StorybookMahogany
import com.example.ui.theme.SunnySkyAzure
import com.example.ui.theme.TavernAmber
import com.example.ui.theme.WarmPaperCream
import com.example.ui.theme.WarmTimberTrim
import com.example.ui.theme.WitchGlitchLime
import com.example.viewmodel.TokenSpireUiState
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-Bleed Illustrated Storybook Mall Boardwalk Map:
 * - Mini 3D-style arcade booths, striped carnival shop tent, steaming brick pizza shack,
 *   glowing honeycomb Mystery kiosks, Elite colosseum booths with live Warden faces,
 *   and a towering Boss Throne with the Zone Boss peering down!
 * - Waving Friendly Rareware NPCs perched along the boardwalk (tap for cheers & tips!).
 * - Bouncing Clink player pawn on your current stop!
 * - Strictly Bottom-Up progression (Row 0 Mall Entrance at bottom -> Row 6 Boss Throne at top)!
 */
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
    var activeFriendlyBubble by remember { mutableStateOf<FriendlyNpcCheer?>(null) }

    val infinite = rememberInfiniteTransition(label = "map_anim")
    val spinPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "coin_spin"
    )
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "map_bob"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // FULL-BLEED 100% SCREEN ILLUSTRATED STORYBOOK MALL WALKWAY!
        BottomUpStorybookMallWalkway(
            run = run,
            worldTheme = worldTheme,
            bobPhase = bobPhase,
            eyeScale = state.tuning.googlyEyeScale,
            isNodeReachable = isNodeReachable,
            onSelectNode = { node ->
                N64SoundEngine.playMenuConfirm()
                onSelectNode(node)
            },
            onTapFriendlyNpc = { npc ->
                N64SoundEngine.playVoiceGrunt(npc.speaker, 1)
                activeFriendlyBubble = npc
            },
            modifier = Modifier.fillMaxSize()
        )

        // COMPACT TRANSLUCENT FLOATING LANYARD HUD AT TOP (leaves 84%+ of screen for the map!)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .displayCutoutPadding()
                .padding(start = 8.dp, top = 4.dp, end = 148.dp) // Room for top-right floating Home/Mute/Wrench pills!
        ) {
            CompactFloatingLanyardBar(
                run = run,
                worldTheme = worldTheme,
                spinPhase = spinPhase,
                eyeScale = state.tuning.googlyEyeScale,
                onInspectRelic = {
                    N64SoundEngine.playMenuMove()
                    inspectedRelic = it
                },
                onTapConsumable = onUseInstantConsumable
            )
        }

        // Glitchelda Intercom or Tapped Friendly NPC Speech Bubble floating cleanly at bottom!
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (activeFriendlyBubble != null) {
                val npc = activeFriendlyBubble!!
                N64DialogueBanner(
                    speakerName = "${npc.npcName} (${npc.roleTag})",
                    speaker = npc.speaker,
                    line = npc.mapQuip,
                    accentColor = CollectibleTokenGold,
                    eyeScale = state.tuning.googlyEyeScale,
                    onDismiss = { activeFriendlyBubble = null }
                )
            } else if (state.showGlitcheldaIntercom) {
                N64DialogueBanner(
                    speakerName = "Madam Glitchelda (Mall Intercom)",
                    speaker = VoiceSpeaker.GLITCHELDA,
                    line = worldTheme.glitcheldaRhyme,
                    accentColor = WitchGlitchLime,
                    eyeScale = state.tuning.googlyEyeScale,
                    onDismiss = onDismissIntercom
                )
            }
        }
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
private fun CompactFloatingLanyardBar(
    run: ActiveRunState,
    worldTheme: MallWorldTheme,
    spinPhase: Float,
    eyeScale: Float,
    onInspectRelic: (OwnedRelic) -> Unit,
    onTapConsumable: (String) -> Unit
) {
    Surface(
        color = CarvedHoneyOak.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, CollectibleTokenGold),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawSpinning3DToken(
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.45f,
                        spinPhase = spinPhase
                    )
                }
                Text(
                    text = "${run.quarters}/${run.maxQuarters}Q",
                    style = MaterialTheme.typography.labelLarge,
                    color = CollectibleTokenGold
                )
                Icon(
                    Icons.Default.ConfirmationNumber,
                    contentDescription = "Tickets",
                    tint = KazooieCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${run.tickets}T",
                    style = MaterialTheme.typography.labelLarge,
                    color = CarnivalCream
                )
                Text(
                    text = "W${run.zone}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BanjoCobalt
                )
            }
            Text(
                text = worldTheme.title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = CarnivalCream.copy(alpha = 0.88f),
                maxLines = 1
            )

            if (run.relics.isNotEmpty() || run.consumables.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    run.relics.forEach { owned ->
                        val def = ArcadeCatalog.relicById(owned.id) ?: return@forEach
                        AssistChip(
                            onClick = { onInspectRelic(owned) },
                            label = {
                                Text(
                                    text = "${def.name.take(12)}${if (owned.upgraded) "+" else ""}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Canvas(modifier = Modifier.size(15.dp)) {
                                    drawGooglyEyes(
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        eyeRadius = size.width * 0.25f,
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
                                    text = if (cId == "pizza_bite") "EAT PIZZA" else cDef.name.take(13),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = KazooieCrimson.copy(alpha = 0.38f),
                                labelColor = CollectibleTokenGold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomUpStorybookMallWalkway(
    run: ActiveRunState,
    worldTheme: MallWorldTheme,
    bobPhase: Float,
    eyeScale: Float,
    isNodeReachable: (MapNode) -> Boolean,
    onSelectNode: (MapNode) -> Unit,
    onTapFriendlyNpc: (FriendlyNpcCheer) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val rowHeightDp = 144.dp
    val headerPadDp = 104.dp
    val footerPadDp = 94.dp
    val totalHeightDp = rowHeightDp * 7 + headerPadDp + footerPadDp
    val density = LocalDensity.current

    val reachableIds = remember(run.nodes, run.currentRow, run.currentNodeId) {
        run.nodes.filter { isNodeReachable(it) }.map { it.id }.toSet()
    }

    val targetRow = (run.currentRow + 1).coerceIn(0, 6)
    val preferredScrollPx = remember(scrollState.maxValue, targetRow, run.currentRow) {
        if (scrollState.maxValue <= 0) 0
        else if (run.currentRow < 0) scrollState.maxValue
        else {
            val fracFromTop = (1.0f - (targetRow / 6.0f)).coerceIn(0f, 1f)
            (scrollState.maxValue * fracFromTop).roundToInt().coerceIn(0, scrollState.maxValue)
        }
    }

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
        modifier = modifier.background(StorybookMahogany)
    ) {
        // LAYER 1: Live OpenGL ES 2.0 Sunlit Rareware 3D Mall Promenade Diorama synced to Scroll!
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

        // Warm cozy storybook sunlit haze scrim so 3D diorama shines AND mini-landmarks pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x5221120B),
                            Color(0x2821120B),
                            Color(0x4C21120B)
                        )
                    )
                )
        )

        // LAYER 2: Interactive Illustrated Storybook Boardwalk Pathway!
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
                    0 -> 0.21f
                    1 -> 0.50f
                    else -> 0.79f
                }
                val x = (widthPx * laneNorm).coerceIn(66f, (widthPx - 66f).coerceAtLeast(68f))
                val y = headerPadPx + invertedRow * rowHeightPx + rowHeightPx * 0.50f
                return Offset(x, y)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeightDp)
            ) {
                // Illustrated Winding Golden Cobblestone Trail + Boardwalk Flags & Lamp Posts!
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val nodeMap = run.nodes.associateBy { it.id }

                    // Flanking carnival bunting ribbons across top & mid floor
                    for (bRow in listOf(0.14f, 0.48f, 0.80f)) {
                        val by = size.height * bRow
                        drawLine(
                            color = CollectibleTokenGold.copy(alpha = 0.35f),
                            start = Offset(0f, by),
                            end = Offset(size.width, by + 16f),
                            strokeWidth = 3f
                        )
                        for (k in 0..9) {
                            val fx = size.width * (k / 9f)
                            val fy = by + (k / 9f) * 16f
                            val pennant = Path().apply {
                                moveTo(fx - 10f, fy)
                                lineTo(fx + 10f, fy + 2f)
                                lineTo(fx, fy + 18f)
                                close()
                            }
                            drawPath(
                                pennant,
                                color = when (k % 3) {
                                    0 -> KazooieCrimson.copy(alpha = 0.42f)
                                    1 -> CollectibleTokenGold.copy(alpha = 0.46f)
                                    else -> BanjoCobalt.copy(alpha = 0.42f)
                                }
                            )
                        }
                    }

                    // Winding cobblestone path connectors
                    run.nodes.forEach { fromNode ->
                        val start = nodeCenterPx(fromNode)
                        fromNode.nextIds.forEach { targetId ->
                            val targetNode = nodeMap[targetId] ?: return@forEach
                            val end = nodeCenterPx(targetNode)
                            val activeEdge = (targetNode.id in reachableIds) && (run.currentNodeId == fromNode.id)
                            val clearedEdge = fromNode.cleared && targetNode.cleared

                            val ctrl = Offset(
                                (start.x + end.x) * 0.5f + if (start.x < end.x) -24f else 24f,
                                (start.y + end.y) * 0.5f
                            )
                            val curve = Path().apply {
                                moveTo(start.x, start.y)
                                quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                            }
                            // Dark wooden path rim + cobblestone stepping stone fill
                            drawPath(
                                path = curve,
                                color = CartoonInkOutline.copy(alpha = 0.65f),
                                style = Stroke(width = if (activeEdge) 18f else 11f, cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = curve,
                                color = when {
                                    activeEdge -> CollectibleTokenGold
                                    clearedEdge -> SpiralEmerald.copy(alpha = 0.85f)
                                    else -> Color(0xFFD9B98A).copy(alpha = 0.58f)
                                },
                                style = Stroke(
                                    width = if (activeEdge) 11f else 6f,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                                )
                            )
                        }
                    }
                }

                // WAVING FRIENDLY RAREWARE NPCs ALONG THE BOARDWALK (Rows 1..5)!
                ArcadeCatalog.friendlyNpcCheers.forEachIndexed { idx, npc ->
                    val mapRow = idx + 1 // Rows 1..5
                    val invertedRow = 6 - mapRow
                    val onLeftEdge = idx % 2 == 0
                    val npcX = if (onLeftEdge) 8.dp else (this@BoxWithConstraints.maxWidth - 60.dp).coerceAtLeast(8.dp)
                    val npcY = headerPadDp + rowHeightDp * invertedRow + 18.dp
                    val waveHop = sin(bobPhase + idx * 1.3f) * 5f

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset(x = npcX, y = npcY)
                            .graphicsLayer { translationY = waveHop }
                            .clickable { onTapFriendlyNpc(npc) }
                            .testTag("map_friendly_npc_$idx")
                    ) {
                        N64CharacterPortrait(
                            speaker = npc.speaker,
                            isTalking = false,
                            eyeScale = eyeScale,
                            sizeDp = 46.dp
                        )
                        Surface(
                            color = CarvedHoneyOak.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CollectibleTokenGold)
                        ) {
                            Text(
                                text = npc.npcName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = CollectibleTokenGold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // ILLUSTRATED MINI 3D-STYLE LANDMARK STRUCTURES FOR EVERY NODE!
                run.nodes.forEach { node ->
                    val center = nodeCenterPx(node)
                    val reachable = node.id in reachableIds
                    val isCurrent = run.currentNodeId == node.id
                    val tileWidthDp = when (node.type) {
                        NodeType.ZONE_BOSS -> 208.dp
                        NodeType.ELITE_CABINET -> 124.dp
                        else -> 114.dp
                    }
                    val tileHeightDp = when (node.type) {
                        NodeType.ZONE_BOSS -> 118.dp
                        NodeType.ELITE_CABINET -> 108.dp
                        else -> 102.dp
                    }
                    val halfW = with(density) { (tileWidthDp / 2).toPx() }
                    val halfH = with(density) { (tileHeightDp / 2).toPx() }

                    StorybookLandmarkNode(
                        node = node,
                        worldTheme = worldTheme,
                        reachable = reachable,
                        isCurrent = isCurrent,
                        bobPhase = bobPhase,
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

                // BOUNCING CLINK PLAYER PAWN AT CURRENT LOCATION!
                val currentNode = run.nodes.find { it.id == run.currentNodeId }
                val clinkHop = -abs(sin(bobPhase * 1.4f)) * 11f
                if (currentNode != null) {
                    val cPos = nodeCenterPx(currentNode)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (cPos.x + 36.dp.toPx()).roundToInt(),
                                    (cPos.y - 42.dp.toPx()).roundToInt()
                                )
                            }
                            .graphicsLayer { translationY = clinkHop }
                    ) {
                        N64CharacterPortrait(
                            speaker = VoiceSpeaker.CLINK,
                            isTalking = false,
                            eyeScale = eyeScale,
                            sizeDp = 38.dp
                        )
                    }
                }

                // Bottom Entrance Welcome Mat Banner!
                Surface(
                    color = SpiralEmerald.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(2.5.dp, CollectibleTokenGold),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = if (run.currentRow < 0) "▲ MALL ENTRANCE — TAP ANY GLOWING BOOTH TO START! ▲"
                        else "▲ CLIMBING UPWARD (FLOOR ${run.currentRow + 1}/7) • TAP WAVING PALS! ▲",
                        style = MaterialTheme.typography.labelMedium,
                        color = CartoonInkOutline,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Quick "SNAP TO PATH" Pill when scrolling ahead to scout the Boss Throne
        if (scrollState.maxValue > 0 && abs(scrollState.value - preferredScrollPx) > 130) {
            N64ArcadeButton(
                onClick = {
                    coroutineScope.launch { scrollState.animateScrollTo(preferredScrollPx) }
                },
                containerColor = CollectibleTokenGold,
                contentColor = CartoonInkOutline,
                sfxStyle = MenuSfxStyle.MOVE,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 68.dp)
                    .testTag("snap_to_path_btn")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SNAP TO PATH", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * Illustrated Mini 3D-Style Storybook Landmark Booth replacing boring plain squares!
 * Draws bespoke silhouettes for:
 * - Arcade Cabinet Booth (angled wooden cabinet + glowing screen + mini joystick + marquee)
 * - Elite Warden Colosseum Booth (spiked crimson/gold arch + Warden's real sculpted portrait!)
 * - Ka-Ching's Striped Carnival Shop Tent (red/cream awning + golden flag)
 * - Gouda's Steaming Brick Pizza Shack (terracotta bricks + glowing oven arch + rising steam!)
 * - Glowing Banjo Honeycomb Mystery Kiosk
 * - Towering Crowned Zone Boss Throne with the Zone Boss's real sculpted portrait peering down!
 */
@Composable
private fun StorybookLandmarkNode(
    node: MapNode,
    worldTheme: MallWorldTheme,
    reachable: Boolean,
    isCurrent: Boolean,
    bobPhase: Float,
    eyeScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseScale = if (reachable) 1f + sin(bobPhase * 1.5f) * 0.045f else 1f
    val glowAlpha = if (reachable) 0.55f + sin(bobPhase * 1.5f) * 0.25f else 0f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .clickable(enabled = reachable, onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // Grounded contact shadow & reachable golden aura ring
            drawOval(
                color = CartoonInkOutline.copy(alpha = 0.52f),
                topLeft = Offset(w * 0.08f, h * 0.72f),
                size = Size(w * 0.84f, h * 0.24f)
            )
            if (reachable) {
                drawOval(
                    color = CollectibleTokenGold.copy(alpha = glowAlpha),
                    topLeft = Offset(w * 0.03f, h * 0.67f),
                    size = Size(w * 0.94f, h * 0.30f),
                    style = Stroke(width = 6f)
                )
            } else if (isCurrent) {
                drawOval(
                    color = BanjoCobalt.copy(alpha = 0.75f),
                    topLeft = Offset(w * 0.06f, h * 0.69f),
                    size = Size(w * 0.88f, h * 0.26f),
                    style = Stroke(width = 4.5f)
                )
            }

            val dimAlpha = if (node.cleared) 0.58f else if (reachable || isCurrent) 1f else 0.82f

            when (node.type) {
                NodeType.CABINET -> {
                    // Mini 3D Upright Wooden Arcade Cabinet!
                    val bodyLeft = w * 0.17f
                    val bodyW = w * 0.66f
                    // 3D depth side wall
                    drawRoundRect(
                        color = Color(0xFF3E1F13).copy(alpha = dimAlpha),
                        topLeft = Offset(bodyLeft + 7f, h * 0.08f),
                        size = Size(bodyW, h * 0.74f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    // Main carved cabinet face
                    drawRoundRect(
                        color = CartoonInkOutline,
                        topLeft = Offset(bodyLeft - 2f, h * 0.06f),
                        size = Size(bodyW + 4f, h * 0.76f),
                        cornerRadius = CornerRadius(15f, 15f)
                    )
                    drawRoundRect(
                        color = (if (node.gameType?.isModernCabinet == true) Color(0xFF226C9E) else Color(0xFF9C2E3C)).copy(alpha = dimAlpha),
                        topLeft = Offset(bodyLeft, h * 0.08f),
                        size = Size(bodyW, h * 0.72f),
                        cornerRadius = CornerRadius(13f, 13f)
                    )
                    // Glowing golden marquee top bar
                    drawRoundRect(
                        color = CollectibleTokenGold.copy(alpha = dimAlpha),
                        topLeft = Offset(bodyLeft + 4f, h * 0.11f),
                        size = Size(bodyW - 8f, h * 0.15f),
                        cornerRadius = CornerRadius(7f, 7f)
                    )
                    // Glowing CRT monitor bezel + cyan screen + living googly eyes!
                    drawRoundRect(
                        color = CartoonInkOutline,
                        topLeft = Offset(bodyLeft + 7f, h * 0.28f),
                        size = Size(bodyW - 14f, h * 0.30f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = (if (node.cleared) SpiralEmerald else SunnySkyAzure).copy(alpha = dimAlpha),
                        topLeft = Offset(bodyLeft + 10f, h * 0.30f),
                        size = Size(bodyW - 20f, h * 0.25f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawGooglyEyes(
                        center = Offset(cx, h * 0.42f),
                        eyeRadius = w * 0.078f,
                        mood = if (node.cleared) EyeMood.HAPPY else EyeMood.CHEEKY,
                        eyeScale = eyeScale
                    )
                    // Angled control deck + miniature red joystick + arcade buttons!
                    drawRoundRect(
                        color = WarmTimberTrim.copy(alpha = dimAlpha),
                        topLeft = Offset(bodyLeft - 5f, h * 0.59f),
                        size = Size(bodyW + 10f, h * 0.13f),
                        cornerRadius = CornerRadius(7f, 7f)
                    )
                    drawCircle(KazooieCrimson, radius = 5.5f, center = Offset(cx - w * 0.14f, h * 0.63f))
                    drawCircle(CollectibleTokenGold, radius = 3.8f, center = Offset(cx + w * 0.08f, h * 0.65f))
                    drawCircle(SpiralEmerald, radius = 3.8f, center = Offset(cx + w * 0.18f, h * 0.65f))
                }

                NodeType.ELITE_CABINET -> {
                    // Spiked Golden-and-Crimson Colosseum Elite Booth!
                    val arch = Path().apply {
                        moveTo(w * 0.10f, h * 0.80f)
                        lineTo(w * 0.14f, h * 0.22f)
                        lineTo(w * 0.26f, h * 0.06f)
                        lineTo(cx, h * 0.18f)
                        lineTo(w * 0.74f, h * 0.06f)
                        lineTo(w * 0.86f, h * 0.22f)
                        lineTo(w * 0.90f, h * 0.80f)
                        close()
                    }
                    drawPath(arch, CartoonInkOutline)
                    drawPath(arch, TavernAmber.copy(alpha = dimAlpha), style = Stroke(width = 5f))
                    drawRoundRect(
                        color = Color(0xFF7D1F28).copy(alpha = dimAlpha),
                        topLeft = Offset(w * 0.15f, h * 0.24f),
                        size = Size(w * 0.70f, h * 0.55f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = CollectibleTokenGold.copy(alpha = dimAlpha),
                        topLeft = Offset(w * 0.15f, h * 0.24f),
                        size = Size(w * 0.70f, h * 0.55f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 3.5f)
                    )
                }

                NodeType.PRIZE_COUNTER -> {
                    // Striped Red-and-Cream Carnival Shop Tent with Golden Flag!
                    drawLine(CollectibleTokenGold, Offset(cx, h * 0.02f), Offset(cx, h * 0.20f), strokeWidth = 3.5f)
                    val flag = Path().apply {
                        moveTo(cx, h * 0.03f)
                        lineTo(cx + w * 0.18f, h * 0.08f)
                        lineTo(cx, h * 0.13f)
                        close()
                    }
                    drawPath(flag, CollectibleTokenGold)
                    // Striped triangular carnival canopy
                    val stripes = 5
                    val roofLeft = w * 0.08f
                    val roofW = w * 0.84f
                    val sw = roofW / stripes
                    for (i in 0 until stripes) {
                        val col = if (i % 2 == 0) KazooieCrimson else CarnivalCream
                        val p = Path().apply {
                            moveTo(cx, h * 0.14f)
                            lineTo(roofLeft + i * sw, h * 0.44f)
                            lineTo(roofLeft + (i + 1) * sw, h * 0.44f)
                            close()
                        }
                        drawPath(p, col.copy(alpha = dimAlpha))
                        drawCircle(col.copy(alpha = dimAlpha), sw * 0.48f, Offset(roofLeft + (i + 0.5f) * sw, h * 0.44f))
                    }
                    // Carved wooden counter booth underneath
                    drawRoundRect(
                        color = CarvedHoneyOak.copy(alpha = dimAlpha),
                        topLeft = Offset(w * 0.16f, h * 0.46f),
                        size = Size(w * 0.68f, h * 0.34f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = CollectibleTokenGold.copy(alpha = dimAlpha),
                        topLeft = Offset(w * 0.16f, h * 0.46f),
                        size = Size(w * 0.68f, h * 0.34f),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = 3f)
                    )
                }

                NodeType.FOOD_COURT -> {
                    // Steaming Terracotta Brick Pizza Oven Shack!
                    // Animated cream steam puffs drifting out of chimney!
                    val steamDrift = (bobPhase / 6.283f)
                    for (s in 0..2) {
                        val sy = h * (0.20f - ((steamDrift + s * 0.33f) % 1f) * 0.17f)
                        val sx = w * 0.70f + sin(bobPhase + s * 2f) * 5f
                        drawCircle(CarnivalCream.copy(alpha = 0.58f), radius = 6f + s * 2f, center = Offset(sx, sy))
                    }
                    // Chimney
                    drawRect(Color(0xFFA8422B), Offset(w * 0.64f, h * 0.16f), Size(w * 0.14f, h * 0.24f))
                    // Green & cream sloped shack roof
                    val roof = Path().apply {
                        moveTo(cx, h * 0.16f)
                        lineTo(w * 0.08f, h * 0.42f)
                        lineTo(w * 0.92f, h * 0.42f)
                        close()
                    }
                    drawPath(roof, SpiralEmerald.copy(alpha = dimAlpha))
                    drawPath(roof, CartoonInkOutline, style = Stroke(width = 3f))
                    // Warm brick oven body + glowing golden pizza oven arch!
                    drawRoundRect(
                        color = Color(0xFFB84C32).copy(alpha = dimAlpha),
                        topLeft = Offset(w * 0.16f, h * 0.41f),
                        size = Size(w * 0.68f, h * 0.39f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawArc(
                        color = CollectibleTokenGold,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - w * 0.17f, h * 0.51f),
                        size = Size(w * 0.34f, h * 0.42f)
                    )
                }

                NodeType.MYSTERY_EVENT -> {
                    // Glowing Golden Banjo Honeycomb Kiosk!
                    val r = w * 0.34f
                    val cy = h * 0.46f
                    val hex = Path().apply {
                        for (k in 0..5) {
                            val ang = (k * 60f - 30f) * PI.toFloat() / 180f
                            val px = cx + cos(ang) * r
                            val py = cy + sin(ang) * r
                            if (k == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(hex, CartoonInkOutline, style = Stroke(width = 8f))
                    drawPath(
                        hex,
                        brush = Brush.radialGradient(
                            listOf(CollectibleTokenGold, TavernAmber),
                            center = Offset(cx, cy - r * 0.2f),
                            radius = r * 1.2f
                        )
                    )
                    drawGooglyEyes(Offset(cx, cy - h * 0.04f), w * 0.085f, mood = EyeMood.HAPPY, eyeScale = eyeScale)
                }

                NodeType.ZONE_BOSS -> {
                    // Towering Crowned Red-and-Gold Boss Throne Castle Arch!
                    val crown = Path().apply {
                        moveTo(w * 0.24f, h * 0.26f)
                        lineTo(w * 0.28f, h * 0.04f)
                        lineTo(w * 0.40f, h * 0.16f)
                        lineTo(cx, h * 0.02f)
                        lineTo(w * 0.60f, h * 0.16f)
                        lineTo(w * 0.72f, h * 0.04f)
                        lineTo(w * 0.76f, h * 0.26f)
                        close()
                    }
                    drawPath(crown, CollectibleTokenGold)
                    drawPath(crown, CartoonInkOutline, style = Stroke(width = 3.5f))
                    drawRoundRect(
                        color = CartoonInkOutline,
                        topLeft = Offset(w * 0.06f, h * 0.22f),
                        size = Size(w * 0.88f, h * 0.60f),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(KazooieCrimson, Color(0xFF6B101A))),
                        topLeft = Offset(w * 0.08f, h * 0.24f),
                        size = Size(w * 0.84f, h * 0.56f),
                        cornerRadius = CornerRadius(16f, 16f)
                    )
                    drawRoundRect(
                        color = CollectibleTokenGold,
                        topLeft = Offset(w * 0.08f, h * 0.24f),
                        size = Size(w * 0.84f, h * 0.56f),
                        cornerRadius = CornerRadius(16f, 16f),
                        style = Stroke(width = 4f)
                    )
                }
            }
        }

        // Live Portrait Medallions perched on Boss Throne, Elite Booths, Shop & Pizza Shack!
        when (node.type) {
            NodeType.ZONE_BOSS -> {
                N64CharacterPortrait(
                    speaker = worldTheme.bossType.voiceSpeaker,
                    isTalking = reachable,
                    eyeScale = eyeScale,
                    sizeDp = 50.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp)
                )
            }
            NodeType.ELITE_CABINET -> {
                node.warden?.let { warden ->
                    N64CharacterPortrait(
                        speaker = warden.voiceSpeaker,
                        isTalking = reachable,
                        eyeScale = eyeScale,
                        sizeDp = 42.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 20.dp)
                    )
                }
            }
            NodeType.PRIZE_COUNTER -> {
                N64CharacterPortrait(
                    speaker = VoiceSpeaker.KACHING,
                    isTalking = false,
                    eyeScale = eyeScale,
                    sizeDp = 34.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 12.dp)
                )
            }
            NodeType.FOOD_COURT -> {
                N64CharacterPortrait(
                    speaker = VoiceSpeaker.SLOTH_CHEF,
                    isTalking = false,
                    eyeScale = eyeScale,
                    sizeDp = 34.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 12.dp)
                )
            }
            else -> Unit
        }

        // Chunky Carved Wood Signboard Label Ribbon across bottom of every landmark!
        val labelText = when {
            node.cleared -> "CLEARED ✓"
            node.type == NodeType.CABINET -> "${node.gameType?.shortCode ?: "CAB"} • ${node.gameType?.title?.substringBefore(" ") ?: ""}"
            node.type == NodeType.ELITE_CABINET -> "ELITE ${node.gameType?.shortCode ?: ""}"
            node.type == NodeType.PRIZE_COUNTER -> "PRIZE TENT"
            node.type == NodeType.FOOD_COURT -> "PIZZA SHACK"
            node.type == NodeType.MYSTERY_EVENT -> "? FRIENDLY"
            else -> worldTheme.bossType.bossName.uppercase()
        }
        Surface(
            color = if (reachable) CollectibleTokenGold else CarvedHoneyOak.copy(alpha = 0.94f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.8.dp, if (reachable) CartoonInkOutline else CollectibleTokenGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        ) {
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (reachable) CartoonInkOutline else CarnivalCream,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}
