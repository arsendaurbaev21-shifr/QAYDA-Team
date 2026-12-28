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

// Бойлық пен енді бірлік сферадағы XYZ нүктесіне түрлендіреміз.
private class Vertex(lon: Float, lat: Float) {
    private val a = Math.toRadians(lon.toDouble())
    private val b = Math.toRadians(lat.toDouble())
    // Сферадағы орынды үш санмен белгілейміз. x — көлденең, y — биіктік, z — тереңдік.
    val x = (kotlin.math.cos(b)*kotlin.math.sin(a)).toFloat()
    val y = kotlin.math.sin(b).toFloat()
    val z = (kotlin.math.cos(b)*kotlin.math.cos(a)).toFloat()
}

private class GlobeView(lon:Float, lat:Float, val origin:Offset, val r:Float) {
    private val a = Math.toRadians(lon.toDouble())
    private val b = Math.toRadians(lat.toDouble())
    private val ca = kotlin.math.cos(a).toFloat()
    private val sa = kotlin.math.sin(a).toFloat()
    private val cb = kotlin.math.cos(b).toFloat()
    private val sb = kotlin.math.sin(b).toFloat()
    // Камераға қарама-қарсы жарты шар экранға түспейді.
    fun project(p:Vertex):Offset? {
        val z = p.z*ca+p.x*sa
        if (z*cb+p.y*sb < 0f) return null
        return origin + Offset(p.x*ca-p.z*sa,z*sb-p.y*cb)*r
    }
}

