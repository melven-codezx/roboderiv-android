package com.roboderiv.deriv

import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Cliente da Deriv — API ATUAL (2026):
 *
 * Tokens "pat_…" (Personal Access Tokens):
 *   1. REST  GET  https://api.derivws.com/trading/v1/options/accounts  (Bearer + Deriv-App-ID)
 *   2. REST  POST https://api.derivws.com/trading/v1/options/accounts/{id}/otp
 *            → data.url = WebSocket JÁ AUTENTICADA
 *   3. Sobre essa socket: balance · ticks · ticks_history · proposal (usar `underlying_symbol`)
 *
 * Tokens legados: wss://ws.derivws.com/websockets/v3 + authorize (endpoint antigo morreu em Out/2026).
 *
 * SEGURANÇA: apenas contas DEMO; contas REAIS são recusadas (RealAccountError);
 * o token nunca é logado nem ecoado.
 */
class DerivClient(private val onEvent: (DerivEvent) -> Unit) {

    private val http = OkHttpClient.Builder()
        .pingInterval(25, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    private var ws: WebSocket? = null
    private var reqId = 0
    private val pending = mutableMapOf<String, String>()

    @Volatile
    var authorized = false
        private set

    fun connect(token: String) {
        if (token.startsWith("pat_")) connectCurrent(token) else connectLegacy(token)
    }

    // ───────────────── API ATUAL (PAT) ─────────────────

    private fun connectCurrent(token: String) {
        onEvent(DerivEvent.Status("a ligar à Deriv (API atual)…"))
        val req = Request.Builder()
            .url("$REST_BASE/trading/v1/options/accounts")
            .header("Authorization", "Bearer $token")
            .header("Deriv-App-ID", APP_ID)
            .header("Accept", "application/json")
            .build()
        http.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onEvent(DerivEvent.Failed("falha na ligação: ${e.message ?: "sem rede"}"))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { r ->
                    val body = r.body?.string() ?: ""
                    if (!r.isSuccessful) {
                        val msg = try {
                            JSONObject(body).optJSONObject("error")?.optString("message")
                                ?: body.take(120)
                        } catch (_: Exception) { body.take(120) }
                        onEvent(DerivEvent.Failed("Deriv ${r.code}: $msg"))
                        return
                    }
                    try {
                        val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
                        var demo: JSONObject? = null
                        for (i in 0 until data.length()) {
                            val a = data.getJSONObject(i)
                            val tipo = a.optString("account_type", a.optString("type", ""))
                            if (tipo.contains("demo", true) || tipo.contains("virtual", true) ||
                                a.optInt("is_virtual", 0) == 1
                            ) {
                                demo = a; break
                            }
                        }
                        if (demo == null) {
                            onEvent(DerivEvent.Failed("sem conta DEMO neste token — apenas conta DEMO é permitida"))
                            return
                        }
                        val accountId = demo.optString("account_id", demo.optString("loginid"))
                        pedirOtp(token, accountId, demo)
                    } catch (e: Exception) {
                        onEvent(DerivEvent.Failed("resposta inválida da Deriv: ${e.message}"))
                    }
                }
            }
        })
    }

    private fun pedirOtp(token: String, accountId: String, conta: JSONObject) {
        onEvent(DerivEvent.Status("a obter sessão segura (OTP)…"))
        val req = Request.Builder()
            .url("$REST_BASE/trading/v1/options/accounts/$accountId/otp")
            .header("Authorization", "Bearer $token")
            .header("Deriv-App-ID", APP_ID)
            .header("Content-Type", "application/json")
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onEvent(DerivEvent.Failed("falha no OTP: ${e.message ?: "sem rede"}"))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { r ->
                    val body = r.body?.string() ?: ""
                    val url = try {
                        JSONObject(body).optJSONObject("data")?.optString("url", "")
                    } catch (_: Exception) { "" }
                    if (!r.isSuccessful || url.isNullOrBlank()) {
                        onEvent(DerivEvent.Failed("Deriv ${r.code}: sem sessão (OTP)"))
                        return
                    }
                    abrirSocket(
                        url,
                        preAutenticada = true,
                        loginid = conta.optString("account_id", conta.optString("loginid")),
                        saldo = conta.optDouble("balance", 0.0),
                        moeda = conta.optString("currency", "USD")
                    )
                }
            }
        })
    }

    // ───────────────── LEGADO (tokens antigos) ─────────────────

    private fun connectLegacy(token: String) {
        onEvent(DerivEvent.Status("a ligar à Deriv (API legada)…"))
        abrirSocket(
            "wss://ws.derivws.com/websockets/v3?app_id=$APP_ID&l=PT",
            preAutenticada = false,
            token = token
        )
    }

    // ───────────────── WebSocket ─────────────────

    private fun abrirSocket(
        url: String,
        preAutenticada: Boolean,
        token: String = "",
        loginid: String = "",
        saldo: Double = 0.0,
        moeda: String = "USD"
    ) {
        val req = Request.Builder().url(url).build()
        ws = http.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (preAutenticada) {
                    authorized = true
                    onEvent(
                        DerivEvent.Authorized(
                            loginid = loginid,
                            balance = saldo,
                            currency = moeda,
                            isVirtual = true
                        )
                    )
                    subscribeBalance()
                } else {
                    send(JSONObject().put("authorize", token))
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    handle(JSONObject(text))
                } catch (_: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                authorized = false
                val cod = response?.code
                onEvent(
                    DerivEvent.Failed(
                        if (cod != null && cod != 101) "ligação recusada (HTTP $cod) — ${t.message ?: ""}"
                        else "falha na ligação: ${t.message ?: "sem rede"}"
                    )
                )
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
                .put("underlying_symbol", symbol)   // API atual exige underlying_symbol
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
                if (!isVirtual || loginid.uppercase().startsWith("CR")) {
                    onEvent(
                        DerivEvent.Failed(
                            "CONTA REAL DETETADA ($loginid) — BLOQUEADA POR POLÍTICA DE SEGURANÇA"
                        )
                    )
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
                val symbol = t.optString("symbol", t.optString("underlying_symbol"))
                val quote = t.optDouble("quote", Double.NaN)
                if (symbol.isBlank() || quote.isNaN()) return
                val qs = quote.toString()
                onEvent(DerivEvent.Tick(symbol, qs, DigitEngine.lastDigit(qs)))
            }

            "history" -> {
                val id = m.optInt("req_id")
                val symbol = pending.remove("hist-$id") ?: return
                val prices = m.optJSONObject("history")?.optJSONArray("prices") ?: JSONArray()
                val digits = (0 until prices.length()).mapNotNull {
                    val d = DigitEngine.lastDigit(prices.get(it).toString())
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
        // App ID registado em developers.deriv.com (obrigatório para tokens pat_)
        const val APP_ID = "34mf0NMApyBpOkVwy4MFC"
        const val REST_BASE = "https://api.derivws.com"

        val SYMBOLS = listOf(
            "R_10", "R_25", "R_50", "R_100",
            "1HZ10V", "1HZ25V", "1HZ50V", "1HZ100V"
        )
    }
}
