package com.jarves.mh.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class ChatPluginSpec(
    val id: String,
    val name: String,
    val description: String,
    val accentColor: Color,
)

val BUILT_IN_CHAT_PLUGINS = listOf(
    ChatPluginSpec("web_search", "Web Search", "Search live web facts and links", Color(0xFF0EA5E9)),
    ChatPluginSpec("image_studio", "Image Studio", "Generate & edit styled portraits", Color(0xFF10B981)),
    ChatPluginSpec("voice_assistant", "Voice Assistant", "Tamil & English voice replies", Color(0xFF8B5CF6)),
    ChatPluginSpec("code_runner", "Code Helper", "Write, explain & debug code", Color(0xFFF59E0B)),
    ChatPluginSpec("drive_sync", "Drive Sync", "Save & reference Google Drive files", Color(0xFF3B82F6)),
    ChatPluginSpec("notes_bridge", "Notes Bridge", "Turn messages into saved notes", Color(0xFFEC4899)),
)

val CHAT_PERSONALITY_OPTIONS = listOf(
    "Default" to "Balanced, clear, helpful replies",
    "Friendly" to "Warm, casual, encouraging tone",
    "Concise" to "Short, direct answers with no fluff",
    "Tutor" to "Step-by-step teaching with examples",
    "Tamil Expert" to "Natural, fluent Tamil explanations",
    "Coder" to "Technical, precise code-first responses",
)

data class MemoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class VaultPasswordEntry(
    val id: String = UUID.randomUUID().toString(),
    val site: String,
    val username: String,
    val secret: String,
)

data class ScheduledTaskEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val prompt: String,
    val timeLabel: String,
    val repeatLabel: String,
    val enabled: Boolean = true,
)

class ChatGptCustomizeStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEnabledPluginIds(): Set<String> {
        val saved = prefs.getStringSet(KEY_PLUGINS, null)
        return saved?.toSet() ?: setOf("web_search", "image_studio", "voice_assistant")
    }

    fun saveEnabledPluginIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_PLUGINS, ids.toSet()).apply()
    }

    fun loadPersonality(): String =
        prefs.getString(KEY_PERSONALITY, "Default")?.takeIf(String::isNotBlank) ?: "Default"

    fun savePersonality(name: String) {
        prefs.edit().putString(KEY_PERSONALITY, name).apply()
    }

    fun loadMemories(): List<MemoryEntry> {
        val raw = prefs.getString(KEY_MEMORIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val text = obj.optString("text").trim()
                if (text.isEmpty()) return@mapNotNull null
                MemoryEntry(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    text = text,
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMemories(items: List<MemoryEntry>) {
        val arr = JSONArray()
        items.forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("text", m.text).put("updatedAt", m.updatedAt))
        }
        prefs.edit().putString(KEY_MEMORIES, arr.toString()).apply()
    }

    fun loadConnectorValue(key: String): String =
        prefs.getString("conn_$key", "")?.trim().orEmpty()

    fun saveConnectorValue(key: String, value: String) {
        if (value.isBlank()) prefs.edit().remove("conn_$key").apply()
        else prefs.edit().putString("conn_$key", value.trim()).apply()
    }

    fun loadPasswords(): List<VaultPasswordEntry> {
        val raw = prefs.getString(KEY_PASSWORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val site = obj.optString("site").trim()
                if (site.isEmpty()) return@mapNotNull null
                VaultPasswordEntry(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    site = site,
                    username = obj.optString("username").trim(),
                    secret = obj.optString("secret"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePasswords(items: List<VaultPasswordEntry>) {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("site", p.site)
                    .put("username", p.username)
                    .put("secret", p.secret),
            )
        }
        prefs.edit().putString(KEY_PASSWORDS, arr.toString()).apply()
    }

    fun loadScheduledTasks(): List<ScheduledTaskEntry> {
        val raw = prefs.getString(KEY_SCHEDULED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                val prompt = obj.optString("prompt").trim()
                if (title.isEmpty() && prompt.isEmpty()) return@mapNotNull null
                ScheduledTaskEntry(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = title.ifBlank { prompt.take(28) },
                    prompt = prompt,
                    timeLabel = obj.optString("timeLabel", "09:00 AM"),
                    repeatLabel = obj.optString("repeatLabel", "Daily"),
                    enabled = obj.optBoolean("enabled", true),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveScheduledTasks(items: List<ScheduledTaskEntry>) {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("prompt", t.prompt)
                    .put("timeLabel", t.timeLabel)
                    .put("repeatLabel", t.repeatLabel)
                    .put("enabled", t.enabled),
            )
        }
        prefs.edit().putString(KEY_SCHEDULED, arr.toString()).apply()
    }

    fun loadRemoteEnabled(): Boolean = prefs.getBoolean(KEY_REMOTE_ENABLED, false)
    fun saveRemoteEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_REMOTE_ENABLED, enabled).apply() }

    fun loadRemoteHostUrl(): String = prefs.getString(KEY_REMOTE_URL, "")?.trim().orEmpty()
    fun saveRemoteHostUrl(url: String) { prefs.edit().putString(KEY_REMOTE_URL, url.trim()).apply() }

    fun buildContextPrefix(): String {
        val personality = loadPersonality()
        val memories = loadMemories()
        val location = loadConnectorValue("location")
        val parts = mutableListOf<String>()
        if (personality != "Default") {
            val desc = CHAT_PERSONALITY_OPTIONS.firstOrNull { it.first == personality }?.second.orEmpty()
            parts += "Preferred style/personality: $personality ($desc)."
        }
        if (memories.isNotEmpty()) {
            parts += "Remembered user preferences:\n" + memories.take(12).joinToString("\n") { "- ${it.text}" }
        }
        if (location.isNotBlank()) {
            parts += "User location context: $location."
        }
        return if (parts.isEmpty()) "" else "[Customize Context]\n" + parts.joinToString("\n") + "\n\n"
    }

    companion object {
        private const val PREFS_NAME = "cgpt_customize_prefs"
        private const val KEY_PLUGINS = "enabled_plugins"
        private const val KEY_PERSONALITY = "personality"
        private const val KEY_MEMORIES = "memories_json"
        private const val KEY_PASSWORDS = "vault_passwords_json"
        private const val KEY_SCHEDULED = "scheduled_tasks_json"
        private const val KEY_REMOTE_ENABLED = "remote_enabled"
        private const val KEY_REMOTE_URL = "remote_url"
    }
}

private fun formatMemoryAge(memories: List<MemoryEntry>): String {
    val latest = memories.maxOfOrNull { it.updatedAt } ?: return "Not set"
    val diffDays = ((System.currentTimeMillis() - latest) / 86_400_000L).coerceAtLeast(0L)
    return when {
        diffDays == 0L -> "Today"
        diffDays == 1L -> "Yesterday"
        else -> "$diffDays days ago"
    }
}

/**
 * Fullscreen ChatGPT-style Customize screen matching screenshot 1000130464.jpg:
 * - Card 1: Plugins (count), Memory (relative age), Personality (mode)
 * - Card 2: Email, Calendar, Contacts, Passwords (count)
 * - Card 3: Location
 */
@Composable
fun ChatGptCustomizeDialog(
    store: ChatGptCustomizeStore,
    onDismiss: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val pageBg = if (isDark) Color(0xFF0E0E10) else Color(0xFFF6F6F8)
    val cardBg = if (isDark) Color(0xFF1C1C20) else Color.White
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    var enabledPlugins by remember { mutableStateOf(store.loadEnabledPluginIds()) }
    var memories by remember { mutableStateOf(store.loadMemories()) }
    var personality by remember { mutableStateOf(store.loadPersonality()) }
    var passwords by remember { mutableStateOf(store.loadPasswords()) }
    var emailValue by remember { mutableStateOf(store.loadConnectorValue("email")) }
    var calendarValue by remember { mutableStateOf(store.loadConnectorValue("calendar")) }
    var contactsValue by remember { mutableStateOf(store.loadConnectorValue("contacts")) }
    var locationValue by remember { mutableStateOf(store.loadConnectorValue("location")) }

    var showPlugins by remember { mutableStateOf(false) }
    var showMemory by remember { mutableStateOf(false) }
    var showPersonality by remember { mutableStateOf(false) }
    var showPasswords by remember { mutableStateOf(false) }
    var editingConnector by remember { mutableStateOf<Triple<String, String, String>?>(null) } // key, label, hint

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBg)
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            // Top bar with circular Back button & centered Customize title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = "Customize",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Card Group 1: Plugins, Memory, Personality
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(0.8.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        CustomizeRowItem(
                            icon = Icons.Outlined.Extension,
                            iconTint = Color(0xFF10B981),
                            label = "Plugins",
                            valueText = "${enabledPlugins.size} added",
                            valueAccent = false,
                            onClick = { showPlugins = true },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.MenuBook,
                            iconTint = Color(0xFFF59E0B),
                            label = "Memory",
                            valueText = formatMemoryAge(memories),
                            valueAccent = false,
                            onClick = { showMemory = true },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.SentimentSatisfied,
                            iconTint = Color(0xFF38BDF8),
                            label = "Personality",
                            valueText = personality,
                            valueAccent = false,
                            onClick = { showPersonality = true },
                        )
                    }
                }

                // Card Group 2: Email, Calendar, Contacts, Passwords
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(0.8.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        CustomizeRowItem(
                            icon = Icons.Outlined.Email,
                            iconTint = Color(0xFF9CA3AF),
                            label = "Email",
                            valueText = if (emailValue.isBlank()) "Connect" else "Connected",
                            valueAccent = emailValue.isBlank(),
                            onClick = { editingConnector = Triple("email", "Email", "you@gmail.com") },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.CalendarToday,
                            iconTint = Color(0xFF60A5FA),
                            label = "Calendar",
                            valueText = if (calendarValue.isBlank()) "Connect" else "Connected",
                            valueAccent = calendarValue.isBlank(),
                            onClick = { editingConnector = Triple("calendar", "Calendar", "Calendar name or sync note") },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.Person,
                            iconTint = Color(0xFF2563EB),
                            label = "Contacts",
                            valueText = if (contactsValue.isBlank()) "Connect" else "Connected",
                            valueAccent = contactsValue.isBlank(),
                            onClick = { editingConnector = Triple("contacts", "Contacts", "Contacts group or label") },
                        )
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        CustomizeRowItem(
                            icon = Icons.Outlined.Lock,
                            iconTint = Color(0xFF9333EA),
                            label = "Passwords",
                            valueText = if (passwords.size == 1) "1 item" else "${passwords.size} items",
                            valueAccent = false,
                            onClick = { showPasswords = true },
                        )
                    }
                }

                // Card Group 3: Location
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(0.8.dp, dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CustomizeRowItem(
                        icon = Icons.Outlined.LocationOn,
                        iconTint = Color(0xFF22C55E),
                        label = "Location",
                        valueText = if (locationValue.isBlank()) "Connect" else locationValue,
                        valueAccent = locationValue.isBlank(),
                        onClick = { editingConnector = Triple("location", "Location", "e.g. Chennai, Tamil Nadu") },
                    )
                }
            }
        }
    }

    if (showPlugins) {
        ChatGptPluginsDialog(
            enabledIds = enabledPlugins,
            onToggle = { id ->
                val next = if (id in enabledPlugins) enabledPlugins - id else enabledPlugins + id
                enabledPlugins = next
                store.saveEnabledPluginIds(next)
            },
            onDismiss = { showPlugins = false },
        )
    }

    if (showMemory) {
        MemoryManagerDialog(
            memories = memories,
            onUpdate = { next ->
                memories = next
                store.saveMemories(next)
            },
            onDismiss = { showMemory = false },
        )
    }

    if (showPersonality) {
        PersonalityPickerDialog(
            selected = personality,
            onSelect = { next ->
                personality = next
                store.savePersonality(next)
                showPersonality = false
            },
            onDismiss = { showPersonality = false },
        )
    }

    if (showPasswords) {
        VaultPasswordsDialog(
            items = passwords,
            onUpdate = { next ->
                passwords = next
                store.savePasswords(next)
            },
            onDismiss = { showPasswords = false },
        )
    }

    editingConnector?.let { (key, label, hint) ->
        val current = when (key) {
            "email" -> emailValue
            "calendar" -> calendarValue
            "contacts" -> contactsValue
            "location" -> locationValue
            else -> ""
        }
        var draft by remember(key, current) { mutableStateOf(current) }
        AlertDialog(
            onDismissRequest = { editingConnector = null },
            title = { Text("Connect $label") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(hint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val saved = draft.trim()
                    store.saveConnectorValue(key, saved)
                    when (key) {
                        "email" -> emailValue = saved
                        "calendar" -> calendarValue = saved
                        "contacts" -> contactsValue = saved
                        "location" -> locationValue = saved
                    }
                    editingConnector = null
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (current.isNotBlank()) {
                        TextButton(onClick = {
                            store.saveConnectorValue(key, "")
                            when (key) {
                                "email" -> emailValue = ""
                                "calendar" -> calendarValue = ""
                                "contacts" -> contactsValue = ""
                                "location" -> locationValue = ""
                            }
                            editingConnector = null
                        }) { Text("Disconnect", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { editingConnector = null }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun CustomizeRowItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    valueText: String,
    valueAccent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = valueText,
            fontSize = 14.sp,
            fontWeight = if (valueAccent) FontWeight.Medium else FontWeight.Normal,
            color = if (valueAccent) Color(0xFF2563EB) else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun ChatGptPluginsDialog(
    enabledIds: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Extension, null, tint = Color(0xFF10B981))
                Text("Plugins (${enabledIds.size} added)")
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(BUILT_IN_CHAT_PLUGINS, key = { it.id }) { plugin ->
                    val enabled = plugin.id in enabledIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth().clickable { onToggle(plugin.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(plugin.accentColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Extension, null, tint = plugin.accentColor, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(plugin.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(plugin.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = enabled, onCheckedChange = { onToggle(plugin.id) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
private fun MemoryManagerDialog(
    memories: List<MemoryEntry>,
    onUpdate: (List<MemoryEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("e.g. Reply in Tamil by default", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    IconButton(
                        enabled = draft.isNotBlank(),
                        onClick = {
                            onUpdate(listOf(MemoryEntry(text = draft.trim())) + memories)
                            draft = ""
                        },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add memory")
                    }
                }
                if (memories.isEmpty()) {
                    Text(
                        "No memories yet. Add facts or preferences you want ChatGPT to remember.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(memories, key = { it.id }) { m ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(m.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { onUpdate(memories.filterNot { it.id == m.id }) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun PersonalityPickerDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Personality") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CHAT_PERSONALITY_OPTIONS.forEach { (name, desc) ->
                    val isSelected = name == selected
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(name) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun VaultPasswordsDialog(
    items: List<VaultPasswordEntry>,
    onUpdate: (List<VaultPasswordEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var siteDraft by remember { mutableStateOf("") }
    var userDraft by remember { mutableStateOf("") }
    var secretDraft by remember { mutableStateOf("") }
    var revealIds by remember { mutableStateOf(emptySet<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Passwords (${items.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = siteDraft,
                    onValueChange = { siteDraft = it },
                    label = { Text("Site / App") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = userDraft,
                    onValueChange = { userDraft = it },
                    label = { Text("Username / Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = secretDraft,
                        onValueChange = { secretDraft = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        enabled = siteDraft.isNotBlank() && secretDraft.isNotBlank(),
                        onClick = {
                            onUpdate(
                                listOf(
                                    VaultPasswordEntry(
                                        site = siteDraft.trim(),
                                        username = userDraft.trim(),
                                        secret = secretDraft,
                                    ),
                                ) + items,
                            )
                            siteDraft = ""
                            userDraft = ""
                            secretDraft = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) { Text("Add") }
                }
                if (items.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(items, key = { it.id }) { p ->
                            val revealed = p.id in revealIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.site, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        if (p.username.isNotBlank()) {
                                            Text(p.username, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(if (revealed) p.secret else "••••••••", fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            revealIds = if (revealed) revealIds - p.id else revealIds + p.id
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            null,
                                            Modifier.size(16.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(p.secret))
                                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onUpdate(items.filterNot { it.id == p.id }) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun ChatGptScheduledDialog(
    store: ChatGptCustomizeStore,
    onRunPromptNow: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tasks by remember { mutableStateOf(store.loadScheduledTasks()) }
    var titleDraft by remember { mutableStateOf("") }
    var promptDraft by remember { mutableStateOf("") }
    var timeDraft by remember { mutableStateOf("09:00 AM") }
    var repeatDraft by remember { mutableStateOf("Daily") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                Text("Scheduled")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    label = { Text("Prompt to run") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = timeDraft,
                        onValueChange = { timeDraft = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = repeatDraft,
                        onValueChange = { repeatDraft = it },
                        label = { Text("Repeat") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
                Button(
                    enabled = promptDraft.isNotBlank(),
                    onClick = {
                        val entry = ScheduledTaskEntry(
                            title = titleDraft.trim().ifBlank { promptDraft.trim().take(28) },
                            prompt = promptDraft.trim(),
                            timeLabel = timeDraft.trim().ifBlank { "09:00 AM" },
                            repeatLabel = repeatDraft.trim().ifBlank { "Daily" },
                        )
                        val next = listOf(entry) + tasks
                        tasks = next
                        store.saveScheduledTasks(next)
                        titleDraft = ""
                        promptDraft = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add scheduled task")
                }

                if (tasks.isEmpty()) {
                    Text(
                        "No scheduled prompts yet. Add one above or tap Run anytime.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(tasks, key = { it.id }) { task ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(task.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text(
                                            "${task.timeLabel} · ${task.repeatLabel}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(task.prompt, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(
                                        onClick = {
                                            onDismiss()
                                            onRunPromptNow(task.prompt)
                                        },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, "Run now", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Switch(
                                        checked = task.enabled,
                                        onCheckedChange = { checked ->
                                            val next = tasks.map { if (it.id == task.id) it.copy(enabled = checked) else it }
                                            tasks = next
                                            store.saveScheduledTasks(next)
                                        },
                                    )
                                    IconButton(
                                        onClick = {
                                            val next = tasks.filterNot { it.id == task.id }
                                            tasks = next
                                            store.saveScheduledTasks(next)
                                        },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun ChatGptRemoteDialog(
    store: ChatGptCustomizeStore,
    onDismiss: () -> Unit,
) {
    var enabled by remember { mutableStateOf(store.loadRemoteEnabled()) }
    var hostUrl by remember { mutableStateOf(store.loadRemoteHostUrl()) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.DesktopWindows, null, tint = MaterialTheme.colorScheme.primary)
                Text("Remote")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Remote Companion", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            if (enabled) "Enabled — ready to connect" else "Disabled",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            store.saveRemoteEnabled(it)
                        },
                    )
                }
                OutlinedTextField(
                    value = hostUrl,
                    onValueChange = { hostUrl = it },
                    label = { Text("Desktop / Tailscale / LAN URL") },
                    placeholder = { Text("http://100.x.y.z:8080") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Text(
                    "Connect your PC or remote workspace endpoint to use Remote tools directly from ChatGPT.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                store.saveRemoteHostUrl(hostUrl)
                Toast.makeText(context, "Remote settings saved", Toast.LENGTH_SHORT).show()
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
