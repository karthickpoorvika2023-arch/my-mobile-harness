package com.jarves.mh.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ChatBubbleOutline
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
import androidx.compose.runtime.LaunchedEffect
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
import com.jarves.mh.ui.theme.AppThemeMode
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val CGPT_PREFS = "standalone_chatgpt_chats"
private const val CGPT_KEY_FOLDERS = "folders_json"
private const val CGPT_KEY_CHATS = "saved_chats_json"
private const val CGPT_KEY_MODEL = "selected_model"

private val STANDALONE_MODELS = listOf(
    "gpt-4o-mini",
    "gpt-4.1-mini",
    "gpt-4.1",
    "gpt-4o",
    "o4-mini",
    "o3-mini",
)

private data class StandaloneMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val attachmentLabel: String? = null,
    val imageDataUrl: String? = null,
)

private data class SavedStandaloneChat(
    val id: String,
    val title: String,
    val folder: String,
    val updatedAt: Long,
    val messages: List<StandaloneMessage>,
)

private class StandaloneChatStore(context: Context) {
    private val prefs = context.getSharedPreferences(CGPT_PREFS, Context.MODE_PRIVATE)

    var selectedModel: String
        get() = prefs.getString(CGPT_KEY_MODEL, STANDALONE_MODELS.first()) ?: STANDALONE_MODELS.first()
        set(value) = prefs.edit().putString(CGPT_KEY_MODEL, value).apply()

    fun loadFolders(): List<String> {
        val raw = prefs.getString(CGPT_KEY_FOLDERS, null) ?: return listOf("General")
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotBlank) }.distinctBy { it.lowercase() }
            if (list.isEmpty()) listOf("General") else list
        }.getOrDefault(listOf("General"))
    }

    fun saveFolders(folders: List<String>) {
        val arr = JSONArray()
        folders.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }.forEach(arr::put)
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
                    )
                }
                SavedStandaloneChat(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = obj.optString("title").ifBlank { "Chat" },
                    folder = obj.optString("folder").ifBlank { "General" },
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
                        .put("attachmentLabel", m.attachmentLabel.orEmpty()),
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

private fun encodeImageToDataUrl(context: Context, uri: Uri): Pair<String, String>? = runCatching {
    val label = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "image.jpg" } ?: "image.jpg"
    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
    val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@runCatching null
    val maxDim = 1024
    val scale = if (maxOf(bitmap.width, bitmap.height) > maxDim) {
        maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
    } else {
        1f
    }
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    label to "data:image/jpeg;base64,$b64"
}.getOrNull()

private suspend fun callOpenAiChat(
    apiKey: String,
    model: String,
    history: List<StandaloneMessage>,
): String = withContext(Dispatchers.IO) {
    val messagesArr = JSONArray().apply {
        put(
            JSONObject()
                .put("role", "system")
                .put("content", "You are ChatGPT, a helpful, conversational AI assistant. Answer clearly in the user's language (Tamil or English)."),
        )
        history.takeLast(24).forEach { msg ->
            val role = if (msg.fromUser) "user" else "assistant"
            if (msg.fromUser && !msg.imageDataUrl.isNullOrBlank()) {
                val contentArr = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", msg.text.ifBlank { "Describe this image." }))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put("image_url", JSONObject().put("url", msg.imageDataUrl)),
                    )
                put(JSONObject().put("role", role).put("content", contentArr))
            } else {
                put(JSONObject().put("role", role).put("content", msg.text))
            }
        }
    }
    val body = JSONObject()
        .put("model", model)
        .put("messages", messagesArr)
    if (!model.startsWith("o3") && !model.startsWith("o4")) {
        body.put("temperature", 0.7)
    }
    val conn = (URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20_000
        readTimeout = 90_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Authorization", "Bearer $apiKey")
    }
    try {
        conn.outputStream.bufferedWriter().use { it.write(body.toString()) }
        val status = conn.responseCode
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            val apiMsg = runCatching { JSONObject(text).optJSONObject("error")?.optString("message").orEmpty() }.getOrDefault("")
            throw IllegalStateException(apiMsg.ifBlank { "OpenAI API error (HTTP $status)" })
        }
        val json = JSONObject(text)
        json.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Empty response from OpenAI")
    } finally {
        conn.disconnect()
    }
}

