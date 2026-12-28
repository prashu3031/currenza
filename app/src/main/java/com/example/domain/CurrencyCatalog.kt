package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * ISO 4217 currency metadata for supported global FX currencies.
 */
data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String,
    val flag: String,
    val defaultDecimals: Int,
    val rateDecimals: Int,
    val region: String,
    val supportedByEcb: Boolean,
    val quickPresets: List<Double>,
    val approxUsdMinBound: Double,
    val approxUsdMaxBound: Double,
    val usdPeggedNote: String? = null,
)

/**
 * Normalized immutable FX pair (base -> quote, meaning 1 base = X quote).
 */
data class CurrencyPair(
    val base: String,
    val quote: String,
) {
    val baseCode: String = base.uppercase(Locale.US).trim()
    val quoteCode: String = quote.uppercase(Locale.US).trim()
    val key: String = "${baseCode}_${quoteCode}"
    val displayLabel: String = "$baseCode → $quoteCode"
    val slashLabel: String = "$baseCode/$quoteCode"
    val googleSlug: String = "$baseCode-$quoteCode"
    val compactSymbol: String = "$baseCode$quoteCode"

    val baseInfo: CurrencyInfo get() = CurrencyCatalog.require(baseCode)
    val quoteInfo: CurrencyInfo get() = CurrencyCatalog.require(quoteCode)

    fun inverted(): CurrencyPair = CurrencyPair(quoteCode, baseCode)

    val isSameCurrency: Boolean get() = baseCode == quoteCode

    companion object {
        fun fromKey(key: String?): CurrencyPair {
            if (key.isNullOrBlank()) return DEFAULT
            val parts = key.uppercase(Locale.US).split("_", "/", "-")
            if (parts.size == 2) {
                val b = CurrencyCatalog.find(parts[0])
                val q = CurrencyCatalog.find(parts[1])
                if (b != null && q != null && b.code != q.code) {
                    return CurrencyPair(b.code, q.code)
                }
            }
            return DEFAULT
        }

        val DEFAULT = CurrencyPair("USD", "INR")
    }
}

object CurrencyCatalog {
    val ALL: List<CurrencyInfo> = listOf(
        CurrencyInfo(
            code = "USD",
            name = "US Dollar",
            symbol = "$",
            flag = "🇺🇸",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "United States",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.99,
            approxUsdMaxBound = 1.01,
        ),
        CurrencyInfo(
            code = "INR",
            name = "Indian Rupee",
            symbol = "₹",
            flag = "🇮🇳",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "India",
            supportedByEcb = true,
            quickPresets = listOf(5000.0, 10000.0, 50000.0, 100000.0, 500000.0),
            approxUsdMinBound = 40.0,
            approxUsdMaxBound = 200.0,
        ),
        CurrencyInfo(
            code = "EUR",
            name = "Euro",
            symbol = "€",
            flag = "🇪🇺",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "Eurozone",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.4,
            approxUsdMaxBound = 2.0,
        ),
        CurrencyInfo(
            code = "GBP",
            name = "British Pound",
            symbol = "£",
            flag = "🇬🇧",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "United Kingdom",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.35,
            approxUsdMaxBound = 1.8,
        ),
        CurrencyInfo(
            code = "CAD",
            name = "Canadian Dollar",
            symbol = "C$",
            flag = "🇨🇦",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "Canada",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.7,
            approxUsdMaxBound = 2.5,
        ),
        CurrencyInfo(
            code = "AUD",
            name = "Australian Dollar",
            symbol = "A$",
            flag = "🇦🇺",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "Australia",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.7,
            approxUsdMaxBound = 2.8,
        ),
        CurrencyInfo(
            code = "AED",
            name = "UAE Dirham",
            symbol = "د.إ",
            flag = "🇦🇪",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "United Arab Emirates",
            supportedByEcb = false,
            quickPresets = listOf(500.0, 1000.0, 5000.0, 10000.0, 25000.0),
            approxUsdMinBound = 3.0,
            approxUsdMaxBound = 4.5,
            usdPeggedNote = "Pegged to USD at ~3.6725 AED; historical series unavailable from ECB.",
        ),
        CurrencyInfo(
            code = "SGD",
            name = "Singapore Dollar",
            symbol = "S$",
            flag = "🇸🇬",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "Singapore",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.8,
            approxUsdMaxBound = 2.2,
        ),
        CurrencyInfo(
            code = "JPY",
            name = "Japanese Yen",
            symbol = "¥",
            flag = "🇯🇵",
            defaultDecimals = 0,
            rateDecimals = 2,
            region = "Japan",
            supportedByEcb = true,
            quickPresets = listOf(10000.0, 50000.0, 100000.0, 250000.0, 500000.0),
            approxUsdMinBound = 60.0,
            approxUsdMaxBound = 280.0,
        ),
        CurrencyInfo(
            code = "CHF",
            name = "Swiss Franc",
            symbol = "CHF",
            flag = "🇨🇭",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "Switzerland",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.45,
            approxUsdMaxBound = 1.8,
        ),
        CurrencyInfo(
            code = "SAR",
            name = "Saudi Riyal",
            symbol = "﷼",
            flag = "🇸🇦",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "Saudi Arabia",
            supportedByEcb = false,
            quickPresets = listOf(500.0, 1000.0, 5000.0, 10000.0, 25000.0),
            approxUsdMinBound = 3.0,
            approxUsdMaxBound = 4.6,
            usdPeggedNote = "Pegged to USD at ~3.75 SAR; historical series unavailable from ECB.",
        ),
        CurrencyInfo(
            code = "NZD",
            name = "New Zealand Dollar",
            symbol = "NZ$",
            flag = "🇳🇿",
            defaultDecimals = 2,
            rateDecimals = 4,
            region = "New Zealand",
            supportedByEcb = true,
            quickPresets = listOf(100.0, 500.0, 1000.0, 2500.0, 5000.0),
            approxUsdMinBound = 0.8,
            approxUsdMaxBound = 3.0,
        ),
    )

