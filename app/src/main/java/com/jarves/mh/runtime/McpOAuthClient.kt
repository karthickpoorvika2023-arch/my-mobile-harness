package com.jarves.mh.runtime

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class McpOAuthMetadata(
    val resource: String,
    val authorizationEndpoint: String,
    val tokenEndpoint: String,
    val registrationEndpoint: String?,
    val scopes: List<String>,
)

internal data class McpOAuthTokenResult(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtMs: Long?,
    val clientId: String,
    val clientSecret: String?,
    val tokenEndpoint: String,
    val resource: String,
    val scope: String?,
)

/**
 * Pure-Android RFC 8252 / MCP Spec OAuth 2.0 + PKCE (S256) + Dynamic Client Registration helper.
 * Uses a loopback `127.0.0.1` callback listener (required by Canva MCP and other remote MCP servers)
 * and opens the system Chrome Custom Tab so user credentials never pass through the app.
 */
internal object McpOAuthClient {
    private const val TIMEOUT_MS = 180_000
    private const val HTTP_TIMEOUT_MS = 15_000
    private const val RETURN_DEEP_LINK = "mhcustom://oauth/done"

    // Preferred design/account scopes for Canva MCP so users aren't prompted for unrelated help scopes.
    private val PREFERRED_CANVA_SCOPES = listOf(
        "profile:read",
        "design:meta:read",
        "design:content:read",
        "design:content:write",
        "folder:read",
        "folder:write",
        "asset:read",
        "asset:write",
        "brandtemplate:meta:read",
        "brandtemplate:content:read",
        "brandtemplate:content:write",
        "brandkit:read",
        "comment:read",
        "comment:write",
    )

    suspend fun authorizeAndSave(
        context: Context,
        server: ManagedMcpServer,
        toolbarColorArgb: Int,
        onStatus: (String) -> Unit,
    ): ManagedMcpServer = withContext(Dispatchers.IO) {
        val endpointUrl = server.config.optString("url").ifBlank { server.config.optString("serverUrl") }.trim()
        require(endpointUrl.startsWith("https://")) {
            "OAuth sign-in requires an HTTPS MCP endpoint URL."
        }

        onStatus("Discovering OAuth endpoints…")
        val metadata = discoverMetadata(endpointUrl)

        val serverSocket = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        serverSocket.soTimeout = TIMEOUT_MS
        val redirectUri = "http://127.0.0.1:${serverSocket.localPort}/callback"

        try {
            onStatus("Registering OAuth client…")
            val registrationEndpoint = metadata.registrationEndpoint
                ?: error("This MCP server does not support automatic OAuth registration.")
            val (clientId, clientSecret) = registerClient(registrationEndpoint, redirectUri)

            val codeVerifier = randomUrlSafe(32)
            val codeChallenge = sha256UrlSafe(codeVerifier)
            val state = randomUrlSafe(16)
            val scopeStr = selectScopes(endpointUrl, metadata.scopes)

            val authUri = buildAuthUri(
                metadata = metadata,
                clientId = clientId,
                redirectUri = redirectUri,
                state = state,
                codeChallenge = codeChallenge,
                scope = scopeStr,
            )

            onStatus("Opening browser login…")
            withContext(Dispatchers.Main) {
                openCustomTab(context, authUri, toolbarColorArgb)
            }

            onStatus("Waiting for approval in browser…")
            val code = waitForCallbackCode(serverSocket, state)

            onStatus("Exchanging authorization code…")
            val tokens = exchangeCodeForTokens(
                tokenEndpoint = metadata.tokenEndpoint,
                code = code,
                redirectUri = redirectUri,
                clientId = clientId,
                clientSecret = clientSecret,
                codeVerifier = codeVerifier,
                resource = metadata.resource,
                fallbackScope = scopeStr,
            )

            applyTokensToServer(server, tokens)
        } finally {
            runCatching { serverSocket.close() }
        }
    }

