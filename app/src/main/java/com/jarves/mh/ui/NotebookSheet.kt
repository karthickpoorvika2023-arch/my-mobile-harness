package com.jarves.mh.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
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

@Composable
internal fun NotebookOverlayDialog(
    onDismiss: () -> Unit,
    onSendToChat: (text: String, files: List<File>) -> Unit,
) {
    val context = LocalContext.current
    val store = remember(context) { NotebookStore(context) }
    val folders = remember { mutableStateListOf<String>().apply { addAll(store.loadFolders()) } }
    val allEntries = remember { mutableStateListOf<NotebookEntry>().apply { addAll(store.loadEntries()) } }
    var activeFolder by remember { mutableStateOf(folders.firstOrNull() ?: "Quick Notes") }
    var textDraft by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var folderDraft by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var previewImageEntry by remember { mutableStateOf<NotebookEntry?>(null) }
    var previewVideoEntry by remember { mutableStateOf<NotebookEntry?>(null) }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }
    var isRecording by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
        }
    }

    fun persist() {
        store.saveFolders(folders.toList())
        store.saveEntries(allEntries.toList())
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

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording()
        else Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        var added = 0
        uris.forEach { uri ->
            runCatching {
                val name = queryDisplayName(context, uri).replace(Regex("[^A-Za-z0-9._-]"), "_")
                val mime = context.contentResolver.getType(uri).orEmpty()
                val dest = File(store.rootDir, "${System.currentTimeMillis()}_${added}_$name")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                }
                if (dest.isFile && dest.length() > 0L) {
                    val type = when {
                        mime.startsWith("image/") || name.lowercase().endsWith(".jpg") || name.lowercase().endsWith(".png") || name.lowercase().endsWith(".webp") -> "image"
                        mime.startsWith("video/") || name.lowercase().endsWith(".mp4") -> "video"
                        mime.startsWith("audio/") || name.lowercase().endsWith(".m4a") || name.lowercase().endsWith(".mp3") -> "audio"
                        else -> "file"
                    }
                    allEntries += NotebookEntry(
                        folder = activeFolder,
                        type = type,
                        filePath = dest.absolutePath,
                        displayName = name,
                    )
                    added++
                }
            }
        }
        if (added > 0) {
            persist()
            Toast.makeText(context, "Added $added item(s) to $activeFolder", Toast.LENGTH_SHORT).show()
        }
    }

    val folderEntries = allEntries.filter { it.folder == activeFolder }
    val orange = Color(0xFFFF9800)

    Dialog(
        onDismissRequest = {
            if (isRecording) stopRecording(save = true)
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
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Temporary Notebook", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Tap Go to copy to chat — Notes stay safe until deleted", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                // Folder entries list
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (folderEntries.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "Empty folder — record a voice note, add text, or attach images/videos below.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    itemsIndexed(folderEntries, key = { _, e -> e.id }) { idx, entry ->
                        val entryFile = remember(entry.filePath) {
                            entry.filePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.isFile }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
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
                                                    .clickable(enabled = entryFile != null) { previewImageEntry = entry },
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
                                                    .clickable(enabled = entryFile != null) { previewVideoEntry = entry },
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
                                                    "image" -> Modifier.clickable(enabled = entryFile != null) { previewImageEntry = entry }
                                                    "video" -> Modifier.clickable(enabled = entryFile != null) { previewVideoEntry = entry }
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
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text("Go", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = orange)
                                    }
                                    // Reorder up/down within folder
                                    Column {
                                        Icon(
                                            Icons.Default.KeyboardArrowUp,
                                            contentDescription = "Move up",
                                            modifier = Modifier.size(18.dp).clickable(enabled = idx > 0) {
                                                val globalA = allEntries.indexOfFirst { it.id == entry.id }
                                                val prevId = folderEntries[idx - 1].id
                                                val globalB = allEntries.indexOfFirst { it.id == prevId }
                                                if (globalA >= 0 && globalB >= 0) {
                                                    val tmp = allEntries[globalA]
                                                    allEntries[globalA] = allEntries[globalB]
                                                    allEntries[globalB] = tmp
                                                    persist()
                                                }
                                            },
                                            tint = if (idx > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                        )
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Move down",
                                            modifier = Modifier.size(18.dp).clickable(enabled = idx < folderEntries.lastIndex) {
                                                val globalA = allEntries.indexOfFirst { it.id == entry.id }
                                                val nextId = folderEntries[idx + 1].id
                                                val globalB = allEntries.indexOfFirst { it.id == nextId }
                                                if (globalA >= 0 && globalB >= 0) {
                                                    val tmp = allEntries[globalA]
                                                    allEntries[globalA] = allEntries[globalB]
                                                    allEntries[globalB] = tmp
                                                    persist()
                                                }
                                            },
                                            tint = if (idx < folderEntries.lastIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                        )
                                    }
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = textDraft,
                                onValueChange = { textDraft = it },
                                placeholder = { Text("Add quick note…", fontSize = 13.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    val clean = textDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        allEntries += NotebookEntry(folder = activeFolder, type = "text", text = clean)
                                        textDraft = ""
                                        persist()
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add note", tint = orange)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isRecording) Color.Red.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(40.dp).clickable {
                                    if (isRecording) {
                                        stopRecording(save = true)
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) startRecording()
                                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = "Record voice",
                                        tint = if (isRecording) Color.Red else orange,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(40.dp).clickable {
                                    mediaPicker.launch(arrayOf("image/*", "video/*", "audio/*"))
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.AttachFile, contentDescription = "Attach media", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                enabled = folderEntries.isNotEmpty() || textDraft.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = orange, contentColor = Color.White),
                                onClick = {
                                    if (isRecording) stopRecording(save = true)
                                    val draft = textDraft.trim()
                                    if (draft.isNotEmpty()) {
                                        allEntries += NotebookEntry(folder = activeFolder, type = "text", text = draft)
                                        textDraft = ""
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
