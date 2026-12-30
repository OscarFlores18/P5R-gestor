package app.urraca

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = PlannerDb.dao(app)
    private fun <T> Flow<List<T>>.live() = stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val missions = dao.missions().live()
    val habits = dao.habits().live()
    val dones = dao.dones().live()
    val projects = dao.projects().live()
    val notes = dao.notes().live()

    init { change {} }

    /** Todo cambio se guarda al instante y actualiza las alarmas. */
    private fun change(block: suspend PlannerDao.() -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { dao.block(); Reminders.sync(getApplication()) }
    }

    fun save(m: Mission) = change { save(m) }
    fun save(h: Habit) = change { save(h) }
    fun save(p: Project) = change { save(p) }
    fun save(n: Note) = change { save(n.copy(updated = System.currentTimeMillis())) }

    fun toggle(m: Mission) = change {
        if (!m.done) Reminders.forget(getApplication(), "mision:${m.id}")
        save(m.copy(done = !m.done, doneOn = if (m.done) null else today()))
    }
    fun toggle(h: Habit, date: String, done: Boolean) = change {
        if (done) delete(HabitDone(h.id, date)) else save(HabitDone(h.id, date))
    }
    fun delete(m: Mission) = change { Reminders.forget(getApplication(), "mision:${m.id}"); delete(m) }
    fun delete(n: Note) = change { delete(n) }
    fun delete(p: Project) = change {
        allMissions().filter { it.projectId == p.id }.forEach { Reminders.forget(getApplication(), "mision:${it.id}") }
        deleteProject(p)
    }

    private val files get() = getApplication<Application>().contentResolver

    fun export(uri: Uri, result: (Boolean) -> Unit) = viewModelScope.launch {
        result(withContext(Dispatchers.IO) {
            runCatching { files.openOutputStream(uri, "wt")!!.use { it.write(Backup.write(dao.everything()).toByteArray()) } }.isSuccess
        })
    }

    fun readBackup(uri: Uri, result: (Everything?) -> Unit) = viewModelScope.launch {
        result(withContext(Dispatchers.IO) {
            runCatching { Backup.read(files.openInputStream(uri)!!.use { it.readBytes().decodeToString() }) }.getOrNull()
        })
    }

    fun restore(e: Everything) = change { Reminders.cancelAll(getApplication()); replaceAll(e) }
}
