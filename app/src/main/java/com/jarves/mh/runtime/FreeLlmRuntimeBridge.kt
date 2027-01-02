package com.jarves.mh.runtime

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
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

data class FreeLlmModelGroups(
    val freeModels: List<String>,
    val otherModels: List<String>,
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

    fun isLocalhostUrl(raw: String): Boolean {
        val normalized = normalizeBaseUrl(raw).lowercase()
        return normalized.startsWith("http://127.0.0.1") ||
            normalized.startsWith("http://localhost")
    }

    suspend fun checkHealth(baseUrl: String, apiKey: String): FreeLlmHealth = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
        val endpoint = "$normalized/models"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_000
                readTimeout = 4_000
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
                        "Router online · ready"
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

    suspend fun fetchModelIds(baseUrl: String, apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
        val endpoint = "$normalized/models"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_500
                readTimeout = 6_000
                val key = apiKey.trim()
                if (key.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $key")
                }
            }
            if (connection.responseCode !in 200..299) return@withContext BUILT_IN_MODELS
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONObject(body).optJSONArray("data") ?: return@withContext BUILT_IN_MODELS
            val fetched = buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optJSONObject(i)?.optString("id").orEmpty().trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
            (BUILT_IN_MODELS + fetched).distinct()
        } catch (_: Throwable) {
            BUILT_IN_MODELS
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}

/**
 * Silently manages a background FreeLLMAPI router process inside PRoot so users
 * never need to open Terminal or Browser just to chat with FreeLLM.
 * Does NOT set projectTerminalRunning — chatting stays completely unblocked.
 */
object FreeLlmServerManager {
    @Volatile
    private var serverProcess: Process? = null
    private val lock = Any()

    private fun findWorkspaceAndServerDir(filesDir: File): Pair<File, File>? {
        val workspacesRoot = File(filesDir, "workspaces")
        val children = workspacesRoot.listFiles() ?: return null
        for (workspace in children) {
            if (!workspace.isDirectory) continue
            val serverDir = File(workspace, "freellmapi/server")
            if (File(serverDir, "src/index.ts").isFile) {
                return workspace to serverDir
            }
        }
        return null
    }

