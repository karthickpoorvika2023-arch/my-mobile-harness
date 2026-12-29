package com.jarves.mh.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val LIB_PREFS = "standalone_chatgpt_chats"
private const val LIB_KEY_META = "library_meta_json"
private const val LIB_KEY_FOLDERS = "library_folders_json"
private const val LIB_KEY_TRASH = "library_trash_json"
private const val LIB_TRASH_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L

internal enum class LibraryItemType(val label: String) {
    IMAGES("Images"),
    SLIDES("Slides"),
    SHEETS("Sheets"),
    SITES("Sites"),
    PDFS("PDFs"),
    FOLDERS("Folders"),
    PLACES("Places"),
    PRODUCTS("Products"),
}

internal enum class LibraryOwnership(val label: String) {
    OWNED_BY_YOU("Owned by you"),
    SHARED_WITH_YOU("Shared with you"),
}

internal data class LibraryItem(
    val id: String,
    val path: String,
    val title: String,
    val type: LibraryItemType,
    val mime: String,
    val updatedAt: Long,
    val isFavorite: Boolean = false,
    val folderId: String? = null,
    val ownership: LibraryOwnership = LibraryOwnership.OWNED_BY_YOU,
    val deletedAt: Long? = null,
)

internal data class LibraryFolder(
    val id: String,
    val name: String,
    val updatedAt: Long,
    val isFavorite: Boolean = false,
    val ownership: LibraryOwnership = LibraryOwnership.OWNED_BY_YOU,
    val deletedAt: Long? = null,
)

private val LibraryThumbCache = LruCache<String, ImageBitmap>(64)

private fun libraryIconFor(type: LibraryItemType): ImageVector = when (type) {
    LibraryItemType.IMAGES -> Icons.Outlined.Image
    LibraryItemType.SLIDES -> Icons.Outlined.Slideshow
    LibraryItemType.SHEETS -> Icons.Outlined.TableChart
    LibraryItemType.SITES -> Icons.Outlined.Dashboard
    LibraryItemType.PDFS -> Icons.Outlined.PictureAsPdf
    LibraryItemType.FOLDERS -> Icons.Outlined.Folder
    LibraryItemType.PLACES -> Icons.Outlined.Place
    LibraryItemType.PRODUCTS -> Icons.Outlined.ShoppingBag
}

private fun detectLibraryType(fileName: String, mime: String = ""): LibraryItemType {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
    return when {
        mime.startsWith("image/", true) || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") -> LibraryItemType.IMAGES
        mime.contains("pdf", true) || ext == "pdf" -> LibraryItemType.PDFS
        ext in setOf("ppt", "pptx", "key", "odp") -> LibraryItemType.SLIDES
        ext in setOf("xls", "xlsx", "csv", "tsv", "ods") -> LibraryItemType.SHEETS
        ext in setOf("html", "htm", "url") -> LibraryItemType.SITES
        else -> LibraryItemType.IMAGES
    }
}

private fun detectMimeForFile(file: File): String = when (file.extension.lowercase(Locale.US)) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "pdf" -> "application/pdf"
    "csv" -> "text/csv"
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    "txt", "md" -> "text/plain"
    else -> "application/octet-stream"
}

private fun formatLibraryDate(millis: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - millis).coerceAtLeast(0L)
    val mins = diff / 60_000L
    if (mins < 1L) return "Just now"
    if (mins < 60L) return "$mins ${if (mins == 1L) "minute" else "minutes"} ago"
    val calNow = Calendar.getInstance()
    val calThen = Calendar.getInstance().apply { timeInMillis = millis }
    if (calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR) &&
        calNow.get(Calendar.DAY_OF_YEAR) == calThen.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Today"
    }
    val days = diff / (24L * 60L * 60L * 1000L)
    if (days in 1L..6L) return "$days ${if (days == 1L) "day" else "days"} ago"
    if (days in 7L..29L) {
        val wks = days / 7L
        return "$wks ${if (wks == 1L) "week" else "weeks"} ago"
    }
    val fmt = if (calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR)) "MMMM d" else "MMM d, yyyy"
    return SimpleDateFormat(fmt, Locale.getDefault()).format(Date(millis))
}

private fun cleanLibraryTitle(file: File): String {
    val base = file.nameWithoutExtension
    return base.replace(Regex("^style_[a-z0-9_]+_"), "Style ")
        .replace(Regex("^img_hub_\\d+"), "Uploaded Image")
        .replace(Regex("^img_prompt_\\d+"), "Prompt Image")
        .replace('_', ' ')
        .trim()
        .ifBlank { file.name }
}

private object ChatGptLibraryStore {
    private fun prefs(context: Context) = context.getSharedPreferences(LIB_PREFS, Context.MODE_PRIVATE)

    fun libraryDir(context: Context): File =
        File(context.filesDir, "workspaces/standalone-chat/library").apply { mkdirs() }

