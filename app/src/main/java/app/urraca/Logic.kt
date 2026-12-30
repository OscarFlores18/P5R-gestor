package app.urraca

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

val ES: Locale = Locale.forLanguageTag("es-AR")
fun String.toDate(): LocalDate = LocalDate.parse(this)
fun today() = LocalDate.now().toString()
private val HHMM = DateTimeFormatter.ofPattern("HH:mm")
fun LocalTime.hhmm(): String = format(HHMM)

fun prettyDate(date: String, now: LocalDate = LocalDate.now()): String {
    val d = date.toDate()
    return when (ChronoUnit.DAYS.between(now, d)) {
        0L -> "Hoy"
        1L -> "Mañana"
        -1L -> "Ayer"
        else -> d.format(DateTimeFormatter.ofPattern(if (d.year == now.year) "EEE d MMM" else "d MMM yyyy", ES))
    }
}

// ── Hábitos ──────────────────────────────────────────────────────────────────

val STATS = listOf("Mente", "Cuerpo", "Vínculos")
val LEVELS = listOf(0, 10, 30, 60, 100, 150)
val LEVEL_NAMES = listOf("Huevo", "Pichón", "Volantón", "Planeador", "Rapaz", "Leyenda")

fun Habit.dueOn(d: LocalDate) = d >= since.toDate() && days shr (d.dayOfWeek.value - 1) and 1 == 1

/** Veces seguidas cumplido. Hoy, mientras esté pendiente, no corta la racha. */
fun streak(h: Habit, done: Set<String>, now: LocalDate): Int {
    val first = done.minOrNull()?.toDate() ?: return 0
    var day = if (now.toString() in done) now else now.minusDays(1)
    var n = 0
    while (day >= first) {
        if (day.toString() in done) n++ else if (h.dueOn(day)) break
        day = day.minusDays(1)
    }
    return n
}

fun levelOf(points: Int) = LEVELS.indexOfLast { points >= it }

/** Avance hacia el próximo nivel, de 0 a 1. */
fun levelProgress(points: Int): Float {
    val level = levelOf(points)
    val next = LEVELS.getOrNull(level + 1) ?: return 1f
    return (points - LEVELS[level]).toFloat() / (next - LEVELS[level])
}

fun statPoints(stat: Int, habits: List<Habit>, dones: List<HabitDone>): Int {
    val worth = habits.filter { it.stat == stat }.associate { it.id to it.points }
    return dones.sumOf { worth[it.habitId] ?: 0 }
}

// ── Avisos ───────────────────────────────────────────────────────────────────

val DEFAULT_REMINDER: LocalTime = LocalTime.of(9, 0)

/** Una misión con fecha y sin hora avisa a las 9. */
fun Mission.alarmAt(): LocalDateTime? =
    if (done || !remind || date == null) null
    else LocalDateTime.of(date.toDate(), time?.let(LocalTime::parse) ?: DEFAULT_REMINDER)

fun Habit.nextAlarm(now: LocalDateTime): LocalDateTime? {
    if (archived) return null
    val at = LocalTime.parse(remindAt ?: return null)
    return (0L..7L).map { now.toLocalDate().plusDays(it) }.firstOrNull { dueOn(it) && it.atTime(at) > now }?.atTime(at)
}

// ── Texto o voz → misión ─────────────────────────────────────────────────────

/** Minúsculas y sin acentos, letra por letra: las posiciones coinciden con el texto original. */
fun plain(s: String) = buildString(s.length) {
    s.forEach { c -> append(Normalizer.normalize(c.toString(), Normalizer.Form.NFD)[0].lowercaseChar()) }
}

