package kz.sapar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Green: Color @Composable get() = Violet

// Экран дайын сандарды көрсетеді. Есептеу Statistics.kt ішінде.
@Composable
fun Dashboard(model: TravelModel, stats: Summary, scroll: LazyListState, explore: () -> Unit, open: (String) -> Unit) {
    LazyColumn(state = scroll, contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Overview(stats) }
        item { NextTrips(model) }
        if (stats.trips.isEmpty()) {
            item {
                Surface(shape = Round) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Алғашқы сапарыңыз", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Елді бетбелгіге сақтап, чек-лист жасаңыз. Дайындық барысы осы жерде көрінеді.", color = Gray)
                        Button(explore, Modifier.fillMaxWidth()) { Text("Ел таңдау") }
                    }
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metric("Ел", stats.trips.size, Color(0xFFE9E6FF), Modifier.weight(1f))
                    Metric("Аймақ", stats.byRegion.size, Color(0xFFADF0D9), Modifier.weight(1f))
                    Metric("Тармақ", stats.total, Sun, Modifier.weight(1f))
                }
            }
            item {
                Text("Дайын сапарлар · ${stats.ready}/${stats.trips.size}     Қалған тармақтар · ${stats.remaining}", color = Gray, fontSize = 13.sp)
                if (stats.empty > 0) Text("Чек-листі бос сапарлар · ${stats.empty}", color = Gray, fontSize = 13.sp)
            }
            item { FinanceSummary(model, stats.trips.map { it.country.code }) }
            item { Heading("Сапар бойынша") }
            // Елді басқанда оның чек-листі ашылады.
            items(stats.trips, key = { it.country.code }) { trip ->
                TripCard(trip) { open(trip.country.code) }
            }
            item { Heading("Аймақ бойынша") }
            item { Regions(stats) }
        }
    }
}

// Сақина барлық тармақтың қанша бөлігі орындалғанын көрсетеді.
@Composable
private fun Overview(stats: Summary) {
    // Орындалған тапсырмалар санын жалпы санмен салыстырып, дайындық пайызын табамыз.
    val value = percent(stats.done, stats.total)
    Row(Modifier.fillMaxWidth().clip(Round).background(Sea).padding(19.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Жалпы дайындық", color = Color(0xFFDDD9FF), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("${stats.done} / ${stats.total}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
            Text("тармақ орындалды", color = Color.White, fontSize = 13.sp)
        }
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { value / 100f }, modifier = Modifier.size(98.dp),
                color = Sun, trackColor = Color.White.copy(alpha = .17f),
                strokeWidth = 9.dp, strokeCap = StrokeCap.Round)
            Text("$value%", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// Үш көрсеткішке бірдей карточка қолданамыз.
@Composable
private fun Metric(title: String, count: Int, color: Color, modifier: Modifier) {
    Surface(modifier, shape = Round, color = color) {
        Column(Modifier.padding(12.dp)) {
            Text(count.toString(), fontSize = 25.sp, fontWeight = FontWeight.Black, color = Pine)
            Text(title, fontSize = 14.sp, color = Pine)
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, Modifier.padding(top = 5.dp), fontWeight = FontWeight.Bold, fontSize = 19.sp)
}

// Әр елдің пайызы мен алғашқы аяқталмаған тармағын көрсетеміз.
@Composable
private fun TripCard(trip: TripProgress, open: () -> Unit) {
    val value = percent(trip.done, trip.total)
    Surface(onClick = open, shape = Round, color = CardColor) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(trip.country.flag(), fontSize = 24.sp)
                Text(trip.country.title, Modifier.weight(1f).padding(horizontal = 10.dp),
                    fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("$value%", color = Green, fontWeight = FontWeight.Bold)
                Icon(Icons.Rounded.ChevronRight, "Чек-лист ашу")
            }
            Bar(value / 100f)
            val hint = when {
                trip.total == 0 -> "Чек-лист жасау"
                trip.ready -> "Барлық тармақ орындалды"
                else -> "Келесі · ${trip.next}"
            }
            Text("${trip.done}/${trip.total}  ·  $hint", color = Gray, fontSize = 14.sp)
        }
    }
}

// Жолақ ұзындығы аймақтағы сапарлар үлесіне тең.
@Composable
private fun Regions(stats: Summary) {
    Surface(shape = Round) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((region, count) in stats.byRegion.entries.sortedByDescending { it.value }) {
                Row {
                    Text(regions[region] ?: region, Modifier.weight(1f))
                    Text("$count", fontWeight = FontWeight.Bold)
                }
                Bar(count.toFloat() / stats.trips.size)
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float) {
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(Round),
        color = Green, trackColor = Color(0xFFE4EEE9))
}
