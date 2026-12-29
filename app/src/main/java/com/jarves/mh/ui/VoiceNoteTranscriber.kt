package com.jarves.mh.ui

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import com.jarves.mh.model.ChatAttachment
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal object VoiceNoteTranscriber {
    const val DEFAULT_ATTACHMENT_PROMPT = "Please review the attached files."
    private const val TARGET_SAMPLE_RATE = 16_000
    private const val MAX_AUDIO_DURATION_US = 45_000_000L // 45s cap for fast preview transcription
    private const val TRANSCRIBE_TIMEOUT_MS = 28_000L

    private val AUDIO_EXTS = setOf("m4a", "mp3", "wav", "ogg", "aac", "opus", "amr", "3gp")
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
    private val VIDEO_EXTS = setOf("mp4", "mov", "mkv", "webm", "avi", "3gp")

    fun isPlaceholderPrompt(prompt: String): Boolean {
        val clean = prompt.trim()
        return clean.isEmpty() || clean.equals(DEFAULT_ATTACHMENT_PROMPT, ignoreCase = true)
    }

    fun isAudioMeta(displayName: String, mimeType: String): Boolean {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        return mimeType.startsWith("audio/", ignoreCase = true) || ext in AUDIO_EXTS
    }

    fun isImageMeta(displayName: String, mimeType: String): Boolean {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        return mimeType.startsWith("image/", ignoreCase = true) || ext in IMAGE_EXTS
    }

    fun isVideoMeta(displayName: String, mimeType: String): Boolean {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        return mimeType.startsWith("video/", ignoreCase = true) || ext in VIDEO_EXTS
    }

    fun extractDurationLabel(file: File?): String? {
        if (file == null || !file.isFile || file.length() <= 0L) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
            if (ms <= 0L) return null
            val totalSeconds = (ms / 1_000L).coerceAtLeast(1L)
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            String.format(Locale.US, "%d:%02d", mins, secs)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun buildFallbackSummary(
        attachments: List<ChatAttachment>,
        resolveFile: (ChatAttachment) -> File?,
    ): String {
        if (attachments.isEmpty()) return "Queued message"
        val audioAtts = attachments.filter { isAudioMeta(it.displayName, it.mimeType) }
        val imgCount = attachments.count { isImageMeta(it.displayName, it.mimeType) }
        val vidCount = attachments.count { isVideoMeta(it.displayName, it.mimeType) && !isAudioMeta(it.displayName, it.mimeType) }
        val otherCount = attachments.size - audioAtts.size - imgCount - vidCount

        val parts = buildList {
            if (audioAtts.size == 1) {
                val dur = extractDurationLabel(resolveFile(audioAtts.first()))
                add(if (dur != null) "Voice note ($dur)" else "Voice note")
            } else if (audioAtts.size > 1) {
                add("${audioAtts.size} voice notes")
            }
            if (imgCount == 1) add("1 image") else if (imgCount > 1) add("$imgCount images")
            if (vidCount == 1) add("1 video") else if (vidCount > 1) add("$vidCount videos")
            if (otherCount == 1) {
                val firstOther = attachments.firstOrNull {
                    !isAudioMeta(it.displayName, it.mimeType) &&
                        !isImageMeta(it.displayName, it.mimeType) &&
                        !isVideoMeta(it.displayName, it.mimeType)
                }
                add(firstOther?.displayName ?: "1 file")
            } else if (otherCount > 1) {
                add("$otherCount files")
            }
        }
        return if (parts.isNotEmpty()) parts.joinToString(" + ") else attachments.first().displayName
    }

    /**
     * Condenses a raw spoken transcript into crisp main points suitable for a 2-line queue card.
     * Short transcripts are returned cleanly without aggressive stripping.
     */
    fun summarizeMainPoints(rawTranscript: String, maxChars: Int = 130): String {
        val clean = rawTranscript
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isEmpty()) return ""
        if (clean.length <= maxChars) return clean

        val splitRegex = Regex(
            pattern = """(?:\.\s+|!\s+|\?\s+|\n+|;\s+|\s+அதே மாதிரி\s+|\s+அதுக்கப்புறம்\s+|\s+அப்புறம்\s+|\s+இன்னொன்னு\s+|\s+and also\s+|\s+also\s+|\s+next\s+)""",
            option = RegexOption.IGNORE_CASE,
        )
        val fillers = listOf(
            "இப்போ ", "இப்ப ", "வந்து ", "ஓகேவா", "okay ", "ok ", "basically ", "actually ",
        )
        val clauses = clean
            .split(splitRegex)
            .map { part ->
                var s = part.trim().trimEnd(',', '.', ';', ':')
                for (f in fillers) {
                    if (s.startsWith(f, ignoreCase = true) && s.length > f.length + 6) {
                        s = s.substring(f.length).trim()
                    }
                }
                s.replace(Regex("\\s+ஓகேவா$"), "").trim()
            }
            .filter { it.length >= 4 }
            .distinctBy { it.lowercase(Locale.ROOT) }

        if (clauses.isEmpty()) return clean.take(maxChars - 1).trimEnd() + "…"

        val out = StringBuilder()
        for (clause in clauses) {
            val sep = if (out.isEmpty()) "" else " · "
            if (out.length + sep.length + clause.length <= maxChars) {
                out.append(sep).append(clause)
            } else if (out.isEmpty()) {
                return clause.take(maxChars - 1).trimEnd() + "…"
            } else {
                break
            }
        }
        val result = out.toString().trim()
        return if (result.length < clean.length && result.length <= maxChars - 1 && !result.endsWith("…")) {
            "$result…"
        } else {
            result
        }
    }

    /**
     * Transcribes a recorded audio file using Android 13+ SpeechRecognizer EXTRA_AUDIO_SOURCE
     * (defaulting to ta-IN which supports Tamil + mixed English). Returns null safely when
     * unavailable, offline without language pack, or on older Android versions.
     */
    suspend fun transcribeAudioFile(
        context: Context,
        audioFile: File,
        languageTag: String = "ta-IN",
    ): String? {
        if (!audioFile.isFile || audioFile.length() <= 0L) return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        if (!available) return null

        val first = runCatching { transcribeWithPipe(context, audioFile, languageTag) }.getOrNull()
        if (!first.isNullOrBlank()) return first.trim()
        if (languageTag.equals("ta-IN", ignoreCase = true)) {
            val fallback = runCatching { transcribeWithPipe(context, audioFile, "en-IN") }.getOrNull()
            if (!fallback.isNullOrBlank()) return fallback.trim()
        }
        return null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun transcribeWithPipe(
        context: Context,
        audioFile: File,
        languageTag: String,
    ): String? = withTimeoutOrNull(TRANSCRIBE_TIMEOUT_MS) {
        coroutineScope {
            val pipe = runCatching { ParcelFileDescriptor.createPipe() }.getOrNull() ?: return@coroutineScope null
            val readFd = pipe[0]
            val writeFd = pipe[1]

            val decodeJob = async(Dispatchers.IO) {
                decodeToPcm16kMono(audioFile, writeFd)
            }

            try {
                withContext(Dispatchers.Main.immediate) {
                    suspendCancellableCoroutine<String?> { cont ->
                        var recognizer: SpeechRecognizer? = null
                        var bestPartial = ""
                        var resumed = false

                        fun finish(text: String?) {
                            if (resumed) return
                            resumed = true
                            runCatching { recognizer?.cancel() }
                            runCatching { recognizer?.destroy() }
                            recognizer = null
                            if (cont.isActive) cont.resume(text)
                        }

                        cont.invokeOnCancellation {
                            runCatching { recognizer?.cancel() }
                            runCatching { recognizer?.destroy() }
                            recognizer = null
                        }

                        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context.applicationContext) }
                            .getOrNull()
                        if (sr == null) {
                            finish(null)
                            return@suspendCancellableCoroutine
                        }
                        recognizer = sr
                        sr.setRecognitionListener(object : RecognitionListener {
                            override fun onReadyForSpeech(params: Bundle?) = Unit
                            override fun onBeginningOfSpeech() = Unit
                            override fun onRmsChanged(rmsdB: Float) = Unit
                            override fun onBufferReceived(buffer: ByteArray?) = Unit
                            override fun onEndOfSpeech() = Unit
                            override fun onEvent(eventType: Int, params: Bundle?) = Unit

                            override fun onPartialResults(partialResults: Bundle?) {
                                val text = partialResults
                                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                    ?.firstOrNull()
                                    ?.trim()
                                    .orEmpty()
                                if (text.length > bestPartial.length) {
                                    bestPartial = text
                                }
                            }

                            override fun onResults(results: Bundle?) {
                                val finalText = results
                                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                    ?.firstOrNull()
                                    ?.trim()
                                    .orEmpty()
                                val chosen = finalText.ifBlank { bestPartial }
                                finish(chosen.takeIf { it.isNotBlank() })
                            }

                            override fun onError(error: Int) {
                                finish(bestPartial.takeIf { it.isNotBlank() })
                            }
                        })

                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3_000L)
                            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3_000L)
                            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readFd)
                            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, TARGET_SAMPLE_RATE)
                        }

                        runCatching { sr.startListening(intent) }
                            .onFailure { finish(null) }
                    }
                }
            } finally {
                decodeJob.cancel()
                runCatching { readFd.close() }
                runCatching { writeFd.close() }
            }
        }
    }

    private fun decodeToPcm16kMono(audioFile: File, writeFd: ParcelFileDescriptor) {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        val outStream = ParcelFileDescriptor.AutoCloseOutputStream(writeFd)
        try {
            extractor.setDataSource(audioFile.absolutePath)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) return
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return
            extractor.selectTrack(audioTrackIndex)

            var srcSampleRate = if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                TARGET_SAMPLE_RATE
            }
            var srcChannels = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var resamplePhase = 0.0
            var outByteBuf = ByteArray(4096)
            var prevMonoSample = 0f
            var hasPrevSample = false

            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val sampleTimeUs = extractor.sampleTime
                            if (sampleSize < 0 || sampleTimeUs > MAX_AUDIO_DURATION_US) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTimeUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            val frameCount = bufferInfo.size / (2 * srcChannels)
                            if (frameCount > 0) {
                                val mono = FloatArray(frameCount)
                                val dup: ByteBuffer = outBuf.duplicate().apply {
                                    order(ByteOrder.LITTLE_ENDIAN)
                                    position(bufferInfo.offset)
                                    limit(bufferInfo.offset + bufferInfo.size)
                                }
                                for (f in 0 until frameCount) {
                                    var sum = 0f
                                    for (c in 0 until srcChannels) {
                                        sum += dup.short.toFloat()
                                    }
                                    mono[f] = sum / srcChannels
                                }

                                val ratio = srcSampleRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
                                val maxOutSamples = ((frameCount / ratio) + 4).toInt().coerceAtLeast(16)
                                if (outByteBuf.size < maxOutSamples * 2) {
                                    outByteBuf = ByteArray(maxOutSamples * 2)
                                }
                                var outPos = 0
                                var idx = resamplePhase
                                while (idx < frameCount) {
                                    val i0 = idx.toInt()
                                    val frac = (idx - i0).toFloat()
                                    val s0 = if (i0 == 0 && hasPrevSample && idx < 0.0) prevMonoSample else mono[i0]
                                    val s1 = if (i0 + 1 < frameCount) mono[i0 + 1] else mono[i0]
                                    val sample = (s0 + (s1 - s0) * frac).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                    if (outPos + 2 > outByteBuf.size) {
                                        outStream.write(outByteBuf, 0, outPos)
                                        outPos = 0
                                    }
                                    outByteBuf[outPos++] = (sample and 0xFF).toByte()
                                    outByteBuf[outPos++] = ((sample shr 8) and 0xFF).toByte()
                                    idx += ratio
                                }
                                if (outPos > 0) {
                                    outStream.write(outByteBuf, 0, outPos)
                                }
                                resamplePhase = idx - frameCount
                                prevMonoSample = mono[frameCount - 1]
                                hasPrevSample = true
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }
            outStream.flush()
        } catch (_: CancellationException) {
            // Normal cancellation when recognizer finishes early.
        } catch (_: IOException) {
            // Broken pipe is expected if SpeechRecognizer closes its read end early.
        } catch (_: Throwable) {
            // Best-effort preview transcription; never crash voice attachments.
        } finally {
            runCatching { outStream.close() }
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }
}
