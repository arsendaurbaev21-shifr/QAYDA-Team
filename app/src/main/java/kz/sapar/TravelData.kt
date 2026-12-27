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

import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import org.json.JSONObject
import kotlinx.coroutines.*
import java.net.URL
import java.net.HttpURLConnection
import java.util.Locale
import java.io.File

// Карта мен ауа райы бірдей астана координаттарын қолданады.
private fun JSONObject.point(code: String): Offset? {
    val pair = optJSONArray(code) ?: return null
    return Offset(pair.getDouble(1).toFloat(), pair.getDouble(0).toFloat())
}

@Composable
fun WorldMap(c: Country, countries: List<Country>, pick: (String)->Unit) {
    val ctx = LocalContext.current
    val points = remember { assetJson(ctx,"capitals.json") }
    val center = points.point(c.code) ?: Offset.Zero
    var zoom by rememberSaveable { mutableFloatStateOf(2.5f) }
    var x by remember { mutableFloatStateOf(center.x) }
    var y by remember { mutableFloatStateOf(center.y) }
    // Natural Earth шекараларын бір рет векторлық жолға айналдырамыз.
    val land = remember {
        val path = Path()
        ctx.assets.open("earth.txt").bufferedReader().forEachLine { line ->
            val numbers = line.split(" ").map { it.toFloat() }
            path.moveTo(numbers[0],-numbers[1])
            for (i in 2 until numbers.size step 2) path.lineTo(numbers[i],-numbers[i+1])
            path.close()
        }
        path
    }
    val markers = remember(countries) { countries.mapNotNull { country -> points.point(country.code)?.let { country.code to it } } }
    Canvas(Modifier.fillMaxWidth().height(275.dp).clip(Round).background(Color(0xFFCCE9FA))
        .pointerInput(c.code) {
            detectTransformGestures { _,pan,scale,_ ->
                zoom = (zoom*scale).coerceIn(1f,32f)
                val unit = size.width*zoom/360f
                x = (x-pan.x/unit).coerceIn(-180f,180f)
                y = (y+pan.y/unit).coerceIn(-90f,90f)
            }
        }.pointerInput(markers) {
            detectTapGestures { tap ->
                val unit = size.width*zoom/360f
                val origin = centerOffset(size.width.toFloat(),size.height.toFloat(),x,y,unit)
                fun distance(p: Offset) = (origin + Offset(p.x,-p.y)*unit - tap).getDistance()
                markers.minByOrNull { distance(it.second) }?.takeIf { distance(it.second)<20.dp.toPx() }?.let { pick(it.first) }
            }
        }) {
        val unit = size.width*zoom/360f
        val origin = centerOffset(size.width,size.height,x,y,unit)
        withTransform({ translate(origin.x,origin.y); scale(unit,unit,Offset.Zero) }) {
            drawPath(land,Color(0xFFFEFCF1))
            drawPath(land,Color(0xFF8CB8B3),style = Stroke(1.5f/unit))
        }
        fun project(p: Offset) = origin + Offset(p.x,-p.y)*unit
        markers.forEach { drawCircle(Color(0xFF6254B9),2.dp.toPx(),project(it.second)) }
        if (points.has(c.code)) {
            drawCircle(Color.White,9.dp.toPx(),project(center))
            drawCircle(Color(0xFFE64255),6.dp.toPx(),project(center))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ zoom=(zoom/1.7f).coerceAtLeast(1f) }) { Icon(Icons.Rounded.Remove,"Кішірейту") }
        TextButton({ x=center.x; y=center.y; zoom=2.5f },Modifier.weight(1f)) { Text(c.capital.ifBlank { "Ортаға" }) }
        IconButton({ zoom=(zoom*1.7f).coerceAtMost(32f) }) { Icon(Icons.Rounded.Add,"Үлкейту") }
    }
    Text("Natural Earth · Картаны жылжытып, екі саусақпен үлкейтіңіз."+
        if (countries.size>1) " Нүктені түртіп, елді таңдаңыз." else "",color=Gray,fontSize=13.sp)
    MapButton(c)
}

private fun centerOffset(w:Float,h:Float,x:Float,y:Float,unit:Float) = Offset(w/2-x*unit,h/2+y*unit)

