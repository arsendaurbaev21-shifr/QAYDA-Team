package kz.sapar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SavedCountriesScreen(model: TravelModel, countries: List<Country>, saved: List<String>,
                         explore: () -> Unit, open: (String) -> Unit, checklist: (String) -> Unit) {
    val plans by model.plans.collectAsStateWithLifecycle()
    val expenses by model.expenses.collectAsStateWithLifecycle()
    val stats by model.dashboard.collectAsStateWithLifecycle()
    // Күні белгіленген сапарлар алдымен шығады.
    val calendar = plans.associateBy { it.code }
    val rows = countries.filter { it.code in saved }.sortedBy {
        calendar[it.code]?.start?.takeIf { date -> date.isNotBlank() } ?: "9999"
    }
    LazyColumn(contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Banner("Сапарларым", "${rows.size} бағыт сақталды") }
        if (rows.isEmpty()) item {
            Button(explore, Modifier.fillMaxWidth()) { Text("Ел таңдау") }
        }
        items(rows, key = { it.code }) { country ->
            val code = country.code
            val plan = calendar[code]
            val tasks = stats.trips.find { it.country.code == code }?.tasks.orEmpty()
            val spent = expenses.filter { it.code == code }.sumOf { it.amount }
            Surface(shape = Round, color = CardColor) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(country.flag()+"  "+country.title, Modifier.weight(1f),
                            fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Heart(model.settings, code)
                        SaveButton(true) { model.toggle(code) }
                    }
                    Text(plan?.let { timing(it) } ?: "Күні белгіленбеген", color = Violet)
                    if (spent > 0) Text("Шығын · "+money(spent))
                    if (!plan?.note.isNullOrBlank()) Text("Жазба · "+plan?.note)
                    var details by remember { mutableStateOf(false) }
                    TextButton({ details = !details }) {
                        Text(if (details) "Виза талабын жасыру" else "Виза талабын көру")
                    }
                    if (details) VisaInfo(country)
                    LinearProgressIndicator(progress = { progress(tasks) }, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton({ open(code) }) { Text("Жоспар") }
                        Button({ checklist(code) }) { Text("Чек-лист  ${tasks.count { it.done }}/${tasks.size}") }
                    }
                }
            }
        }
    }
}
