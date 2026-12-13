package com.example.data.model

import java.util.Calendar
import java.util.TimeZone

data class MarketStatus(
    val isOpen: Boolean,
    val description: String,
    val operatingHours: String
)

fun isIndianSymbol(symbol: String?): Boolean {
    if (symbol == null) return true
    val s = symbol.uppercase().trim()
    return s.startsWith("NSE:") ||
           s.startsWith("BSE:") ||
           s.startsWith("MCX:") ||
           s.endsWith(".NS") ||
           s.endsWith(".BO") ||
           s == "^NSEI" ||
           s == "^BSESN" ||
           s == "^NSEBANK" ||
           s.contains("BANKNIFTY") ||
           s.contains("RELIANCE") ||
           s.contains("TCS") ||
           s.contains("HDFCBANK") ||
           s.contains("INFY") ||
           s.contains("SBIN") ||
           s.contains("TATAMOTORS") ||
           s.contains("20MICRONS") ||
           s.contains("ITC") ||
           s.contains("WIPRO") ||
           s.contains("ICICIBANK") ||
           s.contains("KOTAKBANK") ||
           s.contains("LT") ||
           s.contains("BHARTIARTL") ||
           s.contains("HINDUNILVR") ||
           s.contains("BAJFINANCE") ||
           s.contains("MARUTI") ||
           s.contains("ASIANPAINT") ||
           s.contains("TITAN") ||
           s.contains("SUNPHARMA") ||
           s.contains("AXISBANK") ||
           s.contains("ULTRACEMCO") ||
           s.contains("ADANIENT") ||
           s.contains("NIFTY") ||
           s.contains("SENSEX") ||
           s.contains("BANKNIFTY")
}

fun getCurrencySymbol(symbol: String?): String {
    if (symbol != null && symbol.uppercase().trim().contains("MCX")) {
        return "$"
    }
    return if (isIndianSymbol(symbol)) "₹" else "$"
}

fun Double.formatPrice(symbol: String?): String {
    val currency = getCurrencySymbol(symbol)
    val format = if (currency == "$") {
        if (this < 2.0 && symbol != null && (symbol.contains("EURUSD") || symbol.contains("Forex"))) "%,.4f" else "%,.2f"
    } else {
        "%,.2f"
    }
    return "$currency${String.format(format, this)}"
}

fun formatPointedChange(symbol: String?, changeAmount: Double, changePercent: Double): String {
    val currency = getCurrencySymbol(symbol)
    val isPositive = changeAmount >= 0.0
    val sign = if (isPositive) "+" else "-"
    val absAmount = kotlin.math.abs(changeAmount)
    val absPercent = kotlin.math.abs(changePercent)
    return "$sign$currency${String.format("%,.2f", absAmount)} ($sign${String.format("%.2f", absPercent)}%)"
}

fun getMarketStatus(symbol: String): MarketStatus {
    val sym = symbol.uppercase().trim()
    
    // 1. Crypto is always open (24/7)
    if (sym == "BTCUSD" || sym == "ETHUSD" || sym == "SOLUSD" || sym.contains("BTC") || sym.contains("ETH") || sym.contains("SOL")) {
        return MarketStatus(
            isOpen = true,
            description = "Crypto Market - ACTIVE",
            operatingHours = "Always Open (24/7)"
        )
    }
    
    // 2. Indian markets (NSE, BSE & MCX)
    if (isIndianSymbol(sym)) {
        // India Timezone is GMT+5:30
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:30"))
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        
        val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
        
        if (sym.startsWith("MCX:")) {
            // MCX commodities open weekdays 9:00 AM to 11:30 PM (23:30)
            val isWeekdayHours = !isWeekend && (hour > 9 || (hour == 9 && minute >= 0)) && (hour < 23 || (hour == 23 && minute <= 30))
            return MarketStatus(
                isOpen = isWeekdayHours,
                description = if (isWeekdayHours) "MCX Commodities - ACTIVE" else "MCX - CLOSED",
                operatingHours = "Mon-Fri: 9:00 AM - 11:30 PM IST"
            )
        } else {
            // NSE and BSE stocks open weekdays 9:15 AM to 3:30 PM (15:30)
            val hourMin = hour * 100 + minute
            val isWeekdayHours = !isWeekend && (hourMin >= 915 && hourMin <= 1530)
            val marketName = if (sym.startsWith("BSE:") || sym.endsWith(".BO")) "BSE India" else "NSE India"
            return MarketStatus(
                isOpen = isWeekdayHours,
                description = if (isWeekdayHours) "$marketName - ACTIVE" else "$marketName - CLOSED",
                operatingHours = "Mon-Fri: 9:15 AM - 3:30 PM IST"
            )
        }
    }
    
    // 3. Forex (EURUSD)
    if (sym == "EURUSD" || sym.contains("FOREX")) {
        // Forex is open 24 hours a day on weekdays. Closes Friday 5 PM EST, opens Sunday 5 PM EST.
        val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT-05:00"))
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        
        val isClosed = (dayOfWeek == Calendar.FRIDAY && hour >= 17) ||
                       (dayOfWeek == Calendar.SATURDAY) ||
                       (dayOfWeek == Calendar.SUNDAY && hour < 17)
        
        return MarketStatus(
            isOpen = !isClosed,
            description = if (!isClosed) "Forex - ACTIVE" else "Forex - CLOSED",
            operatingHours = "24/5 (Sun 5 PM - Fri 5 PM EST)"
        )
    }
    
    // 4. US Stocks (AAPL, TSLA, NVDA, AMZN, MSFT, GOOGL, etc.)
    // US Stocks open weekdays 9:30 AM to 4:00 PM EST (16:00)
    val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT-05:00"))
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    
    val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
    val hourMin = hour * 100 + minute
    val isWeekdayHours = !isWeekend && (hourMin >= 930 && hourMin <= 1600)
    
    return MarketStatus(
        isOpen = isWeekdayHours,
        description = if (isWeekdayHours) "US Stock Market - ACTIVE" else "US Market - CLOSED",
        operatingHours = "Mon-Fri: 9:30 AM - 4:00 PM EST"
    )
}

