package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.WidgetStyle
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.ui.FxUiState
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.MintLuminous
import com.example.ui.theme.RosePrism
import com.example.ui.theme.SapphireElectric
import com.example.widget.WidgetSizeOption

private data class PreviewStyleTokens(
    val backgroundBrush: Brush,
    val rimBright: Color,
    val rimAccent: Color,
    val chipColor: Color,
    val titleColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val gainColor: Color,
    val lossColor: Color,
    val iconTint: Color,
    val isGlassStyle: Boolean = true,
    val cornerRadiusBoost: Int = 0,
)

@Composable
fun WidgetStudioCard(
    uiState: FxUiState,
    selectedStyle: WidgetStyle,
    onSelectStyle: (WidgetStyle) -> Unit,
    onSelectWidgetPair: () -> Unit,
    onSelectRefreshMinutes: (Int) -> Unit,
    onUpdateDisplayPrefs: (showDelta: Boolean, showTimestamp: Boolean, showProvider: Boolean) -> Unit,
    onPinWidget: (WidgetSizeOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSize by rememberSaveable { mutableStateOf(WidgetSizeOption.MINI_2X1) }
    val prefs = uiState.preferences
    val widgetPair: CurrencyPair = prefs.widgetPair
    val snap = uiState.allSnapshots[widgetPair.key] ?: if (widgetPair.key == uiState.selectedPair.key) uiState.snapshot else null
    val rate = snap?.rate ?: if (widgetPair.key == uiState.selectedPair.key) uiState.currentRate else 0.0
    val prevClose = snap?.previousCloseRate ?: rate
    val delta = if (rate > 0.0 && prevClose > 0.0) rate - prevClose else 0.0
    val deltaPct = if (prevClose > 0.0) (delta / prevClose) * 100.0 else 0.0
    val isPositive = delta >= 0.0
    val locale = uiState.preferredLocale
    val tokens = previewTokensFor(selectedStyle)
    val glass = LocalLiquidGlass.current
    val themeTokens = LocalThemeTokens.current

    val previewValues = if (widgetPair.key == uiState.selectedPair.key) {
        uiState.liveTicks.sortedBy { it.fetchedAtMillis }.takeLast(16).map { it.rate }
            .ifEmpty { uiState.history.takeLast(16).map { it.rate } }
    } else {
        emptyList()
    }

    LiquidGlassCard(
        cornerRadius = 28.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("widget_setup_card"),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiquidGlassOrbButton(
                    onClick = {},
                    icon = Icons.Rounded.Widgets,
                    contentDescription = null,
                    highlighted = true,
                    visualSize = 38.dp,
                    iconSize = 19.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Home Screen Widgets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                    )
                    Text(
                        text = "Pick any pair, layout, widget theme & sync cadence",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                    )
                }
            }

            // Widget pair selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Widget Currency Pair", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
                LiquidGlassPill(
                    isActive = true,
                    onClick = onSelectWidgetPair,
                    modifier = Modifier.testTag("widget_pair_picker_button"),
                ) {
                    Text(
                        text = "${widgetPair.baseInfo.flag}${widgetPair.quoteInfo.flag} ${widgetPair.displayLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }

            // 1. Layout Options
            Text("Layout Size", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetSizeOption.entries.forEach { sizeOption ->
                    val selected = selectedSize == sizeOption
                    LiquidGlassPill(
                        isActive = selected,
                        cornerRadius = 16.dp,
                        onClick = { selectedSize = sizeOption },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("widget_size_${sizeOption.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = sizeOption.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) glass.textPrimary else glass.textSecondary,
                                maxLines = 1,
                            )
                            Text(
                                text = sizeOption.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 2. 12 Widget Styles matching all 7 design systems + Liquid Glass variants
            Text("Widget Style", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetStyle.entries.chunked(3).forEach { rowStyles ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowStyles.forEach { style ->
                            StyleSwatchPill(
                                style = style,
                                selected = selectedStyle == style,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("widget_style_${style.key}"),
                            )
                        }
                    }
                }
            }

            // 3. Refresh Interval (WorkManager minimum 15 min)
            Text("Background Refresh Interval", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15 to "15m", 30 to "30m", 60 to "1h", 180 to "3h").forEach { (mins, lbl) ->
                    val active = prefs.widgetRefreshMinutes == mins
                    LiquidGlassPill(
                        isActive = active,
                        onClick = { onSelectRefreshMinutes(mins) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("widget_refresh_${mins}m"),
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                            color = if (active) glass.textPrimary else glass.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }

            // 4. Display Toggles
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassPill(
                    isActive = prefs.widgetShowDelta,
                    onClick = { onUpdateDisplayPrefs(!prefs.widgetShowDelta, prefs.widgetShowTimestamp, prefs.widgetShowProvider) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Delta", style = MaterialTheme.typography.labelSmall, color = glass.textPrimary, modifier = Modifier.padding(vertical = 8.dp))
                }
                LiquidGlassPill(
                    isActive = prefs.widgetShowTimestamp,
                    onClick = { onUpdateDisplayPrefs(prefs.widgetShowDelta, !prefs.widgetShowTimestamp, prefs.widgetShowProvider) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Time", style = MaterialTheme.typography.labelSmall, color = glass.textPrimary, modifier = Modifier.padding(vertical = 8.dp))
                }
                LiquidGlassPill(
                    isActive = prefs.widgetShowProvider,
                    onClick = { onUpdateDisplayPrefs(prefs.widgetShowDelta, prefs.widgetShowTimestamp, !prefs.widgetShowProvider) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Provider", style = MaterialTheme.typography.labelSmall, color = glass.textPrimary, modifier = Modifier.padding(vertical = 8.dp))
                }
            }

            // 5. Accurate Live Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (tokens.isGlassStyle) {
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0A2438), Color(0xFF154E5A), Color(0xFF2B285C)),
                                start = Offset.Zero,
                                end = Offset(900f, 520f),
                            )
                        } else {
                            Brush.verticalGradient(listOf(themeTokens.canvasSolid, themeTokens.surfaceSubtle))
                        }
                    )
                    .border(1.dp, themeTokens.borderSubtle, RoundedCornerShape(24.dp))
                    .padding(16.dp)
                    .animateContentSize(),
                contentAlignment = Alignment.Center,
            ) {
                val formattedRate = if (rate > 0.0) {
                    CurrencyCatalog.formatRate(rate, widgetPair, prefs.precisionOverride, locale)
                } else "${widgetPair.quoteInfo.symbol} --"
                val deltaStr = CurrencyCatalog.formatSignedDelta(delta, widgetPair.quoteCode, locale = locale)
                val pctStr = CurrencyCatalog.formatSignedPercent(deltaPct)
                val sourceShort = snap?.source?.replace(" Live", "") ?: ""

                when (selectedSize) {
                    WidgetSizeOption.MINI_2X1 -> PreviewGlassShell(tokens, 24, Modifier.width(214.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(widgetPair.displayLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.titleColor)
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(formattedRate, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.primaryText)
                                    if (prefs.widgetShowDelta && rate > 0.0) {
                                        Text(pctStr, style = MaterialTheme.typography.labelSmall, color = if (isPositive) tokens.gainColor else tokens.lossColor)
                                    }
                                }
                            }
                            PreviewRefreshOrb(tokens)
                        }
                    }

                    WidgetSizeOption.COMPACT_2X2 -> PreviewGlassShell(tokens, 26, Modifier.width(184.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(widgetPair.slashLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.titleColor)
                                PreviewRefreshOrb(tokens)
                            }
                            Text(formattedRate, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = tokens.primaryText)
                            if (prefs.widgetShowDelta && rate > 0.0) {
                                Text("$pctStr ($deltaStr)", style = MaterialTheme.typography.labelSmall, color = if (isPositive) tokens.gainColor else tokens.lossColor)
                            }
                            if (previewValues.size >= 2) {
                                SmoothPreviewSparkline(
                                    values = previewValues,
                                    strokeColor = if (isPositive) tokens.gainColor else tokens.lossColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp),
                                )
                            } else {
                                Text("Chart loads after sync", style = MaterialTheme.typography.labelSmall, color = tokens.secondaryText)
                            }
                            val foot = buildString {
                                append(if (uiState.isOnline) "LIVE" else "OFFLINE")
                                if (prefs.widgetShowTimestamp) append(" · Now")
                                if (prefs.widgetShowProvider && sourceShort.isNotBlank()) append(" · $sourceShort")
                            }
                            Text(foot, style = MaterialTheme.typography.labelSmall, color = tokens.secondaryText, maxLines = 1)
                        }
                    }

                    WidgetSizeOption.WIDE_4X2 -> PreviewGlassShell(tokens, 26, Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("RUPEEPULSE · ${widgetPair.displayLabel}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.titleColor)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (uiState.isOnline) "LIVE" else "OFFLINE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.titleColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.chipColor)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                    PreviewRefreshOrb(tokens)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1.1f)) {
                                    Text(formattedRate, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = tokens.primaryText)
                                    if (prefs.widgetShowDelta && rate > 0.0) {
                                        Text("$deltaStr ($pctStr)", style = MaterialTheme.typography.labelSmall, color = if (isPositive) tokens.gainColor else tokens.lossColor)
                                    }
                                }
                                if (previewValues.size >= 2) {
                                    SmoothPreviewSparkline(
                                        values = previewValues,
                                        strokeColor = if (isPositive) tokens.gainColor else tokens.lossColor,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .height(44.dp),
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                val footerLeft = buildString {
                                    if (prefs.widgetShowTimestamp) append("4×2 · ${prefs.widgetRefreshMinutes}m sync")
                                    if (prefs.widgetShowProvider && sourceShort.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(sourceShort)
                                    }
                                }
                                Text(footerLeft, style = MaterialTheme.typography.labelSmall, color = tokens.secondaryText)
                                val refAmt = widgetPair.baseInfo.quickPresets.firstOrNull() ?: 100.0
                                Text(
                                    text = if (rate > 0.0) {
                                        "${CurrencyCatalog.formatAmount(refAmt, widgetPair.baseCode, decimalsOverride = 0, locale = locale)} = ${
                                            CurrencyCatalog.formatAmount(rate * refAmt, widgetPair.quoteCode, decimalsOverride = 0, locale = locale)
                                        }"
                                    } else widgetPair.slashLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.primaryText,
                                )
                            }
                        }
                    }
                }
            }

            // Pin CTA
            LiquidGlassPill(
                isActive = true,
                cornerRadius = 18.dp,
                onClick = { onPinWidget(selectedSize) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_widget_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = glass.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add ${selectedSize.label} (${widgetPair.slashLabel})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewRefreshOrb(tokens: PreviewStyleTokens) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(tokens.chipColor)
            .border(0.8.dp, tokens.rimBright.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = tokens.iconTint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun StyleSwatchPill(
    style: WidgetStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val themeTokens = LocalThemeTokens.current
    val orbCore = when (style) {
        WidgetStyle.LIQUID_AURORA -> AuroraCyan
        WidgetStyle.GLASS -> Color(0xFFCFF4FF)
        WidgetStyle.EMERALD -> MintLuminous
        WidgetStyle.SAPPHIRE -> SapphireElectric
        WidgetStyle.ROSE_QUARTZ -> RosePrism
        WidgetStyle.LIGHT -> Color(0xFFEAF7F3)
        WidgetStyle.PURE_LIGHT -> Color(0xFF1D4ED8)
        WidgetStyle.MIDNIGHT_DARK -> Color(0xFF22D3EE)
        WidgetStyle.MATERIAL_YOU -> Color(0xFF6750A4)
        WidgetStyle.PRO_FINANCE -> Color(0xFF38BDF8)
        WidgetStyle.AMOLED_BLACK -> Color(0xFF00E5FF)
        WidgetStyle.AURORA_GRADIENT -> Color(0xFF2DD4BF)
    }
    val orbDeep = when (style) {
        WidgetStyle.LIQUID_AURORA -> Color(0xFF1B1F3A)
        WidgetStyle.GLASS -> Color(0x66FFFFFF)
        WidgetStyle.EMERALD -> Color(0xFF0A2D23)
        WidgetStyle.SAPPHIRE -> Color(0xFF102448)
        WidgetStyle.ROSE_QUARTZ -> Color(0xFF3A1834)
        WidgetStyle.LIGHT -> Color(0xFF9AC5B8)
        WidgetStyle.PURE_LIGHT -> Color(0xFFFFFFFF)
        WidgetStyle.MIDNIGHT_DARK -> Color(0xFF0B1120)
        WidgetStyle.MATERIAL_YOU -> Color(0xFFEADDFF)
        WidgetStyle.PRO_FINANCE -> Color(0xFF0A1628)
        WidgetStyle.AMOLED_BLACK -> Color(0xFF000000)
        WidgetStyle.AURORA_GRADIENT -> Color(0xFF1F1B42)
    }

    LiquidGlassPill(
        isActive = selected,
        accentColor = orbCore,
        cornerRadius = 16.dp,
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(orbCore, orbDeep), Offset(5f, 4f), 22f))
                    .border(1.dp, themeTokens.borderSubtle, CircleShape),
            )
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) themeTokens.pillActiveContent else glass.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PreviewGlassShell(
    tokens: PreviewStyleTokens,
    cornerRadiusDp: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val rDp = (cornerRadiusDp + tokens.cornerRadiusBoost).coerceIn(10, 28)
    val shape = RoundedCornerShape(rDp.dp)
    Box(
        modifier = modifier
            .then(
                if (tokens.isGlassStyle) {
                    Modifier.shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.55f), spotColor = tokens.rimAccent)
                } else {
                    Modifier.shadow(2.dp, shape, ambientColor = Color.Black.copy(alpha = 0.14f))
                }
            )
            .clip(shape)
            .background(tokens.backgroundBrush)
            .drawWithContent {
                val r = rDp.dp.toPx()
                if (tokens.isGlassStyle) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.42f,
                        ),
                        cornerRadius = CornerRadius(r, r),
                    )
                }
                drawContent()
                if (tokens.isGlassStyle) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(tokens.rimBright, tokens.rimAccent.copy(alpha = 0.72f), Color.White.copy(alpha = 0.22f), tokens.rimAccent),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                } else {
                    drawRoundRect(
                        color = tokens.rimAccent,
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            },
    ) {
        content()
    }
}

