package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.formatPrice
import com.example.data.model.getMarketStatus
import com.example.ui.theme.*
import com.example.ui.viewmodel.WatchlistItemWithPrice

@Composable
fun ExploreSection(
    watchlistItems: List<WatchlistItemWithPrice>,
    livePrices: Map<String, Double>,
    priceChanges: Map<String, Double> = emptyMap(),
    priceChangePercents: Map<String, Double> = emptyMap(),
    selectedSymbol: String,
    onSymbolSelect: (String) -> Unit,
    onNavigateToChart: () -> Unit,
    onStockClick: ((symbol: String, name: String) -> Unit)? = null,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSector by remember { mutableStateOf<String?>(null) }
    var expandedFolder by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    // Curated Watchlist Folders
    val folders = listOf(
        WatchlistFolder(
            id = "indian_giants",
            name = "🇮🇳 Indian Giants",
            description = "Top blue-chip Indian stocks on NSE",
            symbols = listOf("NSE:RELIANCE", "NSE:TCS", "NSE:HDFCBANK", "NSE:INFY", "NSE:SBIN", "NSE:TATAMOTORS")
        ),
        WatchlistFolder(
            id = "tech_titans",
            name = "🇺🇸 Tech Titans",
            description = "High-growth US technology leaders",
            symbols = listOf("AAPL", "TSLA", "NVDA", "AMZN", "MSFT", "GOOGL")
        ),
        WatchlistFolder(
            id = "crypto_gems",
            name = "🪙 Crypto Gems",
            description = "Major decentralized digital assets",
            symbols = listOf("BTCUSD", "ETHUSD", "SOLUSD")
        ),
        WatchlistFolder(
            id = "mcx_commodities",
            name = "🛢️ MCX Commodities",
            description = "Leading MCX futures markets",
            symbols = listOf("MCX:GOLD1!", "MCX:SILVER1!", "MCX:CRUDEOIL1!", "MCX:NATURALGAS1!")
        )
    )

    // Sectors ("Alag Alag")
    val sectors = listOf(
        SectorCategory("🏦 Banking & Finance", listOf("NSE:HDFCBANK", "NSE:SBIN")),
        SectorCategory("💻 Information Technology", listOf("NSE:TCS", "NSE:INFY", "MSFT")),
        SectorCategory("⚡ Energy & Utilities", listOf("NSE:RELIANCE", "MCX:CRUDEOIL1!")),
        SectorCategory("🚗 Automobile Sector", listOf("NSE:TATAMOTORS", "TSLA"))
    )

    // Helper to get item price & change info
    fun getItemInfo(symbol: String): Triple<Double, Double, Double> {
        val found = watchlistItems.find { it.item.symbol == symbol }
        val price = livePrices[symbol] ?: found?.price ?: 100.0
        val chgAmt = found?.changeAmount ?: 0.0
        val chgPct = found?.changePercent ?: 0.0
        return Triple(price, chgAmt, chgPct)
    }

    // Helper to get descriptive name
    fun getSymbolName(symbol: String): String {
        return watchlistItems.find { it.item.symbol == symbol }?.item?.name ?: symbol.substringAfter("NSE:").substringAfter("BSE:")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BgMidnight)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Search Box & Welcome Banner ---
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Explore Markets",
                        color = com.example.ui.theme.TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        "Real-time indices, custom folders, and top active assets",
                        color = TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        if (false) {
            // Unused search mode branch
            // --- SEARCH RESULTS MODE ---
            val results = watchlistItems.filter {
                it.item.symbol.contains(searchQuery, ignoreCase = true) ||
                it.item.name.contains(searchQuery, ignoreCase = true)
            }

            if (results.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Info, contentDescription = "No Results", tint = Color.Gray, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No matching assets found", color = TextMuted, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                item {
                    Text("Search Results", color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                items(results) { item ->
                    val curPrice = livePrices[item.item.symbol] ?: item.price
                    StockRowItem(
                        symbol = item.item.symbol,
                        name = item.item.name,
                        price = curPrice,
                        changeAmount = item.changeAmount,
                        changePercent = item.changePercent,
                        onClick = {
                            if (onStockClick != null) {
                                onStockClick(item.item.symbol, item.item.name)
                            } else {
                                onSymbolSelect(item.item.symbol)
                                onNavigateToChart()
                            }
                        }
                    )
                }
            }
        } else {
            // --- NORMAL EXPLORE MODE ---

            // --- 2. Live Market Indices & Indicators ---
            item {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Live Indicators & Indices", color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Tap to open chart", color = AccentOrange, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val liveList = listOf(
                            Triple("^NSEI", "NIFTY 50", 23485.60),
                            Triple("^BSESN", "SENSEX", 77140.25),
                            Triple("^NSEBANK", "BANK NIFTY", 51240.80),
                            Triple("^NDX", "NASDAQ 100", 19185.40),
                            Triple("^GSPC", "S&P 500", 5424.10),
                            Triple("^DJI", "DOW JONES", 40850.20),
                            Triple("BTCUSD", "BITCOIN", 79620.00)
                        )
                        items(liveList) { (sym, name, defPrice) ->
                            val price = livePrices[sym] ?: defPrice
                            val chg = priceChanges[sym] ?: (if (sym == "^NDX") -84.20 else if (sym == "^GSPC") 12.85 else if (sym == "^BSESN") 398.15 else 142.30)
                            val chgPct = priceChangePercents[sym] ?: (if (sym == "^NDX") -0.44 else if (sym == "^GSPC") 0.24 else if (sym == "^BSESN") 0.52 else 0.61)
                            IndexCard(
                                name = name,
                                symbol = sym,
                                price = price,
                                change = kotlin.math.abs(chg),
                                changePercent = kotlin.math.abs(chgPct),
                                isUp = chg >= 0,
                                onClick = {
                                    onSymbolSelect(sym)
                                    onNavigateToChart()
                                }
                            )
                        }
                    }
                }
            }

            // --- 3. Watchlist Folders ("Folders of your Watchlist") ---
            item {
                Text("Your Curated Watchlist Folders", color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(2.dp))
            }

            items(folders) { folder ->
                val isExpanded = expandedFolder == folder.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isExpanded) AccentOrange else BorderNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedFolder = if (isExpanded) null else folder.id
                        }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(AccentOrange.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("📁", fontSize = 20.sp)
                                }
                                Column {
                                    Text(
                                        text = folder.name,
                                        color = com.example.ui.theme.TextWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "${folder.symbols.size} assets • ${folder.description}",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Icon(
                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand/Collapse",
                                tint = Color.Gray
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Divider(color = BorderNavy, thickness = 1.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                folder.symbols.forEach { sym ->
                                    val (price, chgAmt, chgPct) = getItemInfo(sym)
                                    val name = getSymbolName(sym)
                                    StockRowItem(
                                        symbol = sym,
                                        name = name,
                                        price = price,
                                        changeAmount = chgAmt,
                                        changePercent = chgPct,
                                        onClick = {
                                            if (onStockClick != null) {
                                                onStockClick(sym, name)
                                            } else {
                                                onSymbolSelect(sym)
                                                onNavigateToChart()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- 4. Curated Sectors & Top Categories ("Alag Alag") ---
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Browse by Sector (Alag Alag)", color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(sectors) { sector ->
                        val isSelected = selectedSector == sector.name
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSector = if (isSelected) null else sector.name },
                            label = { Text(sector.name, fontSize = 12.sp, color = if (isSelected) Color.Black else com.example.ui.theme.TextWhite) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceDark,
                                labelColor = com.example.ui.theme.TextWhite,
                                selectedContainerColor = AccentOrange,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }

            // Render selected sector assets directly in list
            selectedSector?.let { sectorName ->
                val matchedSector = sectors.find { it.name == sectorName }
                if (matchedSector != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceDark.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AccentOrange.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "Sector: ${matchedSector.name}",
                                    color = AccentOrange,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                matchedSector.symbols.forEach { sym ->
                                    val (price, chgAmt, chgPct) = getItemInfo(sym)
                                    val name = getSymbolName(sym)
                                    StockRowItem(
                                        symbol = sym,
                                        name = name,
                                        price = price,
                                        changeAmount = chgAmt,
                                        changePercent = chgPct,
                                        onClick = {
                                            if (onStockClick != null) {
                                                onStockClick(sym, name)
                                            } else {
                                                onSymbolSelect(sym)
                                                onNavigateToChart()
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }

            // --- 5. Top Gainers & Movers (Dynamic Computations) ---
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Top Gainers & Volatile Assets", color = com.example.ui.theme.TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(2.dp))
            }

            // Curate top 4 assets currently showing high gains/activity
            val volatileAssets = listOf("NVDA", "NSE:TATAMOTORS", "SOLUSD", "TSLA")
            items(volatileAssets) { sym ->
                val (price, chgAmt, chgPct) = getItemInfo(sym)
                val name = getSymbolName(sym)
                StockRowItem(
                    symbol = sym,
                    name = name,
                    price = price,
                    changeAmount = chgAmt,
                    changePercent = chgPct,
                    onClick = {
                        if (onStockClick != null) {
                            onStockClick(sym, name)
                        } else {
                            onSymbolSelect(sym)
                            onNavigateToChart()
                        }
                    }
                )
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun IndexCard(
    name: String,
    symbol: String = "",
    price: Double,
    change: Double,
    changePercent: Double,
    isUp: Boolean,
    onClick: () -> Unit = {}
) {
    val isIndian = name.contains("NIFTY") || name.contains("SENSEX")
    val cur = if (isIndian) "₹" else "$"
    val twoLetter = com.example.data.model.getTwoLetterStockCode(symbol, name)

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderNavy),
        modifier = Modifier
            .width(140.dp)
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("live_indicator_${name.replace(" ", "_")}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    name,
                    color = com.example.ui.theme.TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .background(AccentOrange.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        twoLetter,
                        color = AccentOrange,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$cur${String.format("%,.2f", price)}",
                color = com.example.ui.theme.TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            val sign = if (isUp) "+" else "-"
            val color = if (isUp) BullGreen else BearRed
            Text(
                text = "$sign$cur${String.format("%,.2f", change)} ($sign${String.format("%.2f", changePercent)}%)",
                color = color,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = "Open Chart",
                    tint = AccentOrange,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    "Open Chart",
                    color = AccentOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun StockRowItem(
    symbol: String,
    name: String,
    price: Double,
    changeAmount: Double? = null,
    changePercent: Double? = null,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderNavy),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = symbol.removePrefix("NSE:").removePrefix("BSE:"),
                        color = com.example.ui.theme.TextWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                if (symbol.startsWith("NSE:") || symbol.startsWith("BSE:")) Color(0xFF1E88E5).copy(alpha = 0.15f)
                                else if (symbol.contains("USD")) Color(0xFF8E24AA).copy(alpha = 0.15f)
                                else Color(0xFF43A047).copy(alpha = 0.15f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (symbol.startsWith("BSE:")) "BSE" else if (symbol.startsWith("NSE:")) "NSE" else if (symbol.contains("USD")) "Crypto" else "US Stock",
                            color = if (symbol.startsWith("NSE:") || symbol.startsWith("BSE:")) Color(0xFF90CAF9) else if (symbol.contains("USD")) Color(0xFFE1BEE7) else Color(0xFFA5D6A7),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = name,
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = price.formatPrice(symbol),
                    color = com.example.ui.theme.TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (changeAmount != null && changePercent != null) {
                    val pointed = com.example.data.model.formatPointedChange(symbol, changeAmount, changePercent)
                    val isPos = changeAmount >= 0.0
                    Text(
                        text = pointed,
                        color = if (isPos) BullGreen else BearRed,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                } else {
                    val status = getMarketStatus(symbol)
                    if (status.isOpen) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(BullGreen)
                            )
                            Text(
                                text = "LIVE",
                                color = BullGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    } else {
                        Text(
                            text = "Closed",
                            color = Color.Gray,
                            fontWeight = FontWeight.Normal,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Details",
                tint = Color.Gray,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// Data models
data class WatchlistFolder(
    val id: String,
    val name: String,
    val description: String,
    val symbols: List<String>
)

data class SectorCategory(
    val name: String,
    val symbols: List<String>
)
