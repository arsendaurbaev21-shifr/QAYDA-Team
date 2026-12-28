package kz.sapar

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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.DatePickerDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Күнді терудің орнына телефон күнтізбесінен таңдаймыз.
@Composable
fun DateField(label: String, value: String, initial: String, change: (String) -> Unit) {
    val context = LocalContext.current
    val date = if (value.isBlank()) null else LocalDate.parse(value)
    val day = date ?: if (initial.isNotBlank()) LocalDate.parse(initial) else LocalDate.now()
    OutlinedButton(onClick = {
        DatePickerDialog(context, { _, year, month, number ->
            change(LocalDate.of(year, month + 1, number).toString())
        }, day.year, day.monthValue - 1, day.dayOfMonth).show()
    }, modifier = Modifier.fillMaxWidth()) {
        Text(label + " · " + (date?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) ?: "Күн таңдау"))
    }
}

// Бос орын мен әріптерді өткізіп жібереміз.
@Composable
private fun AmountField(text: String, title: String, change: (String) -> Unit) {
    OutlinedTextField(text, { change(it.filter { ch -> ch in '0'..'9' }.take(10)) },
        label = { Text(title) }, suffix = { Text("₸") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
private fun PlanDialog(plan: Plan, close: () -> Unit, save: (Plan) -> Unit) {
    var start by rememberSaveable { mutableStateOf(plan.start) }
    var end by rememberSaveable { mutableStateOf(plan.end) }
    var amount by rememberSaveable { mutableStateOf(plan.budget.takeIf { it > 0 }?.toString().orEmpty()) }
    var note by rememberSaveable { mutableStateOf(plan.note) }
    // Сақтауға рұқсат бермес бұрын сапар күндерінің ретін тексереміз.
    val valid = validDates(start, end)
    AlertDialog(onDismissRequest = close, title = { Text("Сапар жоспары") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DateField("Бару", start, "") { start = it }
                DateField("Қайту", end, start) { end = it }
                if (!valid) Text("Екі күнді де таңдаңыз. Қайту күні бару күнінен ерте болмауы керек.", color = MaterialTheme.colorScheme.error)
                if (start.isNotEmpty() || end.isNotEmpty()) TextButton({ start = ""; end = "" }) { Text("Күндерді тазарту") }
                AmountField(amount, "Бюджет") { amount = it }
                OutlinedTextField(note, { note = it.take(500) }, minLines = 2, maxLines = 4,
                    label = { Text("Жазба") }, placeholder = { Text("Мысалы, әуежайдан пойызға отыру") })
                Text("Сақтағанда ел сапарларға қосылады.", fontSize = 13.sp, color = Gray)
            }
        }, confirmButton = {
            Button({ save(Plan(plan.code, start, end, amount.toLongOrNull() ?: 0L, note.trim())) }, enabled = valid) { Text("Сақтау") }
        }, dismissButton = { TextButton(close) { Text("Жабу") } })
}

// ID сақталса, Room бұрынғы шығынды түзетеді.
@Composable
private fun ExpenseDialog(entry: Expense, close: () -> Unit, save: (Expense) -> Unit, remove: () -> Unit) {
    var category by rememberSaveable { mutableStateOf(entry.category) }
    var amount by rememberSaveable { mutableStateOf(entry.amount.takeIf { it > 0 }?.toString().orEmpty()) }
    // Енгізілген мәтін санға айналмаса, бастапқы мән ретінде 0 аламыз.
    val value = amount.toLongOrNull() ?: 0L
    AlertDialog(onDismissRequest = close, title = { Text(if (entry.id == 0L) "Жаңа шығын" else "Шығынды түзету") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (pair in categories.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { name ->
                            FilterChip(category == name, { category = name }, { Text(name) })
                        }
                    }
                }
                AmountField(amount, "Шығын сомасы") { amount = it }
                if (entry.id != 0L) TextButton(remove) { Text("Шығынды өшіру", color = MaterialTheme.colorScheme.error) }
                else Text("Ел сапарларға қосылады.", fontSize = 13.sp, color = Gray)
            }
        },
        confirmButton = { Button({ save(entry.copy(category = category, amount = value)) }, enabled = value > 0) { Text("Сақтау") } },
        dismissButton = { TextButton(close) { Text("Жабу") } })
}

