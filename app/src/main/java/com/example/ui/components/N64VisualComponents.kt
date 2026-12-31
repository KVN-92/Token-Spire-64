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
import com.example.ui.theme.BanjoCobalt
import com.example.ui.theme.CarnivalCream
import com.example.ui.theme.CartoonInkOutline
import com.example.ui.theme.CarvedHoneyOak
import com.example.ui.theme.ChompingBombRed
import com.example.ui.theme.CollectibleGoldDark
import com.example.ui.theme.CollectibleTokenGold
import com.example.ui.theme.JiggyVictoryGreen
import com.example.ui.theme.KazooElectricCyan
import com.example.ui.theme.KazooieCrimson
import com.example.ui.theme.MascotBerryMagenta
import com.example.ui.theme.N64CabinetPlum
import com.example.ui.theme.N64NightIndigo
import com.example.ui.theme.N64ShelfViolet
import com.example.ui.theme.RichWalnutPanel
import com.example.ui.theme.SpiralEmerald
import com.example.ui.theme.StorybookMahogany
import com.example.ui.theme.SunnySkyAzure
import com.example.ui.theme.TavernAmber
import com.example.ui.theme.TikiJungleOrange
import com.example.ui.theme.WarmPaperCream
import com.example.ui.theme.WarmTimberTrim
import com.example.ui.theme.WitchGlitchLime
import kotlinx.coroutines.delay
import kotlin.math.PI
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
 * Animated Rareware Storybook Full-Screen Backdrop with warm golden sunbeams,
 * drifting painted honeycomb medallions, cozy lantern motes, and stylized sky-to-timber gradient!
 */
@Composable
fun RarewareStorybookBackdrop(
    topColor: Color = Color(0xFF472518),
    midColor: Color = StorybookMahogany,
    bottomColor: Color = Color(0xFF1A0D09),
    accentColor: Color = CollectibleTokenGold,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "storybook_bg")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "bg_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, midColor, bottomColor)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sunCenter = Offset(w * 0.5f, h * 0.14f)
            // Soft warm radial carnival spotlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent),
                    center = sunCenter,
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = sunCenter
            )
            // Rotating storybook sunburst rays
            val rayCount = 12
            val baseAngle = drift * 360f
            for (i in 0 until rayCount) {
                val a1 = ((baseAngle + i * (360f / rayCount)) * PI / 180.0).toFloat()
                val a2 = ((baseAngle + i * (360f / rayCount) + 11f) * PI / 180.0).toFloat()
                val rayLen = maxOf(w, h) * 1.1f
                val path = Path().apply {
                    moveTo(sunCenter.x, sunCenter.y)
                    lineTo(sunCenter.x + cos(a1) * rayLen, sunCenter.y + sin(a1) * rayLen)
                    lineTo(sunCenter.x + cos(a2) * rayLen, sunCenter.y + sin(a2) * rayLen)
                    close()
                }
                drawPath(path, color = accentColor.copy(alpha = 0.045f))
            }
            // Slowly floating golden honeycomb hexagons & warm firefly lantern motes
            for (i in 0 until 9) {
                val xFrac = ((i * 0.19f + drift * (0.25f + (i % 3) * 0.08f)) % 1.12f) - 0.06f
                val yFrac = ((i * 0.13f + 0.09f) % 0.92f) + sin(drift * 6.283f + i) * 0.025f
                val cx = w * xFrac
                val cy = h * yFrac
                val r = 16f + (i % 4) * 9f
                val hex = Path().apply {
                    for (k in 0..5) {
                        val ang = (k * 60f + drift * 90f * if (i % 2 == 0) 1f else -1f) * PI.toFloat() / 180f
                        val px = cx + cos(ang) * r
                        val py = cy + sin(ang) * r
                        if (k == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(hex, color = accentColor.copy(alpha = 0.07f), style = Stroke(width = 2.4f))
                drawCircle(
                    color = CollectibleTokenGold.copy(alpha = 0.14f),
                    radius = 3.5f + (i % 3),
                    center = Offset(w * ((1f - xFrac).coerceIn(0f, 1f)), h * ((yFrac + 0.2f) % 1f))
                )
            }
        }
        content()
    }
}

/**
 * Scalloped red-and-cream 90s mall carnival awning trim for Shop & Food Court headers!
 */
