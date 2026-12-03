package sk.vespal.kalkulacbudikc8.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import kotlinx.coroutines.delay
import sk.vespal.kalkulacbudikc8.PREFS
import sk.vespal.kalkulacbudikc8.Resume
import sk.vespal.kalkulacbudikc8.alarm.Alarm
import sk.vespal.kalkulacbudikc8.alarm.AlarmScheduler
import sk.vespal.kalkulacbudikc8.alarm.AlarmStore
import sk.vespal.kalkulacbudikc8.alarm.nextTrigger
import sk.vespal.kalkulacbudikc8.tr

@Composable
fun AlarmScreen() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { AlarmStore.load(ctx) }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(20_000)
        }
    }

    var expandedId by remember { mutableStateOf<Int?>(null) }
    var timeDialogFor by remember { mutableStateOf<Alarm?>(null) }
    var newAlarmDialog by remember { mutableStateOf(false) }
    var labelDialogFor by remember { mutableStateOf<Alarm?>(null) }
    var toneFor by remember { mutableStateOf<Int?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val toneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val id = toneFor ?: return@rememberLauncherForActivityResult
        val data = res.data ?: return@rememberLauncherForActivityResult
        val uri = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        AlarmStore.get(id)?.let { AlarmStore.update(ctx, it.copy(tone = uri?.toString())) }
        toneFor = null
    }

    fun ensureNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun announce(a: Alarm) {
        if (!a.enabled) return
        val diff = nextTrigger(a) - System.currentTimeMillis()
        Toast.makeText(ctx, tr("Budík zazvoní o ", "Alarm set for ") + durationText(diff), Toast.LENGTH_SHORT).show()
    }

    val alarms = AlarmStore.alarms
    val next = AlarmStore.nextEnabled(now)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box {
                    ScreenTitle(
                        title = tr("Budík", "Alarm"),
                        startPadding = 4.dp,
                        subtitle = {
                            if (next != null) {
                                Row {
                                    Text(tr("Najbližší budík o ", "Next alarm in "), fontSize = 14.sp, color = C.Muted)
                                    Text(durationText(next - now), fontSize = 14.sp, color = C.AccentDark, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Text(tr("Žiadny zapnutý budík", "No alarms on"), fontSize = 14.sp, color = C.Muted)
                            }
                        }
                    )
                }
            }
            item { PermissionCards(refresh, onAskNotifications = { ensureNotifications() }) }
            if (alarms.isEmpty()) {
                item { EmptyAlarms() }
            }
            items(alarms, key = { it.id }) { a ->
                AlarmCard(
                    a = a,
                    expanded = expandedId == a.id,
                    onToggleExpand = { expandedId = if (expandedId == a.id) null else a.id },
                    onEnabled = { on ->
                        val u = a.copy(enabled = on)
                        AlarmStore.update(ctx, u)
                        if (on) {
                            ensureNotifications()
                            announce(u)
                        }
                    },
                    onEditTime = { timeDialogFor = a },
                    onDays = { d ->
                        val u = a.copy(days = d)
                        AlarmStore.update(ctx, u)
                    },
                    onTone = {
                        toneFor = a.id
                        val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, tr("Tón budíka", "Alarm sound"))
                            .putExtra(
                                RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                a.tone?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            )
                        try {
                            toneLauncher.launch(i)
                        } catch (_: Exception) {
                            toneFor = null
                        }
                    },
                    onVibrate = { v -> AlarmStore.update(ctx, a.copy(vibrate = v)) },
                    onSnooze = {
                        val nextSnooze = when (a.snooze) {
                            5 -> 10
                            10 -> 15
                            15 -> 20
                            else -> 5
                        }
                        AlarmStore.update(ctx, a.copy(snooze = nextSnooze))
                    },
                    onLabel = { labelDialogFor = a },
                    onCancelSnooze = { AlarmStore.cancelSnooze(ctx, a.id) },
                    onDelete = {
                        AlarmStore.delete(ctx, a.id)
                        expandedId = null
                    }
                )
            }
        }

        // tlačidlo + (pridať budík)
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .size(64.dp)
                .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = C.Accent, spotColor = C.Accent)
                .clip(RoundedCornerShape(22.dp))
                .background(C.Accent)
                .clickable { newAlarmDialog = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = tr("Pridať budík", "Add alarm"), tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }

    if (newAlarmDialog) {
        val cal = java.util.Calendar.getInstance()
        TimeDialog(
            title = tr("Nový budík", "New alarm"),
            hour = cal.get(java.util.Calendar.HOUR_OF_DAY),
            minute = cal.get(java.util.Calendar.MINUTE),
            onDismiss = { newAlarmDialog = false },
            onConfirm = { h, m ->
                newAlarmDialog = false
                val a = AlarmStore.add(ctx, h, m)
                expandedId = a.id
                ensureNotifications()
                announce(a)
            }
        )
    }
    timeDialogFor?.let { a ->
        TimeDialog(
            title = tr("Zmeniť čas", "Change time"),
            hour = a.hour,
            minute = a.minute,
            onDismiss = { timeDialogFor = null },
            onConfirm = { h, m ->
                timeDialogFor = null
                val u = (AlarmStore.get(a.id) ?: a).copy(hour = h, minute = m, enabled = true)
                AlarmStore.update(ctx, u)
                announce(u)
            }
        )
    }
    labelDialogFor?.let { a ->
        LabelDialog(
            initial = a.label,
            onDismiss = { labelDialogFor = null },
            onConfirm = { text ->
                labelDialogFor = null
                (AlarmStore.get(a.id) ?: a).let { AlarmStore.update(ctx, it.copy(label = text.trim())) }
            }
        )
    }
}

