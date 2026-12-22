package com.invoice.oneclick.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

object CurrencyConverter {
    private var cachedRates: Map<String, Double> = emptyMap()
    private var lastFetchTime = 0L

    suspend fun convert(amount: Double, fromCurrency: String, toCurrency: String): Double {
        val base = extractCode(fromCurrency)
        val target = extractCode(toCurrency)
        if (base == target) return amount

        val rates = fetchRates(base)
        val rate = rates[target] ?: 1.0
        return amount * rate
    }

    private suspend fun fetchRates(base: String): Map<String, Double> = withContext(Dispatchers.IO) {
        val currentTime = System.currentTimeMillis()
        if (cachedRates.isNotEmpty() && currentTime - lastFetchTime < 3600_000L) {
            return@withContext cachedRates
        }

        try {
            val url = URL("https://open.er-api.com/v6/latest/$base")
            val jsonStr = url.readText()
            val jsonObj = JSONObject(jsonStr)
            val ratesObj = jsonObj.getJSONObject("rates")
            val map = mutableMapOf<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = ratesObj.getDouble(key)
            }
            cachedRates = map
            lastFetchTime = currentTime
            map
        } catch (e: Exception) {
            e.printStackTrace()
            cachedRates
        }
    }

    private fun extractCode(raw: String): String {
        return when {
            raw.contains("USD", ignoreCase = true) -> "USD"
            raw.contains("EUR", ignoreCase = true) -> "EUR"
            raw.contains("GBP", ignoreCase = true) -> "GBP"
            raw.contains("PKR", ignoreCase = true) -> "PKR"
            raw.contains("INR", ignoreCase = true) -> "INR"
            raw.contains("CAD", ignoreCase = true) -> "CAD"
            raw.contains("AUD", ignoreCase = true) -> "AUD"
            raw.contains("JPY", ignoreCase = true) -> "JPY"
            raw.contains("AED", ignoreCase = true) -> "AED"
            raw.contains("SAR", ignoreCase = true) -> "SAR"
            else -> "USD"
        }
    }
}
