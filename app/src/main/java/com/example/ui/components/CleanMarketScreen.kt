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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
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
import com.example.data.model.formatPrice
import com.example.data.model.getCurrencySymbol
import com.example.ui.theme.*
import com.example.ui.viewmodel.WatchlistItemWithPrice
import java.util.Locale

data class MarketTicketMetrics(
    val sector: String,
    val volumePrice: String,
    val technique: String,
    val isBullishTech: Boolean,
    val cgsScore: Double,
    val cgsPercent: Double
)

fun getTicketMetrics(symbol: String, price: Double, changePercent: Double): MarketTicketMetrics {
    val cleanSym = symbol.removePrefix("NSE:").removePrefix("BSE:").removePrefix("MCX:")
    return when (cleanSym) {
        "RELIANCE" -> MarketTicketMetrics(
            sector = "Energy & Conglomerate",
            volumePrice = "₹2,140 Cr Vol",
            technique = if (changePercent >= 0) "Strong Buy" else "Consolidation",
            isBullishTech = changePercent >= 0,
            cgsScore = 9.2,
            cgsPercent = 18.4
        )
        "TCS" -> MarketTicketMetrics(
            sector = "IT Services & Cloud",
            volumePrice = "₹1,680 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 8.9,
            cgsPercent = 15.2
        )
        "HDFCBANK" -> MarketTicketMetrics(
            sector = "Banking & Finance",
            volumePrice = "₹2,850 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.1,
            cgsPercent = 16.8
        )
        "INFY" -> MarketTicketMetrics(
            sector = "IT Services & AI",
            volumePrice = "₹1,210 Cr Vol",
            technique = if (changePercent >= 0) "Bullish" else "Neutral",
            isBullishTech = changePercent >= 0,
            cgsScore = 8.4,
            cgsPercent = 12.1
        )
        "SBIN" -> MarketTicketMetrics(
            sector = "Public Sector Banking",
            volumePrice = "₹1,940 Cr Vol",
            technique = "Strong Buy",
            isBullishTech = true,
            cgsScore = 8.7,
            cgsPercent = 19.0
        )
        "TATAMOTORS" -> MarketTicketMetrics(
            sector = "Automotive & EV",
            volumePrice = "₹1,890 Cr Vol",
            technique = "Strong Buy",
            isBullishTech = true,
            cgsScore = 9.4,
            cgsPercent = 24.5
        )
        "ITC" -> MarketTicketMetrics(
            sector = "FMCG & Consumer",
            volumePrice = "₹920 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 8.6,
            cgsPercent = 11.3
        )
        "BHARTIARTL" -> MarketTicketMetrics(
            sector = "Telecom & Networks",
            volumePrice = "₹1,150 Cr Vol",
            technique = "Strong Buy",
            isBullishTech = true,
            cgsScore = 9.0,
            cgsPercent = 21.2
        )
        "ICICIBANK" -> MarketTicketMetrics(
            sector = "Private Banking",
            volumePrice = "₹2,310 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.3,
            cgsPercent = 20.1
        )
        "LT" -> MarketTicketMetrics(
            sector = "Engineering & Infrastructure",
            volumePrice = "₹1,470 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 8.8,
            cgsPercent = 17.6
        )
        "20MICRONS" -> MarketTicketMetrics(
            sector = "Specialty Minerals",
            volumePrice = "₹48 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 7.9,
            cgsPercent = 14.0
        )
        "AAPL" -> MarketTicketMetrics(
            sector = "Consumer Electronics",
            volumePrice = "$8.4B Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.5,
            cgsPercent = 19.8
        )
        "NVDA" -> MarketTicketMetrics(
            sector = "Semiconductors & AI",
            volumePrice = "$14.2B Vol",
            technique = "Strong Buy",
            isBullishTech = true,
            cgsScore = 9.8,
            cgsPercent = 38.4
        )
        "MSFT" -> MarketTicketMetrics(
            sector = "Enterprise Cloud & Software",
            volumePrice = "$7.1B Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.4,
            cgsPercent = 20.5
        )
        "AMZN" -> MarketTicketMetrics(
            sector = "E-Commerce & AWS Cloud",
            volumePrice = "$6.8B Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.1,
            cgsPercent = 22.0
        )
        "GOOGL" -> MarketTicketMetrics(
            sector = "Search & AI Cloud",
            volumePrice = "$5.9B Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.0,
            cgsPercent = 17.5
        )
        "TSLA" -> MarketTicketMetrics(
            sector = "EV & Clean Energy",
            volumePrice = "$9.6B Vol",
            technique = if (changePercent >= 0) "Bullish" else "Neutral",
            isBullishTech = changePercent >= 0,
            cgsScore = 8.2,
            cgsPercent = 15.0
        )
        "BTC-USD", "BTCUSD" -> MarketTicketMetrics(
            sector = "Digital Store of Value",
            volumePrice = "$28.4B Vol",
            technique = "Strong Buy",
            isBullishTech = true,
            cgsScore = 9.6,
            cgsPercent = 42.1
        )
        "ETH-USD", "ETHUSD" -> MarketTicketMetrics(
            sector = "Smart Contract Ecosystem",
            volumePrice = "$12.8B Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 9.1,
            cgsPercent = 31.5
        )
        "SOL-USD", "SOLUSD" -> MarketTicketMetrics(
            sector = "High-Performance L1",
            volumePrice = "$4.9B Vol",
            technique = "Strong Buy",
            isBullishTech = true,
            cgsScore = 9.3,
            cgsPercent = 36.2
        )
        "GOLD1!" -> MarketTicketMetrics(
            sector = "Precious Commodities",
            volumePrice = "₹4,200 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 8.8,
            cgsPercent = 13.2
        )
        "SILVER1!" -> MarketTicketMetrics(
            sector = "Industrial Precious Metals",
            volumePrice = "₹2,100 Cr Vol",
            technique = "Bullish",
            isBullishTech = true,
            cgsScore = 8.5,
            cgsPercent = 16.5
        )
        "CRUDEOIL1!" -> MarketTicketMetrics(
            sector = "Energy Commodity",
            volumePrice = "₹3,400 Cr Vol",
            technique = "Bearish",
            isBullishTech = false,
            cgsScore = 6.8,
            cgsPercent = -6.2
        )
        "NATURALGAS1!" -> MarketTicketMetrics(
            sector = "Energy Commodity",
            volumePrice = "₹1,100 Cr Vol",
            technique = "Bearish",
            isBullishTech = false,
            cgsScore = 6.5,
            cgsPercent = -8.4
        )
        "EURUSD" -> MarketTicketMetrics(
            sector = "Global Currencies FX",
            volumePrice = "$45B Vol",
            technique = "Neutral",
            isBullishTech = true,
            cgsScore = 7.2,
            cgsPercent = 3.1
        )
        else -> {
            val isIndian = symbol.startsWith("NSE:") || symbol.startsWith("BSE:") || symbol.startsWith("MCX:")
            val currency = if (isIndian) "₹" else "$"
            val unit = if (isIndian) "Cr" else "M"
            val pseudoTurnover = ((Math.abs(symbol.hashCode()) % 800) + 120)
            val tech = when {
                changePercent >= 2.0 -> "Strong Buy"
                changePercent > 0.0 -> "Bullish"
                changePercent > -1.5 -> "Neutral"
                else -> "Bearish"
            }
            val score = 7.0 + ((Math.abs(symbol.hashCode()) % 25) / 10.0)
            val cgsP = (changePercent * 2.5 + 10.0).coerceIn(-15.0, 45.0)
            MarketTicketMetrics(
                sector = if (isIndian) "Equities" else "Global Markets",
                volumePrice = "$currency$pseudoTurnover $unit Vol",
                technique = tech,
                isBullishTech = changePercent >= 0.0,
                cgsScore = String.format(Locale.US, "%.1f", score).toDoubleOrNull() ?: 8.0,
                cgsPercent = String.format(Locale.US, "%.1f", cgsP).toDoubleOrNull() ?: 12.0
            )
        }
    }
}