/** „14 h 40 min“ / „2 d 3 h“ */
fun durationText(ms: Long): String {
    val totalMin = ((ms + 59_999) / 60_000).coerceAtLeast(1)
    val d = totalMin / 1440
    val h = (totalMin % 1440) / 60
    val m = totalMin % 60
    val parts = mutableListOf<String>()
    if (d > 0) parts += "$d d"
    if (h > 0) parts += "$h h"
    if (m > 0 && d == 0L) parts += "$m min"
    return parts.joinToString(" ")
}

private fun dayLetters(): List<String> =
    if (sk.vespal.kalkulacbudikc8.Lang.isEn) listOf("M", "T", "W", "T", "F", "S", "S")
    else listOf("P", "U", "S", "Š", "P", "S", "N")

private fun dayShort(): List<String> =
    if (sk.vespal.kalkulacbudikc8.Lang.isEn) listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    else listOf("Po", "Ut", "St", "Št", "Pi", "So", "Ne")

fun daysSummary(days: Int): String = when (days) {
    0 -> tr("Jednorazový", "Once")
    Alarm.EVERY_DAY -> tr("Denne", "Every day")
    Alarm.WEEKDAYS -> tr("Pracovné dni", "Weekdays")
    Alarm.WEEKEND -> tr("Víkend", "Weekend")
    else -> dayShort().filterIndexed { i, _ -> days and (1 shl i) != 0 }.joinToString(", ")
}

private fun timeText(a: Alarm) = "${a.hour}:${a.minute.toString().padStart(2, '0')}"

@Composable
private fun KbSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = C.Accent,
            checkedBorderColor = C.Accent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = C.Track,
            uncheckedBorderColor = C.Track,
        )
    )
}

