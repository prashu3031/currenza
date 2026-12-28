package com.example.domain

import kotlin.math.abs

/**
 * Explicitly classifies what kind of FX rate is being shown to the user.
 */
enum class RateType(val label: String, val description: String) {
    INDICATIVE("Indicative Mid-Market", "Live mid-market quote for informational tracking; not executable."),
    REFERENCE("Reference Fixing", "Official daily benchmark rate (e.g., ECB / Open ER daily fixing)."),
    EXECUTABLE("Executable", "Actionable dealer quote (not currently connected)."),
    CACHED("Offline Cached", "Stored local value shown while offline or between updates."),
    ;

    companion object {
        fun fromKey(key: String?): RateType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: INDICATIVE
    }
}

/**
 * Honest data freshness classification based on rate type, connectivity, and age.
 * Never displays LIVE when data is stale, reference-only, or offline cached.
 */
enum class DataFreshness(
    val label: String,
    val shortLabel: String,
    val isStaleWarning: Boolean,
) {
    LIVE("LIVE MID-MARKET", "LIVE", false),
    DELAYED("DELAYED REFERENCE", "DELAYED", false),
    REFERENCE("DELAYED REFERENCE", "REF", false),
    CACHED("OFFLINE CACHED", "CACHED", true),
    STALE("STALE CACHED", "STALE", true),
    OFFLINE("OFFLINE CACHED", "OFFLINE", true),
    ;
}

/**
 * Single USD-pivot leg carrying full provenance so cross-rate calculations never silently
 * mix incompatible providers, rate types, or stale timestamps.
 */
data class CrossRateLeg(
    val currencyCode: String,
    val ratePerUsd: Double,
    val provider: String,
    val observedAtMillis: Long,
    val rateType: RateType,
)

/**
 * Result of computing a direct or cross rate for a currency pair.
 */
data class ComputedRate(
    val pair: CurrencyPair,
    val rate: Double,
    val inverseRate: Double,
    val isCrossRate: Boolean,
    val viaCurrency: String? = null,
)

/**
 * Detailed provenance-aware cross-rate calculation result.
 */
data class ConsistentCrossRate(
    val computed: ComputedRate,
    val baseProvider: String,
    val quoteProvider: String,
    val baseObservedAtMillis: Long,
    val quoteObservedAtMillis: Long,
    val effectiveObservedAtMillis: Long,
    val rateType: RateType,
    val isMixedProvider: Boolean,
    val isIncompatibleRateTypes: Boolean,
    val timestampSkewMillis: Long,
    val warningMessage: String? = null,
) {
    val providerSummary: String
        get() = if (isMixedProvider) {
            "$baseProvider + $quoteProvider (via USD)"
        } else if (computed.isCrossRate) {
            "$quoteProvider (via USD)"
        } else {
            if (computed.pair.baseCode == "USD") quoteProvider else baseProvider
        }
}

/**
 * Pure mathematically exact FX cross-rate engine with provider & timestamp consistency checks.
 * All rates in `usdBasedRates` represent "1 USD = X <currency>" (with USD implicitly 1.0).
 */
object CrossRateEngine {
    const val LIVE_MAX_FETCH_AGE_MS: Long = 2 * 60 * 1000L // 2 minutes
    const val LIVE_MAX_OBS_AGE_MS: Long = 15 * 60 * 1000L // 15 minutes
    const val DELAYED_MAX_AGE_MS: Long = 30 * 60 * 1000L // 30 minutes
    const val STALE_THRESHOLD_MS: Long = 72 * 60 * 60 * 1000L // 72 hours
    const val FUTURE_CLOCK_SKEW_TOLERANCE_MS: Long = 5 * 60 * 1000L // 5 minutes
    const val MAX_INDICATIVE_LEG_SKEW_MS: Long = 60 * 60 * 1000L // 1 hour
    const val MAX_REFERENCE_LEG_SKEW_MS: Long = 24 * 60 * 60 * 1000L // 24 hours

