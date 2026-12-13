// Market Data Definitions
const defaultWatchlist = [
    { symbol: "BTCUSD", name: "Bitcoin / US Dollar", price: 68500.0, assetType: "Crypto", category: "crypto" },
    { symbol: "ETHUSD", name: "Ethereum / US Dollar", price: 3450.0, assetType: "Crypto", category: "crypto" },
    { symbol: "SOLUSD", name: "Solana / US Dollar", price: 145.5, assetType: "Crypto", category: "crypto" },
    { symbol: "AAPL", name: "Apple Inc.", price: 180.25, assetType: "Stock", category: "america" },
    { symbol: "TSLA", name: "Tesla Inc.", price: 175.8, assetType: "Stock", category: "america" },
    { symbol: "NVDA", name: "NVIDIA Corporation", price: 950.4, assetType: "Stock", category: "america" },
    { symbol: "AMZN", name: "Amazon.com Inc.", price: 182.1, assetType: "Stock", category: "america" },
    { symbol: "MSFT", name: "Microsoft Corporation", price: 420.5, assetType: "Stock", category: "america" },
    { symbol: "GOOGL", name: "Alphabet Inc.", price: 175.2, assetType: "Stock", category: "america" },
    { symbol: "NSE:RELIANCE", name: "Reliance Industries", price: 2900.0, assetType: "Stock", category: "india" },
    { symbol: "NSE:TCS", name: "Tata Consultancy Services", price: 3800.0, assetType: "Stock", category: "india" },
    { symbol: "NSE:HDFCBANK", name: "HDFC Bank", price: 1500.0, assetType: "Stock", category: "india" },
    { symbol: "NSE:INFY", name: "Infosys", price: 1400.0, assetType: "Stock", category: "india" },
    { symbol: "NSE:SBIN", name: "State Bank of India", price: 800.0, assetType: "Stock", category: "india" },
    { symbol: "NSE:TATAMOTORS", name: "Tata Motors", price: 1000.0, assetType: "Stock", category: "india" },
    { symbol: "MCX:GOLD1!", name: "Gold Futures", price: 71500.0, assetType: "Commodity", category: "india" },
    { symbol: "MCX:SILVER1!", name: "Silver Futures", price: 90000.0, assetType: "Commodity", category: "india" },
    { symbol: "MCX:CRUDEOIL1!", name: "Crude Oil Futures", price: 6500.0, assetType: "Commodity", category: "india" },
    { symbol: "EURUSD", name: "Euro / US Dollar", price: 1.0850, assetType: "Forex", category: "forex" }
];

// State variables
let watchlist = [...defaultWatchlist];
let activeSymbol = "AAPL";
let activeTimeframe = "1H";
let activeMarketFilter = "all";
let portfolioCash = 100000.0;
let positions = [];
let orders = [];
let chartCandles = [];
let lastSyncTime = Date.now();

// DOM Elements
const watchlistEl = document.getElementById("watchlist-items");
const searchInput = document.getElementById("search-input");
const searchResults = document.getElementById("search-results");
const clearSearchBtn = document.getElementById("clear-search");
const refreshBtn = document.getElementById("refresh-btn");
const syncText = document.getElementById("sync-text");
const activeSymEl = document.getElementById("active-symbol");
const activeNameEl = document.getElementById("active-name");
const activeTypeEl = document.getElementById("active-type");
const activePriceEl = document.getElementById("active-price");
const activeChangeEl = document.getElementById("active-change");
const portfolioCashEl = document.getElementById("portfolio-cash");
const tradeQtyInput = document.getElementById("trade-quantity");
const tradeSlInput = document.getElementById("trade-sl");
const tradeTpInput = document.getElementById("trade-tp");
const buyBtn = document.getElementById("buy-btn");
const sellBtn = document.getElementById("sell-btn");
const positionsBody = document.getElementById("positions-table-body");
const ordersBody = document.getElementById("orders-table-body");

