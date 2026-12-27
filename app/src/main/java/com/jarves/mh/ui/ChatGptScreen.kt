package com.jarves.mh.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import java.io.File
import kotlinx.coroutines.delay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.jarves.mh.model.Project
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.R
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.ChatMessage
import com.jarves.mh.ui.theme.AppThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val CGPT_PREFS = "standalone_chatgpt_chats"
private const val CGPT_KEY_FOLDERS = "folders_json"
private const val CGPT_KEY_CHATS = "saved_chats_json"
private const val CGPT_KEY_MODEL = "selected_model"
private const val CGPT_KEY_AGENT = "selected_agent"
private const val TEMPORARY_FOLDER = "Temporary"

private val STANDALONE_MODELS = listOf(
    "gpt-4o-mini",
    "gpt-4.1-mini",
    "gpt-4.1",
    "gpt-4o",
    "o4-mini",
    "o3-mini",
)

private val STANDALONE_AGENT_OPTIONS = listOf(
    AgentKind.ANTIGRAVITY to "Antigravity",
    AgentKind.CHATGPT to "ChatGPT",
    AgentKind.CLAUDE_CODE to "Claude",
    AgentKind.DEEPSEEK_HARNESS to "DeepSeek",
)

private data class StandaloneMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val attachmentLabel: String? = null,
    val audioPath: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val durationMillis: Long? = null,
    val isPinned: Boolean = false,
    val pinFolder: String? = null,
    val isBookmarked: Boolean = false,
    val bookmarkFolder: String? = null,
)

private data class SavedStandaloneChat(
    val id: String,
    val title: String,
    val folder: String,
    val updatedAt: Long,
    val messages: List<StandaloneMessage>,
)

private fun formatChatTime(millis: Long): String =
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))

private fun formatElapsedDuration(ms: Long): String {
    val secs = (ms / 1000L).coerceAtLeast(0L)
    return when {
        secs >= 60L -> "${secs / 60L}m ${secs % 60L}s"
        else -> "${secs}s"
    }
}

private class StandaloneChatStore(context: Context) {
    private val prefs = context.getSharedPreferences(CGPT_PREFS, Context.MODE_PRIVATE)

    var selectedModel: String
        get() = prefs.getString(CGPT_KEY_MODEL, STANDALONE_MODELS.first()) ?: STANDALONE_MODELS.first()
        set(value) = prefs.edit().putString(CGPT_KEY_MODEL, value).apply()

    fun loadAgent(fallback: AgentKind): AgentKind {
        val raw = prefs.getString(CGPT_KEY_AGENT, null) ?: return fallback
        return runCatching { AgentKind.valueOf(raw) }.getOrDefault(fallback)
    }

    fun saveAgent(agent: AgentKind) {
        prefs.edit().putString(CGPT_KEY_AGENT, agent.name).apply()
    }

