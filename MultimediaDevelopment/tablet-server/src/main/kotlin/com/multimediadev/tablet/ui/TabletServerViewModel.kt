package com.multimediadev.tablet.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.multimediadev.shared.AppLanguage
import com.multimediadev.shared.CommandLogEntry
import com.multimediadev.shared.VehicleRange
import com.multimediadev.tablet.execution.ActionExecutor
import com.multimediadev.tablet.logging.CommandLogger
import com.multimediadev.tablet.server.LocalHttpServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TabletUiState(
    val serverRunning: Boolean = false,
    val localIp: String = "0.0.0.0",
    val port: Int = 8765,
    val isPhoneTestDevice: Boolean = !Build.MODEL.contains("ac8257", ignoreCase = true),
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
    val language: AppLanguage = AppLanguage.FR,
    val darkTheme: Boolean = false,
    val vehicles: List<VehicleRange> = listOf(
        VehicleRange(
            id = "geely-coolray-supermax-2025-2026",
            brand = "Geely",
            model = "Coolray Super Max",
            trim = "SX11 / ac8257_demo (2025-2026)",
            year = "2025-2026",
            screenResolution = "1920x720",
            androidVersion = "Android 9 (API 28)",
            headUnitCode = "ac8257 / Simba SuperMax"
        )
    ),
    val selectedVehicleId: String = "geely-coolray-supermax-2025-2026"
)

class TabletServerViewModel(application: Application) : AndroidViewModel(application) {
    private val logger = CommandLogger()
    val logs: StateFlow<List<CommandLogEntry>> = logger.logs

    private val executor = ActionExecutor(application.applicationContext, logger)
    private val server = LocalHttpServer(application.applicationContext, 8765) { request ->
        executor.executeCommand(request)
    }

    private val _uiState = MutableStateFlow(TabletUiState())
    val uiState: StateFlow<TabletUiState> = _uiState.asStateFlow()

    init {
        startServer()
    }

    fun startServer(port: Int = _uiState.value.port) {
        val ok = server.start(viewModelScope, port)
        _uiState.update {
            it.copy(
                serverRunning = ok,
                port = port,
                localIp = server.getLocalIpAddress()
            )
        }
    }

    fun stopServer() {
        server.stop()
        _uiState.update { it.copy(serverRunning = false) }
    }

    fun setLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(language = lang) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    override fun onCleared() {
        server.stop()
        super.onCleared()
    }
}
