package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.formatPointedChange
import com.example.data.model.formatPrice
import com.example.data.model.getMarketStatus
import com.example.ui.theme.*
import com.example.ui.viewmodel.WatchlistItemWithPrice
import java.util.Locale

@Composable
fun NativeMarketsScreener(
    watchlistItems: List<WatchlistItemWithPrice>,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    onStockClick: (symbol: String, name: String) -> Unit,
    onAnalyzeChart: (symbol: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var viewMode by remember { mutableStateOf("SCREENER") } // "SCREENER" or "CARDS"
    var selectedMarket by remember { mutableStateOf("ALL") }
    var selectedPreset by remember { mutableStateOf("OVERVIEW") }

    val marketTabs = listOf(
        "ALL" to "All Markets",
        "NSE" to "NSE",
        "BSE" to "BSE",
        "MCX" to "MCX",
        "US" to "US Stocks",
        "CRYPTO" to "Crypto",
        "FOREX" to "Forex"
    )

    val presetTabs = listOf(
        "OVERVIEW" to "Overview",
        "GAINERS" to "Top Gainers",
        "LOSERS" to "Top Losers",
        "BULLISH" to "Strong Signal",
        "FAVORITES" to "Favorites"
    )

    val filteredItems = remember(watchlistItems, selectedMarket, selectedPreset) {
        val byMarket = when (selectedMarket) {
            "NSE" -> watchlistItems.filter { it.item.symbol.startsWith("NSE:") }
            "BSE" -> watchlistItems.filter { it.item.symbol.startsWith("BSE:") }
            "MCX" -> watchlistItems.filter { it.item.symbol.startsWith("MCX:") || it.item.assetType == "Commodity" }
            "US" -> watchlistItems.filter {
                !it.item.symbol.startsWith("NSE:") &&
                    !it.item.symbol.startsWith("BSE:") &&
                    !it.item.symbol.startsWith("MCX:") &&
                    it.item.assetType == "Stock"
            }
            "CRYPTO" -> watchlistItems.filter { it.item.assetType == "Crypto" || it.item.symbol.contains("BTC") || it.item.symbol.contains("ETH") || it.item.symbol.contains("SOL") }
            "FOREX" -> watchlistItems.filter { it.item.assetType == "Forex" || it.item.symbol in listOf("EURUSD", "GBPUSD", "USDINR") }
            else -> watchlistItems
        }

        when (selectedPreset) {
            "GAINERS" -> byMarket.sortedByDescending { it.changePercent }
            "LOSERS" -> byMarket.sortedBy { it.changePercent }
            "BULLISH" -> byMarket.filter {
                getTicketMetrics(it.item.symbol, it.price, it.changePercent).isBullishTech
            }.sortedByDescending { it.changePercent }
            "FAVORITES" -> byMarket.filter { it.item.isCustom }.ifEmpty { byMarket.reversed() }
            else -> byMarket
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgMidnight)
    ) {
        // --- Header Strip: View Switcher + Live Sync Action ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderNavy, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MarketModePill(
                    label = "Screener",
                    selected = viewMode == "SCREENER",
                    onClick = { viewMode = "SCREENER" },
                    testTag = "markets_mode_screener"
                )
                MarketModePill(
                    label = "Cards",
                    selected = viewMode == "CARDS",
                    onClick = { viewMode = "CARDS" },
                    testTag = "markets_mode_cards"
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${filteredItems.size} assets",
                    color = TextMuted,
                    fontSize = 11.sp,
                    style = TabularNumberStyle
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("markets_refresh_btn")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            color = AccentOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh market prices",
                            tint = AccentOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (viewMode == "CARDS") {
            CleanMarketScreen(
                watchlistItems = watchlistItems,
                onStockClick = onStockClick,
                modifier = Modifier.weight(1f)
            )
        } else {
            // --- Exchange Filter Row ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                marketTabs.forEach { (key, label) ->
                    val selected = selectedMarket == key
                    Surface(
                        onClick = { selectedMarket = key },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) BullGreen else SurfaceCard,
                        border = BorderStroke(1.dp, if (selected) BullGreen else BorderNavy),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color.Black else TextWhite,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // --- Screener Preset Pills ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgMidnight)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetTabs.forEach { (key, label) ->
                    val selected = selectedPreset == key
                    Surface(
                        onClick = { selectedPreset = key },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) AccentOrange.copy(alpha = 0.16f) else SurfaceDark,
                        border = BorderStroke(1.dp, if (selected) AccentOrange else BorderNavy),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) AccentOrange else TextMuted,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderNavy, thickness = 1.dp)

            // --- Table Column Header ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TICKER / SIGNAL",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.4f)
                )
                Text(
                    text = "LAST PRICE",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = "CHANGE",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No instruments match this filter",
                            color = TextWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        TextButton(
                            onClick = {
                                selectedMarket = "ALL"
                                selectedPreset = "OVERVIEW"
                            }
                        ) {
                            Text("Reset Filters", color = AccentOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredItems, key = { it.item.symbol }) { wrapper ->
                        val sym = wrapper.item.symbol
                        val metrics = remember(sym, wrapper.price, wrapper.changePercent) {
                            getTicketMetrics(sym, wrapper.price, wrapper.changePercent)
                        }
                        NativeScreenerRow(
                            wrapper = wrapper,
                            metrics = metrics,
                            onRowClick = { onStockClick(sym, wrapper.item.name) },
                            onChartClick = { onAnalyzeChart(sym) }
                        )
                        HorizontalDivider(color = BorderNavy.copy(alpha = 0.6f), thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AccentOrange else Color.Transparent,
        modifier = Modifier
            .height(32.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Color.Black else TextMuted,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun NativeScreenerRow(
    wrapper: WatchlistItemWithPrice,
    metrics: MarketTicketMetrics,
    onRowClick: () -> Unit,
    onChartClick: () -> Unit
) {
    val sym = wrapper.item.symbol
    val cleanSym = sym.removePrefix("NSE:").removePrefix("BSE:").removePrefix("MCX:")
    val exchange = when {
        sym.startsWith("NSE:") -> "NSE"
        sym.startsWith("BSE:") -> "BSE"
        sym.startsWith("MCX:") -> "MCX"
        wrapper.item.assetType == "Crypto" -> "CRYPTO"
        wrapper.item.assetType == "Forex" -> "FX"
        else -> "US"
    }
    val isPositive = wrapper.changePercent >= 0.0
    val deltaColor = if (isPositive) BullGreen else BearRed
    val marketOpen = remember(sym) { getMarketStatus(sym).isOpen }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRowClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("screener_row_$sym"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Identity & Signal
        Row(
            modifier = Modifier.weight(1.4f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RealStockOrFundLogo(
                symbol = sym,
                name = wrapper.item.name,
                size = 34.dp,
                shape = RoundedCornerShape(8.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = cleanSym,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = SurfaceCard,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = exchange,
                            color = TextMuted,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (marketOpen) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(BullGreen, CircleShape)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = wrapper.item.name,
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "• ${metrics.technique}",
                        color = if (metrics.isBullishTech) BullGreen else BearRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Price Column
        Column(
            modifier = Modifier.weight(0.9f),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = wrapper.price.formatPrice(sym),
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                style = TabularNumberStyle,
                maxLines = 1
            )
            Text(
                text = metrics.volumePrice,
                color = TextMuted,
                fontSize = 10.sp,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Delta Badge + Quick Chart Icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = deltaColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isPositive) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = null,
                        tint = deltaColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%+.2f%%", wrapper.changePercent),
                        color = deltaColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumberStyle
                    )
                }
            }

            IconButton(
                onClick = onChartClick,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("screener_chart_$sym")
            ) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = "Open chart for $cleanSym",
                    tint = AccentOrange,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
