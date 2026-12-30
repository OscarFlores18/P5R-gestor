package app.urraca.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.urraca.*
import java.time.LocalDate
import java.time.LocalTime

/** Título arriba, contenido al medio y los controles abajo, al alcance del pulgar. */
@Composable
fun Page(title: String, subtitle: String, back: () -> Unit, action: String? = null, onAction: () -> Unit = {}, above: @Composable () -> Unit = {}, content: @Composable BoxScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Ink).safeDrawingPadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp)) {
            Text(title, style = Title, color = Paper)
            Text(subtitle, color = Saffron, fontWeight = FontWeight.Medium)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), content = content)
        above()
        Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp, 16.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Slab("‹ Volver", Night, Paper, Modifier.weight(1f), back)
            if (action != null) Slab(action, Saffron, Ink, Modifier.weight(1.6f), onAction)
        }
    }
}

@Composable
fun Slab(text: String, color: Color, ink: Color, modifier: Modifier = Modifier, onClick: () -> Unit) = Box(
    modifier.heightIn(min = 52.dp).background(color, RoundedCornerShape(4.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
    Alignment.Center,
) { Text(text, style = Heading.copy(fontSize = 18.sp), color = ink, textAlign = TextAlign.Center) }

@Composable
fun Section(text: String) = Text(text, style = Heading, color = Paper, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))

@Composable
fun Empty(text: String) = Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Magpie(Modifier.size(150.dp), shiny = false)
    Text(text, color = PaperDim, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
}

@Composable
fun Meter(value: Float, color: Color, modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(10.dp).background(Color(0xFF34375A))) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0f, 1f)).background(color))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) = ModalBottomSheet(
    onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp), containerColor = Night, contentColor = Paper,
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp), Arrangement.spacedBy(12.dp)) {
        Text(title, style = Title.copy(fontSize = 28.sp))
        content()
    }
}

@Composable
fun Field(label: String, value: String, lines: Int = 1, modifier: Modifier = Modifier, change: (String) -> Unit) =
    OutlinedTextField(value, change, modifier.fillMaxWidth(), label = { Text(label) }, singleLine = lines == 1, minLines = lines)

@Composable
fun Toggle(label: String, on: Boolean, change: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f)); Switch(on, change)
}

@Composable
fun Choice(label: String, on: Boolean, modifier: Modifier = Modifier, click: () -> Unit) = Box(
    modifier.heightIn(min = 44.dp).background(if (on) Saffron else Ink, RoundedCornerShape(4.dp)).clickable(onClick = click).padding(horizontal = 10.dp), Alignment.Center,
) { Text(label, color = if (on) Ink else Paper, fontWeight = FontWeight.Bold) }

/** Botón para elegir fecha u hora, con una opción para quitarla. */
@Composable
fun Picker(label: String, value: String?, clear: () -> Unit, modifier: Modifier = Modifier, pick: () -> Unit) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    Choice(value ?: label, value != null, Modifier.weight(1f), pick)
    if (value != null) TextButton(clear, contentPadding = PaddingValues(4.dp)) { Text("Quitar") }
}

fun Context.pickDate(from: String?, done: (String) -> Unit) {
    val d = from?.toDate() ?: LocalDate.now()
    DatePickerDialog(this, { _, y, m, day -> done(LocalDate.of(y, m + 1, day).toString()) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
}

fun Context.pickTime(from: String?, done: (String) -> Unit) {
    val t = from?.let(LocalTime::parse) ?: LocalTime.of(9, 0)
    TimePickerDialog(this, { _, h, m -> done(LocalTime.of(h, m).hhmm()) }, t.hour, t.minute, true).show()
}

fun Context.toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

@Composable
fun Confirm(title: String, text: String, yes: String, close: () -> Unit, act: () -> Unit) = AlertDialog(
    onDismissRequest = close, title = { Text(title) }, text = { Text(text) },
    confirmButton = { TextButton({ act(); close() }) { Text(yes) } },
    dismissButton = { TextButton(close) { Text("Cancelar") } },
)

/** Dictado con el reconocedor del celular. La app no necesita permiso de micrófono. */
@Composable
fun rememberDictation(heard: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current by rememberUpdatedState(heard)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { current(it) }
    }
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-AR")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Ej.: mañana a las 5 llamar al banco")
        runCatching { launcher.launch(intent) }.onFailure { context.toast("Este celular no tiene un reconocedor de voz activo.") }
    }
}

