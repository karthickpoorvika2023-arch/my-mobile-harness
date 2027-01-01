package com.jarves.mh.runtime

import com.sun.net.httpserver.HttpServer
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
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
        val upstream = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        upstream.createContext("/v1beta/openai/chat/completions") { exchange ->
            seenBody.set(exchange.requestBody.readBytes().decodeToString())
            val err = """[{"error":{"code":400,"message":"Bad field detected"}}]""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(400, err.size.toLong())
            exchange.responseBody.use { it.write(err) }
        }
        upstream.start()
        val gateway = GeminiOpenAiCompatGateway(
            "http://127.0.0.1:${upstream.address.port}/v1beta/openai/",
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
            upstream.stop(0)
        }
    }

    @Test
    fun proxyCapturesAndReinjectsThoughtSignatureAcrossTurns() {
        val secondBody = AtomicReference("")
        var calls = 0
        val upstream = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        upstream.createContext("/v1beta/openai/chat/completions") { exchange ->
            val req = exchange.requestBody.readBytes().decodeToString()
            calls++
            if (calls == 1) {
                val sse = buildString {
                    appendLine("data: " + JSONObject().put(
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
                                            .put("extra_content", JSONObject().put("google", JSONObject().put("thought_signature", "sig_abc"))),
                                    ),
                                ),
                            ),
                        ),
                    ))
                    appendLine()
                    appendLine("data: [DONE]")
                    appendLine()
                }.toByteArray()
                exchange.responseHeaders.add("Content-Type", "text/event-stream")
                exchange.sendResponseHeaders(200, sse.size.toLong())
                exchange.responseBody.use { it.write(sse) }
            } else {
                secondBody.set(req)
                val ok = """{"choices":[{"message":{"role":"assistant","content":"Done"}}]}""".toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, ok.size.toLong())
                exchange.responseBody.use { it.write(ok) }
            }
        }
        upstream.start()
        val gateway = GeminiOpenAiCompatGateway(
            "http://127.0.0.1:${upstream.address.port}/v1beta/openai",
            "test-key",
        ).start()
        try {
            // Turn 1 (SSE stream emitting thought_signature)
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

            // Turn 2 (assistant tool call missing extra_content -> gateway reinjects it)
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
            upstream.stop(0)
        }
    }
}
