package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.NormalizedComparisonSeries
import com.example.ui.FxUiState
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import java.util.Locale
import kotlin.math.abs

@Composable
fun AdvancedAnalyticsSheetContent(
    uiState: FxUiState,
    onPickComparisonPair: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassOrbButton(
                onClick = {},
                icon = Icons.Rounded.Analytics,
                contentDescription = null,
                highlighted = true,
                visualSize = 40.dp,
                iconSize = 20.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Global FX Analytics",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Text(
                    text = "Historical dispersion, strength & comparison · non-predictive",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )
            }
        }

        // 1. Volatility Summary
        LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Historical Volatility · ${uiState.selectedPair.slashLabel}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                val vol = uiState.volatilityMetrics
                if (vol == null) {
                    Text(
                        text = if (!uiState.supportsHistoricalSeries) {
                            "ECB historical archive does not include ${uiState.selectedPair.slashLabel}; volatility cannot be calculated without fabricating data."
                        } else {
                            "Sync 1Y history to compute 14D and 30D annualized volatility."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        VolMetricItem("14D Ann.", String.format(Locale.US, "%.2f%%", vol.volatility14dAnnualized))
                        VolMetricItem("30D Ann.", String.format(Locale.US, "%.2f%%", vol.volatility30dAnnualized))
                        VolMetricItem("Max 1D Swing", String.format(Locale.US, "%.2f%%", vol.maxDailySwingPercent))
                    }
                    Text(
                        text = "${vol.regimeLabel} (derived from daily log returns, √252 annualized).",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentGlow,
                    )
                }
            }
        }

        // 2. 42-Day Calendar Heatmap (weekend closures vs missing observations distinguished)
        LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "42-Day Return Heatmap · ${uiState.selectedPair.slashLabel}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                if (uiState.calendarHeatmap.isEmpty()) {
                    Text(
                        text = "No daily observations cached for this pair yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                    )
                } else {
                    val weeks = uiState.calendarHeatmap.chunked(7)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        weeks.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                week.forEach { cell ->
                                    val bg = when {
                                        cell.deltaPercent != null && cell.deltaPercent > 0.0 -> {
                                            val strength = (abs(cell.deltaPercent) / 1.2).toFloat().coerceIn(0.22f, 0.90f)
                                            glass.accentGlow.copy(alpha = strength)
                                        }
                                        cell.deltaPercent != null && cell.deltaPercent < 0.0 -> {
                                            val strength = (abs(cell.deltaPercent) / 1.2).toFloat().coerceIn(0.22f, 0.90f)
                                            fxColors.loss.copy(alpha = strength)
                                        }
                                        cell.deltaPercent != null -> tokens.surfaceSubtle.copy(alpha = 0.95f)
                                        cell.isWeekendClosure -> tokens.surfaceSubtle.copy(alpha = 0.55f)
                                        else -> fxColors.offlineAmber.copy(alpha = 0.25f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .border(
                                                0.6.dp,
                                                tokens.borderSubtle,
                                                RoundedCornerShape(6.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val label = when {
                                            cell.deltaPercent != null -> String.format(Locale.US, "%+.1f", cell.deltaPercent)
                                            cell.isWeekendClosure -> "W"
                                            else -> "–"
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.textPrimary.copy(
                                                alpha = if (cell.deltaPercent != null) 0.95f else 0.55f
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LegendChip("Up", glass.accentGlow.copy(alpha = 0.7f))
                        LegendChip("Down", fxColors.loss.copy(alpha = 0.7f))
                        LegendChip("W = Weekend", tokens.surfaceSubtle)
                        LegendChip("– = Missing", fxColors.offlineAmber.copy(alpha = 0.35f))
                    }
                }
            }
        }

        // 3. Pair Comparison (Indexed to 100)
        LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Pair Comparison (Base = 100)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPill(
                        isActive = true,
                        onClick = onPickComparisonPair,
                        modifier = Modifier.testTag("analytics_pick_comparison_pair"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CompareArrows,
                                contentDescription = null,
                                tint = glass.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = uiState.comparisonPair.slashLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = glass.textPrimary,
                            )
                        }
                    }
                }
                val series = uiState.comparisonSeries
                if (series == null) {
                    Text(
                        text = "Select two ECB-archived currency pairs and sync history to view normalized relative movement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                    )
                } else {
                    NormalizedComparisonChart(series = series)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "● ${series.primaryLabel}: ${String.format(Locale.US, "%.2f", series.primaryIndexed.last())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentGlow,
                        )
                        Text(
                            text = "● ${series.secondaryLabel}: ${String.format(Locale.US, "%.2f", series.secondaryIndexed.last())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = fxColors.goldAccent,
                        )
                    }
                }
            }
        }

        // 4. 30-Day Currency Strength Ranking vs USD
        LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "30D Strength vs USD (ECB Archive)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Text(
                    text = "Positive = appreciated against USD. AED & SAR are omitted here because ECB omits pegged Gulf history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )
                if (uiState.currencyStrength.isEmpty()) {
                    Text(
                        text = "Sync 1Y history to rank currency strength.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                    )
                } else {
                    val maxMag = uiState.currencyStrength.maxOf { abs(it.changePercentVsUsd) }.coerceAtLeast(0.5)
                    uiState.currencyStrength.forEach { item ->
                        val frac = (abs(item.changePercentVsUsd) / maxMag).toFloat().coerceIn(0.04f, 1f)
                        val barColor = when {
                            item.currency.code == "USD" -> tokens.textTertiary
                            item.changePercentVsUsd >= 0.0 -> glass.accentGlow
                            else -> fxColors.loss
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${item.currency.flag} ${item.currency.code}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary,
                                modifier = Modifier.width(68.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(tokens.surfaceSubtle),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(barColor),
                                )
                            }
                            Text(
                                text = CurrencyCatalog.formatSignedPercent(item.changePercentVsUsd),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = barColor,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(58.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VolMetricItem(label: String, value: String) {
    val glass = LocalLiquidGlass.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = glass.textPrimary,
        )
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    val glass = LocalLiquidGlass.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.textSecondary,
        )
    }
}

@Composable
private fun NormalizedComparisonChart(
    series: NormalizedComparisonSeries,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current
    val all = series.primaryIndexed + series.secondaryIndexed
    val minV = all.min()
    val maxV = all.max()
    val span = maxOf(maxV - minV, 0.5)
    val padMin = minV - span * 0.1
    val padSpan = (maxV + span * 0.1) - padMin

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .semantics { contentDescription = "Normalized comparison chart for ${series.primaryLabel} vs ${series.secondaryLabel}" }
    ) {
        val w = size.width
        val h = size.height
        fun xFor(i: Int) = (i.toFloat() / (series.labels.size - 1).coerceAtLeast(1)) * w
        fun yFor(v: Double) = h * (1f - ((v - padMin) / padSpan).toFloat().coerceIn(0f, 1f))

        // Base 100 line
        val baseY = yFor(100.0)
        drawLine(
            color = tokens.chartAverageLine,
            start = Offset(0f, baseY),
            end = Offset(w, baseY),
            strokeWidth = 1.dp.toPx(),
        )

        val pPath = Path().apply {
            series.primaryIndexed.forEachIndexed { idx, v ->
                if (idx == 0) moveTo(xFor(idx), yFor(v)) else lineTo(xFor(idx), yFor(v))
            }
        }
        val sPath = Path().apply {
            series.secondaryIndexed.forEachIndexed { idx, v ->
                if (idx == 0) moveTo(xFor(idx), yFor(v)) else lineTo(xFor(idx), yFor(v))
            }
        }
        drawPath(pPath, glass.accentGlow, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(sPath, fxColors.goldAccent, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