fun Mission.whenText() = listOfNotNull(date?.let { prettyDate(it) }, time).joinToString(" · ")

@Composable
fun MissionRow(m: Mission, project: String?, toggle: () -> Unit, open: () -> Unit) {
    val late = !m.done && m.date != null && m.date < today()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).background(if (m.done) Night else Paper, TicketShape(56.dp, 6.dp)).clickable(onClick = open).heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(7.dp).height(64.dp).background(if (m.done) Teal else if (m.high) Saffron else Cobalt))
        Column(Modifier.weight(1f).padding(12.dp, 8.dp)) {
            Text(m.title, color = if (m.done) PaperDim else Ink, fontWeight = FontWeight.Bold, textDecoration = if (m.done) TextDecoration.LineThrough else null)
            val info = listOfNotNull(if (late) "Atrasada" else null, m.whenText().ifEmpty { null }, project, if (m.high && !m.done) "Prioridad alta" else null)
            if (info.isNotEmpty()) Text(info.joinToString(" · "), color = if (m.done) PaperDim else if (late) Color(0xFFB3264A) else Color(0xFF50526B), fontSize = 13.sp)
        }
        Box(Modifier.size(56.dp).clickable(role = Role.Checkbox, onClickLabel = if (m.done) "Marcar pendiente" else "Cumplir", onClick = toggle), Alignment.Center) { Shiny(m.done) }
    }
}

/** Casilla: un hueco que se llena con una moneda brillante. */
@Composable
fun Shiny(on: Boolean, size: Int = 26) = Box(
    Modifier.size(size.dp).background(if (on) Saffron else Color(0xFF50526B), RoundedCornerShape(50)), Alignment.Center,
) { if (on) Text("✓", color = Ink, fontWeight = FontWeight.Black, fontSize = (size * .55).sp, lineHeight = (size * .6).sp) else Box(Modifier.size((size - 6).dp).background(Paper, RoundedCornerShape(50))) }

@Composable
fun MissionSheet(start: Mission, vm: AppViewModel, close: () -> Unit) {
    val context = LocalContext.current
    val projects by vm.projects.collectAsState()
    var m by remember { mutableStateOf(start) }
    var asking by rememberSaveable { mutableStateOf(false) }
    Sheet(if (start.id == 0L) "Nueva misión" else "Editar misión", close) {
        Field("Qué hay que hacer", m.title) { m = m.copy(title = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker("Fecha", m.date?.let { prettyDate(it) }, { m = m.copy(date = null, time = null) }, Modifier.weight(1f)) { context.pickDate(m.date) { m = m.copy(date = it) } }
            Picker("Hora", m.time, { m = m.copy(time = null) }, Modifier.weight(1f)) { context.pickTime(m.time) { m = m.copy(time = it, date = m.date ?: today()) } }
        }
        Toggle("Prioridad alta", m.high) { m = m.copy(high = it) }
        if (m.date != null) Toggle(if (m.time == null) "Avisarme ese día a las 9:00" else "Avisarme a esa hora", m.remind) { m = m.copy(remind = it) }
        if (projects.isNotEmpty()) {
            Text("Proyecto", color = PaperDim)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                projects.forEach { p -> Choice(p.name, m.projectId == p.id) { m = m.copy(projectId = if (m.projectId == p.id) null else p.id) } }
            }
        }
        Field("Notas", m.notes, 2) { m = m.copy(notes = it) }
        Slab("Guardar", Saffron, Ink, Modifier.fillMaxWidth()) { if (m.title.isBlank()) context.toast("Escribí qué hay que hacer.") else { vm.save(m.copy(title = m.title.trim())); close() } }
        if (start.id != 0L) TextButton({ asking = true }, Modifier.fillMaxWidth()) { Text("Eliminar misión", color = Rose) }
    }
    if (asking) Confirm("¿Eliminar esta misión?", start.title, "Eliminar", { asking = false }) { vm.delete(start); close() }
}
