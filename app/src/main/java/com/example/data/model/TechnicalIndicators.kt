package com.example.data.model

import kotlin.math.abs
import kotlin.math.max

object TechnicalIndicators {

    fun calculateSMA(data: List<Double>, period: Int): List<Double?> {
        val sma = mutableListOf<Double?>()
        for (i in data.indices) {
            if (i < period - 1) {
                sma.add(null)
            } else {
                val sum = data.subList(i - period + 1, i + 1).sum()
                sma.add(sum / period)
            }
        }
        return sma
    }

    fun calculateEMA(data: List<Double>, period: Int): List<Double?> {
        val ema = mutableListOf<Double?>()
        if (data.size < period) return data.map { null }
        val multiplier = 2.0 / (period + 1)
        var prevEma: Double? = null

        val smaInitial = calculateSMA(data, period)
        
        for (i in data.indices) {
            if (i < period - 1) {
                ema.add(null)
            } else if (i == period - 1) {
                val initSma = smaInitial[i]
                ema.add(initSma)
                prevEma = initSma
            } else {
                val current = (data[i] - prevEma!!) * multiplier + prevEma
                ema.add(current)
                prevEma = current
            }
        }
        return ema
    }

    fun calculateRSI(data: List<Double>, period: Int = 14): List<Double?> {
        val rsi = mutableListOf<Double?>()
        if (data.size <= period) return data.map { null }

        var avgGain = 0.0
        var avgLoss = 0.0

        for (i in 1..period) {
            val change = data[i] - data[i - 1]
            if (change > 0) avgGain += change else avgLoss -= change
        }
        avgGain /= period
        avgLoss /= period

        rsi.addAll(List(period) { null })
        
        var currentRs = if (avgLoss == 0.0) 100.0 else avgGain / avgLoss
        rsi.add(if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1 + currentRs)))

        for (i in period + 1 until data.size) {
            val change = data[i] - data[i - 1]
            val gain = if (change > 0) change else 0.0
            val loss = if (change < 0) -change else 0.0

            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period

            if (avgLoss == 0.0) {
                rsi.add(100.0)
            } else {
                val rs = avgGain / avgLoss
                rsi.add(100.0 - (100.0 / (1 + rs)))
            }
        }
        return rsi
    }

    fun calculateMACD(data: List<Double>, shortPeriod: Int = 12, longPeriod: Int = 26, signalPeriod: Int = 9): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val shortEma = calculateEMA(data, shortPeriod)
        val longEma = calculateEMA(data, longPeriod)

        val macdLine = mutableListOf<Double?>()
        for (i in data.indices) {
            if (shortEma[i] != null && longEma[i] != null) {
                macdLine.add(shortEma[i]!! - longEma[i]!!)
            } else {
                macdLine.add(null)
            }
        }

        val nonNullMacdIndex = macdLine.indexOfFirst { it != null }
        val signalLine = mutableListOf<Double?>()
        val histogram = mutableListOf<Double?>()

        if (nonNullMacdIndex != -1) {
            val macdValuesForSignal = macdLine.subList(nonNullMacdIndex, macdLine.size).map { it!! }
            val signalEma = calculateEMA(macdValuesForSignal, signalPeriod)

            for (i in 0 until nonNullMacdIndex) {
                signalLine.add(null)
                histogram.add(null)
            }
            for (i in signalEma.indices) {
                signalLine.add(signalEma[i])
                if (signalEma[i] != null) {
                    histogram.add(macdLine[nonNullMacdIndex + i]!! - signalEma[i]!!)
                } else {
                    histogram.add(null)
                }
            }
        } else {
            for (i in data.indices) {
                signalLine.add(null)
                histogram.add(null)
            }
        }

        return Triple(macdLine, signalLine, histogram)
    }

    fun calculateATR(high: List<Double>, low: List<Double>, close: List<Double>, period: Int = 14): List<Double?> {
        val tr = mutableListOf<Double?>()
        if (high.isEmpty() || low.isEmpty() || close.isEmpty()) return emptyList()
        tr.add(high[0] - low[0])
        
        for (i in 1 until high.size) {
            val hl = high[i] - low[i]
            val hc = abs(high[i] - close[i - 1])
            val lc = abs(low[i] - close[i - 1])
            tr.add(max(hl, max(hc, lc)))
        }

        val atr = mutableListOf<Double?>()
        for (i in tr.indices) {
            if (i < period - 1) {
                atr.add(null)
            } else if (i == period - 1) {
                atr.add(tr.subList(0, period).map { it!! }.sum() / period)
            } else {
                val prevAtr = atr[i - 1]!!
                val currentTr = tr[i]!!
                atr.add((prevAtr * (period - 1) + currentTr) / period)
            }
        }
        return atr
    }
}
