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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val Cream = Color(0xFFFAF6EE)
private val Mint = Color(0xFFE7F3E9)
private val DeepGreen = Color(0xFF0B5D2E)
private val DarkerGreen = Color(0xFF063F22)
private val Ink = Color(0xFF14201A)
private val Sage = Color(0xFF5F7267)
private val Gold = Color(0xFFD9A441)
private val DarkBg = Color(0xFF0E1712)
private val DarkCard = Color(0xFF18241C)

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Filled.Home),
    QURAN("القرآن", Icons.AutoMirrored.Filled.MenuBook),
    ATHKAR("الأذكار", Icons.Filled.Favorite),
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
    var dark by remember { mutableStateOf(Prefs.darkTheme(context)) }
    val scheme = if (dark) darkColorScheme(
        primary = Color(0xFF7FCB9B), background = DarkBg, surface = DarkCard,
        onBackground = Color(0xFFF2EFE6), onSurface = Color(0xFFF2EFE6)
    ) else lightColorScheme(
        primary = DeepGreen, background = Cream, surface = Color.White,
        onBackground = Ink, onSurface = Ink
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
                androidx.compose.ui.unit.LayoutDirection.Rtl
        ) {
            AppContent(dark = dark, onDarkChange = {
                dark = it; Prefs.setDarkTheme(context, it)
            })
        }
    }
}

@Composable
private fun AppContent(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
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
                        Tab.SETTINGS -> SettingsScreen(dark, onDarkChange, update,
                            onUpdateFound = { update = it })
                    }
                }
            }
            if (openSurah == null && openAthkar == null) {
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

/** Floating glass capsule + fitted sliding droplet + separate search island. */
@Composable
private fun GlassNavigator(selected: Tab, onTab: (Tab) -> Unit, onSearch: () -> Unit) {
    val density = LocalDensity.current
    val tabBounds = remember { mutableStateMapOf<Tab, Pair<Float, Float>>() }
    val bounds = tabBounds[selected]
    val targetX = bounds?.first ?: 0f
    val targetW = bounds?.second ?: 0f
    val dropletX by animateFloatAsState(targetX,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "dropletX")
    val dropletW by animateFloatAsState(targetW,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "dropletW")
    val dark = MaterialTheme.colorScheme.background == DarkBg

    Row(
        Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.weight(1f).height(64.dp)
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
        ) {
            // Glass layer: translucent + RenderEffect blur on API 31+.
            Box(Modifier.matchParentSize()
                .background(if (dark) Color.White.copy(alpha = 0.10f)
                            else Color.White.copy(alpha = 0.72f))
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= 31) {
                        renderEffect = android.graphics.RenderEffect.createBlurEffect(
                            24f, 24f, android.graphics.Shader.TileMode.CLAMP
                        ).asComposeRenderEffect()
                    }
                })
            Box(Modifier.matchParentSize()
                .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(32.dp)))
            if (dropletW > 0f) {
                Box(
                    Modifier.offset { IntOffset(dropletX.roundToInt(), 0) }
                        .width(with(density) { dropletW.toDp() })
                        .fillMaxHeight().padding(vertical = 7.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(Brush.verticalGradient(listOf(
                            Color.White.copy(alpha = 0.95f),
                            Mint.copy(alpha = 0.85f))))
                        .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(25.dp))
                )
            }
            Row(Modifier.fillMaxSize().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Tab.entries.forEach { item ->
                    val isSelected = item == selected
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .onGloballyPositioned { coords ->
                                tabBounds[item] = coords.positionInParent().x to
                                    coords.size.width.toFloat()
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onTab(item) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(item.icon, contentDescription = item.label,
                            tint = if (isSelected) DeepGreen
                                   else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                            modifier = Modifier.size(if (isSelected) 24.dp else 22.dp))
                        Text(item.label, fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) DeepGreen
                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f))
                    }
                }
            }
        }
        Box(
            Modifier.size(56.dp)
                .shadow(18.dp, CircleShape).clip(CircleShape)
                .background(if (dark) Color.White.copy(alpha = 0.12f)
                            else Color.White.copy(alpha = 0.78f))
                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() },
                    indication = null) { onSearch() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Search, contentDescription = "بحث", tint = DeepGreen)
        }
    }
}


