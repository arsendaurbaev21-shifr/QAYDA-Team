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
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var code by rememberSaveable { mutableStateOf(fixed?.code ?: "TR") }
    val c = fixed ?: all.find { it.code == code } ?: all.firstOrNull() ?: return
    val plans by model.plans.collectAsStateWithLifecycle()
    Surface(shape = Round) {
        Column(Modifier.padding(8.dp)) {
            repeat(2) { row ->
                Row {
                    repeat(3) { col ->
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
                        val options = all.filter { it.matches(q,"") }
                        if (options.isEmpty()) Text("Ел табылмады")
                        options.forEach { item ->
                            Text(item.flag()+"  "+item.title,Modifier.fillMaxWidth().clickable {
                                code = item.code
                                picker = false
                            }.padding(10.dp))
                        }
                    } else key(c.code) {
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
    val ctx = LocalContext.current
    var from by rememberSaveable { mutableStateOf(origin) }
    var to by rememberSaveable { mutableStateOf(c.capital.substringBefore(',').ifBlank { c.title }) }
    val today = LocalDate.now()
    var start by rememberSaveable { mutableStateOf(plan?.start?.takeIf { it >= today.toString() } ?: today.plusDays(7).toString()) }
    var end by rememberSaveable { mutableStateOf(plan?.end?.takeIf { it > start } ?: LocalDate.parse(start).plusDays(3).toString()) }
    var oneWay by rememberSaveable { mutableStateOf(false) }
    if (flight) OutlinedTextField(from,{from=it},Modifier.fillMaxWidth(),label={Text("Қайдан")},singleLine=true)
    OutlinedTextField(to,{to=it},Modifier.fillMaxWidth(),label={Text(if (flight) "Қайда" else "Қала")},singleLine=true)
    DateField(if (flight) "Ұшу" else "Кіру",start,"") { start=it }
    if (flight) Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(oneWay,{oneWay=it})
        Text("Бір бағыт")
    }
    if (!oneWay) DateField(if (flight) "Қайту" else "Шығу",end,start) { end=it }
    val ok = searchDates(start,end,today,oneWay,flight)
    if (!ok) Text("Бүгіннен бастап дұрыс күндерді таңдаңыз.",color=MaterialTheme.colorScheme.error)
    val provider = if (flight) "Google Flights" else "Booking.com"
    Text("Баға мен бос орындар $provider сайтында көрсетіледі. Брондау сол жерде жасалады.",color=Gray)
    Button({
        val link = if (flight) {
            val text = "Flights from $from to $to on $start" + if (oneWay) " one way" else " returning $end"
            "https://www.google.com/travel/flights?q="+Uri.encode(text)
        } else "https://www.booking.com/searchresults.html?ss="+Uri.encode(to)+
            "&checkin=$start&checkout=$end&group_adults=1&no_rooms=1"
        browse(ctx,link)
    }, Modifier.fillMaxWidth(), enabled = ok && to.isNotBlank() && (!flight || (from.isNotBlank() && !from.trim().equals(to.trim(),true)))) {
        Text("$provider арқылы іздеу")
    }
}

fun searchDates(start: String,end: String,today: LocalDate,oneWay: Boolean,flight: Boolean) =
    runCatching { val first = LocalDate.parse(start)
        first >= today && ((flight && oneWay) || LocalDate.parse(end) > first || (flight && end == start))
    }.getOrDefault(false)

fun assetJson(context: Context,file: String) = context.assets.open(file).bufferedReader().use { JSONObject(it.readText()) }

@Composable
fun VisaInfo(c: Country) {
    val ctx = LocalContext.current
    val visa = remember(c.code) { assetJson(ctx,"visa.json").optString(c.code,"Бұл бағыт бойынша СІМ дерегін тексеріңіз") }
    Surface(shape = Round, color = Mint) {
        Column(Modifier.fillMaxWidth().padding(16.dp).animateContentSize(),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ҚР азаматының паспорты",fontWeight = FontWeight.Bold)
            Text(if (c.code == "KZ") "Қазақстан ішіндегі сапар" else visa,fontSize = 19.sp)
            Text("СІМ кестесінің 27.12.2026 күнгі көшірмесі. Ережелер өзгеруі мүмкін. Жолға шығар алдында елшілік пен СІМ-нен нақтылаңыз.",fontSize = 13.sp)
            TextButton({browse(ctx,"https://www.gov.kz/org/mfa/activities/34741?lang=kk&parentId=3064")}) { Text("ҚР СІМ кестесін ашу ↗") }
        }
    }
}
