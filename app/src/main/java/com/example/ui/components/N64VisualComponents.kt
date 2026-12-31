package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.N64SoundEngine
import com.example.audio.VoiceSpeaker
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
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class EyeMood {
    HAPPY, CHEEKY, ANGRY, GRUMPY, DIZZY, DEADPAN_CYNICAL
}

enum class MenuSfxStyle {
    CONFIRM, MOVE, CANCEL, SHOP_BELL
}

/**
 * Tactile late-90s Rareware N64 glossy 3D-extruded arcade button with chunky bottom bevel,
 * animated specular top highlight, spring press bounce, haptic feedback, and N64 menu SFX!
 */
@Composable
fun N64ArcadeButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color = Color.White,
    borderColor: Color = CollectibleTokenGold,
    enabled: Boolean = true,
    sfxStyle: MenuSfxStyle = MenuSfxStyle.CONFIRM,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "n64_btn_scale"
    )
    val effectiveBase = if (enabled) containerColor else Color(0xFF3E3556)
    val darkLip = Color(
        red = effectiveBase.red * 0.45f,
        green = effectiveBase.green * 0.45f,
        blue = effectiveBase.blue * 0.45f,
        alpha = 1f
    )
    val lightTop = Color(
        red = (effectiveBase.red + 0.22f).coerceAtMost(1f),
        green = (effectiveBase.green + 0.22f).coerceAtMost(1f),
        blue = (effectiveBase.blue + 0.22f).coerceAtMost(1f),
        alpha = 1f
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(darkLip)
            .padding(bottom = if (pressed && enabled) 2.dp else 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(listOf(lightTop, effectiveBase, effectiveBase.copy(alpha = 0.92f)))
            )
            .border(
                width = 2.5.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (enabled) borderColor else Color.White.copy(alpha = 0.22f),
                        if (enabled) borderColor.copy(alpha = 0.55f) else Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .drawBehind {
                // Glossy N64 arcade candy specular bar across upper third
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (enabled) 0.34f else 0.08f), Color.Transparent)
                    ),
                    topLeft = Offset(size.width * 0.04f, size.height * 0.06f),
                    size = Size(size.width * 0.92f, size.height * 0.38f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    when (sfxStyle) {
                        MenuSfxStyle.CONFIRM -> N64SoundEngine.playMenuConfirm()
                        MenuSfxStyle.MOVE -> N64SoundEngine.playMenuMove()
                        MenuSfxStyle.CANCEL -> N64SoundEngine.playMenuCancel()
                        MenuSfxStyle.SHOP_BELL -> N64SoundEngine.playShopRegisterBell()
                    }
                    onClick()
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides if (enabled) contentColor else WarmPaperCream.copy(alpha = 0.55f)
            ) {
                content()
            }
        }
    }
}

/**
 * Animated 90s Mall Arcade Marquee Header Plaque with chasing golden incandescent bulbs,
 * vibrant gradient backing, and chunky N64 drop-shadow typography!
 */