private val NUMBERS = listOf("cero", "una", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez", "once", "doce")
private val MONTHS = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")
private val DAYS = listOf("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo")
private val NUM = "\\d{1,2}|un|" + NUMBERS.drop(1).joinToString("|")
private fun num(s: String) = s.toIntOrNull() ?: if (s == "un") 1 else NUMBERS.indexOf(s)

private val IN_TIME = Regex("\\b(?:en|dentro de) ($NUM|media) (minutos?|horas?)\\b")
private val AT_TIME = Regex("\\ba las? ($NUM)(?:[:.](\\d{2})| y (media|cuarto|\\d{1,2}))?\\b(?: ?(?:horas|hs?)\\b)?(?: (?:de|a|por) la (manana|tarde|noche)\\b| ?(am|pm|a\\.? ?m\\.?|p\\.? ?m\\.?)(?![a-z]))?")
private val NOON = Regex("\\bal mediodia\\b")
private val IN_DAYS = Regex("\\b(?:en|dentro de) ($NUM) (dias?|semanas?)\\b")
private val NUMERIC = Regex("\\b(?:el )?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b")
private val DAY_MONTH = Regex("\\b(?:el )?(\\d{1,2}) de (${MONTHS.joinToString("|")})\\b")
private val WEEKDAY = Regex("\\b(?:(?:el|este) )?(?:proximo )?(${DAYS.joinToString("|")})(?: que viene)?\\b")
private val AFTER_TOMORROW = Regex("\\bpasado manana\\b")
private val TOMORROW = Regex("(?<!\\bla )\\bmanana\\b")
private val TODAY = Regex("\\bhoy\\b")
private val URGENT = Regex("\\b(?:es )?urgente\\b")

fun parseMission(input: String, now: LocalDateTime = LocalDateTime.now()): Mission {
    val chars = input.toCharArray()
    var text = plain(input)
    var date: LocalDate? = null
    var time: LocalTime? = null

    // Lo que se entendió se borra (con espacios, para no mover las posiciones).
    fun take(r: Regex): MatchResult? = r.find(text)?.also { m ->
        m.range.forEach { chars[it] = ' ' }
        text = text.replaceRange(m.range, " ".repeat(m.value.length))
    }
    fun nextYearly(month: Int, day: Int): LocalDate? = (0..4).firstNotNullOfOrNull { y ->
        runCatching { LocalDate.of(now.year + y, month, day) }.getOrNull()?.takeIf { it >= now.toLocalDate() }
    }

    val relative = take(IN_TIME)
    if (relative != null) {
        val (n, unit) = relative.destructured
        val minutes = if (n == "media") 30L else num(n) * if (unit.startsWith("hora")) 60L else 1L
        val at = now.plusMinutes(minutes)
        date = at.toLocalDate(); time = at.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
    } else if (take(NOON) != null) {
        time = LocalTime.NOON
    } else AT_TIME.find(text)?.let { m ->
        val g = m.groupValues
        val minute = when { g[2].isNotEmpty() -> g[2].toInt(); g[3] == "media" -> 30; g[3] == "cuarto" -> 15; g[3].isNotEmpty() -> g[3].toInt(); else -> 0 }
        var hour = num(g[1])
        val pm = g[4] == "tarde" || g[4] == "noche" || g[5].startsWith("p")
        val am = g[4] == "manana" || g[5].startsWith("a")
        if (g[4] == "noche" && hour == 12) hour = 0
        else if (pm && hour < 12) hour += 12
        else if (am && hour == 12) hour = 0
        else if (!pm && !am && hour in 1..6 && !g[1].startsWith("0")) hour += 12   // "a las 5" casi siempre es de la tarde
        if (hour < 24 && minute < 60) { take(AT_TIME); time = LocalTime.of(hour, minute) }
    }

    if (date == null) {
        val base = now.toLocalDate()
        date = take(AFTER_TOMORROW)?.let { base.plusDays(2) }
            ?: take(TOMORROW)?.let { base.plusDays(1) }
            ?: take(TODAY)?.let { base }
            ?: take(IN_DAYS)?.let { base.plusDays(num(it.groupValues[1]) * if (it.groupValues[2].startsWith("semana")) 7L else 1L) }
            ?: DAY_MONTH.find(text)?.let { m -> nextYearly(MONTHS.indexOf(m.groupValues[2]) + 1, m.groupValues[1].toInt())?.also { take(DAY_MONTH) } }
            ?: NUMERIC.find(text)?.let { m ->
                val (d, mo, y) = m.destructured
                (if (y.isEmpty()) nextYearly(mo.toInt(), d.toInt()) else runCatching { LocalDate.of(y.toInt(), mo.toInt(), d.toInt()) }.getOrNull())?.also { take(NUMERIC) }
            }
            ?: take(WEEKDAY)?.let { base.with(TemporalAdjusters.next(DayOfWeek.of(DAYS.indexOf(it.groupValues[1]) + 1))) }
        if (date == null && time != null) date = if (time!! > now.toLocalTime()) base else base.plusDays(1)
    }
    val high = take(URGENT) != null

    val title = String(chars).replace(Regex("\\s+"), " ").trim(' ', ',', '.', ';', '-')
        .replaceFirst(Regex("^(?:recordame|recordarme|acordate de|tengo que)\\s+", RegexOption.IGNORE_CASE), "")
        .ifBlank { input.trim() }
        .replaceFirstChar { it.titlecase(ES) }
    return Mission(title = title, date = date?.toString(), time = time?.hhmm(), high = high)
}
