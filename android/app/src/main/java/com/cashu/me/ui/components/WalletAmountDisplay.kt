package com.cashu.me.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.cashu.me.Core.AmountDisplayPrimary
import com.cashu.me.Core.AmountDisplayText
import com.cashu.me.Core.AmountFormatter
import com.cashu.me.Core.displayMintUnitAmount
import com.cashu.me.Core.formatDisplayFee

@Immutable
internal data class WalletAmountDisplay(val currencyCode: String? = null, val btcPrice: Double? = null) {
    fun amount(formatter: AmountFormatter, amount: Long, unit: String, useBitcoinSymbol: Boolean): AmountDisplayText =
        formatter.displayMintUnitAmount(
            amount = amount,
            unit = unit,
            preferredPrimary = if (currencyCode == null) AmountDisplayPrimary.Sats.rawValue else AmountDisplayPrimary.Fiat.rawValue,
            showFiat = currencyCode != null,
            btcPrice = btcPrice,
            currencyCode = currencyCode.orEmpty(),
            useBitcoinSymbol = useBitcoinSymbol,
        )

    fun fee(formatter: AmountFormatter, fee: Long, unit: String = "sat"): String =
        formatter.formatDisplayFee(fee, unit, currencyCode, btcPrice)
}

internal val LocalWalletAmountDisplay = compositionLocalOf { WalletAmountDisplay() }
