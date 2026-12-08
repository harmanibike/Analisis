package com.harmanibike.xauanalyzer

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class MarketCandles(
    val symbol: String,
    val interval: String,
    val candles: List<Candle>,
    val fetchedAtMillis: Long
)

object TwelveDataProvider {
    private const val BASE_URL = "https://api.twelvedata.com/time_series"

    fun fetchCandles(apiKey: String, interval: String, outputSize: Int = 250): MarketCandles {
        require(apiKey.isNotBlank()) { "Masukkan API key Twelve Data terlebih dahulu." }
        val query = "symbol=" + URLEncoder.encode("XAU/USD", "UTF-8") +
            "&interval=" + URLEncoder.encode(interval, "UTF-8") +
            "&outputsize=" + outputSize +
            "&timezone=UTC&apikey=" + URLEncoder.encode(apiKey.trim(), "UTF-8")
        val connection = (URL("$BASE_URL?$query").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) throw IllegalStateException("Twelve Data HTTP $code")
            val json = JSONObject(body)
            if (json.has("status") && json.optString("status") != "ok") {
                throw IllegalStateException(json.optString("message", "Twelve Data menolak permintaan."))
            }
            if (!json.has("values")) {
                throw IllegalStateException(json.optString("message", "Data candle tidak ditemukan."))
            }
            val values = json.getJSONArray("values")
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val candles = buildList {
                for (i in 0 until values.length()) {
                    val item = values.getJSONObject(i)
                    val date = parser.parse(item.getString("datetime")) ?: continue
                    val candle = Candle(
                        time = date.time / 1000L,
                        open = item.getString("open").toDouble(),
                        high = item.getString("high").toDouble(),
                        low = item.getString("low").toDouble(),
                        close = item.getString("close").toDouble(),
                        volume = item.optString("volume", "0").toDoubleOrNull()?.toLong() ?: 0L
                    )
                    if (candle.isValid()) add(candle)
                }
            }.sortedBy { it.time }
            if (candles.isEmpty()) throw IllegalStateException("Respons API tidak berisi candle OHLC valid.")
            return MarketCandles(
                symbol = json.optJSONObject("meta")?.optString("symbol", "XAU/USD") ?: "XAU/USD",
                interval = interval,
                candles = candles,
                fetchedAtMillis = System.currentTimeMillis()
            )
        } finally {
            connection.disconnect()
        }
    }
}
