package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FxDao {
    // --- Snapshots ---
    @Query("SELECT * FROM pair_rate_snapshot WHERE pairKey = :pairKey")
    fun observeSnapshot(pairKey: String): Flow<PairRateSnapshotEntity?>

    @Query("SELECT * FROM pair_rate_snapshot")
    fun observeAllSnapshots(): Flow<List<PairRateSnapshotEntity>>

    @Query("SELECT * FROM pair_rate_snapshot WHERE pairKey = :pairKey")
    suspend fun getSnapshotOnce(pairKey: String): PairRateSnapshotEntity?

    @Query("SELECT * FROM pair_rate_snapshot")
    suspend fun getAllSnapshotsOnce(): List<PairRateSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: PairRateSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(snapshots: List<PairRateSnapshotEntity>)

    // --- Historical Rates per pair ---
    @Query("SELECT * FROM pair_historical_rates WHERE pairKey = :pairKey ORDER BY dateIso ASC")
    fun observeHistoricalRates(pairKey: String): Flow<List<PairHistoricalRateEntity>>

    @Query("SELECT * FROM pair_historical_rates WHERE pairKey = :pairKey ORDER BY dateIso ASC")
    suspend fun getHistoricalRatesOnce(pairKey: String): List<PairHistoricalRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistoricalRates(rates: List<PairHistoricalRateEntity>)

    @Query("DELETE FROM pair_historical_rates WHERE pairKey = :pairKey")
    suspend fun clearHistoricalRatesForPair(pairKey: String)

    // --- Live Ticks per pair ---
    @Query("SELECT * FROM pair_live_ticks WHERE pairKey = :pairKey ORDER BY fetchedAtMillis DESC LIMIT :limit")
    fun observeRecentLiveTicks(pairKey: String, limit: Int = 90): Flow<List<PairLiveTickEntity>>

    @Query("SELECT * FROM pair_live_ticks WHERE pairKey = :pairKey ORDER BY fetchedAtMillis DESC LIMIT :limit")
    suspend fun getRecentLiveTicksOnce(pairKey: String, limit: Int = 48): List<PairLiveTickEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveTick(tick: PairLiveTickEntity)

    @Query(
        """
        DELETE FROM pair_live_ticks
        WHERE pairKey = :pairKey AND id NOT IN (
            SELECT id FROM pair_live_ticks
            WHERE pairKey = :pairKey
            ORDER BY fetchedAtMillis DESC
            LIMIT :keepCount
        )
        """
    )
    suspend fun pruneOldTicksForPair(pairKey: String, keepCount: Int = 120)

    // --- USD-Pivot Matrix History (offline cross-rates & strength ranking) ---
    @Query("SELECT * FROM usd_pivot_history ORDER BY dateIso ASC")
    fun observeUsdPivotHistory(): Flow<List<UsdPivotHistoryEntity>>

    @Query("SELECT * FROM usd_pivot_history ORDER BY dateIso ASC")
    suspend fun getUsdPivotHistoryOnce(): List<UsdPivotHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsdPivotHistory(rows: List<UsdPivotHistoryEntity>)

    @Query("DELETE FROM usd_pivot_history")
    suspend fun clearUsdPivotHistory()

    // --- Conversion History ---
    @Query("SELECT * FROM conversion_history ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeConversionHistory(limit: Int = 50): Flow<List<ConversionHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversionHistory(entry: ConversionHistoryEntity)

    @Query("DELETE FROM conversion_history WHERE id = :id")
    suspend fun deleteConversionHistory(id: Long)

    @Query("DELETE FROM conversion_history")
    suspend fun clearConversionHistory()

    // --- Persistent Rate Alerts ---
    @Query("SELECT * FROM rate_alerts ORDER BY createdAtMillis DESC")
    fun observeAlerts(): Flow<List<RateAlertEntity>>

    @Query("SELECT * FROM rate_alerts ORDER BY createdAtMillis DESC")
    suspend fun getAlertsOnce(): List<RateAlertEntity>

    @Query("SELECT * FROM rate_alerts WHERE enabled = 1")
    suspend fun getEnabledAlertsOnce(): List<RateAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: RateAlertEntity): Long

    @Update
    suspend fun updateAlert(alert: RateAlertEntity)

    @Query("DELETE FROM rate_alerts WHERE id = :id")
    suspend fun deleteAlert(id: Long)
}
