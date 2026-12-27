package com.invoice.oneclick

import com.invoice.oneclick.ui.screens.formatRate
import com.invoice.oneclick.util.CurrencyConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyConverterTest {

    private val usd = mapOf("PKR" to 280.0, "EUR" to 0.92, "JPY" to 150.0)

    @Test
    fun readsCodeFromSettingValues() {
        assertEquals("PKR", CurrencyConverter.extractCode("Rs — PKR (Pakistani Rupee)"))
        assertEquals("CAD", CurrencyConverter.extractCode("C$ — CAD (Canadian Dollar)"))
        assertEquals("USD", CurrencyConverter.extractCode("$ — USD"))
        assertEquals("EUR", CurrencyConverter.extractCode("€"))
    }

    @Test
    fun crossRatesGoThroughUsd() {
        assertEquals(280.0, CurrencyConverter.crossRate(usd, "USD", "PKR")!!, 1e-9)
        assertEquals(1 / 280.0, CurrencyConverter.crossRate(usd, "PKR", "USD")!!, 1e-12)
        assertEquals(0.92 / 280.0, CurrencyConverter.crossRate(usd, "PKR", "EUR")!!, 1e-12)
        assertEquals(1.0, CurrencyConverter.crossRate(usd, "EUR", "EUR")!!, 0.0)
        assertNull(CurrencyConverter.crossRate(usd, "USD", "SAR"))
    }

    @Test
    fun yenHasNoDecimals() {
        assertEquals(0, CurrencyConverter.decimalsFor("JPY"))
        assertEquals(2, CurrencyConverter.decimalsFor("PKR"))
    }

    @Test
    fun parsesExchangeRateApi() {
        val json = """{"result":"success","base_code":"USD","time_last_update_unix":1798243200,
            "rates":{"USD":1,"PKR":280.5,"EUR":0.92}}"""
        val table = CurrencyConverter.parseErApi(json)
        assertNotNull(table)
        assertEquals(280.5, table!!.rates["PKR"]!!, 1e-9)
        assertEquals(1798243200000L, table.updatedAtMillis)
        assertNull(CurrencyConverter.parseErApi("""{"result":"error"}"""))
    }

    @Test
    fun parsesBackupCurrencyApi() {
        val json = """{"date":"2026-12-26","usd":{"pkr":280.5,"eur":0.92}}"""
        val table = CurrencyConverter.parseFawaz(json)
        assertNotNull(table)
        assertEquals(0.92, table!!.rates["EUR"]!!, 1e-9)
        assertNull(CurrencyConverter.parseFawaz("not json"))
    }

    @Test
    fun formatsRatesReadably() {
        assertEquals("280.5", formatRate(280.5))
        assertEquals("1.0832", formatRate(1.08321))
        assertEquals("0.003571", formatRate(1 / 280.0))
    }
}
