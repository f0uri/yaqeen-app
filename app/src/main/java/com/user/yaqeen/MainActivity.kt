@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.user.yaqeen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.user.yaqeen.account.GoogleSync
import com.user.yaqeen.adhan.AdhanScheduler
import com.user.yaqeen.data.AthkarCategory
import com.user.yaqeen.data.BundledData
import com.user.yaqeen.data.Prefs
import com.user.yaqeen.data.Surah
import com.user.yaqeen.ota.OtaManager
import com.user.yaqeen.ota.UpdateInfo
import com.user.yaqeen.prayer.CalcMethod
import com.user.yaqeen.prayer.PrayerCalc
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * UI replicated from the approved preview (hykl-ttbyq-mslm.html).
 * Exact CSS values: burgundy is the load default; cream bg #FAF4EC,
 * surface #FFFDF8, surface2 #F4E9DC, blush #F6E3E0/#EDCBC6,
 * primary #6B1229, primary2 #7A1E35, deep #470B1B, ink #2B161C,
 * muted #8A6E72, line rgba(107,18,41,.12), gold #C49A3F.
 * Screens padded 20dp sides / 132dp bottom, cards radius 30,
 * prayer card radius 36, capsule glass blur 22 + fitted droplet.
 */
private data class Palette(
    val bg: Color, val surface: Color, val surface2: Color,
    val mint: Color, val mint2: Color, val primary: Color,
    val primary2: Color, val deep: Color, val ink: Color,
    val muted: Color, val line: Color, val glass: Color,
    val glassLine: Color = Color.White.copy(alpha = 0.75f)
)

private val Gold = Color(0xFFC49A3F)

private val Palettes = mapOf(
    "burgundy" to Palette(
        Color(0xFFFAF4EC), Color(0xFFFFFDF8), Color(0xFFF4E9DC),
        Color(0xFFF6E3E0), Color(0xFFEDCBC6), Color(0xFF6B1229),
        Color(0xFF7A1E35), Color(0xFF470B1B), Color(0xFF2B161C),
        Color(0xFF8A6E72), Color(0xFF6B1229).copy(alpha = 0.12f),
        Color(0xFFFFFBF6).copy(alpha = 0.58f)
    ),
    "green" to Palette(
        Color(0xFFFAF6EE), Color(0xFFFFFDF7), Color(0xFFF3EDDD),
        Color(0xFFE2EFE1), Color(0xFFCFE6CF), Color(0xFF0B5D2E),
        Color(0xFF0E7A3E), Color(0xFF083F20), Color(0xFF16241B),
        Color(0xFF6E7D6F), Color(0xFF0B5D2E).copy(alpha = 0.10f),
        Color(0xFFFFFDF7).copy(alpha = 0.58f)
    ),
    "night" to Palette(
        Color(0xFF0C1610), Color(0xFF152219), Color(0xFF1B2C20),
        Color(0xFF1D3325), Color(0xFF274433), Color(0xFF2FA862),
        Color(0xFF3BC476), Color(0xFF0A2E1B), Color(0xFFEDF5EE),
        Color(0xFF93A896), Color.White.copy(alpha = 0.09f),
        Color(0xFF152219).copy(alpha = 0.55f),
        Color.White.copy(alpha = 0.16f)
    ),
    "sand" to Palette(
        Color(0xFFF8F0DF), Color(0xFFFFFBF1), Color(0xFFF1E4C8),
        Color(0xFFF0E3C4), Color(0xFFE6D3A8), Color(0xFF8A5A1B),
        Color(0xFFA96F22), Color(0xFF5E3D10), Color(0xFF2A2013),
        Color(0xFF8A7A5C), Color(0xFF8A5A1B).copy(alpha = 0.14f),
        Color(0xFFFFFDF7).copy(alpha = 0.58f)
    ),
    "sea" to Palette(
        Color(0xFFEFF4F2), Color(0xFFFBFEFD), Color(0xFFDFECEA),
        Color(0xFFDCEEEB), Color(0xFFC2DFDB), Color(0xFF0C5A63),
        Color(0xFF0E7580), Color(0xFF073F45), Color(0xFF12262A),
        Color(0xFF688084), Color(0xFF0C5A63).copy(alpha = 0.12f),
        Color(0xFFFFFDF7).copy(alpha = 0.58f)
    )
)

private val LocalPalette = compositionLocalOf { Palettes.getValue("burgundy") }

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Filled.Home),
    QURAN("القرآن", Icons.AutoMirrored.Filled.MenuBook),
    ATHKAR("الأذكار", Icons.Filled.BubbleChart),
    HADITH("الحديث", Icons.Filled.AutoStories),
    SETTINGS("حسابي", Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdhanScheduler.ensureChannel(this)
        AdhanScheduler.scheduleNext(this)
        setContent { YaqeenApp() }
    }
}

@Composable
private fun YaqeenApp() {
    val context = LocalContext.current
    var theme by remember { mutableStateOf(Prefs.theme(context)) }
    val palette = Palettes[theme] ?: Palettes.getValue("burgundy")
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = palette.primary, background = palette.bg,
            surface = palette.surface, onBackground = palette.ink,
            onSurface = palette.ink
        )
    ) {
        CompositionLocalProvider(
            LocalPalette provides palette,
            androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Rtl
        ) {
            AppContent(theme = theme, onThemeChange = {
                theme = it; Prefs.setTheme(context, it)
                Prefs.setDarkTheme(context, it == "night")
            })
        }
    }
}

@Composable
private fun AppContent(theme: String, onThemeChange: (String) -> Unit) {
    val context = LocalContext.current
    val p = LocalPalette.current
    var tab by remember { mutableStateOf(Tab.HOME) }
    var openSurah by remember { mutableStateOf<Int?>(null) }
    var openAthkar by remember { mutableStateOf<Int?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var surahs by remember { mutableStateOf<List<Surah>>(emptyList()) }
    var athkar by remember { mutableStateOf<List<AthkarCategory>>(emptyList()) }
    var dataError by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        runCatching {
            surahs = BundledData.quran(context)
            athkar = BundledData.athkar(context)
        }.onFailure { dataError = true }
        update = OtaManager.check()
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        // Preview body radial glows: blush top-end, sand bottom-start.
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(p.mint2.copy(alpha = 0.85f), Color.Transparent),
                    center = Offset(size.width * 0.92f, -size.height * 0.08f),
                    radius = size.width * 1.15f
                ), radius = size.width * 1.15f,
                center = Offset(size.width * 0.92f, -size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFEFE3C4).copy(alpha = 0.8f), Color.Transparent),
                    center = Offset(0f, size.height * 1.05f),
                    radius = size.width * 1.05f
                ), radius = size.width * 1.05f,
                center = Offset(0f, size.height * 1.05f)
            )
        }
        when {
            openSurah != null -> ReaderScreen(
                surah = surahs.firstOrNull { it.number == openSurah },
                onBack = { openSurah = null }
            )
            openAthkar != null -> AthkarCounterScreen(
                category = athkar.firstOrNull { it.id == openAthkar },
                onBack = { openAthkar = null }
            )
            else -> when (tab) {
                Tab.HOME -> HomeScreen(surahs, athkar, dataError,
                    onOpenSurah = { openSurah = it },
                    onOpenAthkar = { openAthkar = it },
                    onTab = { tab = it })
                Tab.QURAN -> QuranScreen(surahs, dataError) { openSurah = it }
                Tab.ATHKAR -> AthkarScreen(athkar, dataError) { openAthkar = it }
                Tab.HADITH -> HadithScreen()
                Tab.SETTINGS -> SettingsScreen(theme, onThemeChange, update,
                    onUpdateFound = { update = it })
            }
        }
        if (openSurah == null && openAthkar == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                GlassNavigator(tab, onTab = { tab = it }, onSearch = { searchOpen = true })
            }
        }
        if (searchOpen) {
            SearchSheet(surahs, athkar,
                onDismiss = { searchOpen = false },
                onSurah = { searchOpen = false; openSurah = it },
                onAthkar = { searchOpen = false; openAthkar = it })
        }
    }
}

