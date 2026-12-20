package id.a72.oneui

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.ApplicationExitInfo
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { A72LauncherApp() }
    }
}

data class AppEntry(val label: String, val packageName: String, val activityName: String, val icon: android.graphics.drawable.Drawable)

data class WeatherInfo(val temperature: String, val description: String, val city: String)

@Composable
fun A72LauncherApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("a72_launcher", Context.MODE_PRIVATE) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var drawer by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
    var weather by remember { mutableStateOf<WeatherInfo?>(null) }
    var weatherMessage by remember { mutableStateOf("Aktifkan lokasi untuk melihat cuaca") }
    val scope = rememberCoroutineScope()

    fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        apps = resolved.mapNotNull { ri: ResolveInfo ->
            val ai = ri.activityInfo ?: return@mapNotNull null
            if (ai.packageName == context.packageName) return@mapNotNull null
            AppEntry(ri.loadLabel(context.packageManager).toString(), ai.packageName, ai.name, ri.loadIcon(context.packageManager))
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    suspend fun getWeather(location: Location) {
        try {
            val result = withContext(Dispatchers.IO) {
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}&current=temperature_2m,weather_code&timezone=auto")
                val json = JSONObject(url.readText())
                val current = json.getJSONObject("current")
                val temp = current.getDouble("temperature_2m").toInt()
                val code = current.getInt("weather_code")
                val desc = when (code) { 0 -> "Cerah"; 1,2 -> "Cerah berawan"; 3 -> "Berawan"; 45,48 -> "Berkabut"; in 51..67 -> "Hujan ringan"; in 71..77 -> "Bersalju"; in 80..82 -> "Hujan"; in 95..99 -> "Badai petir"; else -> "Kondisi berubah" }
                WeatherInfo("$temp°", desc, "Lokasi Anda")
            }
            weather = result
            weatherMessage = ""
        } catch (_: Exception) { weatherMessage = "Cuaca belum dapat dimuat" }
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) {
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                if (loc != null) scope.launch { getWeather(loc) } else weatherMessage = "Lokasi belum tersedia. Coba lagi di luar ruangan."
            } catch (_: SecurityException) { weatherMessage = "Izin lokasi belum diberikan" }
        } else weatherMessage = "Izin lokasi diperlukan untuk cuaca"
    }

    LaunchedEffect(Unit) { loadApps() }
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (dark) darkColorScheme() else lightColorScheme()
    }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(modifier = Modifier.fillMaxSize().pointerInput(drawer, settings) {
                var total = 0f
                detectVerticalDragGestures(onVerticalDrag = { _, drag -> total += drag }, onDragEnd = {
                    if (total < -55) drawer = true
                    if (total > 75 && drawer) drawer = false
                    total = 0f
                })
            }) {
                if (!settings && !drawer) {
                    HomeScreen(
                        weather = weather,
                        weatherMessage = weatherMessage,
                        onWeather = { locationPermission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) },
                        onDrawer = { drawer = true },
                        onSettings = { settings = true },
                        apps = apps
                    )
                }
                AnimatedVisibility(visible = drawer, enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(tween(180)), exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(tween(140))) {
                    AppDrawer(apps = apps, search = search, onSearch = { search = it }, onBack = { drawer = false }, onLaunch = { entry ->
                        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(entry.packageName, entry.activityName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(i) }
                    })
                }
                if (settings) LauncherSettings(dark = dark, onDark = { dark = it; prefs.edit().putBoolean("dark", it).apply() }, onBack = { settings = false })
            }
        }
    }
}

@Composable
private fun HomeScreen(weather: WeatherInfo?, weatherMessage: String, onWeather: () -> Unit, onDrawer: () -> Unit, onSettings: () -> Unit, apps: List<AppEntry>) {
    val context = LocalContext.current
    var time by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { time = Date(); delay(1000) } }
    val clock = remember(time) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(time) }
    val date = remember(time) { SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID")).format(time) }
    val preferred = apps.filter { it.label.lowercase() in listOf("telepon", "pesan", "kamera", "galeri", "chrome", "whatsapp", "youtube", "pengaturan") }.take(4)
    val featured = if (preferred.isNotEmpty()) preferred else apps.take(4)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 30.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(clock, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                    Text(date.replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Pengaturan launcher") }
            }
            Spacer(Modifier.height(24.dp))
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth().clickable { onWeather() }) {
                Row(Modifier.padding(20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WbCloudy, null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Cuaca", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(weather?.let { "${it.description} • ${it.city}" } ?: weatherMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Text(weather?.temperature ?: "--°", fontSize = 30.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Geser ke atas untuk semua aplikasi", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(vertical = 14.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                featured.take(4).forEach { entry -> AppIcon(entry, onClick = { launchApp(context, entry) }, compact = true) }
                if (featured.isEmpty()) IconButton(onClick = onDrawer) { Icon(Icons.Default.Apps, "Semua aplikasi") }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Box(Modifier.width(108.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .35f))) }
        }
    }
}

private fun launchApp(context: Context, entry: AppEntry) {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(entry.packageName, entry.activityName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Composable
private fun AppIcon(entry: AppEntry, onClick: () -> Unit, compact: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(if (compact) 58.dp else 76.dp).clickable(onClick = onClick).padding(vertical = 5.dp)) {
        androidx.compose.ui.viewinterop.AndroidView(factory = { ctx -> android.widget.ImageView(ctx).apply { setImageDrawable(entry.icon); scaleType = android.widget.ImageView.ScaleType.FIT_CENTER } }, modifier = Modifier.size(if (compact) 42.dp else 48.dp))
        if (!compact) Text(entry.label, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AppDrawer(apps: List<AppEntry>, search: String, onSearch: (String) -> Unit, onBack: () -> Unit, onLaunch: (AppEntry) -> Unit) {
    val filtered = apps.filter { it.label.contains(search, ignoreCase = true) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(top = 28.dp, start = 18.dp, end = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Kembali") }
            Text("Aplikasi", fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), placeholder = { Text("Cari aplikasi") }, leadingIcon = { Icon(Icons.Default.Search, null) }, trailingIcon = { if (search.isNotEmpty()) IconButton(onClick = { onSearch("") }) { Icon(Icons.Default.Close, "Hapus") } }, shape = RoundedCornerShape(22.dp), singleLine = true)
        LazyVerticalGrid(columns = GridCells.Fixed(4), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.packageName }) { app -> AppIcon(app, onClick = { onLaunch(app) }) }
        }
    }
}

@Composable
private fun LauncherSettings(dark: Boolean, onDark: (Boolean) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Kembali") }
            Text("Pengaturan launcher", fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(22.dp))
        Card(shape = RoundedCornerShape(24.dp)) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DarkMode, null)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Text("Mode gelap", fontWeight = FontWeight.Medium); Text("Aktifkan tampilan gelap launcher", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Switch(checked = dark, onCheckedChange = onDark)
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("Warna dinamis", fontWeight = FontWeight.Medium)
                Text("Warna mengikuti palet wallpaper perangkat (Android 12+).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("A72 One UI Launcher • Versi 1.0.0", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
