package com.cashu.me.ui.settings

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyBitcoin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.cashu.me.ui.components.AmountText
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.cashu.me.Core.AmountFormatter
import com.cashu.me.Core.RialCurrency
import com.cashu.me.Core.PriceSource
import com.cashu.me.Core.PriceService
import com.cashu.me.Core.SettingsManager
import com.cashu.me.ui.components.FlowSheetTitle
import com.cashu.me.ui.components.SettingsPickerRow
import com.cashu.me.ui.components.CashuModalBottomSheet
import com.cashu.me.ui.components.rememberSheetDismissAction
import com.cashu.me.ui.components.formatRelativeRecency
import com.cashu.me.ui.theme.CashuTheme
import com.cashu.me.ui.theme.withMonoDigits

private val ProgressSize = 16.dp

/**
 * The Settings → Currency sheet (iOS CurrencyPickerSheet): "Off / Sats only"
 * first, then one row per supported fiat currency, with a BTC-price footer
 * (value + relative "updated" timestamp + refresh) shown while fiat display is on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    settingsManager: SettingsManager,
    priceService: PriceService,
    onDismiss: () -> Unit,
) {
    val settings by settingsManager.state.collectAsState()
    val price by priceService.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismiss = rememberSheetDismissAction(sheetState)
    val fiatOn = settings.showFiatBalance

    CashuModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = !dismiss.isDismissing,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            FlowSheetTitle(title = bahaString(R.string.ui_currency))
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                item("off") {
                    SettingsPickerRow(
                        title = stringResource(R.string.ui_sats_only),
                        subtitle = null,
                        selected = !fiatOn,
                        leading = {
                            Icon(
                                imageVector = Icons.Outlined.CurrencyBitcoin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(CashuTheme.spacing.loose),
                            )
                        },
                        onClick = {
                            dismiss {
                                settingsManager.setShowFiatBalance(false)
                                priceService.syncFromSettings(refresh = false)
                                onDismiss()
                            }
                        },
                    )
                }
                items(SettingsManager.supportedFiatCurrencies, key = { it }) { code ->
                    SettingsPickerRow(
                        title = stringResource(if (code == RialCurrency) R.string.baha_rial else R.string.baha_dollar),
                        subtitle = code,
                        selected = fiatOn && settings.bitcoinPriceCurrency == code,
                        leading = {
                            Text(
                                text = if (code == RialCurrency) "﷼" else "$",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {
                            dismiss {
                                settingsManager.setShowFiatBalance(true)
                                settingsManager.setBitcoinPriceCurrency(code)
                                priceService.syncFromSettings(refresh = true)
                                onDismiss()
                            }
                        },
                    )
                }
            }
            if (fiatOn) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CashuTheme.spacing.section,
                            vertical = CashuTheme.spacing.default,
                        ),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bahaString(R.string.ui_btc_price),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AmountText(
                            text = when {
                                price.displayPrice(settings.bitcoinPriceCurrency) != null ->
                                    AmountFormatter().formatBitcoinPrice(price.btcPrice, price.currencyCode)
                                price.errorMessage != null -> stringResource(R.string.baha_price_unavailable)
                                else -> stringResource(R.string.ui_loading)
                            },
                            style = MaterialTheme.typography.bodyLarge.withMonoDigits(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val source = when (price.source) {
                            PriceSource.Nobitex -> stringResource(R.string.baha_nobitex)
                            PriceSource.Coinbase -> "Coinbase"
                            PriceSource.Kraken -> "Kraken"
                            null -> if (settings.bitcoinPriceCurrency == RialCurrency) {
                                stringResource(R.string.baha_nobitex)
                            } else {
                                "Coinbase / Kraken"
                            }
                        }
                        Text(
                            text = stringResource(R.string.baha_price_source, source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val timestamp = price.lastUpdatedEpochMillis
                        if (timestamp != null && price.btcPrice > 0) {
                            val recency = formatRelativeRecency(timestamp)
                            val text = if (price.errorMessage != null || price.entryPrice(settings.bitcoinPriceCurrency) == null) {
                                "${stringResource(R.string.baha_price_stale)} · $recency"
                            } else {
                                stringResource(R.string.baha_price_updated, recency)
                            }
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (price.isFetching) {
                        LoadingIndicator(
                            modifier = Modifier.size(ProgressSize),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        IconButton(onClick = priceService::refresh) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = bahaString(R.string.ui_refresh_price),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(CashuTheme.spacing.snug))
        }
    }
}
