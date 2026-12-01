package sk.vespal.kalkulacbudikc8.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sk.vespal.kalkulacbudikc8.Calc
import sk.vespal.kalkulacbudikc8.CalcEngine
import sk.vespal.kalkulacbudikc8.Lang
import sk.vespal.kalkulacbudikc8.tr

private enum class KeyKind { NUM, OP, AC, BACK, EQ }

@Composable
fun CalcScreen() {
    val ctx = LocalContext.current
    val view = LocalView.current
    LaunchedEffect(Unit) { Calc.loadHistory(ctx) }

    var showHistory by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }

    fun press(action: () -> Unit) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        action()
    }

    Column(Modifier.fillMaxSize()) {
        // horná lišta: história · jazyk · menu
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { showHistory = true }) {
                Icon(Icons.Rounded.History, contentDescription = tr("História", "History"), tint = C.Muted)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { LangSwitch() }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = tr("Ďalšie možnosti", "More options"), tint = C.Muted)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(tr("História", "History")) }, onClick = { menu = false; showHistory = true })
                    DropdownMenuItem(text = { Text(tr("Vymazať históriu", "Clear history")) }, onClick = { menu = false; Calc.clearHistory(ctx) })
                    DropdownMenuItem(text = { Text(tr("O aplikácii", "About")) }, onClick = { menu = false; showAbout = true })
                }
            }
        }

        // displej
        Display(Modifier.weight(1f))

        // klávesnica
        val keys: List<List<Pair<String, KeyKind>>> = listOf(
            listOf("AC" to KeyKind.AC, "( )" to KeyKind.OP, "%" to KeyKind.OP, "÷" to KeyKind.OP),
            listOf("7" to KeyKind.NUM, "8" to KeyKind.NUM, "9" to KeyKind.NUM, "×" to KeyKind.OP),
            listOf("4" to KeyKind.NUM, "5" to KeyKind.NUM, "6" to KeyKind.NUM, "−" to KeyKind.OP),
            listOf("1" to KeyKind.NUM, "2" to KeyKind.NUM, "3" to KeyKind.NUM, "+" to KeyKind.OP),
            listOf("0" to KeyKind.NUM, "," to KeyKind.NUM, "⌫" to KeyKind.BACK, "=" to KeyKind.EQ),
        )
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
            // Výška klávesu podľa šírky, ale najviac 76 dp (ako v návrhu).
            val keyH = ((maxWidth - 36.dp) / 4).coerceAtMost(76.dp)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (label, kind) ->
                            val shown = if (label == "," && Lang.isEn) "." else label
                            Key(shown, kind, Modifier.weight(1f).height(keyH)) {
                                press {
                                    when (label) {
                                        "AC" -> Calc.clear()
                                        "( )" -> Calc.parens()
                                        "%" -> Calc.percent()
                                        "÷" -> Calc.op('÷')
                                        "×" -> Calc.op('×')
                                        "−" -> Calc.op('-')
                                        "+" -> Calc.op('+')
                                        "," -> Calc.dot()
                                        "⌫" -> Calc.backspace()
                                        "=" -> Calc.evaluateNow(ctx)
                                        else -> Calc.digit(label[0])
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistory) HistoryDialog(onDismiss = { showHistory = false })
    if (showAbout) {
        val version = remember {
            try {
                @Suppress("DEPRECATION")
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
            } catch (e: Exception) {
                ""
            }
        }
        AlertDialog(
            onDismissRequest = { showAbout = false },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK") } },
            title = { Text("KalkulačBudikC8") },
            text = {
                Text(
                    tr("Kalkulačka, budík, hodiny a stopky v jednej aplikácii.", "Calculator, alarm, clock and stopwatch in one app.") +
                        "\n\n" + tr("Verzia", "Version") + " " + (version ?: "") + "\n© VESPAL s. r. o."
                )
            }
        )
    }
}

@Composable
private fun Display(modifier: Modifier) {
    val expr = Calc.expr
    val main: String
    val secondary: String?
    if (Calc.justEvaluated) {
        main = CalcEngine.pretty(expr)
        secondary = CalcEngine.pretty(Calc.lastExpr)
    } else {
        main = if (expr.isEmpty()) "0" else CalcEngine.pretty(expr)
        secondary = null
    }
    val preview = Calc.preview()
    val len = main.length
    val size = when {
        len <= 8 -> 72.sp
        len <= 11 -> 56.sp
        len <= 15 -> 44.sp
        len <= 22 -> 34.sp
        else -> 28.sp
    }
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        if (secondary != null) {
            Text(
                secondary,
                fontSize = 26.sp,
                color = C.Muted2,
                textAlign = TextAlign.End,
                maxLines = 2,
                lineHeight = 32.sp
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            if (Calc.error) tr("Chyba", "Error") else main,
            fontSize = size,
            lineHeight = size * 1.1f,
            fontWeight = FontWeight.Medium,
            color = if (Calc.error) C.AccentDark else C.Text,
            textAlign = TextAlign.End,
            maxLines = 3
        )
        if (preview != null && !Calc.error) {
            Spacer(Modifier.height(6.dp))
            Text(
                "= " + CalcEngine.pretty(preview),
                fontSize = 26.sp,
                color = C.Muted2,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Key(label: String, kind: KeyKind, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val (bg, fg) = when (kind) {
        KeyKind.NUM -> C.Surface to C.Text
        KeyKind.OP -> C.OpBg to C.Indigo
        KeyKind.AC -> C.Accent to Color.White
        KeyKind.BACK -> C.BackKey to C.AccentDark
        KeyKind.EQ -> C.Indigo to Color.White
    }
    val elevation = when (kind) {
        KeyKind.AC -> 6.dp
        KeyKind.NUM -> 1.dp
        else -> 0.dp
    }
    Box(
        modifier
            .shadow(elevation, shape, ambientColor = if (kind == KeyKind.AC) C.Accent else Color.Black, spotColor = if (kind == KeyKind.AC) C.Accent else Color.Black)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (kind == KeyKind.BACK) {
            Icon(
                Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = tr("Zmazať posledný znak", "Delete last character"),
                tint = fg,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Text(
                label,
                color = fg,
                fontSize = when (kind) {
                    KeyKind.AC -> 26.sp
                    KeyKind.EQ -> 34.sp
                    KeyKind.OP -> if (label == "( )") 26.sp else 32.sp
                    else -> 32.sp
                },
                fontWeight = if (kind == KeyKind.AC) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun HistoryDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Zavrieť", "Close")) } },
        dismissButton = {
            if (Calc.history.isNotEmpty()) {
                TextButton(onClick = { Calc.clearHistory(ctx) }) { Text(tr("Vymazať", "Clear")) }
            }
        },
        title = { Text(tr("História", "History")) },
        text = {
            if (Calc.history.isEmpty()) {
                Text(tr("Zatiaľ žiadne výpočty.", "No calculations yet."), color = C.Muted)
            } else {
                Column(
                    Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Calc.history.forEach { item ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Calc.loadFromHistory(item)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(CalcEngine.pretty(item.expr), color = C.Muted2, fontSize = 15.sp, textAlign = TextAlign.End)
                            Text("= " + CalcEngine.pretty(item.result), color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        }
                        HorizontalDivider(color = C.Divider)
                    }
                }
            }
        }
    )
}
