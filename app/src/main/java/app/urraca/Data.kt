package app.urraca

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** Fechas como "AAAA-MM-DD" y horas como "HH:mm": se comparan y ordenan como texto. */
@Entity
data class Mission(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val date: String? = null,
    val time: String? = null,
    val high: Boolean = false,
    val remind: Boolean = true,
    val projectId: Long? = null,
    val done: Boolean = false,
    val doneOn: String? = null,
)

@Entity
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stat: Int = 0,
    val points: Int = 1,
    /** Bit 0 = lunes … bit 6 = domingo. */
    val days: Int = 127,
    val since: String,
    val remindAt: String? = null,
    /** Al quitar un hábito se archiva: así no se pierden los puntos ganados. */
    val archived: Boolean = false,
)

@Entity(primaryKeys = ["habitId", "date"])
data class HabitDone(val habitId: Long, val date: String)

@Entity
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val goal: String = "",
    val deadline: String? = null,
    val paused: Boolean = false,
)

@Entity
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String = "",
    val pinned: Boolean = false,
    val updated: Long = 0,
)

data class Everything(
    val missions: List<Mission>,
    val habits: List<Habit>,
    val dones: List<HabitDone>,
    val projects: List<Project>,
    val notes: List<Note>,
)

@Dao
interface PlannerDao {
    @Query("SELECT * FROM Mission ORDER BY done, date IS NULL, date, time IS NULL, time, high DESC, id") fun missions(): Flow<List<Mission>>
    @Query("SELECT * FROM Habit ORDER BY id") fun habits(): Flow<List<Habit>>
    @Query("SELECT * FROM HabitDone") fun dones(): Flow<List<HabitDone>>
    @Query("SELECT * FROM Project ORDER BY paused, deadline IS NULL, deadline, id") fun projects(): Flow<List<Project>>
    @Query("SELECT * FROM Note ORDER BY pinned DESC, updated DESC") fun notes(): Flow<List<Note>>

    @Query("SELECT * FROM Mission") suspend fun allMissions(): List<Mission>
    @Query("SELECT * FROM Habit") suspend fun allHabits(): List<Habit>
    @Query("SELECT * FROM HabitDone") suspend fun allDones(): List<HabitDone>
    @Query("SELECT * FROM Project") suspend fun allProjects(): List<Project>
    @Query("SELECT * FROM Note") suspend fun allNotes(): List<Note>
    @Query("SELECT * FROM Mission WHERE id = :id") suspend fun mission(id: Long): Mission?
    @Query("SELECT * FROM Habit WHERE id = :id") suspend fun habit(id: Long): Habit?
    @Query("SELECT COUNT(*) FROM HabitDone WHERE habitId = :id AND date = :date") suspend fun doneCount(id: Long, date: String): Int

    @Upsert suspend fun save(m: Mission)
    @Upsert suspend fun save(h: Habit)
    @Upsert suspend fun save(p: Project)
    @Upsert suspend fun save(n: Note)
    @Upsert suspend fun save(d: HabitDone)
    @Delete suspend fun delete(m: Mission)
    @Delete suspend fun delete(n: Note)
    @Delete suspend fun delete(d: HabitDone)
    @Delete suspend fun delete(p: Project)
    @Query("DELETE FROM Mission WHERE projectId = :id") suspend fun deleteObjectives(id: Long)

    @Transaction
    suspend fun deleteProject(p: Project) { deleteObjectives(p.id); delete(p) }

    @Transaction
    suspend fun everything() = Everything(allMissions(), allHabits(), allDones(), allProjects(), allNotes())

    @Query("DELETE FROM Mission") suspend fun clearMissions()
    @Query("DELETE FROM Habit") suspend fun clearHabits()
    @Query("DELETE FROM HabitDone") suspend fun clearDones()
    @Query("DELETE FROM Project") suspend fun clearProjects()
    @Query("DELETE FROM Note") suspend fun clearNotes()

    /** Todo o nada: si algo falla, quedan los datos anteriores. */
    @Transaction
    suspend fun replaceAll(e: Everything) {
        clearMissions(); clearHabits(); clearDones(); clearProjects(); clearNotes()
        e.missions.forEach { save(it) }
        e.habits.forEach { save(it) }
        e.dones.forEach { save(it) }
        e.projects.forEach { save(it) }
        e.notes.forEach { save(it) }
    }
}

@Database(entities = [Mission::class, Habit::class, HabitDone::class, Project::class, Note::class], version = 1)
abstract class PlannerDb : RoomDatabase() {
    abstract fun dao(): PlannerDao

    companion object {
        @Volatile private var instance: PlannerDb? = null
        fun dao(context: Context): PlannerDao = (instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, PlannerDb::class.java, "urraca.db").build().also { instance = it }
        }).dao()
    }
}