@Composable
fun CarnivalAwningTrim(
    stripeColorA: Color = KazooieCrimson,
    stripeColorB: Color = CarnivalCream,
    heightDp: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
    ) {
        val count = 12
        val sw = size.width / count
        for (i in 0 until count) {
            val col = if (i % 2 == 0) stripeColorA else stripeColorB
            val left = i * sw
            drawRect(
                color = col,
                topLeft = Offset(left, 0f),
                size = Size(sw + 0.8f, size.height * 0.62f)
            )
            drawCircle(
                color = CartoonInkOutline,
                radius = sw * 0.50f,
                center = Offset(left + sw * 0.5f, size.height * 0.64f)
            )
            drawCircle(
                color = col,
                radius = sw * 0.45f,
                center = Offset(left + sw * 0.5f, size.height * 0.60f)
            )
        }
    }
}

/**
 * Tactile Rareware N64 glossy 3D-extruded arcade toy button with bold cartoon ink outline,
 * chunky bottom lip, specular top candy gleam, spring press bounce, haptics, and N64 SFX!
 */
@Composable
fun N64ArcadeButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color = Color.White,
    borderColor: Color = CollectibleTokenGold,
    enabled: Boolean = true,
    sfxStyle: MenuSfxStyle = MenuSfxStyle.CONFIRM,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 540f),
        label = "n64_btn_scale"
    )
    val effectiveBase = if (enabled) containerColor else Color(0xFF56433A)
    val darkLip = Color(
        red = effectiveBase.red * 0.42f,
        green = effectiveBase.green * 0.42f,
        blue = effectiveBase.blue * 0.42f,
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
            .clip(RoundedCornerShape(20.dp))
            .background(CartoonInkOutline)
            .padding(2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(darkLip)
            .padding(bottom = if (pressed && enabled) 2.dp else 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(listOf(lightTop, effectiveBase, effectiveBase.copy(alpha = 0.92f)))
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        if (enabled) borderColor else Color.White.copy(alpha = 0.20f),
                        if (enabled) borderColor.copy(alpha = 0.55f) else Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .drawBehind {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (enabled) 0.36f else 0.08f), Color.Transparent)
                    ),
                    topLeft = Offset(size.width * 0.04f, size.height * 0.07f),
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
 * Animated Rareware Carved-Timber & Brass Carnival Marquee Plaque with warm chasing
 * incandescent bulbs, bold cartoon outline, and chunky drop-shadow title!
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
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "bulb_chase"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CartoonInkOutline)
            .padding(2.5.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF6B361F), CarvedHoneyOak, Color(0xFF5A2A1A))
                )
            )
            .border(3.dp, accentColor, RoundedCornerShape(19.dp))
            .drawBehind {
                // Carved woodgrain & carnival sheen bands
                for (g in 1..4) {
                    val gy = size.height * (g * 0.20f)
                    drawLine(
                        color = CartoonInkOutline.copy(alpha = 0.16f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy + (if (g % 2 == 0) 4f else -3f)),
                        strokeWidth = 2.4f
                    )
                }
                drawLine(
                    color = accentColor.copy(alpha = 0.16f),
                    start = Offset(0f, size.height),
                    end = Offset(size.width * 0.42f, 0f),
                    strokeWidth = 36f
                )
                drawLine(
                    color = SunnySkyAzure.copy(alpha = 0.11f),
                    start = Offset(size.width * 0.58f, size.height),
                    end = Offset(size.width, 0f),
                    strokeWidth = 26f
                )
                // Animated chasing warm incandescent carnival bulbs
                val count = 13
                for (i in 0 until count) {
                    val x = size.width * (0.05f + i * (0.90f / (count - 1)))
                    val lit = sin(bulbPhase + i * 0.85f) > 0f
                    val col = if (lit) CollectibleTokenGold else accentColor.copy(alpha = 0.28f)
                    val topPos = Offset(x, 6.5.dp.toPx())
                    val botPos = Offset(x, size.height - 6.5.dp.toPx())
                    if (lit) {
                        drawCircle(CollectibleTokenGold.copy(alpha = 0.30f), radius = 9.5f, center = topPos)
                        drawCircle(CollectibleTokenGold.copy(alpha = 0.30f), radius = 9.5f, center = botPos)
                    }
                    drawCircle(col, radius = if (lit) 4.4f else 2.8f, center = topPos)
                    drawCircle(col, radius = if (lit) 4.4f else 2.8f, center = botPos)
                    if (lit) {
                        drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.8f, center = Offset(x - 1f, topPos.y - 1f))
                        drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.8f, center = Offset(x - 1f, botPos.y - 1f))
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CartoonInkOutline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        translationX = 3f
                        translationY = 4f
                    }
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = CarnivalCream,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Carved Honey-Oak Storybook Wooden Signboard Panel with bold ink outline,
 * subtle horizontal painted woodgrain streaks, hammered brass corner rivets,
 * and optional playful storybook tilt!
 */
