package kz.sapar

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.UUID

internal const val HOLD_MINUTES = 15
internal data class Offer(val type: String, val title: String, val details: String, val price: String)

// Секунд санын емес, бронь аяқталатын сәтті сақтаймыз. Экран жабылса да уақыт өтеді.
internal data class Booking(val offer: Offer, val id: String, val expires: Long, val paid: Boolean) {
    fun remaining(now: Long) = (expires - now).coerceAtLeast(0L)
    fun pay(now: Long): Booking? =
        if (paid || remaining(now) == 0L) null else copy(paid = true)
}

internal val LocalBookings = staticCompositionLocalOf<BookingStore> { error("BookingStore missing") }

internal class BookingStore(context: Context) {
    private val prefs = context.getSharedPreferences("demo_bookings", Context.MODE_PRIVATE)
    private val gson = Gson()
    var rows by mutableStateOf(prefs.all.values.mapNotNull { raw ->
        runCatching { gson.fromJson(raw as String, Booking::class.java) }.getOrNull()
    }.sortedByDescending { it.expires })
        private set

    // Бір ұсыныстың тек бір белсенді броні немесе төленген тапсырысы болады.
    fun find(offer: Offer) = rows.firstOrNull { it.offer == offer }

    private fun save(row: Booking) {
        prefs.edit().putString(row.id, gson.toJson(row)).apply()
        rows = listOf(row) + rows.filterNot { it.id == row.id }
    }

    fun create(offer: Offer, paid: Boolean = false) {
        val now = System.currentTimeMillis()
        val old = find(offer)
        if (old != null) {
            if (old.paid || old.remaining(now) > 0) return
            remove(old)
        }
        save(Booking(offer, UUID.randomUUID().toString(), now + HOLD_MINUTES * 60000L, paid))
    }

    // Төлем батырмасы басылған сәтте уақытты қайта тексереміз.
    fun pay(row: Booking) {
        if (find(row.offer) != row) return
        row.pay(System.currentTimeMillis())?.let(::save)
    }

    fun remove(row: Booking) {
        if (row.paid || find(row.offer) != row) return
        prefs.edit().remove(row.id).apply()
        rows = rows.filterNot { it.id == row.id }
    }
}

internal fun countdown(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0L) + 999) / 1000
    return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
}

@Composable
internal fun BookingActions(offer: Offer, history: Boolean = false) {
    val store = LocalBookings.current
    val row = store.find(offer)
    var confirm by rememberSaveable(offer,row?.id) { mutableStateOf(false) }
    var cancel by rememberSaveable(offer,row?.id) { mutableStateOf(false) }
    // Таймер тек төленбеген бронь экранда тұрғанда жаңарады.
    val remaining by key(row) { produceState(row?.remaining(System.currentTimeMillis()) ?: 0L, row) {
        if (row != null && !row.paid) {
            do {
                value = row.remaining(System.currentTimeMillis())
                if (value > 0) delay(minOf(1000L, value))
            } while (value > 0)
        } else value = 0L
    } }
    val expired = row != null && !row.paid && remaining == 0L
    if (row?.paid == true) {
        Text("✓ Төленді · Демо",color=Violet,style=MaterialTheme.typography.titleMedium)
        Text("Тапсырыс № " + row.id.take(8).uppercase(),color=Gray)
        return
    }
    LaunchedEffect(expired) { if (expired) confirm = false }
    if (expired) {
        Text("Бронь уақыты аяқталды",color=MaterialTheme.colorScheme.error)
        if (history) {
            TextButton({ store.remove(row!!) }) { Text("Тізімнен алып тастау") }
            return
        }
    }
    if (row == null || expired) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ store.create(offer) },Modifier.weight(1f)) { Text(if (expired) "Қайта брондау" else "Брондау") }
            if (!expired) Button({ confirm = true },Modifier.weight(1f)) { Text("Бірден төлеу") }
        }
        Text("Бронь мерзімі · $HOLD_MINUTES минут",color=Gray,style=MaterialTheme.typography.bodySmall)
    } else {
        Text("Бронь сақталды · " + countdown(remaining),color=Violet,style=MaterialTheme.typography.titleMedium)
        LinearProgressIndicator(progress={remaining.toFloat() / (HOLD_MINUTES * 60000f)},modifier=Modifier.fillMaxWidth())
        Button({ confirm=true },Modifier.fillMaxWidth()) { Text("Төлеу · " + offer.price) }
        TextButton({ cancel=true }) { Text("Броньнан бас тарту") }
    }
    if (cancel && row != null) AlertDialog(onDismissRequest={cancel=false},
        title={Text("Броньнан бас тартасыз ба?")},text={Text(offer.title)},
        confirmButton={ TextButton({ cancel=false; store.remove(row) }) { Text("Иә, бас тарту") } },
        dismissButton={ TextButton({ cancel=false }) { Text("Броньды сақтау") } })
    if (confirm && !expired) AlertDialog(onDismissRequest={confirm=false},
        title={ Text("Демо төлем") },
        text={
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(offer.title,style=MaterialTheme.typography.titleMedium)
                Text(offer.details)
                Text(offer.price,style=MaterialTheme.typography.headlineSmall)
                if (row != null && !expired) Text("Қалған уақыт · " + countdown(remaining))
                Text("Оқу режимі. Ақша алынбайды, нақты бронь жасалмайды.")
            }
        },
        confirmButton={
            Button({
                confirm=false
                if (row == null) store.create(offer,paid=true) else store.pay(row)
            }) { Text("Төлемді растау") }
        },
        dismissButton={ TextButton({confirm=false}) { Text("Артқа") } })
}

@Composable
internal fun BookingHistory() {
    val orders = LocalBookings.current.rows
    if (orders.isEmpty()) return
    Text("Менің броньдарым · Демо", style=MaterialTheme.typography.titleLarge)
    orders.forEach { row ->
        key(row.id) {
            Card(Modifier.fillMaxWidth(),shape=Round) {
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(row.offer.type,color=Violet)
                    Text(row.offer.title,style=MaterialTheme.typography.titleMedium)
                    Text(row.offer.details)
                    Text(row.offer.price)
                    BookingActions(row.offer,history=true)
                }
            }
        }
    }
}
