package com.jarves.mh.runtime

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiOpenAiCompatGatewayTest {
    @Test
    fun detectsGoogleAiStudioOpenAiEndpointOnly() {
        assertTrue(isGoogleAiStudioOpenAiEndpoint("https://generativelanguage.googleapis.com/v1beta/openai"))
        assertTrue(isGoogleAiStudioOpenAiEndpoint("https://generativelanguage.googleapis.com/v1beta/openai/"))
        assertFalse(isGoogleAiStudioOpenAiEndpoint("https://api.groq.com/openai/v1"))
        assertFalse(isGoogleAiStudioOpenAiEndpoint("https://generativelanguage.googleapis.com/v1beta"))
        assertFalse(isGoogleAiStudioOpenAiEndpoint(""))
    }

    @Test
    fun stripsUnsupportedFieldsAndRewritesDeveloperRoleAndModelPrefix() {
        val request = JSONObject()
            .put("model", "models/gemini-3.5-flash-lite")
            .put("store", false)
            .put("service_tier", "auto")
            .put("parallel_tool_calls", true)
            .put("stream_options", JSONObject().put("include_usage", true))
            .put("presence_penalty", 0.1)
            .put("frequency_penalty", 0.2)
            .put("reasoning_effort", "minimal")
            .put("max_completion_tokens", 1024)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "developer").put("content", "Be concise."))
                    .put(JSONObject().put("role", "user").put("content", "Hi")),
            )
            .put(
                "tools",
                JSONArray().put(
                    JSONObject()
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject()
                                .put("name", "read_file")
                                .put("strict", true)
                                .put(
                                    "parameters",
                                    JSONObject()
                                        .put("\$schema", "https://json-schema.org/draft/2020-12/schema")
                                        .put("type", "object")
                                        .put("additionalProperties", false)
                                        .put(
                                            "properties",
                                            JSONObject().put(
                                                "path",
                                                JSONObject()
                                                    .put("type", JSONArray().put("string").put("null"))
                                                    .put("const", "a.kt"),
                                            ),
                                        ),
                                ),
                        ),
                ),
            )

        val sanitized = sanitizeGeminiOpenAiRequest(request)
        assertEquals("gemini-3.5-flash-lite", sanitized.getString("model"))
        assertEquals(1024, sanitized.getInt("max_tokens"))
        assertFalse(sanitized.has("max_completion_tokens"))
        assertFalse(sanitized.has("store"))
        assertFalse(sanitized.has("service_tier"))
        assertFalse(sanitized.has("parallel_tool_calls"))
        assertFalse(sanitized.has("stream_options"))
        assertFalse(sanitized.has("presence_penalty"))
        assertFalse(sanitized.has("frequency_penalty"))
        assertFalse(sanitized.has("reasoning_effort"))
        assertEquals("system", sanitized.getJSONArray("messages").getJSONObject(0).getString("role"))

        val fn = sanitized.getJSONArray("tools").getJSONObject(0).getJSONObject("function")
        assertFalse(fn.has("strict"))
        val params = fn.getJSONObject("parameters")
        assertFalse(params.has("\$schema"))
        assertFalse(params.has("additionalProperties"))
        val pathSchema = params.getJSONObject("properties").getJSONObject("path")
        assertEquals("string", pathSchema.getString("type"))
        assertTrue(pathSchema.getBoolean("nullable"))
        assertFalse(pathSchema.has("const"))
        assertEquals("a.kt", pathSchema.getJSONArray("enum").getString(0))
    }

    @Test
    fun unwrapsGeminiArrayErrorIntoOpenAiErrorObject() {
        val raw = """[{"error":{"code":400,"message":"Unknown name \"store\": Cannot find field.","status":"INVALID_ARGUMENT"}}]"""
        val normalized = JSONObject(normalizeGeminiErrorBody(raw, 400))
        val error = normalized.getJSONObject("error")
        assertEquals(400, error.getInt("code"))
        assertEquals("Unknown name \"store\": Cannot find field.", error.getString("message"))
        assertEquals("api_error", error.getString("type"))
    }

    @Test
    fun proxyForwardsChunkedRequestSanitizesPayloadAndUnwrapsErrors() {
        val seenBody = AtomicReference("")
        val upstream = FakeUpstream { reqBody ->
            seenBody.set(reqBody)
            Triple(400, "application/json", """[{"error":{"code":400,"message":"Bad field detected"}}]""")
        }.start()
        val gateway = GeminiOpenAiCompatGateway(
            "http://127.0.0.1:${upstream.port}/v1beta/openai/",
            "test-key",
        ).start()
        try {
            val conn = URL("${gateway.url}/chat/completions").openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setChunkedStreamingMode(0)
            conn.setRequestProperty("Content-Type", "application/json")
            val payload = JSONObject()
                .put("model", "models/gemini-3.5-flash-lite")
                .put("store", false)
                .put("messages", JSONArray().put(JSONObject().put("role", "developer").put("content", "Hi")))
            conn.outputStream.use { it.write(payload.toString().toByteArray()) }

            assertEquals(400, conn.responseCode)
            val errBody = JSONObject(conn.errorStream.readBytes().decodeToString())
            assertEquals("Bad field detected", errBody.getJSONObject("error").getString("message"))

            val forwarded = JSONObject(seenBody.get())
            assertEquals("gemini-3.5-flash-lite", forwarded.getString("model"))
            assertFalse(forwarded.has("store"))
            assertEquals("system", forwarded.getJSONArray("messages").getJSONObject(0).getString("role"))
        } finally {
            gateway.close()
            upstream.close()
        }
    }

    @Test
    fun proxyCapturesAndReinjectsThoughtSignatureAcrossTurns() {
        val secondBody = AtomicReference("")
        var calls = 0
        val upstream = FakeUpstream { reqBody ->
            calls++
            if (calls == 1) {
                val sse = buildString {
                    appendLine(
                        "data: " + JSONObject().put(
                            "choices",
                            JSONArray().put(
                                JSONObject().put(
                                    "delta",
                                    JSONObject().put(
                                        "tool_calls",
                                        JSONArray().put(
                                            JSONObject()
                                                .put("index", 0)
                                                .put("id", "call_1")
                                                .put(
                                                    "extra_content",
                                                    JSONObject().put("google", JSONObject().put("thought_signature", "sig_abc")),
                                                ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    )
                    appendLine()
                    appendLine("data: [DONE]")
                    appendLine()
                }
                Triple(200, "text/event-stream", sse)
            } else {
                secondBody.set(reqBody)
                Triple(200, "application/json", """{"choices":[{"message":{"role":"assistant","content":"Done"}}]}""")
            }
        }.start()
        val gateway = GeminiOpenAiCompatGateway(
            "http://127.0.0.1:${upstream.port}/v1beta/openai",
            "test-key",
        ).start()
        try {
            val c1 = URL("${gateway.url}/chat/completions").openConnection() as HttpURLConnection
            c1.requestMethod = "POST"
            c1.doOutput = true
            c1.setRequestProperty("Content-Type", "application/json")
            c1.outputStream.use {
                it.write("""{"model":"models/gemini-3.5-flash-lite","stream":true,"messages":[{"role":"user","content":"Hi"}]}""".toByteArray())
            }
            assertEquals(200, c1.responseCode)
            val streamText = c1.inputStream.readBytes().decodeToString()
            assertTrue(streamText.contains("sig_abc"))

            val c2 = URL("${gateway.url}/chat/completions").openConnection() as HttpURLConnection
            c2.requestMethod = "POST"
            c2.doOutput = true
            c2.setRequestProperty("Content-Type", "application/json")
            val turn2 = JSONObject()
                .put("model", "models/gemini-3.5-flash-lite")
                .put(
                    "messages",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "assistant")
                            .put("tool_calls", JSONArray().put(JSONObject().put("id", "call_1").put("type", "function"))),
                    ),
                )
            c2.outputStream.use { it.write(turn2.toString().toByteArray()) }
            assertEquals(200, c2.responseCode)
            c2.inputStream.readBytes()

            val forwarded = JSONObject(secondBody.get())
            val sig = forwarded
                .getJSONArray("messages").getJSONObject(0)
                .getJSONArray("tool_calls").getJSONObject(0)
                .getJSONObject("extra_content")
                .getJSONObject("google")
                .getString("thought_signature")
            assertEquals("sig_abc", sig)
        } finally {
            gateway.close()
            upstream.close()
        }
    }

    private class FakeUpstream(
        private val handler: (String) -> Triple<Int, String, String>,
    ) : AutoCloseable {
        private val running = AtomicBoolean(true)
        private val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        val port: Int = server.localPort

        fun start(): FakeUpstream = apply {
            Thread({
                while (running.get()) {
                    val socket = runCatching { server.accept() }.getOrNull() ?: continue
                    socket.use { s ->
                        val input = BufferedInputStream(s.getInputStream())
                        readLine(input) ?: return@use
                        var contentLength = 0
                        while (true) {
                            val line = readLine(input) ?: return@use
                            if (line.isEmpty()) break
                            if (line.startsWith("content-length:", ignoreCase = true)) {
                                contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                            }
                        }
                        val bodyBytes = ByteArray(contentLength)
                        var offset = 0
                        while (offset < contentLength) {
                            val n = input.read(bodyBytes, offset, contentLength - offset)
                            if (n < 0) break
                            offset += n
                        }
                        val (code, contentType, resp) = handler(bodyBytes.decodeToString(0, offset))
                        val respBytes = resp.toByteArray(Charsets.UTF_8)
                        val reason = if (code in 200..299) "OK" else "Error"
                        val out = s.getOutputStream()
                        out.write(
                            "HTTP/1.1 $code $reason\r\nContent-Type: $contentType\r\nContent-Length: ${respBytes.size}\r\nConnection: close\r\n\r\n".toByteArray(),
                        )
                        out.write(respBytes)
                        out.flush()
                    }
                }
            }, "fake-upstream").apply { isDaemon = true; start() }
        }

        private fun readLine(input: BufferedInputStream): String? {
            val out = ByteArrayOutputStream()
            while (true) {
                val b = input.read()
                if (b < 0) return if (out.size() == 0) null else out.toByteArray().decodeToString()
                if (b == '\n'.code) return out.toByteArray().decodeToString().trimEnd('\r')
                out.write(b)
            }
        }

        override fun close() {
            running.set(false)
            runCatching { server.close() }
        }
    }
}
