package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.TradeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TradingViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = TradeRepository(db.tradingDao())

    // Selection States
    private val _selectedSymbol = MutableStateFlow("BTCUSD")
    val selectedSymbol: StateFlow<String> = _selectedSymbol.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow("1D")
    val selectedTimeframe: StateFlow<String> = _selectedTimeframe.asStateFlow()

    // Live Candlestick State for the active chart
    private val _candles = MutableStateFlow<List<CandlePoint>>(emptyList())
    val candles: StateFlow<List<CandlePoint>> = _candles.asStateFlow()

    private val _isCandlesLoading = MutableStateFlow(false)
    val isCandlesLoading: StateFlow<Boolean> = _isCandlesLoading.asStateFlow()

    private val _candlesError = MutableStateFlow<String?>(null)
    val candlesError: StateFlow<String?> = _candlesError.asStateFlow()

    private val _news = MutableStateFlow<List<com.example.data.model.NewsItem>>(emptyList())
    val news: StateFlow<List<com.example.data.model.NewsItem>> = _news.asStateFlow()

    // Indicators toggles
    private val _showSMA = MutableStateFlow(true)
    val showSMA: StateFlow<Boolean> = _showSMA.asStateFlow()

    private val _showEMA = MutableStateFlow(false)
    val showEMA: StateFlow<Boolean> = _showEMA.asStateFlow()

    private val _showRSI = MutableStateFlow(false)
    val showRSI: StateFlow<Boolean> = _showRSI.asStateFlow()

    private val _showUTBot = MutableStateFlow(false)
    val showUTBot: StateFlow<Boolean> = _showUTBot.asStateFlow()

    // Configurable Indicator parameters
    private val _smaPeriod = MutableStateFlow(20)
    val smaPeriod: StateFlow<Int> = _smaPeriod.asStateFlow()

    private val _emaPeriod = MutableStateFlow(50)
    val emaPeriod: StateFlow<Int> = _emaPeriod.asStateFlow()

    private val _rsiPeriod = MutableStateFlow(14)
    val rsiPeriod: StateFlow<Int> = _rsiPeriod.asStateFlow()

    private val _utBotSensitivity = MutableStateFlow(2.0f)
    val utBotSensitivity: StateFlow<Float> = _utBotSensitivity.asStateFlow()

    fun updateSmaPeriod(period: Int) {
        _smaPeriod.value = period
    }

    fun updateEmaPeriod(period: Int) {
        _emaPeriod.value = period
    }

    fun updateRsiPeriod(period: Int) {
        _rsiPeriod.value = period
    }

    fun updateUtBotSensitivity(sensitivity: Float) {
        _utBotSensitivity.value = sensitivity
    }

    // Active Drawing Tool: "None", "Horizontal", "TrendLine"
    private val _activeDrawingTool = MutableStateFlow("None")
    val activeDrawingTool: StateFlow<String> = _activeDrawingTool.asStateFlow()

    // Hover or Drag Crosshair Coordinate state
    private val _crosshairPoint = MutableStateFlow<CandlePoint?>(null)
    val crosshairPoint: StateFlow<CandlePoint?> = _crosshairPoint.asStateFlow()

    // Watchlist Flow combined with live real prices and daily change
    val watchlist: StateFlow<List<WatchlistItemWithPrice>> = combine(
        repository.getWatchlist(),
        repository.livePricesFlow,
        repository.priceDirectionsFlow,
        repository.priceChangesFlow,
        repository.priceChangePercentsFlow
    ) { items, livePrices, directions, changes, changePercents ->
        items.map { item ->
            val sym = item.symbol
            val price = livePrices[sym] ?: item.initialPrice
            val isUp = directions[sym] ?: true
            val chg = changes[sym] ?: 0.0
            val chgPct = changePercents[sym] ?: 0.0
            WatchlistItemWithPrice(
                item = item,
                price = price,
                isUpTick = isUp,
                changeAmount = chg,
                changePercent = chgPct
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Portfolio flows
    val portfolioState: StateFlow<PortfolioState?> = repository.getPortfolioState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val livePrices: StateFlow<Map<String, Double>> = repository.livePricesFlow
    val priceDirections: StateFlow<Map<String, Boolean>> = repository.priceDirectionsFlow
    val priceChanges: StateFlow<Map<String, Double>> = repository.priceChangesFlow
    val priceChangePercents: StateFlow<Map<String, Double>> = repository.priceChangePercentsFlow

    // Positions merged with live prices for dynamic valuations
    val positions: StateFlow<List<PositionWithValuation>> = combine(
        repository.getPositions(),
        repository.livePricesFlow
    ) { openPositions, prices ->
        openPositions.map { pos ->
            val isPut = pos.symbol.endsWith("-PUT")
            val baseSymbol = pos.symbol.removeSuffix("-PUT").removeSuffix("-CALL")
            val curPrice = prices[baseSymbol] ?: pos.averageEntryPrice
            val plDiff = if (isPut) (pos.averageEntryPrice - curPrice) else (curPrice - pos.averageEntryPrice)
            val unrealizedPL = plDiff * pos.shares
            val percentChange = if (pos.averageEntryPrice > 0) (plDiff / pos.averageEntryPrice) * 100.0 else 0.0
            
            PositionWithValuation(
                position = pos,
                currentPrice = curPrice,
                unrealizedPL = unrealizedPL,
                unrealizedPLPercent = percentChange
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Order logs
    val orderHistory: StateFlow<List<DatabaseOrder>> = repository.getOrderHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Saved trendlines on the active symbol
    val activeTrendlines: StateFlow<List<DatabaseTrendline>> = _selectedSymbol.flatMapLatest { symbol ->
        repository.getTrendlines(symbol)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic Portfolio Summary
    val portfolioSummary: StateFlow<PortfolioSummaryState> = combine(
        portfolioState,
        positions
    ) { profile, holdings ->
        val cash = profile?.cash ?: 100000.0
        val holdingsValue = holdings.sumOf { it.sharesValuation }
        val totalEquity = cash + holdingsValue
        val overallPL = totalEquity - 100000.0 // True overall PL is current equity minus starting cash
        val investedValue = holdings.sumOf { it.position.averageEntryPrice * it.position.shares }
        val overallPLPercent = if (100000.0 > 0.0) (overallPL / 100000.0) * 100.0 else 0.0

        PortfolioSummaryState(
            cash = cash,
            holdingsValue = holdingsValue,
            totalEquity = totalEquity,
            overallPL = overallPL,
            overallPLPercent = overallPLPercent
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PortfolioSummaryState())

    // Active notifications/toasts
    private val _notification = MutableSharedFlow<String>()
    val notification: SharedFlow<String> = _notification.asSharedFlow()

    // Background jobs
    private var syncJob: Job? = null
    private var candleJob: Job? = null
    private var secondTickerJob: Job? = null

    private val _lastSyncTime = MutableStateFlow<Long>(0L)
    val lastSyncTime: StateFlow<Long> = _lastSyncTime.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        viewModelScope.launch {
            // First run database setups
            repository.initializeDatabaseIfNeeded()
            
            // Track market indices for Explore Section
            repository.ensureLivePrice("^NSEI")
            repository.ensureLivePrice("^BSESN")
            repository.ensureLivePrice("^NSEBANK")
            repository.ensureLivePrice("^NDX")
            repository.ensureLivePrice("^GSPC")
            repository.ensureLivePrice("^DJI")

            // Pull base candles for default selection
            loadBaseCandles(_selectedSymbol.value, _selectedTimeframe.value)
            // Load news
            loadNews(_selectedSymbol.value)
            // Start 30-second silent periodic API update
            startPeriodicSync()
            // Start continuous 1-second live ticker update for Explore section & market watch
            startOneSecondLiveUpdates()
        }

        // Listen for price updates to update the active candle on chart and check Stop Loss/Take Profit
        viewModelScope.launch {
            repository.livePricesFlow.collect { prices ->
                val activeSym = _selectedSymbol.value
                val curPrice = prices[activeSym]

                // 1. Check Stop Loss and Take Profit triggers for all active positions
                val activePositions = repository.getPositionsListSync()
                activePositions.forEach { pos ->
                    val price = prices[pos.symbol]
                    if (price != null) {
                        val sl = pos.stopLoss
                        val tp = pos.takeProfit
                        if (sl != null && sl > 0.0 && price <= sl) {
                            viewModelScope.launch {
                                val msg = repository.sellAsset(pos.symbol, pos.shares)
                                _notification.emit("[Stop Loss Triggered] Sold ${pos.shares} of ${pos.symbol} at $price: $msg")
                            }
                        } else if (tp != null && tp > 0.0 && price >= tp) {
                            viewModelScope.launch {
                                val msg = repository.sellAsset(pos.symbol, pos.shares)
                                _notification.emit("[Take Profit Triggered] Sold ${pos.shares} of ${pos.symbol} at $price: $msg")
                            }
                        }
                    }
                }

                // 2. Update active candle or generate a new candle when time period expires
                val isMarketOpen = getMarketStatus(activeSym).isOpen
                if (isMarketOpen && curPrice != null && curPrice > 0.0 && _candles.value.isNotEmpty()) {
                    val list = _candles.value.toMutableList()
                    val lastIdx = list.size - 1
                    val lastCandle = list[lastIdx]
                    val intervalMs = getTimeframeIntervalMs(_selectedTimeframe.value)
                    val now = System.currentTimeMillis()
                    val currentBucket = (now / intervalMs) * intervalMs
                    val lastBucket = (lastCandle.timestamp / intervalMs) * intervalMs

                    if (currentBucket > lastBucket) {
                        // Current candle has ended! Generate and append a brand-new live candle!
                        val newCandle = CandlePoint(
                            timestamp = currentBucket,
                            open = lastCandle.close,
                            high = maxOf(lastCandle.close, curPrice),
                            low = minOf(lastCandle.close, curPrice),
                            close = curPrice,
                            volume = (1000..5000).random().toDouble()
                        )
                        list.add(newCandle)
                        if (list.size > 100) {
                            list.removeAt(0)
                        }
                        _candles.value = list
                        candlesCache["$activeSym-${_selectedTimeframe.value}"] = list
                    } else {
                        // Still within current candle: update high, low, close
                        val pctDiff = kotlin.math.abs(curPrice - lastCandle.close) / lastCandle.close
                        if (pctDiff < 0.15) {
                            val updatedHigh = maxOf(lastCandle.high, curPrice)
                            val updatedLow = minOf(lastCandle.low, curPrice)
                            list[lastIdx] = lastCandle.copy(
                                close = curPrice,
                                high = updatedHigh,
                                low = updatedLow
                            )
                            _candles.value = list
                            candlesCache["$activeSym-${_selectedTimeframe.value}"] = list
                        }
                    }
                }
            }
        }
    }

    private fun getTimeframeIntervalMs(timeframe: String): Long = when (timeframe) {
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

    private fun startOneSecondLiveUpdates() {
        secondTickerJob?.cancel()
        secondTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L) // Silent updates every second
                try {
                    repository.tickRealTimePrices()
                } catch (e: Exception) {
                    // silent
                }
            }
        }
    }

    private val candlesCache = mutableMapOf<String, List<CandlePoint>>()

    private fun loadBaseCandles(symbol: String, timeframe: String) {
        candleJob?.cancel()
        candleJob = viewModelScope.launch {
            val cacheKey = "$symbol-$timeframe"
            _candlesError.value = null

            // If we already have generated/fetched candles for this timeframe in this session,
            // immediately restore them from memory. This prevents wiping the newly generated live candles.
            val cached = candlesCache[cacheKey]
            if (!cached.isNullOrEmpty()) {
                _candles.value = cached
                return@launch
            }

            _isCandlesLoading.value = true
            try {
                val realCandles = repository.fetchCandles(symbol, timeframe)
                if (realCandles.isEmpty()) {
                    _candlesError.value = "No candlestick data available for $symbol ($timeframe)."
                } else {
                    candlesCache[cacheKey] = realCandles
                    _candles.value = realCandles
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _candlesError.value = "Unable to load chart feed for $symbol. Check connection and retry."
            } finally {
                _isCandlesLoading.value = false
            }
        }
    }

    fun retryLoadCandles() {
        val sym = _selectedSymbol.value
        val tf = _selectedTimeframe.value
        candlesCache.remove("$sym-$tf")
        loadBaseCandles(sym, tf)
    }

    // Silent background sync every 30 seconds
    fun startPeriodicSync() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            // Immediate initial fetch to ensure real prices right away
            try {
                repository.fetchRealTimePrices()
                _lastSyncTime.value = System.currentTimeMillis()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            while (true) {
                delay(30_000L) // Exactly 30 seconds
                try {
                    repository.fetchRealTimePrices()
                    _lastSyncTime.value = System.currentTimeMillis()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun refreshPrices() {
        viewModelScope.launch {
            try {
                _isSyncing.value = true
                repository.fetchRealTimePrices()
                _lastSyncTime.value = System.currentTimeMillis()
            } catch (e: Exception) {
                // Silent
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun selectSymbol(symbol: String) {
        val upper = symbol.uppercase()
        repository.ensureLivePrice(upper)
        _selectedSymbol.value = upper
        loadBaseCandles(upper, _selectedTimeframe.value)
        loadNews(upper)
        _crosshairPoint.value = null
    }

    fun selectTimeframe(timeframe: String) {
        _selectedTimeframe.value = timeframe
        loadBaseCandles(_selectedSymbol.value, timeframe)
    }

    fun loadOlderCandles() {
        val currentCandles = _candles.value
        if (currentCandles.isEmpty()) return
        
        viewModelScope.launch {
            val symbol = _selectedSymbol.value
            val timeframe = _selectedTimeframe.value
            val firstCandle = currentCandles.first()
            
            // Generate or fetch older chunk (mocking older intraday data for continuous scroll)
            val olderChunk = repository.generateHistoricalCandlesEndingAt(
                symbol = symbol,
                timeframe = timeframe,
                endPrice = firstCandle.open,
                endTime = firstCandle.timestamp,
                count = 100
            )
            
            // Prepend seamlessly to avoid flickering
            _candles.value = olderChunk + currentCandles
        }
    }

    // Indicator toggles
    fun toggleSMA() { _showSMA.value = !_showSMA.value }
    fun toggleEMA() { _showEMA.value = !_showEMA.value }
    fun toggleRSI() { _showRSI.value = !_showRSI.value }
    fun toggleUTBot() { _showUTBot.value = !_showUTBot.value }

    fun setDrawingTool(tool: String) {
        _activeDrawingTool.value = tool
    }

    fun setCrosshairPoint(point: CandlePoint?) {
        _crosshairPoint.value = point
    }

    // Watchlist Mutators
    fun addSymbolToWatchlist(symbol: String, name: String = "", category: String = "Stock") {
        viewModelScope.launch {
            val added = repository.addWatchlistItem(symbol, name, category)
            if (added) {
                _notification.emit("Added $symbol to Watchlist")
                repository.fetchRealTimePrices()
            } else {
                _notification.emit("$symbol already exists in Watchlist")
            }
        }
    }

    fun removeSymbolFromWatchlist(symbol: String) {
        viewModelScope.launch {
            repository.removeWatchlistItem(symbol)
            _notification.emit("Removed $symbol from Watchlist")
        }
    }

    fun deleteTicker(symbol: String) = removeSymbolFromWatchlist(symbol)

    fun toggleWatchlistFavorite(symbol: String) {
        viewModelScope.launch {
            repository.toggleFavorite(symbol)
        }
    }

    // Trendline Mutators
    fun addTrendline(startPrice: Double, startXRatio: Float = 0f, endPrice: Double, endXRatio: Float = 1f, color: String = "#FF9800", isHorizontal: Boolean = false) {
        viewModelScope.launch {
            val trendline = DatabaseTrendline(
                symbol = _selectedSymbol.value,
                startXRatio = startXRatio,
                startPrice = startPrice,
                endXRatio = endXRatio,
                endPrice = endPrice,
                isHorizontal = isHorizontal,
                colorHex = color
            )
            repository.saveTrendline(trendline)
            _notification.emit("Trendline plotted on ${_selectedSymbol.value}")
        }
    }

    fun deleteTrendline(id: Long) {
        viewModelScope.launch {
            repository.removeTrendline(id)
            _notification.emit("Trendline deleted")
        }
    }

    // Stop Loss and Take Profit
    fun updateStopLossTakeProfit(symbol: String, stopLoss: Double?, takeProfit: Double?) {
        viewModelScope.launch {
            repository.updateStopLossTakeProfit(symbol, stopLoss, takeProfit)
            _notification.emit("Updated SL/TP rules for $symbol")
        }
    }

    fun setStopLossAndTakeProfit(symbol: String, stopLoss: Double?, takeProfit: Double?) = updateStopLossTakeProfit(symbol, stopLoss, takeProfit)

    // Trading Actions
    fun buyAsset(symbol: String, shares: Double) {
        viewModelScope.launch {
            val msg = repository.buyAsset(symbol, shares)
            _notification.emit(msg)
        }
    }

    fun sellAsset(symbol: String, shares: Double) {
        viewModelScope.launch {
            val msg = repository.sellAsset(symbol, shares)
            _notification.emit(msg)
        }
    }

    fun executePaperTrade(type: String, shares: Double, optionType: String = "") {
        val tradeSymbol = if (optionType.isNotEmpty()) "${_selectedSymbol.value}-$optionType" else _selectedSymbol.value
        if (type.equals("BUY", ignoreCase = true)) {
            buyAsset(tradeSymbol, shares)
        } else {
            sellAsset(tradeSymbol, shares)
        }
    }

    fun executeSellDirect(symbol: String, shares: Double) {
        sellAsset(symbol, shares)
    }

    private fun loadNews(symbol: String) {
        viewModelScope.launch {
            val fetchedNews = repository.fetchNews(symbol = symbol)
            _news.value = fetchedNews
        }
    }

    override fun onCleared() {
        super.onCleared()
        syncJob?.cancel()
        candleJob?.cancel()
    }
}

// Presentation Models
data class WatchlistItemWithPrice(
    val item: WatchlistItem,
    val price: Double,
    val isUpTick: Boolean,
    val changeAmount: Double = 0.0,
    val changePercent: Double = 0.0
)

data class PositionWithValuation(
    val position: DatabasePosition,
    val currentPrice: Double,
    val unrealizedPL: Double,
    val unrealizedPLPercent: Double
) {
    val sharesValuation: Double
        get() = position.shares * currentPrice
}

data class PortfolioSummaryState(
    val cash: Double = 100000.0,
    val holdingsValue: Double = 0.0,
    val totalEquity: Double = 100000.0,
    val overallPL: Double = 0.0,
    val overallPLPercent: Double = 0.0
)
