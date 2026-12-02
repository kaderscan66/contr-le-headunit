package com.multimediadev.tablet.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.multimediadev.shared.AppLanguage
import com.multimediadev.shared.AppStrings
import com.multimediadev.shared.CommandLogEntry
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TabletServerScreen(
    uiState: TabletUiState,
    logs: List<CommandLogEntry>,
    onToggleServer: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit
) {
    var currentDateTime by remember { mutableStateOf("") }
    LaunchedEffect(uiState.language) {
        val locale = Locale(uiState.language.code)
        val fmt = SimpleDateFormat("EEEE dd MMM yyyy · HH:mm:ss", locale)
        while (true) {
            currentDateTime = fmt.format(Date())
            delay(1000L)
        }
    }

    val direction = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val selectedVehicle = uiState.vehicles.firstOrNull { it.id == uiState.selectedVehicleId }

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(colorScheme = if (uiState.darkTheme) darkColorScheme() else lightColorScheme()) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(AppStrings.appTitle() + " (App B)", style = MaterialTheme.typography.headlineSmall)
                            Text(currentDateTime, style = MaterialTheme.typography.bodyMedium)
                            selectedVehicle?.let {
                                Text("${it.brand} ${it.model} · ${it.trim}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = uiState.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.name) }
                                )
                            }
                            OutlinedButton(onClick = onToggleTheme) {
                                Text(if (uiState.darkTheme) "Simple" else "Sombre")
                            }
                        }
                    }

                    if (uiState.isPhoneTestDevice) {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Text(
                                "Mode Test 2 Téléphones actif sur ${uiState.deviceModel}. Saisissez l'IP ci-dessous dans l'application A.",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("IP Wi-Fi : ${uiState.localIp}:${uiState.port}")
                        Button(onClick = onToggleServer) {
                            Text(if (uiState.serverRunning) "Arrêter Serveur" else "Démarrer Serveur")
                        }
                    }

                    Text("Journal des commandes (${logs.size})", style = MaterialTheme.typography.titleMedium)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(logs) { log ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.timestamp} — ${log.actionId} [${log.status}]")
                                    Text("Stratégie: ${log.strategy} | ${log.detail}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
