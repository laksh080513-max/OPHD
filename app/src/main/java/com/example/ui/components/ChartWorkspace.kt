package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CandlePoint
import com.example.data.model.formatPointedChange
import com.example.data.model.formatPrice
import com.example.data.model.getFullerSingleLineName
import com.example.data.model.getMarketStatus
import com.example.ui.theme.*
import com.example.ui.viewmodel.PortfolioSummaryState
import com.example.ui.viewmodel.PositionWithValuation
import com.example.ui.viewmodel.WatchlistItemWithPrice
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartWorkspace(
    selectedSymbol: String,
    selectedTimeframe: String,
    candles: List<CandlePoint>,
    isCandlesLoading: Boolean,
    candlesError: String?,
    watchlist: List<WatchlistItemWithPrice>,
    positions: List<PositionWithValuation>,
    portfolioSummary: PortfolioSummaryState,
    livePrices: Map<String, Double>,
    priceChanges: Map<String, Double>,
    priceChangePercents: Map<String, Double>,
    showSMA: Boolean,
    showEMA: Boolean,
    showRSI: Boolean,
    showUTBot: Boolean,
    smaPeriod: Int,
    emaPeriod: Int,
    rsiPeriod: Int,
    utBotSensitivity: Float,
    aiFilterSelected: Boolean,
    isChartFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onSelectTimeframe: (String) -> Unit,
    onShowProRequired: (String) -> Unit,
    onToggleWatchlist: (isInWatchlist: Boolean) -> Unit,
    onToggleSMA: () -> Unit,
    onToggleEMA: () -> Unit,
    onToggleRSI: () -> Unit,
    onToggleUTBot: () -> Unit,
    onUpdateSmaPeriod: (Int) -> Unit,
    onUpdateEmaPeriod: (Int) -> Unit,
    onUpdateRsiPeriod: (Int) -> Unit,
    onUpdateUtBotSensitivity: (Float) -> Unit,
    onToggleAiFilter: () -> Unit,
    onOpenPineEditor: () -> Unit,
    onRetryCandles: () -> Unit,
    onLoadMoreCandles: () -> Unit,
    onExecuteOrder: (type: String, shares: Double, optionType: String) -> Unit,
    onSaveStopLossTakeProfit: (symbol: String, sl: Double?, tp: Double?) -> Unit,
    onClosePosition: (symbol: String, shares: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val marketStatus = remember(selectedSymbol) { getMarketStatus(selectedSymbol) }
    var countdownText by remember(selectedTimeframe) { mutableStateOf("") }

    var showTimeframesSheet by remember { mutableStateOf(false) }
    var showIndicatorsSheet by remember { mutableStateOf(false) }
    var showOrderSheet by remember { mutableStateOf(false) }
    var initialOrderSide by remember { mutableStateOf("BUY") }

    LaunchedEffect(selectedTimeframe, marketStatus.isOpen) {
        if (!marketStatus.isOpen) {
            countdownText = ""
            return@LaunchedEffect
        }
        val intervalMs = when (selectedTimeframe) {
            "5S" -> 5_000L
            "15S" -> 15_000L
            "30S" -> 30_000L
            "1M" -> 60_000L
            "3M" -> 180_000L
            "5M" -> 300_000L
            "15M" -> 900_000L
            "30M" -> 1_800_000L
            "1H" -> 3_600_000L
            "4H" -> 14_400_000L
            "1D" -> 86_400_000L
            "1W" -> 604_800_000L
            else -> 60_000L
        }
        while (true) {
            val now = System.currentTimeMillis()
            val remainingMs = intervalMs - (now % intervalMs)
            val totalSecs = (remainingMs / 1000).coerceAtLeast(0)
            val hours = totalSecs / 3600
            val mins = (totalSecs % 3600) / 60
            val secs = totalSecs % 60
            countdownText = when {
                hours > 0 -> String.format(Locale.US, "%02dh %02dm", hours, mins)
                mins > 0 -> String.format(Locale.US, "%02dm %02ds", mins, secs)
                else -> String.format(Locale.US, "%02ds", secs)
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    val position = positions.find { it.position.symbol == selectedSymbol }
    val callPos = positions.find { it.position.symbol == "$selectedSymbol-CALL" }
    val putPos = positions.find { it.position.symbol == "$selectedSymbol-PUT" }
    val currentPrice = livePrices[selectedSymbol]
        ?: watchlist.find { it.item.symbol == selectedSymbol }?.price
        ?: candles.lastOrNull()?.close
        ?: 100.0

    val watchItem = watchlist.find { it.item.symbol.equals(selectedSymbol, ignoreCase = true) }
    val rawName = watchItem?.item?.name ?: com.example.data.model.getIndexDisplayName(selectedSymbol)
    val fullerName = getFullerSingleLineName(selectedSymbol, rawName)
    val isInWatchlist = watchItem != null

    val chgAmount = priceChanges[selectedSymbol] ?: 0.0
    val chgPercent = priceChangePercents[selectedSymbol] ?: 0.0
    val isPositive = chgAmount >= 0.0

    val activeIndicatorCount = listOf(showSMA, showEMA, showRSI, showUTBot, aiFilterSelected).count { it }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgMidnight)
    ) {
        // --- 1. Compact Instrument Header Strip ---
        if (!isChartFullscreen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RealStockOrFundLogo(
                        symbol = selectedSymbol,
                        name = fullerName,
                        size = 28.dp,
                        shape = RoundedCornerShape(7.dp)
                    )
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = fullerName,
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("stock_fuller_name")
                            )
                            Surface(
                                color = if (marketStatus.isOpen) BullGreen.copy(alpha = 0.14f) else SurfaceCard,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (marketStatus.isOpen) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .background(BullGreen, CircleShape)
                                        )
                                    }
                                    Text(
                                        text = if (marketStatus.isOpen) "LIVE" else "CLOSED",
                                        color = if (marketStatus.isOpen) BullGreen else TextMuted,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedSymbol,
                            color = TextMuted,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onToggleWatchlist(isInWatchlist) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("chart_watchlist_toggle")
                    ) {
                        Icon(
                            imageVector = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isInWatchlist) "Remove from Watchlist" else "Add to Watchlist",
                            tint = if (isInWatchlist) AccentOrange else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Right: Live Tabular Price & Delta
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currentPrice.formatPrice(selectedSymbol),
                        color = TextWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumberStyle,
                        maxLines = 1
                    )
                    Text(
                        text = formatPointedChange(selectedSymbol, chgAmount, chgPercent),
                        color = if (isPositive) BullGreen else BearRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TabularNumberStyle,
                        maxLines = 1
                    )
                }
            }
            HorizontalDivider(color = BorderNavy, thickness = 1.dp)
        }

        // --- 2. Compact Single-Row Control Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val favoriteTimeframes = listOf("1M", "5M", "15M", "1H", "1D")
            favoriteTimeframes.forEach { tf ->
                val isSelected = selectedTimeframe == tf
                CompactBarPill(
                    text = tf,
                    selected = isSelected,
                    onClick = { onSelectTimeframe(tf) },
                    testTag = "tf_pill_$tf"
                )
            }

            // Show current timeframe if it's outside the favorite list
            if (selectedTimeframe !in favoriteTimeframes) {
                CompactBarPill(
                    text = selectedTimeframe,
                    selected = true,
                    onClick = { showTimeframesSheet = true },
                    testTag = "tf_pill_active_custom"
                )
            }

            // All Timeframes trigger
            CompactBarActionPill(
                label = "Intervals",
                icon = Icons.Default.Schedule,
                badgeCount = 0,
                onClick = { showTimeframesSheet = true },
                testTag = "chart_intervals_btn"
            )

            // Indicators & Tools trigger
            CompactBarActionPill(
                label = "Indicators",
                icon = Icons.Default.Tune,
                badgeCount = activeIndicatorCount,
                onClick = { showIndicatorsSheet = true },
                testTag = "chart_indicators_btn"
            )

            // Fullscreen toggle
            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("chart_fullscreen_btn")
            ) {
                Icon(
                    imageVector = if (isChartFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = if (isChartFullscreen) "Exit Fullscreen" else "Fullscreen Chart",
                    tint = TextWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = BorderNavy, thickness = 1.dp)

        // --- 3. Full-Height Native Candlestick Viewport ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            NativeProChart(
                symbol = selectedSymbol,
                timeframe = selectedTimeframe,
                candles = candles,
                showSMA = showSMA,
                showEMA = showEMA,
                showRSI = showRSI,
                showUTBot = showUTBot,
                countdownText = countdownText,
                isLoading = isCandlesLoading,
                errorMessage = candlesError,
                onRetry = onRetryCandles,
                averageEntryPrice = position?.position?.averageEntryPrice,
                callEntryPrice = callPos?.position?.averageEntryPrice,
                putEntryPrice = putPos?.position?.averageEntryPrice,
                stopLossPrice = position?.position?.stopLoss,
                takeProfitPrice = position?.position?.takeProfit,
                smaPeriod = smaPeriod,
                emaPeriod = emaPeriod,
                rsiPeriod = rsiPeriod,
                utBotSensitivity = utBotSensitivity,
                onLoadMore = onLoadMoreCandles,
                modifier = Modifier.fillMaxSize()
            )

            // Compact Floating Position Pill (taps open Trade & Risk Sheet)
            val relatedPositions = positions.filter {
                it.position.symbol == selectedSymbol ||
                    it.position.symbol == "$selectedSymbol-CALL" ||
                    it.position.symbol == "$selectedSymbol-PUT"
            }
            if (relatedPositions.isNotEmpty() && !isChartFullscreen) {
                val primaryPos = relatedPositions.first()
                val totalPl = relatedPositions.sumOf { it.unrealizedPL }
                val plPositive = totalPl >= 0.0
                Surface(
                    onClick = {
                        initialOrderSide = "BUY"
                        showOrderSheet = true
                    },
                    color = SurfaceDark.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, (if (plPositive) BullGreen else BearRed).copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 32.dp)
                        .testTag("chart_position_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (plPositive) BullGreen else BearRed, CircleShape)
                        )
                        Column {
                            Text(
                                text = "${relatedPositions.size} Open · ${String.format(Locale.US, "%.2f", primaryPos.position.shares)} qty",
                                color = TextMuted,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${if (plPositive) "+" else ""}${totalPl.formatPrice(selectedSymbol)}",
                                color = if (plPositive) BullGreen else BearRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularNumberStyle
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Manage Position",
                            tint = AccentOrange,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // --- 4. Bottom Action Bar (BUY / SELL) ---
        if (!isChartFullscreen) {
            HorizontalDivider(color = BorderNavy, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        initialOrderSide = "BUY"
                        showOrderSheet = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("chart_buy_cta"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BullGreen,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("BUY", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        initialOrderSide = "SELL"
                        showOrderSheet = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("chart_sell_cta"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BearRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrendingDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SELL", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // --- Modal Bottom Sheet 1: All Timeframes ---
    if (showTimeframesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimeframesSheet = false },
            containerColor = SurfaceDark,
            contentColor = TextWhite
        ) {
            val allTimeframes = listOf(
                Triple("5S", "5 Sec", true),
                Triple("15S", "15 Sec", true),
                Triple("30S", "30 Sec", true),
                Triple("1M", "1 Min", false),
                Triple("3M", "3 Min", false),
                Triple("5M", "5 Min", false),
                Triple("15M", "15 Min", false),
                Triple("30M", "30 Min", false),
                Triple("1H", "1 Hour", false),
                Triple("4H", "4 Hours", false),
                Triple("1D", "1 Day", false),
                Triple("1W", "1 Week", false)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Chart Timeframe",
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select candle resolution for $fullerName",
                    color = TextMuted,
                    fontSize = 12.sp
                )

                allTimeframes.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (tfCode, tfLabel, isPro) ->
                            val selected = selectedTimeframe == tfCode
                            val locked = isPro && !isProUserEnabled.value
                            Surface(
                                onClick = {
                                    if (locked) {
                                        showTimeframesSheet = false
                                        onShowProRequired("$tfLabel Real-Time Candles")
                                    } else {
                                        onSelectTimeframe(tfCode)
                                        showTimeframesSheet = false
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AccentOrange else SurfaceCard,
                                border = BorderStroke(1.dp, if (selected) AccentOrange else BorderNavy),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tfLabel,
                                        color = if (selected) Color.Black else TextWhite,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (locked) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Pro",
                                            tint = AccentOrange,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Modal Bottom Sheet 2: Indicators & Tools ---
    if (showIndicatorsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showIndicatorsSheet = false },
            containerColor = SurfaceDark,
            contentColor = TextWhite
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Indicators & Overlays",
                                color = TextWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Configure native technical studies",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        TextButton(
                            onClick = {
                                showIndicatorsSheet = false
                                onOpenPineEditor()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = AccentOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pine Editor", color = AccentOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    IndicatorToggleCard(
                        title = "Simple Moving Average (SMA)",
                        subtitle = "Trend baseline overlay · Period: $smaPeriod",
                        checked = showSMA,
                        accent = Color(0xFF38BDF8),
                        onToggle = onToggleSMA,
                        sliderValue = smaPeriod.toFloat(),
                        sliderRange = 5f..100f,
                        onSliderChange = { onUpdateSmaPeriod(it.toInt()) }
                    )
                }

                item {
                    IndicatorToggleCard(
                        title = "Exponential Moving Average (EMA)",
                        subtitle = "Weighted momentum line · Period: $emaPeriod",
                        checked = showEMA,
                        accent = AccentOrange,
                        onToggle = onToggleEMA,
                        sliderValue = emaPeriod.toFloat(),
                        sliderRange = 5f..100f,
                        onSliderChange = { onUpdateEmaPeriod(it.toInt()) }
                    )
                }

                item {
                    IndicatorToggleCard(
                        title = "Relative Strength Index (RSI)",
                        subtitle = "Momentum oscillator sub-pane · Length: $rsiPeriod",
                        checked = showRSI,
                        accent = AccentOrange,
                        onToggle = onToggleRSI,
                        sliderValue = rsiPeriod.toFloat(),
                        sliderRange = 2f..30f,
                        onSliderChange = { onUpdateRsiPeriod(it.toInt()) }
                    )
                }

                item {
                    IndicatorToggleCard(
                        title = "UT Bot Alerts",
                        subtitle = "Buy/Sell crossover markers · Sensitivity: ${String.format(Locale.US, "%.1f", utBotSensitivity)}",
                        checked = showUTBot,
                        accent = BullGreen,
                        onToggle = onToggleUTBot,
                        sliderValue = utBotSensitivity,
                        sliderRange = 1f..10f,
                        onSliderChange = onUpdateUtBotSensitivity
                    )
                }

                item {
                    Surface(
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, if (aiFilterSelected) AccentOrange else BorderNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AI Signal Filter", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("Highlights high-conviction trend setups", color = TextMuted, fontSize = 11.sp)
                            }
                            Switch(
                                checked = aiFilterSelected,
                                onCheckedChange = { onToggleAiFilter() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = AccentOrange
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Modal Bottom Sheet 3: Order Execution & Risk (SL/TP) ---
    if (showOrderSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOrderSheet = false },
            containerColor = SurfaceDark,
            contentColor = TextWhite
        ) {
            OrderAndRiskSheetContent(
                selectedSymbol = selectedSymbol,
                fullerName = fullerName,
                currentPrice = currentPrice,
                cash = portfolioSummary.cash,
                initialSide = initialOrderSide,
                activePosition = position,
                onExecuteOrder = { type, shares, optionType ->
                    onExecuteOrder(type, shares, optionType)
                    showOrderSheet = false
                },
                onSaveStopLossTakeProfit = { sl, tp ->
                    onSaveStopLossTakeProfit(selectedSymbol, sl, tp)
                    showOrderSheet = false
                },
                onClosePosition = { sym, shares ->
                    onClosePosition(sym, shares)
                    showOrderSheet = false
                }
            )
        }
    }
}

@Composable
private fun CompactBarPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AccentOrange else SurfaceCard,
        border = BorderStroke(1.dp, if (selected) AccentOrange else BorderNavy),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = text,
                color = if (selected) Color.Black else TextWhite,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                style = TabularNumberStyle
            )
        }
    }
}

@Composable
private fun CompactBarActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (badgeCount > 0) AccentOrange.copy(alpha = 0.14f) else SurfaceCard,
        border = BorderStroke(1.dp, if (badgeCount > 0) AccentOrange.copy(alpha = 0.6f) else BorderNavy),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (badgeCount > 0) AccentOrange else TextWhite,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (badgeCount > 0) "$label ($badgeCount)" else label,
                color = if (badgeCount > 0) AccentOrange else TextWhite,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun IndicatorToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    onSliderChange: (Float) -> Unit
) {
    Surface(
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (checked) accent.copy(alpha = 0.5f) else BorderNavy),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(subtitle, color = TextMuted, fontSize = 11.sp)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = accent
                    )
                )
            }
            if (checked) {
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                    value = sliderValue,
                    onValueChange = onSliderChange,
                    valueRange = sliderRange,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = BorderNavy
                    )
                )
            }
        }
    }
}

