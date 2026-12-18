package com.chuica.catalogo.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Cliente mínimo de Supabase Realtime (WebSocket) para escuchar cambios en las
 * tablas del catálogo. Cuando el dashboard crea, edita o borra un dulce,
 * categoría, tipo, marca o banner, Supabase avisa por aquí y la app sincroniza
 * de inmediato (sin esperar los 30 segundos del refresco automático).
 *
 * Si Realtime no está disponible (sin internet, publicación no configurada,
 * etc.) se reintenta con espera creciente y la app sigue funcionando con la
 * sincronización periódica normal.
 */
class SupabaseRealtimeClient(
    private val baseUrl: String,
    private val apiKey: String,
) {
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /** Emite cuando hay cambios en el catálogo (con un pequeño debounce). */
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()
    private val refCounter = AtomicInteger(0)

    @Volatile
    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var debounceJob: Job? = null
    private var started = false
    private var attempts = 0

    fun start() {
        if (started || baseUrl.isBlank() || apiKey.isBlank()) return
        started = true
        connect()
    }

    fun stop() {
        started = false
        heartbeatJob?.cancel()
        reconnectJob?.cancel()
        webSocket?.close(1000, "bye")
        webSocket = null
        _connected.value = false
    }

    private fun websocketUrl(): String? {
        val base = baseUrl.trim().trimEnd('/')
        val wsBase = when {
            base.startsWith("https://", ignoreCase = true) ->
                "wss://" + base.substring("https://".length)
            base.startsWith("http://", ignoreCase = true) ->
                "ws://" + base.substring("http://".length)
            else -> return null
        }
        return (wsBase + "/realtime/v1/websocket")
            .toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("apikey", apiKey)
            ?.addQueryParameter("vsn", "1.0.0")
            ?.build()
            ?.toString()
    }

    private fun connect() {
        if (!started) return
        val url = websocketUrl() ?: return
        val request = Request.Builder().url(url).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                sendJoin(webSocket)
                startHeartbeat()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleMessage(webSocket, text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onDisconnected()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onDisconnected()
            }
        })
    }

    private fun sendJoin(socket: WebSocket) {
        val tables = listOf("products", "categories", "candy_types", "brands", "banners")
        val postgresChanges = JSONArray()
        tables.forEach { table ->
            postgresChanges.put(
                JSONObject()
                    .put("event", "*")
                    .put("schema", "public")
                    .put("table", table)
            )
        }
        val payload = JSONObject().put(
            "config",
            JSONObject()
                .put("postgres_changes", postgresChanges)
                .put("private", false)
        )
        val join = JSONObject()
            .put("topic", TOPIC)
            .put("event", "phx_join")
            .put("payload", payload)
            .put("ref", nextRef())
        socket.send(join.toString())
    }

    private fun handleMessage(socket: WebSocket, text: String) {
        val message = try {
            JSONObject(text)
        } catch (_: Exception) {
            return
        }
        when (message.optString("event")) {
            "phx_reply" -> {
                val status = message.optJSONObject("payload")?.optString("status")
                if (status == "ok") {
                    attempts = 0
                    _connected.value = true
                    // Tras conectar o reconectar se sincroniza para no perder cambios.
                    notifyChange()
                }
            }

            "postgres_changes" -> notifyChange()

            "phx_error", "phx_close" -> {
                _connected.value = false
                socket.close(1000, null)
            }
        }
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (true) {
                delay(20_000L)
                val socket = webSocket ?: break
                val heartbeat = JSONObject()
                    .put("topic", "phoenix")
                    .put("event", "heartbeat")
                    .put("payload", JSONObject())
                    .put("ref", nextRef())
                socket.send(heartbeat.toString())
            }
        }
    }

    private fun onDisconnected() {
        _connected.value = false
        heartbeatJob?.cancel()
        if (!started) return
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            attempts += 1
            val waitMs = (2_000L shl (attempts - 1).coerceAtMost(4)).coerceAtMost(30_000L)
            delay(waitMs)
            if (started) connect()
        }
    }

    private fun notifyChange() {
        if (debounceJob?.isActive == true) return
        debounceJob = scope.launch {
            // Pequeña espera para agrupar varios cambios seguidos en una sola sincronización.
            delay(400L)
            _changes.tryEmit(Unit)
        }
    }

    private fun nextRef(): String = refCounter.incrementAndGet().toString()

    private companion object {
        const val TOPIC = "realtime:public:chuica-catalog"
    }
}
