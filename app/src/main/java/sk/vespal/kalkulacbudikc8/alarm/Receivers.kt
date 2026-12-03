package sk.vespal.kalkulacbudikc8.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Zazvonenie budíka a tlačidlá Odložiť / Vypnúť v oznámení. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1)
        when (intent.action) {
            AlarmScheduler.ACTION_FIRE -> {
                if (id < 0) return
                AlarmStore.load(ctx)
                if (intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZED, false)) {
                    val a = AlarmStore.get(id)
                    // Odloženie, ktoré medzitým zrušil používateľ, nesmie zazvoniť.
                    if (a == null || a.snoozeUntil == 0L) return
                    AlarmStore.setSnooze(ctx, id, 0L)
                } else {
                    val a = AlarmStore.get(id)
                    // Vypnutý alebo zmazaný budík nesmie zazvoniť, ani keby v systéme ostal starý záznam.
                    if (a == null || !a.enabled) {
                        AlarmScheduler.cancel(ctx, id)
                        return
                    }
                    AlarmStore.afterFired(ctx, id)
                }
                AlarmService.start(ctx, id)
            }
            AlarmScheduler.ACTION_DISMISS -> AlarmService.dismiss(ctx)
            AlarmScheduler.ACTION_SNOOZE -> AlarmService.snooze(ctx)
        }
    }
}

/** Po reštarte telefónu, aktualizácii aplikácie alebo zmene času znova naplánuje všetky budíky. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        AlarmStore.load(ctx)
        AlarmScheduler.scheduleAll(ctx)
    }
}