@Composable
fun PlanPanel(country: Country, model: TravelModel) {
    val plans by model.plans.collectAsStateWithLifecycle()
    val all by model.expenses.collectAsStateWithLifecycle()
    val plan = plans.find { it.code == country.code } ?: Plan(country.code)
    // Тек осы елдің шығындарын қалдырып, sumOf арқылы сомаларын қосамыз.
    val expenses = all.filter { it.code == country.code }
    val spent = expenses.sumOf { it.amount }
    var planning by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Expense?>(null) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(shape = Round, color = CardColor) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Сапар жоспары", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(timing(plan), color = Violet, fontSize = 14.sp)
                }
                FilledTonalIconButton({ planning = true }) { Icon(Icons.Rounded.EditCalendar, "Жоспарды түзету") }
            }
            if (plan.start.isNotBlank()) Text("${plan.start}  →  ${plan.end}", color = Gray)
            if (plan.note.isNotBlank()) Text(plan.note)
            HorizontalDivider(color = Paper)
            Text("Шығын · " + money(spent), fontWeight = FontWeight.Bold)
            if (plan.budget > 0) {
                Text("Бюджет · " + money(plan.budget))
                LinearProgressIndicator(progress = { budgetShare(spent, plan.budget) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(Round))
            }
            Text(balance(plan.budget, spent), color = if (plan.budget in 1L until spent) Color(0xFFAB364C) else Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ planning = true }, Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) { Text("Жоспарлау") }
                OutlinedButton({ selected = Expense(country.code, categories.first(), 0) }, Modifier.weight(1f), contentPadding = PaddingValues(8.dp)) { Text("+ Шығын") }
            }
            if (expenses.isNotEmpty()) {
                TextButton({ expanded = !expanded }) { Text(if (expanded) "Тізімді жабу" else "Шығындар · ${expenses.size}") }
                if (expanded) expenses.forEach { row ->
                    Row(Modifier.fillMaxWidth().clickable { selected = row }.padding(vertical = 10.dp)) {
                        Text(row.category, Modifier.weight(1f))
                        Text(money(row.amount))
                        Icon(Icons.Rounded.Edit, "Түзету", Modifier.padding(start = 8.dp).size(18.dp))
                    }
                }
            }
        }
    }
    if (planning) PlanDialog(plan, { planning = false }) { model.schedule(it); planning = false }
    selected?.let { row ->
        ExpenseDialog(row, { selected = null }, { model.spend(it); selected = null }, { model.erase(row); selected = null })
    }
}

// Тек сақталған сапарлардың шығындарын санаттарға бөлеміз.
@Composable
fun FinanceSummary(model: TravelModel, saved: List<String>) {
    val plans by model.plans.collectAsStateWithLifecycle()
    val all by model.expenses.collectAsStateWithLifecycle()
    val rows = all.filter { it.code in saved }
    val total = rows.sumOf { it.amount }
    val budget = plans.filter { it.code in saved }.sumOf { it.budget }
    Surface(shape = Round) {
        Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Сапар шығындары", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(money(total), fontWeight = FontWeight.Black, fontSize = 26.sp, color = Violet)
            Text("Жоспарланған бюджет · " + money(budget), color = Gray, fontSize = 14.sp)
            if (total == 0L) Text("Елді ашып, «+ Шығын» батырмасын басыңыз.", color = Gray)
            for ((name, entries) in rows.groupBy { it.category }) {
                val sum = entries.sumOf { it.amount }
                Row {
                    Text(name, Modifier.weight(1f))
                    Text(money(sum))
                }
                LinearProgressIndicator(progress = { sum.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
