package com.jarves.mh.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Toc
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jarves.mh.model.ChatMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class ChatQuickFilter(val label: String) {
    ALL("All"),
    LINKS("APKs / Links"),
    PINNED("Pinned"),
    BOOKMARKS("Bookmarks"),
    VOICE("Voice"),
    IMAGES("Images"),
}

internal fun messageHasLinkOrApk(message: ChatMessage): Boolean {
    val t = message.text
    return t.contains("https://", ignoreCase = true) ||
        t.contains("http://", ignoreCase = true) ||
        t.contains(".apk", ignoreCase = true) ||
        t.contains(".zip", ignoreCase = true) ||
        t.contains("releases/download", ignoreCase = true)
}

internal fun messageHasVoice(message: ChatMessage): Boolean =
    message.attachments.any { att ->
        att.displayName.lowercase(Locale.US).substringAfterLast('.', "") in setOf("m4a", "mp3", "wav", "ogg", "aac", "flac") ||
            att.mimeType.startsWith("audio/", ignoreCase = true)
    }

internal fun messageHasImage(message: ChatMessage): Boolean =
    message.attachments.any { att ->
        att.displayName.lowercase(Locale.US).substringAfterLast('.', "") in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") ||
            att.mimeType.startsWith("image/", ignoreCase = true)
    }

internal fun matchesQuickFilter(message: ChatMessage, filter: ChatQuickFilter): Boolean = when (filter) {
    ChatQuickFilter.ALL -> true
    ChatQuickFilter.LINKS -> messageHasLinkOrApk(message)
    ChatQuickFilter.PINNED -> message.isPinned
    ChatQuickFilter.BOOKMARKS -> message.isSaved
    ChatQuickFilter.VOICE -> messageHasVoice(message)
    ChatQuickFilter.IMAGES -> messageHasImage(message)
}

