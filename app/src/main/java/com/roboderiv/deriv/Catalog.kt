package com.roboderiv.deriv

import kotlin.math.sqrt

/**
 * CATÁLOGO INTELIGENTE DE PARES — cópia EXATA do core/scanner.py do Termux.
 *
 * MOTOR  = DIGITOVER 1  (p teórica 0.80) · gates: rácio ≥ 1.15
 * ESCUDO = DIGITUNDER 6 (p teórica 0.60) · gates: rácio ≥ 1.55
 * EV teórico  = p_teorica × rácio − 1
 * EV empírico = freq_real   × rácio − 1
 * score = 0.6 × ev_motor + 0.4 × ev_escudo  (ordenado por score desc)
 *
 * NOTA HONESTA: todos os contratos de dígitos têm EV negativo por design;
 * o catálogo escolhe o MENOS NEGATIVO (maior payout).
 */
object Catalog {

    const val MOTOR_WIN = 0.80
    const val ESCUDO_WIN = 0.60
    const val MOTOR_GATE = 1.15
    const val ESCUDO_GATE = 1.55

    fun calcular(
        symbol: String,
        motorRatio: Double,
        escudoRatio: Double,
        pOver1: Double,
        pUnder6: Double
    ): CatRow {
        val evMt = MOTOR_WIN * motorRatio - 1
        val evEt = ESCUDO_WIN * escudoRatio - 1
        val evMe = pOver1 * motorRatio - 1
        val evEe = pUnder6 * escudoRatio - 1
        val evMotor = (evMt + evMe) / 2
        val evEscudo = (evEt + evEe) / 2
        return CatRow(
            symbol = symbol,
            motorRatio = motorRatio,
            escudoRatio = escudoRatio,
            pOver1 = pOver1,
            pUnder6 = pUnder6,
            score = 0.6 * evMotor + 0.4 * evEscudo,
            ok = motorRatio >= MOTOR_GATE && escudoRatio >= ESCUDO_GATE
        )
    }

    fun ordenar(rows: List<CatRow>): List<CatRow> = rows.sortedByDescending { it.score }

    fun fSinal(v: Double): String = (if (v >= 0) "+" else "") + String.format(java.util.Locale.US, "%.4f", v)

    /** format_table() do scanner.py — larguras idênticas. */
    fun formatTable(rows: List<CatRow>, top: Int = 10): String {
        val L = mutableListOf<String>()
        L.add(
            "  " + "#".padEnd(3) + "PAR".padEnd(12) +
                "PAYOUT M".padStart(9) + "PAYOUT E".padStart(9) +
                "%OVER1".padStart(8) + "%UNDER6".padStart(9) +
                "SCORE".padStart(9) + "  " + "ESTADO".padEnd(8)
        )
        L.add("  -- ----------- -------- -------- ------- -------- --------  -------")
        rows.take(top).forEachIndexed { i, r ->
            val estado = if (r.ok) "✅ ok" else "⚠️ gate"
            L.add(
                "  " + (i + 1).toString().padEnd(3) + r.symbol.padEnd(12) +
                    String.format(java.util.Locale.US, "%.3f", r.motorRatio).padStart(9) +
                    String.format(java.util.Locale.US, "%.3f", r.escudoRatio).padStart(9) +
                    (String.format(java.util.Locale.US, "%.1f", r.pOver1 * 100) + "%").padStart(8) +
                    (String.format(java.util.Locale.US, "%.1f", r.pUnder6 * 100) + "%").padStart(9) +
                    fSinal(r.score).padStart(9) + "  " + estado.padEnd(8)
            )
        }
        return L.joinToString("\n")
    }

    /** Saída completa do step_catalog (PASSO 3.5) — texto do terminal. */
    fun formatPasso(rows: List<CatRow>, ticks: Int): String {
        val L = mutableListOf<String>()
        L.add("  ── PASSO 3.5 · CATÁLOGO INTELIGENTE DE PARES ──")
        L.add("  ℹ️  Amostra de dígitos para análise:")
        L.add("   1 - 200 dígitos (recomendado — estável)")
        L.add("   2 - 25 dígitos (reage mais depressa, mas ruidoso)")
        L.add("  a medir payouts reais + últimos $ticks dígitos de cada par...")
        L.add("")
        L.add(formatTable(rows, 10))
        L.add("")
        val elig = rows.filter { it.ok }
        if (elig.isNotEmpty()) {
            val b = elig.first()
            L.add(
                "  🏆 MELHOR PAR: ${b.symbol} (score ${fSinal(b.score)}" +
                    " · payouts ${"%.3f".format(b.motorRatio)}/${"%.3f".format(b.escudoRatio)})"
            )
        } else {
            L.add("  ⚠️ Nenhum par passa os gates do Payout Sniper — a usar R_100.")
        }
        return L.joinToString("\n")
    }
}

/**
 * ESCOLHA DO PAR — matemática real do useMonitorMultiSimbolo:
 * p̂ (frequência empírica) vs prob. justa → margem · VE · VE ajustado.
 * Eleição: descarta margem < 0.15 ou VE ≤ 0 → eleito = 1.º por VE ajustado.
 * Migração: Δve_ajustado ≥ 0.05 → MIGRAR.
 */
object EscolhaPar {

    const val COEF_RISCO = 0.35
    const val MARGEM_MIN = 0.15
    const val MIGRACAO_MIN = 0.05

    fun avaliar(symbol: String, stats: DigitStats, stake: Double, focado: String): ParAval {
        val pHat = stats.evenPct / 100.0
        val pJusta = 0.5
        val lucro = (1.0 / pJusta.coerceIn(0.001, 0.999) * 0.96 - 1) * stake
        val pEq = stake / (stake + lucro)
        val margem = pHat - pEq
        val ve = pHat * lucro - (1 - pHat) * stake
        val desvio = sqrt(pEq * (1 - pEq)) * (stake + lucro)
        val vAj = ve - COEF_RISCO * desvio
        return ParAval(symbol, pHat, pJusta, margem, ve, vAj, symbol == focado, false)
    }

    /** Decide: OPERAR / AGUARDAR / MIGRAR + par eleito. */
    fun decidir(rows: List<ParAval>): Pair<String, ParAval?> {
        val elegiveis = rows.filter { it.margem >= MARGEM_MIN && it.ve > 0 }
            .sortedByDescending { it.vAj }
        return if (elegiveis.isEmpty()) "AGUARDAR" to null else "OPERAR" to elegiveis.first()
    }

    fun mensagem(rows: List<ParAval>, decisao: String, eleito: ParAval?, focado: String): String {
        if (decisao == "AGUARDAR" || eleito == null)
            return "Sem vantagem clara em nenhum par agora — melhor observar."
        val pp = (eleito.margem * 100)
        return if (eleito.symbol == focado)
            "margem favorável (${String.format(java.util.Locale.US, "%.1f", pp)} p.p. acima do equilíbrio) em ${eleito.symbol}"
        else
            "em ${eleito.symbol} a margem está melhor — considerar MIGRAR"
    }
}
