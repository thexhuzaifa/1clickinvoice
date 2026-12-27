package com.invoice.oneclick.util

import android.content.Context
import androidx.room.withTransaction
import com.invoice.oneclick.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Live exchange rates for the currency setting.
 *
 * - Rates come from ExchangeRate-API's free open endpoint (no API key), with the free
 *   fawazahmed0 currency API (via jsDelivr) as a backup source.
 * - The last good USD-based table is cached on the device, so a change of currency still works
 *   offline with the last known rate (the dialog shows how old it is).
 * - When the currency changes, [convertAllAmounts] converts item prices, invoice line prices,
 *   invoice totals and recorded payments in one database transaction.
 */
object CurrencyConverter {

    /** Rates newer than this are used without asking the network again. */
    private const val FRESH_FOR_MS = 6 * 60 * 60 * 1000L
    private const val PREFS = "exchange_rates"
    private const val KEY_JSON = "usd_rates_json"
    private const val KEY_UPDATED = "usd_rates_updated"
    private const val KEY_SOURCE = "usd_rates_source"

    const val SOURCE_ER_API = "ExchangeRate-API"
    const val SOURCE_FAWAZ = "Currency API (jsDelivr)"

    /** Exchange rate from one currency to another, and where/when it came from. */
    data class Rate(
        val from: String,
        val to: String,
        val value: Double,
        val updatedAtMillis: Long,
        val source: String,
        /** True when the network failed and the last saved rates were used. */
        val fromCache: Boolean
    )

    data class UsdTable(val rates: Map<String, Double>, val updatedAtMillis: Long, val source: String)

    /** Currency code ("USD", "PKR", ...) from a setting such as "Rs — PKR (Pakistani Rupee)". */
    fun extractCode(raw: String): String {
        val upper = raw.uppercase(Locale.US)
        val codes = listOf("USD", "EUR", "GBP", "PKR", "INR", "CAD", "AUD", "JPY", "AED", "SAR")
        codes.firstOrNull { upper.contains(it) }?.let { return it }
        // Older saved values may only hold the symbol.
        return when (CurrencyFormatter.extractSymbol(raw)) {
            "€" -> "EUR"
            "£" -> "GBP"
            "Rs" -> "PKR"
            "₹" -> "INR"
            "C$" -> "CAD"
            "A$" -> "AUD"
            "¥" -> "JPY"
            "د.إ" -> "AED"
            "ر.س" -> "SAR"
            else -> "USD"
        }
    }

    /** Decimal places that a currency normally uses. */
    fun decimalsFor(code: String): Int = if (code == "JPY") 0 else 2

    /**
     * Gets the rate [from] -> [to]. Tries the saved rates if they are recent, then the network,
     * then falls back to the saved rates of any age. Returns null only when there has never been
     * a successful download on this device and the network is unavailable.
     */
    suspend fun getRate(context: Context, from: String, to: String, forceRefresh: Boolean = false): Rate? =
        withContext(Dispatchers.IO) {
            val fromCode = extractCode(from)
            val toCode = extractCode(to)
            val now = System.currentTimeMillis()
            if (fromCode == toCode) return@withContext Rate(fromCode, toCode, 1.0, now, "", false)

            val cached = loadCache(context)
            if (!forceRefresh && cached != null && now - cached.updatedAtMillis < FRESH_FOR_MS) {
                crossRate(cached.rates, fromCode, toCode)?.let {
                    return@withContext Rate(fromCode, toCode, it, cached.updatedAtMillis, cached.source, false)
                }
            }

            val fresh = downloadUsdTable()
            if (fresh != null) {
                saveCache(context, fresh)
                crossRate(fresh.rates, fromCode, toCode)?.let {
                    return@withContext Rate(fromCode, toCode, it, fresh.updatedAtMillis, fresh.source, false)
                }
            }

            cached?.let { table ->
                crossRate(table.rates, fromCode, toCode)?.let {
                    return@withContext Rate(fromCode, toCode, it, table.updatedAtMillis, table.source, true)
                }
            }
            null
        }

    /** Converts every stored money amount by [rate], rounded to the target currency's decimals. */
    suspend fun convertAllAmounts(db: AppDatabase, rate: Double, targetCode: String) {
        val decimals = decimalsFor(targetCode)
        db.withTransaction {
            db.itemDao().convertPrices(rate, decimals)
            db.invoiceDao().convertLineItemPrices(rate, decimals)
            db.invoiceDao().convertInvoiceTotals(rate, decimals)
            db.invoiceDao().convertPayments(rate, decimals)
            db.invoiceDao().convertAmountsPaid(rate, decimals)
        }
    }

    /** Rate between two currencies from a USD-based table (USD = 1). */
    fun crossRate(usdRates: Map<String, Double>, from: String, to: String): Double? {
        if (from == to) return 1.0
        val fromPerUsd = if (from == "USD") 1.0 else usdRates[from] ?: return null
        val toPerUsd = if (to == "USD") 1.0 else usdRates[to] ?: return null
        if (fromPerUsd <= 0.0 || toPerUsd <= 0.0) return null
        return toPerUsd / fromPerUsd
    }

    /** Parses https://open.er-api.com/v6/latest/USD. */
    fun parseErApi(json: String): UsdTable? = try {
        val obj = JSONObject(json)
        if (obj.optString("result") != "success" || obj.optString("base_code") != "USD") {
            null
        } else {
            val ratesObj = obj.getJSONObject("rates")
            val map = HashMap<String, Double>()
            ratesObj.keys().forEach { key -> map[key.uppercase(Locale.US)] = ratesObj.getDouble(key) }
            val updated = obj.optLong("time_last_update_unix", 0L) * 1000L
            UsdTable(map, if (updated > 0) updated else System.currentTimeMillis(), SOURCE_ER_API)
        }
    } catch (e: Exception) {
        null
    }

    /** Parses https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json. */
    fun parseFawaz(json: String): UsdTable? = try {
        val obj = JSONObject(json)
        val ratesObj = obj.getJSONObject("usd")
        val map = HashMap<String, Double>()
        ratesObj.keys().forEach { key -> map[key.uppercase(Locale.US)] = ratesObj.getDouble(key) }
        val updated = runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(obj.getString("date"))?.time
        }.getOrNull() ?: System.currentTimeMillis()
        if (map.isEmpty()) null else UsdTable(map, updated, SOURCE_FAWAZ)
    } catch (e: Exception) {
        null
    }

    private fun downloadUsdTable(): UsdTable? {
        httpGet("https://open.er-api.com/v6/latest/USD")?.let { parseErApi(it) }?.let { return it }
        httpGet("https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json")
            ?.let { parseFawaz(it) }?.let { return it }
        return null
    }

    private fun httpGet(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
            }
            if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun loadCache(context: Context): UsdTable? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_JSON, null) ?: return null
        return try {
            val obj = JSONObject(json)
            val map = HashMap<String, Double>()
            obj.keys().forEach { key -> map[key] = obj.getDouble(key) }
            UsdTable(map, prefs.getLong(KEY_UPDATED, 0L), prefs.getString(KEY_SOURCE, SOURCE_ER_API) ?: SOURCE_ER_API)
        } catch (e: Exception) {
            null
        }
    }

    private fun saveCache(context: Context, table: UsdTable) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_JSON, JSONObject(table.rates as Map<*, *>).toString())
            .putLong(KEY_UPDATED, table.updatedAtMillis)
            .putString(KEY_SOURCE, table.source)
            .apply()
    }
}