    /**
     * Computes A -> B from USD-pivot map { code -> quotePerUsd }.
     * Formula: rate(A -> B) = quotePerUsd(B) / quotePerUsd(A).
     * Returns null if either currency is missing, non-positive, or non-finite.
     */
    fun computeCrossRate(
        pair: CurrencyPair,
        usdBasedRates: Map<String, Double>,
    ): ComputedRate? {
        if (pair.isSameCurrency) {
            return ComputedRate(pair = pair, rate = 1.0, inverseRate = 1.0, isCrossRate = false)
        }
        val basePerUsd = if (pair.baseCode == "USD") 1.0 else usdBasedRates[pair.baseCode]
        val quotePerUsd = if (pair.quoteCode == "USD") 1.0 else usdBasedRates[pair.quoteCode]

        if (basePerUsd == null || quotePerUsd == null) return null
        if (!basePerUsd.isFinite() || !quotePerUsd.isFinite() || basePerUsd <= 0.0 || quotePerUsd <= 0.0) {
            return null
        }

        val rate = quotePerUsd / basePerUsd
        if (!rate.isFinite() || rate <= 0.0) return null
        val isCross = pair.baseCode != "USD" && pair.quoteCode != "USD"
        return ComputedRate(
            pair = pair,
            rate = rate,
            inverseRate = 1.0 / rate,
            isCrossRate = isCross,
            viaCurrency = if (isCross) "USD" else null,
        )
    }

    /**
     * Computes a direct or cross rate from typed provider legs while checking provider,
     * rate-type, and timestamp consistency. By default refuses to silently mix incompatible
     * rate types (e.g., INDICATIVE + REFERENCE) unless `allowIncompatibleTypes = true`.
     */
    fun computeConsistentCrossRate(
        pair: CurrencyPair,
        legsByCurrency: Map<String, CrossRateLeg>,
        allowMixedProviders: Boolean = true,
        allowIncompatibleTypes: Boolean = false,
    ): ConsistentCrossRate? {
        if (pair.isSameCurrency) {
            val now = System.currentTimeMillis()
            return ConsistentCrossRate(
                computed = ComputedRate(pair, 1.0, 1.0, false),
                baseProvider = "Identity",
                quoteProvider = "Identity",
                baseObservedAtMillis = now,
                quoteObservedAtMillis = now,
                effectiveObservedAtMillis = now,
                rateType = RateType.REFERENCE,
                isMixedProvider = false,
                isIncompatibleRateTypes = false,
                timestampSkewMillis = 0L,
            )
        }

        val baseLeg = if (pair.baseCode == "USD") {
            val refLeg = legsByCurrency[pair.quoteCode] ?: return null
            CrossRateLeg("USD", 1.0, refLeg.provider, refLeg.observedAtMillis, refLeg.rateType)
        } else {
            legsByCurrency[pair.baseCode] ?: return null
        }

        val quoteLeg = if (pair.quoteCode == "USD") {
            val refLeg = legsByCurrency[pair.baseCode] ?: return null
            CrossRateLeg("USD", 1.0, refLeg.provider, refLeg.observedAtMillis, refLeg.rateType)
        } else {
            legsByCurrency[pair.quoteCode] ?: return null
        }

        if (!baseLeg.ratePerUsd.isFinite() || !quoteLeg.ratePerUsd.isFinite() ||
            baseLeg.ratePerUsd <= 0.0 || quoteLeg.ratePerUsd <= 0.0
        ) {
            return null
        }

        val isIncompatibleTypes = baseLeg.rateType != quoteLeg.rateType
        if (isIncompatibleTypes && !allowIncompatibleTypes) {
            return null
        }

        val isMixedProvider = !baseLeg.provider.equals(quoteLeg.provider, ignoreCase = true)
        if (isMixedProvider && !allowMixedProviders) {
            return null
        }

        val computed = computeCrossRate(
            pair = pair,
            usdBasedRates = mapOf(
                pair.baseCode to baseLeg.ratePerUsd,
                pair.quoteCode to quoteLeg.ratePerUsd,
            ),
        ) ?: return null

        val skewMs = abs(baseLeg.observedAtMillis - quoteLeg.observedAtMillis)
        val resolvedType = when {
            isIncompatibleTypes -> RateType.CACHED
            baseLeg.rateType == RateType.CACHED || quoteLeg.rateType == RateType.CACHED -> RateType.CACHED
            baseLeg.rateType == RateType.REFERENCE || quoteLeg.rateType == RateType.REFERENCE -> RateType.REFERENCE
            else -> baseLeg.rateType
        }
        val maxSkewAllowed = if (resolvedType == RateType.INDICATIVE) {
            MAX_INDICATIVE_LEG_SKEW_MS
        } else {
            MAX_REFERENCE_LEG_SKEW_MS
        }
        val warning = buildString {
            if (isIncompatibleTypes) {
                append("Mixed rate types (${baseLeg.rateType.label} vs ${quoteLeg.rateType.label}).")
            }
            if (isMixedProvider) {
                if (isNotEmpty()) append(" ")
                append("Cross rate combines ${baseLeg.provider} and ${quoteLeg.provider}.")
            }
            if (skewMs > maxSkewAllowed) {
                if (isNotEmpty()) append(" ")
                val mins = skewMs / 60_000L
                append("Leg timestamps differ by ${mins}m.")
            }
        }.ifBlank { null }

        return ConsistentCrossRate(
            computed = computed,
            baseProvider = baseLeg.provider,
            quoteProvider = quoteLeg.provider,
            baseObservedAtMillis = baseLeg.observedAtMillis,
            quoteObservedAtMillis = quoteLeg.observedAtMillis,
            effectiveObservedAtMillis = minOf(baseLeg.observedAtMillis, quoteLeg.observedAtMillis),
            rateType = resolvedType,
            isMixedProvider = isMixedProvider,
            isIncompatibleRateTypes = isIncompatibleTypes,
            timestampSkewMillis = skewMs,
            warningMessage = warning,
        )
    }

