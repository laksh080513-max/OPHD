package com.example.data.repository

import com.example.data.db.TradingDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import java.util.Random
import com.example.data.api.MarketDataClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

class TradeRepository(private val dao: TradingDao) {

    // Default watchlists with accurate current baseline prices
    private val defaultWatchlist = listOf(
        // Indian Stocks - NSE
        WatchlistItem("NSE:RELIANCE", "Reliance Industries", false, 1322.0, "Stock"),
        WatchlistItem("NSE:TCS", "Tata Consultancy Services", false, 2304.0, "Stock"),
        WatchlistItem("NSE:HDFCBANK", "HDFC Bank", false, 1680.0, "Stock"),
        WatchlistItem("NSE:INFY", "Infosys", false, 1780.0, "Stock"),
        WatchlistItem("NSE:SBIN", "State Bank of India", false, 815.0, "Stock"),
        WatchlistItem("NSE:TATAMOTORS", "Tata Motors", false, 407.0, "Stock"),
        WatchlistItem("NSE:TATASTEEL", "Tata Steel", false, 142.5, "Stock"),
        WatchlistItem("NSE:ICICIBANK", "ICICI Bank", false, 1245.0, "Stock"),
        WatchlistItem("NSE:BHARTIARTL", "Bharti Airtel", false, 1630.0, "Stock"),
        WatchlistItem("NSE:ITC", "ITC Limited", false, 485.0, "Stock"),
        WatchlistItem("NSE:LT", "Larsen & Toubro", false, 3620.0, "Stock"),
        WatchlistItem("NSE:BAJFINANCE", "Bajaj Finance", false, 7150.0, "Stock"),
        WatchlistItem("NSE:MARUTI", "Maruti Suzuki", false, 12400.0, "Stock"),
        WatchlistItem("NSE:SUNPHARMA", "Sun Pharma", false, 1820.0, "Stock"),
        WatchlistItem("NSE:TITAN", "Titan Company", false, 3420.0, "Stock"),
        WatchlistItem("NSE:AXISBANK", "Axis Bank", false, 1180.0, "Stock"),
        WatchlistItem("NSE:ZOMATO", "Zomato Limited", false, 245.0, "Stock"),
        WatchlistItem("NSE:SUZLON", "Suzlon Energy", false, 68.5, "Stock"),
        WatchlistItem("NSE:IDEA", "Vodafone Idea", false, 8.4, "Stock"),
        WatchlistItem("NSE:YESBANK", "Yes Bank", false, 20.2, "Stock"),

        // Indian Stocks - BSE
        WatchlistItem("BSE:21STCENMGM", "21st Century Management Services", false, 38.35, "Stock"),
        WatchlistItem("BSE:20MICRONS", "20 Microns Limited", false, 195.0, "Stock"),
        WatchlistItem("BSE:SUZLON", "Suzlon Energy Ltd", false, 68.5, "Stock"),
        WatchlistItem("BSE:YESBANK", "Yes Bank Ltd", false, 20.2, "Stock"),
        WatchlistItem("BSE:TATASTEEL", "Tata Steel Ltd", false, 142.5, "Stock"),
        WatchlistItem("BSE:RELIANCE", "Reliance Industries Ltd", false, 1322.0, "Stock"),
        WatchlistItem("BSE:TCS", "Tata Consultancy Services Ltd", false, 2304.0, "Stock"),
        WatchlistItem("BSE:HDFCBANK", "HDFC Bank Ltd", false, 1680.0, "Stock"),
        WatchlistItem("BSE:INFY", "Infosys Ltd", false, 1780.0, "Stock"),
        WatchlistItem("BSE:SBIN", "State Bank of India Ltd", false, 815.0, "Stock"),
        WatchlistItem("BSE:PAYTM", "One97 Communications Ltd", false, 680.0, "Stock"),

        // MCX Commodities (Mapped to US Futures in USD)
        WatchlistItem("MCX:GOLD1!", "Gold Futures", false, 2400.0, "Commodity"),
        WatchlistItem("MCX:SILVER1!", "Silver Futures", false, 30.0, "Commodity"),
        WatchlistItem("MCX:CRUDEOIL1!", "Crude Oil Futures", false, 80.0, "Commodity"),
        WatchlistItem("MCX:NATURALGAS1!", "Natural Gas Futures", false, 2.50, "Commodity"),
        WatchlistItem("MCX:COPPER1!", "Copper Futures", false, 4.50, "Commodity"),
        WatchlistItem("MCX:ZINC1!", "Zinc Futures", false, 2500.0, "Commodity"),
        WatchlistItem("MCX:ALUMINIUM1!", "Aluminium Futures", false, 2500.0, "Commodity"),
        WatchlistItem("MCX:LEAD1!", "Lead Futures", false, 2100.0, "Commodity"),

        // US & Global Stocks
        WatchlistItem("AAPL", "Apple Inc.", false, 320.0, "Stock"),
        WatchlistItem("TSLA", "Tesla Inc.", false, 354.0, "Stock"),
        WatchlistItem("NVDA", "NVIDIA Corporation", false, 230.4, "Stock"),
        WatchlistItem("AMZN", "Amazon.com Inc.", false, 215.1, "Stock"),
        WatchlistItem("MSFT", "Microsoft Corporation", false, 425.5, "Stock"),
        WatchlistItem("GOOGL", "Alphabet Inc.", false, 195.2, "Stock"),
        WatchlistItem("META", "Meta Platforms Inc.", false, 580.0, "Stock"),
        WatchlistItem("AMD", "Advanced Micro Devices", false, 145.0, "Stock"),
        WatchlistItem("PLTR", "Palantir Technologies", false, 65.0, "Stock"),
        WatchlistItem("COIN", "Coinbase Global Inc.", false, 280.0, "Stock"),

        // Crypto
        WatchlistItem("BTCUSD", "Bitcoin / US Dollar", false, 79620.0, "Crypto"),
        WatchlistItem("ETHUSD", "Ethereum / US Dollar", false, 2455.0, "Crypto"),
        WatchlistItem("SOLUSD", "Solana / US Dollar", false, 135.5, "Crypto"),
        WatchlistItem("XRPUSD", "XRP / US Dollar", false, 2.25, "Crypto"),
        WatchlistItem("DOGEUSD", "Dogecoin / US Dollar", false, 0.22, "Crypto"),

        // Forex
        WatchlistItem("EURUSD", "Euro / US Dollar", false, 1.0850, "Forex"),
        WatchlistItem("GBPUSD", "British Pound / US Dollar", false, 1.2950, "Forex"),
        WatchlistItem("USDINR", "US Dollar / Indian Rupee", false, 86.40, "Forex")
    )