@Composable
private fun HomeScreen(
    surahs: List<Surah>, athkar: List<AthkarCategory>, dataError: Boolean,
    onOpenSurah: (Int) -> Unit, onOpenAthkar: (Int) -> Unit, onTab: (Tab) -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }
    val zone = ZoneId.systemDefault()
    val method = Prefs.method(context)
    val hanafi = Prefs.hanafiAsr(context)
    val lat = Prefs.latitude(context); val lng = Prefs.longitude(context)
    val today = remember(now.toLocalDate(), method, hanafi, lat, lng) {
        PrayerCalc.compute(now.toLocalDate(), lat, lng, zone, method, hanafi)
    }
    val next = remember(now, method, hanafi, lat, lng) {
        PrayerCalc.next(now, lat, lng, zone, method, hanafi)
    }
    val remaining = Duration.between(now, next.second)
    val countdown = String.format(Locale.US, "%d:%02d:%02d",
        remaining.toHours(), remaining.toMinutes() % 60, remaining.seconds % 60)
    val hijri = remember(now.toLocalDate()) {
        val h = HijrahDate.from(now.toLocalDate())
        "${h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)} " +
            hijriMonthName(h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)) +
            " ${h.get(java.time.temporal.ChronoField.YEAR_OF_ERA)} هـ"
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

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("يقين", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                        color = DeepGreen)
                    Text("$hijri · ${Prefs.cityLabel(context)}",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        fontSize = 14.sp)
                }
                Icon(Icons.Filled.Mosque, contentDescription = null,
                    tint = Gold, modifier = Modifier.size(34.dp))
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(DeepGreen, DarkerGreen)),
                        RoundedCornerShape(32.dp))
            ) {
                Column(Modifier.padding(24.dp)) {
                    Text("الصلاة القادمة", color = Color.White.copy(alpha = 0.75f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(next.first, color = Color.White, fontSize = 40.sp,
                            fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(12.dp))
                        Text(next.second.format(DateTimeFormatter.ofPattern("HH:mm")),
                            color = Color.White, fontSize = 22.sp)
                    }
                    Text("متبقي $countdown", color = Gold, fontSize = 18.sp,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        today.list().forEach { (name, time) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(name, color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 12.sp)
                                Text(time.format(DateTimeFormatter.ofPattern("HH:mm")),
                                    color = Color.White, fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        if (dataError) item { ErrorCard() }
        if (lastSurah != null) item {
            SectionCard("تابع القراءة", lastSurah.name,
                "الآية ${Prefs.lastAyah(context)} من ${lastSurah.ayahs.size}") {
                onOpenSurah(lastSurah.number)
            }
        }
        if (daily != null) item {
            Card(shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
                    .clickable(indication = null,
                        interactionSource = remember { MutableInteractionSource() }) {
                        onOpenSurah(daily.first.number)
                    }) {
                Column(Modifier.padding(22.dp)) {
                    Text("آية اليوم", color = DeepGreen, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(daily.first.ayahs[daily.second], fontSize = 24.sp,
                        lineHeight = 42.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("${daily.first.name} · ${daily.second + 1}",
                        color = Sage, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShortcutCard(Modifier.weight(1f), "أذكار الصباح والمساء",
                    Icons.Filled.WbSunny) {
                    athkar.firstOrNull { it.id == 27 }?.let { onOpenAthkar(it.id) }
                        ?: onTab(Tab.ATHKAR)
                }
                ShortcutCard(Modifier.weight(1f), "القرآن الكريم",
                    Icons.AutoMirrored.Filled.MenuBook) { onTab(Tab.QURAN) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShortcutCard(Modifier.weight(1f), "الحديث",
                    Icons.Filled.AutoStories) { onTab(Tab.HADITH) }
                ShortcutCard(Modifier.weight(1f), "الأذكار",
                    Icons.Filled.Favorite) { onTab(Tab.ATHKAR) }
            }
        }
    }
}

private fun hijriMonthName(month: Int): String = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
).getOrElse(month - 1) { "" }

@Composable
private fun ErrorCard() {
    Card(shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()) {
        Text("تعذر الاتصال بالخادم", Modifier.padding(20.dp),
            textAlign = TextAlign.Center)
    }
}

@Composable
private fun SectionCard(title: String, main: String, sub: String, onClick: () -> Unit) {
    Card(shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
            .clickable(indication = null,
                interactionSource = remember { MutableInteractionSource() }) { onClick() }) {
        Column(Modifier.padding(22.dp)) {
            Text(title, color = DeepGreen, fontWeight = FontWeight.Bold)
            Text(main, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = Sage)
        }
    }
}

@Composable
private fun ShortcutCard(modifier: Modifier, label: String, icon: ImageVector,
                         onClick: () -> Unit) {
    Card(shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Mint),
        modifier = modifier.height(110.dp)
            .clickable(indication = null,
                interactionSource = remember { MutableInteractionSource() }) { onClick() }) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = label, tint = DeepGreen,
                modifier = Modifier.size(28.dp))
            Text(label, fontWeight = FontWeight.Bold, color = Ink)
        }
    }
}

@Composable
private fun ScreenTitle(title: String, sub: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)) {
        Text(title, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = DeepGreen)
        Text(sub, color = Sage)
    }
}

@Composable
private fun QuranScreen(surahs: List<Surah>, dataError: Boolean, onOpen: (Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(surahs, query) {
        if (query.isBlank()) surahs else surahs.filter {
            it.name.contains(query) || it.english.contains(query, true) ||
                it.number.toString() == query.trim()
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("القرآن الكريم", "114 سورة · دون إنترنت")
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("ابحث عن سورة") }, singleLine = true,
            shape = RoundedCornerShape(20.dp),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) })
        if (dataError) Box(Modifier.padding(16.dp)) { ErrorCard() }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.number }) { surah ->
                Card(shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().height(72.dp)
                        .clickable(indication = null,
                            interactionSource = remember { MutableInteractionSource() }) {
                            onOpen(surah.number)
                        }) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Mint),
                            contentAlignment = Alignment.Center) {
                            Text("${surah.number}", fontWeight = FontWeight.Bold,
                                color = DeepGreen)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(surah.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("${if (surah.revelation == "Meccan") "مكية" else "مدنية"} · ${surah.ayahs.size} آية",
                                color = Sage, fontSize = 13.sp)
                        }
                        Text(surah.english, color = Sage, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderScreen(surah: Surah?, onBack: () -> Unit) {
    val context = LocalContext.current
    var fontSize by remember { mutableStateOf(26f) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
            Column(Modifier.weight(1f)) {
                Text(surah?.name ?: "", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                    color = DeepGreen)
                Text("${surah?.ayahs?.size ?: 0} آية", color = Sage, fontSize = 13.sp)
            }
            IconButton(onClick = { fontSize = (fontSize - 2f).coerceAtLeast(18f) }) {
                Icon(Icons.Filled.TextDecrease, contentDescription = "تصغير الخط")
            }
            IconButton(onClick = { fontSize = (fontSize + 2f).coerceAtMost(40f) }) {
                Icon(Icons.Filled.TextIncrease, contentDescription = "تكبير الخط")
            }
        }
        if (surah == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepGreen)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(surah.ayahs.size) { index ->
                    Card(shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                            .clickable(indication = null,
                                interactionSource = remember { MutableInteractionSource() }) {
                                Prefs.setLastRead(context, surah.number, index + 1)
                            }) {
                        Column(Modifier.padding(20.dp)) {
                            Text(surah.ayahs[index], fontSize = fontSize.sp,
                                lineHeight = (fontSize * 1.9f).sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Text("﴿${index + 1}﴾", color = Gold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthkarScreen(categories: List<AthkarCategory>, dataError: Boolean,
                         onOpen: (Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(categories, query) {
        if (query.isBlank()) categories else categories.filter { it.title.contains(query) }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("الأذكار", "حصن المسلم · ${categories.size} باباً")
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(16.dp),
            placeholder = { Text("ابحث في الأذكار") }, singleLine = true,
            shape = RoundedCornerShape(20.dp),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) })
        if (dataError) Box(Modifier.padding(16.dp)) { ErrorCard() }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { cat ->
                Card(shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().height(68.dp)
                        .clickable(indication = null,
                            interactionSource = remember { MutableInteractionSource() }) {
                            onOpen(cat.id)
                        }) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = DeepGreen)
                        Spacer(Modifier.width(12.dp))
                        Text(cat.title, Modifier.weight(1f), fontWeight = FontWeight.Bold,
                            fontSize = 17.sp)
                        Text("${cat.items.size}", color = Sage)
                    }
                }
            }
        }
    }
}

@Composable
private fun AthkarCounterScreen(category: AthkarCategory?, onBack: () -> Unit) {
    var index by remember(category?.id) { mutableStateOf(0) }
    var count by remember(category?.id) { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
            Text(category?.title ?: "", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                color = DeepGreen)
        }
        if (category == null || category.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepGreen)
            }
            return@Column
        }
        val item = category.items[index.coerceIn(0, category.items.lastIndex)]
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / category.items.size },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = DeepGreen, trackColor = Mint
        )
        Text("${index + 1} من ${category.items.size}", color = Sage,
            modifier = Modifier.padding(vertical = 8.dp))
        Card(shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(item.text, fontSize = 24.sp, lineHeight = 44.sp,
                    textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(150.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(DeepGreen, DarkerGreen)))
                    .clickable(indication = null,
                        interactionSource = remember { MutableInteractionSource() }) {
                        if (count + 1 >= item.repeat) {
                            if (index < category.items.lastIndex) { index++; count = 0 }
                            else count = item.repeat
                        } else count++
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$count", color = Color.White, fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold)
                    Text("من ${item.repeat}", color = Color.White.copy(alpha = 0.8f))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { if (index > 0) { index--; count = 0 } }) { Text("السابق") }
            TextButton(onClick = { count = 0 }) { Text("إعادة") }
            TextButton(onClick = {
                if (index < category.items.lastIndex) { index++; count = 0 }
            }) { Text("التالي") }
        }
    }
}

