package com.jarves.mh.runtime

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
)

/**
 * Fetches live preview thumbnails for Canva designs directly through the user's
 * OAuth-connected Canva MCP server (`read-design` with `thumbnails`, falling back
 * to `get-design-thumbnails`), caching results both in memory and in `cacheDir`.
 */
internal object CanvaMcpThumbnailFetcher {
    private const val HTTP_TIMEOUT_MS = 18_000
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

            val sessionId = initializeSession(endpoint, authHeader)

            // Primary: official `read-design` with thumbnails + design_metadata (works for posters, slides, AND docs)
            val primaryArgs = JSONObject()
                .put("design_id", designIdOrUrl)
                .put(
                    "filter",
                    JSONObject()
                        .put("fields", JSONArray().put("thumbnails").put("design_metadata"))
                        .put("thumbnail_pages", JSONArray().put(1)),
                )
                .put("user_intent", "Preview Canva design thumbnail inside MH Custom chat")

            var responsePayload = callMcpTool(endpoint, authHeader, sessionId, "read-design", primaryArgs)
            var (thumbUrl, title) = extractThumbnailAndTitle(responsePayload)

            // Fallback: `get-design-thumbnails`
            if (thumbUrl.isNullOrBlank()) {
                val fallbackArgs = JSONObject()
                    .put("design_id", designIdOrUrl)
                    .put("limit", 1)
                    .put("user_intent", "Preview Canva design thumbnail inside MH Custom chat")
                responsePayload = callMcpTool(endpoint, authHeader, sessionId, "get-design-thumbnails", fallbackArgs)
                val fallbackPair = extractThumbnailAndTitle(responsePayload)
                thumbUrl = fallbackPair.first
                if (title.isNullOrBlank()) title = fallbackPair.second
            }

            val finalUrl = thumbUrl?.takeIf { it.startsWith("https://") } ?: return@withContext null
            val bytes = downloadBytes(finalUrl) ?: return@withContext null
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val scaled = scaleDownIfNeeded(decoded, maxDim = 1280)
            cacheFile.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            if (scaled !== decoded) decoded.recycle()
            val preview = CanvaDesignPreview(
                file = cacheFile,
                bitmap = scaled.asImageBitmap(),
                title = title?.takeIf(String::isNotBlank),
            )
            memoryCache.put(safeKey, preview)
            preview
        }.getOrNull()
    }

    private fun initializeSession(endpoint: String, authHeader: String): String? {
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", "initialize")
            .put(
                "params",
                JSONObject()
                    .put("protocolVersion", "2025-03-26")
                    .put("capabilities", JSONObject())
                    .put("clientInfo", JSONObject().put("name", "MH Custom").put("version", "1.0")),
            )
        val (_, sessionId) = postMcp(endpoint, authHeader, null, payload)
        runCatching {
            val notify = JSONObject()
                .put("jsonrpc", "2.0")
                .put("method", "notifications/initialized")
            postMcp(endpoint, authHeader, sessionId, notify)
        }
        return sessionId
    }

    private fun callMcpTool(
        endpoint: String,
        authHeader: String,
        sessionId: String?,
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
        return postMcp(endpoint, authHeader, sessionId, payload).first
    }

    private fun postMcp(
        endpoint: String,
        authHeader: String,
        sessionId: String?,
        body: JSONObject,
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
            if (!sessionId.isNullOrBlank()) {
                setRequestProperty("Mcp-Session-Id", sessionId)
            }
            setFixedLengthStreamingMode(bytes.size)
        }
        return try {
            conn.outputStream.use { it.write(bytes) }
            val nextSession = conn.getHeaderField("Mcp-Session-Id")
                ?: conn.getHeaderField("mcp-session-id")
                ?: sessionId
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            extractSseOrJson(text) to nextSession
        } finally {
            conn.disconnect()
        }
    }

    private fun extractSseOrJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return trimmed
        val dataLines = trimmed.lineSequence()
            .filter { it.startsWith("data:") }
            .map { it.removePrefix("data:").trim() }
            .filter { it.startsWith("{") || it.startsWith("[") }
            .toList()
        return dataLines.lastOrNull() ?: trimmed
    }

    private fun extractThumbnailAndTitle(rawJson: String): Pair<String?, String?> {
        if (rawJson.isBlank()) return null to null
        var bestThumb: String? = null
        var foundTitle: String? = null

        fun inspectNode(node: Any?, keyHint: String = "") {
            when (node) {
                is JSONObject -> {
                    if (foundTitle == null) {
                        val t = node.optString("title").trim()
                        if (t.isNotBlank() && t.length <= 120) foundTitle = t
                    }
                    // Direct thumbnail objects like { "url": "https://...", "width": ... }
                    val url = node.optString("url").trim()
                    if (bestThumb == null && url.startsWith("https://") &&
                        (keyHint.contains("thumb", true) ||
                            url.contains("canva-usercontent", true) ||
                            url.contains("media-public.canva", true) ||
                            url.contains("document-export.canva", true) ||
                            url.contains("thumbnail", true) ||
                            node.has("width") || node.has("height"))
                    ) {
                        bestThumb = url
                    }
                    val thumbUrl = node.optString("thumbnail_url").trim()
                    if (bestThumb == null && thumbUrl.startsWith("https://")) {
                        bestThumb = thumbUrl
                    }
                    node.keys().forEach { k ->
                        inspectNode(node.opt(k), k)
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
                    } else if (bestThumb == null) {
                        val match = URL_EXTRACT_REGEX.findAll(s)
                            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
                            .firstOrNull { u ->
                                u.contains("canva-usercontent", true) ||
                                    u.contains("document-export.canva", true) ||
                                    u.contains("thumbnail", true) ||
                                    u.contains(".png", true) ||
                                    u.contains(".jpg", true) ||
                                    u.contains(".webp", true)
                            }
                        if (match != null) bestThumb = match
                    }
                }
            }
        }

        runCatching { inspectNode(JSONObject(rawJson)) }
        return bestThumb to foundTitle
    }

    private fun downloadBytes(url: String): ByteArray? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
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
