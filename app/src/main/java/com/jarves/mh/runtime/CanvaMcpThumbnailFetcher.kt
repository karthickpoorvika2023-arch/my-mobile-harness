package com.jarves.mh.runtime

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class CanvaDesignPreview(
    val file: File,
    val bitmap: ImageBitmap,
    val title: String? = null,
    val editUrl: String? = null,
)

/**
 * Fetches live preview thumbnails for Canva designs directly through the user's
 * OAuth-connected Canva MCP server (`read-design` with `thumbnails`, falling back
 * to `get-design-thumbnails`), supporting Streamable HTTP + SSE responses,
 * `MCP-Protocol-Version` negotiation, `media.canva.com` URLs, and inline base64 PNGs.
 */
internal object CanvaMcpThumbnailFetcher {
    private const val INITIAL_PROTOCOL_VERSION = "2025-11-25"
    private const val HTTP_TIMEOUT_MS = 20_000
    private const val USER_AGENT = "MH-Custom/1.0 (Android)"
    private val memoryCache = LruCache<String, CanvaDesignPreview>(32)
    private val URL_EXTRACT_REGEX = Regex("""https://[^\s"'<>\\]+""")

    suspend fun fetchPreview(
        context: Context,
        designIdOrUrl: String,
    ): CanvaDesignPreview? = withContext(Dispatchers.IO) {
        val safeKey = designIdOrUrl
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(64)
            .ifBlank { return@withContext null }

        memoryCache.get(safeKey)?.let { cached ->
            if (cached.file.isFile && cached.file.length() > 0L) return@withContext cached
        }

        val cacheDir = File(context.cacheDir, "canva_thumbs").apply { mkdirs() }
        val cacheFile = File(cacheDir, "$safeKey.png")
        if (cacheFile.isFile && cacheFile.length() > 0L) {
            decodeScaled(cacheFile)?.let { bmp ->
                val result = CanvaDesignPreview(file = cacheFile, bitmap = bmp)
                memoryCache.put(safeKey, result)
                return@withContext result
            }
        }

        runCatching {
            val store = ManagedMcpServers(context.applicationContext)
            var canvaServer = store.list().firstOrNull { McpOAuthClient.isCanvaServer(it) && it.enabled }
                ?: return@withContext null
            McpOAuthClient.refreshIfExpired(canvaServer)?.let { refreshed ->
                store.put(listOf(refreshed), replacing = canvaServer.name)
                canvaServer = refreshed
            }
            val endpoint = canvaServer.config.optString("url")
                .ifBlank { canvaServer.config.optString("serverUrl") }
                .trim()
                .takeIf { it.startsWith("https://") }
                ?: return@withContext null
            val authHeader = canvaServer.config.optJSONObject("headers")?.let { hdrs ->
                hdrs.keys().asSequence()
                    .firstOrNull { it.equals("Authorization", ignoreCase = true) }
                    ?.let { hdrs.optString(it) }
            }?.takeIf(String::isNotBlank) ?: return@withContext null

            val session = initializeSession(endpoint, authHeader)

            // Primary: official `read-design` with thumbnails + design_metadata (works for posters, slides, AND docs)
            val primaryArgs = JSONObject()
                .put("design_id", designIdOrUrl)
                .put(
                    "filter",
                    JSONObject()
                        .put("fields", JSONArray().put("design_metadata").put("thumbnails"))
                        .put("thumbnail_pages", JSONArray().put(1)),
                )
                .put("user_intent", "Preview Canva design thumbnail inside MH Custom chat")

            var responsePayload = callMcpTool(endpoint, authHeader, session, "read-design", primaryArgs)
            var parsed = extractPreviewData(responsePayload)

            // Fallback: `get-design-thumbnails`
            if (parsed.thumbUrl.isNullOrBlank() && parsed.inlineBytes == null) {
                val fallbackArgs = JSONObject()
                    .put("design_id", designIdOrUrl)
                    .put("limit", 1)
                    .put("user_intent", "Preview Canva design thumbnail inside MH Custom chat")
                responsePayload = callMcpTool(endpoint, authHeader, session, "get-design-thumbnails", fallbackArgs)
                val fallback = extractPreviewData(responsePayload)
                parsed = parsed.copy(
                    thumbUrl = fallback.thumbUrl ?: parsed.thumbUrl,
                    inlineBytes = fallback.inlineBytes ?: parsed.inlineBytes,
                    title = parsed.title ?: fallback.title,
                    editUrl = parsed.editUrl ?: fallback.editUrl,
                )
            }

            // Fallback 2: `get-design-pages`
            if (parsed.thumbUrl.isNullOrBlank() && parsed.inlineBytes == null) {
                val pagesArgs = JSONObject()
                    .put("design_id", designIdOrUrl)
                    .put("limit", 1)
                    .put("user_intent", "Preview first page thumbnail of Canva design")
                responsePayload = callMcpTool(endpoint, authHeader, session, "get-design-pages", pagesArgs)
                val pagesParsed = extractPreviewData(responsePayload)
                parsed = parsed.copy(
                    thumbUrl = pagesParsed.thumbUrl ?: parsed.thumbUrl,
                    inlineBytes = pagesParsed.inlineBytes ?: parsed.inlineBytes,
                    title = parsed.title ?: pagesParsed.title,
                    editUrl = parsed.editUrl ?: pagesParsed.editUrl,
                )
            }

            val bytes = parsed.inlineBytes
                ?: parsed.thumbUrl?.takeIf { it.startsWith("https://") }?.let(::downloadBytes)
                ?: return@withContext null

            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val scaled = scaleDownIfNeeded(decoded, maxDim = 1280)
            cacheFile.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            if (scaled !== decoded) decoded.recycle()
            val preview = CanvaDesignPreview(
                file = cacheFile,
                bitmap = scaled.asImageBitmap(),
                title = parsed.title?.takeIf(String::isNotBlank),
                editUrl = parsed.editUrl?.takeIf { it.startsWith("https://") },
            )
            memoryCache.put(safeKey, preview)
            preview
        }.getOrNull()
    }

