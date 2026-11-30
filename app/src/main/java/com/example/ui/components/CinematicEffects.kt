package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.KalarTheme

/**
 * Lightweight GPU-friendly animated volumetric cinema lighting layer.
 * Automatically balances glow intensity for Dark Mode (#111318) and Light Mode (#F5F5F5).
 */
@Composable
fun MovingCinemaLightOverlay(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val colors = KalarTheme.colors
    val modeFactor = if (colors.isDark) 1f else 0.42f
    val transition = rememberInfiniteTransition(label = "cinema_lights")

    val driftA by transition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftA"
    )

    val driftB by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftB"
    )

    val sheen by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen"
    )

    val accentGlow = colors.accentGlow
    val accentDeep = colors.accentDeep
    val gold = colors.gold

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind

                val effective = intensity * modeFactor

                val redCenter = Offset(w * driftA, h * 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentGlow.copy(alpha = 0.18f * effective),
                            accentDeep.copy(alpha = 0.08f * effective),
                            Color.Transparent
                        ),
                        center = redCenter,
                        radius = w * 0.68f
                    ),
                    center = redCenter,
                    radius = w * 0.68f
                )

                val goldCenter = Offset(w * driftB, h * 0.68f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            gold.copy(alpha = 0.12f * effective),
                            accentDeep.copy(alpha = 0.05f * effective),
                            Color.Transparent
                        ),
                        center = goldCenter,
                        radius = w * 0.58f
                    ),
                    center = goldCenter,
                    radius = w * 0.58f
                )

                val sweepStart = Offset(w * (sheen - 0.3f), 0f)
                val sweepEnd = Offset(w * (sheen + 0.3f), h)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            gold.copy(alpha = 0.04f * effective),
                            accentGlow.copy(alpha = 0.035f * effective),
                            Color.Transparent
                        ),
                        start = sweepStart,
                        end = sweepEnd
                    )
                )
            }
    )
}

/**
 * 3D metallic beveled card with top specular highlight, theme-aware elevation shadow,
 * and smooth spring press depth feedback across both Dark and Light themes.
 */
@Composable
fun Cinematic3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    onClick: (() -> Unit)? = null,
    glowColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = KalarTheme.colors
    val resolvedGlow = glowColor ?: colors.accent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "card_scale"
    )
    val pressOffsetY by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 3f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 460f),
        label = "card_offset"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    val shadowAmbient = if (colors.isDark) {
        resolvedGlow.copy(alpha = 0.45f)
    } else {
        Color(0x2B111318)
    }
    val shadowSpot = if (colors.isDark) {
        colors.accentGlow.copy(alpha = 0.50f)
    } else {
        resolvedGlow.copy(alpha = 0.24f)
    }

    val borderBrush = if (colors.isDark) {
        Brush.linearGradient(
            listOf(
                colors.gold.copy(alpha = 0.68f),
                resolvedGlow.copy(alpha = 0.48f),
                colors.gold.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0x2E111318),
                resolvedGlow.copy(alpha = 0.34f),
                Color(0x1E111318)
            )
        )
    }

    Surface(
        shape = shape,
        color = colors.cardSurface,
        border = BorderStroke(width = 1.1.dp, brush = borderBrush),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = pressOffsetY
            }
            .shadow(
                elevation = if (pressed) 6.dp else if (colors.isDark) 15.dp else 11.dp,
                shape = shape,
                ambientColor = shadowAmbient,
                spotColor = shadowSpot
            )
            .clip(shape)
            .then(clickModifier)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.cardTop,
                            colors.cardSurface,
                            colors.cardBottom
                        )
                    )
                )
                .drawBehind {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.72f),
                                colors.gold.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(0f, 1.5f),
                        end = Offset(size.width, 1.5f),
                        strokeWidth = 2f
                    )
                }
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Glossy 3D crimson-to-blood-red button driven by the active AccentPreset,
 * with top bevel gloss, bottom 3D lip shadow, moving light sheen, and tactile press sink feedback.
 */
@Composable
fun Cinematic3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    shape: Shape = RoundedCornerShape(99.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = KalarTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "btn_scale"
    )
    val sinkY by animateFloatAsState(
        targetValue = if (pressed && enabled) 3.5f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "btn_sink"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btn_sheen")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )

    val buttonAlpha = if (enabled) 1f else 0.55f

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = sinkY
                alpha = buttonAlpha
            }
            .shadow(
                elevation = if (pressed) 8.dp else 16.dp,
                shape = shape,
                ambientColor = colors.accentGlow,
                spotColor = colors.accentGlow
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.accentGlow,
                        colors.accent,
                        colors.accentDeep,
                        Color(0xFF420409)
                    )
                )
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w > 0f && h > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        ),
                        size = size.copy(height = h * 0.48f)
                    )
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(w * (shimmerX - 0.22f), 0f),
                            end = Offset(w * (shimmerX + 0.22f), h)
                        )
                    )
                }
            }
            .border(
                width = 1.1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        colors.gold.copy(alpha = 0.85f),
                        colors.accentGlow.copy(alpha = 0.45f),
                        Color(0x88350206)
                    )
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Custom KALAR FLIX 3D Loading Indicator with rotating neon-crimson & gold cinema ring
 * and pulsing central emblem.
 */
@Composable
fun KalarLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    showBrandLabel: Boolean = false
) {
    val colors = KalarTheme.colors
    val transition = rememberInfiniteTransition(label = "kalar_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_pulse"
    )

    val accent = colors.accent
    val accentGlow = colors.accentGlow
    val gold = colors.gold

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = angle }
                    .drawBehind {
                        val strokePx = 4.dp.toPx()
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Transparent,
                                    accent.copy(alpha = 0.45f),
                                    accentGlow,
                                    gold,
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
            )

            Box(
                modifier = Modifier
                    .size(size * 0.64f)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
                    .shadow(14.dp, CircleShape, ambientColor = accentGlow, spotColor = gold)
                    .clip(CircleShape)
                    .border(1.4.dp, gold.copy(alpha = 0.85f), CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                    contentDescription = "Loading KALAR FLIX",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (showBrandLabel) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "KALAR FLIX",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
                color = if (colors.isDark) gold else accent
            )
        }
    }
}

/**
 * Lightweight GPU-accelerated poster/item entrance animation (Fade + Subtle Slide + Scale).
 */
@Composable
fun AnimatedPosterEntrance(
    content: @Composable () -> Unit
) {
    val visibleState = remember {
        MutableTransitionState(false).apply { targetState = true }
    }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(animationSpec = tween(durationMillis = 280)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 12 }
            ) +
            scaleIn(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialScale = 0.94f
            )
    ) {
        content()
    }
}