@Composable
private fun OrderAndRiskSheetContent(
    selectedSymbol: String,
    fullerName: String,
    currentPrice: Double,
    cash: Double,
    initialSide: String,
    activePosition: PositionWithValuation?,
    onExecuteOrder: (type: String, shares: Double, optionType: String) -> Unit,
    onSaveStopLossTakeProfit: (sl: Double?, tp: Double?) -> Unit,
    onClosePosition: (symbol: String, shares: Double) -> Unit
) {
    var orderSide by remember(initialSide) { mutableStateOf(initialSide) }
    var derivativeType by remember { mutableStateOf("") } // "", "CALL", "PUT"
    var shareInput by remember { mutableStateOf("1") }

    val shares = shareInput.toDoubleOrNull() ?: 0.0
    val estimatedTotal = shares * currentPrice
    val isBuy = orderSide == "BUY"

    var slInput by remember(activePosition?.position?.stopLoss) {
        mutableStateOf(activePosition?.position?.stopLoss?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }
    var tpInput by remember(activePosition?.position?.takeProfit) {
        mutableStateOf(activePosition?.position?.takeProfit?.let { String.format(Locale.US, "%.2f", it) } ?: "")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Trade $fullerName",
                    color = TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Paper Trading Execution · $selectedSymbol",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
            Text(
                text = currentPrice.formatPrice(selectedSymbol),
                color = AccentOrange,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                style = TabularNumberStyle
            )
        }

        // BUY / SELL Segmented Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderNavy, RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("BUY" to BullGreen, "SELL" to BearRed).forEach { (side, sideColor) ->
                val selected = orderSide == side
                Surface(
                    onClick = { orderSide = side },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) sideColor else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = side,
                            color = if (selected) (if (side == "BUY") Color.Black else Color.White) else TextMuted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Instrument Type: Spot / Call / Put
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("" to "Spot", "CALL" to "Call (Up)", "PUT" to "Put (Down)").forEach { (typeKey, label) ->
                val selected = derivativeType == typeKey
                Surface(
                    onClick = { derivativeType = typeKey },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) AccentOrange.copy(alpha = 0.16f) else SurfaceCard,
                    border = BorderStroke(1.dp, if (selected) AccentOrange else BorderNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (selected) AccentOrange else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Quantity Input & Quick Presets
        OutlinedTextField(
            value = shareInput,
            onValueChange = { shareInput = it },
            label = { Text("Quantity (Shares / Contracts)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sheet_order_shares_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentOrange,
                unfocusedBorderColor = BorderNavy,
                focusedContainerColor = BgMidnight,
                unfocusedContainerColor = BgMidnight,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("1", "5", "10", "25").forEach { qty ->
                Surface(
                    onClick = { shareInput = qty },
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(qty, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = TabularNumberStyle)
                    }
                }
            }
        }

        // Order Summary Row
        Surface(
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderNavy),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("AVAILABLE CASH", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = cash.formatPrice(selectedSymbol),
                        color = BullGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumberStyle
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("ESTIMATED TOTAL", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = estimatedTotal.formatPrice(selectedSymbol),
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumberStyle
                    )
                }
            }
        }

        // Primary Order Submit Button
        Button(
            onClick = {
                if (shares > 0.0) {
                    onExecuteOrder(orderSide, shares, derivativeType)
                }
            },
            enabled = shares > 0.0,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isBuy) BullGreen else BearRed,
                contentColor = if (isBuy) Color.Black else Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_submit_order_btn")
        ) {
            val suffix = if (derivativeType.isEmpty()) "" else " $derivativeType"
            Text(
                text = "PLACE $orderSide$suffix ORDER",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Active Position & Stop Loss / Take Profit Risk Controls
        if (activePosition != null) {
            HorizontalDivider(color = BorderNavy, thickness = 1.dp)
            val isProfit = activePosition.unrealizedPL >= 0.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Open Position (${String.format(Locale.US, "%.4f", activePosition.position.shares)} qty)",
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Avg Entry: ${activePosition.position.averageEntryPrice.formatPrice(selectedSymbol)}",
                        color = TextMuted,
                        fontSize = 11.sp,
                        style = TabularNumberStyle
                    )
                }
                TextButton(
                    onClick = { onClosePosition(activePosition.position.symbol, activePosition.position.shares) }
                ) {
                    Text(
                        text = "Close (${if (isProfit) "+" else ""}${activePosition.unrealizedPL.formatPrice(selectedSymbol)})",
                        color = BearRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = slInput,
                    onValueChange = { slInput = it },
                    label = { Text("Stop Loss") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BearRed,
                        unfocusedBorderColor = BorderNavy,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    )
                )
                OutlinedTextField(
                    value = tpInput,
                    onValueChange = { tpInput = it },
                    label = { Text("Take Profit") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BullGreen,
                        unfocusedBorderColor = BorderNavy,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    )
                )
            }

            OutlinedButton(
                onClick = { onSaveStopLossTakeProfit(slInput.toDoubleOrNull(), tpInput.toDoubleOrNull()) },
                border = BorderStroke(1.dp, AccentOrange),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text("Save Risk Rules (SL / TP)", color = AccentOrange, fontWeight = FontWeight.Bold)
            }
        }
    }
}