    suspend fun refreshIfExpired(server: ManagedMcpServer): ManagedMcpServer? = withContext(Dispatchers.IO) {
        val oauth = server.config.optJSONObject("oauth") ?: return@withContext null
        val refreshToken = oauth.optString("refreshToken").takeIf(String::isNotBlank) ?: return@withContext null
        val tokenEndpoint = oauth.optString("tokenEndpoint").takeIf(String::isNotBlank) ?: return@withContext null
        val clientId = oauth.optString("clientId").takeIf(String::isNotBlank) ?: return@withContext null
        val expiresAt = oauth.optLong("expiresAtMs", 0L)
        // Refresh when within 2 minutes of expiry.
        if (expiresAt > 0L && System.currentTimeMillis() + 120_000L < expiresAt) return@withContext null

        val clientSecret = oauth.optString("clientSecret").takeIf(String::isNotBlank)
        val resource = oauth.optString("resource").ifBlank {
            server.config.optString("url").ifBlank { server.config.optString("serverUrl") }
        }
        val params = linkedMapOf(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to clientId,
        )
        if (!clientSecret.isNullOrBlank()) params["client_secret"] = clientSecret
        if (resource.isNotBlank()) params["resource"] = resource

        val json = runCatching { postForm(tokenEndpoint, params) }.getOrNull() ?: return@withContext null
        val accessToken = json.optString("access_token").takeIf(String::isNotBlank) ?: return@withContext null
        val newRefresh = json.optString("refresh_token").takeIf(String::isNotBlank) ?: refreshToken
        val expiresIn = json.optLong("expires_in", 0L)
        val nextExpiry = if (expiresIn > 0L) System.currentTimeMillis() + expiresIn * 1000L else null
        applyTokensToServer(
            server,
            McpOAuthTokenResult(
                accessToken = accessToken,
                refreshToken = newRefresh,
                expiresAtMs = nextExpiry,
                clientId = clientId,
                clientSecret = clientSecret,
                tokenEndpoint = tokenEndpoint,
                resource = resource,
                scope = json.optString("scope").takeIf(String::isNotBlank),
            ),
        )
    }

    fun hasOAuthTokens(server: ManagedMcpServer): Boolean {
        val oauth = server.config.optJSONObject("oauth") ?: return false
        return oauth.optLong("connectedAtMs", 0L) > 0L || oauth.optString("refreshToken").isNotBlank()
    }

    fun isCanvaServer(server: ManagedMcpServer): Boolean {
        val url = server.config.optString("url").ifBlank { server.config.optString("serverUrl") }
        return url.contains("canva.com", ignoreCase = true) || server.name.equals("canva", ignoreCase = true)
    }

