package com.jarves.mh.runtime

import android.util.Log
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Collections
import java.util.LinkedHashMap
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject

/** Returns true when [baseUrl] points at Google AI Studio's OpenAI-compatible API. */
internal fun isGoogleAiStudioOpenAiEndpoint(baseUrl: String): Boolean {
    val trimmed = baseUrl.trim()
    if (trimmed.isEmpty()) return false
    return runCatching {
        val url = URL(trimmed)
        url.host.equals("generativelanguage.googleapis.com", ignoreCase = true) &&
            url.path.contains("/openai", ignoreCase = true)
    }.getOrDefault(false)
}

/** Strips Google's `models/` listing prefix so chat completion calls accept discovered IDs. */
internal fun normalizeGeminiOpenAiModel(model: String): String =
    model.trim().removePrefix("models/")

/**
 * Converts OpenAI chat-completions payloads into the strict subset accepted by
 * Google AI Studio's `/v1beta/openai/chat/completions` endpoint.
 */
internal fun sanitizeGeminiOpenAiRequest(
    source: JSONObject,
    thoughtSignatures: Map<String, String> = emptyMap(),
): JSONObject {
    val target = JSONObject(source.toString())

    if (target.has("model") && !target.isNull("model")) {
        target.put("model", normalizeGeminiOpenAiModel(target.optString("model")))
    }

    if (target.has("max_completion_tokens")) {
        if (!target.has("max_tokens") || target.isNull("max_tokens")) {
            val value = target.opt("max_completion_tokens")
            if (value != null && value != JSONObject.NULL) target.put("max_tokens", value)
        }
        target.remove("max_completion_tokens")
    }

    UNSUPPORTED_GEMINI_TOP_LEVEL_FIELDS.forEach { target.remove(it) }

    val messages = target.optJSONArray("messages")
    if (messages != null) {
        for (i in 0 until messages.length()) {
            val msg = messages.optJSONObject(i) ?: continue
            val role = msg.optString("role")
            if (role == "developer") {
                msg.put("role", "system")
            } else if (role == "assistant") {
                val toolCalls = msg.optJSONArray("tool_calls")
                if (toolCalls != null) {
                    for (j in 0 until toolCalls.length()) {
                        val call = toolCalls.optJSONObject(j) ?: continue
                        val id = call.optString("id")
                        if (id.isNotBlank() && !call.has("extra_content")) {
                            val saved = thoughtSignatures[id]
                            if (!saved.isNullOrBlank()) {
                                runCatching { JSONObject(saved) }.getOrNull()?.let { extra ->
                                    call.put("extra_content", extra)
                                }
                            }
                        }
                    }
                }
            } else if (role == "tool") {
                if (!msg.has("content") || msg.isNull("content")) {
                    msg.put("content", "")
                }
            }
        }
    }

    val tools = target.optJSONArray("tools")
    if (tools != null) {
        for (i in 0 until tools.length()) {
            val tool = tools.optJSONObject(i) ?: continue
            val function = tool.optJSONObject("function") ?: continue
            function.remove("strict")
            function.optJSONObject("parameters")?.let(::sanitizeGeminiJsonSchema)
        }
    }

    val responseFormat = target.optJSONObject("response_format")
    if (responseFormat != null && responseFormat.optString("type") == "json_schema") {
        val jsonSchema = responseFormat.optJSONObject("json_schema")
        if (jsonSchema != null) {
            jsonSchema.remove("strict")
            jsonSchema.optJSONObject("schema")?.let(::sanitizeGeminiJsonSchema)
        }
    }

    return target
}

/** Removes JSON Schema keywords rejected by Gemini's OpenAPI-derived schema validator. */
internal fun sanitizeGeminiJsonSchema(schema: JSONObject) {
    UNSUPPORTED_GEMINI_SCHEMA_KEYS.forEach { schema.remove(it) }

    val typeValue = schema.opt("type")
    if (typeValue is JSONArray) {
        var primaryType: String? = null
        var hasNull = false
        for (i in 0 until typeValue.length()) {
            val item = typeValue.optString(i)
            if (item == "null") hasNull = true
            else if (primaryType == null && item.isNotBlank()) primaryType = item
        }
        if (primaryType != null) schema.put("type", primaryType) else schema.remove("type")
        if (hasNull) schema.put("nullable", true)
    }

    if (schema.has("const") && !schema.has("enum")) {
        schema.put("enum", JSONArray().put(schema.opt("const")))
        schema.remove("const")
    }

    val properties = schema.optJSONObject("properties")
    if (properties != null) {
        val keys = properties.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            properties.optJSONObject(key)?.let(::sanitizeGeminiJsonSchema)
        }
    }

    schema.optJSONObject("items")?.let(::sanitizeGeminiJsonSchema)

    for (combinator in listOf("anyOf", "oneOf", "allOf")) {
        val branches = schema.optJSONArray(combinator) ?: continue
        for (i in 0 until branches.length()) {
            branches.optJSONObject(i)?.let(::sanitizeGeminiJsonSchema)
        }
    }
}

