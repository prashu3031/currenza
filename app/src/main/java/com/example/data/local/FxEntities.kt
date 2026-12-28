package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "pair_rate_snapshot")
data class PairRateSnapshotEntity(
    @PrimaryKey val pairKey: String,
    val baseCode: String,
    val quoteCode: String,
    val rate: Double,
    val previousCloseRate: Double,
    val rateDateIso: String,
    val observedAtMillis: Long,
    val fetchedAtMillis: Long,
    val source: String,
    val rateType: String, // INDICATIVE | REFERENCE | EXECUTABLE | CACHED
    val isCrossRate: Boolean,
    val isMixedProvider: Boolean = false,
    val providerBreakdown: String = "",
    val legTimestampSkewMillis: Long = 0L,
)

@Entity(
    tableName = "pair_historical_rates",
    primaryKeys = ["pairKey", "dateIso"],
    indices = [Index(value = ["pairKey"])],
)
data class PairHistoricalRateEntity(
    val pairKey: String,
    val dateIso: String,
    val rate: Double,
    val updatedAtMillis: Long,
    val source: String,
)

@Entity(
    tableName = "pair_live_ticks",
    indices = [Index(value = ["pairKey", "fetchedAtMillis"])],
)
data class PairLiveTickEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pairKey: String,
    val rate: Double,
    val observedAtMillis: Long,
    val fetchedAtMillis: Long,
    val source: String,
    val rateType: String,
)

/**
 * Date-indexed USD-pivot historical matrix row (1 USD = X currency) so cross rates
 * and currency strength rankings can be computed offline for ANY supported pair.
 */
@Entity(
    tableName = "usd_pivot_history",
    primaryKeys = ["dateIso", "currencyCode"],
    indices = [Index(value = ["dateIso"])],
)
data class UsdPivotHistoryEntity(
    val dateIso: String,
    val currencyCode: String,
    val ratePerUsd: Double,
    val source: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "conversion_history")
data class ConversionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val baseCode: String,
    val quoteCode: String,
    val inputAmount: Double,
    val outputAmount: Double,
    val midMarketRate: Double,
    val effectiveRate: Double,
    val markupPercent: Double,
    val fixedFeeBase: Double,
    val timestampMillis: Long,
)

@Entity(tableName = "rate_alerts")
data class RateAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pairKey: String,
    val baseCode: String,
    val quoteCode: String,
    val thresholdRate: Double,
    val direction: String, // "ABOVE" or "BELOW"
    val enabled: Boolean = true,
    val lastTriggeredAtMillis: Long = 0L,
    val lastNotifiedRate: Double = 0.0,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
