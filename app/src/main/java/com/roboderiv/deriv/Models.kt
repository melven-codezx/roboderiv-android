package com.roboderiv.deriv

/** Eventos vindos da WebSocket da Deriv. */
sealed class DerivEvent {
    data class Authorized(
        val loginid: String,
        val balance: Double,
        val currency: String,
        val isVirtual: Boolean
    ) : DerivEvent()

    data class Balance(val balance: Double) : DerivEvent()
    data class Tick(val symbol: String, val quote: String, val digit: Int) : DerivEvent()
    data class History(val symbol: String, val digits: List<Int>) : DerivEvent()
    data class PayoutProbe(val symbol: String, val contract: String, val ratio: Double?) : DerivEvent()
    data class Status(val msg: String) : DerivEvent()
    data class Failed(val msg: String) : DerivEvent()
}

/** Estatísticas de dígitos de uma janela (fórmula real do NexusDigitScan). */
data class DigitStats(
    val n: Int = 0,
    val pct: List<Double> = List(10) { 0.0 },
    val hot: Int = 0,
    val cold: Int = 0,
    val ml: Double = 0.0,
    val forca: String = "FRACA",
    val oddPct: Double = 0.0,
    val evenPct: Double = 0.0,
    val last: Int = -1
)

/** Linha do CATÁLOGO INTELIGENTE (core/scanner.py). */
data class CatRow(
    val symbol: String,
    val motorRatio: Double,
    val escudoRatio: Double,
    val pOver1: Double,
    val pUnder6: Double,
    val score: Double,
    val ok: Boolean
)

/** Avaliação de par (matemática real do useMonitorMultiSimbolo). */
data class ParAval(
    val symbol: String,
    val pHat: Double,
    val pJusta: Double,
    val margem: Double,
    val ve: Double,
    val vAj: Double,
    val focado: Boolean,
    val eleito: Boolean
)

/** Linha da tabela TRADER. */
data class TradeRow(
    val tipo: String,
    val ponto: Int,
    val preco: Double,
    val resultado: String,
    val win: Boolean
)
