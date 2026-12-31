package com.jarves.mh.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jarves.mh.R
import com.jarves.mh.model.AgentKind
import com.jarves.mh.network.DirectorySkill
import com.jarves.mh.network.SkillDirectory
import com.jarves.mh.runtime.AgentSkillSession
import com.jarves.mh.runtime.InstalledSkill
import com.jarves.mh.runtime.OnDeviceRea
import com.jarves.mh.runtime.REA_SKILL
import com.jarves.mh.runtime.RuntimeInstaller
import com.jarves.mh.runtime.SkillImport
import com.jarves.mh.runtime.SkillLibrary
import com.jarves.mh.runtime.featuredSkills
import com.jarves.mh.runtime.readSkill
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private const val CATALOG_BATCH_SIZE = 20
private const val SKILL_FOLDER_UNFILED = "__unfiled__"

private val featuredDirectoryIds = featuredSkills.map { feature ->
    val path = feature.url.removePrefix("https://github.com/")
    val repository = path.split('/').take(2).joinToString("/")
    "$repository/${path.substringAfterLast('/')}".lowercase()
}.toSet()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SkillsScreen(
    projectId: String?,
    onBack: () -> Unit,
    onSkillUninstalled: (String) -> Unit = {},
    embedded: Boolean = false,
) {
    val context = LocalContext.current.applicationContext
    val library = remember(context) { SkillLibrary(context) }
    val rea = remember(context) { OnDeviceRea(context) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val focusManager = LocalFocusManager.current
    var installed by remember { mutableStateOf(emptyList<InstalledSkill>()) }
    var skillFolders by remember { mutableStateOf(emptyList<String>()) }
    var selectedFolderFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderDraftName by remember { mutableStateOf("") }
    var renamingFolder by remember { mutableStateOf<String?>(null) }
    var renameDraftName by remember { mutableStateOf("") }
    var deletingFolder by remember { mutableStateOf<String?>(null) }
    var movingSkill by remember { mutableStateOf<InstalledSkill?>(null) }
    var moveNewFolderName by remember { mutableStateOf("") }
    var notesTargetSkill by remember { mutableStateOf<InstalledSkill?>(null) }
    val activityContext = LocalContext.current
    LaunchedEffect(context) {
        SkillNotesStore.ensureLoaded(context)
    }
    var runtimeAgents by remember { mutableStateOf(emptySet<AgentKind>()) }
    var reaAgents by remember { mutableStateOf(emptySet<AgentKind>()) }
    var reaReady by remember { mutableStateOf(false) }
    var discover by rememberSaveable { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }
    var onlineQuery by remember { mutableStateOf("") }
    var onlineAttempt by remember { mutableStateOf(0) }
    var onlineResults by remember { mutableStateOf<List<DirectorySkill>?>(null) }
    var onlineFailed by remember { mutableStateOf(false) }
    var catalogResults by remember { mutableStateOf(emptyList<DirectorySkill>()) }
    var visibleCatalogCount by remember { mutableStateOf(0) }
    var nextCatalogPage by remember { mutableStateOf<Int?>(0) }
    var catalogFailed by remember { mutableStateOf(false) }
    var expandedSkill by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var projectOnly by rememberSaveable { mutableStateOf(false) }
    var github by rememberSaveable { mutableStateOf(false) }
    var address by rememberSaveable { mutableStateOf("") }
    var staged by remember { mutableStateOf<SkillImport?>(null) }
    var choices by remember { mutableStateOf(emptyList<Pair<File, String>>()) }
    var pendingRemoval by remember { mutableStateOf<InstalledSkill?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val failureMessage = stringResource(R.string.skills_failed)
    val searchTerms = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
    fun matchesSearch(vararg fields: String) =
        searchTerms.all { term -> fields.any { it.contains(term, ignoreCase = true) } }
    val discoveredResults = featuredSkills.filter {
        matchesSearch(it.title, it.name, it.description, it.publisher)
    }
    val installedResults = installed.filter { skill ->
        val feature = featuredSkills.find { it.name == skill.name }
        val matchesText = matchesSearch(
            feature?.title.orEmpty(),
            skill.name,
            skill.description,
            feature?.publisher.orEmpty(),
            skill.source,
            skill.folder.orEmpty(),
        )
        val matchesFolder = when (selectedFolderFilter) {
            null -> true
            SKILL_FOLDER_UNFILED -> skill.folder == null
            else -> skill.folder.equals(selectedFolderFilter, ignoreCase = true)
        }
        matchesText && matchesFolder
    }

    suspend fun refresh() {
        val installer = RuntimeInstaller(context)
        val snapshot = withContext(Dispatchers.IO) {
            Triple(
                library.installed() to library.folders(),
                AgentKind.entries.filter { runCatching { installer.isAgentInstalled(it) }.getOrDefault(false) }.toSet(),
                rea.skillInstalled(),
            )
        }
        installed = snapshot.first.first
        skillFolders = snapshot.first.second
        runtimeAgents = snapshot.second
        reaReady = snapshot.third
        reaAgents = withContext(Dispatchers.IO) {
            AgentKind.entries.filter { AgentSkillSession.reaConnected(context, it) }.toSet()
        }
        loaded = true
    }

    fun operation(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
                refresh()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.localizedMessage ?: failureMessage
            } finally {
                busy = false
            }
        }
    }

    val targetProject = projectId.takeIf { projectOnly }
    fun showInstalledSkill() {
        query = ""
        onlineQuery = ""
        discover = false
    }

    suspend fun import(source: SkillImport) {
        if (source.choices.size == 1) {
            withContext(Dispatchers.IO) {
                source.use { library.install(it.choices.single(), it.source, targetProject) }
            }
            showInstalledSkill()
        } else {
            val found = withContext(Dispatchers.IO) { source.choices.map { it to readSkill(it).first } }
            choices = found
            staged = source
        }
    }

    fun updateQuery(value: String) {
        query = value.take(160)
        if (query.trim() != onlineQuery) onlineQuery = ""
    }

    fun searchOnline() {
        focusManager.clearFocus()
        val submitted = query.trim()
        if (!discover || submitted.length < 2 || submitted == onlineQuery && !onlineFailed) return
        onlineResults = null
        onlineFailed = false
        onlineQuery = submitted
        onlineAttempt++
    }

    LaunchedEffect(library) { refresh() }
    LaunchedEffect(onlineQuery, onlineAttempt) {
        if (onlineQuery.isNotEmpty()) {
            val submitted = onlineQuery
            try {
                onlineResults = withContext(Dispatchers.IO) { SkillDirectory.search(submitted) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                onlineFailed = true
            }
        }
    }
    DisposableEffect(staged) {
        val pending = staged
        onDispose { pending?.close() }
    }

    val zip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) operation {
            import(withContext(Dispatchers.IO) {
                library.stageZip {
                    requireNotNull(context.contentResolver.openInputStream(uri)) { "Could not open the ZIP." }
                }
            })
        }
    }
    if (!embedded) BackHandler { if (!busy) onBack() }
    val addSkillMenu: @Composable () -> Unit = {
        Box {
            TextButton(enabled = !busy, onClick = { showAddMenu = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.skills_add))
            }
            DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.skills_github)) },
                    onClick = { showAddMenu = false; github = true },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.skills_import_zip)) },
                    onClick = {
                        showAddMenu = false
                        zip.launch(arrayOf("application/zip", "application/octet-stream"))
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.skills_folder_new)) },
                    onClick = {
                        showAddMenu = false
                        folderDraftName = ""
                        showCreateFolderDialog = true
                    },
                )
            }
        }
    }
    Scaffold(
        topBar = {
            if (!embedded) {
                TopAppBar(
                    title = { Text(stringResource(R.string.skills_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(enabled = !busy, onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                        }
                    },
                    actions = { addSkillMenu() },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).imePadding()) {
            if (embedded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.skills_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        enabled = !busy,
                        onClick = {
                            folderDraftName = ""
                            showCreateFolderDialog = true
                        },
                    ) {
                        Icon(Icons.Default.CreateNewFolder, stringResource(R.string.skills_folder_new))
                    }
                    addSkillMenu()
                }
            }
            TabRow(
                selectedTabIndex = if (discover) 0 else 1,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Tab(
                    selected = discover,
                    onClick = { discover = true },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text(stringResource(R.string.skills_discover)) },
                )
                Tab(
                    selected = !discover,
                    onClick = { discover = false },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text(stringResource(R.string.skills_installed)) },
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = ::updateQuery,
                label = { Text(stringResource(R.string.skills_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { updateQuery("") }) {
                            Icon(Icons.Default.Close, stringResource(R.string.skills_clear_search))
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { searchOnline() }),
            )
            Text(
                text = stringResource(R.string.skills_chat_tip),
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (busy || !loaded) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(18.dp))
            }
            val browsingCatalog = discover && searchTerms.isEmpty()
            key(discover, browsingCatalog) {
                val listState = rememberLazyListState()
                val hasMoreCatalog = visibleCatalogCount < catalogResults.size || nextCatalogPage != null
                if (browsingCatalog && hasMoreCatalog && !catalogFailed) {
                    val projectRows = if (projectId == null) 0 else 1
                    val prefetchIndex = (projectRows + discoveredResults.size + visibleCatalogCount - 3).coerceAtLeast(0)
                    LaunchedEffect(prefetchIndex, listState) {
                        snapshotFlow {
                            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                            lastVisible != null && lastVisible >= prefetchIndex
                        }.first { it }
                        try {
                            val batchEnd = visibleCatalogCount + CATALOG_BATCH_SIZE
                            while (catalogResults.size < batchEnd) {
                                val page = nextCatalogPage ?: break
                                val result = withContext(Dispatchers.IO) { SkillDirectory.browse(page) }
                                catalogResults = (catalogResults + result.skills)
                                    .filterNot { it.id.lowercase() in featuredDirectoryIds }
                                    .distinctBy { it.id.lowercase() }
                                nextCatalogPage = result.nextPage
                            }
                            visibleCatalogCount = minOf(batchEnd, catalogResults.size)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            catalogFailed = true
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (discover) {
                        if (projectId != null) item {
                            FilterChip(
                                selected = projectOnly,
                                enabled = !busy,
                                onClick = { projectOnly = !projectOnly },
                                label = {
                                    Text(stringResource(if (projectOnly) R.string.skills_this_project else R.string.skills_all_projects))
                                },
                            )
                        }
                        if (query.trim().length >= 2) item {
                            TextButton(onClick = ::searchOnline, enabled = !busy && (onlineQuery.isEmpty() || onlineFailed)) {
                                Text(stringResource(R.string.skills_search_online))
                            }
                        }
                        if (discoveredResults.isEmpty() && query.trim().length < 2) item {
                            SkillListEmpty(R.string.skills_no_matches)
                        }
                        items(discoveredResults, key = { it.name }) { feature ->
                            val known = installed.any { it.name == feature.name }
                            SkillTile(
                                title = feature.title,
                                description = feature.description,
                                detail = feature.requirement?.let {
                                    stringResource(R.string.skills_publisher_requirement, feature.publisher, it)
                                } ?: feature.publisher,
                                rea = feature.name == REA_SKILL,
                                action = {
                                    if (known) {
                                        Text(
                                            stringResource(R.string.skills_installed),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    } else OutlinedButton(enabled = loaded && !busy, onClick = {
                                        operation {
                                            if (feature.name == REA_SKILL) {
                                                val directory = rea.prepareSkill()
                                                withContext(Dispatchers.IO) {
                                                    library.install(directory, feature.url, targetProject)
                                                }
                                                showInstalledSkill()
                                            } else import(withContext(Dispatchers.IO) { library.stageGitHub(feature.url) })
                                        }
                                    }) { Text(stringResource(R.string.skills_install)) }
                                },
                            )
                        }
                        if (onlineQuery.isNotEmpty()) {
                            item {
                                Text(stringResource(R.string.skills_online_results), style = MaterialTheme.typography.titleMedium)
                            }
                            when {
                                onlineFailed -> item { SkillListEmpty(R.string.skills_online_failed) }
                                onlineResults == null -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                                onlineResults?.isEmpty() == true -> item { SkillListEmpty(R.string.skills_no_matches) }
                            }
                        }
                        val directoryResults = when {
                            browsingCatalog -> catalogResults.subList(0, visibleCatalogCount)
                            onlineQuery.isNotEmpty() && !onlineFailed -> onlineResults.orEmpty()
                            else -> emptyList()
                        }
                        items(directoryResults, key = { it.id }) { result ->
                            val known = installed.any { it.name == result.name || it.name == result.slug }
                            SkillTile(
                                title = result.name,
                                description = result.repository,
                                detail = "",
                                rea = false,
                                action = {
                                    if (known) Text(
                                        stringResource(R.string.skills_installed),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ) else OutlinedButton(enabled = loaded && !busy, onClick = {
                                        operation {
                                            import(withContext(Dispatchers.IO) {
                                                library.stageGitHub(result.githubUrl, result.slug)
                                            })
                                        }
                                    }) { Text(stringResource(R.string.skills_install)) }
                                },
                            )
                        }
                        if (browsingCatalog && hasMoreCatalog) item(key = "catalog-status") {
                            if (catalogFailed) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stringResource(R.string.skills_catalog_failed),
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    TextButton(onClick = { catalogFailed = false }) {
                                        Text(stringResource(R.string.action_retry))
                                    }
                                }
                            } else {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                        }
                        if (browsingCatalog || onlineFailed) item(key = "catalog-link") {
                            TextButton(onClick = { uriHandler.openUri("https://www.skills.sh/") }) {
                                Text(stringResource(R.string.skills_catalog_link))
                            }
                        }
                    } else {
                        item(key = "skill-folders-bar") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FilterChip(
                                        selected = selectedFolderFilter == null,
                                        onClick = { selectedFolderFilter = null },
                                        label = { Text("${stringResource(R.string.skills_folder_all)} (${installed.size})") },
                                    )
                                    skillFolders.forEach { folder ->
                                        val count = installed.count { it.folder.equals(folder, ignoreCase = true) }
                                        FilterChip(
                                            selected = selectedFolderFilter.equals(folder, ignoreCase = true),
                                            onClick = {
                                                selectedFolderFilter = if (selectedFolderFilter.equals(folder, ignoreCase = true)) null else folder
                                            },
                                            leadingIcon = { Icon(Icons.Default.Folder, null, Modifier.size(16.dp)) },
                                            label = { Text("$folder ($count)") },
                                        )
                                    }
                                    val unfiledCount = installed.count { it.folder == null }
                                    if (unfiledCount > 0 || skillFolders.isNotEmpty()) {
                                        FilterChip(
                                            selected = selectedFolderFilter == SKILL_FOLDER_UNFILED,
                                            onClick = {
                                                selectedFolderFilter = if (selectedFolderFilter == SKILL_FOLDER_UNFILED) null else SKILL_FOLDER_UNFILED
                                            },
                                            label = { Text("${stringResource(R.string.skills_folder_unfiled)} ($unfiledCount)") },
                                        )
                                    }
                                    FilterChip(
                                        selected = false,
                                        enabled = !busy,
                                        onClick = {
                                            folderDraftName = ""
                                            showCreateFolderDialog = true
                                        },
                                        leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, Modifier.size(16.dp)) },
                                        label = { Text(stringResource(R.string.skills_folder_new)) },
                                    )
                                }
                                val activeFolder = selectedFolderFilter?.takeIf { it != SKILL_FOLDER_UNFILED }
                                if (activeFolder != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Default.Folder, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(8.dp))
                                            Text(activeFolder, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                            IconButton(
                                                enabled = !busy,
                                                onClick = {
                                                    renamingFolder = activeFolder
                                                    renameDraftName = activeFolder
                                                },
                                            ) {
                                                Icon(Icons.Default.Edit, stringResource(R.string.skills_folder_rename), Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                enabled = !busy,
                                                onClick = { deletingFolder = activeFolder },
                                            ) {
                                                Icon(Icons.Default.Delete, stringResource(R.string.skills_folder_delete), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                } else if (skillFolders.isNotEmpty()) {
                                    Text(
                                        text = stringResource(R.string.skills_folder_manage_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (loaded && installedResults.isEmpty()) item {
                            Box(Modifier.fillParentMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                SkillListEmpty(
                                    when {
                                        searchTerms.isNotEmpty() -> R.string.skills_no_matches
                                        selectedFolderFilter != null -> R.string.skills_folder_empty
                                        else -> R.string.skills_empty
                                    },
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        items(installedResults, key = { it.name }) { skill ->
                            val feature = featuredSkills.find { it.name == skill.name }
                            val isRea = skill.name == REA_SKILL
                            val expanded = expandedSkill == skill.name
                            val title = feature?.title ?: skill.name
                            val toggleDetails = { expandedSkill = if (expanded) null else skill.name }
                            val scopeLabel = stringResource(
                                when (skill.projectId) {
                                    null -> R.string.skills_all_projects
                                    projectId -> R.string.skills_this_project
                                    else -> R.string.skills_other_project
                                },
                            )
                            val folderLabel = skill.folder ?: stringResource(R.string.skills_folder_unfiled)
                            SkillTile(
                                title = title,
                                description = skill.description,
                                detail = buildString {
                                    append(if (skill.enabled) scopeLabel else stringResource(R.string.skills_disabled))
                                    append(" · ")
                                    append(stringResource(R.string.skills_folder_badge, folderLabel))
                                },
                                rea = isRea,
                                onExpand = toggleDetails,
                                expanded = expanded,
                                action = {
                                    val savedNote = SkillNotesStore.lookup(skill.name, skill.source)
                                    val hasSavedNote = savedNote != null &&
                                        (savedNote.tamilNote.isNotBlank() || savedNote.referenceUrl.isNotBlank())
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            enabled = !busy,
                                            onClick = { notesTargetSkill = skill },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Info,
                                                    contentDescription = "Tamil notes & link for $title",
                                                    tint = if (hasSavedNote) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                if (hasSavedNote) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 2.dp, y = (-2).dp)
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary),
                                                    )
                                                }
                                            }
                                        }
                                        InstalledSkillMenu(
                                            title = title,
                                            expanded = expanded,
                                            enabled = !busy,
                                            skillEnabled = skill.enabled,
                                            onToggleDetails = toggleDetails,
                                            onMoveFolder = {
                                                moveNewFolderName = skill.folder.orEmpty()
                                                movingSkill = skill
                                            },
                                            onToggleEnabled = {
                                                operation {
                                                    withContext(Dispatchers.IO) {
                                                        library.configure(skill, skill.projectId, !skill.enabled)
                                                    }
                                                }
                                            },
                                            onUninstall = { pendingRemoval = skill },
                                        )
                                    }
                                },
                            ) {
                                Text(
                                    stringResource(R.string.skills_source, skill.source),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                for (agent in AgentKind.entries) {
                                    val status = when {
                                        !skill.enabled -> R.string.skills_disabled
                                        agent !in runtimeAgents -> R.string.skills_agent_required
                                        isRea && !reaReady -> R.string.skills_setup_required
                                        isRea && agent !in reaAgents -> R.string.skills_agent_test_pending
                                        else -> R.string.skills_available
                                    }
                                    Text("${agent.title} · ${stringResource(status)}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (isRea && !reaReady) TextButton(
                                    enabled = !busy, onClick = { operation { rea.prepareSkill() } },
                                ) { Text(stringResource(R.string.skills_setup_required)) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (projectId != null) TextButton(enabled = !busy, onClick = {
                                        operation {
                                            withContext(Dispatchers.IO) {
                                                library.configure(skill, if (skill.projectId == null) projectId else null, skill.enabled)
                                            }
                                        }
                                    }) { Text(scopeLabel) }
                                    TextButton(enabled = !busy, onClick = {
                                        moveNewFolderName = skill.folder.orEmpty()
                                        movingSkill = skill
                                    }) { Text(stringResource(R.string.skills_folder_move)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (github) AlertDialog(
        onDismissRequest = { github = false },
        title = { Text(stringResource(R.string.skills_github)) },
        text = { OutlinedTextField(address, { address = it }, label = { Text(stringResource(R.string.skills_github_address)) }, singleLine = true) },
        confirmButton = {
            TextButton(enabled = address.isNotBlank(), onClick = {
                github = false
                operation { import(withContext(Dispatchers.IO) { library.stageGitHub(address) }) }
            }) { Text(stringResource(R.string.skills_find)) }
        },
        dismissButton = { TextButton(onClick = { github = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
    staged?.let { source ->
        AlertDialog(
            onDismissRequest = { if (!busy) staged = null },
            title = { Text(stringResource(R.string.skills_choose)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(choices) { (directory, name) ->
                        TextButton(enabled = !busy, onClick = {
                            operation {
                                withContext(Dispatchers.IO) { library.install(directory, source.source, targetProject) }
                                staged = null
                                showInstalledSkill()
                            }
                        }) { Text(name) }
                    }
                }
            },
            confirmButton = { TextButton(enabled = !busy, onClick = { staged = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    pendingRemoval?.let { skill ->
        val title = featuredSkills.find { it.name == skill.name }?.title ?: skill.name
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(R.string.skills_uninstall)) },
            text = { Text(stringResource(R.string.skills_uninstall_confirm, title)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRemoval = null
                    operation {
                        withContext(Dispatchers.IO) { library.uninstall(skill) }
                        if (expandedSkill == skill.name) expandedSkill = null
                        onSkillUninstalled(skill.name)
                    }
                }) { Text(stringResource(R.string.skills_uninstall)) }
            },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (showCreateFolderDialog) AlertDialog(
        onDismissRequest = { showCreateFolderDialog = false },
        title = { Text(stringResource(R.string.skills_folder_new)) },
        text = {
            OutlinedTextField(
                value = folderDraftName,
                onValueChange = { folderDraftName = it.take(40) },
                label = { Text(stringResource(R.string.skills_folder_name_label)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                enabled = folderDraftName.isNotBlank() && !busy,
                onClick = {
                    val requested = folderDraftName
                    showCreateFolderDialog = false
                    operation {
                        val created = withContext(Dispatchers.IO) { library.createFolder(requested) }
                        selectedFolderFilter = created
                        discover = false
                    }
                },
            ) { Text(stringResource(R.string.skills_folder_save)) }
        },
        dismissButton = {
            TextButton(onClick = { showCreateFolderDialog = false }) { Text(stringResource(R.string.action_cancel)) }
        },
    )
    renamingFolder?.let { oldName ->
        AlertDialog(
            onDismissRequest = { renamingFolder = null },
            title = { Text(stringResource(R.string.skills_folder_rename)) },
            text = {
                OutlinedTextField(
                    value = renameDraftName,
                    onValueChange = { renameDraftName = it.take(40) },
                    label = { Text(stringResource(R.string.skills_folder_name_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameDraftName.isNotBlank() && !busy,
                    onClick = {
                        val target = renameDraftName
                        renamingFolder = null
                        operation {
                            val renamed = withContext(Dispatchers.IO) { library.renameFolder(oldName, target) }
                            if (selectedFolderFilter.equals(oldName, ignoreCase = true)) {
                                selectedFolderFilter = renamed
                            }
                        }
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
            title = { Text(stringResource(R.string.skills_folder_delete)) },
            text = { Text(stringResource(R.string.skills_folder_delete_confirm, folderName)) },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        deletingFolder = null
                        operation {
                            withContext(Dispatchers.IO) { library.deleteFolder(folderName) }
                            if (selectedFolderFilter.equals(folderName, ignoreCase = true)) {
                                selectedFolderFilter = null
                            }
                        }
                    },
                ) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingFolder = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    movingSkill?.let { skill ->
        AlertDialog(
            onDismissRequest = { movingSkill = null },
            title = { Text(stringResource(R.string.skills_folder_move)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = moveNewFolderName,
                        onValueChange = { moveNewFolderName = it.take(40) },
                        label = { Text(stringResource(R.string.skills_folder_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(Modifier.heightIn(max = 220.dp)) {
                        item {
                            TextButton(
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    movingSkill = null
                                    operation { withContext(Dispatchers.IO) { library.setFolder(skill, null) } }
                                },
                            ) { Text(stringResource(R.string.skills_folder_unfiled)) }
                        }
                        items(skillFolders, key = { it }) { folder ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        movingSkill = null
                                        operation { withContext(Dispatchers.IO) { library.setFolder(skill, folder) } }
                                    },
                                ) {
                                    Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    enabled = !busy,
                                    onClick = {
                                        movingSkill = null
                                        renamingFolder = folder
                                        renameDraftName = folder
                                    },
                                ) {
                                    Icon(Icons.Default.Edit, stringResource(R.string.skills_folder_rename), Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = moveNewFolderName.isNotBlank() && !busy,
                    onClick = {
                        val target = moveNewFolderName
                        movingSkill = null
                        operation {
                            withContext(Dispatchers.IO) { library.setFolder(skill, target) }
                        }
                    },
                ) { Text(stringResource(R.string.skills_folder_create_and_move)) }
            },
            dismissButton = {
                TextButton(onClick = { movingSkill = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    notesTargetSkill?.let { skill ->
        val feature = featuredSkills.find { it.name == skill.name }
        val displayTitle = feature?.title ?: skill.name
        val existingNote = SkillNotesStore.lookup(skill.name, skill.source) ?: SkillNote()
        SkillNotesDialog(
            skillName = displayTitle,
            initialNote = existingNote,
            onSave = { updated ->
                SkillNotesStore.save(context, skill.name, updated.copy(sourceUrl = skill.source, autoCaptured = false))
                Toast.makeText(activityContext, "Saved notes for $displayTitle", Toast.LENGTH_SHORT).show()
            },
            onOpenLink = { rawUrl ->
                val safeUrl = sanitizeClickableUrl(rawUrl)
                    ?: if (!rawUrl.trim().startsWith("http", ignoreCase = true)) sanitizeClickableUrl("https://${rawUrl.trim()}") else null
                if (safeUrl == null) {
                    Toast.makeText(activityContext, "Invalid link", Toast.LENGTH_SHORT).show()
                } else if (isFacebookLink(safeUrl)) {
                    if (!openUrlInFacebookApp(activityContext, safeUrl)) {
                        Toast.makeText(activityContext, "Facebook app not installed — opening browser", Toast.LENGTH_SHORT).show()
                        runCatching {
                            activityContext.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                } else {
                    runCatching {
                        uriHandler.openUri(safeUrl)
                    }.onFailure {
                        runCatching {
                            activityContext.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                }
            },
            onDismiss = { notesTargetSkill = null },
        )
    }
}

internal data class SkillNote(
    val tamilNote: String = "",
    val referenceUrl: String = "",
    val sourceUrl: String = "",
    val autoCaptured: Boolean = false,
)

internal object SkillNotesStore {
    private const val PREFS_NAME = "skill_custom_notes"
    private const val KEY_NOTES = "notes_json"
    private val mainHandler = Handler(Looper.getMainLooper())
    val notes = mutableStateMapOf<String, SkillNote>()
    private val backingNotes = linkedMapOf<String, SkillNote>()
    @Volatile private var loaded = false

    private val NUMBERED_SKILL_HEADING_REGEX = Regex(
        """^\s*(?:#{1,4}\s*)?\d{1,2}[.)]\s+\**([A-Za-z][A-Za-z0-9 _.-]{1,48})""",
    )
    private val HASH_SKILL_HEADING_REGEX = Regex(
        """^\s*#{2,4}\s+\**([A-Za-z][A-Za-z0-9 _.-]{1,48})""",
    )
    private val GITHUB_URL_REGEX = Regex(
        """https://github\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(?:/tree/[^\s)\]>,"'`]+)?""",
        RegexOption.IGNORE_CASE,
    )
    private val URL_ANY_REGEX = Regex(
        """https?://[^\s)\]>,"'`]+""",
        RegexOption.IGNORE_CASE,
    )
    private val TAMIL_CHAR_REGEX = Regex("""[\u0B80-\u0BFF]""")
    private val TAMIL_LABEL_REGEX = Regex(
        """(?:எதுக்கு|பயன்|விளக்கம்|எதற்காக|பயன்பாடு|முக்கியம்)\s*[:\-–]\s*(.+)""",
    )
    private val IGNORED_HEADINGS = setOf(
        "step", "steps", "note", "notes", "summary", "result", "results",
        "next", "nextsteps", "why", "how", "option", "options", "fix", "fixes",
        "change", "changes", "update", "updates", "install", "installing",
        "overview", "conclusion", "tips", "tip", "important", "warning",
        "reporoot", "directlink", "source", "release", "build", "files",
    )

    private fun normalizeKey(raw: String): String =
        raw.lowercase(java.util.Locale.US).replace(Regex("[^a-z0-9]"), "")

    private fun slugify(raw: String): String =
        raw.trim().lowercase(java.util.Locale.US)
            .replace(Regex("[^a-z0-9_-]+"), "-")
            .trim('-')

    private fun cleanUrl(raw: String): String =
        raw.trim().trimEnd('.', ',', ';', ')', ']', '"', '\'', '/')

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            loaded = true
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_NOTES, null) ?: return
            runCatching {
                val root = JSONObject(raw)
                root.keys().forEach { key ->
                    val obj = root.optJSONObject(key) ?: return@forEach
                    backingNotes[key] = SkillNote(
                        tamilNote = obj.optString("tamilNote"),
                        referenceUrl = obj.optString("referenceUrl"),
                        sourceUrl = obj.optString("sourceUrl"),
                        autoCaptured = obj.optBoolean("autoCaptured", false),
                    )
                }
            }
            publishToUiState()
        }
    }

    private fun publishToUiState() {
        val snapshot = synchronized(this) { backingNotes.toMap() }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            notes.clear()
            notes.putAll(snapshot)
        } else {
            mainHandler.post {
                notes.clear()
                notes.putAll(snapshot)
            }
        }
    }

    private fun persistLocked(context: Context) {
        val root = JSONObject()
        backingNotes.forEach { (k, v) ->
            root.put(
                k,
                JSONObject()
                    .put("tamilNote", v.tamilNote)
                    .put("referenceUrl", v.referenceUrl)
                    .put("sourceUrl", v.sourceUrl)
                    .put("autoCaptured", v.autoCaptured),
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOTES, root.toString())
            .apply()
    }

    fun lookup(skillName: String, skillSource: String = ""): SkillNote? {
        notes[skillName]?.let { return it }
        val targetNorm = normalizeKey(skillName)
        if (targetNorm.isNotEmpty()) {
            notes.entries.firstOrNull { normalizeKey(it.key) == targetNorm }?.value?.let { return it }
        }
        val cleanSource = cleanUrl(skillSource).lowercase(java.util.Locale.US)
        if (cleanSource.startsWith("https://github.com/")) {
            notes.values.firstOrNull { n ->
                val stored = cleanUrl(n.sourceUrl).lowercase(java.util.Locale.US)
                stored.isNotEmpty() && (stored == cleanSource || cleanSource.startsWith("$stored/") || stored.startsWith("$cleanSource/"))
            }?.let { return it }
        }
        return null
    }

    fun save(context: Context, skillName: String, note: SkillNote) {
        ensureLoaded(context)
        val clean = SkillNote(
            tamilNote = note.tamilNote.trim(),
            referenceUrl = note.referenceUrl.trim(),
            sourceUrl = note.sourceUrl.trim(),
            autoCaptured = note.autoCaptured,
        )
        synchronized(this) {
            // Also clear any duplicate normalized alias key if user manually saves/clears.
            val norm = normalizeKey(skillName)
            val staleKeys = backingNotes.keys.filter { it != skillName && normalizeKey(it) == norm }
            staleKeys.forEach { backingNotes.remove(it) }
            if (clean.tamilNote.isBlank() && clean.referenceUrl.isBlank()) {
                backingNotes.remove(skillName)
            } else {
                backingNotes[skillName] = clean
            }
            persistLocked(context)
        }
        publishToUiState()
    }

    /**
     * Automatically scans chat messages (fromUser to text) for Facebook links followed by
     * structured skill explanations in Tamil (e.g. "2. Find Skills ... எதுக்கு: ... https://github.com/..."),
     * and stores each skill's Tamil explanation + shared Facebook link without overwriting manual edits.
     */
    fun autoCaptureFromChatMessages(
        context: Context,
        messages: List<Pair<Boolean, String>>,
    ) {
        if (messages.isEmpty()) return
        ensureLoaded(context)
        var latestFbUrl: String? = null
        val extracted = mutableListOf<Pair<String, SkillNote>>()

        for ((_, rawText) in messages) {
            if (rawText.isBlank()) continue
            val fbUrls = URL_ANY_REGEX.findAll(rawText)
                .map { cleanUrl(it.value) }
                .filter(::isFacebookLink)
                .toList()
            if (fbUrls.isNotEmpty()) {
                latestFbUrl = fbUrls.last()
            }
            val parsedSkills = parseSkillsFromAssistantText(rawText, latestFbUrl)
            extracted.addAll(parsedSkills)
        }
        if (extracted.isEmpty()) return

        var changed = false
        synchronized(this) {
            for ((key, incoming) in extracted) {
                val targetNorm = normalizeKey(key)
                if (targetNorm.isEmpty()) continue
                val existingKey = backingNotes.keys.firstOrNull { normalizeKey(it) == targetNorm } ?: key
                val existing = backingNotes[existingKey]
                val merged = if (existing == null) {
                    incoming
                } else {
                    val nextTamil = when {
                        existing.tamilNote.isBlank() -> incoming.tamilNote
                        existing.autoCaptured && incoming.tamilNote.length > existing.tamilNote.length -> incoming.tamilNote
                        else -> existing.tamilNote
                    }
                    val nextRef = when {
                        existing.referenceUrl.isBlank() -> incoming.referenceUrl
                        existing.autoCaptured && incoming.referenceUrl.isNotBlank() && isFacebookLink(incoming.referenceUrl) -> incoming.referenceUrl
                        else -> existing.referenceUrl
                    }
                    val nextSource = existing.sourceUrl.ifBlank { incoming.sourceUrl }
                    SkillNote(
                        tamilNote = nextTamil,
                        referenceUrl = nextRef,
                        sourceUrl = nextSource,
                        autoCaptured = existing.autoCaptured,
                    )
                }
                if (merged != existing && (merged.tamilNote.isNotBlank() || merged.referenceUrl.isNotBlank())) {
                    backingNotes[existingKey] = merged
                    changed = true
                }
            }
            if (changed) {
                persistLocked(context)
            }
        }
        if (changed) {
            publishToUiState()
        }
    }

    private fun parseSkillsFromAssistantText(
        text: String,
        activeFbUrl: String?,
    ): List<Pair<String, SkillNote>> {
        // Quick exit if text has neither Tamil chars nor GitHub links.
        if (!TAMIL_CHAR_REGEX.containsMatchIn(text)) return emptyList()
        if (activeFbUrl.isNullOrBlank() && !text.contains("github.com/", ignoreCase = true)) return emptyList()

        val lines = text.lines()
        val sections = mutableListOf<Pair<String, MutableList<String>>>()
        var currentHeading: String? = null
        var currentLines = mutableListOf<String>()

        fun flushSection() {
            val h = currentHeading
            if (h != null && currentLines.isNotEmpty()) {
                sections.add(h to currentLines)
            }
        }

        for (line in lines) {
            val numbered = NUMBERED_SKILL_HEADING_REGEX.find(line)?.groupValues?.getOrNull(1)
            val hashed = if (numbered == null) HASH_SKILL_HEADING_REGEX.find(line)?.groupValues?.getOrNull(1) else null
            val candidate = (numbered ?: hashed)
                ?.trim()
                ?.trimEnd('*', ':', '-', '.', ' ')
            if (candidate != null && candidate.length in 2..48) {
                val norm = normalizeKey(candidate)
                if (norm.isNotEmpty() && norm !in IGNORED_HEADINGS &&
                    !candidate.contains("http", ignoreCase = true)
                ) {
                    flushSection()
                    currentHeading = candidate
                    currentLines = mutableListOf()
                    continue
                }
            }
            if (currentHeading != null) {
                currentLines.add(line)
            }
        }
        flushSection()

        val results = mutableListOf<Pair<String, SkillNote>>()
        for ((heading, bodyLines) in sections) {
            val bodyText = bodyLines.joinToString("\n")
            val githubUrls = GITHUB_URL_REGEX.findAll(bodyText)
                .map { cleanUrl(it.value) }
                .toList()
            val singleSkillUrl = githubUrls.firstOrNull { it.contains("/tree/", ignoreCase = true) }
                ?: githubUrls.firstOrNull()
            val hasTamil = TAMIL_CHAR_REGEX.containsMatchIn(bodyText)
            if (!hasTamil) continue
            // Require a GitHub URL or an explicit Tamil purpose label when linked to a Facebook post.
            val labeledTamil = TAMIL_LABEL_REGEX.find(bodyText)?.groupValues?.getOrNull(1)?.trim()
                ?.trim('*', '`', ' ')
            if (singleSkillUrl == null && labeledTamil.isNullOrBlank()) continue

            val fallbackTamil = if (labeledTamil.isNullOrBlank()) {
                bodyLines
                    .map { it.trim().trimStart('•', '-', '*', ' ') }
                    .firstOrNull { line ->
                        TAMIL_CHAR_REGEX.containsMatchIn(line) &&
                            !line.contains("http://", true) &&
                            !line.contains("https://", true) &&
                            !line.contains("Direct Single-Skill Link", true) &&
                            !line.contains("Repo Root", true) &&
                            line.length >= 12
                    }
                    ?.replace(Regex("""[*`]+"""), "")
                    ?.trim()
                    .orEmpty()
            } else {
                labeledTamil.replace(Regex("""[*`]+"""), "").trim()
            }
            if (fallbackTamil.isBlank() && activeFbUrl.isNullOrBlank()) continue

            val slugKey = singleSkillUrl
                ?.takeIf { it.contains("/tree/", ignoreCase = true) }
                ?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
                ?.let(::slugify)
                ?.takeIf { it.isNotBlank() }
                ?: slugify(heading)

            if (slugKey.isNotBlank()) {
                results.add(
                    slugKey to SkillNote(
                        tamilNote = fallbackTamil,
                        referenceUrl = activeFbUrl.orEmpty(),
                        sourceUrl = singleSkillUrl.orEmpty(),
                        autoCaptured = true,
                    ),
                )
            }
        }
        return results
    }
}

@Composable
private fun SkillNotesDialog(
    skillName: String,
    initialNote: SkillNote,
    onSave: (SkillNote) -> Unit,
    onOpenLink: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val hasContent = initialNote.tamilNote.isNotBlank() || initialNote.referenceUrl.isNotBlank()
    var isEditing by remember(skillName) { mutableStateOf(!hasContent) }
    var tamilDraft by remember(skillName, initialNote) { mutableStateOf(initialNote.tamilNote) }
    var urlDraft by remember(skillName, initialNote) { mutableStateOf(initialNote.referenceUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = skillName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isEditing) {
                    OutlinedTextField(
                        value = tamilDraft,
                        onValueChange = { tamilDraft = it },
                        label = { Text("தமிழ் விளக்கம் (எதுக்கு யூஸ் ஆகும்)") },
                        placeholder = { Text("எ.கா: நீங்கள் என்ன project build பண்றீங்கன்னு சொன்னா best skills-ஐ தேடி install பண்ண உதவும்.") },
                        minLines = 3,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("Facebook / Reference Link") },
                        placeholder = { Text("https://www.facebook.com/...") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    if (initialNote.tamilNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "தமிழ் விளக்கம்",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = initialNote.tamilNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    if (initialNote.referenceUrl.isNotBlank()) {
                        val isFb = isFacebookLink(initialNote.referenceUrl)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenLink(initialNote.referenceUrl) },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (isFb) "Open in Facebook App" else "Open Reference Link",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = initialNote.referenceUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isEditing) {
                Button(
                    onClick = {
                        onSave(SkillNote(tamilDraft, urlDraft))
                        isEditing = false
                        if (tamilDraft.isBlank() && urlDraft.isBlank()) {
                            onDismiss()
                        }
                    },
                ) {
                    Text("Save")
                }
            } else {
                TextButton(onClick = { isEditing = true }) {
                    Text("Edit")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun InstalledSkillMenu(
    title: String,
    expanded: Boolean,
    enabled: Boolean,
    skillEnabled: Boolean,
    onToggleDetails: () -> Unit,
    onMoveFolder: () -> Unit,
    onToggleEnabled: () -> Unit,
    onUninstall: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(enabled = enabled, onClick = { menuOpen = true }) {
            Icon(Icons.Default.MoreVert, stringResource(R.string.skills_actions, title))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (expanded) R.string.skills_hide_details else R.string.skills_view_details)) },
                onClick = { menuOpen = false; onToggleDetails() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.skills_folder_move)) },
                onClick = { menuOpen = false; onMoveFolder() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (skillEnabled) R.string.skills_disable else R.string.skills_enable)) },
                onClick = { menuOpen = false; onToggleEnabled() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.skills_uninstall), color = MaterialTheme.colorScheme.error) },
                onClick = { menuOpen = false; onUninstall() },
            )
        }
    }
}

@Composable
private fun SkillListEmpty(message: Int, textAlign: TextAlign = TextAlign.Start) {
    Text(
        stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
        textAlign = textAlign,
    )
}

@Composable
private fun SkillTile(
    title: String,
    description: String,
    detail: String,
    rea: Boolean,
    action: @Composable () -> Unit,
    onExpand: (() -> Unit)? = null,
    expanded: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .then(if (onExpand != null) Modifier.clickable(onClick = onExpand) else Modifier)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (rea) Icons.Default.Search else Icons.Default.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (detail.isNotEmpty()) {
                        Text(detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                action()
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
            }
        }
    }
}

internal fun slashSkillQuery(draft: String): String? {
    if (!draft.startsWith('/')) return null
    val query = draft.substring(1)
    return query.takeIf { it.all { char -> char.isLetterOrDigit() || char == '-' || char == '_' } }
}

@Composable
internal fun ChatSkillPicker(projectId: String, query: String, onChoose: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val library = remember(context) { SkillLibrary(context) }
    val rea = remember(context) { OnDeviceRea(context) }
    val scope = rememberCoroutineScope()
    var skills by remember(projectId) { mutableStateOf<List<InstalledSkill>?>(null) }
    var failed by remember(projectId) { mutableStateOf(false) }
    var installingSkillKey by remember { mutableStateOf<String?>(null) }
    var installError by remember { mutableStateOf<String?>(null) }

    // Paginated SkillDirectory catalog (same infinite-scroll source as Skills -> Discover)
    var catalogResults by remember { mutableStateOf(emptyList<DirectorySkill>()) }
    var visibleCatalogCount by remember { mutableStateOf(0) }
    var nextCatalogPage by remember { mutableStateOf<Int?>(0) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogFailed by remember { mutableStateOf(false) }

    // Online search results when user types >= 2 chars after "/"
    var searchResults by remember { mutableStateOf<List<DirectorySkill>?>(null) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val trimmedQuery = query.trim()
    val browsingCatalog = trimmedQuery.isEmpty()

    LaunchedEffect(context, projectId) {
        try {
            skills = withContext(Dispatchers.IO) { library.installed() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }

    suspend fun loadNextCatalogBatch() {
        if (catalogLoading || (visibleCatalogCount >= catalogResults.size && nextCatalogPage == null)) return
        catalogLoading = true
        catalogFailed = false
        try {
            val batchEnd = visibleCatalogCount + CATALOG_BATCH_SIZE
            while (catalogResults.size < batchEnd) {
                val page = nextCatalogPage ?: break
                val result = withContext(Dispatchers.IO) { SkillDirectory.browse(page) }
                catalogResults = (catalogResults + result.skills)
                    .filterNot { it.id.lowercase() in featuredDirectoryIds }
                    .distinctBy { it.id.lowercase() }
                nextCatalogPage = result.nextPage
            }
            visibleCatalogCount = minOf(batchEnd, catalogResults.size)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            catalogFailed = true
        } finally {
            catalogLoading = false
        }
    }

    // Load the first catalog page immediately when "/" popup opens
    LaunchedEffect(browsingCatalog) {
        if (browsingCatalog && visibleCatalogCount == 0 && nextCatalogPage != null && !catalogFailed) {
            loadNextCatalogBatch()
        }
    }

    // Search SkillDirectory online when query has >= 2 chars
    LaunchedEffect(trimmedQuery) {
        if (trimmedQuery.length < 2) {
            searchResults = null
            searchFailed = false
            searchLoading = false
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(350)
        searchLoading = true
        searchFailed = false
        try {
            searchResults = withContext(Dispatchers.IO) { SkillDirectory.search(trimmedQuery) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            searchFailed = true
        } finally {
            searchLoading = false
        }
    }

    data class PickerSkillItem(
        val key: String,
        val name: String,
        val title: String,
        val description: String,
        val installed: InstalledSkill?,
        val featured: com.jarves.mh.runtime.FeaturedSkill? = null,
        val directory: DirectorySkill? = null,
    )

    val installedList = skills.orEmpty()
    val installedByName = installedList.associateBy { it.name }
    val localItems = remember(installedList) {
        val list = mutableListOf<PickerSkillItem>()
        val seen = mutableSetOf<String>()
        featuredSkills.forEach { feature ->
            if (seen.add(feature.name.lowercase())) {
                list += PickerSkillItem(
                    key = "feat:${feature.name}",
                    name = feature.name,
                    title = feature.title,
                    description = feature.description,
                    installed = installedByName[feature.name],
                    featured = feature,
                )
            }
        }
        installedList.forEach { skill ->
            if (seen.add(skill.name.lowercase())) {
                list += PickerSkillItem(
                    key = "inst:${skill.name}",
                    name = skill.name,
                    title = skill.name,
                    description = skill.description,
                    installed = skill,
                )
            }
        }
        list
    }
    val filteredLocal = localItems.filter { item ->
        trimmedQuery.isEmpty() ||
            item.name.contains(trimmedQuery, ignoreCase = true) ||
            item.title.contains(trimmedQuery, ignoreCase = true) ||
            item.description.contains(trimmedQuery, ignoreCase = true)
    }
    val localNames = localItems.map { it.name.lowercase() }.toSet()
    val remoteSource = when {
        browsingCatalog -> catalogResults.take(visibleCatalogCount)
        trimmedQuery.length >= 2 && !searchFailed -> searchResults.orEmpty()
        else -> emptyList()
    }
    val remoteItems = remoteSource
        .filterNot { it.name.lowercase() in localNames || it.slug.lowercase() in localNames }
        .map { dir ->
            val known = installedList.firstOrNull { it.name == dir.name || it.name == dir.slug }
            PickerSkillItem(
                key = "dir:${dir.id}",
                name = known?.name ?: dir.slug.ifBlank { dir.name },
                title = dir.name,
                description = dir.repository,
                installed = known,
                directory = dir,
            )
        }
    val matches = filteredLocal + remoteItems
    val hasMoreCatalog = visibleCatalogCount < catalogResults.size || nextCatalogPage != null

    // Trigger infinite scroll load when scrolling near the bottom of the popup
    if (browsingCatalog && hasMoreCatalog && !catalogFailed && !catalogLoading) {
        val prefetchIndex = (matches.size - 3).coerceAtLeast(0)
        LaunchedEffect(prefetchIndex, matches.size, listState) {
            snapshotFlow {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                lastVisible != null && lastVisible >= prefetchIndex
            }.first { it }
            loadNextCatalogBatch()
        }
    }

    fun installItem(item: PickerSkillItem) {
        if (installingSkillKey != null) return
        installingSkillKey = item.key
        installError = null
        scope.launch {
            try {
                when {
                    item.featured?.name == REA_SKILL -> {
                        val directory = rea.prepareSkill()
                        withContext(Dispatchers.IO) {
                            library.install(directory, item.featured.url, null)
                        }
                    }
                    item.featured != null -> {
                        val staged = withContext(Dispatchers.IO) { library.stageGitHub(item.featured.url) }
                        withContext(Dispatchers.IO) {
                            staged.use { source ->
                                val target = source.choices.firstOrNull { it.name == item.featured.name } ?: source.choices.first()
                                library.install(target, source.source, null)
                            }
                        }
                    }
                    item.directory != null -> {
                        val dir = item.directory
                        val staged = withContext(Dispatchers.IO) { library.stageGitHub(dir.githubUrl, dir.slug) }
                        withContext(Dispatchers.IO) {
                            staged.use { source ->
                                val target = source.choices.firstOrNull { it.name == dir.slug || it.name == dir.name } ?: source.choices.first()
                                library.install(target, source.source, null)
                            }
                        }
                    }
                }
                skills = withContext(Dispatchers.IO) { library.installed() }
                android.widget.Toast.makeText(
                    context,
                    "${item.title}: ${context.getString(R.string.skills_installed)}",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                installError = failure.localizedMessage ?: context.getString(R.string.skills_failed)
            } finally {
                installingSkillKey = null
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Text(
                stringResource(R.string.skills_choose),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
            )
            installError?.let { msg ->
                Text(
                    msg,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            when {
                failed -> Text(
                    stringResource(R.string.skills_failed),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                )
                skills == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                matches.isEmpty() && !catalogLoading && !searchLoading -> Text(
                    stringResource(if (trimmedQuery.isEmpty()) R.string.skills_empty else R.string.skills_no_matches),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.heightIn(max = 280.dp),
                ) {
                    items(matches, key = { it.key }) { item ->
                        val installed = item.installed
                        val isInstalled = installed != null
                        val enabled = installed != null && installed.enabled && (installed.projectId == null || installed.projectId == projectId)
                        val isInstalling = installingSkillKey == item.key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(enabled = enabled) { onChoose(item.name) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.Extension,
                                contentDescription = null,
                                tint = when {
                                    enabled -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val detail = when {
                                    installed == null -> item.description.ifBlank { stringResource(R.string.skills_not_installed) }
                                    !installed.enabled -> stringResource(R.string.skills_disabled)
                                    !enabled -> stringResource(R.string.skills_other_project)
                                    else -> item.description
                                }
                                Text(
                                    detail,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isInstalled) {
                                Text(
                                    text = stringResource(
                                        when {
                                            enabled -> R.string.skills_installed
                                            installed?.enabled == false -> R.string.skills_disabled
                                            else -> R.string.skills_other_project
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (item.featured != null || item.directory != null) {
                                if (isInstalling) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    OutlinedButton(
                                        enabled = installingSkillKey == null,
                                        onClick = { installItem(item) },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    ) {
                                        Text(stringResource(R.string.skills_install), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    if ((browsingCatalog && catalogLoading) || searchLoading) {
                        item(key = "picker-loading") {
                            LinearProgressIndicator(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    } else if (browsingCatalog && catalogFailed) {
                        item(key = "picker-retry") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.skills_catalog_failed),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = {
                                    catalogFailed = false
                                    scope.launch { loadNextCatalogBatch() }
                                }) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