@Composable
internal fun ChatGptScreen(
    themeMode: AppThemeMode,
    getOpenAiApiKey: () -> String,
    onSaveOpenAiApiKey: (String) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { StandaloneChatStore(context) }

    var folders by remember { mutableStateOf(store.loadFolders()) }
    var savedChats by remember { mutableStateOf(store.loadChats()) }
    var selectedModel by remember { mutableStateOf(store.selectedModel) }
    var activeSavedChatId by remember { mutableStateOf<String?>(null) }
    var activeSavedFolder by remember { mutableStateOf<String?>(null) }
    var temporaryMode by remember { mutableStateOf(false) }

    val messages = remember { mutableStateListOf<StandaloneMessage>() }
    var promptDraft by remember { mutableStateOf("") }
    var pendingImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var sendJob by remember { mutableStateOf<Job?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showMenuDialog by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var apiKeyDraft by remember { mutableStateOf(getOpenAiApiKey()) }
    var saveFolderDraft by remember { mutableStateOf("") }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var newFolderDraft by remember { mutableStateOf("") }
    var showCreateFolderRow by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { encodeImageToDataUrl(context, uri) }
                if (encoded != null) {
                    pendingImage = encoded
                } else {
                    Toast.makeText(context, "Could not attach image", Toast.LENGTH_SHORT).show()
                }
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

    fun startNewChat() {
        sendJob?.cancel()
        isSending = false
        errorMessage = null
        messages.clear()
        pendingImage = null
        promptDraft = ""
        activeSavedChatId = null
        activeSavedFolder = null
    }

    fun saveCurrentChatToFolder(folderName: String) {
        if (messages.isEmpty()) {
            Toast.makeText(context, "Nothing to save yet", Toast.LENGTH_SHORT).show()
            return
        }
        val cleanFolder = folderName.trim().ifBlank { "General" }
        if (folders.none { it.equals(cleanFolder, ignoreCase = true) }) {
            folders = (folders + cleanFolder).distinctBy { it.lowercase() }
            store.saveFolders(folders)
        }
        val chatId = activeSavedChatId ?: UUID.randomUUID().toString()
        val firstUser = messages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val title = firstUser.replace(Regex("\\s+"), " ").take(42).ifBlank { "Saved chat" }
        val entry = SavedStandaloneChat(
            id = chatId,
            title = title,
            folder = cleanFolder,
            updatedAt = System.currentTimeMillis(),
            messages = messages.toList(),
        )
        savedChats = (listOf(entry) + savedChats.filterNot { it.id == chatId }).sortedByDescending { it.updatedAt }
        store.saveChats(savedChats)
        activeSavedChatId = chatId
        activeSavedFolder = cleanFolder
        temporaryMode = false
        Toast.makeText(context, "Saved to $cleanFolder", Toast.LENGTH_SHORT).show()
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: promptDraft).trim()
        val img = pendingImage
        if (text.isBlank() && img == null) return
        val key = getOpenAiApiKey().trim()
        if (key.isBlank()) {
            apiKeyDraft = ""
            showKeyDialog = true
            return
        }
        errorMessage = null
        val userMsg = StandaloneMessage(
            fromUser = true,
            text = text,
            attachmentLabel = img?.first,
            imageDataUrl = img?.second,
        )
        messages.add(userMsg)
        promptDraft = ""
        pendingImage = null
        isSending = true
        val historySnapshot = messages.toList()
        sendJob = scope.launch {
            try {
                val reply = callOpenAiChat(key, selectedModel, historySnapshot)
                messages.add(StandaloneMessage(fromUser = false, text = reply))
                // Only update storage if the user ALREADY explicitly saved this chat and is NOT in temporary mode
                val existingId = activeSavedChatId
                val existingFolder = activeSavedFolder
                if (!temporaryMode && existingId != null && existingFolder != null) {
                    saveCurrentChatToFolder(existingFolder)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                errorMessage = err.localizedMessage ?: "Request failed"
            } finally {
                isSending = false
            }
        }
    }

    val isDark = themeMode == AppThemeMode.DARK ||
        (themeMode == AppThemeMode.SYSTEM && androidx.compose.foundation.isSystemInDarkTheme())
    val bgColor = if (isDark) Color(0xFF0E0E10) else Color(0xFFFFFFFF)
    val surfaceColor = if (isDark) Color(0xFF1C1C1F) else Color(0xFFF3F4F6)
    val chatGptBlue = Color(0xFF2563EB)

    // Saved Chats & Folders drawer dialog
    if (showMenuDialog) {
        AlertDialog(
            onDismissRequest = { showMenuDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("ChatGPT", fontWeight = FontWeight.Bold)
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
                        OutlinedButton(onClick = { showKeyDialog = true }) {
                            Text("API Key", maxLines = 1)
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
                            "No saved chats yet. Tap the bookmark icon inside a chat to save it to a folder.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(visibleChats, key = { it.id }) { saved ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (saved.id == activeSavedChatId) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        messages.clear()
                                        messages.addAll(saved.messages)
                                        activeSavedChatId = saved.id
                                        activeSavedFolder = saved.folder
                                        temporaryMode = false
                                        showMenuDialog = false
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(saved.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(saved.folder, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(
                                            onClick = {
                                                savedChats = savedChats.filterNot { it.id == saved.id }
                                                store.saveChats(savedChats)
                                                if (activeSavedChatId == saved.id) {
                                                    activeSavedChatId = null
                                                    activeSavedFolder = null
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

    // Save current chat to folder dialog (explicit user choice)
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save chat to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pick an existing folder or create a new one:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        folders.forEach { folder ->
                            FilterChip(
                                selected = activeSavedFolder.equals(folder, ignoreCase = true),
                                onClick = {
                                    saveCurrentChatToFolder(folder)
                                    showSaveDialog = false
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
                        saveCurrentChatToFolder(saveFolderDraft)
                        saveFolderDraft = ""
                        showSaveDialog = false
                    },
                ) { Text("Create & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // OpenAI API Key dialog
    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("Connect OpenAI API Key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste your OpenAI API key (sk-…) to chat right here, or open chatgpt.com in your browser.",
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
            .imePadding(),
    ) {
        // Minimal ChatGPT-style top bar matching Screenshot_20261226_143355.jpg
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
                        text = if (temporaryMode) "$selectedModel · Temp" else selectedModel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (temporaryMode) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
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
                if (messages.isNotEmpty() && !temporaryMode) {
                    Surface(
                        shape = CircleShape,
                        color = surfaceColor,
                        modifier = Modifier.size(40.dp).clickable { showSaveDialog = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (activeSavedChatId != null) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save to folder",
                                tint = if (activeSavedChatId != null) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (temporaryMode) chatGptBlue.copy(alpha = 0.16f) else surfaceColor,
                    border = if (temporaryMode) BorderStroke(1.dp, chatGptBlue) else null,
                    modifier = Modifier.size(40.dp).clickable {
                        temporaryMode = !temporaryMode
                        if (temporaryMode) {
                            activeSavedChatId = null
                            activeSavedFolder = null
                        }
                        Toast.makeText(
                            context,
                            if (temporaryMode) "Temporary chat ON (not saved)" else "Temporary chat OFF",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Temporary chat",
                            tint = if (temporaryMode) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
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
                    if (getOpenAiApiKey().isBlank()) {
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                    msg.attachmentLabel?.let { lbl ->
                                        Text("📎 $lbl", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(msg.text, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxWidth().padding(end = 12.dp)) {
                                MarkdownText(
                                    markdown = msg.text,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(msg.text))
                                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy",
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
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
                            Text("Thinking…", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

        // Pending image badge
        pendingImage?.let { (label, _) ->
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = surfaceColor) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🖼️ $label", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { pendingImage = null }, modifier = Modifier.size(20.dp)) {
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
                Row(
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
                                "Ask ChatGPT",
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
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Tamil or English…")
                            }
                            runCatching { speechLauncher.launch(intent) }
                                .onFailure { Toast.makeText(context, "Speech recognition unavailable", Toast.LENGTH_SHORT).show() }
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Dictate", modifier = Modifier.size(20.dp))
                    }
                }
            }
            val canSend = promptDraft.isNotBlank() || pendingImage != null
            Surface(
                shape = CircleShape,
                color = chatGptBlue,
                modifier = Modifier
                    .size(46.dp)
                    .clickable {
                        if (isSending) {
                            sendJob?.cancel()
                            isSending = false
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
