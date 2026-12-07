package com.cashu.me.Core

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NobitexPriceTest {
    @Test
    fun latestTradeUsesPriceInRialsAndActualTradeTime() {
        val quote = parseNobitexRialPrice(
            """
            {"status":"ok","trades":[
                {"price":"135000000000","time":1796459419546},
                {"price":"136399999970","time":1796459421009}
            ]}
            """.trimIndent(),
        )
        assertEquals(136_399_999_970.0, quote.price, 0.0)
        assertEquals(1_796_459_421_009L, quote.epochMillis)
    }

    @Test
    fun stalePriceRemainsVisibleButCannotBeUsedForRialEntry() {
        val quoteTime = 1_796_459_421_009L
        val price = PriceState(
            btcPrice = 136_400_000_000.0,
            currencyCode = RialCurrency,
            isEnabled = true,
            lastUpdatedEpochMillis = quoteTime,
        )
        assertEquals(price.btcPrice, checkNotNull(price.entryPrice(RialCurrency, quoteTime + 1_000L)), 0.0)
        assertNull(price.entryPrice(RialCurrency, quoteTime + RialQuoteMaxAgeMillis + 1L))
        assertNull(price.entryPrice(DollarCurrency, quoteTime))
    }

    @Test
    fun rialEntryUsesWholeRialsAndConvertsToSatoshis() {
        val context = BitcoinAmountEntry.context("fiat", 136_400_000_000.0, RialCurrency)
        assertEquals(0, context.fiatDecimals)
        assertEquals(1_000L, BitcoinAmountEntry.amountSats("1364000", context))
        assertEquals("1364000", BitcoinAmountEntry.rawForSats(1_000L, context))
        assertEquals("IRR 1,364,000", AmountFormatter(Locale.US).formatFiat(1_000L, context.btcPrice, RialCurrency))
    }
}
