package sk.vespal.kalkulacbudikc8.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import sk.vespal.kalkulacbudikc8.MainActivity
import sk.vespal.kalkulacbudikc8.PREFS
import java.util.Calendar

/**
 * Jeden budík. [days] = bity dní v týždni: bit 0 = pondelok … bit 6 = nedeľa. 0 = jednorazový.
 */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val days: Int = 0,
    val label: String = "",
    val enabled: Boolean = true,
    val vibrate: Boolean = true,
    val tone: String? = null,
    val snooze: Int = 5,
    /** Kedy zazvoní odložený budík (0 = nie je odložený). */
    val snoozeUntil: Long = 0L,
) {
    fun hasDay(dayIndex: Int) = days and (1 shl dayIndex) != 0

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("h", hour).put("m", minute).put("d", days)
        .put("l", label).put("e", enabled).put("v", vibrate)
        .put("t", tone ?: "").put("s", snooze).put("su", snoozeUntil)

    companion object {
        fun fromJson(o: JSONObject) = Alarm(
            id = o.getInt("id"),
            hour = o.getInt("h"),
            minute = o.getInt("m"),
            days = o.optInt("d", 0),
            label = o.optString("l", ""),
            enabled = o.optBoolean("e", true),
            vibrate = o.optBoolean("v", true),
            tone = o.optString("t", "").ifEmpty { null },
            snooze = o.optInt("s", 5),
            snoozeUntil = o.optLong("su", 0L),
        )

        /** Pondelok = 0 … nedeľa = 6. */
        fun dayIndex(cal: Calendar): Int = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

        const val WEEKDAYS = 0b0011111
        const val WEEKEND = 0b1100000
        const val EVERY_DAY = 0b1111111
    }
}

/** Najbližší čas zvonenia budíka po čase [from]. */
fun nextTrigger(a: Alarm, from: Long = System.currentTimeMillis()): Long {
    for (k in 0..7) {
        val c = Calendar.getInstance().apply {
            timeInMillis = from
            add(Calendar.DAY_OF_YEAR, k)
            set(Calendar.HOUR_OF_DAY, a.hour)
            set(Calendar.MINUTE, a.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= from) continue
        if (a.days == 0 || a.hasDay(Alarm.dayIndex(c))) return c.timeInMillis
    }
    return from + 24L * 3600_000L
}

/** Zoznam budíkov uložený v telefóne. */
object AlarmStore {
    var alarms by mutableStateOf<List<Alarm>>(emptyList())
        private set
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("alarms", null)
        alarms = if (raw == null) {
            emptyList()
        } else try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Alarm.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun get(id: Int): Alarm? = alarms.firstOrNull { it.id == id }

    private fun save(ctx: Context) {
        val arr = JSONArray()
        alarms.forEach { arr.put(it.toJson()) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("alarms", arr.toString()).apply()
    }

    private fun sorted(list: List<Alarm>) = list.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))

    fun add(ctx: Context, hour: Int, minute: Int): Alarm {
        load(ctx)
        val id = (alarms.maxOfOrNull { it.id } ?: 0) + 1
        val a = Alarm(id = id, hour = hour, minute = minute)
        alarms = sorted(alarms + a)
        save(ctx)
        AlarmScheduler.schedule(ctx, a)
        return a
    }

    fun update(ctx: Context, a: Alarm) {
        // Každá zmena budíka (aj vypnutie) zruší aj prípadné odloženie.
        val u = a.copy(snoozeUntil = 0L)
        alarms = sorted(alarms.map { if (it.id == u.id) u else it })
        save(ctx)
        AlarmScheduler.cancelSnooze(ctx, u.id)
        if (u.enabled) AlarmScheduler.schedule(ctx, u) else AlarmScheduler.cancel(ctx, u.id)
    }

    /** Zapamätá si odloženie, aby sa dalo zobraziť a zrušiť. */
    fun setSnooze(ctx: Context, id: Int, until: Long) {
        load(ctx)
        if (get(id) == null) return
        alarms = alarms.map { if (it.id == id) it.copy(snoozeUntil = until) else it }
        save(ctx)
    }

    /** Zruší odložený budík (tlačidlo „Zrušiť odloženie“ alebo Vypnúť). */
    fun cancelSnooze(ctx: Context, id: Int) {
        AlarmScheduler.cancelSnooze(ctx, id)
        setSnooze(ctx, id, 0L)
    }

    fun delete(ctx: Context, id: Int) {
        AlarmScheduler.cancel(ctx, id)
        AlarmScheduler.cancelSnooze(ctx, id)
        alarms = alarms.filterNot { it.id == id }
        save(ctx)
    }

    /** Volá sa, keď budík zazvonil: opakovaný sa naplánuje znova, jednorazový sa vypne. */
    fun afterFired(ctx: Context, id: Int) {
        load(ctx)
        val a = get(id) ?: return
        if (a.days == 0) {
            alarms = alarms.map { if (it.id == id) it.copy(enabled = false) else it }
            save(ctx)
        } else if (a.enabled) {
            AlarmScheduler.schedule(ctx, a, nextTrigger(a, System.currentTimeMillis() + 60_000L))
        }
    }

    /** Najbližší zapnutý budík (čas v ms) alebo null. */
    fun nextEnabled(now: Long = System.currentTimeMillis()): Long? {
        val regular = alarms.filter { it.enabled }.map { nextTrigger(it, now) }
        val snoozes = alarms.map { it.snoozeUntil }.filter { it > now }
        return (regular + snoozes).minOrNull()
    }
}

