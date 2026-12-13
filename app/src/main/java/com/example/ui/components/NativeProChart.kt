package com.example.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CandlePoint
import com.example.data.model.getCurrencySymbol
import com.example.data.model.getFullerSingleLineName
import com.example.ui.theme.*
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalTextApi::class)
@Composable
fun NativeProChart(
    symbol: String,
    timeframe: String,
    candles: List<CandlePoint>,
    showSMA: Boolean,
    showEMA: Boolean,
    showRSI: Boolean,
    showUTBot: Boolean,
    countdownText: String,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    averageEntryPrice: Double? = null,
    callEntryPrice: Double? = null,
    putEntryPrice: Double? = null,
    stopLossPrice: Double? = null,
    takeProfitPrice: Double? = null,
    smaPeriod: Int = 20,
    emaPeriod: Int = 50,
    rsiPeriod: Int = 14,
    utBotSensitivity: Float = 2.0f,
    onLoadMore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val isDark = isDarkThemeEnabled.value

    // Reset pan/zoom/crosshair cleanly whenever symbol or timeframe changes
    var visibleCandleCount by remember(symbol, timeframe) { mutableIntStateOf(42) }
    var horizontalOffset by remember(symbol, timeframe) { mutableIntStateOf(0) }
    var horizontalPanPx by remember(symbol, timeframe) { mutableFloatStateOf(0f) }

    // Y-Axis Zoom & Pan state
    var yZoomFactor by remember(symbol, timeframe) { mutableFloatStateOf(1f) }
    var yPanOffset by remember(symbol, timeframe) { mutableFloatStateOf(0f) }

    var isDraggingPriceBar by remember(symbol, timeframe) { mutableStateOf(false) }
    var isPanningChart by remember(symbol, timeframe) { mutableStateOf(false) }

    // Crosshair state (null if not dragging or long-pressing)
    var dragOffset by remember(symbol, timeframe) { mutableStateOf<Offset?>(null) }

    // Always keep latest candles & callback inside pointerInput blocks
    val currentCandles by rememberUpdatedState(candles)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)

    val currencySymbol = getCurrencySymbol(symbol)
    val priceFormat = remember(symbol) {
        if (symbol == "EURUSD" || symbol == "GBPUSD") "%,.4f" else "%,.2f"
    }

    Box(
        modifier = modifier
            .background(BgMidnight)
            .pointerInput(symbol, timeframe) {
                detectTapGestures(
                    onTap = { dragOffset = null },
                    onDoubleTap = {
                        visibleCandleCount = 42
                        horizontalOffset = 0
                        yZoomFactor = 1f
                        yPanOffset = 0f
                        dragOffset = null
                    },
                    onLongPress = { offset -> dragOffset = offset }
                )
            }
            .pointerInput(symbol, timeframe) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val priceSidebarWidthPx = 68.dp.toPx()
                    if (centroid.x >= size.width - priceSidebarWidthPx) {
                        if (zoom != 1f) yZoomFactor = (yZoomFactor * zoom).coerceIn(0.25f, 6f)
                        if (pan.y != 0f) yPanOffset += pan.y
                    } else {
                        if (zoom != 1f) {
                            val zoomChange = if (zoom > 1.02f) -2 else if (zoom < 0.98f) 2 else 0
                            if (zoomChange != 0) {
                                visibleCandleCount = (visibleCandleCount + zoomChange).coerceIn(14, 120)
                            }
                        }
                    }
                }
            }
            .pointerInput(symbol, timeframe) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val priceSidebarWidthPx = 68.dp.toPx()
                        if (offset.x >= size.width - priceSidebarWidthPx) {
                            isDraggingPriceBar = true
                            isPanningChart = false
                            dragOffset = null
                        } else {
                            isDraggingPriceBar = false
                            if (dragOffset != null) {
                                dragOffset = offset
                                isPanningChart = false
                            } else {
                                isPanningChart = true
                                horizontalPanPx = 0f
                            }
                        }
                    },
                    onDragEnd = {
                        isDraggingPriceBar = false
                        isPanningChart = false
                        if (dragOffset != null && !isPanningChart) dragOffset = null
                    },
                    onDragCancel = {
                        isDraggingPriceBar = false
                        isPanningChart = false
                        if (dragOffset != null && !isPanningChart) dragOffset = null
                    },
                    onDrag = { change, dragAmount ->
                        val activeCandles = currentCandles
                        if (isDraggingPriceBar) {
                            val zoomChange = dragAmount.y * 0.005f
                            yZoomFactor = (yZoomFactor - zoomChange).coerceIn(0.25f, 6f)
                            yPanOffset += dragAmount.y * 0.5f
                        } else if (isPanningChart && activeCandles.isNotEmpty()) {
                            val candleWidth = (size.width - 68.dp.toPx()) / visibleCandleCount.coerceAtLeast(1)
                            horizontalPanPx += dragAmount.x
                            yPanOffset += dragAmount.y

                            if (horizontalPanPx > candleWidth) {
                                val shift = (horizontalPanPx / candleWidth).toInt()
                                val maxOffset = max(0, activeCandles.size - visibleCandleCount)
                                horizontalOffset = (horizontalOffset + shift).coerceAtMost(maxOffset)
                                if (horizontalOffset >= maxOffset - 5) {
                                    currentOnLoadMore()
                                }
                                horizontalPanPx -= shift * candleWidth
                            } else if (horizontalPanPx < -candleWidth) {
                                val shift = (-horizontalPanPx / candleWidth).toInt()
                                horizontalOffset = (horizontalOffset - shift).coerceAtLeast(0)
                                horizontalPanPx += shift * candleWidth
                            }
                        } else if (dragOffset != null) {
                            dragOffset = change.position
                        }
                    }
                )
            }
    ) {
        when {
            errorMessage != null && candles.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BearRed.copy(alpha = 0.14f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = "Feed unavailable",
                                tint = BearRed,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Chart Feed Unavailable",
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMessage,
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentOrange,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("chart_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry Feed", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            candles.isEmpty() || isLoading && candles.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = AccentOrange,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Loading native market candles...",
                            color = TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            else -> {
                val safeOffset = horizontalOffset.coerceIn(0, max(0, candles.size - visibleCandleCount))
                val displayCandles = remember(candles, visibleCandleCount, safeOffset) {
                    val startIndex = max(0, candles.size - visibleCandleCount - safeOffset)
                    val endIndex = min(candles.size, startIndex + visibleCandleCount)
                    if (startIndex < endIndex) candles.subList(startIndex, endIndex) else emptyList()
                }
                val startIndex = remember(candles, visibleCandleCount, safeOffset) {
                    max(0, candles.size - visibleCandleCount - safeOffset)
                }
                val endIndex = remember(candles, startIndex, visibleCandleCount) {
                    min(candles.size, startIndex + visibleCandleCount)
                }

                val smaValues = remember(candles, showSMA, smaPeriod) {
                    if (showSMA) calculateSMA(candles, smaPeriod) else emptyList()
                }
                val emaValues = remember(candles, showEMA, emaPeriod) {
                    if (showEMA) calculateEMA(candles, emaPeriod) else emptyList()
                }
                val rsiValues = remember(candles, showRSI, rsiPeriod) {
                    if (showRSI) calculateRSI(candles, rsiPeriod) else emptyList()
                }
                val utBotEmaPeriod = remember(utBotSensitivity) {
                    max(5, (50 / (utBotSensitivity / 2f)).toInt())
                }
                val utBotEma = remember(candles, showUTBot, utBotEmaPeriod) {
                    if (showUTBot) calculateEMA(candles, utBotEmaPeriod) else emptyList()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (displayCandles.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val width = size.width
                            val height = size.height
                            val priceSidebarWidth = 68.dp.toPx()
                            val timeAxisHeight = 24.dp.toPx()
                            val chartWidth = (width - priceSidebarWidth).coerceAtLeast(1f)
                            val rsiSectionHeight = if (showRSI) height * 0.22f else 0f
                            val mainChartHeight = (height - timeAxisHeight - rsiSectionHeight).coerceAtLeast(1f)

                            var maxPrice = displayCandles.maxOfOrNull { it.high } ?: 100.0
                            var minPrice = displayCandles.minOfOrNull { it.low } ?: 0.0

                            if (showSMA && smaValues.isNotEmpty()) {
                                val activeSma = smaValues.subList(min(smaValues.size, startIndex), min(smaValues.size, endIndex))
                                if (activeSma.isNotEmpty()) {
                                    maxPrice = max(maxPrice, activeSma.maxOrNull() ?: maxPrice)
                                    minPrice = min(minPrice, activeSma.minOrNull() ?: minPrice)
                                }
                            }
                            if (showEMA && emaValues.isNotEmpty()) {
                                val activeEma = emaValues.subList(min(emaValues.size, startIndex), min(emaValues.size, endIndex))
                                if (activeEma.isNotEmpty()) {
                                    maxPrice = max(maxPrice, activeEma.maxOrNull() ?: maxPrice)
                                    minPrice = min(minPrice, activeEma.minOrNull() ?: minPrice)
                                }
                            }

                            val rawRange = max(1e-4, maxPrice - minPrice)
                            val paddingRatio = 0.09
                            val baseMaxPrice = maxPrice + (rawRange * paddingRatio)
                            val baseMinPrice = max(0.0, minPrice - (rawRange * paddingRatio))

                            val centerPrice = (baseMaxPrice + baseMinPrice) / 2.0
                            val halfRange = max(1e-4, (baseMaxPrice - baseMinPrice) / 2.0)
                            val zoomedHalfRange = halfRange / yZoomFactor

                            val pricePerPixel = (zoomedHalfRange * 2) / mainChartHeight
                            val panPriceShift = yPanOffset * pricePerPixel

                            val paddedMaxPrice = centerPrice + zoomedHalfRange + panPriceShift
                            val paddedMinPrice = max(0.0, centerPrice - zoomedHalfRange + panPriceShift)
                            val finalPriceRange = max(1e-4, paddedMaxPrice - paddedMinPrice)

                            fun getPriceY(price: Double): Float {
                                return (mainChartHeight - ((price - paddedMinPrice) / finalPriceRange) * mainChartHeight).toFloat()
                            }

                            val numCandles = displayCandles.size
                            val colWidth = chartWidth / numCandles
                            val candleWidth = (colWidth * 0.68f).coerceAtLeast(2f)

                            // --- 0. Subtle Obsidian Watermark ---
                            val tfFormatted = when (timeframe) {
                                "5S" -> "5s"
                                "15S" -> "15s"
                                "30S" -> "30s"
                                "1M" -> "1m"
                                "3M" -> "3m"
                                "5M" -> "5m"
                                "15M" -> "15m"
                                "30M" -> "30m"
                                "1H" -> "1h"
                                "4H" -> "4h"
                                "1D" -> "1d"
                                "1W" -> "1w"
                                else -> timeframe
                            }
                            val watermarkText = "${getFullerSingleLineName(symbol)} · $tfFormatted"
                            val watermarkStyle = TextStyle(
                                color = if (isDark) TextWhite.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.04f),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaFontFamily
                            )
                            val wmLayout = textMeasurer.measure(watermarkText, watermarkStyle)
                            drawText(
                                textMeasurer = textMeasurer,
                                text = watermarkText,
                                topLeft = Offset(
                                    ((chartWidth - wmLayout.size.width) / 2f).coerceAtLeast(8f),
                                    ((mainChartHeight - wmLayout.size.height) / 2f).coerceAtLeast(8f)
                                ),
                                style = watermarkStyle
                            )

                            // --- 1. Gridlines & Tabular Price Axis ---
                            val gridPaintColor = ChartGridLine
                            val numGridlines = 5
                            for (i in 0..numGridlines) {
                                val ratio = i.toFloat() / numGridlines
                                val y = ratio * mainChartHeight
                                drawLine(
                                    color = gridPaintColor,
                                    start = Offset(0f, y),
                                    end = Offset(chartWidth, y),
                                    strokeWidth = 1f
                                )
                                val gridPrice = paddedMaxPrice - ratio * finalPriceRange
                                val labelText = String.format(Locale.US, priceFormat, gridPrice)
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = labelText,
                                    topLeft = Offset(chartWidth + 6.dp.toPx(), (y - 7.dp.toPx()).coerceAtLeast(2f)),
                                    style = TextStyle(
                                        color = TextMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }

                            // Price-axis vertical separator
                            drawLine(
                                color = BorderNavy,
                                start = Offset(chartWidth, 0f),
                                end = Offset(chartWidth, height - timeAxisHeight),
                                strokeWidth = 1.dp.toPx()
                            )

                            // Time-axis horizontal separator
                            drawLine(
                                color = BorderNavy,
                                start = Offset(0f, height - timeAxisHeight),
                                end = Offset(width, height - timeAxisHeight),
                                strokeWidth = 1.dp.toPx()
                            )

                            // Vertical Gridlines & Time Labels
                            val step = max(1, numCandles / 4)
                            val timeFormatPattern = if (timeframe in listOf("1D", "1W", "1MO", "ALL")) "MMM dd" else "HH:mm"
                            for (i in displayCandles.indices step step) {
                                val x = i * colWidth + colWidth / 2f
                                drawLine(
                                    color = gridPaintColor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, mainChartHeight),
                                    strokeWidth = 1f
                                )
                                val timeStr = DateFormat.format(timeFormatPattern, Date(displayCandles[i].timestamp)).toString()
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = timeStr,
                                    topLeft = Offset((x - 16.dp.toPx()).coerceIn(4f, chartWidth - 40.dp.toPx()), height - timeAxisHeight + 5.dp.toPx()),
                                    style = TextStyle(
                                        color = TextMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                )
                            }

                            // --- 2. Candlesticks & UT Bot Signals ---
                            displayCandles.forEachIndexed { index, candle ->
                                val x = index * colWidth + colWidth / 2f
                                val openY = getPriceY(candle.open)
                                val closeY = getPriceY(candle.close)
                                val highY = getPriceY(candle.high)
                                val lowY = getPriceY(candle.low)

                                val isBullish = candle.close >= candle.open
                                val candleColor = if (isBullish) BullGreen else BearRed

                                drawLine(
                                    color = candleColor,
                                    start = Offset(x, highY),
                                    end = Offset(x, lowY),
                                    strokeWidth = 1.4.dp.toPx()
                                )

                                val top = min(openY, closeY)
                                val bottom = max(openY, closeY)
                                val bodyHeight = max(1.5f, bottom - top)
                                drawRect(
                                    color = candleColor,
                                    topLeft = Offset(x - candleWidth / 2f, top),
                                    size = Size(candleWidth, bodyHeight)
                                )

                                if (showUTBot && utBotEma.isNotEmpty()) {
                                    val globalIdx = startIndex + index
                                    if (globalIdx > 0 && globalIdx < utBotEma.size) {
                                        val currentEma = utBotEma[globalIdx]
                                        val prevEma = utBotEma[globalIdx - 1]
                                        val prevCandle = candles[globalIdx - 1]

                                        val isCrossOver = candle.close > currentEma && prevCandle.close <= prevEma
                                        val isCrossUnder = candle.close < currentEma && prevCandle.close >= prevEma

                                        if (isCrossOver) {
                                            val boxWidth = 30.dp.toPx()
                                            val boxHeight = 15.dp.toPx()
                                            val boxX = (x - boxWidth / 2f).coerceIn(2f, chartWidth - boxWidth - 2f)
                                            val boxY = (lowY + 8.dp.toPx()).coerceAtMost(mainChartHeight - boxHeight - 2f)
                                            drawRoundRect(
                                                color = BullGreen,
                                                topLeft = Offset(boxX, boxY),
                                                size = Size(boxWidth, boxHeight),
                                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                            )
                                            drawText(
                                                textMeasurer = textMeasurer,
                                                text = "BUY",
                                                topLeft = Offset(boxX + 5.dp.toPx(), boxY + 2.dp.toPx()),
                                                style = TextStyle(color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                                            )
                                        } else if (isCrossUnder) {
                                            val boxWidth = 32.dp.toPx()
                                            val boxHeight = 15.dp.toPx()
                                            val boxX = (x - boxWidth / 2f).coerceIn(2f, chartWidth - boxWidth - 2f)
                                            val boxY = (highY - 23.dp.toPx()).coerceAtLeast(2f)
                                            drawRoundRect(
                                                color = BearRed,
                                                topLeft = Offset(boxX, boxY),
                                                size = Size(boxWidth, boxHeight),
                                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                            )
                                            drawText(
                                                textMeasurer = textMeasurer,
                                                text = "SELL",
                                                topLeft = Offset(boxX + 5.dp.toPx(), boxY + 2.dp.toPx()),
                                                style = TextStyle(color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                                            )
                                        }
                                    }
                                }
                            }

                            // --- 3. Moving Average Overlays ---
                            if (showSMA && smaValues.isNotEmpty()) {
                                val path = Path()
                                var isFirst = true
                                displayCandles.forEachIndexed { index, _ ->
                                    val globalIdx = startIndex + index
                                    if (globalIdx < smaValues.size) {
                                        val x = index * colWidth + colWidth / 2f
                                        val y = getPriceY(smaValues[globalIdx]).coerceIn(0f, mainChartHeight)
                                        if (isFirst) {
                                            path.moveTo(x, y)
                                            isFirst = false
                                        } else {
                                            path.lineTo(x, y)
                                        }
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF38BDF8), // Crisp Cyan SMA
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }

                            if (showEMA && emaValues.isNotEmpty()) {
                                val path = Path()
                                var isFirst = true
                                displayCandles.forEachIndexed { index, _ ->
                                    val globalIdx = startIndex + index
                                    if (globalIdx < emaValues.size) {
                                        val x = index * colWidth + colWidth / 2f
                                        val y = getPriceY(emaValues[globalIdx]).coerceIn(0f, mainChartHeight)
                                        if (isFirst) {
                                            path.moveTo(x, y)
                                            isFirst = false
                                        } else {
                                            path.lineTo(x, y)
                                        }
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = AccentOrange, // Warm Amber EMA
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }

                            // --- 4. Live Last-Price Hairline & Right Axis Pill ---
                            candles.lastOrNull()?.let { latest ->
                                val livePrice = latest.close
                                if (livePrice in paddedMinPrice..paddedMaxPrice) {
                                    val liveY = getPriceY(livePrice)
                                    val liveColor = if (latest.close >= latest.open) BullGreen else BearRed
                                    drawLine(
                                        color = liveColor.copy(alpha = 0.65f),
                                        start = Offset(0f, liveY),
                                        end = Offset(chartWidth, liveY),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                    )
                                    val liveTagStr = String.format(Locale.US, priceFormat, livePrice)
                                    drawRoundRect(
                                        color = liveColor,
                                        topLeft = Offset(chartWidth + 2.dp.toPx(), (liveY - 9.dp.toPx()).coerceIn(0f, mainChartHeight - 18.dp.toPx())),
                                        size = Size(priceSidebarWidth - 4.dp.toPx(), 18.dp.toPx()),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = liveTagStr,
                                        topLeft = Offset(chartWidth + 6.dp.toPx(), (liveY - 6.dp.toPx()).coerceIn(2f, mainChartHeight - 15.dp.toPx())),
                                        style = TextStyle(
                                            color = Color.Black,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }

                            // --- 5. Entry, Stop Loss, and Take Profit Lines ---
                            fun drawPriceOverlayLine(price: Double, label: String, lineColor: Color) {
                                if (price in paddedMinPrice..paddedMaxPrice) {
                                    val y = getPriceY(price)
                                    drawLine(
                                        color = lineColor,
                                        start = Offset(0f, y),
                                        end = Offset(chartWidth, y),
                                        strokeWidth = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    )
                                    val fullLabel = "$label $currencySymbol${String.format(Locale.US, priceFormat, price)}"
                                    val measured = textMeasurer.measure(
                                        text = fullLabel,
                                        style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    val pillW = measured.size.width + 10.dp.toPx()
                                    val pillH = measured.size.height + 4.dp.toPx()
                                    val pillY = (y - pillH - 2.dp.toPx()).coerceAtLeast(2f)
                                    drawRoundRect(
                                        color = BgMidnight.copy(alpha = 0.9f),
                                        topLeft = Offset(8.dp.toPx(), pillY),
                                        size = Size(pillW, pillH),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = lineColor.copy(alpha = 0.7f),
                                        topLeft = Offset(8.dp.toPx(), pillY),
                                        size = Size(pillW, pillH),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                        style = Stroke(width = 0.8.dp.toPx())
                                    )
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = fullLabel,
                                        topLeft = Offset(13.dp.toPx(), pillY + 2.dp.toPx()),
                                        style = TextStyle(
                                            color = lineColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }

                            averageEntryPrice?.let { drawPriceOverlayLine(it, "AVG", BullGreen) }
                            callEntryPrice?.let { drawPriceOverlayLine(it, "CALL", Color(0xFF38BDF8)) }
                            putEntryPrice?.let { drawPriceOverlayLine(it, "PUT", AccentOrange) }
                            stopLossPrice?.takeIf { it > 0.0 }?.let { drawPriceOverlayLine(it, "SL", BearRed) }
                            takeProfitPrice?.takeIf { it > 0.0 }?.let { drawPriceOverlayLine(it, "TP", BullGreen) }

                            // --- 6. RSI Sub-pane ---
                            if (showRSI && rsiSectionHeight > 0f) {
                                val rsiStartY = height - timeAxisHeight - rsiSectionHeight
                                drawRect(
                                    color = if (isDark) Color(0xFF0A0F1A) else Color(0xFFF1F5F9),
                                    topLeft = Offset(0f, rsiStartY),
                                    size = Size(chartWidth, rsiSectionHeight)
                                )
                                drawLine(
                                    color = BorderNavy,
                                    start = Offset(0f, rsiStartY),
                                    end = Offset(width, rsiStartY),
                                    strokeWidth = 1.dp.toPx()
                                )

                                listOf(30f, 50f, 70f).forEach { lvl ->
                                    val y = rsiStartY + rsiSectionHeight * (1f - lvl / 100f)
                                    drawLine(
                                        color = if (lvl == 50f) TextMuted.copy(alpha = 0.2f) else AccentOrange.copy(alpha = 0.35f),
                                        start = Offset(0f, y),
                                        end = Offset(chartWidth, y),
                                        strokeWidth = 1f,
                                        pathEffect = if (lvl != 50f) PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f) else null
                                    )
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = lvl.toInt().toString(),
                                        topLeft = Offset(chartWidth + 6.dp.toPx(), y - 6.dp.toPx()),
                                        style = TextStyle(
                                            color = TextMuted,
                                            fontSize = 8.sp,
                                            fontFamily = JetBrainsMonoFontFamily
                                        )
                                    )
                                }

                                if (rsiValues.isNotEmpty()) {
                                    val path = Path()
                                    var isFirst = true
                                    displayCandles.forEachIndexed { index, _ ->
                                        val globalIdx = startIndex + index
                                        if (globalIdx < rsiValues.size) {
                                            val x = index * colWidth + colWidth / 2f
                                            val ratio = (rsiValues[globalIdx] / 100.0).toFloat().coerceIn(0f, 1f)
                                            val y = rsiStartY + rsiSectionHeight * (1f - ratio)
                                            if (isFirst) {
                                                path.moveTo(x, y)
                                                isFirst = false
                                            } else {
                                                path.lineTo(x, y)
                                            }
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = AccentOrange,
                                        style = Stroke(width = 1.3.dp.toPx())
                                    )
                                }

                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = "RSI ($rsiPeriod)",
                                    topLeft = Offset(10.dp.toPx(), rsiStartY + 4.dp.toPx()),
                                    style = TextStyle(
                                        color = AccentOrange,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            // --- 7. Crosshair & Precision OHLC HUD ---
                            dragOffset?.let { offset ->
                                val touchX = offset.x
                                if (touchX in 0f..chartWidth) {
                                    val hoveredIdx = (touchX / colWidth).toInt().coerceIn(0, numCandles - 1)
                                    val candle = displayCandles[hoveredIdx]
                                    val x = hoveredIdx * colWidth + colWidth / 2f
                                    val touchY = offset.y.coerceIn(0f, mainChartHeight)
                                    val touchPrice = paddedMaxPrice - (touchY / mainChartHeight) * finalPriceRange

                                    drawLine(
                                        color = TextMuted.copy(alpha = 0.65f),
                                        start = Offset(x, 0f),
                                        end = Offset(x, height - timeAxisHeight),
                                        strokeWidth = 1f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                                    )
                                    drawLine(
                                        color = TextMuted.copy(alpha = 0.65f),
                                        start = Offset(0f, touchY),
                                        end = Offset(chartWidth, touchY),
                                        strokeWidth = 1f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                                    )

                                    val timeStr = DateFormat.format("MMM dd HH:mm", Date(candle.timestamp)).toString()
                                    val detailStr = "$timeStr  |  O ${String.format(Locale.US, priceFormat, candle.open)}  H ${String.format(Locale.US, priceFormat, candle.high)}  L ${String.format(Locale.US, priceFormat, candle.low)}  C ${String.format(Locale.US, priceFormat, candle.close)}"
                                    val hudStyle = TextStyle(
                                        color = TextWhite,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    )
                                    val hudLayout = textMeasurer.measure(detailStr, hudStyle)
                                    val padX = 8.dp.toPx()
                                    val padY = 5.dp.toPx()
                                    val boxW = (hudLayout.size.width + padX * 2f).coerceAtMost(chartWidth - 12.dp.toPx())
                                    val boxH = hudLayout.size.height + padY * 2f

                                    val boxX = (x - boxW / 2f).coerceIn(6.dp.toPx(), max(6.dp.toPx(), chartWidth - boxW - 6.dp.toPx()))
                                    val boxY = if (touchY - boxH - 14.dp.toPx() < 6.dp.toPx()) {
                                        touchY + 14.dp.toPx()
                                    } else {
                                        touchY - boxH - 14.dp.toPx()
                                    }

                                    drawRoundRect(
                                        color = SurfaceDark.copy(alpha = 0.96f),
                                        topLeft = Offset(boxX, boxY),
                                        size = Size(boxW, boxH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = AccentOrange.copy(alpha = 0.85f),
                                        topLeft = Offset(boxX, boxY),
                                        size = Size(boxW, boxH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = detailStr,
                                        topLeft = Offset(boxX + padX, boxY + padY),
                                        style = hudStyle
                                    )

                                    val tagPriceText = String.format(Locale.US, priceFormat, touchPrice)
                                    drawRoundRect(
                                        color = AccentOrange,
                                        topLeft = Offset(chartWidth + 2.dp.toPx(), (touchY - 9.dp.toPx()).coerceIn(0f, mainChartHeight - 18.dp.toPx())),
                                        size = Size(priceSidebarWidth - 4.dp.toPx(), 18.dp.toPx()),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                    drawText(
                                        textMeasurer = textMeasurer,
                                        text = tagPriceText,
                                        topLeft = Offset(chartWidth + 6.dp.toPx(), (touchY - 6.dp.toPx()).coerceIn(2f, mainChartHeight - 15.dp.toPx())),
                                        style = TextStyle(
                                            color = Color.Black,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // --- Active Indicators Legend Overlay (Top-Left, compact) ---
                    if (showSMA || showEMA || showUTBot) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 10.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showSMA) {
                                ChartLegendPill("SMA($smaPeriod)", Color(0xFF38BDF8))
                            }
                            if (showEMA) {
                                ChartLegendPill("EMA($emaPeriod)", AccentOrange)
                            }
                            if (showUTBot) {
                                ChartLegendPill("UT Bot", BullGreen)
                            }
                        }
                    }

                    // --- Top-Right Next Candle Countdown Pill ---
                    if (countdownText.isNotBlank()) {
                        Surface(
                            color = SurfaceDark.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, BorderNavy),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 74.dp, top = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(BullGreen, CircleShape)
                                )
                                Text(
                                    text = countdownText,
                                    color = TextWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TabularNumberStyle
                                )
                            }
                        }
                    }

                    // --- Jump to Latest / Reset View Chip when panned or zoomed ---
                    val isViewportModified = safeOffset > 0 || yZoomFactor != 1f || yPanOffset != 0f
                    AnimatedVisibility(
                        visible = isViewportModified,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 76.dp, bottom = 32.dp)
                    ) {
                        Surface(
                            onClick = {
                                visibleCandleCount = 42
                                horizontalOffset = 0
                                yZoomFactor = 1f
                                yPanOffset = 0f
                                dragOffset = null
                            },
                            color = SurfaceCard.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, AccentOrange.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("chart_reset_view_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Latest",
                                    color = AccentOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Jump to latest candle",
                                    tint = AccentOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendPill(label: String, color: Color) {
    Surface(
        color = SurfaceDark.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, CircleShape)
            )
            Text(
                text = label,
                color = TextWhite,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
