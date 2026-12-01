package com.roboderiv.trade

import com.roboderiv.deriv.DigitEngine

/**
 * Trader SIMULADO (badge MODO SIMULAÇÃO) — ciclo igual ao real:
 * ANALYZING → OPEN CONTRACT (1 tick) → CLOSED CONTRACT.
 * MARTI-ESCUDO: gale ×1.25 APENAS após perda, máximo 4 gales; win repõe a base.
 * Liquidação usa o PRÓXIMO dígito real do feed (honesto — não inventa resultado).
 */
class SimTrader {

    enum class Step(val label: String) {
        ANALYZING("ANALYZING"),
        OPEN("OPEN CONTRACT"),
        CLOSED("CLOSED CONTRACT")
    }

    data class Contract(val tipo: String, val barrier: Int, val pred: (Int) -> Boolean)

    companion object {
        const val ENTRADA_BASE = 0.40
        const val GALES_MAX = 4
        const val FATOR_GALE = 1.25

        val CONTRATOS = mapOf(
            "Prime Sniper" to Contract("OVER 1", 1) { d -> d > 1 },
            "Monarca" to Contract("DIFFERS 5", 5) { d -> d != 5 },
            "Megatron" to Contract("UNDER 8", 8) { d -> d < 8 },
            "Maestro" to Contract("OVER 1", 1) { d -> d > 1 },
            "Kumbo Flash" to Contract("DIFFERS 5", 5) { d -> d != 5 },
            "Cyberbot" to Contract("UNDER 8", 8) { d -> d < 8 },
            "Coringa Cash" to Contract("DIFFERS 5", 5) { d -> d != 5 },
            "Alfa Curious" to Contract("OVER 1", 1) { d -> d > 1 },
            "Ultron Golden" to Contract("UNDER 8", 8) { d -> d < 8 }
        )
    }

    var step: Step = Step.ANALYZING
        private set
    var gales: Int = 0
        private set
    var stake: Double = ENTRADA_BASE
        private set
    var wins: Int = 0
        private set
    var losses: Int = 0
        private set
    var lucro: Double = 0.0
        private set

    fun contrato(robo: String): Contract = CONTRATOS[robo] ?: CONTRATOS.values.first()

    fun avancarStep(): Step {
        step = when (step) {
            Step.ANALYZING -> Step.OPEN
            Step.OPEN -> Step.CLOSED
            Step.CLOSED -> Step.ANALYZING
        }
        return step
    }

    fun definirStep(s: Step) {
        step = s
    }

    /** Liquida o contrato com o dígito recebido; aplica MARTI-ESCUDO. */
    fun liquidar(robo: String, digito: Int): Pair<Boolean, Double> {
        val c = contrato(robo)
        val win = if (digito in 0..9) c.pred(digito) else false
        val resultado = if (win) stake * 0.92 else -stake
        if (win) {
            wins++
            lucro += resultado
            gales = 0
            stake = ENTRADA_BASE
        } else {
            losses++
            lucro += resultado
            if (gales < GALES_MAX) {
                gales++
                stake = Math.round(stake * FATOR_GALE * 100.0) / 100.0
            } else {
                gales = 0
                stake = ENTRADA_BASE
            }
        }
        return win to resultado
    }

    fun reset() {
        step = Step.ANALYZING
        gales = 0
        stake = ENTRADA_BASE
        wins = 0
        losses = 0
        lucro = 0.0
    }
}

/** Utilitário de dígito para o trader (reaproveita a fórmula real). */
fun digitoDe(quote: String): Int = DigitEngine.lastDigit(quote)
