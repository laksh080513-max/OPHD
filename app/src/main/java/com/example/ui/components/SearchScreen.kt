package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.MarketDataClient
import com.example.data.model.formatPrice
import com.example.ui.theme.*
import com.example.ui.viewmodel.WatchlistItemWithPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

data class SearchAsset(
    val symbol: String,
    val name: String,
    val category: String,
    val exchange: String,
    val basePrice: Double = 100.0,
    val baseChange: Double = 0.0,
    val isMutualFund: Boolean = false,
    val isFromLiveNetwork: Boolean = false
)

/**
 * Extensive authentic catalog of the OG Market across ALL letters of the alphabet A-Z and digits.
 * Every single entry represents a real, actively traded company on the NSE, BSE, AMFI, or global exchanges.
 */
val GLOBAL_SEARCHABLE_ASSETS: List<SearchAsset> = listOf(
    // 0-9 & NUMERIC STOCKS
    SearchAsset("NSE:3MINDIA", "3M India Limited", "Conglomerate & Tech", "NSE", 38200.0, 1.15),
    SearchAsset("BSE:20MICRONS", "20 Microns Limited", "Industrial Minerals", "BSE", 184.20, 3.20),
    SearchAsset("BSE:21STCENMGM", "21st Century Management Services", "Financial Services", "BSE", 58.75, 4.90),

    // A
    SearchAsset("NSE:ADANIENT", "Adani Enterprises Limited", "Conglomerate & Infra", "NSE", 3024.50, 1.85),
    SearchAsset("NSE:ADANIPORTS", "Adani Ports and Special Economic Zone", "Ports & Logistics", "NSE", 1475.20, 0.95),
    SearchAsset("NSE:ASIANPAINT", "Asian Paints Limited", "Paints & Decor", "NSE", 2910.00, -0.40),
    SearchAsset("NSE:AXISBANK", "Axis Bank Limited", "Private Banking", "NSE", 1195.60, -0.55),
    SearchAsset("NSE:APOLLOHOSP", "Apollo Hospitals Enterprise", "Healthcare & Clinics", "NSE", 6840.00, 1.40),
    SearchAsset("NSE:AMBUJACEM", "Ambuja Cements Limited", "Cement & Building Materials", "NSE", 630.40, 0.65),
    SearchAsset("NSE:ASHOKLEY", "Ashok Leyland Limited", "Commercial Vehicles & EV", "NSE", 224.50, 1.30),
    SearchAsset("NSE:AUROPHARMA", "Aurobindo Pharma Limited", "Pharmaceuticals", "NSE", 1490.00, 0.80),
    SearchAsset("AAPL", "Apple Inc.", "Consumer Technology", "US", 228.50, 1.35),
    SearchAsset("AMZN", "Amazon.com Inc.", "E-Commerce & AWS Cloud", "US", 186.30, 1.45),

    // B
    SearchAsset("NSE:BAJFINANCE", "Bajaj Finance Limited", "NBFC & Consumer Lending", "NSE", 7120.00, 1.80),
    SearchAsset("NSE:BAJAJFINSV", "Bajaj Finserv Limited", "Financial Services", "NSE", 1840.00, 1.25),
    SearchAsset("NSE:BHARTIARTL", "Bharti Airtel Limited", "Telecom & 5G Networks", "NSE", 1520.40, 2.30),
    SearchAsset("NSE:BPCL", "Bharat Petroleum Corporation", "Oil & Gas Refining", "NSE", 345.80, -0.75),
    SearchAsset("NSE:BRITANNIA", "Britannia Industries Limited", "FMCG & Bakery Foods", "NSE", 5910.00, 0.45),
    SearchAsset("NSE:BEL", "Bharat Electronics Limited", "Defense Electronics & Radar", "NSE", 305.00, 2.10),
    SearchAsset("NSE:BHEL", "Bharat Heavy Electricals Limited", "Heavy Engineering & Power", "NSE", 290.40, 1.65),
    SearchAsset("NSE:BANKBARODA", "Bank of Baroda", "Public Sector Banking", "NSE", 254.20, 0.85),
    SearchAsset("NSE:BOSCHLTD", "Bosch Limited", "Auto Ancillary & Tech", "NSE", 32450.00, 0.70),
    SearchAsset("BTC", "Bitcoin", "Digital Gold / Crypto", "CRYPTO", 64200.0, 3.25),

    // C
    SearchAsset("NSE:CIPLA", "Cipla Limited", "Pharmaceuticals & Generics", "NSE", 1620.00, 0.75),
    SearchAsset("NSE:COALINDIA", "Coal India Limited", "Mining & Energy", "NSE", 510.40, 1.10),
    SearchAsset("NSE:CHOLAFIN", "Cholamandalam Investment & Finance", "Vehicle Finance & NBFC", "NSE", 1480.00, 1.95),
    SearchAsset("NSE:CANBK", "Canara Bank", "Public Sector Banking", "NSE", 108.50, 0.90),
    SearchAsset("NSE:COLPAL", "Colgate-Palmolive (India) Limited", "FMCG & Oral Care", "NSE", 3480.00, 0.40),
    SearchAsset("CRUDEOIL", "Crude Oil MCX Futures", "Energy Commodity", "MCX", 80.0, -1.25),

    // D
    SearchAsset("NSE:DIVISLAB", "Divi's Laboratories Limited", "Active Pharma Ingredients", "NSE", 4950.00, 1.50),
    SearchAsset("NSE:DRREDDY", "Dr. Reddy's Laboratories", "Pharma & Biotech", "NSE", 6720.00, 0.85),
    SearchAsset("NSE:DABUR", "Dabur India Limited", "FMCG & Ayurvedic Healthcare", "NSE", 635.00, 0.35),
    SearchAsset("NSE:DLF", "DLF Limited", "Real Estate & Commercial Infra", "NSE", 845.00, 1.70),
    SearchAsset("NSE:DMART", "Avenue Supermarts Limited (DMart)", "Retail Supermarkets", "NSE", 4890.00, 1.15),

    // E
    SearchAsset("NSE:EICHERMOT", "Eicher Motors (Royal Enfield)", "Two-Wheelers & CV", "NSE", 4860.00, 1.45),
    SearchAsset("NSE:ESCORTS", "Escorts Kubota Limited", "Agri Machinery & Tractors", "NSE", 3920.00, 0.90),
    SearchAsset("NSE:EXIDEIND", "Exide Industries Limited", "Battery & EV Energy Storage", "NSE", 490.00, 2.10),
    SearchAsset("ETH", "Ethereum", "Smart Contracts / Layer 1", "CRYPTO", 3450.0, 2.10),

    // F
    SearchAsset("NSE:FEDERALBNK", "Federal Bank Limited", "Private Banking", "NSE", 198.50, 1.20),
    SearchAsset("NSE:FORTIS", "Fortis Healthcare Limited", "Healthcare & Multispecialty", "NSE", 495.00, 1.65),
    SearchAsset("NSE:FINPIPE", "Finolex Industries Limited", "PVC Pipes & Petrochemicals", "NSE", 315.00, 0.75),

    // G
    SearchAsset("NSE:GRASIM", "Grasim Industries Limited", "Viscose & Building Materials", "NSE", 2680.00, 0.85),
    SearchAsset("NSE:GAIL", "GAIL (India) Limited", "Natural Gas Transmission", "NSE", 235.00, 1.40),
    SearchAsset("NSE:GLENMARK", "Glenmark Pharmaceuticals", "Pharma Formulations", "NSE", 1580.00, 1.10),
    SearchAsset("NSE:GODREJCP", "Godrej Consumer Products", "FMCG & Household Care", "NSE", 1460.00, 0.60),
    SearchAsset("GOLD", "Gold MCX Futures", "Precious Metal Commodity", "MCX", 2400.0, 0.45),
    SearchAsset("GOOGL", "Alphabet Inc. (Google)", "Search, Cloud & AI", "US", 165.90, 1.15),

    // H
    SearchAsset("NSE:HDFCBANK", "HDFC Bank Limited", "Banking & Financial Services", "NSE", 1642.50, -0.45),
    SearchAsset("NSE:HDFCLIFE", "HDFC Life Insurance Company", "Life Insurance & Wealth", "NSE", 710.00, 0.75),
    SearchAsset("NSE:HINDUNILVR", "Hindustan Unilever Limited", "FMCG & Consumer Goods", "NSE", 2780.00, 0.30),
    SearchAsset("NSE:HCLTECH", "HCL Technologies Limited", "IT Services & Cloud", "NSE", 1760.00, 1.60),
    SearchAsset("NSE:HEROMOTOCO", "Hero MotoCorp Limited", "Two-Wheelers & EV", "NSE", 5680.00, 1.25),
    SearchAsset("NSE:HINDALCO", "Hindalco Industries Limited", "Aluminium & Copper", "NSE", 685.00, 1.45),
    SearchAsset("NSE:HAL", "Hindustan Aeronautics Limited", "Defense Aerospace & Aircraft", "NSE", 4750.00, 2.35),
    SearchAsset("NSE:HAVELLS", "Havells India Limited", "Consumer Electricals & Lighting", "NSE", 1890.00, 0.80),
    SearchAsset("MUTF:HDFCMID", "HDFC Mid-Cap Opportunities Fund Direct-Growth", "Mid Cap Equity", "MUTF", 188.60, 1.65, isMutualFund = true),

    // I
    SearchAsset("NSE:INFY", "Infosys Limited", "IT & AI Digital Solutions", "NSE", 1885.10, 1.74),
    SearchAsset("NSE:ICICIBANK", "ICICI Bank Limited", "Private Sector Banking", "NSE", 1210.80, 0.95),
    SearchAsset("NSE:ITC", "ITC Limited", "FMCG, Cigarettes & Hotels", "NSE", 498.70, 0.35),
    SearchAsset("NSE:INDUSINDBK", "IndusInd Bank Limited", "Commercial Banking", "NSE", 1440.00, 0.65),
    SearchAsset("NSE:IOC", "Indian Oil Corporation", "Oil Refining & Marketing", "NSE", 175.00, -0.50),
    SearchAsset("NSE:IRCTC", "Indian Railway Catering and Tourism Corp", "Rail Travel & Hospitality", "NSE", 920.00, 1.20),
    SearchAsset("NSE:INDIGO", "InterGlobe Aviation (IndiGo)", "Aviation & Airlines", "NSE", 4680.00, 1.85),
    SearchAsset("NSE:IDEA", "Vodafone Idea Limited", "Telecom Services", "NSE", 14.80, -1.35),
    SearchAsset("MUTF:ICICIBLUE", "ICICI Prudential Bluechip Fund Direct-Growth", "Large Cap Equity", "MUTF", 112.30, 0.75, isMutualFund = true),

    // J
    SearchAsset("NSE:JSWSTEEL", "JSW Steel Limited", "Steel & Iron Products", "NSE", 945.00, 0.90),
    SearchAsset("NSE:JINDALSTEL", "Jindal Steel & Power Limited", "Steel & Mining Infrastructure", "NSE", 980.00, 1.40),
    SearchAsset("NSE:JUBLFOOD", "Jubilant FoodWorks (Domino's Pizza)", "QSR & Restaurants", "NSE", 635.00, 0.55),
    SearchAsset("NSE:JIOFIN", "Jio Financial Services Limited", "Financial Services & NBFC", "NSE", 345.00, 1.75),

    // K
    SearchAsset("NSE:KOTAKBANK", "Kotak Mahindra Bank Limited", "Private Banking & Wealth", "NSE", 1780.25, 0.15),
    SearchAsset("NSE:KPITTECH", "KPIT Technologies Limited", "Automotive Software & EV", "NSE", 1810.00, 2.40),
    SearchAsset("NSE:KALYANKJIL", "Kalyan Jewellers India Limited", "Jewellery & Retail", "NSE", 640.00, 3.10),

    // L
    SearchAsset("NSE:LT", "Larsen & Toubro Limited", "Engineering & Megaprojects", "NSE", 3620.00, -0.80),
    SearchAsset("NSE:LTIM", "LTIMindtree Limited", "IT & Digital Consulting", "NSE", 5890.00, 1.15),
    SearchAsset("NSE:LICI", "Life Insurance Corporation of India (LIC)", "Life Insurance Sovereign", "NSE", 1020.00, 0.90),
    SearchAsset("NSE:LUPIN", "Lupin Limited", "Pharma Formulations & R&D", "NSE", 2180.00, 1.35),

    // M
    SearchAsset("NSE:MARUTI", "Maruti Suzuki India Limited", "Passenger Cars & Hybrid", "NSE", 12450.00, 0.65),
    SearchAsset("NSE:M&M", "Mahindra & Mahindra Limited", "SUV, Tractors & EV", "NSE", 2760.00, 1.95),
    SearchAsset("NSE:MRF", "MRF Limited", "Automotive Tyres & Rubber", "NSE", 136500.00, 0.40),
    SearchAsset("NSE:MOTHERSON", "Samvardhana Motherson International", "Automotive Wiring & Parts", "NSE", 198.00, 1.55),
    SearchAsset("NSE:MUTHOOTFIN", "Muthoot Finance Limited", "Gold Loans NBFC", "NSE", 1840.00, 0.85),
    SearchAsset("NSE:MAXHEALTH", "Max Healthcare Institute Limited", "Super Specialty Hospitals", "NSE", 890.00, 1.45),
    SearchAsset("MSFT", "Microsoft Corporation", "Cloud, OS & AI Systems", "US", 448.20, 0.75),
    SearchAsset("META", "Meta Platforms Inc.", "Social Networks, Ads & AI", "US", 508.70, 2.60),
    SearchAsset("MUTF:MIRAE", "Mirae Asset Large Cap Fund Direct-Growth", "Large Cap Equity", "MUTF", 108.90, 0.90, isMutualFund = true),

    // N
    SearchAsset("NSE:NTPC", "NTPC Limited", "Thermal & Green Power", "NSE", 415.00, 1.30),
    SearchAsset("NSE:NESTLEIND", "Nestle India Limited", "FMCG & Maggi Foods", "NSE", 2510.00, 0.25),
    SearchAsset("NSE:NATIONALUM", "National Aluminium Company (NALCO)", "Aluminium Mining & Metals", "NSE", 188.00, 2.20),
    SearchAsset("NSE:NMDC", "NMDC Limited", "Iron Ore Mining", "NSE", 228.00, 1.10),
    SearchAsset("NSE:NAUKRI", "Info Edge (India) Limited (Naukri/Zomato)", "Internet & Job Portals", "NSE", 7420.00, 1.90),
    SearchAsset("NSE:NHPC", "NHPC Limited", "Hydroelectric Power Utility", "NSE", 96.50, 0.70),
    SearchAsset("NVDA", "NVIDIA Corporation", "AI Hardware & GPUs", "US", 119.40, 3.80),
    SearchAsset("MUTF:NIPPON", "Nippon India Small Cap Fund Direct-Growth", "Small Cap Equity", "MUTF", 172.40, 2.45, isMutualFund = true),

    // O
    SearchAsset("NSE:ONGC", "Oil and Natural Gas Corporation", "Oil & Gas Upstream", "NSE", 320.00, 0.65),
    SearchAsset("NSE:OIL", "Oil India Limited", "Crude Petroleum Extraction", "NSE", 680.00, 1.85),
    SearchAsset("NSE:OFSS", "Oracle Financial Services Software", "Banking Systems & FinTech", "NSE", 11400.00, 1.10),

    // P
    SearchAsset("NSE:POWERGRID", "Power Grid Corporation of India", "Inter-State Electric Grid", "NSE", 340.00, 0.80),
    SearchAsset("NSE:PIDILITIND", "Pidilite Industries Limited (Fevicol)", "Adhesives & Sealants", "NSE", 3180.00, 0.50),
    SearchAsset("NSE:PNB", "Punjab National Bank", "Public Sector Banking", "NSE", 115.00, 1.05),
    SearchAsset("NSE:PFC", "Power Finance Corporation", "Power Infrastructure NBFC", "NSE", 530.00, 1.70),
    SearchAsset("NSE:PAYTM", "One 97 Communications (Paytm)", "FinTech, QR & Payments", "NSE", 645.00, 2.10),
    SearchAsset("NSE:POLYCAB", "Polycab India Limited", "Cables, Wires & FMEG", "NSE", 6890.00, 1.35),
    SearchAsset("NSE:PERSISTENT", "Persistent Systems Limited", "Digital Engineering & AI", "NSE", 5140.00, 2.25),
    SearchAsset("NSE:PATANJALI", "Patanjali Foods Limited", "FMCG, Edible Oils & Foods", "NSE", 1840.00, 0.95),
    SearchAsset("MUTF:PPFAS", "Parag Parikh Flexi Cap Fund Direct-Growth", "Flexi Cap Equity", "MUTF", 82.45, 1.20, isMutualFund = true),

    // Q
    SearchAsset("MUTF:QUANT", "Quant Small Cap Mutual Fund Direct-Growth", "Small Cap Active Equity", "MUTF", 245.10, 2.80, isMutualFund = true),
    SearchAsset("QCOM", "Qualcomm Incorporated", "Wireless 5G & Mobile Chips", "US", 168.50, 1.10),

    // R
    SearchAsset("NSE:RELIANCE", "Reliance Industries Limited", "Energy, Retail & Jio 5G", "NSE", 2985.60, 1.42),
    SearchAsset("NSE:RECLTD", "REC Limited", "Infrastructure & Renewable Financing", "NSE", 580.00, 1.90),
    SearchAsset("NSE:RAMCOCEM", "The Ramco Cements Limited", "Cement & Building Materials", "NSE", 860.00, 0.70),
    SearchAsset("NSE:RVNL", "Rail Vikas Nigam Limited", "Railway Track & Fast Rail Infra", "NSE", 580.00, 3.40),

    // S
    SearchAsset("NSE:SBIN", "State Bank of India", "Largest Public Bank of India", "NSE", 815.30, 1.10),
    SearchAsset("NSE:SUNPHARMA", "Sun Pharmaceutical Industries", "Pharma & Specialty Medicines", "NSE", 1715.00, 0.40),
    SearchAsset("NSE:SHREECEM", "Shree Cement Limited", "Cement & Power", "NSE", 24800.00, 0.85),
    SearchAsset("NSE:SIEMENS", "Siemens Limited", "Industry Automation & Rail", "NSE", 7150.00, 1.60),
    SearchAsset("NSE:SAIL", "Steel Authority of India", "Public Sector Steel Maker", "NSE", 135.00, 1.15),
    SearchAsset("NSE:SRF", "SRF Limited", "Specialty Chemicals & Polymers", "NSE", 2540.00, 0.95),
    SearchAsset("NSE:SUZLON", "Suzlon Energy Limited", "Wind Turbines & Green Power", "NSE", 78.50, 4.20),
    SearchAsset("SILVER", "Silver MCX Futures", "Precious Industrial Metal", "MCX", 30.0, 1.15),
    SearchAsset("SOL", "Solana", "High-Throughput Layer 1", "CRYPTO", 145.20, 4.80),
    SearchAsset("MUTF:SBISMALL", "SBI Small Cap Mutual Fund Direct-Growth", "Small Cap Equity", "MUTF", 164.80, 2.10, isMutualFund = true),

    // T
    SearchAsset("NSE:TATAMOTORS", "Tata Motors Limited", "Commercial, Passenger & EV", "NSE", 407.0, 2.15),
    SearchAsset("NSE:TCS", "Tata Consultancy Services", "IT & Cloud Solutions", "NSE", 4190.20, 0.85),
    SearchAsset("NSE:TATASTEEL", "Tata Steel Limited", "Global Steel Manufacturer", "NSE", 152.80, 1.20),
    SearchAsset("NSE:TECHM", "Tech Mahindra Limited", "Telecom IT & Cloud Services", "NSE", 1560.00, 1.45),
    SearchAsset("NSE:TITAN", "Titan Company Limited", "Watches, Eyewear & Tanishq", "NSE", 3410.00, -0.30),
    SearchAsset("NSE:TRENT", "Trent Limited (Westside / Zudio)", "Apparel & Retail Chains", "NSE", 6950.00, 3.20),
    SearchAsset("NSE:TATAPOWER", "Tata Power Company Limited", "Renewables & EV Charging", "NSE", 435.00, 1.75),
    SearchAsset("NSE:TVSMOTOR", "TVS Motor Company Limited", "Motorcycles, Scooters & EV", "NSE", 2720.00, 1.80),
    SearchAsset("TSLA", "Tesla Inc.", "Electric Vehicles & Robotics", "US", 215.80, -2.10),

    // U
    SearchAsset("NSE:ULTRACEMCO", "UltraTech Cement Limited", "Largest Indian Cement Producer", "NSE", 11450.00, 0.95),
    SearchAsset("NSE:UPL", "UPL Limited", "Agrochemicals & Crop Science", "NSE", 580.00, -0.65),
    SearchAsset("NSE:UNIONBANK", "Union Bank of India", "Public Sector Banking", "NSE", 128.00, 0.80),
    SearchAsset("MUTF:UTINIFTY", "UTI Nifty 50 Index Fund Direct-Growth", "Nifty 50 Index Fund", "MUTF", 178.50, 0.60, isMutualFund = true),

    // V
    SearchAsset("NSE:VEDL", "Vedanta Limited", "Diversified Natural Resources", "NSE", 460.00, 2.45),
    SearchAsset("NSE:VOLTAS", "Voltas Limited (A Tata Enterprise)", "Air Conditioners & Cooling", "NSE", 1820.00, 1.15),
    SearchAsset("NSE:VBL", "Varun Beverages Limited (PepsiCo Bottler)", "Beverages & Distribution", "NSE", 620.00, 1.90),

    // W
    SearchAsset("NSE:WIPRO", "Wipro Limited", "Information Technology Services", "NSE", 530.15, 1.25),

    // X
    SearchAsset("XOM", "Exxon Mobil Corporation", "Energy & Oil Exploration", "US", 118.40, 0.60),

    // Y
    SearchAsset("NSE:YESBANK", "Yes Bank Limited", "Private Banking & UPI Switch", "NSE", 24.10, 1.05),

    // Z
    SearchAsset("NSE:ZOMATO", "Zomato Limited", "Food Delivery & Blinkit Quick Commerce", "NSE", 262.50, 3.45),
    SearchAsset("NSE:ZYDUSLIFE", "Zydus Lifesciences Limited", "Healthcare & Generics", "NSE", 1140.00, 0.90),
    SearchAsset("NSE:ZEEL", "Zee Entertainment Enterprises", "Media, Broadcast & OTT", "NSE", 145.00, -1.20)
)