@Composable
fun CleanMarketScreen(
    watchlistItems: List<WatchlistItemWithPrice>,
    onStockClick: (symbol: String, name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMarketTab by remember { mutableStateOf("Favorites") }
    var selectedFilterChip by remember { mutableStateOf("All") }

    // Market category tabs
    val marketTabs = listOf("Favorites", "NSE", "BSE", "MCX", "US Stocks", "Crypto", "Forex")
    // Filter chips
    val filterChips = listOf("All", "Top Gainers", "Top Losers", "Bullish Tech", "High CGS")

    // Filter items by category tab
    val categoryFilteredItems = remember(watchlistItems, selectedMarketTab) {
        when (selectedMarketTab) {
            "Favorites" -> watchlistItems.reversed()
            "NSE" -> watchlistItems.filter { it.item.symbol.startsWith("NSE:") }
            "BSE" -> watchlistItems.filter { it.item.symbol.startsWith("BSE:") }
            "MCX" -> watchlistItems.filter { it.item.symbol.startsWith("MCX:") || it.item.assetType == "Commodity" }
            "US Stocks" -> watchlistItems.filter { !it.item.symbol.startsWith("NSE:") && !it.item.symbol.startsWith("BSE:") && !it.item.symbol.startsWith("MCX:") && it.item.assetType == "Stock" }
            "Crypto" -> watchlistItems.filter { it.item.symbol.contains("USD") || it.item.assetType == "Crypto" }
            "Forex" -> watchlistItems.filter { it.item.assetType == "Forex" || it.item.symbol in listOf("EURUSD", "GBPUSD", "USDINR") }
            else -> watchlistItems
        }
    }

    // Apply secondary filter chip
    val finalDisplayItems = remember(categoryFilteredItems, selectedFilterChip) {
        when (selectedFilterChip) {
            "Top Gainers" -> categoryFilteredItems.sortedByDescending { it.changePercent }
            "Top Losers" -> categoryFilteredItems.sortedBy { it.changePercent }
            "Bullish Tech" -> categoryFilteredItems.filter {
                val m = getTicketMetrics(it.item.symbol, it.price, it.changePercent)
                m.isBullishTech
            }
            "High CGS" -> categoryFilteredItems.sortedByDescending {
                val m = getTicketMetrics(it.item.symbol, it.price, it.changePercent)
                m.cgsScore
            }
            else -> categoryFilteredItems
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgMidnight)
    ) {
        // --- 1. CLEAN MARKET CATEGORY TABS (NO SEARCH BAR OCCUPYING SPACE!) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            marketTabs.forEach { tabName ->
                val isSelected = selectedMarketTab == tabName
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) AccentOrange else SurfaceCard)
                        .border(1.dp, if (isSelected) AccentOrange else BorderNavy, RoundedCornerShape(20.dp))
                        .clickable { selectedMarketTab = tabName }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = tabName,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.Black else com.example.ui.theme.TextWhite
                    )
                }
            }
        }

        // --- 2. FILTER PILLS ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filterChips.forEach { chipName ->
                val isSelected = selectedFilterChip == chipName
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) AccentOrange.copy(alpha = 0.16f) else SurfaceCard)
                        .border(1.dp, if (isSelected) AccentOrange else BorderNavy, RoundedCornerShape(16.dp))
                        .clickable { selectedFilterChip = chipName }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = chipName,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) AccentOrange else TextMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // --- 3. CLEAN SPACIOUS MARKET TICKETS LIST ("BIG LINES / CLEAN UI") ---
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(finalDisplayItems, key = { it.item.symbol }) { itemWrapper ->
                val sym = itemWrapper.item.symbol
                val name = itemWrapper.item.name
                val price = itemWrapper.price
                val changePercent = itemWrapper.changePercent
                val changeAmount = itemWrapper.changeAmount
                val metrics = remember(sym, price, changePercent) {
                    getTicketMetrics(sym, price, changePercent)
                }

                CleanMarketCard(
                    symbol = sym,
                    name = name,
                    price = price,
                    changePercent = changePercent,
                    changeAmount = changeAmount,
                    metrics = metrics,
                    onClick = { onStockClick(sym, name) }
                )
            }
        }
    }
}