@Composable
fun N64MarqueePlaque(
    title: String,
    subtitle: String? = null,
    accentColor: Color = CollectibleTokenGold,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "marquee_bulbs")
    val bulbPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "bulb_chase"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF39196B), Color(0xFF221048), Color(0xFF42155C))
                )
            )
            .border(3.dp, accentColor, RoundedCornerShape(20.dp))
            .drawBehind {
                // Diagonal neon sheen stripes
                drawLine(
                    color = accentColor.copy(alpha = 0.14f),
                    start = Offset(0f, size.height),
                    end = Offset(size.width * 0.45f, 0f),
                    strokeWidth = 34f
                )
                drawLine(
                    color = KazooElectricCyan.copy(alpha = 0.12f),
                    start = Offset(size.width * 0.55f, size.height),
                    end = Offset(size.width, 0f),
                    strokeWidth = 28f
                )
                // Animated chasing marquee light bulbs along top & bottom edges with warm halo glow!
                val count = 11
                for (i in 0 until count) {
                    val x = size.width * (0.06f + i * (0.88f / (count - 1)))
                    val lit = sin(bulbPhase + i * 0.9f) > 0f
                    val col = if (lit) CollectibleTokenGold else accentColor.copy(alpha = 0.28f)
                    val topPos = Offset(x, 7.dp.toPx())
                    val botPos = Offset(x, size.height - 7.dp.toPx())
                    if (lit) {
                        drawCircle(CollectibleTokenGold.copy(alpha = 0.28f), radius = 9.5f, center = topPos)
                        drawCircle(CollectibleTokenGold.copy(alpha = 0.28f), radius = 9.5f, center = botPos)
                    }
                    drawCircle(col, radius = if (lit) 4.4f else 3f, center = topPos)
                    drawCircle(col, radius = if (lit) 4.4f else 3f, center = botPos)
                    if (lit) {
                        drawCircle(Color.White.copy(alpha = 0.78f), radius = 1.8f, center = Offset(x - 1f, topPos.y - 1f))
                        drawCircle(Color.White.copy(alpha = 0.78f), radius = 1.8f, center = Offset(x - 1f, botPos.y - 1f))
                    }
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = N64NightIndigo,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        translationX = 3f
                        translationY = 4f
                    }
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = KazooElectricCyan,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Chunky beveled N64 panel with inner sheen, corner brass rivets, and rich plum-violet gradient
 * (replaces bland monochrome Material cards across menus!).
 */
@Composable
fun N64BeveledPanel(
    borderColor: Color = CollectibleTokenGold,
    shimmer: Boolean = false,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shimmerProgress = if (shimmer) {
        val inf = rememberInfiniteTransition(label = "panel_shimmer")
        inf.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_sweep"
        ).value
    } else -1f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0E0720))
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF331D5E), N64CabinetPlum, Color(0xFF170D33))
                )
            )
            .border(2.5.dp, borderColor, RoundedCornerShape(18.dp))
            .drawBehind {
                // Glossy top rim bevel + 4 brass rivets
                drawLine(
                    color = Color.White.copy(alpha = if (shimmer) 0.36f else 0.24f),
                    start = Offset(14.dp.toPx(), 3.dp.toPx()),
                    end = Offset(size.width - 14.dp.toPx(), 3.dp.toPx()),
                    strokeWidth = if (shimmer) 3.2f else 2.5f
                )
                if (shimmer && shimmerProgress > -0.4f) {
                    val sweepX = size.width * shimmerProgress
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(sweepX - size.height * 0.45f, size.height),
                        end = Offset(sweepX + size.height * 0.45f, 0f),
                        strokeWidth = 54f
                    )
                    drawLine(
                        color = borderColor.copy(alpha = 0.20f),
                        start = Offset(sweepX - size.height * 0.45f + 22f, size.height),
                        end = Offset(sweepX + size.height * 0.45f + 22f, 0f),
                        strokeWidth = 18f
                    )
                }
                val inset = 9.dp.toPx()
                listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset)
                ).forEach { pt ->
                    drawCircle(Color(0xFF100720), radius = 4.0f, center = pt)
                    drawCircle(borderColor.copy(alpha = 0.65f), radius = 3.1f, center = pt)
                    drawCircle(Color.White.copy(alpha = 0.45f), radius = 1.1f, center = Offset(pt.x - 0.9f, pt.y - 0.9f))
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Sculpted circular 3D N64 Enamel Pin / Charm Badge for Relics (zero square boxes!).
 */
@Composable
fun N64RelicCharmBadge(
    primaryColor: Color,
    discovered: Boolean = true,
    eyeScale: Float = 1.0f,
    sizeDp: Dp = 48.dp
) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val r = size.minDimension * 0.48f
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        // Gold brass pin rim
        drawCircle(
            brush = Brush.radialGradient(
                listOf(CollectibleTokenGold, Color(0xFF9C6900)),
                center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                radius = r * 1.25f
            ),
            radius = r,
            center = c
        )
        // Sculpted domed enamel center
        val domeColor = if (discovered) primaryColor else N64ShelfViolet
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(
                        (domeColor.red + 0.28f).coerceAtMost(1f),
                        (domeColor.green + 0.28f).coerceAtMost(1f),
                        (domeColor.blue + 0.28f).coerceAtMost(1f)
                    ),
                    domeColor,
                    Color(domeColor.red * 0.5f, domeColor.green * 0.5f, domeColor.blue * 0.5f)
                ),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.1f
            ),
            radius = r * 0.84f,
            center = c
        )
        // Specular enamel crescent
        drawCircle(
            color = Color.White.copy(alpha = 0.34f),
            radius = r * 0.26f,
            center = Offset(c.x - r * 0.28f, c.y - r * 0.30f)
        )
        drawGooglyEyes(
            center = Offset(c.x, c.y + r * 0.04f),
            eyeRadius = r * 0.31f,
            mood = if (discovered) EyeMood.HAPPY else EyeMood.GRUMPY,
            eyeScale = eyeScale
        )
    }
}