@Composable
fun N64BeveledPanel(
    borderColor: Color = CollectibleTokenGold,
    shimmer: Boolean = false,
    tiltDegrees: Float = 0f,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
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
            .graphicsLayer { rotationZ = tiltDegrees }
            .clip(RoundedCornerShape(22.dp))
            .background(CartoonInkOutline)
            .padding(start = 2.dp, top = 2.dp, end = 2.dp, bottom = 5.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(
                Brush.verticalGradient(
                    listOf(RichWalnutPanel, CarvedHoneyOak, Color(0xFF311A10))
                )
            )
            .border(2.5.dp, borderColor, RoundedCornerShape(19.dp))
            .drawBehind {
                // Warm painted woodgrain streaks
                for (i in 1..4) {
                    val y = size.height * (i * 0.21f)
                    drawLine(
                        color = CartoonInkOutline.copy(alpha = 0.14f),
                        start = Offset(8f, y),
                        end = Offset(size.width - 8f, y + if (i % 2 == 0) 3f else -3f),
                        strokeWidth = 2.2f
                    )
                }
                // Warm specular timber rim highlight
                drawLine(
                    color = CarnivalCream.copy(alpha = if (shimmer) 0.36f else 0.22f),
                    start = Offset(14.dp.toPx(), 3.dp.toPx()),
                    end = Offset(size.width - 14.dp.toPx(), 3.dp.toPx()),
                    strokeWidth = if (shimmer) 3.4f else 2.6f
                )
                if (shimmer && shimmerProgress > -0.4f) {
                    val sweepX = size.width * shimmerProgress
                    drawLine(
                        color = Color.White.copy(alpha = 0.15f),
                        start = Offset(sweepX - size.height * 0.45f, size.height),
                        end = Offset(sweepX + size.height * 0.45f, 0f),
                        strokeWidth = 54f
                    )
                    drawLine(
                        color = borderColor.copy(alpha = 0.22f),
                        start = Offset(sweepX - size.height * 0.45f + 22f, size.height),
                        end = Offset(sweepX + size.height * 0.45f + 22f, 0f),
                        strokeWidth = 18f
                    )
                }
                // 4 hammered brass rivets
                val inset = 8.5.dp.toPx()
                listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset)
                ).forEach { pt ->
                    drawCircle(CartoonInkOutline, radius = 4.4f, center = pt)
                    drawCircle(borderColor.copy(alpha = 0.78f), radius = 3.2f, center = pt)
                    drawCircle(Color.White.copy(alpha = 0.55f), radius = 1.2f, center = Offset(pt.x - 0.9f, pt.y - 0.9f))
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
 * Sculpted circular 3D N64 Enamel Pin / Charm Badge for Relics!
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
        drawCircle(color = CartoonInkOutline, radius = r, center = c)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(CollectibleTokenGold, CollectibleGoldDark),
                center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                radius = r * 1.2f
            ),
            radius = r * 0.94f,
            center = c
        )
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
                    Color(domeColor.red * 0.48f, domeColor.green * 0.48f, domeColor.blue * 0.48f)
                ),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.1f
            ),
            radius = r * 0.80f,
            center = c
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.36f),
            radius = r * 0.25f,
            center = Offset(c.x - r * 0.26f, c.y - r * 0.28f)
        )
        drawGooglyEyes(
            center = Offset(c.x, c.y + r * 0.04f),
            eyeRadius = r * 0.30f,
            mood = if (discovered) EyeMood.HAPPY else EyeMood.GRUMPY,
            eyeScale = eyeScale
        )
    }
}

