package com.multimediadev.tablet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.multimediadev.tablet.ui.TabletServerScreen
import com.multimediadev.tablet.ui.TabletServerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: TabletServerViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val logs by vm.logs.collectAsState()
            TabletServerScreen(
                uiState = state,
                logs = logs,
                onToggleServer = {
                    if (state.serverRunning) vm.stopServer() else vm.startServer()
                },
                onLanguageChange = vm::setLanguage,
                onToggleTheme = vm::toggleTheme
            )
        }
    }
}