@Composable
private fun AlarmCard(
    a: Alarm,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onEditTime: () -> Unit,
    onDays: (Int) -> Unit,
    onTone: () -> Unit,
    onVibrate: (Boolean) -> Unit,
    onSnooze: () -> Unit,
    onLabel: () -> Unit,
    onCancelSnooze: () -> Unit,
    onDelete: () -> Unit,
) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(if (expanded) 28.dp else 24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(if (expanded) 4.dp else 2.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(shape)
            .background(C.Surface)
            .clickable(onClick = onToggleExpand)
            .animateContentSize()
            .padding(horizontal = 20.dp, vertical = if (expanded) 20.dp else 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (expanded && a.label.isNotBlank()) {
                    Text(
                        a.label.uppercase(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = C.AccentDark,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    timeText(a),
                    fontSize = if (expanded) 56.sp else 40.sp,
                    lineHeight = if (expanded) 60.sp else 44.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (a.enabled) C.Text else C.Disabled,
                    modifier = Modifier.clickable(onClick = onEditTime)
                )
                if (!expanded) {
                    val sub = listOf(a.label.takeIf { it.isNotBlank() }, daysSummary(a.days)).filterNotNull().joinToString(" · ")
                    Text(sub, fontSize = 13.sp, color = C.Muted2)
                }
            }
            KbSwitch(checked = a.enabled, onChange = onEnabled)
        }

        if (a.snoozeUntil > System.currentTimeMillis()) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(C.AccentSoft)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Snooze, contentDescription = null, tint = C.AccentDark, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                val t = java.util.Calendar.getInstance().apply { timeInMillis = a.snoozeUntil }
                Text(
                    tr("Odložený do ", "Snoozed until ") +
                        "${t.get(java.util.Calendar.HOUR_OF_DAY)}:${t.get(java.util.Calendar.MINUTE).toString().padStart(2, '0')}",
                    fontSize = 14.sp,
                    color = C.AccentDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCancelSnooze) {
                    Text(tr("Zrušiť", "Cancel"), color = C.AccentDark, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (expanded) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                dayLetters().forEachIndexed { i, letter ->
                    val on = a.hasDay(i)
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (on) C.Accent else C.Chip)
                            .clickable { onDays(a.days xor (1 shl i)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(letter, color = if (on) Color.White else C.Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                daysSummary(a.days),
                fontSize = 13.sp,
                color = C.Muted2
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = C.Divider)
            Spacer(Modifier.height(6.dp))

            val toneName = remember(a.tone) { toneTitle(ctx, a.tone) }
            OptionRow(Icons.Rounded.MusicNote, tr("Tón", "Sound"), onClick = onTone) {
                Text(toneName, color = C.Muted, fontSize = 15.sp, maxLines = 1)
            }
            OptionRow(Icons.Rounded.Vibration, tr("Vibrovať", "Vibrate"), onClick = { onVibrate(!a.vibrate) }) {
                Checkbox(
                    checked = a.vibrate,
                    onCheckedChange = onVibrate,
                    colors = CheckboxDefaults.colors(checkedColor = C.Accent, uncheckedColor = C.Disabled)
                )
            }
            OptionRow(Icons.Rounded.Snooze, tr("Odložiť", "Snooze"), onClick = onSnooze) {
                Text("${a.snooze} min", color = C.Muted, fontSize = 15.sp)
            }
            OptionRow(Icons.Rounded.Label, tr("Štítok", "Label"), onClick = onLabel) {
                Text(a.label.ifBlank { tr("Pridať", "Add") }, color = C.Muted, fontSize = 15.sp, maxLines = 1)
            }
            OptionRow(Icons.Rounded.Delete, tr("Odstrániť", "Delete"), onClick = onDelete, tint = C.AccentDark) {}
        }
    }
}

private fun toneTitle(ctx: Context, tone: String?): String {
    if (tone == null) return tr("Predvolený", "Default")
    return try {
        RingtoneManager.getRingtone(ctx, Uri.parse(tone))?.getTitle(ctx) ?: tr("Vlastný", "Custom")
    } catch (e: Exception) {
        tr("Vlastný", "Custom")
    }
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = C.Muted,
    trailing: @Composable () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 16.sp, color = if (tint == C.AccentDark) C.AccentDark else C.Text, modifier = Modifier.weight(1f))
        Box(Modifier.padding(start = 8.dp)) { trailing() }
    }
}

@Composable
private fun EmptyAlarms() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(C.AccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.AlarmOff, contentDescription = null, tint = C.AccentDark, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(tr("Zatiaľ žiadny budík", "No alarms yet"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
        Spacer(Modifier.height(4.dp))
        Text(tr("Pridaj ho tlačidlom +", "Tap + to add one"), fontSize = 14.sp, color = C.Muted)
    }
}

/** Upozornenia, ak niečo bráni spoľahlivému zvoneniu. */
@Composable
private fun PermissionCards(refresh: Int, onAskNotifications: () -> Unit) {
    val ctx = LocalContext.current
    val tick = Resume.tick
    var hideBattery by remember {
        mutableStateOf(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("hide_battery_tip", false))
    }
    val state = remember(tick, refresh) {
        val notif = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val exact = AlarmScheduler.canExact(ctx)
        val fsi = Build.VERSION.SDK_INT < 34 ||
            ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        val battery = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
        listOf(notif, exact, fsi, battery)
    }
    val (notif, exact, fsi, battery) = state
    if (AlarmStore.alarms.isEmpty() && notif && exact && fsi) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!notif) {
            Banner(
                Icons.Rounded.NotificationsActive,
                tr("Povoľ oznámenia, inak budík nebude zvoniť.", "Allow notifications, otherwise alarms can't ring."),
                tr("Povoliť", "Allow"),
                onClick = onAskNotifications
            )
        }
        if (!exact && Build.VERSION.SDK_INT >= 31) {
            Banner(
                Icons.Rounded.NotificationsActive,
                tr("Povoľ „Budíky a pripomenutia“, aby budík zvonil presne.", "Allow “Alarms & reminders” so alarms ring on time."),
                tr("Nastavenia", "Settings"),
                onClick = {
                    openSettings(ctx, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                }
            )
        }
        if (!fsi && Build.VERSION.SDK_INT >= 34) {
            Banner(
                Icons.Rounded.NotificationsActive,
                tr("Povoľ celoobrazovkové oznámenia, aby sa budík ukázal na zamknutom displeji.", "Allow full-screen notifications so the alarm shows on the lock screen."),
                tr("Nastavenia", "Settings"),
                onClick = {
                    openSettings(ctx, Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + ctx.packageName)))
                }
            )
        }
        if (!battery && !hideBattery && AlarmStore.alarms.isNotEmpty()) {
            Banner(
                Icons.Rounded.BatteryAlert,
                tr(
                    "Tip: vypni pre túto aplikáciu optimalizáciu batérie – niektoré telefóny inak budíky utlmia.",
                    "Tip: turn off battery optimization for this app – some phones may otherwise delay alarms."
                ),
                tr("Nastavenia", "Settings"),
                onClick = { openSettings(ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                secondary = tr("Skryť", "Hide"),
                onSecondary = {
                    hideBattery = true
                    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("hide_battery_tip", true).apply()
                }
            )
        }
    }
}

private fun openSettings(ctx: Context, intent: Intent) {
    try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun Banner(
    icon: ImageVector,
    text: String,
    action: String,
    onClick: () -> Unit,
    secondary: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(C.AccentSoft)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = C.AccentDark, modifier = Modifier.padding(top = 2.dp).size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, fontSize = 14.sp, color = C.Text, lineHeight = 19.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (secondary != null && onSecondary != null) {
                    TextButton(onClick = onSecondary) { Text(secondary, color = C.Muted) }
                }
                TextButton(onClick = onClick) { Text(action, color = C.AccentDark, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, hour: Int, minute: Int, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = C.Surface,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = C.Text, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(20.dp))
                TimePicker(state = state)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(tr("Zrušiť", "Cancel"), color = C.Muted) }
                    TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                        Text("OK", color = C.AccentDark, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Štítok budíka", "Alarm label")) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 40) text = it },
                singleLine = true,
                placeholder = { Text(tr("napr. Práca", "e.g. Work")) }
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }) { Text("OK", color = C.AccentDark) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Zrušiť", "Cancel"), color = C.Muted) } }
    )
}
