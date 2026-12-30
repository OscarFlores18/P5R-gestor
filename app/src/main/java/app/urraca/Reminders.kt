package app.urraca

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

object Reminders {
    private const val CHANNEL = "avisos"

    private fun pending(c: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        c, 0, Intent(c, ReminderReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun set(c: Context, action: String, at: LocalDateTime?) {
        val alarms = c.getSystemService(AlarmManager::class.java)
        val intent = pending(c, action)
        if (at == null || at <= LocalDateTime.now()) return alarms.cancel(intent)
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intent)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intent)
    }

    /** Deja las alarmas del sistema iguales a lo guardado. */
    suspend fun sync(c: Context) {
        val dao = PlannerDb.dao(c)
        dao.allMissions().forEach { set(c, "mision:${it.id}", it.alarmAt()) }
        dao.allHabits().forEach { set(c, "habito:${it.id}", it.nextAlarm(LocalDateTime.now())) }
    }

    suspend fun cancelAll(c: Context) {
        val dao = PlannerDb.dao(c)
        dao.allMissions().forEach { forget(c, "mision:${it.id}") }
        dao.allHabits().forEach { forget(c, "habito:${it.id}") }
    }

    /** Quita la alarma y, si ya se mostró, la notificación. */
    fun forget(c: Context, key: String) {
        set(c, key, null)
        c.getSystemService(NotificationManager::class.java).cancel(key, 1)
    }

    fun show(c: Context, key: String, title: String, text: String, canFinish: Boolean = true) {
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Misiones y hábitos", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_note).setColor(0xFF2F4DFF.toInt())
            .setContentTitle(title).setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open).setAutoCancel(true)
        if (canFinish) n.addAction(0, "Cumplida", pending(c, "listo:$key"))
        manager.notify(key, 1, n.build())
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = context.applicationContext
        val parts = intent.action.orEmpty().split(":")
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { handle(c, parts); Reminders.sync(c) } finally { result.finish() }
        }
    }

    private suspend fun handle(c: Context, parts: List<String>) {
        val dao = PlannerDb.dao(c)
        val finish = parts[0] == "listo"
        val (kind, id) = parts.takeLast(2).takeIf { it.size == 2 } ?: return   // arranque o cambio de hora: solo reprogramar
        val key = "$kind:$id"
        when (kind) {
            "mision" -> dao.mission(id.toLong())?.takeIf { !it.done }?.let {
                if (finish) dao.save(it.copy(done = true, doneOn = today()))
                else Reminders.show(c, key, it.title, it.notes.ifBlank { "Tu misión te espera." })
            }
            "habito" -> dao.habit(id.toLong())?.takeIf { !it.archived && dao.doneCount(it.id, today()) == 0 }?.let {
                if (finish) dao.save(HabitDone(it.id, today()))
                else Reminders.show(c, key, it.name, "Hoy toca. Mantené la racha.")
            }
        }
        if (finish) Reminders.forget(c, key)
    }
}
