package com.jarves.mh.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.R
import com.jarves.mh.model.Project
import com.jarves.mh.model.WorkspaceEntry
import com.jarves.mh.ui.theme.AppThemeMode
import com.jarves.mh.ui.theme.PocketOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private enum class IdeLayoutMode { SPLIT, CODE, TERM }

private data class IdeEditorTab(
    val path: String,
    val name: String,
    val originalContent: String,
    val draftContent: String,
) {
    val isDirty: Boolean get() = draftContent != originalContent
}

private data class IdeTerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val lines: List<TerminalOutputLine> = emptyList(),
    val commandDraft: String? = null,
)

@Composable
internal fun IdeCodeTerminalTab(
    project: Project?,
    files: List<WorkspaceEntry>,
    onRefreshFiles: () -> Unit,
    terminalLines: List<TerminalOutputLine>,
    terminalRunning: Boolean,
    terminalLiveOutput: String,
    terminalCwd: String,
    terminalCommand: String?,
    terminalDraft: String?,
    themeMode: AppThemeMode,
    onTerminalRun: (String) -> Unit,
    onTerminalInput: (String) -> Unit,
    onTerminalInterrupt: () -> Unit,
    onTerminalStop: () -> Unit,
    onTerminalClear: () -> Unit,
    onTerminalDraftConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val codePalette = remember(isDark) { if (isDark) CodePalette.Dark else CodePalette.Light }

    var layoutMode by rememberSaveable { mutableStateOf(IdeLayoutMode.SPLIT) }
    var showExplorer by rememberSaveable { mutableStateOf(false) }

    val openEditorTabs = remember(project?.id) { mutableStateListOf<IdeEditorTab>() }
    var activeEditorPath by remember(project?.id) { mutableStateOf<String?>(null) }

    val terminalSessions = remember(project?.id) {
        mutableStateListOf(IdeTerminalSession(id = "term-1", title = "Term 1", lines = terminalLines))
    }
    var activeTermId by remember(project?.id) { mutableStateOf("term-1") }
    var termCounter by remember(project?.id) { mutableIntStateOf(1) }

    // Keep the active terminal tab synced with the live project terminal output
    LaunchedEffect(terminalLines, activeTermId) {
        val idx = terminalSessions.indexOfFirst { it.id == activeTermId }
        if (idx >= 0) {
            terminalSessions[idx] = terminalSessions[idx].copy(lines = terminalLines)
        }
    }

    val openFileInEditor: (WorkspaceEntry) -> Unit = { entry ->
        if (!entry.isDirectory && project != null) {
            val existing = openEditorTabs.firstOrNull { it.path == entry.path }
            if (existing != null) {
                activeEditorPath = existing.path
                if (layoutMode == IdeLayoutMode.TERM) layoutMode = IdeLayoutMode.SPLIT
            } else {
                scope.launch {
                    val content = withContext(Dispatchers.IO) {
                        runCatching {
                            val base = File(context.filesDir, "workspaces/${project.id}").canonicalFile
                            val root = if (project.rootPath.isBlank()) base else File(base, project.rootPath).canonicalFile
                            val file = File(root, entry.path).canonicalFile
                            if (file.isFile && file.toPath().startsWith(root.toPath()) && file.length() <= 512 * 1024L) {
                                file.readText()
                            } else null
                        }.getOrNull()
                    }
                    if (content != null) {
                        openEditorTabs.add(IdeEditorTab(entry.path, entry.name, content, content))
                        activeEditorPath = entry.path
                        showExplorer = false
                        if (layoutMode == IdeLayoutMode.TERM) layoutMode = IdeLayoutMode.SPLIT
                    } else {
                        Toast.makeText(context, context.getString(R.string.ws_file_unreadable), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val saveActiveFile: () -> Unit = {
        val currentTab = openEditorTabs.firstOrNull { it.path == activeEditorPath }
        if (currentTab != null && project != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val base = File(context.filesDir, "workspaces/${project.id}").canonicalFile
                        val root = if (project.rootPath.isBlank()) base else File(base, project.rootPath).canonicalFile
                        val file = File(root, currentTab.path).canonicalFile
                        require(file.toPath().startsWith(root.toPath()))
                        file.writeText(currentTab.draftContent)
                        true
                    }.getOrDefault(false)
                }
                if (ok) {
                    val idx = openEditorTabs.indexOfFirst { it.path == currentTab.path }
                    if (idx >= 0) {
                        openEditorTabs[idx] = currentTab.copy(originalContent = currentTab.draftContent)
                    }
                    onRefreshFiles()
                    Toast.makeText(context, context.getString(R.string.ide_saved, currentTab.name), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val activeEditorTab = openEditorTabs.firstOrNull { it.path == activeEditorPath }
    val activeTermSession = terminalSessions.firstOrNull { it.id == activeTermId } ?: terminalSessions.firstOrNull()

    Column(Modifier.fillMaxSize().background(colors.background)) {
        // VS Code / Antigravity style top IDE bar
        Surface(
            color = colors.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (showExplorer) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.clickable {
                        showExplorer = !showExplorer
                        if (showExplorer) onRefreshFiles()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            if (showExplorer) Icons.Default.FolderOpen else Icons.Default.Folder,
                            contentDescription = stringResource(R.string.ide_explorer),
                            modifier = Modifier.size(16.dp),
                            tint = if (showExplorer) colors.primary else colors.onSurfaceVariant,
                        )
                        Text(
                            text = project?.name ?: stringResource(R.string.ide_explorer),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 110.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                IdeModeChip(
                    selected = layoutMode == IdeLayoutMode.CODE,
                    icon = Icons.Default.Code,
                    label = stringResource(R.string.ide_mode_code),
                    onClick = { layoutMode = IdeLayoutMode.CODE },
                )
                IdeModeChip(
                    selected = layoutMode == IdeLayoutMode.SPLIT,
                    icon = Icons.Default.VerticalSplit,
                    label = stringResource(R.string.ide_mode_split),
                    onClick = { layoutMode = IdeLayoutMode.SPLIT },
                )
                IdeModeChip(
                    selected = layoutMode == IdeLayoutMode.TERM,
                    icon = Icons.Default.Terminal,
                    label = stringResource(R.string.ide_mode_term),
                    onClick = { layoutMode = IdeLayoutMode.TERM },
                )
            }
        }
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))

        Row(Modifier.fillMaxWidth().weight(1f)) {
            // Collapsible Project File Explorer sidebar
            if (showExplorer) {
                Surface(
                    color = colors.surface,
                    modifier = Modifier.width(185.dp).fillMaxHeight(),
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.ide_explorer).uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onRefreshFiles, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Refresh, null, Modifier.size(15.dp))
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(files, key = { it.path }) { entry ->
                                val isActiveFile = entry.path == activeEditorPath
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isActiveFile) colors.primary.copy(alpha = 0.14f) else Color.Transparent)
                                        .clickable(enabled = !entry.isDirectory) { openFileInEditor(entry) }
                                        .padding(start = (8 + entry.depth * 10).dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (entry.isDirectory) PocketOrange else colors.onSurfaceVariant,
                                    )
                                    Text(
                                        text = entry.name,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (isActiveFile) colors.primary else colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                VerticalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
            }

            // Main IDE Right Pane (Code Editor on top, Multi-Terminal on bottom)
            Column(Modifier.weight(1f).fillMaxHeight()) {
                if (layoutMode == IdeLayoutMode.CODE || layoutMode == IdeLayoutMode.SPLIT) {
                    val editorWeight = if (layoutMode == IdeLayoutMode.CODE) 1f else 0.52f
                    Column(Modifier.fillMaxWidth().weight(editorWeight)) {
                        // Editor file tab strip
                        Surface(color = colors.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    openEditorTabs.forEach { tab ->
                                        val selected = tab.path == activeEditorPath
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (selected) colors.background else Color.Transparent,
                                            border = if (selected) BorderStroke(1.dp, colors.outlineVariant) else null,
                                            modifier = Modifier.clickable { activeEditorPath = tab.path },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                if (tab.isDirty) {
                                                    Box(Modifier.size(6.dp).background(PocketOrange, CircleShape))
                                                }
                                                Text(
                                                    text = tab.name,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                )
                                                IconButton(
                                                    modifier = Modifier.size(18.dp),
                                                    onClick = {
                                                        val idx = openEditorTabs.indexOfFirst { it.path == tab.path }
                                                        if (idx >= 0) {
                                                            openEditorTabs.removeAt(idx)
                                                            if (activeEditorPath == tab.path) {
                                                                activeEditorPath = openEditorTabs.getOrNull((idx - 1).coerceAtLeast(0))?.path
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Icon(Icons.Default.Close, stringResource(R.string.ide_close_file), Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                if (activeEditorTab != null) {
                                    IconButton(
                                        onClick = saveActiveFile,
                                        enabled = activeEditorTab.isDirty,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Save,
                                            contentDescription = stringResource(R.string.ide_save),
                                            modifier = Modifier.size(16.dp),
                                            tint = if (activeEditorTab.isDirty) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.4f),
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))

                        if (activeEditorTab == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { showExplorer = true; onRefreshFiles() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.Code, null, Modifier.size(30.dp), tint = colors.onSurfaceVariant.copy(alpha = 0.6f))
                                    Text(
                                        text = stringResource(R.string.ide_no_file_open),
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            val lang = remember(activeEditorTab.name) { CodeLanguage.fromFileName(activeEditorTab.name) }
                            val transformation = remember(lang, codePalette) { codeHighlightTransformation(lang, codePalette) }
                            val lineCount = remember(activeEditorTab.draftContent) {
                                activeEditorTab.draftContent.count { it == '\n' } + 1
                            }
                            val vScroll = rememberScrollState()
                            val hScroll = rememberScrollState()
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(if (isDark) Color(0xFF0D1117) else Color(0xFFFAFAFA))
                                    .verticalScroll(vScroll)
                                    .padding(vertical = 6.dp),
                            ) {
                                Text(
                                    text = (1..lineCount).joinToString("\n"),
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        lineHeight = 17.sp,
                                        color = colors.onSurfaceVariant.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier.padding(start = 8.dp, end = 8.dp),
                                )
                                Box(Modifier.weight(1f).horizontalScroll(hScroll).padding(end = 12.dp)) {
                                    BasicTextField(
                                        value = activeEditorTab.draftContent,
                                        onValueChange = { updated ->
                                            val idx = openEditorTabs.indexOfFirst { it.path == activeEditorTab.path }
                                            if (idx >= 0) {
                                                openEditorTabs[idx] = activeEditorTab.copy(draftContent = updated)
                                            }
                                        },
                                        textStyle = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.5.sp,
                                            lineHeight = 17.sp,
                                            color = if (isDark) Color(0xFFE6EDF3) else Color(0xFF24292F),
                                        ),
                                        cursorBrush = SolidColor(colors.primary),
                                        visualTransformation = transformation,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                if (layoutMode == IdeLayoutMode.SPLIT) {
                    HorizontalDivider(thickness = 2.dp, color = colors.outlineVariant.copy(alpha = 0.7f))
                }

                if (layoutMode == IdeLayoutMode.TERM || layoutMode == IdeLayoutMode.SPLIT) {
                    val termWeight = if (layoutMode == IdeLayoutMode.TERM) 1f else 0.48f
                    Column(Modifier.fillMaxWidth().weight(termWeight)) {
                        // Multi-terminal tab strip (+ New terminal, × Close tab)
                        Surface(color = colors.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Terminal, null, Modifier.size(14.dp), tint = PocketOrange)
                                terminalSessions.forEach { session ->
                                    val selected = session.id == activeTermId
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selected) colors.background else Color.Transparent,
                                        border = if (selected) BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)) else null,
                                        modifier = Modifier.clickable { activeTermId = session.id },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 8.dp, end = if (terminalSessions.size > 1) 2.dp else 8.dp, top = 3.dp, bottom = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = session.title,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                            )
                                            if (terminalSessions.size > 1) {
                                                IconButton(
                                                    modifier = Modifier.size(18.dp),
                                                    onClick = {
                                                        val idx = terminalSessions.indexOfFirst { it.id == session.id }
                                                        if (idx >= 0) {
                                                            terminalSessions.removeAt(idx)
                                                            if (activeTermId == session.id) {
                                                                activeTermId = terminalSessions.getOrNull((idx - 1).coerceAtLeast(0))?.id
                                                                    ?: terminalSessions.first().id
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Icon(Icons.Default.Close, stringResource(R.string.ide_close_terminal), Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    modifier = Modifier.size(26.dp),
                                    onClick = {
                                        termCounter++
                                        val next = IdeTerminalSession(
                                            title = "Term $termCounter",
                                            lines = emptyList(),
                                        )
                                        terminalSessions.add(next)
                                        activeTermId = next.id
                                    },
                                ) {
                                    Icon(Icons.Default.Add, stringResource(R.string.ide_new_terminal), Modifier.size(16.dp))
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            TerminalScreen(
                                lines = activeTermSession?.lines ?: terminalLines,
                                isRunning = terminalRunning,
                                onRun = onTerminalRun,
                                onInput = onTerminalInput,
                                onInterrupt = onTerminalInterrupt,
                                onClear = {
                                    val idx = terminalSessions.indexOfFirst { it.id == activeTermId }
                                    if (idx >= 0) terminalSessions[idx] = terminalSessions[idx].copy(lines = emptyList())
                                    onTerminalClear()
                                },
                                onToggleTheme = {},
                                themeMode = themeMode,
                                title = activeTermSession?.title ?: stringResource(R.string.workspace_project_terminal),
                                subtitle = "$terminalCwd · Ubuntu PRoot",
                                liveOutput = terminalLiveOutput,
                                currentCommand = terminalCommand,
                                commandDraft = terminalDraft,
                                onCommandDraftConsumed = onTerminalDraftConsumed,
                                promptPath = terminalCwd,
                                onStop = onTerminalStop,
                                showQuickCommands = false,
                                compactHeader = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdeModeChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (selected) colors.primaryContainer else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)) else null,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(13.dp),
                tint = if (selected) colors.primary else colors.onSurfaceVariant,
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) colors.primary else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
