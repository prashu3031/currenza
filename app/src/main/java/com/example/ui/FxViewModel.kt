package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alerts.CsvExporter
import com.example.alerts.RateAlertNotifier
import com.example.alerts.RateCheckWorker
import com.example.data.FxRepository
import com.example.data.NetworkMonitor
import androidx.compose.ui.graphics.toArgb
import com.example.data.local.AppThemePreset
import com.example.data.local.AppearanceMode
import com.example.data.local.ConversionHistoryEntity
import com.example.data.local.PairHistoricalRateEntity
import com.example.data.local.PairLiveTickEntity
import com.example.data.local.PairRateSnapshotEntity
import com.example.data.local.RateAlertEntity
import com.example.data.local.ThemeFamily
import com.example.data.local.UsdPivotHistoryEntity
import com.example.data.local.UserFxPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WidgetStyle
import com.example.ui.theme.buildThemeTokens
import com.example.ui.theme.resolveEffectiveDark
import com.example.data.remote.LiveSpotQuote
import com.example.domain.AggregatedHistoryRow
import com.example.domain.CalendarHeatmapCell
import com.example.domain.ChartPoint
import com.example.domain.ChartTimeframe
import com.example.domain.CrossRateEngine
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.CurrencyStrengthItem
import com.example.domain.DailyMomentumPoint
import com.example.domain.DataFreshness
import com.example.domain.FxAnalytics
import com.example.domain.HistoryAggregation
import com.example.domain.MovingAveragePoint
import com.example.domain.NormalizedComparisonSeries
import com.example.domain.PeriodStats
import com.example.domain.RangePositionStats
import com.example.domain.RateType
import com.example.domain.RemittanceProviderQuote
import com.example.domain.VolatilityMetrics
import com.example.widget.RupeePulseWidgetProvider
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FxUiState(
    val selectedPair: CurrencyPair = CurrencyPair.DEFAULT,
    val comparisonPair: CurrencyPair = CurrencyPair("EUR", "USD"),
    val snapshot: PairRateSnapshotEntity? = null,
    val allSnapshots: Map<String, PairRateSnapshotEntity> = emptyMap(),
    val history: List<PairHistoricalRateEntity> = emptyList(),
    val comparisonHistory: List<PairHistoricalRateEntity> = emptyList(),
    val liveTicks: List<PairLiveTickEntity> = emptyList(),
    val selectedTimeframe: ChartTimeframe = ChartTimeframe.ONE_MONTH,
    val historyAggregation: HistoryAggregation = HistoryAggregation.DAILY,
    val chartPoints: List<ChartPoint> = emptyList(),
    val periodStats: PeriodStats? = null,
    val momentumPoints: List<DailyMomentumPoint> = emptyList(),
    val movingAverages: List<MovingAveragePoint> = emptyList(),
    val rangeStats: RangePositionStats? = null,
    val aggregatedHistory: List<AggregatedHistoryRow> = emptyList(),
    val volatilityMetrics: VolatilityMetrics? = null,
    val currencyStrength: List<CurrencyStrengthItem> = emptyList(),
    val calendarHeatmap: List<CalendarHeatmapCell> = emptyList(),
    val comparisonSeries: NormalizedComparisonSeries? = null,
    val conversionHistory: List<ConversionHistoryEntity> = emptyList(),
    val alerts: List<RateAlertEntity> = emptyList(),
    val isOnline: Boolean = true,
    val isMarketOpen: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val preferences: UserFxPreferences = UserFxPreferences(),
    val secondsToNextTick: Int = 30,
    val liveFeedQuotes: List<LiveSpotQuote> = emptyList(),
    val verifiedProviderQuotes: List<RemittanceProviderQuote> = emptyList(),
) {
    val currentRate: Double
        get() = snapshot?.rate ?: history.lastOrNull()?.rate ?: 0.0

    val previousCloseRate: Double
        get() = snapshot?.previousCloseRate ?: currentRate

    val dailyDelta: Double
        get() = if (snapshot != null) snapshot.rate - snapshot.previousCloseRate else 0.0

    val dailyDeltaPercent: Double
        get() {
            val snap = snapshot ?: return 0.0
            return if (snap.previousCloseRate > 0.0) {
                ((snap.rate - snap.previousCloseRate) / snap.previousCloseRate) * 100.0
            } else {
                0.0
            }
        }

    val rateType: RateType
        get() = RateType.fromKey(snapshot?.rateType)

    val freshness: DataFreshness
        get() {
            val snap = snapshot ?: return if (isOnline) DataFreshness.CACHED else DataFreshness.OFFLINE
            return CrossRateEngine.evaluateFreshness(
                rateType = RateType.fromKey(snap.rateType),
                observedAtMillis = snap.observedAtMillis,
                fetchedAtMillis = snap.fetchedAtMillis,
                isOnline = isOnline,
            )
        }

    val preferredLocale: Locale
        get() = CurrencyCatalog.parseLocaleTag(preferences.preferredLocaleTag)

    val isCurrentPairFavorite: Boolean
        get() = preferences.favoritePairKeys.contains(selectedPair.key)

    val activeAlertsCountForPair: Int
        get() = alerts.count { it.enabled && it.pairKey == selectedPair.key }

    val supportsHistoricalSeries: Boolean
        get() = selectedPair.baseInfo.supportedByEcb && selectedPair.quoteInfo.supportedByEcb
}