    fun loadFolders(): List<String> {
        val raw = prefs.getString(CGPT_KEY_FOLDERS, null) ?: return listOf(TEMPORARY_FOLDER, "General")
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotBlank) }
            val withTemp = listOf(TEMPORARY_FOLDER) + list.filterNot { it.equals(TEMPORARY_FOLDER, ignoreCase = true) }
            if (withTemp.size == 1) listOf(TEMPORARY_FOLDER, "General") else withTemp.distinctBy { it.lowercase() }
        }.getOrDefault(listOf(TEMPORARY_FOLDER, "General"))
    }

    fun saveFolders(folders: List<String>) {
        val arr = JSONArray()
        (listOf(TEMPORARY_FOLDER) + folders).map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }.forEach(arr::put)
        prefs.edit().putString(CGPT_KEY_FOLDERS, arr.toString()).apply()
    }

    fun loadChats(): List<SavedStandaloneChat> {
        val raw = prefs.getString(CGPT_KEY_CHATS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                val msgs = (0 until msgArr.length()).mapNotNull { j ->
                    val m = msgArr.optJSONObject(j) ?: return@mapNotNull null
                    StandaloneMessage(
                        id = m.optString("id").ifBlank { UUID.randomUUID().toString() },
                        fromUser = m.optBoolean("fromUser"),
                        text = m.optString("text"),
                        attachmentLabel = m.optString("attachmentLabel").takeIf(String::isNotBlank),
                        audioPath = m.optString("audioPath").takeIf(String::isNotBlank),
                        timestampMillis = m.optLong("timestampMillis", System.currentTimeMillis()),
                        durationMillis = m.optLong("durationMillis", -1L).takeIf { it >= 0L },
                        isPinned = m.optBoolean("isPinned", false),
                        pinFolder = m.optString("pinFolder").takeIf(String::isNotBlank),
                        isBookmarked = m.optBoolean("isBookmarked", false),
                        bookmarkFolder = m.optString("bookmarkFolder").takeIf(String::isNotBlank),
                    )
                }
                SavedStandaloneChat(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = obj.optString("title").ifBlank { "Chat" },
                    folder = obj.optString("folder").ifBlank { TEMPORARY_FOLDER },
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    messages = msgs,
                )
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun saveChats(chats: List<SavedStandaloneChat>) {
        val arr = JSONArray()
        chats.forEach { chat ->
            val msgArr = JSONArray()
            chat.messages.forEach { m ->
                msgArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("fromUser", m.fromUser)
                        .put("text", m.text)
                        .put("attachmentLabel", m.attachmentLabel.orEmpty())
                        .put("audioPath", m.audioPath.orEmpty())
                        .put("timestampMillis", m.timestampMillis)
                        .put("durationMillis", m.durationMillis ?: -1L)
                        .put("isPinned", m.isPinned)
                        .put("pinFolder", m.pinFolder.orEmpty())
                        .put("isBookmarked", m.isBookmarked)
                        .put("bookmarkFolder", m.bookmarkFolder.orEmpty()),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", chat.id)
                    .put("title", chat.title)
                    .put("folder", chat.folder)
                    .put("updatedAt", chat.updatedAt)
                    .put("messages", msgArr),
            )
        }
        prefs.edit().putString(CGPT_KEY_CHATS, arr.toString()).apply()
    }
}

@Composable
internal fun ChatGptScreen(
    activeAgent: AgentKind = AgentKind.ANTIGRAVITY,
    antigravityModel: String = "",
    installedAgents: Set<AgentKind> = emptySet(),
    onSelectAgent: (AgentKind) -> Unit = {},
    themeMode: AppThemeMode,
    getOpenAiApiKey: () -> String,
    onSaveOpenAiApiKey: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onSendWithAgent: (
        agent: AgentKind,
        prompt: String,
        chatGptModel: String,
        history: List<ChatMessage>,
        onUpdate: (delta: String?, status: String?, error: String?, done: Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, cb -> cb(null, null, "Agent bridge unavailable", true) },
    onStopAgent: () -> Unit = {},
    pendingIncomingPrompt: String? = null,
    onConsumeIncomingPrompt: () -> Unit = {},
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { StandaloneChatStore(context) }

    var standaloneAgent by remember { mutableStateOf(store.loadAgent(activeAgent)) }
    var folders by remember { mutableStateOf(store.loadFolders()) }
    var savedChats by remember { mutableStateOf(store.loadChats()) }
    var selectedModel by remember { mutableStateOf(store.selectedModel) }
    var activeChatId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var activeChatFolder by remember { mutableStateOf(TEMPORARY_FOLDER) }

    val messages = remember { mutableStateListOf<StandaloneMessage>() }
    var promptDraft by remember { mutableStateOf("") }
    LaunchedEffect(pendingIncomingPrompt) {
        val incoming = pendingIncomingPrompt?.trim()
        if (!incoming.isNullOrBlank()) {
            standaloneAgent = store.loadAgent(activeAgent)
            promptDraft = if (promptDraft.isBlank()) incoming else "$promptDraft\n$incoming"
            onConsumeIncomingPrompt()
        }
    }
    var pendingAttachmentLabel by remember { mutableStateOf<String?>(null) }
    var pendingAttachmentMime by remember { mutableStateOf<String?>(null) }
    var pendingAudioFile by remember { mutableStateOf<File?>(null) }
    val voiceRecorder = remember(context) { ChatVoiceRecorder(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableStateOf(0L) }
    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingSeconds = 0L
            while (isRecordingVoice) {
                delay(1_000)
                recordingSeconds += 1L
            }
        }
    }
    val startVoiceRecord: () -> Unit = {
        voiceRecorder.start().onSuccess {
            isRecordingVoice = true
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.voice_failed), Toast.LENGTH_LONG).show()
        }
    }
    val recordPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecord()
        else Toast.makeText(context, context.getString(R.string.voice_permission_denied), Toast.LENGTH_LONG).show()
    }
    val onRecordToggle: () -> Unit = {
        if (isRecordingVoice) {
            val recorded = voiceRecorder.stop()
            isRecordingVoice = false
            if (recorded != null) {
                // Save straight inside the mounted standalone-chat workspace so AI agents can inspect/listen to it!
                val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                val permanent = File(attachDir, "voice_${System.currentTimeMillis()}.m4a")
                runCatching { recorded.copyTo(permanent, overwrite = true); recorded.delete() }
                pendingAudioFile = if (permanent.isFile) permanent else recorded
                pendingAttachmentLabel = permanent.name
                pendingAttachmentMime = "audio/mp4"
                Toast.makeText(context, context.getString(R.string.voice_attached), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, context.getString(R.string.voice_too_short), Toast.LENGTH_SHORT).show()
            }
        } else {
            val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) startVoiceRecord() else recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    var isSending by remember { mutableStateOf(false) }
    var liveStatus by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showMenuDialog by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var bookmarkTargetMsgId by remember { mutableStateOf<String?>(null) }
    var pinTargetMsgId by remember { mutableStateOf<String?>(null) }
    var timingTargetMsg by remember { mutableStateOf<StandaloneMessage?>(null) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var pendingLinkUrl by remember { mutableStateOf<String?>(null) }
    var showEmbeddedBrowser by remember { mutableStateOf(false) }
    val browserController = rememberInAppBrowserController(prefsName = STANDALONE_BROWSER_PREFS_NAME)
    var apiKeyDraft by remember { mutableStateOf(getOpenAiApiKey()) }
    var saveFolderDraft by remember { mutableStateOf("") }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var newFolderDraft by remember { mutableStateOf("") }
    var showCreateFolderRow by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length, isSending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/*"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("gif") -> "gif"
                else -> "jpg"
            }
            val safeName = (uri.lastPathSegment?.substringAfterLast('/')?.replace(Regex("[^A-Za-z0-9._-]"), "_"))
                ?.takeIf { it.isNotBlank() && it.contains('.') }
                ?: "image_${System.currentTimeMillis()}.$ext"
            val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
            val dest = File(attachDir, safeName)
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                dest.isFile && dest.length() > 0L
            }.getOrDefault(false)
            if (copied) {
                pendingAudioFile = dest
                pendingAttachmentLabel = dest.name
                pendingAttachmentMime = mime
            } else {
                Toast.makeText(context, "Could not attach file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            promptDraft = if (promptDraft.isBlank()) spoken else "$promptDraft $spoken"
        }
    }

    val activeAgentLabel = STANDALONE_AGENT_OPTIONS.firstOrNull { it.first == standaloneAgent }?.second ?: "AI"
    val isInTemporaryFolder = activeChatFolder.equals(TEMPORARY_FOLDER, ignoreCase = true)
    val headerLabel = when (standaloneAgent) {
        AgentKind.CHATGPT -> if (isInTemporaryFolder) "ChatGPT · $selectedModel" else "ChatGPT · $activeChatFolder"
        AgentKind.ANTIGRAVITY -> antigravityModel.substringAfterLast('/').ifBlank { "Antigravity" }
        else -> activeAgentLabel
    }

    fun persistCurrentChat(targetFolder: String = activeChatFolder, showToast: Boolean = false) {
        if (messages.isEmpty()) return
        val cleanFolder = targetFolder.trim().ifBlank { TEMPORARY_FOLDER }
        if (folders.none { it.equals(cleanFolder, ignoreCase = true) }) {
            folders = (folders + cleanFolder).distinctBy { it.lowercase() }
            store.saveFolders(folders)
        }
        val firstUser = messages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val title = firstUser.replace(Regex("\\s+"), " ").take(42).ifBlank { "Chat" }
        val entry = SavedStandaloneChat(
            id = activeChatId,
            title = title,
            folder = cleanFolder,
            updatedAt = System.currentTimeMillis(),
            messages = messages.toList(),
        )
        savedChats = (listOf(entry) + savedChats.filterNot { it.id == activeChatId }).sortedByDescending { it.updatedAt }
        store.saveChats(savedChats)
        activeChatFolder = cleanFolder
        if (showToast) {
            Toast.makeText(context, "Saved to $cleanFolder", Toast.LENGTH_SHORT).show()
        }
    }

    fun startNewChat() {
        if (isSending) onStopAgent()
        isSending = false
        liveStatus = null
        errorMessage = null
        messages.clear()
        pendingAttachmentLabel = null
        promptDraft = ""
        activeChatId = UUID.randomUUID().toString()
        activeChatFolder = TEMPORARY_FOLDER
    }

    fun sendMessage(
        overrideText: String? = null,
        appendUserBubble: Boolean = true,
        overrideAttachmentFile: File? = null,
        overrideAttachmentMime: String? = null,
    ) {
        val text = (overrideText ?: promptDraft).trim()
        val attFile = overrideAttachmentFile ?: pendingAudioFile
        val attLabel = attFile?.name ?: pendingAttachmentLabel
        val attMime = overrideAttachmentMime ?: pendingAttachmentMime ?: if (attLabel?.endsWith(".m4a", true) == true) "audio/mp4" else "application/octet-stream"
        if (text.isBlank() && attFile == null && attLabel == null) return
        if (standaloneAgent == AgentKind.CHATGPT && getOpenAiApiKey().trim().isBlank()) {
            apiKeyDraft = ""
            showKeyDialog = true
            return
        }
        errorMessage = null

        // Ensure attached file lives inside mounted /workspace/standalone-chat/attachments/
        val guestAttachFile = attFile?.takeIf { it.isFile }?.let { src ->
            val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
            if (src.parentFile?.canonicalPath == attachDir.canonicalPath) {
                src
            } else {
                val dest = File(attachDir, src.name)
                runCatching { src.copyTo(dest, overwrite = true) }
                if (dest.isFile) dest else src
            }
        }

        if (appendUserBubble) {
            val attachedPath = guestAttachFile?.absolutePath
            messages.add(
                StandaloneMessage(
                    fromUser = true,
                    text = text,
                    attachmentLabel = attLabel,
                    audioPath = attachedPath,
                    timestampMillis = System.currentTimeMillis(),
                ),
            )
            promptDraft = ""
            pendingAttachmentLabel = null
            pendingAttachmentMime = null
            pendingAudioFile = null
            persistCurrentChat()
        }

        val runtimePrompt = if (guestAttachFile == null) {
            text
        } else {
            val requestText = text.ifBlank { "Please listen to or inspect the attached file and respond directly to the user's request." }
            buildString {
                appendLine(requestText)
                appendLine()
                appendLine("<attached_files>")
                appendLine("- ${guestAttachFile.name}: /workspace/standalone-chat/attachments/${guestAttachFile.name} ($attMime)")
                appendLine("These files were explicitly attached by the user. Inspect them and respond directly to the user's voice message or request.")
                appendLine("</attached_files>")
            }
        }

        val assistantMsgId = UUID.randomUUID().toString()
        val startedAt = System.currentTimeMillis()
        val historyForAgent = messages.map { ChatMessage(fromUser = it.fromUser, text = it.text) }
        isSending = true
        liveStatus = "யோசிக்கிறேன்…"

        onSendWithAgent(standaloneAgent, runtimePrompt, selectedModel, historyForAgent) { delta, status, error, done ->
            scope.launch {
                if (status != null) liveStatus = status
                if (!delta.isNullOrEmpty()) {
                    val idx = messages.indexOfFirst { it.id == assistantMsgId }
                    if (idx >= 0) {
                        val existing = messages[idx]
                        messages[idx] = existing.copy(text = existing.text + delta)
                    } else {
                        messages.add(
                            StandaloneMessage(
                                id = assistantMsgId,
                                fromUser = false,
                                text = delta,
                                timestampMillis = System.currentTimeMillis(),
                            ),
                        )
                    }
                }
                if (!error.isNullOrBlank()) {
                    errorMessage = error
                }
                if (done) {
                    val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(100L)
                    val idx = messages.indexOfFirst { it.id == assistantMsgId }
                    if (idx >= 0) {
                        messages[idx] = messages[idx].copy(durationMillis = elapsed)
                    }
                    isSending = false
                    liveStatus = null
                    // Always auto-save into current folder (defaults to "Temporary" so user can delete anytime!)
                    persistCurrentChat(activeChatFolder)
                }
            }
        }
    }

    fun reloadMessage(msg: StandaloneMessage) {
        if (isSending) return
        val idx = messages.indexOfFirst { it.id == msg.id }
        if (idx < 0) return
        if (msg.fromUser) {
            while (messages.size > idx + 1) messages.removeAt(messages.lastIndex)
            val attach = msg.audioPath?.let { File(it) }?.takeIf { it.isFile }
            sendMessage(overrideText = msg.text, appendUserBubble = false, overrideAttachmentFile = attach)
        } else {
            val prevUserIdx = (idx - 1 downTo 0).firstOrNull { messages[it].fromUser } ?: return
            val prevMsg = messages[prevUserIdx]
            val attach = prevMsg.audioPath?.let { File(it) }?.takeIf { it.isFile }
            while (messages.size > prevUserIdx + 1) messages.removeAt(messages.lastIndex)
            sendMessage(overrideText = prevMsg.text, appendUserBubble = false, overrideAttachmentFile = attach)
        }
    }

    fun shareMessageText(msg: StandaloneMessage) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg.text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share message"))
        }
    }

    val isDark = themeMode == AppThemeMode.DARK ||
        (themeMode == AppThemeMode.SYSTEM && isSystemInDarkTheme())
    val bgColor = if (isDark) Color(0xFF0E0E10) else Color(0xFFFFFFFF)
    val surfaceColor = if (isDark) Color(0xFF1C1C1F) else Color(0xFFF3F4F6)
    val chatGptBlue = Color(0xFF2563EB)

    // Message timing dialog
    timingTargetMsg?.let { target ->
        AlertDialog(
            onDismissRequest = { timingTargetMsg = null },
            title = { Text("Message timing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Time: ${formatChatTime(target.timestampMillis)}", fontSize = 14.sp)
                    target.durationMillis?.let { dur ->
                        Text("Response time: ${formatElapsedDuration(dur)}", fontSize = 14.sp)
                    }
                    Text(
                        "Sender: ${if (target.fromUser) "You" else activeAgentLabel}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Folder: $activeChatFolder",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { timingTargetMsg = null }) { Text(stringResource(R.string.action_close)) }
            },
        )
    }

    // Saved Chats & Folders drawer dialog (with Temporary folder + Clear All!)
    if (showMenuDialog) {
        val tempCount = savedChats.count { it.folder.equals(TEMPORARY_FOLDER, ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { showMenuDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(activeAgentLabel, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Switch(checked = isDark, onCheckedChange = { onToggleTheme() })
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                startNewChat()
                                showMenuDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New chat", maxLines = 1)
                        }
                        if (tempCount > 0) {
                            OutlinedButton(onClick = {
                                savedChats = savedChats.filterNot { it.folder.equals(TEMPORARY_FOLDER, ignoreCase = true) }
                                store.saveChats(savedChats)
                                if (activeChatFolder.equals(TEMPORARY_FOLDER, ignoreCase = true)) {
                                    messages.clear()
                                    activeChatId = UUID.randomUUID().toString()
                                }
                                Toast.makeText(context, "Temporary chats cleared", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Clear Temp", maxLines = 1, fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = folderFilter == null,
                            onClick = { folderFilter = null },
                            label = { Text("All (${savedChats.size})", fontSize = 11.sp) },
                        )
                        folders.forEach { folder ->
                            val count = savedChats.count { it.folder.equals(folder, ignoreCase = true) }
                            FilterChip(
                                selected = folderFilter.equals(folder, ignoreCase = true),
                                onClick = {
                                    folderFilter = if (folderFilter.equals(folder, ignoreCase = true)) null else folder
                                },
                                leadingIcon = { Icon(Icons.Default.Folder, null, Modifier.size(14.dp)) },
                                label = { Text("$folder ($count)", fontSize = 11.sp) },
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = { showCreateFolderRow = !showCreateFolderRow },
                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, Modifier.size(14.dp)) },
                            label = { Text("Folder", fontSize = 11.sp) },
                        )
                    }
                    if (showCreateFolderRow) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newFolderDraft,
                                onValueChange = { newFolderDraft = it },
                                placeholder = { Text("New folder name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                enabled = newFolderDraft.isNotBlank(),
                                onClick = {
                                    val clean = newFolderDraft.trim()
                                    if (folders.none { it.equals(clean, ignoreCase = true) }) {
                                        folders = folders + clean
                                        store.saveFolders(folders)
                                    }
                                    newFolderDraft = ""
                                    showCreateFolderRow = false
                                },
                            ) { Text("Add") }
                        }
                    }
                    val visibleChats = savedChats.filter {
                        folderFilter == null || it.folder.equals(folderFilter, ignoreCase = true)
                    }
                    if (visibleChats.isEmpty()) {
                        Text(
                            "No chats in this folder yet.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(visibleChats, key = { it.id }) { saved ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (saved.id == activeChatId) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        messages.clear()
                                        messages.addAll(saved.messages)
                                        activeChatId = saved.id
                                        activeChatFolder = saved.folder
                                        showMenuDialog = false
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(saved.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${saved.folder} · ${formatChatTime(saved.updatedAt)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(
                                            onClick = {
                                                savedChats = savedChats.filterNot { it.id == saved.id }
                                                store.saveChats(savedChats)
                                                if (activeChatId == saved.id) {
                                                    messages.clear()
                                                    activeChatId = UUID.randomUUID().toString()
                                                    activeChatFolder = TEMPORARY_FOLDER
                                                }
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMenuDialog = false }) { Text(stringResource(R.string.action_close)) }
            },
        )
    }

    // Save chat OR bookmark specific message to folder dialog
    if (showSaveDialog || bookmarkTargetMsgId != null) {
        val targetMsgId = bookmarkTargetMsgId
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                bookmarkTargetMsgId = null
            },
            title = { Text(if (targetMsgId != null) "Bookmark message to folder" else "Save chat to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pick an existing folder or create a new one:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        folders.forEach { folder ->
                            FilterChip(
                                selected = activeChatFolder.equals(folder, ignoreCase = true),
                                onClick = {
                                    if (targetMsgId != null) {
                                        val idx = messages.indexOfFirst { it.id == targetMsgId }
                                        if (idx >= 0) {
                                            messages[idx] = messages[idx].copy(isBookmarked = true, bookmarkFolder = folder)
                                        }
                                    }
                                    persistCurrentChat(folder, showToast = true)
                                    showSaveDialog = false
                                    bookmarkTargetMsgId = null
                                },
                                label = { Text(folder, fontSize = 12.sp) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = saveFolderDraft,
                        onValueChange = { saveFolderDraft = it },
                        label = { Text("New folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = saveFolderDraft.isNotBlank(),
                    onClick = {
                        val clean = saveFolderDraft.trim()
                        if (targetMsgId != null) {
                            val idx = messages.indexOfFirst { it.id == targetMsgId }
                            if (idx >= 0) {
                                messages[idx] = messages[idx].copy(isBookmarked = true, bookmarkFolder = clean)
                            }
                        }
                        persistCurrentChat(clean, showToast = true)
                        saveFolderDraft = ""
                        showSaveDialog = false
                        bookmarkTargetMsgId = null
                    },
                ) { Text("Create & Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    bookmarkTargetMsgId = null
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Pin specific message to folder dialog
    pinTargetMsgId?.let { targetId ->
        val targetMsg = messages.firstOrNull { it.id == targetId }
        AlertDialog(
            onDismissRequest = { pinTargetMsgId = null },
            title = { Text("Pin message to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        folders.forEach { folder ->
                            FilterChip(
                                selected = targetMsg?.pinFolder.equals(folder, ignoreCase = true),
                                onClick = {
                                    val idx = messages.indexOfFirst { it.id == targetId }
                                    if (idx >= 0) {
                                        messages[idx] = messages[idx].copy(isPinned = true, pinFolder = folder)
                                        persistCurrentChat(activeChatFolder)
                                    }
                                    pinTargetMsgId = null
                                    Toast.makeText(context, "Pinned to $folder", Toast.LENGTH_SHORT).show()
                                },
                                label = { Text(folder, fontSize = 12.sp) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = saveFolderDraft,
                        onValueChange = { saveFolderDraft = it },
                        label = { Text("New folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = saveFolderDraft.isNotBlank(),
                    onClick = {
                        val clean = saveFolderDraft.trim()
                        if (folders.none { it.equals(clean, ignoreCase = true) }) {
                            folders = folders + clean
                            store.saveFolders(folders)
                        }
                        val idx = messages.indexOfFirst { it.id == targetId }
                        if (idx >= 0) {
                            messages[idx] = messages[idx].copy(isPinned = true, pinFolder = clean)
                            persistCurrentChat(activeChatFolder)
                        }
                        saveFolderDraft = ""
                        pinTargetMsgId = null
                        Toast.makeText(context, "Pinned to $clean", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Create & Pin") }
            },
            dismissButton = {
                Row {
                    if (targetMsg?.isPinned == true) {
                        TextButton(onClick = {
                            val idx = messages.indexOfFirst { it.id == targetId }
                            if (idx >= 0) {
                                messages[idx] = messages[idx].copy(isPinned = false, pinFolder = null)
                                persistCurrentChat(activeChatFolder)
                            }
                            pinTargetMsgId = null
                            Toast.makeText(context, "Pin removed", Toast.LENGTH_SHORT).show()
                        }) { Text("Unpin") }
                    }
                    TextButton(onClick = { pinTargetMsgId = null }) { Text(stringResource(R.string.action_cancel)) }
                }
            },
        )
    }

    // Open Link chooser: In-App Browser OR External Browser (Chrome / default)
    pendingLinkUrl?.let { clickedUrl ->
        AlertDialog(
            onDismissRequest = { pendingLinkUrl = null },
            title = { Text("Open link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        clickedUrl,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Button(
                        onClick = {
                            browserController.openLinkInPersistentTab(clickedUrl)
                            pendingLinkUrl = null
                            showEmbeddedBrowser = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open in In-App Browser")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(clickedUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }.onFailure {
                                Toast.makeText(context, "No browser app found", Toast.LENGTH_SHORT).show()
                            }
                            pendingLinkUrl = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open in External Browser")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingLinkUrl = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showEmbeddedBrowser) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showEmbeddedBrowser = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize().statusBarsPadding(), color = bgColor) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("In-App Browser", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
                        TextButton(onClick = { showEmbeddedBrowser = false }) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        InAppBrowserTab(controller = browserController, showLocalhostButton = false)
                    }
                }
            }
        }
    }

    // OpenAI API Key dialog
    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("Connect OpenAI API Key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste your OpenAI API key (sk-…) to chat with ChatGPT, or switch the top selector to Antigravity to chat with your logged-in Google account.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("OpenAI API Key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching { uriHandler.openUri("https://chatgpt.com") }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open chatgpt.com")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = apiKeyDraft.isNotBlank(),
                    onClick = {
                        onSaveOpenAiApiKey(apiKeyDraft.trim())
                        showKeyDialog = false
                        Toast.makeText(context, "OpenAI API key saved", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .imePadding(),
    ) {
        // Minimal ChatGPT-style top bar cleanly below Android status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = surfaceColor,
                modifier = Modifier.size(40.dp).clickable { showMenuDialog = true },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Menu, contentDescription = "Chats & folders", modifier = Modifier.size(20.dp))
                }
            }

            Box {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = surfaceColor,
                    modifier = Modifier.clickable { showModelMenu = true },
                ) {
                    Text(
                        text = headerLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 155.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
                    STANDALONE_AGENT_OPTIONS.forEach { (kind, label) ->
                        val available = kind == AgentKind.CHATGPT || installedAgents.isEmpty() || kind in installedAgents
                        DropdownMenuItem(
                            enabled = available,
                            text = {
                                Text(label, fontWeight = if (kind == standaloneAgent) FontWeight.Bold else FontWeight.Normal)
                            },
                            trailingIcon = {
                                if (kind == standaloneAgent) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = chatGptBlue)
                            },
                            onClick = {
                                standaloneAgent = kind
                                store.saveAgent(kind)
                                showModelMenu = false
                            },
                        )
                    }
                    if (standaloneAgent == AgentKind.CHATGPT) {
                        HorizontalDivider()
                        STANDALONE_MODELS.forEach { model ->
                            DropdownMenuItem(
                                text = { Text(model, fontWeight = if (model == selectedModel) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    selectedModel = model
                                    store.selectedModel = model
                                    showModelMenu = false
                                },
                            )
                        }
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(if (isDark) "Switch to Light theme" else "Switch to Dark theme") },
                        leadingIcon = { Icon(if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode, null) },
                        onClick = {
                            showModelMenu = false
                            onToggleTheme()
                        },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = surfaceColor,
                    modifier = Modifier.size(40.dp).clickable {
                        showEmbeddedBrowser = true
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = "In-App Browser",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (!isInTemporaryFolder) chatGptBlue.copy(alpha = 0.16f) else surfaceColor,
                    modifier = Modifier.size(40.dp).clickable {
                        if (messages.isEmpty()) {
                            showMenuDialog = true
                        } else {
                            showSaveDialog = true
                        }
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (!isInTemporaryFolder) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save to folder",
                            tint = if (!isInTemporaryFolder) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = surfaceColor,
                    modifier = Modifier.size(40.dp).clickable { startNewChat() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "New temporary chat",
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Subtle folder pill indicating Temporary vs Saved folder
        if (messages.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "📁 $activeChatFolder",
                    fontSize = 11.sp,
                    color = if (isInTemporaryFolder) MaterialTheme.colorScheme.onSurfaceVariant else chatGptBlue,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { showMenuDialog = true },
                )
                if (isInTemporaryFolder) {
                    Text(
                        text = "Move to folder",
                        fontSize = 11.sp,
                        color = chatGptBlue,
                        modifier = Modifier.clickable { showSaveDialog = true },
                    )
                }
            }
        }

        // Message area / Empty state
        if (messages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "What's on your mind?",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val suggestions = listOf(
                        "📄" to "Understand job offer details",
                        "⌚" to "Analyze my workout",
                        "🧮" to "Practice basic math",
                        "💡" to "Explain something in Tamil",
                    )
                    suggestions.forEach { (emoji, suggestion) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { sendMessage(suggestion) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(emoji, fontSize = 18.sp)
                            Text(
                                suggestion,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (standaloneAgent == AgentKind.CHATGPT && getOpenAiApiKey().isBlank()) {
                        OutlinedButton(
                            onClick = {
                                apiKeyDraft = ""
                                showKeyDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Connect OpenAI API key to start")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start,
                    ) {
                        if (msg.fromUser) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = surfaceColor,
                                modifier = Modifier.widthIn(max = 300.dp),
                            ) {
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    val attachedFile = msg.audioPath?.let { File(it) }?.takeIf { it.isFile }
                                    val isAudio = attachedFile != null && attachedFile.extension.lowercase(Locale.US) in setOf("m4a", "mp3", "wav", "ogg", "aac", "flac")
                                    if (attachedFile != null && isAudio) {
                                        InlineAudioPlayer(
                                            playbackKey = "cgpt:${msg.id}",
                                            audioFile = attachedFile,
                                            displayName = msg.attachmentLabel ?: attachedFile.name,
                                            sizeLabel = "${(attachedFile.length() / 1024L).coerceAtLeast(1L)} KB",
                                        )
                                        if (msg.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                                    } else {
                                        msg.attachmentLabel?.let { lbl ->
                                            Text("📎 $lbl", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.height(2.dp))
                                        }
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(msg.text, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        } else {
                            val standaloneProject = remember {
                                Project(
                                    id = "standalone-chat",
                                    name = "ChatGPT",
                                    description = "",
                                    language = "General",
                                    slug = "standalone-chat",
                                )
                            }
                            Column(Modifier.fillMaxWidth().padding(end = 8.dp)) {
                                CompositionLocalProvider(
                                    LocalActiveProject provides standaloneProject,
                                    LocalImageGenerativeEditHandler provides { req ->
                                        val editInstruction = buildString {
                                            appendLine("Edit the attached image inside ONLY the white masked region of the mask image (keep all black areas unchanged).")
                                            if (req.prompt.isNotBlank()) {
                                                appendLine("Requested change: ${req.prompt}")
                                            }
                                            if (req.voiceAudioFile != null) {
                                                appendLine("Follow the spoken instruction in the attached voice note: /workspace/standalone-chat/attachments/${req.voiceAudioFile.name}")
                                            }
                                            if (req.referenceImageFile != null) {
                                                appendLine("Place/blend the attached reference image (or screenshot subject) naturally inside the white masked region, matching the original lighting, shadows, perspective, color tone, and background environment: /workspace/standalone-chat/attachments/${req.referenceImageFile.name}")
                                            }
                                            req.referenceImageUrl?.takeIf(String::isNotBlank)?.let { url ->
                                                appendLine("Reference image source URL: $url")
                                            }
                                            appendLine()
                                            appendLine("<attached_files>")
                                            appendLine("- ${req.sourceFile.name}: /workspace/standalone-chat/attachments/${req.sourceFile.name} (image/png)")
                                            appendLine("- ${req.maskFile.name}: /workspace/standalone-chat/attachments/${req.maskFile.name} (image/png)")
                                            req.voiceAudioFile?.let {
                                                appendLine("- ${it.name}: /workspace/standalone-chat/attachments/${it.name} (audio/mp4)")
                                            }
                                            req.referenceImageFile?.let {
                                                val refMime = if (it.name.endsWith(".png", true)) "image/png" else if (it.name.endsWith(".webp", true)) "image/webp" else "image/jpeg"
                                                appendLine("- ${it.name}: /workspace/standalone-chat/attachments/${it.name} ($refMime)")
                                            }
                                            appendLine("</attached_files>")
                                        }
                                        val userDisplay = buildString {
                                            append("✨ Edit selected area")
                                            if (req.prompt.isNotBlank()) append(": ${req.prompt}")
                                            if (req.voiceAudioFile != null) append(" (voice note attached)")
                                            if (req.referenceImageFile != null) append(" (with reference image)")
                                        }
                                        messages.add(
                                            StandaloneMessage(
                                                fromUser = true,
                                                text = userDisplay,
                                                attachmentLabel = req.referenceImageFile?.name ?: req.sourceFile.name,
                                                audioPath = req.voiceAudioFile?.absolutePath,
                                                timestampMillis = System.currentTimeMillis(),
                                            ),
                                        )
                                        persistCurrentChat()
                                        sendMessage(
                                            overrideText = editInstruction,
                                            appendUserBubble = false,
                                        )
                                    },
                                ) {
                                    MarkdownText(
                                        markdown = msg.text,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        onOpenUrl = { url -> pendingLinkUrl = url },
                                        project = standaloneProject,
                                    )
                                }
                            }
                        }

                        // Pinned / Bookmarked badges
                        if (msg.isPinned || msg.isBookmarked) {
                            Row(
                                modifier = Modifier.padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (msg.isPinned) {
                                    Text(
                                        "📌 ${msg.pinFolder ?: "Pinned"}",
                                        fontSize = 10.sp,
                                        color = chatGptBlue,
                                    )
                                }
                                if (msg.isBookmarked) {
                                    Text(
                                        "🔖 ${msg.bookmarkFolder ?: "Saved"}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        // Full Action Row matching Project Chat: Copy, Reload, Timing, Bookmark, Pin, Share, Delete
                        Row(
                            modifier = Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            Text(
                                text = formatChatTime(msg.timestampMillis),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(end = 4.dp),
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(msg.text))
                                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.ContentCopy, "Copy", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { reloadMessage(msg) },
                                enabled = !isSending,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.Refresh, "Reload", Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { timingTargetMsg = msg },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.Schedule, "Timing", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { bookmarkTargetMsgId = msg.id },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    if (msg.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    "Bookmark",
                                    Modifier.size(14.dp),
                                    tint = if (msg.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { pinTargetMsgId = msg.id },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    if (msg.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                    "Pin",
                                    Modifier.size(14.dp),
                                    tint = if (msg.isPinned) chatGptBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { shareMessageText(msg) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.Share, "Share", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    messages.removeAll { it.id == msg.id }
                                    if (messages.isEmpty()) {
                                        savedChats = savedChats.filterNot { it.id == activeChatId }
                                        store.saveChats(savedChats)
                                    } else {
                                        persistCurrentChat(activeChatFolder)
                                    }
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.Delete, "Delete", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (isSending) {
                    item(key = "cgpt-thinking") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = chatGptBlue)
                            Text(
                                liveStatus ?: "யோசிக்கிறேன்…",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                errorMessage?.let { err ->
                    item(key = "cgpt-error") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                err,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        pendingAttachmentLabel?.let { label ->
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = surfaceColor) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("📎 $label", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = {
                            pendingAttachmentLabel = null
                            pendingAttachmentMime = null
                            pendingAudioFile = null
                        }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Default.Close, null, Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Bottom pill composer matching Screenshot_20261226_143355.jpg
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = surfaceColor,
                modifier = Modifier.weight(1f),
            ) {
                if (isRecordingVoice) {
                    VoiceRecordingBar(
                        elapsedSeconds = recordingSeconds,
                        onCancel = {
                            voiceRecorder.cancel()
                            isRecordingVoice = false
                        },
                        onStopAndAttach = onRecordToggle,
                    )
                } else Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Attach image", modifier = Modifier.size(22.dp))
                    }
                    Box(
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (promptDraft.isEmpty()) {
                            Text(
                                "Ask $activeAgentLabel",
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = promptDraft,
                            onValueChange = { promptDraft = it },
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(chatGptBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    var micMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { micMenuOpen = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice options", modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(expanded = micMenuOpen, onDismissRequest = { micMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.voice_record)) },
                                leadingIcon = { Icon(Icons.Default.Mic, null) },
                                onClick = { micMenuOpen = false; onRecordToggle() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.voice_dictate)) },
                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = {
                                    micMenuOpen = false
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Tamil or English…")
                                    }
                                    runCatching { speechLauncher.launch(intent) }
                                        .onFailure { Toast.makeText(context, "Speech recognition unavailable", Toast.LENGTH_SHORT).show() }
                                },
                            )
                        }
                    }
                }
            }
            val canSend = promptDraft.isNotBlank() || pendingAttachmentLabel != null
            Surface(
                shape = CircleShape,
                color = chatGptBlue,
                modifier = Modifier
                    .size(46.dp)
                    .clickable {
                        if (isSending) {
                            onStopAgent()
                            isSending = false
                            liveStatus = null
                        } else if (canSend) {
                            sendMessage()
                        } else {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Tamil or English…")
                            }
                            runCatching { speechLauncher.launch(intent) }
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isSending) Icons.Default.Stop else Icons.Default.ArrowUpward,
                        contentDescription = if (isSending) "Stop" else "Send",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
