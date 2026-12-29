package com.dedio.dailypulse.crypto

import com.dedio.dailypulse.network.NetworkClient
import com.dedio.dailypulse.network.NetworkResult

sealed class CryptoFetchOutcome {
    data class Success(val quotes: List<CryptoQuote>) : CryptoFetchOutcome()
    data class RateLimited(val code: Int = 429) : CryptoFetchOutcome()
    data class Error(val message: String) : CryptoFetchOutcome()
}

/**
 * Fetches live cryptocurrency prices from CoinGecko's keyless public API.
 * Never embeds API keys and never returns simulated fallback prices.
 */
class CryptoRepository(
    private val getFn: suspend (String) -> NetworkResult = { url -> NetworkClient.performGet(url) },
) {
    suspend fun fetchPrices(
        coins: List<SupportedCoin>,
        currency: CryptoCurrency,
    ): CryptoFetchOutcome {
        if (coins.isEmpty()) {
            return CryptoFetchOutcome.Error("No coins selected")
        }
        val url = CryptoLogic.buildCoinGeckoUrl(coins, currency)
        return when (val result = getFn(url)) {
            is NetworkResult.Success -> {
                val parsed = CryptoLogic.parseCoinGeckoResponse(result.data, coins, currency)
                if (parsed != null) {
                    CryptoFetchOutcome.Success(parsed)
                } else {
                    CryptoFetchOutcome.Error("Invalid CoinGecko response")
                }
            }
            is NetworkResult.Error -> {
                if (result.code == 429) {
                    CryptoFetchOutcome.RateLimited()
                } else {
                    CryptoFetchOutcome.Error(result.message)
                }
            }
        }
    }
}
