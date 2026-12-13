package com.example.data.api

import com.example.BuildConfig
import com.example.data.model.CandlePoint
import com.example.data.model.TechnicalIndicators
import com.example.ui.components.*
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class AiPredictionResult(
    val prediction: String, // "BULLISH", "BEARISH", "SIDEWAYS"
    val confidence_score: String, // e.g., "78%"
    val direction_bias: String, // Expected movement with upside target and downside invalidation level
    val key_levels: KeyLevels,
    val technical_summary: List<String>
)

@JsonClass(generateAdapter = true)
data class KeyLevels(
    val support_1: Double,
    val support_2: Double,
    val resistance_1: Double,
    val resistance_2: Double,
    val stop_loss: Double,
    val target: Double
)

object AiPredictorService {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(AiPredictionResult::class.java)

    suspend fun analyzeStock(symbol: String, candles: List<CandlePoint>): AiPredictionResult? = withContext(Dispatchers.IO) {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") return@withContext null

        if (candles.isEmpty()) return@withContext null

        // Calculate technicals
        val closes = candles.map { it.close }
        val highs = candles.map { it.high }
        val lows = candles.map { it.low }

        val ema20 = TechnicalIndicators.calculateEMA(closes, 20)
        val ema50 = TechnicalIndicators.calculateEMA(closes, 50)
        val ema200 = TechnicalIndicators.calculateEMA(closes, 200)
        val rsi = TechnicalIndicators.calculateRSI(closes)
        val (macdLine, signalLine, _) = TechnicalIndicators.calculateMACD(closes)
        val atr = TechnicalIndicators.calculateATR(highs, lows, closes)

        // Get latest values
        val currentPrice = closes.last()
        val cEma20 = ema20.lastOrNull() ?: 0.0
        val cEma50 = ema50.lastOrNull() ?: 0.0
        val cEma200 = ema200.lastOrNull() ?: 0.0
        val cRsi = rsi.lastOrNull() ?: 50.0
        val cMacd = macdLine.lastOrNull() ?: 0.0
        val cSignal = signalLine.lastOrNull() ?: 0.0
        val cAtr = atr.lastOrNull() ?: 0.0

        val maxHigh = highs.maxOrNull() ?: currentPrice
        val minLow = lows.minOrNull() ?: currentPrice

        val prompt = """
            You are an expert AI Quantitative Financial Analyst. Analyze the following technical parameters for the asset $symbol and generate a directional forecast.
            
            Current Price: $currentPrice
            Recent High: $maxHigh
            Recent Low: $minLow
            EMA 20: $cEma20
            EMA 50: $cEma50
            EMA 200: $cEma200
            RSI (14): $cRsi
            MACD Line: $cMacd
            Signal Line: $cSignal
            ATR (14): $cAtr
            
            Based on these inputs, perform a multi-timeframe analysis:
            - Overall Long-term Trend (using EMA 200)
            - Medium-term Trend (using EMA 50)
            - Short-term Trigger (using EMA 20, RSI, MACD)
            
            Output your analysis STRICTLY in the following JSON format. Do not include markdown formatting (like ```json), just the raw JSON object:
            {
              "prediction": "BULLISH", // or "BEARISH" or "SIDEWAYS"
              "confidence_score": "78%",
              "direction_bias": "Expected upward movement with target at X and stop loss at Y.",
              "key_levels": {
                "support_1": 100.50,
                "support_2": 95.00,
                "resistance_1": 110.00,
                "resistance_2": 115.50,
                "stop_loss": 98.00,
                "target": 112.00
              },
              "technical_summary": [
                "Price is above EMA 200 indicating long term uptrend.",
                "RSI is neutral at 55.",
                "MACD crossed above signal line."
              ]
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt)
                    )
                )
            )
        )

        try {
            val response = GeminiApiClient.api.generateContent(key, request)
            var jsonString = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: return@withContext null
            // Remove markdown code blocks if the model includes them despite instructions
            jsonString = jsonString.replace("```json", "").replace("```", "").trim()
            
            adapter.fromJson(jsonString)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    // Fallback Mock for when API Key is not available or fails
    fun getMockPrediction(symbol: String, currentPrice: Double): AiPredictionResult {
        val volatility = currentPrice * 0.05
        return AiPredictionResult(
            prediction = "BULLISH",
            confidence_score = "82%",
            direction_bias = "Expected upward movement with target at ${String.format("%.2f", currentPrice + volatility * 2)} and stop loss at ${String.format("%.2f", currentPrice - volatility)}.",
            key_levels = KeyLevels(
                support_1 = currentPrice - volatility,
                support_2 = currentPrice - volatility * 2,
                resistance_1 = currentPrice + volatility,
                resistance_2 = currentPrice + volatility * 2,
                stop_loss = currentPrice - volatility * 1.5,
                target = currentPrice + volatility * 1.8
            ),
            technical_summary = listOf(
                "Price is above the 50-day and 200-day moving averages, indicating a strong long-term uptrend.",
                "RSI is currently at 58, showing healthy momentum without being overbought.",
                "MACD recently experienced a bullish crossover above the signal line.",
                "Recent price action shows a series of higher highs and higher lows."
            )
        )
    }
}
