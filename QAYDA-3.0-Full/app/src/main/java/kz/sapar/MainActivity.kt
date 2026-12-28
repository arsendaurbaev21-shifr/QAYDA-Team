package kz.sapar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*

val Pine = Color(0xFF20204A)
val Mint: Color @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val CardColor: Color @Composable get() = MaterialTheme.colorScheme.surface
val Paper: Color @Composable get() = MaterialTheme.colorScheme.background
val Gray: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
// Тақырып пен талдау карточкасының ортақ түстері.
val Sea = Brush.linearGradient(listOf(Color(0xFF242050), Color(0xFF6354DD)))
val Violet: Color @Composable get() = MaterialTheme.colorScheme.primary
val Sun = Color(0xFFFFBF73)
val Round = RoundedCornerShape(22.dp)

// Төменгі мәзірдің төрт бөлімі.
enum class Tab { CATALOG, SAVED, STATS, PROFILE }

// Android қосымшаны осы Activity арқылы ашады.
class MainActivity : ComponentActivity() {
    // Экран бұрылғанда сол ViewModel қайта қолданылады.
    private val model by viewModels<TravelModel>()
    // onCreate экран жасалғанда шақырылады. Мұнда тақырып пен интерфейсті орнатамыз.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.QaydaBase)
        enableEdgeToEdge()
        // Compose интерфейсін іске қосамыз.
        setContent {
            // Профильдегі баптаудан ашық немесе қараңғы режимді оқимыз.
            val dark = model.settings.dark
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0,0)
                enableEdgeToEdge(bars, bars)
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme(
                primary = Color(0xFFC0B6FF), onPrimary = Pine, background = Color(0xFF101021),
                surface = Color(0xFF202039), secondaryContainer = Color(0xFF38335F),
                onSurfaceVariant = Color(0xFFC4C4DB))
            else lightColorScheme(primary = Color(0xFF5645C7), secondaryContainer = Color(0xFFDDD9FF),
                background = Color(0xFFF4F5FA), surface = Color.White, onSurface = Pine,
                onBackground = Pine, onSurfaceVariant = Color(0xFF60647E))) {
                // Экран бұрылғанда таныстыру анимациясы қайталанбайды.
                var intro by rememberSaveable { mutableStateOf(savedInstanceState == null) }
                Box(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalBookings provides model.bookings) {
                        Qayda(model)
                    }
                    // Кіріспе біткенде intro мәні false болады да, негізгі экран көрінеді.
                    if (intro) LaunchScreen { intro = false }
                }
            }
        }
    }
}