/**
 * Unique Banjo/Conker Character Portrait Renderer!
 * Uses pre-rendered N64 3D CGI portrait artwork for Clink, Ka-Ching & Madam Glitchelda,
 * and bespoke sculpted multi-part cartoon silhouettes (chef toque, badger stripes, soda dome,
 * crowned mascot boss, living cabinet marquee) for every other NPC—ZERO flat squares!
 */
@Composable
fun N64CharacterPortrait(
    speaker: VoiceSpeaker,
    isTalking: Boolean,
    eyeScale: Float = 1.0f,
    sizeDp: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val cgiDrawable = when (speaker) {
        VoiceSpeaker.CLINK -> R.drawable.img_clink_portrait_1798728744011
        VoiceSpeaker.KACHING -> R.drawable.img_kaching_portrait_1798728744702
        VoiceSpeaker.GLITCHELDA -> R.drawable.img_glitchelda_intercom_1798726958407
        else -> null
    }
    val frameColor = when (speaker) {
        VoiceSpeaker.CLINK -> CollectibleTokenGold
        VoiceSpeaker.KACHING -> TikiJungleOrange
        VoiceSpeaker.GLITCHELDA -> WitchGlitchLime
        VoiceSpeaker.SLOTH_CHEF -> JiggyVictoryGreen
        VoiceSpeaker.BOSS_MASCOT -> ChompingBombRed
        else -> KazooElectricCyan
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(N64NightIndigo)
            .border(3.dp, frameColor, CircleShape)
    ) {
        if (cgiDrawable != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(cgiDrawable) else null
            AsyncImage(
                model = cgiDrawable,
                contentDescription = speaker.name,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.54f
                // Warm studio rim backdrop
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(frameColor.copy(alpha = 0.45f), N64NightIndigo),
                        center = Offset(cx, cy),
                        radius = w * 0.65f
                    )
                )
                when (speaker) {
                    VoiceSpeaker.SLOTH_CHEF -> {
                        // Tall pleated white Chef Toque hat!
                        drawCircle(WarmPaperCream, radius = w * 0.16f, center = Offset(cx - w * 0.14f, h * 0.24f))
                        drawCircle(WarmPaperCream, radius = w * 0.18f, center = Offset(cx, h * 0.20f))
                        drawCircle(WarmPaperCream, radius = w * 0.16f, center = Offset(cx + w * 0.14f, h * 0.24f))
                        // Shaggy sloth face + cream snout
                        drawCircle(Color(0xFF8C6244), radius = w * 0.30f, center = Offset(cx, cy + h * 0.06f))
                        drawOval(WarmPaperCream, Offset(cx - w * 0.22f, cy + h * 0.04f), Size(w * 0.44f, h * 0.24f))
                        drawOval(Color(0xFF2B1810), Offset(cx - w * 0.07f, cy + h * 0.07f), Size(w * 0.14f, h * 0.08f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.02f), w * 0.12f, mood = EyeMood.DEADPAN_CYNICAL, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.BADGER_RIVAL, VoiceSpeaker.RACCOON_SHADY -> {
                        // Pointed animal ears + striped badger/raccoon bandit mask + backwards cap!
                        val leftEar = Path().apply {
                            moveTo(cx - w * 0.28f, cy - h * 0.12f)
                            lineTo(cx - w * 0.34f, h * 0.16f)
                            lineTo(cx - w * 0.10f, cy - h * 0.22f)
                            close()
                        }
                        val rightEar = Path().apply {
                            moveTo(cx + w * 0.28f, cy - h * 0.12f)
                            lineTo(cx + w * 0.34f, h * 0.16f)
                            lineTo(cx + w * 0.10f, cy - h * 0.22f)
                            close()
                        }
                        drawPath(leftEar, Color(0xFF3E3554))
                        drawPath(rightEar, Color(0xFF3E3554))
                        // Head oval
                        drawOval(Color(0xFFDDE2EE), Offset(cx - w * 0.30f, cy - h * 0.22f), Size(w * 0.60f, h * 0.54f))
                        // Bandit fur mask
                        drawOval(Color(0xFF231D34), Offset(cx - w * 0.28f, cy - h * 0.12f), Size(w * 0.56f, h * 0.22f))
                        // Backwards neon snapback cap!
                        drawArc(MascotBerryMagenta, 180f, 180f, true, Offset(cx - w * 0.28f, h * 0.16f), Size(w * 0.56f, h * 0.28f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.02f), w * 0.12f, mood = EyeMood.CHEEKY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.BOSS_MASCOT -> {
                        // Jeweled Gold Crown + Metallic Crimson Bumper Boss Head!
                        val crown = Path().apply {
                            moveTo(cx - w * 0.26f, h * 0.34f)
                            lineTo(cx - w * 0.22f, h * 0.12f)
                            lineTo(cx - w * 0.08f, h * 0.24f)
                            lineTo(cx, h * 0.08f)
                            lineTo(cx + w * 0.08f, h * 0.24f)
                            lineTo(cx + w * 0.22f, h * 0.12f)
                            lineTo(cx + w * 0.26f, h * 0.34f)
                            close()
                        }
                        drawPath(crown, CollectibleTokenGold)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(ChompingBombRed, Color(0xFF7A0D18))),
                            radius = w * 0.30f,
                            center = Offset(cx, cy + h * 0.08f)
                        )
                        drawGooglyEyes(Offset(cx, cy + h * 0.03f), w * 0.13f, mood = EyeMood.ANGRY, eyeScale = eyeScale)
                    }
                    else -> {
                        // Domed Chrome Soda/Cabinet Prop with glowing visor & straw/antenna!
                        drawLine(CollectibleTokenGold, Offset(cx, h * 0.10f), Offset(cx + w * 0.16f, h * 0.24f), strokeWidth = 5f)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(KazooElectricCyan, Color(0xFF0A4B78))),
                            radius = w * 0.30f,
                            center = Offset(cx, cy + h * 0.06f)
                        )
                        drawGooglyEyes(Offset(cx, cy + h * 0.02f), w * 0.13f, mood = EyeMood.HAPPY, eyeScale = eyeScale)
                    }
                }
                // Animated chattering cartoon mouth
                val mouthH = if (isTalking) h * 0.13f else h * 0.05f
                drawOval(
                    color = N64NightIndigo,
                    topLeft = Offset(cx - w * 0.14f, h * 0.72f),
                    size = Size(w * 0.28f, mouthH)
                )
            }
        }
    }
}

