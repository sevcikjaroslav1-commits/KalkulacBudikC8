package sk.vespal.kalkulacbudikc8

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Výpočet výrazu. Vnútorný zápis: číslice, '.', + - × ÷ % ( ).
 * Percentá fungujú ako na telefónnej kalkulačke: 200 + 10% = 220, 50 × 10% = 5.
 */
object CalcEngine {
    private val MC = MathContext(34, RoundingMode.HALF_EVEN)
    private val HUNDRED = BigDecimal(100)

    fun evaluate(expr: String): BigDecimal? {
        if (expr.isBlank()) return null
        return try {
            Parser(expr).parse()
        } catch (e: Exception) {
            null
        }
    }

    private class Parser(val s: String) {
        var i = 0

        fun parse(): BigDecimal {
            val v = expr()
            if (i != s.length) throw IllegalStateException("zvyšok výrazu")
            return v
        }

        fun expr(): BigDecimal {
            var v = term().first
            while (i < s.length && (s[i] == '+' || s[i] == '-')) {
                val op = s[i++]
                val t = term()
                val r = if (t.second) v.multiply(t.first, MC) else t.first
                v = if (op == '+') v.add(r, MC) else v.subtract(r, MC)
            }
            return v
        }

        /** Vracia hodnotu a príznak, či je to „holé“ percento (napr. 15%). */
        fun term(): Pair<BigDecimal, Boolean> {
            val f = factor()
            var v = f.first
            var pct = f.second
            while (i < s.length && (s[i] == '×' || s[i] == '÷')) {
                val op = s[i++]
                val r = factor().first
                v = if (op == '×') {
                    v.multiply(r, MC)
                } else {
                    if (r.signum() == 0) throw ArithmeticException("delenie nulou")
                    v.divide(r, MC)
                }
                pct = false
            }
            return v to pct
        }

        fun factor(): Pair<BigDecimal, Boolean> {
            if (i < s.length && s[i] == '-') {
                i++
                val f = factor()
                return f.first.negate() to f.second
            }
            var v: BigDecimal
            if (i < s.length && s[i] == '(') {
                i++
                v = expr()
                if (i < s.length && s[i] == ')') i++ // chýbajúce zátvorky na konci sa doplnia
            } else {
                val st = i
                while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                if (st == i) throw IllegalStateException("chýba číslo")
                v = BigDecimal(s.substring(st, i))
            }
            var pct = false
            while (i < s.length && s[i] == '%') {
                i++
                v = v.divide(HUNDRED, MC)
                pct = true
            }
            return v to pct
        }
    }

    private val MAX = BigDecimal("1e30")

    /** Výsledok na zobrazenie (vnútorný zápis s bodkou, bez zbytočných núl). Príliš veľké číslo = null. */
    fun toInternal(v: BigDecimal): String? {
        val r = v.round(MathContext(15, RoundingMode.HALF_EVEN)).stripTrailingZeros()
        if (r.signum() == 0) return "0"
        if (r.abs() >= MAX) return null
        val plain = r.setScale(minOf(r.scale(), 12).coerceAtLeast(0), RoundingMode.HALF_EVEN).stripTrailingZeros()
        return if (plain.signum() == 0) "0" else plain.toPlainString()
    }

    fun isOperator(c: Char) = c == '+' || c == '-' || c == '×' || c == '÷'

    /** Zápis pre človeka: medzery medzi tisíckami, desatinná čiarka (SK) alebo bodka (EN). */
    fun pretty(expr: String, en: Boolean = Lang.isEn): String {
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isDigit() || c == '.') {
                val st = i
                while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                sb.append(groupNumber(expr.substring(st, i), en))
                continue
            }
            when (c) {
                '-' -> {
                    val prev = expr.getOrNull(i - 1)
                    val unary = prev == null || prev == '(' || isOperator(prev)
                    sb.append(if (unary) "−" else " − ")
                }
                '+' -> sb.append(" + ")
                '×' -> sb.append(" × ")
                '÷' -> sb.append(" ÷ ")
                else -> sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    private fun groupNumber(n: String, en: Boolean): String {
        val dot = n.indexOf('.')
        val intPart = if (dot >= 0) n.substring(0, dot) else n
        val frac = if (dot >= 0) n.substring(dot + 1) else null
        val sep = if (en) ',' else ' '
        val grouped = StringBuilder()
        for ((k, ch) in intPart.withIndex()) {
            if (k > 0 && (intPart.length - k) % 3 == 0) grouped.append(sep)
            grouped.append(ch)
        }
        if (frac != null) {
            grouped.append(if (en) '.' else ',')
            grouped.append(frac)
        }
        return grouped.toString()
    }
}

data class HistoryItem(val expr: String, val result: String)

/** Stav kalkulačky a ovládanie klávesmi. */
object Calc {
    var expr by mutableStateOf("")
        private set
    var lastExpr by mutableStateOf("")
        private set
    var justEvaluated by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set
    val history = mutableStateListOf<HistoryItem>()
    private var historyLoaded = false

