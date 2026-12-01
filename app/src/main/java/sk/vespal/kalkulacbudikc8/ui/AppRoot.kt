package sk.vespal.kalkulacbudikc8.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sk.vespal.kalkulacbudikc8.tr

enum class Tab { CALC, ALARM, CLOCK, STOPWATCH }

@Composable
fun AppRoot(requestedTab: Tab?, onTabConsumed: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.CALC) }
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            tab = requestedTab
            onTabConsumed()
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(C.Bg)
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            when (tab) {
                Tab.CALC -> CalcScreen()
                Tab.ALARM -> AlarmScreen()
                Tab.CLOCK -> ClockScreen()
                Tab.STOPWATCH -> StopwatchScreen()
            }
        }
        BottomNav(tab) { tab = it }
    }
}

@Composable
private fun BottomNav(current: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(C.Surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = C.Divider, thickness = 1.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .height(76.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(Icons.Rounded.Calculate, tr("Kalkulačka", "Calculator"), current == Tab.CALC) { onSelect(Tab.CALC) }
            NavItem(Icons.Rounded.Alarm, tr("Budík", "Alarm"), current == Tab.ALARM) { onSelect(Tab.ALARM) }
            NavItem(Icons.Rounded.Schedule, tr("Hodiny", "Clock"), current == Tab.CLOCK) { onSelect(Tab.CLOCK) }
            NavItem(Icons.Rounded.Timer, tr("Stopky", "Stopwatch"), current == Tab.STOPWATCH) { onSelect(Tab.STOPWATCH) }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = if (selected) C.AccentDark else C.Muted
    Column(
        Modifier
            .weight(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier
                .size(width = 60.dp, height = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) C.AccentSoft else C.Surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        }
        Text(
            label,
            color = color,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Nadpis obrazovky v štýle návrhu. */
@Composable
fun ScreenTitle(
    title: String,
    subtitle: (@Composable () -> Unit)? = null,
    startPadding: Dp = 20.dp,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                subtitle()
            }
        }
        if (trailing != null) trailing()
    }
}
