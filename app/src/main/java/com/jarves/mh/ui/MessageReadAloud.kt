package com.jarves.mh.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

internal data class ReadAloudEntry(
    val messageId: String,
    val text: String,
)

/**
 * Offline bilingual (Tamil + English) Read Aloud controller using Android TextToSpeech.
 * Reads the full cleaned message aloud, finishes with a concise short recap,
 * and automatically advances through queued messages one by one.
 */
internal object MessageReadAloudController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var initialized = false
    private var pendingSpeak: (() -> Unit)? = null
    private var activeQueue: List<ReadAloudEntry> = emptyList()
    private var activeQueueIndex: Int = 0
    private var lastAppContext: Context? = null

    var speakingMessageId by mutableStateOf<String?>(null)
        private set

    fun stop() {
        pendingSpeak = null
        activeQueue = emptyList()
        activeQueueIndex = 0
        runCatching { tts?.stop() }
        speakingMessageId = null
    }

    fun toggle(
        context: Context,
        messageId: String,
        rawText: String,
        queueAfter: List<ReadAloudEntry> = emptyList(),
    ) {
        if (speakingMessageId == messageId) {
            stop()
            return
        }
        val cleaned = cleanForSpeech(rawText)
        if (cleaned.isBlank()) {
            Toast.makeText(context, "படிக்க உரை இல்லை", Toast.LENGTH_SHORT).show()
            return
        }
        val appContext = context.applicationContext
        lastAppContext = appContext
        activeQueue = listOf(ReadAloudEntry(messageId, rawText)) + queueAfter.filter {
            it.messageId != messageId && cleanForSpeech(it.text).isNotBlank()
        }
        activeQueueIndex = 0

        val startAction: () -> Unit = {
            val engine = tts
            if (engine != null && initialized) {
                speakWithSummary(appContext, engine, messageId, cleaned)
            }
        }
        if (tts == null) {
            speakingMessageId = messageId
            pendingSpeak = startAction
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    initialized = true
                    tts?.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit
                            override fun onDone(utteranceId: String?) {
                                // Only advance when the final utterance of the current message finishes
                                if (utteranceId?.endsWith("_end") == true) {
                                    mainHandler.post { advanceQueue() }
                                }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post { stop() }
                            }
                            override fun onError(utteranceId: String?, errorCode: Int) {
                                mainHandler.post { stop() }
                            }
                        },
                    )
                    val pending = pendingSpeak
                    pendingSpeak = null
                    pending?.invoke()
                } else {
                    initialized = false
                    pendingSpeak = null
                    stop()
                    runCatching {
                        Toast.makeText(appContext, "Voice engine unavailable", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else if (!initialized) {
            speakingMessageId = messageId
            pendingSpeak = startAction
        } else {
            startAction()
        }
    }

    private fun advanceQueue() {
        val nextIndex = activeQueueIndex + 1
        val engine = tts
        val ctx = lastAppContext
        if (engine != null && ctx != null && nextIndex < activeQueue.size) {
            activeQueueIndex = nextIndex
            val next = activeQueue[nextIndex]
            val nextClean = cleanForSpeech(next.text)
            if (nextClean.isNotBlank()) {
                engine.playSilentUtterance(700L, TextToSpeech.QUEUE_ADD, "${next.messageId}_nextgap")
                speakWithSummary(ctx, engine, next.messageId, nextClean)
                return
            }
        }
        activeQueue = emptyList()
        activeQueueIndex = 0
        speakingMessageId = null
    }

    private fun speakWithSummary(
        context: Context,
        engine: TextToSpeech,
        messageId: String,
        cleanedText: String,
    ) {
        engine.stop()
        val hasTamil = cleanedText.any { it in '\u0B80'..'\u0BFF' }
        val targetLocale = if (hasTamil) Locale("ta", "IN") else Locale("en", "IN")
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = if (hasTamil) Locale("en", "IN") else Locale.getDefault()
            engine.setLanguage(fallback)
        }
        engine.setSpeechRate(0.95f)
        engine.setPitch(1.0f)

        val chunks = splitIntoChunks(cleanedText, maxLen = 1400)
        val summary = buildShortSummary(cleanedText, hasTamil)
        speakingMessageId = messageId

        chunks.forEachIndexed { idx, chunk ->
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val isLast = idx == chunks.lastIndex && summary.isBlank()
            val uttId = if (isLast) "${messageId}_end" else "${messageId}_$idx"
            engine.speak(chunk, queueMode, null, uttId)
        }
        if (summary.isNotBlank()) {
            engine.playSilentUtterance(450L, TextToSpeech.QUEUE_ADD, "${messageId}_pause")
            engine.speak(summary, TextToSpeech.QUEUE_ADD, null, "${messageId}_end")
        }
    }

    private fun cleanForSpeech(raw: String): String {
        var text = raw
        // Convert markdown links [Label](url) -> Label
        text = text.replace(Regex("\\[([^\\]]+)]\\((https?://[^)]+)\\)"), "$1")
        // Convert file links [name.kt](file:///...) -> name.kt
        text = text.replace(Regex("\\[([^\\]]+)]\\(file://[^)]+\\)"), "$1")
        // Replace bare URLs so TTS doesn't spell out characters
        text = text.replace(Regex("https?://\\S+"), " download link ")
        // Strip fenced code block contents briefly so earphones aren't flooded with syntax
        text = text.replace(Regex("```[\\s\\S]*?```"), " code block. ")
        // Strip markdown formatting symbols
        text = text.replace(Regex("[#*`_~>]+"), " ")
        // Remove decorative box characters / repeated dashes
        text = text.replace(Regex("[-=]{3,}"), " ")
        // Collapse extra whitespace & newlines into natural pauses
        text = text.replace(Regex("\\n+"), ". ")
        text = text.replace(Regex("\\s{2,}"), " ")
        text = text.replace(Regex("(\\.\\s*){2,}"), ". ")
        return text.trim()
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            var end = minOf(start + maxLen, text.length)
            if (end < text.length) {
                val period = text.lastIndexOf('.', end)
                val space = text.lastIndexOf(' ', end)
                if (period > start + maxLen / 2) end = period + 1
                else if (space > start + maxLen / 2) end = space
            }
            val piece = text.substring(start, end).trim()
            if (piece.isNotEmpty()) result += piece
            start = end
        }
        return result
    }

    private fun buildShortSummary(cleanedText: String, isTamil: Boolean): String {
        val sentences = cleanedText
            .split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 12 }
        if (sentences.size <= 1) return ""
        val first = sentences.first().take(160)
        val last = sentences.last().take(140)
        val recapBody = if (first.equals(last, ignoreCase = true)) {
            first
        } else {
            "$first $last"
        }
        return if (isTamil) {
            "சுருக்கமாகச் சொன்னால்: $recapBody"
        } else {
            "In short: $recapBody"
        }
    }
}

@Composable
internal fun MessageReadAloudButton(
    messageId: String,
    text: String,
    modifier: Modifier = Modifier,
    queueAfter: List<ReadAloudEntry> = emptyList(),
) {
    val context = LocalContext.current
    val isSpeaking = MessageReadAloudController.speakingMessageId == messageId
    Surface(
        shape = CircleShape,
        color = if (isSpeaking) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Black.copy(alpha = 0.34f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSpeaking) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.35f),
        ),
        shadowElevation = 2.dp,
        modifier = modifier
            .size(34.dp)
            .clickable { MessageReadAloudController.toggle(context, messageId, text, queueAfter) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isSpeaking) "Stop reading" else "Read aloud",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