    /**
     * Inverts a valid positive rate safely.
     */
    fun invert(rate: Double): Double? {
        if (!rate.isFinite() || rate <= 0.0) return null
        val inv = 1.0 / rate
        return if (inv.isFinite()) inv else null
    }

    /**
     * Computes exact difference (candidate - reference) and percentage difference.
     */
    fun computeSpread(candidateRate: Double, referenceRate: Double): Pair<Double, Double>? {
        if (!candidateRate.isFinite() || !referenceRate.isFinite() || referenceRate <= 0.0) return null
        val diff = candidateRate - referenceRate
        val pct = (diff / referenceRate) * 100.0
        return diff to pct
    }

    /**
     * Derives a dated historical series for `pair` from a date-indexed USD-pivot rate matrix:
     * dateIso -> { currencyCode -> unitsPerUsd }.
     * Skips dates where either leg is missing (never invents missing values!).
     */
    fun deriveHistoricalCrossSeries(
        pair: CurrencyPair,
        usdHistoryByDate: Map<String, Map<String, Double>>,
    ): List<Pair<String, Double>> {
        if (usdHistoryByDate.isEmpty()) return emptyList()
        return usdHistoryByDate.entries
            .sortedBy { it.key }
            .mapNotNull { (dateIso, dayRates) ->
                val computed = computeCrossRate(pair, dayRates) ?: return@mapNotNull null
                dateIso to computed.rate
            }
    }

    /**
     * Normalizes an upstream observation timestamp safely against future clock skew.
     */
    fun sanitizeObservedTimestamp(
        observedAtMillis: Long,
        fetchedAtMillis: Long,
    ): Long {
        if (observedAtMillis <= 0L) return fetchedAtMillis
        val reference = if (fetchedAtMillis > 0L) fetchedAtMillis else System.currentTimeMillis()
        return if (observedAtMillis > reference + FUTURE_CLOCK_SKEW_TOLERANCE_MS) {
            reference
        } else {
            observedAtMillis
        }
    }

    /**
     * Evaluates honest freshness state from rate metadata and connectivity.
     * Never labels cached, reference, stale, or delayed data as LIVE MID-MARKET.
     */
    fun evaluateFreshness(
        rateType: RateType,
        observedAtMillis: Long,
        fetchedAtMillis: Long,
        isOnline: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): DataFreshness {
        if (fetchedAtMillis <= 0L) return DataFreshness.OFFLINE
        val safeObs = sanitizeObservedTimestamp(observedAtMillis, fetchedAtMillis)
        val fetchAge = (nowMillis - fetchedAtMillis).coerceAtLeast(0L)
        val obsAge = (nowMillis - safeObs).coerceAtLeast(0L)

        if (!isOnline) {
            return if (fetchAge > STALE_THRESHOLD_MS || obsAge > STALE_THRESHOLD_MS) {
                DataFreshness.STALE
            } else {
                DataFreshness.OFFLINE
            }
        }

        return when (rateType) {
            RateType.CACHED -> {
                if (fetchAge > STALE_THRESHOLD_MS || obsAge > STALE_THRESHOLD_MS) {
                    DataFreshness.STALE
                } else {
                    DataFreshness.CACHED
                }
            }
            RateType.REFERENCE -> {
                if (obsAge > STALE_THRESHOLD_MS) DataFreshness.STALE else DataFreshness.REFERENCE
            }
            RateType.INDICATIVE, RateType.EXECUTABLE -> when {
                fetchAge <= LIVE_MAX_FETCH_AGE_MS && obsAge <= LIVE_MAX_OBS_AGE_MS -> DataFreshness.LIVE
                fetchAge <= DELAYED_MAX_AGE_MS && obsAge <= STALE_THRESHOLD_MS -> DataFreshness.DELAYED
                fetchAge <= STALE_THRESHOLD_MS && obsAge <= STALE_THRESHOLD_MS -> DataFreshness.CACHED
                else -> DataFreshness.STALE
            }
        }
    }
}