    private data class McpSession(val sessionId: String?, val protocolVersion: String)

    private data class ParsedPreview(
        val thumbUrl: String? = null,
        val inlineBytes: ByteArray? = null,
        val title: String? = null,
        val editUrl: String? = null,
    )

    private fun initializeSession(endpoint: String, authHeader: String): McpSession {
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", "initialize")
            .put(
                "params",
                JSONObject()
                    .put("protocolVersion", INITIAL_PROTOCOL_VERSION)
                    .put("capabilities", JSONObject())
                    .put("clientInfo", JSONObject().put("name", "MH Custom").put("version", "1.0")),
            )
        val (reply, sessionId) = postMcp(
            endpoint = endpoint,
            authHeader = authHeader,
            session = McpSession(null, INITIAL_PROTOCOL_VERSION),
            body = payload,
            expectedId = 1,
        )
        val negotiatedVersion = runCatching {
            JSONObject(reply).optJSONObject("result")?.optString("protocolVersion")
                ?.takeIf(String::isNotBlank)
        }.getOrNull() ?: INITIAL_PROTOCOL_VERSION

        val session = McpSession(sessionId, negotiatedVersion)
        runCatching {
            val notify = JSONObject()
                .put("jsonrpc", "2.0")
                .put("method", "notifications/initialized")
            postMcp(endpoint, authHeader, session, notify, expectedId = null)
        }
        return session
    }

