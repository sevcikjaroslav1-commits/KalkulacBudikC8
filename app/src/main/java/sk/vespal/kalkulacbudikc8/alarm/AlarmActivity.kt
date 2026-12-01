package sk.vespal.kalkulacbudikc8.alarm

import android.graphics.Color as AColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import sk.vespal.kalkulacbudikc8.Lang
import sk.vespal.kalkulacbudikc8.tr
import sk.vespal.kalkulacbudikc8.ui.C
import sk.vespal.kalkulacbudikc8.ui.KbTheme
import java.text.SimpleDateFormat
import java.util.Date

/** Celoobrazovkové okno zvoniaceho budíka – zobrazí sa aj na zamknutom telefóne. */
class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        Lang.init(this)
        AlarmStore.load(this)

        setContent {
            KbTheme {
                val id = AlarmService.ringingId
                LaunchedEffect(id) { if (id == null) finish() }
                BackHandler { /* budík treba vypnúť alebo odložiť */ }
                RingingScreen(
                    label = AlarmService.ringingLabel,
                    snoozeMin = AlarmService.ringingSnooze,
                    onDismiss = {
                        AlarmService.dismiss(this)
                        finish()
                    },
                    onSnooze = {
                        AlarmService.snooze(this)
                        finish()
                    }
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun RingingScreen(label: String, snoozeMin: Int, onDismiss: () -> Unit, onSnooze: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000 - now % 1000)
        }
    }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val s by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "scale"
    )
    val time = SimpleDateFormat("H:mm", Lang.locale).format(Date(now))
    val date = SimpleDateFormat(if (Lang.isEn) "EEEE, MMMM d" else "EEEE d. MMMM", Lang.locale).format(Date(now))

    Column(
        Modifier
            .fillMaxSize()
            .background(C.Indigo)
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(120.dp)
                .scale(s)
                .clip(CircleShape)
                .background(C.Accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(32.dp))
        Text(time, color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.Medium)
        Text(date, color = Color(0xFFC9CBEA), fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            label.ifBlank { tr("Budík", "Alarm") },
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1.3f))
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .border(2.dp, Color(0x66FFFFFF), RoundedCornerShape(32.dp))
                .clickable(onClick = onSnooze),
            contentAlignment = Alignment.Center
        ) {
            Text(tr("Odložiť", "Snooze") + " · $snoozeMin min", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(C.Accent)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Text(tr("Vypnúť", "Dismiss"), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
    }
}