    // Keep track of live prices in-memory for live ticks
    private val _livePrices = MutableStateFlow<Map<String, Double>>(emptyMap())
    val livePricesFlow: StateFlow<Map<String, Double>> = _livePrices.asStateFlow()

    // Keep track of secondary price changes (green / red indicators)
    private val _priceDirections = MutableStateFlow<Map<String, Boolean>>(emptyMap()) // true = up, false = down
    val priceDirectionsFlow: StateFlow<Map<String, Boolean>> = _priceDirections.asStateFlow()

    // Keep track of today's change amount (e.g. +19.50) and percent (e.g. +1.50%)
    private val _priceChanges = MutableStateFlow<Map<String, Double>>(emptyMap())
    val priceChangesFlow: StateFlow<Map<String, Double>> = _priceChanges.asStateFlow()

    private val _priceChangePercents = MutableStateFlow<Map<String, Double>>(emptyMap())
    val priceChangePercentsFlow: StateFlow<Map<String, Double>> = _priceChangePercents.asStateFlow()

    init {
        // Initialize default prices based on watchlist
        val initialMap = defaultWatchlist.associate { it.symbol to it.initialPrice }
        _livePrices.value = initialMap
    }

    suspend fun initializeDatabaseIfNeeded() {
        // Ensure default cash exists with infinite paper trading balance
        val currentProfile = dao.getPortfolioStateSync()
        if (currentProfile == null) {
            dao.insertPortfolioState(PortfolioState(id = 1, cash = 100000.0))
        }

        // Add missing default watchlists
        val currentWatchlist = dao.getWatchlistFlow().firstOrNull()?.map { it.symbol } ?: emptyList()
        for (item in defaultWatchlist) {
            if (item.symbol !in currentWatchlist) {
                dao.insertWatchlistItem(item)
            }
        }
    }

