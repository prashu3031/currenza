package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alerts.CsvExporter
import com.example.domain.CurrencyCatalog
import com.example.domain.FxAnalytics
import com.example.domain.HistoryAggregation
import com.example.ui.FxUiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens

private enum class HistoryDirectionFilter(val label: String) {
    ALL("All"),
    UP("Up"),
    DOWN("Down"),
}

@Composable
fun HistoryScreen(
    uiState: FxUiState,
    onSelectAggregation: (HistoryAggregation) -> Unit,
    onPickBaseCurrency: () -> Unit,
    onPickQuoteCurrency: () -> Unit,
    onForceSyncHistory: () -> Unit,
    onBuildCsv: () -> String,
    bottomContentPadding: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    val pair = uiState.selectedPair
    val locale = uiState.preferredLocale
    val context = LocalContext.current
    val fxColors = LocalFxColors.current
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current

    var directionFilter by remember { mutableStateOf(HistoryDirectionFilter.ALL) }
    var dateQuery by remember { mutableStateOf("") }

    val yearlyStats = remember(uiState.history) {
        if (uiState.history.isEmpty()) null
        else {
            val rates = uiState.history.map { it.rate }
            Triple(rates.min(), rates.average(), rates.max())
        }
    }

    val filteredRows = remember(uiState.aggregatedHistory, directionFilter, dateQuery) {
        val q = dateQuery.trim().lowercase()
        uiState.aggregatedHistory.filter { row ->
            val matchDir = when (directionFilter) {
                HistoryDirectionFilter.ALL -> true
                HistoryDirectionFilter.UP -> row.delta > 0.0
                HistoryDirectionFilter.DOWN -> row.delta < 0.0
            }
            val matchDate = q.isEmpty() ||
                row.key.lowercase().contains(q) ||
                row.label.lowercase().contains(q) ||
                row.subLabel.lowercase().contains(q)
            matchDir && matchDate
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing),
        ) {
            // 1. Multi-Pair Offline Cache Summary Card
            item(key = "cache_summary_card") {
                LiquidGlassCard(
                    cornerRadius = 26.dp,
                    highlightTopHalo = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_cache_summary_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (uiState.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (uiState.isOnline) glass.accentGlow else fxColors.offlineAmber,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pair.slashLabel} Historical Ledger",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                                Text(
                                    text = "${uiState.history.size} closing sessions & ${uiState.liveTicks.size} live ticks cached",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                )
                            }
                        }

                        // Dynamic pair pickers
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassPill(isActive = false, onClick = onPickBaseCurrency, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pair.baseInfo.flag} ${pair.baseCode}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                            LiquidGlassPill(isActive = false, onClick = onPickQuoteCurrency, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${pair.quoteInfo.flag} ${pair.quoteCode}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }

                        if (yearlyStats != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                StatMini("1Y Low", CurrencyCatalog.formatRate(yearlyStats.first, pair, locale = locale), fxColors.goldAccent)
                                StatMini("1Y Avg", CurrencyCatalog.formatRate(yearlyStats.second, pair, locale = locale), glass.textPrimary)
                                StatMini("1Y High", CurrencyCatalog.formatRate(yearlyStats.third, pair, locale = locale), fxColors.gain)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiquidGlassPill(
                                isActive = true,
                                onClick = { if (!uiState.isRefreshing) onForceSyncHistory() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_full_history_button"),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = glass.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync 1Y", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                                }
                            }
                            LiquidGlassPill(
                                isActive = false,
                                onClick = {
                                    val csv = onBuildCsv()
                                    CsvExporter.shareCsvText(context, pair, csv)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_csv_button"),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = glass.accentGlow, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export CSV", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Aggregation Pills (Daily / Weekly / Monthly / Yearly)
            item(key = "history_aggregation") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HistoryAggregation.entries.forEach { agg ->
                        val selected = uiState.historyAggregation == agg
                        LiquidGlassPill(
                            isActive = selected,
                            onClick = { onSelectAggregation(agg) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_agg_${agg.name.lowercase()}"),
                        ) {
                            Text(
                                text = agg.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) glass.textPrimary else glass.textSecondary,
                                modifier = Modifier.padding(vertical = 9.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 3. Date search & direction filter
            item(key = "history_search_filter") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateQuery,
                        onValueChange = { dateQuery = it },
                        placeholder = { Text("Filter by date (e.g. 2026-11 or Dec)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.accentGlow) },
                        trailingIcon = {
                            if (dateQuery.isNotEmpty()) {
                                IconButton(onClick = { dateQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear filter", tint = glass.textSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(tokens.inputCornerRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.inputFocusedBorder,
                            unfocusedBorderColor = tokens.inputBorder,
                            focusedContainerColor = tokens.inputBg,
                            unfocusedContainerColor = tokens.inputBg,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HistoryDirectionFilter.entries.forEach { item ->
                            val selected = directionFilter == item
                            val label = when (item) {
                                HistoryDirectionFilter.ALL -> "All"
                                HistoryDirectionFilter.UP -> "${pair.baseCode} Up"
                                HistoryDirectionFilter.DOWN -> "${pair.quoteCode} Up"
                            }
                            LiquidGlassPill(
                                isActive = selected,
                                onClick = { directionFilter = item },
                                modifier = Modifier.testTag("history_filter_${item.name.lowercase()}"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) glass.textPrimary else glass.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Honest empty / Gulf-peg note
            if (!uiState.supportsHistoricalSeries) {
                item(key = "non_ecb_notice") {
                    LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Historical ECB Archive Unavailable for ${pair.slashLabel}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = fxColors.offlineAmber,
                            )
                            Text(
                                text = "The European Central Bank (Frankfurter API) does not publish historical series for AED or SAR. To avoid fabricating historical data, no synthetic rows are generated. Live/daily reference quotes from Open ER-API remain available on the Live and Convert tabs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary,
                            )
                        }
                    }
                }
            } else if (filteredRows.isEmpty()) {
                item(key = "empty_history") {
                    Text(
                        text = if (uiState.history.isEmpty()) {
                            "No cached historical sessions yet. Tap Sync 1Y while online."
                        } else {
                            "No observations match your current filter. Weekend FX market closures are excluded rather than filled."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            } else {
                items(filteredRows, key = { it.key }) { row ->
                    val isUp = row.delta >= 0.0
                    val deltaColor = if (isUp) fxColors.gain else fxColors.loss
                    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                                Text(
                                    text = row.subLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyCatalog.formatRate(row.closingRate, pair, precisionOverride = uiState.preferences.precisionOverride, locale = locale),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(
                                        imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                        contentDescription = null,
                                        tint = deltaColor,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = CurrencyCatalog.formatSignedPercent(row.deltaPercent),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = deltaColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "history_market_closure_note") {
                Text(
                    text = "Market closures (weekends and ECB target holidays) are intentionally omitted from the ledger instead of interpolating artificial closing prices.",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String, color: Color) {
    val glass = LocalLiquidGlass.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}
