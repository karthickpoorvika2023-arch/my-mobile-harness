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
 * Fetches live preview thumbnails for Canva designs (`DA...`), media assets (`/M/M...`),
 * and shortlinks (`canva.link/...`) directly through the user's OAuth-connected Canva MCP
 * server (`read-design` / `get-design-thumbnails` / `get-design-pages` / `get-assets` /
 * `resolve-shortlink`), supporting Streamable HTTP + SSE responses, `MCP-Protocol-Version`
 * negotiation, `media.canva.com` URLs, and inline base64 PNGs.
 */
internal object CanvaMcpThumbnailFetcher {
    private const val INITIAL_PROTOCOL_VERSION = "2025-11-25"
    private const val HTTP_TIMEOUT_MS = 20_000
    private const val USER_AGENT = "MH-Custom/1.0 (Android)"
    private val memoryCache = LruCache<String, CanvaDesignPreview>(32)
    private val URL_EXTRACT_REGEX = Regex("""https://[^\s"'<>\\]+""")
    private val DESIGN_URL_ID_REGEX = Regex("""canva\.com/design/(DA[A-Za-z0-9_-]{6,})""", RegexOption.IGNORE_CASE)
    private val DESIGN_ID_REGEX = Regex("""\b(DA[A-Za-z0-9_-]{8,16})\b""")
    private val MEDIA_URL_ID_REGEX = Regex("""canva\.com/M/(M[A-Za-z0-9_-]{6,})""", RegexOption.IGNORE_CASE)
    private val MEDIA_ID_REGEX = Regex("""\b(M[A-Za-z0-9_-]{8,24})\b""")
    private val SHORTLINK_ID_REGEX = Regex("""canva\.link/([A-Za-z0-9_-]{4,})""", RegexOption.IGNORE_CASE)
    private val rpcIdCounter = java.util.concurrent.atomic.AtomicInteger(2)

