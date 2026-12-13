package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TradingViewWidget(
    symbol: String, 
    interval: String = "D", 
    showSMA: Boolean = false,
    showEMA: Boolean = false,
    showRSI: Boolean = false,
    showUTBot: Boolean = false,
    averageEntryPrice: Double? = null,
    callEntryPrice: Double? = null,
    putEntryPrice: Double? = null,
    targetPrice: Double? = null,
    stopLossPrice: Double? = null,
    modifier: Modifier = Modifier
) {
    val isDark = com.example.ui.theme.isDarkThemeEnabled.value
    val themeStr = if (isDark) "dark" else "light"
    val bgColor = if (isDark) "#000000" else "#FAFAFA"

    val tvSymbol = when {
        symbol.endsWith(".NS") -> "NSE:" + symbol.removeSuffix(".NS")
        symbol.endsWith(".BO") -> "BSE:" + symbol.removeSuffix(".BO")
        symbol.startsWith("MUTF:") -> "AMFI:" + symbol.removePrefix("MUTF:")
        symbol.contains(":") -> symbol
        symbol in listOf("AAPL", "TSLA", "NVDA", "MSFT", "GOOGL", "AMZN", "META", "QCOM", "XOM") -> "NASDAQ:$symbol"
        else -> symbol
    }
    
    // Map common timeframes to TradingView intervals and default ranges
    val tvInterval = when (interval.uppercase()) {
        "1M" -> "1"
        "3M" -> "3"
        "5M" -> "5"
        "15M" -> "15"
        "30M" -> "30"
        "1H" -> "60"
        "4H" -> "240"
        "1D" -> "D"
        "1W" -> "W"
        "1MO" -> "M"
        "ALL" -> "M" // For all time, default to monthly candles
        else -> "D"
    }
    
    val tvRange = when (interval.uppercase()) {
        "1M" -> "1D"
        "3M" -> "1D"
        "5M" -> "1D"
        "15M" -> "5D"
        "30M" -> "1M"
        "1H" -> "1M"
        "4H" -> "3M"
        "1D" -> "12M"
        "1W" -> "60M"
        "1MO" -> "ALL"
        "ALL" -> "ALL"
        else -> "12M"
    }

    val studiesList = buildList {
        if (showSMA) add("\"MASimple@tv-basicstudies\"")
        if (showEMA) add("\"MAExp@tv-basicstudies\"")
        if (showRSI) add("\"RSI@tv-basicstudies\"")
        if (showUTBot) add("\"SuperTrend@tv-basicstudies\"")
    }.joinToString(",")
    
    val marksJson = if (averageEntryPrice != null) {
        """[{"id": "buy_mark", "time": Math.floor(Date.now() / 1000) - 86400 * 3, "color": "green", "text": "Bought: ${String.format("%.2f", averageEntryPrice)}", "label": "B", "labelFontColor": "white", "minSize": 20}]"""
    } else {
        "[]"
    }
    
    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
        <style>
            html, body { margin: 0; padding: 0; height: 100vh; width: 100vw; background-color: $bgColor; overflow: hidden; }
            .tradingview-widget-container { width: 100vw; height: 100vh; }
            #tradingview_chart { position: relative; top: -65px; height: calc(100vh + 65px) !important; width: 100vw; }
            iframe { height: calc(100vh + 65px) !important; }
        </style>
        </head>
        <body>
        <!-- TradingView Widget BEGIN -->
        <div class="tradingview-widget-container" style="height:100vh;width:100vw;overflow:hidden;">
          <div id="tradingview_chart"></div>
          <script type="text/javascript" src="https://s3.tradingview.com/tv.js"></script>
          <script type="text/javascript">
          var tvWidget = new TradingView.widget(
          {
          "autosize": true,
          "symbol": "$tvSymbol",
          "interval": "$tvInterval",
          "timezone": "Etc/UTC",
          "theme": "$themeStr",
          "style": "1",
          "locale": "en",
          "enable_publishing": false,
          "backgroundColor": "$bgColor",
          "gridColor": "${if (isDark) "#333333" else "#E0E0E0"}",
          "withdateranges": true,
          "hide_side_toolbar": true,
          "allow_symbol_change": true,
          "details": false,
          "hotlist": false,
          "calendar": false,
          "hide_top_toolbar": true,
          "hide_legend": true,
          "save_image": false,
          "session": "extended",
          "show_countdown": true,
          "marks": $marksJson,
          "range": "$tvRange",
          "studies": [$studiesList],
          "show_popup_button": false,
          "container_id": "tradingview_chart"
        }
          );
          
          tvWidget.onChartReady = tvWidget.onChartReady || function(cb) { setTimeout(cb, 2000); };
          tvWidget.onChartReady(function() {
              ${if (averageEntryPrice != null) """
              try {
                  tvWidget.chart().createShape(
                      { time: Math.floor(Date.now() / 1000), price: $averageEntryPrice },
                      { shape: 'horizontal_line', text: 'Avg Entry ${String.format("%.2f", averageEntryPrice)}' }
                  );
              } catch(e) { console.log("TradingView createShape not supported in free widget", e); }
              """ else ""}
          });
          </script>
        </div>
        <!-- TradingView Widget END -->
        </body>
        </html>
    """.trimIndent()

    val lastHtml = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                            return true
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadDataWithBaseURL("https://www.tradingview.com/", htmlContent, "text/html", "UTF-8", null)
                    lastHtml.value = htmlContent
                }
            },
            update = { webView ->
                if (lastHtml.value != htmlContent) {
                    webView.loadDataWithBaseURL("https://www.tradingview.com/", htmlContent, "text/html", "UTF-8", null)
                    lastHtml.value = htmlContent
                }
            }
        )

        // Fallback Compose Line Overlay (since TradingView free iframe blocks drawing native lines)
        Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            if (averageEntryPrice != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFF00E676), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("ENTRY: ${String.format("%.2f", averageEntryPrice)}", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFF00E676), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }
                }
            }
            if (callEntryPrice != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFFE040FB), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("CALL: ${String.format("%.2f", callEntryPrice)}", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFFE040FB), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }
                }
            }
            if (putEntryPrice != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFFFF5252), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("PUT: ${String.format("%.2f", putEntryPrice)}", color = com.example.ui.theme.TextWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFFFF5252), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }
                }
            }
            if (targetPrice != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFF00D09C), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("TARGET: ${String.format("%.2f", targetPrice)}", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFF00D09C), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }
                }
            }
            if (stopLossPrice != null) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFFEB5B3C), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("STOP: ${String.format("%.2f", stopLossPrice)}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFFEB5B3C), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }
                }
            }
        }
    }
}