// Initialize Terminal
function initTerminal() {
    // Load from localStorage
    if (localStorage.getItem("tv_portfolio_cash")) {
        portfolioCash = parseFloat(localStorage.getItem("tv_portfolio_cash"));
    }
    if (localStorage.getItem("tv_positions")) {
        positions = JSON.parse(localStorage.getItem("tv_positions"));
    }
    if (localStorage.getItem("tv_orders")) {
        orders = JSON.parse(localStorage.getItem("tv_orders"));
    }
    if (localStorage.getItem("tv_watchlist")) {
        watchlist = JSON.parse(localStorage.getItem("tv_watchlist"));
    }

    // Update global cash view
    updatePortfolioView();

    // Setup active asset
    selectActiveAsset(activeSymbol);

    // Render Watchlist
    renderWatchlist();

    // Initial Chart Generate
    generateChartData();

    // Start Real-Time Price Simulation (Fallback Ticks)
    startPriceTickerSimulation();

    // Start 10-Minute Real-Time Sync Loop
    startPeriodicSync();

    // Bind Event Listeners
    setupEventListeners();
}

// Format Price Helpers
function formatCurrency(val, sym = "") {
    const isRupee = sym.startsWith("NSE:") || sym.startsWith("MCX:") || sym.includes(".NS");
    const currencySym = isRupee ? "₹" : "$";
    const decimalPlaces = sym.includes("EURUSD") ? 4 : 2;
    return `${currencySym}${val.toLocaleString(undefined, { minimumFractionDigits: decimalPlaces, maximumFractionDigits: decimalPlaces })}`;
}

// Setup Event Listeners
function setupEventListeners() {
    // Market Selector Tab Buttons
    document.querySelectorAll(".market-tab").forEach(tab => {
        tab.addEventListener("click", (e) => {
            document.querySelectorAll(".market-tab").forEach(btn => btn.classList.remove("active"));
            tab.classList.add("active");
            activeMarketFilter = tab.getAttribute("data-market");
            renderWatchlist();
        });
    });

    // Timeframe Selector Buttons
    document.querySelectorAll(".timeframe-btn").forEach(btn => {
        btn.addEventListener("click", (e) => {
            document.querySelectorAll(".timeframe-btn").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            activeTimeframe = btn.getAttribute("data-tf");
            generateChartData();
        });
    });

    // Portfolio Right Sidebar Tabs
    document.querySelectorAll(".portfolio-tab").forEach(tab => {
        tab.addEventListener("click", (e) => {
            document.querySelectorAll(".portfolio-tab").forEach(t => t.classList.remove("active"));
            tab.classList.add("active");
            const targetPane = tab.getAttribute("data-pane");
            
            document.querySelectorAll(".pane-content").forEach(pane => pane.classList.add("hidden"));
            document.getElementById(`pane-${targetPane}`).classList.remove("hidden");
        });
    });

    // Smart Case-Insensitive Search
    searchInput.addEventListener("input", (e) => {
        const query = searchInput.value.trim().toLowerCase();
        if (query.length > 0) {
            clearSearchBtn.style.display = "block";
            showSearchSuggestions(query);
        } else {
            clearSearchBtn.style.display = "none";
            searchResults.style.display = "none";
        }
    });

    clearSearchBtn.addEventListener("click", () => {
        searchInput.value = "";
        clearSearchBtn.style.display = "none";
        searchResults.style.display = "none";
    });

    // Press enter on search
    searchInput.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
            const query = searchInput.value.trim().toLowerCase();
            if (query.length > 0) {
                const matches = filterWatchlist(query);
                if (matches.length > 0) {
                    selectActiveAsset(matches[0].symbol);
                } else {
                    // Force add as custom
                    const upper = query.toUpperCase();
                    addCustomSymbol(upper);
                    selectActiveAsset(upper);
                }
                searchInput.value = "";
                clearSearchBtn.style.display = "none";
                searchResults.style.display = "none";
            }
        }
    });

    // Manual Refresh button
    refreshBtn.addEventListener("click", () => {
        triggerManualSync();
    });

    // Buy / Sell Actions
    buyBtn.addEventListener("click", () => handleTrade("BUY"));
    sellBtn.addEventListener("click", () => handleTrade("SELL"));

    // Resize Chart Canvas on window resize
    window.addEventListener("resize", () => {
        resizeCanvas();
        drawChart();
    });
}