/**
 * Normalizes Gemini's error payloads (often returned as a JSON array `[{"error": ...}]`)
 * into a standard OpenAI error object so SDK clients display the real error message
 * instead of `400 status code (no body)`.
 */
internal fun normalizeGeminiErrorBody(rawBody: String, statusCode: Int): String {
    val trimmed = rawBody.trim()
    if (trimmed.isEmpty()) {
        return wrapOpenAiError(statusCode, "Gemini API returned HTTP $statusCode with an empty error body.")
    }
    if (trimmed.startsWith("[")) {
        val array = runCatching { JSONArray(trimmed) }.getOrNull()
        val firstError = array?.optJSONObject(0)?.optJSONObject("error")
        if (firstError != null) {
            if (firstError.optString("message").isBlank()) {
                firstError.put("message", trimmed.take(MAX_ERROR_CHARS))
            }
            if (!firstError.has("type")) firstError.put("type", "api_error")
            return JSONObject().put("error", firstError).toString()
        }
    }
    if (trimmed.startsWith("{")) {
        val obj = runCatching { JSONObject(trimmed) }.getOrNull()
        val nested = obj?.optJSONObject("error")
        if (nested != null) {
            if (nested.optString("message").isBlank()) {
                nested.put("message", trimmed.take(MAX_ERROR_CHARS))
            }
            if (!nested.has("type")) nested.put("type", "api_error")
            return obj.toString()
        }
    }
    return wrapOpenAiError(statusCode, trimmed.take(MAX_ERROR_CHARS))
}

internal fun buildGeminiUpstreamEndpoint(upstreamBaseUrl: String, requestPath: String): String {
    val base = upstreamBaseUrl.trim().trimEnd('/')
    val cleanPath = requestPath.substringBefore('?')
    return when {
        cleanPath.endsWith("/chat/completions") -> "$base/chat/completions"
        cleanPath.endsWith("/models") -> "$base/models"
        cleanPath.startsWith("/") -> "$base$cleanPath"
        else -> "$base/$cleanPath"
    }
}

private fun wrapOpenAiError(statusCode: Int, message: String): String = JSONObject()
    .put(
        "error",
        JSONObject()
            .put("code", statusCode)
            .put("message", message)
            .put("type", "api_error"),
    )
    .toString()

private val UNSUPPORTED_GEMINI_TOP_LEVEL_FIELDS = listOf(
    "store",
    "service_tier",
    "prompt_cache_key",
    "safety_identifier",
    "verbosity",
    "metadata",
    "user",
    "logit_bias",
    "logprobs",
    "top_logprobs",
    "prediction",
    "modalities",
    "audio",
    "web_search_options",
    "parallel_tool_calls",
    "stream_options",
    "presence_penalty",
    "frequency_penalty",
    "reasoning_effort",
)

private val UNSUPPORTED_GEMINI_SCHEMA_KEYS = listOf(
    "\$schema",
    "\$id",
    "\$comment",
    "additionalProperties",
    "propertyNames",
    "unevaluatedProperties",
    "strict",
    "examples",
)

private const val MAX_ERROR_CHARS = 1_000

/**
 * Loopback compatibility proxy between DeepSeek Harness (`llm-pi-ai`, `openai-completions`)
 * and Google AI Studio's strict `/v1beta/openai` endpoint.
 */
