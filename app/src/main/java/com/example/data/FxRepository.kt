package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.local.ConversionHistoryEntity
import com.example.data.local.FxDao
import com.example.data.local.FxDatabase
import com.example.data.local.PairHistoricalRateEntity
import com.example.data.local.PairLiveTickEntity
import com.example.data.local.PairRateSnapshotEntity
import com.example.data.local.RateAlertEntity
import com.example.data.local.UsdPivotHistoryEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.CnbcRefinitivSpotFetcher
import com.example.data.remote.FrankfurterApiService
import com.example.data.remote.FxNetworkModule
import com.example.data.remote.GoogleFinanceSpotFetcher
import com.example.data.remote.GoogleFinanceWebViewFetcher
import com.example.data.remote.LiveSpotQuote
import com.example.data.remote.OpenErApiService
import com.example.data.remote.StooqSpotFetcher
import com.example.data.remote.TradingViewForexApiService
import com.example.data.remote.TradingViewQuoteParser
import com.example.data.remote.TradingViewScanRequest
import com.example.domain.CrossRateEngine
import com.example.domain.CrossRateLeg
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.RateType
import com.example.widget.RupeePulseWidgetProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class SyncSummary(
    val pair: CurrencyPair,
    val rate: Double,
    val source: String,
    val rateType: RateType,
    val historicalPointsCount: Int,
)

data class TriggeredAlertEvent(
    val alert: RateAlertEntity,
    val observedRate: Double,
)

