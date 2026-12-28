package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WatchlistDisplayStyle
import com.example.data.remote.LiveSpotQuote
import com.example.domain.ChartTimeframe
import com.example.domain.CrossRateEngine
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.DataFreshness
import com.example.domain.FxAnalytics
import com.example.ui.FxUiState
import com.example.ui.components.DailyMomentumBarChart
import com.example.ui.components.InteractiveRateLineChart
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassOrbButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassToggle
import com.example.ui.components.MovingAverageComparisonChart
import com.example.ui.components.RangePositionGauge
import com.example.data.local.ThemeFamily
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SurfaceRenderMode
import java.util.Locale

@Composable
fun LiveHomeScreen(
    uiState: FxUiState,
    onRefresh: () -> Unit,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
    onToggleAutoPoll: (Boolean) -> Unit,
    onSelectFeedSource: (String) -> Unit,
    onOpenConverter: () -> Unit,
    onPickBaseCurrency: () -> Unit,
    onPickQuoteCurrency: () -> Unit,
    onSwapPair: () -> Unit,
    onSelectPair: (CurrencyPair) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenManageWatchlist: () -> Unit,
    onSetWatchlistDisplayStyle: (WatchlistDisplayStyle) -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    bottomContentPadding: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    var scrubbedIndex by remember(uiState.selectedPair.key, uiState.selectedTimeframe, uiState.chartPoints.size) {
        mutableStateOf<Int?>(null)
    }
    var selectedMomentumIdx by remember(uiState.selectedPair.key, uiState.momentumPoints.size) {
        mutableStateOf<Int?>(null)
    }
    val presets = uiState.selectedPair.baseInfo.quickPresets
    var quickAmountText by rememberSaveable(uiState.selectedPair.baseCode) {
        mutableStateOf(
            presets.getOrNull(2)?.toInt()?.toString() ?: "1000"
        )
    }
    val quickAmount = quickAmountText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0

    val showWarningBanner = !uiState.isOnline ||
        uiState.freshness.isStaleWarning ||
        uiState.snapshot?.isMixedProvider == true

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
                top = 4.dp,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(LocalThemeTokens.current.sectionSpacing),
        ) {
            // Stale / Offline / Mixed-provider status banner
            item(key = "freshness_banner") {
                AnimatedVisibility(
                    visible = showWarningBanner,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    FreshnessWarningBanner(uiState = uiState, onRefresh = onRefresh)
                }
            }

            // 1. Dynamic Pair Selector Bar
            item(key = "pair_selector_bar") {
                DynamicPairSelectorBar(
                    uiState = uiState,
                    onPickBase = onPickBaseCurrency,
                    onPickQuote = onPickQuoteCurrency,
                    onSwap = onSwapPair,
                    onToggleFavorite = onToggleFavorite,
                )
            }

            // 2. Currency Watchlist
            item(key = "watchlist_strip") {
                CurrencyWatchlistSection(
                    uiState = uiState,
                    onSelectPair = onSelectPair,
                    onOpenManage = onOpenManageWatchlist,
                    onSetDisplayStyle = onSetWatchlistDisplayStyle,
                )
            }

            // 3. Hero Live Rate Card
            item(key = "hero_live_card") {
                HeroLiveRateCard(
                    uiState = uiState,
                    onToggleAutoPoll = onToggleAutoPoll,
                    onSelectFeedSource = onSelectFeedSource,
                )
            }

            // 4. Interactive Quick Convert Glass Bridge
            item(key = "quick_convert_bridge") {
                QuickConvertGlassBridge(
                    uiState = uiState,
                    amountText = quickAmountText,
                    amountValue = quickAmount,
                    onAmountTextChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 12) {
                            quickAmountText = cleaned
                        }
                    },
                    onSelectPreset = { quickAmountText = it.toInt().toString() },
                    onOpenConverter = onOpenConverter,
                )
            }

            // 5. Exchange Rate Trajectory Chart Card
            item(key = "line_chart_card") {
                HistoricalLineChartCard(
                    uiState = uiState,
                    scrubbedIndex = scrubbedIndex,
                    onScrubIndex = { scrubbedIndex = it },
                    onSelectTimeframe = onSelectTimeframe,
                )
            }

            // 6. Daily Momentum Bar Chart Card
            item(key = "momentum_chart_card") {
                DailyMomentumCard(
                    uiState = uiState,
                    selectedIndex = selectedMomentumIdx,
                    onSelectIndex = { selectedMomentumIdx = it },
                )
            }

            // 7. Moving Averages Card (interactive 1Y–5Y multi-year selector)
            item(key = "trend_ma_card") {
                TrendAndMovingAveragesCard(uiState = uiState)
            }

            // 8. Quick Entry Row: Alerts & Advanced Analytics
            item(key = "intelligence_actions") {
                IntelligenceActionRow(
                    uiState = uiState,
                    onOpenAlerts = onOpenAlerts,
                    onOpenAnalytics = onOpenAnalytics,
                )
            }
        }
    }
}