    /** Reads unified_api_key directly from the user's local FreeLLMAPI SQLite DB if present. */
    fun readLocalUnifiedKey(filesDir: File): String? {
        val (_, serverDir) = findWorkspaceAndServerDir(filesDir) ?: return null
        val dbFile = File(serverDir, "data/freeapi.db")
        if (!dbFile.isFile) return null
        return runCatching {
            SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            ).use { db ->
                db.rawQuery(
                    "SELECT value FROM settings WHERE key = ? LIMIT 1",
                    arrayOf("unified_api_key"),
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)?.trim()?.takeIf(String::isNotBlank)
                    } else {
                        null
                    }
                }
            }
        }.getOrNull()
    }

    /** Reads active free/ready vs other/key-required model IDs from local FreeLLMAPI DB. */
    fun readGroupedModelsFromDb(filesDir: File): FreeLlmModelGroups? {
        val (_, serverDir) = findWorkspaceAndServerDir(filesDir) ?: return null
        val dbFile = File(serverDir, "data/freeapi.db")
        if (!dbFile.isFile) return null
        return runCatching {
            SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            ).use { db ->
                val activePlatforms = mutableSetOf<String>()
                db.rawQuery(
                    "SELECT DISTINCT platform FROM api_keys WHERE enabled = 1",
                    emptyArray(),
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        cursor.getString(0)?.trim()?.lowercase()?.takeIf(String::isNotBlank)?.let(activePlatforms::add)
                    }
                }
                // Learn which models recently succeeded vs repeatedly errored from FreeLLMAPI's own request log
                val recentlyWorking = LinkedHashSet<String>()
                val recentlyFailed = mutableSetOf<String>()
                runCatching {
                    db.rawQuery(
                        "SELECT requested_model, model_id, status FROM requests ORDER BY id DESC LIMIT 60",
                        emptyArray(),
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val req = cursor.getString(0)?.trim().orEmpty()
                            val mid = cursor.getString(1)?.trim().orEmpty()
                            val status = cursor.getString(2)?.trim()?.lowercase().orEmpty()
                            val key = req.ifEmpty { mid }
                            if (key.isEmpty()) continue
                            if (status == "success") {
                                recentlyWorking.add(key)
                            } else if (status == "error" && key !in recentlyWorking) {
                                recentlyFailed.add(key)
                            }
                        }
                    }
                }
                val fastVerifiedFree = LinkedHashSet<String>()
                fastVerifiedFree.addAll(FreeLlmSetupGuide.BUILT_IN_MODELS)
                val otherFree = LinkedHashSet<String>()
                val other = LinkedHashSet<String>()
                db.rawQuery(
                    "SELECT model_id, platform, paid_input_per_m, paid_output_per_m FROM models WHERE enabled = 1",
                    emptyArray(),
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val modelId = cursor.getString(0)?.trim().orEmpty()
                        if (modelId.isEmpty()) continue
                        val platform = cursor.getString(1)?.trim()?.lowercase().orEmpty()
                        val paidIn = if (cursor.isNull(2)) 0.0 else cursor.getDouble(2)
                        val paidOut = if (cursor.isNull(3)) 0.0 else cursor.getDouble(3)
                        val isPaid = paidIn > 0.0 || paidOut > 0.0
                        val isReadyFree = !isPaid && platform in activePlatforms && modelId !in recentlyFailed
                        if (isReadyFree && (modelId in recentlyWorking || platform == "kilo")) {
                            fastVerifiedFree.add(modelId)
                        } else if (isReadyFree && platform != "aihorde") {
                            otherFree.add(modelId)
                        } else {
                            other.add(modelId)
                        }
                    }
                }
                val free = LinkedHashSet<String>()
                free.addAll(fastVerifiedFree)
                free.addAll(otherFree.sorted())
                // Never list a model in both sections
                other.removeAll(free)
                FreeLlmModelGroups(
                    freeModels = free.toList(),
                    otherModels = other.toList().sorted(),
                )
            }
        }.getOrNull()
    }

    suspend fun fetchGroupedModels(
        baseUrl: String,
        apiKey: String,
        filesDir: File,
    ): FreeLlmModelGroups = withContext(Dispatchers.IO) {
        val dbGroups = readGroupedModelsFromDb(filesDir)
        if (dbGroups != null && (dbGroups.freeModels.size > 2 || dbGroups.otherModels.isNotEmpty())) {
            return@withContext dbGroups
        }
        val fetched = FreeLlmSetupGuide.fetchModelIds(baseUrl, apiKey)
        FreeLlmModelGroups(freeModels = fetched, otherModels = emptyList())
    }

    /**
     * Ensures the local FreeLLMAPI API router is reachable.
     * Reuses an already-running instance (e.g. from Terminal) or silently launches
     * `freellmapi/server` in PRoot without touching projectTerminalRunning.
     */
    suspend fun ensureRunning(
        baseUrl: String,
        apiKey: String,
        installer: RuntimeInstaller,
        filesDir: File,
    ): FreeLlmHealth = withContext(Dispatchers.IO) {
        val effectiveKey = apiKey.trim().ifBlank { readLocalUnifiedKey(filesDir).orEmpty() }
        val initial = FreeLlmSetupGuide.checkHealth(baseUrl, effectiveKey)
        if (initial.online) return@withContext initial

        if (!FreeLlmSetupGuide.isLocalhostUrl(baseUrl)) {
            return@withContext initial
        }
        if (!installer.isInstalled()) {
            return@withContext FreeLlmHealth(
                online = false,
                message = "Linux runtime not installed yet.",
            )
        }
        val (workspace, serverDir) = findWorkspaceAndServerDir(filesDir)
            ?: return@withContext FreeLlmHealth(
                online = false,
                message = "FreeLLMAPI folder not found in any workspace. Run setup command once in Terminal.",
            )
        val tsxCli = File(serverDir.parentFile, "node_modules/tsx/dist/cli.mjs")
        val launchCmd = if (tsxCli.isFile) {
            "cd /workspace/freellmapi/server && exec node ../node_modules/tsx/dist/cli.mjs src/index.ts"
        } else {
            "cd /workspace/freellmapi/server && exec npx tsx src/index.ts"
        }
        synchronized(lock) {
            val alive = runCatching { serverProcess?.isAlive == true }.getOrDefault(false)
            if (!alive) {
                runCatching {
                    val installed = installer.installedRuntime()
                    serverProcess = installer.process(
                        proot = installed.proot,
                        rootfs = installed.rootfs,
                        workspace = workspace,
                        environment = mapOf(
                            "PORT" to "3001",
                            "HOST" to "127.0.0.1",
                        ),
                        guestCommand = listOf("/usr/bin/bash", "-lc", launchCmd),
                        guestWorkspacePath = "/workspace",
                        emulateHardLinks = true,
                    )
                }.onFailure { err ->
                    return@withContext FreeLlmHealth(
                        online = false,
                        message = "Failed to auto-start FreeLLMAPI: ${err.message ?: err::class.java.simpleName}",
                    )
                }
            }
        }
        // Poll until ready (up to 35 seconds)
        repeat(35) {
            delay(1_000L)
            val health = FreeLlmSetupGuide.checkHealth(baseUrl, effectiveKey)
            if (health.online) return@withContext health
        }
        FreeLlmHealth(
            online = false,
            message = "FreeLLMAPI router is still starting. Please try again in a few seconds.",
        )
    }

    fun stop() {
        synchronized(lock) {
            runCatching { serverProcess?.destroy() }
            serverProcess = null
        }
    }
}

