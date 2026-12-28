package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardStyle
import com.example.ui.theme.ControlStyle
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.NavBarStyle
import com.example.ui.theme.SurfaceRenderMode

/**
 * Adaptive full-screen backdrop:
 * - GLASS: Drifting luminous aurora mesh orbs for Liquid Glass refraction.
 * - GRADIENT_SOLID: Static atmospheric teal/blue/purple lighting over deep navy.
 * - FLAT_SOLID / MATERIAL_TONAL: Zero-overhead crisp solid canvas (pure #FFFFFF, #000000, slate, M3).
 */
@Composable
fun LiquidAuroraBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current

    when (tokens.renderMode) {
        SurfaceRenderMode.GLASS -> {
            val transition = rememberInfiniteTransition(label = "aurora_drift")
            val drift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "aurora_phase",
            )
            Box(modifier = modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(glass.backdropTop, glass.backdropMid, glass.backdropBottom),
                        )
                    )
                    val w = size.width
                    val h = size.height

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.orbPrimary.copy(alpha = 0.42f),
                                glass.orbPrimary.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                            center = Offset(w * (0.80f - drift * 0.08f), h * (0.14f + drift * 0.04f)),
                            radius = w * 0.72f,
                        ),
                        center = Offset(w * (0.80f - drift * 0.08f), h * (0.14f + drift * 0.04f)),
                        radius = w * 0.72f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.orbSecondary.copy(alpha = 0.34f),
                                glass.orbSecondary.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                            center = Offset(w * (0.14f + drift * 0.07f), h * (0.46f - drift * 0.04f)),
                            radius = w * 0.70f,
                        ),
                        center = Offset(w * (0.14f + drift * 0.07f), h * (0.46f - drift * 0.04f)),
                        radius = w * 0.70f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.orbTertiary.copy(alpha = 0.36f),
                                glass.orbTertiary.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                            center = Offset(w * (0.28f + drift * 0.06f), h * (0.84f - drift * 0.03f)),
                            radius = w * 0.68f,
                        ),
                        center = Offset(w * (0.28f + drift * 0.06f), h * (0.84f - drift * 0.03f)),
                        radius = w * 0.68f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glass.orbPrimary.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            center = Offset(w * 0.12f, h * 0.18f),
                            radius = w * 0.45f,
                        ),
                        center = Offset(w * 0.12f, h * 0.18f),
                        radius = w * 0.45f,
                    )
                }
                content()
            }
        }

        SurfaceRenderMode.GRADIENT_SOLID -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tokens.backgroundTop,
                                tokens.backgroundMid,
                                tokens.backgroundBottom,
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tokens.gradientPrimary.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.10f),
                            radius = w * 0.72f,
                        ),
                        center = Offset(w * 0.85f, h * 0.10f),
                        radius = w * 0.72f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tokens.gradientSecondary.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(w * 0.14f, h * 0.42f),
                            radius = w * 0.68f,
                        ),
                        center = Offset(w * 0.14f, h * 0.42f),
                        radius = w * 0.68f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tokens.gradientTertiary.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * 0.72f, h * 0.86f),
                            radius = w * 0.74f,
                        ),
                        center = Offset(w * 0.72f, h * 0.86f),
                        radius = w * 0.74f,
                    )
                }
                content()
            }
        }

        SurfaceRenderMode.MATERIAL_TONAL -> {
            // Material You: Soft frosted lavender/blue (light) or deep navy/lavender/cyan (dark) tonal glass backdrop
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tokens.backgroundTop,
                                tokens.backgroundMid,
                                tokens.backgroundBottom,
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val orbAlpha = if (tokens.isDark) 0.34f else 0.24f
                    val secondaryAlpha = if (tokens.isDark) 0.26f else 0.20f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glass.orbPrimary.copy(alpha = orbAlpha), Color.Transparent),
                            center = Offset(w * 0.82f, h * 0.14f),
                            radius = w * 0.72f,
                        ),
                        center = Offset(w * 0.82f, h * 0.14f),
                        radius = w * 0.72f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glass.orbSecondary.copy(alpha = secondaryAlpha), Color.Transparent),
                            center = Offset(w * 0.14f, h * 0.44f),
                            radius = w * 0.68f,
                        ),
                        center = Offset(w * 0.14f, h * 0.44f),
                        radius = w * 0.68f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glass.orbTertiary.copy(alpha = secondaryAlpha), Color.Transparent),
                            center = Offset(w * 0.32f, h * 0.86f),
                            radius = w * 0.74f,
                        ),
                        center = Offset(w * 0.32f, h * 0.86f),
                        radius = w * 0.74f,
                    )
                }
                content()
            }
        }

        SurfaceRenderMode.FLAT_SOLID -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(tokens.canvasSolid),
                content = content,
            )
        }
    }
}