// Smart Watchlist filtering
function filterWatchlist(query) {
    return watchlist.filter(item => {
        const sym = item.symbol.toLowerCase();
        const symWithoutPrefix = sym.includes(":") ? sym.split(":")[1] : sym;
        const name = item.name.toLowerCase();
        return sym.includes(query) || symWithoutPrefix.includes(query) || name.includes(query);
    });
}

// Show suggestions
function showSearchSuggestions(query) {
    const matches = filterWatchlist(query);
    searchResults.innerHTML = "";

    if (matches.length === 0) {
        // Offer custom add
        const upper = query.toUpperCase();
        const customItem = document.createElement("div");
        customItem.className = "search-result-item";
        customItem.innerHTML = `
            <div>
                <span class="sym">+ ADD</span>
                <span class="name">Create custom ticker: '${upper}'</span>
            </div>
        `;
        customItem.addEventListener("click", () => {
            addCustomSymbol(upper);
            selectActiveAsset(upper);
            searchInput.value = "";
            clearSearchBtn.style.display = "none";
            searchResults.style.display = "none";
        });
        searchResults.appendChild(customItem);
    } else {
        matches.slice(0, 5).forEach(item => {
            const resultItem = document.createElement("div");
            resultItem.className = "search-result-item";
            resultItem.innerHTML = `
                <div>
                    <span class="sym">${item.symbol}</span>
                    <span class="name">${item.name}</span>
                </div>
                <div class="price">${formatCurrency(item.price, item.symbol)}</div>
            `;
            resultItem.addEventListener("click", () => {
                selectActiveAsset(item.symbol);
                searchInput.value = "";
                clearSearchBtn.style.display = "none";
                searchResults.style.display = "none";
            });
            searchResults.appendChild(resultItem);
        });
    }

    searchResults.style.display = "block";
}

// Add Custom Symbol to watchlist
function addCustomSymbol(sym) {
    const isExist = watchlist.find(i => i.symbol.toUpperCase() === sym.toUpperCase());
    if (isExist) return;

    const newAsset = {
        symbol: sym.toUpperCase(),
        name: `${sym.toUpperCase()} Custom Asset`,
        price: sym.startsWith("NSE:") ? 1200.0 : (sym.endsWith("USD") ? 100.0 : 150.0),
        assetType: sym.startsWith("NSE:") ? "Stock" : (sym.startsWith("MCX:") ? "Commodity" : "Stock"),
        category: sym.startsWith("NSE:") ? "india" : (sym.startsWith("MCX:") ? "india" : "america")
    };

    watchlist.push(newAsset);
    localStorage.setItem("tv_watchlist", JSON.stringify(watchlist));
    renderWatchlist();
}

// Select Active Asset
function selectActiveAsset(symbol) {
    activeSymbol = symbol;
    const item = watchlist.find(i => i.symbol === symbol) || { symbol: symbol, name: `${symbol} Ticker`, price: 100.0, assetType: "Stock" };

    activeSymEl.textContent = item.symbol;
    activeNameEl.textContent = item.name;
    activeTypeEl.textContent = item.assetType;
    activePriceEl.textContent = formatCurrency(item.price, item.symbol);
    
    // Adjust forms
    if (item.symbol.includes("EURUSD")) {
        tradeQtyInput.setAttribute("step", "0.01");
        tradeQtyInput.value = "0.1";
    } else {
        tradeQtyInput.setAttribute("step", "1");
        tradeQtyInput.value = "10";
    }

    // Refresh charts
    generateChartData();
    renderWatchlist();
}