/**
 * Built-in bridge for FreeLLMAPI (https://github.com/tashfeenahmed/freellmapi).
 * Auto-starts the local FreeLLMAPI router silently when offline, auto-reads the local
 * Unified API key if none was pasted, and streams OpenAI-compatible SSE replies directly
 * in Chat — keeping ChatGPT and Antigravity 100% untouched.
 */
class FreeLlmRuntimeBridge(
    private val context: Context,
    private val apiKey: () -> String?,
    private val ensureServerRunning: suspend (String) -> FreeLlmHealth = { base ->
        FreeLlmSetupGuide.checkHealth(base, apiKey().orEmpty())
    },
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
        val model = provider.model.trim().ifBlank { FreeLlmSetupGuide.DEFAULT_MODEL }
        val baseUrl = FreeLlmSetupGuide.normalizeBaseUrl(provider.resolvedBaseUrl)
        val endpoint = "$baseUrl/chat/completions"

        val job = scope.launch {
            try {
                // Auto-start local FreeLLMAPI router silently if offline
                val health = ensureServerRunning(baseUrl)
                if (!health.online) {
                    eventBus.emit(RuntimeEvent.SessionFailed(sessionId, health.message))
                    return@launch
                }

                // For localhost FreeLLMAPI, prefer the live unified_api_key from freeapi.db
                // so a stale vault entry can never cause "Invalid bearer token".
                val localDbKey = if (FreeLlmSetupGuide.isLocalhostUrl(baseUrl)) {
                    FreeLlmServerManager.readLocalUnifiedKey(context.filesDir)
                } else {
                    null
                }
                val resolvedKey = localDbKey?.takeIf(String::isNotBlank)
                    ?: apiKey()?.trim().orEmpty()
                        .ifBlank { FreeLlmServerManager.readLocalUnifiedKey(context.filesDir).orEmpty() }
                        .ifBlank { "no-key-required" }

                val cleanPrompt = stripWrapperTags(prompt)

                // Route poster / image-generation prompts to FreeLLMAPI's /v1/images/generations
                // instead of text /v1/chat/completions (which can only return HTML/CSS code).
                if (shouldGenerateImage(prompt, cleanPrompt)) {
                    eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, "_Analyzing reference & generating image…_\n\n"))
                    val refImageFile = extractReferenceImageFile(prompt, projectId)
                    val refDataUrl = refImageFile?.let { encodeReferenceImageDataUrl(it) }
                    val enhancedPrompt = enhanceImagePromptWithVision(
                        baseUrl = baseUrl,
                        resolvedKey = resolvedKey,
                        userRequest = cleanPrompt,
                        refDataUrl = refDataUrl,
                    )
                    val imgResult = executeImageGeneration(
                        sessionId = sessionId,
                        baseUrl = baseUrl,
                        resolvedKey = resolvedKey,
                        projectId = projectId,
                        prompt = enhancedPrompt,
                        refDataUrl = refDataUrl,
                        size = "1024x1024",
                    )
                    if (imgResult.succeeded) {
                        eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                        return@launch
                    }
                    if (imgResult.cancelled) {
                        eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
                        return@launch
                    }
                    // Tier 1b: Retry FreeLLMAPI /v1/images/generations with 512x512 and NO ref image
                    // (required by AI Horde routes inside FreeLLMAPI — fixes all 5 "requires one 512x512 image" errors!)
                    val imgResult512 = executeImageGeneration(
                        sessionId = sessionId,
                        baseUrl = baseUrl,
                        resolvedKey = resolvedKey,
                        projectId = projectId,
                        prompt = enhancedPrompt,
                        refDataUrl = null,
                        size = "512x512",
                    )
                    if (imgResult512.succeeded) {
                        eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                        return@launch
                    }
                    if (imgResult512.cancelled) {
                        eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
                        return@launch
                    }
                    // Tier 2: Fast free keyless Pollinations with vision-enhanced prompt
                    val pollinationsResult = executePollinationsImage(
                        sessionId = sessionId,
                        projectId = projectId,
                        prompt = enhancedPrompt,
                    )
                    if (pollinationsResult.succeeded) {
                        eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                        return@launch
                    }
                    if (pollinationsResult.cancelled) {
                        eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
                        return@launch
                    }
                    // Tier 3: Free anonymous AI Horde (longer 150s queue poll)
                    val hordeResult = executeAiHordeImage(
                        sessionId = sessionId,
                        projectId = projectId,
                        prompt = enhancedPrompt,
                    )
                    if (hordeResult.succeeded) {
                        eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                    } else if (hordeResult.cancelled) {
                        eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
                    } else {
                        eventBus.emit(
                            RuntimeEvent.AssistantDelta(
                                sessionId,
                                "⚠️ All free image queues are busy right now.\n" +
                                    "• FreeLLMAPI (512): ${imgResult512.errorMessage}\n" +
                                    "• Pollinations: ${pollinationsResult.errorMessage}\n" +
                                    "• AI Horde: ${hordeResult.errorMessage}\n\n" +
                                    "💡 Tip: Switch agent to **Antigravity** for instant HD posters, or add a free **Cloudflare Workers AI** key in FreeLLMAPI Dashboard → Keys.",
                            ),
                        )
                        eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                    }
                    return@launch
                }

                val messagesArray = buildCompactMessages(conversationHistory, cleanPrompt)

                // Try the user's requested model first; if a specific model fails (400/404/429/503 or empty),
                // automatically fall back once to "auto" (smart router) so the user always gets a reply.
                val primaryResult = executeCompletion(
                    sessionId = sessionId,
                    endpoint = endpoint,
                    resolvedKey = resolvedKey,
                    model = model,
                    messagesArray = messagesArray,
                    notePrefix = null,
                )
                if (primaryResult.succeeded) {
                    eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                    return@launch
                }
                val canAutoFallback = !primaryResult.streamedAny &&
                    !primaryResult.cancelled &&
                    !model.equals("auto", ignoreCase = true) &&
                    primaryResult.retryableWithAuto
                if (canAutoFallback) {
                    val fallbackResult = executeCompletion(
                        sessionId = sessionId,
                        endpoint = endpoint,
                        resolvedKey = resolvedKey,
                        model = "auto",
                        messagesArray = messagesArray,
                        notePrefix = "_($model unavailable — switched to auto)_\n\n",
                    )
                    if (fallbackResult.succeeded) {
                        eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                        return@launch
                    }
                    eventBus.emit(
                        RuntimeEvent.AssistantDelta(
                            sessionId,
                            "⚠️ ${fallbackResult.errorMessage}",
                        ),
                    )
                    eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                    return@launch
                }
                if (primaryResult.cancelled) {
                    eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
                } else {
                    eventBus.emit(
                        RuntimeEvent.AssistantDelta(
                            sessionId,
                            "⚠️ ${primaryResult.errorMessage}",
                        ),
                    )
                    eventBus.emit(RuntimeEvent.SessionCompleted(sessionId))
                }
            } catch (_: CancellationException) {
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, "Stopped by user"))
            } catch (_: ConnectException) {
                eventBus.emit(
                    RuntimeEvent.SessionFailed(
                        sessionId,
                        "FreeLLMAPI router could not be reached at $baseUrl.",
                    ),
                )
            } catch (error: Throwable) {
                val msg = error.message?.takeIf(String::isNotBlank) ?: "FreeLLMAPI request failed."
                eventBus.emit(RuntimeEvent.SessionFailed(sessionId, msg))
            } finally {
                activeConnections.remove(sessionId)
                activeJobs.remove(sessionId)
            }
        }
        activeJobs[sessionId] = job
        sessionId
    }

    private data class CompletionOutcome(
        val succeeded: Boolean,
        val streamedAny: Boolean = false,
        val cancelled: Boolean = false,
        val retryableWithAuto: Boolean = false,
        val errorMessage: String = "",
    )

    private suspend fun executeCompletion(
        sessionId: String,
        endpoint: String,
        resolvedKey: String,
        model: String,
        messagesArray: JSONArray,
        notePrefix: String?,
    ): CompletionOutcome {
        var connection: HttpURLConnection? = null
        var streamedAny = false
        try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $resolvedKey")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "text/event-stream, application/json")
            }
            activeConnections[sessionId] = connection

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
                val retryable = statusCode in setOf(400, 404, 408, 429, 500, 502, 503, 504)
                return CompletionOutcome(
                    succeeded = false,
                    streamedAny = false,
                    retryableWithAuto = retryable,
                    errorMessage = message,
                )
            }

            val rawFallback = StringBuilder()
            val contentType = connection.contentType.orEmpty().lowercase()
            if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val reply = extractNonStreamingReply(body)
                if (reply.isNotEmpty()) {
                    streamedAny = true
                    if (!notePrefix.isNullOrEmpty()) {
                        eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, notePrefix))
                    }
                    eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, reply))
                }
            } else {
                BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) {
                            if (rawFallback.length < 16_384) rawFallback.append(line)
                            continue
                        }
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        if (data.isBlank()) continue
                        val delta = runCatching {
                            val obj = JSONObject(data)
                            val choices = obj.optJSONArray("choices") ?: return@runCatching ""
                            val first = choices.optJSONObject(0) ?: return@runCatching ""
                            first.optJSONObject("delta")?.optString("content").orEmpty()
                                .ifEmpty { first.optJSONObject("message")?.optString("content").orEmpty() }
                        }.getOrDefault("")
                        if (delta.isNotEmpty()) {
                            if (!streamedAny && !notePrefix.isNullOrEmpty()) {
                                eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, notePrefix))
                            }
                            streamedAny = true
                            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, delta))
                        }
                    }
                }
                if (!streamedAny && rawFallback.isNotBlank()) {
                    val reply = extractNonStreamingReply(rawFallback.toString())
                    if (reply.isNotEmpty()) {
                        streamedAny = true
                        if (!notePrefix.isNullOrEmpty()) {
                            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, notePrefix))
                        }
                        eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, reply))
                    }
                }
            }
            return if (streamedAny) {
                CompletionOutcome(succeeded = true, streamedAny = true)
            } else {
                CompletionOutcome(
                    succeeded = false,
                    streamedAny = false,
                    retryableWithAuto = true,
                    errorMessage = "Model '$model' returned an empty response. Try 'auto' or a Kilo free model.",
                )
            }
        } catch (_: CancellationException) {
            return CompletionOutcome(succeeded = false, streamedAny = streamedAny, cancelled = true)
        } catch (error: Throwable) {
            val msg = error.message?.takeIf(String::isNotBlank) ?: "FreeLLMAPI request failed."
            return CompletionOutcome(
                succeeded = false,
                streamedAny = streamedAny,
                retryableWithAuto = true,
                errorMessage = msg,
            )
        } finally {
            activeConnections.remove(sessionId)
            runCatching { connection?.disconnect() }
        }
    }

    private fun shouldGenerateImage(rawPrompt: String, cleanPrompt: String): Boolean {
        if (rawPrompt.contains("[FAST_IMAGE_GEN]", ignoreCase = true)) return true
        val lower = cleanPrompt.lowercase()
        // If user explicitly asked for code / HTML / CSS, keep normal text chat.
        val wantsCode = listOf("html", "css", "code", "script", "react", "kotlin", "python", "javascript", "svg code")
            .any { it in lower }
        if (wantsCode) return false
        val imageKeywords = listOf(
            "poster", "generate image", "generate an image", "create image", "create an image",
            "re-create image", "recreate image", "make image", "make an image", "design a poster",
            "poster design", "banner design", "logo design", "flyer", "thumbnail",
            "draw ", "illustration", "wallpaper", "artwork", "photo of ", "picture of ",
            "போஸ்டர்", "படம்", "இமேஜ்",
        )
        return imageKeywords.any { it in lower }
    }

    private suspend fun executeImageGeneration(
        sessionId: String,
        baseUrl: String,
        resolvedKey: String,
        projectId: String,
        prompt: String,
        refDataUrl: String? = null,
        size: String = "1024x1024",
    ): CompletionOutcome {
        val cleanImagePrompt = prompt
            .replace("[FAST_IMAGE_GEN]", "", ignoreCase = true)
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(900)
            .ifBlank { "modern creative graphic design poster" }

        val endpoint = "$baseUrl/images/generations"

        var connection: HttpURLConnection? = null
        try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 120_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $resolvedKey")
                setRequestProperty("Content-Type", "application/json")
            }
            activeConnections[sessionId] = connection

            val payloadObj = JSONObject()
                .put("prompt", cleanImagePrompt)
                .put("n", 1)
                .put("size", size)
                .put("response_format", "b64_json")
            if (!refDataUrl.isNullOrBlank()) {
                payloadObj.put("image", refDataUrl)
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
                return CompletionOutcome(
                    succeeded = false,
                    errorMessage = parseFreeLlmError(errorBody, statusCode, endpoint),
                )
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val dataArr = root.optJSONArray("data")
            val first = dataArr?.optJSONObject(0)
                ?: return CompletionOutcome(succeeded = false, errorMessage = "No image returned by provider.")

            val modelUsed = root.optString("model").ifBlank { "auto" }
            val providerUsed = root.optString("provider").ifBlank { "freellmapi" }
            val imageBytes: ByteArray? = when {
                first.optString("b64_json").isNotBlank() -> {
                    val rawB64 = first.optString("b64_json").substringAfter("base64,").trim()
                    runCatching { Base64.decode(rawB64, Base64.DEFAULT) }.getOrNull()
                }
                first.optString("url").startsWith("data:", ignoreCase = true) -> {
                    val rawB64 = first.optString("url").substringAfter("base64,").trim()
                    runCatching { Base64.decode(rawB64, Base64.DEFAULT) }.getOrNull()
                }
                first.optString("url").startsWith("http", ignoreCase = true) -> {
                    val dlUrl = first.optString("url")
                    runCatching {
                        val dlConn = (URL(dlUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 15_000
                            readTimeout = 45_000
                        }
                        try {
                            dlConn.inputStream.use { it.readBytes() }
                        } finally {
                            dlConn.disconnect()
                        }
                    }.getOrNull()
                }
                else -> null
            }

            if (imageBytes == null || imageBytes.isEmpty()) {
                return CompletionOutcome(succeeded = false, errorMessage = "Failed to decode generated image data.")
            }

            val outDir = File(context.filesDir, "workspaces/${projectId.ifBlank { "standalone-chat" }}/generated_images")
            outDir.mkdirs()
            val outFile = File(outDir, "freellm_${System.currentTimeMillis()}.png")
            outFile.writeBytes(imageBytes)

            val markdownReply = "![Generated Image](file://${outFile.absolutePath})\n\n" +
                "_Generated via FreeLLMAPI · $modelUsed ($providerUsed)_"
            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, markdownReply))
            return CompletionOutcome(succeeded = true, streamedAny = true)
        } catch (_: CancellationException) {
            return CompletionOutcome(succeeded = false, cancelled = true)
        } catch (error: Throwable) {
            return CompletionOutcome(
                succeeded = false,
                errorMessage = error.message?.takeIf(String::isNotBlank) ?: "Image generation request failed.",
            )
        } finally {
            activeConnections.remove(sessionId)
            runCatching { connection?.disconnect() }
        }
    }

    private suspend fun executePollinationsImage(
        sessionId: String,
        projectId: String,
        prompt: String,
    ): CompletionOutcome {
        val cleanImagePrompt = prompt
            .replace("[FAST_IMAGE_GEN]", "", ignoreCase = true)
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(500)
            .ifBlank { "modern creative graphic design poster" }

        val encoded = java.net.URLEncoder.encode(cleanImagePrompt, "UTF-8")
            .replace("+", "%20")
        val seed = (System.currentTimeMillis() % 1_000_000L).toInt()
        val imgUrl = "https://image.pollinations.ai/prompt/$encoded?width=768&height=768&nologo=true&seed=$seed"

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(imgUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) MHCustom/1.0")
            }
            activeConnections[sessionId] = connection
            val code = connection.responseCode
            if (code !in 200..299) {
                return CompletionOutcome(succeeded = false, errorMessage = "Pollinations returned HTTP $code")
            }
            val contentType = connection.contentType.orEmpty().lowercase()
            if (!contentType.startsWith("image/")) {
                return CompletionOutcome(succeeded = false, errorMessage = "Unexpected response type: $contentType")
            }
            val bytes = connection.inputStream.use { it.readBytes() }
            if (bytes.size < 1024) {
                return CompletionOutcome(succeeded = false, errorMessage = "Returned image was empty or invalid.")
            }
            val ext = if (contentType.contains("png")) "png" else "jpg"
            val outDir = File(context.filesDir, "workspaces/${projectId.ifBlank { "standalone-chat" }}/generated_images")
            outDir.mkdirs()
            val outFile = File(outDir, "freellm_${System.currentTimeMillis()}.$ext")
            outFile.writeBytes(bytes)

            val markdownReply = "![Generated Image](file://${outFile.absolutePath})\n\n" +
                "_Generated via Pollinations (Free · 1024×1024)_"
            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, markdownReply))
            return CompletionOutcome(succeeded = true, streamedAny = true)
        } catch (_: CancellationException) {
            return CompletionOutcome(succeeded = false, cancelled = true)
        } catch (error: Throwable) {
            return CompletionOutcome(
                succeeded = false,
                errorMessage = error.message?.takeIf(String::isNotBlank) ?: "Pollinations image request failed.",
            )
        } finally {
            activeConnections.remove(sessionId)
            runCatching { connection?.disconnect() }
        }
    }

    private suspend fun executeAiHordeImage(
        sessionId: String,
        projectId: String,
        prompt: String,
    ): CompletionOutcome {
        val cleanImagePrompt = prompt
            .replace("[FAST_IMAGE_GEN]", "", ignoreCase = true)
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(500)
            .ifBlank { "modern creative graphic design poster" }

        var connection: HttpURLConnection? = null
        try {
            val submitUrl = URL("https://stablehorde.net/api/v2/generate/async")
            connection = (submitUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", "0000000000")
                setRequestProperty("Client-Agent", "MHCustom:1.0:android")
            }
            activeConnections[sessionId] = connection
            val payload = JSONObject()
                .put("prompt", cleanImagePrompt)
                .put("nsfw", false)
                .put(
                    "params",
                    JSONObject()
                        .put("width", 512)
                        .put("height", 512)
                        .put("steps", 20)
                        .put("n", 1),
                )
                .put("models", JSONArray().put("Dreamshaper").put("Deliberate").put("stable_diffusion"))
                .toString()
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return CompletionOutcome(succeeded = false, errorMessage = "AI Horde submit HTTP $code")
            }
            val submitBody = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val jobId = JSONObject(submitBody).optString("id").trim()
            if (jobId.isEmpty()) {
                return CompletionOutcome(succeeded = false, errorMessage = "AI Horde returned no job ID")
            }
            activeConnections.remove(sessionId)
            runCatching { connection.disconnect() }
            connection = null

            // Poll status until finished (max ~150s for community GPU queue)
            var done = false
            for (attempt in 0 until 50) {
                delay(3_000L)
                val checkConn = (URL("https://stablehorde.net/api/v2/generate/check/$jobId").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }
                activeConnections[sessionId] = checkConn
                val checkBody = try {
                    if (checkConn.responseCode in 200..299) {
                        checkConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    } else {
                        ""
                    }
                } finally {
                    activeConnections.remove(sessionId)
                    runCatching { checkConn.disconnect() }
                }
                if (checkBody.isNotBlank()) {
                    val obj = JSONObject(checkBody)
                    if (obj.optBoolean("done", false)) {
                        done = true
                        break
                    }
                    if (obj.optBoolean("faulted", false)) {
                        return CompletionOutcome(succeeded = false, errorMessage = "AI Horde job faulted")
                    }
                }
            }
            if (!done) {
                return CompletionOutcome(succeeded = false, errorMessage = "AI Horde queue timed out (try again)")
            }

            val statusConn = (URL("https://stablehorde.net/api/v2/generate/status/$jobId").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
            }
            activeConnections[sessionId] = statusConn
            val statusBody = try {
                statusConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                activeConnections.remove(sessionId)
                runCatching { statusConn.disconnect() }
            }
            val gen = JSONObject(statusBody).optJSONArray("generations")?.optJSONObject(0)
                ?: return CompletionOutcome(succeeded = false, errorMessage = "AI Horde returned no image")
            val imgField = gen.optString("img").trim()
            val modelName = gen.optString("model").ifBlank { "AI Horde" }
            val bytes: ByteArray? = if (imgField.startsWith("http", ignoreCase = true)) {
                val dlConn = (URL(imgField).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                activeConnections[sessionId] = dlConn
                try {
                    dlConn.inputStream.use { it.readBytes() }
                } finally {
                    activeConnections.remove(sessionId)
                    runCatching { dlConn.disconnect() }
                }
            } else if (imgField.isNotBlank()) {
                runCatching { Base64.decode(imgField, Base64.DEFAULT) }.getOrNull()
            } else {
                null
            }
            if (bytes == null || bytes.size < 1024) {
                return CompletionOutcome(succeeded = false, errorMessage = "AI Horde image download failed")
            }
            val outDir = File(context.filesDir, "workspaces/${projectId.ifBlank { "standalone-chat" }}/generated_images")
            outDir.mkdirs()
            val ext = if (imgField.contains(".png", ignoreCase = true)) "png" else "webp"
            val outFile = File(outDir, "freellm_${System.currentTimeMillis()}.$ext")
            outFile.writeBytes(bytes)

            val markdownReply = "![Generated Image](file://${outFile.absolutePath})\n\n" +
                "_Generated via AI Horde (Free · $modelName)_"
            eventBus.emit(RuntimeEvent.AssistantDelta(sessionId, markdownReply))
            return CompletionOutcome(succeeded = true, streamedAny = true)
        } catch (_: CancellationException) {
            return CompletionOutcome(succeeded = false, cancelled = true)
        } catch (error: Throwable) {
            return CompletionOutcome(
                succeeded = false,
                errorMessage = error.message?.takeIf(String::isNotBlank) ?: "AI Horde request failed.",
            )
        } finally {
            activeConnections.remove(sessionId)
            runCatching { connection?.disconnect() }
        }
    }

    /** Extracts the attached reference image file from <attached_files> block (or latest attachment). */
    private fun extractReferenceImageFile(rawPrompt: String, projectId: String): File? {
        val imgExts = setOf("jpg", "jpeg", "png", "webp", "bmp")
        val pathRegex = Regex("""(/workspace/[^\s()]+?\.(?:jpg|jpeg|png|webp|bmp))""", RegexOption.IGNORE_CASE)
        val matchedGuest = pathRegex.find(rawPrompt)?.groupValues?.get(1)
        if (matchedGuest != null) {
            val rel = matchedGuest.removePrefix("/workspace/").trimStart('/')
            val candidate = File(context.filesDir, "workspaces/$rel")
            if (candidate.isFile) return candidate
        }
        val absRegex = Regex("""(/data/[^\s()]+?\.(?:jpg|jpeg|png|webp|bmp))""", RegexOption.IGNORE_CASE)
        val matchedAbs = absRegex.find(rawPrompt)?.groupValues?.get(1)
        if (matchedAbs != null) {
            val candidate = File(matchedAbs)
            if (candidate.isFile) return candidate
        }
        val attachDir = File(context.filesDir, "workspaces/${projectId.ifBlank { "standalone-chat" }}/attachments")
        if (attachDir.isDirectory) {
            return attachDir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in imgExts }
                ?.maxByOrNull { it.lastModified() }
        }
        return null
    }

    /** Resizes reference photo to max 512px JPEG and encodes as a compact data URL. */
    private fun encodeReferenceImageDataUrl(file: File): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxOrig / sample > 512) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
        val scale = (512f / maxOf(bmp.width, bmp.height).coerceAtLeast(1)).coerceAtMost(1f)
        val finalBmp = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
        } else {
            bmp
        }
        val out = ByteArrayOutputStream()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
        if (finalBmp !== bmp) finalBmp.recycle()
        bmp.recycle()
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()

    /**
     * Uses FreeLLMAPI's vision/chat model to inspect the attached reference image and turn
     * the user's rough request into a rich, accurate, original image-generation prompt.
     */
    private suspend fun enhanceImagePromptWithVision(
        baseUrl: String,
        resolvedKey: String,
        userRequest: String,
        refDataUrl: String?,
    ): String = withContext(Dispatchers.IO) {
        val cleanedUser = userRequest
            .replace(Regex("https?://\\S+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val endpoint = "$baseUrl/chat/completions"
        val instruction = if (!refDataUrl.isNullOrBlank()) {
            "Look closely at the attached reference image. Describe the exact main subject (food/dish/product/person/object), colors, textures, mood, and lighting, then write ONE vivid commercial poster/image generation prompt inspired by it with a fresh original layout (do not copy the exact same design) fulfilling the user's request: \"$cleanedUser\". Output ONLY the final image generation prompt (max 65 words). No quotes, no intro, no HTML."
        } else {
            "Rewrite this rough image request into ONE vivid, detailed commercial image-generation prompt (max 65 words) describing the subject, lighting, colors, typography mood, and composition. Request: \"$cleanedUser\". Output ONLY the prompt text. No quotes, no intro, no HTML."
        }
        val userContent: Any = if (!refDataUrl.isNullOrBlank()) {
            JSONArray()
                .put(JSONObject().put("type", "text").put("text", instruction))
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", refDataUrl)),
                )
        } else {
            instruction
        }
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $resolvedKey")
                setRequestProperty("Content-Type", "application/json")
            }
            val payload = JSONObject()
                .put("model", "auto")
                .put("stream", false)
                .put(
                    "messages",
                    JSONArray().put(JSONObject().put("role", "user").put("content", userContent)),
                )
                .toString()
            conn.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(payload); it.flush() }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val enhanced = extractNonStreamingReply(body)
                    .replace(Regex("```[\\s\\S]*?```"), "")
                    .replace("\"", "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (enhanced.length in 20..550) return@withContext enhanced
            }
        } catch (_: Throwable) {
            // Silently fall back to cleaned user request
        } finally {
            runCatching { conn?.disconnect() }
        }
        cleanedUser.ifBlank { "modern creative commercial poster design, dramatic studio lighting, high detail" }
    }

    private fun stripWrapperTags(raw: String): String =
        raw.replace(Regex("<permission_mode>[\\s\\S]*?</permission_mode>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<attached_files>[\\s\\S]*?</attached_files>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^Respond conversationally[^\\n]*\\n*", RegexOption.IGNORE_CASE), "")
            .replace("[FAST_IMAGE_GEN]", "", ignoreCase = true)
            .trim()
            .ifBlank { raw.trim() }

    /** Keep prompt concise so unauthenticated free providers (e.g. OVH 1,000-char limit) succeed too. */
    private fun buildCompactMessages(conversationHistory: List<ChatMessage>, prompt: String): JSONArray =
        JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put("content", "You are a helpful coding assistant. Reply clearly and concisely."),
            )
            var usedChars = 0
            val maxHistoryChars = 600
            val recent = ArrayDeque<ChatMessage>()
            for (msg in conversationHistory.takeLast(8).asReversed()) {
                val text = stripWrapperTags(msg.text)
                if (text.isBlank()) continue
                if (usedChars + text.length > maxHistoryChars) break
                recent.addFirst(msg.copy(text = text))
                usedChars += text.length
            }
            recent.forEach { msg ->
                put(
                    JSONObject()
                        .put("role", if (msg.fromUser) "user" else "assistant")
                        .put("content", msg.text),
                )
            }
            val lastUserText = recent.lastOrNull { it.fromUser }?.text.orEmpty()
            if (prompt.isNotBlank() && prompt.trim() != lastUserText.trim()) {
                put(JSONObject().put("role", "user").put("content", prompt))
            }
        }

    override suspend fun respondToApproval(request: ToolRequest, approved: Boolean) = Unit

    override suspend fun stopSession(sessionId: String) {
        val conn = activeConnections.remove(sessionId)
        val job = activeJobs.remove(sessionId)
        job?.cancel()
        withContext(Dispatchers.IO) {
            runCatching { conn?.disconnect() }
        }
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

    private fun extractNonStreamingReply(body: String): String = runCatching {
        val obj = JSONObject(body)
        val choices = obj.optJSONArray("choices") ?: return@runCatching ""
        val first = choices.optJSONObject(0) ?: return@runCatching ""
        first.optJSONObject("message")?.optString("content").orEmpty()
            .ifEmpty { first.optString("text") }
    }.getOrDefault("")

    private fun parseFreeLlmError(body: String, statusCode: Int, endpoint: String): String {
        val parsed = runCatching {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { obj.optString("message") }
        }.getOrDefault("").trim()
        return when {
            parsed.isNotBlank() -> parsed
            statusCode == 401 -> "Invalid FreeLLMAPI Unified API key. Check Agent → FreeLLM."
            statusCode == 404 -> "Endpoint not found ($endpoint). Make sure Base URL ends with /v1."
            statusCode == 429 -> "All pooled free providers hit rate limits. Try another model from the picker."
            else -> "FreeLLMAPI error (HTTP $statusCode)"
        }
    }
}