@Composable
private fun FreshnessWarningBanner(
    uiState: FxUiState,
    onRefresh: () -> Unit,
) {
    val fxColors = LocalFxColors.current
    val glass = LocalLiquidGlass.current
    val snap = uiState.snapshot
    val title = when {
        !uiState.isOnline -> "OFFLINE CACHED — ${uiState.selectedPair.slashLabel}"
        uiState.freshness == DataFreshness.STALE -> "STALE CACHED — Data is older than 72 hours"
        snap?.isMixedProvider == true -> "Mixed-provider cross rate"
        else -> "OFFLINE CACHED — Showing last saved quote"
    }
    val detailText = when {
        snap?.isMixedProvider == true && snap.providerBreakdown.isNotBlank() ->
            "${snap.providerBreakdown} · Obs ${FxAnalytics.formatSyncTimestamp(snap.observedAtMillis)}"
        else -> "Obs ${FxAnalytics.formatSyncTimestamp(snap?.observedAtMillis ?: 0L)} · Fetched ${FxAnalytics.formatTimeWithZone(snap?.fetchedAtMillis ?: 0L)}"
    }
    val icon = if (!uiState.isOnline) Icons.Rounded.CloudOff else Icons.Rounded.WarningAmber

    LiquidGlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_status_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(fxColors.offlineAmber.copy(alpha = 0.16f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fxColors.offlineAmber, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )
            }
            if (uiState.isOnline) {
                LiquidGlassOrbButton(
                    onClick = onRefresh,
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Retry refresh",
                    visualSize = 36.dp,
                    iconSize = 18.dp,
                )
            }
        }
    }
}

@Composable
private fun DynamicPairSelectorBar(
    uiState: FxUiState,
    onPickBase: () -> Unit,
    onPickQuote: () -> Unit,
    onSwap: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val pair = uiState.selectedPair

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LiquidGlassPill(
            isActive = false,
            cornerRadius = 18.dp,
            onClick = onPickBase,
            modifier = Modifier
                .weight(1f)
                .testTag("live_base_currency_picker"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = pair.baseInfo.flag, fontSize = 18.sp)
                Text(
                    text = pair.baseCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = glass.textSecondary, modifier = Modifier.size(16.dp))
            }
        }

        LiquidGlassOrbButton(
            onClick = onSwap,
            icon = Icons.Rounded.SwapHoriz,
            contentDescription = "Swap ${pair.slashLabel}",
            highlighted = true,
            visualSize = 40.dp,
            iconSize = 20.dp,
            modifier = Modifier.testTag("live_swap_pair_button"),
        )

        LiquidGlassPill(
            isActive = false,
            cornerRadius = 18.dp,
            onClick = onPickQuote,
            modifier = Modifier
                .weight(1f)
                .testTag("live_quote_currency_picker"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = pair.quoteInfo.flag, fontSize = 18.sp)
                Text(
                    text = pair.quoteCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = glass.textSecondary, modifier = Modifier.size(16.dp))
            }
        }

        LiquidGlassOrbButton(
            onClick = onToggleFavorite,
            icon = if (uiState.isCurrentPairFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            contentDescription = if (uiState.isCurrentPairFavorite) "Remove from watchlist" else "Add to watchlist",
            iconTint = if (uiState.isCurrentPairFavorite) fxColors.goldAccent else glass.textSecondary,
            visualSize = 40.dp,
            iconSize = 20.dp,
            modifier = Modifier.testTag("live_favorite_pair_button"),
        )
    }
}