class FxRepository(
    private val appContext: Context,
    private val fxDao: FxDao = FxDatabase.getInstance(appContext).fxDao(),
    private val userPreferences: UserPreferencesRepository = UserPreferencesRepository(appContext),
    private val googleFinanceFetcher: GoogleFinanceSpotFetcher = FxNetworkModule.googleFinanceFetcher,
    private val googleFinanceWebViewFetcher: GoogleFinanceWebViewFetcher = GoogleFinanceWebViewFetcher(appContext),
    private val cnbcRefinitivFetcher: CnbcRefinitivSpotFetcher = FxNetworkModule.cnbcRefinitivFetcher,
    private val stooqFetcher: StooqSpotFetcher = FxNetworkModule.stooqSpotFetcher,
    private val tradingViewApi: TradingViewForexApiService = FxNetworkModule.tradingViewApi,
    private val frankfurterApi: FrankfurterApiService = FxNetworkModule.frankfurterApi,
    private val openErApi: OpenErApiService = FxNetworkModule.openErApi,
) {
    fun observeSnapshot(pair: CurrencyPair): Flow<PairRateSnapshotEntity?> =
        fxDao.observeSnapshot(pair.key)

    fun observeAllSnapshots(): Flow<List<PairRateSnapshotEntity>> =
        fxDao.observeAllSnapshots()

    fun observeHistory(pair: CurrencyPair): Flow<List<PairHistoricalRateEntity>> =
        fxDao.observeHistoricalRates(pair.key)

    fun observeTicks(pair: CurrencyPair, limit: Int = 90): Flow<List<PairLiveTickEntity>> =
        fxDao.observeRecentLiveTicks(pair.key, limit)

    fun observeUsdPivotHistory(): Flow<List<UsdPivotHistoryEntity>> =
        fxDao.observeUsdPivotHistory()

    fun observeConversionHistory(limit: Int = 50): Flow<List<ConversionHistoryEntity>> =
        fxDao.observeConversionHistory(limit)

    fun observeAlerts(): Flow<List<RateAlertEntity>> =
        fxDao.observeAlerts()

    private val _liveFeedQuotesByPair = MutableStateFlow<Map<String, List<LiveSpotQuote>>>(emptyMap())
    val liveFeedQuotesByPairFlow: StateFlow<Map<String, List<LiveSpotQuote>>> =
        _liveFeedQuotesByPair.asStateFlow()

    // Simple in-memory rate limiter / cooldown tracking per provider+pair key
    private val providerCooldownUntil = ConcurrentHashMap<String, Long>()

    suspend fun refreshPair(
        pair: CurrencyPair,
        forceHistoryRefresh: Boolean = false,
        comparisonPair: CurrencyPair? = null,
    ): Result<SyncSummary> = withContext(Dispatchers.IO) {
        try {
            if (pair.isSameCurrency) {
                return@withContext Result.failure(IllegalArgumentException("Base and quote currency must differ"))
            }
            val now = System.currentTimeMillis()
            val prefs = userPreferences.getPreferencesOnce()
            val preferredSource = prefs.preferredFeedSource
            val existingHistory = fxDao.getHistoricalRatesOnce(pair.key)
            val existingSnapshot = fxDao.getSnapshotOnce(pair.key)

            val liveQuotes = fetchAllLiveSpotQuotes(pair)
            val quotesWithConsensus = appendConsensusQuote(liveQuotes, now)
            if (quotesWithConsensus.isNotEmpty()) {
                _liveFeedQuotesByPair.value = _liveFeedQuotesByPair.value + (pair.key to quotesWithConsensus)
            }

            val selectedLive = pickPreferredQuote(quotesWithConsensus, preferredSource)
            var resolvedRate: Double? = selectedLive?.rate
            var resolvedSource: String = selectedLive?.source ?: "Google Finance Live"
            var resolvedType: RateType = selectedLive?.rateType ?: RateType.INDICATIVE
            var observedAt: Long = selectedLive?.observedAtMillis ?: now
            var isCrossRate = false
            var isMixedProvider = false
            var providerBreakdown = ""
            var legTimestampSkewMillis = 0L
            var referenceDateIso = formatIsoDate(observedAt)

            var previousCloseFromLive: Double? = selectedLive?.previousClose
                ?.takeIf { prev -> resolvedRate != null && isDistinctRate(resolvedRate!!, prev) }
                ?: liveQuotes.firstNotNullOfOrNull { q ->
                    q.previousClose?.takeIf { prev -> resolvedRate != null && isDistinctRate(resolvedRate!!, prev) }
                }

            // Fetch multi-currency USD pivot snapshot (OpenER covers ALL 12 currencies incl. AED/SAR; Frankfurter covers 10 ECB)
            val openErLatest = fetchWithBackoff("opener_latest", cooldownMs = 60_000L) {
                openErApi.getLatestUsd()
            }?.takeIf { it.result.equals("success", ignoreCase = true) && it.rates.isNotEmpty() }

            val frankfurterLatest = fetchWithBackoff("ecb_latest", cooldownMs = 60_000L) {
                frankfurterApi.getLatest(base = "USD", symbols = CurrencyCatalog.ECB_SYMBOLS_CSV)
            }?.takeIf { it.rates.isNotEmpty() }

            // Fallback reference quote if all live spot feeds failed — strictly from a single consistent snapshot
            if (resolvedRate == null) {
                val ecbObs = frankfurterLatest?.date?.let { parseIsoDateUtcMillis(it) } ?: now
                val ecbLegs = frankfurterLatest?.rates?.mapValues { (code, value) ->
                    CrossRateLeg(code, value, "ECB Reference", ecbObs, RateType.REFERENCE)
                }.orEmpty()
                val ecbConsistent = if (ecbLegs.isNotEmpty()) {
                    CrossRateEngine.computeConsistentCrossRate(pair, ecbLegs, allowMixedProviders = false, allowIncompatibleTypes = false)
                } else null

                val erObs = openErLatest?.timeLastUpdateUnix?.takeIf { it > 0L }?.times(1000L) ?: now
                val erLegs = openErLatest?.rates?.mapValues { (code, value) ->
                    CrossRateLeg(code, value, "Open ER Daily", erObs, RateType.REFERENCE)
                }.orEmpty()
                val erConsistent = if (erLegs.isNotEmpty()) {
                    CrossRateEngine.computeConsistentCrossRate(pair, erLegs, allowMixedProviders = false, allowIncompatibleTypes = false)
                } else null

                when {
                    ecbConsistent != null && CurrencyCatalog.isPlausibleRate(pair, ecbConsistent.computed.rate) -> {
                        resolvedRate = ecbConsistent.computed.rate
                        resolvedSource = ecbConsistent.providerSummary
                        resolvedType = ecbConsistent.rateType
                        isCrossRate = ecbConsistent.computed.isCrossRate
                        isMixedProvider = ecbConsistent.isMixedProvider
                        providerBreakdown = ecbConsistent.warningMessage.orEmpty()
                        legTimestampSkewMillis = ecbConsistent.timestampSkewMillis
                        observedAt = CrossRateEngine.sanitizeObservedTimestamp(ecbConsistent.effectiveObservedAtMillis, now)
                        if (frankfurterLatest?.date?.length == 10) {
                            referenceDateIso = frankfurterLatest.date
                        }
                    }
                    erConsistent != null && CurrencyCatalog.isPlausibleRate(pair, erConsistent.computed.rate) -> {
                        resolvedRate = erConsistent.computed.rate
                        resolvedSource = erConsistent.providerSummary
                        resolvedType = erConsistent.rateType
                        isCrossRate = erConsistent.computed.isCrossRate
                        isMixedProvider = erConsistent.isMixedProvider
                        providerBreakdown = erConsistent.warningMessage.orEmpty()
                        legTimestampSkewMillis = erConsistent.timestampSkewMillis
                        observedAt = CrossRateEngine.sanitizeObservedTimestamp(erConsistent.effectiveObservedAtMillis, now)
                        referenceDateIso = formatIsoDate(observedAt)
                    }
                }
            } else {
                observedAt = CrossRateEngine.sanitizeObservedTimestamp(observedAt, now)
                referenceDateIso = formatIsoDate(observedAt)
            }

            // Refresh up to 5Y USD-pivot historical matrix if stale, missing multi-year depth, or forced
            val existingPivot = fxDao.getUsdPivotHistoryOnce()
            val lastPivotUpdate = existingPivot.maxOfOrNull { it.updatedAtMillis } ?: 0L
            val anchorDate = frankfurterLatest?.date?.takeIf { it.length == 10 } ?: referenceDateIso
            val oldestCachedDate = existingPivot.minOfOrNull { it.dateIso }
            val needsMultiYearBackfill = oldestCachedDate == null || oldestCachedDate > subtractDaysIso(anchorDate, 700)
            val shouldFetchMatrix = forceHistoryRefresh ||
                existingPivot.size < 100 ||
                needsMultiYearBackfill ||
                (now - lastPivotUpdate) > 6 * 60 * 60 * 1000L

            val pivotByDate: Map<String, Map<String, Double>> = if (shouldFetchMatrix) {
                val startDate = subtractDaysIso(anchorDate, 365 * 5 + 10)
                val matrixResp = fetchWithBackoff("ecb_history_matrix", cooldownMs = 15_000L) {
                    frankfurterApi.getTimeSeries(
                        dateRange = "$startDate..$anchorDate",
                        base = "USD",
                        symbols = CurrencyCatalog.ECB_SYMBOLS_CSV,
                    )
                }
                if (matrixResp != null && matrixResp.rates.isNotEmpty()) {
                    val rows = mutableListOf<UsdPivotHistoryEntity>()
                    matrixResp.rates.forEach { (dateIso, map) ->
                        map.forEach { (code, value) ->
                            if (CurrencyCatalog.isSupported(code) && value.isFinite() && value > 0.0) {
                                rows.add(
                                    UsdPivotHistoryEntity(
                                        dateIso = dateIso,
                                        currencyCode = code,
                                        ratePerUsd = value,
                                        source = "ECB via Frankfurter",
                                        updatedAtMillis = now,
                                    )
                                )
                            }
                        }
                    }
                    if (rows.isNotEmpty()) {
                        fxDao.clearUsdPivotHistory()
                        fxDao.upsertUsdPivotHistory(rows)
                    }
                    matrixResp.rates
                } else {
                    groupPivotEntities(existingPivot)
                }
            } else {
                groupPivotEntities(existingPivot)
            }

            // Derive mathematically exact historical series for requested pair (no fake AED/SAR history!)
            var historyList = existingHistory
            val bothEcbSupported = pair.baseInfo.supportedByEcb && pair.quoteInfo.supportedByEcb
            if (bothEcbSupported && pivotByDate.isNotEmpty()) {
                val derived = CrossRateEngine.deriveHistoricalCrossSeries(pair, pivotByDate)
                if (derived.isNotEmpty()) {
                    val entities = derived.map { (dateIso, rate) ->
                        PairHistoricalRateEntity(
                            pairKey = pair.key,
                            dateIso = dateIso,
                            rate = rate,
                            updatedAtMillis = now,
                            source = if (pair.baseCode != "USD" && pair.quoteCode != "USD") {
                                "ECB Cross (via USD)"
                            } else {
                                "ECB Reference"
                            },
                        )
                    }
                    fxDao.clearHistoricalRatesForPair(pair.key)
                    fxDao.upsertHistoricalRates(entities)
                    historyList = entities
                }
            } else if (!bothEcbSupported) {
                // Keep any honest empty state rather than fabricating historical series for pegged Gulf currencies.
                historyList = emptyList()
            }

            // Also derive comparison pair history offline from the same USD-pivot matrix
            if (comparisonPair != null && comparisonPair != pair && !comparisonPair.isSameCurrency) {
                val compEcb = comparisonPair.baseInfo.supportedByEcb && comparisonPair.quoteInfo.supportedByEcb
                if (compEcb && pivotByDate.isNotEmpty()) {
                    val derivedComp = CrossRateEngine.deriveHistoricalCrossSeries(comparisonPair, pivotByDate)
                    if (derivedComp.isNotEmpty()) {
                        val compEntities = derivedComp.map { (dateIso, rate) ->
                            PairHistoricalRateEntity(
                                pairKey = comparisonPair.key,
                                dateIso = dateIso,
                                rate = rate,
                                updatedAtMillis = now,
                                source = "ECB Cross (via USD)",
                            )
                        }
                        fxDao.clearHistoricalRatesForPair(comparisonPair.key)
                        fxDao.upsertHistoricalRates(compEntities)
                    }
                }
            }

            // Refresh watchlist/favorite/widget reference snapshots from a single consistent snapshot (OpenER covers all 12, or ECB)
            val referenceMatrix = openErLatest?.rates ?: frankfurterLatest?.rates
            if (!referenceMatrix.isNullOrEmpty()) {
                val rawRefTs = openErLatest?.timeLastUpdateUnix?.takeIf { it > 0L }?.times(1000L)
                    ?: frankfurterLatest?.date?.let { parseIsoDateUtcMillis(it) }
                    ?: now
                val refTs = CrossRateEngine.sanitizeObservedTimestamp(rawRefTs, now)
                val refDateIso = formatIsoDate(refTs)
                val refSource = if (openErLatest != null) "Open ER Daily" else "ECB Reference"
                val refLegs = referenceMatrix.mapValues { (code, value) ->
                    CrossRateLeg(code, value, refSource, refTs, RateType.REFERENCE)
                }
                val watchKeys = (prefs.favoritePairKeys + prefs.widgetPair.key + prefs.comparisonPair.key)
                    .distinct()
                    .filter { it != pair.key }

                val refSnapshots = watchKeys.mapNotNull { key ->
                    val wPair = CurrencyPair.fromKey(key)
                    val consistent = CrossRateEngine.computeConsistentCrossRate(
                        pair = wPair,
                        legsByCurrency = refLegs,
                        allowMixedProviders = false,
                        allowIncompatibleTypes = false,
                    ) ?: return@mapNotNull null
                    if (!CurrencyCatalog.isPlausibleRate(wPair, consistent.computed.rate)) return@mapNotNull null
                    val prevSnap = fxDao.getSnapshotOnce(wPair.key)
                    val prevHistRate = derivePreviousRateFromPivot(wPair, pivotByDate, refDateIso, consistent.computed.rate)
                    PairRateSnapshotEntity(
                        pairKey = wPair.key,
                        baseCode = wPair.baseCode,
                        quoteCode = wPair.quoteCode,
                        rate = consistent.computed.rate,
                        previousCloseRate = prevHistRate ?: prevSnap?.previousCloseRate ?: consistent.computed.rate,
                        rateDateIso = refDateIso,
                        observedAtMillis = consistent.effectiveObservedAtMillis,
                        fetchedAtMillis = now,
                        source = consistent.providerSummary,
                        rateType = consistent.rateType.name,
                        isCrossRate = consistent.computed.isCrossRate,
                        isMixedProvider = consistent.isMixedProvider,
                        providerBreakdown = consistent.warningMessage.orEmpty(),
                        legTimestampSkewMillis = consistent.timestampSkewMillis,
                    )
                }
                if (refSnapshots.isNotEmpty()) {
                    fxDao.upsertSnapshots(refSnapshots)
                }
            }

            val finalRate = resolvedRate
                ?: historyList.lastOrNull()?.rate
                ?: existingSnapshot?.rate
                ?: return@withContext Result.failure(
                    IllegalStateException("Unable to reach exchange rate feeds for ${pair.slashLabel}")
                )

            val finalSource = if (resolvedRate != null) resolvedSource else (existingSnapshot?.source ?: "Cached")
            val finalType = if (resolvedRate != null) resolvedType else RateType.CACHED

            val previousClose = previousCloseFromLive
                ?.takeIf { isDistinctRate(finalRate, it) }
                ?: resolvePreviousClose(
                    history = historyList,
                    referenceDateIso = referenceDateIso,
                    currentRate = finalRate,
                    fallback = existingSnapshot?.previousCloseRate ?: finalRate,
                )

            val snapshot = PairRateSnapshotEntity(
                pairKey = pair.key,
                baseCode = pair.baseCode,
                quoteCode = pair.quoteCode,
                rate = finalRate,
                previousCloseRate = previousClose,
                rateDateIso = referenceDateIso,
                observedAtMillis = CrossRateEngine.sanitizeObservedTimestamp(observedAt, now),
                fetchedAtMillis = now,
                source = finalSource,
                rateType = finalType.name,
                isCrossRate = isCrossRate,
                isMixedProvider = isMixedProvider,
                providerBreakdown = providerBreakdown,
                legTimestampSkewMillis = legTimestampSkewMillis,
            )
            fxDao.upsertSnapshot(snapshot)

            fxDao.insertLiveTick(
                PairLiveTickEntity(
                    pairKey = pair.key,
                    rate = finalRate,
                    observedAtMillis = observedAt,
                    fetchedAtMillis = now,
                    source = finalSource,
                    rateType = finalType.name,
                )
            )
            fxDao.pruneOldTicksForPair(pair.key, keepCount = 120)

            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(appContext)

            Result.success(
                SyncSummary(
                    pair = pair,
                    rate = finalRate,
                    source = finalSource,
                    rateType = finalType,
                    historicalPointsCount = historyList.size,
                )
            )
        } catch (e: Exception) {
            Log.e("RupeePulseFX", "refreshPair failed for ${pair.slashLabel}", e)
            Result.failure(e)
        }
    }

    suspend fun refreshLiveSpotOnly(pair: CurrencyPair): Result<Double> = withContext(Dispatchers.IO) {
        try {
            if (pair.isSameCurrency) {
                return@withContext Result.failure(IllegalArgumentException("Base and quote currency must differ"))
            }
            val now = System.currentTimeMillis()
            val existingSnapshot = fxDao.getSnapshotOnce(pair.key)
            val history = fxDao.getHistoricalRatesOnce(pair.key)
            val preferredSource = runCatching { userPreferences.getPreferredFeedOnce() }.getOrDefault("AUTO")

            val liveQuotes = fetchAllLiveSpotQuotes(pair)
            val quotesWithConsensus = appendConsensusQuote(liveQuotes, now)
            if (quotesWithConsensus.isNotEmpty()) {
                _liveFeedQuotesByPair.value = _liveFeedQuotesByPair.value + (pair.key to quotesWithConsensus)
            }

            var quote = pickPreferredQuote(quotesWithConsensus, preferredSource)
            var isCrossRate = false

            if (quote == null) {
                val frankfurter = fetchWithBackoff("ecb_latest", cooldownMs = 60_000L) {
                    frankfurterApi.getLatest(base = "USD", symbols = CurrencyCatalog.ECB_SYMBOLS_CSV)
                }
                val fComputed = frankfurter?.rates?.let { CrossRateEngine.computeCrossRate(pair, it) }
                if (fComputed != null && CurrencyCatalog.isPlausibleRate(pair, fComputed.rate)) {
                    val obs = frankfurter.date.let { parseIsoDateUtcMillis(it) } ?: now
                    quote = LiveSpotQuote(
                        rate = fComputed.rate,
                        timestampMillis = obs,
                        observedAtMillis = obs,
                        fetchedAtMillis = now,
                        source = if (fComputed.isCrossRate) "ECB Reference (via USD)" else "ECB Reference",
                        rateType = RateType.REFERENCE,
                    )
                    isCrossRate = fComputed.isCrossRate
                } else {
                    val openEr = fetchWithBackoff("opener_latest", cooldownMs = 60_000L) {
                        openErApi.getLatestUsd()
                    }
                    val erComputed = openEr?.rates?.let { CrossRateEngine.computeCrossRate(pair, it) }
                    if (openEr?.result.equals("success", true) &&
                        erComputed != null &&
                        CurrencyCatalog.isPlausibleRate(pair, erComputed.rate)
                    ) {
                        val obs = openEr.timeLastUpdateUnix.takeIf { it > 0L }?.times(1000L) ?: now
                        quote = LiveSpotQuote(
                            rate = erComputed.rate,
                            timestampMillis = obs,
                            observedAtMillis = obs,
                            fetchedAtMillis = now,
                            source = if (erComputed.isCrossRate) "Open ER Daily (via USD)" else "Open ER Daily",
                            rateType = RateType.REFERENCE,
                        )
                        isCrossRate = erComputed.isCrossRate
                    }
                }
            }

            val resolvedQuote = quote ?: return@withContext Result.failure(
                IllegalStateException("Live rate feed unavailable for ${pair.slashLabel}")
            )

            val dateIso = formatIsoDate(resolvedQuote.observedAtMillis)
            val resolvedPrevClose = resolvedQuote.previousClose
                ?.takeIf { isDistinctRate(resolvedQuote.rate, it) }
                ?: liveQuotes.firstNotNullOfOrNull { q ->
                    q.previousClose?.takeIf { isDistinctRate(resolvedQuote.rate, it) }
                }
                ?: resolvePreviousClose(
                    history = history,
                    referenceDateIso = dateIso,
                    currentRate = resolvedQuote.rate,
                    fallback = existingSnapshot?.previousCloseRate ?: resolvedQuote.rate,
                )

            fxDao.upsertSnapshot(
                PairRateSnapshotEntity(
                    pairKey = pair.key,
                    baseCode = pair.baseCode,
                    quoteCode = pair.quoteCode,
                    rate = resolvedQuote.rate,
                    previousCloseRate = resolvedPrevClose,
                    rateDateIso = dateIso,
                    observedAtMillis = resolvedQuote.observedAtMillis,
                    fetchedAtMillis = now,
                    source = resolvedQuote.source,
                    rateType = resolvedQuote.rateType.name,
                    isCrossRate = isCrossRate,
                )
            )
            fxDao.insertLiveTick(
                PairLiveTickEntity(
                    pairKey = pair.key,
                    rate = resolvedQuote.rate,
                    observedAtMillis = resolvedQuote.observedAtMillis,
                    fetchedAtMillis = now,
                    source = resolvedQuote.source,
                    rateType = resolvedQuote.rateType.name,
                )
            )
            fxDao.pruneOldTicksForPair(pair.key, keepCount = 120)

            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(appContext)
            Result.success(resolvedQuote.rate)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun applyPreferredFeedImmediately(
        pair: CurrencyPair,
        sourceKey: String,
    ): LiveSpotQuote? = withContext(Dispatchers.IO) {
        userPreferences.setPreferredFeedSource(sourceKey)
        val available = _liveFeedQuotesByPair.value[pair.key].orEmpty()
        val chosen = pickPreferredQuote(available, sourceKey) ?: return@withContext null
        val now = System.currentTimeMillis()
        val history = fxDao.getHistoricalRatesOnce(pair.key)
        val existingSnapshot = fxDao.getSnapshotOnce(pair.key)
        val dateIso = formatIsoDate(chosen.observedAtMillis)
        val prevClose = chosen.previousClose
            ?.takeIf { isDistinctRate(chosen.rate, it) }
            ?: resolvePreviousClose(
                history = history,
                referenceDateIso = dateIso,
                currentRate = chosen.rate,
                fallback = existingSnapshot?.previousCloseRate ?: chosen.rate,
            )

        fxDao.upsertSnapshot(
            PairRateSnapshotEntity(
                pairKey = pair.key,
                baseCode = pair.baseCode,
                quoteCode = pair.quoteCode,
                rate = chosen.rate,
                previousCloseRate = prevClose,
                rateDateIso = dateIso,
                observedAtMillis = chosen.observedAtMillis,
                fetchedAtMillis = now,
                source = chosen.source,
                rateType = chosen.rateType.name,
                isCrossRate = false,
            )
        )
        fxDao.insertLiveTick(
            PairLiveTickEntity(
                pairKey = pair.key,
                rate = chosen.rate,
                observedAtMillis = chosen.observedAtMillis,
                fetchedAtMillis = now,
                source = chosen.source,
                rateType = chosen.rateType.name,
            )
        )
        RupeePulseWidgetProvider.refreshAllWidgetsFromCache(appContext)
        chosen
    }

    // --- Conversion History ---
    suspend fun recordConversion(
        pair: CurrencyPair,
        inputAmount: Double,
        outputAmount: Double,
        midMarketRate: Double,
        effectiveRate: Double,
        markupPercent: Double,
        fixedFeeBase: Double,
    ) = withContext(Dispatchers.IO) {
        if (!inputAmount.isFinite() || inputAmount <= 0.0 || !midMarketRate.isFinite() || midMarketRate <= 0.0) {
            return@withContext
        }
        fxDao.insertConversionHistory(
            ConversionHistoryEntity(
                baseCode = pair.baseCode,
                quoteCode = pair.quoteCode,
                inputAmount = inputAmount,
                outputAmount = outputAmount,
                midMarketRate = midMarketRate,
                effectiveRate = effectiveRate,
                markupPercent = markupPercent,
                fixedFeeBase = fixedFeeBase,
                timestampMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteConversion(id: Long) = withContext(Dispatchers.IO) {
        fxDao.deleteConversionHistory(id)
    }

    suspend fun clearConversions() = withContext(Dispatchers.IO) {
        fxDao.clearConversionHistory()
    }

    // --- Persistent Rate Alerts ---
    suspend fun addAlert(
        pair: CurrencyPair,
        thresholdRate: Double,
        direction: String,
        note: String = "",
    ): Long = withContext(Dispatchers.IO) {
        fxDao.insertAlert(
            RateAlertEntity(
                pairKey = pair.key,
                baseCode = pair.baseCode,
                quoteCode = pair.quoteCode,
                thresholdRate = thresholdRate,
                direction = if (direction.equals("BELOW", true)) "BELOW" else "ABOVE",
                enabled = true,
                note = note.trim(),
                createdAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun toggleAlert(alert: RateAlertEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        fxDao.updateAlert(alert.copy(enabled = enabled))
    }

    suspend fun deleteAlert(id: Long) = withContext(Dispatchers.IO) {
        fxDao.deleteAlert(id)
    }

    /**
     * Checks all enabled alerts against live/reference snapshots with duplicate suppression.
     * Uses a 6-hour cooldown per alert unless the rate drops back across the threshold.
     */
    suspend fun evaluateAndMarkAlerts(
        fetchMissingPairs: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<TriggeredAlertEvent> = withContext(Dispatchers.IO) {
        val enabledAlerts = fxDao.getEnabledAlertsOnce()
        if (enabledAlerts.isEmpty()) return@withContext emptyList()

        val snapshotsByKey = fxDao.getAllSnapshotsOnce().associateBy { it.pairKey }.toMutableMap()
        val missingPairs = enabledAlerts.map { it.pairKey }.distinct().filter { it !in snapshotsByKey }
        if (fetchMissingPairs && missingPairs.isNotEmpty()) {
            val openEr = fetchWithBackoff("opener_alerts", cooldownMs = 60_000L) { openErApi.getLatestUsd() }
                ?.takeIf { it.result.equals("success", true) }
            openEr?.rates?.let { matrix ->
                missingPairs.forEach { key ->
                    val pair = CurrencyPair.fromKey(key)
                    val computed = CrossRateEngine.computeCrossRate(pair, matrix) ?: return@forEach
                    if (!CurrencyCatalog.isPlausibleRate(pair, computed.rate)) return@forEach
                    val obs = openEr.timeLastUpdateUnix.takeIf { it > 0L }?.times(1000L) ?: nowMillis
                    val entity = PairRateSnapshotEntity(
                        pairKey = pair.key,
                        baseCode = pair.baseCode,
                        quoteCode = pair.quoteCode,
                        rate = computed.rate,
                        previousCloseRate = computed.rate,
                        rateDateIso = formatIsoDate(obs),
                        observedAtMillis = obs,
                        fetchedAtMillis = nowMillis,
                        source = "Open ER Daily",
                        rateType = RateType.REFERENCE.name,
                        isCrossRate = computed.isCrossRate,
                    )
                    fxDao.upsertSnapshot(entity)
                    snapshotsByKey[pair.key] = entity
                }
            }
        }

        val triggered = mutableListOf<TriggeredAlertEvent>()
        for (alert in enabledAlerts) {
            val snap = snapshotsByKey[alert.pairKey] ?: continue
            val rate = snap.rate
            val isTriggered = if (alert.direction == "BELOW") {
                rate <= alert.thresholdRate
            } else {
                rate >= alert.thresholdRate
            }
            if (!isTriggered) {
                // Reset cooldown once rate retreats past threshold
                if (alert.lastTriggeredAtMillis > 0L && (nowMillis - alert.lastTriggeredAtMillis) > 10 * 60 * 1000L) {
                    fxDao.updateAlert(alert.copy(lastTriggeredAtMillis = 0L))
                }
                continue
            }
            val inCooldown = alert.lastTriggeredAtMillis > 0L &&
                (nowMillis - alert.lastTriggeredAtMillis) < ALERT_COOLDOWN_MS
            if (!inCooldown) {
                fxDao.updateAlert(
                    alert.copy(
                        lastTriggeredAtMillis = nowMillis,
                        lastNotifiedRate = rate,
                    )
                )
                triggered.add(TriggeredAlertEvent(alert = alert, observedRate = rate))
            }
        }
        triggered
    }

    private suspend fun fetchAllLiveSpotQuotes(pair: CurrencyPair): List<LiveSpotQuote> = coroutineScope {
        val googleDeferred = async {
            val httpQuote = runCatching { googleFinanceFetcher.fetchPairSpot(pair) }
                .onFailure { Log.w("RupeePulseFX", "Google HTTP failed for ${pair.slashLabel}: ${it.message}") }
                .getOrNull()
            httpQuote ?: runCatching { googleFinanceWebViewFetcher.fetchPairSpot(pair) }
                .onFailure { Log.w("RupeePulseFX", "Google WebView failed for ${pair.slashLabel}: ${it.message}") }
                .getOrNull()
        }
        val stooqDeferred = async {
            runCatching { stooqFetcher.fetchPairSpot(pair) }.getOrNull()
        }
        val cnbcDeferred = async {
            runCatching { cnbcRefinitivFetcher.fetchPairSpot(pair) }
                .onFailure { Log.w("RupeePulseFX", "CNBC Refinitiv failed for ${pair.slashLabel}: ${it.message}") }
                .getOrNull()
        }
        val tvDeferred = async {
            runCatching {
                val response = tradingViewApi.scanPair(TradingViewScanRequest.forPair(pair))
                TradingViewQuoteParser.parseBestQuote(response, pair)
            }.onFailure { Log.w("RupeePulseFX", "TradingView scan failed for ${pair.slashLabel}: ${it.message}") }
                .getOrNull()
        }

        listOfNotNull(
            googleDeferred.await(),
            stooqDeferred.await(),
            cnbcDeferred.await(),
            tvDeferred.await(),
        )
    }

    private suspend fun <T> fetchWithBackoff(
        providerKey: String,
        cooldownMs: Long,
        maxRetries: Int = 2,
        block: suspend () -> T,
    ): T? {
        val now = System.currentTimeMillis()
        val blockedUntil = providerCooldownUntil[providerKey] ?: 0L
        if (now < blockedUntil) return null

        var delayMs = 350L
        repeat(maxRetries + 1) { attempt ->
            try {
                return block()
            } catch (e: Exception) {
                Log.w("RupeePulseFX", "$providerKey attempt ${attempt + 1} failed: ${e.message}")
                if (attempt < maxRetries) {
                    delay(delayMs)
                    delayMs *= 2
                }
            }
        }
        providerCooldownUntil[providerKey] = System.currentTimeMillis() + cooldownMs
        return null
    }

    private fun appendConsensusQuote(
        quotes: List<LiveSpotQuote>,
        nowMillis: Long,
    ): List<LiveSpotQuote> {
        if (quotes.size < 2) return quotes
        val avgRate = quotes.map { it.rate }.average()
        val prevClose = quotes.firstNotNullOfOrNull { q ->
            q.previousClose?.takeIf { isDistinctRate(avgRate, it) }
        }
        return quotes + LiveSpotQuote(
            rate = avgRate,
            previousClose = prevClose,
            timestampMillis = nowMillis,
            observedAtMillis = quotes.maxOf { it.observedAtMillis },
            fetchedAtMillis = nowMillis,
            source = "Mid-Market Avg",
            rateType = RateType.INDICATIVE,
        )
    }

    private fun pickPreferredQuote(
        quotes: List<LiveSpotQuote>,
        preferredSource: String,
    ): LiveSpotQuote? {
        if (quotes.isEmpty()) return null
        if (preferredSource != "AUTO") {
            quotes.firstOrNull { it.source.equals(preferredSource, ignoreCase = true) }?.let { return it }
        }
        val priorityOrder = listOf(
            "Google Finance Live",
            "Stooq FX Live",
            "OANDA FX Live",
            "Forex.com Live",
            "Pepperstone Live",
            "Saxo FX Live",
            "Refinitiv FX Live",
            "Mid-Market Avg",
            "IDC FX Spot",
        )
        for (source in priorityOrder) {
            quotes.firstOrNull { it.source == source }?.let { return it }
        }
        return quotes.first()
    }

    private fun resolvePreviousClose(
        history: List<PairHistoricalRateEntity>,
        referenceDateIso: String,
        currentRate: Double,
        fallback: Double,
    ): Double {
        if (history.isEmpty()) return fallback
        val priorDistinct = history.lastOrNull {
            it.dateIso < referenceDateIso && isDistinctRate(it.rate, currentRate)
        }
        if (priorDistinct != null) return priorDistinct.rate
        val prior = history.lastOrNull { it.dateIso < referenceDateIso }
        if (prior != null && isDistinctRate(prior.rate, currentRate)) return prior.rate
        if (history.size >= 2) {
            val secondLast = history[history.size - 2].rate
            if (isDistinctRate(secondLast, currentRate)) return secondLast
        }
        return history.last().rate
    }

    private fun derivePreviousRateFromPivot(
        pair: CurrencyPair,
        pivotByDate: Map<String, Map<String, Double>>,
        refDateIso: String,
        currentRate: Double,
    ): Double? {
        val priorDate = pivotByDate.keys.filter { it < refDateIso }.maxOrNull() ?: return null
        val dayRates = pivotByDate[priorDate] ?: return null
        val computed = CrossRateEngine.computeCrossRate(pair, dayRates)?.rate ?: return null
        return computed.takeIf { isDistinctRate(it, currentRate) }
    }

    private fun groupPivotEntities(rows: List<UsdPivotHistoryEntity>): Map<String, Map<String, Double>> =
        rows.groupBy { it.dateIso }
            .mapValues { (_, list) -> list.associate { it.currencyCode to it.ratePerUsd } }

    private fun isDistinctRate(a: Double, b: Double): Boolean {
        val eps = (maxOf(abs(a), abs(b)) * 0.00001).coerceAtLeast(0.000005)
        return abs(a - b) > eps
    }

    private fun formatIsoDate(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(millis))
    }

    private fun parseIsoDateUtcMillis(dateIso: String): Long? = runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        sdf.parse(dateIso)?.time
    }.getOrNull()

    private fun subtractDaysIso(dateIso: String, days: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val parsed = runCatching { sdf.parse(dateIso) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, -days)
        }
        return sdf.format(cal.time)
    }

    companion object {
        const val ALERT_COOLDOWN_MS: Long = 6 * 60 * 60 * 1000L
    }
}
