package kz.sapar

import android.content.*
import android.os.Build
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.*

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.animateContentSize
import org.json.JSONObject

private val actions = listOf("Авиабилет","Қонақүй","Карта","Ауа райы","Валюта","Виза")
private val icons = listOf(Icons.Rounded.FlightTakeoff,Icons.Rounded.Hotel,Icons.Rounded.Map,
    Icons.Rounded.WbSunny,Icons.Rounded.CurrencyExchange,Icons.Rounded.Description)
private val tones = listOf(0xFF5746DB,0xFFE95346,0xFF008E79,0xFFE89316,0xFF2473CF,0xFF9E43AF)

// Алты қызмет елдің бетінде де, басты бетте де қолжетімді.
@Composable
fun Services(model: TravelModel, all: List<Country>, open: (String)->Unit, fixed: Country? = null) {
    // selected ашық қызметтің нөмірін сақтайды. −1 болса, ешбір қызмет ашылмаған.
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var code by rememberSaveable { mutableStateOf(fixed?.code ?: "TR") }
    // Ел бетінен кірсек, сол елді аламыз. Басты бетте тізімнен таңдалған кодты іздейміз.
    val c = fixed ?: all.find { it.code == code } ?: all.firstOrNull() ?: return
    val plans by model.plans.collectAsStateWithLifecycle()
    Surface(shape = Round) {
        Column(Modifier.padding(8.dp)) {
            repeat(2) { row ->
                Row {
                    repeat(3) { col ->
                        // Әр қатарда үш белгі бар. Қатар мен бағаннан қызмет нөмірін есептейміз.
                        val i = row*3+col
                        val tone = Color(tones[i])
                        Column(Modifier.weight(1f).clip(Round).clickable { selected = i }.padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(tone.copy(alpha = .14f)),
                                contentAlignment = Alignment.Center) {
                                Icon(icons[i],null,tint = tone,modifier = Modifier.size(26.dp))
                            }
                            Text(actions[i],fontSize = 13.sp,fontWeight = FontWeight.SemiBold,modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
    if (selected < 0) return
    Dialog({ selected = -1 }, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().widthIn(max = 620.dp).padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icons[selected],null,tint = Violet)
                    Text(actions[selected], Modifier.weight(1f).padding(12.dp), fontSize = 23.sp,fontWeight = FontWeight.Bold)
                    // × батырмасы selected мәнін бастапқы күйге қайтарып, терезені жабады.
                    IconButton({selected = -1}) { Icon(Icons.Rounded.Close,"Жабу") }
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    var picker by rememberSaveable { mutableStateOf(false) }
                    if (fixed == null) {
                        OutlinedButton({ picker = !picker }, Modifier.fillMaxWidth()) {
                            Text(c.flag()+"  "+c.title, Modifier.weight(1f))
                            Icon(Icons.Rounded.ExpandMore,"Елді ауыстыру")
                        }
                    } else Text(c.flag()+"  "+c.title, fontWeight = FontWeight.Bold)
                    if (picker) {
                        var q by rememberSaveable { mutableStateOf("") }
                        OutlinedTextField(q,{ q = it }, Modifier.fillMaxWidth(),label = { Text("Ел немесе астана") },singleLine = true)
                        // filter іздеу мәтініне сәйкес елдерді ғана қалдырады.
                        val options = all.filter { it.matches(q,"") }
                        if (options.isEmpty()) Text("Ел табылмады")
                        options.forEach { item ->
                            Text(item.flag()+"  "+item.title,Modifier.fillMaxWidth().clickable {
                                code = item.code
                                picker = false
                            }.padding(10.dp))
                        }
                    } else key(c.code) {
                        // when қызмет нөміріне қарай тиісті экранды ашады.
                        when (selected) {
                            0,1 -> SearchTravel(c,model.settings.city,plans.find { it.code == c.code },selected == 0)
                            2 -> WorldMap(c,all) { code = it }
                            3 -> Weather(c)
                            4 -> Converter(c)
                            5 -> VisaInfo(c)
                        }
                        if (fixed == null) TextButton({ selected = -1; open(c.code) }) { Text("Ел туралы ақпарат →") }
                    }
                }
            }
        }
    }
}

// Іздеу деректерін тек батырма басылғанда сыртқы сервиске жібереміз.
fun browse(context: Context, url: String) {
    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    catch (_: ActivityNotFoundException) { Toast.makeText(context,"Браузер табылмады",Toast.LENGTH_SHORT).show() }
}

@Composable
private fun SearchTravel(c: Country, origin: String, plan: Plan?, flight: Boolean) {
    var from by rememberSaveable { mutableStateOf(origin) }
    // Баратын қалаға бірінші астананы ұсынамыз. Астана бос болса, ел атауын қоямыз.
    var to by rememberSaveable { mutableStateOf(c.capital.substringBefore(',').ifBlank { c.title }) }
    val today = LocalDate.now()
    // Жоспардағы күн өтіп кетсе, бүгіннен жеті күн кейінгі күнді ұсынамыз.
    var start by rememberSaveable { mutableStateOf(plan?.start?.takeIf { it >= today.toString() } ?: today.plusDays(7).toString()) }
    var end by rememberSaveable { mutableStateOf(plan?.end?.takeIf { it > start } ?: LocalDate.parse(start).plusDays(3).toString()) }
    if (flight) OutlinedTextField(from,{from=it},Modifier.fillMaxWidth(),label={Text("Қайдан")},singleLine=true)
    OutlinedTextField(to,{to=it},Modifier.fillMaxWidth(),label={Text(if (flight) "Қайда" else "Қала")},singleLine=true)
    // Авиабилет таңдалса, рейс экранын көрсетіп, қонақүй бөлігіне өтпейміз.
    if (flight) {
        FlightSearch(from, to, start, end)
        return
    }
    DateField("Кіру",start,"") { start=it }
    DateField("Шығу",end,start) { end=it }
    // Қонақүйден шығу күні кіру күнінен кейін болуы керек.
    val ok = searchDates(start,end,today,false,false)
    if (!ok) Text("Бүгіннен бастап дұрыс күндерді таңдаңыз.",color=MaterialTheme.colorScheme.error)
    DemoHotels(to, start, end, ok)
}

fun searchDates(start: String,end: String,today: LocalDate,oneWay: Boolean,flight: Boolean) =
    runCatching { val first = LocalDate.parse(start)
        first >= today && ((flight && oneWay) || LocalDate.parse(end) > first || (flight && end == start))
    }.getOrDefault(false)

fun assetJson(context: Context,file: String) = context.assets.open(file).bufferedReader().use { JSONObject(it.readText()) }

@Composable
fun VisaInfo(c: Country) {
    val ctx = LocalContext.current
    // Ел коды өзгергенде виза шартын телефондағы visa.json файлынан қайта оқимыз.
    val visa = remember(c.code) { assetJson(ctx,"visa.json").optString(c.code,"Дерек жоқ. Елшіліктен нақтылаңыз.") }
    var expanded by rememberSaveable(c.code) { mutableStateOf(true) }
    val domestic = c.code == "KZ"
    val japan = c.code == "JP"
    // Қазақстанға, Жапонияға және басқа бағыттарға бөлек дайындық тізімін құрамыз.
    val docs = when {
        domestic -> listOf("Жеке куәлік немесе паспорт", "Билет және тұратын жердің растауы")
        japan -> listOf("Қол қойылған визалық сауалнама және 4,5 × 3,5 см фото",
            "Паспорт және жеке деректер бетінің қағаз көшірмесі",
            "Қаражатты растайтын құжат (мысалы, банк анықтамасы мен шот көшірмесі)",
            "Жапонияда болу бағдарламасы, тұратын жер туралы ақпарат",
            "Кіру және шығу билеттерінің броні")
        else -> buildList {
            add("Паспорттың жарамдылық мерзімін тексеру")
            if (visa.startsWith("Виза қажет")) {
                add("Виза сауалнамасы, фото және паспорт көшірмесі")
                add("Консулдық алым мен өтініш беру тәртібін тексеру")
            } else if (!visa.startsWith("Визасыз") || visa.contains("ETA")) {
                add("Виза немесе электрондық рұқсат шарттарын тексеру")
            }
            add("Қайту немесе келесі бағытқа билет")
            add("Қонақүй броні немесе шақырушының мекенжайы")
            add("Сапар қаражатын растау және медициналық сақтандыру")
        }
    }
    Surface(shape = Round, color = Mint) {
        Column(Modifier.fillMaxWidth().padding(16.dp).animateContentSize(),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ҚР азаматтары · Туристік сапар",fontWeight = FontWeight.Bold)
            Text(if (domestic) "Қазақстан ішіндегі сапар" else visa,fontSize = 19.sp)
            // Батырманы басқан сайын құжаттар тізімі ашылады немесе жиналады.
            TextButton({ expanded = !expanded },Modifier.fillMaxWidth()) {
                Text(if (japan) "Туристік виза құжаттары" else "Дайындық тізімі",Modifier.weight(1f))
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,if(expanded) "Жию" else "Ашу")
            }
            if (expanded) {
                Text(if (japan) "Елшіліктің негізгі тізімі. Жағдайыңызға қарай қосымша құжат сұралуы мүмкін."
                    else "Жалпы ұсыныстар. Барлық құжат әр сапарға міндетті емес.",fontSize=13.sp)
                docs.forEach { doc ->
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Description,null,tint=Violet,modifier=Modifier.size(19.dp))
                        Text(doc,fontSize=15.sp)
                    }
                }
                if (japan) TextButton({browse(ctx,"https://www.kz.emb-japan.go.jp/itpr_ru/11_000001_00349.html")}) {
                    Text("Жапония елшілігінің толық тізімі ↗")
                }
            }
            if (!domestic) {
                Text("Офлайн анықтама. Виза шарттары өзгеруі мүмкін. Сапар алдында СІМ мен елшіліктен нақтылаңыз.",fontSize=13.sp)
                TextButton({browse(ctx,"https://www.gov.kz/org/mfa/activities/34741?lang=kk&parentId=3064")}) { Text("ҚР СІМ кестесін ашу ↗") }
            }
        }
    }
}
