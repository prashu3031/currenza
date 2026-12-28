package com.example.data.remote

import android.util.Log
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.RateType
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import okhttp3.CacheControl
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class LiveSpotQuote(
    val rate: Double,
    val previousClose: Double? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val observedAtMillis: Long = timestampMillis,
    val fetchedAtMillis: Long = System.currentTimeMillis(),
    val source: String,
    val rateType: RateType = RateType.INDICATIVE,
)

private class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, List<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        store[url.host] = cookies
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return store[url.host].orEmpty()
    }
}

// --- 1. Google Finance & Google Search Live Mid-Market Spot (Any Pair) ---

class GoogleFinanceSpotFetcher(
    private val client: OkHttpClient,
) {
    fun fetchPairSpot(pair: CurrencyPair): LiveSpotQuote? {
        if (pair.isSameCurrency) return null

        // 1A: Direct Google Finance quote page for the selected pair
        fetchUrl("https://www.google.com/finance/quote/${pair.googleSlug}?hl=en")?.let { html ->
            parseHtml(html, pair)?.let { quote ->
                Log.d("RupeePulseFX", "Google Finance HTTP ${pair.slashLabel}: ${quote.rate} (prev=${quote.previousClose})")
                return quote
            }
        }

        // 1B: Direct Google Search Morningstar currency converter card
        val query = "1+${pair.baseCode.lowercase(Locale.US)}+to+${pair.quoteCode.lowercase(Locale.US)}"
        fetchUrl("https://www.google.com/search?q=$query&hl=en")?.let { html ->
            parseGoogleSearchHtml(html, pair)?.let { quote ->
                Log.d("RupeePulseFX", "Google Search HTTP ${pair.slashLabel}: ${quote.rate}")
                return quote
            }
        }

        return null
    }

    fun fetchUsdInrSpot(): LiveSpotQuote? = fetchPairSpot(CurrencyPair.DEFAULT)

    private fun fetchUrl(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Sec-Fetch-Dest", "document")
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Site", "none")
            .header("Upgrade-Insecure-Requests", "1")
            .header("Cookie", "SOCS=CAESHAgBEhJnd3NfMjAyNDAxMDEtMF9SQzIaAmVuIAEaBgiA_LyaBg")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w("RupeePulseFX", "Google HTTP ${response.code} for $url")
                    return@use null
                }
                response.body?.string()
            }
        }.getOrNull()
    }

    companion object {
        private val HERO_CLASS_PRICE_REGEX = Regex(
            pattern = """class="[^"]*YMlKec[^"]*fxKbKc[^"]*"[^>]*>\s*[^\d<]{0,6}\s*([0-9,]+(?:\.[0-9]{1,6})?)\s*<""",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val META_PRICE_REGEX = Regex(
            pattern = """<meta[^>]+itemprop="price"[^>]+content="([0-9,]+(?:\.[0-9]{1,6})?)"""",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val PREV_CLOSE_ATTR_REGEX = Regex(
            pattern = """data-previous-close="([0-9,]+(?:\.[0-9]+)?)"""",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val PREV_CLOSE_CLASS_REGEX = Regex(
            pattern = """Previous close.*?class="P6K39c"[^>]*>\s*[^\d<]{0,6}\s*([0-9,]+(?:\.[0-9]{1,6})?)\s*<""",
            options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        private val QUOTE_TIMESTAMP_REGEX = Regex(
            pattern = """data-last-normal-market-timestamp="([0-9]{10,13})"""",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val SEARCH_EXCHANGE_RATE_ATTR_REGEX = Regex(
            pattern = """data-exchange-rate="([0-9,]+(?:\.[0-9]{1,6})?)"""",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val SEARCH_CONVERTER_SPAN_REGEX = Regex(
            pattern = """class="[^"]*DFlfde[^"]*SwHCTb[^"]*"[^>]*data-value="([0-9,]+(?:\.[0-9]{1,6})?)"""",
            options = setOf(RegexOption.IGNORE_CASE),
        )

        private fun cleanDouble(raw: String?): Double? =
            raw?.replace(",", "")?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }

        fun parseHtml(
            html: String,
            pair: CurrencyPair = CurrencyPair.DEFAULT,
        ): LiveSpotQuote? {
            val base = Regex.escape(pair.baseCode)
            val quote = Regex.escape(pair.quoteCode)

            val pairRegex = Regex(
                """data-source="$base"[^>]{0,1600}data-target="$quote"[^>]{0,1600}data-last-price="([0-9,]+(?:\.[0-9]+)?)"""",
                setOf(RegexOption.IGNORE_CASE),
            )
            val reversePairRegex = Regex(
                """data-last-price="([0-9,]+(?:\.[0-9]+)?)"[^>]{0,1600}data-source="$base"[^>]{0,500}data-target="$quote"""",
                setOf(RegexOption.IGNORE_CASE),
            )
            val initDataRegex = Regex(
                """"$base"\s*,\s*"$quote"[\s\S]{0,450}?\[\s*([0-9]+\.[0-9]{1,6})\s*,\s*(-?[0-9]+(?:\.[0-9]+)?)\s*,\s*(-?[0-9]+(?:\.[0-9]+)?)""",
                setOf(RegexOption.IGNORE_CASE),
            )

            var initDataPrevClose: Double? = null
            val matchedRate = cleanDouble(pairRegex.find(html)?.groupValues?.getOrNull(1))
                ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: cleanDouble(reversePairRegex.find(html)?.groupValues?.getOrNull(1))
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: cleanDouble(HERO_CLASS_PRICE_REGEX.find(html)?.groupValues?.getOrNull(1))
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: initDataRegex.find(html)?.let { m ->
                    val rateVal = cleanDouble(m.groupValues.getOrNull(1))
                        ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                    val deltaVal = cleanDouble(m.groupValues.getOrNull(2))
                    if (rateVal != null && deltaVal != null && abs(deltaVal) < rateVal * 0.25) {
                        initDataPrevClose = (rateVal - deltaVal).takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                    }
                    rateVal
                }
                ?: cleanDouble(META_PRICE_REGEX.find(html)?.groupValues?.getOrNull(1))
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: return null

            val prevClose = cleanDouble(PREV_CLOSE_ATTR_REGEX.find(html)?.groupValues?.getOrNull(1))
                ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: cleanDouble(PREV_CLOSE_CLASS_REGEX.find(html)?.groupValues?.getOrNull(1))
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: initDataPrevClose

            val tsRaw = QUOTE_TIMESTAMP_REGEX.find(html)?.groupValues?.getOrNull(1)?.toLongOrNull()
            val now = System.currentTimeMillis()
            val observedAt = when {
                tsRaw == null || tsRaw <= 0L -> now
                tsRaw < 10_000_000_000L -> tsRaw * 1000L
                else -> tsRaw
            }

            return LiveSpotQuote(
                rate = matchedRate,
                previousClose = prevClose,
                timestampMillis = observedAt,
                observedAtMillis = observedAt,
                fetchedAtMillis = now,
                source = "Google Finance Live",
                rateType = RateType.INDICATIVE,
            )
        }

        fun parseGoogleSearchHtml(
            html: String,
            pair: CurrencyPair = CurrencyPair.DEFAULT,
        ): LiveSpotQuote? {
            val quoteNameRegex = Regex(
                """([0-9,]+(?:\.[0-9]{1,6})?)\s+${Regex.escape(pair.quoteInfo.name)}""",
                setOf(RegexOption.IGNORE_CASE),
            )
            val rate = cleanDouble(SEARCH_EXCHANGE_RATE_ATTR_REGEX.find(html)?.groupValues?.getOrNull(1))
                ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: cleanDouble(SEARCH_CONVERTER_SPAN_REGEX.find(html)?.groupValues?.getOrNull(1))
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: cleanDouble(quoteNameRegex.find(html)?.groupValues?.getOrNull(1))
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: return null

            val now = System.currentTimeMillis()
            return LiveSpotQuote(
                rate = rate,
                previousClose = null,
                timestampMillis = now,
                observedAtMillis = now,
                fetchedAtMillis = now,
                source = "Google Finance Live",
                rateType = RateType.INDICATIVE,
            )
        }
    }
}