@Composable
private fun Modifier.noIndicationClick(onClick: () -> Unit): Modifier = this.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null, onClick = onClick
)

@Composable
private fun PreviewCard(
    modifier: Modifier = Modifier, radius: Int = 30,
    onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit
) {
    val p = LocalPalette.current
    var m = modifier.shadow(10.dp, RoundedCornerShape(radius.dp))
        .clip(RoundedCornerShape(radius.dp))
        .background(p.surface)
        .border(1.dp, p.line, RoundedCornerShape(radius.dp))
    if (onClick != null) m = m.noIndicationClick(onClick)
    Box(m, content = content)
}

@Composable
private fun SectionHead(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.ink,
            modifier = Modifier.weight(1f))
        if (action != null) {
            Text(action, color = p.primary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .noIndicationClick { onAction?.invoke() }
                    .padding(horizontal = 8.dp, vertical = 6.dp))
        }
    }
}

@Composable
private fun PageTitle(title: String, sub: String) {
    val p = LocalPalette.current
    Column {
        Text(title, fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 39.sp,
            color = p.ink, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
        Text(sub, color = p.muted, fontSize = 14.5.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 18.dp))
    }
}

@Composable
private fun SearchField(value: String, placeholder: String, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().height(56.dp)
            .shadow(8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp)).background(p.surface)
            .border(1.dp, p.line, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = p.muted,
            modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = p.muted, fontSize = 15.5.sp)
            BasicTextField(value, onChange, singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = p.ink, fontSize = 15.5.sp),
                modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Preview navbar: bottom 14, gap 11, padding 0 16; capsule padding 6,
 * radius 999, glass blur 22 saturate 1.7, 1dp glass-line border;
 * droplet top/bottom 6, fitted to tab width, drop gradient + highlight;
 * tab padding 8 13 7, icon 23, label 11.5 bold; search island 62 circle.
 */
@Composable
private fun GlassNavigator(selected: Tab, onTab: (Tab) -> Unit, onSearch: () -> Unit) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val tabBounds = remember { mutableStateMapOf<Tab, Pair<Float, Float>>() }
    val bounds = tabBounds[selected]
    var capsuleW by remember { mutableFloatStateOf(0f) }
    val targetX = if (bounds != null && capsuleW > 0f)
        capsuleW - with(density) { 12.dp.toPx() } - bounds.first - bounds.second else 0f
    val dropletX by animateFloatAsState(targetX,
        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow), label = "dropletX")
    val dropletW by animateFloatAsState(bounds?.second ?: 0f,
        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow), label = "dropletW")

    Row(
        Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            Modifier.weight(1f).height(74.dp)
                .onSizeChanged { capsuleW = it.width.toFloat() }
                .shadow(22.dp, RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .background(p.glass)
                .border(1.dp, p.glassLine, RoundedCornerShape(999.dp))
                .padding(6.dp)
        ) {
            if (dropletW > 0f) {
                Box(
                    Modifier.offset { IntOffset(dropletX.roundToInt(), 0) }
                        .width(with(density) { dropletW.toDp() })
                        .height(62.dp)
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.linearGradient(listOf(
                            Color.White.copy(alpha = 0.85f),
                            p.mint2.copy(alpha = 0.55f),
                            p.primary.copy(alpha = 0.16f))))
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                ) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight(0.38f)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.verticalGradient(listOf(
                            Color.White.copy(alpha = 0.85f), Color.Transparent))))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Tab.entries.forEach { item ->
                    val on = item == selected
                    Column(
                        Modifier.onGloballyPositioned { coords ->
                                tabBounds[item] = coords.positionInParent().x to
                                    coords.size.width.toFloat()
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .noIndicationClick { onTab(item) }
                            .padding(horizontal = 13.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Icon(item.icon, contentDescription = item.label,
                            tint = if (on) p.primary else p.muted,
                            modifier = Modifier.size(23.dp)
                                .graphicsLayer {
                                    if (on) { scaleX = 1.08f; scaleY = 1.08f
                                        translationY = -2f }
                                })
                        Text(item.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                            lineHeight = 14.sp, color = if (on) p.primary else p.muted,
                            maxLines = 1)
                    }
                }
            }
        }
        Box(
            Modifier.size(74.dp)
                .shadow(22.dp, CircleShape).clip(CircleShape)
                .background(p.glass)
                .border(1.dp, p.glassLine, CircleShape)
                .noIndicationClick(onSearch),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Search, contentDescription = "بحث", tint = p.primary,
                modifier = Modifier.size(25.dp))
        }
    }
}

private fun hijriMonthName(month: Int): String = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
).getOrElse(month - 1) { "" }

