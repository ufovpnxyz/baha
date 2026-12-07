package com.cashu.me.Core

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class PriceSource { Coinbase, Kraken, Nobitex }

data class PriceState(
    val btcPrice: Double = 0.0,
    val currencyCode: String = RialCurrency,
    val isEnabled: Boolean = false,
    val isFetching: Boolean = false,
    val lastUpdatedEpochMillis: Long? = null,
    val errorMessage: String? = null,
    val source: PriceSource? = null,
) {
    fun displayPrice(expectedCurrency: String): Double? =
        btcPrice.takeIf { currencyCode == expectedCurrency && isEnabled && it.isFinite() && it > 0 }

    fun entryPrice(expectedCurrency: String, nowMillis: Long = System.currentTimeMillis()): Double? =
        displayPrice(expectedCurrency)?.takeIf { currencyCode != RialCurrency || hasFreshRialQuote(nowMillis) }

    private fun hasFreshRialQuote(nowMillis: Long): Boolean =
        lastUpdatedEpochMillis?.let { nowMillis - it in -QuoteClockToleranceMillis..RialQuoteMaxAgeMillis } == true
}

interface PriceSettingsStore {
    var showFiatBalance: Boolean
    var bitcoinPriceCurrency: String
    var priceEnabled: Boolean
    var priceCurrencyCode: String

    fun cachedPrice(currency: String): Double?
    fun setCachedPrice(price: Double, currency: String)
    fun cachedPriceDate(currency: String): Long?
    fun setCachedPriceDate(epochMillis: Long, currency: String)
    fun cachedPriceSource(currency: String): PriceSource? = null
    fun setCachedPriceSource(source: PriceSource, currency: String) = Unit
}

class PriceService internal constructor(
    private val settingsStore: PriceSettingsStore,
    private val priceFetcher: (suspend (String) -> Double)? = null,
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val enableAutoRefresh: Boolean = true,
) {
    private val mutableState = MutableStateFlow(loadStateFromStore())
    val state: StateFlow<PriceState> = mutableState.asStateFlow()
    private var refreshJob: Job? = null
    private val requestLock = Any()
    private var requestGeneration = 0L

    init {
        if (enableAutoRefresh && mutableState.value.isEnabled) startAutoRefresh()
    }

    fun syncFromSettings(refresh: Boolean = false) {
        val loaded = loadStateFromStore()
        val updated = synchronized(requestLock) {
            val previous = mutableState.value
            val requestContextChanged =
                loaded.currencyCode != previous.currencyCode || loaded.isEnabled != previous.isEnabled
            if (requestContextChanged) requestGeneration += 1
            loaded.copy(
                isFetching = previous.isFetching && loaded.isEnabled && !requestContextChanged,
                errorMessage = previous.errorMessage.takeIf {
                    loaded.isEnabled && !requestContextChanged
                },
            ).also { mutableState.value = it }
        }
        if (enableAutoRefresh && updated.isEnabled) {
            startAutoRefresh()
        } else {
            stopAutoRefresh()
        }
        if (refresh && updated.isEnabled) refresh()
    }

    fun refresh() {
        scope.launch { refreshBitcoinPrice() }
    }

    suspend fun refreshBitcoinPrice(): Double? {
        syncFromSettings(refresh = false)
        val request = synchronized(requestLock) {
            val current = mutableState.value
            if (!current.isEnabled) {
                null
            } else {
                PriceRequest(
                    generation = ++requestGeneration,
                    currencyCode = current.currencyCode,
                ).also {
                    mutableState.value = current.copy(isFetching = true, errorMessage = null)
                }
            }
        } ?: return null

        val quote = try {
            val injectedPrice = priceFetcher
            val fetched = when {
                injectedPrice != null -> BitcoinPriceQuote(injectedPrice(request.currencyCode), nowEpochMillis())
                request.currencyCode == RialCurrency -> withContext(Dispatchers.IO) { fetchNobitexRialPrice() }
                request.currencyCode == DollarCurrency -> withContext(Dispatchers.IO) { fetchDollarPrice(nowEpochMillis) }
                else -> BitcoinPriceQuote(
                    withContext(Dispatchers.IO) { fetchCoinbasePrice(request.currencyCode) },
                    nowEpochMillis(),
                    PriceSource.Coinbase,
                )
            }
            check(fetched.price.isFinite() && fetched.price > 0.0) { "Invalid Bitcoin price." }
            if (request.currencyCode == RialCurrency) {
                val age = nowEpochMillis() - fetched.epochMillis
                check(age in -QuoteClockToleranceMillis..RialQuoteMaxAgeMillis) { "The Nobitex price is stale." }
            }
            fetched
        } catch (error: CancellationException) {
            finishCancelledRequest(request)
            throw error
        } catch (error: Throwable) {
            publishFailure(request, error)
            return null
        }

        return synchronized(requestLock) {
            if (isCurrentRequest(request)) {
                settingsStore.setCachedPrice(quote.price, request.currencyCode)
                settingsStore.setCachedPriceDate(quote.epochMillis, request.currencyCode)
                quote.source?.let { settingsStore.setCachedPriceSource(it, request.currencyCode) }
                mutableState.value = mutableState.value.copy(
                    btcPrice = quote.price,
                    isFetching = false,
                    lastUpdatedEpochMillis = quote.epochMillis,
                    errorMessage = null,
                    source = quote.source,
                )
                quote.price
            } else {
                null
            }
        }
    }

    private fun publishFailure(request: PriceRequest, error: Throwable) {
        synchronized(requestLock) {
            if (!isCurrentRequest(request)) return
            mutableState.value = mutableState.value.copy(
                isFetching = false,
                errorMessage = error.message ?: "Could not fetch BTC price.",
            )
        }
    }

    private fun finishCancelledRequest(request: PriceRequest) {
        synchronized(requestLock) {
            if (!isCurrentRequest(request)) return
            mutableState.value = mutableState.value.copy(isFetching = false)
        }
    }

    private fun isCurrentRequest(request: PriceRequest): Boolean {
        val current = mutableState.value
        return request.generation == requestGeneration &&
            current.isEnabled &&
            current.currencyCode == request.currencyCode
    }

    private fun loadStateFromStore(): PriceState {
        val currency = settingsStore.priceCurrencyCode.ifBlank { settingsStore.bitcoinPriceCurrency }.uppercase()
        return PriceState(
            btcPrice = settingsStore.cachedPrice(currency) ?: 0.0,
            currencyCode = currency,
            isEnabled = settingsStore.priceEnabled || settingsStore.showFiatBalance,
            isFetching = false,
            lastUpdatedEpochMillis = settingsStore.cachedPriceDate(currency),
            errorMessage = null,
            source = settingsStore.cachedPriceSource(currency),
        )
    }

    private fun startAutoRefresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = scope.launch {
            delay(1_000)
            while (isActive) {
                refreshBitcoinPrice()
                delay(60_000)
            }
        }
    }

    private fun stopAutoRefresh() {
        refreshJob?.cancel()
        refreshJob = null
    }
}

