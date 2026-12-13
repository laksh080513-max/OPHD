sed -i '/\/\/ Fallback Compose Line Overlay (since TradingView free iframe blocks drawing native lines)/,/        }/c\
        \/\/ Fallback Compose Line Overlay (since TradingView free iframe blocks drawing native lines)\
        Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {\
            if (averageEntryPrice != null) {\
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {\
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFF00E676), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {\
                        Text("ENTRY: ${String.format("%.2f", averageEntryPrice)}", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)\
                    }\
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFF00E676), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }\
                }\
            }\
            if (callEntryPrice != null) {\
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {\
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFFE040FB), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {\
                        Text("CALL: ${String.format("%.2f", callEntryPrice)}", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)\
                    }\
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFFE040FB), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }\
                }\
            }\
            if (putEntryPrice != null) {\
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {\
                    Box(modifier = Modifier.padding(start = 12.dp).background(Color(0xFFFF5252), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {\
                        Text("PUT: ${String.format("%.2f", putEntryPrice)}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)\
                    }\
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) { drawLine(color = Color(0xFFFF5252), start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)) }\
                }\
            }\
        }' app/src/main/java/com/example/ui/components/TradingViewWidget.kt
