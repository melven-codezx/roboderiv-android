package com.roboderiv.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.roboderiv.deriv.DerivClient
import com.roboderiv.trade.SimTrader
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: AppViewModel) {
    val ui by vm.ui.collectAsState()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = { DrawerContent(vm) { scope.launch { drawerState.close() } } }
    ) {
        Scaffold(
            containerColor = Bg,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, TextHi, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("R", color = TextHi, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("ROBO DERIV", color = TextHi, fontWeight = FontWeight.Black, fontSize = 17.sp, letterSpacing = 1.5.sp)
                                Text("OPERAÇÕES AUTOMATIZADAS", color = TextDim, fontSize = 7.5.sp, letterSpacing = 2.5.sp)
                            }
                        }
                    },
                    actions = {
                        TextButton(onClick = { scope.launch { drawerState.open() } }) {
                            Text("MENU", color = Cyan, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        }
                    }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // SALDO + LUCRO
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("SALDO", "$ ${"%.2f".format(ui.balance)}", ui.currency, Gold, Modifier.weight(1f))
                    KpiCard(
                        "LUCRO/PERDA",
                        "$ ${"%.2f".format(lucroDe(vm))}",
                        "", GreenLabel, Modifier.weight(1f),
                        extra = "Transações ${vm.trades.count { it.win }} / ${vm.trades.count { !it.win }}"
                    )
                }
                // CONTA + ESTRATÉGIA
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("TIPO DE CONTA", "Conta Virtual", ui.loginid, TextHi, Modifier.weight(1f))
                    EstrategiaCard(vm, Modifier.weight(1f))
                }
                DigitosCard(vm)
                FaixaPager(vm)
                StepperCard(vm)
                TraderCard(vm)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, Gold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .background(Gold.copy(alpha = 0.12f))
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text("MODO SIMULAÇÃO · APENAS CONTA DEMO", color = Gold, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private fun lucroDe(vm: AppViewModel): Double {
    var s = 0.0
    vm.trades.forEach { s += if (it.win) it.preco * 0.92 else -it.preco }
    return s
}

@Composable
private fun KpiCard(
    label: String,
    valor: String,
    sub: String,
    corValor: Color,
    modifier: Modifier = Modifier,
    extra: String = ""
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(label, color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(valor, color = corValor, fontSize = 21.sp, fontWeight = FontWeight.Black)
            if (sub.isNotBlank()) {
                Spacer(Modifier.width(5.dp))
                Text(sub, color = TextDim, fontSize = 9.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
        if (extra.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(extra, color = TextDim, fontSize = 9.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EstrategiaCard(vm: AppViewModel, modifier: Modifier = Modifier) {
    val ui by vm.ui.collectAsState()
    var exp by remember { mutableStateOf(false) }
    val robos = SimTrader.CONTRATOS.keys.toList()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text("ESTRATÉGIA", color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(4.dp))
        ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
            Row(
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(ui.robo, color = TextHi, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Text("📂", fontSize = 13.sp)
            }
            ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                robos.forEach { r ->
                    DropdownMenuItem(
                        text = { Text(r, color = TextHi, fontSize = 13.sp) },
                        onClick = { vm.definirRobo(r); exp = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitosCard(vm: AppViewModel) {
    val ui by vm.ui.collectAsState()
    val seq = ui.tickSeq
    val st = remember(seq, ui.window, ui.selSymbol) { vm.stats() }
    var exp by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Últimos\nDígitos:", color = TextHi, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text("${st.last}", color = TextHi, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Cyan.copy(alpha = 0.12f))
                    .border(1.dp, Cyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    "FORÇA ${st.forca} · ${"%.1f".format(st.ml)} p.p.",
                    color = Cyan, fontSize = 8.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Box {
                Text(
                    "${ui.window} ticks ▾",
                    color = TextHi, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, Line, RoundedCornerShape(8.dp))
                        .clickable { exp = true }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                )
                androidx.compose.material3.DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                    listOf(25, 50, 100).forEach { w ->
                        DropdownMenuItem(
                            text = { Text("$w ticks", color = TextHi, fontSize = 12.sp) },
                            onClick = { vm.definirJanela(w); exp = false }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            st.pct.forEachIndexed { i, p ->
                val maxP = st.pct.max()
                val minP = st.pct.min()
                val empate = maxP == minP
                val cor = when {
                    !empate && p >= maxP -> Green
                    !empate && p <= minP -> BarRed
                    else -> BarGrey
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "${"%.1f".format(p)}%",
                        color = if (!empate && p >= maxP) GreenLabel else TextDim,
                        fontSize = 7.5.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(minOf(112.dp, 9.dp + p.dp * 0.45f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(cor)
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Surface2)
                            .border(1.dp, Line, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$i", color = TextHi, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FaixaPager(vm: AppViewModel) {
    val ui by vm.ui.collectAsState()
    val seq = ui.tickSeq
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) { page ->
            if (page == 0) {
                // PÁGINA 1 — percentagens
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface1)
                        .border(1.dp, Line, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    val st = remember(seq, ui.window, ui.selSymbol) { vm.stats() }
                    Text("${ui.selSymbol} · janela ${ui.window}", color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(6.dp))
                    st.pct.forEachIndexed { i, p ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 1.dp)) {
                            Text("$i", color = TextHi, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Surface2)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = (p / 30.0).toFloat().coerceIn(0.02f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (i == st.hot) Green else if (i == st.cold) BarRed else Accent.copy(alpha = 0.75f))
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("${"%.1f".format(p)}%", color = TextHi, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
                        }
                    }
                }
            } else {
                // PÁGINA 2 — gráfico do par + escolher par
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Surface1)
                        .border(1.dp, Line, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    var exp by remember { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("GRÁFICO DO PAR", color = TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.weight(1f))
                        Box {
                            Text(
                                "${ui.selSymbol} ▾",
                                color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, Cyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { exp = true }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                            androidx.compose.material3.DropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                DerivClient.SYMBOLS.forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text(s, color = TextHi, fontSize = 12.sp) },
                                        onClick = { vm.definirSimbolo(s); exp = false }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val pts = remember(seq, ui.selSymbol) { vm.digitsDe(ui.selSymbol, 60) }
                    Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                        if (pts.size >= 2) {
                            val path = Path()
                            val dx = size.width / (pts.size - 1)
                            pts.forEachIndexed { i, d ->
                                val x = i * dx
                                val y = size.height - (d / 9f) * size.height
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, Cyan, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                            pts.forEachIndexed { i, d ->
                                drawCircle(
                                    Gold,
                                    radius = 3.5f,
                                    center = Offset(i * dx, size.height - (d / 9f) * size.height)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(2) { i ->
                Box(
                    modifier = Modifier
                        .width(if (pagerState.currentPage == i) 22.dp else 8.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (pagerState.currentPage == i) Cyan else BarGrey.copy(alpha = 0.4f))
                        .clickable { scope.launch { pagerState.animateScrollToPage(i) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepperCard(vm: AppViewModel) {
    val tr by vm.trader.collectAsState()
    var config by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, Cyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .clickable { config = true },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.Settings, "config", tint = Cyan, modifier = Modifier.size(19.dp)) }

        Spacer(Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, Green.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                .background(if (tr.running) Green.copy(alpha = 0.25f) else Color.Transparent)
                .clickable { vm.toggleRun() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.PlayArrow, "run", tint = Green, modifier = Modifier.size(21.dp)) }

        Spacer(Modifier.width(12.dp))

        val ativo = tr.step.ordinal
        StepperLabel("ANALYZING", ativo == 0)
        StepperSeg(ativo >= 1)
        StepperLabel("OPEN CONTRACT", ativo == 1)
        StepperSeg(ativo >= 2)
        StepperLabel("CLOSED CONTRACT", ativo == 2)
    }

    if (config) {
        AlertDialog(onDismissRequest = { config = false }) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Surface2)
                    .padding(18.dp)
            ) {
                Text("⚙ CONFIGURAÇÃO", color = TextHi, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                Text("Entrada base: $ ${"%.2f".format(SimTrader.ENTRADA_BASE)} · gales até ${SimTrader.GALES_MAX} (×${SimTrader.FATOR_GALE}) · ticket 1 tick",
                    color = TextDim, fontSize = 11.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(6.dp))
                Text("MARTI-ESCUDO: gale apenas após perda · SL rígido definido na sessão.",
                    color = TextDim, fontSize = 11.sp, lineHeight = 17.sp)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { config = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF1A1200)),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("FECHAR", fontWeight = FontWeight.Black, letterSpacing = 1.5.sp) }
            }
        }
    }
}

@Composable
private fun StepperLabel(txt: String, ativo: Boolean) {
    Text(
        txt,
        color = if (ativo) Cyan else TextDim,
        fontSize = 7.8.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp,
        maxLines = 1
    )
}

@Composable
private fun StepperSeg(preenchido: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 3.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (preenchido) TextHi else BarGrey.copy(alpha = 0.5f))
        )
        Box(
            modifier = Modifier
                .width(16.dp)
                .height(2.5.dp)
                .background(if (preenchido) TextHi else BarGrey.copy(alpha = 0.35f))
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (preenchido) TextHi else BarGrey.copy(alpha = 0.5f))
        )
    }
}

@Composable
private fun TraderCard(vm: AppViewModel) {
    val tr by vm.trader.collectAsState()
    var aba by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface1)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
            listOf("TRADER", "NOTIFICAÇÕES (${vm.notifs.size})").forEachIndexed { i, t ->
                Text(
                    t,
                    color = if (aba == i) TextHi else TextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { aba = i }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.limpar() }) {
                Icon(Icons.Default.Delete, "limpar", tint = TextDim, modifier = Modifier.size(17.dp))
            }
        }
        Divider(color = Line)

        if (aba == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text("TIPO", color = TextDim, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1.2f))
                Text("ÚLTIMO PONTO", color = TextDim, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1.2f))
                Text("PREÇO", color = TextDim, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                Text("RESULTADO", color = TextDim, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
            }
            Divider(color = Line)
            if (vm.trades.isEmpty()) {
                Text(
                    "Nenhuma transação ainda",
                    color = TextDim, fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    textAlign = TextAlign.Center,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            } else {
                vm.trades.take(12).forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(t.tipo, color = TextHi, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                        Text("${t.ponto}", color = Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1.2f))
                        Text("$ ${"%.2f".format(t.preco)}", color = TextHi, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
                        Text(
                            t.resultado,
                            color = if (t.win) GreenLabel else Red,
                            fontSize = 9.5.sp, fontWeight = FontWeight.Black,
                            modifier = Modifier.weight(1.1f), textAlign = TextAlign.End
                        )
                    }
                }
            }
        } else {
            if (vm.notifs.isEmpty()) {
                Text(
                    "Sem notificações",
                    color = TextDim, fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                vm.notifs.take(14).forEach { n ->
                    Text(
                        n,
                        color = TextHi, fontSize = 10.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        lineHeight = 15.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
