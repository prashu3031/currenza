package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.FxRepository
import com.example.data.NetworkMonitor
import com.example.data.local.FxDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WidgetStyle
import com.example.domain.CrossRateEngine
import com.example.domain.CurrencyCatalog
import com.example.domain.FxAnalytics
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

sealed interface PinWidgetResult {
    data object Requested : PinWidgetResult
    data object NotSupported : PinWidgetResult
}

enum class WidgetSizeOption(val label: String, val subtitle: String) {
    MINI_2X1("2×1 Mini", "Rate only"),
    COMPACT_2X2("2×2 Live", "Intraday spark"),
    WIDE_4X2("4×2 Chart", "1M trend chart"),
}

private data class WidgetPalette(
    val bgDrawable: Int,
    val chipDrawable: Int,
    val refreshIcon: Int,
    val refreshTintOverride: Int? = null,
    val titleColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val gainColor: Int,
    val lossColor: Int,
    val offlineColor: Int,
    val sparkPositiveColor: Int,
    val sparkNegativeColor: Int,
    val glowEnabled: Boolean = true,
)

class RupeePulseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        handleWidgetUpdate(context, appWidgetManager, appWidgetIds, sizeOption = WidgetSizeOption.WIDE_4X2)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_RATE) {
            handleManualRefreshBroadcast(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_RATE = "com.example.widget.ACTION_REFRESH_RATE"

        fun requestPinWidget(
            context: Context,
            sizeOption: WidgetSizeOption = WidgetSizeOption.MINI_2X1,
        ): PinWidgetResult {
            val manager = AppWidgetManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                val targetClass = when (sizeOption) {
                    WidgetSizeOption.MINI_2X1 -> RupeePulseMiniWidgetProvider::class.java
                    WidgetSizeOption.COMPACT_2X2 -> RupeePulseCompactWidgetProvider::class.java
                    WidgetSizeOption.WIDE_4X2 -> RupeePulseWidgetProvider::class.java
                }
                val provider = ComponentName(context, targetClass)
                val requested = manager.requestPinAppWidget(provider, null, null)
                return if (requested) PinWidgetResult.Requested else PinWidgetResult.NotSupported
            }
            return PinWidgetResult.NotSupported
        }

        suspend fun refreshAllWidgetsFromCache(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val wideIds = manager.getAppWidgetIds(ComponentName(context, RupeePulseWidgetProvider::class.java))
            val compactIds = manager.getAppWidgetIds(ComponentName(context, RupeePulseCompactWidgetProvider::class.java))
            val miniIds = manager.getAppWidgetIds(ComponentName(context, RupeePulseMiniWidgetProvider::class.java))
            if (wideIds.isNotEmpty()) {
                updateWidgetsInternal(context, manager, wideIds, WidgetSizeOption.WIDE_4X2)
            }
            if (compactIds.isNotEmpty()) {
                updateWidgetsInternal(context, manager, compactIds, WidgetSizeOption.COMPACT_2X2)
            }
            if (miniIds.isNotEmpty()) {
                updateWidgetsInternal(context, manager, miniIds, WidgetSizeOption.MINI_2X1)
            }
        }

