package com.jarves.mh.ui

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.jarves.mh.MainActivity
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.MarkChatRead
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jarves.mh.model.Project
import com.jarves.mh.runtime.CanvaDesignPreview
import com.jarves.mh.runtime.CanvaMcpThumbnailFetcher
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val CGPT_PREFS = "standalone_chatgpt_chats"
private const val CGPT_KEY_FOLDERS = "folders_json"
private const val CGPT_KEY_CHATS = "saved_chats_json"
private const val CGPT_KEY_MODEL = "selected_model"
private const val CGPT_KEY_AGENT = "selected_agent"
private const val CGPT_KEY_ACTIVE_CHAT_ID = "active_chat_id"
private const val TEMPORARY_FOLDER = "Temporary"
private const val GALLERY_FOLDER = "Gallery"

private fun cleanFolderDisplayName(raw: String): String =
    raw.trim().replace('\\', '/').substringAfterLast('/').trim().ifBlank { TEMPORARY_FOLDER }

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
    AgentKind.FREE_LLM to "FreeLLM",
    AgentKind.CLAUDE_CODE to "Claude",
    AgentKind.DEEPSEEK_HARNESS to "DeepSeek",
)

private data class StandaloneAttachmentRef(
    val label: String,
    val path: String,
    val mime: String = "application/octet-stream",
)

private data class StandaloneAttachment(
    val id: String = UUID.randomUUID().toString(),
    val file: File,
    val label: String,
    val mime: String,
)

private data class StandaloneMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val attachmentLabel: String? = null,
    val audioPath: String? = null,
    val attachments: List<StandaloneAttachmentRef> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val durationMillis: Long? = null,
    val isPinned: Boolean = false,
    val pinFolder: String? = null,
    val isBookmarked: Boolean = false,
    val bookmarkFolder: String? = null,
    val hiddenPrompt: String? = null,
    val hiddenPromptTa: String? = null,
    val reaction: String? = null, // "like" | "dislike" | null
)

private fun StandaloneMessage.resolvedAttachments(): List<StandaloneAttachmentRef> {
    if (attachments.isNotEmpty()) return attachments
    val p = audioPath?.takeIf(String::isNotBlank) ?: return emptyList()
    val lbl = attachmentLabel?.takeIf(String::isNotBlank) ?: File(p).name
    return listOf(StandaloneAttachmentRef(label = lbl, path = p))
}

private data class SavedStandaloneChat(
    val id: String,
    val title: String,
    val folder: String,
    val updatedAt: Long,
    val messages: List<StandaloneMessage>,
    val isCustomTitle: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isLocked: Boolean = false,
)

