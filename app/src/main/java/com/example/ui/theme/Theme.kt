package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemePreset
import com.example.data.local.AppearanceMode
import com.example.data.local.ThemeFamily

@Immutable
data class FxSemanticColors(
    val gain: Color,
    val loss: Color,
    val goldAccent: Color,
    val offlineAmber: Color,
    val chartGrid: Color,
)

@Immutable
data class LiquidGlassPalette(
    val preset: AppThemePreset,
    val backdropTop: Color,
    val backdropMid: Color,
    val backdropBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassFillTop: Color,
    val glassFillMid: Color,
    val glassFillBottom: Color,
    val pillFillTop: Color,
    val pillFillBottom: Color,
    val rimBright: Color,
    val rimAccent: Color,
    val rimSecondary: Color,
    val innerGlow: Color,
    val specularHighlight: Color,
    val accentGlow: Color,
    val secondaryGlow: Color,
    val rateFractionColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val dockFillTop: Color,
    val dockFillBottom: Color,
)

val LocalThemeTokens = staticCompositionLocalOf {
    buildThemeTokens(
        family = ThemeFamily.LIQUID_GLASS,
        liquidPreset = AppThemePreset.LIQUID_AURORA,
        effectiveDark = true,
    )
}

val LocalFxColors = staticCompositionLocalOf {
    FxSemanticColors(
        gain = MarketGainDark,
        loss = MarketLossDark,
        goldAccent = GoldChampagneDark,
        offlineAmber = OfflineAmberDark,
        chartGrid = Color(0x33A8DCE0),
    )
}

val LocalLiquidGlass = staticCompositionLocalOf {
    liquidGlassPaletteFor(AppThemePreset.LIQUID_AURORA)
}

