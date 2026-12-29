package com.jarves.mh.ui

import android.content.Context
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

/**
 * Offline bilingual (Tamil + English) Read Aloud controller using Android TextToSpeech.
 * Reads the full cleaned message aloud and finishes with a concise short recap.
 */
internal object MessageReadAloudController {
    private var tts: TextToSpeech? = null
    private var initialized = false
    private var pendingSpeak: (() -> Unit)? = null

    var speakingMessageId by mutableStateOf<String?>(null)
        private set

    fun stop() {
        pendingSpeak = null
        runCatching { tts?.stop() }
        speakingMessageId = null
    }

    fun toggle(context: Context, messageId: String, rawText: String) {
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
                                // Only clear when the final utterance finishes
                                if (utteranceId?.endsWith("_end") == true) {
                                    speakingMessageId = null
                                }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                speakingMessageId = null
                            }
                            override fun onError(utteranceId: String?, errorCode: Int) {
                                speakingMessageId = null
                            }
                        },
                    )
                    val pending = pendingSpeak
                    pendingSpeak = null
                    pending?.invoke()
                } else {
                    initialized = false
                    pendingSpeak = null
                    speakingMessageId = null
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
) {
    val context = LocalContext.current
    val isSpeaking = MessageReadAloudController.speakingMessageId == messageId
    Surface(
        shape = CircleShape,
        color = if (isSpeaking) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        border = if (isSpeaking) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
        },
        modifier = modifier
            .size(30.dp)
            .clickable { MessageReadAloudController.toggle(context, messageId, text) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isSpeaking) "Stop reading" else "Read aloud",
                tint = if (isSpeaking) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
