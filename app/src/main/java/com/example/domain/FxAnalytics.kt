package com.example.domain

import com.example.data.local.PairHistoricalRateEntity
import com.example.data.local.PairLiveTickEntity
import com.example.data.local.PairRateSnapshotEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

enum class ChartTimeframe(val label: String, val days: Int?) {
    LIVE("LIVE", null),
    ONE_WEEK("1W", 7),
    ONE_MONTH("1M", 30),
    THREE_MONTHS("3M", 90),
    SIX_MONTHS("6M", 180),
    ONE_YEAR("1Y", 365),
}

enum class HistoryAggregation(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
}

data class ChartPoint(
    val label: String,
    val detailLabel: String,
    val rate: Double,
)

data class PeriodStats(
    val high: Double,
    val low: Double,
    val average: Double,
    val netChange: Double,
    val netChangePercent: Double,
)

data class DailyMomentumPoint(
    val dateIso: String,
    val shortDate: String,
    val rate: Double,
    val delta: Double,
    val deltaPercent: Double,
)

data class MovingAveragePoint(
    val label: String,
    val spotRate: Double,
    val sma7: Double,
    val sma30: Double,
)

data class RangePositionStats(
    val periodLow: Double,
    val periodHigh: Double,
    val currentRate: Double,
    val percentile: Float, // 0f..1f
    val sma7Latest: Double,
    val sma30Latest: Double,
    val trendSignal: String,
)

data class AggregatedHistoryRow(
    val key: String,
    val label: String,
    val subLabel: String,
    val closingRate: Double,
    val delta: Double,
    val deltaPercent: Double,
    val observationCount: Int,
    val isMissingExpectedDay: Boolean = false,
)

data class CurrencyStrengthItem(
    val currency: CurrencyInfo,
    val changePercentVsUsd: Double,
    val usdRate: Double,
)

data class VolatilityMetrics(
    val volatility14dAnnualized: Double,
    val volatility30dAnnualized: Double,
    val maxDailySwingPercent: Double,
    val regimeLabel: String,
)

data class CalendarHeatmapCell(
    val dateIso: String,
    val shortDate: String,
    val deltaPercent: Double?,
    val isWeekendClosure: Boolean,
)

data class NormalizedComparisonSeries(
    val primaryLabel: String,
    val secondaryLabel: String,
    val labels: List<String>,
    val primaryIndexed: List<Double>, // base = 100
    val secondaryIndexed: List<Double>, // base = 100
)

object FxAnalytics {
    private val isoParser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val shortDateFormatter = SimpleDateFormat("MMM d", Locale.US)
    private val monthYearFormatter = SimpleDateFormat("MMM yyyy", Locale.US)
    private val fullDateFormatter = SimpleDateFormat("MMM d, yyyy", Locale.US)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val timeWithZoneFormatter = SimpleDateFormat("h:mm:ss a z", Locale.getDefault())
    private val syncTimeFormatter = SimpleDateFormat("MMM d, h:mm:ss a z", Locale.getDefault())

    fun formatIsoToShort(dateIso: String): String {
        val parsed = runCatching { synchronized(isoParser) { isoParser.parse(dateIso) } }.getOrNull()
        return if (parsed != null) {
            synchronized(shortDateFormatter) { shortDateFormatter.format(parsed) }
        } else {
            dateIso.takeLast(5)
        }
    }

    fun formatIsoToFull(dateIso: String): String {
        val parsed = runCatching { synchronized(isoParser) { isoParser.parse(dateIso) } }.getOrNull()
        return if (parsed != null) {
            synchronized(fullDateFormatter) { fullDateFormatter.format(parsed) }
        } else {
            dateIso
        }
    }

    fun formatIsoToMonthYear(dateIso: String): String {
        val parsed = runCatching { synchronized(isoParser) { isoParser.parse(dateIso) } }.getOrNull()
        return if (parsed != null) {
            synchronized(monthYearFormatter) { monthYearFormatter.format(parsed) }
        } else {
            dateIso.take(7)
        }
    }

    fun formatTime(millis: Long): String {
        if (millis <= 0L) return "--:--"
        return synchronized(timeFormatter) { timeFormatter.format(Date(millis)) }
    }