@Composable
private fun HadithScreen() {
    val books = listOf(
        "صحيح البخاري", "صحيح مسلم", "سنن أبي داود", "جامع الترمذي",
        "سنن النسائي", "سنن ابن ماجه", "موطأ مالك", "الأربعون النووية"
    )
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("الحديث", "كتب السنة")
        LazyColumn(contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(books) { book ->
                Card(shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().height(76.dp)) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoStories, contentDescription = null,
                            tint = DeepGreen, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(book, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("البيانات الكاملة في المرحلة الثانية", color = Sage,
                                fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    dark: Boolean, onDarkChange: (Boolean) -> Unit,
    update: UpdateInfo?, onUpdateFound: (UpdateInfo?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var method by remember { mutableStateOf(Prefs.method(context)) }
    var hanafi by remember { mutableStateOf(Prefs.hanafiAsr(context)) }
    var adhan by remember { mutableStateOf(Prefs.adhanEnabled(context)) }
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var otaError by remember { mutableStateOf(false) }
    var city by remember { mutableStateOf(Prefs.cityLabel(context)) }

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

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ScreenTitle("حسابي", "الإعدادات") }
        item {
            SettingsCard {
                SwitchRow("الوضع الليلي", dark) { onDarkChange(it) }
                SwitchRow("تنبيهات الأذان", adhan) {
                    adhan = it; Prefs.setAdhanEnabled(context, it)
                    AdhanScheduler.scheduleNext(context)
                }
                SwitchRow("العصر على المذهب الحنفي", hanafi) {
                    hanafi = it; Prefs.setHanafiAsr(context, it)
                    AdhanScheduler.scheduleNext(context)
                }
            }
        }
        item {
            SettingsCard {
                Text("طريقة حساب المواقيت", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(10.dp))
                CalcMethod.entries.forEach { m ->
                    Row(Modifier.fillMaxWidth()
                        .clickable(indication = null,
                            interactionSource = remember { MutableInteractionSource() }) {
                            method = m; Prefs.setMethod(context, m)
                            AdhanScheduler.scheduleNext(context)
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = method == m, onClick = {
                            method = m; Prefs.setMethod(context, m)
                            AdhanScheduler.scheduleNext(context)
                        }, colors = RadioButtonDefaults.colors(selectedColor = DeepGreen))
                        Text(m.label)
                    }
                }
            }
        }
        item {
            SettingsCard {
                Text("الموقع: $city", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("الافتراضي مراكش حتى تسمح بالموقع", color = Sage, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    locationLauncher.launch(arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION))
                }, colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                    shape = RoundedCornerShape(18.dp)) { Text("استعمل موقعي") }
                if (Build.VERSION.SDK_INT >= 31) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")))
                        }
                    }, shape = RoundedCornerShape(18.dp)) {
                        Text("السماح بالمنبهات الدقيقة للأذان")
                    }
                }
            }
        }
        item {
            SettingsCard {
                Text("التحديثات", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("الإصدار ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = Sage, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                if (update != null) {
                    Text("يتوفر تحديث ${update.version}", color = DeepGreen,
                        fontWeight = FontWeight.Bold)
                    if (update.changelog.isNotBlank()) Text(update.changelog, color = Sage)
                    Spacer(Modifier.height(8.dp))
                    val p = progress
                    if (p != null) {
                        LinearProgressIndicator(progress = { p },
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = DeepGreen, trackColor = Mint)
                        Text("${(p * 100).roundToInt()}%", color = Sage)
                    } else {
                        Button(onClick = {
                            otaError = false; progress = 0f
                            scope.launch {
                                val file = OtaManager.download(context, update) { progress = it }
                                if (file != null) OtaManager.install(context, file)
                                else { otaError = true; progress = null }
                            }
                        }, colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                            shape = RoundedCornerShape(18.dp)) { Text("تحديث الآن") }
                    }
                } else {
                    Button(onClick = {
                        checking = true; otaError = false
                        scope.launch {
                            onUpdateFound(OtaManager.check())
                            checking = false; checked = true
                        }
                    }, enabled = !checking,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        shape = RoundedCornerShape(18.dp)) {
                        Text(if (checking) "جارٍ الفحص" else "فحص التحديثات")
                    }
                    if (checked && !checking) Text("أنت على أحدث إصدار", color = Sage)
                }
                if (otaError) Text("تعذر الاتصال بالخادم", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), content = content)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 16.sp)
        Switch(checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White,
                checkedTrackColor = DeepGreen))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSheet(
    surahs: List<Surah>, athkar: List<AthkarCategory>,
    onDismiss: () -> Unit, onSurah: (Int) -> Unit, onAthkar: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)) {
            Text("بحث", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = DeepGreen)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("سورة أو ذكر") }, singleLine = true,
                shape = RoundedCornerShape(20.dp),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) })
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (query.isNotBlank()) {
                    items(surahs.filter {
                        it.name.contains(query) || it.english.contains(query, true)
                    }.take(20), key = { "s${it.number}" }) { surah ->
                        ListItem(
                            headlineContent = { Text(surah.name) },
                            supportingContent = { Text("سورة ${surah.number} · ${surah.ayahs.size} آية") },
                            modifier = Modifier.clip(RoundedCornerShape(18.dp))
                                .clickable(indication = null,
                                    interactionSource = remember { MutableInteractionSource() }) {
                                    onSurah(surah.number)
                                })
                    }
                    items(athkar.filter { it.title.contains(query) }.take(20),
                        key = { "a${it.id}" }) { cat ->
                        ListItem(
                            headlineContent = { Text(cat.title) },
                            supportingContent = { Text("أذكار") },
                            modifier = Modifier.clip(RoundedCornerShape(18.dp))
                                .clickable(indication = null,
                                    interactionSource = remember { MutableInteractionSource() }) {
                                    onAthkar(cat.id)
                                })
                    }
                }
            }
        }
    }
}
