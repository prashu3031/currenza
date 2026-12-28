package com.example.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.TriggeredAlertEvent
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair

object RateAlertNotifier {
    const val CHANNEL_ID = "rupeepulse_rate_alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Target Rate Alerts",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts when a tracked currency pair crosses your configured threshold."
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyTriggered(
        context: Context,
        events: List<TriggeredAlertEvent>,
        preferredLocaleTag: String = "SYSTEM",
        accentColorInt: Int? = null,
    ) {
        if (events.isEmpty() || !hasNotificationPermission(context)) return
        ensureChannel(context)
        val locale = CurrencyCatalog.parseLocaleTag(preferredLocaleTag)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            4001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val mgr = NotificationManagerCompat.from(context)
        events.forEach { event ->
            val alert = event.alert
            val pair = CurrencyPair(alert.baseCode, alert.quoteCode)
            val currentStr = CurrencyCatalog.formatRate(event.observedRate, pair, locale = locale)
            val targetStr = CurrencyCatalog.formatRate(alert.thresholdRate, pair, locale = locale)
            val dirWord = if (alert.direction == "BELOW") "fell to or below" else "reached or rose above"
            val title = "${pair.baseInfo.flag} ${pair.slashLabel} Alert Triggered"
            val body = "Rate $currentStr $dirWord your target $targetStr" +
                if (alert.note.isNotBlank()) " · ${alert.note}" else ""

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_pulse)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .apply { if (accentColorInt != null) setColor(accentColorInt) }
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                mgr.notify((20_000L + alert.id).toInt(), notification)
            }
        }
    }
}