    private val byCode: Map<String, CurrencyInfo> = ALL.associateBy { it.code }

    val SUPPORTED_CODES: Set<String> = byCode.keys

    val ECB_SYMBOLS_CSV: String = ALL
        .filter { it.supportedByEcb && it.code != "USD" }
        .joinToString(",") { it.code }

    val DEFAULT_FAVORITES: List<String> = listOf(
        "USD_INR",
        "EUR_USD",
        "GBP_INR",
        "AED_INR",
        "USD_JPY",
    )

    fun find(code: String?): CurrencyInfo? = code?.uppercase(Locale.US)?.trim()?.let { byCode[it] }

    fun require(code: String): CurrencyInfo = find(code)
        ?: error("Unsupported ISO 4217 currency code: $code")

    fun isSupported(code: String?): Boolean = find(code) != null

    fun isValidPair(base: String?, quote: String?): Boolean {
        val b = find(base) ?: return false
        val q = find(quote) ?: return false
        return b.code != q.code
    }

    /**
     * Checks whether a quoted FX rate for `pair` is within plausible mathematical bounds
     * derived from each currency's USD bounds (prevents HTML scraping glitches).
     */
    fun isPlausibleRate(pair: CurrencyPair, rate: Double): Boolean {
        if (!rate.isFinite() || rate <= 0.0) return false
        if (pair.isSameCurrency) return rate in 0.999..1.001
        val minBound = (pair.quoteInfo.approxUsdMinBound / pair.baseInfo.approxUsdMaxBound) * 0.65
        val maxBound = (pair.quoteInfo.approxUsdMaxBound / pair.baseInfo.approxUsdMinBound) * 1.35
        return rate in minBound..maxBound
    }

    /**
     * Computes appropriate decimal precision for displaying an exchange rate of `pair`.
     */
    fun recommendedRateDecimals(pair: CurrencyPair, rate: Double = 0.0): Int {
        return when {
            pair.quoteCode == "JPY" -> 2
            rate > 0.0 && rate < 0.05 -> 5
            rate > 0.0 && rate < 1.0 -> 4
            rate >= 100.0 -> 2
            else -> pair.quoteInfo.rateDecimals
        }
    }

