sed -i '/\/\/ --- 4. Draw Average Entry Price Indicator Line ---/,/\/\/ --- 5. Draw RSI panel (Secondary bottom pane) ---/c\
                        \/\/ --- 4. Draw Average Entry Price Indicator Line ---\
                        averageEntryPrice?.let { entryPrice ->\
                            if (entryPrice in paddedMinPrice..paddedMaxPrice) {\
                                val entryY = getPriceY(entryPrice)\
                                drawLine(\
                                    color = Color(0xFF00E676),\
                                    start = Offset(0f, entryY),\
                                    end = Offset(chartWidth, entryY),\
                                    strokeWidth = 1.2.dp.toPx(),\
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)\
                                )\
                                drawText(\
                                    textMeasurer = textMeasurer,\
                                    text = "Avg Buy: $$currencySymbol${String.format("%,.2f", entryPrice)}",\
                                    topLeft = Offset(10.dp.toPx(), entryY - 14.dp.toPx()),\
                                    style = TextStyle(\
                                        color = Color(0xFF00E676),\
                                        fontSize = 9.sp,\
                                        fontWeight = FontWeight.Bold,\
                                        background = Color.Black.copy(alpha = 0.6f)\
                                    )\
                                )\
                            }\
                        }\
                        callEntryPrice?.let { entryPrice ->\
                            if (entryPrice in paddedMinPrice..paddedMaxPrice) {\
                                val entryY = getPriceY(entryPrice)\
                                drawLine(\
                                    color = Color(0xFFE040FB),\
                                    start = Offset(0f, entryY),\
                                    end = Offset(chartWidth, entryY),\
                                    strokeWidth = 1.2.dp.toPx(),\
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)\
                                )\
                                drawText(\
                                    textMeasurer = textMeasurer,\
                                    text = "Call Avg: $$currencySymbol${String.format("%,.2f", entryPrice)}",\
                                    topLeft = Offset(10.dp.toPx(), entryY - 14.dp.toPx()),\
                                    style = TextStyle(\
                                        color = Color(0xFFE040FB),\
                                        fontSize = 9.sp,\
                                        fontWeight = FontWeight.Bold,\
                                        background = Color.Black.copy(alpha = 0.6f)\
                                    )\
                                )\
                            }\
                        }\
                        putEntryPrice?.let { entryPrice ->\
                            if (entryPrice in paddedMinPrice..paddedMaxPrice) {\
                                val entryY = getPriceY(entryPrice)\
                                drawLine(\
                                    color = Color(0xFFFF5252),\
                                    start = Offset(0f, entryY),\
                                    end = Offset(chartWidth, entryY),\
                                    strokeWidth = 1.2.dp.toPx(),\
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)\
                                )\
                                drawText(\
                                    textMeasurer = textMeasurer,\
                                    text = "Put Avg: $$currencySymbol${String.format("%,.2f", entryPrice)}",\
                                    topLeft = Offset(10.dp.toPx(), entryY - 14.dp.toPx()),\
                                    style = TextStyle(\
                                        color = Color(0xFFFF5252),\
                                        fontSize = 9.sp,\
                                        fontWeight = FontWeight.Bold,\
                                        background = Color.Black.copy(alpha = 0.6f)\
                                    )\
                                )\
                            }\
                        }\
\
                        \/\/ --- 5. Draw RSI panel (Secondary bottom pane) ---' app/src/main/java/com/example/ui/components/NativeProChart.kt
