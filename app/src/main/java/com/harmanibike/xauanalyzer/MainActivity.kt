package com.harmanibike.xauanalyzer

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val Background = Color(0xFF0B0E13)
private val Panel = Color(0xFF151A22)
private val Gold = Color(0xFFE4B84F)
private val Muted = Color(0xFF8D98A8)
private val Green = Color(0xFF28C997)
private val Red = Color(0xFFFF6678)

class MainActivity : ComponentActivity() {
    private var sharedImageUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        acceptSharedImage(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Gold,
                background = Background,
                surface = Panel,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                    AnalyzerDashboard(
                        sharedImageUri = sharedImageUri,
                        onImageSelected = { sharedImageUri = it },
                        onClearImage = { sharedImageUri = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptSharedImage(intent)
    }

    private fun acceptSharedImage(source: Intent?) {
        if (source?.action == Intent.ACTION_SEND && source.type?.startsWith("image/") == true) {
            val uri = if (Build.VERSION.SDK_INT >= 33) {
                source.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                source.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
            }
            sharedImageUri = uri
        }
    }
}

@Composable
private fun AnalyzerDashboard(
    sharedImageUri: Uri?,
    onImageSelected: (Uri?) -> Unit,
    onClearImage: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedTimeframe by remember { mutableStateOf("M15") }
    var apiKey by remember { mutableStateOf("") }
    var apiKeyInput by remember { mutableStateOf("") }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var marketCandles by remember { mutableStateOf(emptyList<Candle>()) }
    var marketStatus by remember { mutableStateOf("Masukkan API key Twelve Data untuk mengambil candle spot.") }
    var marketUpdatedAt by remember { mutableStateOf<Long?>(null) }
    var manualPrice by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var showPriceDialog by remember { mutableStateOf(false) }
    var showCandleDialog by remember { mutableStateOf(false) }
    var candleInput by remember { mutableStateOf("") }
    var candleRows by remember { mutableStateOf(emptyList<Candle>()) }
    var candleMessage by remember { mutableStateOf("") }
    val analysisCandles = if (marketCandles.isNotEmpty()) marketCandles else candleRows
    val snapshot = remember(analysisCandles) { TechnicalAnalysis.analyze(analysisCandles) }
    val currentMarketPrice = marketCandles.lastOrNull()?.close
    val timeframes = listOf("M1", "M5", "M15", "M30", "H1", "H4", "D1")
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImageSelected(uri)
    }
    LaunchedEffect(apiKey, selectedTimeframe) {
        if (apiKey.isBlank()) {
            marketStatus = "API key belum dimasukkan."
            return@LaunchedEffect
        }
        val interval = when (selectedTimeframe) {
            "M1" -> "1min"
            "M5" -> "5min"
            "M15" -> "15min"
            "M30" -> "30min"
            "H1" -> "1h"
            "H4" -> "4h"
            else -> "1day"
        }
        while (true) {
            marketStatus = "Mengambil candle XAU/USD $selectedTimeframe…"
            val result = withContext(Dispatchers.IO) {
                runCatching { TwelveDataProvider.fetchCandles(apiKey, interval, 250) }
            }
            result.onSuccess { response ->
                marketCandles = response.candles
                marketUpdatedAt = response.fetchedAtMillis
                marketStatus = "Twelve Data · ${response.symbol} · ${response.candles.size} candle diterima"
            }.onFailure { error ->
                marketStatus = error.message ?: "Gagal mengambil data market."
            }
            delay(120_000)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Background).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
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

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("SCREENSHOT CHART MT5", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Pilih gambar chart dari galeri, atau bagikan screenshot langsung dari MT5 ke Tata XAUUSD Analyzer.", color = Muted, fontSize = 11.sp)
                if (sharedImageUri != null) {
                    SharedChartPreview(sharedImageUri)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { imagePicker.launch("image/*") }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background)) {
                            Text("Ganti gambar")
                        }
                        Button(onClick = onClearImage, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF303744), contentColor = Color.White)) {
                            Text("Hapus")
                        }
                    }
                    Text("Gambar berhasil dimuat. Pembacaan pola dan harga otomatis belum aktif.", color = Gold, fontSize = 10.sp)
                } else {
                    Button(onClick = { imagePicker.launch("image/*") }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background)) {
                        Text("Pilih screenshot")
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SUMBER DATA SPOT", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Button(onClick = { apiKeyInput = apiKey; showApiKeyDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background)) {
                        Text(if (apiKey.isBlank()) "Atur API key" else "Ubah API key", fontSize = 10.sp)
                    }
                }
                Text(marketStatus, color = Muted, fontSize = 10.sp)
                marketUpdatedAt?.let { Text("Pembaruan: " + java.text.SimpleDateFormat("dd MMM yyyy HH:mm:ss 'UTC'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(it)), color = Muted, fontSize = 10.sp) }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("GOLD / US DOLLAR", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("XAUUSD", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    currentMarketPrice?.let { "$" + String.format(java.util.Locale.US, "%.2f", it) }
                        ?: manualPrice.ifBlank { "— — —" },
                    color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    if (currentMarketPrice != null) "XAU/USD spot · candle terakhir dari Twelve Data"
                    else if (manualPrice.isBlank()) "Menunggu data candle spot…" else "Harga input manual · belum ada candle spot",
                    color = Muted, fontSize = 12.sp
                )
                Surface(color = if (marketCandles.isNotEmpty()) Color(0xFF17372F) else Color(0xFF332B18), shape = RoundedCornerShape(50)) {
                    Text(
                        if (marketCandles.isNotEmpty()) "●  DATA OHLC DITERIMA" else "●  MENUNGGU DATA OHLC",
                        color = if (marketCandles.isNotEmpty()) Green else Gold,
                        fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CHART PREVIEW", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                timeframes.forEach { timeframe ->
                    val active = selectedTimeframe == timeframe
                    Button(onClick = { selectedTimeframe = timeframe }, colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) Gold else Panel,
                        contentColor = if (active) Background else Muted
                    ), shape = RoundedCornerShape(10.dp), modifier = Modifier.height(36.dp)) {
                        Text(timeframe, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("XAUUSD · $selectedTimeframe", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (marketCandles.isNotEmpty()) "DATA SPOT" else "ILUSTRASI", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (marketCandles.isNotEmpty()) {
                        MarketCandlestickChart(marketCandles, Modifier.fillMaxWidth().height(210.dp))
                    } else {
                        DemoCandlestickChart(Modifier.fillMaxWidth().height(150.dp))
                    }
                    Text(if (marketCandles.isNotEmpty()) "Candlestick OHLC XAU/USD spot · data provider Twelve Data." else "Grafik contoh UI, bukan harga pasar. Masukkan API key untuk memuat candle asli.", color = Muted, fontSize = 10.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DATA CANDLE OHLC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("${candleRows.size} candle", color = Gold, fontSize = 11.sp)
                }
                Text("Masukkan riwayat candle dari MT5 untuk menghitung indikator. Format per baris: Open,High,Low,Close atau Timestamp,Open,High,Low,Close.", color = Muted, fontSize = 10.sp)
                Button(onClick = { candleInput = ""; candleMessage = ""; showCandleDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Background)) {
                    Text("Input / Impor Candle")
                }
                if (candleMessage.isNotBlank()) Text(candleMessage, color = Gold, fontSize = 10.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ANALISIS PASAR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(if (snapshot.candleCount >= 200) "TERHITUNG" else "DATA TERBATAS", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Metric("TREND", snapshot.bias.name, if (snapshot.bias == TradeBias.BUY) Green else if (snapshot.bias == TradeBias.SELL) Red else Gold)
                    Metric("RSI", snapshot.rsi14?.let { "%.1f".format(java.util.Locale.US, it) } ?: "—", Muted)
                    Metric("MACD", snapshot.macd?.let { "%.2f".format(java.util.Locale.US, it) } ?: "—", Muted)
                    Metric("ATR", snapshot.atr14?.let { "%.2f".format(java.util.Locale.US, it) } ?: "—", Muted)
                }
                Surface(color = Color(0xFF252B35), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(snapshot.bias.name, color = if (snapshot.bias == TradeBias.BUY) Green else if (snapshot.bias == TradeBias.SELL) Red else Gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        Text(if (snapshot.candleCount < 200) "Butuh minimal 200 candle valid untuk sinyal tren. Saat ini: ${snapshot.candleCount}." else if (marketCandles.isNotEmpty()) "Indikator dihitung dari candle spot Twelve Data." else "Hasil indikator dihitung dari data candle manual.", color = Muted, fontSize = 11.sp)
                        snapshot.notes.take(3).forEach { Text("• $it", color = Muted, fontSize = 10.sp) }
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
        Text("Tata XAUUSD Analyzer • Analisis informatif, bukan jaminan hasil trading.", color = Muted, fontSize = 10.sp)
    }

    if (showApiKeyDialog) {
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text("API key Twelve Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Buat akun di Twelve Data, lalu tempel API key. Key hanya disimpan sementara di memori aplikasi dan perlu dimasukkan lagi setelah aplikasi ditutup.", color = Muted, fontSize = 11.sp)
                    OutlinedTextField(value = apiKeyInput, onValueChange = { apiKeyInput = it.trim() }, label = { Text("API key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    apiKey = apiKeyInput.trim()
                    marketCandles = emptyList()
                    marketUpdatedAt = null
                    showApiKeyDialog = false
                }) { Text("Simpan & hubungkan") }
            },
            dismissButton = { Button(onClick = { showApiKeyDialog = false }) { Text("Batal") } }
        )
    }

    if (showCandleDialog) {
        AlertDialog(
            onDismissRequest = { showCandleDialog = false },
            title = { Text("Impor data candle OHLC") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tempel beberapa baris candle dari data historis. Urutan dari paling lama ke terbaru. Gunakan titik untuk desimal.", color = Muted, fontSize = 11.sp)
                    OutlinedTextField(
                        value = candleInput,
                        onValueChange = { candleInput = it },
                        label = { Text("Open,High,Low,Close") },
                        placeholder = { Text("2650.10,2652.00,2648.50,2651.20") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = parseCandleRows(candleInput)
                    if (parsed.first.isNotEmpty()) {
                        candleRows = parsed.first
                        candleMessage = "${parsed.first.size} candle berhasil dimuat."
                        showCandleDialog = false
                    } else {
                        candleMessage = parsed.second
                    }
                }) { Text("Proses data") }
            },
            dismissButton = { Button(onClick = { showCandleDialog = false }) { Text("Batal") } }
        )
    }

    if (showPriceDialog) {
        AlertDialog(
            onDismissRequest = { showPriceDialog = false },
            title = { Text("Input harga XAUUSD") },
            text = {
                OutlinedTextField(value = priceInput, onValueChange = { priceInput = it }, label = { Text("Contoh: 2650.50") }, singleLine = true)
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
private fun SharedChartPreview(uri: Uri) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Screenshot chart MT5", modifier = Modifier.fillMaxWidth().height(190.dp))
    } else {
        Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
            Text("Memuat gambar atau format tidak didukung.", color = Muted, fontSize = 11.sp)
        }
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
private fun MarketCandlestickChart(candles: List<Candle>, modifier: Modifier = Modifier) {
    var zoom by remember(candles) { mutableStateOf(1f) }
    var panBars by remember(candles) { mutableStateOf(0f) }
    val visibleCount = (90f / zoom).toInt().coerceIn(20, maxOf(20, candles.size))
    val endIndex = (candles.size - panBars.toInt()).coerceIn(minOf(visibleCount, candles.size), candles.size)
    val startIndex = (endIndex - visibleCount).coerceAtLeast(0)
    val visible = candles.subList(startIndex, endIndex)
    if (visible.isEmpty()) return
    Canvas(
        modifier = modifier.pointerInput(candles.size, visibleCount) {
            detectTransformGestures { _, pan, gestureZoom, _ ->
                zoom = (zoom * gestureZoom).coerceIn(1f, 4.5f)
                val barsPerPixel = visibleCount.toFloat() / size.width.coerceAtLeast(1)
                panBars = (panBars - pan.x * barsPerPixel).coerceIn(0f, (candles.size - visibleCount).coerceAtLeast(0).toFloat())
            }
        }
    ) {
        val minPrice = visible.minOf { it.low }
        val maxPrice = visible.maxOf { it.high }
        val range = (maxPrice - minPrice).takeIf { it > 0.0 } ?: 1.0
        val topPad = 8.dp.toPx()
        val bottomPad = 8.dp.toPx()
        val chartHeight = size.height - topPad - bottomPad
        val step = size.width / visible.size
        val bodyWidth = (step * 0.58f).coerceAtLeast(2.dp.toPx())
        fun y(price: Double): Float = topPad + ((maxPrice - price) / range).toFloat() * chartHeight
        for (i in 1..4) {
            val gy = topPad + chartHeight * i / 5f
            drawLine(Color(0xFF29313D), androidx.compose.ui.geometry.Offset(0f, gy), androidx.compose.ui.geometry.Offset(size.width, gy), strokeWidth = 1.dp.toPx())
        }
        visible.forEachIndexed { index, candle ->
            val x = step * (index + 0.5f)
            val color = if (candle.close >= candle.open) Green else Red
            drawLine(color, androidx.compose.ui.geometry.Offset(x, y(candle.high)), androidx.compose.ui.geometry.Offset(x, y(candle.low)), strokeWidth = 1.2.dp.toPx())
            val openY = y(candle.open)
            val closeY = y(candle.close)
            val bodyTop = minOf(openY, closeY)
            val bodyHeight = maxOf(abs(openY - closeY), 1.5.dp.toPx())
            drawRect(color, androidx.compose.ui.geometry.Offset(x - bodyWidth / 2f, bodyTop), androidx.compose.ui.geometry.Size(bodyWidth, bodyHeight))
        }
    }
}

@Composable
private fun DemoCandlestickChart(modifier: Modifier = Modifier) {
    val candles = listOf(0.42f, 0.48f, 0.45f, 0.53f, 0.50f, 0.57f, 0.54f, 0.61f, 0.58f, 0.55f, 0.63f, 0.67f, 0.62f, 0.70f, 0.66f, 0.73f, 0.69f, 0.76f, 0.72f, 0.79f, 0.74f, 0.82f, 0.78f, 0.85f)
    Canvas(modifier = modifier) {
        val gridColor = Color(0xFF29313D)
        for (i in 1..4) {
            val y = size.height * i / 5f
            drawLine(gridColor, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), strokeWidth = 1.dp.toPx())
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
            drawLine(color, androidx.compose.ui.geometry.Offset(x, yHigh), androidx.compose.ui.geometry.Offset(x, yLow), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color, androidx.compose.ui.geometry.Offset(x, yOpen), androidx.compose.ui.geometry.Offset(x, yClose), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Square)
        }
    }
}


private fun parseCandleRows(input: String): Pair<List<Candle>, String> {
    val result = mutableListOf<Candle>()
    var generatedTime = 1L
    input.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.forEachIndexed { index, line ->
        val parts = line.split(',', ';', ' ').filter { it.isNotBlank() }
        val numbers = parts.map { it.toDoubleOrNull() }
        if (numbers.any { it == null }) return emptyList<Candle>() to "Format angka salah pada baris ${index + 1}."
        val values = numbers.filterNotNull()
        val candle = when (values.size) {
            4 -> Candle(generatedTime++, values[0], values[1], values[2], values[3])
            5 -> Candle(values[0].toLong(), values[1], values[2], values[3], values[4])
            6 -> Candle(values[0].toLong(), values[1], values[2], values[3], values[4], values[5].toLong())
            else -> return emptyList<Candle>() to "Baris ${index + 1}: perlu 4, 5, atau 6 kolom."
        }
        if (!candle.isValid()) return emptyList<Candle>() to "OHLC tidak valid pada baris ${index + 1}. Periksa High dan Low."
        result += candle
    }
    if (result.isEmpty()) return emptyList<Candle>() to "Belum ada data candle yang dimasukkan."
    return result.sortedBy { it.time } to ""
}
