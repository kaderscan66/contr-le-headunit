package com.multimediadev.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.multimediadev.phone.ui.PhoneClientScreen
import com.multimediadev.phone.viewmodel.PhoneClientViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: PhoneClientViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            PhoneClientScreen(
                state = state,
                onIpChange = vm::updateConnection,
                onTestConnect = vm::testConnection,
                onToggleDryRun = vm::toggleDryRun,
                onLanguageChange = vm::setLanguage,
                onToggleTheme = vm::toggleTheme,
                onSelectVehicle = vm::selectVehicle,
                onExecuteAction = vm::executeAction
            )
        }
    }
}
