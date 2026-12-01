package com.roboderiv.deriv

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Cliente WebSocket da Deriv — ligação REAL a
 * wss://ws.derivws.com/websockets/v3?app_id=34mf0NMApyBpOkVwy4MFC
 *
 * Fluxo: connect(token) → authorize → balance + ticks (subscribe) →
 *        ticks_history (warm-up) → proposal (payouts para o catálogo).
 *
 * SEGURANÇA: o token nunca é logado nem ecoado.
 */
class DerivClient(private val onEvent: (DerivEvent) -> Unit) {

    private val http = OkHttpClient.Builder()
        .pingInterval(25, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var ws: WebSocket? = null
    private var reqId = 0
    private val pending = mutableMapOf<String, String>() // req_id -> contexto

    @Volatile
    var authorized = false
        private set

    fun connect(token: String) {
        onEvent(DerivEvent.Status("a ligar à Deriv…"))
        val req = Request.Builder()
            .url("wss://ws.derivws.com/websockets/v3?app_id=$APP_ID&l=PT")
            .build()
        ws = http.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                send(JSONObject().put("authorize", token))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    handle(JSONObject(text))
                } catch (_: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                authorized = false
                onEvent(DerivEvent.Failed("falha na ligação: ${t.message ?: "sem rede"}"))
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                authorized = false
                onEvent(DerivEvent.Status("ligação terminada"))
            }
        })
    }

    private fun send(obj: JSONObject) {
        ws?.send(obj.toString())
    }

    private fun nextId(): Int = ++reqId

    fun subscribeTicks(symbol: String) {
        val id = nextId()
        pending["tick-$id"] = symbol
        send(JSONObject().put("ticks", symbol).put("subscribe", 1).put("req_id", id))
    }

    fun requestHistory(symbol: String, count: Int) {
        val id = nextId()
        pending["hist-$id"] = symbol
        send(
            JSONObject()
                .put("ticks_history", symbol)
                .put("count", count)
                .put("end", "latest")
                .put("style", "ticks")
                .put("req_id", id)
        )
    }

    fun probePayout(symbol: String, contractType: String, barrier: String) {
        val id = nextId()
        pending["prop-$id"] = "$symbol|$contractType"
        send(
            JSONObject()
                .put("proposal", 1)
                .put("amount", 1.0)
                .put("basis", "stake")
                .put("contract_type", contractType)
                .put("barrier", barrier)
                .put("currency", "USD")
                .put("duration", 1)
                .put("duration_unit", "t")
                .put("symbol", symbol)
                .put("req_id", id)
        )
    }

    fun subscribeBalance() {
        send(JSONObject().put("balance", 1).put("subscribe", 1))
    }

    fun close() {
        authorized = false
        ws?.close(1000, null)
        ws = null
    }

    private fun handle(m: JSONObject) {
        when (m.optString("msg_type")) {
            "authorize" -> {
                val a = m.optJSONObject("authorize") ?: return
                val loginid = a.optString("loginid", "")
                val isVirtual = a.optInt("is_virtual", 0) == 1
                // GUARDA: contas reais são bloqueadas por política (RealAccountError)
                if (!isVirtual || loginid.uppercase().startsWith("CR")) {
                    onEvent(DerivEvent.Failed("CONTA REAL DETETADA ($loginid) — BLOQUEADA POR POLÍTICA DE SEGURANÇA"))
                    close()
                    return
                }
                authorized = true
                onEvent(
                    DerivEvent.Authorized(
                        loginid = loginid,
                        balance = a.optDouble("balance", 0.0),
                        currency = a.optString("currency", "USD"),
                        isVirtual = true
                    )
                )
                subscribeBalance()
            }

            "balance" -> {
                val b = m.optJSONObject("balance") ?: return
                onEvent(DerivEvent.Balance(b.optDouble("balance", 0.0)))
            }

            "tick" -> {
                val t = m.optJSONObject("tick") ?: return
                val symbol = t.optString("symbol")
                val quote = t.optString("quote")
                onEvent(DerivEvent.Tick(symbol, quote, DigitEngine.lastDigit(quote)))
            }

            "history" -> {
                val id = m.optInt("req_id")
                val symbol = pending.remove("hist-$id") ?: return
                val prices = m.optJSONObject("history")?.optJSONArray("prices") ?: JSONArray()
                val digits = (0 until prices.length()).mapNotNull {
                    val d = DigitEngine.lastDigit(prices.optString(it))
                    if (d in 0..9) d else null
                }
                onEvent(DerivEvent.History(symbol, digits))
            }

            "proposal" -> {
                val id = m.optInt("req_id")
                val ctx = pending.remove("prop-$id") ?: return
                val parts = ctx.split("|")
                val p = m.optJSONObject("proposal")
                val ask = p?.optDouble("ask_price", 0.0) ?: 0.0
                val payout = p?.optDouble("payout", 0.0) ?: 0.0
                val ratio = if (ask > 0) payout / ask else null
                onEvent(DerivEvent.PayoutProbe(parts[0], parts.getOrElse(1) { "" }, ratio))
            }

            "error" -> {
                val e = m.optJSONObject("error") ?: return
                onEvent(DerivEvent.Failed(e.optString("message", "erro desconhecido")))
            }
        }
    }

    companion object {
        const val APP_ID = "34mf0NMApyBpOkVwy4MFC"

        val SYMBOLS = listOf(
            "R_10", "R_25", "R_50", "R_100",
            "1HZ10V", "1HZ25V", "1HZ50V", "1HZ100V"
        )
    }
}
