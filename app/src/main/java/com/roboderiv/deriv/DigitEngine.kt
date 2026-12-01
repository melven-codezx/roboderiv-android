package com.roboderiv.deriv

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Motor de estatísticas de dígitos — fórmula REAL do NexusDigitScanOverlay:
 *  - dígito = último dígito de quote.toFixed(2)
 *  - janela = ticks.slice(-max(periodo, 15))
 *  - frequências[d] = contagem/total × 100
 *  - hot = argmax (VERDE) · cold = argmin (VERMELHO) · FORÇA = max−min
 */
class DigitEngine(private val maxKeep: Int = 100) {

    private val digits = ArrayDeque<Int>()

    fun push(d: Int) {
        if (d in 0..9) {
            digits.addLast(d)
            while (digits.size > maxKeep) digits.removeFirst()
        }
    }

    fun pushAll(list: List<Int>) = list.forEach { push(it) }

    fun size(): Int = digits.size

    fun last(): Int = digits.lastOrNull() ?: -1

    fun tail(n: Int): List<Int> = digits.takeLast(max(n, 1))

    fun stats(window: Int): DigitStats {
        if (digits.isEmpty()) return DigitStats()
        val w = digits.takeLast(max(window, 15))
        val counts = IntArray(10)
        w.forEach { counts[it]++ }
        val total = w.size.toDouble()
        val pct = counts.map { (it / total * 100.0 * 10.0).roundToInt() / 10.0 }
        val maxP = pct.max()
        val minP = pct.min()
        val hot = pct.indexOf(maxP)
        val cold = pct.indexOf(minP)
        val ml = maxP - minP
        val forca = when {
            ml >= 18.0 -> "FORTE"
            ml >= 10.0 -> "MODERADA"
            else -> "FRACA"
        }
        val even = w.count { it % 2 == 0 }
        return DigitStats(
            n = w.size,
            pct = pct,
            hot = hot,
            cold = cold,
            ml = ml,
            forca = forca,
            oddPct = (w.size - even) / total * 100.0,
            evenPct = even / total * 100.0,
            last = w.last()
        )
    }

    /** %OVER1 e %UNDER6 para o catálogo (scanner.py digit_stats). */
    fun overUnder(sample: Int): Pair<Double, Double> {
        if (digits.isEmpty()) return 0.8 to 0.6
        val w = digits.takeLast(max(sample, 1))
        val over1 = w.count { it > 1 }.toDouble() / w.size
        val under6 = w.count { it < 6 }.toDouble() / w.size
        return over1 to under6
    }

    companion object {
        /** Último dígito de quote — igual a Number(Number(quote).toFixed(2)).slice(-1). */
        fun lastDigit(quote: String): Int {
            val v = quote.toDoubleOrNull() ?: return -1
            val s = String.format(java.util.Locale.US, "%.2f", v)
            return s.last().digitToIntOrNull() ?: -1
        }
    }
}
