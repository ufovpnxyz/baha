package com.cashu.me.Core

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal const val RialCurrency = "IRR"
internal const val DollarCurrency = "USD"
internal const val RialQuoteMaxAgeMillis = 10 * 60_000L
internal const val QuoteClockToleranceMillis = 60_000L

internal fun fiatDecimals(currencyCode: String): Int =
    if (currencyCode.equals(RialCurrency, ignoreCase = true)) 0 else 2

internal fun minimumFiatAmount(currencyCode: String): Double =
    if (fiatDecimals(currencyCode) == 0) 1.0 else 0.01

internal data class BitcoinPriceQuote(
    val price: Double,
    val epochMillis: Long,
    val source: PriceSource? = null,
)

internal fun parseNobitexRialPrice(body: String): BitcoinPriceQuote {
    val result = Json.parseToJsonElement(body).jsonObject
    require(result["status"]?.jsonPrimitive?.content == "ok") { "Invalid Nobitex market response." }
    val trades = result.getValue("trades").jsonArray
    val latest = trades.maxByOrNull { it.jsonObject.getValue("time").jsonPrimitive.content.toLong() }
        ?.jsonObject ?: error("No recent Nobitex trades.")
    // BTCIRT trade amounts use the same rials as the btc-rls market statistics.
    val price = latest.getValue("price").jsonPrimitive.content.toDouble()
    val timestamp = latest.getValue("time").jsonPrimitive.content.toLong()
    require(price.isFinite() && price > 0.0 && timestamp > 0) { "Invalid Nobitex trade." }
    return BitcoinPriceQuote(price, timestamp, PriceSource.Nobitex)
}

internal fun fetchNobitexRialPrice(): BitcoinPriceQuote {
    val url = URL("https://apiv2.nobitex.ir/v2/trades/BTCIRT")
    val connection = url.openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    return try {
        check(connection.responseCode in 200..299) { "Could not fetch the Nobitex price." }
        parseNobitexRialPrice(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }
}