private data class PriceRequest(
    val generation: Long,
    val currencyCode: String,
)

internal fun fetchDollarPrice(
    nowEpochMillis: () -> Long,
    coinbase: () -> Double = { fetchCoinbasePrice(DollarCurrency) },
    kraken: () -> Double = ::fetchKrakenDollarPrice,
): BitcoinPriceQuote {
    return try {
        BitcoinPriceQuote(requirePositivePrice(coinbase()), nowEpochMillis(), PriceSource.Coinbase)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        try {
            BitcoinPriceQuote(requirePositivePrice(kraken()), nowEpochMillis(), PriceSource.Kraken)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (fallbackError: Exception) {
            fallbackError.addSuppressed(error)
            throw fallbackError
        }
    }
}

private fun fetchCoinbasePrice(currency: String): Double =
    readPriceJson("https://api.coinbase.com/v2/prices/BTC-$currency/spot")
        .getValue("data").jsonObject.getValue("amount").jsonPrimitive.content.toDouble()

private fun fetchKrakenDollarPrice(): Double =
    parseKrakenDollarPrice(readPriceJson("https://api.kraken.com/0/public/Ticker?pair=XBTUSD"))

internal fun parseKrakenDollarPrice(response: JsonObject): Double {
    check(response.getValue("error").jsonArray.isEmpty()) { "Invalid Kraken ticker response." }
    val ticker = response.getValue("result").jsonObject.values.single().jsonObject
    return requirePositivePrice(ticker.getValue("c").jsonArray.first().jsonPrimitive.content.toDouble())
}

private fun requirePositivePrice(price: Double): Double {
    require(price.isFinite() && price > 0.0) { "Invalid Bitcoin price." }
    return price
}

private fun readPriceJson(url: String): JsonObject {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 5_000
    connection.readTimeout = 5_000
    return try {
        check(connection.responseCode in 200..299) { "Could not fetch the Bitcoin price." }
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        Json.parseToJsonElement(body).jsonObject
    } finally {
        connection.disconnect()
    }
}