/**
 * Truly differentiated card surface container across all 7 design systems.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    highlightTopHalo: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current

    when (tokens.cardStyle) {
        CardStyle.MINIMAL_HAIRLINE -> {
            // Pure Light: Flat pure white card, minimal 10dp corners, subtle grey hairline, whisper shadow
            val shape = RoundedCornerShape(tokens.cardCornerRadius)
            Box(
                modifier = modifier
                    .shadow(
                        elevation = if (highlightTopHalo) 2.dp else 1.dp,
                        shape = shape,
                        ambientColor = Color(0xFF000000).copy(alpha = 0.05f),
                        spotColor = Color(0xFF000000).copy(alpha = 0.07f),
                    )
                    .clip(shape)
                    .background(tokens.cardSurface)
                    .border(0.85.dp, tokens.borderSubtle, shape),
                content = content,
            )
        }

        CardStyle.MATERIAL_TONAL -> {
            // Material You: Frosted translucent Material 3 glass card preserving Liquid Glass depth & highlights
            val shape = RoundedCornerShape(tokens.cardCornerRadius)
            val rimTop = if (highlightTopHalo) glass.rimAccent else glass.rimBright
            Box(
                modifier = modifier
                    .drawBehind {
                        if (highlightTopHalo) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glass.accentGlow.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.28f, 0f),
                                    radius = size.width * 0.50f,
                                ),
                                center = Offset(size.width * 0.28f, 0f),
                                radius = size.width * 0.50f,
                            )
                        }
                    }
                    .shadow(
                        elevation = if (highlightTopHalo) 12.dp else 8.dp,
                        shape = shape,
                        ambientColor = glass.accentGlow.copy(alpha = if (tokens.isDark) 0.22f else 0.10f),
                        spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.42f else 0.12f),
                    )
                    .clip(shape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                glass.glassFillTop,
                                glass.glassFillMid,
                                glass.glassFillBottom,
                            )
                        )
                    )
                    .drawWithContent {
                        val radiusPx = tokens.cardCornerRadius.toPx()
                        // Subtle top specular frosted glass sheen
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    glass.specularHighlight,
                                    Color.Transparent,
                                ),
                                startY = 0f,
                                endY = size.height * 0.28f,
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                        )
                        // Soft bottom-right tonal inner glow
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.innerGlow, Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.90f),
                                radius = size.width * 0.55f,
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                        )
                        drawContent()
                        // Material 3 tonal glass rim border
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    rimTop,
                                    glass.rimAccent.copy(alpha = 0.55f),
                                    glass.rimBright.copy(alpha = if (tokens.isDark) 0.18f else 0.42f),
                                    glass.rimSecondary.copy(alpha = 0.65f),
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height),
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = 1.15.dp.toPx()),
                        )
                    },
                content = content,
            )
        }

        CardStyle.TERMINAL_PANEL -> {
            // Pro Finance: Sharp 4dp rectangular panel, 1dp crisp border, zero shadow, technical top accent rule
            val shape = RoundedCornerShape(tokens.cardCornerRadius)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(tokens.cardSurface)
                    .border(1.dp, tokens.borderSubtle, shape)
                    .drawWithContent {
                        drawContent()
                        if (highlightTopHalo) {
                            drawRect(
                                color = tokens.accent,
                                topLeft = Offset.Zero,
                                size = androidx.compose.ui.geometry.Size(size.width, 2.5.dp.toPx()),
                            )
                        }
                    },
                content = content,
            )
        }

        CardStyle.OLED_PURE -> {
            // AMOLED Black: Pure #000000 card, minimal razor outline, zero shadow, zero gradient
            val shape = RoundedCornerShape(tokens.cardCornerRadius)
            val outlineColor = if (highlightTopHalo) tokens.accent.copy(alpha = 0.55f) else tokens.borderSubtle
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(Color.Black)
                    .border(0.85.dp, outlineColor, shape),
                content = content,
            )
        }

        CardStyle.AURORA_LAYERED -> {
            // Aurora Gradient: Layered dark navy card with subtle top-lit sheen & controlled glow border
            val shape = RoundedCornerShape(tokens.cardCornerRadius)
            val borderBrush = if (highlightTopHalo) {
                Brush.linearGradient(
                    colors = listOf(
                        tokens.accent.copy(alpha = 0.65f),
                        tokens.gradientSecondary.copy(alpha = 0.35f),
                        tokens.gradientTertiary.copy(alpha = 0.55f),
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        tokens.borderSubtle.copy(alpha = 0.95f),
                        tokens.gradientTertiary.copy(alpha = 0.25f),
                    )
                )
            }
            Box(
                modifier = modifier
                    .shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = if (highlightTopHalo) tokens.accent.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.38f),
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tokens.cardElevated,
                                tokens.cardSurface,
                            )
                        )
                    )
                    .border(1.dp, borderBrush, shape),
                content = content,
            )
        }

        CardStyle.SOFT_SLATE -> {
            // Midnight Dark: Comfortable lifted dark grey-blue card with soft grey border & gentle shadow
            val shape = RoundedCornerShape(tokens.cardCornerRadius)
            Box(
                modifier = modifier
                    .shadow(
                        elevation = if (highlightTopHalo) 6.dp else 4.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.38f),
                        spotColor = Color.Black.copy(alpha = 0.42f),
                    )
                    .clip(shape)
                    .background(tokens.cardSurface)
                    .border(1.dp, if (highlightTopHalo) tokens.borderStrong.copy(alpha = 0.38f) else tokens.borderSubtle, shape),
                content = content,
            )
        }

        CardStyle.LIQUID_GLASS -> {
            // Preserved exact 3D frosted Liquid Glass card
            val shape = RoundedCornerShape(cornerRadius)
            Box(
                modifier = modifier
                    .drawBehind {
                        if (highlightTopHalo) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glass.accentGlow.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.28f, 0f),
                                    radius = size.width * 0.48f,
                                ),
                                center = Offset(size.width * 0.28f, 0f),
                                radius = size.width * 0.48f,
                            )
                        }
                    }
                    .shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = glass.accentGlow.copy(alpha = 0.24f),
                    )
                    .clip(shape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                glass.glassFillTop,
                                glass.glassFillMid,
                                glass.glassFillBottom,
                            )
                        )
                    )
                    .drawWithContent {
                        val radiusPx = cornerRadius.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    glass.specularHighlight.copy(alpha = 0.34f),
                                    Color.Transparent,
                                ),
                                startY = 0f,
                                endY = size.height * 0.26f,
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                        )
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.innerGlow, Color.Transparent),
                                center = Offset(size.width * 0.88f, size.height * 0.92f),
                                radius = size.width * 0.55f,
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                        )
                        drawContent()
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    glass.rimBright,
                                    glass.rimAccent.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.14f),
                                    glass.rimSecondary.copy(alpha = 0.72f),
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height),
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = 1.35.dp.toPx()),
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    glass.rimBright.copy(alpha = 0.92f),
                                    glass.rimAccent.copy(alpha = 0.75f),
                                    Color.Transparent,
                                ),
                                startX = radiusPx * 0.8f,
                                endX = size.width - radiusPx * 0.8f,
                            ),
                            start = Offset(radiusPx * 0.8f, 1.dp.toPx()),
                            end = Offset(size.width - radiusPx * 0.8f, 1.dp.toPx()),
                            strokeWidth = 1.6.dp.toPx(),
                        )
                    },
                content = content,
            )
        }
    }
}

/**
 * Distinct pill / button / segmented chip control adapting structurally per design system.
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    accentColor: Color? = null,
    cornerRadius: Dp = 50.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current

    if (tokens.controlStyle != ControlStyle.GLASS) {
        val resolvedRadius = when (tokens.controlStyle) {
            ControlStyle.MATERIAL_PILL -> 50.dp
            ControlStyle.TERMINAL_RECT -> 3.dp
            ControlStyle.MINIMAL_OUTLINE -> 8.dp
            ControlStyle.OLED_WIRE -> 50.dp
            ControlStyle.AURORA_SOFT -> 16.dp
            ControlStyle.SLATE_SOLID -> 12.dp
            ControlStyle.GLASS -> cornerRadius
        }
        val shape = RoundedCornerShape(resolvedRadius)
        val activeTint = accentColor ?: tokens.accent

        val fill = when (tokens.controlStyle) {
            ControlStyle.MINIMAL_OUTLINE -> if (isActive) {
                if (accentColor != null) accentColor.copy(alpha = 0.14f) else tokens.accentContainer
            } else Color.White
            ControlStyle.MATERIAL_PILL -> if (isActive) {
                if (accentColor != null) accentColor.copy(alpha = if (tokens.isDark) 0.34f else 0.22f)
                else tokens.pillActiveBg.copy(alpha = if (tokens.isDark) 0.72f else 0.86f)
            } else {
                glass.pillFillTop
            }
            ControlStyle.TERMINAL_RECT -> if (isActive) {
                if (accentColor != null) accentColor.copy(alpha = if (tokens.isDark) 0.25f else 0.14f) else tokens.accentContainer
            } else tokens.pillInactiveBg
            ControlStyle.OLED_WIRE -> if (isActive) {
                if (accentColor != null) accentColor.copy(alpha = 0.14f) else Color(0xFF001A1F)
            } else Color.Black
            ControlStyle.AURORA_SOFT,
            ControlStyle.SLATE_SOLID -> if (isActive) {
                if (accentColor != null) accentColor.copy(alpha = 0.22f) else tokens.pillActiveBg
            } else tokens.pillInactiveBg
            ControlStyle.GLASS -> tokens.pillInactiveBg
        }

        val borderStrokeColor = when (tokens.controlStyle) {
            ControlStyle.MINIMAL_OUTLINE -> if (isActive) activeTint.copy(alpha = 0.85f) else Color(0xFFD1D5DB)
            ControlStyle.MATERIAL_PILL -> if (isActive) activeTint.copy(alpha = 0.65f) else glass.rimBright.copy(alpha = if (tokens.isDark) 0.38f else 0.78f)
            ControlStyle.TERMINAL_RECT -> if (isActive) activeTint else tokens.borderSubtle
            ControlStyle.OLED_WIRE -> if (isActive) activeTint else Color(0xFF2B3036)
            ControlStyle.AURORA_SOFT -> if (isActive) activeTint.copy(alpha = 0.72f) else tokens.borderSubtle
            ControlStyle.SLATE_SOLID -> if (isActive) activeTint.copy(alpha = 0.55f) else tokens.borderSubtle
            ControlStyle.GLASS -> tokens.borderSubtle
        }
        val borderWidth = when (tokens.controlStyle) {
            ControlStyle.MATERIAL_PILL -> if (isActive) 1.2.dp else 0.9.dp
            ControlStyle.TERMINAL_RECT -> if (isActive) 1.25.dp else 0.9.dp
            ControlStyle.OLED_WIRE -> if (isActive) 1.2.dp else 0.75.dp
            ControlStyle.MINIMAL_OUTLINE -> if (isActive) 1.1.dp else 0.9.dp
            else -> if (isActive) 1.1.dp else 0.8.dp
        }
        val contentColor = when (tokens.controlStyle) {
            ControlStyle.MINIMAL_OUTLINE -> if (isActive) tokens.textPrimary else tokens.textSecondary
            ControlStyle.TERMINAL_RECT -> if (isActive) {
                if (tokens.isDark) tokens.pillActiveContent else tokens.textPrimary
            } else tokens.textSecondary
            else -> if (isActive) tokens.pillActiveContent else tokens.textSecondary
        }

        val baseMod = if (onClick != null) {
            modifier
                .minimumInteractiveComponentSize()
                .clip(shape)
                .clickable(onClick = onClick)
        } else {
            modifier.clip(shape)
        }
        Box(
            modifier = baseMod
                .background(fill)
                .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderStrokeColor, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
        return
    }

    // Preserved exact Liquid Glass pill
    val shape = RoundedCornerShape(cornerRadius)
    val glow = accentColor ?: glass.accentGlow
    val baseMod = if (onClick != null) {
        modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier.clip(shape)
    }

    Box(
        modifier = baseMod
            .background(
                brush = Brush.verticalGradient(
                    colors = if (isActive) {
                        listOf(glow.copy(alpha = 0.40f), glass.pillFillTop, glow.copy(alpha = 0.18f))
                    } else {
                        listOf(glass.pillFillTop, glass.pillFillBottom)
                    }
                )
            )
            .drawWithContent {
                val r = cornerRadius.toPx().coerceAtMost(size.height / 2f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = if (isActive) 0.42f else 0.24f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.48f,
                    ),
                    cornerRadius = CornerRadius(r, r),
                )
                drawContent()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = if (isActive) {
                            listOf(Color.White.copy(alpha = 0.92f), glow.copy(alpha = 0.85f), glass.rimSecondary.copy(alpha = 0.70f))
                        } else {
                            listOf(glass.rimBright.copy(alpha = 0.62f), Color.White.copy(alpha = 0.16f), glass.rimSecondary.copy(alpha = 0.45f))
                        },
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = if (isActive) 1.35.dp.toPx() else 1.dp.toPx()),
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Distinct icon action button (outlined minimal, M3 tonal circle, sharp terminal square, OLED wire, glass orb).
 */
