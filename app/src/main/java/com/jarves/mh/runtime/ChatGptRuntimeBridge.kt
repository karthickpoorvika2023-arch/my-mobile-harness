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
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight built-in ChatGPT (OpenAI API key) runtime bridge.
 * Requires zero binary downloads and no browser OAuth — connects immediately
 * once the user pastes an OpenAI API key (sk-...).
 * Supports concurrent independent sessions across multiple projects/chats.
 */
class ChatGptRuntimeBridge(
    private val context: Context,
    private val apiKey: () -> String?,
    private val reasoningEffort: () -> String = { "medium" },
) : RuntimeBridge {
    private val eventBus = MutableSharedFlow<RuntimeEvent>(extraBufferCapacity = 128)
    override val events: Flow<RuntimeEvent> = eventBus
    private val checkpoints = WorkspaceCheckpoints(context.filesDir, context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeConnections = ConcurrentHashMap<String, HttpURLConnection>()

    fun configureProjectRoot(projectId: String, rootPath: String) {
        checkpoints.configureProjectRoot(projectId, rootPath)
    }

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
        return startSessionWithId(sessionId, projectId, projectSlug, prompt, conversationHistory, provider)
    }

    suspend fun startSessionWithId(
        sessionId: String,
        projectId: String,
        projectSlug: String,
        prompt: String,
        conversationHistory: List<ChatMessage>,
        provider: ProviderProfile,
    ): String = withContext(Dispatchers.IO) {
        eventBus.emit(RuntimeEvent.SessionStarted(sessionId))
        val key = apiKey()?.trim().orEmpty()
        if (key.isEmpty()) {
            eventBus.emit(
                RuntimeEvent.SessionFailed(
                    sessionId,
                    "Add your OpenAI API key in Agent → ChatGPT to connect automatically.",
                ),
            )
            return@withContext sessionId
        }
        val model = provider.model.trim().ifBlank { "gpt-4.1" }
        val baseUrl = provider.baseUrl.trim().trimEnd('/').ifBlank { "https://api.openai.com/v1" }
        val endpoint = if (baseUrl.endsWith("/chat/completions")) baseUrl else "$baseUrl/chat/completions"

        val job = scope.launch {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(endpoint)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 20_000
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
                                "You are ChatGPT, a helpful coding assistant inside MH Custom mobile workspace for project '$projectSlug'. Answer clearly and concisely.",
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

                val payloadObj = JSONObject()
                    .put("model", model)
                    .put("stream", true)
                    .put("messages", messagesArray)
                if (supportsOpenAiReasoningEffort(model)) {
                    val mappedEffort = when (reasoningEffort().trim().lowercase()) {
                        "low" -> "low"
                        "medium" -> "medium"
                        "high", "xhigh" -> "high"
                        else -> "medium"
                    }
                    payloadObj.put("reasoning_effort", mappedEffort)
                }
                val payload = payloadObj.toString()

                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(payload)
                    writer.flush()
                }

                val statusCode = connection.responseCode
                if (statusCode !in 200..299) {
                    val errorBody = runCatching {
                        connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                    val message = parseOpenAiError(errorBody, statusCode)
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
            } catch (error: Throwable) {
                val msg = error.message?.takeIf(String::isNotBlank) ?: "ChatGPT request failed."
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

    private fun supportsOpenAiReasoningEffort(modelId: String): Boolean {
        val m = modelId.trim().lowercase()
        return m.startsWith("o1") || m.startsWith("o3") || m.startsWith("o4") || m.startsWith("gpt-5")
    }

    private fun parseOpenAiError(raw: String, statusCode: Int): String {
        val parsed = runCatching {
            JSONObject(raw).optJSONObject("error")?.optString("message")?.takeIf(String::isNotBlank)
        }.getOrNull()
        return parsed ?: when (statusCode) {
            401 -> "Invalid OpenAI API key. Please check your key in Agent → ChatGPT."
            429 -> "OpenAI rate limit or quota exceeded."
            else -> "OpenAI API returned HTTP $statusCode."
        }
    }
}