@Composable
internal fun ChatQuickFilterBar(
    activeFilter: ChatQuickFilter,
    onSelectFilter: (ChatQuickFilter) -> Unit,
    compactMode: Boolean,
    onToggleCompact: () -> Unit,
    onOpenTopics: () -> Unit,
    counts: Map<ChatQuickFilter, Int>,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Topics / Index panel button
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.clickable(onClick = onOpenTopics),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Toc,
                    contentDescription = "Topics",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    "Topics",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Compact view toggle chip
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (compactMode) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            },
            border = BorderStroke(
                1.dp,
                if (compactMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            ),
            modifier = Modifier.clickable(onClick = onToggleCompact),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    if (compactMode) Icons.Outlined.UnfoldMore else Icons.Outlined.UnfoldLess,
                    contentDescription = "Compact",
                    tint = if (compactMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    "Compact",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (compactMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ChatQuickFilter.entries.forEach { filter ->
            val selected = activeFilter == filter
            val count = counts[filter] ?: 0
            if (filter != ChatQuickFilter.ALL && count == 0 && !selected) return@forEach
            val label = if (filter == ChatQuickFilter.ALL || count == 0) filter.label else "${filter.label} ($count)"
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                },
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                ),
                modifier = Modifier.clickable { onSelectFilter(filter) },
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
internal fun ChatDateFolderCard(
    title: String,
    count: Int,
    dotColor: Color,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isExpanded) 0.55f else 0.78f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(dotColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$count ${if (count == 1) "message" else "messages"} · ${if (isExpanded) "Tap to collapse" else "Tap to open folder"}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun ChatFloatingJumpControls(
    onJumpTop: () -> Unit,
    onJumpPrevTurn: () -> Unit,
    onJumpNextTurn: () -> Unit,
    onJumpBottom: () -> Unit,
    onOpenTopics: (() -> Unit)? = null,
    compactMode: Boolean = false,
    onToggleCompact: (() -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null,
    alignStart: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val panelBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    val panelBorder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    val handleFill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.44f)
    val handleBorder = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
    val iconTint = MaterialTheme.colorScheme.onSurface
    val edgeAlignment = if (alignStart) Alignment.CenterStart else Alignment.CenterEnd
    val handleShape = if (alignStart) {
        RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 8.dp, bottomEnd = 8.dp)
    } else {
        RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 3.dp, bottomEnd = 3.dp)
    }

    Box(
        modifier = modifier,
        contentAlignment = edgeAlignment,
    ) {
        // Visible sleek edge Smart Sidebar handle pill (swipe inward or tap to open smoothly!)
        AnimatedVisibility(
            visible = !expanded,
            enter = fadeIn() + slideInHorizontally { if (alignStart) -it / 2 else it / 2 },
            exit = fadeOut() + slideOutHorizontally { if (alignStart) -it / 2 else it / 2 },
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(86.dp)
                    .pointerInput(alignStart) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (if (alignStart) dragAmount > 6f else dragAmount < -6f) expanded = true
                        }
                    }
                    .clickable { expanded = true },
                contentAlignment = edgeAlignment,
            ) {
                Surface(
                    shape = handleShape,
                    color = handleFill,
                    border = BorderStroke(0.8.dp, handleBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .padding(start = if (alignStart) 1.dp else 0.dp, end = if (alignStart) 0.dp else 1.dp)
                        .width(6.dp)
                        .height(62.dp),
                ) {}
            }
        }

        // Smooth vertical Smart Sidebar card — uses MaterialTheme colors so icons are ALWAYS crisp in both Light & Dark app themes!
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInHorizontally { if (alignStart) -it else it },
            exit = fadeOut() + slideOutHorizontally { if (alignStart) -it else it },
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = panelBg,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, panelBorder),
                modifier = Modifier
                    .padding(start = if (alignStart) 8.dp else 0.dp, end = if (alignStart) 0.dp else 8.dp)
                    .pointerInput(alignStart) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (if (alignStart) dragAmount < -10f else dragAmount > 10f) expanded = false
                        }
                    },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    extraContent?.let {
                        it()
                        HorizontalDivider(
                            modifier = Modifier.width(28.dp).padding(vertical = 4.dp),
                            color = panelBorder,
                        )
                    }
                    IconButton(onClick = { onJumpTop() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.VerticalAlignTop, "Top", modifier = Modifier.size(19.dp), tint = iconTint)
                    }
                    IconButton(onClick = { onJumpPrevTurn() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, "Previous message", modifier = Modifier.size(21.dp), tint = iconTint)
                    }
                    IconButton(onClick = { onJumpNextTurn() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, "Next message", modifier = Modifier.size(21.dp), tint = iconTint)
                    }
                    IconButton(onClick = { onJumpBottom() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.VerticalAlignBottom, "Bottom", modifier = Modifier.size(19.dp), tint = iconTint)
                    }
                    if (onOpenTopics != null || onToggleCompact != null) {
                        HorizontalDivider(
                            modifier = Modifier.width(28.dp).padding(vertical = 4.dp),
                            color = panelBorder,
                        )
                    }
                    if (onOpenTopics != null) {
                        IconButton(
                            onClick = {
                                expanded = false
                                onOpenTopics()
                            },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Toc,
                                contentDescription = "Topics",
                                modifier = Modifier.size(19.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (onToggleCompact != null) {
                        IconButton(
                            onClick = { onToggleCompact() },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                if (compactMode) Icons.Outlined.UnfoldMore else Icons.Outlined.UnfoldLess,
                                contentDescription = "Compact",
                                modifier = Modifier.size(19.dp),
                                tint = if (compactMode) MaterialTheme.colorScheme.primary else iconTint,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    // Circular close arrow matching screenshot 1000130486.jpg bottom button
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable { expanded = false },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Collapse sidebar",
                                tint = iconTint,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatTopicsIndexDialog(
    messages: List<ChatMessage>,
    onSelectMessage: (ChatMessage) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val entries = remember(messages, query) {
        val q = query.trim()
        messages.filter { m ->
            val hasContent = m.text.isNotBlank() || m.attachments.isNotEmpty()
            val notEmptyWork = m.workItems.isEmpty() || m.text.isNotBlank()
            val qOk = q.isEmpty() || m.text.contains(q, true) ||
                m.attachments.any { it.displayName.contains(q, true) }
            hasContent && notEmptyWork && qOk
        }.reversed() // Newest first for quick browsing
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .heightIn(max = 640.dp),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Toc, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Chat Topics & Index (${entries.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search topic or release (e.g. run101, Library)…", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                )
                HorizontalDivider(Modifier.padding(top = 6.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(entries, key = { it.id }) { msg ->
                        val preview = remember(msg.id, msg.text, msg.attachments.size) {
                            buildTopicSummary(msg)
                        }
                        val timeText = remember(msg.createdAt) {
                            SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(msg.createdAt.toEpochMilli()))
                        }
                        val tier = chatAgeTier(msg.createdAt)
                        val tierLabel = when (tier) {
                            ChatAgeTier.TODAY -> "Today"
                            ChatAgeTier.YESTERDAY -> "Yesterday"
                            ChatAgeTier.OLDER -> "Older"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onSelectMessage(msg)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (msg.fromUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color(0xFF10B981).copy(alpha = 0.18f),
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            if (msg.fromUser) "U" else "AI",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (msg.fromUser) MaterialTheme.colorScheme.primary else Color(0xFF10B981),
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = preview,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("$tierLabel · $timeText", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (messageHasLinkOrApk(msg)) {
                                            Icon(Icons.Outlined.Link, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        if (messageHasVoice(msg)) {
                                            Icon(Icons.Outlined.Mic, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (messageHasImage(msg)) {
                                            Icon(Icons.Outlined.Image, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (msg.isPinned) {
                                            Icon(Icons.Outlined.PushPin, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        if (msg.isSaved) {
                                            Icon(Icons.Outlined.BookmarkBorder, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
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

private fun buildTopicSummary(msg: ChatMessage): String {
    val clean = msg.text
        .replace(Regex("[#*`_>]+"), "")
        .replace(Regex("https?://\\S+"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (clean.isNotBlank() && clean != "Please review the attached files.") {
        return clean.take(110)
    }
    if (msg.attachments.isNotEmpty()) {
        val imgs = msg.attachments.count {
            it.displayName.lowercase(Locale.US).substringAfterLast('.', "") in setOf("jpg", "jpeg", "png", "webp")
        }
        val voices = msg.attachments.count {
            it.displayName.lowercase(Locale.US).substringAfterLast('.', "") in setOf("m4a", "mp3", "wav", "ogg", "aac")
        }
        val parts = buildList {
            if (imgs > 0) add("$imgs image(s)")
            if (voices > 0) add("$voices voice note(s)")
        }
        if (parts.isNotEmpty()) return parts.joinToString(" + ")
        return msg.attachments.first().displayName
    }
    return clean.ifBlank { "Message" }
}