@Composable
private fun SmoothPreviewSparkline(
    values: List<Double>,
    strokeColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = values.min()
        val maxVal = values.max()
        val mid = (minVal + maxVal) / 2.0
        val effectiveSpan = maxOf(maxVal - minVal, mid * 0.0025, 0.0001)
        val padMin = mid - effectiveSpan * 0.62
        val padSpan = effectiveSpan * 1.24
        val pad = 4.dp.toPx()
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)

        val coords = values.mapIndexed { idx, v ->
            val x = pad + (idx.toFloat() / (values.size - 1)) * w
            val norm = ((v - padMin) / padSpan).toFloat().coerceIn(0f, 1f)
            Offset(x, pad + h * (1f - norm))
        }
        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val ctrlX = (prev.x + curr.x) / 2f
                cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, size.height - pad)
            lineTo(coords.first().x, size.height - pad)
            close()
        }
        drawPath(fillPath, Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.36f), Color.Transparent), pad, size.height - pad))
        drawPath(linePath, strokeColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun previewTokensFor(style: WidgetStyle): PreviewStyleTokens = when (style) {
    WidgetStyle.LIQUID_AURORA -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xD414323C), Color(0xC20F1F2E), Color(0xD41E2242))),
        Color(0xD8FFFFFF), AuroraCyan, AuroraCyan.copy(alpha = 0.22f), AuroraCyan,
        Color(0xFFF5FCFB), Color(0xFFBFDDE2), AuroraCyan, Color(0xFFFF8A92), AuroraCyan,
    )
    WidgetStyle.GLASS -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0x4CFFFFFF), Color(0x26A8DCF4), Color(0x36142838))),
        Color(0xF5FFFFFF), Color(0xCCBCEEFF), Color(0x3EFFFFFF), Color(0xF5FFFFFF),
        Color.White, Color(0xE6F4FAFF), Color(0xFF90E8FF), Color(0xFFFF9CA4), Color.White,
    )
    WidgetStyle.EMERALD -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xD90A2D23), Color(0xCC08211B), Color(0xD9133E31))),
        Color(0xCCE8FFF6), MintLuminous, MintLuminous.copy(alpha = 0.20f), MintLuminous,
        Color.White, Color(0xFFB5D8CC), MintLuminous, Color(0xFFFF8A92), MintLuminous,
    )
    WidgetStyle.SAPPHIRE -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xD9112C54), Color(0xCC0D1E3A), Color(0xD91A2558))),
        Color(0xD8FFFFFF), SapphireElectric, SapphireElectric.copy(alpha = 0.22f), SapphireElectric,
        Color(0xFFF3F8FF), Color(0xFFBDD4F0), SapphireElectric, Color(0xFFFF8A92), SapphireElectric,
    )
    WidgetStyle.ROSE_QUARTZ -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xD93B1B36), Color(0xCC261125), Color(0xD93D1E32))),
        Color(0xD8FFF4F9), RosePrism, RosePrism.copy(alpha = 0.22f), RosePrism,
        Color(0xFFFFF5FA), Color(0xFFE2C6D8), Color(0xFF6CF2C6), RosePrism, RosePrism,
    )
    WidgetStyle.LIGHT -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xEBFFFFFF), Color(0xE0ECF7F4), Color(0xE6DDEEF5))),
        Color(0xFFFFFFFF), Color(0xFF9AC5B8), Color(0xCCD8F1EB), Color(0xFF0C5B46),
        Color(0xFF0E1F1A), Color(0xFF4B635B), Color(0xFF0A8F5C), Color(0xFFD13F49), Color(0xFF0C5B46),
    )
    WidgetStyle.PURE_LIGHT -> PreviewStyleTokens(
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF))),
        Color(0xFFE2E8F0), Color(0xFFE2E8F0), Color(0xFFDBEAFE), Color(0xFF1D4ED8),
        Color(0xFF0F172A), Color(0xFF475569), Color(0xFF047857), Color(0xFFBE123C), Color(0xFF1D4ED8),
        isGlassStyle = false, cornerRadiusBoost = -6,
    )
    WidgetStyle.MIDNIGHT_DARK -> PreviewStyleTokens(
        Brush.verticalGradient(listOf(Color(0xFF131D31), Color(0xFF131D31))),
        Color(0xFF22324B), Color(0xFF22324B), Color(0xFF103A4C), Color(0xFF22D3EE),
        Color(0xFFF1F5F9), Color(0xFF9FB0C7), Color(0xFF2DD4BF), Color(0xFFFB7185), Color(0xFF22D3EE),
        isGlassStyle = false, cornerRadiusBoost = -6,
    )
    WidgetStyle.MATERIAL_YOU -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xEEFFFFFF), Color(0xDDEADDFF), Color(0xDEE8EEFF))),
        Color(0xCCFFFFFF), Color(0x886750A4), Color(0xCCEADDFF), Color(0xFF6750A4),
        Color(0xFF1D1B20), Color(0xFF49454F), Color(0xFF146C2E), Color(0xFFB3261E), Color(0xFF6750A4),
        isGlassStyle = true, cornerRadiusBoost = 0,
    )
    WidgetStyle.PRO_FINANCE -> PreviewStyleTokens(
        Brush.verticalGradient(listOf(Color(0xFF102038), Color(0xFF102038))),
        Color(0xFF1E3554), Color(0xFF1E3554), Color(0xFF133357), Color(0xFF38BDF8),
        Color(0xFFF8FAFC), Color(0xFFA6B9D0), Color(0xFF34D399), Color(0xFFF87171), Color(0xFF38BDF8),
        isGlassStyle = false, cornerRadiusBoost = -12,
    )
    WidgetStyle.AMOLED_BLACK -> PreviewStyleTokens(
        Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF000000))),
        Color(0xFF1E1E22), Color(0xFF1E1E22), Color(0xFF002E33), Color(0xFF00E5FF),
        Color(0xFFFFFFFF), Color(0xFFB3B8C2), Color(0xFF00E676), Color(0xFFFF5252), Color(0xFF00E5FF),
        isGlassStyle = false, cornerRadiusBoost = -6,
    )
    WidgetStyle.AURORA_GRADIENT -> PreviewStyleTokens(
        Brush.linearGradient(listOf(Color(0xFF0D1E36), Color(0xFF112645), Color(0xFF1F1B42))),
        Color(0xFF2B4166), Color(0xFF2B4166), Color(0xFF1A3653), Color(0xFF2DD4BF),
        Color(0xFFF5F8FF), Color(0xFFB3C3DC), Color(0xFF34D399), Color(0xFFFB7185), Color(0xFF2DD4BF),
        isGlassStyle = false, cornerRadiusBoost = -2,
    )
}