/**
 * Draws signature Banjo-Kazooie / Conker inspired oversized 2-layer expressive googly eyes
 * whose pupils dynamically track a target point on screen!
 */
fun DrawScope.drawGooglyEyes(
    center: Offset,
    eyeRadius: Float,
    separation: Float = eyeRadius * 2.05f,
    lookTarget: Offset? = null,
    mood: EyeMood = EyeMood.CHEEKY,
    eyeScale: Float = 1.0f
) {
    val r = (eyeRadius * eyeScale).coerceAtLeast(3f)
    val sep = separation * eyeScale
    val leftCenter = Offset(center.x - sep * 0.5f, center.y)
    val rightCenter = Offset(center.x + sep * 0.5f, center.y)

    listOf(leftCenter to true, rightCenter to false).forEach { (eyePos, isLeft) ->
        drawCircle(color = Color(0xFF0E0820), radius = r * 1.18f, center = eyePos)
        drawCircle(color = Color(0xFFF6F4FF), radius = r, center = eyePos)
        drawCircle(
            color = Color.White,
            radius = r * 0.82f,
            center = Offset(eyePos.x - r * 0.12f, eyePos.y - r * 0.12f)
        )

        val pupilOffset = if (mood == EyeMood.DIZZY) {
            val dir = if (isLeft) 1f else -1f
            Offset(r * 0.28f * dir, -r * 0.22f * dir)
        } else if (lookTarget != null) {
            val angle = atan2(lookTarget.y - eyePos.y, lookTarget.x - eyePos.x)
            val dist = (r * 0.36f)
            Offset(cos(angle) * dist, sin(angle) * dist)
        } else {
            Offset(0f, r * 0.08f)
        }

        val pupilCenter = eyePos + pupilOffset
        drawCircle(color = Color(0xFF110A24), radius = r * 0.48f, center = pupilCenter)
        drawCircle(
            color = Color.White,
            radius = r * 0.17f,
            center = Offset(pupilCenter.x - r * 0.14f, pupilCenter.y - r * 0.14f)
        )

        when (mood) {
            EyeMood.ANGRY -> {
                val tilt = if (isLeft) r * 0.42f else -r * 0.42f
                drawLine(
                    color = Color(0xFF120824),
                    start = Offset(eyePos.x - r * 0.9f, eyePos.y - r * 0.95f - tilt * 0.5f),
                    end = Offset(eyePos.x + r * 0.9f, eyePos.y - r * 0.95f + tilt * 0.5f),
                    strokeWidth = (r * 0.38f).coerceAtLeast(2.5f)
                )
            }
            EyeMood.GRUMPY -> {
                drawArc(
                    color = Color(0xFF4B3578),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(eyePos.x - r, eyePos.y - r),
                    size = Size(r * 2f, r * 1.4f)
                )
            }
            EyeMood.CHEEKY -> {
                val lift = if (isLeft) -r * 0.2f else r * 0.15f
                drawLine(
                    color = Color(0xFF190E36),
                    start = Offset(eyePos.x - r * 0.8f, eyePos.y - r * 1.1f + lift),
                    end = Offset(eyePos.x + r * 0.8f, eyePos.y - r * 1.1f - lift),
                    strokeWidth = (r * 0.3f).coerceAtLeast(2f)
                )
            }
            EyeMood.DEADPAN_CYNICAL -> {
                drawRect(
                    color = Color(0xFF5D3A8A),
                    topLeft = Offset(eyePos.x - r, eyePos.y - r),
                    size = Size(r * 2f, r * 0.92f)
                )
                drawLine(
                    color = Color(0xFF120824),
                    start = Offset(eyePos.x - r, eyePos.y - r * 0.08f),
                    end = Offset(eyePos.x + r, eyePos.y - r * 0.08f),
                    strokeWidth = 2.5f
                )
            }
            else -> Unit
        }
    }
}

