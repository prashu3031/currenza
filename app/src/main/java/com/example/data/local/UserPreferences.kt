package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.fxPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "rupee_pulse_prefs"
)

enum class ThemeFamily(
    val key: String,
    val label: String,
    val subtitle: String,
    val supportsLightDarkToggle: Boolean,
    val isDarkOnly: Boolean,
    val isLightOnly: Boolean,
) {
    LIQUID_GLASS(
        key = "liquid_glass",
        label = "Liquid Glass",
        subtitle = "Frosted translucent cards & subtle glow",
        supportsLightDarkToggle = false,
        isDarkOnly = true,
        isLightOnly = false,
    ),
    PURE_LIGHT(
        key = "pure_light",
        label = "Pure Light",
        subtitle = "Crisp white cards & navy typography",
        supportsLightDarkToggle = false,
        isDarkOnly = false,
        isLightOnly = true,
    ),
    MIDNIGHT_DARK(
        key = "midnight_dark",
        label = "Midnight Dark",
        subtitle = "Deep navy slate with cyan highlights",
        supportsLightDarkToggle = false,
        isDarkOnly = true,
        isLightOnly = false,
    ),
    MATERIAL_YOU(
        key = "material_you",
        label = "Material You",
        subtitle = "Dynamic Android Material 3 tones",
        supportsLightDarkToggle = true,
        isDarkOnly = false,
        isLightOnly = false,
    ),
    PROFESSIONAL_FINANCE(
        key = "professional_finance",
        label = "Pro Finance",
        subtitle = "Institutional banking clarity & precision",
        supportsLightDarkToggle = true,
        isDarkOnly = false,
        isLightOnly = false,
    ),
    AMOLED_BLACK(
        key = "amoled_black",
        label = "AMOLED Black",
        subtitle = "True #000000 OLED canvas & high contrast",
        supportsLightDarkToggle = false,
        isDarkOnly = true,
        isLightOnly = false,
    ),
    AURORA_GRADIENT(
        key = "aurora_gradient",
        label = "Aurora Gradient",
        subtitle = "Atmospheric teal-blue-purple over solid cards",
        supportsLightDarkToggle = false,
        isDarkOnly = true,
        isLightOnly = false,
    ),
    ;

    companion object {
        fun fromKey(key: String?): ThemeFamily =
            entries.firstOrNull { it.key == key } ?: LIQUID_GLASS
    }
}

