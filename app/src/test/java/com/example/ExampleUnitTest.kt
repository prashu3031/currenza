package com.example

import com.example.data.local.AppThemePreset
import com.example.data.local.AppearanceMode
import com.example.data.local.PairHistoricalRateEntity
import com.example.data.local.ThemeFamily
import com.example.data.local.WidgetStyle
import com.example.data.remote.CnbcRefinitivSpotFetcher
import com.example.data.remote.GoogleFinanceSpotFetcher
import com.example.data.remote.GoogleFinanceWebViewFetcher
import com.example.data.remote.StooqSpotFetcher
import com.example.data.remote.TradingViewQuoteParser
import com.example.data.remote.TradingViewScanResponse
import com.example.data.remote.TradingViewSymbolRow
import com.example.domain.CrossRateEngine
import com.example.domain.CrossRateLeg
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.DataFreshness
import com.example.domain.FxAnalytics
import com.example.domain.HistoryAggregation
import com.example.domain.RateType
import com.example.domain.RemittanceCalculator
import com.example.ui.theme.SurfaceRenderMode
import com.example.ui.theme.buildThemeTokens
import com.example.ui.theme.resolveEffectiveDark
import com.example.ui.theme.wcagContrastRatio
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun catalog_supportsAllTwelveIsoCurrencies() {
        val expected = setOf("USD", "INR", "EUR", "GBP", "CAD", "AUD", "AED", "SGD", "JPY", "CHF", "SAR", "NZD")
        assertEquals(expected, CurrencyCatalog.SUPPORTED_CODES)
        assertEquals(12, CurrencyCatalog.ALL.size)
        assertTrue(CurrencyCatalog.search("yen").any { it.code == "JPY" })
        assertTrue(CurrencyCatalog.search("dirham").any { it.code == "AED" })
        assertFalse(CurrencyCatalog.isValidPair("USD", "USD"))
        assertTrue(CurrencyCatalog.isValidPair("EUR", "INR"))
    }

    @Test
    fun catalog_formatsDecimalsAndLocalesProperly() {
        val jpyFormatted = CurrencyCatalog.formatAmount(12345.67, "JPY", locale = Locale.US)
        assertEquals("¥12,346", jpyFormatted)

        val usdInr = CurrencyPair("USD", "INR")
        val smallPair = CurrencyPair("INR", "GBP")
        assertEquals(2, CurrencyCatalog.recommendedRateDecimals(CurrencyPair("USD", "JPY"), 152.34))
        assertEquals(5, CurrencyCatalog.recommendedRateDecimals(smallPair, 0.0085))
        assertEquals("₹92.4000", CurrencyCatalog.formatRate(92.4, usdInr, locale = Locale.US))
        assertEquals("₹92.40", CurrencyCatalog.formatRate(92.4, usdInr, precisionOverride = 2, locale = Locale.US))
    }

    @Test
    fun crossRateEngine_computesDirectInverseAndTriangularRates() {
        val usdMatrix = mapOf(
            "INR" to 85.0,
            "EUR" to 0.85,
            "GBP" to 0.80,
            "JPY" to 150.0,
        )
        val eurInr = CrossRateEngine.computeCrossRate(CurrencyPair("EUR", "INR"), usdMatrix)
        assertNotNull(eurInr)
        assertTrue(eurInr!!.isCrossRate)
        assertEquals("USD", eurInr.viaCurrency)
        assertEquals(100.0, eurInr.rate, 0.0001)
        assertEquals(0.01, eurInr.inverseRate, 0.00001)

        val gbpUsd = CrossRateEngine.computeCrossRate(CurrencyPair("GBP", "USD"), usdMatrix)
        assertNotNull(gbpUsd)
        assertFalse(gbpUsd!!.isCrossRate)
        assertEquals(1.25, gbpUsd.rate, 0.0001)

        // Missing or invalid leg returns null (never guesses)
        assertNull(CrossRateEngine.computeCrossRate(CurrencyPair("EUR", "AED"), usdMatrix))
        assertNull(CrossRateEngine.computeCrossRate(CurrencyPair("EUR", "INR"), mapOf("EUR" to 0.0, "INR" to 85.0)))
    }

    @Test
    fun crossRateEngine_evaluatesFreshnessHonestly() {
        val now = 1_750_000_000_000L
        assertEquals(
            DataFreshness.LIVE,
            CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 15_000L, now - 10_000L, true, now),
        )
        assertEquals(
            DataFreshness.DELAYED,
            CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 10 * 60_000L, now - 10 * 60_000L, true, now),
        )
        assertEquals(
            DataFreshness.REFERENCE,
            CrossRateEngine.evaluateFreshness(RateType.REFERENCE, now - 8 * 3600_000L, now - 10_000L, true, now),
        )
        assertEquals(
            DataFreshness.OFFLINE,
            CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 60_000L, now - 60_000L, false, now),
        )
        assertEquals(
            DataFreshness.STALE,
            CrossRateEngine.evaluateFreshness(RateType.CACHED, now - 90 * 3600_000L, now - 90 * 3600_000L, true, now),
        )
    }

    @Test
    fun crossRateEngine_derivesHistoricalSeriesSkippingMissingDates() {
        val matrix = mapOf(
            "2026-12-01" to mapOf("EUR" to 0.90, "INR" to 90.0),
            "2026-12-02" to mapOf("EUR" to 0.90), // INR missing -> skipped!
            "2026-12-03" to mapOf("EUR" to 0.92, "INR" to 92.0),
        )
        val series = CrossRateEngine.deriveHistoricalCrossSeries(CurrencyPair("EUR", "INR"), matrix)
        assertEquals(2, series.size)
        assertEquals("2026-12-01", series[0].first)
        assertEquals(100.0, series[0].second, 0.001)
        assertEquals("2026-12-03", series[1].first)
        assertEquals(100.0, series[1].second, 0.001)
    }

    @Test
    fun remittanceCalculator_handlesZeroLargeMarkupAndFixedFees() {
        val pair = CurrencyPair("USD", "INR")
        val normal = RemittanceCalculator.calculate(
            pair = pair,
            sendAmount = 1000.0,
            midMarketRate = 85.0,
            markupPercent = 1.0,
            fixedFeeBase = 10.0,
            benchmarkMarkupPercent = 3.5,
        )
        // Net converted: 990 * (85 * 0.99) = 83308.50
        assertEquals(85_000.0, normal.midMarketOutput, 0.001)
        assertEquals(83_308.5, normal.estimatedRecipientAmount, 0.01)
        assertEquals(1_691.5, normal.totalCostQuote, 0.01)
        assertEquals(84.15, normal.quotedRateBeforeFixedFee, 0.0001)
        assertEquals(83.3085, normal.effectiveRate, 0.0001)
        assertEquals(normal.estimatedRecipientAmount, normal.effectiveRate * normal.sendAmount, 0.01)
        assertEquals(9.90, normal.markupCostBase, 0.001)
        assertEquals(19.90, normal.totalFeeBase, 0.001)
        assertEquals(normal.totalCostQuote, normal.totalFeeBase * normal.midMarketRate, 0.01)
        // Benchmark: 1000 * 85 * (1 - 0.035) = 82025.0 -> savings = 83308.5 - 82025.0 = 1283.5
        assertEquals(82_025.0, normal.benchmarkRecipientAmount, 0.01)
        assertEquals(1_283.5, normal.savingsVsBenchmarkQuote, 0.01)

        val zero = RemittanceCalculator.calculate(pair, sendAmount = 0.0, midMarketRate = 85.0, markupPercent = 1.0, fixedFeeBase = 10.0)
        assertEquals(0.0, zero.estimatedRecipientAmount, 0.0)

        val feeExceeds = RemittanceCalculator.calculate(pair, sendAmount = 5.0, midMarketRate = 85.0, markupPercent = 1.0, fixedFeeBase = 25.0)
        assertEquals(0.0, feeExceeds.estimatedRecipientAmount, 0.0)
        assertEquals(5.0, feeExceeds.totalFeeBase, 0.001)
        assertEquals(0.0, feeExceeds.effectiveRate, 0.0001)

        val large = RemittanceCalculator.calculate(pair, sendAmount = 1_000_000.0, midMarketRate = 85.0, markupPercent = 0.5, fixedFeeBase = 0.0)
        assertEquals(84_575_000.0, large.estimatedRecipientAmount, 1.0)
    }

    @Test
    fun analytics_aggregatesComputesVolatilityStrengthAndHeatmap() {
        val history = (1..40).map { day ->
            val date = String.format(Locale.US, "2026-11-%02d", ((day - 1) % 28) + 1)
            val prefixDate = if (day <= 28) date else String.format(Locale.US, "2026-12-%02d", day - 28)
            PairHistoricalRateEntity(
                pairKey = "USD_INR",
                dateIso = prefixDate,
                rate = 85.0 + (day % 5) * 0.2 + day * 0.02,
                updatedAtMillis = 1000L,
                source = "ECB Reference",
            )
        }
        val daily = FxAnalytics.aggregateHistory(history, HistoryAggregation.DAILY)
        val monthly = FxAnalytics.aggregateHistory(history, HistoryAggregation.MONTHLY)
        assertEquals(40, daily.size)
        assertEquals(2, monthly.size)

        val vol = FxAnalytics.computeVolatility(history)
        assertNotNull(vol)
        assertTrue(vol!!.volatility30dAnnualized > 0.0)

        val heatmap = FxAnalytics.buildCalendarHeatmap(history, calendarDays = 42)
        assertEquals(42, heatmap.size)
        assertTrue(heatmap.any { it.isWeekendClosure })

        val strength = FxAnalytics.computeCurrencyStrengthVsUsd(
            mapOf(
                "2026-11-01" to mapOf("INR" to 85.0, "EUR" to 0.90),
                "2026-12-01" to mapOf("INR" to 84.0, "EUR" to 0.92),
            )
        )
        assertEquals("INR", strength.first().currency.code) // INR appreciated vs USD
        assertTrue(strength.first().changePercentVsUsd > 0.0)
    }

    @Test
    fun spotParsers_workForMultipleCurrencyPairs() {
        val eurUsd = CurrencyPair("EUR", "USD")
        val gfHtml = """<div data-source="EUR" data-target="USD" data-last-price="1.0845" data-previous-close="1.0810"></div>"""
        val gfQuote = GoogleFinanceSpotFetcher.parseHtml(gfHtml, eurUsd)
        assertNotNull(gfQuote)
        assertEquals(1.0845, gfQuote!!.rate, 0.0001)
        assertEquals(1.0810, gfQuote.previousClose!!, 0.0001)

        val jsReturn = """"{\"price\":\"152.45\",\"prev\":\"151.90\",\"ts\":\"1765470000\"}""""
        val jpyQuote = GoogleFinanceWebViewFetcher.parseJsResult(jsReturn, CurrencyPair("USD", "JPY"))
        assertNotNull(jpyQuote)
        assertEquals(152.45, jpyQuote!!.rate, 0.001)

        val cnbcJson = """{"FormattedQuoteResult":{"FormattedQuote":[{"last":"85.12","previous_day_closing":"84.95","last_time_msec":"1765470000000"}]}}"""
        val cnbcQuote = CnbcRefinitivSpotFetcher.parseJson(cnbcJson, CurrencyPair("USD", "INR"))
        assertNotNull(cnbcQuote)
        assertEquals(85.12, cnbcQuote!!.rate, 0.001)

        val stooqCsv = "Symbol,Date,Time,Open,High,Low,Close\nEURUSD,2026-12-28,12:00:00,1.0820,1.0870,1.0800,1.0855"
        val stooqQuote = StooqSpotFetcher.parseCsv(stooqCsv, eurUsd)
        assertNotNull(stooqQuote)
        assertEquals(1.0855, stooqQuote!!.rate, 0.0001)

        val tvResp = TradingViewScanResponse(
            totalCount = 1,
            data = listOf(TradingViewSymbolRow(s = "OANDA:USDJPY", d = listOf(152.80, 152.75, 152.10, 153.0, 151.9, 0.46, 0.70))),
        )
        val tvQuote = TradingViewQuoteParser.parseBestQuote(tvResp, CurrencyPair("USD", "JPY"))
        assertNotNull(tvQuote)
        assertEquals(152.80, tvQuote!!.rate, 0.001)
    }

    @Test
    fun majorPairs_directCrossInversePrecisionAndConversions() {
        val usdSnapshot = mapOf(
            "INR" to 86.40,
            "EUR" to 0.90,
            "GBP" to 0.80,
            "CAD" to 1.44,
        )

        val usdInr = CrossRateEngine.computeCrossRate(CurrencyPair("USD", "INR"), usdSnapshot)!!
        assertFalse(usdInr.isCrossRate)
        assertEquals(86.40, usdInr.rate, 0.0001)
        assertEquals(1.0 / 86.40, usdInr.inverseRate, 0.00001)

        val eurUsd = CrossRateEngine.computeCrossRate(CurrencyPair("EUR", "USD"), usdSnapshot)!!
        assertFalse(eurUsd.isCrossRate)
        assertEquals(1.0 / 0.90, eurUsd.rate, 0.0001)
        assertEquals(0.90, eurUsd.inverseRate, 0.0001)

        val eurInr = CrossRateEngine.computeCrossRate(CurrencyPair("EUR", "INR"), usdSnapshot)!!
        assertTrue(eurInr.isCrossRate)
        assertEquals("USD", eurInr.viaCurrency)
        assertEquals(96.0, eurInr.rate, 0.0001)
        assertEquals(1.0 / 96.0, eurInr.inverseRate, 0.00001)

        val gbpInr = CrossRateEngine.computeCrossRate(CurrencyPair("GBP", "INR"), usdSnapshot)!!
        assertTrue(gbpInr.isCrossRate)
        assertEquals(108.0, gbpInr.rate, 0.0001)

        val cadInr = CrossRateEngine.computeCrossRate(CurrencyPair("CAD", "INR"), usdSnapshot)!!
        assertTrue(cadInr.isCrossRate)
        assertEquals(60.0, cadInr.rate, 0.0001)

        // Precision formatting check
        assertEquals("₹96.0000", CurrencyCatalog.formatRate(eurInr.rate, CurrencyPair("EUR", "INR"), locale = Locale.US))
        assertEquals("₹60.00", CurrencyCatalog.formatRate(cadInr.rate, CurrencyPair("CAD", "INR"), precisionOverride = 2, locale = Locale.US))

        // Mid-market conversion verification for 1,000 units
        val convertedEurInr = RemittanceCalculator.calculate(
            pair = CurrencyPair("EUR", "INR"),
            sendAmount = 1000.0,
            midMarketRate = eurInr.rate,
            markupPercent = 0.0,
            fixedFeeBase = 0.0,
        )
        assertEquals(96_000.0, convertedEurInr.estimatedRecipientAmount, 0.01)
    }

    @Test
    fun crossRateEngine_validatesProviderTypeAndTimestampConsistency() {
        val t0 = 1_750_000_000_000L
        val consistentLegs = mapOf(
            "EUR" to CrossRateLeg("EUR", 0.90, "Open ER-API", t0, RateType.REFERENCE),
            "INR" to CrossRateLeg("INR", 86.40, "Open ER-API", t0, RateType.REFERENCE),
        )
        val ok = CrossRateEngine.computeConsistentCrossRate(
            pair = CurrencyPair("EUR", "INR"),
            legsByCurrency = consistentLegs,
            allowMixedProviders = false,
            allowIncompatibleTypes = false,
        )
        assertNotNull(ok)
        assertFalse(ok!!.isMixedProvider)
        assertFalse(ok.isIncompatibleRateTypes)
        assertNull(ok.warningMessage)
        assertEquals(96.0, ok.computed.rate, 0.0001)

        // Mixed providers rejected when allowMixedProviders = false
        val mixedLegs = mapOf(
            "GBP" to CrossRateLeg("GBP", 0.80, "Provider A", t0, RateType.INDICATIVE),
            "INR" to CrossRateLeg("INR", 86.40, "Provider B", t0, RateType.INDICATIVE),
        )
        assertNull(
            CrossRateEngine.computeConsistentCrossRate(
                pair = CurrencyPair("GBP", "INR"),
                legsByCurrency = mixedLegs,
                allowMixedProviders = false,
            )
        )
        val flaggedMixed = CrossRateEngine.computeConsistentCrossRate(
            pair = CurrencyPair("GBP", "INR"),
            legsByCurrency = mixedLegs,
            allowMixedProviders = true,
        )
        assertNotNull(flaggedMixed)
        assertTrue(flaggedMixed!!.isMixedProvider)
        assertNotNull(flaggedMixed.warningMessage)

        // Incompatible rate types rejected by default
        val incompatibleLegs = mapOf(
            "CAD" to CrossRateLeg("CAD", 1.44, "Provider A", t0, RateType.INDICATIVE),
            "INR" to CrossRateLeg("INR", 86.40, "Provider A", t0, RateType.REFERENCE),
        )
        assertNull(
            CrossRateEngine.computeConsistentCrossRate(
                pair = CurrencyPair("CAD", "INR"),
                legsByCurrency = incompatibleLegs,
                allowMixedProviders = true,
                allowIncompatibleTypes = false,
            )
        )

        // Timestamp skew > 60m for indicative legs produces warning
        val skewedLegs = mapOf(
            "EUR" to CrossRateLeg("EUR", 0.90, "Provider A", t0 - 90 * 60_000L, RateType.INDICATIVE),
            "INR" to CrossRateLeg("INR", 86.40, "Provider A", t0, RateType.INDICATIVE),
        )
        val skewed = CrossRateEngine.computeConsistentCrossRate(CurrencyPair("EUR", "INR"), skewedLegs)
        assertNotNull(skewed)
        assertEquals(90 * 60_000L, skewed!!.timestampSkewMillis)
        assertTrue(skewed.warningMessage!!.contains("90m"))
    }

    @Test
    fun freshnessLabels_sanitizeTimestamps_andComputeSpread() {
        val now = 1_750_000_000_000L

        // Exact user-facing labels
        assertEquals("LIVE MID-MARKET", CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 10_000L, now - 5_000L, true, now).label)
        assertEquals("DELAYED REFERENCE", CrossRateEngine.evaluateFreshness(RateType.REFERENCE, now - 4 * 3600_000L, now - 5_000L, true, now).label)
        assertEquals("DELAYED REFERENCE", CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 10 * 60_000L, now - 10 * 60_000L, true, now).label)
        assertEquals("OFFLINE CACHED", CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 10_000L, now - 10_000L, false, now).label)
        assertEquals("STALE CACHED", CrossRateEngine.evaluateFreshness(RateType.INDICATIVE, now - 80 * 3600_000L, now - 80 * 3600_000L, true, now).label)

        // Future timestamp beyond 5m skew tolerance clamps to fetch timestamp
        val futureObs = now + 2 * 3600_000L
        assertEquals(now, CrossRateEngine.sanitizeObservedTimestamp(futureObs, now))
        val validObs = now - 30_000L
        assertEquals(validObs, CrossRateEngine.sanitizeObservedTimestamp(validObs, now))

        // Provider spread calculation
        val spread = CrossRateEngine.computeSpread(candidateRate = 86.50, referenceRate = 86.40)
        assertNotNull(spread)
        assertEquals(0.10, spread!!.first, 0.0001)
        assertEquals((0.10 / 86.40) * 100.0, spread.second, 0.0001)
        assertNull(CrossRateEngine.computeSpread(86.50, 0.0))
    }

    @Test
    fun themeSystem_definesSevenDistinctFamiliesAndPreservesLiquidGlassVariants() {
        assertEquals(7, ThemeFamily.entries.size)
        assertEquals(5, AppThemePreset.entries.size)

        val liquid = buildThemeTokens(ThemeFamily.LIQUID_GLASS, AppThemePreset.LIQUID_AURORA, true)
        val pureLight = buildThemeTokens(ThemeFamily.PURE_LIGHT, AppThemePreset.LIQUID_AURORA, false)
        val midnight = buildThemeTokens(ThemeFamily.MIDNIGHT_DARK, AppThemePreset.LIQUID_AURORA, true)
        val materialLight = buildThemeTokens(ThemeFamily.MATERIAL_YOU, AppThemePreset.LIQUID_AURORA, false)
        val proLight = buildThemeTokens(ThemeFamily.PROFESSIONAL_FINANCE, AppThemePreset.LIQUID_AURORA, false)
        val amoled = buildThemeTokens(ThemeFamily.AMOLED_BLACK, AppThemePreset.LIQUID_AURORA, true)
        val auroraGrad = buildThemeTokens(ThemeFamily.AURORA_GRADIENT, AppThemePreset.LIQUID_AURORA, true)

        // Only Liquid Glass uses glass blur/specular/drift/chart glow
        assertEquals(SurfaceRenderMode.GLASS, liquid.renderMode)
        assertTrue(liquid.chartGlowEnabled)
        assertTrue(liquid.showGlassSpecular)
        assertTrue(liquid.showBackdropDrift)

        val nonGlass = listOf(pureLight, midnight, materialLight, proLight, amoled, auroraGrad)
        nonGlass.forEach { t ->
            assertFalse("${t.family} must not enable glass specular", t.showGlassSpecular)
            assertFalse("${t.family} must not enable backdrop drift", t.showBackdropDrift)
            assertFalse("${t.family} must not enable chart glow", t.chartGlowEnabled)
        }

        assertEquals(SurfaceRenderMode.MATERIAL_TONAL, materialLight.renderMode)
        assertTrue(materialLight.useSystemDynamicColor)
        assertEquals(SurfaceRenderMode.GRADIENT_SOLID, auroraGrad.renderMode)
        assertEquals(0xFF000000.toInt(), amoled.canvasSolid.value.let { (it shr 32).toInt() })

        // Distinct canvas backgrounds across all non-glass dark themes
        assertEquals(
            3,
            setOf(midnight.canvasSolid, amoled.canvasSolid, auroraGrad.canvasSolid).size,
        )
    }

    @Test
    fun themeSystem_resolvesLightDarkAndSystemModesCorrectly() {
        assertTrue(resolveEffectiveDark(ThemeFamily.LIQUID_GLASS, AppearanceMode.LIGHT, systemIsDark = false))
        assertTrue(resolveEffectiveDark(ThemeFamily.MIDNIGHT_DARK, AppearanceMode.LIGHT, systemIsDark = false))
        assertTrue(resolveEffectiveDark(ThemeFamily.AMOLED_BLACK, AppearanceMode.LIGHT, systemIsDark = false))
        assertTrue(resolveEffectiveDark(ThemeFamily.AURORA_GRADIENT, AppearanceMode.LIGHT, systemIsDark = false))

        assertFalse(resolveEffectiveDark(ThemeFamily.PURE_LIGHT, AppearanceMode.DARK, systemIsDark = true))

        assertFalse(resolveEffectiveDark(ThemeFamily.MATERIAL_YOU, AppearanceMode.SYSTEM, systemIsDark = false))
        assertTrue(resolveEffectiveDark(ThemeFamily.MATERIAL_YOU, AppearanceMode.SYSTEM, systemIsDark = true))
        assertFalse(resolveEffectiveDark(ThemeFamily.MATERIAL_YOU, AppearanceMode.LIGHT, systemIsDark = true))
        assertTrue(resolveEffectiveDark(ThemeFamily.MATERIAL_YOU, AppearanceMode.DARK, systemIsDark = false))

        assertFalse(resolveEffectiveDark(ThemeFamily.PROFESSIONAL_FINANCE, AppearanceMode.LIGHT, systemIsDark = true))
        assertTrue(resolveEffectiveDark(ThemeFamily.PROFESSIONAL_FINANCE, AppearanceMode.DARK, systemIsDark = false))
    }

    @Test
    fun themeSystem_meetsWcagContrastAndMapsAllWidgetStyles() {
        val configs = buildList {
            AppThemePreset.entries.forEach { preset ->
                add(buildThemeTokens(ThemeFamily.LIQUID_GLASS, preset, effectiveDark = true))
            }
            add(buildThemeTokens(ThemeFamily.PURE_LIGHT, AppThemePreset.LIQUID_AURORA, effectiveDark = false))
            add(buildThemeTokens(ThemeFamily.MIDNIGHT_DARK, AppThemePreset.LIQUID_AURORA, effectiveDark = true))
            add(buildThemeTokens(ThemeFamily.MATERIAL_YOU, AppThemePreset.LIQUID_AURORA, effectiveDark = false))
            add(buildThemeTokens(ThemeFamily.MATERIAL_YOU, AppThemePreset.LIQUID_AURORA, effectiveDark = true))
            add(buildThemeTokens(ThemeFamily.PROFESSIONAL_FINANCE, AppThemePreset.LIQUID_AURORA, effectiveDark = false))
            add(buildThemeTokens(ThemeFamily.PROFESSIONAL_FINANCE, AppThemePreset.LIQUID_AURORA, effectiveDark = true))
            add(buildThemeTokens(ThemeFamily.AMOLED_BLACK, AppThemePreset.LIQUID_AURORA, effectiveDark = true))
            add(buildThemeTokens(ThemeFamily.AURORA_GRADIENT, AppThemePreset.LIQUID_AURORA, effectiveDark = true))
        }

        configs.forEach { tokens ->
            val label = "${tokens.family}/${tokens.liquidPreset}/dark=${tokens.isDark}"
            val primaryRatio = wcagContrastRatio(tokens.textPrimary, tokens.cardSurface)
            val secondaryRatio = wcagContrastRatio(tokens.textSecondary, tokens.cardSurface)
            val accentRatio = wcagContrastRatio(tokens.onAccent, tokens.accent)

            assertTrue("Primary contrast too low for $label: $primaryRatio", primaryRatio >= 4.5)
            assertTrue("Secondary contrast too low for $label: $secondaryRatio", secondaryRatio >= 3.5)
            assertTrue("Accent button contrast too low for $label: $accentRatio", accentRatio >= 4.0)

            // Non-glass themes use opaque pillActiveBg so direct contrast check applies
            if (tokens.renderMode != SurfaceRenderMode.GLASS) {
                val pillRatio = wcagContrastRatio(tokens.pillActiveContent, tokens.pillActiveBg)
                assertTrue("Active pill contrast too low for $label: $pillRatio", pillRatio >= 4.5)
            }
        }

        // Verify widget defaults cover all 7 families and all 5 Liquid Glass presets
        ThemeFamily.entries.forEach { family ->
            AppThemePreset.entries.forEach { preset ->
                val darkStyle = WidgetStyle.defaultFor(family, preset, isDark = true)
                val lightStyle = WidgetStyle.defaultFor(family, preset, isDark = false)
                assertNotNull(darkStyle)
                assertNotNull(lightStyle)
                assertEquals(darkStyle, WidgetStyle.fromKey(darkStyle.key))
                assertEquals(lightStyle, WidgetStyle.fromKey(lightStyle.key))
            }
        }
        assertEquals(WidgetStyle.PURE_LIGHT, WidgetStyle.defaultFor(ThemeFamily.PURE_LIGHT, AppThemePreset.LIQUID_AURORA, false))
        assertEquals(WidgetStyle.AMOLED_BLACK, WidgetStyle.defaultFor(ThemeFamily.AMOLED_BLACK, AppThemePreset.LIQUID_AURORA, true))
        assertEquals(WidgetStyle.PRO_FINANCE, WidgetStyle.defaultFor(ThemeFamily.PROFESSIONAL_FINANCE, AppThemePreset.LIQUID_AURORA, true))
        assertEquals(WidgetStyle.PURE_LIGHT, WidgetStyle.defaultFor(ThemeFamily.PROFESSIONAL_FINANCE, AppThemePreset.LIQUID_AURORA, false))
    }
}