@Composable
private fun HomeScreen(
    surahs: List<Surah>, athkar: List<AthkarCategory>, dataError: Boolean,
    onOpenSurah: (Int) -> Unit, onOpenAthkar: (Int) -> Unit, onTab: (Tab) -> Unit
) {
    val context = LocalContext.current
    val p = LocalPalette.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }
    val zone = ZoneId.of("Africa/Casablanca")
    val method = Prefs.method(context)
    val hanafi = Prefs.hanafiAsr(context)
    var lat by remember { mutableStateOf(Prefs.latitude(context)) }
    var lng by remember { mutableStateOf(Prefs.longitude(context)) }
    var city by remember { mutableStateOf(Prefs.cityLabel(context)) }
    var accountEmail by remember { mutableStateOf(Prefs.accountEmail(context)) }
    var accountName by remember { mutableStateOf(Prefs.accountName(context)) }
    var syncing by remember { mutableStateOf(false) }
    fun toast(msg: String) = android.widget.Toast.makeText(
        context, msg, android.widget.Toast.LENGTH_SHORT).show()
    fun runSync() {
        if (syncing) return
        syncing = true
        scope.launch {
            val ok = GoogleSync.sync(context)
            syncing = false
            if (ok) {
                onThemeChange(Prefs.theme(context))
                method = Prefs.method(context); hanafi = Prefs.hanafiAsr(context)
                adhan = Prefs.adhanEnabled(context); city = Prefs.cityLabel(context)
                toast("تمت مزامنة تقدمك")
            } else toast("تعذرت المزامنة، تحقق من الاتصال")
        }
    }
    val signInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        runCatching {
            com.google.android.gms.auth.api.signin.GoogleSignIn
                .getSignedInAccountFromIntent(result.data)
                .getResult(com.google.android.gms.common.api.ApiException::class.java)
        }.onSuccess { account ->
            Prefs.setAccount(context, account.email, account.displayName)
            accountEmail = account.email; accountName = account.displayName
            toast("مرحباً بك، جارٍ نقل تقدمك")
            runSync()
        }.onFailure { toast("لم يكتمل تسجيل الدخول") }
    }
    val today = remember(now.toLocalDate(), method, hanafi, lat, lng) {
        PrayerCalc.compute(now.toLocalDate(), lat, lng, zone, method, hanafi)
    }
    val next = remember(now, method, hanafi, lat, lng) {
        PrayerCalc.next(now, lat, lng, zone, method, hanafi)
    }
    val remaining = Duration.between(now, next.second)
    val countdown = String.format(Locale.US, "%d:%02d:%02d",
        remaining.toHours(), remaining.toMinutes() % 60, remaining.seconds % 60)
    // Ring fraction: elapsed share of the gap since the previous prayer (approx 6h cap).
    val ringFraction = (1f - (remaining.seconds / (6f * 3600f))).coerceIn(0f, 1f)
    val hijri = remember(now.toLocalDate()) {
        val h = HijrahDate.from(now.toLocalDate())
        "${h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)} " +
            hijriMonthName(h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)) +
            " ${h.get(java.time.temporal.ChronoField.YEAR_OF_ERA)} هـ"
    }
    val greg = remember(now.toLocalDate()) {
        now.toLocalDate().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ar")))
    }
    val lastSurah = surahs.firstOrNull { it.number == Prefs.lastSurah(context) }
    val daily = remember(surahs, now.toLocalDate()) {
        if (surahs.isEmpty()) null else {
            var idx = now.toLocalDate().dayOfYear * 37 % 6236
            var found: Pair<Surah, Int>? = null
            for (s in surahs) {
                if (idx < s.ayahs.size) { found = s to idx; break }
                idx -= s.ayahs.size
            }
            found
        }
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            runCatching {
                val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE)
                    as LocationManager
                val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (loc != null) {
                    Prefs.setLocation(context, loc.latitude, loc.longitude, "موقعي")
                    lat = loc.latitude; lng = loc.longitude; city = "موقعي"
                    AdhanScheduler.scheduleNext(context)
                }
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("السلام عليكم ورحمة الله", fontSize = 15.sp,
                        color = p.muted, fontWeight = FontWeight.SemiBold)
                    Text("أهلاً بك", fontSize = 32.sp, fontWeight = FontWeight.Bold,
                        lineHeight = 38.sp, color = p.ink,
                        modifier = Modifier.padding(top = 2.dp))
                    Row(Modifier.padding(top = 6.dp)) {
                        Text(hijri, color = p.primary, fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold)
                        Text(" · $greg", color = p.muted, fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        Modifier.padding(top = 10.dp).clip(RoundedCornerShape(999.dp))
                            .background(p.mint).border(1.dp, p.line, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(p.primary2))
                        Spacer(Modifier.width(8.dp))
                        Text("يعمل دون إنترنت", color = p.primary, fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    Modifier.size(48.dp).shadow(8.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp)).background(p.surface)
                        .border(1.dp, p.line, RoundedCornerShape(18.dp))
                        .noIndicationClick { onTab(Tab.SETTINGS) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = "التنبيهات",
                        tint = p.ink, modifier = Modifier.size(22.dp))
                    Box(Modifier.align(Alignment.TopStart).padding(10.dp)
                        .size(8.dp).clip(CircleShape).background(Color(0xFFD9534F))
                        .border(2.dp, p.surface, CircleShape))
                }
            }
        }
        item {
            // prayer-card: margin-top 20, radius 36, padding 24 22 20,
            // radial highlight + linear 150deg primary2 -> deep 78%.
            Box(
                Modifier.fillMaxWidth().padding(top = 20.dp)
                    .shadow(18.dp, RoundedCornerShape(36.dp))
                    .clip(RoundedCornerShape(36.dp))
                    .background(Brush.linearGradient(
                        0f to p.primary2, 0.78f to p.deep, 1f to p.deep))
            ) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 1.05f, -size.height * 0.15f),
                            radius = size.width * 0.75f),
                        radius = size.width * 0.75f,
                        center = Offset(size.width * 1.05f, -size.height * 0.15f))
                    // ::after concentric circles bottom-end
                    val c = Offset(size.width - 45.dp.toPx(), size.height + 5.dp.toPx())
                    drawCircle(Color.White.copy(alpha = 0.03f), 171.dp.toPx(), c)
                    drawCircle(Color.White.copy(alpha = 0.04f), 141.dp.toPx(), c)
                    drawCircle(Color.White.copy(alpha = 0.14f), 115.dp.toPx(), c,
                        style = Stroke(1.5.dp.toPx()))
                }
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 20.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null,
                            tint = Color(0xFFFBF0EC).copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("الصلاة القادمة", color = Color(0xFFFBF0EC).copy(alpha = 0.85f),
                            fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        Row(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Place, contentDescription = null,
                                tint = Color(0xFFFBF0EC), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(city, color = Color(0xFFFBF0EC), fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(next.first, color = Color(0xFFFBF0EC), fontSize = 44.sp,
                                fontWeight = FontWeight.Bold, lineHeight = 48.sp)
                            Text(next.second.format(DateTimeFormatter.ofPattern("HH:mm")),
                                color = Color(0xFFFBF0EC).copy(alpha = 0.9f),
                                fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp))
                        }
                        Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(104.dp)) {
                                val stroke = 7.dp.toPx()
                                val inset = stroke / 2
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(Color.White.copy(alpha = 0.18f), 0f, 360f, false,
                                    topLeft = Offset(inset, inset), size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round))
                                drawArc(Color(0xFFFFE9A8), -90f, 360f * ringFraction, false,
                                    topLeft = Offset(inset, inset), size = arcSize,
                                    style = Stroke(stroke, cap = StrokeCap.Round))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(countdown, color = Color(0xFFFBF0EC), fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold)
                                Text("متبقٍّ", color = Color(0xFFFBF0EC).copy(alpha = 0.85f),
                                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 20.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(24.dp))
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    ) {
                        today.list().forEach { (name, time) ->
                            val isNext = name == next.first
                            val done = LocalDateTime.of(now.toLocalDate(), time).isBefore(now) && !isNext
                            Column(
                                Modifier.weight(1f)
                                    .graphicsLayer { alpha = if (isNext || done) 1f else 0.55f },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    color = if (isNext) Color(0xFFFFE9A8) else Color(0xFFFBF0EC))
                                Text(time.format(DateTimeFormatter.ofPattern("HH:mm")),
                                    fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFBF0EC),
                                    modifier = Modifier.padding(top = 3.dp))
                                Box(Modifier.padding(top = 8.dp).size(7.dp).clip(CircleShape)
                                    .background(when {
                                        isNext -> Color(0xFFFFE9A8)
                                        done -> Color(0xFFE8C97A)
                                        else -> Color.White.copy(alpha = 0.4f)
                                    }))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f),
                                    RoundedCornerShape(999.dp))
                                .noIndicationClick {
                                    locationLauncher.launch(arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION))
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Place, contentDescription = null,
                                tint = Color(0xFFFBF0EC), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("استعمل موقعي", color = Color(0xFFFBF0EC),
                                fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("محسوبة على الجهاز · تعمل دون إنترنت",
                            color = Color(0xFFFBF0EC).copy(alpha = 0.85f),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (dataError) item { ErrorCard() }
        item {
            // continue-card: margin-top 16, padding 20, medal 64 radius 22, go 44.
            PreviewCard(Modifier.fillMaxWidth().padding(top = 16.dp),
                onClick = { lastSurah?.let { onOpenSurah(it.number) } ?: onTab(Tab.QURAN) }) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(64.dp).clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(p.mint, p.mint2)))
                            .border(1.dp, p.line, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("۞", color = p.primary, fontSize = 24.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تابع القراءة", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = p.ink)
                        Text(
                            if (lastSurah != null)
                                "${lastSurah.name} · الآية ${Prefs.lastAyah(context)} من ${lastSurah.ayahs.size} آية"
                            else "اختر سورة من المصحف للبدء",
                            color = p.muted, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 3.dp, bottom = 10.dp))
                        ProgressBar(
                            if (lastSurah != null)
                                Prefs.lastAyah(context).toFloat() / lastSurah.ayahs.size else 0f)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(44.dp).clip(CircleShape).background(p.primary),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = null,
                            tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        item { SectionHead("استمع", "كل القرّاء") { onTab(Tab.QURAN) } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ReciterCard(Modifier.weight(1f), "مشاري راشد العفاسي") { onTab(Tab.QURAN) }
                ReciterCard(Modifier.weight(1f), "سعود الشريم") { onTab(Tab.QURAN) }
            }
        }
        item { SectionHead("أذكار اليوم", "الكل") { onTab(Tab.ATHKAR) } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ShortcutCard(Modifier.weight(1f), morning = true,
                    title = "أذكار الصباح", sub = "ابدأ يومك بالذكر\nمن حصن المسلم",
                    icon = Icons.Filled.WbSunny) {
                    athkar.firstOrNull { it.id == 27 }?.let { onOpenAthkar(it.id) }
                        ?: onTab(Tab.ATHKAR)
                }
                ShortcutCard(Modifier.weight(1f), morning = false,
                    title = "أذكار المساء", sub = "اختم يومك بالطمأنينة\nمن حصن المسلم",
                    icon = Icons.Filled.NightsStay) {
                    athkar.firstOrNull { it.id == 27 }?.let { onOpenAthkar(it.id) }
                        ?: onTab(Tab.ATHKAR)
                }
            }
        }
        item { SectionHead("آية اليوم") }
        if (daily != null) item {
            PreviewCard(Modifier.fillMaxWidth(),
                onClick = { onOpenSurah(daily.first.number) }) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("۞", color = Gold.copy(alpha = 0.7f), fontSize = 26.sp,
                        modifier = Modifier.align(Alignment.Start))
                    Text("من ${daily.first.name}", color = p.primary, fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold)
                    Text(daily.first.ayahs[daily.second], fontSize = 30.sp,
                        lineHeight = 57.sp, fontWeight = FontWeight.Bold, color = p.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                    Text("${daily.first.name} · ${daily.second + 1}", color = p.muted,
                        fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { SectionHead("ختمتي", "المصحف") { onTab(Tab.QURAN) } }
        item {
            val pct = if (surahs.isEmpty()) 0f else {
                val read = surahs.takeWhile { it.number < Prefs.lastSurah(context) }
                    .sumOf { it.ayahs.size } + Prefs.lastAyah(context)
                (read.toFloat() / 6236f).coerceIn(0f, 1f)
            }
            PreviewCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ختمة هذا الشهر", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            color = p.ink)
                        Text("أنجزت ${(pct * 30).roundToInt()} جزءاً من 30",
                            color = p.muted, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                        ProgressBar(pct)
                    }
                    Spacer(Modifier.width(16.dp))
                    Text("${(pct * 100).roundToInt()}%", color = p.primary, fontSize = 26.sp,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
        .background(p.surface2)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.horizontalGradient(listOf(p.primary2, p.primary))))
    }
}

@Composable
private fun ReciterCard(modifier: Modifier, name: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    PreviewCard(modifier, radius = 28, onClick = onClick) {
        Column(Modifier.padding(18.dp)) {
            Box(Modifier.size(52.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                .background(Brush.linearGradient(listOf(p.primary2, p.deep))),
                contentAlignment = Alignment.Center) {
                Text(name.take(1), color = Color.White, fontSize = 21.sp,
                    fontWeight = FontWeight.Bold)
            }
            Text(name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.ink,
                lineHeight = 24.sp, modifier = Modifier.padding(top = 12.dp))
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = p.primary,
                    modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("استمع الآن", color = p.muted, fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ShortcutCard(modifier: Modifier, morning: Boolean, title: String,
                         sub: String, icon: ImageVector, onClick: () -> Unit) {
    val bg = if (morning) Brush.linearGradient(listOf(Color(0xFFFFF3D6), Color(0xFFFFE7B3)))
             else Brush.linearGradient(listOf(Color(0xFF22335C), Color(0xFF141F3D)))
    val fg = if (morning) Color(0xFF4A3510) else Color(0xFFEDF1FF)
    val subColor = if (morning) Color(0xFF8A6D33) else Color(0xFFA9B6DC)
    Box(modifier.clip(RoundedCornerShape(30.dp)).background(bg)
        .border(1.dp, if (morning) Gold.copy(alpha = 0.25f)
                      else Color.White.copy(alpha = 0.1f), RoundedCornerShape(30.dp))
        .noIndicationClick(onClick)) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
            Box(Modifier.size(50.dp).clip(RoundedCornerShape(17.dp))
                .background(if (morning) Color.White.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title,
                    tint = if (morning) Color(0xFFB57E14) else Color(0xFFFFE9A8),
                    modifier = Modifier.size(22.dp))
            }
            Text(title, fontSize = 17.5.sp, fontWeight = FontWeight.Bold, color = fg,
                modifier = Modifier.padding(top = 12.dp))
            Text(sub, fontSize = 13.sp, color = subColor, fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun ErrorCard() {
    val p = LocalPalette.current
    PreviewCard(Modifier.fillMaxWidth().padding(top = 16.dp), radius = 24) {
        Text("تعذر الاتصال بالخادم", Modifier.fillMaxWidth().padding(20.dp),
            textAlign = TextAlign.Center, color = p.ink, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuranScreen(surahs: List<Surah>, dataError: Boolean, onOpen: (Int) -> Unit) {
    val p = LocalPalette.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(surahs, query) {
        if (query.isBlank()) surahs else surahs.filter {
            it.name.contains(query) || it.english.contains(query, true) ||
                it.number.toString() == query.trim()
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        item { PageTitle("القرآن الكريم", "114 سورة · رواية حفص عن عاصم") }
        item { SearchField(query, "ابحث عن سورة…") { query = it } }
        item {
            // tilawah-banner: margin-top 16, radius 32, padding 22, mic 52.
            Box(Modifier.fillMaxWidth().padding(top = 16.dp)
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.linearGradient(listOf(p.primary2, p.deep)))) {
                Column(Modifier.padding(22.dp)) {
                    Text("تلاوة — سمّع وصحّح", color = Color(0xFFFBF0EC), fontSize = 21.sp,
                        fontWeight = FontWeight.Bold)
                    Text("اقرأ بصوتك، والتطبيق يخفي الآية ويتابع نطقك كلمة بكلمة على جهازك.",
                        color = Color(0xFFFBF0EC).copy(alpha = 0.88f), fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold, lineHeight = 22.sp,
                        modifier = Modifier.fillMaxWidth(0.82f).padding(top = 5.dp))
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(52.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Mic, contentDescription = null,
                        tint = Color(0xFFFBF0EC), modifier = Modifier.size(22.dp))
                }
            }
        }
        item {
            PreviewCard(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Row(Modifier.padding(20.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(p.mint),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = p.primary,
                            modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("الاستعمال دون إنترنت", fontSize = 17.sp,
                            fontWeight = FontWeight.Bold, color = p.ink)
                        Text("القرآن الكريم كاملاً وأذكار حصن المسلم داخل التطبيق، اقرأ دون أي اتصال.",
                            color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            lineHeight = 21.sp, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
        item { SectionHead("السور", "بالأجزاء") { } }
        if (dataError) item { ErrorCard() }
        items(filtered, key = { it.number }) { surah ->
            // surah-item: height 82, padding 0 17, gap 15, radius 26, list gap 11.
            PreviewCard(Modifier.fillMaxWidth().padding(bottom = 11.dp), radius = 26,
                onClick = { onOpen(surah.number) }) {
                Row(Modifier.fillMaxWidth().height(82.dp).padding(horizontal = 17.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(50.dp)) {
                            val s = size.minDimension * 0.72f
                            val o = (size.minDimension - s) / 2
                            drawRect(p.mint2, topLeft = Offset(o, o), size = Size(s, s),
                                style = Stroke(1.6.dp.toPx()))
                            // rotated square (8-point star medal)
                            withTransform({ rotate(45f, center) }) {
                                drawRect(p.mint2, topLeft = Offset(o, o), size = Size(s, s),
                                    style = Stroke(1.6.dp.toPx()))
                            }
                        }
                        Text("${surah.number}", color = p.primary, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(15.dp))
                    Column(Modifier.weight(1f)) {
                        Text(surah.english, fontSize = 17.5.sp, fontWeight = FontWeight.Bold,
                            color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${if (surah.revelation == "Meccan") "مكية" else "مدنية"} · ${surah.ayahs.size} آية",
                            color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 2.dp))
                    }
                    Text(surah.name, color = p.primary, fontSize = 23.sp,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
        if (filtered.isEmpty() && surahs.isNotEmpty()) item {
            Text("لا توجد سورة بهذا الاسم", color = p.muted, fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 10.dp))
        }
    }
}

@Composable
private fun ReaderScreen(surah: Surah?, onBack: () -> Unit) {
    val context = LocalContext.current
    val p = LocalPalette.current
    var fontSize by remember { mutableStateOf(27f) }
    LaunchedEffect(surah?.number) {
        surah?.let { Prefs.setLastRead(context, it.number, Prefs.lastAyah(context)
            .coerceIn(1, it.ayahs.size)) }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // sheet-head: padding 20 sides, back-btn 46 circle, title 23, sub 13.
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                .background(p.surface).border(1.dp, p.line, CircleShape)
                .noIndicationClick(onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع",
                    tint = p.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(surah?.name ?: "", fontSize = 23.sp, fontWeight = FontWeight.Bold,
                    color = p.ink)
                Text("${surah?.ayahs?.size ?: 0} آية · ${if (surah?.revelation == "Meccan") "مكية" else "مدنية"}",
                    color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp))
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(p.surface2)
                .noIndicationClick { fontSize = (fontSize - 2f).coerceAtLeast(20f) },
                contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.TextDecrease, contentDescription = "تصغير الخط",
                    tint = p.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(40.dp).clip(CircleShape).background(p.surface2)
                .noIndicationClick { fontSize = (fontSize + 2f).coerceAtMost(40f) },
                contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.TextIncrease, contentDescription = "تكبير الخط",
                    tint = p.primary, modifier = Modifier.size(20.dp))
            }
        }
        if (surah == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = p.primary)
            }
        } else {
            val chunks = remember(surah.number) { surah.ayahs.chunked(10) }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(chunks.size) { chunkIndex ->
                    // mushaf: gradient #FFFDF4 -> #FBF3DC, radius 34,
                    // padding 30 26 24, gold border, inner frame inset 10.
                    Box(Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(34.dp))
                        .clip(RoundedCornerShape(34.dp))
                        .background(Brush.linearGradient(
                            listOf(Color(0xFFFFFDF4), Color(0xFFFBF3DC))))
                        .border(1.dp, Gold.copy(alpha = 0.4f), RoundedCornerShape(34.dp))) {
                        Box(Modifier.matchParentSize().padding(10.dp)
                            .border(1.5.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(26.dp)))
                        Column(Modifier.padding(start = 26.dp, end = 26.dp, top = 30.dp, bottom = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            if (chunkIndex == 0) {
                                Box(Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.55f))
                                    .border(1.5.dp, Gold.copy(alpha = 0.6f),
                                        RoundedCornerShape(999.dp))
                                    .padding(horizontal = 26.dp, vertical = 5.dp)) {
                                    Text("سورة ${surah.name}", color = Color(0xFF7A5A14),
                                        fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                            val text = buildAnnotatedString {
                                chunks[chunkIndex].forEachIndexed { i, ayah ->
                                    append(ayah)
                                    append(" ")
                                    withStyle(SpanStyle(color = Color(0xFFB57E14),
                                        fontSize = (fontSize * 0.78f).sp)) {
                                        append("﴿${chunkIndex * 10 + i + 1}﴾")
                                    }
                                    append(" ")
                                }
                            }
                            Text(text, fontSize = fontSize.sp,
                                lineHeight = (fontSize * 2.15f).sp,
                                fontWeight = FontWeight.Bold, color = Color(0xFF2A2113),
                                textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DhikrCard(
    category: AthkarCategory, index: Int, count: Int,
    onTap: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit, onReset: () -> Unit
) {
    val p = LocalPalette.current
    val item = category.items[index.coerceIn(0, category.items.lastIndex)]
    PreviewCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("يُقال ${item.repeat} ${if (item.repeat == 1) "مرة" else "مرات"}",
                color = p.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().heightIn(min = 104.dp)
                .padding(top = 14.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
                Text(item.text, fontSize = 27.sp, lineHeight = 53.sp,
                    fontWeight = FontWeight.Bold, color = p.ink, textAlign = TextAlign.Center)
            }
            Text("حصن المسلم · ${category.title}", color = p.muted, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 20.dp))
            // tap-ring 196, track mint fill, bar primary stroke 9, center 52.
            Box(Modifier.size(196.dp).clip(CircleShape).noIndicationClick(onTap),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(196.dp)) {
                    drawCircle(p.mint, radius = 88.dp.toPx())
                    val stroke = 9.dp.toPx()
                    val r = 88.dp.toPx()
                    drawArc(p.primary, -90f,
                        360f * (count.toFloat() / item.repeat.coerceAtLeast(1)), false,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2, r * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", color = p.primary, fontSize = 52.sp,
                        fontWeight = FontWeight.Bold, lineHeight = 52.sp)
                    Text("اضغط للعدّ", color = p.muted, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 18.dp).height(7.dp)
                .clip(RoundedCornerShape(999.dp)).background(p.surface2)) {
                Box(Modifier.fillMaxWidth((index + 1).toFloat() / category.items.size)
                    .fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(p.primary))
            }
            Row(Modifier.fillMaxWidth().padding(top = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                NavArrow(Icons.Filled.ChevronRight, "الذكر السابق", index > 0, onPrev)
                Text("${index + 1} من ${category.items.size}", color = p.muted,
                    fontSize = 14.sp, fontWeight = FontWeight.Bold)
                NavArrow(Icons.Filled.Refresh, "البدء من الأول", true, onReset)
                NavArrow(Icons.Filled.ChevronLeft, "الذكر التالي",
                    index < category.items.lastIndex, onNext)
            }
        }
    }
}

@Composable
private fun NavArrow(icon: ImageVector, desc: String, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(52.dp).clip(CircleShape).background(p.surface2)
        .graphicsLayer { alpha = if (enabled) 1f else 0.3f }
        .noIndicationClick { if (enabled) onClick() },
        contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = desc, tint = p.primary, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun AthkarScreen(categories: List<AthkarCategory>, dataError: Boolean,
                         onOpen: (Int) -> Unit) {
    val p = LocalPalette.current
    var evening by remember { mutableStateOf(false) }
    var index by remember { mutableStateOf(0) }
    var count by remember { mutableStateOf(0) }
    var tasbeeh by remember { mutableStateOf(0) }
    var goal by remember { mutableStateOf(33) }
    var query by remember { mutableStateOf("") }
    val morningEvening = categories.firstOrNull { it.id == 27 }
    val filtered = remember(categories, query) {
        if (query.isBlank()) categories else categories.filter { it.title.contains(query) }
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        item { PageTitle("الأذكار", "حصّن نفسك صباحاً ومساءً · من حصن المسلم") }
        item {
            // segmented: surface2 pill padding 5, thumb primary, buttons 48.
            Box(Modifier.fillMaxWidth().padding(bottom = 18.dp)
                .clip(RoundedCornerShape(999.dp)).background(p.surface2).padding(5.dp)) {
                val thumbX by animateFloatAsState(if (evening) 1f else 0f,
                    spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                    label = "segThumb")
                BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp)) {
                    val half = maxWidth / 2
                    Box(Modifier.offset(x = half * thumbX).width(half).fillMaxHeight()
                        .shadow(8.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp)).background(p.primary))
                    Row(Modifier.fillMaxSize()) {
                        listOf(false to ("الصباح" to Icons.Filled.WbSunny),
                               true to ("المساء" to Icons.Filled.NightsStay)).forEach { (isEvening, pair) ->
                            Row(Modifier.weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .noIndicationClick {
                                    evening = isEvening; index = 0; count = 0
                                },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(pair.second, contentDescription = null,
                                    tint = if (evening == isEvening) Color.White else p.muted,
                                    modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(pair.first, fontSize = 15.5.sp, fontWeight = FontWeight.Bold,
                                    color = if (evening == isEvening) Color.White else p.muted)
                            }
                        }
                    }
                }
            }
        }
        if (dataError) item { ErrorCard() }
        if (morningEvening != null && morningEvening.items.isNotEmpty()) item {
            DhikrCard(morningEvening, index, count,
                onTap = {
                    val item = morningEvening.items[index]
                    if (count + 1 >= item.repeat) {
                        if (index < morningEvening.items.lastIndex) { index++; count = 0 }
                        else count = item.repeat
                    } else count++
                },
                onPrev = { if (index > 0) { index--; count = 0 } },
                onNext = { if (index < morningEvening.items.lastIndex) { index++; count = 0 } },
                onReset = { index = 0; count = 0 })
        }
        item { SectionHead("المسبحة") }
        item {
            PreviewCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp)) {
                    Text("سبحان الله وبحمده", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = p.ink)
                    Text("عدّاد حر — اضغط الزر الكبير", color = p.muted, fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f).height(74.dp)
                            .shadow(18.dp, RoundedCornerShape(26.dp))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(listOf(p.primary2, p.deep)))
                            .noIndicationClick { tasbeeh++ },
                            contentAlignment = Alignment.Center) {
                            Text("$tasbeeh", color = Color.White, fontSize = 30.sp,
                                fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.width(56.dp).height(74.dp)
                            .clip(RoundedCornerShape(26.dp)).background(p.surface2)
                            .noIndicationClick { tasbeeh = 0 },
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Refresh, contentDescription = "تصفير العدّاد",
                                tint = p.primary, modifier = Modifier.size(22.dp))
                        }
                    }
                    Row(Modifier.padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf(33, 100, 500).forEach { g ->
                            val on = goal == g
                            Text("الهدف $g", fontSize = 13.5.sp, fontWeight = FontWeight.Bold,
                                color = if (on) Color.White else p.muted,
                                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(if (on) p.primary else p.surface)
                                    .border(1.dp, if (on) p.primary else p.line,
                                        RoundedCornerShape(999.dp))
                                    .noIndicationClick { goal = g }
                                    .padding(horizontal = 17.dp, vertical = 9.dp))
                        }
                    }
                }
            }
        }
        item { SectionHead("كل أبواب حصن المسلم") }
        item {
            Box(Modifier.padding(bottom = 16.dp)) {
                SearchField(query, "ابحث في الأبواب…") { query = it }
            }
        }
        items(filtered, key = { it.id }) { cat ->
            // cat-row: height 66, padding 0 18, radius 22, margin-bottom 10.
            PreviewCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), radius = 22,
                onClick = { onOpen(cat.id) }) {
                Row(Modifier.fillMaxWidth().height(66.dp).padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(cat.title, Modifier.weight(1f), fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold, color = p.ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Text("${cat.items.size}", color = p.muted, fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
        if (filtered.isEmpty() && categories.isNotEmpty()) item {
            Text("لا باب بهذا الاسم", color = p.muted, fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 10.dp))
        }
    }
}

@Composable
private fun AthkarCounterScreen(category: AthkarCategory?, onBack: () -> Unit) {
    val p = LocalPalette.current
    var index by remember(category?.id) { mutableStateOf(0) }
    var count by remember(category?.id) { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                .background(p.surface).border(1.dp, p.line, CircleShape)
                .noIndicationClick(onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع",
                    tint = p.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(13.dp))
            Text(category?.title ?: "", fontSize = 23.sp, fontWeight = FontWeight.Bold,
                color = p.ink, maxLines = 2)
        }
        if (category == null || category.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = p.primary)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp, top = 6.dp, bottom = 40.dp)) {
                item {
                    DhikrCard(category, index, count,
                        onTap = {
                            val item = category.items[index]
                            if (count + 1 >= item.repeat) {
                                if (index < category.items.lastIndex) { index++; count = 0 }
                                else count = item.repeat
                            } else count++
                        },
                        onPrev = { if (index > 0) { index--; count = 0 } },
                        onNext = { if (index < category.items.lastIndex) { index++; count = 0 } },
                        onReset = { index = 0; count = 0 })
                }
            }
        }
    }
}

@Composable
private fun HadithScreen() {
    val p = LocalPalette.current
    val books = listOf(
        "صحيح البخاري", "صحيح مسلم", "سنن أبي داود", "جامع الترمذي",
        "سنن النسائي", "سنن ابن ماجه", "موطأ مالك", "الأربعون النووية",
        "الأحاديث القدسية", "مشكاة المصابيح"
    )
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        item { PageTitle("الحديث النبوي", "كتب السنّة بالنص العربي الكامل، باباً باباً") }
        item {
            // daily-hadith: padding 24, gradient mint -> surface, radius 32.
            Box(Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.linearGradient(listOf(p.mint, p.surface)))
                .border(1.dp, p.line, RoundedCornerShape(32.dp))) {
                Column(Modifier.padding(24.dp)) {
                    Text("حديث اليوم · من الأربعين النووية", color = p.primary,
                        fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Text("بيانات الحديث الكاملة قادمة في المرحلة الثانية",
                        fontSize = 23.sp, lineHeight = 45.sp, fontWeight = FontWeight.Bold,
                        color = p.ink, modifier = Modifier.padding(top = 12.dp, bottom = 10.dp))
                    Text("الأربعون النووية", color = p.muted, fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { SectionHead("الكتب") }
        items(books.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { book ->
                    // book-card: padding 20 18, radius 30, icon 50 radius 17 mint.
                    PreviewCard(Modifier.weight(1f), radius = 30) {
                        Box(Modifier.fillMaxWidth()) {
                            Canvas(Modifier.matchParentSize()) {
                                drawCircle(p.line, 48.dp.toPx(),
                                    Offset(size.width - 14.dp.toPx(), -14.dp.toPx()),
                                    style = Stroke(1.5.dp.toPx()))
                            }
                            Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
                                Box(Modifier.size(50.dp).clip(RoundedCornerShape(17.dp))
                                    .background(p.mint), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.AutoStories, contentDescription = null,
                                        tint = p.primary, modifier = Modifier.size(22.dp))
                                }
                                Text(book, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                    color = p.ink, lineHeight = 25.sp,
                                    modifier = Modifier.padding(top = 13.dp))
                                Text("كتاب حديث", color = p.muted, fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 5.dp))
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SetRow(
    icon: ImageVector, title: String, sub: String,
    value: String? = null, divider: Boolean = false,
    onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null
) {
    val p = LocalPalette.current
    Column {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        var m = Modifier.fillMaxWidth()
        if (onClick != null) m = m.noIndicationClick(onClick)
        Row(m.padding(horizontal = 19.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(p.mint),
                contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = p.primary,
                    modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = p.ink)
                Text(sub, color = p.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp))
            }
            if (value != null) {
                Text(value, color = p.muted, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ChevronLeft, contentDescription = null, tint = p.muted,
                    modifier = Modifier.size(17.dp))
            }
            trailing?.invoke()
        }
    }
}

/** Preview switch: 54x32 pill, thumb 24 white, checked track primary. */
@Composable
private fun PreviewSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val thumb by animateFloatAsState(if (checked) 1f else 0f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "switch")
    Box(Modifier.width(54.dp).height(32.dp).clip(RoundedCornerShape(999.dp))
        .background(if (checked) p.primary else p.surface2)
        .border(1.dp, p.line, RoundedCornerShape(999.dp))
        .noIndicationClick { onChange(!checked) }) {
        Box(Modifier.offset {
                IntOffset(with(density) { (25.dp - 22.dp * thumb).roundToPx() }, 0)
            }
            .padding(vertical = 3.dp).size(24.dp)
            .shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun SettingsScreen(
    theme: String, onThemeChange: (String) -> Unit,
    update: UpdateInfo?, onUpdateFound: (UpdateInfo?) -> Unit
) {
    val context = LocalContext.current
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var method by remember { mutableStateOf(Prefs.method(context)) }
    var methodOpen by remember { mutableStateOf(false) }
    var hanafi by remember { mutableStateOf(Prefs.hanafiAsr(context)) }
    var adhan by remember { mutableStateOf(Prefs.adhanEnabled(context)) }
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var otaError by remember { mutableStateOf(false) }
    var city by remember { mutableStateOf(Prefs.cityLabel(context)) }
    var accountEmail by remember { mutableStateOf(Prefs.accountEmail(context)) }
    var accountName by remember { mutableStateOf(Prefs.accountName(context)) }
    var syncing by remember { mutableStateOf(false) }
    fun toast(msg: String) = android.widget.Toast.makeText(
        context, msg, android.widget.Toast.LENGTH_SHORT).show()
    fun runSync() {
        if (syncing) return
        syncing = true
        scope.launch {
            val ok = GoogleSync.sync(context)
            syncing = false
            if (ok) {
                onThemeChange(Prefs.theme(context))
                method = Prefs.method(context); hanafi = Prefs.hanafiAsr(context)
                adhan = Prefs.adhanEnabled(context); city = Prefs.cityLabel(context)
                toast("تمت مزامنة تقدمك")
            } else toast("تعذرت المزامنة، تحقق من الاتصال")
        }
    }
    val signInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        runCatching {
            com.google.android.gms.auth.api.signin.GoogleSignIn
                .getSignedInAccountFromIntent(result.data)
                .getResult(com.google.android.gms.common.api.ApiException::class.java)
        }.onSuccess { account ->
            Prefs.setAccount(context, account.email, account.displayName)
            accountEmail = account.email; accountName = account.displayName
            toast("مرحباً بك، جارٍ نقل تقدمك")
            runSync()
        }.onFailure { toast("لم يكتمل تسجيل الدخول") }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) {
            runCatching {
                val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE)
                    as LocationManager
                val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (loc != null) {
                    Prefs.setLocation(context, loc.latitude, loc.longitude, "موقعي")
                    city = "موقعي"
                    AdhanScheduler.scheduleNext(context)
                }
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 132.dp)
    ) {
        item { PageTitle("حسابي", "الإعدادات والتخصيص") }
        item {
            // profile-head: padding 22, avatar 72 radius 26 gradient, streak mint.
            PreviewCard(Modifier.fillMaxWidth()) {
              Column {
                Row(Modifier.padding(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp).shadow(8.dp, RoundedCornerShape(26.dp))
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(p.primary2, p.deep))),
                        contentAlignment = Alignment.Center) {
                        Text("ي", color = Color.White, fontSize = 30.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(accountName ?: "مستخدم يقين", fontSize = 21.sp,
                            fontWeight = FontWeight.Bold, color = p.ink)
                        Text(accountEmail ?: "حساب ضيف · البيانات على جهازك", color = p.muted,
                            fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 3.dp))
                    }
                    Column(Modifier.clip(RoundedCornerShape(20.dp)).background(p.mint)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("12", color = p.primary, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                        Text("يوم متتالٍ", color = p.muted, fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Row(Modifier.padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    if (accountEmail == null) {
                        Text("تسجيل الدخول بجوجل", color = Color.White,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.primary)
                                .noIndicationClick {
                                    if (!GoogleSync.isConfigured)
                                        toast("تسجيل جوجل غير مفعّل بعد")
                                    else signInLauncher.launch(
                                        GoogleSync.signInIntent(context))
                                }
                                .padding(vertical = 13.dp),
                            textAlign = TextAlign.Center)
                    } else {
                        Text(if (syncing) "جارٍ المزامنة" else "مزامنة الآن",
                            color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.primary)
                                .noIndicationClick { runSync() }
                                .padding(vertical = 13.dp),
                            textAlign = TextAlign.Center)
                        Text("تسجيل الخروج", color = p.primary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.mint)
                                .noIndicationClick {
                                    scope.launch {
                                        GoogleSync.signOut(context)
                                        accountEmail = null; accountName = null
                                        toast("تم تسجيل الخروج، تقدمك باقٍ على جهازك")
                                    }
                                }
                                .padding(vertical = 13.dp),
                            textAlign = TextAlign.Center)
                    }
                }
                if (accountEmail == null) {
                    Text("سجّل بجوجل باش يتنقل تقدمك معاك إلا بدّلت الهاتف",
                        color = p.muted, fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 20.dp))
                }
              }
            }
        }
        item { SectionHead("المظهر") }
        item {
            PreviewCard(Modifier.fillMaxWidth()) {
                // swatches: gap 13, padding 6 19 20, swatch height 56 radius 20.
                Row(Modifier.padding(start = 19.dp, end = 19.dp, top = 16.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    listOf(
                        Triple("burgundy", "عنابي", Color(0xFFF6E3E0) to Color(0xFF6B1229)),
                        Triple("green", "أخضر", Color(0xFFE2EFE1) to Color(0xFF0B5D2E)),
                        Triple("night", "ليلي", Color(0xFF274433) to Color(0xFF0C1610)),
                        Triple("sand", "رملي", Color(0xFFF0E3C4) to Color(0xFF8A5A1B)),
                        Triple("sea", "بحري", Color(0xFFDCEEEB) to Color(0xFF0C5A63))
                    ).forEach { (key, label, colors) ->
                        val on = theme == key
                        Column(Modifier.weight(1f).noIndicationClick { onThemeChange(key) },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(56.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(
                                    listOf(colors.first, colors.second)))
                                .border(if (on) 2.5.dp else 0.dp,
                                    if (on) p.primary else Color.Transparent,
                                    RoundedCornerShape(20.dp)))
                            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                                color = if (on) p.primary else p.muted,
                                modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
        item { SectionHead("الصلاة والأذان") }
        item {
            PreviewCard(Modifier.fillMaxWidth()) {
                Column {
                    SetRow(Icons.Filled.Schedule, "طريقة حساب المواقيت",
                        "مواقيت حقيقية حسب موقعك والطريقة", value = method.label,
                        onClick = { methodOpen = !methodOpen })
                    if (methodOpen) {
                        CalcMethod.entries.forEach { m ->
                            val on = method == m
                            Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (on) p.mint else p.surface)
                                .border(1.5.dp, if (on) p.primary else p.line,
                                    RoundedCornerShape(24.dp))
                                .noIndicationClick {
                                    method = m; Prefs.setMethod(context, m)
                                    AdhanScheduler.scheduleNext(context); methodOpen = false
                                }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(m.label, Modifier.weight(1f), fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold, color = p.ink)
                                if (on) Box(Modifier.size(30.dp).clip(CircleShape)
                                    .background(p.primary), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Check, contentDescription = null,
                                        tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    SetRow(Icons.Filled.Schedule, "مذهب العصر الحنفي",
                        "متوقف: الجمهور · مفعّل: الحنفية", divider = true) {
                        PreviewSwitch(hanafi) {
                            hanafi = it; Prefs.setHanafiAsr(context, it)
                            AdhanScheduler.scheduleNext(context)
                        }
                    }
                    SetRow(Icons.Filled.Place, "الموقع", "الافتراضي مراكش حتى تسمح بالموقع",
                        value = city, divider = true,
                        onClick = {
                            locationLauncher.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION))
                        })
                }
            }
        }
        item { SectionHead("التنبيهات") }
        item {
            PreviewCard(Modifier.fillMaxWidth()) {
                Column {
                    SetRow(Icons.Filled.Notifications, "تنبيه الأذان",
                        "إشعار عند دخول كل صلاة") {
                        PreviewSwitch(adhan) {
                            adhan = it; Prefs.setAdhanEnabled(context, it)
                            AdhanScheduler.scheduleNext(context)
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 31) {
                        SetRow(Icons.Filled.Alarm, "المنبهات الدقيقة",
                            "السماح بالمنبهات الدقيقة للأذان", divider = true,
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")))
                                }
                            })
                    }
                }
            }
        }
        item { SectionHead("عام") }
        item {
            PreviewCard(Modifier.fillMaxWidth()) {
                Column {
                    SetRow(Icons.Filled.Widgets, "الويدجت",
                        "مواقيت وعدّادات على الشاشة الرئيسية", value = "",
                        onClick = { android.widget.Toast.makeText(context,
                            "الويدجت قادمة في تحديث قريب", android.widget.Toast.LENGTH_SHORT).show() })
                    SetRow(Icons.Filled.Language, "اللغة", "لغة واجهة التطبيق",
                        value = "العربية", divider = true,
                        onClick = { android.widget.Toast.makeText(context,
                            "العربية هي لغة التطبيق حالياً", android.widget.Toast.LENGTH_SHORT).show() })
                    SetRow(Icons.Filled.Download, "التنزيلات دون إنترنت",
                        "القرآن والأذكار داخل التطبيق", value = "داخلي", divider = true,
                        onClick = { android.widget.Toast.makeText(context,
                            "القرآن والأذكار محفوظة داخل التطبيق وتعمل دون إنترنت",
                            android.widget.Toast.LENGTH_SHORT).show() })
                    SetRow(Icons.Filled.SystemUpdate, "التحديثات",
                        "الإصدار ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        divider = true) {
                        if (update != null && progress == null) {
                            Text("تحديث ${update.version}", color = p.primary,
                                fontSize = 13.5.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(p.mint)
                                    .noIndicationClick {
                                        otaError = false; progress = 0f
                                        scope.launch {
                                            val file = OtaManager.download(context, update) {
                                                progress = it
                                            }
                                            if (file != null) OtaManager.install(context, file)
                                            else { otaError = true; progress = null }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp))
                        } else if (progress == null) {
                            Text(if (checking) "جارٍ الفحص" else "فحص",
                                color = p.primary, fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(p.mint)
                                    .noIndicationClick {
                                        if (!checking) {
                                            checking = true; otaError = false
                                            scope.launch {
                                                onUpdateFound(OtaManager.check())
                                                checking = false; checked = true
                                            }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                    val pr = progress
                    if (pr != null) {
                        Column(Modifier.padding(horizontal = 19.dp, vertical = 12.dp)) {
                            ProgressBar(pr)
                            Text("${(pr * 100).roundToInt()}%", color = p.muted,
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 6.dp))
                        }
                    } else if (checked && update == null) {
                        Text("أنت على أحدث إصدار", color = p.muted, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 19.dp, vertical = 10.dp))
                    }
                    if (otaError) Text("تعذر الاتصال بالخادم",
                        color = MaterialTheme.colorScheme.error, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 19.dp, vertical = 10.dp))
                }
            }
        }
        item {
            Text("يقين · الإصدار ${BuildConfig.VERSION_NAME}", color = p.muted,
                fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSheet(
    surahs: List<Surah>, athkar: List<AthkarCategory>,
    onDismiss: () -> Unit, onSurah: (Int) -> Unit, onAthkar: (Int) -> Unit
) {
    val p = LocalPalette.current
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = p.bg,
        shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
            Text("بحث", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink)
            Text("ابحث في السور وأبواب حصن المسلم", color = p.muted, fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold, lineHeight = 23.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
            SearchField(query, "سورة أو ذكر…") { query = it }
            Spacer(Modifier.height(16.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                if (query.isNotBlank()) {
                    items(surahs.filter {
                        it.name.contains(query) || it.english.contains(query, true)
                    }.take(20), key = { "s${it.number}" }) { surah ->
                        SearchRow(Icons.AutoMirrored.Filled.MenuBook, surah.name,
                            "سورة ${surah.number} · ${surah.ayahs.size} آية", "قرآن") {
                            onSurah(surah.number)
                        }
                    }
                    items(athkar.filter { it.title.contains(query) }.take(20),
                        key = { "a${it.id}" }) { cat ->
                        SearchRow(Icons.Filled.BubbleChart, cat.title, "حصن المسلم", "أذكار") {
                            onAthkar(cat.id)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRow(icon: ImageVector, title: String, sub: String, tag: String,
                      onClick: () -> Unit) {
    val p = LocalPalette.current
    // recent-item: height 76, padding 0 17, gap 13, radius 24.
    PreviewCard(Modifier.fillMaxWidth().padding(bottom = 11.dp), radius = 24, onClick = onClick) {
        Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 17.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(p.mint),
                contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = p.primary,
                    modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = p.ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = p.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp))
            }
            Text(tag, color = p.primary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(p.mint)
                    .padding(horizontal = 11.dp, vertical = 5.dp))
        }
    }
}