    private fun callMcpTool(
        endpoint: String,
        authHeader: String,
        session: McpSession,
        toolName: String,
        arguments: JSONObject,
    ): String {
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 2)
            .put("method", "tools/call")
            .put(
                "params",
                JSONObject()
                    .put("name", toolName)
                    .put("arguments", arguments),
            )
        return postMcp(endpoint, authHeader, session, payload, expectedId = 2).first
    }

    private fun postMcp(
        endpoint: String,
        authHeader: String,
        session: McpSession,
        body: JSONObject,
        expectedId: Int?,
    ): Pair<String, String?> {
        val bytes = body.toString().toByteArray(Charsets.UTF_8)
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json, text/event-stream")
            setRequestProperty("Authorization", authHeader)
            setRequestProperty("MCP-Protocol-Version", session.protocolVersion)
            setRequestProperty("User-Agent", USER_AGENT)
            if (!session.sessionId.isNullOrBlank()) {
                setRequestProperty("Mcp-Session-Id", session.sessionId)
            }
            setFixedLengthStreamingMode(bytes.size)
        }
        return try {
            conn.outputStream.use { it.write(bytes) }
            val nextSession = conn.getHeaderField("Mcp-Session-Id")
                ?: conn.getHeaderField("mcp-session-id")
                ?: session.sessionId
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            extractSseOrJson(text, expectedId) to nextSession
        } finally {
            conn.disconnect()
        }
    }

    private fun extractSseOrJson(raw: String, expectedId: Int?): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return trimmed
        val dataLines = trimmed.lineSequence()
            .filter { it.startsWith("data:") }
            .map { it.removePrefix("data:").trim() }
            .filter { it.startsWith("{") || it.startsWith("[") }
            .toList()
        if (expectedId != null) {
            dataLines.firstOrNull { line ->
                runCatching { JSONObject(line).optInt("id", -1) == expectedId }.getOrDefault(false)
            }?.let { return it }
        }
        return dataLines.lastOrNull() ?: trimmed
    }

    private fun extractPreviewData(rawJson: String): ParsedPreview {
        if (rawJson.isBlank()) return ParsedPreview()
        var bestThumb: String? = null
        var inlineBytes: ByteArray? = null
        var foundTitle: String? = null
        var foundEditUrl: String? = null

        fun isLikelyImageUrl(url: String, keyHint: String): Boolean {
            if (!url.startsWith("https://")) return false
            val low = url.lowercase()
            return keyHint.contains("thumb", true) ||
                "media.canva.com" in low ||
                "canva-usercontent" in low ||
                "media-public.canva" in low ||
                "document-export.canva" in low ||
                "document-image" in low ||
                "thumbnail" in low ||
                low.contains(".png") ||
                low.contains(".jpg") ||
                low.contains(".jpeg") ||
                low.contains(".webp")
        }

        fun inspectNode(node: Any?, keyHint: String = "") {
            when (node) {
                is JSONObject -> {
                    if (foundTitle == null) {
                        val t = node.optString("title").trim()
                        if (t.isNotBlank() && t.length <= 140) foundTitle = t
                    }
                    if (foundEditUrl == null) {
                        val eu = node.optString("edit_url").trim()
                        if (eu.startsWith("https://")) foundEditUrl = eu
                    }
                    // MCP inline image block: { "type": "image", "data": "<base64>", "mimeType": "image/png" }
                    if (inlineBytes == null && node.optString("type") == "image") {
                        val b64 = node.optString("data").trim()
                        if (b64.length > 64) {
                            runCatching {
                                val raw = Base64.decode(b64, Base64.DEFAULT)
                                if (raw.size > 100) inlineBytes = raw
                            }
                        }
                    }
                    val url = node.optString("url").replace("\\u0026", "&").trim()
                    if (bestThumb == null && isLikelyImageUrl(url, keyHint)) {
                        bestThumb = url
                    }
                    val thumbUrl = node.optString("thumbnail_url").replace("\\u0026", "&").trim()
                    if (bestThumb == null && thumbUrl.startsWith("https://")) {
                        bestThumb = thumbUrl
                    }
                    node.keys().forEach { k ->
                        if (k != "data") inspectNode(node.opt(k), k)
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        inspectNode(node.opt(i), keyHint)
                    }
                }
                is String -> {
                    val s = node.trim()
                    if ((s.startsWith("{") && s.endsWith("}")) || (s.startsWith("[") && s.endsWith("]"))) {
                        runCatching {
                            if (s.startsWith("{")) inspectNode(JSONObject(s), keyHint)
                            else inspectNode(JSONArray(s), keyHint)
                        }
                    } else if (bestThumb == null && s.contains("https://")) {
                        val unescaped = s.replace("\\u0026", "&").replace("\\/", "/")
                        val match = URL_EXTRACT_REGEX.findAll(unescaped)
                            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
                            .firstOrNull { u -> isLikelyImageUrl(u, keyHint) }
                        if (match != null) bestThumb = match
                    }
                }
            }
        }

        runCatching { inspectNode(JSONObject(rawJson)) }
        return ParsedPreview(
            thumbUrl = bestThumb,
            inlineBytes = inlineBytes,
            title = foundTitle,
            editUrl = foundEditUrl,
        )
    }

    private fun downloadBytes(url: String): ByteArray? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "image/*,*/*")
        }
        return try {
            if (conn.responseCode in 200..299) conn.inputStream.use { it.readBytes() } else null
        } finally {
            conn.disconnect()
        }
    }

    private fun decodeScaled(file: File): ImageBitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sample > 1280) sample *= 2
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )?.asImageBitmap()
    }.getOrNull()

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