enum class AppearanceMode(val key: String, val label: String) {
    SYSTEM("system", "Follow System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    ;

    companion object {
        fun fromKey(key: String?): AppearanceMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppThemePreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val defaultWidgetStyle: WidgetStyle,
) {
    LIQUID_AURORA(
        key = "liquid_aurora",
        label = "Aurora",
        subtitle = "Prismatic teal & obsidian 3D glass",
        defaultWidgetStyle = WidgetStyle.LIQUID_AURORA,
    ),
    CLEAR_GLASS(
        key = "clear_glass",
        label = "Clear",
        subtitle = "Crystal-clear frosted prism glass",
        defaultWidgetStyle = WidgetStyle.GLASS,
    ),
    EMERALD_PRISM(
        key = "emerald_prism",
        label = "Emerald",
        subtitle = "Sovereign jade & champagne glass",
        defaultWidgetStyle = WidgetStyle.EMERALD,
    ),
    SAPPHIRE_FROST(
        key = "sapphire_frost",
        label = "Sapphire",
        subtitle = "Midnight ocean & ice-blue glass",
        defaultWidgetStyle = WidgetStyle.SAPPHIRE,
    ),
    ROSE_QUARTZ(
        key = "rose_quartz",
        label = "Rose",
        subtitle = "Velvet plum & sunset rose glass",
        defaultWidgetStyle = WidgetStyle.ROSE_QUARTZ,
    ),
    ;

    companion object {
        fun fromKey(key: String?): AppThemePreset =
            entries.firstOrNull { it.key == key } ?: LIQUID_AURORA
    }
}

enum class WidgetStyle(val key: String, val label: String) {
    LIQUID_AURORA("liquid_aurora", "Aurora Glass"),
    GLASS("glass", "Clear Glass"),
    EMERALD("emerald", "Emerald Glass"),
    SAPPHIRE("sapphire", "Sapphire Glass"),
    ROSE_QUARTZ("rose_quartz", "Rose Glass"),
    LIGHT("light", "Pearl Glass"),
    PURE_LIGHT("pure_light", "Pure Light"),
    MIDNIGHT_DARK("midnight_dark", "Midnight"),
    MATERIAL_YOU("material_you", "Material 3"),
    PRO_FINANCE("pro_finance", "Pro Finance"),
    AMOLED_BLACK("amoled_black", "AMOLED"),
    AURORA_GRADIENT("aurora_gradient", "Aurora Solid"),
    ;

    companion object {
        fun fromKey(key: String?): WidgetStyle = when (key) {
            "obsidian_gold" -> LIQUID_AURORA
            else -> entries.firstOrNull { it.key == key } ?: LIQUID_AURORA
        }

        fun defaultFor(family: ThemeFamily, liquidPreset: AppThemePreset, isDark: Boolean): WidgetStyle =
            when (family) {
                ThemeFamily.LIQUID_GLASS -> liquidPreset.defaultWidgetStyle
                ThemeFamily.PURE_LIGHT -> PURE_LIGHT
                ThemeFamily.MIDNIGHT_DARK -> MIDNIGHT_DARK
                ThemeFamily.MATERIAL_YOU -> MATERIAL_YOU
                ThemeFamily.PROFESSIONAL_FINANCE -> if (isDark) PRO_FINANCE else PURE_LIGHT
                ThemeFamily.AMOLED_BLACK -> AMOLED_BLACK
                ThemeFamily.AURORA_GRADIENT -> AURORA_GRADIENT
            }
    }
}

enum class WatchlistDisplayStyle(val key: String, val label: String) {
    COMPACT_LIST("compact_list", "Compact List"),
    SMALL_CARDS("small_cards", "Small Cards"),
    ;

    companion object {
        fun fromKey(key: String?): WatchlistDisplayStyle =
            entries.firstOrNull { it.key == key } ?: COMPACT_LIST
    }
}

data class UserFxPreferences(
    val selectedBaseCode: String = "USD",
    val selectedQuoteCode: String = "INR",
    val comparisonBaseCode: String = "EUR",
    val comparisonQuoteCode: String = "USD",
    val favoritePairKeys: List<String> = CurrencyCatalog.DEFAULT_FAVORITES,
    val watchlistDisplayStyle: WatchlistDisplayStyle = WatchlistDisplayStyle.COMPACT_LIST,
    val autoPollEnabled: Boolean = true,
    val refreshIntervalSeconds: Int = 30,
    val targetRate: Double = 0.0,
    val transferFeePercent: Double = 0.0,
    val fixedTransferFeeBase: Double = 0.0,
    val benchmarkMarkupPercent: Double = 3.5,
    val defaultPrecision: Int = -1, // -1 means auto per currency pair
    val preferredLocaleTag: String = "SYSTEM",
    val themeFamily: ThemeFamily = ThemeFamily.LIQUID_GLASS,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val appTheme: AppThemePreset = AppThemePreset.LIQUID_AURORA,
    val widgetStyle: WidgetStyle = WidgetStyle.LIQUID_AURORA,
    val widgetBaseCode: String = "USD",
    val widgetQuoteCode: String = "INR",
    val widgetRefreshMinutes: Int = 30,
    val widgetShowDelta: Boolean = true,
    val widgetShowTimestamp: Boolean = true,
    val widgetShowProvider: Boolean = false,
    val preferredFeedSource: String = "AUTO",
    val configuredProviderIds: Set<String> = emptySet(),
    val providerKeyHints: Map<String, String> = emptyMap(),
) {
    val selectedPair: CurrencyPair
        get() = CurrencyPair.fromKey("${selectedBaseCode}_$selectedQuoteCode")

    val comparisonPair: CurrencyPair
        get() = CurrencyPair.fromKey("${comparisonBaseCode}_$comparisonQuoteCode")

    val widgetPair: CurrencyPair
        get() = CurrencyPair.fromKey("${widgetBaseCode}_$widgetQuoteCode")

    val precisionOverride: Int?
        get() = if (defaultPrecision in 0..6) defaultPrecision else null
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val SELECTED_BASE = stringPreferencesKey("selected_base_currency")
        val SELECTED_QUOTE = stringPreferencesKey("selected_quote_currency")
        val COMP_BASE = stringPreferencesKey("comparison_base_currency")
        val COMP_QUOTE = stringPreferencesKey("comparison_quote_currency")
        val FAVORITES = stringSetPreferencesKey("favorite_pair_keys")
        val FAVORITES_ORDER = stringPreferencesKey("favorite_pair_order_csv")
        val WATCHLIST_STYLE = stringPreferencesKey("watchlist_display_style_v1")
        val AUTO_POLL = booleanPreferencesKey("auto_poll_enabled")
        val REFRESH_SECONDS = intPreferencesKey("refresh_interval_seconds")
        val TARGET_RATE = doublePreferencesKey("target_rate")
        val TRANSFER_FEE = doublePreferencesKey("transfer_fee_percent")
        val FIXED_FEE = doublePreferencesKey("fixed_transfer_fee_base")
        val BENCHMARK_MARKUP = doublePreferencesKey("benchmark_markup_percent")
        val DEFAULT_PRECISION = intPreferencesKey("default_precision")
        val LOCALE_TAG = stringPreferencesKey("preferred_locale_tag")
        val THEME_FAMILY = stringPreferencesKey("theme_family_v1")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode_v1")
        val APP_THEME = stringPreferencesKey("app_theme_preset_v1")
        val WIDGET_STYLE = stringPreferencesKey("widget_style_v2")
        val WIDGET_BASE = stringPreferencesKey("widget_base_currency")
        val WIDGET_QUOTE = stringPreferencesKey("widget_quote_currency")
        val WIDGET_REFRESH_MIN = intPreferencesKey("widget_refresh_minutes")
        val WIDGET_SHOW_DELTA = booleanPreferencesKey("widget_show_delta")
        val WIDGET_SHOW_TIMESTAMP = booleanPreferencesKey("widget_show_timestamp")
        val WIDGET_SHOW_PROVIDER = booleanPreferencesKey("widget_show_provider")
        val PREFERRED_FEED = stringPreferencesKey("preferred_feed_source_v3")
        val PROVIDER_KEY_WISE = stringPreferencesKey("provider_api_key_wise_v1")
        val PROVIDER_KEY_REMITLY = stringPreferencesKey("provider_api_key_remitly_v1")
        val PROVIDER_KEY_WU = stringPreferencesKey("provider_api_key_western_union_v1")

        fun keyForProvider(providerId: String) = when (providerId) {
            "wise" -> PROVIDER_KEY_WISE
            "remitly" -> PROVIDER_KEY_REMITLY
            "western_union" -> PROVIDER_KEY_WU
            else -> null
        }
    }

    val preferencesFlow: Flow<UserFxPreferences> = context.fxPreferencesStore.data.map { prefs ->
        val orderedCsv = prefs[Keys.FAVORITES_ORDER]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() && it.contains("_") }
            ?.distinct()
        val rawFavs = if (!orderedCsv.isNullOrEmpty()) {
            orderedCsv
        } else {
            prefs[Keys.FAVORITES]?.toList()?.sorted()
        }
        val base = prefs[Keys.SELECTED_BASE]?.takeIf { CurrencyCatalog.isSupported(it) } ?: "USD"
        val quote = prefs[Keys.SELECTED_QUOTE]?.takeIf { CurrencyCatalog.isSupported(it) && it != base }
            ?: if (base == "INR") "USD" else "INR"
        val wBase = prefs[Keys.WIDGET_BASE]?.takeIf { CurrencyCatalog.isSupported(it) } ?: base
        val wQuote = prefs[Keys.WIDGET_QUOTE]?.takeIf { CurrencyCatalog.isSupported(it) && it != wBase }
            ?: if (wBase == "INR") "USD" else "INR"
        val cBase = prefs[Keys.COMP_BASE]?.takeIf { CurrencyCatalog.isSupported(it) } ?: "EUR"
        val cQuote = prefs[Keys.COMP_QUOTE]?.takeIf { CurrencyCatalog.isSupported(it) && it != cBase }
            ?: if (cBase == "USD") "INR" else "USD"

        UserFxPreferences(
            selectedBaseCode = base,
            selectedQuoteCode = quote,
            comparisonBaseCode = cBase,
            comparisonQuoteCode = cQuote,
            favoritePairKeys = if (rawFavs.isNullOrEmpty()) CurrencyCatalog.DEFAULT_FAVORITES else rawFavs,
            watchlistDisplayStyle = WatchlistDisplayStyle.fromKey(prefs[Keys.WATCHLIST_STYLE]),
            autoPollEnabled = prefs[Keys.AUTO_POLL] ?: true,
            refreshIntervalSeconds = (prefs[Keys.REFRESH_SECONDS] ?: 30).coerceIn(15, 300),
            targetRate = prefs[Keys.TARGET_RATE] ?: 0.0,
            transferFeePercent = prefs[Keys.TRANSFER_FEE] ?: 0.0,
            fixedTransferFeeBase = prefs[Keys.FIXED_FEE] ?: 0.0,
            benchmarkMarkupPercent = prefs[Keys.BENCHMARK_MARKUP] ?: 3.5,
            defaultPrecision = prefs[Keys.DEFAULT_PRECISION] ?: -1,
            preferredLocaleTag = prefs[Keys.LOCALE_TAG] ?: "SYSTEM",
            themeFamily = ThemeFamily.fromKey(prefs[Keys.THEME_FAMILY]),
            appearanceMode = AppearanceMode.fromKey(prefs[Keys.APPEARANCE_MODE]),
            appTheme = AppThemePreset.fromKey(prefs[Keys.APP_THEME]),
            widgetStyle = WidgetStyle.fromKey(prefs[Keys.WIDGET_STYLE]),
            widgetBaseCode = wBase,
            widgetQuoteCode = wQuote,
            widgetRefreshMinutes = (prefs[Keys.WIDGET_REFRESH_MIN] ?: 30).coerceIn(15, 1440),
            widgetShowDelta = prefs[Keys.WIDGET_SHOW_DELTA] ?: true,
            widgetShowTimestamp = prefs[Keys.WIDGET_SHOW_TIMESTAMP] ?: true,
            widgetShowProvider = prefs[Keys.WIDGET_SHOW_PROVIDER] ?: false,
            preferredFeedSource = prefs[Keys.PREFERRED_FEED] ?: "AUTO",
            configuredProviderIds = buildSet {
                if (!prefs[Keys.PROVIDER_KEY_WISE].isNullOrBlank()) add("wise")
                if (!prefs[Keys.PROVIDER_KEY_REMITLY].isNullOrBlank()) add("remitly")
                if (!prefs[Keys.PROVIDER_KEY_WU].isNullOrBlank()) add("western_union")
            },
            providerKeyHints = buildMap {
                prefs[Keys.PROVIDER_KEY_WISE]?.takeIf { it.isNotBlank() }?.let {
                    put("wise", maskKeyHint(it))
                }
                prefs[Keys.PROVIDER_KEY_REMITLY]?.takeIf { it.isNotBlank() }?.let {
                    put("remitly", maskKeyHint(it))
                }
                prefs[Keys.PROVIDER_KEY_WU]?.takeIf { it.isNotBlank() }?.let {
                    put("western_union", maskKeyHint(it))
                }
            },
        )
    }

