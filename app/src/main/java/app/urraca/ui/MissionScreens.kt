package app.urraca.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.urraca.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** Escribir o dictar una frase; muestra qué fecha y hora entendió antes de guardar. */
@Composable
private fun QuickAdd(vm: AppViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val dictate = rememberDictation { text = it }
    val parsed = remember(text) { if (text.isBlank()) null else parseMission(text) }
    fun add() { parsed?.let { vm.save(it); text = "" } }
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (parsed != null) Text(
            "“${parsed.title}”  ·  ${parsed.whenText().ifEmpty { "sin fecha" }}${if (parsed.high) "  ·  prioridad alta" else ""}",
            color = Teal, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text("Mañana a las 5…") },
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }))
            if (parsed == null) Slab("Dictar", Cobalt, Color.White, onClick = dictate) else Slab("Sumar", Teal, Ink, onClick = ::add)
        }
    }
}

@Composable
fun MissionsScreen(vm: AppViewModel, back: () -> Unit) {
    val all by vm.missions.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Mission?>(null) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    val names = projects.associate { it.id to it.name }
    val now = today()
    val groups = all.groupBy {
        when { it.done -> "Cumplidas"; it.date == null -> "Sin fecha"; it.date < now -> "Atrasadas"; it.date == now -> "Hoy"; else -> "Más adelante" }
    }
    Page("Misiones", "${all.count { !it.done }} pendientes", back, "+ Con detalle", { editing = Mission(title = "") }, { QuickAdd(vm) }) {
        if (all.isEmpty()) Empty("El nido está vacío. Escribí o dictá tu primera misión acá abajo.")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 12.dp)) {
            listOf("Atrasadas", "Hoy", "Más adelante", "Sin fecha").forEach { g ->
                groups[g]?.let { list ->
                    item(g) { Section(g) }
                    items(list, { it.id }) { m -> MissionRow(m, names[m.projectId], { vm.toggle(m) }) { editing = m } }
                }
            }
            groups["Cumplidas"]?.let { list ->
                item("Cumplidas") { TextButton({ showDone = !showDone }) { Text(if (showDone) "Ocultar cumplidas" else "Ver cumplidas (${list.size})") } }
                if (showDone) items(list.sortedByDescending { it.doneOn }, { it.id }) { m -> MissionRow(m, names[m.projectId], { vm.toggle(m) }) { editing = m } }
            }
        }
    }
    editing?.let { MissionSheet(it, vm) { editing = null } }
}

@Composable
fun CalendarScreen(vm: AppViewModel, back: () -> Unit) {
    val all by vm.missions.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    var day by rememberSaveable { mutableStateOf(today()) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var editing by remember { mutableStateOf<Mission?>(null) }
    val ym = YearMonth.parse(month)
    val byDay = all.filter { it.date != null }.groupBy { it.date!! }
    val names = projects.associate { it.id to it.name }
    fun move(n: Long) { month = ym.plusMonths(n).toString() }

    Page("Calendario", "${byDay[day].orEmpty().count { !it.done }} pendientes · ${prettyDate(day)}", back, "+ Este día", { editing = Mission(title = "", date = day) }) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 12.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    TextButton({ move(-1) }) { Text("‹ Anterior") }
                    Text(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", ES)).replaceFirstChar { it.titlecase(ES) }, style = Heading,
                        modifier = Modifier.clickable { day = today(); month = YearMonth.now().toString() })
                    TextButton({ move(1) }) { Text("Siguiente ›") }
                }
                Row { listOf("L", "M", "X", "J", "V", "S", "D").forEach { Text(it, Modifier.weight(1f), color = PaperDim, textAlign = TextAlign.Center, fontSize = 13.sp) } }
                val first = ym.atDay(1).let { it.minusDays(it.dayOfWeek.value - 1L) }
                val weeks = (ym.atDay(1).dayOfWeek.value - 1 + ym.lengthOfMonth() + 6) / 7
                repeat(weeks) { w ->
                    Row { repeat(7) { d ->
                        val date = first.plusDays(w * 7L + d)
                        val key = date.toString()
                        val chosen = key == day
                        val list = byDay[key].orEmpty()
                        Column(
                            Modifier.weight(1f).height(50.dp).padding(2.dp)
                                .background(if (chosen) Paper else if (key == today()) Cobalt else Night, RoundedCornerShape(3.dp))
                                .clickable { day = key; month = YearMonth.from(date).toString() },
                            Arrangement.Center, Alignment.CenterHorizontally,
                        ) {
                            Text("${date.dayOfMonth}", fontWeight = FontWeight.Bold, color = if (chosen) Ink else if (YearMonth.from(date) == ym) Paper else Color(0xFF777A96))
                            Row(Modifier.height(6.dp), Arrangement.spacedBy(2.dp)) {
                                list.take(3).forEach { Box(Modifier.size(5.dp).background(if (it.done) Teal else Saffron, RoundedCornerShape(50))) }
                            }
                        }
                    } }
                }
                Section(LocalDate.parse(day).format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)).replaceFirstChar { it.titlecase(ES) })
                if (byDay[day] == null) Text("Día libre.", color = PaperDim)
            }
            items(byDay[day].orEmpty(), { it.id }) { m -> MissionRow(m, names[m.projectId], { vm.toggle(m) }) { editing = m } }
        }
    }
    editing?.let { MissionSheet(it, vm) { editing = null } }
}