@Composable
fun LiquidGlassOrbButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    visualSize: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    highlighted: Boolean = false,
    iconTint: Color? = null,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current

    if (tokens.controlStyle != ControlStyle.GLASS) {
        val shape = when (tokens.controlStyle) {
            ControlStyle.TERMINAL_RECT -> RoundedCornerShape(4.dp)
            ControlStyle.MINIMAL_OUTLINE -> RoundedCornerShape(8.dp)
            ControlStyle.SLATE_SOLID -> RoundedCornerShape(12.dp)
            ControlStyle.AURORA_SOFT -> RoundedCornerShape(14.dp)
            ControlStyle.MATERIAL_PILL,
            ControlStyle.OLED_WIRE -> CircleShape
            ControlStyle.GLASS -> CircleShape
        }
        val bg = when (tokens.controlStyle) {
            ControlStyle.MINIMAL_OUTLINE -> if (highlighted) Color(0xFF111827) else Color.White
            ControlStyle.MATERIAL_PILL -> if (highlighted) tokens.accentContainer.copy(alpha = if (tokens.isDark) 0.74f else 0.88f) else glass.pillFillTop
            ControlStyle.TERMINAL_RECT -> if (highlighted) tokens.accent else tokens.cardSurface
            ControlStyle.OLED_WIRE -> Color.Black
            ControlStyle.AURORA_SOFT -> if (highlighted) tokens.accentContainer else tokens.buttonSecondaryBg
            ControlStyle.SLATE_SOLID -> if (highlighted) tokens.accentContainer else tokens.buttonSecondaryBg
            ControlStyle.GLASS -> tokens.buttonSecondaryBg
        }
        val fg = iconTint ?: when (tokens.controlStyle) {
            ControlStyle.MINIMAL_OUTLINE -> if (highlighted) Color.White else Color(0xFF111827)
            ControlStyle.TERMINAL_RECT -> if (highlighted) tokens.onAccent else tokens.textPrimary
            ControlStyle.OLED_WIRE -> if (highlighted) tokens.accent else Color.White
            else -> if (highlighted) tokens.accent else tokens.buttonSecondaryFg
        }
        val borderColor = when (tokens.controlStyle) {
            ControlStyle.MATERIAL_PILL -> if (highlighted) tokens.accent.copy(alpha = 0.65f) else glass.rimBright.copy(alpha = if (tokens.isDark) 0.40f else 0.78f)
            ControlStyle.MINIMAL_OUTLINE -> if (highlighted) Color(0xFF111827) else Color(0xFFE5E7EB)
            ControlStyle.TERMINAL_RECT -> if (highlighted) tokens.accent else tokens.borderSubtle
            ControlStyle.OLED_WIRE -> if (highlighted) tokens.accent else Color(0xFF2B3036)
            else -> if (highlighted) tokens.accent.copy(alpha = 0.5f) else tokens.borderSubtle
        }
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clip(shape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(visualSize)
                    .clip(shape)
                    .background(bg)
                    .then(
                        if (borderColor != Color.Transparent) Modifier.border(0.9.dp, borderColor, shape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = fg,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
        return
    }

    val resolvedTint = iconTint ?: if (highlighted) glass.accentGlow else glass.textPrimary
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .drawBehind {
                    if (highlighted) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.accentGlow.copy(alpha = 0.48f), Color.Transparent),
                                radius = size.minDimension * 0.92f,
                            ),
                            radius = size.minDimension * 0.92f,
                        )
                    }
                }
                .shadow(
                    elevation = if (highlighted) 10.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = glass.accentGlow.copy(alpha = 0.35f),
                )
                .clip(CircleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (highlighted) {
                            listOf(glass.accentGlow.copy(alpha = 0.48f), glass.glassFillTop, glass.glassFillBottom)
                        } else {
                            listOf(glass.pillFillTop, glass.pillFillBottom)
                        }
                    )
                )
                .drawWithContent {
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.55f,
                        )
                    )
                    drawContent()
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(glass.rimBright, glass.rimAccent.copy(alpha = 0.72f), glass.rimSecondary.copy(alpha = 0.55f)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                        style = Stroke(width = 1.3.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Distinct toggle switch matching each design system's geometry.
 */
@Composable
fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current

    if (tokens.controlStyle != ControlStyle.GLASS) {
        val isTerminal = tokens.controlStyle == ControlStyle.TERMINAL_RECT
        val isMaterial = tokens.controlStyle == ControlStyle.MATERIAL_PILL
        val isOled = tokens.controlStyle == ControlStyle.OLED_WIRE
        val trackShape = if (isTerminal) RoundedCornerShape(3.dp) else RoundedCornerShape(50)
        val thumbShape = if (isTerminal) RoundedCornerShape(2.dp) else CircleShape
        val trackW = if (isMaterial) 52.dp else 48.dp
        val trackH = if (isMaterial) 30.dp else if (isTerminal) 24.dp else 28.dp
        val thumbSize = if (isMaterial) {
            if (checked) 22.dp else 16.dp
        } else if (isTerminal) 18.dp else 21.dp
        val thumbOffset by animateDpAsState(
            targetValue = if (checked) (trackW - thumbSize - 4.dp) else 4.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "solid_toggle_offset",
        )
        val trackColor by animateColorAsState(
            targetValue = when {
                isOled -> if (checked) Color(0xFF001F24) else Color.Black
                checked -> tokens.accent
                else -> tokens.surfaceSubtle
            },
            animationSpec = tween(180),
            label = "solid_toggle_track",
        )
        val thumbColor by animateColorAsState(
            targetValue = when {
                isOled -> if (checked) tokens.accent else Color(0xFF7A828C)
                checked -> tokens.onAccent
                else -> tokens.textSecondary
            },
            animationSpec = tween(180),
            label = "solid_toggle_thumb",
        )
        val borderCol = when {
            isOled -> if (checked) tokens.accent else Color(0xFF3A414A)
            checked -> tokens.accent
            else -> tokens.borderSubtle
        }
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clickable { onCheckedChange(!checked) },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(trackW)
                    .height(trackH)
                    .clip(trackShape)
                    .background(trackColor)
                    .border(if (isOled || isTerminal) 1.2.dp else 1.dp, borderCol, trackShape),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(thumbSize)
                        .clip(thumbShape)
                        .background(thumbColor),
                )
            }
        }
        return
    }

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_toggle_offset",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) glass.accentGlow.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(220),
        label = "glass_toggle_track",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(trackColor.copy(alpha = (trackColor.alpha + 0.14f).coerceAtMost(1f)), trackColor)
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glass.rimBright.copy(alpha = 0.85f),
                            if (checked) glass.accentGlow.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.25f),
                        )
                    ),
                    shape = RoundedCornerShape(50),
                )
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(22.dp)
                    .shadow(4.dp, CircleShape, spotColor = glass.accentGlow)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White,
                                if (checked) glass.accentGlow.copy(alpha = 0.85f) else Color(0xFFD6E4EC),
                            ),
                            center = Offset(7f, 6f),
                            radius = 28f,
                        )
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.9f), CircleShape),
            )
        }
    }
}