    private fun lastChar() = expr.lastOrNull()

    /** Číslo, ktoré sa práve píše (posledné číslice a bodka). */
    private fun currentNumber(): String = expr.takeLastWhile { it.isDigit() || it == '.' }

    private fun startFresh() {
        if (justEvaluated) {
            justEvaluated = false
        }
        error = false
    }

    fun digit(d: Char) {
        if (justEvaluated || error) {
            expr = ""
            justEvaluated = false
            error = false
        }
        val last = lastChar()
        if (last == ')' || last == '%') expr += '×'
        val cur = currentNumber()
        if (cur == "0") expr = expr.dropLast(1)
        if (cur.length >= 15 && !cur.contains('.')) return
        expr += d
    }

    fun dot() {
        if (justEvaluated || error) {
            expr = ""
            justEvaluated = false
            error = false
        }
        val last = lastChar()
        if (last == ')' || last == '%') expr += '×'
        val cur = currentNumber()
        if (cur.contains('.')) return
        expr += if (cur.isEmpty()) "0." else "."
    }

    fun op(op: Char) {
        startFresh()
        val last = lastChar()
        when {
            expr.isEmpty() -> if (op == '-') expr = "-"
            last == '(' -> if (op == '-') expr += '-'
            last != null && CalcEngine.isOperator(last) -> {
                if (op == '-' && (last == '×' || last == '÷')) {
                    expr += '-'
                } else {
                    var e = expr
                    while (e.isNotEmpty() && CalcEngine.isOperator(e.last())) e = e.dropLast(1)
                    if (e.isEmpty() || e.last() == '(') {
                        if (op == '-') expr = "$e-"
                    } else {
                        expr = e + op
                    }
                }
            }
            last == '.' -> expr = expr.dropLast(1) + op
            else -> expr += op
        }
    }

    fun percent() {
        startFresh()
        val last = lastChar() ?: return
        if (last.isDigit() || last == ')' || last == '.') {
            if (last == '.') expr = expr.dropLast(1)
            expr += '%'
        }
    }

    fun parens() {
        startFresh()
        val open = expr.count { it == '(' } - expr.count { it == ')' }
        val last = lastChar()
        expr += when {
            last == null || last == '(' || CalcEngine.isOperator(last) -> "("
            open > 0 && (last.isDigit() || last == ')' || last == '%' || last == '.') -> ")"
            else -> "×("
        }
    }

    fun backspace() {
        if (error) {
            error = false
            return
        }
        justEvaluated = false
        if (expr.isNotEmpty()) expr = expr.dropLast(1)
    }

    fun clear() {
        expr = ""
        lastExpr = ""
        justEvaluated = false
        error = false
    }

    /** Priebežný výsledok počas písania (len ak výraz obsahuje operáciu). */
    fun preview(): String? {
        if (justEvaluated || expr.isEmpty()) return null
        val hasOp = expr.drop(1).any { CalcEngine.isOperator(it) || it == '%' } || expr.contains('(')
        if (!hasOp) return null
        val e = expr.trimEnd { CalcEngine.isOperator(it) || it == '(' }
        val v = CalcEngine.evaluate(e) ?: return null
        return CalcEngine.toInternal(v)
    }

    fun evaluateNow(ctx: Context) {
        if (justEvaluated || expr.isEmpty()) return
        val e = expr.trimEnd { CalcEngine.isOperator(it) || it == '(' }
        val v = CalcEngine.evaluate(e)
        val res = v?.let { CalcEngine.toInternal(it) }
        if (res == null) {
            error = true
            return
        }
        // Doplniť chýbajúce zátvorky, aby história ukazovala celý výraz.
        val open = e.count { it == '(' } - e.count { it == ')' }
        val full = e + ")".repeat(open.coerceAtLeast(0))
        lastExpr = full
        addHistory(ctx, HistoryItem(full, res))
        expr = res
        justEvaluated = true
    }

    fun loadFromHistory(item: HistoryItem) {
        expr = item.result
        lastExpr = item.expr
        justEvaluated = true
        error = false
    }

    fun loadHistory(ctx: Context) {
        if (historyLoaded) return
        historyLoaded = true
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("calc_history", null) ?: return
        try {
            val arr = JSONArray(raw)
            for (k in 0 until arr.length()) {
                val o = arr.getJSONObject(k)
                history.add(HistoryItem(o.getString("e"), o.getString("r")))
            }
        } catch (_: Exception) {
        }
    }

    private fun addHistory(ctx: Context, item: HistoryItem) {
        history.add(0, item)
        while (history.size > 50) history.removeAt(history.lastIndex)
        saveHistory(ctx)
    }

    fun clearHistory(ctx: Context) {
        history.clear()
        saveHistory(ctx)
    }

    private fun saveHistory(ctx: Context) {
        val arr = JSONArray()
        history.forEach { arr.put(JSONObject().put("e", it.expr).put("r", it.result)) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("calc_history", arr.toString()).apply()
    }
}