@Composable
fun ProjectsScreen(vm: AppViewModel, back: () -> Unit) {
    val projects by vm.projects.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Project?>(null) }
    var objective by remember { mutableStateOf<Mission?>(null) }
    val open = projects.find { it.id == openId }
    BackHandler(open != null) { openId = null }

    if (open == null) Page("Proyectos", "${projects.count { !it.paused }} en marcha", back, "+ Proyecto", { editing = Project(name = "") }) {
        if (projects.isEmpty()) Empty("Un proyecto es una meta grande dividida en objetivos chicos.")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 4.dp)) {
            items(projects, { it.id }) { p ->
                val list = missions.filter { it.projectId == p.id }
                val done = list.count { it.done }
                val state = when {
                    p.paused -> "En pausa"
                    list.isNotEmpty() && done == list.size -> "Completo"
                    p.deadline != null && p.deadline < today() -> "Fuera de fecha"
                    else -> p.deadline?.let { "Límite: ${prettyDate(it)}" } ?: "Sin fecha límite"
                }
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Night).clickable { openId = p.id }.padding(16.dp), Arrangement.spacedBy(8.dp)) {
                    Text(p.name, style = Heading, color = if (p.paused) PaperDim else Paper)
                    Meter(if (list.isEmpty()) 0f else done.toFloat() / list.size, Saffron)
                    Text("$done de ${list.size} objetivos · $state", color = PaperDim, fontSize = 13.sp)
                }
            }
        }
    } else {
        val list = missions.filter { it.projectId == open.id }
        val done = list.count { it.done }
        Page(open.name, "$done de ${list.size} objetivos", { openId = null }, "+ Objetivo", { objective = Mission(title = "", projectId = open.id) }) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 12.dp)) {
                item {
                    if (open.goal.isNotBlank()) Text(open.goal, color = PaperDim, modifier = Modifier.padding(bottom = 10.dp))
                    Meter(if (list.isEmpty()) 0f else done.toFloat() / list.size, Saffron)
                    TextButton({ editing = open }) { Text("Editar proyecto") }
                }
                items(list, { it.id }) { m -> MissionRow(m, null, { vm.toggle(m) }) { objective = m } }
            }
        }
    }
    objective?.let { MissionSheet(it, vm) { objective = null } }
    editing?.let { start ->
        val context = LocalContext.current
        var p by remember { mutableStateOf(start) }
        var asking by remember { mutableStateOf(false) }
        Sheet(if (start.id == 0L) "Nuevo proyecto" else "Editar proyecto", { editing = null }) {
            Field("Nombre", p.name) { p = p.copy(name = it) }
            Field("Qué querés lograr", p.goal, 2) { p = p.copy(goal = it) }
            Picker("Fecha límite", p.deadline?.let { prettyDate(it) }, { p = p.copy(deadline = null) }, Modifier.fillMaxWidth()) { context.pickDate(p.deadline) { p = p.copy(deadline = it) } }
            Toggle("En pausa", p.paused) { p = p.copy(paused = it) }
            Slab("Guardar", Saffron, Ink, Modifier.fillMaxWidth()) { if (p.name.isBlank()) context.toast("Ponele un nombre.") else { vm.save(p.copy(name = p.name.trim())); editing = null } }
            if (start.id != 0L) TextButton({ asking = true }, Modifier.fillMaxWidth()) { Text("Eliminar proyecto", color = Rose) }
        }
        if (asking) Confirm("¿Eliminar “${start.name}”?", "También se eliminan todos sus objetivos.", "Eliminar", { asking = false }) { vm.delete(start); openId = null; editing = null }
    }
}
