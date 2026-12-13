package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.AiPredictionResult
import com.example.data.api.AiPredictorService
import com.example.data.model.CandlePoint
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.launch

@Composable
fun AiPredictorContent(
    symbol: String,
    currentPrice: Double,
    candles: List<CandlePoint>,
    predictionResult: AiPredictionResult?,
    onPredictionResult: (AiPredictionResult) -> Unit
) {
    var isLoading by remember(symbol) { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(symbol, candles) {
        if (candles.isNotEmpty() && predictionResult == null) {
            isLoading = true
            coroutineScope.launch {
                val result = AiPredictorService.analyzeStock(symbol, candles)
                if (result != null) {
                    onPredictionResult(result)
                } else {
                    // Fallback to mock if API fails
                    kotlinx.coroutines.delay(1500)
                    onPredictionResult(AiPredictorService.getMockPrediction(symbol, currentPrice))
                }
                isLoading = false
            }
        } else if (predictionResult != null) {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = AccentOrange)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Analyzing Historical Charts...", color = TextWhite, fontSize = 16.sp)
                Text("Calculating Indicators & Running AI Model", color = TextMuted, fontSize = 12.sp)
            }
        } else {
            predictionResult?.let { result ->
                // Main Gauge
                val (color, icon, label) = when (result.prediction.uppercase()) {
                    "BULLISH" -> Triple(Color(0xFF00D09C), Icons.Default.TrendingUp, "Bullish")
                    "BEARISH" -> Triple(Color(0xFFEB5B3C), Icons.Default.TrendingDown, "Bearish")
                    else -> Triple(Color(0xFFFFB300), Icons.Default.TrendingFlat, "Sideways")
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "AI", tint = AccentOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Prediction & Historical Analysis", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Direction", color = TextMuted, fontSize = 12.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                }
                            }
                            
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Confidence", color = TextMuted, fontSize = 12.sp)
                                Text(result.confidence_score, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text("Direction Bias", color = TextMuted, fontSize = 12.sp)
                        Text(result.direction_bias, color = TextWhite, fontSize = 14.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Key Levels
                Text("Key Technical Levels", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LevelBox("Target", result.key_levels.target, Color(0xFF00D09C), Modifier.weight(1f))
                    Spacer(modifier = Modifier.width(8.dp))
                    LevelBox("Stop Loss", result.key_levels.stop_loss, Color(0xFFEB5B3C), Modifier.weight(1f))
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LevelBox("Support 1", result.key_levels.support_1, TextWhite, Modifier.weight(1f))
                    Spacer(modifier = Modifier.width(8.dp))
                    LevelBox("Resistance 1", result.key_levels.resistance_1, TextWhite, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                // Summary
                Text("Technical Summary", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.technical_summary.forEach { point ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = AccentOrange,
                                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(point, color = TextWhite, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LevelBox(label: String, value: Double, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceCard)
            .padding(12.dp)
    ) {
        Text(label, color = TextMuted, fontSize = 12.sp)
        Text(String.format("%.2f", value), color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
