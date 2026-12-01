package sk.vespal.kalkulacbudikc8.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sk.vespal.kalkulacbudikc8.Stopwatch
import sk.vespal.kalkulacbudikc8.tr

@Composable
fun StopwatchScreen() {
    val ctx = LocalContext.current
    val view = LocalView.current
    LaunchedEffect(Unit) { Stopwatch.load(ctx) }

    var t by remember { mutableLongStateOf(Stopwatch.elapsed()) }
    val running = Stopwatch.running
    LaunchedEffect(running, Stopwatch.accumulated, Stopwatch.laps.size) {
        t = Stopwatch.elapsed()
        while (Stopwatch.running) {
            withFrameMillis { t = Stopwatch.elapsed() }
        }
    }

    val laps = Stopwatch.laps
    val lastLapTotal = laps.lastOrNull() ?: 0L
    val currentLap = t - lastLapTotal
    val full = Stopwatch.format(t)
    val main = full.dropLast(3)
    val centis = full.takeLast(3)

    // trvanie jednotlivých kôl
    val durations = laps.mapIndexed { i, total -> total - (if (i == 0) 0L else laps[i - 1]) }
    val best = if (durations.size >= 2) durations.minOrNull() else null
    val worst = if (durations.size >= 2) durations.maxOrNull() else null

    fun haptic() = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(title = tr("Stopky", "Stopwatch"))

        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(248.dp), contentAlignment = Alignment.Center) {
                val progress = (t % 60_000L) / 60_000f
                Canvas(Modifier.size(248.dp)) {
                    val stroke = 10.dp.toPx()
                    val inset = stroke / 2 + 2.dp.toPx()
                    drawCircle(C.Surface, size.minDimension / 2 - 2.dp.toPx())
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    drawArc(C.KeyGray, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    if (t > 0) {
                        drawArc(
                            C.Accent, -90f, 360f * progress, false, Offset(inset, inset), arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(main, fontSize = if (main.length > 5) 44.sp else 54.sp, fontWeight = FontWeight.Medium, color = C.Text)
                        Text(
                            centis,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Medium,
                            color = C.AccentDark,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    if (laps.isNotEmpty()) {
                        Text(
                            tr("Kolo", "Lap") + " ${laps.size + 1} · " + Stopwatch.format(currentLap),
                            fontSize = 14.sp,
                            color = C.Muted2
                        )
                    }
                }
            }
        }

        // ovládanie
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundButton(
                label = tr("Kolo", "Lap"),
                bg = C.OpBg,
                fg = C.Indigo,
                enabled = running,
                onClick = { haptic(); Stopwatch.lap(ctx) }
            )
            Spacer(Modifier.width(20.dp))
            val shape = RoundedCornerShape(38.dp)
            Box(
                Modifier
                    .size(width = 120.dp, height = 76.dp)
                    .shadow(8.dp, shape, ambientColor = C.Accent, spotColor = C.Accent)
                    .clip(shape)
                    .background(C.Accent)
                    .clickable {
                        haptic()
                        if (Stopwatch.running) Stopwatch.pause(ctx) else Stopwatch.start(ctx)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (running) tr("Pozastaviť", "Pause") else tr("Spustiť", "Start"),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.width(20.dp))
            RoundButton(
                label = tr("Reset", "Reset"),
                bg = C.KeyGray,
                fg = C.Muted,
                enabled = !running && t > 0,
                onClick = { haptic(); Stopwatch.reset(ctx) }
            )
        }

        // kolá
        if (laps.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 32.dp, top = 12.dp, bottom = 6.dp)
            ) {
                Text(tr("KOLO", "LAP"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Muted2, letterSpacing = 0.8.sp, modifier = Modifier.width(60.dp))
                Text(tr("ČAS KOLA", "LAP TIME"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Muted2, letterSpacing = 0.8.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                Text(tr("CELKOVO", "TOTAL"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Muted2, letterSpacing = 0.8.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(laps.indices.reversed().toList(), key = { it }) { i ->
                val d = durations[i]
                val (color, mark) = when (d) {
                    best -> C.Green to " ↓"
                    worst -> C.AccentDark to " ↑"
                    else -> C.Text to ""
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(C.Surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((i + 1).toString().padStart(2, '0'), fontSize = 17.sp, color = C.Muted2, modifier = Modifier.width(60.dp))
                    Text(
                        Stopwatch.format(d) + mark,
                        fontSize = 17.sp,
                        color = color,
                        fontWeight = if (mark.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Text(Stopwatch.format(laps[i]), fontSize = 17.sp, color = C.Muted2, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RoundButton(label: String, bg: Color, fg: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(76.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(38.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