// --- 2. CNBC / Refinitiv Institutional FX Spot API (Any Pair) ---

class CnbcRefinitivSpotFetcher(
    private val client: OkHttpClient,
) {
    fun fetchPairSpot(pair: CurrencyPair): LiveSpotQuote? {
        val symbol = when {
            pair.baseCode == "USD" -> "${pair.quoteCode}="
            pair.quoteCode == "USD" -> "${pair.baseCode}="
            else -> "${pair.compactSymbol}="
        }
        val invertResult = pair.quoteCode == "USD" && pair.baseCode != "USD"
        // For pairs where CNBC convention quotes quote-per-USD (e.g. INR=, JPY=, CAD=), invert if needed.
        val url =
            "https://quote.cnbc.com/quote-html-webservice/restQuote/symbolType/symbol" +
                "?symbols=$symbol&requestMethod=itv&noform=1&partnerId=2&fund=1&exthrs=1&output=json&events=1"
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Accept", "application/json")
            .header("Referer", "https://www.cnbc.com/quotes/$symbol")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val parsed = parseJson(body, pair, invertResult)
                parsed
            }
        }.getOrNull()
    }

    fun fetchUsdInrSpot(): LiveSpotQuote? = fetchPairSpot(CurrencyPair.DEFAULT)

    companion object {
        fun parseJson(
            jsonBody: String,
            pair: CurrencyPair = CurrencyPair.DEFAULT,
            invert: Boolean = false,
        ): LiveSpotQuote? {
            return runCatching {
                @Suppress("UNCHECKED_CAST")
                val root = FxNetworkModule.moshi.adapter(Map::class.java).fromJson(jsonBody) as? Map<String, Any?>
                    ?: return null
                @Suppress("UNCHECKED_CAST")
                val resultObj = root["FormattedQuoteResult"] as? Map<String, Any?> ?: return null
                val rawQuote = resultObj["FormattedQuote"] ?: return null
                @Suppress("UNCHECKED_CAST")
                val quoteObj: Map<String, Any?> = when (rawQuote) {
                    is List<*> -> rawQuote.firstOrNull() as? Map<String, Any?>
                    is Map<*, *> -> rawQuote as? Map<String, Any?>
                    else -> null
                } ?: return null

                val rawLast = parseNumeric(quoteObj["last"]?.toString())?.takeIf { it > 0.0 } ?: return null
                val last = if (invert) (1.0 / rawLast) else rawLast
                if (!CurrencyCatalog.isPlausibleRate(pair, last)) return null

                val rawPrev = parseNumeric(quoteObj["previous_day_closing"]?.toString())?.takeIf { it > 0.0 }
                    ?: parseNumeric(quoteObj["change"]?.toString())?.let { chg -> (rawLast - chg).takeIf { it > 0.0 } }
                    ?: parseNumeric(quoteObj["open"]?.toString())?.takeIf { it > 0.0 }

                val prevClose = rawPrev
                    ?.let { if (invert) (1.0 / it) else it }
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }

                val now = System.currentTimeMillis()
                val tsMillis = quoteObj["last_time_msec"]
                    ?.toString()
                    ?.trim()
                    ?.toLongOrNull()
                    ?.takeIf { it > 1_600_000_000_000L }
                    ?: now

                LiveSpotQuote(
                    rate = last,
                    previousClose = prevClose,
                    timestampMillis = tsMillis,
                    observedAtMillis = tsMillis,
                    fetchedAtMillis = now,
                    source = "Refinitiv FX Live",
                    rateType = RateType.INDICATIVE,
                )
            }.getOrNull()
        }

        private fun parseNumeric(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.trim().replace(",", "").replace("+", "")
            return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
        }
    }
}