data class GlassNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

/**
 * Truly distinct bottom navigation architectures for each of the 7 design systems.
 */
@Composable
fun LiquidGlassFloatingDock(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current

    when (tokens.navBarStyle) {
        NavBarStyle.MINIMAL_TAB_BAR -> {
            // Pure Light: Apple-inspired minimalist flat white tab bar with crisp top indicator line
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(tokens.navContainerBg),
            ) {
                HorizontalDivider(thickness = 0.8.dp, color = tokens.navBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = index == selectedIndex
                        val tint = if (selected) tokens.navSelectedContent else tokens.navUnselectedContent
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onSelect(index) }
                                .testTag(item.tag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(2.dp)
                                    .background(if (selected) tokens.accent else Color.Transparent),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    letterSpacing = 0.1.sp,
                                ),
                                color = tint,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        NavBarStyle.MATERIAL_NAV_BAR -> {
            // Material You: Same floating dock geometry & placement as Liquid Glass, with frosted M3 tonal glass & pill indicator
            val dockShape = RoundedCornerShape(tokens.navCornerRadius)
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = tokens.navElevation,
                            shape = dockShape,
                            ambientColor = glass.accentGlow.copy(alpha = if (tokens.isDark) 0.28f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.48f else 0.14f),
                        )
                        .clip(dockShape)
                        .background(Brush.verticalGradient(listOf(glass.dockFillTop, glass.dockFillBottom)))
                        .drawWithContent {
                            val r = tokens.navCornerRadius.toPx()
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(glass.specularHighlight, Color.Transparent),
                                    startY = 0f,
                                    endY = size.height * 0.45f,
                                ),
                                cornerRadius = CornerRadius(r, r),
                            )
                            drawContent()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        glass.rimBright,
                                        glass.rimAccent.copy(alpha = 0.52f),
                                        glass.rimSecondary.copy(alpha = 0.58f),
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height),
                                ),
                                cornerRadius = CornerRadius(r, r),
                                style = Stroke(width = 1.2.dp.toPx()),
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.forEachIndexed { index, item ->
                            val selected = index == selectedIndex
                            val tint = if (selected) tokens.navSelectedContent else tokens.navUnselectedContent
                            val indicatorWidth by animateDpAsState(
                                targetValue = if (selected) 60.dp else 0.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "m3_glass_nav_indicator",
                            )
                            val pillShape = RoundedCornerShape((tokens.navCornerRadius - 6.dp).coerceAtLeast(16.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(pillShape)
                                    .clickable { onSelect(index) }
                                    .padding(vertical = 6.dp)
                                    .testTag(item.tag),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(60.dp)
                                            .height(26.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (indicatorWidth > 1.dp) {
                                            Box(
                                                modifier = Modifier
                                                    .width(indicatorWidth)
                                                    .height(26.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.navIndicatorBg.copy(alpha = if (tokens.isDark) 0.82f else 0.92f))
                                                    .border(
                                                        0.85.dp,
                                                        glass.rimAccent.copy(alpha = if (tokens.isDark) 0.50f else 0.35f),
                                                        CircleShape,
                                                    ),
                                            )
                                        }
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                            tint = tint,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) tokens.textPrimary else tint,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        NavBarStyle.TERMINAL_STRIP -> {
            // Pro Finance: Dense sharp rectangular institutional command strip with vertical dividers & monospace labels
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(tokens.navContainerBg),
            ) {
                HorizontalDivider(thickness = 1.dp, color = tokens.navBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        if (index > 0) {
                            VerticalDivider(thickness = 1.dp, color = tokens.navBorder.copy(alpha = 0.7f))
                        }
                        val selected = index == selectedIndex
                        val tint = if (selected) tokens.navSelectedContent else tokens.navUnselectedContent
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (selected) tokens.navIndicatorBg else Color.Transparent)
                                .clickable { onSelect(index) }
                                .testTag(item.tag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(if (selected) tokens.accent else Color.Transparent),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = item.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        NavBarStyle.OLED_MINIMAL_BAR -> {
            // AMOLED Black: Pure #000000 flat bar, ultra-thin divider, zero pill, bright cyan dot indicator
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(Color.Black),
            ) {
                HorizontalDivider(thickness = 0.75.dp, color = tokens.navBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(62.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = index == selectedIndex
                        val tint = if (selected) tokens.navSelectedContent else tokens.navUnselectedContent
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onSelect(index) }
                                .testTag(item.tag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = tint,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) tokens.accent else Color.Transparent),
                            )
                        }
                    }
                }
            }
        }

        NavBarStyle.SOFT_DARK_BAR -> {
            // Midnight Dark: Solid slate anchored bar with calm rounded pill highlight
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(tokens.navContainerBg),
            ) {
                HorizontalDivider(thickness = 0.8.dp, color = tokens.navBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = index == selectedIndex
                        val tint = if (selected) tokens.navSelectedContent else tokens.navUnselectedContent
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) tokens.navIndicatorBg else Color.Transparent)
                                .clickable { onSelect(index) }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                .testTag(item.tag),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = tint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        NavBarStyle.FLOATING_GLASS_DOCK,
        NavBarStyle.FLOATING_AURORA_DOCK -> {
            val dockShape = RoundedCornerShape(tokens.navCornerRadius)
            val isGlass = tokens.navBarStyle == NavBarStyle.FLOATING_GLASS_DOCK

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = tokens.navElevation,
                            shape = dockShape,
                            ambientColor = Color.Black.copy(alpha = 0.55f),
                            spotColor = if (isGlass) glass.accentGlow.copy(alpha = 0.28f) else tokens.gradientTertiary.copy(alpha = 0.30f),
                        )
                        .clip(dockShape)
                        .then(
                            if (isGlass) {
                                Modifier
                                    .background(Brush.verticalGradient(listOf(glass.dockFillTop, glass.dockFillBottom)))
                                    .drawWithContent {
                                        val r = 32.dp.toPx()
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                                                startY = 0f,
                                                endY = size.height * 0.45f,
                                            ),
                                            cornerRadius = CornerRadius(r, r),
                                        )
                                        drawContent()
                                        drawRoundRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    glass.rimBright.copy(alpha = 0.85f),
                                                    glass.rimAccent.copy(alpha = 0.45f),
                                                    Color.White.copy(alpha = 0.16f),
                                                    glass.rimSecondary.copy(alpha = 0.65f),
                                                ),
                                                start = Offset.Zero,
                                                end = Offset(size.width, size.height),
                                            ),
                                            cornerRadius = CornerRadius(r, r),
                                            style = Stroke(width = 1.3.dp.toPx()),
                                        )
                                    }
                            } else {
                                Modifier
                                    .background(tokens.navContainerBg)
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(tokens.gradientPrimary.copy(alpha = 0.5f), tokens.gradientTertiary.copy(alpha = 0.5f))
                                        ),
                                        shape = dockShape,
                                    )
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items.forEachIndexed { index, item ->
                            val selected = index == selectedIndex
                            val pillShape = RoundedCornerShape((tokens.navCornerRadius - 6.dp).coerceAtLeast(12.dp))
                            val tint = if (selected) tokens.navSelectedContent else tokens.navUnselectedContent

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(pillShape)
                                    .clickable { onSelect(index) }
                                    .then(
                                        if (selected && isGlass) {
                                            Modifier
                                                .background(
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = 0.28f),
                                                            glass.accentGlow.copy(alpha = 0.24f),
                                                            Color.White.copy(alpha = 0.08f),
                                                        )
                                                    )
                                                )
                                                .border(
                                                    width = 1.2.dp,
                                                    brush = Brush.linearGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = 0.90f),
                                                            glass.accentGlow.copy(alpha = 0.72f),
                                                            glass.rimSecondary.copy(alpha = 0.55f),
                                                        )
                                                    ),
                                                    shape = pillShape,
                                                )
                                        } else if (selected) {
                                            Modifier.background(tokens.navIndicatorBg)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(vertical = 8.dp)
                                    .testTag(item.tag),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = tint,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
