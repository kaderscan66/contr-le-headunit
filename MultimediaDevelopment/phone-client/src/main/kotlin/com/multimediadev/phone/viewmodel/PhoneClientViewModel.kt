package com.multimediadev.phone.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.multimediadev.phone.network.TabletClientRepository
import com.multimediadev.shared.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PhoneUiState(
    val ipAddress: String = "192.168.1.45",
    val port: Int = 8765,
    val connected: Boolean = false,
    val dryRunMode: Boolean = true,
    val language: AppLanguage = AppLanguage.FR,
    val darkTheme: Boolean = false,
    val customAppPackage: String = "com.waze",
    val gpsLatitude: Double = 36.75377,
    val gpsLongitude: Double = 3.05876,
    val detectedNodes: List<DetectedUiNode> = emptyList(),
    val history: List<CommandLogEntry> = emptyList(),
    val vehicles: List<VehicleRange> = listOf(
        VehicleRange("geely-coolray-supermax", "Geely", "Coolray Super Max", "SX11 ac8257", "2025-2026", "1920x720", "Android 9", "ac8257"),
        VehicleRange("changan-cs55-plus", "Changan", "CS55 Plus", "Luxury", "2024-2026", "1920x720", "Android 11", "InCall OS"),
        VehicleRange("jetour-dashing", "Jetour", "Dashing", "Flagship", "2024-2026", "1920x1080", "Android 11", "Jetour OS")
    ),
    val selectedVehicleId: String = "geely-coolray-supermax"
)

class PhoneClientViewModel : ViewModel() {
    private val repository = TabletClientRepository()
    private val _uiState = MutableStateFlow(PhoneUiState())
    val uiState: StateFlow<PhoneUiState> = _uiState.asStateFlow()

    fun updateConnection(ip: String, port: Int) {
        _uiState.update { it.copy(ipAddress = ip, port = port) }
    }

    fun selectVehicle(id: String) {
        _uiState.update { it.copy(selectedVehicleId = id) }
    }

    fun addVehicle(vehicle: VehicleRange) {
        _uiState.update { it.copy(vehicles = it.vehicles + vehicle, selectedVehicleId = vehicle.id) }
    }

    fun testConnection() {
        viewModelScope.launch {
            val state = _uiState.value
            val ok = repository.pingTablet(state.ipAddress, state.port)
            _uiState.update { it.copy(connected = ok) }
        }
    }

    fun toggleDryRun() {
        _uiState.update { it.copy(dryRunMode = !it.dryRunMode) }
    }

    fun setLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(language = lang) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun executeAction(actionId: String, params: Map<String, String> = emptyMap()) {
        viewModelScope.launch {
            val state = _uiState.value
            val req = CommandRequest(
                requestId = UUID.randomUUID().toString(),
                actionId = actionId,
                dryRun = state.dryRunMode,
                parameters = params
            )
            val response = repository.sendCommand(state.ipAddress, state.port, req)
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            val log = CommandLogEntry(
                timestamp = timeStr,
                actionId = actionId,
                strategy = response.strategyUsed?.name ?: if (response.dryRun) "DRY_RUN" else "NONE",
                status = response.status,
                dryRun = response.dryRun,
                detail = response.message
            )
            _uiState.update {
                it.copy(
                    detectedNodes = if (response.detectedNodes.isNotEmpty()) response.detectedNodes else it.detectedNodes,
                    history = listOf(log) + it.history.take(50)
                )
            }
        }
    }
}