// --- 3. Stooq Live FX Quote CSV Fetcher (Any Pair) ---

class StooqSpotFetcher(
    private val client: OkHttpClient,
) {
    fun fetchPairSpot(pair: CurrencyPair): LiveSpotQuote? {
        val ticker = pair.compactSymbol.lowercase(Locale.US)
        val url = "https://stooq.com/q/l/?s=$ticker&f=sd2t2ohlc&e=csv"
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                parseCsv(body, pair)
            }
        }.getOrNull()
    }

    fun fetchUsdInrSpot(): LiveSpotQuote? = fetchPairSpot(CurrencyPair.DEFAULT)

    companion object {
        fun parseCsv(
            csvBody: String,
            pair: CurrencyPair = CurrencyPair.DEFAULT,
        ): LiveSpotQuote? {
            val line = csvBody.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.startsWith(pair.compactSymbol, ignoreCase = true) }
                ?: return null
            val parts = line.split(",")
            if (parts.size < 7) return null
            val open = parts[3].toDoubleOrNull()?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
            val close = parts[6].toDoubleOrNull()?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                ?: return null
            val now = System.currentTimeMillis()
            return LiveSpotQuote(
                rate = close,
                previousClose = open,
                timestampMillis = now,
                observedAtMillis = now,
                fetchedAtMillis = now,
                source = "Stooq FX Live",
                rateType = RateType.INDICATIVE,
            )
        }
    }
}

