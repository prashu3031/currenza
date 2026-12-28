package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppThemePreset
import com.example.data.local.AppearanceMode
import com.example.data.local.ThemeFamily
import com.example.ui.theme.CardStyle
import com.example.ui.theme.ChartRenderStyle
import com.example.ui.theme.ControlStyle
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.NavBarStyle
import com.example.ui.theme.buildThemeTokens
import com.example.ui.theme.liquidGlassPaletteFor
import com.example.ui.theme.resolveEffectiveDark

private const val PREVIEW_PAIR = "USD / INR"
private const val PREVIEW_RATE = "₹86.4200"
private const val PREVIEW_DELTA = "+0.18%"
private val PREVIEW_SPARK_POINTS = listOf(0.32f, 0.45f, 0.38f, 0.62f, 0.54f, 0.78f, 0.72f, 0.90f)

/**
 * "Appearance & Themes" sheet showcasing all 7 genuinely distinct UI design systems
 * using the exact same sample data (USD / INR · ₹86.4200 · +0.18%) so users compare
 * structure, card shape, typography, chart style, buttons, and navigation directly.
 */
@Composable
fun ThemeStudioContent(
    selectedFamily: ThemeFamily,
    selectedLiquidPreset: AppThemePreset,
    appearanceMode: AppearanceMode,
    systemIsDark: Boolean,
    onSelectFamily: (ThemeFamily) -> Unit,
    onSelectLiquidPreset: (AppThemePreset) -> Unit,
    onSelectAppearanceMode: (AppearanceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalThemeTokens.current
    val otherFamilies = ThemeFamily.entries.filter { it != ThemeFamily.LIQUID_GLASS }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 650.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LiquidGlassOrbButton(
                onClick = {},
                icon = Icons.Rounded.Palette,
                contentDescription = null,
                highlighted = true,
                visualSize = 40.dp,
                iconSize = 20.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Appearance & Themes",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                )
                Text(
                    text = "Personalize the way you experience RupeePulse.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
        }

        // Appearance Mode Selector (Follow System / Light / Dark)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Appearance Mode",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.textPrimary,
                )
                val modeNote = if (selectedFamily.supportsLightDarkToggle) {
                    "Active for ${selectedFamily.label}"
                } else {
                    "Applies to adaptive themes"
                }
                Text(
                    text = modeNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppearanceMode.entries.forEach { mode ->
                    val active = appearanceMode == mode
                    val icon = when (mode) {
                        AppearanceMode.SYSTEM -> Icons.Rounded.PhoneAndroid
                        AppearanceMode.LIGHT -> Icons.Rounded.LightMode
                        AppearanceMode.DARK -> Icons.Rounded.DarkMode
                    }
                    LiquidGlassPill(
                        isActive = active,
                        cornerRadius = 14.dp,
                        onClick = { onSelectAppearanceMode(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("appearance_mode_${mode.key}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) tokens.pillActiveContent else tokens.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = when (mode) {
                                    AppearanceMode.SYSTEM -> "System"
                                    AppearanceMode.LIGHT -> "Light"
                                    AppearanceMode.DARK -> "Dark"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (active) tokens.pillActiveContent else tokens.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Featured Liquid Glass Design System Card (identical sample data + 5 preserved substyles)
        LiquidGlassFeaturedThemeCard(
            isSelected = selectedFamily == ThemeFamily.LIQUID_GLASS,
            selectedPreset = selectedLiquidPreset,
            onSelectFamily = { onSelectFamily(ThemeFamily.LIQUID_GLASS) },
            onSelectPreset = onSelectLiquidPreset,
        )

        // Section label for the 6 other design systems
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Other Design Systems",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Text(
                    text = "Dynamic Color Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.accentContainer)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }

        // 2-column grid of structurally accurate mini design-system previews
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            otherFamilies.chunked(2).forEach { rowFamilies ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowFamilies.forEach { family ->
                        val previewDark = resolveEffectiveDark(family, appearanceMode, systemIsDark)
                        ThemeMiniPreviewCard(
                            family = family,
                            previewDark = previewDark,
                            selected = selectedFamily == family,
                            onClick = { onSelectFamily(family) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_family_${family.key}"),
                        )
                    }
                    if (rowFamilies.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassFeaturedThemeCard(
    isSelected: Boolean,
    selectedPreset: AppThemePreset,
    onSelectFamily: () -> Unit,
    onSelectPreset: (AppThemePreset) -> Unit,
) {
    val activeGlass = liquidGlassPaletteFor(selectedPreset)
    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        activeGlass.backdropTop,
                        activeGlass.backdropMid,
                        activeGlass.orbSecondary.copy(alpha = 0.28f),
                    )
                )
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                brush = Brush.linearGradient(
                    colors = if (isSelected) {
                        listOf(Color.White.copy(alpha = 0.92f), activeGlass.accentGlow, activeGlass.secondaryGlow)
                    } else {
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.10f))
                    }
                ),
                shape = cardShape,
            )
            .clickable { onSelectFamily() }
            .padding(14.dp)
            .testTag("theme_family_liquid_glass"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White, activeGlass.accentGlow, activeGlass.backdropMid)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF062028),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Liquid Glass",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "3D Glass",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeGlass.accentGlow,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(activeGlass.accentGlow.copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    Text(
                        text = "Frosted glass, specular rims & floating dock · 5 variants",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isSelected) {
                Surface(shape = CircleShape, color = activeGlass.accentGlow) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF041A1C),
                        modifier = Modifier
                            .padding(4.dp)
                            .size(15.dp),
                    )
                }
            }
        }

        // Miniature frosted card with identical sample data + sparkline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(PREVIEW_PAIR, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.80f))
                Text(
                    PREVIEW_RATE,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
            }
            MiniThemeSparkline(
                lineColor = activeGlass.accentGlow,
                gridColor = Color.White.copy(alpha = 0.12f),
                style = ChartRenderStyle.GLOW_SMOOTH,
                modifier = Modifier
                    .width(68.dp)
                    .height(26.dp),
            )
            Text(
                text = PREVIEW_DELTA,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = activeGlass.accentGlow,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(activeGlass.accentGlow.copy(alpha = 0.22f))
                    .border(0.8.dp, activeGlass.accentGlow.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        // 5 Liquid Glass Substyle Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppThemePreset.entries.forEach { preset ->
                val p = liquidGlassPaletteFor(preset)
                val active = isSelected && selectedPreset == preset
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) p.accentGlow.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.10f)
                        )
                        .border(
                            width = if (active) 1.3.dp else 0.8.dp,
                            color = if (active) p.accentGlow else Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50),
                        )
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("app_theme_${preset.key}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(p.accentGlow),
                    )
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeMiniPreviewCard(
    family: ThemeFamily,
    previewDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = buildThemeTokens(
        family = family,
        liquidPreset = AppThemePreset.LIQUID_AURORA,
        effectiveDark = previewDark,
    )
    val outerCorner = when (t.cardStyle) {
        CardStyle.TERMINAL_PANEL -> 5.dp
        CardStyle.MINIMAL_HAIRLINE -> 10.dp
        CardStyle.MATERIAL_TONAL -> 22.dp
        CardStyle.OLED_PURE -> 14.dp
        CardStyle.SOFT_SLATE -> 16.dp
        else -> 18.dp
    }
    val outerShape = RoundedCornerShape(outerCorner)
    val miniCardShape = RoundedCornerShape(
        when (t.cardStyle) {
            CardStyle.TERMINAL_PANEL -> 3.dp
            CardStyle.MINIMAL_HAIRLINE -> 6.dp
            CardStyle.MATERIAL_TONAL -> 16.dp
            CardStyle.OLED_PURE -> 10.dp
            CardStyle.SOFT_SLATE -> 10.dp
            else -> 12.dp
        }
    )
    val miniButtonShape = RoundedCornerShape(
        when (t.controlStyle) {
            ControlStyle.TERMINAL_RECT -> 2.dp
            ControlStyle.MINIMAL_OUTLINE -> 5.dp
            ControlStyle.MATERIAL_PILL -> 50.dp
            ControlStyle.OLED_WIRE -> 50.dp
            else -> 8.dp
        }
    )
    val isPureLight = t.cardStyle == CardStyle.MINIMAL_HAIRLINE
    val isTerminal = t.cardStyle == CardStyle.TERMINAL_PANEL
    val isOled = t.cardStyle == CardStyle.OLED_PURE
    val isMaterial = t.cardStyle == CardStyle.MATERIAL_TONAL

    Column(
        modifier = modifier
            .clip(outerShape)
            .background(
                when (family) {
                    ThemeFamily.AURORA_GRADIENT -> Brush.linearGradient(
                        listOf(t.backgroundTop, t.backgroundMid, t.gradientTertiary.copy(alpha = 0.55f))
                    )
                    ThemeFamily.MATERIAL_YOU -> Brush.linearGradient(
                        listOf(t.backgroundTop, t.backgroundMid, t.backgroundBottom)
                    )
                    else -> Brush.verticalGradient(listOf(t.canvasSolid, t.canvasSolid))
                }
            )
            .border(
                width = if (selected) 2.2.dp else if (isTerminal || isOled) 1.dp else 0.9.dp,
                color = if (selected) t.accent else if (isOled) Color(0xFF282D34) else t.borderSubtle,
                shape = outerShape,
            )
            .clickable(onClick = onClick)
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Real miniature card demonstrating card shape, elevation, border, top rule, typography & sparkline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (t.cardElevation > 0.dp && !isOled && !isTerminal) {
                        Modifier.shadow(
                            elevation = if (isPureLight) 1.dp else 2.dp,
                            shape = miniCardShape,
                            ambientColor = Color.Black.copy(alpha = if (t.isDark) 0.35f else 0.08f),
                            spotColor = Color.Black.copy(alpha = if (t.isDark) 0.35f else 0.08f),
                        )
                    } else Modifier
                )
                .clip(miniCardShape)
                .background(
                    when {
                        isOled -> Color.Black
                        isMaterial -> if (t.isDark) t.accentContainer.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.78f)
                        else -> t.cardSurface
                    }
                )
                .border(
                    width = if (isTerminal) 1.dp else 0.75.dp,
                    color = when {
                        isOled -> Color(0xFF282D34)
                        isMaterial -> if (t.isDark) t.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.85f)
                        else -> t.borderSubtle
                    },
                    shape = miniCardShape,
                ),
        ) {
            if (isTerminal) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(t.accent),
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isTerminal) "USD/INR FX" else PREVIEW_PAIR,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = t.rateFontFamily,
                            fontWeight = if (isTerminal) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = if (isTerminal) 0.4.sp else 0.sp,
                        ),
                        color = t.textSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = PREVIEW_DELTA,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = t.rateFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = t.positive,
                        maxLines = 1,
                    )
                }

                Text(
                    text = PREVIEW_RATE,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (isTerminal) 13.sp else if (isPureLight) 15.sp else 14.sp,
                        fontFamily = t.rateFontFamily,
                        fontWeight = when {
                            isOled -> FontWeight.ExtraBold
                            isPureLight -> FontWeight.SemiBold
                            else -> FontWeight.Bold
                        },
                        fontFeatureSettings = "tnum",
                        letterSpacing = if (isPureLight) (-0.4).sp else 0.sp,
                    ),
                    color = t.textPrimary,
                    maxLines = 1,
                )

                MiniThemeSparkline(
                    lineColor = t.chartLine,
                    gridColor = t.chartGrid,
                    style = t.chartRenderStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp),
                )

                // Mini action button matching each theme's real ControlStyle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(miniButtonShape)
                            .background(
                                when (t.controlStyle) {
                                    ControlStyle.MINIMAL_OUTLINE -> Color.White
                                    ControlStyle.OLED_WIRE -> Color.Black
                                    ControlStyle.MATERIAL_PILL -> t.pillActiveBg
                                    ControlStyle.TERMINAL_RECT -> t.accent
                                    else -> t.accentContainer
                                }
                            )
                            .then(
                                if (t.controlStyle != ControlStyle.MATERIAL_PILL) {
                                    Modifier.border(
                                        width = 0.75.dp,
                                        color = when (t.controlStyle) {
                                            ControlStyle.MINIMAL_OUTLINE -> Color(0xFFD1D5DB)
                                            ControlStyle.OLED_WIRE -> t.accent
                                            ControlStyle.TERMINAL_RECT -> t.accent
                                            else -> t.accent.copy(alpha = 0.45f)
                                        },
                                        shape = miniButtonShape,
                                    )
                                } else Modifier
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (isTerminal) "BUY/FX" else "Convert",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                fontFamily = if (isTerminal) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = when (t.controlStyle) {
                                ControlStyle.TERMINAL_RECT -> t.onAccent
                                ControlStyle.MINIMAL_OUTLINE -> t.textPrimary
                                ControlStyle.OLED_WIRE -> t.accent
                                else -> t.pillActiveContent
                            },
                        )
                    }

                    // Mini nav-bar indicator strip matching real NavBarStyle
                    MiniNavIndicator(navBarStyle = t.navBarStyle, accent = t.accent, muted = t.textTertiary.copy(alpha = 0.4f))
                }
            }
        }

        // Theme title + descriptor + checkmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = family.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (isTerminal) FontFamily.Monospace else FontFamily.Default,
                        fontSize = if (isTerminal) 12.sp else 13.sp,
                    ),
                    color = t.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when (family) {
                        ThemeFamily.PURE_LIGHT -> "Minimal · Outlined"
                        ThemeFamily.MATERIAL_YOU -> "M3 · ${if (previewDark) "Dark" else "Light"} Glass"
                        ThemeFamily.PROFESSIONAL_FINANCE -> "Terminal · Mono"
                        ThemeFamily.AMOLED_BLACK -> "Pure #000 · Wire"
                        ThemeFamily.AURORA_GRADIENT -> "Gradient · Layered"
                        ThemeFamily.MIDNIGHT_DARK -> "Slate · Soft Dark"
                        ThemeFamily.LIQUID_GLASS -> "Glass UI"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = t.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Surface(shape = CircleShape, color = t.accent) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = t.onAccent,
                        modifier = Modifier
                            .padding(3.dp)
                            .size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniThemeSparkline(
    lineColor: Color,
    gridColor: Color,
    style: ChartRenderStyle,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val isTech = style == ChartRenderStyle.TECHNICAL_GRID
        val isClean = style == ChartRenderStyle.CLEAN_LINE
        val isOled = style == ChartRenderStyle.OLED_NEON
        val isMaterial = style == ChartRenderStyle.MATERIAL_CURVE

        if (isTech) {
            drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 0.6.dp.toPx())
            drawLine(gridColor, Offset(w * 0.33f, 0f), Offset(w * 0.33f, h), 0.6.dp.toPx())
            drawLine(gridColor, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), 0.6.dp.toPx())
            drawRect(gridColor, Offset.Zero, Size(w, h), style = Stroke(0.6.dp.toPx()))
        } else if (isClean) {
            drawLine(gridColor, Offset(0f, h - 1f), Offset(w, h - 1f), 0.6.dp.toPx())
        }

        val coords = PREVIEW_SPARK_POINTS.mapIndexed { idx, v ->
            val x = (idx.toFloat() / (PREVIEW_SPARK_POINTS.size - 1)) * (w - 4f) + 2f
            val y = h - 2f - v * (h - 5f)
            Offset(x, y)
        }
        val path = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            if (isTech) {
                for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
            } else {
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }
        }
        if (!isOled && !isClean) {
            val fill = Path().apply {
                addPath(path)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)),
            )
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = if (isMaterial) 2.2.dp.toPx() else if (isClean) 1.3.dp.toPx() else 1.6.dp.toPx(),
                cap = if (isTech) StrokeCap.Square else StrokeCap.Round,
                join = if (isTech) StrokeJoin.Miter else StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun MiniNavIndicator(
    navBarStyle: NavBarStyle,
    accent: Color,
    muted: Color,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        when (navBarStyle) {
            NavBarStyle.MATERIAL_NAV_BAR -> {
                Box(Modifier.width(12.dp).height(6.dp).clip(CircleShape).background(accent))
                Box(Modifier.size(4.dp).clip(CircleShape).background(muted))
                Box(Modifier.size(4.dp).clip(CircleShape).background(muted))
            }
            NavBarStyle.TERMINAL_STRIP -> {
                Box(Modifier.width(9.dp).height(3.dp).background(accent))
                Box(Modifier.width(9.dp).height(3.dp).background(muted))
                Box(Modifier.width(9.dp).height(3.dp).background(muted))
            }
            NavBarStyle.OLED_MINIMAL_BAR -> {
                Box(Modifier.size(4.5.dp).clip(CircleShape).background(accent))
                Box(Modifier.size(3.dp).clip(CircleShape).background(muted))
                Box(Modifier.size(3.dp).clip(CircleShape).background(muted))
            }
            NavBarStyle.MINIMAL_TAB_BAR -> {
                Box(Modifier.width(10.dp).height(2.dp).background(accent))
                Box(Modifier.width(8.dp).height(1.5.dp).background(muted))
            }
            else -> {
                Box(Modifier.width(10.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(accent))
                Box(Modifier.width(6.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(muted))
            }
        }
    }
}
