package app.urraca.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.urraca.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class Screen(val title: String, val hint: String, val color: Color, val ink: Color) {
    Menu("", "", Ink, Paper),
    Missions("Misiones", "pendientes", Paper, Ink),
    Calendar("Calendario", "para hoy", Cobalt, Color.White),
    Habits("Hábitos", "por cumplir", Teal, Ink),
    Projects("Proyectos", "en marcha", Paper, Ink),
    Notes("Notas", "guardadas", Saffron, Ink),
    Settings("Ajustes", "", Night, Paper),
}

@Composable
fun App(vm: AppViewModel = viewModel()) = UrracaTheme {
    var screen by rememberSaveable { mutableStateOf(Screen.Menu) }
    val sweep = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val go: (Screen) -> Unit = { to ->
        if (!sweep.isRunning) scope.launch {
            sweep.animateTo(1f, tween(260, easing = EaseIn))
            screen = to
            sweep.animateTo(2f, tween(320, easing = EaseOut))
            sweep.snapTo(0f)
        }
    }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS) }
    BackHandler(screen != Screen.Menu) { go(Screen.Menu) }

    Box(Modifier.fillMaxSize().background(Ink)) {
        val home = { go(Screen.Menu) }
        when (screen) {
            Screen.Menu -> MenuScreen(vm, go)
            Screen.Missions -> MissionsScreen(vm, home)
            Screen.Calendar -> CalendarScreen(vm, home)
            Screen.Habits -> HabitsScreen(vm, home)
            Screen.Projects -> ProjectsScreen(vm, home)
            Screen.Notes -> NotesScreen(vm, home)
            Screen.Settings -> SettingsScreen(vm, home)
        }
        // Barrido de plumas entre pantallas.
        Canvas(Modifier.fillMaxSize()) {
            val p = sweep.value
            if (p == 0f) return@Canvas
            val w = size.width / 5
            val colors = listOf(Cobalt, Color(0xFF05060C), Teal, Color(0xFF05060C), Paper)
            repeat(5) { i ->
                val delay = i * .1f
                val cover = ((if (p <= 1f) p else p - 1f) * 1.4f - delay).coerceIn(0f, 1f)
                val h = size.height + w * 2
                val top = if (p <= 1f) -h + h * cover else h * cover - w
                drawRoundRect(colors[i], Offset(i * w - 1, top), Size(w + 2, h), CornerRadius(w))
            }
        }
    }
}

@Composable
private fun MenuScreen(vm: AppViewModel, go: (Screen) -> Unit) {
    val missions by vm.missions.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val dones by vm.dones.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val now = LocalDate.now()
    val doneToday = dones.filter { it.date == now.toString() }.map { it.habitId }.toSet()
    val counts = mapOf(
        Screen.Missions to missions.count { !it.done },
        Screen.Calendar to missions.count { !it.done && it.date == now.toString() },
        Screen.Habits to habits.count { !it.archived && it.dueOn(now) && it.id !in doneToday },
        Screen.Projects to projects.count { !it.paused },
        Screen.Notes to notes.size,
    )
    var torn by remember { mutableStateOf<Screen?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
    // Los boletos ocupan el alto que tenga cada pantalla.
    val tall = ((maxHeight - 306.dp - 59.dp) / 6).coerceIn(62.dp, 96.dp)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(306.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Saffron, 92.dp.toPx(), Offset(size.width * .72f, 112.dp.toPx()))
                listOf(.06f to 118, .3f to 142, .46f to 14, .95f to 30, .16f to 190).forEach { (x, y) -> drawCircle(Paper, 2.dp.toPx(), Offset(size.width * x, y.dp.toPx())) }
                val wire = Path().apply { moveTo(0f, 226.dp.toPx()); quadraticTo(size.width / 2, 258.dp.toPx(), size.width, 222.dp.toPx()) }
                drawPath(wire, Paper, style = Stroke(3.dp.toPx()))
            }
            Magpie(Modifier.align(Alignment.TopEnd).padding(top = 34.dp, end = 4.dp).size(268.dp))
            Column(Modifier.padding(20.dp, 18.dp)) {
                Text("URRACA", style = Title.copy(fontSize = 44.sp), color = Paper)
                Text(now.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES)).replaceFirstChar { it.titlecase(ES) }, color = Paper, fontWeight = FontWeight.Medium)
            }
        }
        Column(Modifier.padding(horizontal = 14.dp), Arrangement.spacedBy(9.dp)) {
            Screen.entries.drop(1).forEachIndexed { i, s ->
                Ticket(s, i, counts[s], torn == s, tall) { if (torn == null) { torn = s; go(s) } }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
    }
}

@Composable
private fun Ticket(s: Screen, index: Int, count: Int?, torn: Boolean, tall: Dp, open: () -> Unit) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(60L * index); drop.animateTo(1f, spring(dampingRatio = .58f, stiffness = 320f)) }
    val rip by animateFloatAsState(if (torn) 1f else 0f, tween(230), label = "corte")
    val even = index % 2 == 0
    Row(
        Modifier.fillMaxWidth().padding(start = if (even) 0.dp else 26.dp, end = if (even) 26.dp else 0.dp).height(tall)
            .graphicsLayer { translationY = (drop.value - 1f) * 420f; alpha = drop.value.coerceIn(0f, 1f); rotationZ = (1f - drop.value) * if (even) -7f else 7f }
            .clickable(role = Role.Button, onClick = open),
    ) {
        Row(Modifier.weight(1f).fillMaxHeight().background(s.color, TicketShape(0.dp, 9.dp)).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.title, style = Title.copy(fontSize = 30.sp), color = s.ink)
        }
        Column(
            Modifier.width(92.dp).fillMaxHeight().graphicsLayer { translationX = rip * 90f; translationY = rip * 60f; rotationZ = rip * 16f }.background(s.color, TicketShape(92.dp, 9.dp)),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            Text(count?.toString() ?: "›", style = Heading.copy(fontSize = 24.sp), color = s.ink)
            if (s.hint.isNotEmpty()) Text(s.hint, fontSize = 12.sp, lineHeight = 13.sp, color = s.ink)
        }
    }
}