internal class GeminiOpenAiCompatGateway(
    private val upstreamBaseUrl: String,
    private val apiKey: String,
) : AutoCloseable {
    private val running = AtomicBoolean(true)
    private val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
    private val thoughtSignatures: MutableMap<String, String> = Collections.synchronizedMap(
        object : LinkedHashMap<String, String>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
                size > MAX_THOUGHT_SIGNATURES
        },
    )

    val url: String = "http://127.0.0.1:${server.localPort}"

    fun start(): GeminiOpenAiCompatGateway = apply {
        Thread({ acceptLoop() }, "mh-gemini-compat").apply { isDaemon = true; start() }
    }

    private fun acceptLoop() {
        while (running.get()) {
            runCatching { server.accept() }.getOrNull()?.let { socket ->
                runCatching { socket.soTimeout = SOCKET_TIMEOUT_MS }
                Thread({ socket.use(::handle) }, "mh-gemini-request").apply { isDaemon = true; start() }
            }
        }
    }

    private fun handle(socket: Socket) {
        val input = BufferedInputStream(socket.getInputStream())
        val requestLine = readLine(input) ?: return
        val parts = requestLine.split(' ')
        val method = parts.getOrNull(0).orEmpty().uppercase()
        val rawPath = parts.getOrNull(1).orEmpty()
        val headers = mutableMapOf<String, String>()
        while (true) {
            val line = readLine(input) ?: return
            if (line.isEmpty()) break
            val split = line.indexOf(':')
            if (split > 0) headers[line.substring(0, split).lowercase()] = line.substring(split + 1).trim()
        }
        val output = BufferedOutputStream(socket.getOutputStream())
        val bodyBytes = readRequestBody(input, headers)
        if (bodyBytes == null) {
            writeJson(output, 413, wrapOpenAiError(413, "Request body is too large"))
            return
        }

        val cleanPath = rawPath.substringBefore('?')
        val isChatCompletion = method == "POST" && cleanPath.endsWith("/chat/completions")
        val forwardBytes = if (isChatCompletion && bodyBytes.isNotEmpty()) {
            runCatching {
                val parsed = JSONObject(bodyBytes.decodeToString())
                sanitizeGeminiOpenAiRequest(parsed, snapshotSignatures()).toString().toByteArray()
            }.getOrElse { bodyBytes }
        } else {
            bodyBytes
        }

        val endpoint = buildGeminiUpstreamEndpoint(upstreamBaseUrl, rawPath)
        runCatching {
            val connection = URL(endpoint).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = 20_000
                connection.readTimeout = UPSTREAM_READ_TIMEOUT_MS
                connection.setRequestProperty("Accept", headers["accept"] ?: "application/json")
                connection.setRequestProperty("Authorization", headers["authorization"]?.takeIf(String::isNotBlank) ?: "Bearer $apiKey")
                if (method == "POST" || method == "PUT" || method == "PATCH") {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", headers["content-type"] ?: "application/json")
                    connection.outputStream.use { it.write(forwardBytes) }
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    val rawError = connection.errorStream?.use { it.readBytes().decodeToString() }.orEmpty()
                    val normalized = normalizeGeminiErrorBody(rawError, code)
                    logWarn("Gemini returned HTTP $code: ${normalized.take(400)}")
                    writeJson(output, code, normalized)
                    return@runCatching
                }

                val contentType = connection.contentType ?: "application/json"
                if (contentType.contains("text/event-stream", ignoreCase = true)) {
                    output.write(
                        "HTTP/1.1 $code OK\r\nContent-Type: $contentType\r\nCache-Control: no-cache\r\nConnection: close\r\n\r\n".toByteArray(),
                    )
                    output.flush()
                    streamAndCaptureSignatures(connection.inputStream, output)
                } else {
                    val responseBytes = connection.inputStream.use { it.readBytes() }
                    runCatching { captureSignaturesFromResponse(JSONObject(responseBytes.decodeToString())) }
                    output.write(
                        "HTTP/1.1 $code OK\r\nContent-Type: $contentType\r\nContent-Length: ${responseBytes.size}\r\nConnection: close\r\n\r\n".toByteArray(),
                    )
                    output.write(responseBytes)
                    output.flush()
                }
            } finally {
                connection.disconnect()
            }
        }.onFailure { error ->
            val message = error.message ?: "Gemini compatibility proxy request failed"
            logWarn("Proxy failure: $message")
            writeJson(output, 502, wrapOpenAiError(502, message))
        }
    }

    private fun streamAndCaptureSignatures(upstream: java.io.InputStream, output: BufferedOutputStream) {
        val indexToId = mutableMapOf<Int, String>()
        BufferedReader(InputStreamReader(upstream, Charsets.UTF_8)).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                if (line.startsWith("data:")) {
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isNotEmpty() && payload != "[DONE]" && payload.startsWith("{")) {
                        runCatching { captureSignaturesFromStreamChunk(JSONObject(payload), indexToId) }
                    }
                }
                output.write(line.toByteArray(Charsets.UTF_8))
                output.write('\n'.code)
                if (line.isEmpty()) output.flush()
            }
            output.flush()
        }
    }

    private fun captureSignaturesFromResponse(json: JSONObject) {
        val choices = json.optJSONArray("choices") ?: return
        for (i in 0 until choices.length()) {
            val toolCalls = choices.optJSONObject(i)?.optJSONObject("message")?.optJSONArray("tool_calls") ?: continue
            for (j in 0 until toolCalls.length()) {
                val call = toolCalls.optJSONObject(j) ?: continue
                val id = call.optString("id")
                val extra = call.optJSONObject("extra_content")
                if (id.isNotBlank() && extra != null) {
                    thoughtSignatures[id] = extra.toString()
                }
            }
        }
    }

    private fun captureSignaturesFromStreamChunk(chunk: JSONObject, indexToId: MutableMap<Int, String>) {
        val choices = chunk.optJSONArray("choices") ?: return
        for (i in 0 until choices.length()) {
            val toolCalls = choices.optJSONObject(i)?.optJSONObject("delta")?.optJSONArray("tool_calls") ?: continue
            for (j in 0 until toolCalls.length()) {
                val call = toolCalls.optJSONObject(j) ?: continue
                val index = call.optInt("index", j)
                val id = call.optString("id").ifBlank { indexToId[index].orEmpty() }
                if (id.isNotBlank()) indexToId[index] = id
                val extra = call.optJSONObject("extra_content")
                if (id.isNotBlank() && extra != null) {
                    thoughtSignatures[id] = extra.toString()
                }
            }
        }
    }

    private fun snapshotSignatures(): Map<String, String> = synchronized(thoughtSignatures) {
        HashMap(thoughtSignatures)
    }

    private fun readRequestBody(input: BufferedInputStream, headers: Map<String, String>): ByteArray? {
        val transferEncoding = headers["transfer-encoding"].orEmpty()
        if (transferEncoding.contains("chunked", ignoreCase = true)) {
            return readChunkedBody(input)
        }
        val length = headers["content-length"]?.toIntOrNull() ?: 0
        if (length !in 0..MAX_REQUEST_BYTES) return null
        val body = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val count = input.read(body, offset, length - offset)
            if (count < 0) break
            offset += count
        }
        return if (offset == length) body else body.copyOf(offset)
    }

    private fun readChunkedBody(input: BufferedInputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        while (true) {
            val sizeLine = readLine(input) ?: return null
            val chunkSize = sizeLine.substringBefore(';').trim().toIntOrNull(16) ?: return null
            if (chunkSize == 0) {
                // Consume trailing headers up to the terminating empty line.
                while (true) {
                    val trailer = readLine(input) ?: break
                    if (trailer.isEmpty()) break
                }
                return out.toByteArray()
            }
            if (chunkSize < 0 || out.size() + chunkSize > MAX_REQUEST_BYTES) return null
            val buffer = ByteArray(chunkSize)
            var offset = 0
            while (offset < chunkSize) {
                val count = input.read(buffer, offset, chunkSize - offset)
                if (count < 0) return null
                offset += count
            }
            out.write(buffer)
            readLine(input) // Trailing CRLF after chunk payload.
        }
    }

    private fun writeJson(output: BufferedOutputStream, code: Int, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val reason = if (code in 200..299) "OK" else "Error"
        output.write(
            "HTTP/1.1 $code $reason\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray(),
        )
        output.write(bytes)
        output.flush()
    }

    private fun readLine(input: BufferedInputStream): String? {
        val bytes = ArrayList<Byte>()
        while (bytes.size <= MAX_HEADER_LINE_BYTES) {
            val value = input.read()
            if (value < 0) return if (bytes.isEmpty()) null else bytes.toByteArray().decodeToString()
            if (value == '\n'.code) return bytes.toByteArray().decodeToString().trimEnd('\r')
            bytes += value.toByte()
        }
        return null
    }

    private fun logWarn(message: String) {
        runCatching { Log.w("GeminiCompat", message) }
    }

    override fun close() {
        running.set(false)
        runCatching { server.close() }
    }

    private companion object {
        const val MAX_REQUEST_BYTES = 16 * 1024 * 1024
        const val MAX_HEADER_LINE_BYTES = 16 * 1024
        const val MAX_THOUGHT_SIGNATURES = 256
        const val SOCKET_TIMEOUT_MS = 300_000
        const val UPSTREAM_READ_TIMEOUT_MS = 300_000
    }
}