fun Double.formatCompactNumber(): String {
    val absValue = kotlin.math.abs(this)
    val sign = if (this < 0) "-" else ""
    return when {
        absValue >= 1_000_000_000 -> "$sign${String.format("%.2fB", absValue / 1_000_000_000)}"
        absValue >= 1_000_000 -> "$sign${String.format("%.2fM", absValue / 1_000_000)}"
        absValue >= 1_000 -> "$sign${String.format("%.2fK", absValue / 1_000)}"
        else -> "$sign${String.format("%.2f", absValue)}"
    }
}

/**
 * Returns only the first two letters of the stock/crypto/forex name,
 * stripped of exchange prefixes (NSE, BSE, MCX, etc.).
 * Example: Bitcoin -> "BT", NSE:TATAMOTORS -> "TA", BSE:RELIANCE -> "RE".
 */
fun getTwoLetterStockCode(symbol: String?, name: String? = null): String {
    if (symbol.isNullOrBlank() && name.isNullOrBlank()) return "--"
    val raw = (symbol ?: "").uppercase().trim()
    val clean = raw
        .removePrefix("NSE:")
        .removePrefix("BSE:")
        .removePrefix("MCX:")
        .removePrefix("MUTF:")
        .removePrefix("INDEX:")
        .trim()
    
    val rawName = (name ?: "").uppercase().trim()
    
    // Explicit rule: Bitcoin -> BT
    if (clean.startsWith("BTC") || clean.contains("BITCOIN") || rawName.contains("BITCOIN")) {
        return "BT"
    }

    // Indices: NIFTY 50 -> NI, SENSEX -> SE, BANK NIFTY -> BN, NASDAQ -> NA, S&P 500 -> SP, DOW -> DJ
    if (clean.contains("BANKNIFTY") || raw.contains("NSEBANK") || rawName.contains("BANK NIFTY")) {
        return "BN"
    }
    if (clean.contains("NIFTY") || raw.contains("NSEI") || rawName.contains("NIFTY")) {
        return "NI"
    }
    if (clean.contains("SENSEX") || raw.contains("BSESN") || rawName.contains("SENSEX")) {
        return "SE"
    }
    if (clean.contains("NASDAQ") || raw.contains("NDX") || rawName.contains("NASDAQ")) {
        return "NA"
    }
    if (clean.contains("GSPC") || clean.contains("S&P") || rawName.contains("S&P")) {
        return "SP"
    }
    if (clean.contains("DJI") || clean.contains("DOW") || rawName.contains("DOW")) {
        return "DJ"
    }
    
    val letters = clean.filter { it.isLetter() }
    if (letters.length >= 2) {
        return letters.take(2)
    }
    
    val nameLetters = rawName.filter { it.isLetter() }
    if (nameLetters.length >= 2) {
        return nameLetters.take(2)
    }
    
    return if (clean.length >= 2) clean.take(2) else clean
}

/**
 * Returns a human-friendly display name for indices.
 */