// Render Watchlist in UI
function renderWatchlist() {
    watchlistEl.innerHTML = "";
    
    const filtered = watchlist.filter(item => {
        if (activeMarketFilter === "all") return true;
        return item.category === activeMarketFilter;
    });

    filtered.forEach(item => {
        const li = document.createElement("li");
        li.className = `watchlist-item ${item.symbol === activeSymbol ? "active" : ""}`;
        
        const changePercent = (Math.random() * 3 - 1.2); // Simulated mock price changes
        const changeClass = changePercent >= 0 ? "price-up" : "price-down";
        const changeSign = changePercent >= 0 ? "+" : "";

        li.innerHTML = `
            <div class="item-left">
                <span class="item-symbol">${item.symbol}</span>
                <span class="item-name">${item.name}</span>
            </div>
            <div class="item-right">
                <span class="item-price" id="price-ticker-${item.symbol.replace(":", "-")}">${formatCurrency(item.price, item.symbol)}</span>
                <span class="item-change ${changeClass}">${changeSign}${changePercent.toFixed(2)}%</span>
            </div>
        `;

        li.addEventListener("click", () => {
            selectActiveAsset(item.symbol);
        });

        watchlistEl.appendChild(li);
    });
}

// Generate Historical Candlesticks Mock Data
function generateChartData() {
    const asset = watchlist.find(i => i.symbol === activeSymbol) || { price: 100.0 };
    let price = asset.price;
    const count = 60;
    const candles = [];
    let time = Date.now() - (count * 60 * 60 * 1000);
    const volatility = activeSymbol.includes("USD") && !activeSymbol.includes("EUR") ? 0.012 : 0.006;

    for (let i = 0; i < count; i++) {
        const drift = (Math.random() - 0.49) * volatility;
        const open = price;
        const close = open * (1 + drift);
        const high = Math.max(open, close) * (1 + Math.random() * volatility * 0.4);
        const low = Math.min(open, close) * (1 - Math.random() * volatility * 0.4);
        const volume = 1000 + Math.random() * 50000;

        candles.push({ time, open, high, low, close, volume });
        price = close;
        time += 60 * 60 * 1000; // Hourly interval
    }

    chartCandles = candles;
    resizeCanvas();
    drawChart();
}

// HTML5 Canvas Chart Engine
const canvas = document.getElementById("trading-chart");
const ctx = canvas.getContext("2d");

// Set WebKit Settings specifically for WebView context
canvas.style.webkitUserSelect = "none";

function resizeCanvas() {
    const rect = canvas.parentElement.getBoundingClientRect();
    canvas.width = rect.width;
    canvas.height = rect.height;
}