@Composable
fun WorldMap(c: Country, countries: List<Country>, pick: (String)->Unit) {
    val ctx = LocalContext.current
    // Астана координаттарын файлдан бір рет оқып, есте сақтаймыз.
    val points = remember { assetJson(ctx,"capitals.json") }
    val focus = points.point(c.code)
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var x by rememberSaveable { mutableFloatStateOf(focus?.x ?: 0f) }
    var y by rememberSaveable { mutableFloatStateOf(focus?.y ?: 0f) }
    // Шекараларды фондық ағында оқимыз. Дайын болғанда Compose картаны қайта сызады.
    val land by produceState<List<List<Vertex>>>(emptyList()) {
        value = withContext(Dispatchers.IO) {
            ctx.assets.open("earth.txt").bufferedReader().useLines { lines ->
                lines.map { line ->
                    val coords = line.trim().split(" ").map { it.toFloat() }
                    (0 until coords.size step 2).map { Vertex(coords[it],coords[it+1]) }
                }.toList()
            }
        }
    }
    // Координаты бар астаналардан картаға қойылатын нүктелер жасаймыз.
    val markers = remember(countries) { countries.mapNotNull { country ->
        points.point(country.code)?.let { country.code to Vertex(it.x,it.y) }
    } }
    fun reset() { x=focus?.x ?: 0f; y=focus?.y ?: 0f; zoom=1f }
    Text("3D глобус",style=MaterialTheme.typography.titleLarge)
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(Round).background(Color(0xFF090F28))
        .pointerInput(Unit) {
            // Бір саусақпен сүйреу глобусты айналдырады, екі саусақтың арасы масштабты өзгертеді.
            detectTransformGestures { _,pan,scale,_ ->
                // coerceIn масштабты 1 мен 12 аралығында ұстайды.
                zoom = (zoom*scale).coerceIn(1f,12f)
                val speed = 135f / (size.width*zoom)
                x = (x-pan.x*speed)%360f
                y = (y+pan.y*speed).coerceIn(-90f,90f)
            }
        }.pointerInput(markers) {
            // Түрткен жерге жақын көрінетін астананы тауып, оның ел кодын таңдаймыз.
            detectTapGestures(onTap = { tap ->
                val view = GlobeView(x,y,Offset(size.width/2f,size.height/2f),size.width*.44f*zoom)
                markers.mapNotNull { (code,p) -> view.project(p)?.let { code to (it-tap).getDistance() } }
                    .minByOrNull { it.second }?.takeIf { it.second < 17.dp.toPx() }?.let { pick(it.first) }
            })
        }) {
        val r = size.minDimension*.44f*zoom
        val view = GlobeView(x,y,center,r)
        val brush = androidx.compose.ui.graphics.Brush
        drawCircle(brush.radialGradient(listOf(Color(0xFF549AFF),Color.Transparent),center,r*1.13f),r*1.13f)
        drawCircle(brush.radialGradient(listOf(Color(0xFF268BC5),Color(0xFF163976),Color(0xFF071936)),
            center-Offset(r*.28f,r*.32f),r*1.4f),r)
        // Path шекара нүктелерін сызықпен қосып, бояуға болатын пішін жасайды.
        val path = Path()
        land.forEach { ring ->
            path.reset()
            var first: Offset? = null
            var last: Offset? = null
            var behind = false
            // Көкжиектен өткен жерді шардың жиегі бойымен жалғаймыз.
            fun edge(from:Offset,to:Offset) {
                val u=from-center
                val v=to-center
                val a=kotlin.math.atan2(u.y,u.x)
                val delta=kotlin.math.atan2(u.x*v.y-u.y*v.x,u.x*v.x+u.y*v.y)
                val steps=(kotlin.math.abs(delta)*48).toInt()+1
                for(i in 0..steps) {
                    val angle=a+delta*i/steps
                    path.lineTo(center.x+r*kotlin.math.cos(angle),center.y+r*kotlin.math.sin(angle))
                }
            }
            for (vertex in ring) {
                val point = view.project(vertex)
                // Нүкте арғы бетте болса, оны сызбай келесі нүктеге өтеміз.
                if (point == null) { behind=true; continue }
                if (last == null) {
                    first=point
                    path.moveTo(point.x,point.y)
                } else {
                    if (behind) edge(last,point)
                    path.lineTo(point.x,point.y)
                }
                last=point
                behind=false
            }
            if (first!=null && last!=null) {
                if (behind || view.project(ring.first())==null) edge(last,first)
                path.close()
                drawPath(path,Color(0xFF6BD1B6))
                drawPath(path,Color(0xFF286579),style=Stroke(.75.dp.toPx()))
            }
        }
        drawCircle(brush.radialGradient(listOf(Color.Transparent,Color(0x11001447),Color(0xA5001136)),center,r),r)
        drawCircle(Color(0xFF86D4FF),r,style=Stroke(1.dp.toPx()))
        markers.forEach { (code,p) ->
            val spot=view.project(p) ?: return@forEach
            if (code!=c.code) drawCircle(Color(0xDDFFFFFF),1.8.dp.toPx(),spot)
        }
        focus?.let { view.project(Vertex(it.x,it.y)) }?.let {
            drawCircle(Color.White,8.dp.toPx(),it)
            drawCircle(Color(0xFFEF4658),5.5.dp.toPx(),it)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ zoom=(zoom/1.6f).coerceAtLeast(1f) }) { Icon(Icons.Rounded.Remove,"Кішірейту") }
        TextButton({ reset() },Modifier.weight(1f)) { Text(c.capital.ifBlank { "Ортаға" }) }
        IconButton({ zoom=(zoom*1.6f).coerceAtMost(12f) }) { Icon(Icons.Rounded.Add,"Үлкейту") }
    }
    if (focus == null) Text("Астана координаттары жоқ.",color=Gray)
    Text("Саусақпен айналдырыңыз. Екі саусақпен үлкейтіңіз. Ортаға қайтару үшін астана атауын басыңыз."+
        if (countries.size>1) " Ақ нүктені түртіп, елді таңдаңыз." else "",color=Gray,fontSize=13.sp)
    Text("Natural Earth · Офлайн карта",color=Gray,fontSize=12.sp)
}

// Онлайн жауап болмаса, соңғы сәтті сұраудың көшірмесін оқимыз.
@Composable
private fun Online(url:String, file:String, content:@Composable (JSONObject)->Unit) {
    val ctx = LocalContext.current
    var result by remember(url) { mutableStateOf<JSONObject?>(null) }
    var status by remember(url) { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    // Мекенжай өзгерсе немесе «Қайталау» басылса, онлайн деректі қайта сұраймыз.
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
                // Желі істемесе, файлдағы соңғы сақталған жауапты оқып көреміз.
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
    // Ауа райын таңдалған ел астанасының координаттары бойынша сұраймыз.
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
    // Алдымен соманы ортақ валютаға, содан кейін мақсатты валютаға аударамыз.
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
            // Екі валютаның орнын ауыстыру үшін бастапқы мәнді уақытша сақтаймыз.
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
