package com.cashu.me.ui.send

import com.cashu.me.Core.AmountDisplayPrimary
import com.cashu.me.Core.BitcoinAmountEntry
import com.cashu.me.Core.RialCurrency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedSendAmountEntryTest {
    private val fiat = UnifiedSendEntryContext(
        primary = AmountDisplayPrimary.Fiat,
        btcPrice = 50_000.0,
    )
    private val sats = UnifiedSendEntryContext(
        primary = AmountDisplayPrimary.Sats,
        btcPrice = 50_000.0,
    )

    @Test
    fun savedFiatPrimaryConvertsKeypadCentsToSats() {
        assertEquals(25_000L, UnifiedSendAmountEntry.amountSats("12.50", fiat))
        assertEquals(25_000L, UnifiedSendAmountEntry.amountSats("25000", sats))
    }

    @Test
    fun fiatEntryFallsBackToSatsWithoutAUsablePrice() {
        assertEquals(
            AmountDisplayPrimary.Sats,
            UnifiedSendAmountEntry.context("fiat", btcPrice = 0.0).primary,
        )
        assertEquals(
            AmountDisplayPrimary.Sats,
            UnifiedSendAmountEntry.context("fiat", btcPrice = Double.NaN).primary,
        )
    }

    @Test
    fun validationUsesConvertedSatsAndProtectsBalanceLimit() {
        assertEquals(
            UnifiedSendAmountValidation.Empty,
            UnifiedSendAmountEntry.validation(
                amountSats = UnifiedSendAmountEntry.amountSats("", fiat),
                balanceSats = 25_000L,
            ),
        )
        assertEquals(
            UnifiedSendAmountValidation.Valid,
            UnifiedSendAmountEntry.validation(
                amountSats = UnifiedSendAmountEntry.amountSats("12.50", fiat),
                balanceSats = 25_000L,
            ),
        )
        assertEquals(
            UnifiedSendAmountValidation.InsufficientBalance,
            UnifiedSendAmountEntry.validation(
                amountSats = UnifiedSendAmountEntry.amountSats("12.51", fiat),
                balanceSats = 25_000L,
            ),
        )
        // An over-long raw can only arrive pre-seeded; it clamps to the largest
        // amount the entry grammar can express rather than parse-failing to 0.
        assertEquals(
            UnifiedSendAmountEntry.amountSats("9999999999999999.99", fiat),
            UnifiedSendAmountEntry.amountSats("999999999999999999999999.99", fiat),
        )
        assertEquals(
            UnifiedSendAmountValidation.InsufficientBalance,
            UnifiedSendAmountEntry.validation(
                amountSats = UnifiedSendAmountEntry.amountSats("9876543210.99", fiat),
                balanceSats = 25_000L,
            ),
        )
    }

    @Test
    fun tenDigitSatAmountSwitchesToRialAndBackWithoutLosingDigits() {
        val rial = BitcoinAmountEntry.context("fiat", 135_000_000_000.0, RialCurrency)
        val rawSats = "9876543210"
        val rawRial = BitcoinAmountEntry.convert(rawSats, sats, rial)

        assertEquals("13333333333500", rawRial)
        assertEquals(rawSats, BitcoinAmountEntry.convert(rawRial, rial, sats))
        assertEquals(19_753_086_421_980L, UnifiedSendAmountEntry.amountSats("9876543210.99", fiat))
    }

    @Test
    fun sendMaxUsesFiatEntryWithoutExceedingTheSatBalance() {
        val balance = 12_350L
        val raw = UnifiedSendAmountEntry.maxRawForBalance(balance, fiat)
        val paidSats = UnifiedSendAmountEntry.amountSats(raw, fiat)

        assertEquals("6.17", raw)
        assertEquals(12_340L, paidSats)
        assertTrue(paidSats <= balance)
        assertTrue(UnifiedSendAmountEntry.amountSats("6.18", fiat) > balance)
    }

    @Test
    fun sendMaxRemainsExactInSatsPrimary() {
        assertEquals("12350", UnifiedSendAmountEntry.maxRawForBalance(12_350L, sats))
        assertEquals(
            12_350L,
            UnifiedSendAmountEntry.amountSats(
                UnifiedSendAmountEntry.maxRawForBalance(12_350L, sats),
                sats,
            ),
        )
    }
}