/**
 * Draws a spinning chunky 3D Gold Quarter Token for HUD counters!
 */
fun DrawScope.drawSpinning3DToken(
    center: Offset,
    radius: Float,
    spinPhase: Float
) {
    val xSquash = (cos(spinPhase).let { kotlin.math.abs(it) } * 0.72f + 0.28f)
    drawOval(
        color = Color(0xFFA67400),
        topLeft = Offset(center.x - radius * xSquash - 3f, center.y - radius),
        size = Size(radius * 2f * xSquash + 6f, radius * 2f)
    )
    drawOval(
        color = CollectibleTokenGold,
        topLeft = Offset(center.x - radius * xSquash, center.y - radius),
        size = Size(radius * 2f * xSquash, radius * 2f)
    )
    drawOval(
        color = Color(0xFFFFEE88),
        topLeft = Offset(center.x - radius * 0.52f * xSquash, center.y - radius * 0.52f),
        size = Size(radius * 1.04f * xSquash, radius * 1.04f),
        style = Stroke(width = (radius * 0.18f).coerceAtLeast(2f))
    )
}

/**
 * Wraps mini-game and boss arenas in a curved 90s CRT arcade monitor frame with
 * configurable scanlines, phosphor rim bloom, and Boss Sabotage glitch overlays.
 */
