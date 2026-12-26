package com.jarves.mh.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.jarves.mh.model.Project
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val DRIVE_PREFS = "drive_backup_history"
private const val DRIVE_KEY_HISTORY = "history_json"

private data class DriveBackupEntry(
    val fileName: String,
    val summary: String,
    val sizeBytes: Long,
    val timestampMillis: Long,
)

private fun loadDriveHistory(context: Context): List<DriveBackupEntry> {
    val raw = context.getSharedPreferences(DRIVE_PREFS, Context.MODE_PRIVATE)
        .getString(DRIVE_KEY_HISTORY, null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            DriveBackupEntry(
                fileName = obj.optString("fileName"),
                summary = obj.optString("summary"),
                sizeBytes = obj.optLong("sizeBytes"),
                timestampMillis = obj.optLong("timestampMillis"),
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveDriveHistory(context: Context, entries: List<DriveBackupEntry>) {
    val arr = JSONArray()
    entries.take(20).forEach { e ->
        arr.put(
            JSONObject()
                .put("fileName", e.fileName)
                .put("summary", e.summary)
                .put("sizeBytes", e.sizeBytes)
                .put("timestampMillis", e.timestampMillis),
        )
    }
    context.getSharedPreferences(DRIVE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(DRIVE_KEY_HISTORY, arr.toString()).apply()
}

private fun folderSizeBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    var total = 0L
    dir.walkTopDown()
        .onEnter { it.name != "node_modules" && it.name != "build" && it.name != ".gradle" }
        .filter { it.isFile }
        .forEach { total += it.length() }
    return total
}

private fun formatDriveBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun buildBackupZip(
    context: Context,
    selectedProjects: List<Project>,
    includeChatGptChats: Boolean,
    outputFile: File,
): Long {
    var filesAdded = 0L
    ZipOutputStream(FileOutputStream(outputFile).buffered()).use { zos ->
        selectedProjects.forEach { project ->
            val projectDir = File(context.filesDir, "workspaces/${project.id}")
            if (!projectDir.exists()) return@forEach
            val safeFolder = project.name.replace(Regex("[^A-Za-z0-9._ -]"), "_").ifBlank { project.id }
            projectDir.walkTopDown()
                .onEnter { it.name != "node_modules" && it.name != "build" && it.name != ".gradle" }
                .filter { it.isFile }
                .forEach { file ->
                    val rel = file.relativeTo(projectDir).path
                    val entryName = "projects/$safeFolder/$rel"
                    runCatching {
                        zos.putNextEntry(ZipEntry(entryName))
                        file.inputStream().buffered().use { it.copyTo(zos) }
                        zos.closeEntry()
                        filesAdded++
                    }
                }
        }
        if (includeChatGptChats) {
            val prefsFile = File(context.applicationInfo.dataDir, "shared_prefs/standalone_chatgpt_chats.xml")
            if (prefsFile.isFile) {
                runCatching {
                    zos.putNextEntry(ZipEntry("chatgpt_chats/standalone_chatgpt_chats.xml"))
                    prefsFile.inputStream().buffered().use { it.copyTo(zos) }
                    zos.closeEntry()
                    filesAdded++
                }
            }
            val audioDir = File(context.filesDir, "standalone_audio")
            if (audioDir.exists()) {
                audioDir.listFiles()?.filter { it.isFile }?.forEach { audio ->
                    runCatching {
                        zos.putNextEntry(ZipEntry("chatgpt_chats/audio/${audio.name}"))
                        audio.inputStream().buffered().use { it.copyTo(zos) }
                        zos.closeEntry()
                        filesAdded++
                    }
                }
            }
        }
    }
    return filesAdded
}

@Composable
internal fun GoogleDriveScreen(
    projects: List<Project>,
    onImportZip: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedIds = remember { mutableStateMapOf<String, Boolean>() }
    val projectSizes = remember { mutableStateMapOf<String, Long>() }
    var includeChatGptChats by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingZipFile by remember { mutableStateOf<File?>(null) }
    var pendingZipName by remember { mutableStateOf("") }
    var pendingSummary by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(loadDriveHistory(context)) }

    LaunchedEffect(projects) {
        projects.forEach { p ->
            if (!selectedIds.containsKey(p.id)) selectedIds[p.id] = false
        }
        withContext(Dispatchers.IO) {
            projects.forEach { p ->
                val size = folderSizeBytes(File(context.filesDir, "workspaces/${p.id}"))
                projectSizes[p.id] = size
            }
        }
    }

    // Native Android CreateDocument picker shows ALL signed-in Gmail Google Drive accounts!
    val saveToDriveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { destUri ->
        val src = pendingZipFile
        pendingZipFile = null
        if (destUri == null || src == null || !src.isFile) {
            src?.delete()
            isWorking = false
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        src.inputStream().buffered().use { it.copyTo(out) }
                    } ?: return@runCatching false
                    true
                }.getOrDefault(false)
            }
            val size = src.length()
            src.delete()
            isWorking = false
            if (saved) {
                val entry = DriveBackupEntry(
                    fileName = pendingZipName,
                    summary = pendingSummary,
                    sizeBytes = size,
                    timestampMillis = System.currentTimeMillis(),
                )
                history = (listOf(entry) + history).take(20)
                saveDriveHistory(context, history)
                statusMessage = "Saved $pendingZipName (${formatDriveBytes(size)}) to Google Drive"
                Toast.makeText(context, statusMessage, Toast.LENGTH_LONG).show()
            } else {
                statusMessage = "Could not write backup file to selected destination."
                Toast.makeText(context, statusMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Restore ZIP directly from Google Drive picker
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportZip(uri)
            Toast.makeText(context, "Importing backup ZIP from Google Drive…", Toast.LENGTH_LONG).show()
        }
    }

    fun startBackup(shareDirectlyToDriveApp: Boolean) {
        val chosenProjects = projects.filter { selectedIds[it.id] == true }
        if (chosenProjects.isEmpty() && !includeChatGptChats) {
            Toast.makeText(context, "Select at least one project or ChatGPT chats", Toast.LENGTH_SHORT).show()
            return
        }
        isWorking = true
        statusMessage = "Preparing backup ZIP…"
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val zipName = "MH-Backup-$stamp.zip"
        val summary = buildString {
            append("${chosenProjects.size} project(s)")
            if (includeChatGptChats) append(" + ChatGPT chats")
        }
        scope.launch {
            val outDir = File(context.cacheDir, "camera").apply { mkdirs() }
            val outFile = File(outDir, zipName)
            val count = withContext(Dispatchers.IO) {
                runCatching { buildBackupZip(context, chosenProjects, includeChatGptChats, outFile) }.getOrDefault(0L)
            }
            if (count <= 0L || !outFile.isFile) {
                isWorking = false
                statusMessage = "No files found to back up."
                outFile.delete()
                return@launch
            }
            if (shareDirectlyToDriveApp) {
                isWorking = false
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", outFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    val hasDrive = runCatching { context.packageManager.getPackageInfo("com.google.android.apps.docs", 0) }.isSuccess
                    if (hasDrive) setPackage("com.google.android.apps.docs")
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Save to Google Drive"))
                }.onFailure {
                    Toast.makeText(context, "Could not open Google Drive", Toast.LENGTH_SHORT).show()
                }
                val entry = DriveBackupEntry(zipName, summary, outFile.length(), System.currentTimeMillis())
                history = (listOf(entry) + history).take(20)
                saveDriveHistory(context, history)
                statusMessage = "Opened Google Drive share for $zipName (${formatDriveBytes(outFile.length())})"
            } else {
                pendingZipFile = outFile
                pendingZipName = zipName
                pendingSummary = summary
                statusMessage = "Pick your Gmail Google Drive account & folder…"
                saveToDriveLauncher.launch(zipName)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Google Drive Backup", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Choose any signed-in Gmail Drive with free space",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = {
                val launch = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.docs")
                if (launch != null) {
                    runCatching { context.startActivity(launch) }
                } else {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://drive.google.com"))) }
                }
            }) {
                Icon(Icons.Default.OpenInNew, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open Drive", fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                enabled = !isWorking,
                onClick = { startBackup(shareDirectlyToDriveApp = false) },
                modifier = Modifier.weight(1f),
            ) {
                if (isWorking) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Default.CloudUpload, null, Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Save to Drive", maxLines = 1)
            }
            OutlinedButton(
                enabled = !isWorking,
                onClick = { startBackup(shareDirectlyToDriveApp = true) },
            ) {
                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Drive App", maxLines = 1, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            enabled = !isWorking,
            onClick = { restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.CloudDownload, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restore project ZIP from Google Drive")
        }

        statusMessage?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(msg, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Select items to back up", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row {
                TextButton(onClick = {
                    projects.forEach { selectedIds[it.id] = true }
                    includeChatGptChats = true
                }) { Text("All", fontSize = 12.sp) }
                TextButton(onClick = {
                    projects.forEach { selectedIds[it.id] = false }
                    includeChatGptChats = false
                }) { Text("None", fontSize = 12.sp) }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "chatgpt-chats") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().clickable { includeChatGptChats = !includeChatGptChats },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = includeChatGptChats, onCheckedChange = { includeChatGptChats = it })
                        Column(Modifier.weight(1f)) {
                            Text("ChatGPT Saved & Temp Chats", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Includes folders & recorded voice messages", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            items(projects, key = { it.id }) { project ->
                val checked = selectedIds[project.id] == true
                val size = projectSizes[project.id]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth().clickable { selectedIds[project.id] = !checked },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { selectedIds[project.id] = it })
                        Icon(Icons.Default.Folder, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(project.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (size != null) formatDriveBytes(size) else "Calculating…",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (history.isNotEmpty()) {
                item(key = "history-header") {
                    Spacer(Modifier.height(6.dp))
                    Text("Recent Drive Backups", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                items(history, key = { "${it.fileName}-${it.timestampMillis}" }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.CloudDone, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(entry.fileName, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val time = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(entry.timestampMillis))
                                Text("${entry.summary} · ${formatDriveBytes(entry.sizeBytes)} · $time", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