@OptIn(ExperimentalCoroutinesApi::class)
class FxViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FxRepository(application.applicationContext)
    private val networkMonitor = NetworkMonitor(application.applicationContext)
    private val userPreferences = UserPreferencesRepository(application.applicationContext)

    private val selectedTimeframe = MutableStateFlow(ChartTimeframe.ONE_MONTH)
    private val historyAggregation = MutableStateFlow(HistoryAggregation.DAILY)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val secondsToNextTick = MutableStateFlow(30)

    private val selectedPairFlow: Flow<CurrencyPair> = userPreferences.preferencesFlow
        .map { it.selectedPair }
        .distinctUntilChanged()

    private val comparisonPairFlow: Flow<CurrencyPair> = userPreferences.preferencesFlow
        .map { it.comparisonPair }
        .distinctUntilChanged()

    private data class PairData(
        val pair: CurrencyPair,
        val snapshot: PairRateSnapshotEntity?,
        val history: List<PairHistoricalRateEntity>,
        val liveTicks: List<PairLiveTickEntity>,
        val liveQuotes: List<LiveSpotQuote>,
    )

    private val pairDataFlow: Flow<PairData> = selectedPairFlow.flatMapLatest { pair ->
        combine(
            repository.observeSnapshot(pair),
            repository.observeHistory(pair),
            repository.observeTicks(pair, limit = 90),
            repository.liveFeedQuotesByPairFlow.map { it[pair.key].orEmpty() },
        ) { snap, hist, ticks, quotes ->
            PairData(pair, snap, hist, ticks, quotes)
        }
    }

    private val compHistoryFlow: Flow<Pair<CurrencyPair, List<PairHistoricalRateEntity>>> =
        comparisonPairFlow.flatMapLatest { comp ->
            repository.observeHistory(comp).map { comp to it }
        }

    private data class SharedCollections(
        val allSnapshots: Map<String, PairRateSnapshotEntity>,
        val pivotRows: List<UsdPivotHistoryEntity>,
        val conversions: List<ConversionHistoryEntity>,
        val alerts: List<RateAlertEntity>,
        val compPairAndHist: Pair<CurrencyPair, List<PairHistoricalRateEntity>>,
    )

    private val sharedCollectionsFlow: Flow<SharedCollections> = combine(
        repository.observeAllSnapshots().map { list -> list.associateBy { it.pairKey } },
        repository.observeUsdPivotHistory(),
        repository.observeConversionHistory(limit = 50),
        repository.observeAlerts(),
        compHistoryFlow,
    ) { allSnaps, pivotRows, conversions, alerts, comp ->
        SharedCollections(allSnaps, pivotRows, conversions, alerts, comp)
    }

    private data class UiMeta(
        val timeframe: ChartTimeframe,
        val aggregation: HistoryAggregation,
        val refreshing: Boolean,
        val error: String?,
        val countdown: Int,
    )

    private val uiMetaFlow: Flow<UiMeta> = combine(
        selectedTimeframe,
        historyAggregation,
        isRefreshing,
        errorMessage,
        secondsToNextTick,
    ) { timeframe, aggregation, refreshing, error, countdown ->
        UiMeta(timeframe, aggregation, refreshing, error, countdown)
    }

    val uiState: StateFlow<FxUiState> = combine(
        pairDataFlow,
        sharedCollectionsFlow,
        userPreferences.preferencesFlow,
        networkMonitor.isOnlineFlow,
        uiMetaFlow,
    ) { pData, shared, prefs, isOnline, meta ->
        val pair = pData.pair
        val chartPoints = FxAnalytics.buildChartSeries(
            timeframe = meta.timeframe,
            history = pData.history,
            liveTicks = pData.liveTicks,
            snapshot = pData.snapshot,
        )
        val periodStats = FxAnalytics.computePeriodStats(chartPoints)
        val momentum = FxAnalytics.computeDailyMomentum(pData.history, count = 14)
        val maPoints = FxAnalytics.computeMovingAverages(pData.history, windowPoints = 45)
        val liveOrLatest = pData.snapshot?.rate ?: pData.history.lastOrNull()?.rate ?: 0.0
        val rangeStats = FxAnalytics.computeRangePosition(pair, pData.history, liveOrLatest, maPoints)
        val aggRows = FxAnalytics.aggregateHistory(pData.history, meta.aggregation)
        val volatility = FxAnalytics.computeVolatility(pData.history)
        val heatmap = FxAnalytics.buildCalendarHeatmap(pData.history, calendarDays = 42)
        val pivotByDate = shared.pivotRows.groupBy { it.dateIso }
            .mapValues { (_, list) -> list.associate { it.currencyCode to it.ratePerUsd } }
        val strength = FxAnalytics.computeCurrencyStrengthVsUsd(pivotByDate, lookbackDays = 30)
        val comparisonSeries = FxAnalytics.buildNormalizedComparison(
            primaryPair = pair,
            secondaryPair = shared.compPairAndHist.first,
            primaryHistory = pData.history,
            secondaryHistory = shared.compPairAndHist.second,
        )

        FxUiState(
            selectedPair = pair,
            comparisonPair = shared.compPairAndHist.first,
            snapshot = pData.snapshot,
            allSnapshots = shared.allSnapshots,
            history = pData.history,
            comparisonHistory = shared.compPairAndHist.second,
            liveTicks = pData.liveTicks,
            selectedTimeframe = meta.timeframe,
            historyAggregation = meta.aggregation,
            chartPoints = chartPoints,
            periodStats = periodStats,
            momentumPoints = momentum,
            movingAverages = maPoints,
            rangeStats = rangeStats,
            aggregatedHistory = aggRows,
            volatilityMetrics = volatility,
            currencyStrength = strength,
            calendarHeatmap = heatmap,
            comparisonSeries = comparisonSeries,
            conversionHistory = shared.conversions,
            alerts = shared.alerts,
            isOnline = isOnline,
            isMarketOpen = FxAnalytics.isForexMarketOpenUtc(),
            isRefreshing = meta.refreshing,
            errorMessage = meta.error,
            preferences = prefs,
            secondsToNextTick = meta.countdown,
            liveFeedQuotes = pData.liveQuotes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FxUiState(
            isOnline = networkMonitor.isCurrentlyOnline(),
            isMarketOpen = FxAnalytics.isForexMarketOpenUtc(),
        ),
    )

    init {
        viewModelScope.launch {
            val prefs = userPreferences.getPreferencesOnce()
            secondsToNextTick.value = prefs.refreshIntervalSeconds
            RateCheckWorker.schedulePeriodicWork(getApplication(), prefs.widgetRefreshMinutes)
            refreshAll(forceHistoryRefresh = false)
        }
        observeConnectivityReconnect()
        startLivePollingLoop()
    }

    private fun observeConnectivityReconnect() {
        viewModelScope.launch {
            var wasOffline = !networkMonitor.isCurrentlyOnline()
            networkMonitor.isOnlineFlow.distinctUntilChanged().collect { online ->
                if (online && wasOffline) {
                    refreshAll(forceHistoryRefresh = false)
                }
                wasOffline = !online
            }
        }
    }

    private fun startLivePollingLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val state = uiState.value
                val interval = state.preferences.refreshIntervalSeconds.coerceIn(15, 300)
                if (state.preferences.autoPollEnabled && state.isOnline && !state.isRefreshing) {
                    val next = secondsToNextTick.value - 1
                    if (next <= 0) {
                        secondsToNextTick.value = interval
                        pollLiveTickSilently(state.selectedPair)
                    } else {
                        secondsToNextTick.value = next
                    }
                } else {
                    secondsToNextTick.value = interval
                }
            }
        }
    }

    private fun pollLiveTickSilently(pair: CurrencyPair) {
        viewModelScope.launch {
            repository.refreshLiveSpotOnly(pair)
            checkAndNotifyAlerts(fetchMissing = false)
        }
    }

    private suspend fun checkAndNotifyAlerts(fetchMissing: Boolean) {
        val triggered = repository.evaluateAndMarkAlerts(fetchMissingPairs = fetchMissing)
        if (triggered.isNotEmpty()) {
            val prefs = uiState.value.preferences
            val dark = resolveEffectiveDark(prefs.themeFamily, prefs.appearanceMode, systemIsDark = true)
            val accentInt = buildThemeTokens(prefs.themeFamily, prefs.appTheme, dark).accent.toArgb()
            RateAlertNotifier.notifyTriggered(
                context = getApplication(),
                events = triggered,
                preferredLocaleTag = prefs.preferredLocaleTag,
                accentColorInt = accentInt,
            )
        }
    }

    fun onAppResumed() {
        if (!isRefreshing.value && networkMonitor.isCurrentlyOnline()) {
            pollLiveTickSilently(uiState.value.selectedPair)
        }
    }

    fun refreshAll(forceHistoryRefresh: Boolean = false, userInitiated: Boolean = false) {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            if (userInitiated) errorMessage.value = null
            val prefs = userPreferences.getPreferencesOnce()
            val pair = prefs.selectedPair
            val result = repository.refreshPair(
                pair = pair,
                forceHistoryRefresh = forceHistoryRefresh,
                comparisonPair = prefs.comparisonPair,
            )
            result.onSuccess { summary ->
                checkAndNotifyAlerts(fetchMissing = false)
                if (userInitiated) {
                    val locale = CurrencyCatalog.parseLocaleTag(prefs.preferredLocaleTag)
                    val formatted = CurrencyCatalog.formatRate(
                        summary.rate,
                        summary.pair,
                        precisionOverride = prefs.precisionOverride,
                        locale = locale,
                    )
                    errorMessage.value = "Updated ${summary.pair.slashLabel}: $formatted · ${summary.source}"
                }
            }
            result.onFailure { err ->
                if (uiState.value.snapshot == null && uiState.value.history.isEmpty()) {
                    errorMessage.value = err.message ?: "Unable to fetch ${pair.slashLabel} rates. Check your internet connection."
                } else if (uiState.value.isOnline) {
                    errorMessage.value = "Live refresh paused — showing latest cached rates."
                }
            }
            secondsToNextTick.value = prefs.refreshIntervalSeconds.coerceIn(15, 300)
            isRefreshing.value = false
        }
    }

    // --- Multi-currency Selection ---
    fun selectPair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        viewModelScope.launch {
            userPreferences.setSelectedPair(pair)
            secondsToNextTick.value = uiState.value.preferences.refreshIntervalSeconds
            isRefreshing.value = true
            val comp = userPreferences.getPreferencesOnce().comparisonPair
            repository.refreshPair(pair, forceHistoryRefresh = false, comparisonPair = comp)
            isRefreshing.value = false
        }
    }

    fun selectBaseCurrency(code: String) {
        val current = uiState.value.selectedPair
        if (code == current.quoteCode) {
            swapPair()
            return
        }
        selectPair(CurrencyPair(code, current.quoteCode))
    }

    fun selectQuoteCurrency(code: String) {
        val current = uiState.value.selectedPair
        if (code == current.baseCode) {
            swapPair()
            return
        }
        selectPair(CurrencyPair(current.baseCode, code))
    }

    fun swapPair() {
        selectPair(uiState.value.selectedPair.inverted())
    }

    fun toggleFavoritePair(pair: CurrencyPair = uiState.value.selectedPair) {
        viewModelScope.launch {
            userPreferences.toggleFavoritePair(pair)
        }
    }

    fun addFavoritePair(pair: CurrencyPair) {
        viewModelScope.launch {
            userPreferences.addFavoritePair(pair)
            if (uiState.value.allSnapshots[pair.key] == null) {
                repository.refreshLiveSpotOnly(pair)
            }
        }
    }

    fun removeFavoritePair(pairKey: String) {
        viewModelScope.launch {
            userPreferences.removeFavoritePair(pairKey)
        }
    }

    fun moveFavoritePair(pairKey: String, delta: Int) {
        viewModelScope.launch {
            userPreferences.moveFavoritePair(pairKey, delta)
        }
    }

    fun moveFavoritePairToTop(pairKey: String) {
        viewModelScope.launch {
            userPreferences.moveFavoritePairToTop(pairKey)
        }
    }

    fun setFavoritePairOrder(orderedKeys: List<String>) {
        viewModelScope.launch {
            userPreferences.setFavoritePairOrder(orderedKeys)
        }
    }

    fun setWatchlistDisplayStyle(style: com.example.data.local.WatchlistDisplayStyle) {
        viewModelScope.launch {
            userPreferences.setWatchlistDisplayStyle(style)
        }
    }

    fun selectComparisonPair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        viewModelScope.launch {
            userPreferences.setComparisonPair(pair)
            repository.refreshPair(uiState.value.selectedPair, forceHistoryRefresh = false, comparisonPair = pair)
        }
    }

    // --- Chart & History ---
    fun selectTimeframe(timeframe: ChartTimeframe) {
        selectedTimeframe.value = timeframe
    }

    fun setHistoryAggregation(aggregation: HistoryAggregation) {
        historyAggregation.value = aggregation
    }

    fun buildHistoryCsv(): String {
        val state = uiState.value
        return CsvExporter.buildHistoryCsv(state.selectedPair, state.history)
    }

    // --- Refresh & Settings ---
    fun toggleAutoPoll(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setAutoPoll(enabled)
            secondsToNextTick.value = uiState.value.preferences.refreshIntervalSeconds
        }
    }

    fun setRefreshIntervalSeconds(seconds: Int) {
        viewModelScope.launch {
            userPreferences.setRefreshIntervalSeconds(seconds)
            secondsToNextTick.value = seconds.coerceIn(15, 300)
        }
    }

    fun setPreferredLocale(tag: String) {
        viewModelScope.launch {
            userPreferences.setPreferredLocaleTag(tag)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun setDefaultPrecision(precision: Int) {
        viewModelScope.launch {
            userPreferences.setDefaultPrecision(precision)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    // --- Remittance & Markup ---
    fun updateTransferFee(percent: Double) {
        viewModelScope.launch {
            userPreferences.setTransferFee(percent)
        }
    }

    fun updateFixedTransferFee(amount: Double) {
        viewModelScope.launch {
            userPreferences.setFixedTransferFee(amount)
        }
    }

    fun updateBenchmarkMarkup(percent: Double) {
        viewModelScope.launch {
            userPreferences.setBenchmarkMarkup(percent)
        }
    }

    fun recordConversion(
        inputAmount: Double,
        outputAmount: Double,
        midMarketRate: Double,
        effectiveRate: Double,
        markupPercent: Double,
        fixedFeeBase: Double,
    ) {
        viewModelScope.launch {
            repository.recordConversion(
                pair = uiState.value.selectedPair,
                inputAmount = inputAmount,
                outputAmount = outputAmount,
                midMarketRate = midMarketRate,
                effectiveRate = effectiveRate,
                markupPercent = markupPercent,
                fixedFeeBase = fixedFeeBase,
            )
            errorMessage.value = "Saved conversion to history"
        }
    }

    fun deleteConversion(id: Long) {
        viewModelScope.launch { repository.deleteConversion(id) }
    }

    fun clearConversions() {
        viewModelScope.launch { repository.clearConversions() }
    }

    // --- Persistent Rate Alerts ---
    fun addAlert(
        pair: CurrencyPair,
        thresholdRate: Double,
        direction: String,
        note: String,
    ) {
        if (!thresholdRate.isFinite() || thresholdRate <= 0.0) {
            errorMessage.value = "Enter a valid positive target rate."
            return
        }
        viewModelScope.launch {
            repository.addAlert(pair, thresholdRate, direction, note)
            errorMessage.value = "Alert added for ${pair.slashLabel}"
        }
    }

    fun toggleAlert(alert: RateAlertEntity, enabled: Boolean) {
        viewModelScope.launch { repository.toggleAlert(alert, enabled) }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch { repository.deleteAlert(id) }
    }

    // --- Theme & Widget Preferences ---
    fun updateWidgetStyle(style: WidgetStyle) {
        viewModelScope.launch {
            userPreferences.setWidgetStyle(style)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun updateWidgetPair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        viewModelScope.launch {
            userPreferences.setWidgetPair(pair)
            repository.refreshLiveSpotOnly(pair)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun updateWidgetRefreshMinutes(minutes: Int) {
        viewModelScope.launch {
            userPreferences.setWidgetRefreshMinutes(minutes)
            RateCheckWorker.schedulePeriodicWork(getApplication(), minutes)
        }
    }

    fun updateWidgetDisplayPrefs(
        showDelta: Boolean,
        showTimestamp: Boolean,
        showProvider: Boolean,
    ) {
        viewModelScope.launch {
            userPreferences.setWidgetDisplayPrefs(showDelta, showTimestamp, showProvider)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun updateThemeFamily(family: ThemeFamily, syncWidget: Boolean = true, systemIsDark: Boolean = true) {
        viewModelScope.launch {
            val prefs = userPreferences.getPreferencesOnce()
            val effectiveDark = resolveEffectiveDark(family, prefs.appearanceMode, systemIsDark)
            userPreferences.setThemeFamily(family, syncWidget = syncWidget, isDark = effectiveDark)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun updateAppearanceMode(mode: AppearanceMode, systemIsDark: Boolean = true) {
        viewModelScope.launch {
            val prefs = userPreferences.getPreferencesOnce()
            userPreferences.setAppearanceMode(mode)
            if (prefs.themeFamily.supportsLightDarkToggle) {
                val effectiveDark = resolveEffectiveDark(prefs.themeFamily, mode, systemIsDark)
                val widgetStyle = WidgetStyle.defaultFor(prefs.themeFamily, prefs.appTheme, effectiveDark)
                userPreferences.setWidgetStyle(widgetStyle)
            }
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun updateAppTheme(theme: AppThemePreset, syncWidget: Boolean = true) {
        viewModelScope.launch {
            userPreferences.setAppTheme(theme, syncWidget = syncWidget)
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(getApplication())
        }
    }

    fun selectPreferredFeed(sourceKey: String) {
        viewModelScope.launch {
            val pair = uiState.value.selectedPair
            val applied = repository.applyPreferredFeedImmediately(pair, sourceKey)
            if (applied != null) {
                val formatted = CurrencyCatalog.formatRate(
                    applied.rate,
                    pair,
                    precisionOverride = uiState.value.preferences.precisionOverride,
                    locale = uiState.value.preferredLocale,
                )
                errorMessage.value = "Switched to ${applied.source} · $formatted"
            } else {
                refreshAll(forceHistoryRefresh = false, userInitiated = true)
            }
        }
    }

    fun saveProviderCredential(providerId: String, apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.length < 6) {
            errorMessage.value = "Enter a valid partner API key (at least 6 characters)."
            return
        }
        viewModelScope.launch {
            userPreferences.saveProviderApiKey(providerId, cleaned)
            errorMessage.value = "Key saved locally. Verification requires a live partner endpoint."
        }
    }

    fun clearProviderCredential(providerId: String) {
        viewModelScope.launch {
            userPreferences.clearProviderApiKey(providerId)
            errorMessage.value = "Provider credential removed"
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }
}