fun getIndexDisplayName(symbol: String): String {
    val upper = symbol.uppercase().trim()
    return when {
        upper == "^NSEI" || upper.contains("NIFTY50") -> "NIFTY 50"
        upper == "^BSESN" || upper.contains("SENSEX") -> "SENSEX"
        upper == "^NSEBANK" || upper.contains("BANKNIFTY") -> "BANK NIFTY"
        upper == "^NDX" || upper.contains("NASDAQ") -> "NASDAQ 100"
        upper == "^GSPC" || upper.contains("GSPC") -> "S&P 500"
        upper == "^DJI" -> "DOW JONES"
        else -> symbol.removePrefix("INDEX:").removePrefix("^")
    }
}

/**
 * Returns a fuller, human-readable name for an asset (e.g. "Bitcoin", "Reliance", "Tata Motors", "Nifty 50"),
 * while intelligently shortening names that would otherwise take more than one line when placed next to
 * the price and profit/loss in a single line.
 */
fun getFullerSingleLineName(symbol: String?, rawName: String? = null): String {
    if (symbol.isNullOrBlank() && rawName.isNullOrBlank()) return "--"
    val sym = (symbol ?: "").uppercase().trim()
    val cleanSym = sym
        .removePrefix("NSE:")
        .removePrefix("BSE:")
        .removePrefix("MCX:")
        .removePrefix("MUTF:")
        .removePrefix("INDEX:")
        .removePrefix("^")
        .trim()

    val nameStr = (rawName ?: "").trim()

    // 1. Direct recognized mappings for standard assets
    when {
        sym == "BTCUSD" || sym.startsWith("BTC") || nameStr.contains("Bitcoin", ignoreCase = true) -> return "Bitcoin"
        sym == "ETHUSD" || sym.startsWith("ETH") || nameStr.contains("Ethereum", ignoreCase = true) -> return "Ethereum"
        sym == "SOLUSD" || sym.startsWith("SOL") || nameStr.contains("Solana", ignoreCase = true) -> return "Solana"
        sym == "^NSEI" || cleanSym == "NSEI" || nameStr.contains("Nifty 50", ignoreCase = true) -> return "Nifty 50"
        sym == "^BSESN" || cleanSym == "BSESN" || nameStr.contains("Sensex", ignoreCase = true) -> return "Sensex"
        sym == "^NSEBANK" || cleanSym == "NSEBANK" || nameStr.contains("Bank Nifty", ignoreCase = true) -> return "Bank Nifty"
        sym == "^NDX" || cleanSym == "NDX" || nameStr.contains("Nasdaq", ignoreCase = true) -> return "Nasdaq 100"
        sym == "^GSPC" || cleanSym == "GSPC" || nameStr.contains("S&P", ignoreCase = true) -> return "S&P 500"
        sym == "^DJI" || cleanSym == "DJI" || nameStr.contains("Dow", ignoreCase = true) -> return "Dow Jones"
        cleanSym.startsWith("GOLD") || nameStr.contains("Gold", ignoreCase = true) -> return "Gold"
        cleanSym.startsWith("SILVER") || nameStr.contains("Silver", ignoreCase = true) -> return "Silver"
        cleanSym.startsWith("CRUDEOIL") || nameStr.contains("Crude", ignoreCase = true) -> return "Crude Oil"
        cleanSym.startsWith("NATURALGAS") || nameStr.contains("Natural Gas", ignoreCase = true) -> return "Natural Gas"
        cleanSym.startsWith("COPPER") || nameStr.contains("Copper", ignoreCase = true) -> return "Copper"
        cleanSym.startsWith("ZINC") || nameStr.contains("Zinc", ignoreCase = true) -> return "Zinc"
        cleanSym.startsWith("ALUMINIUM") || nameStr.contains("Aluminium", ignoreCase = true) -> return "Aluminium"
        cleanSym == "EURUSD" || nameStr.contains("EUR/USD", ignoreCase = true) -> return "EUR/USD"
        cleanSym == "GBPUSD" || nameStr.contains("GBP/USD", ignoreCase = true) -> return "GBP/USD"
        cleanSym == "USDINR" || nameStr.contains("USD/INR", ignoreCase = true) -> return "USD/INR"
        cleanSym == "AAPL" || nameStr.contains("Apple", ignoreCase = true) -> return "Apple"
        cleanSym == "TSLA" || nameStr.contains("Tesla", ignoreCase = true) -> return "Tesla"
        cleanSym == "NVDA" || nameStr.contains("Nvidia", ignoreCase = true) -> return "NVIDIA"
        cleanSym == "AMZN" || nameStr.contains("Amazon", ignoreCase = true) -> return "Amazon"
        cleanSym == "MSFT" || nameStr.contains("Microsoft", ignoreCase = true) -> return "Microsoft"
        cleanSym == "GOOGL" || cleanSym == "GOOG" || nameStr.contains("Alphabet", ignoreCase = true) || nameStr.contains("Google", ignoreCase = true) -> return "Google"
        cleanSym == "RELIANCE" || nameStr.contains("Reliance", ignoreCase = true) -> return "Reliance"
        cleanSym == "TATAMOTORS" || nameStr.contains("Tata Motors", ignoreCase = true) -> return "Tata Motors"
        cleanSym == "HDFCBANK" || nameStr.contains("HDFC Bank", ignoreCase = true) -> return "HDFC Bank"
        cleanSym == "TCS" || nameStr.contains("Tata Consultancy", ignoreCase = true) -> return "TCS"
        cleanSym == "INFY" || nameStr.contains("Infosys", ignoreCase = true) -> return "Infosys"
        cleanSym == "SBIN" || nameStr.contains("State Bank", ignoreCase = true) -> return "SBI Bank"
        cleanSym == "ITC" -> return "ITC"
        cleanSym == "BHARTIARTL" || nameStr.contains("Bharti Airtel", ignoreCase = true) -> return "Bharti Airtel"
        cleanSym == "HINDUNILVR" || nameStr.contains("Hindustan Unilever", ignoreCase = true) -> return "HUL"
        cleanSym == "BAJFINANCE" || nameStr.contains("Bajaj Finance", ignoreCase = true) -> return "Bajaj Finance"
        cleanSym == "ICICIBANK" || nameStr.contains("ICICI", ignoreCase = true) -> return "ICICI Bank"
        cleanSym == "KOTAKBANK" || nameStr.contains("Kotak", ignoreCase = true) -> return "Kotak Bank"
        cleanSym == "LT" || nameStr.contains("Larsen", ignoreCase = true) -> return "L&T"
        cleanSym == "WIPRO" || nameStr.contains("Wipro", ignoreCase = true) -> return "Wipro"
        cleanSym == "MARUTI" || nameStr.contains("Maruti", ignoreCase = true) -> return "Maruti"
        cleanSym == "ASIANPAINT" || nameStr.contains("Asian Paints", ignoreCase = true) -> return "Asian Paints"
        cleanSym == "TITAN" || nameStr.contains("Titan", ignoreCase = true) -> return "Titan"
        cleanSym == "SUNPHARMA" || nameStr.contains("Sun Pharma", ignoreCase = true) -> return "Sun Pharma"
        cleanSym == "AXISBANK" || nameStr.contains("Axis Bank", ignoreCase = true) -> return "Axis Bank"
        cleanSym == "ULTRACEMCO" || nameStr.contains("UltraTech", ignoreCase = true) -> return "UltraTech"
        cleanSym == "ADANIENT" || nameStr.contains("Adani Ent", ignoreCase = true) -> return "Adani Ent."
        cleanSym == "20MICRONS" || nameStr.contains("20 Microns", ignoreCase = true) -> return "20 Microns"
        cleanSym.contains("21STCENMGM") || nameStr.contains("21st Century", ignoreCase = true) -> return "21st Century"
    }

    // 2. Fallback for dynamic/arbitrary stocks: Use rawName if meaningful, else cleanSym
    var candidate = if (nameStr.isNotBlank() && !nameStr.equals(sym, ignoreCase = true)) nameStr else cleanSym

    // Strip common corporate suffixes that take up unnecessary space
    val suffixesToRemove = listOf(
        " LIMITED", " LTD.", " LTD", " CORP.", " CORP", " CORPORATION",
        " INC.", " INC", " INCORPORATED", " PLC", " CO.", " CO",
        " - DIRECT-GROWTH", " - DIRECT PLAN", " DIRECT GROWTH", " GROWTH",
        " INDEX FUND", " ETF", " MUTUAL FUND", " MANAGEMENT SERVICES"
    )
    for (suffix in suffixesToRemove) {
        if (candidate.endsWith(suffix, ignoreCase = true)) {
            candidate = candidate.substring(0, candidate.length - suffix.length).trim()
        }
    }

    // Clean extra whitespace
    candidate = candidate.replace(Regex("\\s+"), " ").trim()

    // 3. Shorten names that would take more than one line
    if (candidate.length > 14) {
        val words = candidate.split(" ")
        candidate = if (words.size > 1 && words[0].length + words[1].length <= 13) {
            "${words[0]} ${words[1]}"
        } else if (words[0].length in 3..14) {
            words[0]
        } else {
            candidate.take(13).trim() + "…"
        }
    }

    return candidate
}
