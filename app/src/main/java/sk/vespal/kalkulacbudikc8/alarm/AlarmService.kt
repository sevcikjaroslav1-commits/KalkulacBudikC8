package sk.vespal.kalkulacbudikc8.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import sk.vespal.kalkulacbudikc8.Lang
import sk.vespal.kalkulacbudikc8.R
import sk.vespal.kalkulacbudikc8.tr
import java.util.Locale

/**
 * Zvonenie budíka. Beží ako služba v popredí: hrá zvuk na kanáli „budík“ (zaznie aj pri stíšenom telefóne),
 * vibruje a drží oznámenie s celoobrazovkovým oknom, kým budík nevypneš alebo neodložíš.
 */
class AlarmService : Service() {

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var currentId = -1
    private var volume = 0.15f

    private val ramp = object : Runnable {
        override fun run() {
            val p = player ?: return
            if (volume < 1f) {
                volume = (volume + 0.05f).coerceAtMost(1f)
                try {
                    p.setVolume(volume, volume)
                } catch (_: Exception) {
                }
                handler.postDelayed(this, 1500)
            }
        }
    }

    // Ak budík nikto nevypne: najviac 2× sa sám odloží, potom stíchne (žiadne nekonečné zvonenie).
    private val timeout = Runnable {
        val n = autoSnoozes[currentId] ?: 0
        if (n < 2) {
            autoSnoozes[currentId] = n + 1
            stopRinging(snooze = true, auto = true)
        } else {
            stopRinging(snooze = false)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        Lang.init(this)
        createChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getIntExtra(AlarmScheduler.EXTRA_ID, -1) ?: -1
        AlarmStore.load(this)
        val alarm = AlarmStore.get(id)

        stopSound()
        handler.removeCallbacksAndMessages(null)
        currentId = id
        ringingId = id
        ringingLabel = alarm?.label ?: ""
        ringingSnooze = alarm?.snooze ?: 5

        val n = buildNotification(alarm)
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
            } else {
                startForeground(NOTIFICATION_ID, n)
            }
        } catch (e: Exception) {
            // Ak systém nedovolí službu v popredí, ukáž aspoň oznámenie.
            try {
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, n)
            } catch (_: Exception) {
            }
        }

        acquireWakeLock()
        startSound(alarm)
        if (alarm?.vibrate != false) startVibration()
        // Ak budík nikto nevypne, po 5 minútach sa sám odloží (najviac 2×).
        handler.postDelayed(timeout, 5 * 60_000L)
        return START_NOT_STICKY
    }

    fun stopRinging(snooze: Boolean, auto: Boolean = false) {
        if (!auto) autoSnoozes.remove(currentId)
        if (snooze && currentId >= 0) {
            val minutes = AlarmStore.get(currentId)?.snooze ?: ringingSnooze
            AlarmScheduler.snooze(this, currentId, minutes)
        } else if (currentId >= 0) {
            AlarmStore.cancelSnooze(this, currentId)
        }
        handler.removeCallbacksAndMessages(null)
        stopSound()
        releaseWakeLock()
        ringingId = null
        currentId = -1
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopSound()
        releaseWakeLock()
        ringingId = null
        instance = null
        super.onDestroy()
    }

    private fun startSound(a: Alarm?) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val candidates = listOfNotNull(
            a?.tone?.let { Uri.parse(it) },
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
        )
        volume = 0.15f
        for (uri in candidates) {
            var mp: MediaPlayer? = null
            try {
                mp = MediaPlayer()
                mp.setAudioAttributes(attrs)
                mp.setDataSource(this, uri)
                mp.isLooping = true
                mp.setVolume(volume, volume)
                mp.prepare()
                mp.start()
                player = mp
                break
            } catch (e: Exception) {
                try {
                    mp?.release()
                } catch (_: Exception) {
                }
            }
        }
        handler.postDelayed(ramp, 1500)
    }

    private fun stopSound() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null
    }

    private fun startVibration() {
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (v == null || !v.hasVibrator()) return
        vibrator = v
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0)
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
            } else {
                val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                @Suppress("DEPRECATION")
                v.vibrate(effect, attrs)
            }
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "KalkulacBudikC8:ring").apply {
            setReferenceCounted(false)
            acquire(11 * 60_000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private fun buildNotification(a: Alarm?): Notification {
        val full = PendingIntent.getActivity(
            this, 1,
            Intent(this, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val dismissPi = PendingIntent.getBroadcast(
            this, 2,
            Intent(this, AlarmReceiver::class.java).setAction(AlarmScheduler.ACTION_DISMISS),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val snoozePi = PendingIntent.getBroadcast(
            this, 3,
            Intent(this, AlarmReceiver::class.java).setAction(AlarmScheduler.ACTION_SNOOZE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val time = if (a != null) String.format(Locale.US, "%d:%02d", a.hour, a.minute) else ""
        val title = a?.label?.takeIf { it.isNotBlank() } ?: tr("Budík", "Alarm")
        val snoozeMin = a?.snooze ?: 5
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(time)
            .setColor(0xFFFF5A2E.toInt())
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .addAction(0, tr("Odložiť", "Snooze") + " $snoozeMin min", snoozePi)
            .addAction(0, tr("Vypnúť", "Dismiss"), dismissPi)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "alarm_ringing"
        const val NOTIFICATION_ID = 4242

        /** Id práve zvoniaceho budíka (null = nič nezvoní). Sleduje ho obrazovka budíka. */
        var ringingId by mutableStateOf<Int?>(null)
            private set
        var ringingLabel = ""
            private set
        var ringingSnooze = 5
            private set

        private var instance: AlarmService? = null
        private val autoSnoozes = mutableMapOf<Int, Int>()

        fun createChannel(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val ch = NotificationChannel(CHANNEL_ID, tr("Zvoniaci budík", "Ringing alarm"), NotificationManager.IMPORTANCE_HIGH).apply {
                description = tr("Oznámenie počas zvonenia budíka", "Shown while an alarm is ringing")
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            nm.createNotificationChannel(ch)
        }

        fun start(ctx: Context, id: Int) {
            val i = Intent(ctx, AlarmService::class.java).putExtra(AlarmScheduler.EXTRA_ID, id)
            try {
                ctx.startForegroundService(i)
            } catch (e: Exception) {
                try {
                    ctx.startService(i)
                } catch (_: Exception) {
                }
            }
        }

        fun dismiss(ctx: Context) {
            val s = instance
            if (s != null) s.stopRinging(snooze = false)
            else ctx.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        }

        fun snooze(ctx: Context) {
            val s = instance
            if (s != null) s.stopRinging(snooze = true)
            else ctx.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        }
    }
}