@Composable
private fun CurrencyWatchlistSection(
    uiState: FxUiState,
    onSelectPair: (CurrencyPair) -> Unit,
    onOpenManage: () -> Unit,
    onSetDisplayStyle: (WatchlistDisplayStyle) -> Unit,
) {
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current
    val rowState = rememberLazyListState()

    val favoritePairs = remember(uiState.preferences.favoritePairKeys) {
        uiState.preferences.favoritePairKeys.map { CurrencyPair.fromKey(it) }.distinctBy { it.key }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // Compact header row with zero wasted vertical gap
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = fxColors.goldAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                )
                Text(
                    text = "${favoritePairs.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = tokens.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.surfaceSubtle)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }

            LiquidGlassPill(
                isActive = false,
                cornerRadius = 14.dp,
                onClick = onOpenManage,
                modifier = Modifier.testTag("watchlist_manage_toggle"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.textSecondary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Manage favorites",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }

        // Balanced horizontal glass pill strip: 2 crisp full cards + inviting peek of the next
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cardSpacing = 10.dp
            val cardWidth = ((maxWidth - cardSpacing * 2) / 2.25f).coerceIn(146.dp, 180.dp)
            val isTerminal = tokens.cardStyle == com.example.ui.theme.CardStyle.TERMINAL_PANEL
            val pillCorner = when {
                isTerminal -> 4.dp
                tokens.cardStyle == com.example.ui.theme.CardStyle.MINIMAL_HAIRLINE -> 10.dp
                else -> 18.dp
            }

            LazyRow(
                state = rowState,
                horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                contentPadding = PaddingValues(vertical = 2.dp, horizontal = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val fadePx = 22.dp.toPx()
                        if (rowState.canScrollForward && size.width > fadePx * 2) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Black, Color.Transparent),
                                    startX = size.width - fadePx,
                                    endX = size.width,
                                ),
                                topLeft = Offset(size.width - fadePx, 0f),
                                size = Size(fadePx, size.height),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        if (rowState.canScrollBackward && size.width > fadePx * 2) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                    startX = 0f,
                                    endX = fadePx,
                                ),
                                topLeft = Offset.Zero,
                                size = Size(fadePx, size.height),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
            ) {
                items(favoritePairs, key = { it.key }) { pair ->
                    val selected = pair.key == uiState.selectedPair.key
                    val snap = uiState.allSnapshots[pair.key]
                    val deltaPct = if (snap != null && snap.previousCloseRate > 0.0) {
                        ((snap.rate - snap.previousCloseRate) / snap.previousCloseRate) * 100.0
                    } else {
                        0.0
                    }
                    val deltaColor = if (deltaPct >= 0.0) fxColors.gain else fxColors.loss

                    LiquidGlassPill(
                        isActive = selected,
                        cornerRadius = pillCorner,
                        onClick = { onSelectPair(pair) },
                        modifier = Modifier
                            .width(cardWidth)
                            .testTag("watchlist_chip_${pair.key}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${pair.baseInfo.flag}${pair.quoteInfo.flag}",
                                    fontSize = 14.sp,
                                )
                                Text(
                                    text = pair.slashLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = tokens.rateFontFamily,
                                    ),
                                    color = if (selected) tokens.pillActiveContent else tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (snap != null) {
                                        CurrencyCatalog.formatRate(snap.rate, pair, locale = uiState.preferredLocale)
                                    } else {
                                        "Tap to load"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = tokens.rateFontFamily,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (snap != null) {
                                        if (selected) tokens.pillActiveContent else tokens.textPrimary
                                    } else {
                                        tokens.textSecondary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (snap != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = CurrencyCatalog.formatSignedPercent(deltaPct),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = deltaColor,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(if (isTerminal) 3.dp else 6.dp))
                                            .background(deltaColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "watchlist_add_inline") {
                    LiquidGlassPill(
                        isActive = false,
                        cornerRadius = pillCorner,
                        onClick = onOpenManage,
                        modifier = Modifier.testTag("watchlist_add_inline_button"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add or manage favorites",
                                tint = tokens.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroLiveRateCard(
    uiState: FxUiState,
    onToggleAutoPoll: (Boolean) -> Unit,
    onSelectFeedSource: (String) -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val pair = uiState.selectedPair
    val isPositive = uiState.dailyDelta >= 0.0
    val deltaColor = if (isPositive) fxColors.gain else fxColors.loss
    var inspectedSource by remember(pair.key) { mutableStateOf<String?>(null) }
    val inspectedQuote: LiveSpotQuote? = remember(inspectedSource, uiState.liveFeedQuotes) {
        inspectedSource?.let { src -> uiState.liveFeedQuotes.firstOrNull { it.source == src } }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_badge_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dot_alpha",
    )

    val formattedFullRate = remember(uiState.currentRate, pair.key, uiState.preferences.defaultPrecision, uiState.preferences.preferredLocaleTag) {
        CurrencyCatalog.formatRate(
            rate = uiState.currentRate,
            pair = pair,
            precisionOverride = uiState.preferences.precisionOverride,
            locale = uiState.preferredLocale,
        )
    }

    val rateDisplay = remember(formattedFullRate, glass.textPrimary, glass.rateFractionColor) {
        val dotIndex = formattedFullRate.indexOf('.')
        if (dotIndex > 0) {
            buildAnnotatedString {
                withStyle(SpanStyle(color = glass.textPrimary, fontWeight = FontWeight.Bold)) {
                    append(formattedFullRate.substring(0, dotIndex + 1))
                }
                withStyle(SpanStyle(color = glass.rateFractionColor, fontWeight = FontWeight.Light)) {
                    append(formattedFullRate.substring(dotIndex + 1))
                }
            }
        } else {
            buildAnnotatedString {
                withStyle(SpanStyle(color = glass.textPrimary, fontWeight = FontWeight.Bold)) {
                    append(formattedFullRate)
                }
            }
        }
    }

    val inverseRate = if (uiState.currentRate > 0.0) 1.0 / uiState.currentRate else 0.0
    val freshnessColor = when (uiState.freshness) {
        DataFreshness.LIVE -> glass.accentGlow
        DataFreshness.DELAYED, DataFreshness.REFERENCE -> fxColors.goldAccent
        DataFreshness.CACHED, DataFreshness.STALE, DataFreshness.OFFLINE -> fxColors.offlineAmber
    }

    val tokens = LocalThemeTokens.current
    LiquidGlassCard(
        cornerRadius = 30.dp,
        highlightTopHalo = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_card"),
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiquidGlassPill(isActive = uiState.freshness == DataFreshness.LIVE, accentColor = freshnessColor) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(if (uiState.freshness == DataFreshness.LIVE) dotAlpha else 1f)
                                    .clip(CircleShape)
                                    .background(freshnessColor),
                            )
                            Text(
                                text = uiState.freshness.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = glass.textPrimary,
                            )
                        }
                    }

                    Text(
                        text = uiState.rateType.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.rateFontFamily),
                        color = glass.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(if (tokens.compactDensity) 3.dp else 8.dp))
                            .background(tokens.surfaceSubtle)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (tokens.compactDensity) 8.dp else 10.dp))

            Text(
                text = "1 ${pair.baseInfo.name} equals",
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary,
            )

            Text(
                text = rateDisplay,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (tokens.compactDensity) 34.sp else 40.sp,
                    lineHeight = if (tokens.compactDensity) 40.sp else 46.sp,
                    fontFamily = tokens.rateFontFamily,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("hero_live_rate_value"),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val deltaShape = RoundedCornerShape(if (tokens.compactDensity) 4.dp else 50.dp)
                Row(
                    modifier = Modifier
                        .clip(deltaShape)
                        .background(deltaColor.copy(alpha = if (tokens.cardStyle == com.example.ui.theme.CardStyle.OLED_PURE) 0.12f else 0.16f))
                        .border(0.8.dp, deltaColor.copy(alpha = 0.55f), deltaShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isPositive) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${CurrencyCatalog.formatSignedDelta(uiState.dailyDelta, pair.quoteCode, locale = uiState.preferredLocale)} (${CurrencyCatalog.formatSignedPercent(uiState.dailyDeltaPercent)})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.rateFontFamily,
                        ),
                        color = deltaColor,
                    )
                }

                if (inverseRate > 0.0) {
                    Text(
                        text = "1 ${pair.quoteCode} = ${CurrencyCatalog.formatRate(inverseRate, pair.inverted(), locale = uiState.preferredLocale)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = LocalThemeTokens.current.divider)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val providerName = uiState.snapshot?.source ?: "Syncing provider..."
                    Text(
                        text = if (uiState.isRefreshing) "Refreshing live feeds..." else providerName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                    )
                    val obsStr = uiState.snapshot?.let { FxAnalytics.formatSyncTimestamp(it.observedAtMillis) } ?: "--"
                    val fetchStr = uiState.snapshot?.let { FxAnalytics.formatTimeWithZone(it.fetchedAtMillis) } ?: "--"
                    val countdownStr = if (uiState.preferences.autoPollEnabled && uiState.isOnline) {
                        " · Next ${uiState.secondsToNextTick}s"
                    } else ""
                    Text(
                        text = "Obs $obsStr\nFetched $fetchStr$countdownStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                        maxLines = 3,
                    )
                    if (uiState.snapshot?.isMixedProvider == true || (uiState.snapshot?.legTimestampSkewMillis ?: 0L) > CrossRateEngine.MAX_INDICATIVE_LEG_SKEW_MS) {
                        val provenanceNote = uiState.snapshot?.providerBreakdown?.takeIf { it.isNotBlank() }
                            ?: "Cross-rate legs have ${(uiState.snapshot?.legTimestampSkewMillis ?: 0L) / 60_000L}m timestamp skew"
                        Text(
                            text = provenanceNote,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = fxColors.offlineAmber,
                            maxLines = 2,
                        )
                    }
                }
                LiquidGlassToggle(
                    checked = uiState.preferences.autoPollEnabled,
                    onCheckedChange = onToggleAutoPoll,
                    modifier = Modifier.testTag("auto_poll_toggle"),
                )
            }

            // Interactive Live Provider Feed Comparison Chips
            if (uiState.liveFeedQuotes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.liveFeedQuotes.forEach { quote ->
                        val active = uiState.snapshot?.source == quote.source
                        val inspected = inspectedSource == quote.source
                        val shortName = quote.source
                            .replace(" Live", "")
                            .replace(" Finance", "")
                            .replace("Mid-Market Avg", "Avg")
                        LiquidGlassPill(
                            isActive = active || inspected,
                            accentColor = if (inspected && !active) fxColors.goldAccent else glass.accentGlow,
                            onClick = {
                                inspectedSource = if (inspectedSource == quote.source) null else quote.source
                            },
                            modifier = Modifier.testTag("feed_pill_${shortName.lowercase().replace(" ", "_")}"),
                        ) {
                            Text(
                                text = "$shortName ${CurrencyCatalog.formatRate(quote.rate, pair, locale = uiState.preferredLocale)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active || inspected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (active || inspected) glass.textPrimary else glass.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = inspectedQuote != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    inspectedQuote?.let { quote ->
                        val isActiveSource = uiState.snapshot?.source == quote.source
                        val spread = CrossRateEngine.computeSpread(quote.rate, uiState.currentRate)
                        val spreadColor = when {
                            spread == null -> glass.textSecondary
                            kotlin.math.abs(spread.second) < 0.0005 -> glass.accentGlow
                            spread.first > 0.0 -> fxColors.gain
                            else -> fxColors.loss
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(LocalThemeTokens.current.surfaceSubtle)
                                .border(0.8.dp, glass.accentGlow.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                                .testTag("provider_inspector_panel"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = quote.source,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary,
                                    )
                                    Text(
                                        text = quote.rateType.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                    )
                                }
                                IconButton(onClick = { inspectedSource = null }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close provider details",
                                        tint = glass.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = CurrencyCatalog.formatRate(quote.rate, pair, precisionOverride = uiState.preferences.precisionOverride, locale = uiState.preferredLocale),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                                if (spread != null) {
                                    val diffLabel = if (kotlin.math.abs(spread.second) < 0.0005) {
                                        "Matches reference"
                                    } else {
                                        "${CurrencyCatalog.formatSignedDelta(spread.first, pair.quoteCode, locale = uiState.preferredLocale)} (${CurrencyCatalog.formatSignedPercent(spread.second)})"
                                    }
                                    Text(
                                        text = diffLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = spreadColor,
                                    )
                                }
                            }
                            Text(
                                text = "Observed ${FxAnalytics.formatSyncTimestamp(quote.observedAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                LiquidGlassPill(
                                    isActive = isActiveSource,
                                    onClick = {
                                        if (!isActiveSource) onSelectFeedSource(quote.source)
                                        inspectedSource = null
                                    },
                                    modifier = Modifier.testTag("provider_use_active_button"),
                                ) {
                                    Text(
                                        text = if (isActiveSource) "Active Reference" else "Use as Active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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

@Composable
private fun QuickConvertGlassBridge(
    uiState: FxUiState,
    amountText: String,
    amountValue: Double,
    onAmountTextChange: (String) -> Unit,
    onSelectPreset: (Double) -> Unit,
    onOpenConverter: () -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val pair = uiState.selectedPair
    val converted = if (uiState.currentRate > 0.0 && amountValue > 0.0) amountValue * uiState.currentRate else 0.0
    val precision = uiState.preferences.precisionOverride

    LiquidGlassCard(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(LocalThemeTokens.current.inputBg)
                        .border(0.9.dp, LocalThemeTokens.current.inputBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = pair.baseInfo.flag, fontSize = 16.sp)
                    Text(
                        text = pair.baseInfo.symbol,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = glass.accentGlow,
                    )
                    BasicTextField(
                        value = amountText,
                        onValueChange = onAmountTextChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = glass.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(glass.accentGlow),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_bridge_amount"),
                        decorationBox = { inner ->
                            if (amountText.isEmpty()) {
                                Text("0", style = MaterialTheme.typography.labelLarge, color = glass.textSecondary)
                            }
                            inner()
                        },
                    )
                    Text(
                        text = pair.baseCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                    )
                }

                LiquidGlassOrbButton(
                    onClick = onOpenConverter,
                    icon = Icons.Rounded.SwapHoriz,
                    contentDescription = "Open full converter",
                    highlighted = true,
                    visualSize = 40.dp,
                    iconSize = 20.dp,
                    modifier = Modifier.testTag("quick_bridge_open_converter"),
                )

                LiquidGlassPill(
                    isActive = false,
                    cornerRadius = 16.dp,
                    onClick = onOpenConverter,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_bridge_result"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = pair.quoteInfo.flag, fontSize = 16.sp)
                        Text(
                            text = if (uiState.currentRate > 0.0) {
                                "${CurrencyCatalog.formatAmount(converted, pair.quoteCode, decimalsOverride = precision, locale = uiState.preferredLocale)} ${pair.quoteCode}"
                            } else "-- ${pair.quoteCode}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = glass.accentGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pair.baseInfo.quickPresets.take(4).forEach { preset ->
                    val presetStr = preset.toInt().toString()
                    val selected = amountText == presetStr
                    LiquidGlassPill(
                        isActive = selected,
                        cornerRadius = 12.dp,
                        onClick = { onSelectPreset(preset) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = CurrencyCatalog.formatAmount(preset, pair.baseCode, decimalsOverride = 0, locale = uiState.preferredLocale),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) glass.textPrimary else glass.textSecondary,
                            modifier = Modifier.padding(vertical = 6.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoricalLineChartCard(
    uiState: FxUiState,
    scrubbedIndex: Int?,
    onScrubIndex: (Int?) -> Unit,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val pair = uiState.selectedPair
    val stats = uiState.periodStats
    val isPositive = (stats?.netChange ?: uiState.dailyDelta) >= 0.0
    val scrubbedPoint = scrubbedIndex?.let { uiState.chartPoints.getOrNull(it) }

    LiquidGlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = glass.accentGlow, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Exchange Rate Trajectory",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                        )
                    }
                    val firstRate = uiState.chartPoints.firstOrNull()?.rate ?: 0.0
                    val subtitle = when {
                        scrubbedPoint != null -> {
                            val pct = if (firstRate > 0.0) ((scrubbedPoint.rate - firstRate) / firstRate) * 100.0 else 0.0
                            "${scrubbedPoint.detailLabel}: ${
                                CurrencyCatalog.formatRate(scrubbedPoint.rate, pair, precisionOverride = uiState.preferences.precisionOverride, locale = uiState.preferredLocale)
                            } (${CurrencyCatalog.formatSignedPercent(pct)})"
                        }
                        stats != null -> "${uiState.selectedTimeframe.label}: ${
                            CurrencyCatalog.formatSignedDelta(stats.netChange, pair.quoteCode, locale = uiState.preferredLocale)
                        } (${CurrencyCatalog.formatSignedPercent(stats.netChangePercent)}) · Slide to inspect"
                        !uiState.supportsHistoricalSeries -> "Historical ECB archive omits ${pair.slashLabel}; LIVE ticks shown as collected."
                        else -> "Syncing historical observations..."
                    }
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChartTimeframe.entries.forEach { tf ->
                    val selected = uiState.selectedTimeframe == tf
                    LiquidGlassPill(
                        isActive = selected,
                        cornerRadius = 14.dp,
                        onClick = { onSelectTimeframe(tf) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timeframe_${tf.label.lowercase()}"),
                    ) {
                        Text(
                            text = tf.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) glass.textPrimary else glass.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            InteractiveRateLineChart(
                points = uiState.chartPoints,
                isPositiveTrend = isPositive,
                showLivePulse = uiState.isOnline,
                selectedIndex = scrubbedIndex,
                onSelectIndex = onScrubIndex,
                pairLabel = pair.slashLabel,
                pair = pair,
                locale = uiState.preferredLocale,
                precisionOverride = uiState.preferences.precisionOverride,
                modifier = Modifier.fillMaxWidth(),
            )

            if (stats != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricBadge("Period Low", CurrencyCatalog.formatRate(stats.low, pair, locale = uiState.preferredLocale), fxColors.goldAccent)
                    MetricBadge("Average", CurrencyCatalog.formatRate(stats.average, pair, locale = uiState.preferredLocale), glass.textPrimary)
                    MetricBadge("Period High", CurrencyCatalog.formatRate(stats.high, pair, locale = uiState.preferredLocale), fxColors.gain)
                }
            }
        }
    }
}

@Composable
private fun MetricBadge(label: String, value: String, valueColor: Color) {
    val glass = LocalLiquidGlass.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}

@Composable
private fun DailyMomentumCard(
    uiState: FxUiState,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
) {
    val glass = LocalLiquidGlass.current
    val pair = uiState.selectedPair
    val selected = selectedIndex?.let { uiState.momentumPoints.getOrNull(it) }

    LiquidGlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = glass.accentGlow, modifier = Modifier.size(18.dp))
                Text(
                    text = "Daily Momentum · ${pair.slashLabel}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
            }
            Text(
                text = if (selected != null) {
                    "${selected.shortDate}: ${CurrencyCatalog.formatSignedDelta(selected.delta, pair.quoteCode, locale = uiState.preferredLocale)} (${CurrencyCatalog.formatSignedPercent(selected.deltaPercent)})"
                } else {
                    "Daily session changes from official closing observations"
                },
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            DailyMomentumBarChart(
                items = uiState.momentumPoints,
                selectedIndex = selectedIndex,
                onSelectIndex = onSelectIndex,
                pairLabel = pair.slashLabel,
            )
        }
    }
}

@Composable
private fun TrendAndMovingAveragesCard(uiState: FxUiState) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current
    val pair = uiState.selectedPair
    var selectedYears by rememberSaveable { mutableIntStateOf(1) }

    val filteredHistory = remember(uiState.history, selectedYears) {
        if (uiState.history.isEmpty()) emptyList()
        else {
            val sorted = uiState.history.sortedBy { it.dateIso }
            // Approximate business days (~252 per year) for the selected multi-year window
            val maxPoints = selectedYears * 260
            if (sorted.size <= maxPoints) sorted else sorted.takeLast(maxPoints)
        }
    }

    val maPoints = remember(filteredHistory) {
        val raw = FxAnalytics.computeMovingAverages(filteredHistory, windowPoints = filteredHistory.size.coerceAtLeast(10))
        if (raw.size <= 120) raw
        else {
            val step = (raw.size - 1).toDouble() / 119.0
            (0 until 120).map { i -> raw[(i * step).toInt().coerceIn(0, raw.lastIndex)] }
        }
    }

    val latestSma7 = maPoints.lastOrNull()?.sma7
    val latestSma30 = maPoints.lastOrNull()?.sma30
    val periodLow = remember(filteredHistory) { filteredHistory.minOfOrNull { it.rate } }
    val periodHigh = remember(filteredHistory) { filteredHistory.maxOfOrNull { it.rate } }

    val shortTrendSignal = remember(latestSma7, latestSma30) {
        if (latestSma7 == null || latestSma30 == null || latestSma30 <= 0.0) null
        else {
            val diff = (latestSma7 - latestSma30) / latestSma30
            when {
                diff > 0.0015 -> "Above 30D"
                diff < -0.0015 -> "Below 30D"
                else -> "Equilibrium"
            }
        }
    }

    val actualSpanMonths = remember(filteredHistory) {
        if (filteredHistory.size < 2) 0
        else (filteredHistory.size / 21).coerceAtLeast(1)
    }

    LiquidGlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Aligned single-line heading + crisp trend badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Moving Averages",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (shortTrendSignal != null) {
                    Text(
                        text = shortTrendSignal,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.accentGlow,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(glass.accentGlow.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "Compares short-term (7D) vs. long-term (30D) averages to spot trend shifts.",
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary,
            )

            MovingAverageComparisonChart(points = maPoints)

            if (latestSma7 != null && latestSma30 != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricBadge("7D SMA", CurrencyCatalog.formatRate(latestSma7, pair, locale = uiState.preferredLocale), glass.accentGlow)
                    MetricBadge("30D SMA", CurrencyCatalog.formatRate(latestSma30, pair, locale = uiState.preferredLocale), fxColors.goldAccent)
                }
            }

            if (periodLow != null && periodHigh != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${selectedYears}Y Low ${CurrencyCatalog.formatRate(periodLow, pair, locale = uiState.preferredLocale)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.rateFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = glass.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = "${selectedYears}Y High ${CurrencyCatalog.formatRate(periodHigh, pair, locale = uiState.preferredLocale)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = tokens.rateFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = glass.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            // Interactive multi-year window slider (1Y to 5Y)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Time Window",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (selectedYears == 1) "1 Year" else "$selectedYears Years",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = tokens.rateFontFamily,
                        ),
                        color = glass.accentGlow,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Slider(
                    value = selectedYears.toFloat(),
                    onValueChange = { selectedYears = it.toInt().coerceIn(1, 5) },
                    valueRange = 1f..5f,
                    steps = 3,
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accentGlow,
                        activeTrackColor = glass.accentGlow,
                        inactiveTrackColor = tokens.surfaceSubtle,
                        activeTickColor = glass.textPrimary.copy(alpha = 0.65f),
                        inactiveTickColor = glass.textSecondary.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("moving_avg_year_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    (1..5).forEach { yr ->
                        val active = yr == selectedYears
                        Text(
                            text = "${yr}Y",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = tokens.rateFontFamily,
                            ),
                            color = if (active) glass.accentGlow else glass.textSecondary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedYears = yr }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (uiState.supportsHistoricalSeries && actualSpanMonths > 0 && actualSpanMonths < selectedYears * 11) {
                    Text(
                        text = "Showing ${actualSpanMonths}m cached ECB history. Refresh to pull up to 5Y.",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun IntelligenceActionRow(
    uiState: FxUiState,
    onOpenAlerts: () -> Unit,
    onOpenAnalytics: () -> Unit,
) {
    val glass = LocalLiquidGlass.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LiquidGlassCard(
            cornerRadius = 22.dp,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenAlerts)
                .testTag("open_alerts_card"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = glass.accentGlow, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Alerts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                    Text(
                        text = if (uiState.activeAlertsCountForPair > 0) {
                            "${uiState.activeAlertsCountForPair} active"
                        } else "${uiState.alerts.count { it.enabled }} total",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                    )
                }
            }
        }

        LiquidGlassCard(
            cornerRadius = 22.dp,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenAnalytics)
                .testTag("open_analytics_card"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Analytics, contentDescription = null, tint = glass.accentGlow, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Analytics", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                    Text("Strength & heatmap", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                }
            }
        }
    }
}
