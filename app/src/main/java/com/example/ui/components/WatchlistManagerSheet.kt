package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WatchlistDisplayStyle
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.ui.FxUiState
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.SurfaceRenderMode

@Composable
fun WatchlistManagerSheetContent(
    uiState: FxUiState,
    onSelectPair: (CurrencyPair) -> Unit,
    onOpenAddPair: () -> Unit,
    onRemovePair: (String) -> Unit,
    onMovePair: (String, Int) -> Unit,
    onMovePairToTop: (String) -> Unit,
    onSetDisplayStyle: (WatchlistDisplayStyle) -> Unit,
    onResetDefaultOrder: () -> Unit,
    onSaveDefaultAndClose: () -> Unit,
) {
    val tokens = LocalThemeTokens.current
    val fxColors = LocalFxColors.current
    val favoritePairs = remember(uiState.preferences.favoritePairKeys) {
        uiState.preferences.favoritePairKeys.map { CurrencyPair.fromKey(it) }.distinctBy { it.key }
    }
    val currentStyle = uiState.preferences.watchlistDisplayStyle
    val isCustomOrder = uiState.preferences.favoritePairKeys != CurrencyCatalog.DEFAULT_FAVORITES

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Manage Favorites",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary,
                )
                Text(
                    text = "Top 3 pairs appear on the Live watchlist",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.accentContainer)
                    .border(0.8.dp, tokens.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenAddPair)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("watchlist_add_pair_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (tokens.isDark) tokens.accent else tokens.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Add Pair",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (tokens.isDark) tokens.accent else tokens.textPrimary,
                    )
                }
            }
        }

        // Display Style Switcher (Compact List vs Small Cards)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Display Style",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surfaceSubtle)
                    .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WatchlistDisplayStyle.entries.forEach { style ->
                    val selected = style == currentStyle
                    val icon = if (style == WatchlistDisplayStyle.COMPACT_LIST) {
                        Icons.AutoMirrored.Rounded.FormatListBulleted
                    } else {
                        Icons.Rounded.GridView
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    if (tokens.renderMode == SurfaceRenderMode.GLASS) {
                                        tokens.accent.copy(alpha = 0.22f)
                                    } else {
                                        tokens.pillActiveBg
                                    }
                                } else {
                                    Color.Transparent
                                }
                            )
                            .border(
                                width = if (selected) 0.9.dp else 0.dp,
                                color = if (selected) tokens.accent.copy(alpha = 0.5f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSetDisplayStyle(style) }
                            .padding(vertical = 8.dp, horizontal = 10.dp)
                            .testTag("watchlist_style_${style.key}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) tokens.pillActiveContent else tokens.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) tokens.pillActiveContent else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Ordered List
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Display Order (${favoritePairs.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textSecondary,
            )
            if (isCustomOrder) {
                TextButton(
                    onClick = onResetDefaultOrder,
                    modifier = Modifier.testTag("watchlist_reset_order_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset Default",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (tokens.renderMode == SurfaceRenderMode.GLASS) {
                        tokens.cardSurface.copy(alpha = 0.48f)
                    } else {
                        tokens.surfaceSubtle.copy(alpha = 0.65f)
                    }
                )
                .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                .verticalScroll(rememberScrollState()),
        ) {
            favoritePairs.forEachIndexed { idx, pair ->
                if (idx == 0) {
                    SectionTagRow(text = "Shown by default (top 3)")
                } else if (idx == 3) {
                    HorizontalDivider(color = tokens.divider)
                    SectionTagRow(text = "More favorites (+${favoritePairs.size - 3} more)")
                } else {
                    HorizontalDivider(
                        color = tokens.divider.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                val snap = uiState.allSnapshots[pair.key]
                val deltaPct = if (snap != null && snap.previousCloseRate > 0.0) {
                    ((snap.rate - snap.previousCloseRate) / snap.previousCloseRate) * 100.0
                } else {
                    0.0
                }
                val isUp = deltaPct >= 0.0
                val isSelected = pair.key == uiState.selectedPair.key

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .background(
                            if (isSelected) tokens.accent.copy(alpha = 0.10f) else Color.Transparent
                        )
                        .clickable { onSelectPair(pair) }
                        .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (idx < 3) tokens.accent else tokens.textTertiary,
                        modifier = Modifier.width(18.dp),
                    )
                    Text(
                        text = "${pair.baseInfo.flag}${pair.quoteInfo.flag}",
                        fontSize = 16.sp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pair.slashLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.textPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = if (snap != null) {
                                "${CurrencyCatalog.formatRate(snap.rate, pair, locale = uiState.preferredLocale)}  ${CurrencyCatalog.formatSignedPercent(deltaPct)}"
                            } else {
                                "Tap to load rate"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (snap != null) {
                                if (isUp) fxColors.gain else fxColors.loss
                            } else {
                                tokens.textSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (idx > 0) {
                        IconButton(
                            onClick = { onMovePairToTop(pair.key) },
                            modifier = Modifier.testTag("watchlist_top_${pair.key}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerticalAlignTop,
                                contentDescription = "Move ${pair.slashLabel} to top",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { onMovePair(pair.key, -1) },
                        enabled = idx > 0,
                        modifier = Modifier.testTag("watchlist_up_${pair.key}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move ${pair.slashLabel} up",
                            tint = if (idx > 0) tokens.textPrimary else tokens.textTertiary.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    IconButton(
                        onClick = { onMovePair(pair.key, 1) },
                        enabled = idx < favoritePairs.lastIndex,
                        modifier = Modifier.testTag("watchlist_down_${pair.key}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Move ${pair.slashLabel} down",
                            tint = if (idx < favoritePairs.lastIndex) tokens.textPrimary else tokens.textTertiary.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    if (favoritePairs.size > 1) {
                        IconButton(
                            onClick = { onRemovePair(pair.key) },
                            modifier = Modifier.testTag("watchlist_remove_${pair.key}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${pair.slashLabel}",
                                tint = fxColors.loss.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Primary Save Default Order CTA
        Button(
            onClick = onSaveDefaultAndClose,
            shape = RoundedCornerShape(tokens.buttonCornerRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.buttonPrimaryBg,
                contentColor = tokens.buttonPrimaryFg,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("watchlist_save_default_order_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Save Default Order",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun SectionTagRow(text: String) {
    val tokens = LocalThemeTokens.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
        ),
        color = tokens.textTertiary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
    )
}
