package kz.sapar

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun tenge(price: Long) = String.format(Locale.US,"%,d", price).replace(',', ' ') + " ₸"

@Composable
fun DemoHotels(city: String, start: String, end: String, valid: Boolean) {
    // Қала не күн өзгерсе, бұрын ашылған нәтижені жабамыз.
    var show by rememberSaveable(city,start,end) { mutableStateOf(false) }
    // Шығу күнінен кіру күнін азайтып, түн санын табамыз. Мысалы, 3-інен 6-сына дейін — 3 түн.
    val nights = if (valid) ChronoUnit.DAYS.between(LocalDate.parse(start),LocalDate.parse(end)) else 0
    Text("Демо қонақүйлер · Бронь $HOLD_MINUTES минут сақталады. Нақты ақша алынбайды.",color=Gray)
    // Дұрыс күн мен қала енгізілгенде ғана тізімді ашуға болады.
    Button({show = !show},Modifier.fillMaxWidth(),enabled=valid && city.isNotBlank()) {
        Text(if (show) "Тізімді жию" else "Қонақүйлерді көру")
    }
    // Тізім жабық болса немесе түн саны нөл болса, карточкаларды салмаймыз.
    if (!show || nights < 1) return
    Text(city.trim()+" · $nights түн · 1 қонақ",style=MaterialTheme.typography.titleLarge)
    // Жалпы сома кіру мен шығу күндерінің айырмасымен есептеледі.
    listOf(Triple("Aspan Stay",18500L,"Стандарт · Wi-Fi"),
        Triple("Samal Garden",32000L,"Таңғы ас · Бақ көрінісі"),
        Triple("Orda Grand",54500L,"Люкс · Бассейн және спа")).forEachIndexed { i,(name,price,info) ->
        Card(Modifier.fillMaxWidth(),shape=Round) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Hotel,null,tint=Violet)
                    Text(name,Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                    Text("★".repeat(i+3),color=Violet)
                }
                Text(info)
                Text(tenge(price)+" / түн",color=Gray)
                HorizontalDivider()
                Text("Барлығы · "+tenge(price*nights),style=MaterialTheme.typography.titleMedium,color=Violet)
                // Төлемге бір түннің бағасын емес, барлық түннің сомасын береміз.
                BookingActions(Offer("Қонақүй", "$name · ${city.trim()}",
                    "$start — $end · $nights түн", tenge(price * nights)))
            }
        }
    }
}
