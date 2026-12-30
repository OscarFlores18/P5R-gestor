package app.urraca.ui

import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.urraca.*
import java.time.LocalDate

private val LETTERS = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun HabitsScreen(vm: AppViewModel, back: () -> Unit) {
    val all by vm.habits.collectAsStateWithLifecycle()
    val dones by vm.dones.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Habit?>(null) }
    val habits = all.filter { !it.archived }
    val doneBy = remember(dones) { dones.groupBy({ it.habitId }, { it.date }).mapValues { it.value.toSet() } }
    val now = LocalDate.now()
    val week = List(7) { now.minusDays(now.dayOfWeek.value - 1L).plusDays(it.toLong()) }
    val past = week.filter { it <= now }
    val made = habits.sumOf { h -> past.count { it.toString() in doneBy[h.id].orEmpty() } }
    val due = habits.sumOf { h -> past.count { it.toString() in doneBy[h.id].orEmpty() || h.dueOn(it) } }

    Page("Hábitos", if (due == 0) "Sin hábitos esta semana" else "${made * 100 / due} % cumplido esta semana", back, "+ Hábito", { editing = Habit(name = "", since = today()) }) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 12.dp)) {
            item {
                Column(Modifier.fillMaxWidth().background(Night).padding(16.dp), Arrangement.spacedBy(12.dp)) {
                    STATS.forEachIndexed { i, name ->
                        val points = statPoints(i, all, dones)
                        val level = levelOf(points)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                Text(name, style = Heading)
                                Text("${LEVEL_NAMES[level]} · ${LEVELS.getOrNull(level + 1)?.let { "$points/$it" } ?: "$points"}", color = PaperDim)
                            }
                            Meter(levelProgress(points), StatColors[i])
                        }
                    }
                    val start = week[0].toString()
                    Text("Misiones cumplidas: ${missions.count { it.doneOn != null && it.doneOn >= start }} esta semana, ${missions.count { it.done }} en total", color = PaperDim, fontSize = 13.sp)
                }
                if (habits.isEmpty()) Empty("Sumá un hábito y elegí qué área hace crecer.")
            }
            items(habits, { it.id }) { h ->
                val done = doneBy[h.id].orEmpty()
                Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(Night).padding(14.dp, 10.dp)) {
                    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Editar") { editing = h }.padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(h.name, Modifier.weight(1f), style = Heading)
                        Text("Racha ${streak(h, done, now)}", color = StatColors[h.stat], fontWeight = FontWeight.Bold)
                    }
                    Row { week.forEachIndexed { i, d ->
                        val on = d.toString() in done
                        val active = d <= now
                        Column(Modifier.weight(1f).clickable(active, role = Role.Checkbox, onClickLabel = "Marcar ${LETTERS[i]}") { vm.toggle(h, d.toString(), on) }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(LETTERS[i], fontSize = 12.sp, color = if (d == now) Saffron else PaperDim, fontWeight = if (d == now) FontWeight.Black else null)
                            Spacer(Modifier.height(4.dp))
                            if (on || (active && h.dueOn(d))) Shiny(on, 28) else Box(Modifier.size(28.dp), Alignment.Center) { Text(if (h.dueOn(d)) "○" else "·", color = PaperDim) }
                        }
                    } }
                }
            }
        }
    }
    editing?.let { start -> HabitSheet(start, vm) { editing = null } }
}

@Composable
private fun HabitSheet(start: Habit, vm: AppViewModel, close: () -> Unit) {
    val context = LocalContext.current
    var h by remember { mutableStateOf(start) }
    var asking by remember { mutableStateOf(false) }
    Sheet(if (start.id == 0L) "Nuevo hábito" else "Editar hábito", close) {
        Field("Nombre", h.name) { h = h.copy(name = it) }
        Text("Área que crece", color = PaperDim)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { STATS.forEachIndexed { i, s -> Choice(s, h.stat == i, Modifier.weight(1f)) { h = h.copy(stat = i) } } }
        Text("Días", color = PaperDim)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { LETTERS.forEachIndexed { i, l -> Choice(l, h.days shr i and 1 == 1, Modifier.weight(1f)) { h = h.copy(days = h.days xor (1 shl i)) } } }
        Text("Puntos por vez", color = PaperDim)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (1..3).forEach { n -> Choice("$n", h.points == n, Modifier.weight(1f)) { h = h.copy(points = n) } } }
        Picker("Agregar aviso", h.remindAt?.let { "Aviso a las $it" }, { h = h.copy(remindAt = null) }, Modifier.fillMaxWidth()) { context.pickTime(h.remindAt) { h = h.copy(remindAt = it) } }
        Slab("Guardar", Saffron, Ink, Modifier.fillMaxWidth()) {
            when { h.name.isBlank() -> context.toast("Ponele un nombre."); h.days == 0 -> context.toast("Elegí al menos un día."); else -> { vm.save(h.copy(name = h.name.trim())); close() } }
        }
        if (start.id != 0L) TextButton({ asking = true }, Modifier.fillMaxWidth()) { Text("Quitar hábito", color = Rose) }
    }
    if (asking) Confirm("¿Quitar “${start.name}”?", "Deja de aparecer en la lista. Los puntos que ganaste se conservan.", "Quitar", { asking = false }) { vm.save(start.copy(archived = true)); close() }
}

