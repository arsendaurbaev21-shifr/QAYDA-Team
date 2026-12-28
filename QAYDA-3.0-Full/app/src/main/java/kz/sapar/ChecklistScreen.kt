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

import kotlinx.coroutines.launch

@Composable
fun ChecklistScreen(c: Country, model: TravelModel) {
    // Код ауысқанда басқа елдің тізімін оқимыз.
    val tasks by remember(c.code) { model.dao.tasks(c.code) }.collectAsStateWithLifecycle(emptyList())
    var draft by rememberSaveable { mutableStateOf("") }
    // 0 болса жаңа тармақ қосамыз, басқа ID болса түзетеміз.
    var editId by rememberSaveable { mutableStateOf(0L) }
    // Дайын тармақтарды бір рет санап, тақырыпта көрсетеміз.
    val done = tasks.count { it.done }
    // Үлгіден тізімде әлі жоқ тармақтарды ғана таңдаймыз.
    val missing = missingTasks(c.code, tasks)
    // Енгізу өрісі мен түзету режимін тазалаймыз.
    fun reset() { draft = ""; editId = 0 }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // LazyColumn экранда көрінетін жолдарды қажет болғанда жасайды.
    LazyColumn(state = state, contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Banner(c.title, "$done / ${tasks.size} дайын   ·   ${percent(done, tasks.size)}%") }
        // Белгілер өзгерген сайын жолақтың ұзындығы өзгереді.
        item { LinearProgressIndicator(progress = { progress(tasks) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(Round), color = Color(0xFF5645C7), trackColor = Color(0xFFE1DFF6)) }
        item {
            OutlinedTextField(draft, { draft = it.take(100) }, Modifier.fillMaxWidth(),
                label = { Text(if (editId == 0L) "Жаңа тармақ" else "Түзету") },
                shape = Round, singleLine = true,
                trailingIcon = {
                    Row {
                        if (editId != 0L) IconButton({ reset() }) { Icon(Icons.Rounded.Close, "Бас тарту") }
                        IconButton({
                            // ID арқылы түзетілетін жолды табамыз.
                            val old = tasks.find { it.id == editId }
                            // Ескі тапсырма табылмаса, жаңасын қосамыз. Табылса, мәтінін өзгертеміз.
                            if (old == null) model.add(listOf(Task(c.code, draft.trim())))
                            else model.edit(old.copy(label = draft.trim()))
                            reset()
                        }, enabled = draft.isNotBlank()) {
                            Icon(if (editId == 0L) Icons.Rounded.Add else Icons.Rounded.Check, "Сақтау")
                        }
                    }
                })
        }
        // Жетіспейтін үлгілерді ғана қосуға ұсынамыз.
        if (missing.isNotEmpty()) item {
            OutlinedButton({ model.add(missing) }) { Text("+ Дайын тізімді қосу (${missing.size})") }
        }
        items(tasks, key = { it.id }) { task ->
            Row(Modifier.fillMaxWidth().clip(Round).background(if (task.done) Mint else CardColor)
                .padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                // Жаңа белгіні Room базасына жазамыз.
                Checkbox(task.done, { model.edit(task.copy(done = it)) })
                Text(task.label, Modifier.weight(1f),
                    textDecoration = if (task.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)

                // Таңдалған атауды өріске қойып, жоғары жылжимыз.
                IconButton({ draft = task.label; editId = task.id; scope.launch { state.scrollToItem(0) } }) {
                    Icon(Icons.Rounded.Edit, "Түзету", Modifier.size(19.dp))
                }
                // Түзетіліп жатқан жол жойылса, өрісті де тазалаймыз.
                IconButton({ if (editId == task.id) reset(); model.delete(task) }) {
                    Icon(Icons.Rounded.DeleteOutline, "Өшіру", tint = Gray)
                }
            }
        }
    }
}
