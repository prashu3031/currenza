package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.RateType
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Headless Android Chromium WebView extractor for live Google Finance exchange rates for ANY supported pair.
 * Loads https://www.google.com/finance/quote/{BASE}-{QUOTE}?hl=en first (and falls back to Google Search's
 * Morningstar currency converter widget if needed), reading the exact rendered Google rate.
 */
class GoogleFinanceWebViewFetcher(
    private val appContext: Context,
) {
    private val fetchMutex = Mutex()

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetchPairSpot(pair: CurrencyPair): LiveSpotQuote? = fetchMutex.withLock {
        if (pair.isSameCurrency) return@withLock null
        withTimeoutOrNull(13_000L) {
            withContext(Dispatchers.Main.immediate) {
                var webView: WebView? = null
                try {
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setCookie(
                        "https://www.google.com",
                        "SOCS=CAESHAgBEhJnd3NfMjAyNDAxMDEtMF9SQzIaAmVuIAEaBgiA_LyaBg; path=/; domain=.google.com",
                    )

                    val view = WebView(appContext.applicationContext).also { webView = it }
                    view.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        userAgentString =
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }
                    cookieManager.setAcceptThirdPartyCookies(view, true)

                    val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
                    val heightSpec = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
                    view.measure(widthSpec, heightSpec)
                    view.layout(0, 0, 1080, 1920)
                    view.onResume()
                    view.resumeTimers()

                    var pageLoaded = false
                    var fatalError = false

                    view.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(v: WebView?, url: String?) {
                            pageLoaded = true
                            if (url != null && url.contains("consent.google", ignoreCase = true)) {
                                v?.evaluateJavascript(CONSENT_ACCEPT_JS, null)
                            }
                        }

                        override fun onReceivedError(
                            v: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                fatalError = true
                            }
                        }
                    }

                    val financeUrl = "https://www.google.com/finance/quote/${pair.googleSlug}?hl=en"
                    val financeJs = buildGoogleFinanceJs(pair)
                    view.loadUrl(financeUrl)
                    repeat(16) { attempt ->
                        delay(if (attempt == 0) 900L else 400L)
                        if (fatalError) return@repeat

                        val rawJson = evaluateJsSuspend(view, financeJs)
                        val parsed = parseJsResult(rawJson, pair)
                        if (parsed != null) {
                            Log.d("RupeePulseFX", "Google Finance WebView ${pair.slashLabel}: ${parsed.rate}")
                            return@withContext parsed
                        }
                        if (pageLoaded && attempt in 3..5) {
                            view.evaluateJavascript(CONSENT_ACCEPT_JS, null)
                        }
                    }

                    // Fallback to Google Search currency converter widget
                    fatalError = false
                    pageLoaded = false
                    val searchUrl = "https://www.google.com/search?q=1+${pair.baseCode.lowercase(Locale.US)}+to+${pair.quoteCode.lowercase(Locale.US)}&hl=en"
                    view.loadUrl(searchUrl)
                    repeat(10) { attempt ->
                        delay(if (attempt == 0) 900L else 400L)
                        if (fatalError) return@repeat

                        val rawJson = evaluateJsSuspend(view, EXTRACT_GOOGLE_SEARCH_JS)
                        val parsed = parseJsResult(rawJson, pair)
                        if (parsed != null) {
                            Log.d("RupeePulseFX", "Google Search WebView ${pair.slashLabel}: ${parsed.rate}")
                            return@withContext parsed
                        }
                        if (pageLoaded && attempt == 3) {
                            view.evaluateJavascript(CONSENT_ACCEPT_JS, null)
                        }
                    }
                    null
                } catch (e: Throwable) {
                    Log.w("RupeePulseFX", "Google WebView fetch failed for ${pair.slashLabel}: ${e.message}")
                    null
                } finally {
                    runCatching {
                        webView?.stopLoading()
                        webView?.loadUrl("about:blank")
                        webView?.destroy()
                    }
                }
            }
        }
    }

    /** Backwards-compatible USD/INR convenience wrapper. */
    suspend fun fetchUsdInrSpot(): LiveSpotQuote? = fetchPairSpot(CurrencyPair.DEFAULT)

    private suspend fun evaluateJsSuspend(webView: WebView, script: String): String? =
        suspendCancellableCoroutine { cont ->
            webView.evaluateJavascript(script) { value ->
                if (cont.isActive) cont.resume(value)
            }
        }

    companion object {
        private val CONSENT_ACCEPT_JS = """
            (function() {
              try {
                var btns = document.querySelectorAll('button, input[type="submit"]');
                for (var i = 0; i < btns.length; i++) {
                  var txt = (btns[i].innerText || btns[i].value || '').toLowerCase();
                  if (txt.indexOf('accept all') >= 0 || txt.indexOf('i agree') >= 0) {
                    btns[i].click();
                    return 'clicked';
                  }
                }
              } catch (e) {}
              return '';
            })();
        """.trimIndent()

        private fun buildGoogleFinanceJs(pair: CurrencyPair): String {
            val base = pair.baseCode
            val quote = pair.quoteCode
            return """
                (function() {
                  try {
                    var price = '';
                    var prev = '';
                    var ts = '';
                    var pairEl = document.querySelector('[data-source="$base"][data-target="$quote"]');
                    if (pairEl) {
                      price = pairEl.getAttribute('data-last-price') || '';
                      prev = pairEl.getAttribute('data-previous-close') || '';
                      ts = pairEl.getAttribute('data-last-normal-market-timestamp') || '';
                    }
                    if (!price) {
                      var hero = document.querySelector('div.YMlKec.fxKbKc');
                      if (hero) price = (hero.innerText || hero.textContent || '').trim();
                    }
                    if (!price) {
                      var meta = document.querySelector('meta[itemprop="price"]');
                      if (meta) price = meta.getAttribute('content') || '';
                    }
                    if (!prev) {
                      var rows = document.querySelectorAll('.gyFHrc');
                      for (var j = 0; j < rows.length; j++) {
                        if ((rows[j].innerText || '').toLowerCase().indexOf('previous close') >= 0) {
                          var valEl = rows[j].querySelector('.P6K39c');
                          if (valEl) {
                            prev = (valEl.innerText || '').trim();
                            break;
                          }
                        }
                      }
                    }
                    return JSON.stringify({ price: price, prev: prev, ts: ts });
                  } catch (e) {
                    return '';
                  }
                })();
            """.trimIndent()
        }

        private val EXTRACT_GOOGLE_SEARCH_JS = """
            (function() {
              try {
                var price = '';
                var rateNode = document.querySelector('[data-exchange-rate]');
                if (rateNode) {
                  price = rateNode.getAttribute('data-exchange-rate') || '';
                }
                if (!price) {
                  var span = document.querySelector('span.DFlfde.SwHCTb');
                  if (span) {
                    price = span.getAttribute('data-value') || (span.innerText || '').trim();
                  }
                }
                return JSON.stringify({ price: price, prev: '', ts: '' });
              } catch (e) {
                return '';
              }
            })();
        """.trimIndent()

        fun parseJsResult(
            rawJsReturn: String?,
            pair: CurrencyPair = CurrencyPair.DEFAULT,
        ): LiveSpotQuote? {
            if (rawJsReturn.isNullOrBlank() || rawJsReturn == "null" || rawJsReturn == "\"\"") {
                return null
            }
            return runCatching {
                val unwrapped = if (rawJsReturn.startsWith("\"") && rawJsReturn.endsWith("\"")) {
                    FxNetworkModule.moshi.adapter(String::class.java).fromJson(rawJsReturn)
                } else {
                    rawJsReturn
                } ?: return null

                @Suppress("UNCHECKED_CAST")
                val map = FxNetworkModule.moshi.adapter(Map::class.java).fromJson(unwrapped) as? Map<String, Any?>
                    ?: return null

                val price = cleanNumber(map["price"]?.toString())
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                    ?: return null
                val prev = cleanNumber(map["prev"]?.toString())
                    ?.takeIf { CurrencyCatalog.isPlausibleRate(pair, it) }
                val tsRaw = map["ts"]?.toString()?.trim()?.toLongOrNull()
                val now = System.currentTimeMillis()
                val observedAt = when {
                    tsRaw == null || tsRaw <= 0L -> now
                    tsRaw < 10_000_000_000L -> tsRaw * 1000L
                    else -> tsRaw
                }

                LiveSpotQuote(
                    rate = price,
                    previousClose = prev,
                    timestampMillis = observedAt,
                    observedAtMillis = observedAt,
                    fetchedAtMillis = now,
                    source = "Google Finance Live",
                    rateType = RateType.INDICATIVE,
                )
            }.getOrNull()
        }

        private fun cleanNumber(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.replace(",", "").replace(Regex("[^0-9.]"), "")
            return cleaned.toDoubleOrNull()
        }
    }
}
