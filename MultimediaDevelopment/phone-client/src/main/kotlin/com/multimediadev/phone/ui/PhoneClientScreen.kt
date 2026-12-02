package com.multimediadev.phone.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.multimediadev.phone.viewmodel.PhoneUiState
import com.multimediadev.shared.AppLanguage
import com.multimediadev.shared.AppStrings
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhoneClientScreen(
    state: PhoneUiState,
    onIpChange: (String, Int) -> Unit,
    onTestConnect: () -> Unit,
    onToggleDryRun: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onSelectVehicle: (String) -> Unit,
    onExecuteAction: (String, Map<String, String>) -> Unit
) {
    val context = LocalContext.current
    var dateTime by remember { mutableStateOf("") }
    LaunchedEffect(state.language) {
        val fmt = SimpleDateFormat("EEE dd MMM yyyy · HH:mm:ss", Locale(state.language.code))
        while (true) {
            dateTime = fmt.format(Date())
            delay(1000L)
        }
    }

    val direction = if (state.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val activeVehicle = state.vehicles.firstOrNull { it.id == state.selectedVehicleId }

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(colorScheme = if (state.darkTheme) darkColorScheme() else lightColorScheme()) {
            Surface(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(AppStrings.appTitle() + " (App A)", style = MaterialTheme.typography.headlineSmall)
                        Text(dateTime, style = MaterialTheme.typography.bodySmall)
                        activeVehicle?.let {
                            Text("${it.brand} ${it.model} · ${it.trim}", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Sélecteur rapide Geely / Changan / Jetour
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.vehicles.forEach { v ->
                                FilterChip(
                                    selected = v.id == state.selectedVehicleId,
                                    onClick = { onSelectVehicle(v.id) },
                                    label = { Text("${v.brand} ${v.model}") }
                                )
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = state.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.name) }
                                )
                            }
                            OutlinedButton(onClick = onToggleTheme) {
                                Text(if (state.darkTheme) "Simple" else "Sombre")
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = state.ipAddress,
                            onValueChange = { onIpChange(it, state.port) },
                            label = { Text("IP Tablette / Téléphone B") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onTestConnect) {
                                Text(AppStrings.connectLabel(state.language))
                            }
                            FilterChip(
                                selected = state.dryRunMode,
                                onClick = onToggleDryRun,
                                label = { Text(AppStrings.safeTestModeLabel(state.language)) }
                            )
                        }
                    }

                    item {
                        Text("Actions v1.0 (Stables)", style = MaterialTheme.typography.titleMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onExecuteAction("OPEN_SETTINGS", emptyMap()) }, modifier = Modifier.fillMaxWidth()) {
                                Text(AppStrings.openSettingsLabel(state.language))
                            }
                            Button(onClick = { onExecuteAction("OPEN_CLIMATE", emptyMap()) }, modifier = Modifier.fillMaxWidth()) {
                                Text(AppStrings.openClimateLabel(state.language))
                            }
                            Button(onClick = { onExecuteAction("INSPECT_SCREEN_UI", emptyMap()) }, modifier = Modifier.fillMaxWidth()) {
                                Text(AppStrings.inspectScreenLabel(state.language))
                            }
                            Button(
                                onClick = { onExecuteAction("LAUNCH_APP", mapOf("packageName" to state.customAppPackage)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Raccourci : ${state.customAppPackage}")
                            }
                        }
                    }

                    // Contrôle des vitres par pourcentages prédéfinis : 30%, 60%, 95%
                    item {
                        Text("Vitres — Ouverture 30% / 60% / 95%", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(30, 60, 95).forEach { pct ->
                                OutlinedButton(
                                    onClick = {
                                        onExecuteAction(
                                            "WINDOW_CONTROL",
                                            mapOf("window" to "driver", "mode" to "OPEN_PERCENT", "percent" to pct.toString())
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Ouvrir $pct%")
                                }
                            }
                        }
                    }

                    // Localisation GPS & Ouverture directe dans l'application Google Maps du téléphone
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Localisation GPS véhicule", style = MaterialTheme.typography.titleSmall)
                                Text("Position : ${state.gpsLatitude}, ${state.gpsLongitude}")
                                Button(
                                    onClick = { openInGoogleMaps(context, state.gpsLatitude, state.gpsLongitude) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(AppStrings.openInMapsLabel(state.language))
                                }
                            }
                        }
                    }

                    item {
                        Text("Historique (${state.history.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(state.history) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${entry.timestamp} · ${entry.actionId} · ${entry.status}")
                                Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Ouvre la position exacte du véhicule directement dans Google Maps installé sur le téléphone.
 */
fun openInGoogleMaps(context: Context, lat: Double, lng: Double) {
    val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(Ma Voiture)")
    val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (mapsIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapsIntent)
    } else {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(webIntent)
    }
}