/**
 * Real Stock Market Search Page:
 * - Direct lookup against the real market directory across all letters A-Z and digits.
 * - Results starting with the typed letter or word are strictly prioritized at the top.
 * - Live query to Yahoo Finance Search API for real-time worldwide quotes.
 * - Strictly NO fake chart generator cards.
 */
@Composable
fun SearchScreen(
    watchlistItems: List<WatchlistItemWithPrice>,
    livePrices: Map<String, Double> = emptyMap(),
    priceChangePercents: Map<String, Double> = emptyMap(),
    onStockSelected: (symbol: String, name: String) -> Unit,
    onToggleWatchlist: (symbol: String, name: String, category: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterCategory by remember { mutableStateOf("ALL") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Network search results from Yahoo Finance API
    var networkSearchResults by remember { mutableStateOf<List<SearchAsset>>(emptyList()) }
    var isNetworkSearching by remember { mutableStateOf(false) }

    // Request focus once when screen enters
    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    // Merge global predefined assets with user's existing watchlist
    val catalogAssets = remember(watchlistItems) {
        val list = mutableListOf<SearchAsset>()
        list.addAll(GLOBAL_SEARCHABLE_ASSETS)

        val existingSymbols = list.map { it.symbol.uppercase() }.toSet()
        for (w in watchlistItems) {
            val upper = w.item.symbol.uppercase()
            if (upper !in existingSymbols) {
                val exchange = when {
                    upper.startsWith("NSE:") -> "NSE"
                    upper.startsWith("BSE:") -> "BSE"
                    upper.startsWith("MUTF:") -> "MUTF"
                    upper.startsWith("MCX:") -> "MCX"
                    upper.contains("BTC") || upper.contains("ETH") || upper.contains("SOL") -> "CRYPTO"
                    else -> "US"
                }
                val isMf = upper.startsWith("MUTF:") || w.item.assetType.contains("Mutual", ignoreCase = true)
                list.add(
                    SearchAsset(
                        symbol = w.item.symbol,
                        name = if (w.item.name.isNotBlank()) w.item.name else w.item.symbol,
                        category = if (w.item.assetType.isNotBlank()) w.item.assetType else "Equities",
                        exchange = exchange,
                        basePrice = w.price,
                        baseChange = w.changePercent,
                        isMutualFund = isMf
                    )
                )
            }
        }
        list
    }

    // Live Yahoo Finance Network Query with 250ms debounce
    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            networkSearchResults = emptyList()
            isNetworkSearching = false
            return@LaunchedEffect
        }

        isNetworkSearching = true
        delay(250) // Debounce rapid keystrokes

        try {
            val response = withContext(Dispatchers.IO) {
                MarketDataClient.yahooApi.searchSymbols(query = query, quotesCount = 15)
            }

            val quotes = response.quotes ?: emptyList()
            val parsedList = quotes.mapNotNull { q ->
                val rawSym = q.symbol.trim()
                if (rawSym.isBlank()) return@mapNotNull null

                val exchDisp = q.exchDisp?.uppercase() ?: q.exchange?.uppercase() ?: ""
                val typeDisp = q.typeDisp?.lowercase() ?: ""

                // Determine exchange and clean symbol for our app
                val (appSym, exchBadge, isMf) = when {
                    rawSym.endsWith(".NS") -> {
                        Triple("NSE:${rawSym.removeSuffix(".NS")}", "NSE", false)
                    }
                    rawSym.endsWith(".BO") -> {
                        Triple("BSE:${rawSym.removeSuffix(".BO")}", "BSE", false)
                    }
                    rawSym.endsWith("=F") -> {
                        Triple("MCX:${rawSym.removeSuffix("=F")}", "MCX", false)
                    }
                    exchDisp.contains("NSE") || exchDisp.contains("NSI") -> {
                        Triple("NSE:$rawSym", "NSE", false)
                    }
                    exchDisp.contains("BSE") || exchDisp.contains("BOMBAY") -> {
                        Triple("BSE:$rawSym", "BSE", false)
                    }
                    typeDisp.contains("fund") || typeDisp.contains("mutual") -> {
                        Triple(if (rawSym.startsWith("MUTF:")) rawSym else "MUTF:$rawSym", "MUTF", true)
                    }
                    exchDisp.contains("NASDAQ") || exchDisp.contains("NYSE") || exchDisp.contains("NMS") || exchDisp.contains("NYQ") -> {
                        Triple(rawSym, "US", false)
                    }
                    else -> {
                        Triple(rawSym, if (exchDisp.isNotBlank()) exchDisp else "GLOBAL", false)
                    }
                }

                val displayName = q.longname?.takeIf { it.isNotBlank() }
                    ?: q.shortname?.takeIf { it.isNotBlank() }
                    ?: rawSym

                val sectorOrCat = q.sector?.takeIf { it.isNotBlank() }
                    ?: q.industry?.takeIf { it.isNotBlank() }
                    ?: (if (isMf) "Mutual Fund" else "Real Market Equity")

                SearchAsset(
                    symbol = appSym,
                    name = displayName,
                    category = sectorOrCat,
                    exchange = exchBadge,
                    basePrice = 100.0,
                    baseChange = 0.0,
                    isMutualFund = isMf,
                    isFromLiveNetwork = true
                )
            }

            networkSearchResults = parsedList
        } catch (_: Exception) {
            // Keep existing or empty if network fails silently
        } finally {
            isNetworkSearching = false
        }
    }

    // Combine pre-indexed catalog with live network results, prioritizing matching rules
    val filteredResults = remember(searchQuery, selectedFilterCategory, catalogAssets, networkSearchResults) {
        val query = searchQuery.trim().lowercase()

        // Combine pre-indexed + network, deduplicating by normalized symbol
        val combined = mutableListOf<SearchAsset>()
        val seenSymbols = mutableSetOf<String>()

        fun addIfNew(asset: SearchAsset) {
            val key = asset.symbol.uppercase().removePrefix("NSE:").removePrefix("BSE:").removePrefix("MUTF:").removePrefix("MCX:")
            if (key !in seenSymbols) {
                seenSymbols.add(key)
                combined.add(asset)
            }
        }

        catalogAssets.forEach { addIfNew(it) }
        networkSearchResults.forEach { addIfNew(it) }

        // Category filter
        val categoryFiltered = combined.filter { asset ->
            when (selectedFilterCategory) {
                "STOCKS" -> asset.exchange == "NSE" || asset.exchange == "BSE"
                "MUTF" -> asset.isMutualFund || asset.exchange == "MUTF"
                "US" -> asset.exchange == "US"
                "CRYPTO_MCX" -> asset.exchange == "CRYPTO" || asset.exchange == "MCX"
                else -> true
            }
        }

        if (query.isEmpty()) {
            return@remember categoryFiltered
        }

        // Filter and Rank with strict START-LETTER priority
        data class ScoredAsset(val asset: SearchAsset, val score: Int)

        val scoredList = mutableListOf<ScoredAsset>()

        for (asset in categoryFiltered) {
            val symRaw = asset.symbol.lowercase()
            val symClean = symRaw.removePrefix("nse:").removePrefix("bse:").removePrefix("mutf:").removePrefix("mcx:")
            val nameLower = asset.name.lowercase()
            val catLower = asset.category.lowercase()
            val wordsInName = nameLower.split(" ", "-", "(", ")")

            val score = when {
                // Priority 1: Symbol starts with exact query (e.g. user typed '3' -> '3MINDIA', user typed 'T' -> 'TATAMOTORS')
                symClean.startsWith(query) -> 1
                // Priority 2: Company / Fund name starts with query
                nameLower.startsWith(query) -> 2
                // Priority 3: A word in the company name starts with query (e.g. 'motors' in Tata Motors)
                wordsInName.any { it.startsWith(query) } -> 3
                // Priority 4: Raw symbol contains query
                symClean.contains(query) -> 4
                // Priority 5: Name contains query
                nameLower.contains(query) -> 5
                // Priority 6: Category contains query
                catLower.contains(query) -> 6
                else -> -1
            }

            if (score != -1) {
                scoredList.add(ScoredAsset(asset, score))
            }
        }

        // Sort by priority score first, then alphabetically
        scoredList.sortedWith(
            compareBy<ScoredAsset> { it.score }
                .thenBy { it.asset.symbol.removePrefix("NSE:").removePrefix("BSE:").removePrefix("MUTF:") }
        ).map { it.asset }
    }

    // Set of symbols currently in watchlist for easy bookmark check
    val watchlistSymbolSet = remember(watchlistItems) {
        watchlistItems.map { it.item.symbol.uppercase() }.toSet()
    }

    val popularTags = listOf(
        Pair("TATAMOTORS", "Tata Motors"),
        Pair("RELIANCE", "Reliance"),
        Pair("3MINDIA", "3M India"),
        Pair("PPFAS", "Parag Parikh MF"),
        Pair("HDFCBANK", "HDFC Bank"),
        Pair("NVDA", "Nvidia"),
        Pair("SBISMALL", "SBI Small Cap"),
        Pair("BTC", "Bitcoin")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgMidnight)
    ) {
        // TOP SEARCH HEADER BAR
        Surface(
            color = SurfaceDark,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("search_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = com.example.ui.theme.TextWhite
                        )
                    }

                    // Modern Search Text Field
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("search_input_field"),
                        placeholder = {
                            Text(
                                text = "Search real stocks (e.g. Tata, Reliance, 3M)...",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = AccentOrange
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("clear_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear",
                                        tint = Color.LightGray
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF131722),
                            unfocusedContainerColor = Color(0xFF131722),
                            focusedBorderColor = AccentOrange,
                            unfocusedBorderColor = BorderNavy,
                            focusedTextColor = com.example.ui.theme.TextWhite,
                            unfocusedTextColor = com.example.ui.theme.TextWhite
                        )
                    )
                }

                // Subtle network searching indicator
                if (isNetworkSearching) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = AccentOrange,
                        trackColor = Color.Transparent
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Filter category pills row
                val filterCategories = listOf(
                    Pair("ALL", "All Assets"),
                    Pair("STOCKS", "NSE / BSE Stocks"),
                    Pair("MUTF", "Mutual Funds"),
                    Pair("US", "US Equities"),
                    Pair("CRYPTO_MCX", "Crypto & MCX")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    filterCategories.forEach { (key, title) ->
                        val isSelected = selectedFilterCategory == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilterCategory = key },
                            label = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentOrange,
                                selectedLabelColor = Color.Black,
                                containerColor = SurfaceCard,
                                labelColor = Color(0xFFA0A5B5)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) AccentOrange else BorderNavy
                            )
                        )
                    }
                }
            }
        }

        // QUICK POPULAR SEARCH TAGS ROW
        if (searchQuery.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = "Trending",
                        tint = AccentOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "POPULAR IN REAL MARKET",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    popularTags.forEach { (sym, display) ->
                        SuggestionChip(
                            onClick = { searchQuery = sym },
                            label = {
                                Text(display, fontSize = 11.sp, color = com.example.ui.theme.TextWhite)
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = SurfaceCard
                            ),
                            border = SuggestionChipDefaults.suggestionChipBorder(
                                enabled = true,
                                borderColor = BorderNavy
                            )
                        )
                    }
                }
            }
        }

        // SEARCH RESULTS CONTENT LIST
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            // Header for result count
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "REAL MARKET DIRECTORY (${filteredResults.size})" else "SEARCH RESULTS (${filteredResults.size})",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Tap to Chart",
                        color = AccentOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (filteredResults.isEmpty() && searchQuery.isNotBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "No results",
                                tint = Color.Gray,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No real stock found matching \"$searchQuery\"",
                                color = com.example.ui.theme.TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Please enter a valid stock name or ticker from NSE, BSE, or global markets.",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredResults, key = { it.symbol }) { asset ->
                    val isFavorite = watchlistSymbolSet.contains(asset.symbol.uppercase())
                    val currentLivePrice = livePrices[asset.symbol] ?: asset.basePrice
                    val currentChange = priceChangePercents[asset.symbol] ?: asset.baseChange
                    val isLoss = currentChange < 0
                    val changeColor = if (isLoss) BearRed else BullGreen

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStockSelected(asset.symbol, asset.name)
                            }
                            .testTag("search_result_item_${asset.symbol}"),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderNavy)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Left: Authentic Logo + Ticker + Name
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RealStockOrFundLogo(
                                    symbol = asset.symbol,
                                    name = asset.name,
                                    size = 40.dp,
                                    shape = RoundedCornerShape(10.dp)
                                )

                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = asset.symbol.removePrefix("NSE:").removePrefix("BSE:").removePrefix("MUTF:").removePrefix("MCX:"),
                                            color = com.example.ui.theme.TextWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        // Exchange badge
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when (asset.exchange) {
                                                        "NSE" -> Color(0xFF1E88E5).copy(alpha = 0.2f)
                                                        "BSE" -> Color(0xFF00ACC1).copy(alpha = 0.2f)
                                                        "MUTF" -> Color(0xFF00D09C).copy(alpha = 0.2f)
                                                        "MCX" -> Color(0xFFFFB300).copy(alpha = 0.2f)
                                                        "CRYPTO" -> Color(0xFF8E24AA).copy(alpha = 0.2f)
                                                        else -> Color(0xFF43A047).copy(alpha = 0.2f)
                                                    }
                                                )
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = if (asset.isMutualFund) "MUTUAL FUND" else asset.exchange,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (asset.exchange) {
                                                    "NSE" -> Color(0xFF90CAF9)
                                                    "BSE" -> Color(0xFF80DEEA)
                                                    "MUTF" -> Color(0xFF00D09C)
                                                    "MCX" -> Color(0xFFFFE082)
                                                    "CRYPTO" -> Color(0xFFCE93D8)
                                                    else -> Color(0xFFA5D6A7)
                                                }
                                            )
                                        }

                                        if (asset.isFromLiveNetwork) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(AccentOrange.copy(alpha = 0.2f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "LIVE",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AccentOrange
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = asset.name,
                                        color = Color(0xFFA0A5B5),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = asset.category,
                                        color = Color.Gray,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            // Right: Live Price, Change %, and Bookmark button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (currentLivePrice > 0) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = currentLivePrice.formatPrice(asset.symbol),
                                            color = com.example.ui.theme.TextWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isLoss) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                                contentDescription = if (isLoss) "Down" else "Up",
                                                tint = changeColor,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "${if (isLoss) "" else "+"}${String.format(Locale.US, "%.2f", currentChange)}%",
                                                color = changeColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Bookmark/Watchlist button
                                IconButton(
                                    onClick = {
                                        onToggleWatchlist(asset.symbol, asset.name, asset.category)
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("watchlist_toggle_${asset.symbol}")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = if (isFavorite) "Remove from Watchlist" else "Add to Watchlist",
                                        tint = if (isFavorite) AccentOrange else Color.Gray,
                                        modifier = Modifier.size(20.dp)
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