@Composable
// Qayda таңдалған бөлімге, елге және чек-лист күйіне қарай экранды ауыстырады.
fun Qayda(model: TravelModel) {
    // Экран белсенді кезде ғана күй өзгерістерін тыңдаймыз.
    val countries by model.countries.collectAsStateWithLifecycle()
    val saved by model.saved.collectAsStateWithLifecycle()
    // loading жүктеу жолағын, message пайдаланушыға көрінетін хабарды басқарады.
    val loading by model.loading.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    // Экран бұрылғанда таңдалған бөлім сақталады.
    var tab by rememberSaveable { mutableStateOf(Tab.CATALOG) }
    // Room өзгергенде көрсеткіштер де жаңарады.
    val statsScroll = rememberLazyListState()
    // rememberSaveable экран бұрылғанда таңдалған ел кодын сақтайды.
    var code by rememberSaveable { mutableStateOf("") }
    var checklist by rememberSaveable { mutableStateOf(false) }
    // Код арқылы ашылған елді табамыз.
    val current = countries.find { it.code == code }
    val scroll = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    var region by rememberSaveable { mutableStateOf("") }

    // Артқа басқанда қай экранға оралу керегін анықтаймыз.
    fun back() {
        // Талдаудан ашылған чек-лист жабылса, бірден талдауға ораламыз.
        if (checklist && tab == Tab.STATS) {
            checklist = false
            code = ""
        } else if (checklist) checklist = false
        else if (code.isNotEmpty()) code = ""
        else tab = Tab.CATALOG
    }
    // Телефонның артқа батырмасын back функциясына қосамыз.
    BackHandler(code.isNotEmpty() || tab != Tab.CATALOG) { back() }

    // Төменгі мәзір мен негізгі мазмұнды орналастырамыз.
    Scaffold(bottomBar = {
        // Елдің жеке беті ашылғанда төменгі мәзірді жасырамыз.
        if (current == null) NavigationBar(containerColor = CardColor) {
            NavigationBarItem(tab == Tab.CATALOG, { tab = Tab.CATALOG }, { Icon(Icons.Rounded.Explore, null) },
                label = { Text("Басты") })
            NavigationBarItem(tab == Tab.SAVED, { tab = Tab.SAVED }, { Icon(Icons.Rounded.Luggage, null) },
                label = { Text("Сапарлар") })
            NavigationBarItem(tab == Tab.STATS, { tab = Tab.STATS },
                { Icon(Icons.Rounded.BarChart, null) }, label = { Text("Талдау") })
            NavigationBarItem(tab == Tab.PROFILE, { tab = Tab.PROFILE },
                { Icon(Icons.Rounded.Person, null) }, label = { Text("Профиль") })
        }
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 660.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (current != null) IconButton({ back() }) {
                    Icon(Icons.Rounded.ChevronLeft, "Артқа", Modifier.size(32.dp))
                } else Image(androidx.compose.ui.res.painterResource(R.drawable.qayda_ink), null,
                    Modifier.padding(6.dp).size(32.dp))
                Text(if (checklist) "Чек-лист" else if (current != null) current.title else if (tab == Tab.STATS) "Талдау" else if (tab == Tab.PROFILE) "Профиль" else if (tab == Tab.SAVED) "Сапарлар" else "QAYDA", fontWeight = FontWeight.Black,
                    fontSize = 24.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (current == null && tab == Tab.PROFILE) {
                    Icon(Icons.Rounded.Settings, null, Modifier.padding(12.dp))
                } else if (current == null && tab == Tab.STATS) {
                    Icon(Icons.Rounded.Insights, null, Modifier.padding(12.dp))
                } else if (current == null) {
                    // Жаңарту белгісі TravelModel.refresh() функциясын шақырады. Жүктеу кезінде батырма өшеді.
                    IconButton({ model.refresh() }, enabled = !loading) {
                        Icon(Icons.Rounded.Refresh, "Жаңарту")
                    }
                } else {
                    SaveButton(code in saved) { model.toggle(code) }
                }
            }
            // Дерек жүктелгенше жолақ көрінеді.
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (message.isNotEmpty()) Text(message, Modifier.clickable { model.message.value = "" }
                .padding(8.dp), color = Gray, fontSize = 13.sp)
            Box(Modifier.widthIn(max = 660.dp).fillMaxWidth().weight(1f)) {
                if (current == null && tab == Tab.PROFILE) {
                    Profile(model, countries) { code = it }
                } else if (current == null && tab == Tab.STATS) {
                    val stats by model.dashboard.collectAsStateWithLifecycle()
                    Dashboard(model, stats, statsScroll, { tab = Tab.CATALOG }) { selected ->
                        code = selected
                        checklist = true
                    }
                } else if (current == null) {
                    // Каталогқа іздеу мәтінін, аймақты және елді таңдағанда орындалатын әрекеттерді береміз.
                    Catalog(model, countries, saved, tab == Tab.SAVED, scroll, query, region,
                        { query = it }, { region = it }, { code = it }, { model.toggle(it) })
                } else if (checklist) {
                    // Чек-лист сұралса, тек осы елдің тапсырмаларын ашамыз.
                    ChecklistScreen(current, model)
                } else {
                    // Әйтпесе елдің толық ақпаратын, визасын және сапар жоспарын көрсетеміз.
                    Details(current, model) {
                        // Чек-лист ашылған елді сапарларға қосамыз.
                        if (code !in saved) model.toggle(code)
                        checklist = true
                    }
                }
            }
        }
    }
}

@Composable
// Боялған бетбелгі елдің сақталғанын білдіреді.
fun SaveButton(saved: Boolean, click: () -> Unit) {
    IconButton(click) {
        Icon(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            if (saved) "Сақталғандардан алу" else "Сақтау", tint = if (saved) Violet else Gray)
    }
}

// Тау көрінісі экранның еніне бейімделеді.
@Composable
fun Banner(title: String, caption: String) {
    Box(Modifier.fillMaxWidth().clip(Round).background(Sea)) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(Sun, minOf(h * .205f, w * .12f), androidx.compose.ui.geometry.Offset(.81f*w,.39f*h))
            // Нүктелерді қосып, тау жотасын саламыз.
            fun ridge(color: Long, vararg points: Pair<Float, Float>) {
                val path = Path().apply {
                    moveTo(0f,h)
                    for ((x,y) in points) lineTo(w*x,h*y)
                    lineTo(w,h)
                    close()
                }
                drawPath(path, Color(color))
            }
            ridge(0xFF347873, .33f to 1f,.69f to .4f,.8f to .64f,1f to .26f)
            ridge(0xFF64B89B, .47f to 1f,.83f to .55f,1f to .78f)
            ridge(0xFF125952, 0f to .86f,.46f to .74f,.7f to .94f,1f to .58f)
        }
        // Ұшақ белгісін тақырыптан оңға орналастырамыз.
        Icon(Icons.Rounded.FlightTakeoff, null, tint = Color.White,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 13.dp, end = 22.dp).size(26.dp))
        Column(Modifier.padding(20.dp).fillMaxWidth(.72f)) {
            Text(caption, color = Color(0xFFDDD9FF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(title, color = Color.White, fontSize = 27.sp, lineHeight = 32.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp,bottom = 14.dp))
        }
    }
}