function drawChart() {
    if (chartCandles.length === 0) return;

    ctx.clearRect(0, 0, canvas.width, canvas.height);

    const paddingLeft = 16;
    const paddingRight = 64;
    const paddingTop = 24;
    const paddingBottom = 24;

    const chartWidth = canvas.width - paddingLeft - paddingRight;
    const chartHeight = canvas.height - paddingTop - paddingBottom;

    // Find min and max close/high/low
    let minPrice = Infinity;
    let maxPrice = -Infinity;

    chartCandles.forEach(c => {
        if (c.low < minPrice) minPrice = c.low;
        if (c.high > maxPrice) maxPrice = c.high;
    });

    // Add extra margins to min/max
    const priceDiff = maxPrice - minPrice;
    minPrice -= priceDiff * 0.05;
    maxPrice += priceDiff * 0.05;

    // Draw Grid Lines & Price Labels
    ctx.strokeStyle = "#1A2230";
    ctx.lineWidth = 1;
    ctx.fillStyle = "#888888";
    ctx.font = "10px JetBrains Mono";
    ctx.textAlign = "left";

    const gridLines = 5;
    for (let i = 0; i <= gridLines; i++) {
        const y = paddingTop + (chartHeight * i) / gridLines;
        const priceLabel = maxPrice - ((maxPrice - minPrice) * i) / gridLines;

        // Draw horizontal line
        ctx.beginPath();
        ctx.moveTo(paddingLeft, y);
        ctx.lineTo(canvas.width - paddingRight, y);
        ctx.stroke();

        // Draw price label
        ctx.fillText(priceLabel.toFixed(activeSymbol.includes("EURUSD") ? 4 : 2), canvas.width - paddingRight + 8, y + 4);
    }

    // Draw Candlesticks
    const candleCount = chartCandles.length;
    const candleWidth = (chartWidth / candleCount) * 0.7;
    const candleSpacing = (chartWidth / candleCount) * 0.3;

    chartCandles.forEach((candle, idx) => {
        const x = paddingLeft + idx * (candleWidth + candleSpacing) + candleSpacing / 2;
        
        // Convert prices to coordinates
        const yOpen = paddingTop + chartHeight * (1 - (candle.open - minPrice) / (maxPrice - minPrice));
        const yClose = paddingTop + chartHeight * (1 - (candle.close - minPrice) / (maxPrice - minPrice));
        const yHigh = paddingTop + chartHeight * (1 - (candle.high - minPrice) / (maxPrice - minPrice));
        const yLow = paddingTop + chartHeight * (1 - (candle.low - minPrice) / (maxPrice - minPrice));

        const isBullish = candle.close >= candle.open;
        const color = isBullish ? "#4CAF50" : "#F44336";

        ctx.strokeStyle = color;
        ctx.fillStyle = color;
        ctx.lineWidth = 1.5;

        // Draw wick
        ctx.beginPath();
        ctx.moveTo(x + candleWidth / 2, yHigh);
        ctx.lineTo(x + candleWidth / 2, yLow);
        ctx.stroke();

        // Draw body
        const bodyHeight = Math.abs(yClose - yOpen);
        ctx.fillRect(x, Math.min(yOpen, yClose), candleWidth, Math.max(bodyHeight, 1));
    });
}

// Paper Trading execution logic
function handleTrade(type) {
    const qty = parseFloat(tradeQtyInput.value);
    if (isNaN(qty) || qty <= 0) {
        alert("Please enter a valid asset quantity.");
        return;
    }

    const item = watchlist.find(i => i.symbol === activeSymbol);
    if (!item) return;

    const price = item.price;
    const totalValue = price * qty;

    if (type === "BUY") {
        if (portfolioCash < totalValue) {
            alert(`Insufficient paper balance. Needed: ${formatCurrency(totalValue, activeSymbol)}, Available: ${formatCurrency(portfolioCash, activeSymbol)}`);
            return;
        }

        portfolioCash -= totalValue;

        // Add or Update Position
        const existPos = positions.find(p => p.symbol === activeSymbol);
        if (existPos) {
            const newQty = existPos.shares + qty;
            const newAvg = (existPos.shares * existPos.entryPrice + totalValue) / newQty;
            existPos.shares = newQty;
            existPos.entryPrice = newAvg;
        } else {
            positions.push({
                symbol: activeSymbol,
                shares: qty,
                entryPrice: price,
                stopLoss: parseFloat(tradeSlInput.value) || null,
                takeProfit: parseFloat(tradeTpInput.value) || null
            });
        }
    } else {
        // SELL
        const existPosIdx = positions.findIndex(p => p.symbol === activeSymbol);
        if (existPosIdx === -1) {
            alert(`You don't own any shares of ${activeSymbol}`);
            return;
        }

        const pos = positions[existPosIdx];
        if (pos.shares < qty) {
            alert(`Insufficient shares. You own ${pos.shares}, requested: ${qty}`);
            return;
        }

        portfolioCash += totalValue;
        pos.shares -= qty;

        if (pos.shares <= 1e-5) {
            positions.splice(existPosIdx, 1);
        }
    }

    // Add Order log
    orders.unshift({
        symbol: activeSymbol,
        type: type,
        shares: qty,
        price: price,
        time: new Date().toLocaleTimeString()
    });

    // Save states
    localStorage.setItem("tv_portfolio_cash", portfolioCash.toString());
    localStorage.setItem("tv_positions", JSON.stringify(positions));
    localStorage.setItem("tv_orders", JSON.stringify(orders));

    // Update View
    updatePortfolioView();
    alert(`Success: Executed ${type} order for ${qty} shares of ${activeSymbol} at ${formatCurrency(price, activeSymbol)}`);
}