// --- 4. TradingView 1-Minute Global FX Scanner (Any Pair) ---

data class TradingViewScanRequest(
    val symbols: TradingViewSymbols = TradingViewSymbols(),
    val columns: List<String> = listOf("close|1", "close", "open", "high", "low", "change", "change_abs"),
) {
    companion object {
        fun forPair(pair: CurrencyPair): TradingViewScanRequest {
            val sym = pair.compactSymbol
            return TradingViewScanRequest(
                symbols = TradingViewSymbols(
                    tickers = listOf(
                        "OANDA:$sym",
                        "FOREXCOM:$sym",
                        "PEPPERSTONE:$sym",
                        "SAXO:$sym",
                        "FX:$sym",
                        "FX_IDC:$sym",
                    )
                )
            )
        }
    }
}

data class TradingViewSymbols(
    val tickers: List<String> = listOf(
        "OANDA:USDINR",
        "FOREXCOM:USDINR",
        "PEPPERSTONE:USDINR",
        "SAXO:USDINR",
        "FX:USDINR",
        "FX_IDC:USDINR",
    ),
    val query: TradingViewQuery = TradingViewQuery(),
)

data class TradingViewQuery(
    val types: List<String> = emptyList(),
)

data class TradingViewScanResponse(
    val totalCount: Int? = null,
    val data: List<TradingViewSymbolRow>? = null,
)

data class TradingViewSymbolRow(
    val s: String? = null,
    val d: List<Double?>? = null,
)

interface TradingViewForexApiService {
    @Headers(
        "Accept: application/json",
        "Content-Type: application/json",
        "Origin: https://www.tradingview.com",
        "Referer: https://www.tradingview.com/",
    )
    @POST("forex/scan")
    suspend fun scanPair(
        @Body body: TradingViewScanRequest,
    ): TradingViewScanResponse
}

