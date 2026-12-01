package sk.vespal.kalkulacbudikc8.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import sk.vespal.kalkulacbudikc8.Cities
import sk.vespal.kalkulacbudikc8.Lang
import sk.vespal.kalkulacbudikc8.tr
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockScreen() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Cities.load(ctx) }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000 - now % 1000)
        }
    }
    var addDialog by remember { mutableStateOf(false) }
    var removeZone by remember { mutableStateOf<String?>(null) }

    val local = TimeZone.getDefault()
    val localName = Cities.byZone(local.id)?.name ?: local.id.substringAfterLast('/').replace('_', ' ')
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    val s = cal.get(Calendar.SECOND)
    val date = SimpleDateFormat(if (Lang.isEn) "EEEE, MMMM d" else "EEEE d. MMMM", Lang.locale).format(Date(now))

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { ScreenTitle(title = tr("Hodiny", "Clock"), startPadding = 4.dp) }
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnalogClock(h, m, s, Modifier.size(224.dp))
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$h:${m.toString().padStart(2, '0')}", fontSize = 52.sp, fontWeight = FontWeight.Medium, color = C.Text)
                        Text(
                            ":" + s.toString().padStart(2, '0'),
                            fontSize = 26.sp,
                            color = C.Disabled,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                    Text("$date · $localName", fontSize = 15.sp, color = C.Muted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                }
            }
            item {
                Text(
                    tr("SVETOVÝ ČAS", "WORLD CLOCK"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = C.Muted2,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            if (Cities.selected.isEmpty()) {
                item {
                    Text(
                        tr("Pridaj mesto tlačidlom so zemeguľou.", "Add a city with the globe button."),
                        fontSize = 14.sp,
                        color = C.Muted,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
            }
            items(Cities.selected.toList(), key = { it }) { zone ->
                val tz = TimeZone.getTimeZone(zone)
                val name = Cities.byZone(zone)?.name ?: zone.substringAfterLast('/').replace('_', ' ')
                val fmt = SimpleDateFormat("H:mm", Lang.locale).apply { timeZone = tz }
                val diffMin = (tz.getOffset(now) - local.getOffset(now)) / 60_000
                val dayDiff = dayDifference(now, tz, local)
                val dayText = when {
                    dayDiff > 0 -> tr("Zajtra", "Tomorrow")
                    dayDiff < 0 -> tr("Včera", "Yesterday")
                    else -> tr("Dnes", "Today")
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(C.Surface)
                        .combinedClickable(onClick = {}, onLongClick = { removeZone = zone })
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                        Text("$dayText · ${offsetText(diffMin)}", fontSize = 13.sp, color = C.Muted2)
                    }
                    Text(fmt.format(Date(now)), fontSize = 30.sp, fontWeight = FontWeight.Medium, color = C.Text)
                }
            }
            if (Cities.selected.isNotEmpty()) {
                item {
                    Text(
                        tr("Mesto odstrániš podržaním prsta.", "Long-press a city to remove it."),
                        fontSize = 12.sp,
                        color = C.Disabled,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .size(64.dp)
                .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = C.Indigo, spotColor = C.Indigo)
                .clip(RoundedCornerShape(22.dp))
                .background(C.Indigo)
                .clickable { addDialog = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Public, contentDescription = tr("Pridať mesto", "Add city"), tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }

    if (addDialog) AddCityDialog(onDismiss = { addDialog = false })
    removeZone?.let { zone ->
        val name = Cities.byZone(zone)?.name ?: zone
        AlertDialog(
            onDismissRequest = { removeZone = null },
            title = { Text(tr("Odstrániť mesto?", "Remove city?")) },
            text = { Text(name) },
            confirmButton = {
                TextButton(onClick = {
                    Cities.remove(ctx, zone)
                    removeZone = null
                }) { Text(tr("Odstrániť", "Remove"), color = C.AccentDark) }
            },
            dismissButton = { TextButton(onClick = { removeZone = null }) { Text(tr("Zrušiť", "Cancel"), color = C.Muted) } }
        )
    }
}

private fun dayDifference(now: Long, tz: TimeZone, local: TimeZone): Int {
    val a = Calendar.getInstance(tz).apply { timeInMillis = now }
    val b = Calendar.getInstance(local).apply { timeInMillis = now }
    val da = a.get(Calendar.YEAR) * 400 + a.get(Calendar.DAY_OF_YEAR)
    val db = b.get(Calendar.YEAR) * 400 + b.get(Calendar.DAY_OF_YEAR)
    return da.compareTo(db)
}

private fun offsetText(diffMin: Int): String {
    if (diffMin == 0) return tr("rovnaký čas", "same time")
    val sign = if (diffMin > 0) "+" else "−"
    val h = abs(diffMin) / 60
    val m = abs(diffMin) % 60
    return if (m == 0) "$sign$h h" else "$sign$h h $m min"
}

@Composable
fun AnalogClock(h: Int, m: Int, s: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(C.Surface, r, c)
        drawCircle(C.KeyGray, r - 1.dp.toPx(), c, style = Stroke(2.dp.toPx()))
        for (i in 0 until 60) {
            val big = i % 15 == 0
            val mid = i % 5 == 0
            val outer = r - 8.dp.toPx()
            val len = when {
                big -> 14.dp.toPx()
                mid -> 10.dp.toPx()
                else -> 4.dp.toPx()
            }
            val color = when {
                big -> C.Text
                mid -> Color(0xFFB5B3AE)
                else -> Color(0xFFDAD7D2)
            }
            val w = when {
                big -> 3.5.dp.toPx()
                mid -> 2.5.dp.toPx()
                else -> 1.5.dp.toPx()
            }
            val a = Math.toRadians(i * 6.0)
            drawLine(
                color,
                Offset(c.x + (outer * sin(a)).toFloat(), c.y - (outer * cos(a)).toFloat()),
                Offset(c.x + ((outer - len) * sin(a)).toFloat(), c.y - ((outer - len) * cos(a)).toFloat()),
                strokeWidth = w,
                cap = StrokeCap.Round
            )
        }
        val hourAngle = ((h % 12) + m / 60.0 + s / 3600.0) * 30.0
        val minAngle = (m + s / 60.0) * 6.0
        val secAngle = s * 6.0
        hand(c, hourAngle, r * 0.48f, 0f, 9.dp.toPx(), C.Indigo)
        hand(c, minAngle, r * 0.72f, 0f, 5.5.dp.toPx(), C.IndigoLight)
        hand(c, secAngle, r * 0.80f, r * 0.16f, 2.5.dp.toPx(), C.Accent)
        drawCircle(C.Accent, 7.dp.toPx(), c)
        drawCircle(Color.White, 2.5.dp.toPx(), c)
    }
}

private fun DrawScope.hand(c: Offset, angleDeg: Double, length: Float, tail: Float, width: Float, color: Color) {
    val a = Math.toRadians(angleDeg)
    val dx = sin(a).toFloat()
    val dy = -cos(a).toFloat()
    drawLine(
        color,
        Offset(c.x - dx * tail, c.y - dy * tail),
        Offset(c.x + dx * length, c.y + dy * length),
        strokeWidth = width,
        cap = StrokeCap.Round
    )
}

@Composable
private fun AddCityDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val list = Cities.all
        .filter { it.zone !in Cities.selected }
        .filter { query.isBlank() || it.sk.contains(query, ignoreCase = true) || it.en.contains(query, ignoreCase = true) }
        .sortedBy { it.name }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Pridať mesto", "Add city")) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(tr("Hľadať mesto", "Search city")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    list.forEach { city ->
                        val tz = TimeZone.getTimeZone(city.zone)
                        val fmt = SimpleDateFormat("H:mm", Lang.locale).apply { timeZone = tz }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Cities.add(ctx, city.zone)
                                    onDismiss()
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(city.name, fontSize = 16.sp, color = C.Text, modifier = Modifier.weight(1f))
                            Text(fmt.format(Date()), fontSize = 15.sp, color = C.Muted)
                        }
                        HorizontalDivider(color = C.Divider)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Zavrieť", "Close"), color = C.Muted) } }
    )
}
