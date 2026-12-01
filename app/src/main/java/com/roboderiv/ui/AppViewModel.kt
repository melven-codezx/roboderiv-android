package com.roboderiv.ui

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.roboderiv.deriv.Catalog
import com.roboderiv.deriv.DerivClient
import com.roboderiv.deriv.DerivEvent
import com.roboderiv.deriv.DigitEngine
import com.roboderiv.deriv.EscolhaPar
import com.roboderiv.deriv.ParAval
import com.roboderiv.deriv.TradeRow
import com.roboderiv.trade.SimTrader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class UiState(
    val phase: String = "LOGIN", // LOGIN | CONNECTING | DASH
    val erro: String = "",
    val status: String = "sem ligação · modo simulação",
    val connected: Boolean = false,
    val loginid: String = "DOT92540018",
    val isVirtual: Boolean = true,
    val balance: Double = 99.11,
    val currency: String = "USD",
    val tickSeq: Long = 0,
    val selSymbol: String = "R_100",
    val window: Int = 25,
    val robo: String = "Coringa Cash",
    val stake: Double = SimTrader.ENTRADA_BASE
)

data class CatalogState(
    val ticks: Int = 200,
    val texto: String = "",
    val chip: String = "AUTO",
    val running: Boolean = false,
    val fonte: String = "SIM"
)

