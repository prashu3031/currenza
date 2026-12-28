package com.example.alerts

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.FxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.widget.RupeePulseWidgetProvider
import java.util.concurrent.TimeUnit

/**
 * Periodic background worker respecting Android WorkManager constraints (minimum 15 minutes).
 * Refreshes the user's widget currency pair, checks enabled target-rate alerts with duplicate
 * suppression, and updates home-screen widgets when network is available.
 */
class RateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = UserPreferencesRepository(applicationContext).getPreferencesOnce()
            val repo = FxRepository(applicationContext)
            repo.refreshLiveSpotOnly(prefs.widgetPair)
            val triggered = repo.evaluateAndMarkAlerts(fetchMissingPairs = true)
            if (triggered.isNotEmpty()) {
                RateAlertNotifier.notifyTriggered(
                    context = applicationContext,
                    events = triggered,
                    preferredLocaleTag = prefs.preferredLocaleTag,
                )
            }
            RupeePulseWidgetProvider.refreshAllWidgetsFromCache(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "rupeepulse_periodic_rate_check"

        fun schedulePeriodicWork(context: Context, intervalMinutes: Int) {
            val safeMinutes = intervalMinutes.coerceIn(15, 1440).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<RateCheckWorker>(safeMinutes, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
