package com.multimediadev.tablet.execution

import android.content.Context
import com.multimediadev.shared.CommandRequest
import com.multimediadev.shared.CommandResponse
import com.multimediadev.shared.CommandStatus
import com.multimediadev.shared.ExecutionStrategy
import com.multimediadev.tablet.logging.CommandLogger
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ActionsConfigFile(
    val actions: List<ActionConfigEntry> = emptyList()
)

class ActionExecutor(
    private val context: Context,
    private val logger: CommandLogger
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val strategies: Map<ExecutionStrategy, ActionStrategyHandler> = mapOf(
        ExecutionStrategy.INTENT to IntentStrategyHandler(),
        ExecutionStrategy.ACCESSIBILITY to AccessibilityStrategyHandler(),
        ExecutionStrategy.SHELL to SafeShellStrategyHandler()
    )

    private val actionMap: Map<String, ActionConfigEntry> by lazy {
        val raw = context.assets.open("actions_config.json").bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<ActionsConfigFile>(raw)
        parsed.actions.associateBy { it.id }
    }

    fun executeCommand(request: CommandRequest): CommandResponse {
        val start = System.currentTimeMillis()
        val config = actionMap[request.actionId]
            ?: return finalizeResponse(
                CommandResponse(request.requestId, request.actionId, CommandStatus.ACTION_NOT_SUPPORTED, message = "Action inconnue"),
                request,
                start
            )

        if (!config.enabled) {
            return finalizeResponse(
                CommandResponse(
                    request.requestId,
                    request.actionId,
                    CommandStatus.PERMISSION_REQUIRED,
                    message = config.requiresPrivilegeNote ?: "Action désactivée par sécurité"
                ),
                request,
                start
            )
        }

        if (request.dryRun) {
            val pctInfo = request.parameters["percent"]?.let { " | ouverture=$it%" } ?: ""
            val preview = "SIMULATION (Dry-Run) : stratégie=${config.strategies.firstOrNull()}, cible=${config.targetPackage ?: config.uiResourceId ?: "N/A"}$pctInfo"
            return finalizeResponse(
                CommandResponse(
                    requestId = request.requestId,
                    actionId = request.actionId,
                    status = CommandStatus.SUCCESS,
                    strategyUsed = config.strategies.firstOrNull(),
                    dryRun = true,
                    message = preview
                ),
                request,
                start
            )
        }

        var lastResponse: CommandResponse? = null
        for (strategyType in config.strategies) {
            val handler = strategies[strategyType] ?: continue
            val res = handler.execute(context, config, request)
            lastResponse = res
            if (res.status == CommandStatus.SUCCESS) {
                return finalizeResponse(res, request, start)
            }
        }

        val fallback = lastResponse ?: CommandResponse(
            request.requestId,
            request.actionId,
            CommandStatus.ACTION_NOT_SUPPORTED,
            message = config.requiresPrivilegeNote ?: "Aucune stratégie disponible"
        )
        return finalizeResponse(fallback, request, start)
    }

    private fun finalizeResponse(response: CommandResponse, request: CommandRequest, startMs: Long): CommandResponse {
        val elapsed = System.currentTimeMillis() - startMs
        val finalResp = response.copy(executionTimeMs = elapsed)
        logger.record(
            actionId = request.actionId,
            strategy = finalResp.strategyUsed?.name ?: "NONE",
            status = finalResp.status,
            dryRun = request.dryRun,
            detail = finalResp.message
        )
        return finalResp
    }
}
