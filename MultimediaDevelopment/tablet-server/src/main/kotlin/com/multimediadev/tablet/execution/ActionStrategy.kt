package com.multimediadev.tablet.execution

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.multimediadev.shared.CommandRequest
import com.multimediadev.shared.CommandResponse
import com.multimediadev.shared.CommandStatus
import com.multimediadev.shared.ExecutionStrategy
import com.multimediadev.tablet.service.HeadUnitAccessibilityService
import kotlinx.serialization.Serializable

@Serializable
data class ActionConfigEntry(
    val id: String,
    val stability: String,
    val strategies: List<ExecutionStrategy>,
    val targetPackage: String? = null,
    val targetActivity: String? = null,
    val uiResourceId: String? = null,
    val uiText: String? = null,
    val tapCoordinates: TapPoint? = null,
    val shellCommand: String? = null,
    val broadcastAction: String? = null,
    val requiresPrivilegeNote: String? = null,
    val enabled: Boolean = true
)

@Serializable
data class TapPoint(val x: Float, val y: Float)

interface ActionStrategyHandler {
    val strategy: ExecutionStrategy
    fun execute(context: Context, config: ActionConfigEntry, request: CommandRequest): CommandResponse
}

/**
 * Stratégie 1 (la moins invasive) : lancement d'Intent ou des applications Simba/SuperMax/Android.
 */
class IntentStrategyHandler : ActionStrategyHandler {
    override val strategy = ExecutionStrategy.INTENT

    override fun execute(context: Context, config: ActionConfigEntry, request: CommandRequest): CommandResponse {
        return try {
            val intent = when (config.id) {
                "OPEN_SETTINGS" -> Intent(Settings.ACTION_SETTINGS)
                "OPEN_CLIMATE" -> {
                    // Tente les packages Simba/SuperMax détectés sur ac8257_demo
                    findFirstLaunchableIntent(
                        context,
                        listOf("com.simba.aircondition", "supermax.overlay.com.simba.aircondition")
                    ) ?: return CommandResponse(request.requestId, config.id, CommandStatus.SCREEN_NOT_FOUND, strategy, message = "Package climatisation Simba introuvable sur cet appareil")
                }
                "OPEN_VEHICLE_SETTINGS" -> {
                    findFirstLaunchableIntent(
                        context,
                        listOf("com.simba.vehiclesettings", "supermax.overlay.com.simba.vehiclesettings")
                    ) ?: return CommandResponse(request.requestId, config.id, CommandStatus.SCREEN_NOT_FOUND, strategy, message = "Package réglages véhicule Simba introuvable")
                }
                "LAUNCH_APP" -> {
                    val pkg = request.parameters["packageName"] ?: config.targetPackage
                        ?: return CommandResponse(request.requestId, config.id, CommandStatus.FAILED, strategy, message = "Package manquant")
                    context.packageManager.getLaunchIntentForPackage(pkg)
                        ?: return CommandResponse(request.requestId, config.id, CommandStatus.SCREEN_NOT_FOUND, strategy, message = "Application introuvable: $pkg")
                }
                else -> {
                    val pkg = config.targetPackage ?: return CommandResponse(request.requestId, config.id, CommandStatus.ACTION_NOT_SUPPORTED, strategy)
                    if (!config.targetActivity.isNullOrBlank()) {
                        Intent().setClassName(pkg, config.targetActivity)
                    } else {
                        context.packageManager.getLaunchIntentForPackage(pkg)
                            ?: return CommandResponse(request.requestId, config.id, CommandStatus.SCREEN_NOT_FOUND, strategy)
                    }
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            CommandResponse(request.requestId, config.id, CommandStatus.SUCCESS, strategy, message = "Intent lancé avec succès")
        } catch (e: SecurityException) {
            CommandResponse(request.requestId, config.id, CommandStatus.PERMISSION_REQUIRED, strategy, message = "Activité protégée par le constructeur: ${e.message}")
        } catch (e: Exception) {
            CommandResponse(request.requestId, config.id, CommandStatus.SCREEN_NOT_FOUND, strategy, message = e.message ?: "Écran introuvable")
        }
    }

    private fun findFirstLaunchableIntent(context: Context, packages: List<String>): Intent? {
        for (pkg in packages) {
            val found = context.packageManager.getLaunchIntentForPackage(pkg)
            if (found != null) return found
        }
        return null
    }
}

/**
 * Stratégie 2 : lecture et interaction UI via AccessibilityService (sans root).
 */
class AccessibilityStrategyHandler : ActionStrategyHandler {
    override val strategy = ExecutionStrategy.ACCESSIBILITY

    override fun execute(context: Context, config: ActionConfigEntry, request: CommandRequest): CommandResponse {
        val service = HeadUnitAccessibilityService.instance
            ?: return CommandResponse(
                request.requestId,
                config.id,
                CommandStatus.PERMISSION_REQUIRED,
                strategy,
                message = "Activez le service d'accessibilité Multimedia development dans Paramètres > Accessibilité"
            )

        if (config.id == "INSPECT_SCREEN_UI") {
            val nodes = service.readCurrentScreenNodes()
            return CommandResponse(
                requestId = request.requestId,
                actionId = config.id,
                status = CommandStatus.SUCCESS,
                strategyUsed = strategy,
                message = "${nodes.size} éléments détectés à l'écran",
                detectedNodes = nodes
            )
        }

        val clickedByNode = service.clickNodeByIdOrText(config.uiResourceId, config.uiText)
        if (clickedByNode) {
            return CommandResponse(request.requestId, config.id, CommandStatus.SUCCESS, strategy, message = "Clic Accessibility réussi")
        }

        val coords = config.tapCoordinates
        if (coords != null && service.tapAtCoordinates(coords.x, coords.y)) {
            return CommandResponse(request.requestId, config.id, CommandStatus.SUCCESS, strategy, message = "Appui gestuel (${coords.x}, ${coords.y}) envoyé")
        }

        return CommandResponse(request.requestId, config.id, CommandStatus.SCREEN_NOT_FOUND, strategy, message = "Élément UI non trouvé sur l'écran courant")
    }
}

/**
 * Stratégie 3 : commandes shell internes sûres (liste blanche stricte, sans root).
 */
class SafeShellStrategyHandler : ActionStrategyHandler {
    override val strategy = ExecutionStrategy.SHELL

    private val allowedPrefixes = listOf("am start ", "input tap ", "dumpsys window")

    override fun execute(context: Context, config: ActionConfigEntry, request: CommandRequest): CommandResponse {
        val cmd = config.shellCommand
            ?: return CommandResponse(request.requestId, config.id, CommandStatus.ACTION_NOT_SUPPORTED, strategy)

        if (allowedPrefixes.none { cmd.startsWith(it) }) {
            return CommandResponse(request.requestId, config.id, CommandStatus.PERMISSION_REQUIRED, strategy, message = "Commande shell hors liste blanche")
        }

        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            val exitCode = process.waitFor()
            if (exitCode == 0) {
                CommandResponse(request.requestId, config.id, CommandStatus.SUCCESS, strategy, message = "Commande shell exécutée")
            } else {
                CommandResponse(request.requestId, config.id, CommandStatus.PERMISSION_REQUIRED, strategy, message = "Shell refusé (code $exitCode)")
            }
        } catch (e: Exception) {
            CommandResponse(request.requestId, config.id, CommandStatus.FAILED, strategy, message = e.message ?: "Erreur shell")
        }
    }
}