fun liquidGlassPaletteFor(preset: AppThemePreset): LiquidGlassPalette = when (preset) {
    AppThemePreset.LIQUID_AURORA -> LiquidGlassPalette(
        preset = preset,
        backdropTop = Color(0xFF0A141E),
        backdropMid = Color(0xFF0E1B24),
        backdropBottom = Color(0xFF090F18),
        orbPrimary = Color(0xFF22D3B8),
        orbSecondary = Color(0xFF5D6BFF),
        orbTertiary = Color(0xFF1A8C96),
        glassFillTop = Color(0x36C8F4F0),
        glassFillMid = Color(0x2280BAC4),
        glassFillBottom = Color(0x3810202C),
        pillFillTop = Color(0x38D8F8FF),
        pillFillBottom = Color(0x28182B3A),
        rimBright = Color(0xCCFFFFFF),
        rimAccent = Color(0xB863F5D5),
        rimSecondary = Color(0x8A9B8CFF),
        innerGlow = Color(0x2463F5D5),
        specularHighlight = Color(0x48FFFFFF),
        accentGlow = AuroraCyan,
        secondaryGlow = AuroraViolet,
        rateFractionColor = Color(0xFFC5F7EE),
        textPrimary = Color(0xFFF6FCFB),
        textSecondary = Color(0xD4D4E8EC),
        dockFillTop = Color(0x40D6EFF5),
        dockFillBottom = Color(0x5213202D),
    )

    AppThemePreset.CLEAR_GLASS -> LiquidGlassPalette(
        preset = preset,
        backdropTop = ClearGlassSkyTop,
        backdropMid = ClearGlassSkyMid,
        backdropBottom = ClearGlassSkyBottom,
        orbPrimary = Color(0xFF9BE8FF),
        orbSecondary = Color(0xFFC4D7FF),
        orbTertiary = Color(0xFF70C8E8),
        glassFillTop = Color(0x2EFFFFFF),
        glassFillMid = Color(0x18FFFFFF),
        glassFillBottom = Color(0x2C183850),
        pillFillTop = Color(0x34FFFFFF),
        pillFillBottom = Color(0x22204864),
        rimBright = Color(0xF0FFFFFF),
        rimAccent = Color(0xCCBCEEFF),
        rimSecondary = Color(0x99FFFFFF),
        innerGlow = Color(0x26FFFFFF),
        specularHighlight = Color(0x5EFFFFFF),
        accentGlow = ClearGlassAccent,
        secondaryGlow = ClearGlassPrism,
        rateFractionColor = Color(0xFFD6F3FF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xE0E6F3FC),
        dockFillTop = Color(0x3CFFFFFF),
        dockFillBottom = Color(0x4410283A),
    )

    AppThemePreset.EMERALD_PRISM -> LiquidGlassPalette(
        preset = preset,
        backdropTop = Color(0xFF051814),
        backdropMid = Color(0xFF0A2720),
        backdropBottom = Color(0xFF05120F),
        orbPrimary = Color(0xFF28E09F),
        orbSecondary = Color(0xFFE8B84E),
        orbTertiary = Color(0xFF107E62),
        glassFillTop = Color(0x2EB4F8DF),
        glassFillMid = Color(0x1A52B896),
        glassFillBottom = Color(0x2B09241D),
        pillFillTop = Color(0x30C8FFE9),
        pillFillBottom = Color(0x220B2B22),
        rimBright = Color(0xC8E8FFF6),
        rimAccent = Color(0xB84DF2BE),
        rimSecondary = Color(0x88F6CE6B),
        innerGlow = Color(0x264DF2BE),
        specularHighlight = Color(0x42FFFFFF),
        accentGlow = MintLuminous,
        secondaryGlow = GoldChampagneDark,
        rateFractionColor = Color(0xFFC0F7E2),
        textPrimary = Color(0xFFF4FCF9),
        textSecondary = Color(0xD4CBE4DA),
        dockFillTop = Color(0x3AB8F2DF),
        dockFillBottom = Color(0x500A221C),
    )

    AppThemePreset.SAPPHIRE_FROST -> LiquidGlassPalette(
        preset = preset,
        backdropTop = Color(0xFF081224),
        backdropMid = Color(0xFF0E203D),
        backdropBottom = Color(0xFF060E1C),
        orbPrimary = Color(0xFF42B8FF),
        orbSecondary = Color(0xFF7B80FF),
        orbTertiary = Color(0xFF1F6DE0),
        glassFillTop = Color(0x30C2E6FF),
        glassFillMid = Color(0x1B6EAEEB),
        glassFillBottom = Color(0x2E0B1A33),
        pillFillTop = Color(0x32D4EEFF),
        pillFillBottom = Color(0x22102240),
        rimBright = Color(0xD8FFFFFF),
        rimAccent = Color(0xC06BCBFF),
        rimSecondary = Color(0x907E96FF),
        innerGlow = Color(0x266BCBFF),
        specularHighlight = Color(0x48FFFFFF),
        accentGlow = SapphireElectric,
        secondaryGlow = SapphireIndigo,
        rateFractionColor = Color(0xFFCBEAFF),
        textPrimary = Color(0xFFF5F9FF),
        textSecondary = Color(0xD4CEDFF5),
        dockFillTop = Color(0x3CC8E4FF),
        dockFillBottom = Color(0x500D1D36),
    )

    AppThemePreset.ROSE_QUARTZ -> LiquidGlassPalette(
        preset = preset,
        backdropTop = Color(0xFF1A0D19),
        backdropMid = Color(0xFF281427),
        backdropBottom = Color(0xFF140914),
        orbPrimary = Color(0xFFFF6EA8),
        orbSecondary = Color(0xFFFFB270),
        orbTertiary = Color(0xFF9C4BE8),
        glassFillTop = Color(0x2EFFD6EA),
        glassFillMid = Color(0x1AD98CB4),
        glassFillBottom = Color(0x2E241122),
        pillFillTop = Color(0x32FFE0F0),
        pillFillBottom = Color(0x242C1429),
        rimBright = Color(0xD8FFF4F9),
        rimAccent = Color(0xC0FF96B8),
        rimSecondary = Color(0x96FFC599),
        innerGlow = Color(0x26FF96B8),
        specularHighlight = Color(0x48FFFFFF),
        accentGlow = RosePrism,
        secondaryGlow = RoseGold,
        rateFractionColor = Color(0xFFFFD8E8),
        textPrimary = Color(0xFFFFF7FB),
        textSecondary = Color(0xD8EBD3E2),
        dockFillTop = Color(0x3CFFD4E8),
        dockFillBottom = Color(0x50251123),
    )
}

val RupeePulseShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun RupeePulseTheme(
    themeFamily: ThemeFamily = ThemeFamily.LIQUID_GLASS,
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    themePreset: AppThemePreset = AppThemePreset.LIQUID_AURORA,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = resolveEffectiveDark(themeFamily, appearanceMode, systemDark)
    val context = LocalContext.current

    val dynamicScheme = if (
        themeFamily == ThemeFamily.MATERIAL_YOU &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }

    val tokens = remember(themeFamily, themePreset, effectiveDark, dynamicScheme) {
        buildThemeTokens(
            family = themeFamily,
            liquidPreset = themePreset,
            effectiveDark = effectiveDark,
            dynamicScheme = dynamicScheme,
        )
    }

    // Derive compatibility LocalLiquidGlass directly from centralized tokens so any
    // component reading LocalLiquidGlass automatically respects Pure Light, AMOLED, etc.
    val compatGlass = remember(tokens, dynamicScheme) {
        when {
            tokens.renderMode == SurfaceRenderMode.GLASS -> {
                liquidGlassPaletteFor(tokens.liquidPreset)
            }
            tokens.family == ThemeFamily.MATERIAL_YOU -> {
                val isDarkM3 = tokens.isDark
                if (isDarkM3) {
                    LiquidGlassPalette(
                        preset = tokens.liquidPreset,
                        backdropTop = tokens.backgroundTop,
                        backdropMid = tokens.backgroundMid,
                        backdropBottom = tokens.backgroundBottom,
                        orbPrimary = tokens.accent,            // Lavender / dynamic primary
                        orbSecondary = tokens.accentSecondary, // Cyan / dynamic tertiary
                        orbTertiary = tokens.gradientTertiary, // Deep violet-indigo
                        glassFillTop = tokens.accentContainer.copy(alpha = 0.34f),
                        glassFillMid = Color(0xFF1A2242).copy(alpha = 0.46f),
                        glassFillBottom = tokens.backgroundTop.copy(alpha = 0.62f),
                        pillFillTop = tokens.accentContainer.copy(alpha = 0.36f),
                        pillFillBottom = Color(0xFF1C2446).copy(alpha = 0.48f),
                        rimBright = Color(0xB8FFFFFF),
                        rimAccent = tokens.accent.copy(alpha = 0.68f),
                        rimSecondary = tokens.accentSecondary.copy(alpha = 0.56f),
                        innerGlow = tokens.accent.copy(alpha = 0.18f),
                        specularHighlight = Color(0x38FFFFFF),
                        accentGlow = tokens.accent,
                        secondaryGlow = tokens.accentSecondary,
                        rateFractionColor = tokens.textSecondary,
                        textPrimary = tokens.textPrimary,
                        textSecondary = tokens.textSecondary,
                        dockFillTop = tokens.accentContainer.copy(alpha = 0.42f),
                        dockFillBottom = Color(0xFF10162E).copy(alpha = 0.72f),
                    )
                } else {
                    LiquidGlassPalette(
                        preset = tokens.liquidPreset,
                        backdropTop = tokens.backgroundTop,
                        backdropMid = tokens.backgroundMid,
                        backdropBottom = tokens.backgroundBottom,
                        orbPrimary = tokens.accent,            // Purple / dynamic primary
                        orbSecondary = tokens.accentSecondary, // Soft blue / dynamic tertiary
                        orbTertiary = tokens.accentContainer,  // Lavender mist
                        glassFillTop = Color.White.copy(alpha = 0.76f),
                        glassFillMid = tokens.accentContainer.copy(alpha = 0.42f),
                        glassFillBottom = Color(0xFFE9EEFF).copy(alpha = 0.66f),
                        pillFillTop = Color.White.copy(alpha = 0.78f),
                        pillFillBottom = tokens.accentContainer.copy(alpha = 0.46f),
                        rimBright = Color(0xE8FFFFFF),
                        rimAccent = tokens.accent.copy(alpha = 0.34f),
                        rimSecondary = tokens.accentSecondary.copy(alpha = 0.30f),
                        innerGlow = tokens.accent.copy(alpha = 0.08f),
                        specularHighlight = Color(0x66FFFFFF),
                        accentGlow = tokens.accent,
                        secondaryGlow = tokens.accentSecondary,
                        rateFractionColor = tokens.textSecondary,
                        textPrimary = tokens.textPrimary,
                        textSecondary = tokens.textSecondary,
                        dockFillTop = Color.White.copy(alpha = 0.80f),
                        dockFillBottom = tokens.accentContainer.copy(alpha = 0.64f),
                    )
                }
            }
            else -> {
                LiquidGlassPalette(
                    preset = tokens.liquidPreset,
                    backdropTop = tokens.backgroundTop,
                    backdropMid = tokens.sheetContainerBg,
                    backdropBottom = tokens.backgroundBottom,
                    orbPrimary = tokens.gradientPrimary,
                    orbSecondary = tokens.gradientSecondary,
                    orbTertiary = tokens.gradientTertiary,
                    glassFillTop = tokens.cardSurface,
                    glassFillMid = tokens.cardSurface,
                    glassFillBottom = tokens.cardSurface,
                    pillFillTop = tokens.pillInactiveBg,
                    pillFillBottom = tokens.pillInactiveBg,
                    rimBright = tokens.borderStrong,
                    rimAccent = tokens.accent,
                    rimSecondary = tokens.borderSubtle,
                    innerGlow = Color.Transparent,
                    specularHighlight = Color.Transparent,
                    accentGlow = tokens.accent,
                    secondaryGlow = tokens.accentSecondary,
                    rateFractionColor = tokens.textSecondary,
                    textPrimary = tokens.textPrimary,
                    textSecondary = tokens.textSecondary,
                    dockFillTop = tokens.navContainerBg,
                    dockFillBottom = tokens.navContainerBg,
                )
            }
        }
    }

    val colorScheme = dynamicScheme ?: if (themeFamily == ThemeFamily.MATERIAL_YOU) {
        if (tokens.isDark) fallbackMaterialDarkScheme else fallbackMaterialLightScheme
    } else if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentContainer,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.accentSecondary,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.pillActiveBg,
            onSecondaryContainer = tokens.pillActiveContent,
            tertiary = tokens.goldAccent,
            onTertiary = tokens.onAccent,
            tertiaryContainer = tokens.cardSurfaceAlt,
            onTertiaryContainer = tokens.textPrimary,
            background = tokens.backgroundTop,
            onBackground = tokens.textPrimary,
            surface = tokens.cardSurface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceSubtle,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderStrong,
            outlineVariant = tokens.borderSubtle,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentContainer,
            onPrimaryContainer = tokens.pillActiveContent,
            secondary = tokens.accentSecondary,
            onSecondary = Color.White,
            secondaryContainer = tokens.pillActiveBg,
            onSecondaryContainer = tokens.pillActiveContent,
            tertiary = tokens.goldAccent,
            onTertiary = Color.White,
            tertiaryContainer = tokens.cardSurfaceAlt,
            onTertiaryContainer = tokens.textPrimary,
            background = tokens.backgroundTop,
            onBackground = tokens.textPrimary,
            surface = tokens.cardSurface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceSubtle,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderStrong,
            outlineVariant = tokens.borderSubtle,
        )
    }

    val fxColors = FxSemanticColors(
        gain = tokens.positive,
        loss = tokens.negative,
        goldAccent = tokens.goldAccent,
        offlineAmber = tokens.warning,
        chartGrid = tokens.chartGrid,
    )

    val shapes = remember(tokens) { shapesForTheme(tokens) }
    val typography = remember(themeFamily) { typographyForTheme(themeFamily) }

    CompositionLocalProvider(
        LocalThemeTokens provides tokens,
        LocalFxColors provides fxColors,
        LocalLiquidGlass provides compatGlass,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
