package app.urraca

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime

/** Copia de seguridad: todo en un único archivo JSON. */
object Backup {
    private const val KIND = "urraca-respaldo"

    fun write(e: Everything): String = JSONObject()
        .put("tipo", KIND).put("version", 1).put("fecha", today())
        .put("misiones", e.missions.json { m ->
            put("id", m.id); put("titulo", m.title); put("notas", m.notes); putOpt("fecha", m.date); putOpt("hora", m.time)
            put("alta", m.high); put("avisar", m.remind); putOpt("proyecto", m.projectId); put("hecha", m.done); putOpt("hechaEl", m.doneOn)
        })
        .put("habitos", e.habits.json { h ->
            put("id", h.id); put("nombre", h.name); put("area", h.stat); put("puntos", h.points); put("dias", h.days)
            put("desde", h.since); putOpt("avisarA", h.remindAt); put("archivado", h.archived)
        })
        .put("cumplidos", e.dones.json { d -> put("habito", d.habitId); put("fecha", d.date) })
        .put("proyectos", e.projects.json { p ->
            put("id", p.id); put("nombre", p.name); put("meta", p.goal); putOpt("limite", p.deadline); put("pausado", p.paused)
        })
        .put("notas", e.notes.json { n ->
            put("id", n.id); put("titulo", n.title); put("texto", n.body); put("fijada", n.pinned); put("editada", n.updated)
        })
        .toString(2)

    /** Lee y valida el archivo entero antes de tocar nada. Lanza una excepción si no es una copia sana. */
    fun read(text: String): Everything {
        val o = JSONObject(text)
        require(o.optString("tipo") == KIND && o.optInt("version") == 1)
        return Everything(
            o.list("misiones") {
                Mission(id("id"), getString("titulo"), optString("notas"), date("fecha"), time("hora"), optBoolean("alta"), optBoolean("avisar", true),
                    if (has("proyecto")) id("proyecto") else null, optBoolean("hecha"), date("hechaEl"))
            },
            o.list("habitos") {
                Habit(id("id"), getString("nombre"), getInt("area").also { require(it in STATS.indices) }, getInt("puntos").also { require(it in 1..3) },
                    getInt("dias").also { require(it in 1..127) }, requireNotNull(date("desde")), time("avisarA"), optBoolean("archivado"))
            },
            o.list("cumplidos") { HabitDone(id("habito"), requireNotNull(date("fecha"))) },
            o.list("proyectos") { Project(id("id"), getString("nombre"), optString("meta"), date("limite"), optBoolean("pausado")) },
            o.list("notas") { Note(id("id"), getString("titulo"), optString("texto"), optBoolean("fijada"), optLong("editada")) },
        )
    }

    private fun <T> List<T>.json(fill: JSONObject.(T) -> Unit) = JSONArray().also { a -> forEach { a.put(JSONObject().apply { fill(it) }) } }
    private fun <T> JSONObject.list(key: String, read: JSONObject.() -> T): List<T> = getJSONArray(key).let { a -> List(a.length()) { a.getJSONObject(it).read() } }
    private fun JSONObject.id(key: String) = getLong(key).also { require(it > 0) }
    private fun JSONObject.date(key: String) = if (has(key)) getString(key).toDate().toString() else null
    private fun JSONObject.time(key: String) = if (has(key)) LocalTime.parse(getString(key)).hhmm() else null
}