object TradingViewQuoteParser {
    fun parseBestQuote(
        response: TradingViewScanResponse,
        pair: CurrencyPair = CurrencyPair.DEFAULT,
    ): LiveSpotQuote? {
        val rows = response.data.orEmpty()
        val now = System.currentTimeMillis()
        for (row in rows) {
            val cols = row.d.orEmpty()
            val isSevenColumn = cols.size >= 7
            val livePrice = if (isSevenColumn) {
                cols.getOrNull(0)?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                    ?: cols.getOrNull(1)?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
            } else {
                cols.getOrNull(0)?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
            } ?: continue

            val openIndex = if (isSevenColumn) 2 else 1
            val changeAbsIndex = if (isSevenColumn) 6 else 5
            val open = cols.getOrNull(openIndex)?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
            val changeAbs = cols.getOrNull(changeAbsIndex)?.takeIf { it.isFinite() && abs(it) < livePrice * 0.25 }
            val prevClose = when {
                changeAbs != null -> (livePrice - changeAbs).takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                open != null -> open
                else -> null
            }
            val providerLabel = when {
                row.s?.startsWith("OANDA") == true -> "OANDA FX Live"
                row.s?.startsWith("FOREXCOM") == true -> "Forex.com Live"
                row.s?.startsWith("PEPPERSTONE") == true -> "Pepperstone Live"
                row.s?.startsWith("SAXO") == true -> "Saxo FX Live"
                row.s?.startsWith("FX_IDC") == true -> "IDC FX Spot"
                else -> "Live FX Spot"
            }
            return LiveSpotQuote(
                rate = livePrice,
                previousClose = prevClose,
                timestampMillis = now,
                observedAtMillis = now,
                fetchedAtMillis = now,
                source = providerLabel,
                rateType = RateType.INDICATIVE,
            )
        }
        return null
    }
}

// --- 5. Frankfurter v1 API (ECB Official Daily Reference & Full 1Y Multi-Currency Matrix) ---

data class FrankfurterLatestResponse(
    val amount: Double = 1.0,
    val base: String = "USD",
    val date: String = "",
    val rates: Map<String, Double> = emptyMap(),
)

data class FrankfurterHistoryResponse(
    val amount: Double = 1.0,
    val base: String = "USD",
    @Json(name = "start_date") val startDate: String = "",
    @Json(name = "end_date") val endDate: String = "",
    val rates: Map<String, Map<String, Double>> = emptyMap(),
)

interface FrankfurterApiService {
    @GET("v1/latest")
    suspend fun getLatest(
        @Query("base") base: String = "USD",
        @Query("symbols") symbols: String = CurrencyCatalog.ECB_SYMBOLS_CSV,
    ): FrankfurterLatestResponse

    @GET("v1/{dateRange}")
    suspend fun getTimeSeries(
        @Path(value = "dateRange", encoded = true) dateRange: String,
        @Query("base") base: String = "USD",
        @Query("symbols") symbols: String = CurrencyCatalog.ECB_SYMBOLS_CSV,
    ): FrankfurterHistoryResponse
}

// --- 6. Open ER-API (Daily Reference covering ALL 12 currencies including AED & SAR) ---

data class OpenErLatestResponse(
    val result: String = "",
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long = 0L,
    @Json(name = "base_code") val baseCode: String = "USD",
    val rates: Map<String, Double> = emptyMap(),
)

interface OpenErApiService {
    @GET("v6/latest/USD")
    suspend fun getLatestUsd(): OpenErLatestResponse
}

object FxNetworkModule {
    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cache(null)
            .cookieJar(InMemoryCookieJar())
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
                    )
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val googleFinanceFetcher: GoogleFinanceSpotFetcher by lazy {
        GoogleFinanceSpotFetcher(okHttpClient)
    }

    val cnbcRefinitivFetcher: CnbcRefinitivSpotFetcher by lazy {
        CnbcRefinitivSpotFetcher(okHttpClient)
    }

    val stooqSpotFetcher: StooqSpotFetcher by lazy {
        StooqSpotFetcher(okHttpClient)
    }

    val tradingViewApi: TradingViewForexApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://scanner.tradingview.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TradingViewForexApiService::class.java)
    }

    val frankfurterApi: FrankfurterApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.frankfurter.dev/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FrankfurterApiService::class.java)
    }

    val openErApi: OpenErApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenErApiService::class.java)
    }
}
