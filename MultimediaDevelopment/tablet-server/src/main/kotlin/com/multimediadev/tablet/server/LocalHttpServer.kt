package com.multimediadev.tablet.server

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.multimediadev.shared.CommandRequest
import com.multimediadev.shared.CommandResponse
import com.multimediadev.shared.CommandStatus
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * Serveur HTTP/JSON local léger basé sur ServerSocket Java standard.
 * Fonctionne 100% hors-ligne sur Wi-Fi local (tablette auto OU 2e téléphone Android pour vos tests).
 */
class LocalHttpServer(
    private val context: Context,
    private var port: Int = 8765,
    private val onCommandReceived: suspend (CommandRequest) -> CommandResponse
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null

    fun start(scope: CoroutineScope, newPort: Int = port): Boolean {
        stop()
        port = newPort
        return try {
            serverSocket = ServerSocket(port)
            registerNsdService(port)
            serverJob = scope.launch(Dispatchers.IO) {
                while (isActive && serverSocket?.isClosed == false) {
                    val client = runCatching { serverSocket?.accept() }.getOrNull() ?: break
                    launch { handleClient(client) }
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun stop() {
        unregisterNsdService()
        serverJob?.cancel()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private suspend fun handleClient(socket: Socket) = withContext(Dispatchers.IO) {
        socket.use { client ->
            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
            val writer = PrintWriter(client.getOutputStream(), true)

            val requestLine = reader.readLine() ?: return@withContext
            var contentLength = 0
            while (true) {
                val header = reader.readLine() ?: break
                if (header.isEmpty()) break
                if (header.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = header.substringAfter(":").trim().toIntOrNull() ?: 0
                }
            }

            if (requestLine.startsWith("GET /ping")) {
                val body = """{"status":"ONLINE","app":"Multimedia development","port":$port}"""
                sendHttpResponse(writer, 200, body)
                return@withContext
            }

            if (requestLine.startsWith("POST /command") && contentLength > 0) {
                val buffer = CharArray(contentLength)
                reader.read(buffer, 0, contentLength)
                val rawJson = String(buffer)
                val response = try {
                    val req = json.decodeFromString<CommandRequest>(rawJson)
                    onCommandReceived(req)
                } catch (e: Exception) {
                    CommandResponse(
                        requestId = "invalid",
                        actionId = "UNKNOWN",
                        status = CommandStatus.FAILED,
                        message = "JSON invalide: ${e.message}"
                    )
                }
                sendHttpResponse(writer, 200, json.encodeToString(response))
                return@withContext
            }

            sendHttpResponse(writer, 404, """{"error":"Route inconnue"}""")
        }
    }

    private fun sendHttpResponse(writer: PrintWriter, code: Int, body: String) {
        val statusText = if (code == 200) "OK" else "Not Found"
        writer.print("HTTP/1.1 $code $statusText\r\n")
        writer.print("Content-Type: application/json; charset=utf-8\r\n")
        writer.print("Content-Length: ${body.toByteArray(Charsets.UTF_8).size}\r\n")
        writer.print("Connection: close\r\n\r\n")
        writer.print(body)
        writer.flush()
    }

    private fun registerNsdService(servicePort: Int) {
        nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = "MultimediaDev_CoolraySuper Max"
            serviceType = "_multimediadev._tcp."
            port = servicePort
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {}
            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching {
            nsdManager?.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        registrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        registrationListener = null
    }

    fun getLocalIpAddress(): String {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
        for (intf in interfaces) {
            for (addr in intf.inetAddresses) {
                if (!addr.isLoopbackAddress && addr is Inet4Address) {
                    return addr.hostAddress ?: "127.0.0.1"
                }
            }
        }
        return "127.0.0.1"
    }
}
