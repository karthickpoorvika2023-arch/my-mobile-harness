package com.jarves.mh.runtime

import android.content.Context
import com.jarves.mh.model.ChangeItem
import com.jarves.mh.model.ChatMessage
import com.jarves.mh.model.ProjectKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.RuntimeEvent
import com.jarves.mh.model.ToolRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class FreeLlmHealth(
    val online: Boolean,
    val modelCount: Int = 0,
    val message: String,
)

object FreeLlmSetupGuide {
    const val REPO_URL = "https://github.com/tashfeenahmed/freellmapi.git"
    const val DEFAULT_API_BASE = "http://127.0.0.1:3001/v1"
    const val DEFAULT_DASHBOARD_URL = "http://localhost:5173"
    const val DEFAULT_MODEL = "auto"
    const val SETUP_COMMAND =
        "git clone https://github.com/tashfeenahmed/freellmapi.git && cd freellmapi && npm install --no-audit --no-fund && npm run dev"
    val BUILT_IN_MODELS = listOf("auto", "fusion")

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return DEFAULT_API_BASE
        return when {
            trimmed.endsWith("/chat/completions") -> trimmed.removeSuffix("/chat/completions")
            trimmed.endsWith("/v1") -> trimmed
            else -> "$trimmed/v1"
        }
    }

    suspend fun checkHealth(baseUrl: String, apiKey: String): FreeLlmHealth = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
        val endpoint = "$normalized/models"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_500
                readTimeout = 4_500
                val key = apiKey.trim()
                if (key.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $key")
                }
            }
            val code = connection.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            if (code in 200..299) {
                val count = runCatching {
                    JSONObject(body).optJSONArray("data")?.length() ?: 0
                }.getOrDefault(0)
                FreeLlmHealth(
                    online = true,
                    modelCount = count,
                    message = if (count > 0) {
                        "Router online · $count models ready"
                    } else {
                        "Router online · add free provider keys in dashboard"
                    },
                )
            } else if (code == 401 || code == 403) {
                FreeLlmHealth(
                    online = true,
                    modelCount = 0,
                    message = "Router online · check Unified API key (HTTP $code)",
                )
            } else {
                FreeLlmHealth(
                    online = false,
                    modelCount = 0,
                    message = "Router returned HTTP $code",
                )
            }
        } catch (_: ConnectException) {
            FreeLlmHealth(
                online = false,
                modelCount = 0,
                message = "Router not running at $normalized",
            )
        } catch (error: Throwable) {
            FreeLlmHealth(
                online = false,
                modelCount = 0,
                message = error.message?.takeIf(String::isNotBlank) ?: "Unable to reach $normalized",
            )
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}

/**
 * Built-in bridge for FreeLLMAPI (https://github.com/tashfeenahmed/freellmapi).
 * Connects directly to a local or LAN OpenAI-compatible FreeLLMAPI router
 * (default http://127.0.0.1:3001/v1) that pools free tiers from Google AI Studio,
 * Groq, Mistral, Cerebras, NVIDIA NIM, OpenRouter, Cloudflare, and more.
 * Zero binary downloads required inside the APK and keeps ChatGPT / Antigravity untouched.
 */