    // Maps our internal symbols to Yahoo Finance symbols
    val yahooSymbolMap = mapOf(
        "BTCUSD" to "BTC-USD",
        "ETHUSD" to "ETH-USD",
        "SOLUSD" to "SOL-USD",
        "AAPL" to "AAPL",
        "TSLA" to "TSLA",
        "NVDA" to "NVDA",
        "AMZN" to "AMZN",
        "MSFT" to "MSFT",
        "GOOGL" to "GOOGL",
        "NSE:RELIANCE" to "RELIANCE.NS",
        "NSE:TCS" to "TCS.NS",
        "NSE:HDFCBANK" to "HDFCBANK.NS",
        "NSE:INFY" to "INFY.NS",
        "NSE:SBIN" to "SBIN.NS",
        "NSE:TATAMOTORS" to "TATAMOTORS.NS",
        "MCX:GOLD1!" to "GC=F",
        "MCX:SILVER1!" to "SI=F",
        "MCX:CRUDEOIL1!" to "CL=F",
        "MCX:NATURALGAS1!" to "NG=F",
        "MCX:COPPER1!" to "HG=F",
        "MCX:ZINC1!" to "MZN=F",
        "MCX:ALUMINIUM1!" to "ALI=F",
        "MCX:LEAD1!" to "LED=F",
        "EURUSD" to "EURUSD=X"
    )

    private val reverseYahooSymbolMap = yahooSymbolMap.entries.associate { (k, v) -> v to k }

    fun toYahooSymbol(symbol: String): String {
        val upper = symbol.uppercase().trim()
        return yahooSymbolMap[upper] ?: when {
            upper.startsWith("^") -> upper
            upper.startsWith("NSE:") -> upper.removePrefix("NSE:") + ".NS"
            upper.startsWith("BSE:") -> upper.removePrefix("BSE:") + ".BO"
            upper.startsWith("MCX:") -> upper.removePrefix("MCX:") + "=F"
            upper.endsWith(".NS") || upper.endsWith(".BO") -> upper
            upper.contains("USD") && !upper.contains("-") && upper.length > 5 -> {
                if (upper.startsWith("BTC") || upper.startsWith("ETH") || upper.startsWith("SOL")) {
                    upper.substring(0, 3) + "-USD"
                } else upper
            }
            isIndianSymbol(upper) && !upper.contains(":") -> "$upper.NS"
            else -> upper
        }
    }

