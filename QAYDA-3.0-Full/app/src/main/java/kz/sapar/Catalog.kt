package kz.sapar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.ui.text.input.PasswordVisualTransformation

// API аймақ атауларын қазақша көрсетеміз.
val regions = linkedMapOf("" to "Барлығы", "Asia" to "Азия", "Europe" to "Еуропа",
    "Americas" to "Америка", "Africa" to "Африка", "Oceania" to "Мұхит аралдары", "Antarctic" to "Антарктика")

@Composable
fun Catalog(model: TravelModel, all: List<Country>, saved: List<String>, trips: Boolean, scroll: LazyListState,
            query: String, region: String, search: (String) -> Unit, filter: (String) -> Unit,
            open: (String) -> Unit, toggle: (String) -> Unit) {
    // Сақталған елдерді немесе іздеу нәтижелерін шығарамыз.
    val plans by model.plans.collectAsStateWithLifecycle()
    val expenses by model.expenses.collectAsStateWithLifecycle()
    // Сапарлар бөлімінде сақталған елдерді, каталогта іздеу мен аймаққа сай елдерді көрсетеміз.
    val rows = if (trips) all.filter { it.code in saved }.sortedBy { c ->
        plans.find { it.code == c.code }?.start?.takeIf { it.isNotBlank() } ?: "9999"
    } else all.filter { it.matches(query, region) }
    val state = if (trips) rememberLazyListState() else scroll
    // Ұзын тізімнің көрінетін жолдарын дайындаймыз.
    LazyColumn(state = state, contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (trips) item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { BookingHistory() }
        }
        item {
            if (trips) Banner("Сапарларым", "${rows.size} бағыт сақталды")
            else if (query.isBlank() && region.isEmpty()) Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Services(model, all, open)
                Featured(all, open)
            }
        }
        if (!trips) {
            item {
                // Мәтін өзгерген сайын іздеу нәтижесін жаңартамыз.
                OutlinedTextField(query, search, Modifier.fillMaxWidth(), singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.Transparent, unfocusedContainerColor = CardColor),
                    shape = RoundedCornerShape(18.dp), placeholder = { Text("Ел немесе астана") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton({ search("") }) { Icon(Icons.Rounded.Close, "Тазарту") }
                    })
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    regions.forEach { (id, title) ->
                        // Аймақты таңдағанда тізімді сүземіз.
                        FilterChip(region == id, { filter(id) }, { Text(title) },
                            shape = RoundedCornerShape(30.dp),
                            colors = FilterChipDefaults.filterChipColors(containerColor = CardColor, selectedContainerColor = Violet,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary))
                    }
                }
            }
            item { Text("Бағыттар · ${rows.size}", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
        }
        // Сүзгіге сай келетін ел жоқ болса, бос нәтиже туралы хабар береміз.
        if (rows.isEmpty()) item {
            Text(if (trips) "Елдің жанындағы бетбелгіні басып, алғашқы сапарыңызды сақтаңыз."
                else "Ел табылмады. Іздеуді немесе аймақты өзгертіңіз.", color = Gray)
        }
        // Елдің коды тізімдегі карточканы анықтайды.
        items(rows, key = { it.code }) { row ->
            // Карточканы басқанда ел туралы ақпарат ашылады.
            Surface(onClick = { open(row.code) }, shape = Round, color = CardColor) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(49.dp).clip(RoundedCornerShape(16.dp)).background(Paper),
                        contentAlignment = Alignment.Center) { Text(row.flag(), fontSize = 26.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(row.capital.ifBlank { "—" }, color = Gray, fontSize = 14.sp)
                        if (trips) {
                            val plan = plans.find { it.code == row.code }
                            Text(plan?.let { timing(it) } ?: "Жоспар құру", color = Violet, fontSize = 13.sp)
                            val spent = expenses.filter { it.code == row.code }.sumOf { it.amount }
                            if (spent > 0) Text("Шығын · " + money(spent), fontSize = 13.sp)
                        }
                    }
                    Heart(model.settings, row.code)
                    SaveButton(row.code in saved) { toggle(row.code) }
                }
            }
        }
    }
}

@Composable
fun Details(c: Country, model: TravelModel, start: () -> Unit) {
    var showKey by remember { mutableStateOf(false) }
    // API кілтін файлға жазбаймыз.
    var key by remember { mutableStateOf("") }
    // Чек-лист өзгерсе, дайын тармақтар санын жаңартамыз.
    val tasks by remember(c.code) { model.dao.tasks(c.code) }.collectAsStateWithLifecycle(emptyList())
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Destination(c)
        Services(model, listOf(c), {}, c)
        // Таңдалған елдің коды бойынша виза мен құжаттар тізімін көрсетеміз.
        VisaInfo(c)
        PlanPanel(c, model)
        Reminder(c, model)
        Button(start, Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
            Icon(Icons.Rounded.Checklist, null)
            Text("  Сапар чек-листі   ${tasks.count { it.done }}/${tasks.size}")
        }
        Surface(shape = Round) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Әр мәліметке бірдей үлгімен атау мен мән шығарамыз.
                for ((name, value) in listOf("Астанасы" to c.capital,"Валютасы" to c.currency,"Тілдері" to c.languages)) {
                    Text(name, color = Gray, fontSize = 14.sp)
                    Text(value.ifBlank { "Көрсетілмеген" }, fontWeight = FontWeight.SemiBold)
                    if (name != "Тілдері") HorizontalDivider()
                }
            }
        }
        Text("Чек-лист ашылғанда ел сапарларға қосылады. Виза талаптарын елшіліктен нақтылаңыз.",
            fontSize = 14.sp, color = Gray)
        // Бір елді желіден жаңарту үшін API кілтін енгізетін терезе ашамыз.
        TextButton({ showKey = true }) { Text("REST Countries v5 арқылы жаңарту") }
    }
    // Кілт сұрайтын терезені батырма басылғанда ашамыз.
    if (showKey) AlertDialog(onDismissRequest = { showKey = false; key = "" },
        title = { Text("Бір елді жаңарту") },
        text = { Column {
            Text("Жеке кілт тек бір сұрауға қолданылады. Демо режимі байланысты тексереді, елді өзгертпейді.")
            TextButton({ model.refresh(c, "rc_live_demo"); key = ""; showKey = false }) { Text("Демо байланысын тексеру") }
            OutlinedTextField(key, { key = it }, singleLine = true, label = { Text("API кілті") },
                visualTransformation = PasswordVisualTransformation())
        } },
        confirmButton = { Button({ model.refresh(c, key); key = ""; showKey = false },
            enabled = key.isNotBlank() && !model.loading.collectAsStateWithLifecycle().value) { Text("Жаңарту") } },
        dismissButton = { TextButton({ showKey = false; key = "" }) { Text("Жабу") } })
}