/** Plánovanie cez AlarmManager.setAlarmClock – zobudí telefón presne aj v režime Doze. */
object AlarmScheduler {
    const val ACTION_FIRE = "sk.vespal.kalkulacbudikc8.FIRE"
    const val ACTION_DISMISS = "sk.vespal.kalkulacbudikc8.DISMISS"
    const val ACTION_SNOOZE = "sk.vespal.kalkulacbudikc8.SNOOZE"
    const val EXTRA_ID = "id"
    const val EXTRA_SNOOZED = "snoozed"
    private const val SNOOZE_OFFSET = 100_000

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    fun canExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am(ctx).canScheduleExactAlarms()

    private fun firePi(ctx: Context, id: Int, snoozed: Boolean): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_SNOOZED, snoozed)
        val code = if (snoozed) id + SNOOZE_OFFSET else id
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun showPi(ctx: Context, id: Int): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, "alarm")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, id, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun setAt(ctx: Context, at: Long, id: Int, snoozed: Boolean) {
        val pi = firePi(ctx, id, snoozed)
        val manager = am(ctx)
        try {
            if (canExact(ctx)) {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, showPi(ctx, id)), pi)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun schedule(ctx: Context, a: Alarm, at: Long = nextTrigger(a)) {
        if (!a.enabled) return
        setAt(ctx, at, a.id, snoozed = false)
    }

    fun cancel(ctx: Context, id: Int) {
        am(ctx).cancel(firePi(ctx, id, snoozed = false))
    }

    fun snooze(ctx: Context, id: Int, minutes: Int) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        setAt(ctx, at, id, snoozed = true)
        AlarmStore.setSnooze(ctx, id, at)
    }

    fun cancelSnooze(ctx: Context, id: Int) {
        am(ctx).cancel(firePi(ctx, id, snoozed = true))
    }

    /**
     * Naplánuje zapnuté budíky a zruší všetko ostatné v systéme – aj „zabudnuté“ budíky
     * po zmazaných alebo vypnutých budíkoch a staré odloženia.
     */
    fun scheduleAll(ctx: Context) {
        AlarmStore.load(ctx)
        val now = System.currentTimeMillis()
        val maxId = (AlarmStore.alarms.maxOfOrNull { it.id } ?: 0) + 50
        for (id in 1..maxId) {
            val a = AlarmStore.get(id)
            if (a == null) {
                cancel(ctx, id)
                cancelSnooze(ctx, id)
                continue
            }
            if (a.enabled) schedule(ctx, a) else cancel(ctx, id)
            if (a.snoozeUntil > now) setAt(ctx, a.snoozeUntil, id, snoozed = true)
            else {
                cancelSnooze(ctx, id)
                if (a.snoozeUntil != 0L) AlarmStore.setSnooze(ctx, id, 0L)
            }
        }
    }
}
