package com.cashu.me.Core

import java.math.BigDecimal
import java.math.RoundingMode

internal data class BitcoinAmountEntryContext(
    val primary: AmountDisplayPrimary,
    val btcPrice: Double,
    val fiatCurrency: String = DollarCurrency,
) {
    val fiatDecimals: Int get() = fiatDecimals(fiatCurrency)
}

/**
 * Shared conversion boundary for sat-denominated amount-entry surfaces.
 *
 * The keypad keeps a unit-native raw string (integer sats or fiat cents), while
 * quote and payment APIs always receive the represented sat value.
 */
internal object BitcoinAmountEntry {
    fun context(preferredPrimary: String, btcPrice: Double, fiatCurrency: String = DollarCurrency): BitcoinAmountEntryContext {
        val preferred = AmountDisplayPrimary.fromRaw(preferredPrimary)
        val effective = if (
            preferred == AmountDisplayPrimary.Fiat &&
            btcPrice.isFinite() &&
            btcPrice > 0.0
        ) {
            AmountDisplayPrimary.Fiat
        } else {
            AmountDisplayPrimary.Sats
        }
        return BitcoinAmountEntryContext(effective, btcPrice, fiatCurrency)
    }

    fun amountSats(raw: String, context: BitcoinAmountEntryContext): Long =
        when (context.primary) {
            AmountDisplayPrimary.Sats -> UnitAmountEntry.baseUnits(raw, 0)
            AmountDisplayPrimary.Fiat -> fiatMinorUnitsToSats(
                minorUnits = UnitAmountEntry.baseUnits(raw, context.fiatDecimals),
                context = context,
            )
        }

    fun rawForSats(amountSats: Long, context: BitcoinAmountEntryContext): String {
        if (amountSats <= 0L) return ""
        return when (context.primary) {
            AmountDisplayPrimary.Sats -> amountSats.toString()
            AmountDisplayPrimary.Fiat -> {
                if (!context.btcPrice.isFinite() || context.btcPrice <= 0.0) return ""
                val minorUnits = BigDecimal.valueOf(amountSats, SATS_SCALE)
                    .multiply(BigDecimal.valueOf(context.btcPrice))
                    .movePointRight(context.fiatDecimals)
                    .setScale(0, RoundingMode.HALF_UP)
                val max = BigDecimal.valueOf(UnitAmountEntry.maxBaseUnits(context.fiatDecimals))
                if (minorUnits.signum() <= 0 || minorUnits > max) return ""
                UnitAmountEntry.entryString(minorUnits.longValueExact(), context.fiatDecimals)
            }
        }
    }

    fun convert(
        raw: String,
        from: BitcoinAmountEntryContext,
        to: BitcoinAmountEntryContext,
    ): String {
        if (raw.isEmpty()) return raw
        if (from.primary == to.primary &&
            (from.primary == AmountDisplayPrimary.Sats || from.fiatCurrency == to.fiatCurrency)
        ) return raw
        return rawForSats(amountSats(raw, from), to)
    }

    private fun fiatMinorUnitsToSats(minorUnits: Long, context: BitcoinAmountEntryContext): Long {
        if (minorUnits <= 0L || !context.btcPrice.isFinite() || context.btcPrice <= 0.0) return 0L
        val sats = BigDecimal.valueOf(minorUnits, context.fiatDecimals)
            .movePointRight(SATS_SCALE)
            .divide(BigDecimal.valueOf(context.btcPrice), 0, RoundingMode.HALF_UP)
        if (sats > BigDecimal.valueOf(Long.MAX_VALUE)) return 0L
        return sats.longValueExact()
    }

    private const val SATS_SCALE = 8
}