    private fun loadMetaMap(context: Context): MutableMap<String, JSONObject> {
        val raw = prefs(context).getString(LIB_KEY_META, null) ?: return mutableMapOf()
        val map = mutableMapOf<String, JSONObject>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val path = o.optString("path").takeIf(String::isNotBlank) ?: continue
                map[path] = o
            }
        }
        return map
    }

    private fun saveMetaMap(context: Context, map: Map<String, JSONObject>) {
        val arr = JSONArray()
        map.values.forEach(arr::put)
        prefs(context).edit().putString(LIB_KEY_META, arr.toString()).apply()
    }

    fun loadFolders(context: Context): List<LibraryFolder> {
        val raw = prefs(context).getString(LIB_KEY_FOLDERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name").trim().takeIf(String::isNotBlank) ?: return@mapNotNull null
                LibraryFolder(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    name = name,
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    isFavorite = o.optBoolean("isFavorite", false),
                    ownership = runCatching { LibraryOwnership.valueOf(o.optString("ownership")) }
                        .getOrDefault(LibraryOwnership.OWNED_BY_YOU),
                    deletedAt = o.optLong("deletedAt", -1L).takeIf { it > 0L },
                )
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun saveFolders(context: Context, folders: List<LibraryFolder>) {
        val arr = JSONArray()
        folders.forEach { f ->
            arr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("updatedAt", f.updatedAt)
                    .put("isFavorite", f.isFavorite)
                    .put("ownership", f.ownership.name)
                    .put("deletedAt", f.deletedAt ?: -1L),
            )
        }
        prefs(context).edit().putString(LIB_KEY_FOLDERS, arr.toString()).apply()
    }

    fun createFolder(context: Context, name: String): List<LibraryFolder> {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return loadFolders(context)
        val existing = loadFolders(context)
        val next = listOf(
            LibraryFolder(
                id = UUID.randomUUID().toString(),
                name = clean,
                updatedAt = System.currentTimeMillis(),
            ),
        ) + existing
        saveFolders(context, next)
        return next
    }

    fun loadAllItems(context: Context): List<LibraryItem> {
        val now = System.currentTimeMillis()
        val metaMap = loadMetaMap(context)
        var metaChanged = false

        // Auto-purge trashed items older than 30 days
        val iter = metaMap.iterator()
        while (iter.hasNext()) {
            val (path, o) = iter.next()
            val delAt = o.optLong("deletedAt", -1L)
            if (delAt > 0L && now - delAt >= LIB_TRASH_RETENTION_MS) {
                runCatching { File(path).delete() }
                iter.remove()
                metaChanged = true
            }
        }
        if (metaChanged) saveMetaMap(context, metaMap)

        val myImagesTitles = ChatGptMyImagesStore.load(context).associate { it.path to it.title }
        val candidates = mutableListOf<File>()
        val attachDir = File(context.filesDir, "workspaces/standalone-chat/attachments")
        if (attachDir.isDirectory) {
            candidates += attachDir.listFiles().orEmpty().filter { f ->
                f.isFile &&
                    !f.name.startsWith("mask_") &&
                    !f.name.startsWith("tmp_") &&
                    f.extension.lowercase(Locale.US) !in setOf("m4a", "mp3", "wav", "ogg", "aac", "flac")
            }
        }
        val libDir = libraryDir(context)
        if (libDir.isDirectory) {
            candidates += libDir.listFiles().orEmpty().filter { it.isFile }
        }

        val items = candidates
            .distinctBy { it.absolutePath }
            .map { file ->
                val meta = metaMap[file.absolutePath]
                val savedTitle = meta?.optString("title")?.takeIf(String::isNotBlank)
                val myImgTitle = myImagesTitles[file.absolutePath]?.takeIf {
                    it.isNotBlank() && it != file.nameWithoutExtension
                }
                val title = savedTitle ?: myImgTitle ?: cleanLibraryTitle(file)
                val mime = meta?.optString("mime")?.takeIf(String::isNotBlank) ?: detectMimeForFile(file)
                val type = meta?.optString("type")?.takeIf(String::isNotBlank)?.let {
                    runCatching { LibraryItemType.valueOf(it) }.getOrNull()
                } ?: detectLibraryType(file.name, mime)
                val ownership = meta?.optString("ownership")?.takeIf(String::isNotBlank)?.let {
                    runCatching { LibraryOwnership.valueOf(it) }.getOrNull()
                } ?: LibraryOwnership.OWNED_BY_YOU
                LibraryItem(
                    id = meta?.optString("id")?.takeIf(String::isNotBlank) ?: file.absolutePath,
                    path = file.absolutePath,
                    title = title,
                    type = type,
                    mime = mime,
                    updatedAt = meta?.optLong("updatedAt", -1L)?.takeIf { it > 0L } ?: file.lastModified(),
                    isFavorite = meta?.optBoolean("isFavorite", false) == true,
                    folderId = meta?.optString("folderId")?.takeIf(String::isNotBlank),
                    ownership = ownership,
                    deletedAt = meta?.optLong("deletedAt", -1L)?.takeIf { it > 0L },
                )
            }
            .sortedByDescending { it.updatedAt }
        return items
    }

    fun updateItemMeta(context: Context, item: LibraryItem) {
        val map = loadMetaMap(context)
        map[item.path] = JSONObject()
            .put("id", item.id)
            .put("path", item.path)
            .put("title", item.title)
            .put("type", item.type.name)
            .put("mime", item.mime)
            .put("updatedAt", item.updatedAt)
            .put("isFavorite", item.isFavorite)
            .put("folderId", item.folderId.orEmpty())
            .put("ownership", item.ownership.name)
            .put("deletedAt", item.deletedAt ?: -1L)
        saveMetaMap(context, map)
    }

    fun toggleFavorite(context: Context, item: LibraryItem) {
        updateItemMeta(context, item.copy(isFavorite = !item.isFavorite))
    }

    fun moveToTrash(context: Context, items: Collection<LibraryItem>) {
        val now = System.currentTimeMillis()
        val map = loadMetaMap(context)
        items.forEach { item ->
            map[item.path] = JSONObject()
                .put("id", item.id)
                .put("path", item.path)
                .put("title", item.title)
                .put("type", item.type.name)
                .put("mime", item.mime)
                .put("updatedAt", item.updatedAt)
                .put("isFavorite", item.isFavorite)
                .put("folderId", item.folderId.orEmpty())
                .put("ownership", item.ownership.name)
                .put("deletedAt", now)
        }
        saveMetaMap(context, map)
    }

    fun restoreFromTrash(context: Context, items: Collection<LibraryItem>) {
        val map = loadMetaMap(context)
        items.forEach { item ->
            map[item.path] = JSONObject()
                .put("id", item.id)
                .put("path", item.path)
                .put("title", item.title)
                .put("type", item.type.name)
                .put("mime", item.mime)
                .put("updatedAt", System.currentTimeMillis())
                .put("isFavorite", item.isFavorite)
                .put("folderId", item.folderId.orEmpty())
                .put("ownership", item.ownership.name)
                .put("deletedAt", -1L)
        }
        saveMetaMap(context, map)
    }

    fun deleteForever(context: Context, items: Collection<LibraryItem>) {
        val map = loadMetaMap(context)
        items.forEach { item ->
            runCatching { File(item.path).delete() }
            map.remove(item.path)
        }
        saveMetaMap(context, map)
    }

    fun moveToFolder(context: Context, item: LibraryItem, folderId: String?) {
        updateItemMeta(context, item.copy(folderId = folderId, updatedAt = System.currentTimeMillis()))
    }

    fun importUri(context: Context, uri: Uri, targetFolderId: String?): LibraryItem? = runCatching {
        val cr = context.contentResolver
        val displayName = cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }?.trim().orEmpty().ifBlank { "file_${System.currentTimeMillis()}" }
        val mime = cr.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val dest = File(libraryDir(context), "${System.currentTimeMillis()}_$safeName")
        cr.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        if (!dest.isFile || dest.length() == 0L) return@runCatching null
        val item = LibraryItem(
            id = UUID.randomUUID().toString(),
            path = dest.absolutePath,
            title = displayName.substringBeforeLast('.').ifBlank { displayName },
            type = detectLibraryType(displayName, mime),
            mime = mime,
            updatedAt = System.currentTimeMillis(),
            folderId = targetFolderId,
        )
        updateItemMeta(context, item)
        item
    }.getOrNull()

    fun saveToDownloads(context: Context, item: LibraryItem): Boolean = runCatching {
        val src = File(item.path)
        if (!src.isFile) return@runCatching false
        val fileName = "${item.title.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(50)}.${src.extension.ifBlank { "bin" }}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, item.mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MH-Library")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                src.inputStream().use { inp -> inp.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } else {
            val dlDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MH-Library").apply { mkdirs() }
            src.copyTo(File(dlDir, fileName), overwrite = true)
            true
        }
    }.getOrDefault(false)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatGptLibraryDialog(
    onDismiss: () -> Unit,
    onAddFileToChat: (file: File, mime: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf("suggested") } // "suggested" | "favorites" | "all"
    var isGridView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFolderId by remember { mutableStateOf<String?>(null) }
    var showTrashScreen by remember { mutableStateOf(false) }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderDraft by remember { mutableStateOf("") }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    var isSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    var appliedTypeFilters by remember { mutableStateOf(setOf<LibraryItemType>()) }
    var appliedOwnershipFilters by remember { mutableStateOf(setOf<LibraryOwnership>()) }
    var draftTypeFilters by remember { mutableStateOf(setOf<LibraryItemType>()) }
    var draftOwnershipFilters by remember { mutableStateOf(setOf<LibraryOwnership>()) }

    var allItems by remember { mutableStateOf(ChatGptLibraryStore.loadAllItems(context)) }
    var folders by remember { mutableStateOf(ChatGptLibraryStore.loadFolders(context)) }
    var previewItem by remember { mutableStateOf<LibraryItem?>(null) }
    var moveFolderItem by remember { mutableStateOf<LibraryItem?>(null) }

    fun refresh() {
        allItems = ChatGptLibraryStore.loadAllItems(context)
        folders = ChatGptLibraryStore.loadFolders(context)
    }

    val uploadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            var count = 0
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    if (ChatGptLibraryStore.importUri(context, uri, activeFolderId) != null) count++
                }
            }
            refresh()
            if (count > 0) {
                Toast.makeText(context, "$count file(s) uploaded to Library", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val activeItems = remember(allItems) { allItems.filter { it.deletedAt == null } }
    val trashedItems = remember(allItems) { allItems.filter { it.deletedAt != null }.sortedByDescending { it.deletedAt ?: 0L } }
    val activeFolders = remember(folders) { folders.filter { it.deletedAt == null } }
    val currentFolder = remember(activeFolders, activeFolderId) { activeFolders.firstOrNull { it.id == activeFolderId } }

    val filteredItems = remember(activeItems, activeTab, searchQuery, appliedTypeFilters, appliedOwnershipFilters, activeFolderId) {
        val q = searchQuery.trim()
        activeItems.filter { item ->
            val tabOk = when {
                activeFolderId != null -> item.folderId == activeFolderId
                activeTab == "favorites" -> item.isFavorite
                else -> true
            }
            val typeOk = appliedTypeFilters.isEmpty() || item.type in appliedTypeFilters
            val ownerOk = appliedOwnershipFilters.isEmpty() || item.ownership in appliedOwnershipFilters
            val searchOk = q.isEmpty() || item.title.contains(q, true) || item.type.label.contains(q, true)
            tabOk && typeOk && ownerOk && searchOk
        }.let { list ->
            if (activeTab == "suggested" && activeFolderId == null) {
                list.sortedWith(compareByDescending<LibraryItem> { it.isFavorite }.thenByDescending { it.updatedAt })
            } else list
        }
    }

    val visibleFolders = remember(activeFolders, activeTab, searchQuery, appliedTypeFilters, appliedOwnershipFilters, activeFolderId) {
        if (activeTab != "all" || activeFolderId != null) emptyList()
        else {
            val q = searchQuery.trim()
            val showByType = appliedTypeFilters.isEmpty() || LibraryItemType.FOLDERS in appliedTypeFilters
            if (!showByType) emptyList()
            else activeFolders.filter { f ->
                val ownerOk = appliedOwnershipFilters.isEmpty() || f.ownership in appliedOwnershipFilters
                val searchOk = q.isEmpty() || f.name.contains(q, true)
                ownerOk && searchOk
            }
        }
    }

    Dialog(
        onDismissRequest = {
            when {
                showTrashScreen -> showTrashScreen = false
                isSelectMode -> { isSelectMode = false; selectedIds = emptySet() }
                activeFolderId != null -> activeFolderId = null
                else -> onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BackHandler {
            when {
                showFiltersSheet -> showFiltersSheet = false
                showTrashScreen -> showTrashScreen = false
                isSelectMode -> { isSelectMode = false; selectedIds = emptySet() }
                activeFolderId != null -> activeFolderId = null
                else -> onDismiss()
            }
        }

        val bg = MaterialTheme.colorScheme.background
        val surface = MaterialTheme.colorScheme.surface
        val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
        val onBg = MaterialTheme.colorScheme.onBackground
        val onMuted = MaterialTheme.colorScheme.onSurfaceVariant

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (showTrashScreen) {
                // Recently deleted / Trash screen (screenshot 1000130340.jpg)
                Column(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = surface,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .size(44.dp)
                                .align(Alignment.CenterStart)
                                .clickable { showTrashScreen = false },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = onBg, modifier = Modifier.size(20.dp))
                            }
                        }
                        Text(
                            text = "Recently deleted",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onBg,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    // Info card with "Delete all" button
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = surface,
                        border = BorderStroke(1.dp, onBg.copy(alpha = 0.1f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Restore files you've recently deleted. Files are deleted forever after 30 days.",
                                fontSize = 14.sp,
                                color = onMuted,
                                lineHeight = 20.sp,
                            )
                            val canDeleteAll = trashedItems.isNotEmpty()
                            OutlinedButton(
                                onClick = { if (canDeleteAll) showDeleteAllConfirm = true },
                                enabled = canDeleteAll,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (canDeleteAll) Color(0xFFEF4444).copy(alpha = 0.7f) else Color(0xFFEF4444).copy(alpha = 0.35f),
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFEF4444),
                                    disabledContentColor = onMuted.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                            ) {
                                Text("Delete all", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                    }

                    if (trashedItems.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = surfaceVar.copy(alpha = 0.6f),
                                    modifier = Modifier.size(56.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Description, null, tint = onBg, modifier = Modifier.size(26.dp))
                                    }
                                }
                                Text(
                                    text = "No recently deleted files",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBg,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(trashedItems, key = { it.path }) { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    LibraryItemThumbnail(item = item, sizeDp = 48)
                                    Column(Modifier.weight(1f)) {
                                        Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = onBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Deleted ${formatLibraryDate(item.deletedAt ?: item.updatedAt)}", fontSize = 12.sp, color = onMuted)
                                    }
                                    IconButton(
                                        onClick = {
                                            ChatGptLibraryStore.restoreFromTrash(context, listOf(item))
                                            refresh()
                                            Toast.makeText(context, "Restored", Toast.LENGTH_SHORT).show()
                                        },
                                    ) {
                                        Icon(Icons.Outlined.RestoreFromTrash, "Restore", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = {
                                            ChatGptLibraryStore.deleteForever(context, listOf(item))
                                            refresh()
                                        },
                                    ) {
                                        Icon(Icons.Outlined.Delete, "Delete forever", tint = Color(0xFFEF4444))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Main Library Hub (Suggested / Favorites / All / Folder)
                Column(Modifier.fillMaxSize()) {
                    // Header bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = surface,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .size(44.dp)
                                .align(Alignment.CenterStart)
                                .clickable {
                                    when {
                                        isSelectMode -> { isSelectMode = false; selectedIds = emptySet() }
                                        activeFolderId != null -> activeFolderId = null
                                        else -> onDismiss()
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSelectMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (isSelectMode) "Cancel" else "Back",
                                    tint = onBg,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Text(
                            text = when {
                                isSelectMode -> if (selectedIds.isEmpty()) "Select items" else "${selectedIds.size} selected"
                                currentFolder != null -> currentFolder.name
                                else -> "Library"
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onBg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 96.dp),
                        )

                        // Top-right action pill
                        if (isSelectMode) {
                            Surface(
                                shape = CircleShape,
                                color = surface,
                                shadowElevation = 2.dp,
                                border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                                modifier = Modifier.align(Alignment.CenterEnd),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = selectedIds.isNotEmpty(),
                                        onClick = {
                                            val chosen = activeItems.filter { it.id in selectedIds }
                                            ChatGptLibraryStore.moveToTrash(context, chosen)
                                            selectedIds = emptySet()
                                            isSelectMode = false
                                            refresh()
                                            Toast.makeText(context, "Moved ${chosen.size} item(s) to Trash", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(Icons.Outlined.Delete, "Delete", tint = if (selectedIds.isNotEmpty()) onBg else onMuted.copy(alpha = 0.45f), modifier = Modifier.size(21.dp))
                                    }
                                    IconButton(
                                        enabled = selectedIds.isNotEmpty(),
                                        onClick = {
                                            val chosen = activeItems.filter { it.id in selectedIds }
                                            scope.launch {
                                                val savedCount = withContext(Dispatchers.IO) {
                                                    chosen.count { ChatGptLibraryStore.saveToDownloads(context, it) }
                                                }
                                                Toast.makeText(context, "Saved $savedCount file(s) to Downloads/MH-Library", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(Icons.Outlined.FileDownload, "Download", tint = if (selectedIds.isNotEmpty()) onBg else onMuted.copy(alpha = 0.45f), modifier = Modifier.size(21.dp))
                                    }
                                }
                            }
                        } else {
                            Box(Modifier.align(Alignment.CenterEnd)) {
                                Surface(
                                    shape = CircleShape,
                                    color = surface,
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (activeTab != "all" || activeFolderId != null) {
                                            Box {
                                                IconButton(
                                                    onClick = { showAddMenu = true },
                                                    modifier = Modifier.size(44.dp),
                                                ) {
                                                    Icon(Icons.Default.Add, "Add", tint = onBg, modifier = Modifier.size(22.dp))
                                                }
                                                LibraryAddDropdown(
                                                    expanded = showAddMenu,
                                                    onDismiss = { showAddMenu = false },
                                                    onUploadFiles = {
                                                        showAddMenu = false
                                                        uploadLauncher.launch(arrayOf("*/*"))
                                                    },
                                                    onNewFolder = {
                                                        showAddMenu = false
                                                        newFolderDraft = ""
                                                        showNewFolderDialog = true
                                                    },
                                                )
                                            }
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { showOverflowMenu = true },
                                                modifier = Modifier.size(44.dp),
                                            ) {
                                                Icon(Icons.Default.MoreVert, "More", tint = onBg, modifier = Modifier.size(20.dp))
                                            }
                                            DropdownMenu(
                                                expanded = showOverflowMenu,
                                                onDismissRequest = { showOverflowMenu = false },
                                            ) {
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            if (isGridView) Icons.AutoMirrored.Outlined.FormatListBulleted else Icons.Outlined.GridView,
                                                            null,
                                                        )
                                                    },
                                                    text = { Text(if (isGridView) "View as list" else "View as grid") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        isGridView = !isGridView
                                                    },
                                                )
                                                if (isGridView) {
                                                    DropdownMenuItem(
                                                        leadingIcon = { Icon(Icons.Outlined.FilterList, null) },
                                                        text = {
                                                            val count = appliedTypeFilters.size + appliedOwnershipFilters.size
                                                            Text(if (count > 0) "Filter ($count)" else "Filter")
                                                        },
                                                        onClick = {
                                                            showOverflowMenu = false
                                                            draftTypeFilters = appliedTypeFilters
                                                            draftOwnershipFilters = appliedOwnershipFilters
                                                            showFiltersSheet = true
                                                        },
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Outlined.CheckCircle, null) },
                                                    text = { Text("Select") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        isSelectMode = true
                                                        selectedIds = emptySet()
                                                    },
                                                )
                                                HorizontalDivider()
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                                                    text = { Text("Trash") },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        showTrashScreen = true
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Tabs row: Suggested / Favorites / All
                    if (activeFolderId == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf("suggested" to "Suggested", "favorites" to "Favorites", "all" to "All").forEach { (id, label) ->
                                val selected = activeTab == id
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (selected) onBg.copy(alpha = 0.08f) else Color.Transparent,
                                    modifier = Modifier.clickable {
                                        activeTab = id
                                        selectedIds = emptySet()
                                    },
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) onBg else onMuted,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Content area
                    if (activeTab == "favorites" && filteredItems.isEmpty() && !isSelectMode) {
                        // Exact Favorites empty state (screenshot 1000130333.jpg)
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = surfaceVar.copy(alpha = 0.6f),
                                    modifier = Modifier.size(56.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.BookmarkBorder, null, tint = onBg, modifier = Modifier.size(26.dp))
                                    }
                                }
                                Text("Save your favorites", fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = onBg)
                                Text(
                                    "Items you add to Favorites will appear here.",
                                    fontSize = 14.sp,
                                    color = onMuted,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else if (filteredItems.isEmpty() && visibleFolders.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.Folder, null, tint = onMuted.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
                                Text(
                                    text = if (searchQuery.isNotBlank() || appliedTypeFilters.isNotEmpty()) {
                                        "No matching items"
                                    } else {
                                        "Your Library is empty"
                                    },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onMuted,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isGridView) 12.dp else 10.dp),
                        ) {
                            if (visibleFolders.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Folders",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onBg,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                                    )
                                }
                                items(visibleFolders, key = { "folder:${it.id}" }) { folder ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { activeFolderId = folder.id }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = surfaceVar.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.Folder, null, tint = onBg, modifier = Modifier.size(24.dp))
                                            }
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(folder.name, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = onBg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(formatLibraryDate(folder.updatedAt), fontSize = 13.sp, color = onMuted)
                                        }
                                    }
                                }
                            }

                            if (visibleFolders.isNotEmpty() && filteredItems.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Items",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onBg,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                                    )
                                }
                            }

                            if (isGridView) {
                                items(filteredItems.chunked(2)) { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        pair.forEach { item ->
                                            val isSelected = item.id in selectedIds
                                            LibraryGridCard(
                                                item = item,
                                                isSelectMode = isSelectMode,
                                                isSelected = isSelected,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    if (isSelectMode) {
                                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                                    } else {
                                                        previewItem = item
                                                    }
                                                },
                                                onLongClick = {
                                                    if (!isSelectMode) {
                                                        isSelectMode = true
                                                        selectedIds = setOf(item.id)
                                                    }
                                                },
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(filteredItems, key = { it.path }) { item ->
                                    val isSelected = item.id in selectedIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = {
                                                    if (isSelectMode) {
                                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                                    } else {
                                                        previewItem = item
                                                    }
                                                },
                                                onLongClick = {
                                                    if (!isSelectMode) {
                                                        isSelectMode = true
                                                        selectedIds = setOf(item.id)
                                                    }
                                                },
                                            )
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        LibraryItemThumbnail(item = item, sizeDp = 50)
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = onBg,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = formatLibraryDate(item.updatedAt),
                                                fontSize = 13.sp,
                                                color = onMuted,
                                            )
                                        }
                                        if (isSelectMode) {
                                            LibraryCheckCircle(selected = isSelected)
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    ChatGptLibraryStore.toggleFavorite(context, item)
                                                    refresh()
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (item.isFavorite) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = "Favorite",
                                                    tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else onMuted.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar: either "Add to chat" (Select mode) or "Search Space" (+ optional circular + on All tab)
                    if (isSelectMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primary else surface,
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clickable(enabled = selectedIds.isNotEmpty()) {
                                        val first = activeItems.firstOrNull { it.id in selectedIds } ?: return@clickable
                                        val f = File(first.path)
                                        if (f.isFile) {
                                            onAddFileToChat(f, first.mime)
                                        }
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = null,
                                        tint = if (selectedIds.isNotEmpty()) Color.White else onMuted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedIds.size > 1) "Add to chat (${selectedIds.size})" else "Add to chat",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selectedIds.isNotEmpty()) Color.White else onMuted,
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = surface,
                                shadowElevation = 3.dp,
                                border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                                modifier = Modifier.weight(1f).height(52.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = onBg, modifier = Modifier.size(22.dp))
                                    Box(
                                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text("Search Space", fontSize = 16.sp, color = onMuted)
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = onBg, fontSize = 16.sp, textAlign = TextAlign.Start),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Clear",
                                            tint = onMuted,
                                            modifier = Modifier.size(18.dp).clickable { searchQuery = "" },
                                        )
                                    }
                                }
                            }

                            if (activeTab == "all" && activeFolderId == null) {
                                Box {
                                    Surface(
                                        shape = CircleShape,
                                        color = surface,
                                        shadowElevation = 3.dp,
                                        border = BorderStroke(1.dp, onBg.copy(alpha = 0.08f)),
                                        modifier = Modifier.size(52.dp).clickable { showAddMenu = true },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Add, contentDescription = "Add", tint = onBg, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                    LibraryAddDropdown(
                                        expanded = showAddMenu,
                                        onDismiss = { showAddMenu = false },
                                        onUploadFiles = {
                                            showAddMenu = false
                                            uploadLauncher.launch(arrayOf("*/*"))
                                        },
                                        onNewFolder = {
                                            showAddMenu = false
                                            newFolderDraft = ""
                                            showNewFolderDialog = true
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filters bottom sheet overlay (screenshot 1000130338.jpg)
            if (showFiltersSheet) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable { showFiltersSheet = false },
                ) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        color = surface,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clickable(enabled = false) {},
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                                Text(
                                    text = "Filters",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBg,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = onBg,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .align(Alignment.CenterEnd)
                                        .clickable {
                                            appliedTypeFilters = draftTypeFilters
                                            appliedOwnershipFilters = draftOwnershipFilters
                                            showFiltersSheet = false
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, "Apply filters", tint = surface, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Text("Type", fontSize = 14.sp, color = onMuted, modifier = Modifier.padding(vertical = 6.dp))
                            LibraryItemType.entries.forEach { type ->
                                val selected = type in draftTypeFilters
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                                        .clickable {
                                            draftTypeFilters = if (selected) draftTypeFilters - type else draftTypeFilters + type
                                        }
                                        .padding(horizontal = 6.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Icon(libraryIconFor(type), null, tint = if (selected) MaterialTheme.colorScheme.primary else onBg, modifier = Modifier.size(22.dp))
                                    Text(type.label, fontSize = 16.sp, color = onBg, modifier = Modifier.weight(1f))
                                    if (selected) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text("Ownership", fontSize = 14.sp, color = onMuted, modifier = Modifier.padding(vertical = 6.dp))
                            LibraryOwnership.entries.forEach { owner ->
                                val selected = owner in draftOwnershipFilters
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                                        .clickable {
                                            draftOwnershipFilters = if (selected) draftOwnershipFilters - owner else draftOwnershipFilters + owner
                                        }
                                        .padding(horizontal = 6.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Icon(
                                        if (owner == LibraryOwnership.OWNED_BY_YOU) Icons.Outlined.Person else Icons.Outlined.Group,
                                        null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else onBg,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(owner.label, fontSize = 16.sp, color = onBg, modifier = Modifier.weight(1f))
                                    if (selected) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (draftTypeFilters.isNotEmpty() || draftOwnershipFilters.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        draftTypeFilters = emptySet()
                                        draftOwnershipFilters = emptySet()
                                    },
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp),
                                ) {
                                    Text("Clear all filters")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // New folder dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New folder") },
            text = {
                OutlinedTextField(
                    value = newFolderDraft,
                    onValueChange = { newFolderDraft = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newFolderDraft.isNotBlank()) {
                            ChatGptLibraryStore.createFolder(context, newFolderDraft)
                            refresh()
                            activeTab = "all"
                            activeFolderId = null
                        }
                        showNewFolderDialog = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Confirm permanently delete all in Trash
    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = { Text("Delete all files?") },
            text = { Text("All ${trashedItems.size} file(s) in Recently deleted will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        ChatGptLibraryStore.deleteForever(context, trashedItems)
                        refresh()
                        showDeleteAllConfirm = false
                        Toast.makeText(context, "Trash emptied", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Delete all", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) { Text("Cancel") }
            },
        )
    }

    // Move item to folder dialog
    moveFolderItem?.let { item ->
        AlertDialog(
            onDismissRequest = { moveFolderItem = null },
            title = { Text("Move to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            ChatGptLibraryStore.moveToFolder(context, item, null)
                            refresh()
                            moveFolderItem = null
                        },
                    ) { Text("Library root (no folder)") }
                    activeFolders.forEach { folder ->
                        TextButton(
                            onClick = {
                                ChatGptLibraryStore.moveToFolder(context, item, folder.id)
                                refresh()
                                moveFolderItem = null
                            },
                        ) {
                            Icon(Icons.Outlined.Folder, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(folder.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveFolderItem = null }) { Text("Close") }
            },
        )
    }

    // Fullscreen preview for an item
    previewItem?.let { item ->
        var fullBmp by remember(item.path) { mutableStateOf<ImageBitmap?>(null) }
        val isImg = item.type == LibraryItemType.IMAGES
        LaunchedEffect(item.path) {
            if (!isImg) return@LaunchedEffect
            fullBmp = withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(item.path, bounds)
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 2048) sample *= 2
                    BitmapFactory.decodeFile(item.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                }.getOrNull()
            }
        }
        Dialog(
            onDismissRequest = { previewItem = null },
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
                            text = item.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                ChatGptLibraryStore.toggleFavorite(context, item)
                                val updated = item.copy(isFavorite = !item.isFavorite)
                                previewItem = updated
                                refresh()
                            },
                        ) {
                            Icon(
                                if (item.isFavorite) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                                "Favorite",
                                tint = if (item.isFavorite) Color(0xFF60A5FA) else Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                previewItem = null
                                moveFolderItem = item
                            },
                        ) {
                            Icon(Icons.Outlined.Folder, "Move to folder", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { ChatGptLibraryStore.saveToDownloads(context, item) }
                                    Toast.makeText(
                                        context,
                                        if (ok) "Saved to Downloads/MH-Library" else "Download failed",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.FileDownload, "Download", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                ChatGptLibraryStore.moveToTrash(context, listOf(item))
                                previewItem = null
                                refresh()
                                Toast.makeText(context, "Moved to Trash", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(Icons.Outlined.Delete, "Move to Trash", tint = Color(0xFFF87171))
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp).clickable { previewItem = null },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                        val bmp = fullBmp
                        if (isImg && bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = item.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(libraryIconFor(item.type), null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(64.dp))
                                Text(item.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                Text(formatLibraryDate(item.updatedAt), color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Button(
                            onClick = {
                                val f = File(item.path)
                                previewItem = null
                                if (f.isFile) onAddFileToChat(f, item.mime)
                            },
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add to chat", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryAddDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onUploadFiles: () -> Unit,
    onNewFolder: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.FileUpload, null) },
            text = { Text("Upload files") },
            onClick = onUploadFiles,
        )
        DropdownMenuItem(
            leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null) },
            text = { Text("New folder") },
            onClick = onNewFolder,
        )
    }
}

@Composable
private fun LibraryCheckCircle(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(
                width = 1.6.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun LibraryItemThumbnail(
    item: LibraryItem,
    sizeDp: Int,
) {
    var bmp by remember(item.path) { mutableStateOf(LibraryThumbCache.get(item.path)) }
    val isImg = item.type == LibraryItemType.IMAGES
    LaunchedEffect(item.path) {
        if (!isImg || bmp != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(item.path, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 240) sample *= 2
                BitmapFactory.decodeFile(item.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
        if (loaded != null) {
            LibraryThumbCache.put(item.path, loaded)
            bmp = loaded
        }
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
        modifier = Modifier.size(sizeDp.dp),
    ) {
        val img = bmp
        if (isImg && img != null) {
            Image(
                bitmap = img,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = libraryIconFor(item.type),
                    contentDescription = item.type.label,
                    tint = if (item.type == LibraryItemType.PDFS) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size((sizeDp * 0.48f).dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryGridCard(
    item: LibraryItem,
    isSelectMode: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    var bmp by remember(item.path) { mutableStateOf(LibraryThumbCache.get(item.path)) }
    val isImg = item.type == LibraryItemType.IMAGES
    LaunchedEffect(item.path) {
        if (!isImg || bmp != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(item.path, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 480) sample *= 2
                BitmapFactory.decodeFile(item.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
        if (loaded != null) {
            LibraryThumbCache.put(item.path, loaded)
            bmp = loaded
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp),
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        val img = bmp
        if (isImg && img != null) {
            Image(
                bitmap = img,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(1.dp))
                Icon(
                    imageVector = libraryIconFor(item.type),
                    contentDescription = item.type.label,
                    tint = if (item.type == LibraryItemType.PDFS) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(34.dp).align(Alignment.CenterHorizontally),
                )
                Column {
                    Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.type.label.dropLastWhile { it == 's' }.uppercase(Locale.US), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (isSelectMode) {
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                LibraryCheckCircle(selected = isSelected)
            }
        } else if (item.isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Bookmark, null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
    }
}
