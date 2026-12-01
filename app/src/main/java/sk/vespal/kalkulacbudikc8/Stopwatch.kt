package sk.vespal.kalkulacbudikc8

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Stopky – bežia ďalej aj keď prepneš obrazovku alebo zavrieš aplikáciu. */
object Stopwatch {
    var running by mutableStateOf(false)
        private set
    private var startAt = 0L
    var accumulated by mutableLongStateOf(0L)
        private set

    /** Celkové časy v momente stlačenia „Kolo“. */
    val laps = mutableStateListOf<Long>()
    private var loaded = false

    fun elapsed(): Long = if (running) SystemClock.elapsedRealtime() - startAt + accumulated else accumulated

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        running = sp.getBoolean("sw_running", false)
        startAt = sp.getLong("sw_start", 0L)
        accumulated = sp.getLong("sw_acc", 0L)
        laps.clear()
        sp.getString("sw_laps", "")?.split(',')?.mapNotNull { it.toLongOrNull() }?.let { laps.addAll(it) }
        // Po reštarte telefónu sa elapsedRealtime vynuluje – stopky by ukazovali nezmysel.
        if (running && startAt > SystemClock.elapsedRealtime()) {
            running = false
            accumulated = 0L
            laps.clear()
        }
    }

    fun start(ctx: Context) {
        if (running) return
        startAt = SystemClock.elapsedRealtime()
        running = true
        save(ctx)
    }

    fun pause(ctx: Context) {
        if (!running) return
        accumulated = elapsed()
        running = false
        save(ctx)
    }

    fun lap(ctx: Context) {
        if (!running) return
        laps.add(elapsed())
        save(ctx)
    }

    fun reset(ctx: Context) {
        running = false
        accumulated = 0L
        laps.clear()
        save(ctx)
    }

    private fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("sw_running", running)
            .putLong("sw_start", startAt)
            .putLong("sw_acc", accumulated)
            .putString("sw_laps", laps.joinToString(","))
            .apply()
    }

    /** 01:24,36 alebo 1:02:03,45 */
    fun format(ms: Long, withCentis: Boolean = true): String {
        val totalCs = ms / 10
        val cs = totalCs % 100
        val totalS = totalCs / 100
        val s = totalS % 60
        val m = (totalS / 60) % 60
        val h = totalS / 3600
        val sep = if (Lang.isEn) "." else ","
        val base = if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
        else "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
        return if (withCentis) base + sep + cs.toString().padStart(2, '0') else base
    }
}