    private fun discoverMetadata(endpointUrl: String): McpOAuthMetadata {
        val parsed = URI(endpointUrl)
        val origin = "${parsed.scheme}://${parsed.authority}"

        val prJson = runCatching { httpGetJson("$origin/.well-known/oauth-protected-resource") }.getOrNull()
        val authServer = prJson?.optJSONArray("authorization_servers")
            ?.takeIf { it.length() > 0 }
            ?.optString(0)
            ?.takeIf(String::isNotBlank)
            ?: origin
        val resource = prJson?.optString("resource")?.takeIf(String::isNotBlank) ?: endpointUrl
        val supportedScopes = prJson?.optJSONArray("scopes_supported")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf(String::isNotBlank) }
        }.orEmpty()

        val asBase = authServer.trimEnd('/')
        val asJson = runCatching { httpGetJson("$asBase/.well-known/oauth-authorization-server") }.getOrNull()
            ?: runCatching { httpGetJson("$asBase/.well-known/openid-configuration") }.getOrNull()
            ?: error("Could not discover OAuth metadata for $authServer.")

        val authEndpoint = asJson.optString("authorization_endpoint").takeIf(String::isNotBlank)
            ?: error("OAuth server metadata is missing authorization_endpoint.")
        val tokenEndpoint = asJson.optString("token_endpoint").takeIf(String::isNotBlank)
            ?: error("OAuth server metadata is missing token_endpoint.")
        val regEndpoint = asJson.optString("registration_endpoint").takeIf(String::isNotBlank)
        val fallbackScopes = if (supportedScopes.isNotEmpty()) {
            supportedScopes
        } else {
            asJson.optJSONArray("scopes_supported")?.let { arr ->
                (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf(String::isNotBlank) }
            }.orEmpty()
        }

        return McpOAuthMetadata(
            resource = resource,
            authorizationEndpoint = authEndpoint,
            tokenEndpoint = tokenEndpoint,
            registrationEndpoint = regEndpoint,
            scopes = fallbackScopes,
        )
    }

    private fun registerClient(registrationEndpoint: String, redirectUri: String): Pair<String, String?> {
        val payload = JSONObject()
            .put("client_name", "MH Custom")
            .put("redirect_uris", JSONArray().put(redirectUri))
            .put("grant_types", JSONArray().put("authorization_code").put("refresh_token"))
            .put("response_types", JSONArray().put("code"))
            .put("token_endpoint_auth_method", "none")

        val response = postJson(registrationEndpoint, payload)
        val clientId = response.optString("client_id").takeIf(String::isNotBlank)
            ?: error("OAuth registration did not return a client_id.")
        val clientSecret = response.optString("client_secret").takeIf(String::isNotBlank)
        return clientId to clientSecret
    }

    private fun selectScopes(endpointUrl: String, serverScopes: List<String>): String? {
        if (serverScopes.isEmpty()) return null
        return if (endpointUrl.contains("canva.com", ignoreCase = true)) {
            val preferred = PREFERRED_CANVA_SCOPES.filter { it in serverScopes }
            (if (preferred.isNotEmpty()) preferred else serverScopes).joinToString(" ")
        } else {
            serverScopes.joinToString(" ")
        }
    }

    private fun buildAuthUri(
        metadata: McpOAuthMetadata,
        clientId: String,
        redirectUri: String,
        state: String,
        codeChallenge: String,
        scope: String?,
    ): Uri {
        val builder = Uri.parse(metadata.authorizationEndpoint).buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("resource", metadata.resource)
        if (!scope.isNullOrBlank()) {
            builder.appendQueryParameter("scope", scope)
        }
        return builder.build()
    }

    private fun openCustomTab(context: Context, uri: Uri, toolbarColorArgb: Int) {
        val customTabIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            putExtras(Bundle().apply {
                putBinder("android.support.customtabs.extra.SESSION", null)
            })
            putExtra("android.support.customtabs.extra.TOOLBAR_COLOR", toolbarColorArgb)
            putExtra("android.support.customtabs.extra.TITLE_VISIBILITY", 1)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(customTabIntent) }
            .onFailure { context.startActivity(fallback) }
    }

    private fun waitForCallbackCode(serverSocket: ServerSocket, expectedState: String): String {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val socket = try {
                serverSocket.accept()
            } catch (_: SocketTimeoutException) {
                error("Sign-in timed out. Please try again.")
            }
            socket.use { sock ->
                sock.soTimeout = 10_000
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val requestLine = reader.readLine().orEmpty()
                // Drain remaining request headers cleanly.
                while (true) {
                    val line = reader.readLine()
                    if (line.isNullOrEmpty()) break
                }
                val pathAndQuery = requestLine.split(" ").getOrNull(1).orEmpty()
                if (!pathAndQuery.startsWith("/callback")) {
                    writeHttpResponse(sock, 404, "Not found", "Ignore")
                    return@use
                }
                val query = pathAndQuery.substringAfter("?", "")
                val params = parseQuery(query)
                val err = params["error"]
                if (!err.isNullOrBlank()) {
                    val desc = params["error_description"].orEmpty().ifBlank { err }
                    writeCallbackHtml(sock, success = false, message = desc)
                    error("Authorization denied: $desc")
                }
                val state = params["state"].orEmpty()
                if (state != expectedState) {
                    writeCallbackHtml(sock, success = false, message = "Security state mismatch.")
                    error("OAuth state mismatch. Please retry sign-in.")
                }
                val code = params["code"].orEmpty()
                if (code.isBlank()) {
                    writeCallbackHtml(sock, success = false, message = "Missing authorization code.")
                    error("OAuth callback did not include an authorization code.")
                }
                writeCallbackHtml(sock, success = true, message = "Connected to MH Custom! Returning to app…")
                return code
            }
        }
        error("Sign-in timed out. Please try again.")
    }

    private fun exchangeCodeForTokens(
        tokenEndpoint: String,
        code: String,
        redirectUri: String,
        clientId: String,
        clientSecret: String?,
        codeVerifier: String,
        resource: String,
        fallbackScope: String?,
    ): McpOAuthTokenResult {
        val params = linkedMapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to redirectUri,
            "client_id" to clientId,
            "code_verifier" to codeVerifier,
            "resource" to resource,
        )
        if (!clientSecret.isNullOrBlank()) {
            params["client_secret"] = clientSecret
        }
        val json = postForm(tokenEndpoint, params)
        val accessToken = json.optString("access_token").takeIf(String::isNotBlank)
            ?: error("Token response did not contain an access_token.")
        val refreshToken = json.optString("refresh_token").takeIf(String::isNotBlank)
        val expiresIn = json.optLong("expires_in", 0L)
        val expiresAtMs = if (expiresIn > 0L) System.currentTimeMillis() + expiresIn * 1000L else null
        return McpOAuthTokenResult(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtMs = expiresAtMs,
            clientId = clientId,
            clientSecret = clientSecret,
            tokenEndpoint = tokenEndpoint,
            resource = resource,
            scope = json.optString("scope").takeIf(String::isNotBlank) ?: fallbackScope,
        )
    }

    private fun applyTokensToServer(server: ManagedMcpServer, tokens: McpOAuthTokenResult): ManagedMcpServer {
        val updatedConfig = JSONObject(server.config.toString())
        val existingHeaders = updatedConfig.optJSONObject("headers") ?: JSONObject()
        val headersCopy = JSONObject(existingHeaders.toString())
        headersCopy.keys().asSequence()
            .filter { it.equals("Authorization", ignoreCase = true) }
            .toList()
            .forEach(headersCopy::remove)
        headersCopy.put("Authorization", "Bearer ${tokens.accessToken}")
        updatedConfig.put("headers", headersCopy)

        val oauthJson = JSONObject()
            .put("clientId", tokens.clientId)
            .put("tokenEndpoint", tokens.tokenEndpoint)
            .put("resource", tokens.resource)
            .put("connectedAtMs", System.currentTimeMillis())
        if (!tokens.clientSecret.isNullOrBlank()) oauthJson.put("clientSecret", tokens.clientSecret)
        if (!tokens.refreshToken.isNullOrBlank()) oauthJson.put("refreshToken", tokens.refreshToken)
        if (tokens.expiresAtMs != null) oauthJson.put("expiresAtMs", tokens.expiresAtMs)
        if (!tokens.scope.isNullOrBlank()) oauthJson.put("scope", tokens.scope)
        updatedConfig.put("oauth", oauthJson)

        return server.copy(config = updatedConfig, enabled = true)
    }

    private fun writeCallbackHtml(socket: java.net.Socket, success: Boolean, message: String) {
        val color = if (success) "#16A34A" else "#DC2626"
        val title = if (success) "Connected!" else "Sign-in Failed"
        val safeMsg = message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val body = """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <title>$title</title>
              <style>
                body { margin:0; font-family:system-ui,sans-serif; background:#0F1115; color:#F5F7FA; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; text-align:center; }
                .card { max-width:360px; background:#1A1D24; border:1px solid #2A2F3A; border-radius:20px; padding:28px 22px; }
                .badge { width:54px; height:54px; border-radius:50%; background:$color; color:#fff; font-size:28px; line-height:54px; margin:0 auto 14px; }
                h1 { font-size:20px; margin:0 0 8px; }
                p { font-size:14px; color:#B7C0CC; margin:0 0 20px; line-height:1.45; }
                a.btn { display:inline-block; background:#3B82F6; color:#fff; text-decoration:none; padding:12px 24px; border-radius:999px; font-weight:600; font-size:14px; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="badge">${if (success) "&#10003;" else "!"}</div>
                <h1>$title</h1>
                <p>$safeMsg</p>
                <a class="btn" href="$RETURN_DEEP_LINK">Return to MH Custom</a>
              </div>
              <script>setTimeout(function(){ window.location.href = "$RETURN_DEEP_LINK"; }, 600);</script>
            </body>
            </html>
        """.trimIndent()
        writeHttpResponse(socket, if (success) 200 else 400, "text/html; charset=utf-8", body)
    }

    private fun writeHttpResponse(socket: java.net.Socket, status: Int, contentType: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val statusText = if (status == 200) "OK" else "Error"
        val headers = "HTTP/1.1 $status $statusText\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        runCatching {
            val out = socket.getOutputStream()
            out.write(headers.toByteArray(Charsets.US_ASCII))
            out.write(bytes)
            out.flush()
        }
    }

    private fun parseQuery(query: String): Map<String, String> =
        query.split("&")
            .filter(String::isNotBlank)
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else {
                    val key = URLDecoder.decode(part.substring(0, idx), "UTF-8")
                    val value = URLDecoder.decode(part.substring(idx + 1), "UTF-8")
                    key to value
                }
            }.toMap()

    private fun httpGetJson(url: String): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("OAuth discovery HTTP $code at $url")
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun postJson(url: String, body: JSONObject): JSONObject {
        val bytes = body.toString().toByteArray(Charsets.UTF_8)
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setFixedLengthStreamingMode(bytes.size)
        }
        return try {
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(text).optString("error_description").ifBlank { JSONObject(text).optString("error") }
                }.getOrDefault("").ifBlank { "HTTP $code" }
                error("OAuth registration failed: $errMsg")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun postForm(url: String, params: Map<String, String>): JSONObject {
        val encoded = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val bytes = encoded.toByteArray(Charsets.UTF_8)
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
            setFixedLengthStreamingMode(bytes.size)
        }
        return try {
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(text).optString("error_description").ifBlank { JSONObject(text).optString("error") }
                }.getOrDefault("").ifBlank { "HTTP $code" }
                error("OAuth token request failed: $errMsg")
            }
            JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun randomUrlSafe(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun sha256UrlSafe(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }
}
