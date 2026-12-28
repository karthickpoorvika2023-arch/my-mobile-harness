package com.jarves.mh.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import android.content.Intent
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.R
import com.jarves.mh.model.ChatMessage
import java.io.File
import java.util.Locale

data class SavedMessageEntry(
    val chatId: String,
    val chatTitle: String,
    val message: ChatMessage,
    val folderName: String,
)

internal fun normalizeSavedFolderName(raw: String): String? {
    val clean = raw.replace(Regex("\\s+"), " ").trim()
    if (clean.isEmpty()) return null
    return clean.take(40).trim()
}

internal fun mergeSavedFolders(existing: List<String>, newName: String): List<String> {
    val clean = normalizeSavedFolderName(newName) ?: return existing
    if (existing.any { it.equals(clean, ignoreCase = true) }) return existing
    return existing + clean
}

internal fun formatRecordingDuration(elapsedSeconds: Long): String {
    val safe = elapsedSeconds.coerceAtLeast(0L)
    val hours = safe / 3_600L
    val minutes = (safe % 3_600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@Composable
internal fun SaveToFolderDialog(
    message: ChatMessage,
    folders: List<String>,
    folderCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    onSaveToFolder: (String) -> Unit,
    onRemoveBookmark: () -> Unit,
    onViewFolders: () -> Unit,
) {
    var folderInput by remember(message.id) { mutableStateOf("") }
    var selectedFolder by remember(message.id, message.savedFolder) {
        mutableStateOf(message.savedFolder)
    }
    val defaultFolder = stringResource(R.string.saved_folder_default)
    val typedFolder = normalizeSavedFolderName(folderInput)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(stringResource(R.string.saved_folder_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.saved_folder_name_label)) },
                    placeholder = { Text(stringResource(R.string.saved_folder_name_hint)) },
                )
                if (folders.isEmpty()) {
                    Text(
                        text = stringResource(R.string.saved_folder_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.saved_folder_existing),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(folders, key = { it.lowercase(Locale.US) }) { folder ->
                            val isSelected = typedFolder == null && folder.equals(selectedFolder, ignoreCase = true)
                            val count = folderCounts.entries.firstOrNull { it.key.equals(folder, ignoreCase = true) }?.value ?: 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    )
                                    .clickable {
                                        folderInput = ""
                                        selectedFolder = folder
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Default.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = folder,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (count > 0) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onViewFolders()
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) {
                        Icon(Icons.Default.Folder, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.saved_folder_view_all), fontSize = 12.sp)
                    }
                    if (message.isSaved) {
                        TextButton(
                            onClick = {
                                onRemoveBookmark()
                                onDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                            Icon(Icons.Outlined.BookmarkRemove, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                stringResource(R.string.saved_folder_remove),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = typedFolder ?: selectedFolder ?: folders.firstOrNull() ?: defaultFolder
                    onSaveToFolder(target)
                    onDismiss()
                },
            ) {
                Text(
                    stringResource(
                        if (typedFolder != null) R.string.saved_folder_create_and_save else R.string.action_save,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SavedFoldersSheet(
    folders: List<String>,
    savedEntries: List<SavedMessageEntry>,
    onDismiss: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onRemoveSavedMessage: (chatId: String, messageId: String) -> Unit,
    onOpenChat: (chatId: String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var activeFolder by remember { mutableStateOf<String?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var showCreateField by remember { mutableStateOf(false) }
    var folderToDelete by remember { mutableStateOf<String?>(null) }

    folderToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text(stringResource(R.string.saved_folder_delete_confirm, target)) },
            text = { Text(stringResource(R.string.saved_folder_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(target)
                        if (activeFolder.equals(target, ignoreCase = true)) activeFolder = null
                        folderToDelete = null
                    },
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activeFolder != null) {
                    IconButton(onClick = { activeFolder = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
                Text(
                    text = activeFolder ?: stringResource(R.string.saved_folder_view),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (activeFolder == null) {
                    IconButton(onClick = { showCreateField = !showCreateField }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = stringResource(R.string.saved_folder_create))
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            if (activeFolder == null && showCreateField) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(stringResource(R.string.saved_folder_name_label)) },
                        placeholder = { Text(stringResource(R.string.saved_folder_name_hint)) },
                    )
                    Button(
                        enabled = normalizeSavedFolderName(newFolderName) != null,
                        onClick = {
                            normalizeSavedFolderName(newFolderName)?.let { name ->
                                onCreateFolder(name)
                                newFolderName = ""
                                showCreateField = false
                            }
                        },
                    ) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    }
                }
            }

            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            val selectedFolderName = activeFolder
            if (selectedFolderName == null) {
                if (folders.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.saved_folder_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(folders, key = { it.lowercase(Locale.US) }) { folder ->
                            val count = savedEntries.count { it.folderName.equals(folder, ignoreCase = true) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeFolder = folder },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.primary)
                                    Column(Modifier.weight(1f)) {
                                        Text(folder, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            stringResource(R.string.saved_folder_count, count),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { folderToDelete = folder },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.action_delete),
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val entries = savedEntries.filter { it.folderName.equals(selectedFolderName, ignoreCase = true) }
                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.saved_folder_empty_messages),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(entries, key = { "${it.chatId}:${it.message.id}" }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Default.Bookmark, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = entry.chatTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = entry.message.text.ifBlank {
                                            entry.message.workItems.firstOrNull()?.detail.orEmpty()
                                        }.take(280),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TextButton(
                                            onClick = {
                                                onOpenChat(entry.chatId)
                                                onDismiss()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                        ) {
                                            Text(stringResource(R.string.saved_folder_open_chat), fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = {
                                                val textToCopy = entry.message.text.ifBlank {
                                                    entry.message.workItems.joinToString("\n") { "${it.title}: ${it.detail}" }
                                                }
                                                clipboard.setText(AnnotatedString(textToCopy))
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Default.ContentCopy, stringResource(R.string.chat_action_copy), Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { onRemoveSavedMessage(entry.chatId, entry.message.id) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.BookmarkRemove,
                                                stringResource(R.string.saved_folder_remove),
                                                Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal class ChatVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    val isRecording: Boolean
        get() = recorder != null

    fun start(): Result<File> = runCatching {
        cancel()
        val file = File(context.cacheDir, "voice_draft_${System.currentTimeMillis()}.m4a")
        val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            instance.setAudioSource(MediaRecorder.AudioSource.MIC)
            instance.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            instance.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            instance.setAudioChannels(1)
            instance.setAudioEncodingBitRate(64_000)
            instance.setAudioSamplingRate(44_100)
            // Unlimited recording duration and file size.
            instance.setMaxDuration(0)
            instance.setMaxFileSize(0L)
            instance.setOutputFile(file.absolutePath)
            instance.prepare()
            instance.start()
            recorder = instance
            outputFile = file
            file
        } catch (error: Throwable) {
            runCatching { instance.release() }
            runCatching { file.delete() }
            throw error
        }
    }

    /**
     * Stops recording and returns the recorded file if it has valid content,
     * or null if the recording was too short or failed to finalize.
     */
    fun stop(): File? {
        val active = recorder ?: return null
        val file = outputFile
        recorder = null
        outputFile = null
        return try {
            active.stop()
            active.release()
            if (file != null && file.isFile && file.length() > 0L) file else {
                file?.delete()
                null
            }
        } catch (_: RuntimeException) {
            runCatching { active.release() }
            file?.delete()
            null
        }
    }

    fun cancel() {
        val active = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        if (active != null) {
            runCatching { active.stop() }
            runCatching { active.release() }
        }
        runCatching { file?.delete() }
    }
}

@Composable
internal fun VoiceRecordingBar(
    elapsedSeconds: Long,
    onCancel: () -> Unit,
    onStopAndAttach: () -> Unit,
) {
    val pulse by rememberInfiniteTransition(label = "voice-pulse").animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "voice-dot-alpha",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onCancel,
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(R.string.voice_cancel),
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .alpha(pulse)
                .background(MaterialTheme.colorScheme.error, CircleShape),
        )
        Text(
            text = stringResource(R.string.voice_recording, formatRecordingDuration(elapsedSeconds)),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .clickable(onClick = onStopAndAttach),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = stringResource(R.string.voice_stop_attach),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

internal fun formatPlaybackDuration(millis: Int): String =
    formatRecordingDuration((millis.coerceAtLeast(0) / 1000L))

internal object InlineAudioPlaybackManager {
    private var mediaPlayer: MediaPlayer? = null
    var activeKey by mutableStateOf<String?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableIntStateOf(0)
        private set
    var durationMs by mutableIntStateOf(0)
        private set

    fun toggle(key: String, file: File, onError: () -> Unit) {
        if (activeKey == key) {
            val player = mediaPlayer
            if (player != null) {
                runCatching {
                    if (player.isPlaying) {
                        player.pause()
                        isPlaying = false
                        positionMs = player.currentPosition
                    } else {
                        player.start()
                        isPlaying = true
                    }
                }.onFailure {
                    release()
                    onError()
                }
                return
            }
        }
        release()
        activeKey = key
        positionMs = 0
        durationMs = 0
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    if (activeKey != key) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    this@InlineAudioPlaybackManager.durationMs = mp.duration.coerceAtLeast(0)
                    runCatching { mp.start() }
                        .onSuccess { this@InlineAudioPlaybackManager.isPlaying = true }
                        .onFailure {
                            this@InlineAudioPlaybackManager.release()
                            onError()
                        }
                }
                setOnCompletionListener { mp ->
                    if (activeKey == key) {
                        this@InlineAudioPlaybackManager.isPlaying = false
                        this@InlineAudioPlaybackManager.positionMs = 0
                        runCatching { mp.seekTo(0) }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (activeKey == key) this@InlineAudioPlaybackManager.release()
                    onError()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure {
            release()
            onError()
        }
    }

    fun seekTo(key: String, targetMs: Int) {
        if (activeKey != key) return
        val player = mediaPlayer ?: return
        val clamped = targetMs.coerceIn(0, durationMs.coerceAtLeast(0))
        runCatching {
            player.seekTo(clamped)
            positionMs = clamped
        }
    }

    fun pollPosition() {
        val player = mediaPlayer ?: return
        runCatching {
            if (player.isPlaying) {
                positionMs = player.currentPosition.coerceAtLeast(0)
                if (durationMs <= 0) durationMs = player.duration.coerceAtLeast(0)
            }
        }
    }

    fun release() {
        val previous = mediaPlayer
        mediaPlayer = null
        activeKey = null
        isPlaying = false
        positionMs = 0
        durationMs = 0
        runCatching { previous?.stop() }
        runCatching { previous?.release() }
    }
}

@Composable
internal fun InlineAudioPlayer(
    playbackKey: String,
    audioFile: File?,
    displayName: String,
    sizeLabel: String,
    compact: Boolean = false,
    onOpen: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val failedText = stringResource(R.string.audio_playback_failed)
    val isActive = InlineAudioPlaybackManager.activeKey == playbackKey
    val isPlaying = isActive && InlineAudioPlaybackManager.isPlaying
    val probedDurationMs by produceState(initialValue = 0, key1 = audioFile?.absolutePath, key2 = audioFile?.length()) {
        value = if (audioFile == null || !audioFile.isFile) {
            0
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(audioFile.absolutePath)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
                    } finally {
                        retriever.release()
                    }
                }.getOrDefault(0)
            }
        }
    }

    LaunchedEffect(isActive, isPlaying) {
        while (isActive && isPlaying) {
            InlineAudioPlaybackManager.pollPosition()
            delay(150)
        }
    }

    val totalMs = if (isActive && InlineAudioPlaybackManager.durationMs > 0) {
        InlineAudioPlaybackManager.durationMs
    } else {
        probedDurationMs
    }
    val currentMs = if (isActive) InlineAudioPlaybackManager.positionMs.coerceIn(0, totalMs.coerceAtLeast(1)) else 0
    val progress = if (totalMs > 0) (currentMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f

    val togglePlay = {
        if (audioFile != null && audioFile.isFile) {
            InlineAudioPlaybackManager.toggle(playbackKey, audioFile) {
                Toast.makeText(context, failedText, Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, failedText, Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        modifier = if (compact) Modifier.widthIn(min = 190.dp, max = 250.dp) else Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(
                start = 8.dp,
                end = if (onRemove != null) 4.dp else 12.dp,
                top = 8.dp,
                bottom = if (compact) 8.dp else 6.dp,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 32.dp else 36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = togglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) R.string.audio_pause else R.string.audio_play),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(if (compact) 18.dp else 20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            if (totalMs > 0) {
                                append(formatPlaybackDuration(if (isActive) currentMs else 0))
                                append(" / ")
                                append(formatPlaybackDuration(totalMs))
                                append(" · ")
                            }
                            append(sizeLabel)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (onRemove != null) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, stringResource(R.string.ws_remove_attachment), Modifier.size(15.dp))
                    }
                }
            }
            if (!compact && totalMs > 0) {
                Slider(
                    value = progress,
                    onValueChange = { fraction ->
                        if (isActive) {
                            InlineAudioPlaybackManager.seekTo(playbackKey, (fraction * totalMs).toInt())
                        }
                    },
                    enabled = isActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun AttachmentVideoPreviewDialog(
    displayName: String,
    videoFile: File?,
    onDismiss: () -> Unit,
    onSaveCopy: (() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black,
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = displayName,
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (onSaveCopy != null) {
                        IconButton(onClick = onSaveCopy) {
                            Icon(
                                imageVector = Icons.Default.SaveAlt,
                                contentDescription = stringResource(R.string.fm_save_copy),
                                tint = Color.White,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (videoFile != null && videoFile.isFile) {
                        var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
                        DisposableEffect(videoFile.absolutePath) {
                            onDispose {
                                runCatching { videoViewRef?.stopPlayback() }
                            }
                        }
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    videoViewRef = this
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.fromFile(videoFile))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                    requestFocus()
                                }
                            },
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.vm_attachment_unavailable),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShareChatDialog(
    currentProjectId: String?,
    defaultNewProjectName: String,
    projects: List<com.jarves.mh.model.Project>,
    onDismiss: () -> Unit,
    onShareToNewProject: (String, Boolean) -> Unit,
    onShareToExistingProject: (String, Boolean) -> Unit,
    onShareMessageTextExternally: () -> Unit,
) {
    var newProjectName by remember { mutableStateOf(defaultNewProjectName) }
    val otherProjects = remember(projects, currentProjectId) {
        projects.filter { it.id != currentProjectId }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(stringResource(R.string.chat_share_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.chat_share_new_project),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = newProjectName,
                    onValueChange = { newProjectName = it.take(60) },
                    label = { Text(stringResource(R.string.chat_share_new_project_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = newProjectName.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        onClick = {
                            onShareToNewProject(newProjectName, false)
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(R.string.chat_share_create_and_copy), maxLines = 1, fontSize = 12.sp)
                    }
                    Button(
                        enabled = newProjectName.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        onClick = {
                            onShareToNewProject(newProjectName, true)
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(R.string.chat_share_create_and_open), maxLines = 1, fontSize = 12.sp)
                    }
                }
                if (otherProjects.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.chat_share_existing_projects),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(otherProjects, key = { it.id }) { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onShareToExistingProject(proj.id, true)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = proj.name,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider()
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onShareMessageTextExternally()
                        onDismiss()
                    },
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chat_share_message_text))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun PinMessageToFolderDialog(
    message: ChatMessage,
    folders: List<String>,
    onDismiss: () -> Unit,
    onPinToFolder: (String?) -> Unit,
    onUnpin: () -> Unit,
    onDeleteFolder: ((String) -> Unit)? = null,
) {
    var draftFolder by remember { mutableStateOf(message.pinFolder.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(stringResource(R.string.chat_pin_message_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draftFolder,
                    onValueChange = { draftFolder = it.take(40) },
                    label = { Text(stringResource(R.string.chat_pin_folder_name)) },
                    supportingText = { Text(stringResource(R.string.saved_folder_subfolder_hint), fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onPinToFolder(null)
                        onDismiss()
                    },
                ) {
                    Icon(Icons.Default.PushPin, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chat_pin_folder_general))
                }
                if (folders.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(folders, key = { it }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPinToFolder(folder)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.Folder, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(folder, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (message.pinFolder.equals(folder, ignoreCase = true)) {
                                    Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                if (onDeleteFolder != null) {
                                    IconButton(
                                        onClick = { onDeleteFolder(folder) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.action_delete),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (message.isPinned) {
                    HorizontalDivider()
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onUnpin()
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(R.string.chat_unpin), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = draftFolder.isNotBlank(),
                onClick = {
                    onPinToFolder(draftFolder)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.chat_pin_create_and_pin))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
