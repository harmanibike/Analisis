package com.harmanibike.xauanalyzer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF0B0E13)
private val Panel = Color(0xFF151A22)
private val Gold = Color(0xFFE4B84F)
private val Muted = Color(0xFF8D98A8)
private val Green = Color(0xFF28C997)
private val Red = Color(0xFFFF6678)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Gold,
                background = Background,
                surface = Panel,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                    AnalyzerDashboard()
                }
            }
        }
    }
}

@Composable
private fun AnalyzerDashboard() {
    var selectedTimeframe by remember { mutableStateOf("M15") }
    var manualPrice by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var showPriceDialog by remember { mutableStateOf(false) }
    val timeframes = listOf("M1", "M5", "M15", "M30", "H1", "H4", "D1")

    Column(
        modifier = Modifier.fillMaxSize().background(Background).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("TATA", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("XAUUSD ANALYZER", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Surface(color = Panel, shape = RoundedCornerShape(50)) {
                Text("ANDROID", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("GOLD / US DOLLAR", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("XAUUSD", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(manualPrice.ifBlank { "— — —" }, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text(if (manualPrice.isBlank()) "Harga belum tersedia · Input manual" else "Harga input manual · Bukan feed live", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFF332B18), shape = RoundedCornerShape(50)) {
                        Text("●  DATA BELUM TERHUBUNG", color = Gold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CHART PREVIEW", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                timeframes.forEach { timeframe ->
                    val active = selectedTimeframe == timeframe
                    Button(
                        onClick = { selectedTimeframe = timeframe },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) Gold else Panel,
                            contentColor = if (active) Background else Muted
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(timeframe, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("XAUUSD · $selectedTimeframe", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("ILUSTRASI", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    DemoCandlestickChart(Modifier.fillMaxWidth().height(170.dp))
                    Text("Grafik contoh untuk pratinjau UI, bukan harga pasar.", color = Muted, fontSize = 10.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ANALISIS PASAR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("MENUNGGU DATA", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Metric("TREND", "WAIT", Gold)
                    Metric("RSI", "—", Muted)
                    Metric("MACD", "—", Muted)
                    Metric("ATR", "—", Muted)
                }
                Surface(color = Color(0xFF252B35), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("WAIT", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.size(12.dp))
                        Text("Belum ada sinyal. Masukkan data chart terlebih dahulu.", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { priceInput = manualPrice; showPriceDialog = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background), shape = RoundedCornerShape(12.dp)) {
                Text("Input Harga", fontWeight = FontWeight.Bold)
            }
            Button(onClick = { priceInput = manualPrice; showPriceDialog = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                Text("Ubah Harga")
            }
        }
        Spacer(Modifier.height(2.dp))
        Text("Tata XAUUSD Analyzer  •  Analisis informatif, bukan jaminan hasil trading.", color = Muted, fontSize = 10.sp)
    }
    if (showPriceDialog) {
        AlertDialog(
            onDismissRequest = { showPriceDialog = false },
            title = { Text("Input harga XAUUSD") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Masukkan harga dari chart MT5. Nilai ini hanya input manual, bukan koneksi live.", color = Muted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it },
                        label = { Text("Contoh: 2650.50") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = priceInput.trim().replace(',', '.').toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) manualPrice = String.format(java.util.Locale.US, "%.2f", parsed)
                    showPriceDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { Button(onClick = { showPriceDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun Metric(label: String, value: String, color: Color) {
    Column {
        Text(label, color = Muted, fontSize = 9.sp)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DemoCandlestickChart(modifier: Modifier = Modifier) {
    val candles = listOf(
        0.42f, 0.48f, 0.45f, 0.53f, 0.50f, 0.57f, 0.54f, 0.61f,
        0.58f, 0.55f, 0.63f, 0.67f, 0.62f, 0.70f, 0.66f, 0.73f,
        0.69f, 0.76f, 0.72f, 0.79f, 0.74f, 0.82f, 0.78f, 0.85f
    )
    Canvas(modifier = modifier) {
        val gridColor = Color(0xFF29313D)
        for (i in 1..4) {
            val y = size.height * i / 5f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        val step = size.width / (candles.size + 1)
        candles.forEachIndexed { index, close ->
            val open = if (index == 0) close - 0.04f else candles[index - 1]
            val high = maxOf(open, close) + 0.035f
            val low = minOf(open, close) - 0.035f
            val x = step * (index + 1)
            val color = if (close >= open) Green else Red
            val yOpen = size.height * (1f - open)
            val yClose = size.height * (1f - close)
            val yHigh = size.height * (1f - high)
            val yLow = size.height * (1f - low)
            drawLine(color, Offset(x, yHigh), Offset(x, yLow), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color, Offset(x, yOpen), Offset(x, yClose), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Square)
        }
    }
}
