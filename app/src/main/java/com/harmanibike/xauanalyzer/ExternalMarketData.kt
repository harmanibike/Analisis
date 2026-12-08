package com.harmanibike.xauanalyzer

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ExternalQuote(
    val price: Double,
    val timestamp: String,
    val delayedMinutes: Int,
    val isStale: Boolean
)

object ExternalMarketData {
    fun fetchSpot(): ExternalQuote {
        val connection = (URL("https://api.goldprice.dev/v1/spot/XAU-USD-SPOT").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) throw IllegalStateException("Server data harga mengembalikan HTTP $code")
            val json = JSONObject(body)
            val price = json.optString("price").toDoubleOrNull()
                ?: throw IllegalStateException("Harga XAUUSD tidak tersedia dari penyedia data")
            return ExternalQuote(
                price = price,
                timestamp = json.optString("computed_at", ""),
                delayedMinutes = json.optInt("delayed_minutes", 0),
                isStale = json.optBoolean("is_stale", false)
            )
        } finally {
            connection.disconnect()
        }
    }
}