/**
 * Unique Banjo/Conker Character Portrait Renderer!
 * Renders bespoke sculpted animated cartoon faces for ALL 5 new Friendly NPCs,
 * ALL 3 Zone Bosses, ALL 4 Elite Wardens, plus CGI portraits for Clink, Ka-Ching & Glitchelda!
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
        VoiceSpeaker.KACHING -> TavernAmber
        VoiceSpeaker.GLITCHELDA -> WitchGlitchLime
        VoiceSpeaker.SLOTH_CHEF -> SpiralEmerald
        VoiceSpeaker.BARNABY_BEAR -> TavernAmber
        VoiceSpeaker.PIP_FOX -> BanjoCobalt
        VoiceSpeaker.TOBY_TOAD -> SpiralEmerald
        VoiceSpeaker.MIMI_OWL -> CollectibleTokenGold
        VoiceSpeaker.SPARKS_FUSE -> SunnySkyAzure
        VoiceSpeaker.BOSS_BUMPER_BELLY, VoiceSpeaker.BOSS_MASCOT -> KazooieCrimson
        VoiceSpeaker.BOSS_GRABBY_PAWS -> BanjoCobalt
        VoiceSpeaker.WARDEN_FLIPPER -> Color(0xFFB86BFF)
        VoiceSpeaker.WARDEN_QUACKS -> TavernAmber
        VoiceSpeaker.WARDEN_PUCKZILLA -> SunnySkyAzure
        VoiceSpeaker.WARDEN_SLAMDUNK -> KazooieCrimson
        else -> BanjoCobalt
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(CartoonInkOutline)
            .padding(2.dp)
            .clip(CircleShape)
            .background(StorybookMahogany)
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
                // Warm Rareware studio rim backdrop
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(frameColor.copy(alpha = 0.48f), StorybookMahogany),
                        center = Offset(cx, cy),
                        radius = w * 0.68f
                    )
                )

                when (speaker) {
                    VoiceSpeaker.BARNABY_BEAR -> {
                        // Round cinnamon bear ears + honey inner ears
                        drawCircle(Color(0xFF7B4423), w * 0.13f, Offset(cx - w * 0.25f, h * 0.26f))
                        drawCircle(Color(0xFFD69A5E), w * 0.07f, Offset(cx - w * 0.25f, h * 0.26f))
                        drawCircle(Color(0xFF7B4423), w * 0.13f, Offset(cx + w * 0.25f, h * 0.26f))
                        drawCircle(Color(0xFFD69A5E), w * 0.07f, Offset(cx + w * 0.25f, h * 0.26f))
                        // Cozy bear head + snout + red bowtie
                        drawCircle(Color(0xFF9C592C), w * 0.30f, Offset(cx, cy + h * 0.04f))
                        drawOval(Color(0xFFF0C68C), Offset(cx - w * 0.18f, cy + h * 0.04f), Size(w * 0.36f, h * 0.22f))
                        drawOval(CartoonInkOutline, Offset(cx - w * 0.08f, cy + h * 0.04f), Size(w * 0.16f, h * 0.09f))
                        // Cheerful red bowtie at bottom
                        drawCircle(KazooieCrimson, w * 0.07f, Offset(cx - w * 0.08f, h * 0.87f))
                        drawCircle(KazooieCrimson, w * 0.07f, Offset(cx + w * 0.08f, h * 0.87f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.04f), w * 0.12f, mood = EyeMood.HAPPY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.PIP_FOX -> {
                        // Tall orange fox ears with cream tips
                        val lEar = Path().apply {
                            moveTo(cx - w * 0.28f, cy - h * 0.08f)
                            lineTo(cx - w * 0.34f, h * 0.12f)
                            lineTo(cx - w * 0.08f, cy - h * 0.20f)
                            close()
                        }
                        val rEar = Path().apply {
                            moveTo(cx + w * 0.28f, cy - h * 0.08f)
                            lineTo(cx + w * 0.34f, h * 0.12f)
                            lineTo(cx + w * 0.08f, cy - h * 0.20f)
                            close()
                        }
                        drawPath(lEar, Color(0xFFE86A1E))
                        drawPath(rEar, Color(0xFFE86A1E))
                        // Orange fox head + cream cheeks + racing visor!
                        drawOval(Color(0xFFE86A1E), Offset(cx - w * 0.30f, cy - h * 0.18f), Size(w * 0.60f, h * 0.50f))
                        drawOval(CarnivalCream, Offset(cx - w * 0.24f, cy + h * 0.04f), Size(w * 0.48f, h * 0.24f))
                        drawRoundRect(
                            color = BanjoCobalt,
                            topLeft = Offset(cx - w * 0.27f, h * 0.24f),
                            size = Size(w * 0.54f, h * 0.13f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawCircle(CartoonInkOutline, w * 0.055f, Offset(cx, cy + h * 0.10f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.01f), w * 0.12f, mood = EyeMood.CHEEKY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.TOBY_TOAD -> {
                        // Emerald bullfrog dome with raised eye bumps & porter cap!
                        drawOval(Color(0xFF28A455), Offset(cx - w * 0.33f, cy - h * 0.08f), Size(w * 0.66f, h * 0.46f))
                        drawOval(Color(0xFF9EE886), Offset(cx - w * 0.24f, cy + h * 0.10f), Size(w * 0.48f, h * 0.24f))
                        // Tiny brass bellhop porter cap perched between eye domes
                        drawRoundRect(
                            color = KazooieCrimson,
                            topLeft = Offset(cx - w * 0.14f, h * 0.14f),
                            size = Size(w * 0.28f, h * 0.14f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRect(CollectibleTokenGold, Offset(cx - w * 0.14f, h * 0.24f), Size(w * 0.28f, h * 0.04f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.12f), w * 0.135f, mood = EyeMood.HAPPY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.MIMI_OWL -> {
                        // Plum feathered owl ear tufts + round brass glasses + golden beak!
                        val lTuft = Path().apply {
                            moveTo(cx - w * 0.24f, h * 0.34f)
                            lineTo(cx - w * 0.36f, h * 0.14f)
                            lineTo(cx - w * 0.08f, h * 0.26f)
                            close()
                        }
                        val rTuft = Path().apply {
                            moveTo(cx + w * 0.24f, h * 0.34f)
                            lineTo(cx + w * 0.36f, h * 0.14f)
                            lineTo(cx + w * 0.08f, h * 0.26f)
                            close()
                        }
                        drawPath(lTuft, Color(0xFF7D4EA0))
                        drawPath(rTuft, Color(0xFF7D4EA0))
                        drawCircle(Color(0xFF9664BD), w * 0.30f, Offset(cx, cy + h * 0.05f))
                        drawCircle(CarnivalCream, w * 0.21f, Offset(cx, cy + h * 0.07f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.02f), w * 0.125f, mood = EyeMood.HAPPY, eyeScale = eyeScale)
                        // Golden brass glasses rims
                        drawCircle(CollectibleTokenGold, w * 0.15f, Offset(cx - w * 0.13f, cy - h * 0.02f), style = Stroke(3f))
                        drawCircle(CollectibleTokenGold, w * 0.15f, Offset(cx + w * 0.13f, cy - h * 0.02f), style = Stroke(3f))
                        // Cute golden beak triangle
                        val beak = Path().apply {
                            moveTo(cx - w * 0.07f, cy + h * 0.10f)
                            lineTo(cx + w * 0.07f, cy + h * 0.10f)
                            lineTo(cx, cy + h * 0.23f)
                            close()
                        }
                        drawPath(beak, CollectibleTokenGold)
                    }
                    VoiceSpeaker.SPARKS_FUSE -> {
                        // Brass fuse cylinder + twin crackling lightning antennae!
                        drawLine(CollectibleTokenGold, Offset(cx - w * 0.14f, h * 0.30f), Offset(cx - w * 0.24f, h * 0.12f), strokeWidth = 4.5f)
                        drawLine(CollectibleTokenGold, Offset(cx + w * 0.14f, h * 0.30f), Offset(cx + w * 0.24f, h * 0.12f), strokeWidth = 4.5f)
                        drawCircle(SunnySkyAzure, w * 0.06f, Offset(cx - w * 0.24f, h * 0.12f))
                        drawCircle(SunnySkyAzure, w * 0.06f, Offset(cx + w * 0.24f, h * 0.12f))
                        drawRoundRect(
                            color = CollectibleTokenGold,
                            topLeft = Offset(cx - w * 0.26f, h * 0.26f),
                            size = Size(w * 0.52f, h * 0.56f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRect(Color(0xFF1F4E7A), Offset(cx - w * 0.26f, h * 0.38f), Size(w * 0.52f, h * 0.30f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.02f), w * 0.12f, mood = EyeMood.CHEEKY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.BOSS_BUMPER_BELLY, VoiceSpeaker.BOSS_MASCOT -> {
                        // Jeweled King Crown + Crimson Bumper Belly Boss + Handlebar Mustache!
                        val crown = Path().apply {
                            moveTo(cx - w * 0.27f, h * 0.33f)
                            lineTo(cx - w * 0.23f, h * 0.10f)
                            lineTo(cx - w * 0.08f, h * 0.23f)
                            lineTo(cx, h * 0.07f)
                            lineTo(cx + w * 0.08f, h * 0.23f)
                            lineTo(cx + w * 0.23f, h * 0.10f)
                            lineTo(cx + w * 0.27f, h * 0.33f)
                            close()
                        }
                        drawPath(crown, CollectibleTokenGold)
                        drawCircle(KazooieCrimson, w * 0.045f, Offset(cx, h * 0.23f))
                        drawCircle(
                            brush = Brush.radialGradient(listOf(KazooieCrimson, Color(0xFF7D101B))),
                            radius = w * 0.31f,
                            center = Offset(cx, cy + h * 0.07f)
                        )
                        // Gold bumper rim stripes
                        drawArc(CollectibleTokenGold, 200f, 140f, false, Offset(cx - w * 0.26f, cy - h * 0.18f), Size(w * 0.52f, h * 0.52f), style = Stroke(3.5f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.01f), w * 0.13f, mood = EyeMood.ANGRY, eyeScale = eyeScale)
                        // Curled boss mustache!
                        drawOval(CartoonInkOutline, Offset(cx - w * 0.24f, cy + h * 0.10f), Size(w * 0.24f, h * 0.10f))
                        drawOval(CartoonInkOutline, Offset(cx, cy + h * 0.10f), Size(w * 0.24f, h * 0.10f))
                    }
                    VoiceSpeaker.BOSS_GRABBY_PAWS -> {
                        // Glass Gumball Dome Head filled with colorful candy gumballs + red plush base!
                        drawCircle(Color(0xFF9BE3FF).copy(alpha = 0.72f), w * 0.31f, Offset(cx, cy - h * 0.01f))
                        drawCircle(KazooieCrimson, w * 0.09f, Offset(cx - w * 0.14f, cy - h * 0.14f))
                        drawCircle(CollectibleTokenGold, w * 0.09f, Offset(cx + w * 0.12f, cy - h * 0.15f))
                        drawCircle(SpiralEmerald, w * 0.085f, Offset(cx, cy - h * 0.21f))
                        drawCircle(TavernAmber, w * 0.08f, Offset(cx + w * 0.16f, cy + h * 0.02f))
                        // Red gumball machine collar
                        drawRoundRect(
                            color = KazooieCrimson,
                            topLeft = Offset(cx - w * 0.28f, h * 0.65f),
                            size = Size(w * 0.56f, h * 0.24f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawCircle(Color.White.copy(alpha = 0.45f), w * 0.08f, Offset(cx - w * 0.16f, cy - h * 0.17f))
                        drawGooglyEyes(Offset(cx, cy + h * 0.02f), w * 0.13f, mood = EyeMood.CHEEKY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.WARDEN_FLIPPER -> {
                        // Purple Top Hat + Brass Monocle!
                        drawRect(Color(0xFF4B1E78), Offset(cx - w * 0.20f, h * 0.09f), Size(w * 0.40f, h * 0.24f))
                        drawRect(CollectibleTokenGold, Offset(cx - w * 0.20f, h * 0.27f), Size(w * 0.40f, h * 0.05f))
                        drawRoundRect(Color(0xFF4B1E78), Offset(cx - w * 0.30f, h * 0.31f), Size(w * 0.60f, h * 0.07f), CornerRadius(6f, 6f))
                        drawCircle(Color(0xFF8E44AD), w * 0.28f, Offset(cx, cy + h * 0.09f))
                        drawGooglyEyes(Offset(cx, cy + h * 0.02f), w * 0.12f, mood = EyeMood.CHEEKY, eyeScale = eyeScale)
                        // Gleaming brass monocle over right eye
                        drawCircle(CollectibleTokenGold, w * 0.15f, Offset(cx + w * 0.13f, cy + h * 0.02f), style = Stroke(3.2f))
                    }
                    VoiceSpeaker.WARDEN_QUACKS -> {
                        // Tin Knight Helm + Crimson Plume + Bright Orange Duck Bill!
                        drawArc(KazooieCrimson, 180f, 180f, true, Offset(cx - w * 0.12f, h * 0.07f), Size(w * 0.24f, h * 0.24f))
                        drawCircle(Color(0xFFB8C4D4), w * 0.29f, Offset(cx, cy + h * 0.04f))
                        drawArc(Color(0xFF7A889B), 180f, 180f, true, Offset(cx - w * 0.29f, h * 0.22f), Size(w * 0.58f, h * 0.36f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.01f), w * 0.12f, mood = EyeMood.ANGRY, eyeScale = eyeScale)
                        // Wide duck bill
                        drawOval(TavernAmber, Offset(cx - w * 0.20f, cy + h * 0.09f), Size(w * 0.40f, h * 0.16f))
                    }
                    VoiceSpeaker.WARDEN_PUCKZILLA -> {
                        // Vulcanized Hockey Puck Head + Gold Viking Horns + Cyan Visor!
                        val lHorn = Path().apply {
                            moveTo(cx - w * 0.24f, h * 0.34f)
                            lineTo(cx - w * 0.38f, h * 0.12f)
                            lineTo(cx - w * 0.14f, h * 0.26f)
                            close()
                        }
                        val rHorn = Path().apply {
                            moveTo(cx + w * 0.24f, h * 0.34f)
                            lineTo(cx + w * 0.38f, h * 0.12f)
                            lineTo(cx + w * 0.14f, h * 0.26f)
                            close()
                        }
                        drawPath(lHorn, CollectibleTokenGold)
                        drawPath(rHorn, CollectibleTokenGold)
                        drawCircle(Color(0xFF222833), w * 0.30f, Offset(cx, cy + h * 0.06f))
                        drawRoundRect(SunnySkyAzure, Offset(cx - w * 0.24f, cy - h * 0.08f), Size(w * 0.48f, h * 0.16f), CornerRadius(8f, 8f))
                        drawGooglyEyes(Offset(cx, cy), w * 0.115f, mood = EyeMood.ANGRY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.WARDEN_SLAMDUNK -> {
                        // Orange Pebbled Basketball Head + Cyan Sweatband + Hoop Rim!
                        drawCircle(Color(0xFFEA6A1A), w * 0.30f, Offset(cx, cy + h * 0.06f))
                        drawLine(CartoonInkOutline, Offset(cx - w * 0.28f, cy + h * 0.06f), Offset(cx + w * 0.28f, cy + h * 0.06f), strokeWidth = 2.5f)
                        drawLine(CartoonInkOutline, Offset(cx, cy - h * 0.22f), Offset(cx, cy + h * 0.34f), strokeWidth = 2.5f)
                        // Bright cyan sweatband
                        drawRoundRect(BanjoCobalt, Offset(cx - w * 0.29f, h * 0.29f), Size(w * 0.58f, h * 0.11f), CornerRadius(6f, 6f))
                        drawGooglyEyes(Offset(cx, cy + h * 0.01f), w * 0.12f, mood = EyeMood.ANGRY, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.SLOTH_CHEF -> {
                        drawCircle(CarnivalCream, radius = w * 0.16f, center = Offset(cx - w * 0.14f, h * 0.24f))
                        drawCircle(CarnivalCream, radius = w * 0.18f, center = Offset(cx, h * 0.20f))
                        drawCircle(CarnivalCream, radius = w * 0.16f, center = Offset(cx + w * 0.14f, h * 0.24f))
                        drawCircle(Color(0xFF8C6244), radius = w * 0.30f, center = Offset(cx, cy + h * 0.06f))
                        drawOval(CarnivalCream, Offset(cx - w * 0.22f, cy + h * 0.04f), Size(w * 0.44f, h * 0.24f))
                        drawOval(CartoonInkOutline, Offset(cx - w * 0.07f, cy + h * 0.07f), Size(w * 0.14f, h * 0.08f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.02f), w * 0.12f, mood = EyeMood.DEADPAN_CYNICAL, eyeScale = eyeScale)
                    }
                    VoiceSpeaker.BADGER_RIVAL, VoiceSpeaker.RACCOON_SHADY -> {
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
                        drawPath(leftEar, Color(0xFF4C3C34))
                        drawPath(rightEar, Color(0xFF4C3C34))
                        drawOval(Color(0xFFEAE2D6), Offset(cx - w * 0.30f, cy - h * 0.22f), Size(w * 0.60f, h * 0.54f))
                        drawOval(Color(0xFF2B201C), Offset(cx - w * 0.28f, cy - h * 0.12f), Size(w * 0.56f, h * 0.22f))
                        drawArc(KazooieCrimson, 180f, 180f, true, Offset(cx - w * 0.28f, h * 0.16f), Size(w * 0.56f, h * 0.28f))
                        drawGooglyEyes(Offset(cx, cy - h * 0.02f), w * 0.12f, mood = EyeMood.CHEEKY, eyeScale = eyeScale)
                    }
                    else -> {
                        drawLine(CollectibleTokenGold, Offset(cx, h * 0.10f), Offset(cx + w * 0.16f, h * 0.24f), strokeWidth = 5f)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(BanjoCobalt, Color(0xFF0E5385))),
                            radius = w * 0.30f,
                            center = Offset(cx, cy + h * 0.06f)
                        )
                        drawGooglyEyes(Offset(cx, cy + h * 0.02f), w * 0.13f, mood = EyeMood.HAPPY, eyeScale = eyeScale)
                    }
                }
                // Animated chattering cartoon mouth (skipped for Owl who has a beak)
                if (speaker != VoiceSpeaker.MIMI_OWL) {
                    val mouthH = if (isTalking) h * 0.13f else h * 0.05f
                    drawOval(
                        color = CartoonInkOutline,
                        topLeft = Offset(cx - w * 0.13f, h * 0.72f),
                        size = Size(w * 0.26f, mouthH)
                    )
                    if (isTalking) {
                        drawOval(
                            color = KazooieCrimson.copy(alpha = 0.85f),
                            topLeft = Offset(cx - w * 0.08f, h * 0.77f),
                            size = Size(w * 0.16f, mouthH * 0.52f)
                        )
                    }
                }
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
        drawCircle(color = CartoonInkOutline, radius = r * 1.18f, center = eyePos)
        drawCircle(color = Color(0xFFFFFBF2), radius = r, center = eyePos)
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
        drawCircle(color = CartoonInkOutline, radius = r * 0.48f, center = pupilCenter)
        drawCircle(
            color = Color.White,
            radius = r * 0.17f,
            center = Offset(pupilCenter.x - r * 0.14f, pupilCenter.y - r * 0.14f)
        )

        when (mood) {
            EyeMood.ANGRY -> {
                val tilt = if (isLeft) r * 0.42f else -r * 0.42f
                drawLine(
                    color = CartoonInkOutline,
                    start = Offset(eyePos.x - r * 0.9f, eyePos.y - r * 0.95f - tilt * 0.5f),
                    end = Offset(eyePos.x + r * 0.9f, eyePos.y - r * 0.95f + tilt * 0.5f),
                    strokeWidth = (r * 0.38f).coerceAtLeast(2.5f)
                )
            }
            EyeMood.GRUMPY -> {
                drawArc(
                    color = WarmTimberTrim,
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
                    color = CartoonInkOutline,
                    start = Offset(eyePos.x - r * 0.8f, eyePos.y - r * 1.1f + lift),
                    end = Offset(eyePos.x + r * 0.8f, eyePos.y - r * 1.1f - lift),
                    strokeWidth = (r * 0.3f).coerceAtLeast(2f)
                )
            }
            EyeMood.DEADPAN_CYNICAL -> {
                drawRect(
                    color = Color(0xFF7D573B),
                    topLeft = Offset(eyePos.x - r, eyePos.y - r),
                    size = Size(r * 2f, r * 0.92f)
                )
                drawLine(
                    color = CartoonInkOutline,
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
        color = CollectibleGoldDark,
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
 * Wraps mini-game and boss arenas in a warm brass-bezel 90s arcade CRT frame with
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
    val cornerDp = (10f + curvatureGlow * 10f).dp
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerDp))
            .background(Color(0xFF140C09))
            .border(
                width = 3.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        CollectibleTokenGold.copy(alpha = 0.92f),
                        accentColor.copy(alpha = 0.78f),
                        TavernAmber.copy(alpha = 0.72f)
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
                        color = Color.Black.copy(alpha = alpha * 0.35f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.4f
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
                            accentColor.copy(alpha = 0.09f * curvatureGlow),
                            Color(0x66120906)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = maxOf(size.width, size.height) * 0.72f
                    ),
                    size = size,
                    cornerRadius = CornerRadius(18f, 18f)
                )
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
                color = ChompingBombRed.copy(alpha = 0.94f),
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
            delay(32L)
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
        contentPadding = PaddingValues(10.dp),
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
                sizeDp = 58.dp,
                modifier = Modifier.graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                }
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = speakerName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                    if (onDismiss != null) {
                        Text(
                            text = if (isTalking) "TAP >>" else "OK",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmPaperCream.copy(alpha = 0.80f)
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
            delay(250L)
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
                drawRect(color = StorybookMahogany)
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
            KazooieCrimson,
            BanjoCobalt,
            SpiralEmerald,
            TavernAmber,
            CarnivalCream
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
            val col = palette[i % palette.size].copy(alpha = 0.74f)
            val rot = (phase * 360f * (if (i % 2 == 0) 1f else -1f) + i * 47f) % 360f
            if (i % 4 == 0) {
                val s = 7f + (i % 3) * 2.5f
                rotate(rot, pivot = Offset(x, y)) {
                    drawRect(
                        color = col,
                        topLeft = Offset(x - s * 0.5f, y - s * 0.5f),
                        size = Size(s, s)
                    )
                }
            } else {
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