@Composable
fun CurvedCrtFrame(
    scanlineIntensity: Float,
    curvatureGlow: Float,
    glitchActive: Boolean = false,
    reversedControlsActive: Boolean = false,
    accentColor: Color = KazooElectricCyan,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cornerDp = (16f + curvatureGlow * 14f).dp
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerDp))
            .background(Color(0xFF090514))
            .border(
                width = 4.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.90f),
                        MascotBerryMagenta.copy(alpha = 0.70f),
                        CollectibleTokenGold.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(cornerDp)
            )
    ) {
        content()

        Canvas(modifier = Modifier.fillMaxSize()) {
            val alpha = scanlineIntensity.coerceIn(0f, 0.55f)
            if (alpha > 0.01f) {
                var y = 0f
                val step = 6.dp.toPx()
                while (y < size.height) {
                    drawLine(
                        color = Color.Black.copy(alpha = alpha * 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.6f
                    )
                    y += step
                }
            }
            if (curvatureGlow > 0.02f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            accentColor.copy(alpha = 0.12f * curvatureGlow),
                            Color(0x9905020C)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = maxOf(size.width, size.height) * 0.68f
                    ),
                    size = size,
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Curved upper-left CRT glass specular crescent reflection
                val glarePath = Path().apply {
                    moveTo(size.width * 0.05f, size.height * 0.04f)
                    lineTo(size.width * 0.42f, size.height * 0.04f)
                    quadraticTo(size.width * 0.14f, size.height * 0.09f, size.width * 0.05f, size.height * 0.28f)
                    close()
                }
                drawPath(
                    path = glarePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.14f * curvatureGlow).coerceAtMost(0.18f)),
                            accentColor.copy(alpha = (0.06f * curvatureGlow).coerceAtMost(0.08f)),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.35f, size.height * 0.26f)
                    )
                )
                // 4 subtle arcade monitor bezel corner bolts
                val boltInset = 11.dp.toPx()
                listOf(
                    Offset(boltInset, boltInset),
                    Offset(size.width - boltInset, boltInset),
                    Offset(boltInset, size.height - boltInset),
                    Offset(size.width - boltInset, size.height - boltInset)
                ).forEach { pt ->
                    drawCircle(Color(0x990A0714), radius = 4.2f, center = pt)
                    drawCircle(Color(0x668C96B8), radius = 2.6f, center = pt)
                    drawLine(
                        color = Color(0x88100A20),
                        start = Offset(pt.x - 1.8f, pt.y - 1.2f),
                        end = Offset(pt.x + 1.8f, pt.y + 1.2f),
                        strokeWidth = 1.2f
                    )
                }
            }
            if (glitchActive) {
                for (band in 0..5) {
                    val bandY = ((System.currentTimeMillis() / 25L + band * 137L) % size.height.toLong().coerceAtLeast(1L)).toFloat()
                    drawRect(
                        color = WitchGlitchLime.copy(alpha = 0.22f),
                        topLeft = Offset(0f, bandY),
                        size = Size(size.width, 14.dp.toPx())
                    )
                }
            }
        }

        if (reversedControlsActive) {
            Surface(
                color = ChompingBombRed.copy(alpha = 0.92f),
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Text(
                    text = "BOSS HEX: CONTROLS FLIPPED!",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Classic Banjo-Kazooie / Conker dialogue banner with bouncing squash-and-stretch
 * CGI/sculpted character portrait and pitch-varied syllable voice grunts!
 */
@Composable
fun N64DialogueBanner(
    speakerName: String,
    speaker: VoiceSpeaker,
    line: String,
    accentColor: Color = MascotBerryMagenta,
    eyeScale: Float = 1.0f,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var visibleChars by remember(line, speakerName) { mutableIntStateOf(0) }

    LaunchedEffect(line, speakerName) {
        visibleChars = 0
        var idx = 0
        while (idx < line.length) {
            idx = (idx + 2).coerceAtMost(line.length)
            visibleChars = idx
            if (idx % 4 == 0 || idx == 2) {
                N64SoundEngine.playVoiceGrunt(speaker, idx / 2)
            }
            delay(34L)
        }
    }

    val isTalking = visibleChars < line.length
    val infinite = rememberInfiniteTransition(label = "portrait_talk")
    val talkBounce by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.11f,
        animationSpec = infiniteRepeatable(
            animation = tween(115, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "squash_stretch"
    )
    val scaleY = if (isTalking) talkBounce else 1f
    val scaleX = if (isTalking) (2f - talkBounce) else 1f

    N64BeveledPanel(
        borderColor = accentColor,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onDismiss != null) {
                    Modifier.clickable {
                        N64SoundEngine.playMenuMove()
                        if (visibleChars < line.length) visibleChars = line.length
                        else onDismiss()
                    }
                } else Modifier
            )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            N64CharacterPortrait(
                speaker = speaker,
                isTalking = isTalking,
                eyeScale = eyeScale,
                sizeDp = 62.dp,
                modifier = Modifier.graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                }
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = speakerName.uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = accentColor
                    )
                    if (onDismiss != null) {
                        Text(
                            text = if (isTalking) "TAP >>" else "OK",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmPaperCream.copy(alpha = 0.78f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = line.take(visibleChars),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = WarmPaperCream
                )
            }
        }
    }
}

/**
 * Theatrical N64 circular token silhouette iris-wipe transition overlay.
 */
@Composable
fun SpinningIrisWipeOverlay(
    wipeTriggerKey: Int,
    modifier: Modifier = Modifier
) {
    var active by remember { mutableIntStateOf(0) }
    LaunchedEffect(wipeTriggerKey) {
        if (wipeTriggerKey > 0) {
            active = 1
            delay(260L)
            active = 0
        }
    }
    val radiusFraction by animateFloatAsState(
        targetValue = if (active == 1) 0.18f else 1.45f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "iris_radius"
    )
    AnimatedVisibility(visible = radiusFraction < 1.38f, modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = maxOf(size.width, size.height) * 0.85f
            val r = (maxR * radiusFraction).coerceAtLeast(1f)
            val hole = Path().apply {
                addOval(
                    Rect(
                        left = size.width * 0.5f - r,
                        top = size.height * 0.5f - r,
                        right = size.width * 0.5f + r,
                        bottom = size.height * 0.5f + r
                    )
                )
            }
            clipPath(hole, clipOp = ClipOp.Difference) {
                drawRect(color = N64NightIndigo)
            }
            drawCircle(
                color = CollectibleTokenGold,
                radius = r,
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                style = Stroke(width = 6.dp.toPx())
            )
        }
    }
}

