package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.FxAnalytics
import com.example.domain.RemittanceCalculator
import com.example.ui.FxUiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassOrbButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import java.util.Locale

@Composable
fun ConverterScreen(
    uiState: FxUiState,
    onPickBaseCurrency: () -> Unit,
    onPickQuoteCurrency: () -> Unit,
    onSwapPair: () -> Unit,
    onUpdateFeePercent: (Double) -> Unit,
    onUpdateFixedFee: (Double) -> Unit,
    onUpdateBenchmarkMarkup: (Double) -> Unit,
    onSelectPrecision: (Int) -> Unit,
    onSaveConversion: (Double, Double, Double, Double, Double, Double) -> Unit,
    onDeleteConversion: (Long) -> Unit,
    onClearConversions: () -> Unit,
    onShowMessage: (String) -> Unit,
    bottomContentPadding: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    val pair = uiState.selectedPair
    val locale = uiState.preferredLocale
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current

    var inputText by rememberSaveable(pair.baseCode) {
        mutableStateOf(
            pair.baseInfo.quickPresets.getOrNull(2)?.toInt()?.toString() ?: "1000"
        )
    }
    var fixedFeeText by rememberSaveable {
        mutableStateOf(
            if (uiState.preferences.fixedTransferFeeBase > 0.0) {
                String.format(Locale.US, "%.2f", uiState.preferences.fixedTransferFeeBase)
            } else ""
        )
    }
    var isCalculatorExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.preferences.fixedTransferFeeBase) {
        val prefVal = uiState.preferences.fixedTransferFeeBase
        val localVal = fixedFeeText.toDoubleOrNull() ?: 0.0
        if (kotlin.math.abs(localVal - prefVal) > 0.0001) {
            fixedFeeText = if (prefVal > 0.0) {
                if (prefVal % 1.0 == 0.0) prefVal.toInt().toString()
                else String.format(Locale.US, "%.2f", prefVal)
            } else ""
        }
    }

    val numericInput = inputText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    val midMarketRate = uiState.currentRate
    val hasRate = midMarketRate > 0.0

    val breakdown = remember(
        pair.key,
        numericInput,
        midMarketRate,
        uiState.preferences.transferFeePercent,
        uiState.preferences.fixedTransferFeeBase,
        uiState.preferences.benchmarkMarkupPercent,
    ) {
        RemittanceCalculator.calculate(
            pair = pair,
            sendAmount = numericInput,
            midMarketRate = midMarketRate,
            markupPercent = uiState.preferences.transferFeePercent,
            fixedFeeBase = uiState.preferences.fixedTransferFeeBase,
            benchmarkMarkupPercent = uiState.preferences.benchmarkMarkupPercent,
        )
    }

    val precisionOverride = uiState.preferences.precisionOverride
    val formattedMid = CurrencyCatalog.formatAmount(breakdown.midMarketOutput, pair.quoteCode, precisionOverride, locale)
    val formattedFinal = CurrencyCatalog.formatAmount(breakdown.estimatedRecipientAmount, pair.quoteCode, precisionOverride, locale)
    val shareSummary = buildString {
        append("${CurrencyCatalog.formatAmount(numericInput, pair.baseCode, precisionOverride, locale)} ${pair.baseCode}")
        append(" = $formattedFinal ${pair.quoteCode}")
        append(" (Mid-market: ${CurrencyCatalog.formatRate(midMarketRate, pair, precisionOverride, locale)}")
        if (breakdown.markupPercent > 0.0 || breakdown.fixedFeeBase > 0.0) {
            append(", Markup ${String.format(Locale.US, "%.2f%%", breakdown.markupPercent)}")
            append(", Fixed fee ${CurrencyCatalog.formatAmount(breakdown.fixedFeeBase, pair.baseCode, locale = locale)}")
        }
        append(" · ${uiState.snapshot?.source ?: "Cached"})")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionSpacing),
        ) {
            // 1. Multi-Currency Converter Card
            item(key = "converter_card") {
                LiquidGlassCard(
                    cornerRadius = 28.dp,
                    highlightTopHalo = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("converter_main_card"),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Global Converter",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary,
                        )
                        Text(
                            text = if (hasRate) {
                                "${uiState.rateType.label} · 1 ${pair.baseCode} = ${CurrencyCatalog.formatRate(midMarketRate, pair, precisionOverride, locale)} (${uiState.freshness.label})"
                            } else {
                                "Syncing ${pair.slashLabel} rate..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Currency selectors + swap
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LiquidGlassPill(
                                isActive = false,
                                cornerRadius = 18.dp,
                                onClick = onPickBaseCurrency,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("converter_base_picker"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(pair.baseInfo.flag, fontSize = 18.sp)
                                    Text(
                                        text = pair.baseCode,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary,
                                    )
                                }
                            }
                            LiquidGlassOrbButton(
                                onClick = onSwapPair,
                                icon = Icons.Rounded.SwapVert,
                                contentDescription = "Swap currencies",
                                highlighted = true,
                                visualSize = 40.dp,
                                iconSize = 20.dp,
                                modifier = Modifier.testTag("converter_swap_button"),
                            )
                            LiquidGlassPill(
                                isActive = false,
                                cornerRadius = 18.dp,
                                onClick = onPickQuoteCurrency,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("converter_quote_picker"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(pair.quoteInfo.flag, fontSize = 18.sp)
                                    Text(
                                        text = pair.quoteCode,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
                                    inputText = filtered
                                }
                            },
                            label = { Text("Send amount (${pair.baseInfo.name})") },
                            prefix = {
                                Text(
                                    text = "${pair.baseInfo.symbol} ",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.accentGlow,
                                )
                            },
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
                                .testTag("converter_amount_input"),
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            pair.baseInfo.quickPresets.take(4).forEach { preset ->
                                val presetStr = preset.toInt().toString()
                                val selected = inputText == presetStr
                                LiquidGlassPill(
                                    isActive = selected,
                                    cornerRadius = 14.dp,
                                    onClick = { inputText = presetStr },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = CurrencyCatalog.formatAmount(preset, pair.baseCode, decimalsOverride = 0, locale = locale),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) glass.textPrimary else glass.textSecondary,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Result panel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(glass.accentGlow.copy(alpha = 0.12f))
                                .border(1.dp, glass.accentGlow.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                                .padding(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Estimated Recipient Amount (${pair.quoteCode})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ESTIMATE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp,
                                        ),
                                        color = fxColors.offlineAmber,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(fxColors.offlineAmber.copy(alpha = 0.16f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = if (hasRate) formattedFinal else "--",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = tokens.rateFontFamily,
                                    ),
                                    color = glass.textPrimary,
                                    modifier = Modifier.testTag("converter_result_value"),
                                )
                                Text(
                                    text = if (hasRate) {
                                        "Mid-market (0% fee): $formattedMid"
                                    } else {
                                        "Waiting for live or cached rate"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accentGlow,
                                )
                                if (breakdown.markupPercent > 0.0 || breakdown.fixedFeeBase > 0.0) {
                                    Text(
                                        text = "Assumes ${String.format(Locale.US, "%.2f%%", breakdown.markupPercent)} markup & ${
                                            CurrencyCatalog.formatAmount(breakdown.fixedFeeBase, pair.baseCode, locale = locale)
                                        } fixed fee (adjust below)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Precision quick pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Decimals", style = MaterialTheme.typography.labelSmall, color = glass.textSecondary)
                            listOf(-1 to "Auto", 0 to "0", 2 to "2", 4 to "4", 6 to "6").forEach { (p, lbl) ->
                                val active = uiState.preferences.defaultPrecision == p
                                LiquidGlassPill(
                                    isActive = active,
                                    onClick = { onSelectPrecision(p) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                                        color = if (active) glass.textPrimary else glass.textSecondary,
                                        modifier = Modifier.padding(vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Copy / Share / Save
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LiquidGlassPill(
                                isActive = false,
                                onClick = {
                                    clipboard.setText(AnnotatedString(shareSummary))
                                    onShowMessage("Copied conversion to clipboard")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("converter_copy_button"),
                            ) {
                                Row(modifier = Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = glass.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary)
                                }
                            }
                            LiquidGlassPill(
                                isActive = false,
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareSummary)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Conversion"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("converter_share_button"),
                            ) {
                                Row(modifier = Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = glass.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share", style = MaterialTheme.typography.labelMedium, color = glass.textPrimary)
                                }
                            }
                            LiquidGlassPill(
                                isActive = true,
                                onClick = {
                                    if (hasRate && numericInput > 0.0) {
                                        onSaveConversion(
                                            numericInput,
                                            breakdown.estimatedRecipientAmount,
                                            midMarketRate,
                                            breakdown.effectiveRate,
                                            breakdown.markupPercent,
                                            breakdown.fixedFeeBase,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("converter_save_button"),
                            ) {
                                Row(modifier = Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = glass.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Expandable Transfer Cost Calculator (formerly Remittance Markup & Fees)
            item(key = "transfer_cost_calculator_card") {
                LiquidGlassCard(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_cost_calculator_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Header row + expand/collapse control
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Calculate,
                                        contentDescription = null,
                                        tint = glass.accentGlow,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Transfer Cost Calculator",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                LiquidGlassPill(
                                    isActive = isCalculatorExpanded,
                                    cornerRadius = 14.dp,
                                    onClick = { isCalculatorExpanded = !isCalculatorExpanded },
                                    modifier = Modifier.testTag("transfer_cost_toggle"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (isCalculatorExpanded) "Hide" else "Adjust",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = glass.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Icon(
                                            imageVector = if (isCalculatorExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isCalculatorExpanded) "Collapse calculator" else "Expand calculator",
                                            tint = glass.textPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "ESTIMATE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp,
                                    ),
                                    color = fxColors.offlineAmber,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(fxColors.offlineAmber.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                                Text(
                                    text = "Markup ${String.format(Locale.US, "%.2f%%", breakdown.markupPercent)} · Fee ${
                                        CurrencyCatalog.formatAmount(breakdown.fixedFeeBase, pair.baseCode, locale = locale)
                                    } · vs ${String.format(Locale.US, "%.1f%%", breakdown.benchmarkMarkupPercent)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Always-visible prominent recipient estimate summary
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.surfaceSubtle)
                                .border(0.8.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Estimated Recipient Amount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                    )
                                    Text(
                                        text = if (hasRate) "$formattedFinal ${pair.quoteCode}" else "--",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = glass.textPrimary,
                                        modifier = Modifier.testTag("calculator_recipient_amount"),
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total Cost",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                    )
                                    Text(
                                        text = if (hasRate) {
                                            CurrencyCatalog.formatAmount(breakdown.totalCostQuote, pair.quoteCode, precisionOverride, locale)
                                        } else "--",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = fxColors.loss,
                                    )
                                }
                            }
                            HorizontalDivider(color = tokens.divider)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "All-in effective rate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                    )
                                    Text(
                                        text = if (hasRate) {
                                            CurrencyCatalog.formatRate(breakdown.effectiveRate, pair, precisionOverride, locale)
                                        } else "--",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = glass.textPrimary,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "vs ${String.format(Locale.US, "%.1f%%", breakdown.benchmarkMarkupPercent)} bank wire",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.textSecondary,
                                    )
                                    Text(
                                        text = if (hasRate) {
                                            CurrencyCatalog.formatSignedDelta(breakdown.savingsVsBenchmarkQuote, pair.quoteCode, locale = locale)
                                        } else "--",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = if (breakdown.savingsVsBenchmarkQuote >= 0.0) fxColors.gain else fxColors.loss,
                                    )
                                }
                            }
                        }

                        // Collapsible controls & full auditable breakdown
                        AnimatedVisibility(
                            visible = isCalculatorExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Provider FX markup",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        String.format(Locale.US, "%.2f%%", uiState.preferences.transferFeePercent),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = glass.accentGlow,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Slider(
                                    value = uiState.preferences.transferFeePercent.toFloat(),
                                    onValueChange = { onUpdateFeePercent(it.toDouble()) },
                                    valueRange = 0f..6f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = glass.accentGlow,
                                        activeTrackColor = glass.accentGlow,
                                    ),
                                )

                                OutlinedTextField(
                                    value = fixedFeeText,
                                    onValueChange = { raw ->
                                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 10) {
                                            fixedFeeText = cleaned
                                            onUpdateFixedFee(cleaned.toDoubleOrNull() ?: 0.0)
                                        }
                                    },
                                    label = { Text("Fixed transfer fee (${pair.baseCode})") },
                                    placeholder = { Text("0.00") },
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
                                        .testTag("fixed_fee_input"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Comparison benchmark",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = glass.textPrimary,
                                            maxLines = 1,
                                        )
                                        Text(
                                            "Bank wire, 0 fixed fee",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.textSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        String.format(Locale.US, "%.1f%%", uiState.preferences.benchmarkMarkupPercent),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = fxColors.goldAccent,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Slider(
                                    value = uiState.preferences.benchmarkMarkupPercent.toFloat(),
                                    onValueChange = { onUpdateBenchmarkMarkup(it.toDouble()) },
                                    valueRange = 0.5f..8f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = fxColors.goldAccent,
                                        activeTrackColor = fxColors.goldAccent,
                                    ),
                                )

                                HorizontalDivider(color = tokens.divider)
                                BreakdownRow(
                                    "FX rate after markup",
                                    if (hasRate) CurrencyCatalog.formatRate(breakdown.quotedRateBeforeFixedFee, pair, precisionOverride, locale) else "--",
                                    glass.textPrimary,
                                )
                                BreakdownRow(
                                    "Effective all-in rate (incl. fee)",
                                    if (hasRate) CurrencyCatalog.formatRate(breakdown.effectiveRate, pair, precisionOverride, locale) else "--",
                                    glass.textPrimary,
                                )
                                BreakdownRow(
                                    "Fixed fee (${pair.baseCode})",
                                    CurrencyCatalog.formatAmount(breakdown.fixedFeeBase, pair.baseCode, locale = locale),
                                    glass.textSecondary,
                                )
                                BreakdownRow(
                                    "FX spread cost (${pair.baseCode})",
                                    CurrencyCatalog.formatAmount(breakdown.markupCostBase, pair.baseCode, locale = locale),
                                    glass.textSecondary,
                                )
                                BreakdownRow(
                                    "Total transfer cost (${pair.quoteCode})",
                                    if (hasRate) CurrencyCatalog.formatAmount(breakdown.totalCostQuote, pair.quoteCode, precisionOverride, locale) else "--",
                                    fxColors.loss,
                                )
                                BreakdownRow(
                                    "Estimated recipient amount",
                                    if (hasRate) "$formattedFinal ${pair.quoteCode}" else "--",
                                    glass.accentGlow,
                                )
                                BreakdownRow(
                                    "Savings vs ${String.format(Locale.US, "%.1f%%", breakdown.benchmarkMarkupPercent)} bank wire",
                                    if (hasRate) CurrencyCatalog.formatSignedDelta(breakdown.savingsVsBenchmarkQuote, pair.quoteCode, locale = locale) else "--",
                                    if (breakdown.savingsVsBenchmarkQuote >= 0.0) fxColors.gain else fxColors.loss,
                                )
                            }
                        }

                        // Explicit estimate disclaimer
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = glass.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Estimates only — not live or guaranteed provider quotes. Configure partner APIs in Settings > Data Providers.",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary,
                            )
                        }
                    }
                }
            }

            // 3. Verified Partner Provider Quotes (shown ONLY when genuine verified API responses exist)
            if (uiState.verifiedProviderQuotes.isNotEmpty()) {
                item(key = "verified_provider_quotes_card") {
                    LiquidGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = fxColors.gain,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Verified Provider Quotes",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                            }
                            uiState.verifiedProviderQuotes.forEach { quote ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tokens.surfaceSubtle)
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(quote.providerName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = glass.textPrimary)
                                        Text(
                                            text = "Rate ${CurrencyCatalog.formatRate(quote.exchangeRate, quote.pair, precisionOverride, locale)} · ${quote.deliveryEstimate}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.textSecondary,
                                        )
                                    }
                                    Text(
                                        text = CurrencyCatalog.formatAmount(quote.estimatedRecipientAmount, quote.pair.quoteCode, precisionOverride, locale),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = tokens.rateFontFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = fxColors.gain,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Saved Conversion History
            item(key = "conversion_history_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Conversion History (${uiState.conversionHistory.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                    )
                    if (uiState.conversionHistory.isNotEmpty()) {
                        LiquidGlassPill(isActive = false, onClick = onClearConversions) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = fxColors.loss,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            if (uiState.conversionHistory.isEmpty()) {
                item(key = "empty_conv_history") {
                    Text(
                        text = "Tap Save on a conversion above to keep a local log of rates and fees.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                    )
                }
            } else {
                items(uiState.conversionHistory, key = { it.id }) { entry ->
                    val ePair = CurrencyPair(entry.baseCode, entry.quoteCode)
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
                                    text = "${CurrencyCatalog.formatAmount(entry.inputAmount, ePair.baseCode, locale = locale)} ${ePair.baseCode} → ${
                                        CurrencyCatalog.formatAmount(entry.outputAmount, ePair.quoteCode, locale = locale)
                                    } ${ePair.quoteCode}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary,
                                )
                                Text(
                                    text = "Rate ${CurrencyCatalog.formatRate(entry.effectiveRate, ePair, locale = locale)} · Fee ${String.format(Locale.US, "%.2f%%", entry.markupPercent)} · ${
                                        FxAnalytics.formatSyncTimestamp(entry.timestampMillis)
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.textSecondary,
                                )
                            }
                            IconButton(onClick = { onDeleteConversion(entry.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete saved conversion", tint = glass.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, valueColor: Color) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = glass.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}