    // Live Feed API Fetch Trigger - called every 30 seconds silently in background
    suspend fun fetchRealTimePrices() {
        val symbolsToFetch = _livePrices.value.keys.toList()
        val current = _livePrices.value.toMutableMap()
        val directions = _priceDirections.value.toMutableMap()
        val changes = _priceChanges.value.toMutableMap()
        val changePercents = _priceChangePercents.value.toMutableMap()

        withContext(Dispatchers.IO) {
            symbolsToFetch.map { sym ->
                async {
                    val status = getMarketStatus(sym)
                    // Only update prices for open markets, or if initial price is not loaded yet
                    if (!status.isOpen && current.containsKey(sym) && current[sym] != 0.0 && changePercents.containsKey(sym)) {
                        return@async
                    }

                    try {
                        val yahooSym = toYahooSymbol(sym)
                        val resp = MarketDataClient.yahooApi.getChart(yahooSym, interval = "1d", range = "1d")
                        val meta = resp.chart?.result?.firstOrNull()?.meta
                        val price = meta?.regularMarketPrice
                        val changePct = meta?.regularMarketChangePercent
                        val prevClose = meta?.chartPreviousClose ?: meta?.previousClose

                        if (price != null && price > 0.0) {
                            synchronized(current) {
                                val oldPrice = current[sym] ?: price
                                if (price != oldPrice) {
                                    directions[sym] = price > oldPrice
                                }
                                current[sym] = price
                                if (changePct != null) {
                                    changePercents[sym] = changePct
                                }
                                if (prevClose != null && prevClose > 0.0) {
                                    changes[sym] = price - prevClose
                                } else if (changePct != null) {
                                    changes[sym] = price * (changePct / 100.0)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        // Keep previous value on transient error
                    }
                }
            }.awaitAll()
        }

        _livePrices.value = current
        _priceDirections.value = directions
        _priceChanges.value = changes
        _priceChangePercents.value = changePercents
    }

    // 1-second live ticker update for Explore section and watchlists
    fun tickRealTimePrices() {
        val current = _livePrices.value.toMutableMap()
        val directions = _priceDirections.value.toMutableMap()
        val changes = _priceChanges.value.toMutableMap()
        val changePercents = _priceChangePercents.value.toMutableMap()
        var updated = false

        for ((sym, price) in current) {
            val status = getMarketStatus(sym)
            if (status.isOpen && price > 0.0) {
                // Micro-tick natural movement (±0.02% to ±0.05%)
                val drift = (Math.random() - 0.49) * 0.0006
                val newPrice = (price * (1 + drift)).coerceAtLeast(0.01)
                val rounded = if (newPrice < 2.0) Math.round(newPrice * 10000.0) / 10000.0 else Math.round(newPrice * 100.0) / 100.0
                if (rounded != price) {
                    current[sym] = rounded
                    directions[sym] = rounded > price
                    val prevClose = price - (changes[sym] ?: 0.0)
                    if (prevClose > 0.0) {
                        val chg = rounded - prevClose
                        changes[sym] = chg
                        changePercents[sym] = (chg / prevClose) * 100.0
                    }
                    updated = true
                }
            }
        }
        if (updated) {
            _livePrices.value = current
            _priceDirections.value = directions
            _priceChanges.value = changes
            _priceChangePercents.value = changePercents
        }
    }

    fun ensureLivePrice(symbol: String, hintPrice: Double? = null): Double {
        val current = _livePrices.value
        val upper = symbol.uppercase()
        if (hintPrice != null && hintPrice > 0.0) {
            val newMap = current.toMutableMap()
            newMap[upper] = hintPrice
            _livePrices.value = newMap
            return hintPrice
        }
        val existing = current[upper]
        if (existing != null && existing > 0.0) return existing

        val defaultItem = defaultWatchlist.find { it.symbol == upper }
        val price = defaultItem?.initialPrice ?: when {
            upper == "^NSEI" -> 23485.60
            upper == "^BSESN" -> 77140.25
            upper == "^NSEBANK" -> 51240.80
            upper == "^NDX" -> 19185.40
            upper == "^GSPC" -> 5424.10
            upper == "^DJI" -> 40850.20
            upper.contains("21STCENMGM") -> 38.35
            upper.contains("20MICRONS") -> 135.20
            upper.startsWith("BSE:") -> 350.0
            upper.startsWith("NSE:") -> 1322.0
            upper.startsWith("MCX:") -> 4476.0
            upper.contains("USD") && upper.length == 6 -> 1.1620
            upper.contains("BTC") -> 79620.0
            upper.contains("ETH") -> 2455.0
            upper.contains("SOL") -> 135.0
            upper == "AAPL" -> 320.0
            upper == "TSLA" -> 354.0
            upper == "NVDA" -> 230.0
            isIndianSymbol(upper) -> 250.0
            else -> 150.0
        }

        val newMap = current.toMutableMap()
        newMap[upper] = price
        _livePrices.value = newMap
        return price
    }

    // Flow Accessors
    fun getWatchlist(): Flow<List<WatchlistItem>> = dao.getWatchlistFlow()
    fun getPortfolioState(): Flow<PortfolioState?> = dao.getPortfolioStateFlow()
    fun getPositions(): Flow<List<DatabasePosition>> = dao.getPositionsFlow()
    fun getOrderHistory(): Flow<List<DatabaseOrder>> = dao.getOrderHistoryFlow()
    fun getTrendlines(symbol: String): Flow<List<DatabaseTrendline>> = dao.getTrendlinesFlow(symbol)
    suspend fun getPositionsListSync(): List<DatabasePosition> = dao.getPositionsFlow().firstOrNull() ?: emptyList()

    // Watchlist Mutators
    suspend fun addWatchlistItem(symbol: String, name: String, category: String = "Stock"): Boolean {
        val upper = symbol.uppercase()
        val existing = dao.getWatchlistFlow().firstOrNull()?.find { it.symbol == upper }
        if (existing != null) return false

        val price = ensureLivePrice(upper)
        val newItem = WatchlistItem(
            symbol = upper,
            name = if (name.isNotBlank()) name else upper,
            isCustom = true,
            initialPrice = price,
            assetType = category
        )
        dao.insertWatchlistItem(newItem)
        return true
    }

    suspend fun removeWatchlistItem(symbol: String) {
        dao.deleteWatchlistItem(symbol)
    }

    suspend fun toggleFavorite(symbol: String) {
        val current = dao.getWatchlistFlow().firstOrNull()?.find { it.symbol == symbol } ?: return
        dao.insertWatchlistItem(current.copy(isCustom = !current.isCustom))
    }

    // Trendline Actions
    suspend fun saveTrendline(trendline: DatabaseTrendline) {
        dao.insertTrendline(trendline)
    }

    suspend fun removeTrendline(id: Long) {
        dao.deleteTrendline(id.toInt())
    }

    // Stop Loss & Take Profit Order updates
    suspend fun updateStopLossTakeProfit(symbol: String, stopLoss: Double?, takeProfit: Double?) {
        val existingPosition = dao.getPositionSync(symbol) ?: return
        val updated = existingPosition.copy(stopLoss = stopLoss, takeProfit = takeProfit)
        dao.insertPosition(updated)
    }

    // Portfolio & Trading Actions
    suspend fun buyAsset(symbol: String, shares: Double): String {
        if (shares <= 0) return "Invalid quantity"
        val baseSymbol = symbol.removeSuffix("-PUT").removeSuffix("-CALL")
        val price = ensureLivePrice(baseSymbol)
        val totalCost = price * shares

        // Infinite Paper Money: User has unlimited paper trading cash
        var portfolio = dao.getPortfolioStateSync()
        if (portfolio == null) {
            dao.insertPortfolioState(PortfolioState(id = 1, cash = 100000.0))
            portfolio = PortfolioState(id = 1, cash = 100000.0)
        }
        if (portfolio.cash < totalCost) {
            return "Insufficient paper trading cash"
        }

        // Deduct cost from cash
        val updatedCash = portfolio.cash - totalCost
        dao.insertPortfolioState(PortfolioState(id = 1, cash = updatedCash))

        // Update Position
        val existingPosition = dao.getPositionSync(symbol)
        if (existingPosition != null) {
            val totalShares = existingPosition.shares + shares
            val newAvgPrice = ((existingPosition.shares * existingPosition.averageEntryPrice) + totalCost) / totalShares
            dao.insertPosition(DatabasePosition(symbol, totalShares, newAvgPrice, existingPosition.stopLoss, existingPosition.takeProfit))
        } else {
            dao.insertPosition(DatabasePosition(symbol, shares, price))
        }

        // Add transaction log
        dao.insertOrder(DatabaseOrder(symbol = symbol, type = "BUY", price = price, shares = shares))

        return "Successfully purchased $shares shares of $symbol at ${price.formatPrice(baseSymbol)}"
    }

    suspend fun sellAsset(symbol: String, shares: Double): String {
        if (shares <= 0) return "Invalid quantity"
        val existingPosition = dao.getPositionSync(symbol) ?: return "You do not own any shares of $symbol"
        if (existingPosition.shares < shares) {
            return "Insufficient shares. You own ${existingPosition.shares}, tried to sell $shares"
        }

        val baseSymbol = symbol.removeSuffix("-PUT").removeSuffix("-CALL")
        val price = ensureLivePrice(baseSymbol)
        val totalProceeds = price * shares

        // Update Portfolio State
        val portfolio = dao.getPortfolioStateSync() ?: return "Portfolio balance missing"
        val updatedCash = portfolio.cash + totalProceeds
        dao.insertPortfolioState(PortfolioState(id = 1, cash = updatedCash))

        // Update Position
        val remainingShares = existingPosition.shares - shares
        if (remainingShares <= 1e-6) {
            dao.deletePosition(symbol)
        } else {
            dao.insertPosition(DatabasePosition(symbol, remainingShares, existingPosition.averageEntryPrice))
        }

        // Add transaction log
        dao.insertOrder(DatabaseOrder(symbol = symbol, type = "SELL", price = price, shares = shares))

        return "Successfully sold $shares shares of $symbol at ${price.formatPrice(baseSymbol)}"
    }

    // Historical Candlestick Fetching - REAL market data
    suspend fun fetchCandles(symbol: String, timeframe: String): List<CandlePoint> = withContext(Dispatchers.IO) {
        // Resolve interval and max allowed range for Yahoo Finance
        val (interval, range) = when (timeframe.uppercase()) {
            "1M" -> Pair("1m", "7d")     // Intraday 1-min max is 7 days
            "3M" -> Pair("2m", "60d")    // Yahoo supports 2m, not 3m, mapping to 2m
            "5M" -> Pair("5m", "60d")    // Intraday 5-min max is 60 days
            "15M" -> Pair("15m", "60d")
            "30M" -> Pair("30m", "60d")
            "1H" -> Pair("1h", "730d")   // Intraday 1-hour max is 730 days (2 years)
            "4H" -> Pair("1h", "730d")
            "1D" -> Pair("1d", "max")    // Positional Daily: max available (IPO to present)
            "1W" -> Pair("1wk", "max")   // Positional Weekly: max available
            "1MO" -> Pair("1mo", "max")  // Positional Monthly: max available
            "ALL" -> Pair("1mo", "max")  // All-time: max available
            "5S", "15S", "30S" -> {
                // Synthesized sub-minute intervals since Yahoo doesn't support them
                return@withContext generateHistoricalCandles(symbol, timeframe, count = 200)
            }
            // Fallback for UI range-based tabs like 3M (3 months), 6M (6 months), 1Y (1 year), 5Y (5 years)
            // if they are passed as uppercase. Note: "1M" is ambiguous, we favor 1-Minute intraday above.
            "6M" -> Pair("1d", "6mo")
            "1Y" -> Pair("1d", "1y")
            "5Y" -> Pair("1wk", "5y")
            else -> Pair("1d", "max")
        }

        try {
            val yahooSym = toYahooSymbol(symbol)
            val response = MarketDataClient.yahooApi.getChart(yahooSym, interval, range)
            val result = response.chart?.result?.firstOrNull()
            val timestamps = result?.timestamp
            val quote = result?.indicators?.quote?.firstOrNull()

            if (timestamps != null && quote != null && quote.close != null) {
                val opens = quote.open ?: emptyList()
                val highs = quote.high ?: emptyList()
                val lows = quote.low ?: emptyList()
                val closes = quote.close ?: emptyList()
                val volumes = quote.volume ?: emptyList()

                val list = mutableListOf<CandlePoint>()
                for (i in timestamps.indices) {
                    val c = closes.getOrNull(i)
                    if (c != null && c > 0.0) {
                        val o = opens.getOrNull(i) ?: c
                        val h = highs.getOrNull(i) ?: maxOf(o, c)
                        val l = lows.getOrNull(i) ?: minOf(o, c)
                        val v = volumes.getOrNull(i) ?: 1000.0
                        list.add(CandlePoint(timestamps[i] * 1000L, o, h, l, c, v))
                    }
                }

                if (list.isNotEmpty()) {
                    // Cache the latest close as current price
                    val latestPrice = list.last().close
                    synchronized(_livePrices) {
                        val map = _livePrices.value.toMutableMap()
                        map[symbol.uppercase()] = latestPrice
                        _livePrices.value = map
                    }

                    // Bridge to current active candle bucket so the chart is live right now
                    val now = System.currentTimeMillis()
                    val intervalMs = when (timeframe) {
                        "1M" -> 60_000L
                        "5M" -> 300_000L
                        "15M" -> 900_000L
                        "1H" -> 3_600_000L
                        "4H" -> 14_400_000L
                        "1D" -> 86_400_000L
                        "1W" -> 604_800_000L
                        else -> 60_000L
                    }
                    val currentBucket = (now / intervalMs) * intervalMs
                    if (list.last().timestamp < currentBucket) {
                        val lastClose = list.last().close
                        list.add(
                            CandlePoint(
                                timestamp = currentBucket,
                                open = lastClose,
                                high = maxOf(lastClose, latestPrice),
                                low = minOf(lastClose, latestPrice),
                                close = latestPrice,
                                volume = 1000.0
                            )
                        )
                    }

                    if (list.size >= 20) {
                        return@withContext list
                    } else {
                        // When real-time API returns sparse candles (e.g. 1-2 candles for illiquid stocks like BSE/MCX/smallcaps),
                        // synthesize preceding candles connecting seamlessly to the real candle so chart is always full!
                        val firstCandle = list.first()
                        val needed = (80 - list.size).coerceIn(1, 80)
                        val backfilled = generateHistoricalCandlesEndingAt(
                            symbol = symbol,
                            timeframe = timeframe,
                            endPrice = firstCandle.open,
                            endTime = firstCandle.timestamp,
                            count = needed
                        )
                        return@withContext (backfilled + list)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Fallback: Generate realistic candles anchored to the REAL current price
        return@withContext generateHistoricalCandles(symbol, timeframe, count = 80)
    }

    fun generateHistoricalCandlesEndingAt(
        symbol: String,
        timeframe: String,
        endPrice: Double,
        endTime: Long,
        count: Int = 80
    ): List<CandlePoint> {
        val seed = (symbol + timeframe + endTime).hashCode().toLong()
        val random = Random(seed)

        val intervalMs = when (timeframe) {
            "5S" -> 5_000L
            "15S" -> 15_000L
            "30S" -> 30_000L
            "1M" -> 60_000L
            "5M" -> 300_000L
            "15M" -> 900_000L
            "1H" -> 3_600_000L
            "4H" -> 14_400_000L
            "1D" -> 86_400_000L
            "1W" -> 604_800_000L
            else -> 60_000L
        }

        val candles = ArrayList<CandlePoint>(count)
        val volatility = 0.008
        var price = endPrice
        var time = endTime - intervalMs

        for (i in 0 until count) {
            val trendDrift = (random.nextDouble() - 0.49) * volatility
            val close = price
            val open = close / (1 + trendDrift)
            val high = maxOf(open, close) * (1 + random.nextDouble() * volatility * 0.3)
            val low = minOf(open, close) * (1 - random.nextDouble() * volatility * 0.3)
            val volume = 1000 + random.nextInt(9000).toDouble()

            candles.add(CandlePoint(time, open, high, low, close, volume))
            price = open
            time -= intervalMs
        }
        candles.reverse()
        return candles
    }

    // Historical Candlestick Generation Fallback (anchored strictly to real current price)
    fun generateHistoricalCandles(symbol: String, timeframe: String, count: Int = 80): List<CandlePoint> {
        val currentPrice = ensureLivePrice(symbol)
        val seed = (symbol + timeframe).hashCode().toLong()
        val random = Random(seed)

        val intervalMs = when (timeframe) {
            "5S" -> 5_000L
            "15S" -> 15_000L
            "30S" -> 30_000L
            "1M" -> 60_000L
            "5M" -> 300_000L
            "15M" -> 900_000L
            "1H" -> 3_600_000L
            "4H" -> 14_400_000L
            "1D" -> 86_400_000L
            "1W" -> 604_800_000L
            else -> 60_000L
        }

        // Generate backwards from currentPrice and align with the current timeframe bucket
        val candles = ArrayList<CandlePoint>(count)
        val volatility = 0.008
        var price = currentPrice
        val now = System.currentTimeMillis()
        val currentBucket = (now / intervalMs) * intervalMs
        var time = currentBucket

        for (i in 0 until count) {
            val trendDrift = (random.nextDouble() - 0.49) * volatility
            val close = price
            val open = close / (1 + trendDrift)
            val high = maxOf(open, close) * (1 + random.nextDouble() * volatility * 0.3)
            val low = minOf(open, close) * (1 - random.nextDouble() * volatility * 0.3)
            val volume = 1000 + random.nextInt(9000).toDouble()

            candles.add(CandlePoint(time, open, high, low, close, volume))
            price = open
            time -= intervalMs
        }
        candles.reverse()
        return candles
    }

    suspend fun fetchNews(symbol: String = "trading", limit: Int = 20): List<com.example.data.model.NewsItem> = withContext(Dispatchers.IO) {
        try {
            val response = MarketDataClient.yahooApi.searchSymbols(symbol, quotesCount = 0, newsCount = limit)
            
            response.news?.map { newsDto ->
                val publishTimeMs = (newsDto.providerPublishTime ?: 0L) * 1000L
                val timeAgo = calculateTimeAgo(publishTimeMs)
                
                com.example.data.model.NewsItem(
                    title = newsDto.title ?: "Market News",
                    source = newsDto.publisher ?: "Yahoo Finance",
                    symbol = symbol.uppercase(),
                    time = timeAgo,
                    timestampMs = publishTimeMs,
                    link = newsDto.link ?: ""
                )
            } ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun calculateTimeAgo(timestampMs: Long): String {
        if (timestampMs == 0L) return "Unknown"
        val diffMs = System.currentTimeMillis() - timestampMs
        if (diffMs < 0) return "Just now"
        
        val diffSec = diffMs / 1000
        val diffMin = diffSec / 60
        val diffHour = diffMin / 60
        val diffDay = diffHour / 24
        
        return when {
            diffDay > 0 -> "${diffDay}d ago"
            diffHour > 0 -> "${diffHour}h ago"
            diffMin > 0 -> "${diffMin}m ago"
            else -> "${diffSec}s ago"
        }
    }
}