@Composable
fun CleanMarketCard(
    symbol: String,
    name: String,
    price: Double,
    changePercent: Double,
    changeAmount: Double,
    metrics: MarketTicketMetrics,
    onClick: () -> Unit
) {
    val cleanSym = symbol.removePrefix("NSE:").removePrefix("BSE:").removePrefix("MCX:")
    val isLoss = changePercent < 0
    val changeColor = if (isLoss) BearRed else BullGreen
    val currSym = getCurrencySymbol(symbol)

    // Formatted pointed change (Loss/Gain amount)
    val absPointChange = Math.abs(changeAmount)
    val formattedPoint = if (absPointChange >= 100) {
        String.format(Locale.US, "%.1f", absPointChange)
    } else {
        String.format(Locale.US, "%.2f", absPointChange)
    }

    val exchangeBadge = when {
        symbol.startsWith("NSE:") -> "NSE"
        symbol.startsWith("BSE:") -> "BSE"
        symbol.startsWith("MCX:") -> "MCX"
        symbol.contains("USD") -> "CRYPTO"
        symbol == "EURUSD" -> "FOREX"
        else -> "US"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("market_ticket_$symbol"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderNavy)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // --- TOP ROW: REAL LOGO + TICKET NAME + LIVE PRICE & LOSS / CHANGE % ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Column: Real Logo + Ticket Symbol & Full Ticket Name
                Row(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RealStockOrFundLogo(
                        symbol = symbol,
                        name = name,
                        size = 38.dp,
                        shape = RoundedCornerShape(10.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = cleanSym,
                                color = com.example.ui.theme.TextWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Exchange pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when (exchangeBadge) {
                                            "NSE" -> Color(0xFF1E88E5).copy(alpha = 0.2f)
                                            "BSE" -> Color(0xFF00ACC1).copy(alpha = 0.2f)
                                            "MCX" -> Color(0xFFFFB300).copy(alpha = 0.2f)
                                            "CRYPTO" -> Color(0xFF8E24AA).copy(alpha = 0.2f)
                                            else -> Color(0xFF43A047).copy(alpha = 0.2f)
                                        }
                                    )
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = exchangeBadge,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (exchangeBadge) {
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

                        // Full Ticket Name
                        Text(
                            text = name,
                            color = Color(0xFFA0A5B5),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Column: Price + Loss/Gain & Change Percent
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = price.formatPrice(symbol),
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        style = TabularNumberStyle
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    // Loss / Gain point change and Change %
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isLoss) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = if (isLoss) "Loss" else "Gain",
                            tint = changeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isLoss) {
                                "Loss: -$currSym$formattedPoint (${String.format(Locale.US, "%.2f", changePercent)}%)"
                            } else {
                                "+$currSym$formattedPoint (+${String.format(Locale.US, "%.2f", changePercent)}%)"
                            },
                            color = changeColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Subtle divider between header and metrics
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFF222736), thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // --- BOTTOM SECTION: SECTOR, VOLUME PRICE, TECHNIQUE, CGS PERCENT, CGS ---
            // Clean, spacious, high-contrast badges without any congested clutter
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Metric Line 1: Sector and Volume Price
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sector Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF192233))
                            .border(1.dp, Color(0xFF232D42), RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Sector: ${metrics.sector}",
                            color = Color(0xFF90CAF9),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Volume Price Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1E2430))
                            .border(1.dp, Color(0xFF2B3344), RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Vol: ${metrics.volumePrice}",
                            color = Color(0xFFECEFF1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Metric Line 2: Technique Signal and CGS + CGS Percent
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Technique Signal Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (metrics.isBullishTech) BullGreen.copy(alpha = 0.15f) else BearRed.copy(alpha = 0.15f))
                            .border(1.dp, if (metrics.isBullishTech) BullGreen.copy(alpha = 0.35f) else BearRed.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Tech: ${metrics.technique}",
                            color = if (metrics.isBullishTech) BullGreen else BearRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // CGS & CGS Percent Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF2A2215))
                            .border(1.dp, AccentOrange.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "CGS ${metrics.cgsScore} (${if (metrics.cgsPercent >= 0) "+" else ""}${metrics.cgsPercent}%)",
                            color = AccentOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
