package com.jarves.mh.ui

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal data class NotebookEntry(
    val id: String = UUID.randomUUID().toString(),
    val folder: String,
    val type: String, // "text" | "audio" | "image" | "video" | "file"
    val text: String = "",
    val filePath: String = "",
    val displayName: String = "",
)

internal class NotebookStore(context: Context) {
    private val prefs = context.getSharedPreferences("mh_notebook_temp", Context.MODE_PRIVATE)
    val rootDir = File(context.filesDir, "notebook_temp").apply { mkdirs() }

    fun loadFolders(): List<String> {
        val raw = prefs.getString("folders", null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
        return parsed.ifEmpty { listOf("Quick Notes") }
    }

    fun saveFolders(folders: List<String>) {
        val arr = JSONArray()
        folders.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }.forEach(arr::put)
        prefs.edit().putString("folders", arr.toString()).apply()
    }

    fun loadEntries(): List<NotebookEntry> {
        val raw = prefs.getString("entries", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val path = o.optString("filePath")
                val type = o.optString("type", "text")
                if (type != "text" && path.isNotBlank() && !File(path).isFile) return@mapNotNull null
                NotebookEntry(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    folder = o.optString("folder").ifBlank { "Quick Notes" },
                    type = type,
                    text = o.optString("text"),
                    filePath = path,
                    displayName = o.optString("displayName"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveEntries(entries: List<NotebookEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("folder", e.folder)
                    .put("type", e.type)
                    .put("text", e.text)
                    .put("filePath", e.filePath)
                    .put("displayName", e.displayName),
            )
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    /** Records entries that were copied to chat composer via Go so Send can auto-remove them later. */
    fun markPendingSend(entries: List<NotebookEntry>) {
        if (entries.isEmpty()) return
        val existing = loadPendingSendLinks().toMutableList()
        entries.forEach { e ->
            if (existing.none { it.optString("entryId") == e.id }) {
                val f = e.filePath.takeIf { it.isNotBlank() }?.let { File(it) }
                existing.add(
                    JSONObject()
                        .put("entryId", e.id)
                        .put("type", e.type)
                        .put("fileName", f?.name ?: e.displayName)
                        .put("sizeBytes", f?.takeIf { it.isFile }?.length() ?: -1L)
                        .put("text", e.text.trim()),
                )
            }
        }
        val arr = JSONArray()
        existing.forEach { arr.put(it) }
        prefs.edit().putString("pending_send_links", arr.toString()).apply()
    }

    fun loadPendingSendLinks(): List<JSONObject> {
        val raw = prefs.getString("pending_send_links", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    fun savePendingSendLinks(links: List<JSONObject>) {
        val arr = JSONArray()
        links.forEach { arr.put(it) }
        prefs.edit().putString("pending_send_links", arr.toString()).apply()
    }
}

/**
 * Automatically removes Notebook items that were copied to chat via Go once the user
 * actually taps Send. Unsent items stay safely in Notebook across minimize/lock/restart.
 */
internal fun clearSentNotebookEntries(
    context: Context,
    sentPrompt: String,
    sentAttachments: List<com.jarves.mh.model.ChatAttachment>,
) {
    val store = NotebookStore(context)
    val links = store.loadPendingSendLinks()
    if (links.isEmpty()) return

    val entries = store.loadEntries().toMutableList()
    val trimmedPrompt = sentPrompt.trim()
    val remainingLinks = mutableListOf<JSONObject>()
    val removedIds = mutableSetOf<String>()

    links.forEach { link ->
        val entryId = link.optString("entryId")
        val type = link.optString("type")
        val matched = if (type == "text") {
            val text = link.optString("text").trim()
            text.isNotEmpty() && trimmedPrompt.contains(text)
        } else {
            val fileName = link.optString("fileName")
            val sizeBytes = link.optLong("sizeBytes", -1L)
            val fileStem = fileName.substringBeforeLast('.')
            sentAttachments.any { att ->
                att.displayName.equals(fileName, ignoreCase = true) ||
                    (sizeBytes > 0L && att.sizeBytes == sizeBytes &&
                        fileStem.isNotBlank() && att.displayName.substringBeforeLast('.').startsWith(fileStem, ignoreCase = true))
            }
        }
        if (matched && entryId.isNotBlank()) {
            removedIds.add(entryId)
        } else {
            remainingLinks.add(link)
        }
    }

    if (removedIds.isEmpty()) return

    val affectedFolders = entries.filter { it.id in removedIds }.map { it.folder }.toSet()
    entries.filter { it.id in removedIds }.forEach { e ->
        if (e.filePath.isNotBlank()) runCatching { File(e.filePath).delete() }
    }
    entries.removeAll { it.id in removedIds }
    store.saveEntries(entries)
    store.savePendingSendLinks(remainingLinks)

    // Clean up auto-created Queue folders once they become completely empty
    val folders = store.loadFolders().toMutableList()
    val updatedFolders = folders.filter { folder ->
        if (folder in affectedFolders && folder.startsWith("Queue · ") && entries.none { it.folder == folder }) {
            false
        } else {
            true
        }
    }
    if (updatedFolders.isNotEmpty() && updatedFolders.size != folders.size) {
        store.saveFolders(updatedFolders)
    }
}

/**
 * Saves a queued follow-up message (prompt + all attached files) safely into its own
 * Notebook folder so it survives restarts and can be sent back to chat anytime via "Go".
 */
internal fun saveQueuedFollowUpToNotebook(
    context: Context,
    prompt: String,
    files: List<Pair<File, String>>,
): String {
    val store = NotebookStore(context)
    val existingFolders = store.loadFolders().toMutableList()
    val existingEntries = store.loadEntries().toMutableList()

    val timeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    val baseName = "Queue · $timeLabel"
    var folderName = baseName
    var suffix = 2
    while (existingFolders.any { it.equals(folderName, ignoreCase = true) }) {
        folderName = "$baseName ($suffix)"
        suffix++
    }

    // Place the newest queued snapshot first so opening Notes lands straight on it.
    existingFolders.add(0, folderName)

    val cleanPrompt = prompt.trim()
    if (cleanPrompt.isNotEmpty()) {
        existingEntries.add(
            NotebookEntry(
                folder = folderName,
                type = "text",
                text = cleanPrompt,
            ),
        )
    }

    files.forEachIndexed { idx, (src, displayName) ->
        if (!src.isFile || src.length() <= 0L) return@forEachIndexed
        val safeName = displayName.ifBlank { src.name }.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dest = File(store.rootDir, "queue_${System.currentTimeMillis()}_${idx}_$safeName")
        val copied = runCatching {
            src.copyTo(dest, overwrite = true)
            dest.isFile && dest.length() > 0L
        }.getOrDefault(false)
        if (copied) {
            val lower = safeName.lowercase(Locale.US)
            val type = when {
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif") -> "image"
                lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".mkv") || lower.endsWith(".webm") || lower.endsWith(".3gp") -> "video"
                lower.endsWith(".m4a") || lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".aac") -> "audio"
                else -> "file"
            }
            existingEntries.add(
                NotebookEntry(
                    folder = folderName,
                    type = type,
                    filePath = dest.absolutePath,
                    displayName = safeName,
                ),
            )
        }
    }

    store.saveFolders(existingFolders)
    store.saveEntries(existingEntries)
    return folderName
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment?.substringAfterLast('/') ?: "attachment")
}

private fun createNotebookCameraPhotoUri(context: Context): Uri {
    val folder = File(context.cacheDir, "camera").apply { mkdirs() }
    val staleBefore = System.currentTimeMillis() - 60 * 60 * 1000L
    folder.listFiles()?.filter { it.lastModified() < staleBefore }?.forEach { it.delete() }
    val file = File(folder, "notebook_photo_${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

private fun sniffImageExtension(file: File): String? = runCatching {
    val header = ByteArray(12)
    val read = file.inputStream().use { it.read(header) }
    when {
        read >= 8 &&
            (header[0].toInt() and 0xFF) == 0x89 &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte() -> "png"
        read >= 3 &&
            (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xFF) == 0xD8 &&
            (header[2].toInt() and 0xFF) == 0xFF -> "jpg"
        read >= 12 &&
            header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() && header[11] == 'P'.code.toByte() -> "webp"
        read >= 6 &&
            header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() && header[3] == '8'.code.toByte() -> "gif"
        else -> null
    }
}.getOrNull()

private fun importNotebookUri(
    context: Context,
    store: NotebookStore,
    folder: String,
    uri: Uri,
    index: Int = 0,
    prefix: String = "",
    forceImage: Boolean = false,
): NotebookEntry? = runCatching {
    val rawName = queryDisplayName(context, uri).replace(Regex("[^A-Za-z0-9._-]"), "_")
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)
    val tempDest = File(store.rootDir, "${prefix}${System.currentTimeMillis()}_${index}_$rawName")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(tempDest).use { out -> input.copyTo(out) }
    } ?: return@runCatching null
    if (!tempDest.isFile || tempDest.length() <= 0L) {
        tempDest.delete()
        return@runCatching null
    }
    val sniffedExt = sniffImageExtension(tempDest)
    val lower = rawName.lowercase(Locale.US)
    val isKnownImageExt = lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif")
    val finalFile: File
    val finalName: String
    if ((sniffedExt != null && !isKnownImageExt) || (forceImage && !isKnownImageExt)) {
        val ext = sniffedExt ?: when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "jpg"
        }
        val base = rawName.substringBeforeLast('.').ifBlank { "pasted_image" }
        finalName = "$base.$ext"
        finalFile = File(store.rootDir, "${prefix}${System.currentTimeMillis()}_${index}_$finalName")
        if (!tempDest.renameTo(finalFile)) {
            tempDest.copyTo(finalFile, overwrite = true)
            tempDest.delete()
        }
    } else {
        finalFile = tempDest
        finalName = rawName
    }
    val finalLower = finalName.lowercase(Locale.US)
    val type = when {
        forceImage || sniffedExt != null || mime.startsWith("image/") ||
            finalLower.endsWith(".jpg") || finalLower.endsWith(".jpeg") ||
            finalLower.endsWith(".png") || finalLower.endsWith(".webp") || finalLower.endsWith(".gif") -> "image"
        mime.startsWith("video/") || finalLower.endsWith(".mp4") || finalLower.endsWith(".mov") ||
            finalLower.endsWith(".mkv") || finalLower.endsWith(".webm") || finalLower.endsWith(".3gp") -> "video"
        mime.startsWith("audio/") || finalLower.endsWith(".m4a") || finalLower.endsWith(".mp3") ||
            finalLower.endsWith(".wav") || finalLower.endsWith(".ogg") || finalLower.endsWith(".aac") -> "audio"
        else -> "file"
    }
    NotebookEntry(
        folder = folder,
        type = type,
        filePath = finalFile.absolutePath,
        displayName = finalName,
    )
}.getOrNull()

private fun importNotebookImageBytes(
    store: NotebookStore,
    folder: String,
    bytes: ByteArray,
    extHint: String,
    labelPrefix: String = "paste",
): NotebookEntry? = runCatching {
    if (bytes.isEmpty()) return@runCatching null
    val ext = extHint.lowercase(Locale.US).let {
        when (it) {
            "jpeg" -> "jpg"
            "png", "jpg", "webp", "gif" -> it
            else -> "png"
        }
    }
    val name = "${labelPrefix}_${System.currentTimeMillis()}.$ext"
    val dest = File(store.rootDir, name)
    dest.writeBytes(bytes)
    if (!dest.isFile || dest.length() <= 0L) {
        dest.delete()
        return@runCatching null
    }
    NotebookEntry(
        folder = folder,
        type = "image",
        filePath = dest.absolutePath,
        displayName = name,
    )
}.getOrNull()

private fun formatElapsedSeconds(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private enum class PendingMicAction { RECORD_AUDIO, DICTATE_TEXT }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NotebookOverlayDialog(
    onDismiss: () -> Unit,
    onSendToChat: (text: String, files: List<File>) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val store = remember(context) { NotebookStore(context) }
    val folders = remember { mutableStateListOf<String>().apply { addAll(store.loadFolders()) } }
    val allEntries = remember { mutableStateListOf<NotebookEntry>().apply { addAll(store.loadEntries()) } }
    var activeFolder by remember { mutableStateOf(folders.firstOrNull() ?: "Quick Notes") }
    val textFieldState = rememberTextFieldState()
    val inputInteractionSource = remember { MutableInteractionSource() }
    val isInputFocused by inputInteractionSource.collectIsFocusedAsState()

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var folderDraft by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var previewImageEntry by remember { mutableStateOf<NotebookEntry?>(null) }
    var previewVideoEntry by remember { mutableStateOf<NotebookEntry?>(null) }

    var showMicMenu by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var pendingMicAction by remember { mutableStateOf<PendingMicAction?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Audio voiceover recording state
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    // Live speech-to-text dictation state
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var isDictating by remember { mutableStateOf(false) }
    var dictationBaseText by remember { mutableStateOf("") }

    // Long-press drag-and-drop reorder state
    val listState = rememberLazyListState()
    var draggingEntryId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    fun persist() {
        store.saveFolders(folders.toList())
        store.saveEntries(allEntries.toList())
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordingSeconds++
            }
        } else {
            recordingSeconds = 0
        }
    }

    fun stopDictation() {
        val sr = speechRecognizer
        isDictating = false
        speechRecognizer = null
        runCatching { sr?.stopListening() }
        runCatching { sr?.destroy() }
    }

    fun startDictation() {
        if (isRecording) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Toast.makeText(context, "Speech recognition is not available on this device", Toast.LENGTH_SHORT).show()
            return
        }
        stopDictation()
        dictationBaseText = textFieldState.text.toString().trim()
        val sr = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (sr == null) {
            Toast.makeText(context, "Unable to start voice typing", Toast.LENGTH_SHORT).show()
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — try again"
                    SpeechRecognizer.ERROR_AUDIO -> "Audio error during voice typing"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for voice typing"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    else -> "Voice typing stopped"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                isDictating = false
                runCatching { sr.destroy() }
                if (speechRecognizer === sr) speechRecognizer = null
            }

            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotEmpty()) {
                    val combined = if (dictationBaseText.isEmpty()) spoken else "$dictationBaseText $spoken"
                    textFieldState.setTextAndPlaceCursorAtEnd(combined)
                }
                isDictating = false
                runCatching { sr.destroy() }
                if (speechRecognizer === sr) speechRecognizer = null
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    val combined = if (dictationBaseText.isEmpty()) partial else "$dictationBaseText $partial"
                    textFieldState.setTextAndPlaceCursorAtEnd(combined)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching {
            speechRecognizer = sr
            isDictating = true
            sr.startListening(intent)
        }.onFailure {
            isDictating = false
            speechRecognizer = null
            runCatching { sr.destroy() }
            Toast.makeText(context, "Unable to start voice typing", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopRecording(save: Boolean) {
        val rec = recorder
        val file = recordingFile
        recorder = null
        recordingFile = null
        isRecording = false
        runCatching { rec?.stop() }
        runCatching { rec?.release() }
        if (save && file != null && file.isFile && file.length() > 0L) {
            allEntries += NotebookEntry(
                folder = activeFolder,
                type = "audio",
                filePath = file.absolutePath,
                displayName = file.name,
            )
            persist()
            Toast.makeText(context, "Voice note saved to $activeFolder", Toast.LENGTH_SHORT).show()
        } else {
            runCatching { file?.delete() }
        }
    }

    fun startRecording() {
        if (isDictating) stopDictation()
        val out = File(store.rootDir, "note_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        runCatching {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioSamplingRate(44100)
            rec.setAudioEncodingBitRate(96000)
            rec.setOutputFile(out.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            recordingFile = out
            isRecording = true
        }.onFailure {
            runCatching { rec.release() }
            runCatching { out.delete() }
            Toast.makeText(context, "Unable to start recording", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            runCatching { speechRecognizer?.stopListening() }
            runCatching { speechRecognizer?.destroy() }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingMicAction
        pendingMicAction = null
        if (!granted) {
            Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        when (action) {
            PendingMicAction.DICTATE_TEXT -> startDictation()
            PendingMicAction.RECORD_AUDIO, null -> startRecording()
        }
    }

    fun requestMicAction(action: PendingMicAction) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (action == PendingMicAction.DICTATE_TEXT) startDictation() else startRecording()
        } else {
            pendingMicAction = action
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun addUrisToActiveFolder(uris: List<Uri>, prefix: String = "", forceImage: Boolean = false, toastNoun: String = "item(s)") {
        if (uris.isEmpty()) return
        var added = 0
        uris.forEachIndexed { idx, uri ->
            val entry = importNotebookUri(context, store, activeFolder, uri, idx, prefix, forceImage)
            if (entry != null) {
                allEntries += entry
                added++
            }
        }
        if (added > 0) {
            persist()
            Toast.makeText(context, "Added $added $toastNoun to $activeFolder", Toast.LENGTH_SHORT).show()
        }
    }

    // 1) Camera capture launcher
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) {
            addUrisToActiveFolder(listOf(uri), prefix = "cam_", forceImage = true, toastNoun = "photo")
        }
    }

    // 2) Instant Android Photo Picker (Screenshots / Photos / Videos grid — no Drive/Files browser!)
    val fileFallbackPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        addUrisToActiveFolder(uris)
    }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        addUrisToActiveFolder(uris)
    }

    // 3) Clipboard one-tap paste fallback (images, data URIs, or text)
    fun pasteFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        if (clip == null || clip.itemCount == 0) {
            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            return
        }
        var pastedImageCount = 0
        var pastedText: String? = null
        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i) ?: continue
            val uri = item.uri
            if (uri != null) {
                val entry = importNotebookUri(
                    context = context,
                    store = store,
                    folder = activeFolder,
                    uri = uri,
                    index = i,
                    prefix = "paste_",
                )
                if (entry != null) {
                    allEntries += entry
                    pastedImageCount++
                    continue
                }
            }
            val rawText = item.text?.toString()?.trim().orEmpty()
            if (rawText.startsWith("data:image/", ignoreCase = true) && rawText.contains(";base64,")) {
                val ext = rawText.substringAfter("data:image/").substringBefore(';').ifBlank { "png" }
                val b64 = rawText.substringAfter(";base64,")
                val bytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                val entry = bytes?.let { importNotebookImageBytes(store, activeFolder, it, ext, "paste") }
                if (entry != null) {
                    allEntries += entry
                    pastedImageCount++
                    continue
                }
            }
            if (pastedText == null && rawText.isNotEmpty()) {
                pastedText = rawText
            }
        }
        if (pastedImageCount > 0) {
            persist()
            Toast.makeText(
                context,
                if (pastedImageCount == 1) "Image pasted to $activeFolder" else "Pasted $pastedImageCount items to $activeFolder",
                Toast.LENGTH_SHORT,
            ).show()
        } else if (pastedText != null) {
            val cur = textFieldState.text.toString()
            val updated = if (cur.isBlank()) pastedText else "$cur $pastedText"
            textFieldState.setTextAndPlaceCursorAtEnd(updated)
        } else {
            Toast.makeText(context, "Nothing supported on clipboard", Toast.LENGTH_SHORT).show()
        }
    }