data class TraderState(
    val step: SimTrader.Step = SimTrader.Step.ANALYZING,
    val gales: Int = 0,
    val stake: Double = SimTrader.ENTRADA_BASE,
    val running: Boolean = false
)

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("roboderiv", android.content.Context.MODE_PRIVATE)

    val ui = MutableStateFlow(UiState())
    val cat = MutableStateFlow(CatalogState())
    val trader = MutableStateFlow(TraderState())
    val par = MutableStateFlow<List<ParAval>>(emptyList())
    val parDec = MutableStateFlow("AGUARDAR")
    val parMsg = MutableStateFlow("A acumular ticks dos pares monitorados…")

    val trades = mutableStateListOf<TradeRow>()
    val notifs = mutableStateListOf<String>()

    private val engines = mutableMapOf<String, DigitEngine>().apply {
        DerivClient.SYMBOLS.forEach { put(it, DigitEngine()) }
    }
    private val catSample = mutableMapOf<String, List<Int>>()
    private val payoutM = mutableMapOf<String, Double>()
    private val payoutE = mutableMapOf<String, Double>()

    private var client: DerivClient? = null
    private val traderEngine = SimTrader()
    private val digitChannel = Channel<Int>(Channel.CONFLATED)
    private var runJob: Job? = null
    private var parJob: Job? = null

    private val simBase = mapOf(
        "R_10" to (1.19 to 1.58), "R_25" to (1.21 to 1.60),
        "R_50" to (1.23 to 1.63), "R_100" to (1.25 to 1.66),
        "1HZ10V" to (1.14 to 1.53), "1HZ25V" to (1.18 to 1.57),
        "1HZ50V" to (1.22 to 1.62), "1HZ100V" to (1.24 to 1.65)
    )

    fun tokenGuardado(): String = prefs.getString("token", "") ?: ""

    fun digitsDe(symbol: String, n: Int): List<Int> = engines[symbol]!!.tail(n)

    fun stats() = engines[ui.value.selSymbol]!!.stats(ui.value.window)

    fun statsDe(symbol: String, window: Int = 100) = engines[symbol]!!.stats(window)

    // ───────────────────────── LOGIN ─────────────────────────

    fun login(token: String) {
        if (token.isBlank()) {
            ui.update { it.copy(erro = "introduza o token API da Deriv") }
            return
        }
        ui.update { it.copy(phase = "CONNECTING", erro = "", status = "a ligar à Deriv…") }
        // token guardado SÓ neste telemóvel (nunca em logs/git)
        prefs.edit().putString("token", token).apply()
        client?.close()
        client = DerivClient { ev -> onDeriv(ev) }
        client!!.connect(token)
    }

    fun sair() {
        runJob?.cancel()
        parJob?.cancel()
        client?.close()
        client = null
        ui.update {
            it.copy(phase = "LOGIN", connected = false, status = "sem ligação · modo simulação", erro = "")
        }
        trader.update { it.copy(running = false) }
    }

    fun definirSimbolo(s: String) = ui.update { it.copy(selSymbol = s) }
    fun definirJanela(w: Int) = ui.update { it.copy(window = w) }
    fun definirRobo(r: String) = ui.update { it.copy(robo = r) }
    fun definirStake(v: Double) = ui.update { it.copy(stake = v) }

    private fun onDeriv(ev: DerivEvent) {
        viewModelScope.launch(Dispatchers.Main) {
            when (ev) {
                is DerivEvent.Authorized -> {
                    ui.update {
                        it.copy(
                            phase = "DASH", connected = true, erro = "",
                            loginid = ev.loginid, isVirtual = true,
                            balance = ev.balance, currency = ev.currency,
                            status = "CONTA DEMO ligada: ${ev.loginid}"
                        )
                    }
                    notifs.add(0, "Ligado · conta DEMO ${ev.loginid} · saldo ${"%.2f".format(ev.balance)} ${ev.currency}")
                    DerivClient.SYMBOLS.forEach { s ->
                        client?.subscribeTicks(s)
                        client?.requestHistory(s, 100)
                    }
                    iniciarLoopPar()
                }

                is DerivEvent.Balance -> ui.update { it.copy(balance = ev.balance) }

                is DerivEvent.Tick -> {
                    engines[ev.symbol]?.push(ev.digit)
                    if (ev.symbol == ui.value.selSymbol && trader.value.step == SimTrader.Step.OPEN) {
                        digitChannel.trySend(ev.digit)
                    }
                    ui.update { it.copy(tickSeq = it.tickSeq + 1) }
                }

                is DerivEvent.History -> {
                    engines[ev.symbol]?.pushAll(ev.digits)
                    catSample[ev.symbol] = ev.digits
                    ui.update { it.copy(tickSeq = it.tickSeq + 1) }
                }

                is DerivEvent.PayoutProbe -> {
                    if (ev.ratio != null) {
                        if (ev.contract == "DIGITOVER") payoutM[ev.symbol] = ev.ratio
                        else if (ev.contract == "DIGITUNDER") payoutE[ev.symbol] = ev.ratio
                    }
                }

                is DerivEvent.Status -> ui.update { it.copy(status = ev.msg) }

                is DerivEvent.Failed -> {
                    val real = ev.msg.contains("CONTA REAL")
                    ui.update {
                        it.copy(
                            phase = if (it.phase == "CONNECTING") "LOGIN" else it.phase,
                            connected = false,
                            erro = ev.msg,
                            status = if (real) "conta REAL bloqueada por política" else "sem ligação · modo simulação"
                        )
                    }
                    notifs.add(0, "⚠ ${ev.msg}")
                }
            }
        }
    }

    private fun iniciarLoopPar() {
        if (parJob?.isActive == true) return
        parJob = viewModelScope.launch {
            while (true) {
                val focado = ui.value.selSymbol
                val rows = DerivClient.SYMBOLS.map {
                    EscolhaPar.avaliar(it, engines[it]!!.stats(100), 0.5, focado)
                }
                val (dec, eleito) = EscolhaPar.decidir(rows)
                par.value = rows.map { it.copy(eleito = eleito != null && it.symbol == eleito.symbol) }
                parDec.value = dec
                parMsg.value = EscolhaPar.mensagem(rows, dec, eleito, focado)
                delay(5000)
            }
        }
    }

    // ───────────────────────── CATÁLOGO ─────────────────────────

    fun analisarCatalogo(ticks: Int) {
        cat.update { it.copy(ticks = ticks, running = true, chip = "A ANALISAR…") }
        val conn = client?.authorized == true
        if (conn) {
            DerivClient.SYMBOLS.forEach { s ->
                client?.requestHistory(s, ticks)
                client?.probePayout(s, "DIGITOVER", "1")
                client?.probePayout(s, "DIGITUNDER", "6")
            }
        }
        viewModelScope.launch {
            delay(if (conn) 3500 else 250)
            val rows = DerivClient.SYMBOLS.map { s ->
                val sample = catSample[s] ?: engines[s]!!.tail(ticks)
                val o1u6 = if (sample.isNotEmpty())
                    (sample.count { it > 1 }.toDouble() / sample.size) to
                        (sample.count { it < 6 }.toDouble() / sample.size)
                else engines[s]!!.overUnder(ticks)
                val base = simBase[s]!!
                val rM = payoutM[s] ?: (base.first + ((s.hashCode() + ticks) % 7 - 3) * 0.004)
                val rE = payoutE[s] ?: (base.second + ((s.hashCode() + ticks) % 5 - 2) * 0.004)
                Catalog.calcular(s, rM, rE, o1u6.first, o1u6.second)
            }
            val ordenado = Catalog.ordenar(rows)
            val elig = ordenado.filter { it.ok }
            cat.update {
                it.copy(
                    texto = Catalog.formatPasso(ordenado, ticks),
                    chip = if (elig.isNotEmpty()) "🏆 ${elig.first().symbol}" else "SEM GATES",
                    running = false,
                    fonte = if (conn && payoutM.isNotEmpty()) "REAL" else "SIM"
                )
            }
        }
    }

    // ───────────────────────── TRADER SIM ─────────────────────────

    fun toggleRun() {
        if (trader.value.running) {
            runJob?.cancel()
            traderEngine.definirStep(SimTrader.Step.ANALYZING)
            syncTrader()
            trader.update { it.copy(running = false) }
            return
        }
        trader.update { it.copy(running = true) }
        runJob = viewModelScope.launch {
            while (true) {
                traderEngine.definirStep(SimTrader.Step.ANALYZING)
                syncTrader()
                delay(3200)
                traderEngine.definirStep(SimTrader.Step.OPEN)
                syncTrader()
                val preco = traderEngine.stake
                val d = withTimeoutOrNull(6000) { digitChannel.receive() }
                    ?: engines[ui.value.selSymbol]!!.last()
                val (win, res) = traderEngine.liquidar(ui.value.robo, d)
                val c = traderEngine.contrato(ui.value.robo)
                trades.add(
                    0,
                    TradeRow(
                        tipo = c.tipo,
                        ponto = d,
                        preco = preco,
                        resultado = (if (win) "WIN +" else "LOSS ") + "$" + "%.2f".format(res),
                        win = win
                    )
                )
                notifs.add(
                    0,
                    "${c.tipo} @ ${ui.value.selSymbol} · ponto $d · " +
                        (if (win) "ganho" else "perda") + " ${"%.2f".format(res)} " +
                        (if (win) "" else "· gale ${traderEngine.gales}")
                )
                traderEngine.definirStep(SimTrader.Step.CLOSED)
                syncTrader()
                ui.update { it.copy(stake = traderEngine.stake) }
                delay(1100)
            }
        }
    }

    private fun syncTrader() {
        trader.update {
            it.copy(
                step = traderEngine.step,
                gales = traderEngine.gales,
                stake = traderEngine.stake
            )
        }
    }

    fun limpar() {
        trades.clear()
        notifs.clear()
        traderEngine.reset()
        syncTrader()
        ui.update { it.copy(stake = SimTrader.ENTRADA_BASE) }
    }

    override fun onCleared() {
        client?.close()
        super.onCleared()
    }
}