/**
 * Celebratory Banjo & Conker N64 confetti ribbon & twinkling star cascade
 * layered behind victory, jackpot ticket dispenser, and Rare/Boss Relic Draft screens.
 */
@Composable
fun N64VictoryConfettiCanvas(
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "victory_confetti")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )
    val palette = remember {
        listOf(
            CollectibleTokenGold,
            MascotBerryMagenta,
            KazooElectricCyan,
            JiggyVictoryGreen,
            TikiJungleOrange,
            WarmPaperCream
        )
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val count = 34
        for (i in 0 until count) {
            val seedX = ((i * 73 + 19) % 100) / 100f
            val speed = 0.72f + (i % 5) * 0.14f
            val yFrac = ((phase * speed + i * 0.137f) % 1.15f) - 0.08f
            val sway = sin(phase * 6.283f * (1f + (i % 3) * 0.5f) + i * 1.1f) * 26f
            val x = size.width * seedX + sway
            val y = size.height * yFrac
            val col = palette[i % palette.size].copy(alpha = 0.68f)
            val rot = (phase * 360f * (if (i % 2 == 0) 1f else -1f) + i * 47f) % 360f
            if (i % 4 == 0) {
                // Twinkling golden diamond star
                val s = 7f + (i % 3) * 2.5f
                rotate(rot, pivot = Offset(x, y)) {
                    drawRect(
                        color = col,
                        topLeft = Offset(x - s * 0.5f, y - s * 0.5f),
                        size = Size(s, s)
                    )
                }
            } else {
                // Tumbling paper confetti ribbon
                val w = 11f + (i % 3) * 3f
                val h = 5f + (i % 2) * 2.5f
                rotate(rot, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x - w * 0.5f, y - h * 0.5f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(2.5f, 2.5f)
                    )
                }
            }
        }
    }
}

