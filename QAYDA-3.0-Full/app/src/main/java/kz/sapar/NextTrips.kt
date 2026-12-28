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

// Белсенді сапарлардан келесі бағыт пен күндік шығынды табамыз.
@Composable
fun NextTrips(model: TravelModel) {
    val plans by model.plans.collectAsStateWithLifecycle()
    val expenses by model.expenses.collectAsStateWithLifecycle()
    val saved by model.saved.collectAsStateWithLifecycle()
    val countries by model.countries.collectAsStateWithLifecycle()
    val today = LocalDate.now().toString()
    val active = plans.filter { it.code in saved && it.start.isNotEmpty() && it.end >= today }.sortedBy { it.start }
    // Бірінші белсенді жоспарды аламыз. Жоспар болмаса, firstOrNull бос мән қайтарады.
    val next = active.firstOrNull()
    Surface(shape = Round) {
        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Алдағы және ағымдағы сапарлар · ${active.size}",fontWeight = FontWeight.Bold)
            Text("Таңдаулы бағыттар · ${model.settings.hearts.size}",color = Gray)
            if (next == null) Text("Елді ашып, сапар күндерін белгілеңіз.",color=Gray)
            else {
                val c = countries.find { it.code == next.code }
                Text((c?.title ?: next.code)+" · "+timing(next),color=Violet,fontWeight=FontWeight.Bold)
                val days = LocalDate.parse(next.end).toEpochDay()-LocalDate.parse(maxOf(next.start,today)).toEpochDay()+1
                val spent = expenses.filter { it.code==next.code }.sumOf { it.amount }
                if (next.budget>0 && days>0) {
                    LinearProgressIndicator(progress = { (spent.toFloat()/next.budget).coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth())
                    if (spent>next.budget) Text("Бюджеттен асты · "+money(spent-next.budget))
                    else Text("Күніне қалғаны · "+money((next.budget-spent)/days)+"  /  $days күн")
                }
            }
        }
    }
}