@Composable
fun NotesScreen(vm: AppViewModel, back: () -> Unit) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    var search by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<Note?>(null) }
    val words = plain(search).split(" ").filter { it.isNotBlank() }
    val found = notes.filter { n -> plain(n.title + " " + n.body).let { t -> words.all { it in t } } }
    Page("Notas", "${notes.size} guardadas", back, "+ Nota", { editing = Note(title = "") }, {
        if (notes.isNotEmpty()) Field("Buscar", search, modifier = Modifier.padding(horizontal = 16.dp)) { search = it }
    }) {
        if (found.isEmpty()) Empty(if (notes.isEmpty()) "Guardá acá lo que no querés perder." else "Ninguna nota coincide.")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 0.dp, 16.dp, 12.dp)) {
            items(found, { it.id }) { n ->
                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(if (n.pinned) Saffron else Paper).clickable { editing = n }.padding(14.dp)) {
                    Text(n.title, style = Heading, color = Ink)
                    if (n.body.isNotBlank()) Text(n.body, color = Ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    editing?.let { start ->
        val context = LocalContext.current
        var n by remember { mutableStateOf(start) }
        var asking by remember { mutableStateOf(false) }
        Sheet(if (start.id == 0L) "Nueva nota" else "Editar nota", { editing = null }) {
            Field("Título", n.title) { n = n.copy(title = it) }
            Field("Texto", n.body, 6) { n = n.copy(body = it) }
            Toggle("Fijar arriba", n.pinned) { n = n.copy(pinned = it) }
            Slab("Guardar", Saffron, Ink, Modifier.fillMaxWidth()) { if (n.title.isBlank()) context.toast("Ponele un título.") else { vm.save(n.copy(title = n.title.trim())); editing = null } }
            if (start.id != 0L) TextButton({ asking = true }, Modifier.fillMaxWidth()) { Text("Eliminar nota", color = Rose) }
        }
        if (asking) Confirm("¿Eliminar esta nota?", start.title, "Eliminar", { asking = false }) { vm.delete(start); editing = null }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, back: () -> Unit) {
    val context = LocalContext.current
    var incoming by remember { mutableStateOf<Everything?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(uri) { ok -> context.toast(if (ok) "Copia guardada." else "No se pudo guardar la copia.") }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.readBackup(uri) { e -> if (e == null) context.toast("Ese archivo no es una copia válida de Urraca.") else incoming = e }
    }
    Page("Ajustes", "Copias y avisos", back) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp)) {
            Section("Copia de seguridad")
            Text("La app guarda sola en el celular. La copia es un archivo aparte, por si cambiás de teléfono.", color = PaperDim)
            Slab("Exportar copia", Saffron, Ink, Modifier.fillMaxWidth()) { save.launch("urraca-${today()}.json") }
            Slab("Importar copia", Cobalt, Paper, Modifier.fillMaxWidth()) { load.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }
            Section("Avisos")
            Text("Si los avisos llegan tarde, permití el inicio automático de Urraca y sacale la restricción de batería.", color = PaperDim)
            Slab("Probar un aviso", Teal, Ink, Modifier.fillMaxWidth()) {
                if (context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()) Reminders.show(context, "prueba", "Urraca", "Los avisos funcionan.", canFinish = false)
                else context.toast("Los avisos están desactivados. Activalos en los ajustes de notificaciones.")
            }
            Slab("Ajustes de notificaciones", Night, Paper, Modifier.fillMaxWidth()) {
                context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }
        }
    }
    incoming?.let { e ->
        Confirm("¿Reemplazar todo?", "La copia trae ${e.missions.size} misiones, ${e.habits.size} hábitos, ${e.projects.size} proyectos y ${e.notes.size} notas. Lo que hay ahora en la app se borra.", "Reemplazar", { incoming = null }) {
            vm.restore(e); context.toast("Copia restaurada.")
        }
    }
}
