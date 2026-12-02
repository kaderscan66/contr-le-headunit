package com.multimediadev.shared

import kotlinx.serialization.Serializable

/**
 * Statuts normalisés retournés par l'application B (Tablette / Téléphone de test) vers l'application A (Téléphone).
 */
@Serializable
enum class CommandStatus {
    SUCCESS,
    FAILED,
    SCREEN_NOT_FOUND,
    ACTION_NOT_SUPPORTED,
    PERMISSION_REQUIRED
}

/**
 * Stratégies d'exécution supportées par ordre de priorité (de la moins invasive à la plus avancée).
 */
@Serializable
enum class ExecutionStrategy {
    INTENT,
    SHELL,
    UI_AUTOMATOR,
    ACCESSIBILITY,
    BROADCAST
}

/**
 * Langues supportées par les deux applications (Français, Anglais, Arabe RTL).
 */
@Serializable
enum class AppLanguage(val code: String, val isRtl: Boolean) {
    FR("fr", false),
    EN("en", false),
    AR("ar", true)
}

/**
 * Représente une gamme de voiture (Geely, Changan, Jetour ou gamme personnalisée).
 */
@Serializable
data class VehicleRange(
    val id: String,
    val brand: String,
    val model: String,
    val trim: String,
    val year: String,
    val screenResolution: String,
    val androidVersion: String,
    val headUnitCode: String
)

/**
 * Requête envoyée par l'application A (téléphone) à l'application B (tablette) via Wi-Fi local.
 */
@Serializable
data class CommandRequest(
    val requestId: String,
    val actionId: String,
    val dryRun: Boolean = false,
    val parameters: Map<String, String> = emptyMap(),
    val timestampEpochMs: Long = System.currentTimeMillis()
)

/**
 * Élément d'interface détecté sur l'écran courant de la tablette.
 */
@Serializable
data class DetectedUiNode(
    val className: String,
    val text: String,
    val resourceId: String,
    val bounds: String,
    val clickable: Boolean
)

/**
 * Réponse retournée par le serveur de la tablette vers le téléphone.
 */
@Serializable
data class CommandResponse(
    val requestId: String,
    val actionId: String,
    val status: CommandStatus,
    val strategyUsed: ExecutionStrategy? = null,
    val dryRun: Boolean = false,
    val message: String = "",
    val detectedNodes: List<DetectedUiNode> = emptyList(),
    val executionTimeMs: Long = 0L
)

/**
 * Entrée de journalisation locale (horodatage, commande, stratégie, résultat, erreur).
 */
@Serializable
data class CommandLogEntry(
    val timestamp: String,
    val actionId: String,
    val strategy: String,
    val status: CommandStatus,
    val dryRun: Boolean,
    val detail: String
)

/**
 * Données GPS retournées par un accessoire GPS autonome (traceur LTE/MQTT/SMS).
 */
@Serializable
data class GpsLocationPayload(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val satellites: Int,
    val sourceProtocol: String,
    val updatedAtIso: String
)
