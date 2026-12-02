package com.multimediadev.tablet.logging

import com.multimediadev.shared.CommandLogEntry
import com.multimediadev.shared.CommandStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CommandLogger {
    private val _logs = MutableStateFlow<List<CommandLogEntry>>(emptyList())
    val logs: StateFlow<List<CommandLogEntry>> = _logs.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun record(
        actionId: String,
        strategy: String,
        status: CommandStatus,
        dryRun: Boolean,
        detail: String
    ) {
        val entry = CommandLogEntry(
            timestamp = timeFormat.format(Date()),
            actionId = actionId,
            strategy = if (dryRun) "DRY_RUN" else strategy,
            status = status,
            dryRun = dryRun,
            detail = detail
        )
        _logs.value = listOf(entry) + _logs.value.take(99)
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