        internal fun AppWidgetProvider.handleWidgetUpdate(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            sizeOption: WidgetSizeOption,
        ) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    updateWidgetsInternal(context, appWidgetManager, appWidgetIds, sizeOption)
                    val networkMonitor = NetworkMonitor(context)
                    if (networkMonitor.isCurrentlyOnline()) {
                        val prefs = UserPreferencesRepository(context.applicationContext).getPreferencesOnce()
                        val repo = FxRepository(context.applicationContext)
                        repo.refreshPair(prefs.widgetPair, forceHistoryRefresh = false)
                        refreshAllWidgetsFromCache(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }

        internal fun AppWidgetProvider.handleManualRefreshBroadcast(context: Context) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val manager = AppWidgetManager.getInstance(context)
                    val wideIds = manager.getAppWidgetIds(ComponentName(context, RupeePulseWidgetProvider::class.java))
                    val compactIds = manager.getAppWidgetIds(ComponentName(context, RupeePulseCompactWidgetProvider::class.java))
                    wideIds.forEach { id ->
                        val loadingViews = RemoteViews(context.packageName, R.layout.widget_fx_tracker)
                        loadingViews.setTextViewText(R.id.widget_status_badge, "SYNC...")
                        manager.partiallyUpdateAppWidget(id, loadingViews)
                    }
                    compactIds.forEach { id ->
                        val loadingViews = RemoteViews(context.packageName, R.layout.widget_fx_compact)
                        loadingViews.setTextViewText(R.id.widget_status_badge, "SYNC...")
                        manager.partiallyUpdateAppWidget(id, loadingViews)
                    }

                    val prefs = UserPreferencesRepository(context.applicationContext).getPreferencesOnce()
                    val repo = FxRepository(context.applicationContext)
                    repo.refreshPair(prefs.widgetPair, forceHistoryRefresh = false)
                    refreshAllWidgetsFromCache(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }

        private fun paletteFor(style: WidgetStyle): WidgetPalette = when (style) {
            WidgetStyle.LIQUID_AURORA -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_aurora,
                chipDrawable = R.drawable.bg_widget_chip_aurora,
                refreshIcon = R.drawable.ic_widget_refresh_aurora,
                titleColor = Color.parseColor("#63F5D5"),
                primaryTextColor = Color.parseColor("#F5FCFB"),
                secondaryTextColor = Color.parseColor("#BFDDE2"),
                gainColor = Color.parseColor("#63F5D5"),
                lossColor = Color.parseColor("#FF8A92"),
                offlineColor = Color.parseColor("#F4C95D"),
                sparkPositiveColor = Color.parseColor("#63F5D5"),
                sparkNegativeColor = Color.parseColor("#FF8A92"),
            )
            WidgetStyle.GLASS -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_glass,
                chipDrawable = R.drawable.bg_widget_chip_glass,
                refreshIcon = R.drawable.ic_widget_refresh_glass,
                titleColor = Color.parseColor("#F5FFFFFF"),
                primaryTextColor = Color.WHITE,
                secondaryTextColor = Color.parseColor("#E6F4FA"),
                gainColor = Color.parseColor("#90E8FF"),
                lossColor = Color.parseColor("#FF9CA4"),
                offlineColor = Color.parseColor("#FFE08A"),
                sparkPositiveColor = Color.parseColor("#90E8FF"),
                sparkNegativeColor = Color.parseColor("#FFA6AE"),
            )
            WidgetStyle.EMERALD -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_card,
                chipDrawable = R.drawable.bg_widget_chip,
                refreshIcon = R.drawable.ic_widget_refresh,
                titleColor = Color.parseColor("#4DF2BE"),
                primaryTextColor = Color.WHITE,
                secondaryTextColor = Color.parseColor("#B5D8CC"),
                gainColor = Color.parseColor("#4DF2BE"),
                lossColor = Color.parseColor("#FF8A92"),
                offlineColor = Color.parseColor("#F4C95D"),
                sparkPositiveColor = Color.parseColor("#4DF2BE"),
                sparkNegativeColor = Color.parseColor("#FF8A92"),
            )
            WidgetStyle.SAPPHIRE -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_sapphire,
                chipDrawable = R.drawable.bg_widget_chip_sapphire,
                refreshIcon = R.drawable.ic_widget_refresh_sapphire,
                titleColor = Color.parseColor("#6BCBFF"),
                primaryTextColor = Color.parseColor("#F3F8FF"),
                secondaryTextColor = Color.parseColor("#BDD4F0"),
                gainColor = Color.parseColor("#6BCBFF"),
                lossColor = Color.parseColor("#FF8A92"),
                offlineColor = Color.parseColor("#F4C95D"),
                sparkPositiveColor = Color.parseColor("#6BCBFF"),
                sparkNegativeColor = Color.parseColor("#FF8A92"),
            )
            WidgetStyle.ROSE_QUARTZ -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_rose,
                chipDrawable = R.drawable.bg_widget_chip_rose,
                refreshIcon = R.drawable.ic_widget_refresh_rose,
                titleColor = Color.parseColor("#FF96B8"),
                primaryTextColor = Color.parseColor("#FFF5FA"),
                secondaryTextColor = Color.parseColor("#E2C6D8"),
                gainColor = Color.parseColor("#6CF2C6"),
                lossColor = Color.parseColor("#FF96B8"),
                offlineColor = Color.parseColor("#FFD29D"),
                sparkPositiveColor = Color.parseColor("#FF96B8"),
                sparkNegativeColor = Color.parseColor("#FF7A90"),
            )
            WidgetStyle.LIGHT -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_light,
                chipDrawable = R.drawable.bg_widget_chip_light,
                refreshIcon = R.drawable.ic_widget_refresh_light,
                titleColor = Color.parseColor("#0C5B46"),
                primaryTextColor = Color.parseColor("#0E1F1A"),
                secondaryTextColor = Color.parseColor("#4B635B"),
                gainColor = Color.parseColor("#0A8F5C"),
                lossColor = Color.parseColor("#D13F49"),
                offlineColor = Color.parseColor("#B56E09"),
                sparkPositiveColor = Color.parseColor("#0A8F5C"),
                sparkNegativeColor = Color.parseColor("#D13F49"),
            )
            WidgetStyle.PURE_LIGHT -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_pure_light,
                chipDrawable = R.drawable.bg_widget_chip_pure_light,
                refreshIcon = R.drawable.ic_widget_refresh_light,
                refreshTintOverride = Color.parseColor("#1D4ED8"),
                titleColor = Color.parseColor("#1D4ED8"),
                primaryTextColor = Color.parseColor("#0F172A"),
                secondaryTextColor = Color.parseColor("#475569"),
                gainColor = Color.parseColor("#047857"),
                lossColor = Color.parseColor("#BE123C"),
                offlineColor = Color.parseColor("#B45309"),
                sparkPositiveColor = Color.parseColor("#1D4ED8"),
                sparkNegativeColor = Color.parseColor("#BE123C"),
                glowEnabled = false,
            )
            WidgetStyle.MIDNIGHT_DARK -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_midnight,
                chipDrawable = R.drawable.bg_widget_chip_midnight,
                refreshIcon = R.drawable.ic_widget_refresh_aurora,
                refreshTintOverride = Color.parseColor("#22D3EE"),
                titleColor = Color.parseColor("#22D3EE"),
                primaryTextColor = Color.parseColor("#F1F5F9"),
                secondaryTextColor = Color.parseColor("#9FB0C7"),
                gainColor = Color.parseColor("#2DD4BF"),
                lossColor = Color.parseColor("#FB7185"),
                offlineColor = Color.parseColor("#FBBF24"),
                sparkPositiveColor = Color.parseColor("#22D3EE"),
                sparkNegativeColor = Color.parseColor("#FB7185"),
                glowEnabled = false,
            )
            WidgetStyle.MATERIAL_YOU -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_material,
                chipDrawable = R.drawable.bg_widget_chip_material,
                refreshIcon = R.drawable.ic_widget_refresh_light,
                refreshTintOverride = Color.parseColor("#6750A4"),
                titleColor = Color.parseColor("#6750A4"),
                primaryTextColor = Color.parseColor("#1D1B20"),
                secondaryTextColor = Color.parseColor("#49454F"),
                gainColor = Color.parseColor("#146C2E"),
                lossColor = Color.parseColor("#B3261E"),
                offlineColor = Color.parseColor("#B06000"),
                sparkPositiveColor = Color.parseColor("#6750A4"),
                sparkNegativeColor = Color.parseColor("#B3261E"),
                glowEnabled = false,
            )
            WidgetStyle.PRO_FINANCE -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_pro_finance,
                chipDrawable = R.drawable.bg_widget_chip_pro_finance,
                refreshIcon = R.drawable.ic_widget_refresh_sapphire,
                refreshTintOverride = Color.parseColor("#38BDF8"),
                titleColor = Color.parseColor("#38BDF8"),
                primaryTextColor = Color.parseColor("#F8FAFC"),
                secondaryTextColor = Color.parseColor("#A6B9D0"),
                gainColor = Color.parseColor("#34D399"),
                lossColor = Color.parseColor("#F87171"),
                offlineColor = Color.parseColor("#FBBF24"),
                sparkPositiveColor = Color.parseColor("#38BDF8"),
                sparkNegativeColor = Color.parseColor("#F87171"),
                glowEnabled = false,
            )
            WidgetStyle.AMOLED_BLACK -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_amoled,
                chipDrawable = R.drawable.bg_widget_chip_amoled,
                refreshIcon = R.drawable.ic_widget_refresh_aurora,
                refreshTintOverride = Color.parseColor("#00E5FF"),
                titleColor = Color.parseColor("#00E5FF"),
                primaryTextColor = Color.parseColor("#FFFFFF"),
                secondaryTextColor = Color.parseColor("#B3B8C2"),
                gainColor = Color.parseColor("#00E676"),
                lossColor = Color.parseColor("#FF5252"),
                offlineColor = Color.parseColor("#FFD740"),
                sparkPositiveColor = Color.parseColor("#00E5FF"),
                sparkNegativeColor = Color.parseColor("#FF5252"),
                glowEnabled = false,
            )
            WidgetStyle.AURORA_GRADIENT -> WidgetPalette(
                bgDrawable = R.drawable.bg_widget_aurora_solid,
                chipDrawable = R.drawable.bg_widget_chip_aurora_solid,
                refreshIcon = R.drawable.ic_widget_refresh_aurora,
                refreshTintOverride = Color.parseColor("#2DD4BF"),
                titleColor = Color.parseColor("#2DD4BF"),
                primaryTextColor = Color.parseColor("#F5F8FF"),
                secondaryTextColor = Color.parseColor("#B3C3DC"),
                gainColor = Color.parseColor("#34D399"),
                lossColor = Color.parseColor("#FB7185"),
                offlineColor = Color.parseColor("#FBBF24"),
                sparkPositiveColor = Color.parseColor("#2DD4BF"),
                sparkNegativeColor = Color.parseColor("#FB7185"),
                glowEnabled = false,
            )
        }

        private suspend fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            sizeOption: WidgetSizeOption,
        ) {
            val prefs = UserPreferencesRepository(context.applicationContext).getPreferencesOnce()
            val pair = prefs.widgetPair
            val locale = CurrencyCatalog.parseLocaleTag(prefs.preferredLocaleTag)
            val precision = prefs.precisionOverride
            val dao = FxDatabase.getInstance(context).fxDao()

            val directSnapshot = dao.getSnapshotOnce(pair.key)
            val history = dao.getHistoricalRatesOnce(pair.key)
            val liveTicks = dao.getRecentLiveTicksOnce(pair.key, limit = 48).sortedBy { it.fetchedAtMillis }
            val isOnline = NetworkMonitor(context).isCurrentlyOnline()
            val palette = paletteFor(prefs.widgetStyle)

            // Cross-rate fallback from cached USD snapshots if widget pair not yet directly fetched
            val resolvedRate = directSnapshot?.rate
                ?: history.lastOrNull()?.rate
                ?: run {
                    val usdMap = dao.getAllSnapshotsOnce()
                        .filter { it.baseCode == "USD" }
                        .associate { it.quoteCode to it.rate }
                    CrossRateEngine.computeCrossRate(pair, usdMap)?.rate ?: 0.0
                }
            val prevClose = directSnapshot?.previousCloseRate ?: resolvedRate
            val delta = resolvedRate - prevClose
            val deltaPct = if (prevClose > 0.0) (delta / prevClose) * 100.0 else 0.0
            val isPositive = delta >= 0.0

            val rateText = if (resolvedRate > 0.0) {
                CurrencyCatalog.formatRate(resolvedRate, pair, precisionOverride = precision, locale = locale)
            } else {
                "${pair.quoteInfo.symbol} --"
            }
            val deltaText = CurrencyCatalog.formatSignedDelta(delta, pair.quoteCode, locale = locale)
            val pctText = CurrencyCatalog.formatSignedPercent(deltaPct)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                1000 + sizeOption.ordinal * 10 + 1,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val receiverClass = when (sizeOption) {
                WidgetSizeOption.MINI_2X1 -> RupeePulseMiniWidgetProvider::class.java
                WidgetSizeOption.COMPACT_2X2 -> RupeePulseCompactWidgetProvider::class.java
                WidgetSizeOption.WIDE_4X2 -> RupeePulseWidgetProvider::class.java
            }
            val refreshIntent = Intent(context, receiverClass).apply {
                action = ACTION_REFRESH_RATE
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1000 + sizeOption.ordinal * 10 + 2,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val layoutRes = when (sizeOption) {
                WidgetSizeOption.MINI_2X1 -> R.layout.widget_fx_mini
                WidgetSizeOption.COMPACT_2X2 -> R.layout.widget_fx_compact
                WidgetSizeOption.WIDE_4X2 -> R.layout.widget_fx_tracker
            }

            val sparkBitmap: Bitmap? = when (sizeOption) {
                WidgetSizeOption.MINI_2X1 -> null
                WidgetSizeOption.COMPACT_2X2 -> {
                    val livePoints = buildCleanPoints(
                        primary = liveTicks.map { it.rate },
                        fallback = history.takeLast(7).map { it.rate },
                        currentRate = resolvedRate,
                        maxPoints = 22,
                    )
                    val livePositive = if (livePoints.size >= 2) livePoints.last() >= livePoints.first() else isPositive
                    renderSmoothChartBitmap(
                        values = livePoints,
                        strokeColor = if (livePositive) palette.sparkPositiveColor else palette.sparkNegativeColor,
                        referenceColor = palette.secondaryTextColor,
                        width = 300,
                        height = 110,
                        glowEnabled = palette.glowEnabled,
                    )
                }
                WidgetSizeOption.WIDE_4X2 -> {
                    val histPoints = buildCleanPoints(
                        primary = history.takeLast(24).map { it.rate },
                        fallback = liveTicks.map { it.rate },
                        currentRate = resolvedRate,
                        maxPoints = 24,
                    )
                    val histPositive = if (histPoints.size >= 2) histPoints.last() >= histPoints.first() else isPositive
                    renderSmoothChartBitmap(
                        values = histPoints,
                        strokeColor = if (histPositive) palette.sparkPositiveColor else palette.sparkNegativeColor,
                        referenceColor = palette.secondaryTextColor,
                        width = 360,
                        height = 128,
                        glowEnabled = palette.glowEnabled,
                    )
                }
            }

            val shortTime = directSnapshot?.let { FxAnalytics.formatTime(it.fetchedAtMillis).take(5) } ?: "--"
            val providerShort = directSnapshot?.source?.replace(" Live", "") ?: ""

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, layoutRes)

                views.setInt(R.id.widget_root, "setBackgroundResource", palette.bgDrawable)
                views.setInt(R.id.widget_refresh_btn, "setBackgroundResource", palette.chipDrawable)
                views.setImageViewResource(R.id.widget_refresh_btn, palette.refreshIcon)
                if (palette.refreshTintOverride != null) {
                    views.setInt(R.id.widget_refresh_btn, "setColorFilter", palette.refreshTintOverride)
                } else {
                    views.setInt(R.id.widget_refresh_btn, "setColorFilter", Color.TRANSPARENT)
                }
                views.setTextColor(R.id.widget_title, palette.titleColor)
                views.setTextColor(R.id.widget_rate_text, palette.primaryTextColor)

                when (sizeOption) {
                    WidgetSizeOption.MINI_2X1 -> {
                        views.setTextViewText(R.id.widget_title, pair.displayLabel)
                        views.setTextViewText(R.id.widget_rate_text, rateText)
                        views.setTextViewText(
                            R.id.widget_delta_text,
                            if (resolvedRate > 0.0 && prefs.widgetShowDelta) pctText else "",
                        )
                        views.setTextColor(
                            R.id.widget_delta_text,
                            if (isPositive) palette.gainColor else palette.lossColor,
                        )
                    }

                    WidgetSizeOption.COMPACT_2X2 -> {
                        views.setTextViewText(R.id.widget_title, pair.slashLabel)
                        views.setTextViewText(R.id.widget_rate_text, rateText)
                        views.setTextViewText(
                            R.id.widget_delta_text,
                            when {
                                resolvedRate <= 0.0 -> "Tap refresh"
                                !prefs.widgetShowDelta -> ""
                                else -> "$pctText ($deltaText)"
                            },
                        )
                        views.setTextColor(
                            R.id.widget_delta_text,
                            if (resolvedRate <= 0.0) palette.secondaryTextColor else if (isPositive) palette.gainColor else palette.lossColor,
                        )

                        val badgeText = buildString {
                            append(if (isOnline) "LIVE" else "OFFLINE")
                            if (prefs.widgetShowTimestamp) append(" · $shortTime")
                            if (prefs.widgetShowProvider && providerShort.isNotBlank()) append(" · $providerShort")
                        }
                        views.setTextViewText(R.id.widget_status_badge, badgeText)
                        views.setTextColor(
                            R.id.widget_status_badge,
                            if (isOnline) palette.secondaryTextColor else palette.offlineColor,
                        )
                        if (sparkBitmap != null) {
                            views.setImageViewBitmap(R.id.widget_sparkline_image, sparkBitmap)
                        }
                    }

                    WidgetSizeOption.WIDE_4X2 -> {
                        views.setInt(R.id.widget_status_badge, "setBackgroundResource", palette.chipDrawable)
                        views.setTextViewText(R.id.widget_title, "RUPEEPULSE · ${pair.displayLabel}")
                        views.setTextViewText(
                            R.id.widget_status_badge,
                            if (isOnline) "LIVE" else "OFFLINE",
                        )
                        views.setTextColor(
                            R.id.widget_status_badge,
                            if (isOnline) palette.titleColor else palette.offlineColor,
                        )

                        views.setTextViewText(R.id.widget_rate_text, rateText)
                        views.setTextViewText(
                            R.id.widget_delta_text,
                            when {
                                resolvedRate <= 0.0 -> "Tap refresh to load"
                                !prefs.widgetShowDelta -> ""
                                else -> "$deltaText ($pctText)"
                            },
                        )
                        views.setTextColor(
                            R.id.widget_delta_text,
                            if (resolvedRate <= 0.0) palette.secondaryTextColor else if (isPositive) palette.gainColor else palette.lossColor,
                        )

                        val refBaseAmount = pair.baseInfo.quickPresets.firstOrNull() ?: 100.0
                        views.setTextViewText(
                            R.id.widget_inverse_text,
                            if (resolvedRate > 0.0) {
                                "${CurrencyCatalog.formatAmount(refBaseAmount, pair.baseCode, decimalsOverride = 0, locale = locale)} = ${
                                    CurrencyCatalog.formatAmount(resolvedRate * refBaseAmount, pair.quoteCode, decimalsOverride = 0, locale = locale)
                                }"
                            } else pair.displayLabel,
                        )
                        val footer = buildString {
                            if (prefs.widgetShowTimestamp && directSnapshot != null) {
                                append("Synced ${FxAnalytics.formatSyncTimestamp(directSnapshot.fetchedAtMillis)}")
                            } else if (directSnapshot == null) {
                                append("Tap to open RupeePulse")
                            }
                            if (prefs.widgetShowProvider && providerShort.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(providerShort)
                            }
                        }
                        views.setTextViewText(R.id.widget_updated_text, footer)
                        views.setTextColor(R.id.widget_updated_text, palette.secondaryTextColor)
                        views.setTextColor(R.id.widget_inverse_text, palette.primaryTextColor)
                        if (sparkBitmap != null) {
                            views.setImageViewBitmap(R.id.widget_sparkline_image, sparkBitmap)
                        }
                    }
                }

                views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildCleanPoints(
            primary: List<Double>,
            fallback: List<Double>,
            currentRate: Double,
            maxPoints: Int,
        ): List<Double> {
            val base = if (primary.size >= 4) primary else fallback
            val filtered = sanitizeOutliers(base).toMutableList()
            val eps = (currentRate * 0.00002).coerceAtLeast(0.00001)
            if (currentRate > 0.0 && (filtered.isEmpty() || abs(filtered.last() - currentRate) > eps)) {
                filtered.add(currentRate)
            }
            return downsampleTo(filtered, maxPoints)
        }

        private fun sanitizeOutliers(values: List<Double>): List<Double> {
            val valid = values.filter { it.isFinite() && it > 0.0 }
            if (valid.size < 3) return valid
            val sorted = valid.sorted()
            val median = sorted[sorted.size / 2]
            return valid.filter { abs(it - median) / median < 0.10 }
        }

        private fun downsampleTo(values: List<Double>, maxPoints: Int): List<Double> {
            if (values.size <= maxPoints) return values
            val step = (values.size - 1).toDouble() / (maxPoints - 1)
            return List(maxPoints) { i ->
                values[(i * step).toInt().coerceIn(0, values.lastIndex)]
            }
        }

        private fun renderSmoothChartBitmap(
            values: List<Double>,
            strokeColor: Int,
            referenceColor: Int,
            width: Int,
            height: Int,
            glowEnabled: Boolean = true,
        ): Bitmap {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            if (values.size < 2) return bitmap

            val rawMin = values.min()
            val rawMax = values.max()
            val mid = (rawMin + rawMax) / 2.0
            val effectiveSpan = maxOf(rawMax - rawMin, mid * 0.0025, 0.0001)
            val paddedMin = mid - effectiveSpan * 0.62
            val paddedMax = mid + effectiveSpan * 0.62
            val paddedSpan = paddedMax - paddedMin

            val padX = 14f
            val padY = 14f
            val drawW = width - padX * 2
            val drawH = height - padY * 2

            fun xFor(idx: Int) = padX + (idx.toFloat() / (values.size - 1)) * drawW
            fun yFor(v: Double): Float {
                val norm = ((v - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
                return padY + drawH * (1f - norm)
            }

            val openY = yFor(values.first())
            val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.argb(65, Color.red(referenceColor), Color.green(referenceColor), Color.blue(referenceColor))
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
            }
            canvas.drawLine(padX, openY, width - padX, openY, refPaint)

            val coords = values.mapIndexed { idx, v -> xFor(idx) to yFor(v) }
            val linePath = Path().apply {
                moveTo(coords.first().first, coords.first().second)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val ctrlX = (prev.first + curr.first) / 2f
                    cubicTo(ctrlX, prev.second, ctrlX, curr.second, curr.first, curr.second)
                }
            }

            val fillPath = Path(linePath).apply {
                lineTo(coords.last().first, height - padY)
                lineTo(coords.first().first, height - padY)
                close()
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, padY, 0f, height - padY,
                    Color.argb(102, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawPath(fillPath, fillPaint)

            if (glowEnabled) {
                val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = Color.argb(56, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor))
                    strokeWidth = 14f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(linePath, outerGlowPaint)
            }

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = strokeColor
                strokeWidth = 4.5f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(linePath, linePaint)

            val lastX = coords.last().first
            val lastY = coords.last().second
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = strokeColor
            }
            canvas.drawCircle(lastX, lastY, 7f, dotPaint)
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.argb(230, 255, 255, 255)
                strokeWidth = 1.8f
            }
            canvas.drawCircle(lastX, lastY, 7f, rimPaint)
            return bitmap
        }
    }
}
