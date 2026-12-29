package com.dedio.dailypulse.crypto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

enum class CryptoCurrency(val code: String, val symbol: String) {
    EUR("eur", "€"),
    USD("usd", "$");

    companion object {
        fun fromCode(raw: String?): CryptoCurrency {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.code.equals(raw, ignoreCase = true) }
                ?: EUR
        }
    }
}

data class SupportedCoin(
    val coingeckoId: String,
    val symbol: String,
    val name: String,
)

@Serializable
data class CryptoQuote(
    val symbol: String,
    val name: String,
    val price: Double,
    val change24hPercent: Double?,
    val currencyCode: String,
)

object CryptoLogic {

    val SUPPORTED_COINS: List<SupportedCoin> = listOf(
        SupportedCoin("bitcoin", "BTC", "Bitcoin"),
        SupportedCoin("ethereum", "ETH", "Ethereum"),
        SupportedCoin("solana", "SOL", "Solana"),
        SupportedCoin("ripple", "XRP", "XRP"),
        SupportedCoin("cardano", "ADA", "Cardano"),
        SupportedCoin("dogecoin", "DOGE", "Dogecoin"),
        SupportedCoin("binancecoin", "BNB", "BNB"),
        SupportedCoin("litecoin", "LTC", "Litecoin"),
    )

    val DEFAULT_COINS: Set<String> = setOf("BTC", "ETH", "SOL")

    private const val COINGECKO_SIMPLE_PRICE_URL = "https://api.coingecko.com/api/v3/simple/price"
    private val json = Json { ignoreUnknownKeys = true }

    fun normalizeSelectedCoins(selectedSymbols: Set<String>): List<SupportedCoin> {
        val normalized = selectedSymbols.map { it.trim().uppercase() }.toSet()
        return SUPPORTED_COINS.filter { it.symbol in normalized }
    }

    fun buildQueryKey(coins: List<SupportedCoin>, currency: CryptoCurrency): String {
        return "${coins.joinToString(",") { it.symbol }}|${currency.code}"
    }

    fun buildCoinGeckoUrl(coins: List<SupportedCoin>, currency: CryptoCurrency): String {
        val ids = coins.joinToString(",") { it.coingeckoId }
        return "$COINGECKO_SIMPLE_PRICE_URL?ids=$ids&vs_currencies=${currency.code}&include_24hr_change=true"
    }

    /**
     * Parses CoinGecko `/simple/price` JSON payload into [CryptoQuote] items in canonical coin order.
     * Returns null when the response is malformed, contains an API error status, or yields no valid prices.
     */
    fun parseCoinGeckoResponse(
        jsonString: String,
        coins: List<SupportedCoin>,
        currency: CryptoCurrency,
    ): List<CryptoQuote>? {
        if (jsonString.isBlank() || coins.isEmpty()) return null
        return try {
            val element = json.parseToJsonElement(jsonString) as? JsonObject ?: return null
            if (element.containsKey("status") && element["status"] is JsonObject) {
                val statusObj = element["status"] as JsonObject
                if (statusObj.containsKey("error_code")) return null
            }
            val currencyKey = currency.code
            val changeKey = "${currency.code}_24h_change"
            val quotes = mutableListOf<CryptoQuote>()
            coins.forEach { coin ->
                val coinObj = element[coin.coingeckoId] as? JsonObject ?: return@forEach
                val priceElement = coinObj[currencyKey] ?: return@forEach
                val price = priceElement.jsonPrimitive.content.toDoubleOrNull() ?: return@forEach
                if (price <= 0.0) return@forEach
                val changeElement = coinObj[changeKey]
                val change = changeElement?.jsonPrimitive?.content?.toDoubleOrNull()
                quotes.add(
                    CryptoQuote(
                        symbol = coin.symbol,
                        name = coin.name,
                        price = price,
                        change24hPercent = change,
                        currencyCode = currency.name,
                    )
                )
            }
            quotes.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun formatPrice(price: Double, currency: CryptoCurrency, locale: Locale = Locale.US): String {
        val formatted = when {
            price >= 1000.0 -> String.format(locale, "%,.0f", price)
            price >= 1.0 -> String.format(locale, "%,.2f", price)
            else -> String.format(locale, "%.4f", price)
        }
        return "${currency.symbol}$formatted"
    }

    fun formatChange24h(change: Double?, locale: Locale = Locale.US): String {
        if (change == null) return "—"
        val prefix = if (change >= 0.0) "+" else ""
        return "$prefix${String.format(locale, "%.2f", change)}%"
    }

    fun encodeCache(quotes: List<CryptoQuote>): String = json.encodeToString(quotes)

    fun decodeCache(raw: String?): List<CryptoQuote> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<CryptoQuote>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }
}