class FreeLlmRuntimeBridge(
    private val context: Context,
    private val apiKey: () -> String?,
) : RuntimeBridge {
    private val eventBus = MutableSharedFlow<RuntimeEvent>(extraBufferCapacity = 128)
    override val events: Flow<RuntimeEvent> = eventBus
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeConnections = ConcurrentHashMap<String, HttpURLConnection>()

    override suspend fun startSession(
        projectId: String,
        projectSlug: String,
        projectKind: ProjectKind,
        prompt: String,
        conversationHistory: List<ChatMessage>,
        provider: ProviderProfile,
        selectedSkill: String?,
    ): String {
        val sessionId = UUID.randomUUID().toString()
        return startSessionWithId(sessionId, projectId, projectSlug, projectKind, prompt, conversationHistory, provider, selectedSkill)
    }

    override suspend fun startSessionWithId(
        sessionId: String,
        projectId: String,
        projectSlug: String,
        projectKind: ProjectKind,
        prompt: String,
        conversationHistory: List<ChatMessage>,
        provider: ProviderProfile,
        selectedSkill: String?,
    ): String = withContext(Dispatchers.IO) {
        eventBus.emit(RuntimeEvent.SessionStarted(sessionId))
        val key = apiKey()?.trim().orEmpty().ifBlank { "no-key-required" }
        val model = provider.model.trim().ifBlank { FreeLlmSetupGuide.DEFAULT_MODEL }
        val baseUrl = FreeLlmSetupGuide.normalizeBaseUrl(provider.resolvedBaseUrl)
        val endpoint = "$baseUrl/chat/completions"

        val job = scope.launch {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(endpoint)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 120_000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $key")
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "text/event-stream")
                }
                activeConnections[sessionId] = connection

                val messagesArray = JSONArray().apply {
                    put(
                        JSONObject()
                            .put("role", "system")
                            .put(
                                "content",
                                "You are a helpful coding assistant routed via FreeLLMAPI inside MH Custom workspace for project '$projectSlug'. Answer clearly and concisely.",
                            ),
                    )
                    conversationHistory.takeLast(24).forEach { msg ->
                        if (msg.text.isNotBlank()) {
                            put(
                                JSONObject()
                                    .put("role", if (msg.fromUser) "user" else "assistant")
                                    .put("content", msg.text),
                            )
                        }
                    }
                    val lastUserText = conversationHistory.lastOrNull { it.fromUser }?.text.orEmpty()
                    if (prompt.isNotBlank() && prompt.trim() != lastUserText.trim()) {
                        put(JSONObject().put("role", "user").put("content", prompt))
                    }
                }

                val payload = JSONObject()
                    .put("model", model)
                    .put("stream", true)
                    .put("messages", messagesArray)
                    .toString()

                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }

                val statusCode = connection.responseCode
                if (statusCode !in 200..299) {
                    val errorBody = runCatching {
                        connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                    val message = parseFreeLlmError(errorBody, statusCode, endpoint)
                    eventBus.emit(RuntimeEvent.SessionFailed(sessionId, message))
                    return@launch
                }

                BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        if (data.isBlank()) continue
                        val delta = runCatching {
                            val obj = JSONObject(data)
                            val choices = obj.optJSONArray("choices") ?: return@runCatching ""
                            val first = choices.optJSONObject(0) ?: return@runCatching ""
                            first.optJSONObject("delta")?.optString("content").orEmpty()
                        }.getOrDefault("")
                        if (delta.isNotEmpty()) {
                            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, delta))
                        }
                    }
                }
                eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
            } catch (_: CancellationException) {
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
            } catch (_: ConnectException) {
                eventBus.emit(
                    RuntimeEvent.SessionFailed(
                        sessionId,
                        "FreeLLMAPI router is not running at $baseUrl. Start it in Terminal or Termux first.",
                    ),
                )
            } catch (error: Throwable) {
                val msg = error.message?.takeIf(String::isNotBlank) ?: "FreeLLMAPI request failed."
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, msg))
            } finally {
                activeConnections.remove(sessionId)
                activeJobs.remove(sessionId)
                runCatching { connection?.disconnect() }
            }
        }
        activeJobs[sessionId] = job
        sessionId
    }

    override suspend fun respondToApproval(request: ToolRequest, approved: Boolean) = Unit

    override suspend fun stopSession(sessionId: String) {
        activeConnections.remove(sessionId)?.let { conn ->
            runCatching { conn.disconnect() }
        }
        activeJobs.remove(sessionId)?.cancel()
        eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
    }

    override suspend fun stopActiveSession() {
        activeJobs.keys.toList().forEach { id -> stopSession(id) }
    }

    override suspend fun undoLastChanges(projectId: String): Boolean = false

    override suspend fun acceptLastChanges(projectId: String) = Unit

    override suspend fun loadPendingChanges(projectId: String): List<ChangeItem> = emptyList()

    override suspend fun undoFileChange(projectId: String, path: String): Boolean = false

    override suspend fun acceptFileChange(projectId: String, path: String): Boolean = false

    private fun parseFreeLlmError(body: String, statusCode: Int, endpoint: String): String {
        val parsed = runCatching {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { obj.optString("message") }
        }.getOrDefault("").trim()
        return when {
            parsed.isNotBlank() -> parsed
            statusCode == 401 -> "Invalid FreeLLMAPI Unified API key. Copy it from the dashboard Keys page."
            statusCode == 404 -> "Endpoint not found ($endpoint). Make sure Base URL ends with /v1."
            statusCode == 429 -> "All pooled free providers hit rate limits. Add more free keys in FreeLLMAPI."
            else -> "FreeLLMAPI error (HTTP $statusCode)"
        }
    }
}
