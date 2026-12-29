package com.jarves.mh.ui

import android.text.format.DateUtils
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.jarves.mh.R
import com.jarves.mh.model.ProjectChat
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PIN_FILTER_ALL = "__all__"
private const val PIN_FILTER_PINNED = "__pinned__"

@Composable
internal fun ProjectChatsButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.ws_chats), maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectChatsSheet(
    chats: List<ProjectChat>,
    activeChatId: String?,
    switchingEnabled: Boolean,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onSwitch: (String) -> Unit,
    allowCreate: Boolean = true,
    allowDelete: Boolean = allowCreate,
    runningChatId: String? = null,
    runningChatIds: Set<String> = emptySet(),
    pinnedFolders: List<String> = emptyList(),
    onPinChatToFolder: (String, String?) -> Unit = { _, _ -> },
    onUnpinChat: (String) -> Unit = {},
    onCreatePinFolder: (String) -> Unit = {},
    onRenamePinFolder: (String, String) -> Unit = { _, _ -> },
    onDeletePinFolder: (String) -> Unit = {},
    onRenameChat: (String, String) -> Unit = { _, _ -> },
    onMoveChatToFolder: (String, String?) -> Unit = { _, _ -> },
    onDeleteChat: (String) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val stackedActions = configuration.screenWidthDp < 340 || configuration.fontScale >= 1.3f

    var selectedFilter by remember { mutableStateOf(PIN_FILTER_ALL) }
    var pinDialogChat by remember { mutableStateOf<ProjectChat?>(null) }
    var pinNewFolderDraft by remember { mutableStateOf("") }
    var showCreateFolder by remember { mutableStateOf(false) }
    var createFolderDraft by remember { mutableStateOf("") }
    var renamingFolder by remember { mutableStateOf<String?>(null) }
    var renameFolderDraft by remember { mutableStateOf("") }
    var deletingFolder by remember { mutableStateOf<String?>(null) }
    var revealedChatId by remember { mutableStateOf<String?>(null) }
    var deletingChat by remember { mutableStateOf<ProjectChat?>(null) }
    var renamingChat by remember { mutableStateOf<ProjectChat?>(null) }
    var renameChatDraft by remember { mutableStateOf("") }
    var movingChat by remember { mutableStateOf<ProjectChat?>(null) }
    var moveFolderDraft by remember { mutableStateOf("") }

    val allFolders = remember(pinnedFolders, chats) {
        val merged = mutableListOf<String>()
        fun addUnique(raw: String) {
            val clean = normalizeSavedFolderName(raw) ?: return
            if (merged.none { it.equals(clean, ignoreCase = true) }) merged += clean
        }
        pinnedFolders.forEach(::addUnique)
        chats.forEach { chat -> chat.pinFolder?.let(::addUnique) }
        merged
    }

    val effectiveRunningIds = remember(runningChatId, runningChatIds) {
        if (runningChatId != null) runningChatIds + runningChatId else runningChatIds
    }

    val pinnedChats = remember(chats, activeChatId, selectedFilter) {
        when (selectedFilter) {
            PIN_FILTER_ALL, PIN_FILTER_PINNED -> chats.filter { it.isPinned }
            else -> chats.filter { it.pinFolder.equals(selectedFilter, ignoreCase = true) }
        }.sortedWith(
            compareByDescending<ProjectChat> { it.id == activeChatId }
                .thenByDescending { it.isPinned }
                .thenByDescending { it.updatedAtMillis },
        )
    }

    val regularChats = remember(chats, activeChatId, selectedFilter) {
        if (selectedFilter != PIN_FILTER_ALL) emptyList()
        else chats.filterNot { it.isPinned }.sortedBy { it.id != activeChatId }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        dragHandle = null,
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = colors.background.luminance() > 0.5f
            insets.isAppearanceLightNavigationBars = colors.surface.luminance() > 0.5f
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(top = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.ws_project_chats),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (allowCreate && !stackedActions) {
                    NewProjectChatButton(switchingEnabled, onCreate)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_close))
                }
            }
            if (allowCreate && stackedActions) {
                NewProjectChatButton(switchingEnabled, onCreate, Modifier.padding(horizontal = 12.dp))
            }

            if (allowCreate) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = selectedFilter == PIN_FILTER_ALL,
                        onClick = { selectedFilter = PIN_FILTER_ALL },
                        label = { Text("${stringResource(R.string.chat_pin_folder_all)} (${chats.size})") },
                    )
                    val totalPinned = chats.count { it.isPinned }
                    FilterChip(
                        selected = selectedFilter == PIN_FILTER_PINNED,
                        onClick = {
                            selectedFilter = if (selectedFilter == PIN_FILTER_PINNED) PIN_FILTER_ALL else PIN_FILTER_PINNED
                        },
                        leadingIcon = { Icon(Icons.Default.PushPin, null, Modifier.size(14.dp)) },
                        label = { Text("${stringResource(R.string.chat_pinned_section)} ($totalPinned)") },
                    )
                    allFolders.forEach { folder ->
                        val count = chats.count { it.pinFolder.equals(folder, ignoreCase = true) }
                        FilterChip(
                            selected = selectedFilter.equals(folder, ignoreCase = true),
                            onClick = {
                                selectedFilter = if (selectedFilter.equals(folder, ignoreCase = true)) PIN_FILTER_ALL else folder
                            },
                            leadingIcon = { Icon(Icons.Default.Folder, null, Modifier.size(14.dp)) },
                            label = { Text("$folder ($count)") },
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = {
                            createFolderDraft = ""
                            showCreateFolder = true
                        },
                        leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, Modifier.size(14.dp)) },
                        label = { Text(stringResource(R.string.chat_pin_folder_new)) },
                    )
                }

                val activeFolder = selectedFilter.takeIf { it != PIN_FILTER_ALL && it != PIN_FILTER_PINNED }
                if (activeFolder != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Folder, null, Modifier.size(16.dp), tint = colors.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(activeFolder, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            IconButton(
                                modifier = Modifier.size(32.dp),
                                onClick = {
                                    renamingFolder = activeFolder
                                    renameFolderDraft = activeFolder
                                },
                            ) {
                                Icon(Icons.Default.Edit, stringResource(R.string.chat_pin_folder_rename), Modifier.size(16.dp))
                            }
                            IconButton(
                                modifier = Modifier.size(32.dp),
                                onClick = { deletingFolder = activeFolder },
                            ) {
                                Icon(Icons.Default.Delete, stringResource(R.string.chat_pin_folder_delete), Modifier.size(16.dp), tint = colors.error)
                            }
                        }
                    }
                }
            }

            if (!switchingEnabled) {
                Text(
                    stringResource(R.string.ws_finish_task_before_switch),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    style = typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            HorizontalDivider(Modifier.padding(horizontal = 20.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).selectableGroup(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
            ) {
                if (pinnedChats.isNotEmpty()) {
                    val activeFolderHeader = selectedFilter.takeIf { it != PIN_FILTER_ALL && it != PIN_FILTER_PINNED }
                    item(key = "header-pinned") {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                if (activeFolderHeader != null) Icons.Default.Folder else Icons.Default.PushPin,
                                null,
                                Modifier.size(13.dp),
                                tint = colors.primary,
                            )
                            Text(
                                text = activeFolderHeader ?: stringResource(R.string.chat_pinned_section),
                                style = typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                        }
                    }
                    items(pinnedChats, key = { "pin-${it.id}" }) { chat ->
                        ProjectChatRow(
                            chat = chat,
                            selected = chat.id == activeChatId,
                            isRunningHere = chat.id in effectiveRunningIds,
                            switchingEnabled = switchingEnabled,
                            showPinButton = allowCreate,
                            allowDelete = allowDelete,
                            isRevealed = revealedChatId == chat.id,
                            onRevealChange = { open ->
                                revealedChatId = if (open) chat.id else if (revealedChatId == chat.id) null else revealedChatId
                            },
                            onDeleteClick = {
                                revealedChatId = null
                                deletingChat = chat
                            },
                            onSelect = {
                                if (revealedChatId != null) {
                                    revealedChatId = null
                                } else {
                                    onSwitch(chat.id)
                                }
                            },
                            onPinClick = {
                                revealedChatId = null
                                pinNewFolderDraft = chat.pinFolder.orEmpty()
                                pinDialogChat = chat
                            },
                            onEditClick = {
                                revealedChatId = null
                                renameChatDraft = chat.title
                                renamingChat = chat
                            },
                            onMoveToFolderClick = {
                                revealedChatId = null
                                moveFolderDraft = ""
                                movingChat = chat
                            },
                        )
                    }
                    if (regularChats.isNotEmpty()) {
                        item(key = "divider-pinned") {
                            HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                } else if (selectedFilter != PIN_FILTER_ALL) {
                    item(key = "empty-pinned") {
                        Text(
                            text = if (selectedFilter == PIN_FILTER_PINNED) {
                                stringResource(R.string.chat_pin_empty)
                            } else {
                                "No chats in \"$selectedFilter\" yet."
                            },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                items(regularChats, key = { it.id }) { chat ->
                    ProjectChatRow(
                        chat = chat,
                        selected = chat.id == activeChatId,
                        isRunningHere = chat.id in effectiveRunningIds,
                        switchingEnabled = switchingEnabled,
                        showPinButton = allowCreate,
                        allowDelete = allowDelete,
                        isRevealed = revealedChatId == chat.id,
                        onRevealChange = { open ->
                            revealedChatId = if (open) chat.id else if (revealedChatId == chat.id) null else revealedChatId
                        },
                        onDeleteClick = {
                            revealedChatId = null
                            deletingChat = chat
                        },
                        onSelect = {
                            if (revealedChatId != null) {
                                revealedChatId = null
                            } else {
                                onSwitch(chat.id)
                            }
                        },
                        onPinClick = {
                            revealedChatId = null
                            pinNewFolderDraft = chat.pinFolder.orEmpty()
                            pinDialogChat = chat
                        },
                        onEditClick = {
                            revealedChatId = null
                            renameChatDraft = chat.title
                            renamingChat = chat
                        },
                        onMoveToFolderClick = {
                            revealedChatId = null
                            moveFolderDraft = ""
                            movingChat = chat
                        },
                    )
                }
            }
        }
    }

    pinDialogChat?.let { chat ->
        AlertDialog(
            onDismissRequest = { pinDialogChat = null },
            icon = { Icon(Icons.Default.PushPin, null, tint = colors.primary) },
            title = { Text(stringResource(R.string.chat_pin_to_folder)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinNewFolderDraft,
                        onValueChange = { pinNewFolderDraft = it.take(40) },
                        label = { Text(stringResource(R.string.chat_pin_folder_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onPinChatToFolder(chat.id, null)
                            pinDialogChat = null
                        },
                    ) {
                        Icon(Icons.Default.PushPin, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_pin_folder_general))
                    }
                    allFolders.forEach { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPinChatToFolder(chat.id, folder)
                                    pinDialogChat = null
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Folder, null, Modifier.size(18.dp), tint = colors.primary)
                            Text(folder, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (chat.pinFolder.equals(folder, ignoreCase = true)) {
                                Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = colors.primary)
                            }
                        }
                    }
                    if (chat.isPinned) {
                        HorizontalDivider()
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onUnpinChat(chat.id)
                                pinDialogChat = null
                            },
                        ) {
                            Text(stringResource(R.string.chat_unpin), color = colors.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pinNewFolderDraft.isNotBlank(),
                    onClick = {
                        onPinChatToFolder(chat.id, pinNewFolderDraft)
                        pinDialogChat = null
                    },
                ) {
                    Text(stringResource(R.string.chat_pin_create_and_pin))
                }
            },
            dismissButton = {
                TextButton(onClick = { pinDialogChat = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    renamingChat?.let { chat ->
        AlertDialog(
            onDismissRequest = { renamingChat = null },
            icon = { Icon(Icons.Default.Edit, null, tint = colors.primary) },
            title = { Text("Rename chat") },
            text = {
                OutlinedTextField(
                    value = renameChatDraft,
                    onValueChange = { renameChatDraft = it.take(80) },
                    label = { Text("Chat name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameChatDraft.isNotBlank(),
                    onClick = {
                        onRenameChat(chat.id, renameChatDraft)
                        renamingChat = null
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingChat = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    movingChat?.let { chat ->
        AlertDialog(
            onDismissRequest = { movingChat = null },
            icon = { Icon(Icons.Default.Folder, null, tint = colors.primary) },
            title = { Text("Move to folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = moveFolderDraft,
                        onValueChange = { moveFolderDraft = it.take(40) },
                        label = { Text("New folder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (allFolders.isNotEmpty()) {
                        allFolders.forEach { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onMoveChatToFolder(chat.id, folder)
                                        movingChat = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.Folder, null, Modifier.size(18.dp), tint = colors.primary)
                                Text(folder, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (chat.pinFolder.equals(folder, ignoreCase = true)) {
                                    Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = colors.primary)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No folders yet — type a name above to create one.",
                            style = typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    if (!chat.pinFolder.isNullOrBlank()) {
                        HorizontalDivider()
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onMoveChatToFolder(chat.id, null)
                                movingChat = null
                            },
                        ) {
                            Text("Remove from folder", color = colors.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = moveFolderDraft.isNotBlank(),
                    onClick = {
                        onMoveChatToFolder(chat.id, moveFolderDraft)
                        movingChat = null
                    },
                ) {
                    Text("Create & move")
                }
            },
            dismissButton = {
                TextButton(onClick = { movingChat = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showCreateFolder) AlertDialog(
        onDismissRequest = { showCreateFolder = false },
        title = { Text(stringResource(R.string.chat_pin_folder_new)) },
        text = {
            OutlinedTextField(
                value = createFolderDraft,
                onValueChange = { createFolderDraft = it.take(40) },
                label = { Text(stringResource(R.string.chat_pin_folder_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                enabled = createFolderDraft.isNotBlank(),
                onClick = {
                    val created = normalizeSavedFolderName(createFolderDraft)
                    if (created != null) {
                        onCreatePinFolder(created)
                        selectedFilter = created
                    }
                    showCreateFolder = false
                },
            ) { Text(stringResource(R.string.saved_folder_create)) }
        },
        dismissButton = {
            TextButton(onClick = { showCreateFolder = false }) { Text(stringResource(R.string.action_cancel)) }
        },
    )

    renamingFolder?.let { oldName ->
        AlertDialog(
            onDismissRequest = { renamingFolder = null },
            title = { Text(stringResource(R.string.chat_pin_folder_rename)) },
            text = {
                OutlinedTextField(
                    value = renameFolderDraft,
                    onValueChange = { renameFolderDraft = it.take(40) },
                    label = { Text(stringResource(R.string.chat_pin_folder_name)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameFolderDraft.isNotBlank(),
                    onClick = {
                        val next = normalizeSavedFolderName(renameFolderDraft)
                        if (next != null) {
                            onRenamePinFolder(oldName, next)
                            if (selectedFilter.equals(oldName, ignoreCase = true)) selectedFilter = next
                        }
                        renamingFolder = null
                    },
                ) { Text(stringResource(R.string.skills_folder_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renamingFolder = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    deletingFolder?.let { folderName ->
        AlertDialog(
            onDismissRequest = { deletingFolder = null },
            title = { Text(stringResource(R.string.chat_pin_folder_delete)) },
            text = { Text(stringResource(R.string.chat_pin_folder_delete_confirm, folderName)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePinFolder(folderName)
                    if (selectedFilter.equals(folderName, ignoreCase = true)) selectedFilter = PIN_FILTER_ALL
                    deletingFolder = null
                }) { Text(stringResource(R.string.action_delete), color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingFolder = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    deletingChat?.let { chat ->
        val chatLabel = chat.localizedTitle()
        AlertDialog(
            onDismissRequest = { deletingChat = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = colors.error) },
            title = { Text(stringResource(R.string.chat_delete_confirm_title)) },
            text = { Text(stringResource(R.string.project_chat_delete_confirm_body, chatLabel)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteChat(chat.id)
                    revealedChatId = null
                    deletingChat = null
                }) { Text(stringResource(R.string.action_delete), color = colors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingChat = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ProjectChatRow(
    chat: ProjectChat,
    selected: Boolean,
    isRunningHere: Boolean,
    switchingEnabled: Boolean,
    showPinButton: Boolean,
    allowDelete: Boolean,
    isRevealed: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    onSelect: () -> Unit,
    onPinClick: () -> Unit,
    onEditClick: () -> Unit = {},
    onMoveToFolderClick: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val revealWidthDp = 96.dp
    val revealWidthPx = remember(density) { with(density) { revealWidthDp.toPx() } }
    val offsetX = remember(chat.id) { Animatable(0f) }
    var isDragging by remember(chat.id) { mutableStateOf(false) }

    LaunchedEffect(isRevealed, isDragging, revealWidthPx) {
        if (!isDragging) {
            val target = if (isRevealed && allowDelete) -revealWidthPx else 0f
            if (offsetX.value != target) {
                offsetX.animateTo(
                    targetValue = target,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                )
            }
        }
    }

    val subtitle = when {
        isRunningHere && selected -> "${stringResource(R.string.ws_current_chat)} · ${stringResource(R.string.ws_chat_running_bg)}"
        isRunningHere -> stringResource(R.string.ws_chat_running_bg)
        selected -> stringResource(R.string.ws_current_chat)
        else -> remember(context, configuration, chat.updatedAtMillis) {
            DateUtils.formatDateTime(
                context,
                chat.updatedAtMillis,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
            )
        }
    }
    val swipeModifier = if (allowDelete) {
        Modifier.pointerInput(chat.id, revealWidthPx) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    isDragging = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val next = (offsetX.value + dragAmount.x).coerceIn(-revealWidthPx * 1.15f, 0f)
                    scope.launch { offsetX.snapTo(next) }
                },
                onDragEnd = {
                    isDragging = false
                    val shouldOpen = offsetX.value <= -revealWidthPx * 0.35f
                    onRevealChange(shouldOpen)
                    scope.launch {
                        offsetX.animateTo(
                            targetValue = if (shouldOpen) -revealWidthPx else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                        )
                    }
                },
                onDragCancel = {
                    isDragging = false
                    val shouldOpen = offsetX.value <= -revealWidthPx * 0.35f
                    onRevealChange(shouldOpen)
                    scope.launch {
                        offsetX.animateTo(
                            targetValue = if (shouldOpen) -revealWidthPx else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                        )
                    }
                },
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp)),
    ) {
        if (allowDelete && (offsetX.value < -1f || isRevealed)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.error)
                    .clickable(onClick = onDeleteClick),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Column(
                    modifier = Modifier
                        .width(revealWidthDp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.chat_delete),
                        tint = colors.onError,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = colors.onError,
                        style = typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer {
                    val scale = if (isDragging) 0.985f else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .background(
                    when {
                        isDragging -> colors.primary.copy(alpha = 0.16f)
                        selected -> colors.primary.copy(alpha = 0.10f)
                        else -> Color.Transparent
                    },
                )
                .then(swipeModifier)
                .selectable(selected = selected, enabled = switchingEnabled, onClick = onSelect)
                .heightIn(min = 56.dp)
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        chat.localizedTitle(),
                        style = typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = colors.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!chat.pinFolder.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = chat.pinFolder,
                                fontSize = 10.sp,
                                color = colors.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Text(
                    subtitle,
                    style = typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (isRunningHere) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = colors.primary,
                )
            } else if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            }
            if (showPinButton) {
                var menuOpen by remember(chat.id) { mutableStateOf(false) }
                IconButton(
                    onClick = onPinClick,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = if (chat.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = stringResource(if (chat.isPinned) R.string.chat_unpin else R.string.chat_pin),
                        tint = if (chat.isPinned) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Chat options",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(17.dp)) },
                            text = { Text("Edit name") },
                            onClick = {
                                menuOpen = false
                                onEditClick()
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Folder, null, Modifier.size(17.dp)) },
                            text = { Text("Move to folder") },
                            onClick = {
                                menuOpen = false
                                onMoveToFolderClick()
                            },
                        )
                        if (allowDelete) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(17.dp), tint = colors.error) },
                                text = { Text(stringResource(R.string.action_delete), color = colors.error) },
                                onClick = {
                                    menuOpen = false
                                    onDeleteClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewProjectChatButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.ws_new_chat))
    }
}