private fun formatChatTime(millis: Long): String =
    SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(millis))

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

    fun loadFolderLocation(folder: String): String? =
        prefs.getString("folder_loc_${cleanFolderDisplayName(folder).lowercase(Locale.ROOT)}", null)?.takeIf(String::isNotBlank)

    fun saveFolderLocation(folder: String, uriString: String?) {
        val key = "folder_loc_${cleanFolderDisplayName(folder).lowercase(Locale.ROOT)}"
        if (uriString.isNullOrBlank()) prefs.edit().remove(key).apply()
        else prefs.edit().putString(key, uriString).apply()
    }

    private fun hashLegacyPassword(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("mh_cgpt_lock_v1:$raw".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun hashChatPassword(chatId: String, raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("mh_cgpt_lock_v2:$chatId:$raw".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun hashPasswordFingerprint(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("mh_cgpt_lock_fp_v1:$raw".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun setLockPassword(chatId: String, password: String) {
        prefs.edit()
            .putString("chat_lock_pw_hash_$chatId", hashChatPassword(chatId, password))
            .putString("chat_lock_pw_fp_$chatId", hashPasswordFingerprint(password))
            .apply()
    }

    fun removeLockPassword(chatId: String) {
        prefs.edit()
            .remove("chat_lock_pw_hash_$chatId")
            .remove("chat_lock_pw_fp_$chatId")
            .remove("chat_lock_recovery_phone_$chatId")
            .apply()
    }

    fun isPasswordUsedByOtherChat(
        excludeChatId: String?,
        password: String,
        lockedChatIds: List<String>,
    ): Boolean {
        if (password.isEmpty()) return false
        val candidateFp = hashPasswordFingerprint(password)
        return lockedChatIds.any { otherId ->
            if (otherId == excludeChatId) return@any false
            val storedFp = prefs.getString("chat_lock_pw_fp_$otherId", null)?.takeIf { it.isNotBlank() }
            if (storedFp != null) {
                storedFp == candidateFp
            } else {
                // Backward compatibility for chats locked before fingerprint uniqueness tracking
                verifyLockPassword(otherId, password)
            }
        }
    }

    fun verifyLockPassword(chatId: String, password: String): Boolean {
        val perChat = prefs.getString("chat_lock_pw_hash_$chatId", null)?.takeIf { it.isNotBlank() }
        if (perChat != null) return hashChatPassword(chatId, password) == perChat
        // Backward compatibility for chats locked before per-chat passwords
        val legacy = prefs.getString("chat_lock_pw_hash", null)?.takeIf { it.isNotBlank() } ?: return false
        return hashLegacyPassword(password) == legacy
    }

    fun loadActiveChatId(): String? =
        prefs.getString(CGPT_KEY_ACTIVE_CHAT_ID, null)?.takeIf { it.isNotBlank() }

    fun saveActiveChatId(id: String?) {
        if (id.isNullOrBlank()) {
            prefs.edit().remove(CGPT_KEY_ACTIVE_CHAT_ID).apply()
        } else {
            prefs.edit().putString(CGPT_KEY_ACTIVE_CHAT_ID, id).apply()
        }
    }

    fun loadFolders(): List<String> {
        val defaults = listOf(TEMPORARY_FOLDER, "General", GALLERY_FOLDER)
        val raw = prefs.getString(CGPT_KEY_FOLDERS, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf(String::isNotBlank) }
            val withTemp = listOf(TEMPORARY_FOLDER) + list.filterNot { it.equals(TEMPORARY_FOLDER, ignoreCase = true) }
            val withDefaults = withTemp + listOf("General", GALLERY_FOLDER).filter { def ->
                withTemp.none { it.equals(def, ignoreCase = true) }
            }
            withDefaults.distinctBy { it.lowercase() }
        }.getOrDefault(defaults)
    }

    fun saveFolders(folders: List<String>) {
        val arr = JSONArray()
        (listOf(TEMPORARY_FOLDER) + folders).map { cleanFolderDisplayName(it) }.filter(String::isNotBlank).distinctBy { it.lowercase() }.forEach(arr::put)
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
                    val attArr = m.optJSONArray("attachments")
                    val parsedAtts = if (attArr != null) {
                        (0 until attArr.length()).mapNotNull { k ->
                            val ao = attArr.optJSONObject(k) ?: return@mapNotNull null
                            val path = ao.optString("path").trim()
                            if (path.isEmpty()) return@mapNotNull null
                            StandaloneAttachmentRef(
                                label = ao.optString("label").ifBlank { File(path).name },
                                path = path,
                                mime = ao.optString("mime").ifBlank { "application/octet-stream" },
                            )
                        }
                    } else {
                        emptyList()
                    }
                    StandaloneMessage(
                        id = m.optString("id").ifBlank { UUID.randomUUID().toString() },
                        fromUser = m.optBoolean("fromUser"),
                        text = m.optString("text"),
                        attachmentLabel = m.optString("attachmentLabel").takeIf(String::isNotBlank),
                        audioPath = m.optString("audioPath").takeIf(String::isNotBlank),
                        attachments = parsedAtts,
                        timestampMillis = m.optLong("timestampMillis", System.currentTimeMillis()),
                        durationMillis = m.optLong("durationMillis", -1L).takeIf { it >= 0L },
                        isPinned = m.optBoolean("isPinned", false),
                        pinFolder = m.optString("pinFolder").takeIf(String::isNotBlank),
                        isBookmarked = m.optBoolean("isBookmarked", false),
                        bookmarkFolder = m.optString("bookmarkFolder").takeIf(String::isNotBlank),
                        hiddenPrompt = m.optString("hiddenPrompt").takeIf(String::isNotBlank),
                        hiddenPromptTa = m.optString("hiddenPromptTa").takeIf(String::isNotBlank),
                        reaction = m.optString("reaction").takeIf(String::isNotBlank),
                    )
                }
                SavedStandaloneChat(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = obj.optString("title").ifBlank { "Chat" },
                    folder = cleanFolderDisplayName(obj.optString("folder").ifBlank { TEMPORARY_FOLDER }),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    messages = msgs,
                    isCustomTitle = obj.optBoolean("isCustomTitle", false),
                    isPinned = obj.optBoolean("isPinned", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isLocked = obj.optBoolean("isLocked", false),
                )
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun saveChats(chats: List<SavedStandaloneChat>) {
        val arr = JSONArray()
        chats.forEach { chat ->
            val msgArr = JSONArray()
            chat.messages.forEach { m ->
                val attArr = JSONArray()
                m.attachments.forEach { ref ->
                    attArr.put(
                        JSONObject()
                            .put("label", ref.label)
                            .put("path", ref.path)
                            .put("mime", ref.mime),
                    )
                }
                msgArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("fromUser", m.fromUser)
                        .put("text", m.text)
                        .put("attachmentLabel", m.attachmentLabel.orEmpty())
                        .put("audioPath", m.audioPath.orEmpty())
                        .put("attachments", attArr)
                        .put("timestampMillis", m.timestampMillis)
                        .put("durationMillis", m.durationMillis ?: -1L)
                        .put("isPinned", m.isPinned)
                        .put("pinFolder", m.pinFolder.orEmpty())
                        .put("isBookmarked", m.isBookmarked)
                        .put("bookmarkFolder", m.bookmarkFolder.orEmpty())
                        .put("hiddenPrompt", m.hiddenPrompt.orEmpty())
                        .put("hiddenPromptTa", m.hiddenPromptTa.orEmpty())
                        .put("reaction", m.reaction.orEmpty()),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", chat.id)
                    .put("title", chat.title)
                    .put("folder", chat.folder)
                    .put("updatedAt", chat.updatedAt)
                    .put("isCustomTitle", chat.isCustomTitle)
                    .put("isPinned", chat.isPinned)
                    .put("isArchived", chat.isArchived)
                    .put("isLocked", chat.isLocked)
                    .put("messages", msgArr),
            )
        }
        prefs.edit().putString(CGPT_KEY_CHATS, arr.toString()).apply()
    }
}

private data class LockPasswordChecks(
    val hasMinLength: Boolean,
    val hasLetter: Boolean,
    val hasDigit: Boolean,
    val hasSymbol: Boolean,
) {
    val isValid: Boolean get() = hasMinLength && hasLetter && hasDigit && hasSymbol
}

private fun evaluateLockPassword(pw: String): LockPasswordChecks = LockPasswordChecks(
    hasMinLength = pw.length >= 6,
    hasLetter = pw.any { it.isLetter() },
    hasDigit = pw.any { it.isDigit() },
    hasSymbol = pw.any { !it.isLetterOrDigit() && !it.isWhitespace() },
)

@Composable
private fun LockPasswordChecklist(password: String) {
    val c = evaluateLockPassword(password)
    val okColor = Color(0xFF2E7D32)
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(
            c.hasMinLength to "Minimum 6 characters",
            c.hasLetter to "At least 1 letter (A–Z / a–z)",
            c.hasDigit to "At least 1 number (0–9)",
            c.hasSymbol to "At least 1 symbol (!@#$…)",
        ).forEach { (passed, label) ->
            Text(
                text = if (passed) "✓ $label" else "• $label",
                fontSize = 11.sp,
                color = if (passed) okColor else mutedColor,
                fontWeight = if (passed) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun PasswordOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                )
            }
        },
        modifier = modifier,
    )
}

private fun buildChatShortcutIcon(context: Context): IconCompat {
    val size = 192
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(8f, 8f, size - 8f, size - 8f), 42f, 42f, bgPaint)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 10f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val bubble = RectF(50f, 52f, 142f, 128f)
    canvas.drawArc(bubble, 150f, 320f, false, strokePaint)
    val tail = Path().apply {
        moveTo(64f, 118f)
        lineTo(54f, 142f)
        lineTo(84f, 128f)
    }
    canvas.drawPath(tail, strokePaint)
    return IconCompat.createWithBitmap(bmp)
}

private fun pinChatToHomeScreen(context: Context, chatId: String, title: String) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
        Toast.makeText(context, "Home screen shortcuts are not supported by this launcher", Toast.LENGTH_SHORT).show()
        return
    }
    val label = title.trim().ifBlank { "Chat" }
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_STANDALONE_CHAT
        putExtra(MainActivity.EXTRA_STANDALONE_CHAT_ID, chatId)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val shortcut = ShortcutInfoCompat.Builder(context, "cgpt_chat_$chatId")
        .setShortLabel(label.take(25))
        .setLongLabel(label.take(60))
        .setIcon(buildChatShortcutIcon(context))
        .setIntent(launchIntent)
        .build()
    val requested = runCatching {
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }.getOrDefault(false)
    if (!requested) {
        Toast.makeText(context, "Unable to request home screen shortcut", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Process-scoped background runner for ChatGPT tab generations.
 * Keeps streaming tokens, status updates, and final disk persistence alive even when
 * the user switches to Projects, Drive, Agent, or Settings tabs or browses another chat.
 */
private object StandaloneChatBgRunner {
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var runningChatId by mutableStateOf<String?>(null)
    var liveStatus by mutableStateOf<String?>(null)
    var isImageGenActive by mutableStateOf(false)
    var errorChatId by mutableStateOf<String?>(null)
    var errorMessage by mutableStateOf<String?>(null)
    var revision by mutableStateOf(0)

    var startedAtMillis by mutableStateOf(0L)
        private set
    private var assistantMsgId: String? = null
    private var targetFolder: String = TEMPORARY_FOLDER
    private var isTemporary: Boolean = false
    private var lastPersistAt: Long = 0L
    private var snapshotMessages: MutableList<StandaloneMessage> = mutableListOf()

    var lastCompletedChatId: String? = null
        private set
    var lastCompletedMessages: List<StandaloneMessage> = emptyList()
        private set

    fun activeMessagesFor(chatId: String): List<StandaloneMessage>? = when {
        runningChatId == chatId && snapshotMessages.isNotEmpty() -> snapshotMessages.toList()
        lastCompletedChatId == chatId && lastCompletedMessages.isNotEmpty() -> lastCompletedMessages
        else -> null
    }

    fun errorFor(chatId: String): String? = if (errorChatId == chatId) errorMessage else null

    fun consumeCompletedIfNonTemp(chatId: String) {
        if (lastCompletedChatId == chatId && runningChatId != chatId && !isTemporary) {
            lastCompletedChatId = null
            lastCompletedMessages = emptyList()
        }
    }

    fun clearError(chatId: String) {
        if (errorChatId == chatId) {
            errorChatId = null
            errorMessage = null
        }
    }

    fun removeMessage(chatId: String, messageId: String) {
        if (runningChatId == chatId) {
            snapshotMessages.removeAll { it.id == messageId }
        }
        if (lastCompletedChatId == chatId) {
            lastCompletedMessages = lastCompletedMessages.filterNot { it.id == messageId }
        }
    }

    fun replaceMessageText(chatId: String, messageId: String, newText: String) {
        if (runningChatId == chatId) {
            val idx = snapshotMessages.indexOfFirst { it.id == messageId }
            if (idx >= 0) snapshotMessages[idx] = snapshotMessages[idx].copy(text = newText)
        }
        if (lastCompletedChatId == chatId) {
            lastCompletedMessages = lastCompletedMessages.map {
                if (it.id == messageId) it.copy(text = newText) else it
            }
        }
    }

    fun updateReaction(chatId: String, messageId: String, reaction: String?) {
        if (runningChatId == chatId) {
            val idx = snapshotMessages.indexOfFirst { it.id == messageId }
            if (idx >= 0) snapshotMessages[idx] = snapshotMessages[idx].copy(reaction = reaction)
        }
        if (lastCompletedChatId == chatId) {
            lastCompletedMessages = lastCompletedMessages.map {
                if (it.id == messageId) it.copy(reaction = reaction) else it
            }
        }
    }

    fun updateHiddenPrompt(chatId: String, messageId: String, newEn: String, newTa: String) {
        if (runningChatId == chatId) {
            val idx = snapshotMessages.indexOfFirst { it.id == messageId }
            if (idx >= 0) {
                snapshotMessages[idx] = snapshotMessages[idx].copy(
                    hiddenPrompt = newEn.takeIf(String::isNotBlank),
                    hiddenPromptTa = newTa.takeIf(String::isNotBlank),
                )
            }
        }
        if (lastCompletedChatId == chatId) {
            lastCompletedMessages = lastCompletedMessages.map {
                if (it.id == messageId) {
                    it.copy(
                        hiddenPrompt = newEn.takeIf(String::isNotBlank),
                        hiddenPromptTa = newTa.takeIf(String::isNotBlank),
                    )
                } else it
            }
        }
    }

    fun begin(
        appContext: Context,
        chatId: String,
        folder: String,
        temporary: Boolean,
        messagesSnapshot: List<StandaloneMessage>,
        assistantMessageId: String,
        startMillis: Long,
        imageGenLikely: Boolean = false,
    ) {
        runningChatId = chatId
        liveStatus = if (imageGenLikely) "Creating image" else "யோசிக்கிறேன்…"
        isImageGenActive = imageGenLikely
        errorChatId = null
        errorMessage = null
        assistantMsgId = assistantMessageId
        startedAtMillis = startMillis
        targetFolder = cleanFolderDisplayName(folder)
        isTemporary = temporary
        lastPersistAt = 0L
        snapshotMessages = messagesSnapshot.toMutableList()
        if (lastCompletedChatId == chatId) {
            lastCompletedChatId = null
            lastCompletedMessages = emptyList()
        }
        if (!temporary) {
            persistSnapshot(appContext, chatId, force = true)
        }
        revision++
    }

    fun handleEvent(
        appContext: Context,
        expectedChatId: String,
        expectedAssistantMsgId: String,
        delta: String?,
        status: String?,
        error: String?,
        done: Boolean,
    ) {
        mainScope.launch {
            if (runningChatId != expectedChatId || assistantMsgId != expectedAssistantMsgId) {
                return@launch
            }
            if (status != null) {
                liveStatus = status
                if (isImageGenToolStatus(status)) {
                    isImageGenActive = true
                }
            }
            if (!delta.isNullOrEmpty()) {
                val idx = snapshotMessages.indexOfFirst { it.id == expectedAssistantMsgId }
                if (idx >= 0) {
                    val existing = snapshotMessages[idx]
                    snapshotMessages[idx] = existing.copy(text = existing.text + delta)
                } else {
                    snapshotMessages.add(
                        StandaloneMessage(
                            id = expectedAssistantMsgId,
                            fromUser = false,
                            text = delta,
                            timestampMillis = System.currentTimeMillis(),
                        ),
                    )
                }
                if (!isTemporary) {
                    persistSnapshot(appContext, expectedChatId, force = false)
                }
            }
            if (!error.isNullOrBlank()) {
                errorChatId = expectedChatId
                errorMessage = error
            }
            if (done) {
                val elapsed = (System.currentTimeMillis() - startedAtMillis).coerceAtLeast(100L)
                val idx = snapshotMessages.indexOfFirst { it.id == expectedAssistantMsgId }
                if (idx >= 0) {
                    snapshotMessages[idx] = snapshotMessages[idx].copy(durationMillis = elapsed)
                }
                val finalList = snapshotMessages.toList()
                lastCompletedChatId = expectedChatId
                lastCompletedMessages = finalList
                if (!isTemporary) {
                    persistSnapshot(appContext, expectedChatId, force = true)
                }
                runningChatId = null
                liveStatus = null
                isImageGenActive = false
                assistantMsgId = null
            }
            revision++
        }
    }

    fun stopCurrent(appContext: Context) {
        val cid = runningChatId ?: return
        val finalList = snapshotMessages.toList()
        if (finalList.isNotEmpty()) {
            lastCompletedChatId = cid
            lastCompletedMessages = finalList
            if (!isTemporary) {
                persistSnapshot(appContext, cid, force = true)
            }
        }
        runningChatId = null
        liveStatus = null
        isImageGenActive = false
        assistantMsgId = null
        revision++
    }

    private fun persistSnapshot(appContext: Context, chatId: String, force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPersistAt < 1500L) return
        if (snapshotMessages.isEmpty()) return
        lastPersistAt = now
        val store = StandaloneChatStore(appContext)
        val cleanFolder = cleanFolderDisplayName(targetFolder)
        val folders = store.loadFolders()
        if (folders.none { it.equals(cleanFolder, ignoreCase = true) }) {
            store.saveFolders((folders + cleanFolder).distinctBy { it.lowercase() })
        }
        val allChats = store.loadChats()
        val existing = allChats.firstOrNull { it.id == chatId }
        val firstUser = snapshotMessages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val autoTitle = firstUser.replace(Regex("\\s+"), " ").take(42).ifBlank { "New chat" }
        val resolvedTitle = if (existing?.isCustomTitle == true && existing.title.isNotBlank()) existing.title else autoTitle
        val entry = SavedStandaloneChat(
            id = chatId,
            title = resolvedTitle,
            folder = cleanFolder,
            updatedAt = now,
            messages = snapshotMessages.toList(),
            isCustomTitle = existing?.isCustomTitle == true,
            isPinned = existing?.isPinned == true,
            isArchived = existing?.isArchived == true,
            isLocked = existing?.isLocked == true,
        )
        store.saveChats((listOf(entry) + allChats.filterNot { it.id == chatId }).sortedByDescending { it.updatedAt })
        store.saveActiveChatId(chatId)
        runCatching {
            SkillNotesStore.autoCaptureFromChatMessages(
                context = appContext,
                messages = snapshotMessages.map { it.fromUser to it.text },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun ChatGptScreen(
    activeAgent: AgentKind = AgentKind.ANTIGRAVITY,
    antigravityModel: String = "",
    antigravityModels: List<String> = emptyList(),
    antigravityModelsLoading: Boolean = false,
    antigravitySignedIn: Boolean = false,
    onSelectAntigravityModel: (String) -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    freeLlmModel: String = "auto",
    freeLlmModels: List<String> = listOf("auto", "fusion"),
    freeLlmOtherModels: List<String> = emptyList(),
    freeLlmModelsLoading: Boolean = false,
    onSelectFreeLlmModel: (String) -> Unit = {},
    onRefreshFreeLlmModels: () -> Unit = {},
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
        standaloneChatId: String,
        onUpdate: (delta: String?, status: String?, error: String?, done: Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, _, cb -> cb(null, null, "Agent bridge unavailable", true) },
    onStopAgent: () -> Unit = {},
    pendingIncomingPrompt: String? = null,
    pendingIncomingFilePath: String? = null,
    pendingIncomingFileMime: String? = null,
    onConsumeIncomingPrompt: () -> Unit = {},
    pendingOpenChatId: String? = null,
    onConsumePendingOpenChatId: () -> Unit = {},
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { StandaloneChatStore(context) }

    var standaloneAgent by remember { mutableStateOf(store.loadAgent(activeAgent)) }
    var folders by remember { mutableStateOf(store.loadFolders()) }
    var savedChats by remember { mutableStateOf(store.loadChats()) }
    var selectedModel by remember { mutableStateOf(store.selectedModel) }
    val initialChat = remember {
        val savedId = StandaloneChatBgRunner.runningChatId ?: store.loadActiveChatId()
        if (savedId != null) savedChats.firstOrNull { it.id == savedId } else savedChats.firstOrNull()
    }
    var activeChatId by remember {
        mutableStateOf(
            StandaloneChatBgRunner.runningChatId
                ?: initialChat?.id
                ?: store.loadActiveChatId()
                ?: UUID.randomUUID().toString(),
        )
    }
    var activeChatFolder by remember { mutableStateOf(cleanFolderDisplayName(initialChat?.folder ?: TEMPORARY_FOLDER)) }

    val messages = remember {
        mutableStateListOf<StandaloneMessage>().apply {
            val bg = StandaloneChatBgRunner.activeMessagesFor(activeChatId)
            if (bg != null) addAll(bg)
            else if (initialChat != null) addAll(initialChat.messages)
        }
    }
    var promptDraft by remember { mutableStateOf("") }
    val pendingAttachments = remember { mutableStateListOf<StandaloneAttachment>() }
    val addPendingAttachment: (File, String, String) -> Unit = { file, label, mime ->
        if (file.isFile && pendingAttachments.none { it.file.absolutePath == file.absolutePath }) {
            pendingAttachments.add(
                StandaloneAttachment(
                    file = file,
                    label = label.ifBlank { file.name },
                    mime = mime.ifBlank { "application/octet-stream" },
                ),
            )
        }
    }
    val removePendingAttachment: (StandaloneAttachment) -> Unit = { att ->
        if (InlineAudioPlaybackManager.activeKey == "cgpt_pending:${att.id}") {
            InlineAudioPlaybackManager.release()
        }
        pendingAttachments.removeAll { it.id == att.id }
    }
    val clearPendingAttachments: () -> Unit = {
        if (InlineAudioPlaybackManager.activeKey?.startsWith("cgpt_pending:") == true) {
            InlineAudioPlaybackManager.release()
        }
        pendingAttachments.clear()
    }
    LaunchedEffect(pendingIncomingPrompt, pendingIncomingFilePath) {
        val incoming = pendingIncomingPrompt?.trim()
        val incomingFile = pendingIncomingFilePath?.let { File(it) }?.takeIf { it.isFile }
        if (!incoming.isNullOrBlank() || incomingFile != null) {
            standaloneAgent = store.loadAgent(activeAgent)
            val savedTargetId = store.loadActiveChatId()
            if (savedTargetId != null && savedTargetId != activeChatId) {
                val refreshedChats = store.loadChats()
                savedChats = refreshedChats
                val targetChat = refreshedChats.firstOrNull { it.id == savedTargetId }
                if (targetChat != null) {
                    messages.clear()
                    messages.addAll(targetChat.messages)
                    activeChatId = targetChat.id
                    activeChatFolder = cleanFolderDisplayName(targetChat.folder)
                }
            }
            if (!incoming.isNullOrBlank()) {
                promptDraft = if (promptDraft.isBlank()) incoming else "$promptDraft\n$incoming"
            }
            if (incomingFile != null) {
                addPendingAttachment(
                    incomingFile,
                    incomingFile.name,
                    pendingIncomingFileMime ?: "image/jpeg",
                )
            } else if (!incoming.isNullOrBlank()) {
                val urlMatch = Regex("""https?://\S+""").find(incoming)?.value?.trimEnd('.', ',', ')', ']')
                if (urlMatch != null) {
                    val fetched = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching { downloadSharedImageUrl(context, urlMatch) }.getOrNull()
                    }
                    if (fetched != null) {
                        val fetchedMime = when (fetched.first.extension.lowercase()) {
                            "png" -> "image/png"
                            "webp" -> "image/webp"
                            else -> "image/jpeg"
                        }
                        addPendingAttachment(fetched.first, fetched.first.name, fetchedMime)
                        Toast.makeText(context, "Image preview loaded from link", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            onConsumeIncomingPrompt()
        }
    }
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
                val finalAudio = if (permanent.isFile) permanent else recorded
                addPendingAttachment(finalAudio, finalAudio.name, "audio/mp4")
                Toast.makeText(context, context.getString(R.string.voice_attached), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, context.getString(R.string.voice_too_short), Toast.LENGTH_SHORT).show()
            }
        } else {
            val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) startVoiceRecord() else recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val isSending = StandaloneChatBgRunner.runningChatId == activeChatId
    val liveStatus = if (isSending) StandaloneChatBgRunner.liveStatus else null
    val errorMessage = StandaloneChatBgRunner.errorFor(activeChatId)

    LaunchedEffect(StandaloneChatBgRunner.revision, activeChatId) {
        val bgMsgs = StandaloneChatBgRunner.activeMessagesFor(activeChatId)
        if (bgMsgs != null) {
            messages.clear()
            messages.addAll(bgMsgs)
            StandaloneChatBgRunner.consumeCompletedIfNonTemp(activeChatId)
        }
        if (StandaloneChatBgRunner.runningChatId == null) {
            savedChats = store.loadChats()
        }
    }

    var showMenuDialog by remember { mutableStateOf(false) }
    val customizeStore = remember(context) { ChatGptCustomizeStore(context) }
    var showImagesHub by remember { mutableStateOf(false) }
    var showLibraryHub by remember { mutableStateOf(false) }
    var showCustomizeHub by remember { mutableStateOf(false) }
    var showRemoteHub by remember { mutableStateOf(false) }
    var showScheduledHub by remember { mutableStateOf(false) }
    var showPluginsHub by remember { mutableStateOf(false) }
    var drawerExploreExpanded by remember { mutableStateOf(false) }
    var previewChatImageFile by remember { mutableStateOf<File?>(null) }
    var previewChatVideoFile by remember { mutableStateOf<Pair<String, File>?>(null) }
    var previewChatAudioFile by remember { mutableStateOf<Triple<String, String, File>?>(null) }
    var promptEditTarget by remember { mutableStateOf<Triple<StandaloneMessage, String, String>?>(null) }
    val hapticFeedback = LocalHapticFeedback.current
    var pendingDeleteMessage by remember { mutableStateOf<StandaloneMessage?>(null) }
    var confirmDeleteActiveChat by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showModelPickerPopup by remember { mutableStateOf(false) }
    var showNewProjectFolderDialog by remember { mutableStateOf(false) }
    var pendingNewFolderLocationUri by remember { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showHeaderOptionsMenu by remember { mutableStateOf(false) }
    var showUploadedFilesDialog by remember { mutableStateOf(false) }
    var showFindInChat by remember { mutableStateOf(false) }
    var findInChatQuery by remember { mutableStateOf("") }
    var drawerSearchOpen by remember { mutableStateOf(false) }
    var drawerSearchQuery by remember { mutableStateOf("") }
    var drawerSection by remember { mutableStateOf("all") } // "all" | "images" | "library" | "projects"
    var showArchivedChats by remember { mutableStateOf(false) }
    var showAllPinned by remember { mutableStateOf(false) }
    var showAllChats by remember { mutableStateOf(false) }
    var isTemporaryChatMode by remember { mutableStateOf(false) }
    var thinkHarder by remember { mutableStateOf(false) }
    // Chat lock state: always re-locks when leaving the app or switching chats
    val unlockedChatIds = remember { mutableStateListOf<String>() }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                unlockedChatIds.clear()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var showSetLockPasswordDialog by remember { mutableStateOf(false) }
    var lockTargetChatIdAfterSetup by remember { mutableStateOf<String?>(null) }
    var lockNewPasswordDraft by remember { mutableStateOf("") }
    var lockConfirmPasswordDraft by remember { mutableStateOf("") }
    var showUnlockDialog by remember { mutableStateOf(false) }
    var unlockTargetChatId by remember { mutableStateOf<String?>(null) }
    var unlockRemoveLock by remember { mutableStateOf(false) }
    var unlockPasswordDraft by remember { mutableStateOf("") }
    var unlockErrorText by remember { mutableStateOf<String?>(null) }
    var showChangeLockPasswordDialog by remember { mutableStateOf(false) }
    var changeTargetChatId by remember { mutableStateOf<String?>(null) }
    var oldLockPwDraft by remember { mutableStateOf("") }
    var changeNewLockPwDraft by remember { mutableStateOf("") }
    var changeConfirmLockPwDraft by remember { mutableStateOf("") }
    var changePwError by remember { mutableStateOf<String?>(null) }
    // Forgot password reset via phone fingerprint / screen lock
    var showResetLockPasswordDialog by remember { mutableStateOf(false) }
    var resetTargetChatId by remember { mutableStateOf<String?>(null) }
    var pendingBiometricResetChatId by remember { mutableStateOf<String?>(null) }
    var resetNewPwDraft by remember { mutableStateOf("") }
    var resetConfirmPwDraft by remember { mutableStateOf("") }
    var attachMenuOpen by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var bookmarkTargetMsgId by remember { mutableStateOf<String?>(null) }
    var pinTargetMsgId by remember { mutableStateOf<String?>(null) }
    var timingTargetMsg by remember { mutableStateOf<StandaloneMessage?>(null) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var pendingLinkUrl by remember { mutableStateOf<String?>(null) }
    var showEmbeddedBrowser by remember { mutableStateOf(false) }
    var showRefSideDock by remember { mutableStateOf(false) }
    var customRefSites by remember { mutableStateOf(customizeStore.loadCustomRefSites()) }
    var showAddRefSiteDialog by remember { mutableStateOf(false) }
    val browserController = rememberInAppBrowserController(prefsName = STANDALONE_BROWSER_PREFS_NAME)
    var apiKeyDraft by remember { mutableStateOf(getOpenAiApiKey()) }
    var saveFolderDraft by remember { mutableStateOf("") }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var newFolderDraft by remember { mutableStateOf("") }
    var showCreateFolderRow by remember { mutableStateOf(false) }
    var renameTargetChat by remember { mutableStateOf<SavedStandaloneChat?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var moveFolderTargetChat by remember { mutableStateOf<SavedStandaloneChat?>(null) }
    var moveFolderDraft by remember { mutableStateOf("") }

    BackHandler(enabled = showMenuDialog) { showMenuDialog = false }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                SkillNotesStore.ensureLoaded(appContext)
                store.loadChats().forEach { chat ->
                    if (chat.messages.isNotEmpty()) {
                        SkillNotesStore.autoCaptureFromChatMessages(
                            context = appContext,
                            messages = chat.messages.map { it.fromUser to it.text },
                        )
                    }
                }
            }
        }
    }
    val listState = rememberLazyListState()
    var userScrolledUp by remember(activeChatId) { mutableStateOf(false) }
    val chatDragged by listState.interactionSource.collectIsDraggedAsState()
    val readerAtBottom by remember { derivedStateOf { !listState.canScrollForward } }
    LaunchedEffect(activeChatId) {
        userScrolledUp = false
        if (messages.isNotEmpty()) {
            listState.scrollToItem(index = messages.size - 1, scrollOffset = Int.MAX_VALUE / 4)
        }
    }
    LaunchedEffect(chatDragged) {
        if (chatDragged) userScrolledUp = true
    }
    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress && !listState.canScrollForward) {
            userScrolledUp = false
        }
    }
    LaunchedEffect(isSending) {
        if (isSending) userScrolledUp = false
    }
    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length, isSending) {
        if (messages.isEmpty() || userScrolledUp || chatDragged) return@LaunchedEffect
        // Smooth single scroll without double-jumping (eliminates reload jerk/blink)
        if (!listState.canScrollForward) return@LaunchedEffect
        val targetLast = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(messages.size - 1)
        listState.scrollToItem(index = targetLast, scrollOffset = Int.MAX_VALUE / 4)
    }

    // Open specific chat when launched from a pinned Android Home Screen shortcut
    LaunchedEffect(pendingOpenChatId) {
        val targetId = pendingOpenChatId?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        val latestChats = store.loadChats()
        savedChats = latestChats
        val target = latestChats.firstOrNull { it.id == targetId }
        if (target != null) {
            if (activeChatId != target.id) unlockedChatIds.clear()
            messages.clear()
            messages.addAll(target.messages)
            activeChatId = target.id
            activeChatFolder = cleanFolderDisplayName(target.folder)
            isTemporaryChatMode = false
            store.saveActiveChatId(target.id)
            showMenuDialog = false
            if (target.isLocked && target.id !in unlockedChatIds) {
                unlockTargetChatId = target.id
                unlockRemoveLock = false
                unlockPasswordDraft = ""
                unlockErrorText = null
                showUnlockDialog = true
            }
        } else {
            Toast.makeText(context, "Saved chat not found", Toast.LENGTH_SHORT).show()
        }
        onConsumePendingOpenChatId()
    }

    fun attachPickedUri(uri: Uri, forceImage: Boolean = false) {
        val rawMime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)
        val queriedName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val mime = when {
            forceImage && !rawMime.startsWith("image/") -> "image/jpeg"
            rawMime.isNotBlank() -> rawMime
            else -> "application/octet-stream"
        }
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            mime.contains("heic") -> "heic"
            mime.contains("heif") -> "heif"
            mime.contains("bmp") -> "bmp"
            mime.startsWith("image/") -> "jpg"
            mime.contains("quicktime") || mime.contains("mov") -> "mov"
            mime.contains("webm") -> "webm"
            mime.contains("matroska") || mime.contains("mkv") -> "mkv"
            mime.contains("3gpp") -> "3gp"
            mime.contains("x-msvideo") || mime.contains("avi") -> "avi"
            mime.startsWith("video/") -> "mp4"
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("wav") -> "wav"
            mime.contains("ogg") -> "ogg"
            mime.contains("flac") -> "flac"
            mime.contains("aac") -> "aac"
            mime.contains("mp4a") || mime.contains("m4a") || mime.startsWith("audio/") -> "m4a"
            mime.contains("pdf") -> "pdf"
            mime.contains("json") -> "json"
            mime.contains("csv") -> "csv"
            mime.startsWith("text/") -> "txt"
            else -> "bin"
        }
        val rawCandidate = (queriedName ?: uri.lastPathSegment?.substringAfterLast('/'))
            ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?.trim('_')
            .orEmpty()
        val safeName = when {
            rawCandidate.isNotBlank() && rawCandidate.contains('.') -> rawCandidate
            rawCandidate.isNotBlank() -> "${rawCandidate}.$ext"
            else -> "file_${System.currentTimeMillis()}.$ext"
        }
        val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
        var dest = File(attachDir, safeName)
        if (dest.exists() && dest.length() > 0L) {
            val baseName = safeName.substringBeforeLast('.')
            val suffix = safeName.substringAfterLast('.', ext)
            var idx = 1
            while (dest.exists() && dest.length() > 0L) {
                dest = File(attachDir, "${baseName}_${System.currentTimeMillis()}_$idx.$suffix")
                idx++
            }
        }
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.isFile && dest.length() > 0L
        }.getOrDefault(false)
        if (copied) {
            addPendingAttachment(dest, dest.name, mime)
        } else {
            Toast.makeText(context, "Could not attach file", Toast.LENGTH_SHORT).show()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        uris.forEach { uri -> attachPickedUri(uri) }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        uris.forEach { uri -> attachPickedUri(uri) }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris: List<Uri> ->
        uris.forEach { uri -> attachPickedUri(uri, forceImage = false) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) attachPickedUri(uri, forceImage = true)
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            promptDraft = if (promptDraft.isBlank()) spoken else "$promptDraft $spoken"
        }
    }

    val folderTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            pendingNewFolderLocationUri = uri.toString()
        }
    }

    val activeAgentLabel = STANDALONE_AGENT_OPTIONS.firstOrNull { it.first == standaloneAgent }?.second ?: "AI"
    val isInTemporaryFolder = activeChatFolder.equals(TEMPORARY_FOLDER, ignoreCase = true)
    val activeModelLabel = when (standaloneAgent) {
        AgentKind.CHATGPT -> selectedModel
        AgentKind.FREE_LLM -> "FreeLLM (${freeLlmModel.ifBlank { "auto" }})"
        AgentKind.ANTIGRAVITY -> antigravityModel.substringAfterLast('/').ifBlank { "Select model" }
        AgentKind.CLAUDE_CODE -> "Claude"
        AgentKind.DEEPSEEK_HARNESS -> "DeepSeek"
    }
    val headerLabel = activeAgentLabel

    fun persistCurrentChat(targetFolder: String = activeChatFolder, showToast: Boolean = false, allowEmpty: Boolean = false) {
        // Temporary chat mode never appears in history unless explicitly saved/pinned by the user.
        if (isTemporaryChatMode && !allowEmpty && !showToast) return
        if (!allowEmpty && messages.isEmpty()) return
        if (isTemporaryChatMode && (allowEmpty || showToast)) {
            isTemporaryChatMode = false
        }
        val cleanFolder = cleanFolderDisplayName(targetFolder)
        if (folders.none { it.equals(cleanFolder, ignoreCase = true) }) {
            folders = (folders + cleanFolder).distinctBy { it.lowercase() }
            store.saveFolders(folders)
        }
        val existing = savedChats.firstOrNull { it.id == activeChatId }
        val firstUser = messages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val autoTitle = firstUser.replace(Regex("\\s+"), " ").take(42).ifBlank { "New chat" }
        val resolvedTitle = if (existing?.isCustomTitle == true && existing.title.isNotBlank()) existing.title else autoTitle
        val entry = SavedStandaloneChat(
            id = activeChatId,
            title = resolvedTitle,
            folder = cleanFolder,
            updatedAt = System.currentTimeMillis(),
            messages = messages.toList(),
            isCustomTitle = existing?.isCustomTitle == true,
            isPinned = existing?.isPinned == true,
            isArchived = existing?.isArchived == true,
            isLocked = existing?.isLocked == true,
        )
        savedChats = (listOf(entry) + savedChats.filterNot { it.id == activeChatId }).sortedByDescending { it.updatedAt }
        store.saveChats(savedChats)
        store.saveActiveChatId(activeChatId)
        activeChatFolder = cleanFolder
        if (showToast) {
            Toast.makeText(context, "Saved to $cleanFolder", Toast.LENGTH_SHORT).show()
        }
    }

    fun moveChatToFolder(chat: SavedStandaloneChat, targetFolder: String) {
        val cleanFolder = cleanFolderDisplayName(targetFolder)
        if (folders.none { it.equals(cleanFolder, ignoreCase = true) }) {
            folders = (folders + cleanFolder).distinctBy { it.lowercase() }
            store.saveFolders(folders)
        }
        savedChats = savedChats.map {
            if (it.id == chat.id) it.copy(folder = cleanFolder, updatedAt = System.currentTimeMillis()) else it
        }.sortedByDescending { it.updatedAt }
        store.saveChats(savedChats)
        if (activeChatId == chat.id) {
            activeChatFolder = cleanFolder
        }
        Toast.makeText(context, "Saved to $cleanFolder", Toast.LENGTH_SHORT).show()
    }

    fun startNewChat(temporary: Boolean = false) {
        unlockedChatIds.clear()
        if (StandaloneChatBgRunner.runningChatId != null) {
            onStopAgent()
            StandaloneChatBgRunner.stopCurrent(appContext)
        }
        StandaloneChatBgRunner.clearError(activeChatId)
        messages.clear()
        clearPendingAttachments()
        promptDraft = ""
        isTemporaryChatMode = temporary
        val nextId = UUID.randomUUID().toString()
        activeChatId = nextId
        activeChatFolder = TEMPORARY_FOLDER
        if (!temporary) {
            store.saveActiveChatId(nextId)
        }
    }

    // Returns to the "What's on your mind?" home screen while preserving the current chat
    // (and letting any running background image/chat generation finish safely).
    fun goHomeToEmptyChat() {
        if (messages.isNotEmpty() && !isTemporaryChatMode) {
            persistCurrentChat()
        }
        unlockedChatIds.clear()
        StandaloneChatBgRunner.clearError(activeChatId)
        messages.clear()
        clearPendingAttachments()
        promptDraft = ""
        isTemporaryChatMode = false
        val nextId = UUID.randomUUID().toString()
        activeChatId = nextId
        activeChatFolder = TEMPORARY_FOLDER
        store.saveActiveChatId(nextId)
    }

    BackHandler(
        enabled = messages.isNotEmpty() &&
            !showMenuDialog &&
            !showImagesHub &&
            !showLibraryHub &&
            !showCustomizeHub &&
            !showRemoteHub &&
            !showScheduledHub &&
            !showPluginsHub &&
            !showEmbeddedBrowser &&
            previewChatImageFile == null &&
            previewChatVideoFile == null &&
            previewChatAudioFile == null &&
            promptEditTarget == null,
    ) {
        goHomeToEmptyChat()
    }

    fun branchInNewChat(upToMsgId: String) {
        val cutIdx = messages.indexOfFirst { it.id == upToMsgId }
        if (cutIdx < 0) return
        val currentTitle = savedChats.firstOrNull { it.id == activeChatId }?.title
            ?.takeIf(String::isNotBlank)
            ?: messages.firstOrNull { it.fromUser }?.text?.trim()?.replace(Regex("\\s+"), " ")?.take(36)
            ?: "Chat"
        val branchedMsgs = messages.subList(0, cutIdx + 1).map { m ->
            m.copy(id = UUID.randomUUID().toString())
        }
        val branchId = UUID.randomUUID().toString()
        val branchFolder = cleanFolderDisplayName(activeChatFolder)
        if (StandaloneChatBgRunner.runningChatId != null) {
            onStopAgent()
            StandaloneChatBgRunner.stopCurrent(appContext)
        }
        StandaloneChatBgRunner.clearError(activeChatId)
        val branchEntry = SavedStandaloneChat(
            id = branchId,
            title = "${currentTitle.take(32)} (Branch)",
            folder = branchFolder,
            updatedAt = System.currentTimeMillis(),
            messages = branchedMsgs,
            isCustomTitle = true,
        )
        savedChats = (listOf(branchEntry) + savedChats).sortedByDescending { it.updatedAt }
        store.saveChats(savedChats)
        store.saveActiveChatId(branchId)
        unlockedChatIds.clear()
        activeChatId = branchId
        activeChatFolder = branchFolder
        isTemporaryChatMode = false
        clearPendingAttachments()
        promptDraft = ""
        messages.clear()
        messages.addAll(branchedMsgs)
        Toast.makeText(context, "Branched in new chat", Toast.LENGTH_SHORT).show()
    }

    fun sendMessage(
        overrideText: String? = null,
        displayUserText: String? = null,
        hiddenPromptText: String? = null,
        hiddenPromptTaText: String? = null,
        appendUserBubble: Boolean = true,
        overrideAttachmentFile: File? = null,
        overrideAttachmentMime: String? = null,
    ) {
        val text = (overrideText ?: promptDraft).trim()
        val bubbleText = displayUserText?.trim()?.takeIf(String::isNotBlank) ?: text
        val effectivePending: List<StandaloneAttachment> = if (overrideAttachmentFile != null) {
            listOf(
                StandaloneAttachment(
                    file = overrideAttachmentFile,
                    label = overrideAttachmentFile.name,
                    mime = overrideAttachmentMime
                        ?: if (overrideAttachmentFile.name.endsWith(".m4a", true)) "audio/mp4" else "application/octet-stream",
                ),
            )
        } else {
            pendingAttachments.toList()
        }
        if (text.isBlank() && effectivePending.isEmpty()) return
        if (standaloneAgent == AgentKind.CHATGPT && getOpenAiApiKey().trim().isBlank()) {
            apiKeyDraft = ""
            showKeyDialog = true
            return
        }
        StandaloneChatBgRunner.clearError(activeChatId)

        // Ensure all attached files live inside mounted /workspace/standalone-chat/attachments/
        val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
        val guestAttachRefs = effectivePending.mapNotNull { att ->
            val src = att.file.takeIf { it.isFile } ?: return@mapNotNull null
            val guestFile = if (src.parentFile?.canonicalPath == attachDir.canonicalPath) {
                src
            } else {
                val dest = File(attachDir, src.name)
                runCatching { src.copyTo(dest, overwrite = true) }
                if (dest.isFile) dest else src
            }
            StandaloneAttachmentRef(
                label = att.label.ifBlank { guestFile.name },
                path = guestFile.absolutePath,
                mime = att.mime.ifBlank { "application/octet-stream" },
            )
        }
        val firstRef = guestAttachRefs.firstOrNull()

        if (appendUserBubble) {
            messages.add(
                StandaloneMessage(
                    fromUser = true,
                    text = bubbleText,
                    attachmentLabel = firstRef?.label,
                    audioPath = firstRef?.path,
                    attachments = guestAttachRefs,
                    timestampMillis = System.currentTimeMillis(),
                    hiddenPrompt = hiddenPromptText?.takeIf(String::isNotBlank),
                    hiddenPromptTa = hiddenPromptTaText?.takeIf(String::isNotBlank),
                ),
            )
            promptDraft = ""
            if (overrideAttachmentFile == null) {
                clearPendingAttachments()
            }
            persistCurrentChat()
        }

        val effectiveText = if (thinkHarder && text.isNotBlank()) {
            "$text\n\n[Think carefully step-by-step and double-check details before answering.]"
        } else {
            text
        }
        val baseRuntimePrompt = if (guestAttachRefs.isEmpty()) {
            effectiveText
        } else {
            val requestText = effectiveText.ifBlank {
                if (guestAttachRefs.size == 1) {
                    "Please listen to or inspect the attached file and respond directly to the user's request."
                } else {
                    "Please listen to or inspect all attached files and respond directly to the user's request."
                }
            }
            buildString {
                appendLine(requestText)
                appendLine()
                appendLine("<attached_files>")
                guestAttachRefs.forEach { ref ->
                    val name = File(ref.path).name
                    appendLine("- $name: /workspace/standalone-chat/attachments/$name (${ref.mime})")
                }
                appendLine("These files were explicitly attached by the user. Inspect them and respond directly to the user's voice message or request.")
                appendLine("</attached_files>")
            }
        }
        val isCanvaContext = text.contains("canva", ignoreCase = true) ||
            text.contains("கேன்வா") ||
            messages.any { !it.fromUser && extractFirstCanvaActionTarget(it.text) != null }
        val canvaPromptPrefix = if (isCanvaContext) {
            """
            [Canva Workflow Rules]
            - For posters, flyers, social media posts, thumbnails, presentations, infographics, or anything the user wants to edit in Canva, use `create-design` (not `generate-image`) so the result is an editable Canva design with a `DA...` ID.
            - For follow-up edits in chat, call `edit-design` on the existing `DA...` design ID so edits update that same Canva design.
            - Always include the exact editable URL (`https://www.canva.com/design/<DA...>/edit`) in your reply so the app displays the live inline preview card and opens straight into the Canva Android app editor.
            - Never reply with only a bare "Open generated image" link; if `generate-image` must be used for a standalone photo/illustration, include its exact `https://www.canva.com/M/<mediaId>` URL so the app renders its inline preview.
            """.trimIndent() + "\n\n"
        } else {
            ""
        }
        val runtimePrompt = if (!hiddenPromptText.isNullOrBlank()) {
            "[FAST_IMAGE_GEN]\n$baseRuntimePrompt"
        } else {
            customizeStore.buildContextPrefix() + canvaPromptPrefix + baseRuntimePrompt
        }

        val assistantMsgId = UUID.randomUUID().toString()
        val startedAt = System.currentTimeMillis()
        val targetChatId = activeChatId
        val targetFolderNow = activeChatFolder
        val targetTemporaryNow = isTemporaryChatMode
        val historyForAgent = messages.map { ChatMessage(fromUser = it.fromUser, text = it.hiddenPrompt ?: it.text) }

        val hasImageAttach = guestAttachRefs.any { ref ->
            val ext = File(ref.path).extension.lowercase(Locale.US)
            ref.mime.startsWith("image/", ignoreCase = true) ||
                ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
        }
        val likelyImageGen = !hiddenPromptText.isNullOrBlank() ||
            isImageGenerationPrompt(baseRuntimePrompt, hasImageAttach)

        StandaloneChatBgRunner.begin(
            appContext = appContext,
            chatId = targetChatId,
            folder = targetFolderNow,
            temporary = targetTemporaryNow,
            messagesSnapshot = messages.toList(),
            assistantMessageId = assistantMsgId,
            startMillis = startedAt,
            imageGenLikely = likelyImageGen,
        )

        onSendWithAgent(standaloneAgent, runtimePrompt, selectedModel, historyForAgent, targetChatId) { delta, status, error, done ->
            StandaloneChatBgRunner.handleEvent(
                appContext = appContext,
                expectedChatId = targetChatId,
                expectedAssistantMsgId = assistantMsgId,
                delta = delta,
                status = status,
                error = error,
                done = done,
            )
        }
    }

    fun reloadMessage(msg: StandaloneMessage) {
        if (isSending) return
        val idx = messages.indexOfFirst { it.id == msg.id }
        if (idx < 0) return
        if (msg.fromUser) {
            userScrolledUp = false
            while (messages.size > idx + 1) messages.removeAt(messages.lastIndex)
            val attach = msg.audioPath?.let { File(it) }?.takeIf { it.isFile }
            val fallbackPreset = if (msg.hiddenPrompt.isNullOrBlank() && msg.audioPath?.contains("/style_") == true) {
                IMAGE_STYLE_PRESETS.firstOrNull { it.title == msg.text }
            } else null
            sendMessage(
                overrideText = msg.hiddenPrompt ?: fallbackPreset?.prompt ?: msg.text,
                displayUserText = msg.text,
                hiddenPromptText = msg.hiddenPrompt ?: fallbackPreset?.prompt,
                hiddenPromptTaText = msg.hiddenPromptTa ?: fallbackPreset?.let { IMAGE_PRESET_PROMPTS_TA[it.id] },
                appendUserBubble = false,
                overrideAttachmentFile = attach,
            )
        } else {
            val prevUserIdx = (idx - 1 downTo 0).firstOrNull { messages[it].fromUser } ?: return
            val prevMsg = messages[prevUserIdx]
            val attach = prevMsg.audioPath?.let { File(it) }?.takeIf { it.isFile }
            val fallbackPreset = if (prevMsg.hiddenPrompt.isNullOrBlank() && prevMsg.audioPath?.contains("/style_") == true) {
                IMAGE_STYLE_PRESETS.firstOrNull { it.title == prevMsg.text }
            } else null
            while (messages.size > prevUserIdx + 1) messages.removeAt(messages.lastIndex)
            sendMessage(
                overrideText = prevMsg.hiddenPrompt ?: fallbackPreset?.prompt ?: prevMsg.text,
                displayUserText = prevMsg.text,
                hiddenPromptText = prevMsg.hiddenPrompt ?: fallbackPreset?.prompt,
                hiddenPromptTaText = prevMsg.hiddenPromptTa ?: fallbackPreset?.let { IMAGE_PRESET_PROMPTS_TA[it.id] },
                appendUserBubble = false,
                overrideAttachmentFile = attach,
            )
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

    // Editable prompt modal (long-press Tamil/English prompt card or tap Edit/திருத்து)
    promptEditTarget?.let { (targetMsg, initEn, initTa) ->
        val srcFile = targetMsg.audioPath?.let { File(it) }?.takeIf { it.isFile }
        PromptEditRegenerateDialog(
            title = targetMsg.text,
            initialPromptEn = initEn,
            initialPromptTa = initTa,
            sourcePhotoFile = srcFile,
            onDismiss = { promptEditTarget = null },
            onSaveOnly = { newEn, newTa ->
                val idx = messages.indexOfFirst { it.id == targetMsg.id }
                if (idx >= 0) {
                    messages[idx] = messages[idx].copy(
                        hiddenPrompt = newEn.takeIf(String::isNotBlank),
                        hiddenPromptTa = newTa.takeIf(String::isNotBlank),
                    )
                    StandaloneChatBgRunner.updateHiddenPrompt(activeChatId, targetMsg.id, newEn, newTa)
                    val existed = savedChats.any { it.id == activeChatId }
                    persistCurrentChat(activeChatFolder, allowEmpty = existed)
                    Toast.makeText(context, "Prompt saved", Toast.LENGTH_SHORT).show()
                }
            },
            onSendAndGenerate = { newEn, newTa ->
                val idx = messages.indexOfFirst { it.id == targetMsg.id }
                if (idx >= 0) {
                    if (StandaloneChatBgRunner.runningChatId != null) {
                        onStopAgent()
                        StandaloneChatBgRunner.stopCurrent(appContext)
                    }
                    messages[idx] = messages[idx].copy(
                        hiddenPrompt = newEn.takeIf(String::isNotBlank),
                        hiddenPromptTa = newTa.takeIf(String::isNotBlank),
                    )
                    while (messages.size > idx + 1) messages.removeAt(messages.lastIndex)
                    persistCurrentChat()
                    sendMessage(
                        overrideText = newEn,
                        displayUserText = targetMsg.text,
                        hiddenPromptText = newEn,
                        hiddenPromptTaText = newTa.takeIf(String::isNotBlank),
                        appendUserBubble = false,
                        overrideAttachmentFile = srcFile,
                    )
                }
            },
        )
    }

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

    // Rename chat dialog
    renameTargetChat?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTargetChat = null },
            title = { Text("Rename chat") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Chat title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameDraft.isNotBlank(),
                    onClick = {
                        val newTitle = renameDraft.trim()
                        savedChats = savedChats.map {
                            if (it.id == target.id) it.copy(title = newTitle, isCustomTitle = true) else it
                        }
                        store.saveChats(savedChats)
                        renameTargetChat = null
                        Toast.makeText(context, "Renamed to $newTitle", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetChat = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Move specific saved chat to chosen/new folder dialog
    moveFolderTargetChat?.let { target ->
        val folderOptions = (folders + GALLERY_FOLDER).map { cleanFolderDisplayName(it) }.distinctBy { it.lowercase() }
        AlertDialog(
            onDismissRequest = {
                moveFolderTargetChat = null
                moveFolderDraft = ""
            },
            title = { Text("Save to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a folder for \"${target.title}\" or create a new one:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        folderOptions.forEach { folder ->
                            FilterChip(
                                selected = target.folder.equals(folder, ignoreCase = true),
                                onClick = {
                                    moveChatToFolder(target, folder)
                                    moveFolderTargetChat = null
                                    moveFolderDraft = ""
                                },
                                leadingIcon = { Icon(Icons.Default.Folder, null, Modifier.size(14.dp)) },
                                label = { Text(folder, fontSize = 12.sp) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = moveFolderDraft,
                        onValueChange = { moveFolderDraft = it },
                        label = { Text("New folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = moveFolderDraft.isNotBlank(),
                    onClick = {
                        moveChatToFolder(target, moveFolderDraft)
                        moveFolderTargetChat = null
                        moveFolderDraft = ""
                    },
                ) { Text("Create & Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    moveFolderTargetChat = null
                    moveFolderDraft = ""
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Save chat OR bookmark specific message to folder dialog
    if (showSaveDialog || bookmarkTargetMsgId != null) {
        val targetMsgId = bookmarkTargetMsgId
        val folderOptions = (folders + GALLERY_FOLDER).map { cleanFolderDisplayName(it) }.distinctBy { it.lowercase() }
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                bookmarkTargetMsgId = null
            },
            title = { Text(if (targetMsgId != null) "Bookmark message to folder" else "Move chat to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pick an existing folder or create a new one:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        folderOptions.forEach { folder ->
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
                                leadingIcon = { Icon(Icons.Default.Folder, null, Modifier.size(14.dp)) },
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
                        val clean = cleanFolderDisplayName(saveFolderDraft)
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
                    if (isFacebookLink(clickedUrl)) {
                        Button(
                            onClick = {
                                if (!openUrlInFacebookApp(context, clickedUrl)) {
                                    Toast.makeText(
                                        context,
                                        "Facebook app not installed — opening browser",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(clickedUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                }
                                pendingLinkUrl = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Open in Facebook App")
                        }
                    }
                    if (isCanvaLink(clickedUrl)) {
                        Button(
                            onClick = {
                                when (openUrlInCanvaApp(context, clickedUrl)) {
                                    CanvaOpenResult.OPENED_IN_APP -> Unit
                                    CanvaOpenResult.APP_INSTALLED_UNSUPPORTED_LINK -> {
                                        Toast.makeText(
                                            context,
                                            "Canva app doesn't open image asset links directly — opening browser",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(clickedUrl))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    }
                                    CanvaOpenResult.APP_NOT_INSTALLED -> {
                                        Toast.makeText(context, "Canva app not installed — opening browser", Toast.LENGTH_SHORT).show()
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(clickedUrl))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    }
                                }
                                pendingLinkUrl = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Open in Canva App")
                        }
                    }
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

    val deviceCredentialResetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val targetId = pendingBiometricResetChatId
        pendingBiometricResetChatId = null
        if (result.resultCode == Activity.RESULT_OK && targetId != null) {
            resetTargetChatId = targetId
            resetNewPwDraft = ""
            resetConfirmPwDraft = ""
            showResetLockPasswordDialog = true
        }
    }

    fun startFingerprintPasswordReset(targetId: String) {
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        if (keyguardManager == null || !keyguardManager.isDeviceSecure) {
            Toast.makeText(
                context,
                "Set up a fingerprint or screen lock in phone Settings first",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        val targetTitle = savedChats.firstOrNull { it.id == targetId }?.title?.takeIf(String::isNotBlank) ?: "this chat"
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                resetTargetChatId = targetId
                resetNewPwDraft = ""
                resetConfirmPwDraft = ""
                showResetLockPasswordDialog = true
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    Toast.makeText(
                        context,
                        errString?.toString().orEmpty().ifBlank { "Authentication failed" },
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle("Reset lock password")
                    .setSubtitle("Verify to reset password for \"$targetTitle\"")
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                    .build()
                prompt.authenticate(CancellationSignal(), context.mainExecutor, callback)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                @Suppress("DEPRECATION")
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle("Reset lock password")
                    .setSubtitle("Verify to reset password for \"$targetTitle\"")
                    .setDeviceCredentialAllowed(true)
                    .build()
                prompt.authenticate(CancellationSignal(), context.mainExecutor, callback)
            }
            else -> {
                @Suppress("DEPRECATION")
                val intent = keyguardManager.createConfirmDeviceCredentialIntent(
                    "Reset lock password",
                    "Verify to reset password for \"$targetTitle\"",
                )
                if (intent != null) {
                    pendingBiometricResetChatId = targetId
                    runCatching { deviceCredentialResetLauncher.launch(intent) }
                        .onFailure {
                            pendingBiometricResetChatId = null
                            Toast.makeText(context, "Could not open screen lock prompt", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(context, "Screen lock verification unavailable", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun lockChatById(targetId: String) {
        // Always prompt for a new, unique password for each chat
        lockTargetChatIdAfterSetup = targetId
        lockNewPasswordDraft = ""
        lockConfirmPasswordDraft = ""
        showSetLockPasswordDialog = true
    }

    fun requestUnlockChat(targetId: String, removeLock: Boolean) {
        unlockTargetChatId = targetId
        unlockRemoveLock = removeLock
        unlockPasswordDraft = ""
        unlockErrorText = null
        showUnlockDialog = true
    }

    // Fullscreen ChatGPT-style Images Hub (46 presets + Choose/Take photo + My images gallery)
    if (showImagesHub) {
        ChatGptImagesHubDialog(
            onDismiss = { showImagesHub = false },
            onSubmitImagePrompt = { prompt, imageFile, mime, displayTitle, promptTa ->
                showImagesHub = false
                if (prompt.isNotBlank()) {
                    startNewChat(temporary = false)
                    val hasDisplayTitle = !displayTitle.isNullOrBlank()
                    sendMessage(
                        overrideText = prompt,
                        displayUserText = displayTitle?.takeIf(String::isNotBlank),
                        hiddenPromptText = if (hasDisplayTitle) prompt else null,
                        hiddenPromptTaText = if (hasDisplayTitle) promptTa else null,
                        appendUserBubble = true,
                        overrideAttachmentFile = imageFile,
                        overrideAttachmentMime = mime,
                    )
                } else if (imageFile != null) {
                    addPendingAttachment(imageFile, imageFile.name, mime)
                }
            },
        )
    }

    // Fullscreen ChatGPT-style Library Hub (Suggested / Favorites / All, Folders, Grid/List, Filters, Select, Trash)
    if (showLibraryHub) {
        ChatGptLibraryDialog(
            onDismiss = { showLibraryHub = false },
            onAddFileToChat = { file, mime ->
                showLibraryHub = false
                addPendingAttachment(file, file.name, mime)
                Toast.makeText(context, "Added to chat", Toast.LENGTH_SHORT).show()
            },
        )
    }
    if (showCustomizeHub) {
        ChatGptCustomizeDialog(
            store = customizeStore,
            onDismiss = { showCustomizeHub = false },
        )
    }
    if (showRemoteHub) {
        ChatGptRemoteDialog(
            store = customizeStore,
            onDismiss = { showRemoteHub = false },
        )
    }
    if (showScheduledHub) {
        ChatGptScheduledDialog(
            store = customizeStore,
            onRunPromptNow = { taskPrompt -> sendMessage(overrideText = taskPrompt) },
            onDismiss = { showScheduledHub = false },
        )
    }
    if (showPluginsHub) {
        var enabledPlugins by remember { mutableStateOf(customizeStore.loadEnabledPluginIds()) }
        ChatGptPluginsDialog(
            enabledIds = enabledPlugins,
            onToggle = { id ->
                val next = if (id in enabledPlugins) enabledPlugins - id else enabledPlugins + id
                enabledPlugins = next
                customizeStore.saveEnabledPluginIds(next)
            },
            onSetEnabled = { next ->
                enabledPlugins = next
                customizeStore.saveEnabledPluginIds(next)
            },
            onDismiss = { showPluginsHub = false },
        )
    }

    // Confirm deleting a single message without deleting the rest of the chat
    pendingDeleteMessage?.let { targetMsg ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMessage = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete this message?") },
            text = { Text("Only this single message will be removed. The rest of this chat will remain intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteMessage = null
                        messages.removeAll { it.id == targetMsg.id }
                        StandaloneChatBgRunner.removeMessage(activeChatId, targetMsg.id)
                        val existed = savedChats.any { it.id == activeChatId }
                        persistCurrentChat(activeChatFolder, allowEmpty = existed)
                        Toast.makeText(context, "Message deleted", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMessage = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Confirm deleting the entire active chat from the top menu
    if (confirmDeleteActiveChat) {
        AlertDialog(
            onDismissRequest = { confirmDeleteActiveChat = false },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete entire chat?") },
            text = { Text("This will delete this whole conversation and cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteActiveChat = false
                        savedChats = savedChats.filterNot { it.id == activeChatId }
                        store.saveChats(savedChats)
                        store.removeLockPassword(activeChatId)
                        startNewChat()
                        Toast.makeText(context, "Chat deleted", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteActiveChat = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    // Fullscreen preview when tapping a photo thumbnail inside a chat message bubble
    previewChatImageFile?.let { imgFile ->
        var fullBmp by remember(imgFile.absolutePath) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(imgFile.absolutePath) {
            fullBmp = withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(imgFile.absolutePath, bounds)
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 2048) sample *= 2
                    BitmapFactory.decodeFile(
                        imgFile.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample },
                    )?.asImageBitmap()
                }.getOrNull()
            }
        }
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { previewChatImageFile = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = fullBmp
                if (bmp != null) {
                    ZoomableImageBox(
                        bitmap = bmp,
                        contentDescription = imgFile.name,
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        onSingleTap = { previewChatImageFile = null },
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(40.dp)
                        .clickable { previewChatImageFile = null },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    // Fullscreen video preview player (composer pending & sent video messages)
    previewChatVideoFile?.let { (label, videoFile) ->
        AttachmentVideoPreviewDialog(
            displayName = label,
            videoFile = videoFile,
            onDismiss = { previewChatVideoFile = null },
        )
    }

    // Full audio preview modal (composer pending & sent audio messages)
    previewChatAudioFile?.let { (playKey, label, audioFile) ->
        AlertDialog(
            onDismissRequest = { previewChatAudioFile = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = chatGptBlue.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Audiotrack,
                                contentDescription = null,
                                tint = chatGptBlue,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatAttachmentSizeLabel(audioFile),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            text = {
                InlineAudioPlayer(
                    playbackKey = playKey,
                    audioFile = audioFile,
                    displayName = label,
                    sizeLabel = formatAttachmentSizeLabel(audioFile),
                )
            },
            confirmButton = {
                TextButton(onClick = { previewChatAudioFile = null }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    // Set unique chat lock password dialog (per chat)
    if (showSetLockPasswordDialog) {
        val targetId = lockTargetChatIdAfterSetup
        val targetTitle = savedChats.firstOrNull { it.id == targetId }?.title?.takeIf(String::isNotBlank) ?: "this chat"
        val checks = evaluateLockPassword(lockNewPasswordDraft)
        val mismatch = lockConfirmPasswordDraft.isNotEmpty() && lockNewPasswordDraft != lockConfirmPasswordDraft
        val lockedChatIds = savedChats.filter { it.isLocked }.map { it.id }
        val isDuplicatePw = remember(lockNewPasswordDraft, lockedChatIds, targetId) {
            checks.isValid && store.isPasswordUsedByOtherChat(targetId, lockNewPasswordDraft, lockedChatIds)
        }
        AlertDialog(
            onDismissRequest = {
                showSetLockPasswordDialog = false
                lockTargetChatIdAfterSetup = null
            },
            title = { Text("Set lock password") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        "Create a unique password for \"$targetTitle\":",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LockPasswordChecklist(lockNewPasswordDraft)
                    PasswordOutlinedField(
                        value = lockNewPasswordDraft,
                        onValueChange = { lockNewPasswordDraft = it },
                        label = "Password",
                        isError = isDuplicatePw,
                    )
                    if (isDuplicatePw) {
                        Text(
                            "This password is already used on another chat. Please create a new password.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    PasswordOutlinedField(
                        value = lockConfirmPasswordDraft,
                        onValueChange = { lockConfirmPasswordDraft = it },
                        label = "Confirm password",
                        isError = mismatch,
                    )
                    if (mismatch) {
                        Text("Passwords do not match", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = checks.isValid && !isDuplicatePw && lockNewPasswordDraft == lockConfirmPasswordDraft,
                    onClick = {
                        if (targetId != null) {
                            if (store.isPasswordUsedByOtherChat(targetId, lockNewPasswordDraft, lockedChatIds)) {
                                Toast.makeText(context, "This password is already used on another chat", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            store.setLockPassword(targetId, lockNewPasswordDraft)
                            savedChats = savedChats.map {
                                if (it.id == targetId) it.copy(isLocked = true) else it
                            }
                            store.saveChats(savedChats)
                            unlockedChatIds.remove(targetId)
                        }
                        showSetLockPasswordDialog = false
                        lockTargetChatIdAfterSetup = null
                        lockNewPasswordDraft = ""
                        lockConfirmPasswordDraft = ""
                        Toast.makeText(context, "Chat locked with its own password", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Save & Lock") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSetLockPasswordDialog = false
                    lockTargetChatIdAfterSetup = null
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Enter password to view / unlock a locked chat
    if (showUnlockDialog) {
        val targetId = unlockTargetChatId
        val targetTitle = savedChats.firstOrNull { it.id == targetId }?.title?.takeIf(String::isNotBlank) ?: "this chat"
        AlertDialog(
            onDismissRequest = {
                showUnlockDialog = false
                unlockPasswordDraft = ""
                unlockErrorText = null
            },
            title = { Text(if (unlockRemoveLock) "Unlock chat" else "Open locked chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (unlockRemoveLock) "Enter the password for \"$targetTitle\" to permanently unlock it."
                        else "Enter the password for \"$targetTitle\". It stays locked when you leave.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PasswordOutlinedField(
                        value = unlockPasswordDraft,
                        onValueChange = {
                            unlockPasswordDraft = it
                            unlockErrorText = null
                        },
                        label = "Password",
                        isError = unlockErrorText != null,
                    )
                    unlockErrorText?.let { err ->
                        Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                showUnlockDialog = false
                                changeTargetChatId = targetId
                                oldLockPwDraft = ""
                                changeNewLockPwDraft = ""
                                changeConfirmLockPwDraft = ""
                                changePwError = null
                                showChangeLockPasswordDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                        ) {
                            Text("Change password", fontSize = 12.sp, color = chatGptBlue)
                        }
                        TextButton(
                            onClick = {
                                if (targetId != null) {
                                    showUnlockDialog = false
                                    startFingerprintPasswordReset(targetId)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                        ) {
                            Text("Forgot password?", fontSize = 12.sp, color = chatGptBlue)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = unlockPasswordDraft.isNotEmpty() && targetId != null,
                    onClick = {
                        if (targetId == null) return@Button
                        if (!store.verifyLockPassword(targetId, unlockPasswordDraft)) {
                            unlockErrorText = "Incorrect password"
                            return@Button
                        }
                        if (unlockRemoveLock) {
                            savedChats = savedChats.map {
                                if (it.id == targetId) it.copy(isLocked = false) else it
                            }
                            store.saveChats(savedChats)
                            store.removeLockPassword(targetId)
                            unlockedChatIds.remove(targetId)
                            Toast.makeText(context, "Chat unlocked", Toast.LENGTH_SHORT).show()
                        } else {
                            if (targetId !in unlockedChatIds) unlockedChatIds.add(targetId)
                        }
                        showUnlockDialog = false
                        unlockPasswordDraft = ""
                        unlockErrorText = null
                    },
                ) { Text(if (unlockRemoveLock) "Unlock" else "Open") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUnlockDialog = false
                    unlockPasswordDraft = ""
                    unlockErrorText = null
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Change chat lock password dialog (for this specific chat)
    if (showChangeLockPasswordDialog) {
        val targetId = changeTargetChatId ?: activeChatId
        val targetTitle = savedChats.firstOrNull { it.id == targetId }?.title?.takeIf(String::isNotBlank) ?: "this chat"
        val checks = evaluateLockPassword(changeNewLockPwDraft)
        val mismatch = changeConfirmLockPwDraft.isNotEmpty() && changeNewLockPwDraft != changeConfirmLockPwDraft
        val lockedChatIds = savedChats.filter { it.isLocked }.map { it.id }
        val isDuplicatePw = remember(changeNewLockPwDraft, lockedChatIds, targetId) {
            checks.isValid && store.isPasswordUsedByOtherChat(targetId, changeNewLockPwDraft, lockedChatIds)
        }
        AlertDialog(
            onDismissRequest = { showChangeLockPasswordDialog = false },
            title = { Text("Change lock password") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        "Update password for \"$targetTitle\":",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LockPasswordChecklist(changeNewLockPwDraft)
                    PasswordOutlinedField(
                        value = oldLockPwDraft,
                        onValueChange = { oldLockPwDraft = it; changePwError = null },
                        label = "Current password",
                    )
                    PasswordOutlinedField(
                        value = changeNewLockPwDraft,
                        onValueChange = { changeNewLockPwDraft = it },
                        label = "New password",
                        isError = isDuplicatePw,
                    )
                    if (isDuplicatePw) {
                        Text(
                            "This password is already used on another chat. Please create a new password.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    PasswordOutlinedField(
                        value = changeConfirmLockPwDraft,
                        onValueChange = { changeConfirmLockPwDraft = it },
                        label = "Confirm new password",
                        isError = mismatch,
                    )
                    (changePwError ?: if (mismatch) "Passwords do not match" else null)?.let { err ->
                        Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(
                        onClick = {
                            showChangeLockPasswordDialog = false
                            startFingerprintPasswordReset(targetId)
                        },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                    ) {
                        Text("Forgot password? Reset with fingerprint", fontSize = 12.sp, color = chatGptBlue)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = oldLockPwDraft.isNotEmpty() && checks.isValid && !isDuplicatePw && changeNewLockPwDraft == changeConfirmLockPwDraft,
                    onClick = {
                        if (!store.verifyLockPassword(targetId, oldLockPwDraft)) {
                            changePwError = "Current password is incorrect"
                            return@Button
                        }
                        if (store.isPasswordUsedByOtherChat(targetId, changeNewLockPwDraft, lockedChatIds)) {
                            changePwError = "This password is already used on another chat. Please create a new password."
                            return@Button
                        }
                        store.setLockPassword(targetId, changeNewLockPwDraft)
                        showChangeLockPasswordDialog = false
                        Toast.makeText(context, "Lock password updated for \"$targetTitle\"", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showChangeLockPasswordDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Reset password dialog (opened immediately after Fingerprint / Screen Lock verification)
    if (showResetLockPasswordDialog) {
        val targetId = resetTargetChatId
        val targetTitle = savedChats.firstOrNull { it.id == targetId }?.title?.takeIf(String::isNotBlank) ?: "this chat"
        val newChecks = evaluateLockPassword(resetNewPwDraft)
        val newMismatch = resetConfirmPwDraft.isNotEmpty() && resetNewPwDraft != resetConfirmPwDraft
        val lockedChatIds = savedChats.filter { it.isLocked }.map { it.id }
        val isDuplicatePw = remember(resetNewPwDraft, lockedChatIds, targetId) {
            newChecks.isValid && store.isPasswordUsedByOtherChat(targetId, resetNewPwDraft, lockedChatIds)
        }
        AlertDialog(
            onDismissRequest = {
                showResetLockPasswordDialog = false
                resetTargetChatId = null
                resetNewPwDraft = ""
                resetConfirmPwDraft = ""
            },
            title = { Text("Reset lock password") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        "Verified! Set a new strong password for \"$targetTitle\":",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LockPasswordChecklist(resetNewPwDraft)
                    PasswordOutlinedField(
                        value = resetNewPwDraft,
                        onValueChange = { resetNewPwDraft = it },
                        label = "New password",
                        isError = isDuplicatePw,
                    )
                    if (isDuplicatePw) {
                        Text(
                            "This password is already used on another chat. Please create a new password.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    PasswordOutlinedField(
                        value = resetConfirmPwDraft,
                        onValueChange = { resetConfirmPwDraft = it },
                        label = "Confirm new password",
                        isError = newMismatch,
                    )
                    if (newMismatch) {
                        Text("Passwords do not match", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = targetId != null && newChecks.isValid && !isDuplicatePw && resetNewPwDraft == resetConfirmPwDraft,
                    onClick = {
                        if (targetId != null) {
                            if (store.isPasswordUsedByOtherChat(targetId, resetNewPwDraft, lockedChatIds)) {
                                Toast.makeText(context, "This password is already used on another chat", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            store.setLockPassword(targetId, resetNewPwDraft)
                            Toast.makeText(context, "Password reset for \"$targetTitle\"", Toast.LENGTH_SHORT).show()
                        }
                        showResetLockPasswordDialog = false
                        resetTargetChatId = null
                        resetNewPwDraft = ""
                        resetConfirmPwDraft = ""
                    },
                ) { Text("Reset password") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showResetLockPasswordDialog = false
                    resetTargetChatId = null
                    resetNewPwDraft = ""
                    resetConfirmPwDraft = ""
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // New Project / Folder dialog with optional save location picker
    if (showNewProjectFolderDialog) {
        AlertDialog(
            onDismissRequest = {
                showNewProjectFolderDialog = false
                pendingNewFolderLocationUri = null
            },
            title = { Text("New project folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newFolderDraft,
                        onValueChange = { newFolderDraft = it },
                        label = { Text("Folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = { runCatching { folderTreePicker.launch(null) } },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Folder, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (pendingNewFolderLocationUri != null) "Save location selected" else "Choose save location (optional)",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    pendingNewFolderLocationUri?.let { loc ->
                        Text(
                            Uri.parse(loc).lastPathSegment?.substringAfter(':') ?: loc,
                            fontSize = 11.sp,
                            color = chatGptBlue,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newFolderDraft.isNotBlank(),
                    onClick = {
                        val clean = cleanFolderDisplayName(newFolderDraft)
                        if (folders.none { it.equals(clean, ignoreCase = true) }) {
                            folders = folders + clean
                            store.saveFolders(folders)
                        }
                        pendingNewFolderLocationUri?.let { store.saveFolderLocation(clean, it) }
                        folderFilter = clean
                        drawerSection = "projects"
                        newFolderDraft = ""
                        pendingNewFolderLocationUri = null
                        showNewProjectFolderDialog = false
                        Toast.makeText(context, "Folder \"$clean\" created", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNewProjectFolderDialog = false
                    pendingNewFolderLocationUri = null
                }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Uploaded files in current chat dialog
    if (showUploadedFilesDialog) {
        val attachedMessages = messages.filter { !it.attachmentLabel.isNullOrBlank() || !it.audioPath.isNullOrBlank() }
        AlertDialog(
            onDismissRequest = { showUploadedFilesDialog = false },
            title = { Text("Uploaded files (${attachedMessages.size})") },
            text = {
                if (attachedMessages.isEmpty()) {
                    Text(
                        "No files uploaded in this chat yet.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(attachedMessages, key = { it.id }) { m ->
                            val f = m.audioPath?.let { File(it) }?.takeIf { it.isFile }
                            val sizeLabel = f?.let { "${(it.length() / 1024L).coerceAtLeast(1L)} KB" } ?: ""
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.AttachFile, null, Modifier.size(16.dp), tint = chatGptBlue)
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            m.attachmentLabel ?: f?.name ?: "Attachment",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            listOfNotNull(sizeLabel.takeIf { it.isNotBlank() }, formatChatTime(m.timestampMillis)).joinToString(" · "),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showUploadedFilesDialog = false }) { Text(stringResource(R.string.action_close)) }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (messages.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = surfaceColor,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { goHomeToEmptyChat() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to home",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = surfaceColor,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { showMenuDialog = true },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Menu, contentDescription = "Chats & folders", modifier = Modifier.size(20.dp))
                    }
                }
            }

            Box {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = surfaceColor,
                    modifier = Modifier.clickable { showModelMenu = true },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = headerLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch agent",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DropdownMenu(
                    expanded = showModelMenu,
                    onDismissRequest = { showModelMenu = false },
                    shape = RoundedCornerShape(18.dp),
                ) {
                    STANDALONE_AGENT_OPTIONS.forEach { (kind, label) ->
                        val available = kind == AgentKind.CHATGPT || kind == AgentKind.FREE_LLM || installedAgents.isEmpty() || kind in installedAgents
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
                                onSelectAgent(kind)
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
                    color = if (isTemporaryChatMode) chatGptBlue.copy(alpha = 0.16f) else surfaceColor,
                    modifier = Modifier.size(40.dp).clickable {
                        startNewChat(temporary = !isTemporaryChatMode)
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isTemporaryChatMode) Icons.Outlined.MarkChatRead else Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Temporary chat",
                            tint = if (isTemporaryChatMode) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Box {
                    Surface(
                        shape = CircleShape,
                        color = surfaceColor,
                        modifier = Modifier.size(40.dp).clickable { showHeaderOptionsMenu = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Chat options",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    val currentSaved = savedChats.firstOrNull { it.id == activeChatId }
                    val currentTitle = currentSaved?.title?.takeIf(String::isNotBlank) ?: headerLabel
                    val isChatPinned = currentSaved?.isPinned == true
                    val isChatArchived = currentSaved?.isArchived == true
                    val isChatLocked = currentSaved?.isLocked == true
                    DropdownMenu(
                        expanded = showHeaderOptionsMenu,
                        onDismissRequest = { showHeaderOptionsMenu = false },
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Text(
                            text = currentTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(min = 210.dp, max = 260.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Share, null, Modifier.size(20.dp)) },
                            text = { Text("Share", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                val transcript = messages.joinToString("\n\n") { m ->
                                    val role = if (m.fromUser) "You" else activeAgentLabel
                                    "$role:\n${m.text}"
                                }.ifBlank { currentTitle }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, currentTitle)
                                    putExtra(Intent.EXTRA_TEXT, transcript)
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share chat")) }
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(if (isChatPinned) Icons.Default.PushPin else Icons.Outlined.PushPin, null, Modifier.size(20.dp), tint = if (isChatPinned) chatGptBlue else MaterialTheme.colorScheme.onSurface) },
                            text = { Text(if (isChatPinned) "Unpin" else "Pin", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                if (currentSaved == null) persistCurrentChat(activeChatFolder, allowEmpty = true)
                                val nextPin = !isChatPinned
                                savedChats = savedChats.map {
                                    if (it.id == activeChatId) it.copy(isPinned = nextPin) else it
                                }
                                store.saveChats(savedChats)
                                Toast.makeText(context, if (nextPin) "Chat pinned" else "Chat unpinned", Toast.LENGTH_SHORT).show()
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    if (isChatLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                    null,
                                    Modifier.size(20.dp),
                                    tint = if (isChatLocked) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            text = { Text(if (isChatLocked) "Unlock chat" else "Lock chat", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                if (currentSaved == null) persistCurrentChat(activeChatFolder, allowEmpty = true)
                                if (isChatLocked) {
                                    requestUnlockChat(activeChatId, removeLock = true)
                                } else {
                                    lockChatById(activeChatId)
                                }
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, Modifier.size(20.dp)) },
                            trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp)) },
                            text = { Text("Add to project", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                if (currentSaved == null && messages.isEmpty()) persistCurrentChat(activeChatFolder, allowEmpty = true)
                                showSaveDialog = true
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.AttachFile, null, Modifier.size(20.dp)) },
                            text = { Text("Uploaded files", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                showUploadedFilesDialog = true
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(20.dp)) },
                            text = { Text("Find in chat", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                showFindInChat = true
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Home, null, Modifier.size(20.dp)) },
                            text = { Text("Add to home", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                if (currentSaved == null) persistCurrentChat(activeChatFolder, allowEmpty = true)
                                val latest = savedChats.firstOrNull { it.id == activeChatId }
                                pinChatToHomeScreen(context, activeChatId, latest?.title ?: currentTitle)
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Edit, null, Modifier.size(20.dp)) },
                            text = { Text("Rename", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                if (currentSaved == null) persistCurrentChat(activeChatFolder, allowEmpty = true)
                                val target = savedChats.firstOrNull { it.id == activeChatId }
                                if (target != null) {
                                    renameTargetChat = target
                                    renameDraft = target.title
                                }
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(if (isChatArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive, null, Modifier.size(20.dp)) },
                            text = { Text(if (isChatArchived) "Unarchive" else "Archive", fontWeight = FontWeight.Medium) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                if (currentSaved == null) persistCurrentChat(activeChatFolder, allowEmpty = true)
                                val nextArchived = !isChatArchived
                                savedChats = savedChats.map {
                                    if (it.id == activeChatId) it.copy(isArchived = nextArchived) else it
                                }
                                store.saveChats(savedChats)
                                Toast.makeText(context, if (nextArchived) "Chat archived" else "Chat unarchived", Toast.LENGTH_SHORT).show()
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.Delete, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error) },
                            text = { Text("Delete", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showHeaderOptionsMenu = false
                                confirmDeleteActiveChat = true
                            },
                        )
                    }
                }
            }
        }

        // Inline Find in chat bar
        if (showFindInChat) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = findInChatQuery,
                    onValueChange = { findInChatQuery = it },
                    placeholder = { Text("Find in chat…", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    findInChatQuery = ""
                    showFindInChat = false
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Close search")
                }
            }
        }

        // Clean compact Model selector pill below Agent top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceColor.copy(alpha = 0.72f),
                    modifier = Modifier.clickable {
                        showModelPickerPopup = !showModelPickerPopup
                        if (standaloneAgent == AgentKind.ANTIGRAVITY && showModelPickerPopup) {
                            onRefreshAntigravityModels()
                        }
                    },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = activeModelLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = chatGptBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 200.dp),
                        )
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Choose model",
                            modifier = Modifier.size(14.dp),
                            tint = chatGptBlue,
                        )
                    }
                }
                if (standaloneAgent == AgentKind.FREE_LLM) {
                    LaunchedEffect(showModelPickerPopup) {
                        if (showModelPickerPopup && freeLlmModels.size <= 2 && !freeLlmModelsLoading) {
                            onRefreshFreeLlmModels()
                        }
                    }
                    DropdownMenu(
                        expanded = showModelPickerPopup,
                        onDismissRequest = { showModelPickerPopup = false },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.heightIn(max = 420.dp),
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp)) },
                            text = {
                                Text(
                                    if (freeLlmModelsLoading) "Loading FreeLLM models…" else "Refresh FreeLLM models",
                                    fontSize = 12.sp,
                                )
                            },
                            onClick = { onRefreshFreeLlmModels() },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = "FREE MODELS (Ready Now · ${freeLlmModels.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E9D72),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        freeLlmModels.forEach { m ->
                            val isSelected = m == freeLlmModel
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = when (m) {
                                            "auto" -> "auto (Smart Failover)"
                                            "fusion" -> "fusion (Multi-Model)"
                                            else -> m
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color(0xFF2E9D72) else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                trailingIcon = {
                                    if (isSelected) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = Color(0xFF2E9D72))
                                },
                                onClick = {
                                    onSelectFreeLlmModel(m)
                                    showModelPickerPopup = false
                                    Toast.makeText(context, "Switched to $m", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                        if (freeLlmOtherModels.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = "OTHER / NEEDS API KEY (${freeLlmOtherModels.size})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                            freeLlmOtherModels.forEach { m ->
                                val isSelected = m == freeLlmModel
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = m,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) chatGptBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = chatGptBlue)
                                    },
                                    onClick = {
                                        onSelectFreeLlmModel(m)
                                        showModelPickerPopup = false
                                        Toast.makeText(context, "Switched to $m", Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        }
                    }
                }
                if (standaloneAgent == AgentKind.CHATGPT) {
                    DropdownMenu(
                        expanded = showModelPickerPopup,
                        onDismissRequest = { showModelPickerPopup = false },
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        STANDALONE_MODELS.forEach { model ->
                            DropdownMenuItem(
                                text = {
                                    Text(model, fontWeight = if (model == selectedModel) FontWeight.Bold else FontWeight.Normal)
                                },
                                trailingIcon = {
                                    if (model == selectedModel) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = chatGptBlue)
                                },
                                onClick = {
                                    selectedModel = model
                                    store.selectedModel = model
                                    showModelPickerPopup = false
                                    Toast.makeText(context, "Switched to $model", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }
            }
        }

        // Live Antigravity account model picker card
        if (standaloneAgent == AgentKind.ANTIGRAVITY && showModelPickerPopup) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                AntigravitySlashModelPicker(
                    models = antigravityModels,
                    selectedModel = antigravityModel,
                    query = "",
                    loading = antigravityModelsLoading,
                    signedIn = antigravitySignedIn,
                    onRefresh = onRefreshAntigravityModels,
                    onChoose = { chosen ->
                        onSelectAntigravityModel(chosen)
                        showModelPickerPopup = false
                        Toast.makeText(context, "Switched to ${formatAntigravityModelName(chosen)}", Toast.LENGTH_SHORT).show()
                    },
                    onClose = { showModelPickerPopup = false },
                )
            }
        }

        // Subtle folder pill indicating Temporary vs Saved folder (hidden in ephemeral Temporary chat mode)
        if (messages.isNotEmpty() && !isTemporaryChatMode) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "📁 ${cleanFolderDisplayName(activeChatFolder)}",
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

        // Message area / Empty state / Locked state
        val isActiveChatCurrentlyLocked = savedChats.firstOrNull { it.id == activeChatId }?.isLocked == true &&
            activeChatId !in unlockedChatIds
        if (isActiveChatCurrentlyLocked) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = chatGptBlue.copy(alpha = 0.14f),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Lock, null, tint = chatGptBlue, modifier = Modifier.size(30.dp))
                        }
                    }
                    Text("This chat is locked", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Enter your lock password to view these messages.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { requestUnlockChat(activeChatId, removeLock = false) },
                        shape = RoundedCornerShape(22.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = chatGptBlue, contentColor = Color.White),
                    ) {
                        Icon(Icons.Outlined.LockOpen, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open chat", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { requestUnlockChat(activeChatId, removeLock = true) },
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Text("Unlock chat", fontWeight = FontWeight.Medium)
                    }
                }
            }
        } else if (messages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isTemporaryChatMode) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Temporary chat",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "This chat won't appear in history.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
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
            }
        } else {
            val visibleMessages = messages.filter {
                val q = findInChatQuery.trim()
                !showFindInChat || q.isEmpty() ||
                    it.text.contains(q, ignoreCase = true) ||
                    it.attachmentLabel.orEmpty().contains(q, ignoreCase = true)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                items(
                    items = visibleMessages,
                    key = { it.id },
                ) { msg ->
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
                                    val resolvedAtts = msg.resolvedAttachments()
                                    if (resolvedAtts.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            resolvedAtts.forEachIndexed { attIdx, ref ->
                                                val attachedFile = ref.path.takeIf(String::isNotBlank)?.let { File(it) }?.takeIf { it.isFile }
                                                val attLabel = ref.label.ifBlank { attachedFile?.name.orEmpty() }
                                                val mediaKind = if (attachedFile != null) {
                                                    detectChatAttachmentKind(attachedFile, attLabel, ref.mime)
                                                } else {
                                                    "file"
                                                }
                                                when {
                                                    attachedFile != null && mediaKind == "audio" -> {
                                                        val audioKey = "cgpt:${msg.id}:$attIdx"
                                                        InlineAudioPlayer(
                                                            playbackKey = audioKey,
                                                            audioFile = attachedFile,
                                                            displayName = attLabel,
                                                            sizeLabel = formatAttachmentSizeLabel(attachedFile),
                                                            onOpen = { previewChatAudioFile = Triple(audioKey, attLabel, attachedFile) },
                                                        )
                                                    }
                                                    attachedFile != null && mediaKind == "image" -> {
                                                        var thumbBmp by remember(attachedFile.absolutePath) { mutableStateOf<ImageBitmap?>(null) }
                                                        LaunchedEffect(attachedFile.absolutePath) {
                                                            thumbBmp = withContext(Dispatchers.IO) {
                                                                runCatching {
                                                                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                                                    BitmapFactory.decodeFile(attachedFile.absolutePath, bounds)
                                                                    var sample = 1
                                                                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                                                                    while (maxDim / sample > 720) sample *= 2
                                                                    BitmapFactory.decodeFile(
                                                                        attachedFile.absolutePath,
                                                                        BitmapFactory.Options().apply { inSampleSize = sample },
                                                                    )?.asImageBitmap()
                                                                }.getOrNull()
                                                            }
                                                        }
                                                        val bmp = thumbBmp
                                                        if (bmp != null) {
                                                            Image(
                                                                bitmap = bmp,
                                                                contentDescription = msg.text.ifBlank { "Attached image" },
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(min = 120.dp, max = 230.dp)
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .clickable { previewChatImageFile = attachedFile },
                                                            )
                                                        } else {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(140.dp)
                                                                    .clip(RoundedCornerShape(12.dp))
                                                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                                            }
                                                        }
                                                    }
                                                    attachedFile != null && mediaKind == "video" -> {
                                                        ChatVideoThumbnailCard(
                                                            videoFile = attachedFile,
                                                            displayName = attLabel,
                                                            sizeLabel = formatAttachmentSizeLabel(attachedFile),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(172.dp),
                                                            onClick = { previewChatVideoFile = attLabel to attachedFile },
                                                        )
                                                    }
                                                    attLabel.isNotBlank() -> {
                                                        Text("📎 $attLabel", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                        }
                                        if (msg.text.isNotBlank()) Spacer(Modifier.height(8.dp))
                                    } else {
                                        msg.attachmentLabel?.let { lbl ->
                                            Text("📎 $lbl", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.height(2.dp))
                                        }
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(msg.text, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    val fallbackPreset = remember(msg.id, msg.text, msg.audioPath, msg.hiddenPrompt) {
                                        if (msg.hiddenPrompt.isNullOrBlank() && msg.audioPath?.contains("/style_") == true) {
                                            IMAGE_STYLE_PRESETS.firstOrNull { it.title == msg.text }
                                        } else null
                                    }
                                    val promptEn = msg.hiddenPrompt?.takeIf(String::isNotBlank) ?: fallbackPreset?.prompt
                                    val promptTa = msg.hiddenPromptTa?.takeIf(String::isNotBlank) ?: fallbackPreset?.let { IMAGE_PRESET_PROMPTS_TA[it.id] }
                                    if (!promptEn.isNullOrBlank() && promptEn != msg.text) {
                                        var showPromptDetail by remember(msg.id) { mutableStateOf(false) }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { showPromptDetail = !showPromptDetail }
                                                    .padding(vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = if (showPromptDetail) "Prompt மறை" else "Prompt பார் (தமிழ் / EN)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Icon(
                                                    imageVector = if (showPromptDetail) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        promptEditTarget = Triple(msg, promptEn, promptTa.orEmpty())
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit prompt",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "திருத்து",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        if (showPromptDetail) {
                                            Spacer(Modifier.height(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .combinedClickable(
                                                        onClick = {},
                                                        onLongClick = {
                                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            promptEditTarget = Triple(msg, promptEn, promptTa.orEmpty())
                                                        },
                                                    ),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    if (!promptTa.isNullOrBlank()) {
                                                        Text(
                                                            text = "தமிழ்",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                        Text(
                                                            text = promptTa,
                                                            fontSize = 12.sp,
                                                            lineHeight = 17.sp,
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                                        )
                                                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                                    }
                                                    Text(
                                                        text = "English",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Text(
                                                        text = promptEn,
                                                        fontSize = 12.sp,
                                                        lineHeight = 17.sp,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                                    )
                                                    Text(
                                                        text = "Long-press or tap திருத்து to edit with voice / text",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                                    )
                                                }
                                            }
                                        }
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
                            val msgIdxInChat = messages.indexOfFirst { it.id == msg.id }
                            val prevUserMsg = if (msgIdxInChat > 0) {
                                (msgIdxInChat - 1 downTo 0).firstOrNull { messages[it].fromUser }?.let { messages[it] }
                            } else null
                            // Look back for the nearest user-uploaded source photo (survives voice/text refinement turns).
                            val origSourceImageFile = remember(messages.size, msg.id) {
                                val startIdx = if (msgIdxInChat > 0) msgIdxInChat - 1 else -1
                                if (startIdx < 0) null
                                else (startIdx downTo 0).firstNotNullOfOrNull { k ->
                                    val candidate = messages[k]
                                    if (!candidate.fromUser) return@firstNotNullOfOrNull null
                                    val f = candidate.audioPath?.let { File(it) }?.takeIf { it.isFile } ?: return@firstNotNullOfOrNull null
                                    val ext = f.extension.lowercase(Locale.US)
                                    if (ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")) f else null
                                }
                            }
                            val imageContextMeta = remember(msg.id, msg.reaction, msg.timestampMillis, origSourceImageFile?.absolutePath, prevUserMsg?.id) {
                                MarkdownImageContextMeta(
                                    originalSourceFile = origSourceImageFile,
                                    onPreviewOriginal = { file -> previewChatImageFile = file },
                                    timestampMillis = msg.timestampMillis,
                                    reaction = msg.reaction,
                                    onSetReaction = { newReaction ->
                                        val idx = messages.indexOfFirst { it.id == msg.id }
                                        if (idx >= 0) {
                                            messages[idx] = messages[idx].copy(reaction = newReaction)
                                            StandaloneChatBgRunner.updateReaction(activeChatId, msg.id, newReaction)
                                            val existed = savedChats.any { it.id == activeChatId }
                                            persistCurrentChat(activeChatFolder, allowEmpty = existed)
                                        }
                                    },
                                    promptText = prevUserMsg?.hiddenPrompt ?: prevUserMsg?.text,
                                    onRefineImage = { genFile ->
                                        val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
                                        val copyDest = if (genFile.parentFile?.canonicalPath == attachDir.canonicalPath) {
                                            genFile
                                        } else {
                                            val dest = File(attachDir, genFile.name)
                                            runCatching { genFile.copyTo(dest, overwrite = true) }
                                            if (dest.isFile) dest else genFile
                                        }
                                        val copyMime = when (copyDest.extension.lowercase(Locale.US)) {
                                            "jpg", "jpeg" -> "image/jpeg"
                                            "webp" -> "image/webp"
                                            else -> "image/png"
                                        }
                                        addPendingAttachment(copyDest, copyDest.name, copyMime)
                                        Toast.makeText(context, "Image attached — speak or type changes", Toast.LENGTH_SHORT).show()
                                    },
                                    onRegenerate = { reloadMessage(msg) },
                                    onBranchInNewChat = { branchInNewChat(msg.id) },
                                )
                            }
                            Column(Modifier.fillMaxWidth().padding(end = 8.dp)) {
                                CompositionLocalProvider(
                                    LocalActiveProject provides standaloneProject,
                                    LocalMarkdownImageMeta provides imageContextMeta,
                                    LocalMarkdownImageDeleter provides { imageSource ->
                                        val idx = messages.indexOfFirst { it.id == msg.id }
                                        if (idx >= 0) {
                                            val currentMsg = messages[idx]
                                            val updatedText = removeMarkdownImageReference(currentMsg.text, imageSource)
                                            if (updatedText.isBlank()) {
                                                messages.removeAt(idx)
                                                StandaloneChatBgRunner.removeMessage(activeChatId, currentMsg.id)
                                            } else {
                                                messages[idx] = currentMsg.copy(text = updatedText)
                                                StandaloneChatBgRunner.replaceMessageText(activeChatId, currentMsg.id, updatedText)
                                            }
                                            val existed = savedChats.any { it.id == activeChatId }
                                            persistCurrentChat(activeChatFolder, allowEmpty = existed)
                                            Toast.makeText(context, "Image deleted", Toast.LENGTH_SHORT).show()
                                        }
                                    },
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
                                    val canvaTarget = remember(msg.id, msg.text) {
                                        extractFirstCanvaActionTarget(msg.text)
                                    }
                                    val isLatestAssistantMsg = remember(messages.size, msg.id) {
                                        messages.lastOrNull { !it.fromUser }?.id == msg.id
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(Modifier.weight(1f)) {
                                                MarkdownText(
                                                    markdown = msg.text,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    onOpenUrl = { url ->
                                                        when {
                                                            isFacebookLink(url) && openUrlInFacebookApp(context, url) -> {
                                                                // Opened directly in the Facebook Android app!
                                                            }
                                                            isCanvaLink(url) && openUrlInCanvaApp(context, url) == CanvaOpenResult.OPENED_IN_APP -> {
                                                                // Opened directly in the Canva Android app!
                                                            }
                                                            else -> pendingLinkUrl = url
                                                        }
                                                    },
                                                    project = standaloneProject,
                                                )
                                            }
                                            if (msg.text.isNotBlank()) {
                                                val queueAfter = remember(messages.size, msg.id) {
                                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                                    if (idx < 0) emptyList()
                                                    else messages
                                                        .drop(idx + 1)
                                                        .filter { !it.fromUser && it.text.isNotBlank() }
                                                        .map { ReadAloudEntry("cgpt:${it.id}", it.text) }
                                                }
                                                MessageReadAloudButton(
                                                    messageId = "cgpt:${msg.id}",
                                                    text = msg.text,
                                                    queueAfter = queueAfter,
                                                    modifier = Modifier.padding(top = 2.dp),
                                                )
                                            }
                                        }
                                        if (canvaTarget != null) {
                                            CanvaDesignActionCard(
                                                canvaUrl = canvaTarget.first,
                                                designId = canvaTarget.second,
                                                preferFresh = isLatestAssistantMsg,
                                                onOpenApp = { resolvedUrl ->
                                                    when (openUrlInCanvaApp(context, resolvedUrl, canvaTarget.second)) {
                                                        CanvaOpenResult.OPENED_IN_APP -> Unit
                                                        CanvaOpenResult.APP_INSTALLED_UNSUPPORTED_LINK -> {
                                                            Toast.makeText(
                                                                context,
                                                                "Canva app doesn't open image asset links directly — choose browser",
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                            pendingLinkUrl = resolvedUrl
                                                        }
                                                        CanvaOpenResult.APP_NOT_INSTALLED -> {
                                                            Toast.makeText(context, "Canva app not installed — opening browser", Toast.LENGTH_SHORT).show()
                                                            pendingLinkUrl = resolvedUrl
                                                        }
                                                    }
                                                },
                                                onOpenBrowser = { resolvedUrl ->
                                                    pendingLinkUrl = resolvedUrl
                                                },
                                                onPreviewImage = { thumbFile ->
                                                    previewChatImageFile = thumbFile
                                                },
                                            )
                                        }
                                    }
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
                                onClick = { pendingDeleteMessage = msg },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Default.Delete, "Delete", Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (isSending) {
                    item(key = "cgpt-thinking") {
                        var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }
                        LaunchedEffect(StandaloneChatBgRunner.startedAtMillis, isSending) {
                            while (isSending) {
                                nowTick = System.currentTimeMillis()
                                delay(1000L)
                            }
                        }
                        val elapsedSec = ((nowTick - StandaloneChatBgRunner.startedAtMillis) / 1000L).coerceAtLeast(0L)
                        val elapsedLabel = if (elapsedSec >= 60L) {
                            "${elapsedSec / 60L}m ${elapsedSec % 60L}s"
                        } else {
                            "${elapsedSec}s"
                        }
                        val showImageGenCard = StandaloneChatBgRunner.isImageGenActive || isImageGenToolStatus(liveStatus)
                        if (showImageGenCard) {
                            ImageGenerationProgressCard(
                                elapsedSeconds = elapsedSec,
                                statusHint = liveStatus,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = chatGptBlue)
                                Text(
                                    "${liveStatus ?: "யோசிக்கிறேன்…"} ($elapsedLabel)",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                if (visibleMessages.size > 1 && !showMenuDialog && !showEmbeddedBrowser && !isRecordingVoice) {
                    ChatFloatingJumpControls(
                        onJumpTop = {
                            userScrolledUp = true
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        onJumpPrevTurn = {
                            userScrolledUp = true
                            val currentPos = listState.firstVisibleItemIndex
                            val userIndices = visibleMessages.indices.filter { visibleMessages[it].fromUser }
                            val prev = userIndices.lastOrNull { it < currentPos }
                                ?: (currentPos - 1).coerceAtLeast(0)
                            scope.launch { listState.animateScrollToItem(prev) }
                        },
                        onJumpNextTurn = {
                            val currentPos = listState.firstVisibleItemIndex
                            val userIndices = visibleMessages.indices.filter { visibleMessages[it].fromUser }
                            val lastIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                            val next = userIndices.firstOrNull { it > currentPos } ?: lastIdx
                            scope.launch {
                                listState.animateScrollToItem(next)
                                if (next >= lastIdx) {
                                    listState.scrollBy(100_000f)
                                    userScrolledUp = false
                                } else {
                                    userScrolledUp = true
                                }
                            }
                        },
                        onJumpBottom = {
                            userScrolledUp = false
                            scope.launch {
                                val lastIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                listState.animateScrollToItem(lastIdx)
                                listState.scrollBy(100_000f)
                            }
                        },
                        alignStart = true,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                }
                if (!readerAtBottom && visibleMessages.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .clickable {
                                userScrolledUp = false
                                scope.launch {
                                    val lastIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                    listState.animateScrollToItem(lastIdx)
                                    listState.scrollBy(100_000f)
                                }
                            },
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            Modifier.padding(start = 13.dp, end = 15.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                stringResource(R.string.ws_latest),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        if (pendingAttachments.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (pendingAttachments.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${pendingAttachments.size} attached",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Clear all",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { clearPendingAttachments() }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pendingAttachments.forEach { att ->
                        val pendingKind = detectChatAttachmentKind(att.file.takeIf { it.isFile }, att.label, att.mime)
                        val playKey = "cgpt_pending:${att.id}"
                        PendingAttachmentPreviewCard(
                            kind = pendingKind,
                            file = att.file.takeIf { it.isFile },
                            label = att.label,
                            audioPlaybackKey = playKey,
                            surfaceColor = surfaceColor,
                            accentColor = chatGptBlue,
                            onPreviewImage = { f -> previewChatImageFile = f },
                            onPreviewVideo = { f -> previewChatVideoFile = att.label to f },
                            onPreviewAudio = { key, f -> previewChatAudioFile = Triple(key, att.label, f) },
                            onRemove = { removePendingAttachment(att) },
                        )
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
                    Box {
                        IconButton(
                            onClick = { attachMenuOpen = true },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Attach",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = attachMenuOpen,
                            onDismissRequest = { attachMenuOpen = false },
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            val badgeBg = MaterialTheme.colorScheme.surfaceVariant
                            DropdownMenuItem(
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(badgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Outlined.PhotoCamera, null, Modifier.size(18.dp))
                                    }
                                },
                                text = { Text("Camera", fontWeight = FontWeight.Medium, fontSize = 15.sp, modifier = Modifier.padding(end = 16.dp)) },
                                onClick = {
                                    attachMenuOpen = false
                                    runCatching {
                                        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                        val f = File(dir, "cgpt_${System.currentTimeMillis()}.jpg")
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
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
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(badgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(18.dp))
                                    }
                                },
                                text = { Text("Photos", fontWeight = FontWeight.Medium, fontSize = 15.sp) },
                                onClick = {
                                    attachMenuOpen = false
                                    runCatching {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                        )
                                    }.onFailure {
                                        imagePicker.launch("image/*")
                                    }
                                },
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(badgeBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.AttachFile, null, Modifier.size(18.dp))
                                    }
                                },
                                text = { Text("Files", fontWeight = FontWeight.Medium, fontSize = 15.sp) },
                                onClick = {
                                    attachMenuOpen = false
                                    runCatching {
                                        filePicker.launch(arrayOf("*/*"))
                                    }.onFailure {
                                        imagePicker.launch("*/*")
                                    }
                                },
                            )
                        }
                    }
                    // Quick 1-tap Photos/Video multi-picker beside + (matching Projects chat composer)
                    IconButton(
                        onClick = {
                            runCatching {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                )
                            }.onFailure {
                                imagePicker.launch("image/*")
                            }
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = "Add photos or videos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (promptDraft.isEmpty()) {
                            Text(
                                if (isTemporaryChatMode) "Temporary chat" else "Ask $activeAgentLabel",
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
                    // Dedicated Think harder toggle button right beside Mic (matching ChatGPT screenshot)
                    Surface(
                        shape = CircleShape,
                        color = if (thinkHarder) chatGptBlue.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .size(36.dp)
                            .clickable {
                                thinkHarder = !thinkHarder
                                Toast.makeText(
                                    context,
                                    if (thinkHarder) "Think harder ON" else "Think harder OFF",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Speed,
                                contentDescription = "Think harder",
                                tint = if (thinkHarder) chatGptBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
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
            val canSend = promptDraft.isNotBlank() || pendingAttachments.isNotEmpty()
            Surface(
                shape = CircleShape,
                color = chatGptBlue,
                modifier = Modifier
                    .size(46.dp)
                    .clickable {
                        if (isSending) {
                            onStopAgent()
                            StandaloneChatBgRunner.stopCurrent(appContext)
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

        // Right-edge collapsible Quick Reference Dock (Upload, Pinterest, Behance, Google — matching ImageMagicEditor menu)
        if (!showMenuDialog && !showEmbeddedBrowser && !isRecordingVoice) {
            AnimatedVisibility(
                visible = !showRefSideDock,
                enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
                exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(bottom = 36.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
                    color = surfaceColor.copy(alpha = 0.94f),
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                        .clickable { showRefSideDock = true },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Open quick references",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = chatGptBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = showRefSideDock,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showRefSideDock = false },
                        ),
                )
            }
            AnimatedVisibility(
                visible = showRefSideDock,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(bottom = 36.dp),
            ) {
                QuickRefSidePanel(
                    surfaceColor = surfaceColor,
                    accentColor = chatGptBlue,
                    customSites = customRefSites,
                    onUpload = {
                        showRefSideDock = false
                        runCatching {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        }.onFailure {
                            imagePicker.launch("image/*")
                        }
                    },
                    onPinterest = {
                        showRefSideDock = false
                        val launched = runCatching {
                            val appIntent = context.packageManager.getLaunchIntentForPackage("com.pinterest")
                            if (appIntent != null) {
                                context.startActivity(appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                true
                            } else false
                        }.getOrDefault(false)
                        if (!launched) {
                            browserController.openLinkInPersistentTab("https://www.pinterest.com/")
                            showEmbeddedBrowser = true
                        }
                    },
                    onBehance = {
                        showRefSideDock = false
                        val launched = runCatching {
                            val appIntent = context.packageManager.getLaunchIntentForPackage("com.behance.behance")
                            if (appIntent != null) {
                                context.startActivity(appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                true
                            } else false
                        }.getOrDefault(false)
                        if (!launched) {
                            browserController.openLinkInPersistentTab("https://www.behance.net/")
                            showEmbeddedBrowser = true
                        }
                    },
                    onGoogle = {
                        showRefSideDock = false
                        browserController.openLinkInPersistentTab("https://images.google.com/")
                        showEmbeddedBrowser = true
                    },
                    onOpenCustomSite = { site ->
                        showRefSideDock = false
                        browserController.openLinkInPersistentTab(site.url)
                        showEmbeddedBrowser = true
                    },
                    onAddCustomSite = {
                        showRefSideDock = false
                        showAddRefSiteDialog = true
                    },
                    onRemoveCustomSite = { site ->
                        val updated = customRefSites.filterNot { it.id == site.id }
                        customRefSites = updated
                        customizeStore.saveCustomRefSites(updated)
                    },
                    onClose = { showRefSideDock = false },
                )
            }
        }

        if (showAddRefSiteDialog) {
            AddCustomRefSiteDialog(
                onAdd = { name, rawUrl ->
                    val normalized = rawUrl.trim().let {
                        when {
                            it.startsWith("https://", true) || it.startsWith("http://", true) -> it
                            else -> "https://$it"
                        }
                    }
                    val finalName = name.trim().ifBlank { deriveRefSiteName(normalized) }
                    val existing = customRefSites.any { it.url.equals(normalized, ignoreCase = true) }
                    if (!existing) {
                        val updated = customRefSites + CustomRefSite(name = finalName, url = normalized)
                        customRefSites = updated
                        customizeStore.saveCustomRefSites(updated)
                    }
                    showAddRefSiteDialog = false
                    showRefSideDock = true
                    Toast.makeText(context, "$finalName added", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showAddRefSiteDialog = false },
            )
        }

        // Left slide-out Chats & Folders drawer (with Rename + Save to Folder + Delete)
        AnimatedVisibility(
            visible = showMenuDialog,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showMenuDialog = false },
                    ),
            )
        }
        AnimatedVisibility(
            visible = showMenuDialog,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it }),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            val tempCount = savedChats.count { it.folder.equals(TEMPORARY_FOLDER, ignoreCase = true) }
            val drawerBg = if (isDark) Color(0xFF141418) else Color(0xFFFFFFFF)
            val cardBg = if (isDark) Color(0xFF1F1F25) else Color(0xFFF3F4F6)
            val activeCardBg = if (isDark) Color(0xFF23252C) else Color(0xFFEFF1F5)
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 330.dp),
                shape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
                color = drawerBg,
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // ChatGPT-style Drawer Header: Title + Search + Theme
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (standaloneAgent == AgentKind.CHATGPT) "ChatGPT" else activeAgentLabel,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cardBg,
                                modifier = Modifier.size(36.dp).clickable {
                                    drawerSearchOpen = !drawerSearchOpen
                                    if (!drawerSearchOpen) drawerSearchQuery = ""
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Search, contentDescription = "Search chats", modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = cardBg,
                                modifier = Modifier.size(36.dp).clickable { onToggleTheme() },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                        contentDescription = "Toggle theme",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showMenuDialog = false },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (drawerSearchOpen) {
                        OutlinedTextField(
                            value = drawerSearchQuery,
                            onValueChange = { drawerSearchQuery = it },
                            placeholder = { Text("Search chats…", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, null, Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Clean ChatGPT-style Navigation Rows (Images, Library, Projects, All Chats)
                    @Composable
                    fun DrawerNavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) activeCardBg else Color.Transparent,
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (selected) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    label,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) chatGptBlue else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    DrawerNavItem(
                        icon = Icons.Outlined.PhotoLibrary,
                        label = "Images",
                        selected = showImagesHub,
                        onClick = {
                            showMenuDialog = false
                            showImagesHub = true
                        },
                    )
                    DrawerNavItem(
                        icon = Icons.Outlined.CollectionsBookmark,
                        label = "Library",
                        selected = showLibraryHub,
                        onClick = {
                            showMenuDialog = false
                            showLibraryHub = true
                        },
                    )
                    DrawerNavItem(
                        icon = Icons.Outlined.Tune,
                        label = "Customize",
                        selected = showCustomizeHub,
                        onClick = {
                            showMenuDialog = false
                            showCustomizeHub = true
                        },
                    )
                    DrawerNavItem(
                        icon = Icons.Outlined.Folder,
                        label = "Projects",
                        selected = drawerSection == "projects",
                        onClick = { drawerSection = if (drawerSection == "projects") "all" else "projects" },
                    )

                    // Clean ChatGPT-style vertical folder list when browsing Projects
                    if (drawerSection == "projects") {
                        val displayFolders = (folders + GALLERY_FOLDER).map { cleanFolderDisplayName(it) }.distinctBy { it.lowercase() }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            displayFolders.forEach { folder ->
                                val count = savedChats.count { it.folder.equals(folder, ignoreCase = true) }
                                val selectedFolder = folderFilter.equals(folder, ignoreCase = true)
                                val hasCustomLoc = store.loadFolderLocation(folder) != null
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedFolder) activeCardBg else Color.Transparent,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        folderFilter = if (selectedFolder) null else folder
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (selectedFolder) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (hasCustomLoc) "$folder" else folder,
                                            fontSize = 14.sp,
                                            fontWeight = if (selectedFolder) FontWeight.SemiBold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "$count",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    newFolderDraft = ""
                                    pendingNewFolderLocationUri = null
                                    showNewProjectFolderDialog = true
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Default.CreateNewFolder, null, Modifier.size(16.dp), tint = chatGptBlue)
                                    Text("New folder…", fontSize = 13.sp, color = chatGptBlue, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    DrawerNavItem(
                        icon = Icons.Outlined.DesktopWindows,
                        label = "Remote",
                        selected = showRemoteHub,
                        onClick = {
                            showMenuDialog = false
                            showRemoteHub = true
                        },
                    )
                    if (!drawerExploreExpanded) {
                        DrawerNavItem(
                            icon = Icons.Outlined.GridView,
                            label = "Explore",
                            selected = false,
                            onClick = { drawerExploreExpanded = true },
                        )
                    } else {
                        DrawerNavItem(
                            icon = Icons.Outlined.Schedule,
                            label = "Scheduled",
                            selected = showScheduledHub,
                            onClick = {
                                showMenuDialog = false
                                showScheduledHub = true
                            },
                        )
                        DrawerNavItem(
                            icon = Icons.Outlined.Extension,
                            label = "Plugins",
                            selected = showPluginsHub,
                            onClick = {
                                showMenuDialog = false
                                showPluginsHub = true
                            },
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    // Filtered chats grouped into Pinned / Chats / Archived
                    val q = drawerSearchQuery.trim()
                    val filteredAll = savedChats.filter { chat ->
                        val matchesQuery = q.isEmpty() ||
                            chat.title.contains(q, ignoreCase = true) ||
                            chat.messages.any { it.text.contains(q, ignoreCase = true) }
                        val matchesSection = when (drawerSection) {
                            "images" -> chat.folder.equals(GALLERY_FOLDER, ignoreCase = true) ||
                                chat.messages.any { m ->
                                    val lbl = m.attachmentLabel.orEmpty().lowercase(Locale.US)
                                    lbl.endsWith(".jpg") || lbl.endsWith(".jpeg") || lbl.endsWith(".png") || lbl.endsWith(".webp") || lbl.endsWith(".gif")
                                }
                            "library" -> !chat.folder.equals(TEMPORARY_FOLDER, ignoreCase = true) ||
                                chat.messages.any { it.isBookmarked || it.isPinned }
                            "projects" -> folderFilter == null || chat.folder.equals(folderFilter, ignoreCase = true)
                            else -> true
                        }
                        matchesQuery && matchesSection
                    }
                    val pinnedChats = filteredAll.filter { it.isPinned && !it.isArchived }
                    val regularChats = filteredAll.filter { !it.isPinned && !it.isArchived }
                    val archivedChats = filteredAll.filter { it.isArchived }

                    @Composable
                    fun DrawerChatRow(saved: SavedStandaloneChat, showBubbleIcon: Boolean = false) {
                        val isCurrent = saved.id == activeChatId
                        val cleanFolder = cleanFolderDisplayName(saved.folder)
                        var rowMenuOpen by remember(saved.id) { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) activeCardBg else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            if (activeChatId != saved.id) unlockedChatIds.clear()
                                            messages.clear()
                                            messages.addAll(saved.messages)
                                            activeChatId = saved.id
                                            activeChatFolder = cleanFolder
                                            isTemporaryChatMode = false
                                            store.saveActiveChatId(saved.id)
                                            showMenuDialog = false
                                            if (saved.isLocked && saved.id !in unlockedChatIds) {
                                                requestUnlockChat(saved.id, removeLock = false)
                                            }
                                        },
                                        onLongClick = { rowMenuOpen = true },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (showBubbleIcon) {
                                        Icon(
                                            Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Text(
                                        saved.title,
                                        fontSize = 15.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (saved.isLocked) {
                                        Icon(
                                            Icons.Outlined.Lock,
                                            contentDescription = "Locked",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(chatGptBlue),
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = rowMenuOpen,
                                onDismissRequest = { rowMenuOpen = false },
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(if (saved.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin, null, Modifier.size(18.dp), tint = if (saved.isPinned) chatGptBlue else MaterialTheme.colorScheme.onSurface) },
                                    text = { Text(if (saved.isPinned) "Unpin" else "Pin") },
                                    onClick = {
                                        rowMenuOpen = false
                                        savedChats = savedChats.map {
                                            if (it.id == saved.id) it.copy(isPinned = !it.isPinned) else it
                                        }
                                        store.saveChats(savedChats)
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp)) },
                                    text = { Text("Rename") },
                                    onClick = {
                                        rowMenuOpen = false
                                        renameTargetChat = saved
                                        renameDraft = saved.title
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, Modifier.size(18.dp)) },
                                    trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp)) },
                                    text = { Text("Add to project") },
                                    onClick = {
                                        rowMenuOpen = false
                                        moveFolderTargetChat = saved
                                        moveFolderDraft = ""
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(if (saved.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive, null, Modifier.size(18.dp)) },
                                    text = { Text(if (saved.isArchived) "Unarchive" else "Archive") },
                                    onClick = {
                                        rowMenuOpen = false
                                        savedChats = savedChats.map {
                                            if (it.id == saved.id) it.copy(isArchived = !it.isArchived) else it
                                        }
                                        store.saveChats(savedChats)
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(if (saved.isLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock, null, Modifier.size(18.dp), tint = if (saved.isLocked) chatGptBlue else MaterialTheme.colorScheme.onSurface) },
                                    text = { Text(if (saved.isLocked) "Unlock chat" else "Lock chat") },
                                    onClick = {
                                        rowMenuOpen = false
                                        if (saved.isLocked) requestUnlockChat(saved.id, removeLock = true)
                                        else lockChatById(saved.id)
                                    },
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Home, null, Modifier.size(18.dp)) },
                                    text = { Text("Add to home") },
                                    onClick = {
                                        rowMenuOpen = false
                                        pinChatToHomeScreen(context, saved.id, saved.title)
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error) },
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        rowMenuOpen = false
                                        savedChats = savedChats.filterNot { it.id == saved.id }
                                        store.saveChats(savedChats)
                                        store.removeLockPassword(saved.id)
                                        if (activeChatId == saved.id) startNewChat()
                                    },
                                )
                            }
                        }
                    }

                    if (pinnedChats.isEmpty() && regularChats.isEmpty() && archivedChats.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                "No chats found.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (pinnedChats.isNotEmpty()) {
                                item(key = "hdr_pinned") {
                                    Text(
                                        "Pinned",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 4.dp),
                                    )
                                }
                                val visiblePinned = if (showAllPinned || drawerSearchQuery.isNotBlank()) pinnedChats else pinnedChats.take(4)
                                items(visiblePinned, key = { "pin_${it.id}" }) { saved ->
                                    DrawerChatRow(saved, showBubbleIcon = true)
                                }
                                if (pinnedChats.size > 4 && drawerSearchQuery.isBlank()) {
                                    item(key = "pinned_toggle") {
                                        Text(
                                            text = if (showAllPinned) "Show less" else "Show more",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showAllPinned = !showAllPinned }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                            if (regularChats.isNotEmpty()) {
                                item(key = "hdr_chats") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Chats",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (tempCount > 0) {
                                            Text(
                                                "Clear Temp",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.clickable {
                                                    savedChats = savedChats.filterNot { it.folder.equals(TEMPORARY_FOLDER, ignoreCase = true) }
                                                    store.saveChats(savedChats)
                                                    if (activeChatFolder.equals(TEMPORARY_FOLDER, ignoreCase = true)) startNewChat()
                                                    Toast.makeText(context, "Temporary chats cleared", Toast.LENGTH_SHORT).show()
                                                },
                                            )
                                        }
                                    }
                                }
                                val visibleRegular = if (showAllChats || drawerSearchQuery.isNotBlank()) regularChats else regularChats.take(6)
                                items(visibleRegular, key = { it.id }) { saved ->
                                    DrawerChatRow(saved)
                                }
                                if (regularChats.size > 6 && drawerSearchQuery.isBlank()) {
                                    item(key = "chats_toggle") {
                                        Text(
                                            text = if (showAllChats) "Show less" else "See all…",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showAllChats = !showAllChats }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                            if (archivedChats.isNotEmpty()) {
                                item(key = "hdr_archived") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showArchivedChats = !showArchivedChats }
                                            .padding(start = 10.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "Archived (${archivedChats.size})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Icon(
                                            if (showArchivedChats) Icons.Default.Close else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            null,
                                            Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (showArchivedChats) {
                                    items(archivedChats, key = { "arch_${it.id}" }) { saved ->
                                        DrawerChatRow(saved)
                                    }
                                }
                            }
                        }
                    }

                    // Bottom ChatGPT-style footer bar: rounded blue "Chat" pill + avatar circle
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                startNewChat()
                                showMenuDialog = false
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = chatGptBlue,
                                contentColor = Color.White,
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Chat", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFD93025),
                            modifier = Modifier.size(40.dp).clickable {
                                showMenuDialog = false
                                showModelMenu = true
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("MH", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun detectChatAttachmentKind(file: File?, label: String, mime: String?): String {
    val cleanMime = mime.orEmpty().lowercase(Locale.US)
    val checkName = label.ifBlank { file?.name.orEmpty() }
    val ext = file?.extension?.lowercase(Locale.US).orEmpty()
    return when {
        cleanMime.startsWith("audio/") ||
            ext in setOf("m4a", "mp3", "wav", "ogg", "aac", "flac") ||
            VoiceNoteTranscriber.isAudioMeta(checkName, cleanMime) -> "audio"
        cleanMime.startsWith("image/") ||
            ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif") ||
            VoiceNoteTranscriber.isImageMeta(checkName, cleanMime) -> "image"
        cleanMime.startsWith("video/") ||
            ext in setOf("mp4", "mov", "webm", "mkv", "3gp", "avi", "m4v") ||
            VoiceNoteTranscriber.isVideoMeta(checkName, cleanMime) -> "video"
        else -> "file"
    }
}

private fun formatAttachmentSizeLabel(file: File): String {
    val bytes = file.length()
    return if (bytes >= 1024L * 1024L) {
        String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    } else {
        "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    }
}

private fun formatVideoDurationLabel(ms: Long): String {
    if (ms <= 0L) return ""
    val totalSec = (ms / 1000L).coerceAtLeast(1L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Composable
private fun ChatVideoThumbnailCard(
    videoFile: File,
    displayName: String,
    sizeLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var thumbState by remember(videoFile.absolutePath, videoFile.length()) {
        mutableStateOf<Pair<ImageBitmap?, Long>>(null to 0L)
    }
    LaunchedEffect(videoFile.absolutePath, videoFile.length()) {
        thumbState = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(videoFile.absolutePath)
                    val durationMs = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    frame?.asImageBitmap() to durationMs
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrDefault(null to 0L)
        }
    }
    val (frameBmp, durationMs) = thumbState
    val durationText = formatVideoDurationLabel(durationMs)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (frameBmp != null) {
            Image(
                bitmap = frameBmp,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f)),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Videocam,
                contentDescription = displayName,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(30.dp),
            )
        }
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play $displayName",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        if (durationText.isNotEmpty() || sizeLabel.isNotBlank()) {
            val badge = listOfNotNull(
                durationText.takeIf(String::isNotEmpty),
                sizeLabel.takeIf(String::isNotBlank),
            ).joinToString(" · ")
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.66f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp),
            ) {
                Text(
                    text = badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PendingAttachmentPreviewCard(
    kind: String,
    file: File?,
    label: String,
    audioPlaybackKey: String,
    surfaceColor: Color,
    accentColor: Color,
    onPreviewImage: (File) -> Unit,
    onPreviewVideo: (File) -> Unit,
    onPreviewAudio: (String, File) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sizeLabel = file?.let { formatAttachmentSizeLabel(it) }.orEmpty()

    when {
        kind == "audio" && file != null -> {
            InlineAudioPlayer(
                playbackKey = audioPlaybackKey,
                audioFile = file,
                displayName = label,
                sizeLabel = sizeLabel,
                onOpen = { onPreviewAudio(audioPlaybackKey, file) },
                onRemove = onRemove,
            )
        }
        kind == "image" && file != null -> {
            var thumbBmp by remember(file.absolutePath, file.length()) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(file.absolutePath, file.length()) {
                thumbBmp = withContext(Dispatchers.IO) {
                    runCatching {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, bounds)
                        var sample = 1
                        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                        while (maxDim / sample > 360) sample *= 2
                        BitmapFactory.decodeFile(
                            file.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sample },
                        )?.asImageBitmap()
                    }.getOrNull()
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = surfaceColor,
                border = BorderStroke(0.7.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPreviewImage(file) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.onSurface.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = thumbBmp
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(sizeLabel.takeIf(String::isNotBlank), "Tap to preview").joinToString(" · "),
                            fontSize = 11.sp,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove attachment",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        kind == "video" && file != null -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = surfaceColor,
                border = BorderStroke(0.7.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPreviewVideo(file) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ChatVideoThumbnailCard(
                        videoFile = file,
                        displayName = label,
                        sizeLabel = "",
                        modifier = Modifier.size(width = 86.dp, height = 58.dp),
                        onClick = { onPreviewVideo(file) },
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(sizeLabel.takeIf(String::isNotBlank), "Tap to play video").joinToString(" · "),
                            fontSize = 11.sp,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove attachment",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        else -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = surfaceColor,
                border = BorderStroke(0.7.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AttachFile, null, tint = accentColor, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (sizeLabel.isNotBlank()) {
                            Text(
                                text = sizeLabel,
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove attachment",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private const val CANVA_ANDROID_PACKAGE = "com.canva.editor"
private val CANVA_URL_REGEX = Regex("""https?://[^\s)\]>]+""")
private val CANVA_DESIGN_URL_ID_REGEX = Regex("""canva\.com/design/(DA[A-Za-z0-9_-]{6,})""", RegexOption.IGNORE_CASE)
private val CANVA_DESIGN_ID_REGEX = Regex("""\b(DA[A-Za-z0-9_-]{8,16})\b""")
private val CANVA_MEDIA_URL_ID_REGEX = Regex("""canva\.com/M/(M[A-Za-z0-9_-]{6,})""", RegexOption.IGNORE_CASE)

private enum class CanvaOpenResult {
    OPENED_IN_APP,
    APP_INSTALLED_UNSUPPORTED_LINK,
    APP_NOT_INSTALLED,
}

private fun isCanvaLink(url: String): Boolean {
    val host = runCatching { Uri.parse(url).host?.lowercase(Locale.US).orEmpty() }.getOrDefault("")
    return host == "canva.com" || host.endsWith(".canva.com") ||
        host == "canva.link" || host.endsWith(".canva.link")
}

private fun isCanvaAppInstalled(context: Context): Boolean = runCatching {
    context.packageManager.getPackageInfo(CANVA_ANDROID_PACKAGE, 0)
    true
}.getOrDefault(false)

private fun extractCanvaDesignId(urlOrText: String): String? =
    CANVA_DESIGN_URL_ID_REGEX.find(urlOrText)?.groupValues?.getOrNull(1)
        ?: CANVA_DESIGN_ID_REGEX.find(urlOrText)?.groupValues?.getOrNull(1)

private fun extractCanvaMediaId(urlOrText: String): String? =
    CANVA_MEDIA_URL_ID_REGEX.find(urlOrText)?.groupValues?.getOrNull(1)

private fun extractFirstCanvaActionTarget(text: String): Pair<String, String?>? {
    if (!text.contains("canva", ignoreCase = true) && !text.contains("canva.link", ignoreCase = true)) {
        return null
    }
    val urls = CANVA_URL_REGEX.findAll(text)
        .map { it.value.trimEnd('.', ',', ';', ')', ']', '"', '\'') }
        .filter(::isCanvaLink)
        .toList()
    val preferredUrl = urls.firstOrNull { it.contains("/design/", ignoreCase = true) }
        ?: urls.firstOrNull { it.contains("/M/", ignoreCase = true) }
        ?: urls.firstOrNull { it.contains("canva.link", ignoreCase = true) }
        ?: urls.firstOrNull()
    val designId = preferredUrl?.let { CANVA_DESIGN_URL_ID_REGEX.find(it)?.groupValues?.getOrNull(1) }
        ?: CANVA_DESIGN_ID_REGEX.find(text)?.groupValues?.getOrNull(1)
    return when {
        preferredUrl != null -> preferredUrl to designId
        designId != null -> "https://www.canva.com/design/$designId/edit" to designId
        else -> null
    }
}

private fun openUrlInCanvaApp(
    context: Context,
    url: String,
    fallbackDesignId: String? = null,
): CanvaOpenResult {
    if (!isCanvaAppInstalled(context)) {
        return CanvaOpenResult.APP_NOT_INSTALLED
    }
    val candidates = buildList {
        val id = extractCanvaDesignId(url) ?: fallbackDesignId
        if (!id.isNullOrBlank()) {
            add("https://www.canva.com/design/$id/edit")
        }
        val mediaId = extractCanvaMediaId(url)
        if (!mediaId.isNullOrBlank()) {
            add("https://www.canva.com/M/$mediaId")
        }
        val cleanNoQuery = url.substringBefore('?').substringBefore('#')
        if (cleanNoQuery.isNotBlank() && cleanNoQuery !in this) {
            add(cleanNoQuery)
        }
        if (url.isNotBlank() && url !in this) {
            add(url)
        }
    }
    for (candidate in candidates) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate)).apply {
            setPackage(CANVA_ANDROID_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return CanvaOpenResult.OPENED_IN_APP
    }
    return CanvaOpenResult.APP_INSTALLED_UNSUPPORTED_LINK
}

private val refSiteFaviconCache = android.util.LruCache<String, ImageBitmap>(40)

@Composable
private fun rememberRefSiteFavicon(context: Context, siteUrl: String): ImageBitmap? {
    val host = remember(siteUrl) {
        runCatching { Uri.parse(siteUrl).host?.lowercase(Locale.US)?.removePrefix("www.").orEmpty() }
            .getOrDefault("")
            .replace(Regex("[^a-z0-9.-]"), "")
    }
    var bmp by remember(host) { mutableStateOf(if (host.isNotBlank()) refSiteFaviconCache.get(host) else null) }
    LaunchedEffect(host) {
        if (host.isBlank() || bmp != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "ref_favicons").apply { mkdirs() }
            val cacheFile = File(dir, "$host.png")
            if (cacheFile.isFile && cacheFile.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(cacheFile.absolutePath)?.asImageBitmap() }
                    .getOrNull()
                    ?.also { return@withContext it }
            }
            runCatching {
                val faviconUrl = "https://www.google.com/s2/favicons?domain=$host&sz=128"
                val conn = (java.net.URL(faviconUrl).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    instanceFollowRedirects = true
                }
                try {
                    if (conn.responseCode in 200..299) {
                        val bytes = conn.inputStream.use { it.readBytes() }
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (decoded != null) {
                            cacheFile.outputStream().use { out ->
                                decoded.compress(Bitmap.CompressFormat.PNG, 95, out)
                            }
                            decoded.asImageBitmap()
                        } else null
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
        if (loaded != null) {
            refSiteFaviconCache.put(host, loaded)
            bmp = loaded
        }
    }
    return bmp
}

@Composable
private fun QuickRefSidePanel(
    surfaceColor: Color,
    accentColor: Color,
    customSites: List<CustomRefSite>,
    onUpload: () -> Unit,
    onPinterest: () -> Unit,
    onBehance: () -> Unit,
    onGoogle: () -> Unit,
    onOpenCustomSite: (CustomRefSite) -> Unit,
    onAddCustomSite: () -> Unit,
    onRemoveCustomSite: (CustomRefSite) -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        color = surfaceColor,
        border = BorderStroke(0.8.dp, colors.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 10.dp,
        modifier = Modifier.width(204.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Quick Ref",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                )
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
            QuickRefBrandRow(label = "Upload", onClick = onUpload) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.PhotoLibrary,
                            contentDescription = "Upload",
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            QuickRefBrandRow(label = "Pinterest", onClick = onPinterest) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE60023),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "P",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        )
                    }
                }
            }
            QuickRefBrandRow(label = "Behance", onClick = onBehance) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF1769FF),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Bē",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
            QuickRefBrandRow(label = "Google", onClick = onGoogle) {
                GoogleGLogoTile(sizeDp = 30)
            }

            if (customSites.isNotEmpty()) {
                HorizontalDivider(
                    color = colors.outlineVariant.copy(alpha = 0.3f),
                    modifier = Modifier.padding(vertical = 2.dp),
                )
                customSites.forEach { site ->
                    val favicon = rememberRefSiteFavicon(context, site.url)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenCustomSite(site) }
                            .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (favicon != null) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = Color.White,
                                border = BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f)),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Image(
                                    bitmap = favicon,
                                    contentDescription = site.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().padding(3.dp),
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = accentColor.copy(alpha = 0.2f),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = site.name.take(1).uppercase(Locale.US),
                                        color = accentColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Text(
                            text = site.name,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onRemoveCustomSite(site) },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove ${site.name}",
                                tint = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = colors.outlineVariant.copy(alpha = 0.3f),
                modifier = Modifier.padding(vertical = 2.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAddCustomSite)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.onSurface.copy(alpha = 0.1f),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add site",
                            tint = colors.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = "Add site",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                )
            }
        }
    }
}

@Composable
private fun QuickRefBrandRow(
    label: String,
    onClick: () -> Unit,
    badge: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        badge()
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomRefSiteDialog(
    onAdd: (name: String, url: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var urlDraft by remember { mutableStateOf("") }
    var nameDraft by remember { mutableStateOf("") }
    val suggestions = remember {
        listOf(
            "Dribbble" to "https://dribbble.com/",
            "Freepik" to "https://www.freepik.com/",
            "Unsplash" to "https://unsplash.com/",
            "Mobbin" to "https://mobbin.com/",
            "Figma" to "https://www.figma.com/community",
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add reference site", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Site logo is fetched automatically from its domain.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    suggestions.forEach { (label, presetUrl) ->
                        FilterChip(
                            selected = urlDraft.equals(presetUrl, ignoreCase = true),
                            onClick = {
                                nameDraft = label
                                urlDraft = presetUrl
                            },
                            label = { Text(label, fontSize = 12.sp) },
                        )
                    }
                }
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Website URL (e.g. dribbble.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Display name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = urlDraft.trim().contains('.'),
                onClick = { onAdd(nameDraft, urlDraft) },
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun CanvaDesignActionCard(
    canvaUrl: String,
    designId: String?,
    preferFresh: Boolean = false,
    onOpenApp: (resolvedUrl: String) -> Unit,
    onOpenBrowser: (resolvedUrl: String) -> Unit,
    onPreviewImage: (File) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val canvaIcon = remember(context) {
        runCatching {
            context.assets.open("plugin_icons/canva.png").use { input ->
                BitmapFactory.decodeStream(input)?.asImageBitmap()
            }
        }.getOrNull()
    }
    val mediaId = remember(canvaUrl) { extractCanvaMediaId(canvaUrl) }
    val previewKey = designId ?: mediaId ?: canvaUrl
    var previewState by remember(previewKey, preferFresh) { mutableStateOf<CanvaDesignPreview?>(null) }
    var loadingPreview by remember(previewKey, preferFresh) { mutableStateOf(true) }
    LaunchedEffect(previewKey, preferFresh) {
        loadingPreview = true
        previewState = CanvaMcpThumbnailFetcher.fetchPreview(
            context = context,
            designIdOrUrl = canvaUrl,
            fallbackDesignId = designId,
            preferFresh = preferFresh,
        )
        loadingPreview = false
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, Color(0xFF00C4CC).copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val preview = previewState
            if (preview != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 260.dp)
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable { onPreviewImage(preview.file) },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = preview.bitmap,
                        contentDescription = preview.title ?: "Canva design preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 260.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "Tap to zoom",
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            } else if (loadingPreview) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = Color(0xFF00C4CC),
                    trackColor = Color.Transparent,
                )
            }
            val resolvedTargetUrl = preview?.editUrl ?: canvaUrl
            val openTarget: () -> Unit = { onOpenApp(resolvedTargetUrl) }
            val subtitleText = when {
                !designId.isNullOrBlank() -> "Editable design • $designId"
                !mediaId.isNullOrBlank() -> "Generated image • $mediaId"
                else -> "Tap to edit in Canva app"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = openTarget)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (canvaIcon != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Image(
                            bitmap = canvaIcon,
                            contentDescription = "Canva",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF00C4CC),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Ca", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = preview?.title?.takeIf(String::isNotBlank) ?: "Open in Canva",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitleText,
                        fontSize = 11.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF00C4CC),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = openTarget),
                ) {
                    Text(
                        text = "Open App",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
                IconButton(
                    onClick = { onOpenBrowser(resolvedTargetUrl) },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Open in browser",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