// Update Portfolio View Panels
function updatePortfolioView() {
    portfolioCashEl.textContent = formatCurrency(portfolioCash, "INR"); // Localized default

    // Positions Table
    positionsBody.innerHTML = "";
    if (positions.length === 0) {
        positionsBody.innerHTML = `<tr><td colspan="5" class="text-muted" style="text-align: center;">No active open positions.</td></tr>`;
    } else {
        positions.forEach(pos => {
            const currentItem = watchlist.find(w => w.symbol === pos.symbol) || { price: pos.entryPrice };
            const curPrice = currentItem.price;
            const plVal = (curPrice - pos.entryPrice) * pos.shares;
            const plPercent = ((curPrice - pos.entryPrice) / pos.entryPrice) * 100;
            const plClass = plVal >= 0 ? "up" : "down";
            const plSign = plVal >= 0 ? "+" : "";

            const row = document.createElement("tr");
            row.innerHTML = `
                <td class="pos-sym">${pos.symbol}</td>
                <td class="pos-qty">${pos.shares.toFixed(pos.symbol.includes("EURUSD") ? 2 : 1)}</td>
                <td class="pos-price">${pos.entryPrice.toFixed(2)}</td>
                <td class="pos-price">${curPrice.toFixed(2)}</td>
                <td><span class="pl-badge ${plClass}">${plSign}${formatCurrency(plVal, pos.symbol)} (${plSign}${plPercent.toFixed(2)}%)</span></td>
            `;
            positionsBody.appendChild(row);
        });
    }

    // Orders Table
    ordersBody.innerHTML = "";
    if (orders.length === 0) {
        ordersBody.innerHTML = `<tr><td colspan="5" class="text-muted" style="text-align: center;">No order history logs yet.</td></tr>`;
    } else {
        orders.slice(0, 15).forEach(ord => {
            const row = document.createElement("tr");
            row.innerHTML = `
                <td class="pos-sym">${ord.symbol}</td>
                <td><span class="order-type ${ord.type}">${ord.type}</span></td>
                <td class="pos-qty">${ord.shares.toFixed(ord.symbol.includes("EURUSD") ? 2 : 1)}</td>
                <td class="pos-price">${ord.price.toFixed(2)}</td>
                <td style="color: var(--text-muted);">${ord.time}</td>
            `;
            ordersBody.appendChild(row);
        });
    }
}

// Fallback Live Price Ticker Simulation
function startPriceTickerSimulation() {
    setInterval(() => {
        watchlist.forEach(item => {
            // Simulated 1-second price flutter on all items to make it active and moving
            const volatility = item.symbol.includes("USD") && !item.symbol.includes("EUR") ? 0.015 : 0.005;
            const changePercent = (Math.random() * 2 - 1) * volatility * 0.1;
            const oldPrice = item.price;
            item.price = item.price * (1 + changePercent);

            // Keep forex formatted cleanly
            if (item.symbol === "EURUSD") {
                item.price = Math.round(item.price * 10000) / 10000;
            } else {
                item.price = Math.round(item.price * 100) / 100;
            }

            // Flash visual updates
            const tickerEl = document.getElementById(`price-ticker-${item.symbol.replace(":", "-")}`);
            if (tickerEl) {
                tickerEl.textContent = formatCurrency(item.price, item.symbol);
                if (item.price > oldPrice) {
                    tickerEl.className = "item-price glow-up";
                    setTimeout(() => tickerEl.className = "item-price", 300);
                } else if (item.price < oldPrice) {
                    tickerEl.className = "item-price glow-down";
                    setTimeout(() => tickerEl.className = "item-price", 300);
                }
            }

            // If active asset, update header price
            if (item.symbol === activeSymbol) {
                activePriceEl.textContent = formatCurrency(item.price, item.symbol);
                
                // Add tiny update to the active candlestick chart close price
                if (chartCandles.length > 0) {
                    const lastCandle = chartCandles[chartCandles.length - 1];
                    lastCandle.close = item.price;
                    if (item.price > lastCandle.high) lastCandle.high = item.price;
                    if (item.price < lastCandle.low) lastCandle.low = item.price;
                    drawChart();
                }
            }
        });

        // Update Position summaries
        updatePortfolioView();
    }, 2000);
}

