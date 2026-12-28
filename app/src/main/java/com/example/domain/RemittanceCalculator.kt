package com.example.domain

/**
 * Pure remittance and transfer markup calculator.
 * All monetary inputs/outputs are strictly typed and safely handle zero/large amounts.
 */
data class RemittanceBreakdown(
    val pair: CurrencyPair,
    val sendAmount: Double,
    val midMarketRate: Double,
    val midMarketOutput: Double,
    val markupPercent: Double,
    val fixedFeeBase: Double,
    val markupCostBase: Double,
    val totalFeeBase: Double,
    val netAmountConvertedBase: Double,
    val quotedRateBeforeFixedFee: Double,
    val effectiveRate: Double,
    val estimatedRecipientAmount: Double,
    val totalCostQuote: Double,
    val benchmarkMarkupPercent: Double,
    val benchmarkFixedFeeBase: Double,
    val benchmarkRecipientAmount: Double,
    val savingsVsBenchmarkQuote: Double,
)

/**
 * Contract for verified third-party remittance providers.
 * Only verified live/API-backed quotes should ever be populated here.
 */
data class RemittanceProviderQuote(
    val providerName: String,
    val pair: CurrencyPair,
    val exchangeRate: Double,
    val fixedFeeBase: Double,
    val markupPercent: Double,
    val estimatedRecipientAmount: Double,
    val deliveryEstimate: String,
    val verifiedAtMillis: Long,
    val isLiveApiQuote: Boolean,
    val attributionNote: String,
)

enum class ProviderIntegrationStatus(val label: String) {
    REQUIRES_API_KEY("API key required"),
    CREDENTIALS_SAVED("Saved · Unverified"),
    CONNECTED("Verified"),
}

data class RemittanceProviderSpec(
    val id: String,
    val name: String,
    val status: ProviderIntegrationStatus,
    val requirementNote: String,
)

object RemittanceCalculator {
    const val DEFAULT_BENCHMARK_MARKUP_PERCENT = 3.5
    const val DEFAULT_BENCHMARK_FIXED_FEE_BASE = 0.0

    /**
     * Providers listed purely as integration architecture placeholders until commercial
     * API credentials are configured and verified via a real response. No rates or fees are fabricated.
     */
    val SUPPORTED_PROVIDER_INTEGRATIONS: List<RemittanceProviderSpec> = listOf(
        RemittanceProviderSpec(
            id = "wise",
            name = "Wise Platform API",
            status = ProviderIntegrationStatus.REQUIRES_API_KEY,
            requirementNote = "Requires commercial API token for verified live quotes & fees.",
        ),
        RemittanceProviderSpec(
            id = "remitly",
            name = "Remitly Partner API",
            status = ProviderIntegrationStatus.REQUIRES_API_KEY,
            requirementNote = "Requires partner credentials; no simulated rates shown.",
        ),
        RemittanceProviderSpec(
            id = "western_union",
            name = "Western Union FX API",
            status = ProviderIntegrationStatus.REQUIRES_API_KEY,
            requirementNote = "Requires licensed developer key for executable transfer quotes.",
        ),
    )

    fun calculate(
        pair: CurrencyPair,
        sendAmount: Double,
        midMarketRate: Double,
        markupPercent: Double,
        fixedFeeBase: Double = 0.0,
        benchmarkMarkupPercent: Double = DEFAULT_BENCHMARK_MARKUP_PERCENT,
        benchmarkFixedFeeBase: Double = DEFAULT_BENCHMARK_FIXED_FEE_BASE,
    ): RemittanceBreakdown {
        val safeAmount = if (sendAmount.isFinite() && sendAmount > 0.0) sendAmount else 0.0
        val safeRate = if (midMarketRate.isFinite() && midMarketRate > 0.0) midMarketRate else 0.0
        val safeMarkup = if (markupPercent.isFinite()) markupPercent.coerceIn(0.0, 25.0) else 0.0
        val safeFixedFee = if (fixedFeeBase.isFinite()) fixedFeeBase.coerceAtLeast(0.0) else 0.0
        val safeBenchMarkup = if (benchmarkMarkupPercent.isFinite()) benchmarkMarkupPercent.coerceIn(0.0, 25.0) else DEFAULT_BENCHMARK_MARKUP_PERCENT
        val safeBenchFixed = if (benchmarkFixedFeeBase.isFinite()) benchmarkFixedFeeBase.coerceAtLeast(0.0) else 0.0

        val midMarketOutput = safeAmount * safeRate
        val netBaseAfterFixed = (safeAmount - safeFixedFee).coerceAtLeast(0.0)
        val effectiveRateBeforeFixed = safeRate * (1.0 - safeMarkup / 100.0)
        val recipientAmount = netBaseAfterFixed * effectiveRateBeforeFixed
        val totalCostQuote = (midMarketOutput - recipientAmount).coerceAtLeast(0.0)
        val markupCostBase = netBaseAfterFixed * (safeMarkup / 100.0)
        val totalFeeBase = (safeFixedFee.coerceAtMost(safeAmount)) + markupCostBase

        val effectiveRateAllIn = if (safeAmount > 0.0 && safeRate > 0.0) {
            recipientAmount / safeAmount
        } else {
            effectiveRateBeforeFixed
        }

        val benchNetBase = (safeAmount - safeBenchFixed).coerceAtLeast(0.0)
        val benchRecipient = benchNetBase * safeRate * (1.0 - safeBenchMarkup / 100.0)
        val savingsVsBenchmark = recipientAmount - benchRecipient

        return RemittanceBreakdown(
            pair = pair,
            sendAmount = safeAmount,
            midMarketRate = safeRate,
            midMarketOutput = midMarketOutput,
            markupPercent = safeMarkup,
            fixedFeeBase = safeFixedFee,
            markupCostBase = markupCostBase,
            totalFeeBase = totalFeeBase,
            netAmountConvertedBase = netBaseAfterFixed,
            quotedRateBeforeFixedFee = effectiveRateBeforeFixed,
            effectiveRate = effectiveRateAllIn,
            estimatedRecipientAmount = recipientAmount,
            totalCostQuote = totalCostQuote,
            benchmarkMarkupPercent = safeBenchMarkup,
            benchmarkFixedFeeBase = safeBenchFixed,
            benchmarkRecipientAmount = benchRecipient,
            savingsVsBenchmarkQuote = savingsVsBenchmark,
        )
    }
}