// Онлайн жауап болмаса, соңғы сәтті сұраудың көшірмесін оқимыз.
@Composable
private fun Online(url:String, file:String, content:@Composable (JSONObject)->Unit) {
    val ctx = LocalContext.current
    var result by remember(url) { mutableStateOf<JSONObject?>(null) }
    var status by remember(url) { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(url,retry) {
        status = "Жүктелуде…"
        val cache = File(ctx.cacheDir,file)
        val (json,message) = withContext(Dispatchers.IO) {
            try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout=7000
                connection.readTimeout=8000
                val raw = try { connection.inputStream.bufferedReader().use { it.readText() } }
                    finally { connection.disconnect() }
                val data = JSONObject(raw)
                require(data.has("rates") || data.has("current"))
                runCatching { cache.writeText(raw) }
                data to ""
            } catch (e:Exception) {
                val old = runCatching { JSONObject(cache.readText()) }.getOrNull()
                old to if (old==null) "Желіге қосылу мүмкін болмады" else "Офлайн · соңғы көшірме"
            }
        }
        result=json
        status=message
    }
    if (status.isNotBlank()) Text(status,color=Gray)
    result?.let { content(it) }
    TextButton({retry++},enabled=status!="Жүктелуде…") { Text("Жаңарту") }
}

@Composable
fun Weather(c: Country) {
    val ctx = LocalContext.current
    val point = remember(c.code) { assetJson(ctx,"capitals.json").point(c.code) }
    if (point == null) { Text("Астана координаттары жоқ"); return }
    Online("https://api.open-meteo.com/v1/forecast?latitude=${point.y}&longitude=${point.x}&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto","weather-"+c.code) { data ->
        val current = data.optJSONObject("current") ?: return@Online
        val condition = when(current.optInt("weather_code")) {
            0 -> "Ашық"
            in 1..3 -> "Бұлтты"
            45,48 -> "Тұман"
            in 71..77,85,86 -> "Қар"
            in 95..99 -> "Найзағай"
            else -> "Жауын-шашын"
        }
        Banner(current.optString("temperature_2m")+" °C",c.capital+" · "+condition)
        Text("Жел · "+current.optString("wind_speed_10m")+" км/сағ")
        Text("Жергілікті уақыт · "+current.optString("time").replace('T',' '),color=Gray)
    }
    TextButton({browse(ctx,"https://open-meteo.com/")}) { Text("Weather data by Open-Meteo ↗") }
}

// Екі валюта да бір базалық валютаға қатысты берілген.
fun convert(amount:Double,from:Double,to:Double):Double {
    require(amount.isFinite() && amount>=0 && from>0 && to>0)
    return amount/from*to
}

@Composable
fun Converter(c: Country) {
    val ctx = LocalContext.current
    Online("https://open.er-api.com/v6/latest/KZT","currency-kzt") { data ->
        val rates = data.getJSONObject("rates")
        val local = c.currency.take(3).takeIf { it!="KZT" && rates.has(it) } ?: "USD"
        var from by rememberSaveable { mutableStateOf("KZT") }
        var to by rememberSaveable { mutableStateOf(local) }
        var amount by rememberSaveable { mutableStateOf("10000") }
        var choose by remember { mutableIntStateOf(0) }
        OutlinedTextField(amount,{ amount=it.replace(',','.').take(14) },Modifier.fillMaxWidth(),
            label={Text("Сома")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
        Row(verticalAlignment=Alignment.CenterVertically) {
            OutlinedButton({choose=1},Modifier.weight(1f)) { Text(from+" ▾") }
            IconButton({ val old=from; from=to; to=old }) { Icon(Icons.Rounded.SwapHoriz,"Ауыстыру") }
            OutlinedButton({choose=2},Modifier.weight(1f)) { Text(to+" ▾") }
        }
        if (choose!=0) {
            var q by remember { mutableStateOf("") }
            OutlinedTextField(q,{q=it.take(3)},label={Text("Валюта коды")},singleLine=true)
            Column(Modifier.heightIn(max=180.dp).verticalScroll(rememberScrollState())) {
                rates.keys().asSequence().sorted().filter { it.contains(q,true) }.forEach { iso ->
                    TextButton({ if (choose==1) from=iso else to=iso; choose=0 },Modifier.fillMaxWidth()) { Text(iso) }
                }
            }
        }
        val value=amount.toDoubleOrNull()?.takeIf { it.isFinite() && it>=0 && it<=1e14 }
        if (value!=null && rates.has(from) && rates.has(to)) {
            val sum=convert(value,rates.getDouble(from),rates.getDouble(to))
            Text(String.format(Locale.US,"%,.2f %s",sum,to),fontSize=27.sp,fontWeight=FontWeight.Bold,color=Violet)
        } else Text("Дұрыс сома енгізіңіз")
        Text("Анықтамалық бағам · "+data.optString("time_last_update_utc"),color=Gray)
    }
    TextButton({browse(ctx,"https://www.exchangerate-api.com")}) { Text("Rates by ExchangeRate-API ↗") }
}
