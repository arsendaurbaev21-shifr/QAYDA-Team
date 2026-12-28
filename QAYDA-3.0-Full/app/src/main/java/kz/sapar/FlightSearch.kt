package kz.sapar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val displayDate = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

// Демо кесте интернетсіз жұмыс істейді. Бағалар мен уақыттар мысал ретінде берілген.
internal fun demoFlights(day: LocalDate) = listOf(
    Triple("07:15", "14:35", "128 500 ₸"),
    Triple("12:40", "20:20", "142 900 ₸"),
    Triple("16:30", "23:45", "119 000 ₸")
).mapIndexed { index, (departure, arrival, price) ->
    DemoFlight("QY " + (100 + day.dayOfYear + index * 10), departure, arrival, price)
}

internal data class DemoFlight(val number: String, val departure: String, val arrival: String, val price: String)

@Composable
fun FlightSearch(from: String, to: String, first: String, last: String) {
    val today = LocalDate.now()
    // start ұшу күнін сақтайды. end бос болса, жолаушы бір бағытқа ұшады.
    var start by rememberSaveable { mutableStateOf(LocalDate.parse(first)) }
    var end by rememberSaveable { mutableStateOf<LocalDate?>(LocalDate.parse(last)) }
    // step күнтізбені басқарады. 0 — жабық, 1 — ұшу, 2 — қайту.
    var step by rememberSaveable { mutableIntStateOf(0) }
    // Қала немесе күн өзгерсе, ескі іздеу нәтижесін жасырамыз.
    var results by rememberSaveable(from, to, start, end) { mutableStateOf(false) }
    OutlinedButton({ step = 1 }, Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.FlightTakeoff,null)
        Text("  Ұшу · " + start.format(displayDate))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({ step = 2 }, Modifier.weight(1f)) {
            Icon(Icons.Rounded.FlightLand,null)
            Text(end?.let { "  Қайту · " + it.format(displayDate) } ?: "  Қайту күнін қосу")
        }
        // Қайту күнінің жанындағы × тек end мәнін тазалайды.
        if (end != null) IconButton({ end = null }) { Icon(Icons.Rounded.Close,"Қайту күнін алып тастау") }
    }
    Text(if (end == null) "Бір бағыт · 1 жолаушы" else "Бару және қайту · 1 жолаушы",color=Violet)
    // key(step) ұшу күнінен қайту күніне өткенде жаңа күнтізбе жасайды.
    if (step != 0) key(step) {
        val returning = step == 2
        FlightCalendar(returning, if (returning) start else today,
            if (returning) end ?: start else start,
            close = {
                // Қайту терезесіндегі × ұшу күнін сақтайды.
                if (returning) end = null
                step = 0
            }) { date ->
                // Қайту күні таңдалса, оны сақтап, күнтізбені жабамыз.
                if (returning) {
                    end = date
                    step = 0
                } else {
                    // Ұшу күнін сақтап, ескі қайту күнін өшіреміз. step = 2 қайту күнтізбесін бірден ашады.
                    start = date
                    end = null
                    step = 2
                }
            }
    }
    // Екі қаланы салыстырғанда шеткі бос орындар мен әріп регистрін елемейміз.
    val same = from.isNotBlank() && from.trim().equals(to.trim(),true)
    if (same) Text("Екі түрлі қаланы таңдаңыз.",color=MaterialTheme.colorScheme.error)
    Text("Демо рейстер · Әр бағыт бөлек брондалады. Нақты ақша алынбайды.",color=Gray)
    Button({ results = true },Modifier.fillMaxWidth(),
        enabled = from.isNotBlank() && to.isNotBlank() && !same && start >= today) {
        Text("Рейстерді көру")
    }
    // Рейстерді сыртқы браузерге өтпей, осы қосымшадағы терезеде көрсетеміз.
    if (results) Dialog({ results=false },DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal=18.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    IconButton({ results=false }) { Icon(Icons.Rounded.ArrowBack,"Іздеуге оралу") }
                    Text("Демо рейстер",style=MaterialTheme.typography.titleLarge)
                }
                Text("1 жолаушы · Бағалар әр бағытқа бөлек көрсетілген", color=Gray)
                Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical=16.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    FlightLeg(from.trim(),to.trim(),start,"Ұшу")
                    // Қайту күні таңдалмаса, тек бірінші бағыт көрсетіледі.
                    end?.let {
                        HorizontalDivider()
                        FlightLeg(to.trim(),from.trim(),it,"Қайту")
                    }
                    OutlinedButton({ results=false }, Modifier.fillMaxWidth()) { Text("Іздеуді өзгерту") }
                }
            }
        }
    }
}

@Composable
private fun FlightLeg(from:String, to:String, date:LocalDate, label:String) {
    Text("$label · " + date.format(displayDate),color=Violet)
    Text("$from → $to",style=MaterialTheme.typography.headlineSmall)
    demoFlights(date).forEach { flight ->
        Card(Modifier.fillMaxWidth(),shape=Round) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("QAYDA Air · " + flight.number,color=Gray)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(flight.departure,style=MaterialTheme.typography.titleLarge)
                    HorizontalDivider(Modifier.weight(1f).padding(horizontal=10.dp))
                    Icon(Icons.Rounded.FlightTakeoff,null,tint=Violet)
                    HorizontalDivider(Modifier.weight(1f).padding(horizontal=10.dp))
                    Text(flight.arrival,style=MaterialTheme.typography.titleLarge)
                }
                Text(flight.price,style=MaterialTheme.typography.titleMedium,color=Violet)
                // Ұшу және қайту рейстерінің бағыты мен күні бөлек сақталады.
                BookingActions(Offer("Авиабилет", "$from → $to",
                    date.format(displayDate) + " · " + flight.number + " · " +
                        flight.departure + " – " + flight.arrival, flight.price))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlightCalendar(returning: Boolean, min: LocalDate, initial: LocalDate,
                           close: () -> Unit, choose: (LocalDate) -> Unit) {
    // Material күнтізбесі күндерді UTC миллисекундымен сақтайды.
    val max = maxOf(min, initial, LocalDate.now().plusYears(3))
    // Ұшу үшін бүгіннен, қайту үшін ұшу күнінен бастап таңдауға рұқсат береміз.
    val allowed = remember(min) { object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) =
            utcTimeMillis / 86400000L in min.toEpochDay()..max.toEpochDay()
        override fun isSelectableYear(year: Int) = year in min.year..max.year
    } }
    val state = rememberDatePickerState(initialDisplayedMonthMillis =
        initial.coerceIn(min,max).toEpochDay()*86400000L,
        yearRange = min.year..max.year, selectableDates = allowed)
    Dialog(close, DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.widthIn(max=420.dp).fillMaxWidth().safeDrawingPadding(), shape=Round) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.padding(start=20.dp,end=6.dp,top=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(if (returning) "Қайту күнін таңдаңыз" else "Ұшу күнін таңдаңыз",
                        Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                    IconButton(close) { Icon(Icons.Rounded.Close,if (returning) "Бір бағыт" else "Жабу") }
                }
                if (returning) Text("Ұшу · "+min.format(displayDate)+"   •   × Бір бағыт",
                    Modifier.padding(horizontal=20.dp),color=Violet)
                DatePicker(state=state,title=null,headline=null,showModeToggle=false)
            }
        }
    }
    // Пайдаланушы күнді басқанда миллисекундты күнге айналдырып, choose функциясына береміз.
    LaunchedEffect(state.selectedDateMillis) {
        state.selectedDateMillis?.let { choose(LocalDate.ofEpochDay(it/86400000L)) }
    }
}
