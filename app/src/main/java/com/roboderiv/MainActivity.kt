package com.roboderiv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.roboderiv.ui.AppViewModel
import com.roboderiv.ui.DashboardScreen
import com.roboderiv.ui.LoginScreen
import com.roboderiv.ui.RoboDerivTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashCatcher.instalar(this)
        setContent {
            RoboDerivTheme {
                val vm: AppViewModel = viewModel()
                val ui by vm.ui.collectAsState()
                if (ui.phase == "DASH") DashboardScreen(vm) else LoginScreen(vm)
            }
        }
    }
}