    fun formatTimeWithZone(millis: Long): String {
        if (millis <= 0L) return "--"
        return synchronized(timeWithZoneFormatter) { timeWithZoneFormatter.format(Date(millis)) }
    }

    fun formatSyncTimestamp(millis: Long): String {
        if (millis <= 0L) return "Not synced yet"
        return synchronized(syncTimeFormatter) { syncTimeFormatter.format(Date(millis)) }
    }

    fun isWeekendDateIso(dateIso: String): Boolean {
        val parsed = runCatching { synchronized(isoParser) { isoParser.parse(dateIso) } }.getOrNull()
            ?: return false
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = parsed }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        return day == Calendar.SATURDAY || day == Calendar.SUNDAY
    }

    /**
     * Global spot FX markets trade 24/5 from Sunday 22:00 UTC to Friday 22:00 UTC.
     */
    fun isForexMarketOpenUtc(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = nowMillis
        }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when (day) {
            Calendar.SATURDAY -> false
            Calendar.FRIDAY -> hour < 22
            Calendar.SUNDAY -> hour >= 22
            else -> true
        }
    }

    fun buildChartSeries(
        timeframe: ChartTimeframe,
        history: List<PairHistoricalRateEntity>,
        liveTicks: List<PairLiveTickEntity>,
        snapshot: PairRateSnapshotEntity?,
    ): List<ChartPoint> {
        if (timeframe == ChartTimeframe.LIVE) {
            val orderedTicks = liveTicks.sortedBy { it.fetchedAtMillis }
            if (orderedTicks.size >= 4) {
                return orderedTicks.takeLast(32).map { tick ->
                    ChartPoint(
                        label = formatTime(tick.observedAtMillis.takeIf { it > 0L } ?: tick.fetchedAtMillis).take(5),
                        detailLabel = "${formatTime(tick.fetchedAtMillis)} · ${tick.source}",
                        rate = tick.rate,
                    )
                }
            }
            val recentDays = history.takeLast(7).map {
                ChartPoint(
                    label = formatIsoToShort(it.dateIso),
                    detailLabel = "${formatIsoToFull(it.dateIso)} · ${it.source}",
                    rate = it.rate,
                )
            }
            val livePoints = orderedTicks.map { tick ->
                ChartPoint(
                    label = formatTime(tick.fetchedAtMillis).take(5),
                    detailLabel = "${formatTime(tick.fetchedAtMillis)} · ${tick.source}",
                    rate = tick.rate,
                )
            }
            return (recentDays + livePoints).ifEmpty {
                snapshot?.let {
                    listOf(
                        ChartPoint(
                            label = "Now",
                            detailLabel = formatSyncTimestamp(it.fetchedAtMillis),
                            rate = it.rate,
                        )
                    )
                } ?: emptyList()
            }
        }

        if (history.isEmpty()) return emptyList()
        val count = when (timeframe) {
            ChartTimeframe.ONE_WEEK -> 7
            ChartTimeframe.ONE_MONTH -> 24
            ChartTimeframe.THREE_MONTHS -> 66
            ChartTimeframe.SIX_MONTHS -> 130
            ChartTimeframe.ONE_YEAR -> history.size
            ChartTimeframe.LIVE -> 7
        }
        val slice = history.sortedBy { it.dateIso }.takeLast(count.coerceAtLeast(2))
        val points = slice.map {
            ChartPoint(
                label = formatIsoToShort(it.dateIso),
                detailLabel = formatIsoToFull(it.dateIso),
                rate = it.rate,
            )
        }.toMutableList()

        if (snapshot != null && slice.isNotEmpty() && snapshot.rateDateIso >= slice.last().dateIso) {
            val lastRate = slice.last().rate
            val eps = (lastRate * 0.00001).coerceAtLeast(0.00001)
            if (abs(snapshot.rate - lastRate) > eps || snapshot.rateDateIso > slice.last().dateIso) {
                points.add(
                    ChartPoint(
                        label = if (snapshot.rateType == RateType.INDICATIVE.name) "Live" else "Latest",
                        detailLabel = "${snapshot.source} · ${formatSyncTimestamp(snapshot.fetchedAtMillis)}",
                        rate = snapshot.rate,
                    )
                )
            }
        }
        return points
    }

    fun computePeriodStats(points: List<ChartPoint>): PeriodStats? {
        if (points.isEmpty()) return null
        val rates = points.map { it.rate }.filter { it.isFinite() && it > 0.0 }
        if (rates.isEmpty()) return null
        val first = rates.first()
        val last = rates.last()
        val net = last - first
        val pct = if (first > 0.0) (net / first) * 100.0 else 0.0
        return PeriodStats(
            high = rates.max(),
            low = rates.min(),
            average = rates.average(),
            netChange = net,
            netChangePercent = pct,
        )
    }

    fun computeDailyMomentum(
        history: List<PairHistoricalRateEntity>,
        count: Int = 14,
    ): List<DailyMomentumPoint> {
        val sorted = history.sortedBy { it.dateIso }
        if (sorted.size < 2) return emptyList()
        val window = sorted.takeLast((count + 1).coerceAtMost(sorted.size))
        return window.zipWithNext { prev, curr ->
            val delta = curr.rate - prev.rate
            val pct = if (prev.rate > 0.0) (delta / prev.rate) * 100.0 else 0.0
            DailyMomentumPoint(
                dateIso = curr.dateIso,
                shortDate = formatIsoToShort(curr.dateIso),
                rate = curr.rate,
                delta = delta,
                deltaPercent = pct,
            )
        }
    }

    fun computeMovingAverages(
        history: List<PairHistoricalRateEntity>,
        windowPoints: Int = 45,
    ): List<MovingAveragePoint> {
        val sorted = history.sortedBy { it.dateIso }
        if (sorted.size < 10) return emptyList()
        val result = mutableListOf<MovingAveragePoint>()
        val startIndex = (sorted.size - windowPoints).coerceAtLeast(0)
        for (i in startIndex until sorted.size) {
            val slice7Start = (i - 6).coerceAtLeast(0)
            val slice30Start = (i - 29).coerceAtLeast(0)
            var sum7 = 0.0
            for (j in slice7Start..i) sum7 += sorted[j].rate
            val sma7 = sum7 / (i - slice7Start + 1)

            var sum30 = 0.0
            for (j in slice30Start..i) sum30 += sorted[j].rate
            val sma30 = sum30 / (i - slice30Start + 1)

            result.add(
                MovingAveragePoint(
                    label = formatIsoToShort(sorted[i].dateIso),
                    spotRate = sorted[i].rate,
                    sma7 = sma7,
                    sma30 = sma30,
                )
            )
        }
        return result
    }

    fun computeRangePosition(
        pair: CurrencyPair,
        history: List<PairHistoricalRateEntity>,
        currentRate: Double,
        maPoints: List<MovingAveragePoint>,
    ): RangePositionStats? {
        if (history.isEmpty() || !currentRate.isFinite() || currentRate <= 0.0) return null
        val rates = history.map { it.rate }.filter { it.isFinite() && it > 0.0 }
        if (rates.isEmpty()) return null
        val minRate = minOf(rates.min(), currentRate)
        val maxRate = maxOf(rates.max(), currentRate)
        val span = (maxRate - minRate).coerceAtLeast(currentRate * 0.0001)
        val percentile = ((currentRate - minRate) / span).toFloat().coerceIn(0f, 1f)
        val sma7 = maPoints.lastOrNull()?.sma7 ?: currentRate
        val sma30 = maPoints.lastOrNull()?.sma30 ?: currentRate
        val relativeDiff = if (sma30 > 0.0) (sma7 - sma30) / sma30 else 0.0
        val signal = when {
            relativeDiff > 0.0015 -> "${pair.baseCode} Above 30D Avg"
            relativeDiff < -0.0015 -> "${pair.quoteCode} Stronger vs 30D Avg"
            else -> "Near 30D Equilibrium"
        }
        return RangePositionStats(
            periodLow = minRate,
            periodHigh = maxRate,
            currentRate = currentRate,
            percentile = percentile,
            sma7Latest = sma7,
            sma30Latest = sma30,
            trendSignal = signal,
        )
    }

    /**
     * Aggregates daily historical observations into Daily / Weekly / Monthly / Yearly rows,
     * computing % change strictly against the previous available observation.
     */
    fun aggregateHistory(
        history: List<PairHistoricalRateEntity>,
        aggregation: HistoryAggregation,
    ): List<AggregatedHistoryRow> {
        val sorted = history.sortedBy { it.dateIso }
        if (sorted.isEmpty()) return emptyList()

        val grouped: List<Pair<String, List<PairHistoricalRateEntity>>> = when (aggregation) {
            HistoryAggregation.DAILY -> sorted.map { it.dateIso to listOf(it) }
            HistoryAggregation.WEEKLY -> {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                sorted.groupBy { entity ->
                    val date = runCatching { synchronized(isoParser) { isoParser.parse(entity.dateIso) } }.getOrNull()
                    if (date != null) {
                        cal.time = date
                        val year = cal.get(Calendar.YEAR)
                        val week = cal.get(Calendar.WEEK_OF_YEAR)
                        String.format(Locale.US, "%d-W%02d", year, week)
                    } else {
                        entity.dateIso.take(7)
                    }
                }.entries.sortedBy { it.key }.map { it.key to it.value }
            }
            HistoryAggregation.MONTHLY -> sorted.groupBy { it.dateIso.take(7) }
                .entries.sortedBy { it.key }.map { it.key to it.value }
            HistoryAggregation.YEARLY -> sorted.groupBy { it.dateIso.take(4) }
                .entries.sortedBy { it.key }.map { it.key to it.value }
        }

        return grouped.mapIndexed { idx, (key, entries) ->
            val closeEntry = entries.last()
            val prevClose = if (idx > 0) grouped[idx - 1].second.last().rate else closeEntry.rate
            val delta = closeEntry.rate - prevClose
            val pct = if (prevClose > 0.0) (delta / prevClose) * 100.0 else 0.0

            val label = when (aggregation) {
                HistoryAggregation.DAILY -> formatIsoToFull(closeEntry.dateIso)
                HistoryAggregation.WEEKLY -> "Week ${key.substringAfter("-W")} · ${formatIsoToShort(entries.first().dateIso)}–${formatIsoToShort(closeEntry.dateIso)}"
                HistoryAggregation.MONTHLY -> formatIsoToMonthYear(closeEntry.dateIso)
                HistoryAggregation.YEARLY -> key
            }
            val subLabel = when (aggregation) {
                HistoryAggregation.DAILY -> "${closeEntry.dateIso} · ${closeEntry.source}"
                else -> "${entries.size} closing sessions · ended ${closeEntry.dateIso}"
            }

            AggregatedHistoryRow(
                key = key,
                label = label,
                subLabel = subLabel,
                closingRate = closeEntry.rate,
                delta = delta,
                deltaPercent = pct,
                observationCount = entries.size,
            )
        }.reversed()
    }

    /**
     * Computes annualized rolling volatility metrics from daily log returns (no prediction).
     */
    fun computeVolatility(history: List<PairHistoricalRateEntity>): VolatilityMetrics? {
        val sorted = history.sortedBy { it.dateIso }.filter { it.rate > 0.0 && it.rate.isFinite() }
        if (sorted.size < 10) return null
        val returns = sorted.zipWithNext { a, b -> ln(b.rate / a.rate) }

        fun annualizedStd(slice: List<Double>): Double {
            if (slice.size < 2) return 0.0
            val mean = slice.average()
            val variance = slice.sumOf { (it - mean) * (it - mean) } / (slice.size - 1)
            return sqrt(variance) * sqrt(252.0) * 100.0
        }

        val vol14 = annualizedStd(returns.takeLast(14))
        val vol30 = annualizedStd(returns.takeLast(30))
        val maxSwingPct = sorted.zipWithNext { a, b -> abs((b.rate - a.rate) / a.rate) * 100.0 }
            .takeLast(30)
            .maxOrNull() ?: 0.0

        val regime = when {
            vol30 < 5.0 -> "Low Historical Volatility"
            vol30 < 11.0 -> "Moderate Historical Volatility"
            else -> "Elevated Historical Volatility"
        }
        return VolatilityMetrics(
            volatility14dAnnualized = vol14,
            volatility30dAnnualized = vol30,
            maxDailySwingPercent = maxSwingPct,
            regimeLabel = regime,
        )
    }

    /**
     * Computes trailing currency strength (% appreciation vs USD over the chosen window)
     * from a date-indexed USD-pivot matrix. Positive = stronger than USD.
     */
    fun computeCurrencyStrengthVsUsd(
        usdHistoryByDate: Map<String, Map<String, Double>>,
        lookbackDays: Int = 30,
    ): List<CurrencyStrengthItem> {
        val sortedDates = usdHistoryByDate.keys.sorted()
        if (sortedDates.size < 2) return emptyList()
        val endDate = sortedDates.last()
        val startIdx = (sortedDates.size - lookbackDays).coerceAtLeast(0)
        val startDate = sortedDates[startIdx]
        val startMap = usdHistoryByDate[startDate].orEmpty()
        val endMap = usdHistoryByDate[endDate].orEmpty()

        return CurrencyCatalog.ALL.mapNotNull { info ->
            if (info.code == "USD") {
                return@mapNotNull CurrencyStrengthItem(info, 0.0, 1.0)
            }
            val startPerUsd = startMap[info.code]
            val endPerUsd = endMap[info.code]
            if (startPerUsd == null || endPerUsd == null || startPerUsd <= 0.0 || endPerUsd <= 0.0) {
                return@mapNotNull null
            }
            // If units-per-USD fell, the currency strengthened vs USD.
            val changeVsUsd = ((startPerUsd / endPerUsd) - 1.0) * 100.0
            CurrencyStrengthItem(info, changeVsUsd, endPerUsd)
        }.sortedByDescending { it.changePercentVsUsd }
    }

    /**
     * Builds a recent calendar heatmap (last `calendarDays` days), clearly distinguishing
     * weekend market closures from missing trading-day observations.
     */
    fun buildCalendarHeatmap(
        history: List<PairHistoricalRateEntity>,
        calendarDays: Int = 42,
    ): List<CalendarHeatmapCell> {
        val sorted = history.sortedBy { it.dateIso }
        if (sorted.isEmpty()) return emptyList()

        val deltaByDate = mutableMapOf<String, Double>()
        sorted.zipWithNext { prev, curr ->
            if (prev.rate > 0.0) {
                deltaByDate[curr.dateIso] = ((curr.rate - prev.rate) / prev.rate) * 100.0
            }
        }

        val latestDate = runCatching { synchronized(isoParser) { isoParser.parse(sorted.last().dateIso) } }.getOrNull()
            ?: return emptyList()

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = latestDate
            add(Calendar.DAY_OF_YEAR, -(calendarDays - 1))
        }

        return List(calendarDays) {
            val iso = synchronized(isoParser) { isoParser.format(cal.time) }
            val isWeekend = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            cal.add(Calendar.DAY_OF_YEAR, 1)
            CalendarHeatmapCell(
                dateIso = iso,
                shortDate = formatIsoToShort(iso),
                deltaPercent = deltaByDate[iso],
                isWeekendClosure = isWeekend,
            )
        }
    }

    /**
     * Builds normalized (indexed to 100 at start) pair comparison series across overlapping dates.
     */
    fun buildNormalizedComparison(
        primaryPair: CurrencyPair,
        secondaryPair: CurrencyPair,
        primaryHistory: List<PairHistoricalRateEntity>,
        secondaryHistory: List<PairHistoricalRateEntity>,
        maxPoints: Int = 45,
    ): NormalizedComparisonSeries? {
        val pMap = primaryHistory.associateBy { it.dateIso }
        val sMap = secondaryHistory.associateBy { it.dateIso }
        val commonDates = pMap.keys.intersect(sMap.keys).sorted().takeLast(maxPoints)
        if (commonDates.size < 4) return null

        val pStart = pMap[commonDates.first()]?.rate ?: return null
        val sStart = sMap[commonDates.first()]?.rate ?: return null
        if (pStart <= 0.0 || sStart <= 0.0) return null

        return NormalizedComparisonSeries(
            primaryLabel = primaryPair.slashLabel,
            secondaryLabel = secondaryPair.slashLabel,
            labels = commonDates.map { formatIsoToShort(it) },
            primaryIndexed = commonDates.map { (pMap.getValue(it).rate / pStart) * 100.0 },
            secondaryIndexed = commonDates.map { (sMap.getValue(it).rate / sStart) * 100.0 },
        )
    }
}
