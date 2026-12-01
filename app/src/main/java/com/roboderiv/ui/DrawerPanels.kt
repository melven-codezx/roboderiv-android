package com.roboderiv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roboderiv.deriv.EscolhaPar
import kotlinx.coroutines.launch

@Composable
fun DrawerContent(vm: AppViewModel, onClose: () -> Unit) {
    val cat by vm.cat.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    ModalDrawerSheet(
        drawerContainerColor = Surface1,
        modifier = Modifier
            .width(340.dp)
            .fillMaxSize()
    ) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, TextHi, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("R", color = TextHi, fontWeight = FontWeight.Black, fontSize = 16.sp) }
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text("ROBO DERIV", color = TextHi, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.5.sp)
                            Text("OPERAÇÕES AUTOMATIZADAS", color = TextDim, fontSize = 7.sp, letterSpacing = 2.2.sp)
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Text("🌐", fontSize = 13.sp)
                    Spacer(Modifier.width(10.dp))
                    Text("ONLINES", color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("2", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
            item { Divider(color = Line, modifier = Modifier.padding(vertical = 6.dp)) }
            item { DrawerItem("🤖", "OPERAR COM ROBÔS") { onClose() } }
            item { DrawerItem("🔗", "CATÁLOGO DE PARES") {} }
            item {
                DrawerItem("📋", "CATALOGAÇÃO") {
                    vm.analisarCatalogo(cat.ticks)
                    scope.launch { listState.animateScrollToItem(12) }
                }
            }
            item { DrawerItem("💬", "AVISOS") {} }
            item { Divider(color = Line, modifier = Modifier.padding(vertical = 6.dp)) }
            item { DrawerItem("🎓", "TREINAMENTO COMPLETO") {} }
            item { DrawerItem("💎", "PRODUTOS VIP") {} }
            item { Divider(color = Line, modifier = Modifier.padding(vertical = 6.dp)) }
            item { DrawerItem("👤", "CONTA DEMO ▾") {} }
            item { Divider(color = Line, modifier = Modifier.padding(vertical = 6.dp)) }
            item { EscolhaParPanel(vm) }   // índice 11
            item { CatalogPanel(vm) }      // índice 12
            item { Spacer(Modifier.height(26.dp)) }
        }
    }
}

@Composable
private fun DrawerItem(icone: String, texto: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) { Text(icone, fontSize = 13.sp) }
        Spacer(Modifier.width(15.dp))
        Text(texto, color = TextHi, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

/** 🎯 ESCOLHA DO PAR — matemática real do useMonitorMultiSimbolo. */
@Composable
fun EscolhaParPanel(vm: AppViewModel) {
    val rows by vm.par.collectAsState()
    val dec by vm.parDec.collectAsState()
    val msg by vm.parMsg.collectAsState()

    Column(
        modifier = Modifier
            .padding(12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface2)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🎯 ESCOLHA DO PAR", color = TextHi, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (dec == "OPERAR") Green.copy(alpha = 0.2f) else Accent.copy(alpha = 0.18f))
                    .border(1.dp, if (dec == "OPERAR") Green else Accent, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(dec, color = if (dec == "OPERAR") GreenLabel else TextHi, fontSize = 8.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }
        Text("p̂ × prob. justa → margem · VE · VE ajustado", color = TextDim, fontSize = 8.5.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(7.dp))
        Text("🔍 $msg", color = TextHi, fontSize = 10.5.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(8.dp))
        rows.forEach { r ->
            Divider(color = Line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.symbol, color = TextHi, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("p̂ ${"%.1f".format(r.pHat * 100)}%", color = TextDim, fontSize = 9.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "margem ${"%.1f".format(r.margem * 100)} p.p.",
                            color = if (r.margem >= 0) GreenLabel else Red,
                            fontSize = 9.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "VE ${"%.3f".format(r.ve)}   vAj ${"%.3f".format(r.vAj)}",
                        color = TextDim, fontSize = 8.5.sp
                    )
                }
                if (r.eleito) Tag("ELEITO", Gold) else if (r.focado) Tag("FOCADO", Cyan)
                else if (r.margem < EscolhaPar.MARGEM_MIN) Tag("margem insuf.", TextDim)
            }
        }
    }
}

@Composable
private fun Tag(txt: String, cor: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(cor.copy(alpha = 0.15f))
            .border(1.dp, cor.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(txt, color = cor, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
    }
}

/** 📋 CATÁLOGO INTELIGENTE — cópia exata do Termux (PASSO 3.5). */
@Composable
fun CatalogPanel(vm: AppViewModel) {
    val cat by vm.cat.collectAsState()

    Column(
        modifier = Modifier
            .padding(12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface2)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📋 CATÁLOGO INTELIGENTE DE PARES", color = TextHi, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.8.sp)
            Spacer(Modifier.weight(1f))
            Tag(cat.chip, Gold)
        }
        Text(
            "catálogo automático · payouts + dígitos → SCORE (0.6 motor + 0.4 escudo) · fonte ${cat.fonte}",
            color = TextDim, fontSize = 8.5.sp, modifier = Modifier.padding(top = 4.dp), lineHeight = 12.sp
        )
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(200 to "1 · 200 dígitos (estável)", 25 to "2 · 25 dígitos (ruidoso)").forEach { (n, label) ->
                val on = cat.ticks == n
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (on) Cyan.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (on) Cyan.copy(alpha = 0.55f) else Line, RoundedCornerShape(9.dp))
                        .clickable { vm.analisarCatalogo(n) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (on) Cyan else TextDim, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(Green.copy(alpha = 0.15f))
                .border(1.dp, Green.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                .clickable { vm.analisarCatalogo(cat.ticks) }
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (cat.running) "A ANALISAR…" else "🔄 ANALISAR TODOS OS PARES",
                color = Color_7DFFA8, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp
            )
        }
        Spacer(Modifier.height(9.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color_04101C)
                .border(1.dp, Green.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                .horizontalScroll(rememberScrollState())
                .padding(10.dp)
        ) {
            Text(
                cat.texto.ifBlank { "  a medir payouts + últimos dígitos de cada par..." },
                color = Color_B9E8C8,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.3.sp,
                lineHeight = 11.sp,
                softWrap = false
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            "NOTA HONESTA: EV negativo por design — o catálogo escolhe o menos negativo. Com Deriv ligada mede payouts reais; sem ligação é simulação.",
            color = TextDim.copy(alpha = 0.7f), fontSize = 8.sp, lineHeight = 12.sp
        )
    }
}

private val Color_7DFFA8 = androidx.compose.ui.graphics.Color(0xFF7DFFA8)
private val Color_04101C = androidx.compose.ui.graphics.Color(0xFF04101C)
private val Color_B9E8C8 = androidx.compose.ui.graphics.Color(0xFFB9E8C8)
