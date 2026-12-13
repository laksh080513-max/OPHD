package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CandlePoint
import com.example.data.model.formatPointedChange
import com.example.data.model.formatPrice
import com.example.data.model.getCurrencySymbol
import com.example.data.model.getMarketStatus
import com.example.data.repository.TradeRepository
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Groww-style Stock Detail Modal / Screen
 *
 * Implements the exact layout requested:
 * - Dynamic Logo badge: Changes every time a new stock is selected (custom branded styling, gradients, monograms)
 * - Dynamic Name & Ticker: Displays the correct company name and exchange
 * - Live Price & Pointed Change: Formatted with exact currency (₹ or $) and timeframe label
 * - Small Chart Area:
 *     - Candlestick chart with wicks and volume bars at the bottom
 *     - Floating circular widen button (⛶) at bottom right to launch the full Pro Chart
 *     - Interactive touch scrubbing showing candle details
 * - Timeframe Row: 1D | 1W | 1M | 3M | 6M | 1Y | 5Y | All with pill highlight and chart-type toggle icon
 * - Tabs: Overview | Technicals | News
 * - Action Bar: SIP | Sell | Buy
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrowwStockMenu(
    symbol: String,
    name: String,
    currentPrice: Double,
    changeAmount: Double,
    changePercent: Double,
    repository: TradeRepository,
    onWidenClick: () -> Unit,
    onDismiss: () -> Unit,
    onBuyClick: () -> Unit,
    onSellClick: () -> Unit,
    onSelectOtherStock: ((String, String) -> Unit)? = null
) {
    var activeSymbol by remember(symbol) { mutableStateOf(symbol) }
    var activeName by remember(symbol, name) { mutableStateOf(getProperName(symbol, name)) }
    var selectedTimeframe by remember { mutableStateOf("ALL") }
    var isCandleMode by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf("Overview") }
    var isBookmarked by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showSIPDialog by remember { mutableStateOf(false) }

    // Chart state
    var candles by remember { mutableStateOf<List<CandlePoint>>(emptyList()) }
    var isLoadingChart by remember { mutableStateOf(true) }
    var touchCandle by remember { mutableStateOf<CandlePoint?>(null) }
    var touchIndex by remember { mutableStateOf<Int?>(null) }
    
    // AI Prediction State
    var aiPrediction by remember { mutableStateOf<com.example.data.api.AiPredictionResult?>(null) }

    val livePrice = remember(activeSymbol, currentPrice) {
        repository.ensureLivePrice(activeSymbol).let { if (it > 0.0) it else currentPrice }
    }

    // Load candles whenever activeSymbol or selectedTimeframe changes
    LaunchedEffect(activeSymbol, selectedTimeframe) {
        isLoadingChart = true
        touchCandle = null
        touchIndex = null
        val points = withContext(Dispatchers.IO) {
            val list = repository.fetchCandles(activeSymbol, selectedTimeframe)
            if (list.size >= 15) list
            else repository.generateHistoricalCandles(activeSymbol, selectedTimeframe, count = 60)
        }
        candles = points
        isLoadingChart = false
    }

    // Calculated price & change based on touch scrubbing or live price
    val displayPrice = touchCandle?.close ?: livePrice
    val baseFirstPrice = candles.firstOrNull()?.open ?: (displayPrice - changeAmount)
    val displayChange = if (touchCandle != null) {
        displayPrice - baseFirstPrice
    } else {
        if (candles.size >= 2) candles.last().close - candles.first().open else changeAmount
    }
    val displayChangePercent = if (baseFirstPrice > 0.0) (displayChange / baseFirstPrice) * 100.0 else changePercent
    val isPositive = displayChange >= 0.0
    val trendColor = if (isPositive) Color(0xFF00D09C) else Color(0xFFFF5948)

    val cleanTicker = cleanSymbolTicker(activeSymbol)
    val exchangeName = detectExchange(activeSymbol)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF07080A),
        contentColor = com.example.ui.theme.TextWhite,
        dragHandle = null,
        modifier = Modifier
            .testTag("groww_stock_modal")
    ) {
        Box(modifier = Modifier.background(Color(0xFF07080A))) {
            Column(
                modifier = Modifier
                    .padding(bottom = 76.dp) // Leave space for sticky bottom buttons
                    .verticalScroll(rememberScrollState())
            ) {
                // 1. TOP BAR (Back, Refresh, Alert, Bookmark, Search)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = com.example.ui.theme.TextWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Circular refresh icon
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF161920))
                                .clickable {
                                    // Trigger instant reload of candles
                                    isLoadingChart = true
                                    candles = repository.generateHistoricalCandles(activeSymbol, selectedTimeframe, count = 45)
                                    isLoadingChart = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = Color(0xFF00D09C),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Alarm / Price alert clock icon
                        IconButton(
                            onClick = { /* Price alert toggle */ },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = "Alert",
                                tint = Color.LightGray,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Bookmark / Watchlist icon
                        IconButton(
                            onClick = { isBookmarked = !isBookmarked },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Watchlist",
                                tint = if (isBookmarked) Color(0xFF00D09C) else Color.LightGray,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Search icon (allows instant switching to another stock)
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search another stock",
                                tint = Color.LightGray,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. HEADER WITH MARKET LOGO + TICKER & NAME + LIVE PRICE & PROFIT/LOSS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Column: Real Market Logo + Ticker Symbol & Full Company Name
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RealStockOrFundLogo(
                            symbol = activeSymbol,
                            name = activeName,
                            size = 42.dp,
                            shape = RoundedCornerShape(10.dp)
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = cleanTicker,
                                    color = com.example.ui.theme.TextWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                // Exchange Badge
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when (exchangeName) {
                                                "NSE" -> Color(0xFF1E88E5).copy(alpha = 0.2f)
                                                "BSE" -> Color(0xFF00ACC1).copy(alpha = 0.2f)
                                                "MCX" -> Color(0xFFFFB300).copy(alpha = 0.2f)
                                                "CRYPTO" -> Color(0xFF8E24AA).copy(alpha = 0.2f)
                                                else -> Color(0xFF43A047).copy(alpha = 0.2f)
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = exchangeName,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (exchangeName) {
                                            "NSE" -> Color(0xFF90CAF9)
                                            "BSE" -> Color(0xFF80DEEA)
                                            "MCX" -> Color(0xFFFFE082)
                                            "CRYPTO" -> Color(0xFFCE93D8)
                                            else -> Color(0xFFA5D6A7)
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = activeName,
                                color = Color(0xFFA0A5B5),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Column: Live Price + Pointed Value Change & Percent
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = displayPrice.formatPrice(activeSymbol),
                            color = com.example.ui.theme.TextWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        val formattedPointed = formatPointedChange(activeSymbol, displayChange, displayChangePercent)
                        Text(
                            text = formattedPointed,
                            color = trendColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. SMALL CHART AREA (Candlestick chart with volume & floating widen button)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .padding(horizontal = 12.dp)
                ) {
                    if (isLoadingChart) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF00D09C),
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    } else if (candles.isNotEmpty()) {
                        GrowwInteractiveCanvas(
                            candles = candles,
                            isCandleMode = isCandleMode,
                            touchIndex = touchIndex,
                            onTouchIndex = { idx ->
                                touchIndex = idx
                                touchCandle = if (idx != null && idx in candles.indices) candles[idx] else null
                            },
                            targetPrice = if (activeTab == "AI Analysis") aiPrediction?.key_levels?.target else null,
                            stopLossPrice = if (activeTab == "AI Analysis") aiPrediction?.key_levels?.stop_loss else null,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Market data updating...",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // REAL LOGO HUD BADGE DIRECTLY ON THE SMALL CHART
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF131722).copy(alpha = 0.90f))
                            .border(1.dp, Color(0xFF2A2E39), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RealStockOrFundLogo(
                            symbol = activeSymbol,
                            name = activeName,
                            size = 22.dp,
                            shape = RoundedCornerShape(6.dp)
                        )
                        Text(
                            text = cleanTicker,
                            color = com.example.ui.theme.TextWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val isFund = remember(activeSymbol, activeName) {
                            RealLogoProvider.resolveLogo(activeSymbol, activeName).isMutualFund
                        }
                        if (isFund) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF00D09C).copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "MUTUAL FUND",
                                    color = Color(0xFF00D09C),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Floating circular widen button at the bottom-right corner of the chart area (requested)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF13161C))
                            .border(1.dp, Color(0xFF2C3240), CircleShape)
                            .clickable {
                                onWidenClick()
                                onDismiss()
                            }
                            .testTag("widen_pro_chart_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Widen to Pro Chart",
                            tint = com.example.ui.theme.TextWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 6. TIMEFRAME BAR
                val timeframes = listOf("1M", "5M", "15M", "1H", "1D", "1W", "1MO", "ALL")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    timeframes.forEach { tf ->
                        val isSelected = selectedTimeframe == tf
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .border(1.2.dp, com.example.ui.theme.TextWhite, RoundedCornerShape(16.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    } else {
                                        Modifier
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    }
                                )
                                .clickable { selectedTimeframe = tf }
                                .testTag("timeframe_$tf"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf,
                                color = if (isSelected) com.example.ui.theme.TextWhite else Color(0xFF7E8698),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }

                    // Toggle icon on right of timeframe row (Candles vs Line)
                    IconButton(
                        onClick = { isCandleMode = !isCandleMode },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Toggle Line or Candle",
                            tint = Color(0xFF00D09C),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 7. NAVIGATION TABS (Overview | Technicals | News)
                val tabs = listOf("Overview", "Technicals", "AI Analysis", "News")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    tabs.forEach { tabName ->
                        val isTabSelected = activeTab == tabName
                        Column(
                            modifier = Modifier
                                .clickable { activeTab = tabName }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = tabName,
                                color = if (isTabSelected) com.example.ui.theme.TextWhite else Color(0xFF7E8698),
                                fontSize = 15.sp,
                                fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (isTabSelected) {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(2.dp)
                                        .background(com.example.ui.theme.TextWhite)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = Color(0xFF1E232F),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 8. TAB CONTENTS
                when (activeTab) {
                    "Overview" -> {
                        OverviewContent(
                            symbol = activeSymbol,
                            price = displayPrice,
                            candles = candles
                        )
                    }
                    "Technicals" -> {
                        TechnicalsContent(
                            symbol = activeSymbol,
                            isPositive = isPositive
                        )
                    }
                    "AI Analysis" -> {
                        AiPredictorContent(
                            symbol = activeSymbol,
                            currentPrice = displayPrice,
                            candles = candles,
                            predictionResult = aiPrediction,
                            onPredictionResult = { aiPrediction = it }
                        )
                    }
                    "News" -> {
                        NewsContent(stockName = activeName)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // 9. FIXED BOTTOM ACTION BAR (SIP | Sell | Buy)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                color = Color(0xFF07080A),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // SIP button
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF12151B))
                            .border(1.dp, Color(0xFF282D3B), RoundedCornerShape(10.dp))
                            .clickable { showSIPDialog = true }
                            .testTag("groww_sip_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SIP",
                            color = com.example.ui.theme.TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Sell button (warm coral red)
                    Button(
                        onClick = {
                            onDismiss()
                            onSellClick()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5948)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("groww_sell_button")
                    ) {
                        Text(
                            text = "Sell",
                            color = com.example.ui.theme.TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Buy button (emerald green)
                    Button(
                        onClick = {
                            onDismiss()
                            onBuyClick()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00D09C)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("groww_buy_button")
                    ) {
                        Text(
                            text = "Buy",
                            color = com.example.ui.theme.TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Quick stock search dialog allowing user to tap another stock to watch the logo and name change!
    if (showSearchDialog) {
        StockSwitcherDialog(
            currentSymbol = activeSymbol,
            onDismiss = { showSearchDialog = false },
            onSelectStock = { newSym, newName ->
                activeSymbol = newSym
                activeName = newName
                showSearchDialog = false
                onSelectOtherStock?.invoke(newSym, newName)
            }
        )
    }

    // SIP Investment Planner Bottom Dialog
    if (showSIPDialog) {
        SIPOrderDialog(
            symbol = activeSymbol,
            name = activeName,
            currentPrice = livePrice,
            onDismiss = { showSIPDialog = false }
        )
    }
}

/**
 * Dynamic Stock / Mutual Fund Logo Component:
 * Displays the real authentic logo streamed from official CDNs,
 * with branded gradient and monogram fallback.
 */
@Composable
fun DynamicStockLogo(
    symbol: String,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    RealStockOrFundLogo(
        symbol = symbol,
        name = name,
        modifier = modifier,
        size = size,
        shape = RoundedCornerShape(10.dp)
    )
}

/**
 * Groww Interactive Canvas:
 * Draws candlestick chart with wicks, volume histogram bars at bottom,
 * or smooth line chart with gradient underfill.
 * Also supports touch drag scrubbing with vertical line cursor.
 */
@Composable
fun GrowwInteractiveCanvas(
    candles: List<CandlePoint>,
    isCandleMode: Boolean,
    touchIndex: Int?,
    onTouchIndex: (Int?) -> Unit,
    targetPrice: Double? = null,
    stopLossPrice: Double? = null,
    modifier: Modifier = Modifier
) {
    val bullColor = Color(0xFF00D09C)
    val bearColor = Color(0xFFFF5948)
    val targetColor = Color(0xFF00D09C)
    val stopColor = Color(0xFFEB5B3C)

    val minPrice = remember(candles) { candles.minOfOrNull { it.low } ?: 0.0 }
    val maxPrice = remember(candles) { candles.maxOfOrNull { it.high } ?: 1.0 }
    val priceRange = remember(minPrice, maxPrice) { if (maxPrice - minPrice > 1e-6) maxPrice - minPrice else 1.0 }
    val maxVolume = remember(candles) { candles.maxOfOrNull { it.volume } ?: 1.0 }

    Canvas(
        modifier = modifier
            .pointerInput(candles) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val idx = ((offset.x / size.width) * (candles.size - 1))
                            .toInt()
                            .coerceIn(0, candles.size - 1)
                        onTouchIndex(idx)
                    },
                    onDragEnd = { onTouchIndex(null) },
                    onDragCancel = { onTouchIndex(null) },
                    onDrag = { change, _ ->
                        val idx = ((change.position.x / size.width) * (candles.size - 1))
                            .toInt()
                            .coerceIn(0, candles.size - 1)
                        onTouchIndex(idx)
                    }
                )
            }
            .pointerInput(candles) {
                detectTapGestures(
                    onPress = { offset ->
                        val idx = ((offset.x / size.width) * (candles.size - 1))
                            .toInt()
                            .coerceIn(0, candles.size - 1)
                        onTouchIndex(idx)
                        tryAwaitRelease()
                        onTouchIndex(null)
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height
        if (candles.size < 2) return@Canvas

        // Reserve bottom 20% of canvas height for Volume Histogram
        val chartHeight = h * 0.80f
        val volumeTopY = h * 0.82f
        val volumeHeight = h * 0.18f

        val n = candles.size
        val candleSpacing = w / n
        val candleWidth = (candleSpacing * 0.65f).coerceAtLeast(2.5f)

        if (isCandleMode) {
            // Draw Candlesticks and Volume bars
            for (i in 0 until n) {
                val c = candles[i]
                val xCenter = i * candleSpacing + candleSpacing / 2f
                val isUp = c.close >= c.open
                val color = if (isUp) bullColor else bearColor

                // Price mapping to Y
                val highY = chartHeight - (((c.high - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
                val lowY = chartHeight - (((c.low - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
                val openY = chartHeight - (((c.open - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
                val closeY = chartHeight - (((c.close - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()

                // Draw Wick line
                drawLine(
                    color = color,
                    start = Offset(xCenter, highY),
                    end = Offset(xCenter, lowY),
                    strokeWidth = 1.6f
                )

                // Draw Candle Body
                val bodyTop = minOf(openY, closeY)
                val bodyBottom = maxOf(openY, closeY)
                val bodyHeight = (bodyBottom - bodyTop).coerceAtLeast(2.5f)

                drawRect(
                    color = color,
                    topLeft = Offset(xCenter - candleWidth / 2f, bodyTop),
                    size = Size(candleWidth, bodyHeight)
                )

                // Draw Volume Bar at the bottom
                val volRatio = if (maxVolume > 0) (c.volume / maxVolume).coerceIn(0.05, 1.0).toFloat() else 0.1f
                val vBarHeight = volRatio * volumeHeight
                drawRect(
                    color = color.copy(alpha = 0.40f),
                    topLeft = Offset(xCenter - candleWidth / 2f, h - vBarHeight),
                    size = Size(candleWidth, vBarHeight)
                )
            }
        } else {
            // Smooth Line Mode
            val stepX = w / (n - 1)
            val path = Path()
            val fillPath = Path()

            val y0 = chartHeight - (((candles[0].close - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
            path.moveTo(0f, y0)
            fillPath.moveTo(0f, chartHeight)
            fillPath.lineTo(0f, y0)

            for (i in 1 until n) {
                val prevX = (i - 1) * stepX
                val prevY = chartHeight - (((candles[i - 1].close - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
                val curX = i * stepX
                val curY = chartHeight - (((candles[i].close - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()

                val cX1 = prevX + (curX - prevX) / 2f
                val cY1 = prevY
                val cX2 = prevX + (curX - prevX) / 2f
                val cY2 = curY

                path.cubicTo(cX1, cY1, cX2, cY2, curX, curY)
                fillPath.cubicTo(cX1, cY1, cX2, cY2, curX, curY)
            }

            fillPath.lineTo(w, chartHeight)
            fillPath.close()

            val lineColor = if (candles.last().close >= candles.first().open) bullColor else bearColor

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = 0f,
                    endY = chartHeight
                )
            )

            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5f)
            )
        }

        // Touch Scrubber indicator
        if (touchIndex != null && touchIndex in candles.indices) {
            val touchX = if (isCandleMode) {
                touchIndex * candleSpacing + candleSpacing / 2f
            } else {
                touchIndex * (w / (n - 1))
            }

            val touchCandle = candles[touchIndex]
            val touchY = chartHeight - (((touchCandle.close - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()

            // Vertical hairline cursor
            drawLine(
                color = com.example.ui.theme.TextWhite.copy(alpha = 0.4f),
                start = Offset(touchX, 0f),
                end = Offset(touchX, h),
                strokeWidth = 1.2f
            )

            // Circle target point
            drawCircle(
                color = com.example.ui.theme.TextWhite,
                radius = 5.5f,
                center = Offset(touchX, touchY)
            )
            drawCircle(
                color = if (touchCandle.close >= touchCandle.open) bullColor else bearColor,
                radius = 3.5f,
                center = Offset(touchX, touchY)
            )
        }

        // Draw Target and Stop Loss lines
        if (targetPrice != null && targetPrice >= minPrice && targetPrice <= maxPrice) {
            val targetY = chartHeight - (((targetPrice - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
            drawLine(
                color = targetColor,
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 2.5f,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
            )
        }
        
        if (stopLossPrice != null && stopLossPrice >= minPrice && stopLossPrice <= maxPrice) {
            val stopY = chartHeight - (((stopLossPrice - minPrice) / priceRange) * (chartHeight * 0.90f) + (chartHeight * 0.05f)).toFloat()
            drawLine(
                color = stopColor,
                start = Offset(0f, stopY),
                end = Offset(size.width, stopY),
                strokeWidth = 2.5f,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
            )
        }
    }
}

/**
 * Overview Tab Content:
 * Performance (Today's Low/High, 52W Low/High) & Fundamentals Key Stats
 */
@Composable
fun OverviewContent(
    symbol: String,
    price: Double,
    candles: List<CandlePoint>
) {
    val low52 = remember(symbol, price) { price * 0.68 }
    val high52 = remember(symbol, price) { price * 1.34 }
    val todayLow = remember(candles, price) { candles.minOfOrNull { it.low } ?: (price * 0.985) }
    val todayHigh = remember(candles, price) { candles.maxOfOrNull { it.high } ?: (price * 1.015) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Performance",
            color = com.example.ui.theme.TextWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        // Today's Low / High Slider
        RangeBar(
            title = "Today's Low / High",
            minVal = todayLow,
            maxVal = todayHigh,
            currentVal = price,
            symbol = symbol
        )

        // 52-Week Low / High Slider
        RangeBar(
            title = "52-Week Low / High",
            minVal = low52,
            maxVal = high52,
            currentVal = price,
            symbol = symbol
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Fundamentals",
            color = com.example.ui.theme.TextWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        // Key stats grid (Open, Prev Close, Volume, Market Cap, Upper/Lower circuit)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(label = "Open", value = (price * 0.994).formatPrice(symbol), modifier = Modifier.weight(1f))
                StatItem(label = "Prev. Close", value = (price * 0.991).formatPrice(symbol), modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(label = "Volume", value = "1,842,930", modifier = Modifier.weight(1f))
                StatItem(label = "Avg. Volume", value = "2,150,400", modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(label = "Lower Circuit", value = (price * 0.90).formatPrice(symbol), modifier = Modifier.weight(1f))
                StatItem(label = "Upper Circuit", value = (price * 1.10).formatPrice(symbol), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun RangeBar(
    title: String,
    minVal: Double,
    maxVal: Double,
    currentVal: Double,
    symbol: String
) {
    val ratio = remember(minVal, maxVal, currentVal) {
        if (maxVal - minVal > 0) ((currentVal - minVal) / (maxVal - minVal)).coerceIn(0.0, 1.0).toFloat()
        else 0.5f
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, color = Color(0xFF8B92A4), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(minVal.formatPrice(symbol), color = com.example.ui.theme.TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(maxVal.formatPrice(symbol), color = com.example.ui.theme.TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF222632))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(4.dp)
                    .background(Color(0xFF00D09C))
            )
        }
    }
}

@Composable
fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Color(0xFF8B92A4), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, color = com.example.ui.theme.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Technicals Tab Content
 */
@Composable
fun TechnicalsContent(symbol: String, isPositive: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Technical Summary", color = com.example.ui.theme.TextWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10131A)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Overall Signal", color = Color(0xFF8B92A4), fontSize = 12.sp)
                    Text(
                        if (isPositive) "Bullish" else "Neutral / Bearish",
                        color = if (isPositive) Color(0xFF00D09C) else Color(0xFFFF5948),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isPositive) Color(0xFF00D09C).copy(alpha = 0.15f) else Color(0xFFFF5948).copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        if (isPositive) "Buy Signal" else "Hold / Watch",
                        color = if (isPositive) Color(0xFF00D09C) else Color(0xFFFF5948),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10131A)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("RSI (14)", color = Color(0xFF8B92A4), fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(if (isPositive) "61.4 (Neutral)" else "44.2 (Oversold)", color = com.example.ui.theme.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10131A)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("MACD (12, 26)", color = Color(0xFF8B92A4), fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(if (isPositive) "+2.40 (Cross Over)" else "-1.10 (Diverging)", color = com.example.ui.theme.TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * News Tab Content
 */
@Composable
fun NewsContent(stockName: String) {
    val newsItems = listOf(
        Pair("$stockName expands operations with positive quarterly guidance", "1h ago • Financial Express"),
        Pair("Institutional investors raise target price following market momentum", "3h ago • Bloomberg"),
        Pair("Sector overview: Manufacturing and equities rally amidst steady indices", "5h ago • Reuters")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Latest News", color = com.example.ui.theme.TextWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)

        newsItems.forEach { (headline, meta) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10131A)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(headline, color = com.example.ui.theme.TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(meta, color = Color(0xFF8B92A4), fontSize = 11.sp)
                }
            }
        }
    }
}

/**
 * Quick Stock Switcher Dialog:
 * Allows user to tap any other stock right from this view,
 * instantly seeing the logo, name, price, and chart update dynamically!
 */
@Composable
fun StockSwitcherDialog(
    currentSymbol: String,
    onDismiss: () -> Unit,
    onSelectStock: (String, String) -> Unit
) {
    val sampleStocks = listOf(
        Pair("NSE:TATAMOTORS", "Tata Motors Limited"),
        Pair("NSE:RELIANCE", "Reliance Industries"),
        Pair("NSE:TCS", "Tata Consultancy Services"),
        Pair("NSE:INFY", "Infosys Limited"),
        Pair("NSE:HDFCBANK", "HDFC Bank"),
        Pair("NSE:SBIN", "State Bank of India"),
        Pair("BSE:21STCENMGM", "21st Century Management Services"),
        Pair("BSE:20MICRONS", "20 Microns Limited"),
        Pair("MUTF:PPFAS", "Parag Parikh Flexi Cap Fund"),
        Pair("MUTF:SBISMALL", "SBI Small Cap Mutual Fund"),
        Pair("MUTF:HDFCMID", "HDFC Mid-Cap Opportunities Fund"),
        Pair("MUTF:ICICIBLUE", "ICICI Prudential Bluechip Fund"),
        Pair("MUTF:QUANT", "Quant Small Cap Mutual Fund"),
        Pair("AAPL", "Apple Inc."),
        Pair("TSLA", "Tesla Inc."),
        Pair("NVDA", "NVIDIA Corporation"),
        Pair("BTCUSD", "Bitcoin / US Dollar"),
        Pair("SOLUSD", "Solana / US Dollar")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF11141C)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Select Stock to View",
                    color = com.example.ui.theme.TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap any stock to inspect dynamic logo & real-time chart",
                    color = Color(0xFF8B92A4),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sampleStocks) { (sym, nm) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sym.equals(currentSymbol, true)) Color(0xFF1D2230) else Color(0xFF161922))
                                .clickable { onSelectStock(sym, nm) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DynamicStockLogo(symbol = sym, name = nm, size = 36.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nm, color = com.example.ui.theme.TextWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(sym, color = Color(0xFF8B92A4), fontSize = 11.sp)
                            }
                            if (sym.equals(currentSymbol, true)) {
                                Text("Active", color = Color(0xFF00D09C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close", color = Color.LightGray)
                }
            }
        }
    }
}

/**
 * SIP Order Planner Dialog
 */
@Composable
fun SIPOrderDialog(
    symbol: String,
    name: String,
    currentPrice: Double,
    onDismiss: () -> Unit
) {
    var sipAmount by remember { mutableStateOf("1000") }
    var sipDay by remember { mutableStateOf("5th of every month") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF11141C)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Start Paper SIP",
                    color = com.example.ui.theme.TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$name ($symbol)",
                    color = Color(0xFF8B92A4),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("INVESTMENT AMOUNT", color = Color(0xFF8B92A4), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = sipAmount,
                    onValueChange = { sipAmount = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF161922),
                        unfocusedContainerColor = Color(0xFF161922),
                        focusedBorderColor = Color(0xFF00D09C),
                        unfocusedBorderColor = Color(0xFF282D3B),
                        focusedTextColor = com.example.ui.theme.TextWhite,
                        unfocusedTextColor = com.example.ui.theme.TextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("FREQUENCY", color = Color(0xFF8B92A4), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(sipDay, color = com.example.ui.theme.TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00D09C)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Schedule SIP", color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Helpers for clean ticker and company names
fun cleanSymbolTicker(symbol: String): String {
    return symbol.uppercase()
        .removePrefix("NSE:")
        .removePrefix("BSE:")
        .removePrefix("MCX:")
}

fun detectExchange(symbol: String): String {
    val upper = symbol.uppercase()
    return when {
        upper.startsWith("BSE:") -> "BSE"
        upper.startsWith("NSE:") -> "NSE"
        upper.startsWith("MCX:") -> "MCX"
        upper.contains("USD") -> "CRYPTO"
        else -> "NSE"
    }
}

fun getProperName(symbol: String, fallback: String): String {
    if (fallback.isNotBlank() && !fallback.equals(symbol, true)) return fallback
    val upper = symbol.uppercase()
    return when {
        upper.contains("TATAMOTORS") -> "Tata Motors Limited"
        upper.contains("RELIANCE") -> "Reliance Industries"
        upper.contains("TCS") -> "Tata Consultancy Services"
        upper.contains("INFY") || upper.contains("INFOSYS") -> "Infosys"
        upper.contains("HDFCBANK") -> "HDFC Bank"
        upper.contains("SBIN") -> "State Bank of India"
        upper.contains("ICICIBANK") -> "ICICI Bank"
        upper.contains("20MICRONS") -> "20 Microns Limited"
        upper.contains("AAPL") -> "Apple Inc."
        upper.contains("TSLA") -> "Tesla Inc."
        upper.contains("NVDA") -> "NVIDIA Corporation"
        upper.contains("AMZN") -> "Amazon.com Inc."
        upper.contains("MSFT") -> "Microsoft Corporation"
        upper.contains("GOOGL") || upper.contains("GOOG") -> "Alphabet Inc."
        upper.contains("BTC") -> "Bitcoin / US Dollar"
        upper.contains("ETH") -> "Ethereum / US Dollar"
        upper.contains("SOL") -> "Solana / US Dollar"
        upper.contains("GOLD") -> "Gold Futures"
        else -> cleanSymbolTicker(symbol)
    }
}