    // Direct keyboard / IME clipboard image paste receiver (Gboard screenshot chip, Samsung keyboard, etc.)
    val currentActiveFolder by rememberUpdatedState(activeFolder)
    val receiveContentListener = remember(context, store) {
        ReceiveContentListener { transferableContent ->
            val hasMedia = transferableContent.hasMediaType(MediaType.Image) ||
                transferableContent.clipEntry.clipData.let { data ->
                    (0 until data.itemCount).any { data.getItemAt(it)?.uri != null }
                }
            if (!hasMedia) return@ReceiveContentListener transferableContent

            val consumedUris = mutableSetOf<Uri>()
            val clipData = transferableContent.clipEntry.clipData
            var addedCount = 0
            for (i in 0 until clipData.itemCount) {
                val item = clipData.getItemAt(i) ?: continue
                val uri = item.uri ?: continue
                // Copy immediately while IME commitContent temporary URI permission is guaranteed active.
                val entry = importNotebookUri(
                    context = context,
                    store = store,
                    folder = currentActiveFolder,
                    uri = uri,
                    index = i,
                    prefix = "paste_",
                )
                if (entry != null) {
                    allEntries += entry
                    consumedUris.add(uri)
                    addedCount++
                }
            }
            if (addedCount > 0) {
                persist()
                Toast.makeText(
                    context,
                    if (addedCount == 1) "Screenshot pasted to $currentActiveFolder" else "Pasted $addedCount items to $currentActiveFolder",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            transferableContent.consume { item ->
                val itemUri = item.uri
                itemUri != null && itemUri in consumedUris
            }
        }
    }

    val folderEntries = allEntries.filter { it.folder == activeFolder }
    val latestFolderEntries by rememberUpdatedState(folderEntries)
    val orange = Color(0xFFFF9800)

    fun swapEntriesInAll(idA: String, idB: String) {
        val globalA = allEntries.indexOfFirst { it.id == idA }
        val globalB = allEntries.indexOfFirst { it.id == idB }
        if (globalA >= 0 && globalB >= 0 && globalA != globalB) {
            val tmp = allEntries[globalA]
            allEntries[globalA] = allEntries[globalB]
            allEntries[globalB] = tmp
        }
    }

    Dialog(
        onDismissRequest = {
            if (isRecording) stopRecording(save = true)
            if (isDictating) stopDictation()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        if (isRecording) stopRecording(save = true)
                        if (isDictating) stopDictation()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Temporary Notebook", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Long-press any note to reorder · Tap Go to copy to chat", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { folderDraft = ""; showNewFolderDialog = true }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "New folder", tint = orange)
                    }
                }

                // Folder tabs strip
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    folders.forEach { folder ->
                        val count = allEntries.count { it.folder == folder }
                        val sel = folder == activeFolder
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) orange.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { activeFolder = folder },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Default.Folder, null, Modifier.size(14.dp), tint = if (sel) orange else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "$folder ($count)",
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (sel) orange else MaterialTheme.colorScheme.onSurface,
                                )
                                if (sel) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Rename",
                                        modifier = Modifier.size(13.dp).clickable {
                                            renameTarget = folder
                                            renameDraft = folder
                                        },
                                        tint = orange,
                                    )
                                    if (folders.size > 1) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete folder",
                                            modifier = Modifier.size(14.dp).clickable {
                                                allEntries.filter { it.folder == folder }.forEach {
                                                    if (it.filePath.isNotBlank()) runCatching { File(it.filePath).delete() }
                                                }
                                                allEntries.removeAll { it.folder == folder }
                                                folders.remove(folder)
                                                activeFolder = folders.first()
                                                persist()
                                            },
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Folder entries list with long-press drag-and-drop reordering
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    if (folderEntries.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "Empty folder — record voice, dictate text, paste a screenshot, or tap + below.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    itemsIndexed(folderEntries, key = { _, e -> e.id }) { _, entry ->
                        val entryFile = remember(entry.filePath) {
                            entry.filePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.isFile }
                        }
                        val isDragging = draggingEntryId == entry.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDragging) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = if (isDragging) BorderStroke(1.5.dp, orange) else null,
                            shadowElevation = if (isDragging) 8.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .then(
                                    if (!isDragging) {
                                        Modifier.animateItem(
                                            fadeInSpec = null,
                                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold),
                                            fadeOutSpec = null,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .pointerInput(entry.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            draggingEntryId = entry.id
                                            dragOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            if (draggingEntryId != null) {
                                                draggingEntryId = null
                                                dragOffsetY = 0f
                                                persist()
                                            }
                                        },
                                        onDragCancel = {
                                            draggingEntryId = null
                                            dragOffsetY = 0f
                                            persist()
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (draggingEntryId != entry.id) return@detectDragGesturesAfterLongPress
                                            dragOffsetY += dragAmount.y

                                            val layoutInfo = listState.layoutInfo
                                            val visible = layoutInfo.visibleItemsInfo
                                            val draggedInfo = visible.firstOrNull { it.key == entry.id } ?: return@detectDragGesturesAfterLongPress
                                            val currentStart = draggedInfo.offset + dragOffsetY
                                            val currentEnd = currentStart + draggedInfo.size
                                            val currentCenter = (currentStart + currentEnd) / 2f

                                            val currentEntries = latestFolderEntries
                                            val currentIdx = currentEntries.indexOfFirst { it.id == entry.id }
                                            if (currentIdx >= 0) {
                                                // Swap with previous visible neighbor if dragged center crosses above it
                                                if (dragOffsetY < 0f && currentIdx > 0) {
                                                    val prevEntry = currentEntries[currentIdx - 1]
                                                    val prevInfo = visible.firstOrNull { it.key == prevEntry.id }
                                                    if (prevInfo != null && currentCenter < prevInfo.offset + prevInfo.size / 2f) {
                                                        val offsetDiff = draggedInfo.offset - prevInfo.offset
                                                        swapEntriesInAll(entry.id, prevEntry.id)
                                                        dragOffsetY += offsetDiff
                                                    }
                                                } else if (dragOffsetY > 0f && currentIdx < currentEntries.lastIndex) {
                                                    val nextEntry = currentEntries[currentIdx + 1]
                                                    val nextInfo = visible.firstOrNull { it.key == nextEntry.id }
                                                    if (nextInfo != null && currentCenter > nextInfo.offset + nextInfo.size / 2f) {
                                                        val offsetDiff = draggedInfo.offset - nextInfo.offset
                                                        swapEntriesInAll(entry.id, nextEntry.id)
                                                        dragOffsetY += offsetDiff
                                                    }
                                                }
                                            }

                                            // Gentle auto-scroll when dragging near top/bottom viewport edges
                                            val edgePx = 72f
                                            val scrollDelta = when {
                                                currentStart < layoutInfo.viewportStartOffset + edgePx -> -18f
                                                currentEnd > layoutInfo.viewportEndOffset - edgePx -> 18f
                                                else -> 0f
                                            }
                                            if (scrollDelta != 0f) {
                                                scope.launch { listState.scrollBy(scrollDelta) }
                                            }
                                        },
                                    )
                                },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    when (entry.type) {
                                        "image" -> {
                                            val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = entry.filePath) {
                                                value = if (entryFile == null) null else withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                                        BitmapFactory.decodeFile(entryFile.absolutePath, bounds)
                                                        var sample = 1
                                                        while (bounds.outWidth / sample > 280 || bounds.outHeight / sample > 280) {
                                                            sample *= 2
                                                        }
                                                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                                                        BitmapFactory.decodeFile(entryFile.absolutePath, opts)?.asImageBitmap()
                                                    }.getOrNull()
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.25f))
                                                    .clickable(enabled = entryFile != null && !isDragging) { previewImageEntry = entry },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (thumb != null) {
                                                    Image(
                                                        bitmap = thumb!!,
                                                        contentDescription = entry.displayName,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop,
                                                    )
                                                } else {
                                                    Icon(Icons.Default.Image, null, tint = orange, modifier = Modifier.size(22.dp))
                                                }
                                            }
                                        }
                                        "video" -> {
                                            val vThumb by produceState<ImageBitmap?>(initialValue = null, key1 = entry.filePath) {
                                                value = if (entryFile == null) null else withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val retriever = MediaMetadataRetriever()
                                                        try {
                                                            retriever.setDataSource(entryFile.absolutePath)
                                                            (retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                                                ?: retriever.frameAtTime)?.asImageBitmap()
                                                        } finally {
                                                            retriever.release()
                                                        }
                                                    }.getOrNull()
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.45f))
                                                    .clickable(enabled = entryFile != null && !isDragging) { previewVideoEntry = entry },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (vThumb != null) {
                                                    Image(
                                                        bitmap = vThumb!!,
                                                        contentDescription = entry.displayName,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop,
                                                    )
                                                } else {
                                                    Icon(Icons.Default.Videocam, null, tint = orange, modifier = Modifier.size(22.dp))
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.65f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = when (entry.type) {
                                                    "audio" -> Icons.Default.Mic
                                                    "file" -> Icons.Default.AttachFile
                                                    else -> Icons.Default.Edit
                                                },
                                                contentDescription = null,
                                                tint = orange,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .then(
                                                when (entry.type) {
                                                    "image" -> Modifier.clickable(enabled = entryFile != null && !isDragging) { previewImageEntry = entry }
                                                    "video" -> Modifier.clickable(enabled = entryFile != null && !isDragging) { previewVideoEntry = entry }
                                                    else -> Modifier
                                                },
                                            ),
                                    ) {
                                        Text(
                                            text = if (entry.type == "text") entry.text else entry.displayName.ifBlank { entry.type },
                                            fontSize = 13.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (entry.type != "text" && entry.filePath.isNotBlank()) {
                                            val kb = (File(entry.filePath).length() / 1024L).coerceAtLeast(1L)
                                            val tapHint = if (entry.type == "image" || entry.type == "video") " · Tap to preview" else ""
                                            Text("${entry.type.uppercase()} · ${kb} KB$tapHint", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    // Individual Go button — copies to chat safely, auto-clears from Notebook once actually Sent!
                                    TextButton(
                                        onClick = {
                                            store.markPendingSend(listOf(entry))
                                            if (entry.type == "text") {
                                                onSendToChat(entry.text, emptyList())
                                            } else {
                                                onSendToChat("", listOfNotNull(entryFile))
                                            }
                                            Toast.makeText(context, "Copied to chat — removes from Note after Send", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text("Go", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = orange)
                                    }
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = "Long press to reorder",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isDragging) orange else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    )
                                    IconButton(
                                        modifier = Modifier.size(28.dp),
                                        onClick = {
                                            if (entry.filePath.isNotBlank()) runCatching { File(entry.filePath).delete() }
                                            allEntries.removeAll { it.id == entry.id }
                                            persist()
                                        },
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                // Inline playable voiceover player directly inside Notebook!
                                if (entry.type == "audio" && entryFile != null) {
                                    val kb = (entryFile.length() / 1024L).coerceAtLeast(1L)
                                    InlineAudioPlayer(
                                        playbackKey = "notebook:${entry.id}:${entryFile.absolutePath}",
                                        audioFile = entryFile,
                                        displayName = entry.displayName.ifBlank { entryFile.name },
                                        sizeLabel = "$kb KB",
                                        compact = false,
                                        onRemove = null,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom composer + Send to Chat
                Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Active recording / live dictation banner
                        if (isRecording) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Red.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color.Red))
                                    Text(
                                        "Recording voice note · ${formatElapsedSeconds(recordingSeconds)}",
                                        fontSize = 12.sp,
                                        color = Color.Red,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = { stopRecording(save = false) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    ) {
                                        Text("Cancel", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(
                                        onClick = { stopRecording(save = true) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    ) {
                                        Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                                    }
                                }
                            }
                        } else if (isDictating) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = orange.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, orange.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.GraphicEq, null, tint = orange, modifier = Modifier.size(16.dp))
                                    Text(
                                        "Listening… speak to type",
                                        fontSize = 12.sp,
                                        color = orange,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = { stopDictation() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    ) {
                                        Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = orange)
                                    }
                                }
                            }
                        }

                        // Text input with direct keyboard/clipboard image paste + one-tap paste button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isInputFocused) 1.5.dp else 1.dp,
                                        color = if (isInputFocused) orange else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (textFieldState.text.isEmpty()) {
                                        Text(
                                            "Add quick note or paste screenshot…",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        state = textFieldState,
                                        textStyle = TextStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp,
                                        ),
                                        cursorBrush = SolidColor(orange),
                                        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 4),
                                        interactionSource = inputInteractionSource,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .contentReceiver(receiveContentListener),
                                    )
                                }
                                IconButton(
                                    onClick = { pasteFromClipboard() },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Default.ContentPaste,
                                        contentDescription = "Paste from clipboard",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            TextButton(
                                enabled = textFieldState.text.toString().isNotBlank(),
                                onClick = {
                                    val clean = textFieldState.text.toString().trim()
                                    if (clean.isNotEmpty()) {
                                        if (isDictating) stopDictation()
                                        allEntries += NotebookEntry(folder = activeFolder, type = "text", text = clean)
                                        textFieldState.clearText()
                                        persist()
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    "Add",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (textFieldState.text.toString().isNotBlank()) orange else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                )
                            }
                        }

                        // Action bar: Mic (dual mode menu), + (ChatGPT-style attachment menu), Go · Chat
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Dual-mode Mic button (Voice note recording OR Live voice-to-text)
                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        isRecording -> Color.Red.copy(alpha = 0.2f)
                                        isDictating -> orange.copy(alpha = 0.24f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(40.dp).clickable {
                                        when {
                                            isRecording -> stopRecording(save = true)
                                            isDictating -> stopDictation()
                                            else -> showMicMenu = true
                                        }
                                    },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            when {
                                                isRecording || isDictating -> Icons.Default.Stop
                                                else -> Icons.Default.Mic
                                            },
                                            contentDescription = "Voice options",
                                            tint = if (isRecording) Color.Red else orange,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showMicMenu,
                                    onDismissRequest = { showMicMenu = false },
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Default.Mic, contentDescription = null, tint = orange)
                                        },
                                        text = {
                                            Column {
                                                Text("Record voice note", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                                Text("Save audio clip to folder", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        onClick = {
                                            showMicMenu = false
                                            requestMicAction(PendingMicAction.RECORD_AUDIO)
                                        },
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        },
                                        text = {
                                            Column {
                                                Text("Voice to text", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                                Text("Live typing as you speak", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        onClick = {
                                            showMicMenu = false
                                            requestMicAction(PendingMicAction.DICTATE_TEXT)
                                        },
                                    )
                                }
                            }

                            // ChatGPT-style "+" attachment menu button (Camera / Photos / Files)
                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(40.dp).clickable { showAttachMenu = true },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Add attachment",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showAttachMenu,
                                    onDismissRequest = { showAttachMenu = false },
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                                        },
                                        text = { Text("Camera", fontWeight = FontWeight.Medium, fontSize = 14.sp) },
                                        onClick = {
                                            showAttachMenu = false
                                            runCatching {
                                                val uri = createNotebookCameraPhotoUri(context)
                                                pendingCameraUri = uri
                                                cameraLauncher.launch(uri)
                                            }.onFailure {
                                                pendingCameraUri = null
                                                Toast.makeText(context, "Camera unavailable", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                                        },
                                        text = { Text("Photos", fontWeight = FontWeight.Medium, fontSize = 14.sp) },
                                        onClick = {
                                            showAttachMenu = false
                                            runCatching {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                                )
                                            }.onFailure {
                                                fileFallbackPicker.launch(arrayOf("image/*", "video/*"))
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(20.dp))
                                        },
                                        text = { Text("Files", fontWeight = FontWeight.Medium, fontSize = 14.sp) },
                                        onClick = {
                                            showAttachMenu = false
                                            fileFallbackPicker.launch(arrayOf("*/*"))
                                        },
                                    )
                                }
                            }

                            Spacer(Modifier.weight(1f))
                            Button(
                                enabled = folderEntries.isNotEmpty() || textFieldState.text.toString().isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = orange, contentColor = Color.White),
                                onClick = {
                                    if (isRecording) stopRecording(save = true)
                                    if (isDictating) stopDictation()
                                    val draft = textFieldState.text.toString().trim()
                                    if (draft.isNotEmpty()) {
                                        allEntries += NotebookEntry(folder = activeFolder, type = "text", text = draft)
                                        textFieldState.clearText()
                                        persist()
                                    }
                                    val currentFolderEntries = allEntries.filter { it.folder == activeFolder }
                                    store.markPendingSend(currentFolderEntries)
                                    val combinedText = currentFolderEntries
                                        .filter { it.type == "text" && it.text.isNotBlank() }
                                        .joinToString("\n") { it.text }
                                    val files = currentFolderEntries.mapNotNull { e ->
                                        e.filePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.isFile }
                                    }
                                    onSendToChat(combinedText, files)
                                    // Keep safe until the user actually taps Send (then auto-clears from Notebook!)
                                    Toast.makeText(context, "Copied to chat — removes from Note after Send", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Go · Chat (${folderEntries.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Fullscreen image preview dialog for Notebook screenshots/images
    previewImageEntry?.let { entry ->
        val imgFile = remember(entry.filePath) { File(entry.filePath) }
        val fullBmp by produceState<ImageBitmap?>(initialValue = null, key1 = entry.filePath) {
            value = if (!imgFile.isFile) null else withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(imgFile.absolutePath)?.asImageBitmap() }.getOrNull()
            }
        }
        Dialog(
            onDismissRequest = { previewImageEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            entry.displayName.ifBlank { "Image" },
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { previewImageEntry = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (fullBmp != null) {
                            Image(
                                bitmap = fullBmp!!,
                                contentDescription = entry.displayName,
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                contentScale = ContentScale.Fit,
                            )
                        } else {
                            Text("Unable to load image preview", color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }
            }
        }
    }

    // Fullscreen video preview dialog for Notebook videos
    previewVideoEntry?.let { entry ->
        val vidFile = remember(entry.filePath) { File(entry.filePath).takeIf { it.isFile } }
        AttachmentVideoPreviewDialog(
            displayName = entry.displayName.ifBlank { "Video" },
            videoFile = vidFile,
            onDismiss = { previewVideoEntry = null },
        )
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Notebook Folder") },
            text = {
                OutlinedTextField(
                    value = folderDraft,
                    onValueChange = { folderDraft = it.take(32) },
                    singleLine = true,
                    label = { Text("Folder name") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = folderDraft.trim()
                    if (clean.isNotEmpty() && folders.none { it.equals(clean, ignoreCase = true) }) {
                        folders += clean
                        activeFolder = clean
                        persist()
                    }
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            },
        )
    }

    renameTarget?.let { oldName ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(32) },
                    singleLine = true,
                    label = { Text("New name") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameDraft.trim()
                    if (clean.isNotEmpty() && folders.none { it.equals(clean, ignoreCase = true) && !it.equals(oldName, ignoreCase = true) }) {
                        val idx = folders.indexOf(oldName)
                        if (idx >= 0) folders[idx] = clean
                        for (i in allEntries.indices) {
                            if (allEntries[i].folder == oldName) {
                                allEntries[i] = allEntries[i].copy(folder = clean)
                            }
                        }
                        if (activeFolder == oldName) activeFolder = clean
                        persist()
                    }
                    renameTarget = null
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }
}