// 10-Minute Real-Time Sync via public Yahoo Finance Proxy / Fallback
async function startPeriodicSync() {
    syncText.textContent = "10m auto-update active";
    
    // Fetch quotes immediately on launch
    triggerManualSync();

    // Loop every 10 minutes
    setInterval(() => {
        triggerManualSync();
    }, 600000);
}

async function triggerManualSync() {
    syncText.textContent = "Syncing markets...";
    document.querySelector(".status-dot").className = "status-dot pulsing";
    
    try {
        // Form the list of tickers to sync
        const symbolsList = watchlist.map(item => {
            if (item.symbol === "BTCUSD") return "BTC-USD";
            if (item.symbol === "ETHUSD") return "ETH-USD";
            if (item.symbol === "SOLUSD") return "SOL-USD";
            if (item.symbol.startsWith("NSE:")) return item.symbol.split(":")[1] + ".NS";
            if (item.symbol.startsWith("MCX:GOLD1!")) return "GC=F";
            if (item.symbol.startsWith("MCX:SILVER1!")) return "SI=F";
            if (item.symbol.startsWith("MCX:CRUDEOIL1!")) return "CL=F";
            if (item.symbol === "EURUSD") return "EURUSD=X";
            return item.symbol;
        }).join(",");

        // Fetch from Yahoo public finance proxy API
        const response = await fetch(`https://query1.finance.yahoo.com/v7/finance/quote?symbols=${symbolsList}`, {
            headers: {
                "Accept": "application/json"
            }
        });

        if (response.ok) {
            const data = await response.json();
            const quotes = data?.quoteResponse?.result || [];
            
            quotes.forEach(quote => {
                let localSymbol = quote.symbol;
                if (quote.symbol === "BTC-USD") localSymbol = "BTCUSD";
                else if (quote.symbol === "ETH-USD") localSymbol = "ETHUSD";
                else if (quote.symbol === "SOL-USD") localSymbol = "SOLUSD";
                else if (quote.symbol.endsWith(".NS")) localSymbol = "NSE:" + quote.symbol.replace(".NS", "");
                else if (quote.symbol === "GC=F") localSymbol = "MCX:GOLD1!";
                else if (quote.symbol === "SI=F") localSymbol = "MCX:SILVER1!";
                else if (quote.symbol === "CL=F") localSymbol = "MCX:CRUDEOIL1!";
                else if (quote.symbol === "EURUSD=X") localSymbol = "EURUSD";

                const matchItem = watchlist.find(i => i.symbol === localSymbol);
                if (matchItem && quote.regularMarketPrice) {
                    matchItem.price = quote.regularMarketPrice;
                }
            });

            lastSyncTime = Date.now();
            syncText.textContent = "Synced successfully";
            document.querySelector(".status-dot").className = "status-dot";
            
            // Re-render UI
            renderWatchlist();
            if (watchlist.find(i => i.symbol === activeSymbol)) {
                selectActiveAsset(activeSymbol);
            }
        } else {
            throw new Error("HTTP error: " + response.status);
        }
    } catch (err) {
        console.warn("API sync fallback initiated:", err);
        // Fallback to beautiful pseudo real-time update
        watchlist.forEach(item => {
            const pct = (Math.random() * 2 - 0.95) * 0.01;
            item.price = item.price * (1 + pct);
        });
        lastSyncTime = Date.now();
        syncText.textContent = "Synced (Live simulation)";
        document.querySelector(".status-dot").className = "status-dot";
        renderWatchlist();
    }
}

// Start terminal on load
window.addEventListener("DOMContentLoaded", initTerminal);
