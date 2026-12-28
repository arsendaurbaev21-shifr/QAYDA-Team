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

import android.app.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat

// Профиль телефонда сақталады. Жүрек сапар жоспарын өзгертпейді.
class Preferences(app: Context) {
    private val store = app.getSharedPreferences("traveller", Context.MODE_PRIVATE)
    var name by mutableStateOf(store.getString("name","").orEmpty())
    var city by mutableStateOf(store.getString("city","Алматы").orEmpty())
    var dark by mutableStateOf(store.getBoolean("dark",false))
    var hearts by mutableStateOf(store.getStringSet("hearts",emptySet()).orEmpty())
    // Профиль баптауларын қосымшаны қайта ашқанда жоғалмас үшін телефонға жазамыз.
    fun save() {
        store.edit().putString("name",name).putString("city",city)
            .putBoolean("dark",dark).putStringSet("hearts",hearts).apply()
    }
}

@Composable
fun Heart(p: Preferences, code: String) {
    val liked = code in p.hearts
    IconButton({
        p.hearts = if (liked) p.hearts - code else p.hearts + code
        p.save()
    }) {
        Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            if (liked) "Таңдаулыдан алу" else "Таңдаулыға қосу",
            tint = if (liked) Color(0xFFEF5064) else Gray)
    }
}

@Composable
fun Profile(model: TravelModel, countries: List<Country>, open: (String) -> Unit) {
    val p = model.settings
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Banner(p.name.ifBlank { "Саяхатшы" }, "QAYDA   /   3.0")
        Text("Жеке мәліметтер осы құрылғыда сақталады.", color = Gray)
        OutlinedTextField(p.name, { p.name = it.take(32); p.save() }, Modifier.fillMaxWidth(),
            label = { Text("Есіміңіз") }, singleLine = true)
        OutlinedTextField(p.city, { p.city = it.take(60); p.save() }, Modifier.fillMaxWidth(),
            label = { Text("Ұшатын қала") }, singleLine = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Қараңғы режим", Modifier.weight(1f))
            Switch(p.dark, { p.dark = it; p.save() })
        }
        Text("Таңдаулы бағыттар · ${p.hearts.size}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        if (p.hearts.isEmpty()) Text("Елдің жанындағы жүректі басыңыз.", color = Gray)
        countries.filter { it.code in p.hearts }.forEach { c ->
            Surface({ open(c.code) }, shape = Round) {
                Row(Modifier.padding(10.dp),verticalAlignment = Alignment.CenterVertically) {
                    Text(c.flag()+"  "+c.title, Modifier.weight(1f))
                    Heart(p,c.code)
                }
            }
        }
    }
}

// Жергілікті уақытпен сапар алдында сағат 09:00 шамасында хабарлаймыз.
fun alarmTime(start: String, now: LocalDateTime): LocalDateTime? {
    val date = runCatching { LocalDate.parse(start) }.getOrNull() ?: return null
    return listOf(date.minusDays(1), date).map { it.atTime(9,0) }.firstOrNull { it > now }
}

fun alarms(c: Context) = c.getSharedPreferences("alarms", Context.MODE_PRIVATE)

fun updateAlarm(c: Context, code: String, start: String) {
    val manager = c.getSystemService(AlarmManager::class.java)
    val intent = Intent(c, TripAlarm::class.java).setAction(code)
    // PendingIntent Android жүйесіне кейін TripAlarm қабылдағышын шақыруға мүмкіндік береді.
    val pending = PendingIntent.getBroadcast(c,0,intent,PendingIntent.FLAG_IMMUTABLE)
    val time = alarmTime(start,LocalDateTime.now())
    if (time == null) {
        manager.cancel(pending)
        alarms(c).edit().remove(code).apply()
    } else {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
            time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
        alarms(c).edit().putString(code,start).apply()
    }
}

class TripAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.action ?: return
        // Телефон қайта қосылғанда сақталған еске салғыштарды қайта жоспарлаймыз.
        if (code == Intent.ACTION_BOOT_COMPLETED) {
            alarms(context).all.forEach { (id,date) -> updateAlarm(context,id,date.toString()) }
            return
        }
        val date = alarms(context).getString(code,null) ?: return
        alarms(context).edit().remove(code).apply()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("trips","Сапарлар",NotificationManager.IMPORTANCE_DEFAULT))
        val click = PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        // Хабарландыру қосулы болғанда ғана сапар туралы ескерту шығарамыз.
        if (manager.areNotificationsEnabled()) manager.notify(code.hashCode(),
            Notification.Builder(context,"trips").setSmallIcon(R.drawable.qayda_mono)
                .setContentTitle("Сапар жақындады · $code").setContentText("$date · Чек-листіңізді тексеріңіз")
                .setContentIntent(click).setAutoCancel(true).build())
    }
}

@Composable
fun Reminder(c: Country, model: TravelModel) {
    val context = LocalContext.current
    val plans by model.plans.collectAsStateWithLifecycle()
    val saved by model.saved.collectAsStateWithLifecycle()
    val start = plans.find { it.code == c.code }?.start.orEmpty()
    if (c.code !in saved) return
    val time = alarmTime(start,LocalDateTime.now()) ?: return
    var enabled by remember(c.code,start) { mutableStateOf(alarms(context).contains(c.code)) }
    fun change(on: Boolean) {
        enabled = on
        updateAlarm(context,c.code,if (on) start else "")
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) change(true) else Toast.makeText(context,"Хабарландыруға рұқсат жоқ",Toast.LENGTH_SHORT).show()
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Еске салу · "+time.toString().replace('T',' '), Modifier.weight(1f))
        Switch(enabled, { on ->
            if (on && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                if (Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else Toast.makeText(context,"Хабарландыруды баптаудан қосыңыз",Toast.LENGTH_SHORT).show()
            } else change(on)
        })
    }
}
