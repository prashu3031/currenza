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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyInfo
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens

@Composable
fun CurrencyPickerContent(
    title: String,
    selectedCode: String,
    disabledCode: String? = null,
    onSelect: (CurrencyInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalLiquidGlass.current
    val fxColors = LocalFxColors.current
    val tokens = LocalThemeTokens.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) { CurrencyCatalog.search(query) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = glass.textPrimary,
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search code, name, or region (e.g. EUR, Yen)") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = glass.accentGlow,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = glass.textSecondary,
                        )
                    }
                }
            },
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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("currency_picker_search"),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = "No supported ISO 4217 currencies match \"$query\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textSecondary,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(filtered, key = { it.code }) { currency ->
                val isSelected = currency.code == selectedCode
                val isDisabled = currency.code == disabledCode
                val shape = RoundedCornerShape(18.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(shape)
                        .background(
                            if (isSelected) tokens.accentContainer
                            else tokens.surfaceSubtle
                        )
                        .border(
                            width = if (isSelected) 1.4.dp else 0.9.dp,
                            color = if (isSelected) tokens.accent
                            else tokens.borderSubtle,
                            shape = shape,
                        )
                        .clickable(enabled = !isDisabled) { onSelect(currency) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("currency_option_${currency.code}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = currency.flag, fontSize = 24.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = currency.code,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDisabled) glass.textSecondary.copy(alpha = 0.55f) else glass.textPrimary,
                            )
                            Text(
                                text = currency.symbol,
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accentGlow,
                            )
                            if (!currency.supportedByEcb) {
                                Text(
                                    text = "Spot/Ref",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fxColors.offlineAmber,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(fxColors.offlineAmber.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${currency.name} · ${currency.region}",
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                        )
                    }
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(glass.accentGlow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = tokens.onAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else if (isDisabled) {
                        Text(
                            text = "In use",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}