    suspend fun fetchPreview(
        context: Context,
        designIdOrUrl: String,
        fallbackDesignId: String? = null,
        preferFresh: Boolean = false,
    ): CanvaDesignPreview? = withContext(Dispatchers.IO) {
        val rawInput = designIdOrUrl.trim().ifBlank { fallbackDesignId?.trim().orEmpty() }
        if (rawInput.isBlank()) return@withContext null

        val initialDesignId = fallbackDesignId?.trim()?.takeIf { DESIGN_ID_REGEX.matches(it) }
            ?: DESIGN_URL_ID_REGEX.find(rawInput)?.groupValues?.getOrNull(1)
            ?: DESIGN_ID_REGEX.find(rawInput)?.groupValues?.getOrNull(1)
        val initialMediaId = if (initialDesignId == null) {
            MEDIA_URL_ID_REGEX.find(rawInput)?.groupValues?.getOrNull(1)
                ?: rawInput.takeIf { !it.startsWith("http", ignoreCase = true) && MEDIA_ID_REGEX.matches(it) }
        } else {
            null
        }
        val shortlinkId = if (initialDesignId == null && initialMediaId == null) {
            SHORTLINK_ID_REGEX.find(rawInput)?.groupValues?.getOrNull(1)
        } else {
            null
        }

        val safeKey = (initialDesignId ?: initialMediaId ?: shortlinkId ?: rawInput)
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(64)
            .ifBlank { return@withContext null }

        val cacheDir = File(context.cacheDir, "canva_thumbs").apply { mkdirs() }
        val cacheFile = File(cacheDir, "$safeKey.png")

        fun loadCached(): CanvaDesignPreview? {
            memoryCache.get(safeKey)?.let { cached ->
                if (cached.file.isFile && cached.file.length() > 0L) return cached
            }
            if (cacheFile.isFile && cacheFile.length() > 0L) {
                decodeScaled(cacheFile)?.let { bmp ->
                    val result = CanvaDesignPreview(file = cacheFile, bitmap = bmp)
                    memoryCache.put(safeKey, result)
                    return result
                }
            }
            return null
        }

        if (!preferFresh) {
            loadCached()?.let { return@withContext it }
        }

        val fetched = runCatching {
            val store = ManagedMcpServers(context.applicationContext)
            var canvaServer = store.list().firstOrNull { McpOAuthClient.isCanvaServer(it) && it.enabled }
                ?: return@runCatching null
            McpOAuthClient.refreshIfExpired(canvaServer)?.let { refreshed ->
                store.put(listOf(refreshed), replacing = canvaServer.name)
                canvaServer = refreshed
            }
            val endpoint = canvaServer.config.optString("url")
                .ifBlank { canvaServer.config.optString("serverUrl") }
                .trim()
                .takeIf { it.startsWith("https://") }
                ?: return@runCatching null
            val authHeader = canvaServer.config.optJSONObject("headers")?.let { hdrs ->
                hdrs.keys().asSequence()
                    .firstOrNull { it.equals("Authorization", ignoreCase = true) }
                    ?.let { hdrs.optString(it) }
            }?.takeIf(String::isNotBlank) ?: return@runCatching null

            val session = initializeSession(endpoint, authHeader)

            var designId = initialDesignId
            var mediaId = initialMediaId
            var resolvedEditUrl: String? = null

            // Resolve `canva.link/<id>` shortlinks first so downstream tools receive a real ID.
            if (designId == null && mediaId == null && !shortlinkId.isNullOrBlank()) {
                val resolveArgs = JSONObject()
                    .put("shortlink_id", shortlinkId)
                    .put("user_intent", "Resolve Canva shortlink to preview thumbnail inside MH Custom chat")
                val resolvePayload = callMcpTool(endpoint, authHeader, session, "resolve-shortlink", resolveArgs)
                val resolvedUrl = URL_EXTRACT_REGEX.findAll(resolvePayload.replace("\\/", "/"))
                    .map { it.value.trimEnd('.', ',', ';', ')', ']', '"', '\'') }
                    .firstOrNull { it.contains("canva.com/", ignoreCase = true) }
                if (!resolvedUrl.isNullOrBlank()) {
                    resolvedEditUrl = resolvedUrl
                    designId = DESIGN_URL_ID_REGEX.find(resolvedUrl)?.groupValues?.getOrNull(1)
                        ?: DESIGN_ID_REGEX.find(resolvedUrl)?.groupValues?.getOrNull(1)
                    if (designId == null) {
                        mediaId = MEDIA_URL_ID_REGEX.find(resolvedUrl)?.groupValues?.getOrNull(1)
                    }
                }
            }

            var parsed = ParsedPreview(editUrl = resolvedEditUrl)

            // Route A: Media/image asset (`/M/M...`) via `get-assets`.
            if (designId == null && !mediaId.isNullOrBlank()) {
                val assetArgs = JSONObject()
                    .put("asset_ids", JSONArray().put(mediaId))
                    .put("user_intent", "Preview Canva generated image asset inside MH Custom chat")
                val assetPayload = callMcpTool(endpoint, authHeader, session, "get-assets", assetArgs)
                val assetParsed = extractPreviewData(assetPayload)
                parsed = parsed.copy(
                    thumbUrl = assetParsed.thumbUrl ?: parsed.thumbUrl,
                    inlineBytes = assetParsed.inlineBytes ?: parsed.inlineBytes,
                    title = parsed.title ?: assetParsed.title,
                    editUrl = assetParsed.editUrl ?: parsed.editUrl,
                )
            }

            // Route B: Editable design (`DA...`) via `read-design` -> `get-design-thumbnails` -> `get-design-pages`.
            val targetDesignId = designId
            if (!targetDesignId.isNullOrBlank()) {
                val primaryArgs = JSONObject()
                    .put("design_id", targetDesignId)
                    .put(
                        "filter",
                        JSONObject()
                            .put("fields", JSONArray().put("design_metadata").put("thumbnails"))
                            .put("thumbnail_pages", JSONArray().put(1)),
                    )
                    .put("user_intent", "Preview Canva design thumbnail inside MH Custom chat")

                var responsePayload = callMcpTool(endpoint, authHeader, session, "read-design", primaryArgs)
                val primaryParsed = extractPreviewData(responsePayload)
                parsed = parsed.copy(
                    thumbUrl = primaryParsed.thumbUrl ?: parsed.thumbUrl,
                    inlineBytes = primaryParsed.inlineBytes ?: parsed.inlineBytes,
                    title = parsed.title ?: primaryParsed.title,
                    editUrl = primaryParsed.editUrl ?: parsed.editUrl ?: "https://www.canva.com/design/$targetDesignId/edit",
                )

                // Fallback: `get-design-thumbnails`
                if (parsed.thumbUrl.isNullOrBlank() && parsed.inlineBytes == null) {
                    val fallbackArgs = JSONObject()
                        .put("design_id", targetDesignId)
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
                        .put("design_id", targetDesignId)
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
            }

            val bytes = parsed.inlineBytes
                ?: parsed.thumbUrl?.takeIf { it.startsWith("https://") }?.let(::downloadBytes)
                ?: return@runCatching null

            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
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

        fetched ?: if (preferFresh) loadCached() else null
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
        val rpcId = rpcIdCounter.getAndIncrement()
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", rpcId)
            .put("method", "tools/call")
            .put(
                "params",
                JSONObject()
                    .put("name", toolName)
                    .put("arguments", arguments),
            )
        return postMcp(endpoint, authHeader, session, payload, expectedId = rpcId).first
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
                keyHint.contains("preview", true) ||
                keyHint.contains("image", true) ||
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
                        val t = node.optString("title")
                            .ifBlank {
                                if (keyHint.contains("asset", true) ||
                                    keyHint.contains("media", true) ||
                                    keyHint.contains("design", true) ||
                                    keyHint.contains("meta", true)
                                ) {
                                    node.optString("name")
                                } else {
                                    ""
                                }
                            }
                            .trim()
                        if (t.isNotBlank() && t.length <= 140) foundTitle = t
                    }
                    if (foundEditUrl == null) {
                        val eu = node.optString("edit_url")
                            .ifBlank { node.optString("design_url") }
                            .ifBlank { node.optString("view_url") }
                            .trim()
                        if (eu.startsWith("https://") && eu.contains("canva.com/", ignoreCase = true)) {
                            foundEditUrl = eu
                        }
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