    private fun maskKeyHint(rawKey: String): String {
        val trimmed = rawKey.trim()
        return if (trimmed.length <= 4) "••••" else "••••${trimmed.takeLast(4)}"
    }

    suspend fun getPreferencesOnce(): UserFxPreferences = preferencesFlow.first()

    suspend fun getWidgetStyleOnce(): WidgetStyle = preferencesFlow.first().widgetStyle

    suspend fun getPreferredFeedOnce(): String = preferencesFlow.first().preferredFeedSource

    suspend fun setSelectedPair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        context.fxPreferencesStore.edit {
            it[Keys.SELECTED_BASE] = pair.baseCode
            it[Keys.SELECTED_QUOTE] = pair.quoteCode
        }
    }

    suspend fun setComparisonPair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        context.fxPreferencesStore.edit {
            it[Keys.COMP_BASE] = pair.baseCode
            it[Keys.COMP_QUOTE] = pair.quoteCode
        }
    }

    suspend fun toggleFavoritePair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        context.fxPreferencesStore.edit { prefs ->
            val current = readOrderedFavorites(prefs).toMutableList()
            if (current.contains(pair.key)) {
                if (current.size > 1) current.remove(pair.key)
            } else {
                current.add(pair.key)
            }
            prefs[Keys.FAVORITES_ORDER] = current.joinToString(",")
            prefs[Keys.FAVORITES] = current.toSet()
        }
    }

    suspend fun addFavoritePair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        context.fxPreferencesStore.edit { prefs ->
            val current = readOrderedFavorites(prefs).toMutableList()
            if (!current.contains(pair.key)) {
                current.add(pair.key)
                prefs[Keys.FAVORITES_ORDER] = current.joinToString(",")
                prefs[Keys.FAVORITES] = current.toSet()
            }
        }
    }

    suspend fun removeFavoritePair(pairKey: String) {
        context.fxPreferencesStore.edit { prefs ->
            val current = readOrderedFavorites(prefs).toMutableList()
            if (current.size > 1 && current.remove(pairKey)) {
                prefs[Keys.FAVORITES_ORDER] = current.joinToString(",")
                prefs[Keys.FAVORITES] = current.toSet()
            }
        }
    }

    suspend fun moveFavoritePair(pairKey: String, delta: Int) {
        context.fxPreferencesStore.edit { prefs ->
            val current = readOrderedFavorites(prefs).toMutableList()
            val index = current.indexOf(pairKey)
            if (index == -1) return@edit
            val target = (index + delta).coerceIn(0, current.lastIndex)
            if (target == index) return@edit
            val item = current.removeAt(index)
            current.add(target, item)
            prefs[Keys.FAVORITES_ORDER] = current.joinToString(",")
            prefs[Keys.FAVORITES] = current.toSet()
        }
    }

    suspend fun moveFavoritePairToTop(pairKey: String) {
        context.fxPreferencesStore.edit { prefs ->
            val current = readOrderedFavorites(prefs).toMutableList()
            if (!current.remove(pairKey)) return@edit
            current.add(0, pairKey)
            prefs[Keys.FAVORITES_ORDER] = current.joinToString(",")
            prefs[Keys.FAVORITES] = current.toSet()
        }
    }

    suspend fun setFavoritePairOrder(orderedKeys: List<String>) {
        val cleaned = orderedKeys
            .map { it.trim() }
            .filter { key ->
                val parts = key.split("_")
                parts.size == 2 && CurrencyCatalog.isValidPair(parts[0], parts[1])
            }
            .distinct()
        if (cleaned.isEmpty()) return
        context.fxPreferencesStore.edit { prefs ->
            prefs[Keys.FAVORITES_ORDER] = cleaned.joinToString(",")
            prefs[Keys.FAVORITES] = cleaned.toSet()
        }
    }

    suspend fun setWatchlistDisplayStyle(style: WatchlistDisplayStyle) {
        context.fxPreferencesStore.edit { it[Keys.WATCHLIST_STYLE] = style.key }
    }

    private fun readOrderedFavorites(prefs: Preferences): List<String> {
        val ordered = prefs[Keys.FAVORITES_ORDER]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() && it.contains("_") }
            ?.distinct()
        if (!ordered.isNullOrEmpty()) return ordered
        val legacy = prefs[Keys.FAVORITES]?.toList()?.sorted()
        return if (!legacy.isNullOrEmpty()) legacy else CurrencyCatalog.DEFAULT_FAVORITES
    }

    suspend fun setAutoPoll(enabled: Boolean) {
        context.fxPreferencesStore.edit { it[Keys.AUTO_POLL] = enabled }
    }

    suspend fun setRefreshIntervalSeconds(seconds: Int) {
        context.fxPreferencesStore.edit { it[Keys.REFRESH_SECONDS] = seconds.coerceIn(15, 300) }
    }

    suspend fun setTargetRate(rate: Double) {
        context.fxPreferencesStore.edit { it[Keys.TARGET_RATE] = rate }
    }

    suspend fun setTransferFee(percent: Double) {
        context.fxPreferencesStore.edit { it[Keys.TRANSFER_FEE] = percent.coerceIn(0.0, 20.0) }
    }

    suspend fun setFixedTransferFee(amount: Double) {
        context.fxPreferencesStore.edit { it[Keys.FIXED_FEE] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setBenchmarkMarkup(percent: Double) {
        context.fxPreferencesStore.edit { it[Keys.BENCHMARK_MARKUP] = percent.coerceIn(0.0, 20.0) }
    }

    suspend fun setDefaultPrecision(precision: Int) {
        context.fxPreferencesStore.edit { it[Keys.DEFAULT_PRECISION] = precision.coerceIn(-1, 6) }
    }

    suspend fun setPreferredLocaleTag(tag: String) {
        context.fxPreferencesStore.edit { it[Keys.LOCALE_TAG] = tag }
    }

    suspend fun setThemeFamily(
        family: ThemeFamily,
        syncWidget: Boolean = true,
        isDark: Boolean = true,
    ) {
        context.fxPreferencesStore.edit { prefs ->
            prefs[Keys.THEME_FAMILY] = family.key
            if (syncWidget) {
                val liquid = AppThemePreset.fromKey(prefs[Keys.APP_THEME])
                prefs[Keys.WIDGET_STYLE] = WidgetStyle.defaultFor(family, liquid, isDark).key
            }
        }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.fxPreferencesStore.edit { it[Keys.APPEARANCE_MODE] = mode.key }
    }

    suspend fun setAppTheme(theme: AppThemePreset, syncWidget: Boolean = true) {
        context.fxPreferencesStore.edit {
            it[Keys.THEME_FAMILY] = ThemeFamily.LIQUID_GLASS.key
            it[Keys.APP_THEME] = theme.key
            if (syncWidget) {
                it[Keys.WIDGET_STYLE] = theme.defaultWidgetStyle.key
            }
        }
    }

    suspend fun setWidgetStyle(style: WidgetStyle) {
        context.fxPreferencesStore.edit { it[Keys.WIDGET_STYLE] = style.key }
    }

    suspend fun setWidgetPair(pair: CurrencyPair) {
        if (pair.isSameCurrency) return
        context.fxPreferencesStore.edit {
            it[Keys.WIDGET_BASE] = pair.baseCode
            it[Keys.WIDGET_QUOTE] = pair.quoteCode
        }
    }

    suspend fun setWidgetRefreshMinutes(minutes: Int) {
        context.fxPreferencesStore.edit { it[Keys.WIDGET_REFRESH_MIN] = minutes.coerceIn(15, 1440) }
    }

    suspend fun setWidgetDisplayPrefs(
        showDelta: Boolean,
        showTimestamp: Boolean,
        showProvider: Boolean,
    ) {
        context.fxPreferencesStore.edit {
            it[Keys.WIDGET_SHOW_DELTA] = showDelta
            it[Keys.WIDGET_SHOW_TIMESTAMP] = showTimestamp
            it[Keys.WIDGET_SHOW_PROVIDER] = showProvider
        }
    }

    suspend fun setPreferredFeedSource(sourceKey: String) {
        context.fxPreferencesStore.edit { it[Keys.PREFERRED_FEED] = sourceKey }
    }

    suspend fun saveProviderApiKey(providerId: String, apiKey: String) {
        val prefKey = Keys.keyForProvider(providerId) ?: return
        val cleaned = apiKey.trim()
        context.fxPreferencesStore.edit { prefs ->
            if (cleaned.isEmpty()) {
                prefs.remove(prefKey)
            } else {
                prefs[prefKey] = cleaned
            }
        }
    }

    suspend fun clearProviderApiKey(providerId: String) {
        val prefKey = Keys.keyForProvider(providerId) ?: return
        context.fxPreferencesStore.edit { prefs ->
            prefs.remove(prefKey)
        }
    }
}
