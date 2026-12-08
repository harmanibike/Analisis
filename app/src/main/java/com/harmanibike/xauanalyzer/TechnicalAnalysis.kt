package com.harmanibike.xauanalyzer

import kotlin.math.abs

/**
 * Candle order must be oldest -> newest. Prices use the broker's quoted XAUUSD units.
 */
data class Candle(
    val time: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long = 0L
) {
    fun isValid(): Boolean =
        open > 0.0 && high > 0.0 && low > 0.0 && close > 0.0 &&
            high >= maxOf(open, close, low) &&
            low <= minOf(open, close, high)
}

enum class TradeBias { BUY, SELL, WAIT }

data class TechnicalSnapshot(
    val candleCount: Int,
    val lastClose: Double?,
    val ema20: Double?,
    val ema50: Double?,
    val ema200: Double?,
    val rsi14: Double?,
    val macd: Double?,
    val macdSignal: Double?,
    val atr14: Double?,
    val bias: TradeBias,
    val notes: List<String>
)

/**
 * Offline indicator calculations. This class does not fetch broker prices
 * and does not place trades. Supply real OHLC candles to get a snapshot.
 */
object TechnicalAnalysis {
    fun analyze(candles: List<Candle>): TechnicalSnapshot {
        val valid = candles.filter { it.isValid() }.sortedBy { it.time }
        val closes = valid.map { it.close }
        val ema20 = ema(closes, 20).lastOrNull()
        val ema50 = ema(closes, 50).lastOrNull()
        val ema200 = ema(closes, 200).lastOrNull()
        val rsi = rsi(closes, 14)
        val macdLine = macdSeries(closes, 12, 26)
        val macdValue = macdLine.lastOrNull()
        val macdSignal = ema(macdLine, 9).lastOrNull()
        val atrValue = atr(valid, 14)

        val notes = mutableListOf<String>()
        val enoughForTrend = closes.size >= 200
        val bias = if (!enoughForTrend || ema20 == null || ema50 == null || ema200 == null || rsi == null || macdValue == null || macdSignal == null) {
            notes += "Butuh minimal 200 candle valid untuk konfirmasi tren EMA."
            notes += "Sinyal ditahan sampai data indikator mencukupi."
            TradeBias.WAIT
        } else {
            val bullish = ema20!! > ema50!! && ema50 > ema200 &&
                rsi >= 50.0 && macdValue > macdSignal
            val bearish = ema20!! < ema50!! && ema50 < ema200 &&
                rsi <= 50.0 && macdValue < macdSignal
            when {
                bullish -> {
                    notes += "EMA20 > EMA50 > EMA200: struktur tren naik."
                    notes += "RSI dan MACD mendukung momentum bullish."
                    TradeBias.BUY
                }
                bearish -> {
                    notes += "EMA20 < EMA50 < EMA200: struktur tren turun."
                    notes += "RSI dan MACD mendukung momentum bearish."
                    TradeBias.SELL
                }
                else -> {
                    notes += "Konfirmasi EMA, RSI, dan MACD belum searah."
                    TradeBias.WAIT
                }
            }
        }

        if (rsi != null) {
            notes += when {
                rsi >= 70.0 -> "RSI berada di area jenuh beli."
                rsi <= 30.0 -> "RSI berada di area jenuh jual."
                else -> "RSI berada di luar area ekstrem."
            }
        }

        return TechnicalSnapshot(
            candleCount = valid.size,
            lastClose = closes.lastOrNull(),
            ema20 = ema20,
            ema50 = ema50,
            ema200 = ema200,
            rsi14 = rsi,
            macd = macdValue,
            macdSignal = macdSignal,
            atr14 = atrValue,
            bias = bias,
            notes = notes
        )
    }

    fun ema(values: List<Double>, period: Int): List<Double> {
        require(period > 0)
        if (values.isEmpty()) return emptyList()
        val alpha = 2.0 / (period + 1.0)
        val result = ArrayList<Double>(values.size)
        var previous = values.first()
        result += previous
        for (index in 1 until values.size) {
            previous = values[index] * alpha + previous * (1.0 - alpha)
            result += previous
        }
        return result
    }

    fun rsi(closes: List<Double>, period: Int = 14): Double? {
        if (period <= 0 || closes.size <= period) return null
        var gain = 0.0
        var loss = 0.0
        for (i in 1..period) {
            val change = closes[i] - closes[i - 1]
            if (change > 0) gain += change else loss += abs(change)
        }
        var averageGain = gain / period
        var averageLoss = loss / period
        for (i in period + 1 until closes.size) {
            val change = closes[i] - closes[i - 1]
            averageGain = (averageGain * (period - 1) + maxOf(change, 0.0)) / period
            averageLoss = (averageLoss * (period - 1) + maxOf(-change, 0.0)) / period
        }
        if (averageLoss == 0.0) return if (averageGain == 0.0) 50.0 else 100.0
        val relativeStrength = averageGain / averageLoss
        return 100.0 - (100.0 / (1.0 + relativeStrength))
    }

    fun macdSeries(closes: List<Double>, fast: Int = 12, slow: Int = 26): List<Double> {
        require(fast > 0 && slow > fast)
        if (closes.isEmpty()) return emptyList()
        val fastEma = ema(closes, fast)
        val slowEma = ema(closes, slow)
        return fastEma.indices.map { fastEma[it] - slowEma[it] }
    }

    fun atr(candles: List<Candle>, period: Int = 14): Double? {
        if (period <= 0 || candles.size <= period) return null
        val trueRanges = (1 until candles.size).map { index ->
            val current = candles[index]
            val previousClose = candles[index - 1].close
            maxOf(
                current.high - current.low,
                abs(current.high - previousClose),
                abs(current.low - previousClose)
            )
        }
        var average = trueRanges.take(period).average()
        for (index in period until trueRanges.size) {
            average = (average * (period - 1) + trueRanges[index]) / period
        }
        return average
    }
}
