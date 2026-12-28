package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PairRateSnapshotEntity::class,
        PairHistoricalRateEntity::class,
        PairLiveTickEntity::class,
        UsdPivotHistoryEntity::class,
        ConversionHistoryEntity::class,
        RateAlertEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
abstract class FxDatabase : RoomDatabase() {
    abstract fun fxDao(): FxDao

    companion object {
        @Volatile
        private var INSTANCE: FxDatabase? = null

        fun getInstance(context: Context): FxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FxDatabase::class.java,
                    "rupee_pulse_fx.db",
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
