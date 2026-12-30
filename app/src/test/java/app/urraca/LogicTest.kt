package app.urraca

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class LogicTest {
    private val now = LocalDateTime.of(2026, 12, 29, 15, 0)   // martes

    private fun check(text: String, title: String, date: String?, time: String?, high: Boolean = false) {
        val m = parseMission(text, now)
        assertEquals(text, listOf(title, date, time, high), listOf(m.title, m.date, m.time, m.high))
    }

    @Test fun textoAMision() {
        check("comprar pan", "Comprar pan", null, null)
        check("Mañana a las 5 de la tarde llamar a mamá", "Llamar a mamá", "2026-12-30", "17:00")
        check("mañana a las 9 de la mañana gimnasio", "Gimnasio", "2026-12-30", "09:00")
        check("estudiar el viernes a las 18:30", "Estudiar", "2027-01-01", "18:30")
        check("turno médico el 3 de febrero a las ocho y media", "Turno médico", "2027-02-03", "08:30")
        check("pagar luz 31/12 urgente", "Pagar luz", "2026-12-31", null, true)
        check("sacar la basura a las 21", "Sacar la basura", "2026-12-29", "21:00")
        check("desayunar a las 8", "Desayunar", "2026-12-30", "08:00")
        check("recordame apagar el horno en media hora", "Apagar el horno", "2026-12-29", "15:30")
        check("pasado mañana entregar informe", "Entregar informe", "2026-12-31", null)
        check("correr por la mañana", "Correr por la mañana", null, null)
        check("reunión en dos semanas", "Reunión", "2027-01-12", null)
        check("cenar a las 10 pm con Ana", "Cenar con Ana", "2026-12-29", "22:00")
        check("a las 5 ambos equipos", "Ambos equipos", "2026-12-29", "17:00")
        check("mañana", "Mañana", "2026-12-30", null)
    }

    @Test fun rachas() {
        val day = LocalDate.of(2026, 12, 29)
        val h = Habit(name = "Leer", days = 0b0010101, since = "2026-12-01")   // lun, mié, vie
        assertEquals(3, streak(h, setOf("2026-12-28", "2026-12-25", "2026-12-23"), day))
        assertEquals(1, streak(h, setOf("2026-12-28", "2026-12-23"), day))
        assertEquals(0, streak(h, setOf("2026-12-23"), day))
        assertEquals(0, streak(h, emptySet(), day))
    }

    @Test fun niveles() {
        assertEquals(0, levelOf(9)); assertEquals(1, levelOf(10)); assertEquals(5, levelOf(900))
        assertEquals(0.5f, levelProgress(20), 0.001f); assertEquals(1f, levelProgress(900), 0f)
    }

    @Test fun avisos() {
        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), Mission(title = "x", date = "2026-12-30").alarmAt())
        assertNull(Mission(title = "x", date = "2026-12-30", done = true).alarmAt())
        val h = Habit(name = "x", days = 0b0000010, since = "2026-12-01", remindAt = "14:00")   // martes, ya pasó
        assertEquals(LocalDateTime.of(2027, 1, 5, 14, 0), h.nextAlarm(now))
    }

    @Test fun copiaIdaYVuelta() {
        val e = Everything(
            listOf(Mission(1, "Uno \"dos\"", "n", "2026-12-30", "09:05", true, false, 4, true, "2026-12-29"), Mission(2, "Sola")),
            listOf(Habit(3, "Leer", 2, 3, 5, "2026-12-01", "08:00", true)),
            listOf(HabitDone(3, "2026-12-28")),
            listOf(Project(4, "P", "meta", "2027-01-01", true)),
            listOf(Note(5, "T", "a\nb", true, 99)),
        )
        assertEquals(e, Backup.read(Backup.write(e)))
        listOf("{}", "hola", Backup.write(e).replace("09:05", "99:99")).forEach { bad -> assertTrue(runCatching { Backup.read(bad) }.isFailure) }
    }
}
