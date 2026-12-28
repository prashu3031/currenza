package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import com.example.alerts.RateAlertNotifier
import com.example.data.local.AppThemePreset
import com.example.data.local.RateAlertEntity
import com.example.data.local.ThemeFamily
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.ProviderIntegrationStatus
import com.example.domain.RemittanceCalculator
import com.example.ui.FxUiState
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import java.util.Locale

@Composable
fun AlertsManagerSheetContent(
    uiState: FxUiState,
    onAddAlert: (CurrencyPair, Double, String, String) -> Unit,
    onToggleAlert: (RateAlertEntity, Boolean) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current
    val pair = uiState.selectedPair

    var hasNotifPerm by remember {
        mutableStateOf(RateAlertNotifier.hasNotificationPermission(context))
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    var direction by remember { mutableStateOf("ABOVE") }
    var thresholdText by remember(pair.key, uiState.currentRate) {
        mutableStateOf(
            if (uiState.currentRate > 0.0) {
                val decimals = CurrencyCatalog.recommendedRateDecimals(pair, uiState.currentRate)
                String.format(Locale.US, "%.${decimals}f", uiState.currentRate * 1.005)
            } else {
                ""
            }
        )
    }
    var noteText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassOrbButton(
                onClick = {},
                icon = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                highlighted = true,
                visualSize = 40.dp,
                iconSize = 20.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Target Rate Alerts",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Text(
                    text = "Multiple thresholds per pair · duplicate suppression active",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )
            }
        }

        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fxColors.offlineAmber.copy(alpha = 0.14f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Notifications are disabled. Allow permission to receive target alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPill(
                        isActive = true,
                        onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.testTag("request_notif_permission_button"),
                    ) {
                        Text(
                            text = "Allow",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Create alert card
        LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "New alert for ${pair.baseInfo.flag} ${pair.slashLabel}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ABOVE" to "At or Above ≥", "BELOW" to "At or Below ≤").forEach { (key, label) ->
                        LiquidGlassPill(
                            isActive = direction == key,
                            onClick = { direction = key },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alert_dir_${key.lowercase()}"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (direction == key) glass.textPrimary else glass.textSecondary,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 12) thresholdText = cleaned
                    },
                    label = { Text("Target rate (${pair.quoteCode} per 1 ${pair.baseCode})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(tokens.inputCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.inputFocusedBorder,
                        unfocusedBorderColor = tokens.inputBorder,
                        focusedContainerColor = tokens.inputBg,
                        unfocusedContainerColor = tokens.inputBg,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_threshold_input"),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 48) noteText = it },
                    label = { Text("Optional note (e.g. Tuition transfer)") },
                    singleLine = true,
                    shape = RoundedCornerShape(tokens.inputCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.inputFocusedBorder,
                        unfocusedBorderColor = tokens.inputBorder,
                        focusedContainerColor = tokens.inputBg,
                        unfocusedContainerColor = tokens.inputBg,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                LiquidGlassPill(
                    isActive = true,
                    cornerRadius = 16.dp,
                    onClick = {
                        val value = thresholdText.toDoubleOrNull() ?: 0.0
                        if (value > 0.0) {
                            onAddAlert(pair, value, direction, noteText)
                            noteText = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_alert_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAlert,
                            contentDescription = null,
                            tint = glass.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save Target Alert",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                        )
                    }
                }
            }
        }

        // Honest Android background limitations notice
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.surfaceSubtle)
                .border(0.8.dp, tokens.borderSubtle, RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = glass.accentGlow,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Background checks run via Android WorkManager (minimum 15-min interval, subject to Doze/battery optimization). Instant live checks run while the app is open. Each alert has a 6-hour cooldown to avoid duplicate spam.",
                style = MaterialTheme.typography.labelSmall,
                color = glass.textSecondary,
            )
        }

        // Saved alerts list
        if (uiState.alerts.isEmpty()) {
            Text(
                text = "No target alerts saved yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textSecondary,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            uiState.alerts.forEach { alert ->
                val aPair = CurrencyPair(alert.baseCode, alert.quoteCode)
                LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${aPair.baseInfo.flag} ${aPair.slashLabel} ${if (alert.direction == "BELOW") "≤" else "≥"} ${
                                    CurrencyCatalog.formatRate(alert.thresholdRate, aPair, locale = uiState.preferredLocale)
                                }",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = glass.textPrimary,
                            )
                            val metaText = buildString {
                                if (alert.note.isNotBlank()) append("${alert.note} · ")
                                if (alert.lastTriggeredAtMillis > 0L) {
                                    append("Triggered ${com.example.domain.FxAnalytics.formatSyncTimestamp(alert.lastTriggeredAtMillis)}")
                                } else {
                                    append("Monitoring")
                                }
                            }
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary,
                            )
                        }
                        Switch(
                            checked = alert.enabled,
                            onCheckedChange = { onToggleAlert(alert, it) },
                        )
                        IconButton(onClick = { onDeleteAlert(alert.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete alert",
                                tint = fxColors.loss,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSheetContent(
    uiState: FxUiState,
    onOpenThemeStudio: () -> Unit,
    onSelectLocale: (String) -> Unit,
    onSelectPrecision: (Int) -> Unit,
    onSelectRefreshSeconds: (Int) -> Unit,
    onSelectFeedSource: (String) -> Unit,
    onPickDefaultBase: () -> Unit,
    onPickDefaultQuote: () -> Unit,
    onSaveProviderCredential: (String, String) -> Unit,
    onClearProviderCredential: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current
    val prefs = uiState.preferences
    var showDataProviders by remember { mutableStateOf(false) }

    BackHandler(enabled = showDataProviders) {
        showDataProviders = false
    }

    if (showDataProviders) {
        DataProvidersSheetSection(
            uiState = uiState,
            onBack = { showDataProviders = false },
            onSelectFeedSource = onSelectFeedSource,
            onSaveProviderCredential = onSaveProviderCredential,
            onClearProviderCredential = onClearProviderCredential,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassOrbButton(
                onClick = {},
                icon = Icons.Rounded.Settings,
                contentDescription = null,
                highlighted = true,
                visualSize = 40.dp,
                iconSize = 20.dp,
            )
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Text(
                    text = "Formatting, data providers, refresh cadence & appearance",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )
            }
        }

        // Data Providers entry row (Settings > Data Providers)
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = glass.accentGlow)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Data Providers",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                            maxLines = 1,
                        )
                        val savedCount = prefs.configuredProviderIds.size
                        val feedLabel = if (prefs.preferredFeedSource == "AUTO") "Auto feed" else prefs.preferredFeedSource.replace(" Live", "")
                        val apiSummary = if (savedCount == 0) "No keys saved" else "$savedCount key${if (savedCount == 1) "" else "s"} saved"
                        Text(
                            text = "$feedLabel · $apiSummary",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                            maxLines = 2,
                        )
                    }
                }
                LiquidGlassPill(
                    isActive = true,
                    onClick = { showDataProviders = true },
                    modifier = Modifier.testTag("settings_data_providers_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Data Providers",
                            tint = glass.textPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Default pair
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Default Active Pair", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassPill(isActive = true, onClick = onPickDefaultBase, modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.selectedPair.baseInfo.flag} ${uiState.selectedPair.baseCode} (Base)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                    LiquidGlassPill(isActive = true, onClick = onPickDefaultQuote, modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.selectedPair.quoteInfo.flag} ${uiState.selectedPair.quoteCode} (Quote)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Theme shortcut
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = glass.accentGlow)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Appearance & Themes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                            maxLines = 1,
                        )
                        val activeSummary = when (prefs.themeFamily) {
                            ThemeFamily.LIQUID_GLASS -> "Liquid Glass · ${prefs.appTheme.label}"
                            ThemeFamily.MATERIAL_YOU, ThemeFamily.PROFESSIONAL_FINANCE ->
                                "${prefs.themeFamily.label} · ${prefs.appearanceMode.label}"
                            else -> prefs.themeFamily.label
                        }
                        Text(
                            text = activeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                            maxLines = 2,
                        )
                    }
                }
                LiquidGlassPill(isActive = true, onClick = onOpenThemeStudio) {
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Precision
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Rate Decimal Precision", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-1 to "Auto", 0 to "0", 2 to "2", 4 to "4", 6 to "6").forEach { (value, label) ->
                        val active = prefs.defaultPrecision == value
                        LiquidGlassPill(
                            isActive = active,
                            onClick = { onSelectPrecision(value) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) glass.textPrimary else glass.textSecondary,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Refresh interval
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Foreground Live Poll Interval", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 60, 120).forEach { secs ->
                        val active = prefs.refreshIntervalSeconds == secs
                        LiquidGlassPill(
                            isActive = active,
                            onClick = { onSelectRefreshSeconds(secs) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (secs < 60) "${secs}s" else "${secs / 60}m",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) glass.textPrimary else glass.textSecondary,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Preferred locale
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Number Formatting Locale", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                CurrencyCatalog.SUPPORTED_LOCALE_OPTIONS.forEach { (tag, label) ->
                    val active = prefs.preferredLocaleTag == tag
                    LiquidGlassPill(
                        isActive = active,
                        onClick = { onSelectLocale(tag) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                            color = if (active) glass.textPrimary else glass.textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = "Indicative FX rates are informational and not executable transfer quotes. Configure market feeds and partner remittance credentials in Data Providers above.",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun DataProvidersSheetSection(
    uiState: FxUiState,
    onBack: () -> Unit,
    onSelectFeedSource: (String) -> Unit,
    onSaveProviderCredential: (String, String) -> Unit,
    onClearProviderCredential: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current
    val prefs = uiState.preferences

    var expandedProviderId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassOrbButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Settings",
                highlighted = false,
                visualSize = 40.dp,
                iconSize = 20.dp,
                modifier = Modifier.testTag("data_providers_back_button"),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Data Providers",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                Text(
                    text = "Spot FX sources & partner remittance credentials",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )
            }
        }

        // Preferred spot provider
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Preferred Spot Provider",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary,
                )
                val providers = listOf("AUTO", "Google Finance Live", "Refinitiv FX Live", "Stooq FX Live", "Mid-Market Avg")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    providers.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { source ->
                                val active = prefs.preferredFeedSource.equals(source, ignoreCase = true)
                                LiquidGlassPill(
                                    isActive = active,
                                    onClick = { onSelectFeedSource(source) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (source == "AUTO") "Auto (Google first)" else source.replace(" Live", ""),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                        color = if (active) glass.textPrimary else glass.textSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Partner remittance API integrations (Wise, Remitly, Western Union)
        LiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = glass.accentGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Remittance Partner APIs",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                    )
                }
                Text(
                    text = "Only verified quotes backed by genuine partner API responses are shown on the Convert tab. No quotes are simulated or fabricated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                )

                RemittanceCalculator.SUPPORTED_PROVIDER_INTEGRATIONS.forEach { spec ->
                    val isConfigured = prefs.configuredProviderIds.contains(spec.id)
                    val keyHint = prefs.providerKeyHints[spec.id]
                    val status = if (isConfigured) {
                        ProviderIntegrationStatus.CREDENTIALS_SAVED
                    } else {
                        ProviderIntegrationStatus.REQUIRES_API_KEY
                    }
                    val badgeColor = if (isConfigured) glass.accentGlow else fxColors.offlineAmber
                    val isExpanded = expandedProviderId == spec.id
                    var keyInput by remember(spec.id, isExpanded) { mutableStateOf("") }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tokens.surfaceSubtle)
                            .border(0.8.dp, tokens.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spec.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                                Text(
                                    text = if (isConfigured && keyHint != null) {
                                        "Stored locally ($keyHint) · awaiting live verification"
                                    } else {
                                        spec.requirementNote
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                )
                            }
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LiquidGlassPill(
                                isActive = isExpanded,
                                onClick = {
                                    expandedProviderId = if (isExpanded) null else spec.id
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("provider_configure_${spec.id}"),
                            ) {
                                Text(
                                    text = when {
                                        isExpanded -> "Cancel"
                                        isConfigured -> "Update Key"
                                        else -> "Configure Key"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                            if (isConfigured) {
                                LiquidGlassPill(
                                    isActive = false,
                                    onClick = {
                                        onClearProviderCredential(spec.id)
                                        if (isExpanded) expandedProviderId = null
                                    },
                                    modifier = Modifier.testTag("provider_clear_${spec.id}"),
                                ) {
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fxColors.loss,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = keyInput,
                                    onValueChange = { if (it.length <= 160) keyInput = it },
                                    label = { Text("${spec.name} API key") },
                                    placeholder = { Text("Paste partner API token") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    shape = RoundedCornerShape(tokens.inputCornerRadius),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = tokens.inputFocusedBorder,
                                        unfocusedBorderColor = tokens.inputBorder,
                                        focusedContainerColor = tokens.inputBg,
                                        unfocusedContainerColor = tokens.inputBg,
                                        focusedTextColor = tokens.textPrimary,
                                        unfocusedTextColor = tokens.textPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("provider_key_input_${spec.id}"),
                                )
                                LiquidGlassPill(
                                    isActive = true,
                                    onClick = {
                                        if (keyInput.trim().length >= 6) {
                                            onSaveProviderCredential(spec.id, keyInput)
                                            keyInput = ""
                                            expandedProviderId = null
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("provider_save_${spec.id}"),
                                ) {
                                    Text(
                                        text = "Save Locally",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = glass.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Credentials are stored locally on this device only. Live partner quote fetching activates only once verified partner endpoints return valid signed responses.",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                    )
                }
            }
        }

        Text(
            text = "Data Attribution: Live indicative quotes from Google Finance, Refinitiv/CNBC, Stooq & TradingView when reachable. Daily official reference & 1Y historical series via Frankfurter (European Central Bank, 10 of 12 currencies; AED/SAR excluded from ECB archive). Open ER-API supplies daily USD reference rates covering all 12 currencies.",
            style = MaterialTheme.typography.labelSmall,
            color = glass.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
