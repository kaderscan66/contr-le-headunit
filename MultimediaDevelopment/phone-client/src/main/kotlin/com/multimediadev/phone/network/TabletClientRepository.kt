package com.multimediadev.phone.network

import com.multimediadev.shared.CommandRequest
import com.multimediadev.shared.CommandResponse
import com.multimediadev.shared.CommandStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

class TabletClientRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun pingTablet(ip: String, port: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL("http://$ip:$port/ping").openConnection() as HttpURLConnection
            conn.connectTimeout = 1500
            conn.readTimeout = 1500
            conn.requestMethod = "GET"
            conn.responseCode == 200
        }.getOrDefault(false)
    }

    suspend fun sendCommand(ip: String, port: Int, request: CommandRequest): CommandResponse = withContext(Dispatchers.IO) {
        try {
            val url = URL("http://$ip:$port/command")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2500
                readTimeout = 3500
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            val payload = json.encodeToString(request)
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            json.decodeFromString<CommandResponse>(body)
        } catch (e: Exception) {
            CommandResponse(
                requestId = request.requestId,
                actionId = request.actionId,
                status = CommandStatus.FAILED,
                message = "Erreur réseau Wi-Fi : ${e.message}"
            )
        }
    }
}
