package com.roboderiv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roboderiv.R

@Composable
fun LoginScreen(vm: AppViewModel) {
    val ui by vm.ui.collectAsState()
    var token by remember { mutableStateOf(vm.tokenGuardado()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(48.dp))
        Image(
            painter = painterResource(R.drawable.ic_launcher_flat),
            contentDescription = "RoboDeriv",
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(26.dp))
        )
        Spacer(Modifier.height(18.dp))
        Text("ROBO DERIV", color = TextHi, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
        Text("OPERAÇÕES AUTOMATIZADAS", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        Spacer(Modifier.height(34.dp))

        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("TOKEN API DERIV (pat_…)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold,
                unfocusedBorderColor = Line,
                focusedTextColor = TextHi,
                unfocusedTextColor = TextHi
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { vm.login(token.trim()) },
            enabled = ui.phase != "CONNECTING",
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color0x1A1200),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (ui.phase == "CONNECTING") {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color0x1A1200,
                    strokeWidth = 2.dp
                )
            } else {
                Text("LIGAR", fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
        }

        if (ui.erro.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(ui.erro, color = Red, fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(26.dp))
        Text(
            "🔒 APENAS CONTA DEMO — contas reais são bloqueadas por política de segurança.",
            color = TextDim, fontSize = 11.5.sp, textAlign = TextAlign.Center, lineHeight = 18.sp
        )
        Text(
            "O token fica guardado só neste telemóvel — nunca é partilhado nem registado.",
            color = TextDim, fontSize = 11.5.sp, textAlign = TextAlign.Center, lineHeight = 18.sp
        )
        Spacer(Modifier.height(48.dp))
    }
}

private val Color0x1A1200 = androidx.compose.ui.graphics.Color(0xFF1A1200)