    /**
     * Formats a currency amount using the selected locale and optional precision override.
     */
    fun formatAmount(
        amount: Double,
        currencyCode: String,
        decimalsOverride: Int? = null,
        locale: Locale = defaultLocaleFor(currencyCode),
        includeSymbol: Boolean = true,
    ): String {
        val info = find(currencyCode)
        val safeDecimals = (decimalsOverride ?: info?.defaultDecimals ?: 2).coerceIn(0, 6)
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = safeDecimals
            maximumFractionDigits = safeDecimals
            isGroupingUsed = true
        }
        val rounded = BigDecimal.valueOf(safeAmount)
            .setScale(safeDecimals, RoundingMode.HALF_UP)
            .toDouble()
        val numberStr = formatter.format(rounded)
        return if (includeSymbol && info != null) "${info.symbol}$numberStr" else numberStr
    }

    /**
     * Formats an exchange rate for display, respecting JPY/small-rate conventions or user precision.
     */
    fun formatRate(
        rate: Double,
        pair: CurrencyPair,
        precisionOverride: Int? = null,
        locale: Locale = Locale.US,
        includeSymbol: Boolean = true,
    ): String {
        val decimals = (precisionOverride ?: recommendedRateDecimals(pair, rate)).coerceIn(0, 6)
        if (!rate.isFinite() || rate <= 0.0) {
            val prefix = if (includeSymbol) "${pair.quoteInfo.symbol}" else ""
            val zeros = if (decimals > 0) "." + "-".repeat(decimals) else ""
            return "$prefix--$zeros"
        }
        val formatted = formatAmount(
            amount = rate,
            currencyCode = pair.quoteCode,
            decimalsOverride = decimals,
            locale = locale,
            includeSymbol = includeSymbol,
        )
        return formatted
    }

    /**
     * Formats a signed currency delta (e.g., "+₹0.14" or "-$0.0021").
     */
    fun formatSignedDelta(
        delta: Double,
        quoteCode: String,
        decimals: Int? = null,
        locale: Locale = Locale.US,
    ): String {
        if (!delta.isFinite()) return "--"
        val info = find(quoteCode)
        val resolvedDecimals = (decimals ?: if (quoteCode == "JPY") 2 else if (kotlin.math.abs(delta) < 0.05) 4 else 2)
            .coerceIn(0, 6)
        val sign = if (delta >= 0.0) "+" else "-"
        val absText = formatAmount(
            amount = kotlin.math.abs(delta),
            currencyCode = quoteCode,
            decimalsOverride = resolvedDecimals,
            locale = locale,
            includeSymbol = info != null,
        )
        return "$sign$absText"
    }

    fun formatSignedPercent(percent: Double): String {
        if (!percent.isFinite()) return "--%"
        val sign = if (percent >= 0.0) "+" else "-"
        return "$sign${String.format(Locale.US, "%.2f", kotlin.math.abs(percent))}%"
    }

    fun defaultLocaleFor(currencyCode: String): Locale = when (currencyCode.uppercase(Locale.US)) {
        "INR" -> Locale("en", "IN")
        "GBP" -> Locale.UK
        "EUR" -> Locale.GERMANY
        "CAD" -> Locale.CANADA
        "JPY" -> Locale.JAPAN
        "CHF" -> Locale("de", "CH")
        "AUD" -> Locale("en", "AU")
        "NZD" -> Locale("en", "NZ")
        "SGD" -> Locale("en", "SG")
        else -> Locale.US
    }

    fun search(query: String): List<CurrencyInfo> {
        val trimmed = query.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) return ALL
        return ALL.filter {
            it.code.lowercase(Locale.US).contains(trimmed) ||
                it.name.lowercase(Locale.US).contains(trimmed) ||
                it.region.lowercase(Locale.US).contains(trimmed) ||
                it.symbol.lowercase(Locale.US).contains(trimmed)
        }
    }

    fun parseLocaleTag(tag: String?): Locale {
        if (tag.isNullOrBlank() || tag == "SYSTEM") return Locale.getDefault()
        return Locale.forLanguageTag(tag)
    }

    val SUPPORTED_LOCALE_OPTIONS: List<Pair<String, String>> = listOf(
        "SYSTEM" to "System Default",
        "en-US" to "English (US) · 1,234.56",
        "en-IN" to "English (India) · 1,23,456.78",
        "en-GB" to "English (UK) · 1,234.56",
        "de-DE" to "Deutsch (EU) · 1.234,56",
        "ja-JP" to "日本語 (JP) · 1,235",
    )
}
