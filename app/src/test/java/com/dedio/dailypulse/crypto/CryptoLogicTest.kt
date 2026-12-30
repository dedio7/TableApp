package com.dedio.dailypulse.crypto

import org.junit.Assert.*
import org.junit.Test

class CryptoLogicTest {

    @Test
    fun testNormalizeSelectedCoins() {
        val normalized = CryptoLogic.normalizeSelectedCoins(setOf("btc", "ETH", "unknown"))
        assertEquals(2, normalized.size)
        assertEquals("BTC", normalized[0].symbol)
        assertEquals("ETH", normalized[1].symbol)
    }

    @Test
    fun testBuildQueryKey() {
        val coins = listOf(SupportedCoin("bitcoin", "BTC", "Bitcoin"))
        val key = CryptoLogic.buildQueryKey(coins, CryptoCurrency.EUR)
        assertEquals("BTC|eur", key)
    }

    @Test
    fun testParseCoinGeckoResponseValid() {
        val json = """
            {
              "bitcoin": {
                "eur": 65000.5,
                "eur_24h_change": 2.45
              }
            }
        """.trimIndent()
        val coins = listOf(SupportedCoin("bitcoin", "BTC", "Bitcoin"))
        val quotes = CryptoLogic.parseCoinGeckoResponse(json, coins, CryptoCurrency.EUR)
        assertNotNull(quotes)
        assertEquals(1, quotes?.size)
        assertEquals("BTC", quotes!![0].symbol)
        assertEquals(65000.5, quotes[0].price, 0.001)
        assertEquals(2.45, quotes[0].change24hPercent!!, 0.001)
    }

    @Test
    fun testFormatPriceAndChange() {
        assertEquals("€65,000", CryptoLogic.formatPrice(65000.0, CryptoCurrency.EUR))
        assertEquals("+2.45%", CryptoLogic.formatChange24h(2.45))
        assertEquals("-1.20%", CryptoLogic.formatChange24h(-1.2))
        assertEquals("—", CryptoLogic.formatChange24h(null))
    }

    @Test
    fun testCoinSelectionLimitsAndNormalization() {
        val customSet = setOf("BTC", "ETH", "SOL", "XRP", "ADA", "DOGE")
        val normalized = CryptoLogic.normalizeSelectedCoins(customSet)
        assertEquals(6, normalized.size)

        val queryKeyEur = CryptoLogic.buildQueryKey(normalized.take(3), CryptoCurrency.EUR)
        val queryKeyUsd = CryptoLogic.buildQueryKey(normalized.take(3), CryptoCurrency.USD)
        assertNotEquals(queryKeyEur, queryKeyUsd)
        assertTrue(queryKeyEur.endsWith("|eur"))
        assertTrue(queryKeyUsd.endsWith("|usd"))
    }
}
