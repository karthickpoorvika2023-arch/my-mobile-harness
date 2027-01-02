package com.jarves.mh.ui

import android.Manifest
import android.app.ActivityManager
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.os.Build
import android.os.PowerManager
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import android.provider.Settings
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.widget.Toast
import com.jarves.mh.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jarves.mh.model.ActivityItem
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.AgentPermissionMode
import com.jarves.mh.model.ChangeItem
import com.jarves.mh.model.ChatMessage
import com.jarves.mh.model.ChatAttachment
import com.jarves.mh.model.DevStack
import com.jarves.mh.model.DEEPSEEK_HARNESS_PROVIDERS
import com.jarves.mh.model.DSH_PROTOCOL_PROVIDERS
import com.jarves.mh.model.DiffLine
import com.jarves.mh.model.DiffLineType
import com.jarves.mh.model.Project
import com.jarves.mh.model.ProjectKind
import com.jarves.mh.model.ProjectType
import com.jarves.mh.model.AndroidTemplate
import com.jarves.mh.model.ProjectChat
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.inferredDshApiForUrl
import com.jarves.mh.model.providersForAgent
import com.jarves.mh.model.ToolRequest
import com.jarves.mh.model.WorkspaceEntry
import com.jarves.mh.model.projectSlug
import com.jarves.mh.runtime.RuntimeExecutionService
import com.jarves.mh.runtime.RuntimeSetupService
import com.jarves.mh.runtime.supportsArm64Runtime
import com.jarves.mh.runtime.AntigravityAuthStatus
import com.jarves.mh.runtime.AndroidAction
import com.jarves.mh.runtime.AndroidBuildIssue
import com.jarves.mh.runtime.AndroidBuildStage
import com.jarves.mh.runtime.AndroidHealthCheck
import com.jarves.mh.runtime.AndroidHealthFix
import com.jarves.mh.runtime.AndroidHealthStatus
import com.jarves.mh.runtime.AndroidLogLevel
import com.jarves.mh.runtime.AndroidLogLine
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.jarves.mh.network.ConnectionValidation
import com.jarves.mh.network.DiscoveredModel
import com.jarves.mh.network.ModelDiscoveryResult
import com.jarves.mh.network.GitHubRepository
import com.jarves.mh.ui.theme.PocketBlue
import com.jarves.mh.ui.theme.PocketGreen
import com.jarves.mh.ui.theme.PocketOrange
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import com.jarves.mh.R
import com.jarves.mh.network.ReaTarget
import com.jarves.mh.ui.theme.AppLanguage
import com.jarves.mh.ui.theme.AppThemeMode
import androidx.compose.material.icons.filled.SmartToy
import android.media.MediaMetadataRetriever
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.automirrored.outlined.Toc
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExtendedFloatingActionButton

private enum class RootScreen(@StringRes val labelRes: Int, val icon: ImageVector) {
    PROJECTS(R.string.tab_projects, Icons.Default.Folder),
    CHATGPT(R.string.tab_chatgpt, Icons.Default.AutoAwesome),
    DRIVE(R.string.tab_drive, Icons.Default.CloudUpload),
    AGENT(R.string.tab_agent, Icons.Default.SmartToy),
    SETTINGS(R.string.tab_settings, Icons.Default.Settings),
}
private enum class WorkspaceTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    CHAT(R.string.tab_chat, Icons.Default.AutoAwesome),
    FILES(R.string.tab_files, Icons.Default.Folder),
    TERMINAL(R.string.tab_terminal, Icons.Default.Terminal),
    CHANGES(R.string.tab_changes, Icons.Default.Code),
    BROWSER(R.string.tab_browser, Icons.Default.Language),
    SKILLS(R.string.tab_skills, Icons.Default.Extension),
    NOTES(R.string.tab_chat, Icons.Default.EditNote),
}

@Composable
fun PocketDevApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val projectsListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            viewModel.consumeToast()
        }
    }
    BackupRestartEffect()
    state.pendingShareChoice?.let { choice ->
        val shareCtx = LocalContext.current
        var chosenAgent by remember(choice) { mutableStateOf(state.agentKind) }
        var showChatPicker by remember(choice) { mutableStateOf(false) }
        val standaloneChatsForShare = remember(choice, showChatPicker) {
            if (!showChatPicker) emptyList()
            else runCatching {
                val raw = shareCtx.getSharedPreferences("standalone_chatgpt_chats", Context.MODE_PRIVATE)
                    .getString("saved_chats_json", null) ?: return@runCatching emptyList()
                val arr = org.json.JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
                    val title = o.optString("title").ifBlank { "Chat" }
                    val updatedAt = o.optLong("updatedAt", 0L)
                    Triple(id, title, updatedAt)
                }.sortedByDescending { it.third }
            }.getOrDefault(emptyList())
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissPendingShare,
            title = { Text("Where should this go?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!choice.text.isNullOrBlank() || choice.fileCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (!choice.text.isNullOrBlank()) {
                                    Text(
                                        choice.text,
                                        fontSize = 12.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (choice.fileCount > 0) {
                                    Text(
                                        "${choice.fileCount} attachment(s)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    Text("Choose agent:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            AgentKind.ANTIGRAVITY to "Antigravity",
                            AgentKind.CHATGPT to "ChatGPT",
                            AgentKind.FREE_LLM to "FreeLLM",
                            AgentKind.CLAUDE_CODE to "Claude",
                            AgentKind.DEEPSEEK_HARNESS to "DeepSeek",
                        ).forEach { (kind, label) ->
                            val selected = chosenAgent == kind
                            FilterChip(
                                selected = selected,
                                onClick = { chosenAgent = kind },
                                label = { Text(label, fontSize = 11.sp) },
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (showChatPicker) {
                                viewModel.routePendingShareToChatGpt(chosenAgent, null)
                            } else {
                                showChatPicker = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (showChatPicker) "Open in current / latest chat" else "Open in ChatGPT tab (Normal chat)")
                    }
                    if (showChatPicker && standaloneChatsForShare.isNotEmpty()) {
                        Text("Pick a saved chat:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(standaloneChatsForShare, key = { it.first }) { (chatId, chatTitle, _) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.routePendingShareToChatGpt(chosenAgent, chatId)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Default.Chat, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            chatTitle,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (state.projects.isNotEmpty()) {
                        Text("Or choose a project:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(state.projects, key = { it.id }) { proj ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.routePendingShareToProject(proj, chosenAgent)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Default.Folder, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(proj.name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = viewModel::dismissPendingShare) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    val navigationState = rememberSaveableStateHolder()
    var showSkills by rememberSaveable { mutableStateOf(false) }
    var showMcpServers by rememberSaveable { mutableStateOf(false) }
    val activeProjectId = state.activeProject?.id
    var draftSkill by rememberSaveable(activeProjectId, state.activeChatId) { mutableStateOf<String?>(null) }
    when {
        state.startupStage == StartupStage.CHECKING -> StartupLoadingScreen(
            state = state,
            themeMode = state.themeMode,
            onToggleTheme = viewModel::toggleTheme,
        )
        !state.initialLanguageSelected && (state.startupStage == StartupStage.SETUP_REQUIRED || !state.onboardingComplete) ->
            InitialLanguageSetupScreen(
                currentLanguageCode = state.languageCode,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
                onSelectLanguage = viewModel::setLanguage,
                onContinue = viewModel::finishInitialLanguageSetup,
            )
        !state.backgroundSetupComplete && state.startupStage == StartupStage.SETUP_REQUIRED ->
            BackgroundTaskSetupScreen(
                currentLanguageCode = state.languageCode,
                onSetLanguage = viewModel::setLanguage,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
                onContinue = viewModel::finishBackgroundSetup,
            )
        state.startupStage == StartupStage.SETUP_REQUIRED -> RuntimeSetupPromptScreen(
            selectedStacks = state.selectedDevStacks,
            selectedAgent = state.agentKind,
            themeMode = state.themeMode,
            currentLanguageCode = state.languageCode,
            onSetLanguage = viewModel::setLanguage,
            onToggleTheme = viewModel::toggleTheme,
            onToggleStack = viewModel::toggleDevStack,
            onSelectAgent = viewModel::selectAgent,
            onDownload = viewModel::startRuntimeSetup,
        )
        state.startupStage == StartupStage.INSTALLING && state.showDetailedSetupProgress ->
            RuntimeInstallationScreen(
                state = state,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
            )
        state.startupStage == StartupStage.INSTALLING || state.startupStage == StartupStage.INITIALIZING ->
            StartupLoadingScreen(
                state = state,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
            )
        state.startupStage == StartupStage.ERROR -> StartupErrorScreen(
            message = state.startupError,
            isOffline = state.startupErrorIsOffline,
            logs = state.startupLogs,
            themeMode = state.themeMode,
            onToggleTheme = viewModel::toggleTheme,
            onRetry = viewModel::retryStartup,
        )
        state.startupStage == StartupStage.MODEL_SETUP && state.agentKind == AgentKind.ANTIGRAVITY ->
            AntigravityOnboardingScreen(
                state = state,
                currentLanguageCode = state.languageCode,
                onSetLanguage = viewModel::setLanguage,
                onStartLogin = viewModel::startAntigravityLogin,
                onSubmitCode = viewModel::submitAntigravityCode,
                onContinue = viewModel::finishAntigravityOnboarding,
                onSkip = viewModel::skipOnboarding,
                onSelectAgent = viewModel::chooseOnboardingAgent,
                onToggleTheme = viewModel::toggleTheme,
            )
        state.startupStage == StartupStage.MODEL_SETUP -> ProviderSetupScreen(
            initial = state.provider,
            onboarding = true,
            agentKind = state.agentKind,
            initialStep = 1,
            currentLanguageCode = state.languageCode,
            onSetLanguage = viewModel::setLanguage,
            onSave = viewModel::finishOnboarding,
            onSkip = viewModel::skipOnboarding,
            onDiscover = viewModel::discoverModels,
            onValidate = viewModel::validateProvider,
            onSelectAgent = viewModel::chooseOnboardingAgent,
            onToggleTheme = viewModel::toggleTheme,
            themeMode = state.themeMode,
        )
        state.startupStage == StartupStage.READY && !state.backgroundSetupComplete ->
            BackgroundTaskSetupScreen(
                currentLanguageCode = state.languageCode,
                onSetLanguage = viewModel::setLanguage,
                themeMode = state.themeMode,
                onToggleTheme = viewModel::toggleTheme,
                onContinue = viewModel::finishBackgroundSetup,
            )
        showMcpServers -> McpServersScreen(onBack = { showMcpServers = false })
        showSkills -> SkillsScreen(
            projectId = activeProjectId,
            onBack = { showSkills = false },
            onSkillUninstalled = { name -> if (draftSkill == name) draftSkill = null },
        )
        state.readOnlyProject != null -> ReadOnlyProjectScreen(
            state = state,
            onBack = viewModel::closeReadOnlyProject,
            onSwitchChat = viewModel::switchReadOnlyChat,
            onContinueHere = viewModel::activateReadOnlyProject,
        )
        activeProjectId != null && state.workspaceVisible -> navigationState.SaveableStateProvider("workspace:$activeProjectId") {
            WorkspaceScreen(
                state = state,
                onBack = {
                    navigationState.removeState("workspace:$activeProjectId")
                    viewModel.closeProject()
                },
                selectedSkill = draftSkill,
                onSelectSkill = { draftSkill = it },
                onClearSkill = { draftSkill = null },
                onSend = viewModel::sendPrompt,
                onStop = viewModel::stopTask,
                onSteerFollowUp = viewModel::steerQueuedFollowUp,
                onRemoveFollowUp = viewModel::removeQueuedFollowUp,
                onMoveFollowUpToNote = viewModel::moveQueuedFollowUpToNotebook,
                transcribingFollowUpIds = state.transcribingFollowUpIds,
                onEnsureFollowUpSummary = viewModel::ensureQueuedFollowUpSummary,
                onApproval = viewModel::answerApproval,
                onRefreshFiles = viewModel::refreshProjectFiles,
                onLoadProjectDirectory = viewModel::loadProjectDirectory,
                onCreateWorkspaceEntry = viewModel::createWorkspaceEntry,
                onCommitAndPush = viewModel::commitAndPushProject,
                onRenameWorkspaceEntry = viewModel::renameWorkspaceEntry,
                onDeleteWorkspaceEntry = viewModel::deleteWorkspaceEntry,
                onUploadToWorkspace = viewModel::uploadToWorkspace,
                onShareWorkspaceFile = viewModel::shareWorkspaceFile,
                onSaveWorkspaceFileCopy = viewModel::saveWorkspaceFileCopy,
                onOpenFile = viewModel::openFile,
                onClearPendingJumpMessage = viewModel::clearPendingJumpMessage,
                onReviewGitDiff = viewModel::reviewWorkspaceGitDiff,
                onCloseGitDiff = viewModel::closeWorkspaceGitDiff,
                onCloseFile = viewModel::closeFile,
                onBeginFileEdit = viewModel::beginFileEdit,
                onUpdateFileDraft = viewModel::updateFileDraft,
                onCancelFileEdit = viewModel::cancelFileEdit,
                onSaveFile = viewModel::saveOpenedFile,
                onReloadFile = viewModel::reloadOpenedFile,
                onDismissFileConflict = viewModel::dismissFileConflict,
                onUndoChanges = viewModel::undoLastChanges,
                onKeepChanges = viewModel::keepLastChanges,
                onUndoFileChange = viewModel::undoFileChange,
                onKeepFileChange = viewModel::keepFileChange,
                onCreateChat = viewModel::createChat,
                onSwitchChat = viewModel::switchChat,
                onDeleteChat = viewModel::deleteProjectChat,
                onRefreshChats = viewModel::syncProjectChatTitles,
                onPinChatToFolder = viewModel::pinChatToFolder,
                onRenameChat = viewModel::renameProjectChat,
                onMoveChatToFolder = viewModel::moveProjectChatToFolder,
                onUnpinChat = viewModel::unpinChat,
                onCreatePinFolder = viewModel::createPinnedChatFolder,
                onRenamePinFolder = viewModel::renamePinnedChatFolder,
                onDeletePinFolder = viewModel::deletePinnedChatFolder,
                onOpenBackgroundChat = viewModel::openBackgroundChat,
                onSelectAgent = viewModel::selectAgent,
                onSelectPermissionMode = viewModel::selectPermissionMode,
                onSelectAntigravityModel = viewModel::setAntigravityModel,
                onRefreshAntigravityModels = { viewModel.refreshAntigravityModels(quiet = false) },
                onSelectFreeLlmModel = viewModel::setFreeLlmModel,
                onRefreshFreeLlmModels = { viewModel.refreshFreeLlmModels(autoStart = true) },
                onSelectChatGptModel = viewModel::setChatGptModel,
                onTerminalRun = viewModel::requestProjectTerminalCommand,
                onTerminalInput = viewModel::sendProjectTerminalInput,
                onTerminalInterrupt = viewModel::interruptProjectTerminalCommand,
                onTerminalPrepare = viewModel::prepareProjectTerminalCommand,
                onTerminalDraftConsumed = viewModel::consumeProjectTerminalDraft,
                onTerminalOpened = viewModel::openProjectTerminal,
                onTerminalStop = viewModel::stopProjectTerminalCommand,
                onTerminalClear = viewModel::clearProjectTerminal,
                onTerminalConfirm = viewModel::confirmProjectTerminalCommand,
                onTerminalCancel = viewModel::cancelProjectTerminalCommand,
                onUseSuggestedProjectRoot = viewModel::useSuggestedProjectRoot,
                onExportProject = viewModel::exportActiveProject,
                onReaTarget = viewModel::reaTarget,
                onAddAttachments = viewModel::addChatAttachments,
                onAddUploadedAttachments = viewModel::addUploadedChatAttachments,
                onShareChatToNewProject = viewModel::shareChatToNewProject,
                onShareChatToProject = viewModel::shareChatToProject,
                onAddRecordedAudio = viewModel::addRecordedAudioAttachment,
                onConsumeSharedPrompt = viewModel::consumePendingSharedPrompt,
                onRemoveAttachment = viewModel::removePendingAttachment,
                onMoveAttachment = viewModel::movePendingAttachment,
                onAddNotebookFiles = viewModel::addNotebookFilesToPending,
                onDeliverNotebookText = viewModel::deliverNotebookTextToChat,
                onOpenAttachment = viewModel::openChatAttachment,
                onCropAttachment = viewModel::cropChatAttachment,
                onSaveAttachmentCopy = viewModel::saveChatAttachmentCopy,
                onToggleMessageSaved = viewModel::toggleMessageSaved,
                onPinMessageToFolder = viewModel::pinMessageToFolder,
                onUnpinMessage = viewModel::unpinMessage,
                onSaveMessageToFolder = viewModel::saveMessageToFolder,
                onRemoveMessageFromSaved = viewModel::removeMessageFromSaved,
                onCreateSavedFolder = viewModel::createSavedFolder,
                onDeleteSavedFolder = viewModel::deleteSavedFolder,
                onRefreshSavedMessages = viewModel::refreshSavedMessagesInProject,
                onDeleteMessage = viewModel::deleteChatMessage,
                onEditMessage = viewModel::editChatMessage,
                onReloadMessage = viewModel::reloadChatMessage,
                onBuildAndRunAndroid = viewModel::buildAndRunAndroidApp,
                onAndroidAction = viewModel::performAndroidAction,
                onRefreshAndroidDashboard = viewModel::refreshAndroidDashboard,
                onShareAndroidApk = viewModel::shareAndroidApk,
                onSaveAndroidApk = viewModel::saveAndroidApk,
                onOpenAndroidAppDetails = viewModel::openInstalledAndroidAppDetails,
                onUninstallAndroidApp = viewModel::uninstallAndroidApp,
                onOpenAndroidIssue = viewModel::openAndroidIssue,
                onAndroidHealthFix = viewModel::performAndroidHealthFix,
                onRefreshAndroidHealth = viewModel::refreshAndroidHealth,
                onStartAndroidLogcat = viewModel::startAndroidLogcat,
                onStopAndroidLogcat = viewModel::stopAndroidLogcat,
                onToggleAndroidLogcatPause = viewModel::toggleAndroidLogcatPause,
                onClearAndroidLogcat = viewModel::clearAndroidLogcat,
                onAndroidLogcatQuery = viewModel::setAndroidLogcatQuery,
                onAndroidLogcatLevel = viewModel::setAndroidLogcatLevel,
                onOpenAndroidLogLine = viewModel::openAndroidLogLine,
                onCancelAndroidBuild = viewModel::cancelAndroidBuild,
                onCleanAndroid = viewModel::cleanAndroidProject,
                onInstallAndroidTools = { viewModel.installDevStack(DevStack.ANDROID) },
            )
        }
        else -> navigationState.SaveableStateProvider("root") {
            RootScreenHost(
                state, viewModel, projectsListState,
                onOpenSkills = { showSkills = true },
                onOpenMcpServers = { showMcpServers = true },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AntigravityOnboardingScreen(
    state: AppUiState,
    currentLanguageCode: String,
    onSetLanguage: (String) -> Unit,
    onStartLogin: () -> Unit,
    onSubmitCode: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onSelectAgent: (AgentKind) -> Unit,
    onToggleTheme: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var code by rememberSaveable { mutableStateOf("") }
    var showAgentPicker by rememberSaveable { mutableStateOf(false) }
    if (showAgentPicker) {
        AgentSwitchSheet(
            selected = AgentKind.ANTIGRAVITY,
            onSelect = { agent ->
                showAgentPicker = false
                onSelectAgent(agent)
            },
            onDismiss = { showAgentPicker = false },
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ws_agy_setup_title)) },
                actions = {
                    LanguagePickerAction(currentLanguageCode, onSetLanguage)
                    IconButton(onClick = onToggleTheme) { Icon(Icons.Default.DarkMode, stringResource(R.string.theme_toggle)) }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.ws_agy_connect_google), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.ws_agy_connect_desc),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (state.antigravityAuth.status) {
                AntigravityAuthStatus.SIGNED_OUT, AntigravityAuthStatus.ERROR -> {
                    state.antigravityAuth.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = onStartLogin, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(stringResource(R.string.agent_google_signin))
                    }
                }
                AntigravityAuthStatus.STARTING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.ws_agy_starting_login))
                }
                AntigravityAuthStatus.COMPLETING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.ws_agy_completing_signin))
                }
                AntigravityAuthStatus.AWAITING_CODE -> {
                    Text(stringResource(R.string.ws_agy_signin_opened))
                    state.antigravityAuth.authorizationUrl?.let { url ->
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(url)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ws_agy_copy_signin_url))
                        }
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(stringResource(R.string.ws_agy_authorization_code)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSubmitCode(code); code = "" },
                        enabled = code.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.ws_agy_complete_signin)) }
                }
                AntigravityAuthStatus.SIGNED_IN -> {
                    Surface(color = PocketGreen.copy(alpha = 0.12f), shape = RoundedCornerShape(14.dp)) {
                        Text(
                            state.antigravityAuth.accountEmail?.let { stringResource(R.string.ws_agy_connected_as, it) } ?: stringResource(R.string.ws_agy_google_connected),
                            Modifier.fillMaxWidth().padding(16.dp),
                            color = PocketGreen,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(stringResource(R.string.action_continue))
                    }
                }
            }
            OnboardingSecondaryActions(onChangeAgent = { showAgentPicker = true }, onSkip = onSkip)
            Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(14.dp)) {
                Text(
                    stringResource(R.string.ws_agy_auto_approval_warning),
                    Modifier.fillMaxWidth().padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InitialLanguageSetupScreen(
    currentLanguageCode: String,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onSelectLanguage: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Mobile Harness", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.theme_toggle),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        stringResource(R.string.language_welcome_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.language_welcome_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    AppLanguage.entries.forEachIndexed { index, lang ->
                        val isSelected = (currentLanguageCode == lang.code) ||
                            (currentLanguageCode.isBlank() && lang == AppLanguage.SYSTEM)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLanguage(lang.code) }
                                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang == AppLanguage.SYSTEM) {
                                        stringResource(R.string.language_system_default)
                                    } else {
                                        lang.nativeName
                                    },
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (lang != AppLanguage.SYSTEM) {
                                    Text(
                                        text = lang.displayName,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = stringResource(R.string.ws_selected),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (index != AppLanguage.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    stringResource(R.string.action_continue),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun LanguagePickerAction(
    currentLanguageCode: String,
    onSelectLanguage: (String) -> Unit,
) {
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { showLanguageDialog = true }) {
        Icon(
            Icons.Default.Language,
            contentDescription = stringResource(R.string.language_choose_title),
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguageCode = currentLanguageCode,
            onSelectLanguage = {
                onSelectLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    currentLanguageCode: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Language, contentDescription = null) },
        title = { Text(stringResource(R.string.language_choose_title)) },
        text = {
            Column {
                AppLanguage.entries.forEach { language ->
                    val selected = AppLanguage.fromCode(currentLanguageCode) == language
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(language.code) }
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else Color.Transparent,
                                RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (language == AppLanguage.SYSTEM) stringResource(R.string.language_system_default)
                            else language.nativeName,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        if (selected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackgroundTaskSetupScreen(
    currentLanguageCode: String = "system",
    onSetLanguage: (String) -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val powerManager = context.getSystemService(PowerManager::class.java)
    fun notificationsAllowed(): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return runtimeGranted && androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    fun batteryUnrestricted(): Boolean = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var notificationGranted by remember { mutableStateOf(notificationsAllowed()) }
    var batteryGranted by remember { mutableStateOf(batteryUnrestricted()) }
    var notificationDenied by rememberSaveable { mutableStateOf(false) }
    var taskProtectionConfirmed by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationGranted = notificationsAllowed()
        notificationDenied = !granted
        if (notificationGranted) currentStep = 1
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        notificationGranted = notificationsAllowed()
        if (notificationGranted) currentStep = 1
    }
    val batteryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        batteryGranted = batteryUnrestricted()
        if (batteryGranted) currentStep = 2
    }

    LaunchedEffect(Unit) {
        notificationGranted = notificationsAllowed()
        batteryGranted = batteryUnrestricted()
    }

    val currentIcon = when (currentStep) {
        0 -> Icons.Default.Notifications
        1 -> Icons.Default.BatterySaver
        else -> Icons.Default.Shield
    }
    val currentTitle = when (currentStep) {
        0 -> stringResource(R.string.bg_notifications_title)
        1 -> stringResource(R.string.bg_reliability_title)
        else -> stringResource(R.string.bg_protection_title)
    }
    val currentDescription = when (currentStep) {
        0 -> stringResource(R.string.bg_notifications_desc)
        1 -> stringResource(R.string.bg_reliability_desc)
        else -> stringResource(R.string.bg_protection_desc)
    }
    val currentPrivacyNote = when (currentStep) {
        0 -> stringResource(R.string.bg_notifications_privacy)
        1 -> stringResource(R.string.bg_reliability_privacy)
        else -> stringResource(R.string.bg_protection_privacy)
    }
    val currentGranted = when (currentStep) {
        0 -> notificationGranted
        1 -> batteryGranted
        else -> taskProtectionConfirmed
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Mobile Harness", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    LanguagePickerAction(currentLanguageCode, onSetLanguage)
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.theme_toggle),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.bg_setup_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.bg_setup_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(18.dp))
            StepDots(currentStep)
            Spacer(Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    PermissionSummaryRow(Icons.Default.Notifications, stringResource(R.string.bg_step_notifications), notificationGranted, currentStep == 0)
                    HorizontalDivider(modifier = Modifier.padding(start = 58.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PermissionSummaryRow(Icons.Default.BatterySaver, stringResource(R.string.bg_step_background), batteryGranted, currentStep == 1)
                    HorizontalDivider(modifier = Modifier.padding(start = 58.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PermissionSummaryRow(Icons.Default.Shield, stringResource(R.string.bg_step_task_protection), taskProtectionConfirmed, currentStep == 2)
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(currentIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.bg_step_indicator, currentStep + 1, 3), color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Text(currentTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (currentGranted) Icon(Icons.Default.Check, stringResource(R.string.bg_status_granted), tint = PocketGreen)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(currentDescription, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(currentPrivacyNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            when (currentStep) {
                                0 -> when {
                                    notificationGranted -> currentStep = 1
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationDenied -> {
                                        // Targets below API 33 can have notification prompts tied to
                                        // channel creation. Create channels only after this explicit tap.
                                        RuntimeExecutionService.ensureNotificationChannels(context)
                                        RuntimeSetupService.ensureNotificationChannel(context)
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    else -> notificationSettingsLauncher.launch(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(
                                            Settings.EXTRA_APP_PACKAGE,
                                            context.packageName,
                                        ),
                                    )
                                }
                                1 -> if (batteryGranted) {
                                    currentStep = 2
                                } else {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    runCatching { batteryLauncher.launch(intent) }
                                        .onFailure {
                                            batteryLauncher.launch(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.parse("package:${context.packageName}"),
                                                ),
                                            )
                                        }
                                }
                                else -> {
                                    taskProtectionConfirmed = true
                                    onContinue()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            when (currentStep) {
                                0 -> if (notificationGranted) stringResource(R.string.action_next) else if (notificationDenied) stringResource(R.string.bg_notifications_settings) else stringResource(R.string.bg_notifications_allow)
                                1 -> if (batteryGranted) stringResource(R.string.action_next) else stringResource(R.string.bg_reliability_settings)
                                else -> stringResource(R.string.bg_protection_enable)
                            },
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                    }
                    if (currentStep < 2 && !currentGranted) {
                        TextButton(
                            onClick = { currentStep += 1 },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (currentStep == 0) stringResource(R.string.bg_notifications_skip) else stringResource(R.string.bg_reliability_skip))
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.bg_setup_footer),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PermissionSummaryRow(
    icon: ImageVector,
    title: String,
    complete: Boolean,
    active: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            tint = if (active) MaterialTheme.colorScheme.primary else if (complete) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        )
        when {
            complete -> Icon(Icons.Default.Check, stringResource(R.string.bg_status_granted), tint = PocketGreen, modifier = Modifier.size(18.dp))
            active -> Text(stringResource(R.string.bg_status_required), color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            else -> Text(stringResource(R.string.bg_status_next), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

private data class DevStackVisuals(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color,
    val tag: String,
)

private fun getDevStackVisuals(stack: DevStack): DevStackVisuals = when (stack) {
    DevStack.WEB -> DevStackVisuals(
        icon = Icons.Default.Language,
        accentColor = Color(0xFF38BDF8),
        tag = "HTML · CSS · JS · TS",
    )
    DevStack.PYTHON -> DevStackVisuals(
        icon = Icons.Default.Terminal,
        accentColor = Color(0xFFFBBF24),
        tag = "python3 + pip + venv",
    )
    DevStack.ANDROID -> DevStackVisuals(
        icon = Icons.Default.Android,
        accentColor = Color(0xFF4ADE80),
        tag = "OpenJDK build tools",
    )
    DevStack.CPP -> DevStackVisuals(
        icon = Icons.Default.Memory,
        accentColor = Color(0xFFA78BFA),
        tag = "gcc + g++ + cmake",
    )
    DevStack.PHP -> DevStackVisuals(
        icon = Icons.Default.Dns,
        accentColor = Color(0xFF818CF8),
        tag = "php-cli + Composer",
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuntimeSetupPromptScreen(
    selectedStacks: Set<DevStack>,
    selectedAgent: AgentKind = AgentKind.CLAUDE_CODE,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    currentLanguageCode: String = "system",
    onSetLanguage: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onToggleStack: (DevStack) -> Unit,
    onSelectAgent: (AgentKind) -> Unit = {},
    onDownload: () -> Unit,
) {
    val context = LocalContext.current
    val activityManager = context.getSystemService(ActivityManager::class.java)
    val memoryInfo = remember { ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo) }
    val totalRamGb = memoryInfo.totalMem.toDouble() / 1_073_741_824.0
    val totalRamLabel = String.format(java.util.Locale.US, "%.1f", totalRamGb)
    val arm64 = supportsArm64Runtime(Build.SUPPORTED_ABIS, System.getProperty("os.arch"))
    // Android reports usable physical memory after hardware/GPU reservations.
    // RAM is therefore informational; it must not reject nominal 4 GB phones.
    val compatible = arm64

    var currentStep by remember { mutableIntStateOf(0) }
    val setupScrollState = rememberScrollState()

    LaunchedEffect(currentStep) {
        setupScrollState.scrollTo(0)
    }

    if (currentStep > 0) {
        BackHandler { currentStep = 0 }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Mobile Harness", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    if (currentStep > 0) {
                        IconButton(onClick = { currentStep = 0 }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    LanguagePickerAction(currentLanguageCode, onSetLanguage)
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.theme_toggle),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 22.dp)
                .verticalScroll(setupScrollState),
        ) {
            Spacer(Modifier.height(8.dp))

            if (currentStep == 0) {
                // Step 0: Device Compatibility & Verification
                Text(
                    text = stringResource(R.string.runtime_setup_device_check_badge),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.runtime_setup_device_ready_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.runtime_setup_device_ready_desc),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )

                Spacer(Modifier.height(20.dp))

                // Hardware & Compatibility Specs Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Speed,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        stringResource(R.string.runtime_setup_sys_compat),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        if (compatible) stringResource(R.string.runtime_setup_device_ready) else stringResource(R.string.runtime_setup_device_unsupported),
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (compatible) PocketGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                border = BorderStroke(0.5.dp, if (compatible) PocketGreen.copy(alpha = 0.35f) else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = if (compatible) stringResource(R.string.runtime_setup_status_ready) else stringResource(R.string.runtime_setup_status_unsupported),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (compatible) PocketGreen else MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), thickness = 1.dp)

                        SpecRow(
                            icon = Icons.Default.Memory,
                            label = stringResource(R.string.runtime_setup_memory_ram),
                            value = stringResource(R.string.runtime_setup_ram_usable, totalRamLabel),
                            statusOk = true,
                        )

                        SpecRow(
                            icon = Icons.Default.Code,
                            label = stringResource(R.string.runtime_setup_processor),
                            value = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
                            statusOk = arm64,
                        )

                        SpecRow(
                            icon = Icons.Default.Storage,
                            label = stringResource(R.string.runtime_setup_download_req),
                            value = stringResource(R.string.runtime_setup_download_range),
                            statusOk = true,
                        )
                        Text(
                            stringResource(R.string.runtime_setup_download_based_on_tools),
                            modifier = Modifier.padding(start = 26.dp),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // A fresh install can bring back a previous install's data before setup.
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.backup_restore_on_setup_desc),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BackupRestoreSection(busy = false, compact = true)
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { currentStep = 1 },
                    enabled = compatible,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (compatible) stringResource(R.string.runtime_setup_continue_to_tools) else stringResource(R.string.runtime_setup_device_not_supported),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.runtime_setup_change_tools_later),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    stringResource(R.string.runtime_setup_toolchain_badge),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.runtime_setup_choose_tools_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.runtime_setup_choose_tools_desc),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )

                Spacer(Modifier.height(18.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Terminal, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (BuildConfig.OFFLINE_RUNTIME_BUNDLES) stringResource(R.string.runtime_setup_core_runtime) else stringResource(R.string.runtime_setup_core_runtime_download),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            )
                            Text("Ubuntu  ·  Node.js  ·  npm  ·  Git", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        }
                        Icon(Icons.Default.Check, stringResource(R.string.tools_included), tint = PocketGreen, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(stringResource(R.string.runtime_setup_coding_agent_badge), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                Spacer(Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        AgentKind.entries.forEachIndexed { index, agent ->
                            AgentChoiceRow(
                                agent = agent,
                                title = stringResource(agent.titleRes()),
                                subtitle = stringResource(agent.subtitleRes()),
                                recommendedLabel = stringResource(R.string.agent_recommended),
                                selected = selectedAgent == agent,
                                onClick = { onSelectAgent(agent) },
                            )
                            if (index != AgentKind.entries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 62.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
                Text(
                    stringResource(R.string.runtime_setup_coding_agent_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp),
                )

                Spacer(Modifier.height(18.dp))
                Text(stringResource(R.string.runtime_setup_optional_toolchains_badge), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                Spacer(Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        DevStack.entries.forEachIndexed { index, stack ->
                            DevStackChoiceRow(
                                stack = stack,
                                selected = stack == DevStack.WEB || stack in selectedStacks,
                                locked = stack == DevStack.WEB,
                                onClick = { onToggleStack(stack) },
                            )
                            if (index != DevStack.entries.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(start = 62.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storage, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        toolchainDownloadSummary(selectedStacks, selectedAgent),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onDownload,
                    enabled = compatible,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (compatible) stringResource(R.string.runtime_setup_install_btn) else stringResource(R.string.runtime_setup_device_not_supported),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        if (compatible) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

private const val CORE_RUNTIME_DOWNLOAD_MB = 69
private const val CLAUDE_RUNTIME_DOWNLOAD_MB = 72
private const val DSH_RUNTIME_DOWNLOAD_MB = 27
private const val AGY_RUNTIME_DOWNLOAD_MB = 40
private const val PYTHON_RUNTIME_DOWNLOAD_MB = 55
private const val ANDROID_RUNTIME_DOWNLOAD_MB = 570

@Composable
private fun setupTimeEstimate(selected: Set<DevStack>): String {
    var minimumMinutes = 3
    var maximumMinutes = 5
    if (DevStack.PYTHON in selected) {
        minimumMinutes += 1
        maximumMinutes += 2
    }
    if (DevStack.ANDROID in selected) {
        minimumMinutes += 7
        maximumMinutes += 10
    }
    if (DevStack.CPP in selected) {
        minimumMinutes += 3
        maximumMinutes += 5
    }
    if (DevStack.PHP in selected) {
        minimumMinutes += 2
        maximumMinutes += 4
    }
    return stringResource(R.string.setup_time_minutes, minimumMinutes, maximumMinutes)
}

@Composable
private fun stackDownloadLabel(stack: DevStack): String = when {
    stack == DevStack.WEB -> " · " + stringResource(R.string.ws_stack_included)
    BuildConfig.OFFLINE_RUNTIME_BUNDLES && stack in setOf(DevStack.PYTHON, DevStack.ANDROID) -> " · " + stringResource(R.string.ws_stack_included)
    !BuildConfig.OFFLINE_RUNTIME_BUNDLES && stack == DevStack.PYTHON -> " · 55 MB"
    !BuildConfig.OFFLINE_RUNTIME_BUNDLES && stack == DevStack.ANDROID -> " · 570 MB"
    else -> ""
}

@Composable
private fun toolchainDownloadSummary(selected: Set<DevStack>, agent: AgentKind): String {
    if (BuildConfig.OFFLINE_RUNTIME_BUNDLES) return stringResource(R.string.ws_bundles_included_offline)
    val total = CORE_RUNTIME_DOWNLOAD_MB +
        when (agent) {
            AgentKind.CLAUDE_CODE -> CLAUDE_RUNTIME_DOWNLOAD_MB
            AgentKind.DEEPSEEK_HARNESS -> DSH_RUNTIME_DOWNLOAD_MB
            AgentKind.ANTIGRAVITY -> AGY_RUNTIME_DOWNLOAD_MB
            AgentKind.CHATGPT, AgentKind.FREE_LLM -> 0
        } +
        (if (DevStack.PYTHON in selected) PYTHON_RUNTIME_DOWNLOAD_MB else 0) +
        (if (DevStack.ANDROID in selected) ANDROID_RUNTIME_DOWNLOAD_MB else 0)
    val laterPackages = selected.intersect(setOf(DevStack.CPP, DevStack.PHP))
    val downloadText = stringResource(R.string.ws_download_total_mb, total)
    val laterText = stringResource(R.string.ws_download_c_php_later)
    val wifiText = stringResource(R.string.ws_download_wifi_recommended)
    return buildString {
        append(downloadText)
        if (laterPackages.isNotEmpty()) append(" · ").append(laterText)
        if (total >= 500) append(" · ").append(wifiText)
    }
}

@Composable
private fun DevStackChoiceRow(
    stack: DevStack,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
) {
    val visuals = getDevStackVisuals(stack)
    val conciseDescription = when (stack) {
        DevStack.WEB -> stringResource(R.string.ws_stack_desc_web)
        DevStack.PYTHON -> stringResource(R.string.ws_stack_desc_python)
        DevStack.ANDROID -> stringResource(R.string.ws_stack_desc_android)
        DevStack.CPP -> stringResource(R.string.ws_stack_desc_cpp)
        DevStack.PHP -> stringResource(R.string.ws_stack_desc_php)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(enabled = !locked, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(visuals.icon, null, tint = visuals.accentColor, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stack.localizedLabel() + stackDownloadLabel(stack),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(1.dp))
            Text(conciseDescription, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(21.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(6.dp))
                .border(
                    1.5.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(Icons.Default.Check, stringResource(R.string.ws_selected), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun AgentChoiceRow(
    agent: AgentKind,
    title: String,
    subtitle: String,
    recommendedLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (agent) {
        AgentKind.CLAUDE_CODE -> Color(0xFFD97757)
        AgentKind.DEEPSEEK_HARNESS -> Color(0xFF4D6BFE)
        AgentKind.ANTIGRAVITY -> Color(0xFF4285F4)
        AgentKind.CHATGPT -> Color(0xFF10A37F)
        AgentKind.FREE_LLM -> Color(0xFF8B5CF6)
    }
    val mark = when (agent) {
        AgentKind.CLAUDE_CODE -> "CC"
        AgentKind.DEEPSEEK_HARNESS -> "DS"
        AgentKind.ANTIGRAVITY -> "AG"
        AgentKind.CHATGPT -> "GP"
        AgentKind.FREE_LLM -> "FL"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(accent.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(mark, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                if (agent == AgentKind.DEEPSEEK_HARNESS) {
                    Spacer(Modifier.width(7.dp))
                    Surface(
                        color = PocketOrange.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            recommendedLabel,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            color = PocketOrange,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(1.dp))
            Text(agent.downloadNote, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(21.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(9.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentSwitchSheet(
    selected: AgentKind,
    onSelect: (AgentKind) -> Unit,
    onDismiss: () -> Unit,
) {
    // Resolve text before entering ModalBottomSheet. Dialog windows can expose
    // the activity's base resources instead of our dynamically localized context.
    val localizedContext = LocalContext.current
    val sheetTitle = localizedContext.getString(R.string.agent_choose_title)
    val sheetDescription = localizedContext.getString(R.string.agent_choose_desc)
    val recommendedLabel = localizedContext.getString(R.string.agent_recommended)
    val agentLabels = AgentKind.entries.associateWith { agent ->
        localizedContext.getString(agent.titleRes()) to
            localizedContext.getString(agent.subtitleRes())
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                sheetTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                sheetDescription,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    AgentKind.entries.forEachIndexed { index, agent ->
                        val labels = agentLabels.getValue(agent)
                        AgentChoiceRow(
                            agent = agent,
                            title = labels.first,
                            subtitle = labels.second,
                            recommendedLabel = recommendedLabel,
                            selected = agent == selected,
                            onClick = { onSelect(agent) },
                        )
                        if (index != AgentKind.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SpecRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    statusOk: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun localizeRuntimeMessage(message: String): String {
    val trimmed = message.trim().removePrefix("• ").removePrefix("- ").removePrefix("$ ").trim()
    return when {
        trimmed.startsWith("Downloading ") && trimmed.endsWith(" bundle") -> {
            val name = trimmed.removePrefix("Downloading ").removeSuffix(" bundle")
            stringResource(R.string.runtime_msg_downloading_bundle, name)
        }
        trimmed.startsWith("Loading ") && trimmed.endsWith(" bundle") -> {
            val name = trimmed.removePrefix("Loading ").removeSuffix(" bundle")
            stringResource(R.string.runtime_msg_loading_bundle, name)
        }
        trimmed.equals("Preparing the private development runtime", ignoreCase = true) ||
            trimmed.contains("Preparing the private development runtime", ignoreCase = true) -> {
            stringResource(R.string.runtime_msg_preparing_runtime)
        }
        trimmed.startsWith("Verifying and unpacking the ") -> {
            val name = trimmed.removePrefix("Verifying and unpacking the ").removeSuffix(" runtime")
            stringResource(R.string.runtime_msg_verifying_unpacking, name)
        }
        trimmed.endsWith(" tools installed") -> {
            val name = trimmed.removeSuffix(" tools installed")
            stringResource(R.string.runtime_msg_tools_installed, name)
        }
        trimmed.equals("Checking private runtime files", ignoreCase = true) -> {
            stringResource(R.string.runtime_msg_checking_files)
        }
        trimmed.equals("Preparing the Android runtime bridge", ignoreCase = true) -> {
            stringResource(R.string.runtime_msg_preparing_bridge)
        }
        trimmed.equals("Private runtime is ready", ignoreCase = true) -> {
            stringResource(R.string.runtime_msg_runtime_ready)
        }
        // Default RuntimeSetupSnapshot message, created before any localized progress arrives.
        trimmed.equals("Preparing your private coding workspace", ignoreCase = true) -> {
            stringResource(R.string.rt_setup_preparing_workspace)
        }
        trimmed.equals("Setup complete", ignoreCase = true) -> {
            stringResource(R.string.runtime_msg_setup_complete)
        }
        trimmed.contains("Resuming Mobile Harness setup", ignoreCase = true) -> {
            stringResource(R.string.runtime_msg_resuming_setup)
        }
        trimmed.startsWith("Downloading ") && !trimmed.startsWith("Downloading: ") -> {
            val rest = trimmed.removePrefix("Downloading ")
            stringResource(R.string.runtime_msg_downloading_generic, rest)
        }
        trimmed.startsWith("Installing ") -> {
            val rest = trimmed.removePrefix("Installing ")
            stringResource(R.string.runtime_msg_installing_generic, rest)
        }
        else -> message
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun RuntimeInstallationScreen(
    state: AppUiState,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text(stringResource(R.string.setup_mobile_harness), fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.theme_toggle),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            StepDots(0)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.bg_step_indicator, 1, 3),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PocketOrange,
                    letterSpacing = 1.1.sp,
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.setup_local_badge), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.setup_build_workspace),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(42.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                    localizeRuntimeMessage(state.startupMessage),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.setup_installation_progress), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("${(state.startupProgress * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { state.startupProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth().height(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.setup_estimated_time, setupTimeEstimate(state.selectedDevStacks)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        state.startupBytes?.let { (downloaded, total) ->
                            Text(
                                "${formatMegabytes(downloaded)} / ${formatMegabytes(total)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            SetupLogPanel(
                logs = state.startupLogs.ifEmpty { listOf("$ ${state.startupMessage}") },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.setup_background_note),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun StartupLoadingScreen(
    state: AppUiState,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
) {
    val view = LocalView.current
    // Runtime download + install can take 10+ minutes; keep the screen on while this
    // screen is visible. Released automatically when setup finishes or leaves.
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val messages = listOf(
        stringResource(R.string.startup_msg_setting_up),
        stringResource(R.string.startup_msg_preparing_tools),
        stringResource(R.string.startup_msg_almost_ready),
    )
    var messageIndex by remember(state.startupStage) { mutableIntStateOf(0) }
    LaunchedEffect(messages) {
        while (true) {
            delay(3_000)
            messageIndex = (messageIndex + 1) % messages.size
        }
    }
    val logoTransition = rememberInfiniteTransition(label = "startup logo")
    val logoPulse by logoTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "startup logo pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(
                Modifier.graphicsLayer {
                    scaleX = logoPulse
                    scaleY = logoPulse
                    alpha = 0.82f + ((logoPulse - 0.96f) / 0.08f) * 0.18f
                },
            )
            Spacer(Modifier.height(22.dp))
            AnimatedContent(
                targetState = messages[messageIndex],
                label = "startup message",
            ) { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(14.dp))
            AnimatedThinkingDots(dotColor = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun WorkspaceLaunchExperience(state: AppUiState) {
    val pulseTransition = rememberInfiniteTransition(label = "workspace launch")
    val glow by pulseTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = keyframes { durationMillis = 1_400 },
            repeatMode = RepeatMode.Reverse,
        ),
        label = "workspace glow",
    )
    val agentVersion = state.installedAgentVersions[state.agentKind]
    val agentReady = state.startupMessage.contains("ready", ignoreCase = true) || state.startupProgress >= 0.75f

    Text(
        stringResource(R.string.workspace_launch_badge),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.35.sp,
    )
    Spacer(Modifier.height(10.dp))
    Text(
        stringResource(R.string.workspace_launch_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(7.dp))
    Text(
        stringResource(R.string.workspace_launch_desc),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    )
    Spacer(Modifier.height(22.dp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        tonalElevation = 3.dp,
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(58.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = glow), RoundedCornerShape(18.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(27.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        state.agentKind.localizedTitle(),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        agentVersion?.let { stringResource(R.string.ws_launch_verified_cli, it) } ?: stringResource(R.string.ws_launch_connecting_agent),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.5.sp,
                    )
                }
                Surface(
                    color = PocketGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, PocketGreen.copy(alpha = 0.3f)),
                ) {
                    Text(
                        if (agentReady) stringResource(R.string.ws_launch_badge_ready) else stringResource(R.string.ws_launch_badge_starting),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = PocketGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            LaunchStatusRow(Icons.Default.Shield, stringResource(R.string.ws_launch_private_linux), stringResource(R.string.agent_status_verified), complete = true)
            Spacer(Modifier.height(13.dp))
            LaunchStatusRow(Icons.Default.Terminal, state.agentKind.localizedTitle(), if (agentReady) stringResource(R.string.runtime_setup_status_ready) else stringResource(R.string.ws_launch_connecting), complete = agentReady)
            Spacer(Modifier.height(13.dp))
            LaunchStatusRow(Icons.Default.Folder, stringResource(R.string.ws_launch_project_workspace), stringResource(R.string.ws_launch_restoring), complete = false)
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(17.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(11.dp))
        Text(
            state.startupMessage,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(R.string.workspace_launch_footer),
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        fontSize = 10.5.sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun LaunchStatusRow(icon: ImageVector, label: String, status: String, complete: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(28.dp)
                .background(
                    if (complete) PocketGreen.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(9.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (complete) Icons.Default.Check else icon,
                contentDescription = null,
                tint = if (complete) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(label, modifier = Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(
            status,
            color = if (complete) PocketGreen else MaterialTheme.colorScheme.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SetupLogPanel(logs: List<String>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var followLatest by rememberSaveable { mutableStateOf(true) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(logs.size, logs.lastOrNull()) {
        if (expanded && followLatest) {
            delay(20)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (!scrollState.isScrollInProgress && expanded) {
            followLatest = scrollState.maxValue - scrollState.value < 32
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (expanded) stringResource(R.string.setup_live_terminal) else localizeRuntimeMessage(logs.lastOrNull().orEmpty()),
                    modifier = Modifier.weight(1f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) stringResource(R.string.ws_setup_collapse_details) else stringResource(R.string.ws_setup_expand_details),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    logs.forEach { line ->
                        Text(
                            text = localizeRuntimeMessage(line),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "▌",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!followLatest) {
                    TextButton(
                        onClick = {
                            followLatest = true
                            scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) { Text(stringResource(R.string.ws_jump_to_latest)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartupErrorScreen(
    message: String?,
    isOffline: Boolean,
    logs: List<String>,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onToggleTheme: () -> Unit = {},
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(compact = true)
                        Spacer(Modifier.width(9.dp))
                        Text("Mobile Harness", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(R.string.theme_toggle),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Default.Warning, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(20.dp))
            Text(
                if (isOffline) stringResource(R.string.ws_error_offline) else stringResource(R.string.ws_error_start_failed),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                message ?: stringResource(R.string.ws_error_try_again_msg),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (logs.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(logs.joinToString("\n")))
                        Toast.makeText(context, context.getString(R.string.ws_setup_log_copied), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ws_copy_setup_logs))
                }
            }
            Spacer(Modifier.height(24.dp))
            if (isOffline) {
                Button(
                    onClick = {
                        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        } else {
                            Settings.ACTION_WIRELESS_SETTINGS
                        }
                        context.startActivity(Intent(action))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.ws_open_internet_settings))
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ws_try_again))
                }
            } else {
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ws_try_again)) }
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String = "%.1f MB".format(bytes / 1_048_576.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RootScreenHost(
    state: AppUiState,
    viewModel: MainViewModel,
    projectsListState: LazyListState,
    onOpenSkills: () -> Unit,
    onOpenMcpServers: () -> Unit,
) {
    var screen by rememberSaveable { mutableStateOf(RootScreen.PROJECTS) }
    LaunchedEffect(state.pendingShareNavigateToChatGpt) {
        if (state.pendingShareNavigateToChatGpt) {
            screen = RootScreen.CHATGPT
        }
    }
    LaunchedEffect(state.pendingStandaloneChatId) {
        if (!state.pendingStandaloneChatId.isNullOrBlank()) {
            screen = RootScreen.CHATGPT
        }
    }
    var showQuickTerminal by rememberSaveable { mutableStateOf(false) }

    if (state.showWhatsNew) {
        WhatsNewDialog(onDismiss = viewModel::dismissWhatsNew)
    }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val terminalLines by viewModel.terminalLines.collectAsStateWithLifecycle()
    val isTerminalRunning by viewModel.isTerminalRunning.collectAsStateWithLifecycle()
    val terminalLiveOutput by viewModel.terminalLiveOutput.collectAsStateWithLifecycle()
    val terminalCurrentCommand by viewModel.terminalCurrentCommand.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!keyboardVisible) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                RootScreen.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = screen == tab,
                        onClick = { screen = tab },
                        icon = {
                            BadgedBox(
                                badge = { if (tab == RootScreen.SETTINGS && !state.backupFeatureSeen) Badge() },
                            ) { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) }
                        },
                        label = { Text(stringResource(tab.labelRes), fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        ),
                    )
                }
            }
        },
        floatingActionButton = {
            if (screen == RootScreen.PROJECTS && !keyboardVisible && !showQuickTerminal) {
                ExtendedFloatingActionButton(
                    onClick = { showQuickTerminal = true },
                    icon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                    text = { Text(stringResource(R.string.projects_terminal), fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (screen) {
                RootScreen.PROJECTS -> ProjectsScreen(
                    state = state,
                    listState = projectsListState,
                    onOpen = viewModel::openProject,
                    onCreate = viewModel::createProject,
                    onCreateAndroid = viewModel::createAndroidProject,
                    onCreateQuickProject = viewModel::createQuickProject,
                    onImportZip = viewModel::importZipProject,
                    onCloneGit = { url, customName -> viewModel.clonePublicGitRepository(url, customName) },
                    onStartGitHubLogin = viewModel::startGitHubLogin,
                    onGenerateNewGitHubCode = viewModel::generateNewGitHubCode,
                    onRefreshGitHub = viewModel::refreshGitHubRepositories,
                    onDisconnectGitHub = viewModel::disconnectGitHub,
                    onCloneGitHub = viewModel::cloneGitHubRepository,
                    onRenameProject = viewModel::renameProject,
                    onDeleteProject = viewModel::deleteProject,
                    onSettings = { screen = RootScreen.SETTINGS },
                    onPing = viewModel::pingApi,
                    onToggleTheme = viewModel::toggleTheme,
                    onInstallUpdate = viewModel::installAppUpdate,
                )
                RootScreen.CHATGPT -> ChatGptScreen(
                    activeAgent = state.agentKind,
                    antigravityModel = state.antigravityModel,
                    antigravityModels = state.antigravityModels,
                    antigravityModelsLoading = state.antigravityModelsLoading,
                    antigravitySignedIn = state.antigravityAuth.status == AntigravityAuthStatus.SIGNED_IN,
                    onSelectAntigravityModel = viewModel::setAntigravityModel,
                    onRefreshAntigravityModels = { viewModel.refreshAntigravityModels(quiet = false) },
                    freeLlmModel = state.freeLlmModel.ifBlank { "auto" },
                    freeLlmModels = state.freeLlmModels,
                    freeLlmOtherModels = state.freeLlmOtherModels,
                    freeLlmModelsLoading = state.freeLlmModelsLoading,
                    onSelectFreeLlmModel = viewModel::setFreeLlmModel,
                    onRefreshFreeLlmModels = { viewModel.refreshFreeLlmModels(autoStart = true) },
                    installedAgents = state.installedAgentVersions.keys,
                    onSelectAgent = viewModel::selectAgent,
                    themeMode = state.themeMode,
                    getOpenAiApiKey = { viewModel.getSavedApiKey(ProviderKind.OPENAI) },
                    onSaveOpenAiApiKey = { key -> viewModel.addApiKey(ProviderKind.OPENAI, "OpenAI", key) },
                    onToggleTheme = viewModel::toggleTheme,
                    onSendWithAgent = { agent, prompt, chatGptModel, history, chatId, onUpdate ->
                        viewModel.startStandaloneAgentChat(agent, prompt, chatGptModel, history, chatId, onUpdate)
                    },
                    onStopAgent = viewModel::stopStandaloneAgentChat,
                    pendingIncomingPrompt = state.pendingChatGptSharePrompt,
                    pendingIncomingFilePath = state.pendingChatGptShareFilePath,
                    pendingIncomingFileMime = state.pendingChatGptShareFileMime,
                    onConsumeIncomingPrompt = viewModel::consumePendingChatGptShare,
                    pendingOpenChatId = state.pendingStandaloneChatId,
                    onConsumePendingOpenChatId = viewModel::consumePendingStandaloneChatId,
                )
                RootScreen.DRIVE -> GoogleDriveScreen(
                    projects = state.projects,
                    onImportZip = viewModel::importZipProject,
                )
                RootScreen.AGENT -> AgentScreen(
                    state = state,
                    onSaveProvider = { profile, key ->
                        viewModel.updateProvider(profile, key)
                    },
                    onDiscoverModels = viewModel::discoverModels,
                    onValidateProvider = viewModel::validateProvider,
                    onPing = viewModel::pingApi,
                    getSavedApiKey = viewModel::getSavedApiKey,
                    getSavedApiKeys = viewModel::getSavedApiKeys,
                    onAddApiKey = viewModel::addApiKey,
                    onActivateApiKey = viewModel::activateApiKey,
                    onRemoveApiKey = viewModel::removeApiKey,
                    onSelectAgent = viewModel::selectAgent,
                    onInstallAgent = viewModel::installAgent,
                    onCheckAgentUpdates = viewModel::checkAgentUpdates,
                    onUpdateAgent = viewModel::updateAgent,
                    onStartAntigravityLogin = viewModel::startAntigravityLogin,
                    onAddAntigravityAccount = viewModel::startAntigravityAddAccount,
                    onCancelAntigravityAddAccount = viewModel::cancelAntigravityAddAccount,
                    onSwitchAntigravityAccount = viewModel::switchAntigravityAccount,
                    onRemoveAntigravityAccount = viewModel::removeAntigravityAccount,
                    onSubmitAntigravityCode = viewModel::submitAntigravityCode,
                    onLogoutAntigravity = viewModel::logoutAntigravity,
                    onRefreshAntigravityModels = viewModel::refreshAntigravityModels,
                    onSetAntigravityModel = viewModel::setAntigravityModel,
                    onSetAntigravityEffort = viewModel::setAntigravityEffort,
                    onSetChatGptEffort = viewModel::setChatGptEffort,
                    onOpenMcpServers = onOpenMcpServers,
                )
                RootScreen.SETTINGS -> SettingsScreen(
                    state = state,
                    onOpenSkills = onOpenSkills,
                    onOpenMcpServers = onOpenMcpServers,
                    onStartGitHubLogin = viewModel::startGitHubLogin,
                    onDisconnectGitHub = viewModel::disconnectGitHub,
                    showBackupDot = !state.backupFeatureSeen,
                    onBackupOpened = viewModel::markBackupFeatureSeen,
                    onSaveProvider = { profile, key ->
                        viewModel.updateProvider(profile, key)
                    },
                    onDiscoverModels = viewModel::discoverModels,
                    onValidateProvider = viewModel::validateProvider,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetLanguage = viewModel::setLanguage,
                    onPing = viewModel::pingApi,
                    onClearTerminal = viewModel::clearTerminal,
                    getSavedApiKey = viewModel::getSavedApiKey,
                    getSavedApiKeys = viewModel::getSavedApiKeys,
                    onAddApiKey = viewModel::addApiKey,
                    onActivateApiKey = viewModel::activateApiKey,
                    onRemoveApiKey = viewModel::removeApiKey,
                    onInstallDevStack = viewModel::installDevStack,
                    onRemoveDevStack = viewModel::removeDevStack,
                    onInstallAgent = viewModel::installAgent,
                    onCheckAgentUpdates = viewModel::checkAgentUpdates,
                    onUpdateAgent = viewModel::updateAgent,
                    onStartAntigravityLogin = viewModel::startAntigravityLogin,
                    onSubmitAntigravityCode = viewModel::submitAntigravityCode,
                    onLogoutAntigravity = viewModel::logoutAntigravity,
                    onRefreshAntigravityModels = viewModel::refreshAntigravityModels,
                    onSetAntigravityModel = viewModel::setAntigravityModel,
                    onSetAntigravityEffort = viewModel::setAntigravityEffort,
                    initialDebugUpdateManifestUrl = viewModel.debugUpdateManifestUrl(),
                    onSetDebugUpdateManifestUrl = viewModel::setDebugUpdateManifestUrl,
                    onClearDebugUpdateManifestUrl = viewModel::clearDebugUpdateManifestUrl,
                    onCheckForAppUpdate = { viewModel.checkForAppUpdate(force = true) },
                    onRefreshDiagnostics = viewModel::refreshDeveloperDiagnostics,
                    onStopInactiveProcesses = viewModel::stopInactiveDeveloperProcesses,
                    onClearRuntimeCache = viewModel::clearDeveloperRuntimeCache,
                )
            }
        }
    }
    if (showQuickTerminal) {
        QuickTerminalSheet(
            onDismiss = { showQuickTerminal = false },
        ) {
            TerminalScreen(
                lines = terminalLines,
                isRunning = isTerminalRunning,
                onRun = viewModel::runTerminalCommand,
                onInput = viewModel::sendTerminalInput,
                onInterrupt = viewModel::interruptTerminalCommand,
                onClear = viewModel::clearTerminal,
                onToggleTheme = viewModel::toggleTheme,
                themeMode = state.themeMode,
                liveOutput = terminalLiveOutput,
                currentCommand = terminalCurrentCommand,
                showThemeAction = false,
                showQuickCommands = true,
                compactHeader = true,
            )
        }
    }
    // Show live download/install dialog on non-Projects tabs too (e.g. when tapping the Update notification from ChatGPT/Drive/Agent/Settings).
    val globalUpdate = state.appUpdate
    if (screen != RootScreen.PROJECTS && globalUpdate != null) {
        val status = state.appUpdateStatus
        val showOverlay = status == AppUpdateStatus.DOWNLOADING ||
            status == AppUpdateStatus.INSTALLING ||
            status == AppUpdateStatus.PERMISSION_REQUIRED ||
            status == AppUpdateStatus.ERROR
        if (showOverlay) {
            val ctx = LocalContext.current
            val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ctx.packageManager.canRequestPackageInstalls()
            val unknownSourcesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                viewModel.installAppUpdate()
            }
            val total = state.appUpdateTotalBytes
            val downloaded = state.appUpdateDownloadedBytes
            val progress = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
            val downloading = status == AppUpdateStatus.DOWNLOADING
            val installing = status == AppUpdateStatus.INSTALLING
            AlertDialog(
                onDismissRequest = { if (!installing) viewModel.dismissAppUpdateError() },
                icon = { Icon(Icons.Default.Download, null, tint = PocketOrange, modifier = Modifier.size(32.dp)) },
                title = { Text(stringResource(R.string.ws_update_to, globalUpdate.versionName), fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!canInstall) {
                            Text(stringResource(R.string.ws_update_allow_unknown_apps), fontSize = 13.sp)
                        }
                        if (downloading) {
                            if (total > 0L) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                if (total > 0L) {
                                    stringResource(R.string.ws_update_downloading_progress, formatMegabytes(downloaded), formatMegabytes(total), (progress * 100).toInt())
                                } else {
                                    stringResource(R.string.ws_update_downloading, formatMegabytes(downloaded))
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (installing) {
                            Text(stringResource(R.string.ws_update_verified_installing), color = PocketGreen, fontSize = 13.sp)
                        }
                        state.appUpdateError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !downloading && !installing,
                        onClick = {
                            if (!canInstall && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                unknownSourcesLauncher.launch(
                                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")),
                                )
                            } else {
                                viewModel.installAppUpdate()
                            }
                        },
                    ) {
                        Text(
                            when {
                                !canInstall -> stringResource(R.string.ws_grant_permission)
                                downloading -> stringResource(R.string.ws_downloading_ellipsis)
                                installing -> stringResource(R.string.tools_installing)
                                else -> stringResource(R.string.ws_download_and_install)
                            },
                        )
                    }
                },
                dismissButton = {
                    if (!installing) {
                        TextButton(onClick = { viewModel.dismissAppUpdateError() }) {
                            Text(stringResource(R.string.ws_later))
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun QuickTerminalSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    var sheetFraction by rememberSaveable { mutableFloatStateOf(0.60f) }
    BackHandler(onBack = onDismiss)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
        LaunchedEffect(keyboardVisible) {
            if (keyboardVisible) sheetFraction = 0.85f
        }
        val dragState = rememberDraggableState { dragAmount ->
            sheetFraction = (sheetFraction - dragAmount / maxHeightPx)
                .coerceIn(0.40f, 0.85f)
        }
        Box(Modifier.fillMaxSize()) {
            // Dimmed backdrop — tap to dismiss.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onDismiss,
                    ),
            )
            // This container consumes the keyboard inset outside the sheet rather
            // than turning it into empty padding inside the terminal.
            Box(Modifier.fillMaxSize().imePadding()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(sheetFraction)
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            startDragImmediately = false,
                        ),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    // Plain theme surface without tonal elevation: the app theme doesn't define
                    // surfaceContainer* (falls back to M3 lavender) and tonal elevation tints
                    // every nested Surface orange.
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 28.dp,
                ) {
                    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f), CircleShape),
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderSetupScreen(
    initial: ProviderProfile,
    onboarding: Boolean,
    agentKind: AgentKind = AgentKind.CLAUDE_CODE,
    initialStep: Int = if (onboarding) 0 else 1,
    onBack: (() -> Unit)? = null,
    currentLanguageCode: String = "system",
    onSetLanguage: ((String) -> Unit)? = null,
    onSave: (ProviderProfile, String) -> Unit,
    // Onboarding only: finish first run without a provider; it can be configured later in Settings.
    onSkip: (() -> Unit)? = null,
    onDiscover: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidate: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onSelectAgent: (AgentKind) -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    themeMode: AppThemeMode = AppThemeMode.DARK,
) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(initialStep) }
    var selected by rememberSaveable { mutableStateOf(initial.kind) }
    var baseUrl by rememberSaveable { mutableStateOf(initial.baseUrl.ifBlank { initial.kind.defaultBaseUrl }) }
    var model by rememberSaveable { mutableStateOf(initial.model.ifBlank { initial.kind.defaultModel }) }
    var dshApi by rememberSaveable { mutableStateOf(initial.dshApi.ifBlank { "anthropic-messages" }) }
    var customHeaders by remember(agentKind, initial.customHeaders) { mutableStateOf(initial.customHeaders) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var showAgentPicker by rememberSaveable { mutableStateOf(false) }

    if (showAgentPicker) {
        AgentSwitchSheet(
            selected = agentKind,
            onSelect = { agent ->
                showAgentPicker = false
                onSelectAgent(agent)
            },
            onDismiss = { showAgentPicker = false },
        )
    }

    val handleBack: (() -> Unit)? = when {
        step > 1 -> { { step = 1 } }
        onBack != null -> onBack
        else -> null
    }

    if (handleBack != null) {
        BackHandler(onBack = handleBack)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (onboarding) R.string.setup_mobile_harness else R.string.provider_setup_settings_title)) },
                navigationIcon = {
                    if (handleBack != null) {
                        IconButton(onClick = handleBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    if (onSetLanguage != null) {
                        LanguagePickerAction(
                            currentLanguageCode = currentLanguageCode,
                            onSelectLanguage = onSetLanguage,
                        )
                    }
                    if (onToggleTheme != null) {
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                if (themeMode == AppThemeMode.DARK) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = stringResource(R.string.theme_toggle),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
        ) {
            if (onboarding) StepDots(step)
            Spacer(Modifier.height(16.dp))
            when (step) {
                0 -> DeviceCheckStep(context, onContinue = { step = 1 })
                1 -> ProviderChoiceStep(
                    selected = selected,
                    agentKind = agentKind,
                    onSelected = {
                        if (selected != it) {
                            selected = it
                            baseUrl = it.defaultBaseUrl
                            model = it.defaultModel
                            customHeaders = ""
                            apiKey = ""
                        }
                    },
                    onContinue = { step = 2 },
                    onChangeAgent = { showAgentPicker = true },
                    onSkip = onSkip,
                )
                else -> ProviderCredentialsStep(
                    provider = selected,
                    agentKind = agentKind,
                    baseUrl = baseUrl,
                    model = model,
                    dshApi = dshApi,
                    apiKey = apiKey,
                    customHeaders = customHeaders,
                    onCustomHeaders = { customHeaders = it },
                    onBaseUrl = {
                        baseUrl = it
                        customHeaders = ""
                        if (agentKind == AgentKind.DEEPSEEK_HARNESS && selected == ProviderKind.CUSTOM) {
                            dshApi = inferredDshApiForUrl(it)
                        }
                    },
                    onModel = { model = it },
                    onDshApi = { dshApi = it },
                    onApiKey = { apiKey = it },
                    hasStoredSecret = initial.kind == selected && initial.hasSecret,
                    onDiscover = {
                        val url = if (selected.fixedBaseUrl) selected.defaultBaseUrl else baseUrl.trim()
                        onDiscover(ProviderProfile(selected, url, model.trim(), dshApi = dshApi, customHeaders = customHeaders), apiKey)
                    },
                    onValidate = { models ->
                        val url = if (selected.fixedBaseUrl) selected.defaultBaseUrl else baseUrl.trim()
                        onValidate(ProviderProfile(selected, url, model.trim(), dshApi = dshApi, customHeaders = customHeaders), apiKey, models)
                    },
                    onSave = {
                        val url = if (selected.fixedBaseUrl) selected.defaultBaseUrl else baseUrl.trim()
                        onSave(ProviderProfile(selected, url, model.trim(), dshApi = dshApi, customHeaders = customHeaders), apiKey)
                    },
                    onChangeAgent = { showAgentPicker = true },
                    onSkip = onSkip,
                )
            }
        }
    }
}

@Composable
private fun DshApiProtocolPicker(selected: String, onSelected: (String) -> Unit) {
    val options = listOf("anthropic-messages", "openai-completions", "openai-responses")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.provider_gateway_protocol),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        options.forEach { option ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onSelected(option) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .border(
                            width = if (selected == option) 2.dp else 1.dp,
                            color = if (selected == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected == option) Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                }
                Spacer(Modifier.width(10.dp))
                Text(option, fontSize = 13.sp)
            }
        }
        Text(
            stringResource(R.string.provider_gateway_protocol_help),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            Box(
                Modifier.height(5.dp).weight(1f)
                    .background(if (index <= step) PocketOrange else MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )
        }
    }
}

@Composable
private fun DeviceCheckStep(context: Context, onContinue: () -> Unit) {
    val activityManager = context.getSystemService(ActivityManager::class.java)
    val memoryInfo = remember { ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo) }
    val totalRamGb = memoryInfo.totalMem.toDouble() / 1_073_741_824.0
    val totalRamLabel = String.format(java.util.Locale.US, "%.1f", totalRamGb)
    val arm64 = supportsArm64Runtime(Build.SUPPORTED_ABIS, System.getProperty("os.arch"))
    val compatible = arm64
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        BrandMark()
        Text(stringResource(R.string.provider_device_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.provider_device_desc), color = MaterialTheme.colorScheme.onSurfaceVariant)
        CheckRow(Icons.Default.Memory, stringResource(R.string.provider_memory), stringResource(R.string.provider_memory_mode, totalRamLabel, stringResource(if (totalRamGb >= 7.5) R.string.provider_full_mode else R.string.provider_lite_mode)), true)
        CheckRow(Icons.Default.Code, stringResource(R.string.runtime_setup_processor), Build.SUPPORTED_ABIS.firstOrNull() ?: stringResource(R.string.provider_unknown), arm64)
        CheckRow(Icons.Default.Storage, "Android", stringResource(R.string.provider_android_version, Build.VERSION.RELEASE), true)
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp)) {
            Text(
                stringResource(R.string.provider_security_warning),
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onContinue, enabled = compatible, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(if (compatible) R.string.provider_continue else R.string.runtime_setup_device_not_supported))
        }
    }
}

@Composable
private fun CheckRow(icon: ImageVector, title: String, value: String, passed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Icon(icon, null, Modifier.padding(11.dp).size(22.dp), tint = if (passed) PocketGreen else MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        Icon(if (passed) Icons.Default.Check else Icons.Default.Warning, null, tint = if (passed) PocketGreen else MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ProviderChoiceStep(
    selected: ProviderKind,
    agentKind: AgentKind,
    onSelected: (ProviderKind) -> Unit,
    onContinue: () -> Unit,
    onChangeAgent: () -> Unit,
    onSkip: (() -> Unit)? = null,
) {
    val visibleProviders = remember(agentKind) { providersForAgent(agentKind) }
    Column(Modifier.fillMaxHeight()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.provider_step_of, 2, 3),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PocketOrange,
                letterSpacing = 1.1.sp,
            )
            Spacer(Modifier.weight(1f))
            Surface(
                color = PocketGreen.copy(alpha = 0.10f),
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Shield, null, tint = PocketGreen, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.provider_secure_setup), color = PocketGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.provider_connect_ai), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.provider_connect_ai_desc),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(visibleProviders) { index, provider ->
                    ProviderChoiceRow(
                        provider = provider,
                        selected = selected == provider,
                        onClick = { onSelected(provider) },
                    )
                    if (index != visibleProviders.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 12.dp, start = 2.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Key, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                stringResource(R.string.provider_keys_secure),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(stringResource(R.string.provider_continue), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
        }
        OnboardingSecondaryActions(
            onChangeAgent = onChangeAgent,
            onSkip = onSkip,
            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
        )
    }
}

/** "Use another coding agent" plus, during first run, a quieter skip link directly beneath it. */
@Composable
private fun OnboardingSecondaryActions(
    onChangeAgent: () -> Unit,
    onSkip: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = onChangeAgent, modifier = Modifier.heightIn(min = 36.dp)) {
            Text(stringResource(R.string.provider_use_another_agent), fontSize = 12.sp)
        }
        if (onSkip != null) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.heightIn(min = 36.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            ) {
                Text(stringResource(R.string.provider_skip_setup_later), fontSize = 12.sp)
            }
        }
    }
}

@StringRes
private fun providerTitleResource(provider: ProviderKind): Int = when (provider) {
    ProviderKind.CLAUDE -> R.string.provider_title_claude
    ProviderKind.ANTHROPIC -> R.string.provider_title_anthropic
    ProviderKind.LLM_ROUTER -> R.string.provider_title_openrouter
    ProviderKind.DEEPSEEK -> R.string.provider_title_deepseek
    ProviderKind.KIMI -> R.string.provider_title_kimi
    ProviderKind.OPENCODE_ZEN -> R.string.provider_title_opencode
    ProviderKind.OPENCODE_GO -> R.string.provider_title_opencode_go
    ProviderKind.NVIDIA_NIM -> R.string.provider_title_nvidia
    ProviderKind.OPENAI -> R.string.agent_title_chatgpt
    ProviderKind.FREE_LLM -> R.string.agent_title_freellm
    ProviderKind.CUSTOM -> R.string.provider_title_custom
}

@StringRes
private fun providerSubtitleResource(provider: ProviderKind): Int = when (provider) {
    ProviderKind.CLAUDE -> R.string.provider_subtitle_claude
    ProviderKind.ANTHROPIC -> R.string.provider_subtitle_anthropic
    ProviderKind.LLM_ROUTER -> R.string.provider_subtitle_openrouter
    ProviderKind.DEEPSEEK -> R.string.provider_subtitle_deepseek
    ProviderKind.KIMI, ProviderKind.CUSTOM -> R.string.provider_subtitle_anthropic_compatible
    ProviderKind.OPENCODE_ZEN -> R.string.provider_subtitle_opencode
    ProviderKind.OPENCODE_GO -> R.string.provider_subtitle_opencode_go
    ProviderKind.NVIDIA_NIM -> R.string.provider_subtitle_nvidia
    ProviderKind.OPENAI -> R.string.agent_subtitle_chatgpt
    ProviderKind.FREE_LLM -> R.string.agent_subtitle_freellm
}

@Composable
private fun ProviderChoiceRow(
    provider: ProviderKind,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (provider) {
        ProviderKind.CLAUDE -> Color(0xFFD97757)
        ProviderKind.ANTHROPIC -> Color(0xFFE7A26D)
        ProviderKind.LLM_ROUTER -> Color(0xFF5B8DEF)
        ProviderKind.DEEPSEEK -> Color(0xFF4D6BFE)
        ProviderKind.KIMI -> Color(0xFF8B7CF6)
        ProviderKind.OPENCODE_ZEN -> Color(0xFF22C55E)
        ProviderKind.OPENCODE_GO -> Color(0xFF0EA5E9)
        ProviderKind.NVIDIA_NIM -> Color(0xFF76B900)
        ProviderKind.OPENAI -> Color(0xFF10A37F)
        ProviderKind.FREE_LLM -> Color(0xFF8B5CF6)
        ProviderKind.CUSTOM -> PocketOrange
    }
    val mark = when (provider) {
        ProviderKind.CLAUDE -> "C"
        ProviderKind.ANTHROPIC -> "A"
        ProviderKind.LLM_ROUTER -> "OR"
        ProviderKind.DEEPSEEK -> "DS"
        ProviderKind.KIMI -> "K"
        ProviderKind.OPENCODE_ZEN -> "Z"
        ProviderKind.OPENCODE_GO -> "GO"
        ProviderKind.NVIDIA_NIM -> "NV"
        ProviderKind.OPENAI -> "GP"
        ProviderKind.FREE_LLM -> "FL"
        ProviderKind.CUSTOM -> "<>"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(accent.copy(alpha = 0.15f), RoundedCornerShape(9.dp))
                .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(mark, color = accent, fontSize = if (mark.length > 1) 9.sp else 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(providerTitleResource(provider)),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (provider.experimental) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(5.dp),
                    ) {
                        Text(
                            stringResource(R.string.provider_beta),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                stringResource(providerSubtitleResource(provider)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(19.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderCredentialsStep(
    provider: ProviderKind,
    agentKind: AgentKind = AgentKind.CLAUDE_CODE,
    baseUrl: String,
    model: String,
    dshApi: String = "anthropic-messages",
    apiKey: String,
    customHeaders: String,
    onCustomHeaders: (String) -> Unit,
    onBaseUrl: (String) -> Unit,
    onModel: (String) -> Unit,
    onDshApi: (String) -> Unit = {},
    onApiKey: (String) -> Unit,
    hasStoredSecret: Boolean,
    onDiscover: suspend () -> ModelDiscoveryResult,
    onValidate: suspend (List<DiscoveredModel>) -> ConnectionValidation,
    onSave: () -> Unit,
    onChangeAgent: () -> Unit,
    onSkip: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var models by remember(baseUrl) { mutableStateOf(emptyList<DiscoveredModel>()) }
    var isDiscovering by remember { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusDetails by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }
    var showModels by rememberSaveable { mutableStateOf(false) }
    var modelSearch by rememberSaveable { mutableStateOf("") }
    val modelSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Custom API servers that are self-hosted (llama.cpp, LM Studio…) often need no key.
    val hasKey = apiKey.isNotBlank() || hasStoredSecret || provider == ProviderKind.CUSTOM
    val filteredModels = remember(models, modelSearch) {
        val query = modelSearch.trim()
        if (query.isEmpty()) models else models.filter {
            it.id.contains(query, ignoreCase = true) || it.displayName.contains(query, ignoreCase = true)
        }
    }

    if (provider == ProviderKind.CLAUDE) {
        ClaudeSubscriptionCredentialsStep(
            token = apiKey,
            hasStoredToken = hasStoredSecret,
            onToken = onApiKey,
            onSave = onSave,
            onChangeAgent = onChangeAgent,
            onSkip = onSkip,
        )
        return
    }

    fun discoverModels(openWhenReady: Boolean = true) {
        scope.launch {
            isDiscovering = true
            status = null
            statusDetails = null
            when (val result = onDiscover()) {
                is ModelDiscoveryResult.Success -> {
                    models = result.models
                    statusOk = true
                    status = context.getString(R.string.provider_models_found, result.models.size)
                    if (model.isBlank() && result.models.isNotEmpty()) onModel(result.models.first().id)
                    if (openWhenReady && result.models.isNotEmpty()) showModels = true
                }
                is ModelDiscoveryResult.Failure -> {
                    statusOk = false
                    status = result.message
                    statusDetails = result.providerMessage
                }
            }
            isDiscovering = false
        }
    }

    if (showModels) {
        ModalBottomSheet(
            onDismissRequest = { showModels = false },
            sheetState = modelSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f).padding(horizontal = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.provider_available_models), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.provider_models_count, filteredModels.size, models.size),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                    }
                    IconButton(
                        onClick = { discoverModels(openWhenReady = false) },
                        enabled = !isDiscovering,
                    ) {
                        if (isDiscovering) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, stringResource(R.string.provider_refresh_models))
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = modelSearch,
                    onValueChange = { modelSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text(stringResource(R.string.provider_search_models)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                if (filteredModels.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.provider_no_matching_models), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filteredModels, key = { it.id }) { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onModel(option.id)
                                        status = null
                                        modelSearch = ""
                                        showModels = false
                                    }
                                    .padding(vertical = 14.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(option.displayName, modifier = Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (option.isFree) Text(stringResource(R.string.provider_free), color = Color(0xFF58C99C), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (option.displayName != option.id) {
                                        Text(option.id, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Box(
                                    Modifier.size(20.dp).border(
                                        if (model == option.id) 2.dp else 1.dp,
                                        if (model == option.id) PocketOrange else MaterialTheme.colorScheme.outline,
                                        CircleShape,
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (model == option.id) Box(Modifier.size(9.dp).background(PocketOrange, CircleShape))
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.provider_step_of, 3, 3), color = PocketOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.provider_encrypted_locally), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(providerTitleResource(provider)), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(
                when {
                    agentKind == AgentKind.DEEPSEEK_HARNESS -> stringResource(R.string.provider_endpoint_deepseek)
                    provider.protocol.name.startsWith("OPENAI") -> stringResource(R.string.provider_endpoint_translate)
                    else -> stringResource(R.string.provider_endpoint_claude)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        baseUrl,
                        { onBaseUrl(it); status = null; statusDetails = null; models = emptyList() },
                        label = { Text(stringResource(R.string.provider_base_url)) },
                        supportingText = {
                            if (provider.fixedBaseUrl) Text(stringResource(R.string.provider_fixed_by, stringResource(providerTitleResource(provider))))
                        },
                        readOnly = provider.fixedBaseUrl,
                        enabled = !provider.fixedBaseUrl,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (agentKind == AgentKind.CLAUDE_CODE && provider == ProviderKind.CUSTOM) {
                        CustomProviderHeadersField(customHeaders) {
                            onCustomHeaders(it)
                            status = null
                            statusDetails = null
                            models = emptyList()
                        }
                    }
                    if (agentKind == AgentKind.DEEPSEEK_HARNESS && provider in DSH_PROTOCOL_PROVIDERS && !provider.fixedProtocol) {
                        DshApiProtocolPicker(selected = dshApi, onSelected = { onDshApi(it); status = null })
                    }
                    OutlinedTextField(
                        apiKey,
                        { onApiKey(it); status = null; statusDetails = null },
                        label = { Text(stringResource(R.string.provider_api_key)) },
                        placeholder = { Text(stringResource(if (hasStoredSecret) R.string.provider_saved_key_placeholder else R.string.provider_enter_key)) },
                        supportingText = {
                            if (hasStoredSecret && apiKey.isBlank()) Text(stringResource(R.string.provider_saved_key_ready))
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        model,
                        { onModel(it); status = null; statusDetails = null },
                        label = { Text(stringResource(R.string.provider_model_name)) },
                        supportingText = { Text(stringResource(R.string.provider_model_help)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    if (models.isEmpty()) discoverModels() else showModels = true
                },
                enabled = baseUrl.isNotBlank() && hasKey && !isDiscovering && !isValidating,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (isDiscovering) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Icon(if (models.isEmpty()) Icons.Default.Search else Icons.Default.KeyboardArrowDown, null, Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (models.isEmpty()) stringResource(R.string.provider_find_models) else stringResource(R.string.provider_available_models_count, models.size))
            }
        }
        if (status != null) {
            item {
                Text(
                    status.orEmpty(),
                    color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                )
                statusDetails?.takeIf(String::isNotBlank)?.let { details ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        details,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }
            }
        }
        item {
            Button(
                    onClick = {
                        scope.launch {
                            isValidating = true
                            status = context.getString(R.string.provider_checking_settings)
                            statusDetails = null
                            statusOk = true
                            when (val result = onValidate(models)) {
                                is ConnectionValidation.Success -> {
                                    status = result.message
                                    statusOk = true
                                    onSave()
                                }
                                is ConnectionValidation.Failure -> {
                                    status = result.message
                                    statusDetails = result.providerMessage
                                    statusOk = false
                                }
                            }
                            isValidating = false
                        }
                    },
                    enabled = baseUrl.isNotBlank() && model.isNotBlank() && hasKey && !isDiscovering && !isValidating,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    if (isValidating) {
                        CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(stringResource(if (isValidating) R.string.provider_checking else R.string.provider_continue))
            }
        }
        item {
            OnboardingSecondaryActions(onChangeAgent = onChangeAgent, onSkip = onSkip)
        }
    }
}

@Composable
private fun ClaudeSubscriptionCredentialsStep(
    token: String,
    hasStoredToken: Boolean,
    onToken: (String) -> Unit,
    onSave: () -> Unit,
    onChangeAgent: () -> Unit,
    onSkip: (() -> Unit)? = null,
) {
    var tokenVisible by rememberSaveable { mutableStateOf(false) }
    val hasToken = token.isNotBlank() || hasStoredToken

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.provider_step_of, 3, 3), color = PocketOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.provider_encrypted_locally), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.provider_title_claude), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.provider_claude_connect_desc),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.provider_claude_step_one), fontSize = 13.sp)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            "claude setup-token",
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            fontFamily = FontFamily.Monospace,
                            color = PocketOrange,
                        )
                    }
                    Text(stringResource(R.string.provider_claude_step_two), fontSize = 13.sp)
                    OutlinedTextField(
                        value = token,
                        onValueChange = onToken,
                        label = { Text(stringResource(R.string.provider_claude_token)) },
                        placeholder = { Text(stringResource(if (hasStoredToken) R.string.provider_saved_key_placeholder else R.string.provider_paste_token)) },
                        supportingText = if (hasStoredToken && token.isBlank()) ({ Text(stringResource(R.string.provider_saved_token_ready)) }) else null,
                        singleLine = true,
                        visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { tokenVisible = !tokenVisible }) {
                                Icon(if (tokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, stringResource(R.string.provider_toggle_token_visibility))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            Button(
                onClick = onSave,
                enabled = hasToken,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text(stringResource(R.string.provider_save_continue))
            }
        }
        item {
            OnboardingSecondaryActions(onChangeAgent = onChangeAgent, onSkip = onSkip)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectsScreen(
    state: AppUiState,
    listState: LazyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
    onOpen: (Project) -> Unit,
    onCreate: (String) -> Unit,
    onCreateAndroid: (String, AndroidTemplate) -> Unit,
    onCreateQuickProject: () -> Unit,
    onImportZip: (Uri) -> Unit,
    onCloneGit: (String, String?) -> Unit,
    onStartGitHubLogin: () -> Unit,
    onGenerateNewGitHubCode: () -> Unit,
    onRefreshGitHub: () -> Unit,
    onDisconnectGitHub: () -> Unit,
    onCloneGitHub: (GitHubRepository) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSettings: () -> Unit,
    onPing: () -> Unit,
    onToggleTheme: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showGitDialog by rememberSaveable { mutableStateOf(false) }
    var showGitHubDialog by rememberSaveable { mutableStateOf(false) }
    var importExpanded by rememberSaveable { mutableStateOf(false) }
    var gitUrl by rememberSaveable { mutableStateOf("") }
    var repositorySearch by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var androidTemplate by rememberSaveable { mutableStateOf<AndroidTemplate?>(null) }
    val projects = state.projects
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onInstallUpdate()
    }
    val importZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImportZip(uri)
    }
    LaunchedEffect(state.appUpdate?.versionCode, state.appUpdateStatus) {
        if (state.appUpdate != null && (
                state.appUpdateStatus == AppUpdateStatus.DOWNLOADING ||
                    state.appUpdateStatus == AppUpdateStatus.INSTALLING ||
                    state.appUpdateStatus == AppUpdateStatus.PERMISSION_REQUIRED
                )
        ) {
            showUpdateDialog = true
        }
    }
    LaunchedEffect(state.appUpdate?.versionCode) {
        if (state.appUpdate != null) showUpdateDialog = true
    }
    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.padding(top = 8.dp),
                title = { Row(verticalAlignment = Alignment.CenterVertically) { BrandMark(compact = true); Spacer(Modifier.width(9.dp)); Text("Mobile Harness", fontWeight = FontWeight.Bold) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.projects_hero_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.projects_hero_desc), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onCreateQuickProject,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.projects_quick_project),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    OutlinedButton(
                        onClick = { showCreate = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.projects_new_project),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                val isImportExpanded = importExpanded || state.projectImporting || state.gitCloneRunning
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { importExpanded = !importExpanded }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.projects_bring_existing), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    stringResource(if (isImportExpanded) R.string.projects_import_expanded else R.string.projects_import_sources),
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (isImportExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isImportExpanded) stringResource(R.string.ws_collapse) else stringResource(R.string.ws_expand),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        AnimatedVisibility(visible = isImportExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    ImportSourceButton(
                                        icon = Icons.Default.Download,
                                        title = stringResource(if (state.projectImporting) R.string.projects_importing else R.string.projects_zip_file),
                                        enabled = !state.projectImporting && !state.gitCloneRunning,
                                        modifier = Modifier.weight(1f),
                                        onClick = { importZipLauncher.launch("*/*") },
                                        loading = state.projectImporting,
                                    )
                                    ImportSourceButton(
                                        icon = Icons.Default.Code,
                                        title = stringResource(if (state.gitCloneRunning) R.string.projects_cloning else R.string.projects_git_url),
                                        enabled = !state.projectImporting && !state.gitCloneRunning,
                                        modifier = Modifier.weight(1f),
                                        onClick = { showGitDialog = true },
                                        loading = state.gitCloneRunning,
                                    )
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = !state.gitCloneRunning) {
                                        showGitHubDialog = true
                                        if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED && state.githubRepositories.isEmpty()) onRefreshGitHub()
                                    },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(13.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Code, null, tint = PocketOrange, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                state.githubLogin?.let { stringResource(R.string.projects_github_account, it) } ?: stringResource(R.string.projects_connect_github),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                stringResource(if (state.githubLogin != null) R.string.projects_browse_repositories else R.string.projects_sign_in_repositories),
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                (state.projectImportMessage ?: state.gitCloneMessage)?.let { message ->
                                    Text(message, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
            state.appUpdate?.let { update ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { showUpdateDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        color = PocketOrange.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.45f)),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = PocketOrange.copy(alpha = 0.18f), modifier = Modifier.size(46.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Download, null, tint = PocketOrange) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Mobile Harness ${update.versionName}", fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.ws_update_ready), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(stringResource(R.string.ws_update), color = PocketOrange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
            item { Text(stringResource(R.string.projects_your_projects), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            if (projects.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PocketOrange.copy(alpha = 0.15f),
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = PocketOrange,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.projects_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                stringResource(R.string.projects_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        taskRunning = project.id in state.runningProjectIds ||
                            (state.isRunning && (state.runningProjectId ?: state.activeProject?.id) == project.id),
                        terminalRunning = state.projectTerminalRunning && state.activeProject?.id == project.id,
                        buildRunning = state.androidBuildRunning && state.activeProject?.id == project.id,
                        onOpen = { onOpen(project) },
                        onRename = { onRenameProject(project.id, it) },
                        onDelete = { onDeleteProject(project.id) },
                    )
                }
            }
        }
    }
    if (showCreate) AlertDialog(
        onDismissRequest = { showCreate = false },
        title = { Text(stringResource(R.string.an_create_project)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.ws_project_name)) }, singleLine = true)
                Text(stringResource(R.string.project_type), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = { androidTemplate = null },
                        label = { Text(stringResource(R.string.project_type_general)) },
                        leadingIcon = { if (androidTemplate == null) Icon(Icons.Default.Check, null, Modifier.size(16.dp)) },
                    )
                    AssistChip(
                        onClick = { androidTemplate = AndroidTemplate.COMPOSE },
                        label = { Text(stringResource(R.string.project_type_compose)) },
                        leadingIcon = { if (androidTemplate == AndroidTemplate.COMPOSE) Icon(Icons.Default.Check, null, Modifier.size(16.dp)) },
                    )
                    AssistChip(
                        onClick = { androidTemplate = AndroidTemplate.XML },
                        label = { Text(stringResource(R.string.project_type_xml)) },
                        leadingIcon = { if (androidTemplate == AndroidTemplate.XML) Icon(Icons.Default.Check, null, Modifier.size(16.dp)) },
                    )
                }
                Text(
                    stringResource(
                        when (androidTemplate) {
                            AndroidTemplate.COMPOSE -> R.string.project_type_compose_desc
                            AndroidTemplate.XML -> R.string.project_type_xml_desc
                            null -> R.string.project_type_general_desc
                        },
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (androidTemplate != null) {
                    Text(
                        stringResource(R.string.an_template_info, 28, 36),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (name.isNotBlank()) {
                    Text(
                        stringResource(R.string.ws_terminal_folder, "/workspace/${projectSlug(name)}"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    androidTemplate?.let { onCreateAndroid(name, it) } ?: onCreate(name)
                    showCreate = false
                    name = ""
                    androidTemplate = null
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.ws_create)) }
        },
        dismissButton = { TextButton(onClick = { showCreate = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
    if (showGitDialog) {
        var gitProjectName by remember(showGitDialog) { mutableStateOf("") }
        var userEditedGitName by remember(showGitDialog) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!state.gitCloneRunning) showGitDialog = false },
            icon = { Icon(Icons.Default.Code, null, tint = PocketOrange) },
            title = { Text(stringResource(R.string.ws_clone_git_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.ws_clone_git_desc), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.5.sp)
                    OutlinedTextField(
                        value = gitUrl,
                        onValueChange = { updated ->
                            gitUrl = updated
                            if (!userEditedGitName) {
                                val guessed = updated.trim().trimEnd('/').substringAfterLast('/').removeSuffix(".git").trim()
                                gitProjectName = if (guessed.isNotBlank() && !guessed.contains("://") && !guessed.contains(' ')) guessed else ""
                            }
                        },
                        label = { Text(stringResource(R.string.ws_https_git_url)) },
                        placeholder = { Text("https://github.com/owner/repository.git") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = gitProjectName,
                        onValueChange = {
                            gitProjectName = it
                            userEditedGitName = true
                        },
                        label = { Text(stringResource(R.string.ws_project_name)) },
                        placeholder = { Text("Uses repository name by default") },
                        singleLine = true,
                    )
                    state.gitCloneMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    enabled = gitUrl.isNotBlank() && !state.gitCloneRunning,
                    onClick = {
                        onCloneGit(gitUrl, gitProjectName.trim().takeIf(String::isNotBlank))
                        showGitDialog = false
                        gitUrl = ""
                    },
                ) { Text(if (state.gitCloneRunning) stringResource(R.string.projects_cloning) else stringResource(R.string.ws_clone_project)) }
            },
            dismissButton = { TextButton(onClick = { showGitDialog = false }, enabled = !state.gitCloneRunning) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (showGitHubDialog) {
        val clipboard = LocalClipboardManager.current
        val filteredRepositories = state.githubRepositories.filter { repository ->
            repositorySearch.isBlank() || repository.fullName.contains(repositorySearch, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { if (!state.gitCloneRunning) showGitHubDialog = false },
            icon = { Icon(Icons.Default.Code, null, tint = PocketOrange) },
            title = { Text(state.githubLogin?.let { stringResource(R.string.projects_github_account, it) } ?: stringResource(R.string.projects_connect_github)) },
            text = {
                when (state.githubAuthStatus) {
                    GitHubAuthStatus.DISCONNECTED, GitHubAuthStatus.ERROR -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            state.githubMessage ?: stringResource(R.string.ws_github_signin_desc),
                            color = if (state.githubAuthStatus == GitHubAuthStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                        )
                        Button(onClick = onStartGitHubLogin, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ws_github_signin)) }
                    }
                    GitHubAuthStatus.STARTING -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(state.githubMessage ?: stringResource(R.string.ws_github_starting))
                    }
                    GitHubAuthStatus.AWAITING_USER -> Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.ws_github_enter_code), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { state.githubUserCode?.let { clipboard.setText(AnnotatedString(it)) } },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                state.githubUserCode.orEmpty(),
                                modifier = Modifier.padding(16.dp),
                                textAlign = TextAlign.Center,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = 2.sp,
                            )
                        }
                        Text(stringResource(R.string.ws_github_tap_code), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = onGenerateNewGitHubCode,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.ws_github_new_code))
                        }
                    }
                    GitHubAuthStatus.CONNECTED -> Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(state.githubMessage ?: stringResource(R.string.ws_github_select_repo), modifier = Modifier.weight(1f), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            IconButton(onClick = onRefreshGitHub, enabled = !state.githubRepositoriesLoading) {
                                Icon(Icons.Default.Refresh, stringResource(R.string.ws_github_refresh_repos))
                            }
                        }
                        OutlinedTextField(
                            value = repositorySearch,
                            onValueChange = { repositorySearch = it },
                            placeholder = { Text(stringResource(R.string.ws_github_search_repos)) },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state.githubRepositoriesLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 350.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filteredRepositories, key = { it.fullName }) { repository ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = !state.gitCloneRunning) {
                                        showGitHubDialog = false
                                        onCloneGitHub(repository)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                ) {
                                    Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(if (repository.private) Icons.Default.Key else Icons.Default.Code, null, modifier = Modifier.size(17.dp), tint = PocketOrange)
                                        Spacer(Modifier.width(9.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(repository.fullName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${if (repository.private) stringResource(R.string.ws_repo_private) else stringResource(R.string.ws_repo_public)} · ${repository.defaultBranch}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED) {
                    TextButton(onClick = { showGitHubDialog = false }) { Text(stringResource(R.string.action_close)) }
                }
            },
            dismissButton = {
                if (state.githubAuthStatus == GitHubAuthStatus.CONNECTED) {
                    TextButton(onClick = { onDisconnectGitHub(); showGitHubDialog = false }) { Text(stringResource(R.string.ws_disconnect)) }
                } else if (state.githubAuthStatus != GitHubAuthStatus.STARTING) {
                    TextButton(onClick = { showGitHubDialog = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            },
        )
    }
    val update = state.appUpdate
    if (showUpdateDialog && update != null) {
        val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
        val downloading = state.appUpdateStatus == AppUpdateStatus.DOWNLOADING
        val installing = state.appUpdateStatus == AppUpdateStatus.INSTALLING
        val total = state.appUpdateTotalBytes
        val downloaded = state.appUpdateDownloadedBytes
        val progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else 0f
        AlertDialog(
            onDismissRequest = { if (!installing) showUpdateDialog = false },
            icon = { Icon(Icons.Default.Download, null, tint = PocketOrange, modifier = Modifier.size(34.dp)) },
            title = { Text(stringResource(R.string.ws_update_to, update.versionName), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(update.notes.ifBlank { stringResource(R.string.ws_update_default_notes) })
                    if (update.sizeBytes > 0) Text(stringResource(R.string.ws_update_download_size, formatMegabytes(update.sizeBytes)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    if (!canInstall) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.ws_update_allow_unknown_apps), fontSize = 13.sp)
                            }
                        }
                    }
                    if (downloading) {
                        if (total > 0) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            if (total > 0) stringResource(R.string.ws_update_downloading_progress, formatMegabytes(downloaded), formatMegabytes(total), (progress * 100).toInt()) else stringResource(R.string.ws_update_downloading, formatMegabytes(downloaded)),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (installing) Text(stringResource(R.string.ws_update_verified_installing), color = PocketGreen, fontSize = 13.sp)
                    state.appUpdateError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                Button(
                    enabled = !downloading && !installing,
                    onClick = {
                        if (!canInstall && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            permissionLauncher.launch(
                                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
                            )
                        } else {
                            onInstallUpdate()
                        }
                    },
                ) {
                    Text(when { !canInstall -> stringResource(R.string.ws_grant_permission); downloading -> stringResource(R.string.ws_downloading_ellipsis); installing -> stringResource(R.string.tools_installing); else -> stringResource(R.string.ws_download_and_install) })
                }
            },
            dismissButton = { if (!installing) TextButton(onClick = { showUpdateDialog = false }) { Text(stringResource(R.string.ws_later)) } },
        )
    }
}

@Composable
private fun ImportSourceButton(
    icon: ImageVector,
    title: String,
    enabled: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        else Icon(icon, null, Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ApiStatusChip(state: AppUiState, onSettings: () -> Unit, onPing: () -> Unit) {
    val dotColor = when (state.apiPingStatus) {
        ApiPingStatus.OK -> PocketGreen
        ApiPingStatus.FAILED -> MaterialTheme.colorScheme.error
        ApiPingStatus.PINGING -> PocketOrange
        ApiPingStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    val agentTitle = state.agentKind.localizedTitle()
    val providerTitle = state.provider.kind.localizedTitle()
    val providerLabel = when {
        state.agentKind == AgentKind.ANTIGRAVITY ->
            state.antigravityModel.ifBlank { agentTitle }
        state.provider.model.isNotBlank() -> state.provider.model
        state.provider.baseUrl.isNotBlank() -> {
            runCatching { java.net.URI(state.provider.baseUrl).host ?: providerTitle }
                .getOrDefault(providerTitle)
        }
        else -> providerTitle
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onSettings).padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
            // Status dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            // Model / provider name
            Text(
                text = providerLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            // Ping button
            IconButton(
                onClick = onPing,
                modifier = Modifier.size(28.dp),
            ) {
                if (state.apiPingStatus == ApiPingStatus.PINGING) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = PocketOrange)
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.ws_ping_api),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    taskRunning: Boolean,
    terminalRunning: Boolean,
    buildRunning: Boolean,
    onOpen: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by rememberSaveable(project.id) { mutableStateOf(false) }
    var showRename by rememberSaveable(project.id) { mutableStateOf(false) }
    var showDelete by rememberSaveable(project.id) { mutableStateOf(false) }
    var renameText by rememberSaveable(project.id) { mutableStateOf(project.name) }
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Icon(
                    if (project.type == ProjectType.ANDROID) Icons.Default.Android else Icons.Default.Folder,
                    null,
                    Modifier.padding(13.dp),
                    tint = if (project.type == ProjectType.ANDROID) PocketGreen else PocketOrange,
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        project.name,
                        modifier = Modifier.weight(1f, fill = false),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (taskRunning || terminalRunning || buildRunning) {
                        Spacer(Modifier.width(8.dp))
                        CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            when {
                                taskRunning -> stringResource(R.string.ws_task_running)
                                buildRunning -> stringResource(R.string.an_android_build)
                                else -> stringResource(R.string.ws_terminal_running)
                            },
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text(
                    if (project.kind == ProjectKind.QUICK_PROJECT) stringResource(R.string.projects_quick_project) else project.localizedDescription(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
                Text("/workspace/${project.slug}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text("${project.language} · ${project.localizedUpdatedAt()}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.ws_project_options)) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ws_rename_project)) },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = { menuOpen = false; renameText = project.name; showRename = true },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.ws_delete_project)) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuOpen = false; showDelete = true },
                    )
                }
            }
        }
    }
    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(stringResource(R.string.ws_rename_project)) },
            text = { OutlinedTextField(renameText, { renameText = it }, label = { Text(stringResource(R.string.ws_project_name)) }, singleLine = true) },
            confirmButton = { TextButton(onClick = { onRename(renameText); showRename = false }, enabled = renameText.isNotBlank()) { Text(stringResource(R.string.action_save)) } },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.ws_delete_project_title)) },
            text = { Text(stringResource(R.string.ws_delete_project_desc)) },
            confirmButton = { TextButton(onClick = { onDelete(); showDelete = false }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadOnlyProjectScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onSwitchChat: (String) -> Unit,
    onContinueHere: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val project = state.readOnlyProject ?: return
    val activeChat = state.readOnlyProjectChats.firstOrNull { it.id == state.readOnlyChatId }
    val listState = rememberLazyListState()
    var showChats by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.readOnlyChatId) {
        if (state.readOnlyMessages.isNotEmpty()) listState.scrollToItem(state.readOnlyMessages.lastIndex)
    }

    if (showChats) {
        ProjectChatsSheet(
            chats = state.readOnlyProjectChats,
            activeChatId = state.readOnlyChatId,
            switchingEnabled = true,
            allowCreate = false,
            allowDelete = false,
            onDismiss = { showChats = false },
            onCreate = {},
            onSwitch = { chatId ->
                onSwitchChat(chatId)
                showChats = false
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(project.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${activeChat?.localizedTitle() ?: stringResource(R.string.tab_chat)} · ${stringResource(R.string.ws_history)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.tab_projects)) }
                },
                actions = {
                    ProjectChatsButton(onClick = { showChats = true })
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            ChatTab(
                messages = state.readOnlyMessages,
                approval = null,
                liveProcess = emptyList(),
                isRunning = false,
                onSend = { _, _ -> },
                onStop = {},
                onApproval = {},
                listState = listState,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                thinkingActive = false,
                agentKind = state.agentKind,
                pendingAttachments = emptyList(),
                onAttach = {},
                onRemoveAttachment = {},
                onOpenAttachment = {},
                onRunInTerminal = {},
                project = project,
                readOnly = true,
                readOnlyBlocked = state.projectTerminalRunning || state.androidBuildRunning,
                onContinueHere = onContinueHere,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun WorkspaceScreen(
    state: AppUiState,
    onBack: () -> Unit,
    selectedSkill: String?,
    onSelectSkill: (String) -> Unit,
    onClearSkill: () -> Unit,
    onSend: (String, String?) -> Unit,
    onStop: () -> Unit,
    onSteerFollowUp: (String) -> Unit,
    onRemoveFollowUp: (String) -> Unit,
    onMoveFollowUpToNote: (String) -> Unit = {},
    transcribingFollowUpIds: Set<String> = emptySet(),
    onEnsureFollowUpSummary: (String) -> Unit = {},
    onApproval: (Boolean) -> Unit,
    onRefreshFiles: () -> Unit,
    onLoadProjectDirectory: (String) -> Unit,
    onCreateWorkspaceEntry: (String, String, Boolean) -> Unit,
    onCommitAndPush: (String) -> Unit,
    onRenameWorkspaceEntry: (String, String) -> Unit,
    onDeleteWorkspaceEntry: (String) -> Unit,
    onUploadToWorkspace: (String, List<Uri>) -> Unit,
    onShareWorkspaceFile: (String) -> Unit,
    onSaveWorkspaceFileCopy: (String, Uri) -> Unit,
    onOpenFile: (WorkspaceEntry) -> Unit,
    onClearPendingJumpMessage: () -> Unit = {},
    onCloseFile: () -> Unit,
    onReviewGitDiff: (String) -> Unit,
    onCloseGitDiff: () -> Unit,
    onBeginFileEdit: () -> Unit,
    onUpdateFileDraft: (String) -> Unit,
    onCancelFileEdit: () -> Unit,
    onSaveFile: () -> Unit,
    onReloadFile: () -> Unit,
    onDismissFileConflict: () -> Unit,
    onUndoChanges: () -> Unit,
    onKeepChanges: () -> Unit,
    onUndoFileChange: (String) -> Unit,
    onKeepFileChange: (String) -> Unit,
    onCreateChat: () -> Unit,
    onSwitchChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit = {},
    onRefreshChats: () -> Unit = {},
    onPinChatToFolder: (String, String?) -> Unit = { _, _ -> },
    onRenameChat: (String, String) -> Unit = { _, _ -> },
    onMoveChatToFolder: (String, String?) -> Unit = { _, _ -> },
    onUnpinChat: (String) -> Unit = {},
    onCreatePinFolder: (String) -> Unit = {},
    onRenamePinFolder: (String, String) -> Unit = { _, _ -> },
    onDeletePinFolder: (String) -> Unit = {},
    onOpenBackgroundChat: () -> Unit = {},
    onSelectAgent: (AgentKind) -> Unit = {},
    onSelectPermissionMode: (AgentPermissionMode) -> Unit = {},
    onSelectAntigravityModel: (String) -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    onSelectFreeLlmModel: (String) -> Unit = {},
    onRefreshFreeLlmModels: () -> Unit = {},
    onSelectChatGptModel: (String) -> Unit = {},
    onTerminalRun: (String) -> Unit,
    onTerminalInput: (String) -> Unit,
    onTerminalInterrupt: () -> Unit,
    onTerminalPrepare: (String) -> Unit,
    onTerminalDraftConsumed: () -> Unit,
    onTerminalOpened: () -> Unit,
    onTerminalStop: () -> Unit,
    onTerminalClear: () -> Unit,
    onTerminalConfirm: () -> Unit,
    onTerminalCancel: () -> Unit,
    onUseSuggestedProjectRoot: () -> Unit,
    onExportProject: (Uri, ExportSelection) -> Unit,
    onReaTarget: (String) -> ReaTarget?,
    onAddAttachments: (List<Uri>) -> Unit,
    onAddUploadedAttachments: (List<Uri>) -> Unit = onAddAttachments,
    onShareChatToNewProject: (String, Boolean) -> Unit = { _, _ -> },
    onShareChatToProject: (String, Boolean) -> Unit = { _, _ -> },
    onAddRecordedAudio: (File) -> Unit = {},
    onConsumeSharedPrompt: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onMoveAttachment: (String, Int) -> Unit = { _, _ -> },
    onAddNotebookFiles: (List<File>) -> Unit = {},
    onDeliverNotebookText: (String) -> Unit = {},
    onOpenAttachment: (ChatAttachment) -> Unit,
    onCropAttachment: (ChatAttachment, NormalizedCropRect, Boolean, (ChatAttachment?) -> Unit) -> Unit = { _, _, _, cb -> cb(null) },
    onSaveAttachmentCopy: (ChatAttachment, Uri) -> Unit = { _, _ -> },
    onToggleMessageSaved: (String) -> Unit = {},
    onPinMessageToFolder: (String, String?) -> Unit = { _, _ -> },
    onUnpinMessage: (String) -> Unit = {},
    onSaveMessageToFolder: (String, String) -> Unit = { _, _ -> },
    onRemoveMessageFromSaved: (String, String) -> Unit = { _, _ -> },
    onCreateSavedFolder: (String) -> Unit = {},
    onDeleteSavedFolder: (String) -> Unit = {},
    onRefreshSavedMessages: () -> Unit = {},
    onDeleteMessage: (String) -> Unit = {},
    onEditMessage: (String, String) -> Unit = { _, _ -> },
    onReloadMessage: (String) -> Unit = {},
    onBuildAndRunAndroid: () -> Unit,
    onAndroidAction: (AndroidAction) -> Unit,
    onRefreshAndroidDashboard: () -> Unit,
    onShareAndroidApk: () -> Unit,
    onSaveAndroidApk: (Uri) -> Unit,
    onOpenAndroidAppDetails: () -> Unit,
    onUninstallAndroidApp: () -> Unit,
    onOpenAndroidIssue: (AndroidBuildIssue) -> Unit,
    onAndroidHealthFix: (AndroidHealthFix) -> Unit,
    onRefreshAndroidHealth: () -> Unit,
    onStartAndroidLogcat: () -> Unit,
    onStopAndroidLogcat: () -> Unit,
    onToggleAndroidLogcatPause: () -> Unit,
    onClearAndroidLogcat: () -> Unit,
    onAndroidLogcatQuery: (String) -> Unit,
    onAndroidLogcatLevel: (AndroidLogLevel) -> Unit,
    onOpenAndroidLogLine: (AndroidLogLine) -> Unit,
    onCancelAndroidBuild: () -> Unit,
    onCleanAndroid: () -> Unit,
    onInstallAndroidTools: () -> Unit,
) {
    val view = LocalView.current
    val activeChatKey = state.activeProject?.id?.let { p -> state.activeChatId?.let { c -> "$p::$c" } }
    var showNotebook by remember { mutableStateOf(false) }
    var showChatSearchBar by remember { mutableStateOf(false) }
    val isRunningInActiveProject = state.activeProject?.id?.let { projectId ->
        state.runningChatKeys.any { it.startsWith("$projectId::") }
    } == true || (state.isRunning && (state.runningProjectId == null || state.runningProjectId == state.activeProject?.id))
    val isActiveChatRunning = state.isRunning && (
        (activeChatKey != null && activeChatKey in state.runningChatKeys) ||
            ((state.runningProjectId == null || state.runningProjectId == state.activeProject?.id) &&
                (state.runningChatId == null || state.runningChatId == state.activeChatId))
        )
    val otherRunningKey = state.runningChatKeys.firstOrNull { it != activeChatKey }
    val backgroundRunningLabel = if (otherRunningKey != null) {
        val otherProjectId = otherRunningKey.substringBefore("::")
        val otherChatId = otherRunningKey.substringAfter("::")
        if (otherProjectId != state.activeProject?.id) {
            state.projects.firstOrNull { it.id == otherProjectId }?.name ?: stringResource(R.string.ws_chat_running_bg)
        } else {
            state.projectChats.firstOrNull { it.id == otherChatId }?.title
        }
    } else {
        null
    }
    DisposableEffect(Unit) {
        onDispose { InlineAudioPlaybackManager.release() }
    }
    // Leaving while a terminal command runs asks whether to stop it or keep it running.
    var confirmLeaveTerminal by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(WorkspaceTab.CHAT) }
    var showChatBottomNav by remember(selectedTab) { mutableStateOf(selectedTab != WorkspaceTab.CHAT) }
    val browserController = rememberInAppBrowserController()
    var lastAutoOpenedPreviewUrl by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.pendingJumpMessageId) {
        if (state.pendingJumpMessageId != null) {
            selectedTab = WorkspaceTab.CHAT
        }
    }
    LaunchedEffect(state.previewReady, state.previewUrl) {
        val previewUrl = state.previewUrl?.trim()?.takeIf { state.previewReady && it.isNotBlank() } ?: return@LaunchedEffect
        if (previewUrl != lastAutoOpenedPreviewUrl) {
            lastAutoOpenedPreviewUrl = previewUrl
            browserController.openLinkInPersistentTab(previewUrl)
            selectedTab = WorkspaceTab.BROWSER
        }
    }
    val openInBrowserContext = LocalContext.current
    val openInBrowser: (String) -> Unit = { url ->
        val safeUrl = sanitizeClickableUrl(url)
        if (safeUrl != null) {
            if (isFacebookLink(safeUrl) && openUrlInFacebookApp(openInBrowserContext, safeUrl)) {
                // Opened directly in the Facebook Android app!
            } else {
                if (state.openedFile != null && !state.openedFile.dirty) {
                    onCloseFile()
                }
                browserController.openLinkInPersistentTab(safeUrl)
                selectedTab = WorkspaceTab.BROWSER
            }
        }
    }
    val requestBack: () -> Unit = {
        if (selectedTab == WorkspaceTab.BROWSER && browserController.goBack()) {
            // Navigated back inside the in-app browser.
        } else if (state.projectTerminalRunning) {
            confirmLeaveTerminal = true
        } else {
            onBack()
        }
    }
    BackHandler(onBack = requestBack)
    state.workspaceGitDiff?.let { WorkspaceGitDiffDialog(it, onCloseGitDiff) }
    if (confirmLeaveTerminal) {
        AlertDialog(
            onDismissRequest = { confirmLeaveTerminal = false },
            title = { Text(stringResource(R.string.ws_terminal_leave_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.ws_terminal_leave_body,
                        state.projectTerminalCommand ?: stringResource(R.string.workspace_project_terminal),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeaveTerminal = false
                    onTerminalStop()
                    onBack()
                }) { Text(stringResource(R.string.ws_terminal_leave_stop)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { confirmLeaveTerminal = false }) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = {
                        confirmLeaveTerminal = false
                        onBack()
                    }) { Text(stringResource(R.string.ws_terminal_leave_keep)) }
                }
            },
        )
    }
    val context = LocalContext.current
    val isAndroidProject = state.androidProjectDetected
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var pendingAndroidAction by remember { mutableStateOf<AndroidAction?>(null) }
    var exportSelection by remember(state.activeProject?.id) { mutableStateOf(ExportSelection()) }
    var exportSelectionMode by remember(state.activeProject?.id) { mutableStateOf(false) }
    val exportProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
        onResult = { uri -> if (uri != null) onExportProject(uri, exportSelection) },
    )
    val attachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = onAddAttachments,
    )
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
        onResult = { uris -> if (uris.isNotEmpty()) onAddAttachments(uris) },
    )
    val localUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data ?: return@rememberLauncherForActivityResult
        if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val picked = buildList<Uri> {
            data.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let(::add)
                }
            }
            data.data?.let { single -> if (single !in this) add(single) }
        }
        if (picked.isNotEmpty()) onAddUploadedAttachments(picked)
    }
    var pendingUploadParent by rememberSaveable { mutableStateOf<String?>(null) }
    val uploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            pendingUploadParent?.let { parent -> onUploadToWorkspace(parent, uris) }
            pendingUploadParent = null
        },
    )
    var pendingCopyPath by rememberSaveable { mutableStateOf<String?>(null) }
    val saveCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
        onResult = { uri ->
            val path = pendingCopyPath
            if (uri != null && path != null) onSaveWorkspaceFileCopy(path, uri)
            pendingCopyPath = null
        },
    )
    var pendingPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { saved ->
            val uri = pendingPhotoUri?.let(Uri::parse)
            pendingPhotoUri = null
            if (saved && uri != null) onAddAttachments(listOf(uri))
        },
    )
    val unknownAppsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
                pendingAndroidAction?.let(onAndroidAction)
            } else {
                Toast.makeText(context, context.getString(R.string.ws_allow_app_installs), Toast.LENGTH_LONG).show()
            }
            pendingAndroidAction = null
        },
    )
    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive"),
        onResult = { uri -> if (uri != null) onSaveAndroidApk(uri) },
    )
    val chatListState = rememberLazyListState()
    var userScrolledUp by rememberSaveable { mutableStateOf(false) }

    val chatItemCount = state.messages.size +
        (if (state.liveProcess.isNotEmpty() || state.liveThinking) 1 else 0) +
        (if (state.pendingApproval != null) 1 else 0)

    LaunchedEffect(state.activeChatId) {
        userScrolledUp = false
        if (chatItemCount > 0) chatListState.scrollToItem(chatItemCount - 1)
    }

    // Only a finger drag pauses follow mode; our own scrolls (and the Latest button) must not.
    val chatDragged by chatListState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(chatDragged) {
        if (chatDragged) userScrolledUp = true
    }
    // Reaching the bottom again, by hand or via Latest, re-enables follow mode.
    LaunchedEffect(chatListState.isScrollInProgress) {
        if (!chatListState.isScrollInProgress && !chatListState.canScrollForward) {
            userScrolledUp = false
        }
    }
    // A new run always starts following.
    LaunchedEffect(state.isRunning) {
        if (state.isRunning) userScrolledUp = false
    }

    // Follow new tokens/updates unless the user has scrolled up to read.
    LaunchedEffect(
        state.messages.size,
        state.messages.lastOrNull()?.text?.length,
        state.liveProcess.size,
        state.liveProcess.lastOrNull()?.detail,
        state.pendingApproval,
        state.isRunning,
    ) {
        if (chatItemCount <= 0 || userScrolledUp || chatDragged) return@LaunchedEffect
        // Don't gate on canScrollForward: this runs before the new item is laid out, so the list
        // still looks "at bottom". Scrolling past the end is clamped, so this is a no-op when already there.
        chatListState.scrollToItem(chatItemCount - 1)
        // The newest item can be taller than the screen; land on its end, not its top.
        chatListState.scrollBy(100_000f)
    }

    var showChats by rememberSaveable { mutableStateOf(false) }
    var showSavedFolders by rememberSaveable { mutableStateOf(false) }
    var showAndroidBuild by rememberSaveable { mutableStateOf(false) }
    val activeChat = state.projectChats.firstOrNull { it.id == state.activeChatId }
    val requestAndroidAction: (AndroidAction) -> Unit = { action ->
        val mayInstall = action in setOf(AndroidAction.INSTALL, AndroidAction.RUN, AndroidAction.BUILD_AND_RUN)
        if (mayInstall && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            pendingAndroidAction = action
            unknownAppsLauncher.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
        } else {
            onAndroidAction(action)
        }
    }

    LaunchedEffect(state.projectExportSucceededAtMillis) {
        if (state.projectExportSucceededAtMillis != null) {
            exportSelectionMode = false
            exportSelection = ExportSelection()
        }
    }

    if (showAndroidBuild) {
        AndroidDashboardScreen(
            state = state,
            onClose = { onStopAndroidLogcat(); showAndroidBuild = false },
            onAction = requestAndroidAction,
            onCancelBuild = onCancelAndroidBuild,
            onRefresh = onRefreshAndroidDashboard,
            onInstallTools = onInstallAndroidTools,
            onShareApk = onShareAndroidApk,
            onSaveApk = { state.androidApkInfo?.let { saveApkLauncher.launch(it.fileName) } },
            onOpenAppDetails = onOpenAndroidAppDetails,
            onUninstallApp = onUninstallAndroidApp,
            onOpenIssue = { issue -> showAndroidBuild = false; onOpenAndroidIssue(issue) },
            onHealthFix = onAndroidHealthFix,
            onRefreshHealth = onRefreshAndroidHealth,
            onStartLogcat = onStartAndroidLogcat,
            onStopLogcat = onStopAndroidLogcat,
            onToggleLogcatPause = onToggleAndroidLogcatPause,
            onClearLogcat = onClearAndroidLogcat,
            onLogcatQuery = onAndroidLogcatQuery,
            onLogcatLevel = onAndroidLogcatLevel,
            onOpenLogLine = { line -> showAndroidBuild = false; onOpenAndroidLogLine(line) },
        )
        return
    }

    // If a file is open, show the FileViewerScreen on top
    if (state.openedFile != null) {
        CompositionLocalProvider(
        LocalInAppBrowserOpener provides openInBrowser,
        LocalActiveProject provides state.activeProject,
    ) {
            FileViewerScreen(
                file = state.openedFile,
                editingAllowed = !isRunningInActiveProject && !state.projectTerminalRunning && !state.androidBuildRunning,
                onClose = {
                    onCloseFile()
                    selectedTab = WorkspaceTab.FILES
                },
                onBeginEdit = onBeginFileEdit,
                onDraftChange = onUpdateFileDraft,
                onCancelEdit = onCancelFileEdit,
                onSave = onSaveFile,
                onReload = onReloadFile,
                onDismissConflict = onDismissFileConflict,
            )
        }
        return
    }

    if (showSavedFolders) {
        LaunchedEffect(Unit) { onRefreshSavedMessages() }
        SavedFoldersSheet(
            folders = state.savedFolders,
            savedEntries = state.savedMessagesInProject,
            onDismiss = { showSavedFolders = false },
            onCreateFolder = onCreateSavedFolder,
            onDeleteFolder = onDeleteSavedFolder,
            onRemoveSavedMessage = onRemoveMessageFromSaved,
            onOpenChat = { chatId ->
                onSwitchChat(chatId)
                selectedTab = WorkspaceTab.CHAT
            },
        )
    }

    if (showChats) {
        val activeProjId = state.activeProject?.id
        val runningIdsInProject = remember(state.runningChatKeys, activeProjId) {
            if (activeProjId == null) emptySet()
            else state.runningChatKeys.filter { it.startsWith("$activeProjId::") }.map { it.substringAfter("::") }.toSet()
        }
        ProjectChatsSheet(
            chats = state.projectChats,
            activeChatId = state.activeChatId,
            switchingEnabled = true,
            runningChatId = if (isRunningInActiveProject) state.runningChatId else null,
            runningChatIds = runningIdsInProject,
            pinnedFolders = state.pinnedChatFolders,
            onPinChatToFolder = onPinChatToFolder,
            onRenameChat = onRenameChat,
            onMoveChatToFolder = onMoveChatToFolder,
            onUnpinChat = onUnpinChat,
            onCreatePinFolder = onCreatePinFolder,
            onRenamePinFolder = onRenamePinFolder,
            onDeletePinFolder = onDeletePinFolder,
            onDeleteChat = onDeleteChat,
            onDismiss = { showChats = false },
            onCreate = {
                onCreateChat()
                showChats = false
                selectedTab = WorkspaceTab.CHAT
            },
            onSwitch = { chatId ->
                onSwitchChat(chatId)
                showChats = false
                selectedTab = WorkspaceTab.CHAT
            },
        )
    }
    state.pendingTerminalCommand?.let { command ->
        AlertDialog(
            onDismissRequest = onTerminalCancel,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.ws_destructive_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.ws_destructive_desc))
                    Surface(color = Color(0xFF14171E), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            command,
                            Modifier.fillMaxWidth().padding(10.dp),
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFE2E8F0),
                        )
                    }
                }
            },
            confirmButton = { Button(onClick = onTerminalConfirm) { Text(stringResource(R.string.ws_run_anyway)) } },
            dismissButton = { TextButton(onClick = onTerminalCancel) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    CompositionLocalProvider(
        LocalInAppBrowserOpener provides openInBrowser,
        LocalActiveProject provides state.activeProject,
    ) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            state.activeProject?.name.orEmpty(),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    Toast.makeText(context, state.activeProject?.name.orEmpty(), Toast.LENGTH_LONG).show()
                                },
                            ),
                        )
                        // Agent first so it always stays visible; a long chat title is cut with "…".
                        Text(
                            "${if (state.agentKind == AgentKind.ANTIGRAVITY || state.agentKind == AgentKind.CHATGPT || state.agentKind == AgentKind.FREE_LLM) state.agentKind.localizedTitle() else state.provider.kind.localizedTitle()} · ${activeChat?.localizedTitle() ?: stringResource(R.string.tab_chat)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = { IconButton(onClick = requestBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.tab_projects)) } },
                actions = {
                    if (isAndroidProject) {
                        IconButton(
                            onClick = { showAndroidBuild = true },
                            enabled = !isRunningInActiveProject && !state.projectTerminalRunning,
                        ) {
                            if (state.androidBuildRunning) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.PlayArrow, stringResource(R.string.ws_build_run_android))
                        }
                    }
                    val topBarContext = LocalContext.current
                    if (showNotebook) {
                        NotebookOverlayDialog(
                            onDismiss = {
                                showNotebook = false
                                if (selectedTab == WorkspaceTab.NOTES) selectedTab = WorkspaceTab.CHAT
                            },
                            onSendToChat = { text, files ->
                                if (files.isNotEmpty()) onAddNotebookFiles(files)
                                if (text.isNotBlank()) onDeliverNotebookText(text)
                                showNotebook = false
                                selectedTab = WorkspaceTab.CHAT
                            },
                        )
                    }
                    if (selectedTab == WorkspaceTab.CHAT) {
                        IconButton(onClick = { showChatSearchBar = !showChatSearchBar }) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search messages",
                                tint = if (showChatSearchBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    IconButton(onClick = { showSavedFolders = true }) {
                        Icon(Icons.Outlined.BookmarkBorder, stringResource(R.string.saved_folder_view))
                    }
                    ProjectChatsButton(onClick = {
                        onRefreshChats()
                        showChats = true
                    })
                    if (isRunningInActiveProject) CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp), strokeWidth = 2.dp)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (!keyboardVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    AnimatedVisibility(
                        visible = selectedTab != WorkspaceTab.CHAT || showChatBottomNav,
                        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInHorizontally { it / 2 },
                        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutHorizontally { it / 2 },
                    ) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            WorkspaceTab.entries.filter { it != WorkspaceTab.CHANGES }.forEach { tab ->
                                NavigationBarItem(
                                    selected = selectedTab == tab,
                                    onClick = {
                                        if (tab == WorkspaceTab.NOTES) {
                                            showNotebook = true
                                        } else {
                                            selectedTab = tab
                                            if (tab == WorkspaceTab.CHAT) showChatBottomNav = false
                                            if (tab == WorkspaceTab.FILES) onRefreshFiles()
                                            if (tab == WorkspaceTab.TERMINAL) onTerminalOpened()
                                        }
                                    },
                                    icon = { Icon(tab.icon, if (tab == WorkspaceTab.NOTES) "Notes" else stringResource(tab.labelRes)) },
                                    label = {
                                        Text(
                                            if (tab == WorkspaceTab.NOTES) "Notes" else stringResource(tab.labelRes),
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selectedTab) {
                WorkspaceTab.CHAT -> {
                    ChatTab(
                        state.messages,
                        state.pendingApproval,
                        state.liveProcess,
                        isActiveChatRunning,
                        onSend,
                        onStop,
                        onApproval,
                        listState = chatListState,
                        taskStartedAtMillis = state.workSegmentStartedAtMillis ?: state.taskStartedAtMillis,
                        taskFinishedAtMillis = state.taskFinishedAtMillis,
                        thinkingActive = state.liveThinking,
                        agentKind = state.agentKind,
                        installedAgents = state.installedAgentVersions.keys,
                        onSwitchAgent = onSelectAgent,
                        bottomMenuOpen = showChatBottomNav,
                        onToggleBottomMenu = { showChatBottomNav = !showChatBottomNav },
                        modelLabel = if (state.agentKind == AgentKind.ANTIGRAVITY) {
                            state.antigravityModel.ifBlank { state.agentKind.localizedTitle() }
                        } else {
                            state.provider.model.ifBlank { state.agentKind.localizedTitle() }
                        },
                        antigravityModels = state.antigravityModels,
                        antigravityModelsLoading = state.antigravityModelsLoading,
                        antigravitySignedIn = state.antigravityAuth.status == AntigravityAuthStatus.SIGNED_IN,
                        onSelectAntigravityModel = onSelectAntigravityModel,
                        onRefreshAntigravityModels = onRefreshAntigravityModels,
                        freeLlmModels = state.freeLlmModels,
                        freeLlmOtherModels = state.freeLlmOtherModels,
                        freeLlmModelsLoading = state.freeLlmModelsLoading,
                        onSelectFreeLlmModel = onSelectFreeLlmModel,
                        onRefreshFreeLlmModels = onRefreshFreeLlmModels,
                        onSelectChatGptModel = onSelectChatGptModel,
                        permissionMode = state.permissionMode,
                        onSelectPermissionMode = onSelectPermissionMode,
                        pendingAttachments = state.pendingAttachments,
                        selectedSkill = selectedSkill,
                        skillProjectId = state.activeProject?.id,
                        onSelectSkill = onSelectSkill,
                        onClearSkill = onClearSkill,
                        onAttach = {
                            attachmentLauncher.launch(arrayOf("*/*"))
                        },
                        onPickPhotos = {
                            runCatching {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                )
                            }.onFailure {
                                attachmentLauncher.launch(arrayOf("image/*", "video/*"))
                            }
                        },
                        onUploadLocal = {
                            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                type = "*/*"
                                addCategory(Intent.CATEGORY_OPENABLE)
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                            }
                            runCatching {
                                localUploadLauncher.launch(intent)
                            }.onFailure {
                                attachmentLauncher.launch(arrayOf("*/*"))
                            }
                        },
                        allProjects = state.projects,
                        onShareChatToNewProject = onShareChatToNewProject,
                        onShareChatToProject = onShareChatToProject,
                        onAddAttachments = onAddAttachments,
                        onAddRecordedAudio = onAddRecordedAudio,
                        pendingSharedPrompt = state.pendingSharedPrompt,
                        onConsumeSharedPrompt = onConsumeSharedPrompt,
                        onTakePhoto = {
                            runCatching {
                                val uri = createCameraPhotoUri(context)
                                pendingPhotoUri = uri.toString()
                                takePhotoLauncher.launch(uri)
                            }.onFailure {
                                pendingPhotoUri = null
                                Toast.makeText(context, context.getString(R.string.chat_camera_unavailable), Toast.LENGTH_LONG).show()
                            }
                        },
                        onRemoveAttachment = onRemoveAttachment,
                        onMoveAttachment = onMoveAttachment,
                        showSearchBar = showChatSearchBar,
                        onCloseSearchBar = { showChatSearchBar = false },
                        onOpenAttachment = onOpenAttachment,
                        onCropAttachment = onCropAttachment,
                        onSaveAttachmentCopy = onSaveAttachmentCopy,
                        onToggleMessageSaved = onToggleMessageSaved,
                        pinnedChatFolders = state.pinnedChatFolders,
                        onPinMessageToFolder = onPinMessageToFolder,
                        onUnpinMessage = onUnpinMessage,
                        onDeletePinFolder = onDeletePinFolder,
                        savedFolders = state.savedFolders,
                        savedMessagesInProject = state.savedMessagesInProject,
                        onSaveMessageToFolder = onSaveMessageToFolder,
                        onRemoveMessageFromSaved = { messageId ->
                            state.activeChatId?.let { chatId -> onRemoveMessageFromSaved(chatId, messageId) }
                        },
                        onOpenSavedFolders = { showSavedFolders = true },
                        pendingJumpMessageId = state.pendingJumpMessageId,
                        onClearPendingJumpMessage = onClearPendingJumpMessage,
                        onDeleteMessage = onDeleteMessage,
                        onEditMessage = onEditMessage,
                        onReloadMessage = onReloadMessage,
                        project = state.activeProject,
                        onRunInTerminal = { command ->
                            selectedTab = WorkspaceTab.TERMINAL
                            onTerminalOpened()
                            onTerminalPrepare(command)
                        },
                        queuedFollowUps = state.queuedFollowUps.filter {
                            it.projectId == state.activeProject?.id &&
                                (it.chatId == null || it.chatId == state.activeChatId)
                        },
                        onSteerFollowUp = onSteerFollowUp,
                        onRemoveFollowUp = onRemoveFollowUp,
                        onMoveFollowUpToNote = onMoveFollowUpToNote,
                        transcribingFollowUpIds = transcribingFollowUpIds,
                        onEnsureFollowUpSummary = onEnsureFollowUpSummary,
                        backgroundRunningChatTitle = backgroundRunningLabel,
                        onOpenBackgroundChat = onOpenBackgroundChat,
                    )
                }
                WorkspaceTab.FILES -> FilesTab(
                    files = state.workspaceFiles,
                    loading = state.filesLoading,
                    suggestedProjectRoot = state.suggestedProjectRoot,
                    project = state.activeProject,
                    onRefresh = onRefreshFiles,
                    onReaTarget = onReaTarget,
                    onLoadDirectory = onLoadProjectDirectory,
                    onOpenFile = onOpenFile,
                    onUseSuggestedProjectRoot = onUseSuggestedProjectRoot,
                    selectionMode = exportSelectionMode,
                    exportSelection = exportSelection,
                    exportRunning = state.projectExportRunning,
                    exportEnabled = !isRunningInActiveProject && !state.projectTerminalRunning && !state.androidBuildRunning,
                    onEnterSelection = {
                        exportSelection = ExportSelection()
                        exportSelectionMode = true
                    },
                    onCancelSelection = {
                        exportSelectionMode = false
                        exportSelection = ExportSelection()
                    },
                    onToggleSelection = { entry -> exportSelection = exportSelection.toggled(entry.path, entry.isDirectory) },
                    onSelectAll = { exportSelection = ExportSelection() },
                    onDownloadSelection = {
                        exportProjectLauncher.launch("${state.activeProject?.slug ?: "project"}.zip")
                    },
                    fileOpsEnabled = !isRunningInActiveProject && !state.projectTerminalRunning &&
                        !state.androidBuildRunning && !state.projectExportRunning,
                    onCreateEntry = onCreateWorkspaceEntry,
                    onRenameEntry = onRenameWorkspaceEntry,
                    onDeleteEntry = onDeleteWorkspaceEntry,
                    onUploadInto = { parent ->
                        pendingUploadParent = parent
                        uploadLauncher.launch(arrayOf("*/*"))
                    },
                    onShareFile = onShareWorkspaceFile,
                    onSaveFileCopy = { path ->
                        pendingCopyPath = path
                        saveCopyLauncher.launch(path.substringAfterLast('/'))
                    },
                    gitRepository = state.activeProjectIsGitRepo,
                    gitStatus = state.workspaceGitStatus,
                    onReviewGitDiff = onReviewGitDiff,
                    gitEnabled = !isRunningInActiveProject && !state.projectTerminalRunning && !state.androidBuildRunning,
                    onCommitAndPush = { message ->
                        selectedTab = WorkspaceTab.TERMINAL
                        onTerminalOpened()
                        onCommitAndPush(message)
                    },
                )
                WorkspaceTab.TERMINAL -> IdeCodeTerminalTab(
                    project = state.activeProject,
                    files = state.workspaceFiles,
                    onRefreshFiles = onRefreshFiles,
                    terminalLines = state.projectTerminalLines,
                    terminalRunning = state.projectTerminalRunning,
                    terminalLiveOutput = state.projectTerminalLiveOutput,
                    terminalCwd = state.projectTerminalCwd,
                    terminalCommand = state.projectTerminalCommand,
                    terminalDraft = state.projectTerminalDraft,
                    themeMode = state.themeMode,
                    onTerminalRun = onTerminalRun,
                    onTerminalInput = onTerminalInput,
                    onTerminalInterrupt = onTerminalInterrupt,
                    onTerminalStop = onTerminalStop,
                    onTerminalClear = onTerminalClear,
                    onTerminalDraftConsumed = onTerminalDraftConsumed,
                )
                WorkspaceTab.CHANGES -> ChangesTab(
                    state.changes,
                    onUndoChanges,
                    onKeepChanges,
                    onUndoFileChange,
                    onKeepFileChange,
                )
                WorkspaceTab.BROWSER -> InAppBrowserTab(
                    controller = browserController,
                    localPreviewUrl = state.previewUrl?.takeIf { state.previewReady },
                )
                WorkspaceTab.SKILLS -> SkillsScreen(
                    projectId = state.activeProject?.id,
                    onBack = { selectedTab = WorkspaceTab.CHAT },
                    onSkillUninstalled = { name -> if (selectedSkill == name) onClearSkill() },
                    embedded = true,
                )
                WorkspaceTab.NOTES -> Unit
            }
        }
    }
    }
}

private enum class AndroidDashboardSection { OVERVIEW, BUILD, LOGCAT, HEALTH }

@Composable
private fun androidStageLabel(stage: AndroidBuildStage): String = stringResource(
    when (stage) {
        AndroidBuildStage.IDLE -> R.string.android_stage_idle
        AndroidBuildStage.PREPARING -> R.string.android_stage_preparing
        AndroidBuildStage.RESOLVING -> R.string.android_stage_resolving
        AndroidBuildStage.COMPILING -> R.string.android_stage_compiling
        AndroidBuildStage.RESOURCES -> R.string.android_stage_resources
        AndroidBuildStage.PACKAGING -> R.string.android_stage_packaging
        AndroidBuildStage.FINDING_APK -> R.string.android_stage_finding_apk
        AndroidBuildStage.INSTALLING -> R.string.android_stage_installing
        AndroidBuildStage.LAUNCHING -> R.string.android_stage_launching
        AndroidBuildStage.COMPLETE -> R.string.android_stage_complete
        AndroidBuildStage.FAILED -> R.string.android_stage_failed
        AndroidBuildStage.CANCELLING -> R.string.android_stage_cancelling
        AndroidBuildStage.CANCELLED -> R.string.android_stage_cancelled
    },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AndroidDashboardScreen(
    state: AppUiState,
    onClose: () -> Unit,
    onAction: (AndroidAction) -> Unit,
    onCancelBuild: () -> Unit,
    onRefresh: () -> Unit,
    onInstallTools: () -> Unit,
    onShareApk: () -> Unit,
    onSaveApk: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onUninstallApp: () -> Unit,
    onOpenIssue: (AndroidBuildIssue) -> Unit,
    onHealthFix: (AndroidHealthFix) -> Unit,
    onRefreshHealth: () -> Unit,
    onStartLogcat: () -> Unit,
    onStopLogcat: () -> Unit,
    onToggleLogcatPause: () -> Unit,
    onClearLogcat: () -> Unit,
    onLogcatQuery: (String) -> Unit,
    onLogcatLevel: (AndroidLogLevel) -> Unit,
    onOpenLogLine: (AndroidLogLine) -> Unit,
) {
    BackHandler(onBack = onClose)
    val clipboard = LocalClipboardManager.current
    var section by rememberSaveable { mutableStateOf(AndroidDashboardSection.OVERVIEW) }
    var showBuildMenu by remember { mutableStateOf(false) }
    var showRawLog by rememberSaveable { mutableStateOf(false) }
    val liveElapsedSeconds = state.androidBuildStartedAtMillis?.let { rememberLiveElapsedSeconds(it) }
    LaunchedEffect(Unit) { onRefresh() }
    LaunchedEffect(section) { onStopLogcat() }
    DisposableEffect(Unit) { onDispose(onStopLogcat) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.android_screen_title), fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.close)) }
                },
                actions = {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, stringResource(R.string.refresh)) }
                    Box {
                        IconButton(onClick = { showBuildMenu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.more_options)) }
                        DropdownMenu(expanded = showBuildMenu, onDismissRequest = { showBuildMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.force_rebuild)) },
                                leadingIcon = { Icon(Icons.Default.Build, null) },
                                enabled = !state.androidBuildRunning,
                                onClick = { showBuildMenu = false; onAction(AndroidAction.FORCE_BUILD) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.clean_project)) },
                                leadingIcon = { Icon(Icons.Default.Delete, null) },
                                enabled = !state.androidBuildRunning,
                                onClick = { showBuildMenu = false; onAction(AndroidAction.CLEAN) },
                            )
                            if (state.androidApkInfo != null) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.install)) },
                                    leadingIcon = { Icon(Icons.Default.InstallMobile, null) },
                                    enabled = !state.androidBuildRunning,
                                    onClick = { showBuildMenu = false; onAction(AndroidAction.INSTALL) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.share)) },
                                    leadingIcon = { Icon(Icons.Default.Share, null) },
                                    onClick = { showBuildMenu = false; onShareApk() },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.save_copy)) },
                                    leadingIcon = { Icon(Icons.Default.Download, null) },
                                    onClick = { showBuildMenu = false; onSaveApk() },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.copy_path)) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                    onClick = {
                                        state.androidApkInfo?.path?.let { clipboard.setText(AnnotatedString(it)) }
                                        showBuildMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.app_info)) },
                                    leadingIcon = { Icon(Icons.Default.Info, null) },
                                    enabled = state.androidApkInfo?.installed == true,
                                    onClick = { showBuildMenu = false; onOpenAppDetails() },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.uninstall)) },
                                    leadingIcon = { Icon(Icons.Default.Delete, null) },
                                    enabled = state.androidApkInfo?.installed == true,
                                    onClick = { showBuildMenu = false; onUninstallApp() },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = if (section == AndroidDashboardSection.HEALTH) 1 else 0) {
                Tab(
                    selected = section != AndroidDashboardSection.HEALTH,
                    onClick = { section = AndroidDashboardSection.OVERVIEW },
                    text = { Text(stringResource(R.string.android_build_tab)) },
                )
                Tab(
                    selected = section == AndroidDashboardSection.HEALTH,
                    onClick = { section = AndroidDashboardSection.HEALTH },
                    text = { Text(stringResource(R.string.android_health_tab)) },
                )
            }

            when (section) {
                AndroidDashboardSection.OVERVIEW -> ProfessionalAndroidOverview(
                    state = state,
                    liveElapsedSeconds = liveElapsedSeconds,
                    showRawLog = showRawLog,
                    onToggleRawLog = { showRawLog = !showRawLog },
                    onAction = onAction,
                    onCancelBuild = onCancelBuild,
                    onInstallTools = onInstallTools,
                    onOpenIssue = onOpenIssue,
                )
                AndroidDashboardSection.BUILD -> {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Android, null, tint = PocketGreen)
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(R.string.build_progress), fontWeight = FontWeight.SemiBold)
                                            Text(androidStageLabel(state.androidBuildStage), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            liveElapsedSeconds?.let { live ->
                                                val seconds = if (state.androidBuildRunning) live.toLong() else {
                                                    ((state.androidBuildFinishedAtMillis ?: System.currentTimeMillis()) -
                                                        (state.androidBuildStartedAtMillis ?: System.currentTimeMillis())) / 1_000L
                                                }.coerceAtLeast(0L)
                                                Text(formatDuration(seconds), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (state.androidBuildRunning) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                                    }
                                    if (state.androidBuildRunning) LinearProgressIndicator(Modifier.fillMaxWidth())
                                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            AndroidBuildStage.PREPARING, AndroidBuildStage.RESOLVING, AndroidBuildStage.COMPILING,
                                            AndroidBuildStage.RESOURCES, AndroidBuildStage.PACKAGING, AndroidBuildStage.INSTALLING,
                                            AndroidBuildStage.LAUNCHING, AndroidBuildStage.COMPLETE,
                                        ).forEach { stage ->
                                            val active = stage == state.androidBuildStage
                                            Surface(
                                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(50),
                                            ) { Text(androidStageLabel(stage), Modifier.padding(horizontal = 9.dp, vertical = 5.dp), fontSize = 10.sp) }
                                        }
                                    }
                                }
                            }
                        }
                        if (DevStack.ANDROID !in state.installedDevStacks) {
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(stringResource(R.string.android_tools_required), color = MaterialTheme.colorScheme.onErrorContainer)
                                        Button(onClick = onInstallTools) { Text(stringResource(R.string.install_android_tools)) }
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onAction(AndroidAction.BUILD) },
                                        enabled = !state.androidBuildRunning && DevStack.ANDROID in state.installedDevStacks,
                                        modifier = Modifier.weight(1f),
                                    ) { Icon(Icons.Default.Build, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.build)) }
                                    OutlinedButton(
                                        onClick = { onAction(AndroidAction.INSTALL) }, enabled = !state.androidBuildRunning && state.androidApkInfo != null,
                                        modifier = Modifier.weight(1f),
                                    ) { Icon(Icons.Default.InstallMobile, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.install)) }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onAction(AndroidAction.RUN) }, enabled = !state.androidBuildRunning && state.androidApkInfo != null,
                                        modifier = Modifier.weight(1f),
                                    ) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.run)) }
                                    Button(
                                        onClick = { onAction(AndroidAction.BUILD_AND_RUN) },
                                        enabled = !state.androidBuildRunning && DevStack.ANDROID in state.installedDevStacks,
                                        modifier = Modifier.weight(1f),
                                    ) { Icon(Icons.Default.Launch, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.build_and_run)) }
                                }
                                if (state.androidBuildRunning) {
                                    OutlinedButton(onClick = onCancelBuild, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Stop, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.cancel_operation))
                                    }
                                }
                            }
                        }
                        if (state.androidBuildIssues.isNotEmpty()) {
                            item { Text(stringResource(R.string.build_issues), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                            items(state.androidBuildIssues) { rawIssue ->
                                val issue = rawIssue.localized(LocalContext.current)
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = issue.filePath != null) { onOpenIssue(issue) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(issue.title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                                        Text(issue.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                                        issue.suggestion?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)) }
                                        if (issue.filePath != null) Text("${issue.filePath}${issue.line?.let { ":$it" }.orEmpty()}", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        state.androidApkInfo?.let { apk ->
                            item {
                                Card {
                                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Android, null, tint = PocketGreen)
                                            Spacer(Modifier.width(8.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(apk.fileName, fontWeight = FontWeight.Bold)
                                                Text("${formatFileSize(apk.sizeBytes)} · ${apk.packageName ?: stringResource(R.string.unknown_package)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(if (apk.installedMatches) stringResource(R.string.installed) else stringResource(R.string.not_installed), fontSize = 10.sp)
                                        }
                                        if (apk.stale) {
                                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp)) {
                                                Text(stringResource(R.string.stale_apk_warning), Modifier.fillMaxWidth().padding(9.dp), fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                                            }
                                        }
                                        Text(
                                            stringResource(R.string.apk_version_info, apk.versionName ?: "—", apk.versionCode?.toString() ?: "—", apk.minSdk?.toString() ?: "—", apk.targetSdk?.toString() ?: "—"),
                                            fontSize = 11.sp,
                                        )
                                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = onShareApk) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.share)) }
                                            TextButton(onClick = onSaveApk) { Icon(Icons.Default.Download, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.save_copy)) }
                                            TextButton(onClick = { clipboard.setText(AnnotatedString(apk.path)) }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.copy_path)) }
                                            TextButton(onClick = onOpenAppDetails, enabled = apk.installed) { Icon(Icons.Default.Info, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.app_info)) }
                                            TextButton(onClick = onUninstallApp, enabled = apk.installed) { Icon(Icons.Default.Delete, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.uninstall)) }
                                        }
                                    }
                                }
                            }
                        }
                        if (state.androidBuildLog.isNotBlank()) {
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { showRawLog = !showRawLog }, modifier = Modifier.weight(1f)) {
                                        Text(stringResource(if (showRawLog) R.string.hide_build_details else R.string.show_build_details))
                                    }
                                    TextButton(onClick = { clipboard.setText(AnnotatedString(state.androidBuildLog)) }) {
                                        Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.copy_log))
                                    }
                                }
                                if (showRawLog) Surface(color = Color(0xFF11141A), shape = RoundedCornerShape(12.dp)) {
                                    SelectionContainer {
                                        Text(
                                            state.androidBuildLog,
                                            Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()).padding(12.dp),
                                            color = Color(0xFFD7DEE9), fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 14.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                AndroidDashboardSection.LOGCAT -> {
                    val logcat = state.androidLogcat
                    val filtered = remember(logcat.lines, logcat.minimumLevel, logcat.query) {
                        logcat.lines.filter { line ->
                            line.level.ordinal >= logcat.minimumLevel.ordinal &&
                                (logcat.query.isBlank() || line.text.contains(logcat.query, ignoreCase = true))
                        }
                    }
                    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!logcat.available) {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.logcat_access_required), fontWeight = FontWeight.Bold)
                                    Text(logcat.message ?: stringResource(R.string.logcat_access_description), fontSize = 12.sp)
                                    val command = MainViewModel.LOGCAT_GRANT_COMMAND
                                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
                                        Text(command, Modifier.fillMaxWidth().clickable { clipboard.setText(AnnotatedString(command)) }.padding(10.dp), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                    }
                                    Button(onClick = { clipboard.setText(AnnotatedString(command)) }) { Text(stringResource(R.string.copy_command)) }
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = logcat.query, onValueChange = onLogcatQuery,
                                    modifier = Modifier.weight(1f), singleLine = true,
                                    label = { Text(stringResource(R.string.search_logs)) },
                                )
                                IconButton(onClick = onToggleLogcatPause) { Icon(if (logcat.paused) Icons.Default.PlayArrow else Icons.Default.Pause, stringResource(if (logcat.paused) R.string.resume else R.string.pause)) }
                                IconButton(onClick = { clipboard.setText(AnnotatedString(filtered.joinToString("\n") { it.text })) }) {
                                    Icon(Icons.Default.ContentCopy, stringResource(R.string.copy_log))
                                }
                                IconButton(onClick = onClearLogcat) { Icon(Icons.Default.ClearAll, stringResource(R.string.clear)) }
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AndroidLogLevel.entries.forEach { level ->
                                    FilterChip(selected = logcat.minimumLevel == level, onClick = { onLogcatLevel(level) }, label = { Text(level.name.take(1)) })
                                }
                            }
                            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                items(filtered, key = { it.id }) { line ->
                                    Text(
                                        line.text,
                                        modifier = Modifier.fillMaxWidth().clickable(enabled = line.filePath != null) { onOpenLogLine(line) }.padding(vertical = 2.dp),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = when (line.level) {
                                            AndroidLogLevel.ERROR, AndroidLogLevel.FATAL -> MaterialTheme.colorScheme.error
                                            AndroidLogLevel.WARNING -> PocketOrange
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                AndroidDashboardSection.HEALTH -> {
                    LazyColumn(
                        Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.project_health), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                IconButton(onClick = onRefreshHealth, enabled = !state.androidHealthRunning) {
                                    if (state.androidHealthRunning) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    else Icon(Icons.Default.Refresh, stringResource(R.string.refresh))
                                }
                            }
                        }
                        items(state.androidHealthChecks, key = { it.id }) { check ->
                            AndroidHealthCheckCard(check, clipboard, onHealthFix)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfessionalAndroidOverview(
    state: AppUiState,
    liveElapsedSeconds: Int?,
    showRawLog: Boolean,
    onToggleRawLog: () -> Unit,
    onAction: (AndroidAction) -> Unit,
    onCancelBuild: () -> Unit,
    onInstallTools: () -> Unit,
    onOpenIssue: (AndroidBuildIssue) -> Unit,
) {
    val apk = state.androidApkInfo
    val toolsInstalled = DevStack.ANDROID in state.installedDevStacks
    val primaryAction = when {
        apk == null -> AndroidAction.BUILD
        apk.stale -> AndroidAction.BUILD_AND_RUN
        apk.installedMatches -> AndroidAction.RUN
        else -> AndroidAction.INSTALL
    }
    val primaryLabel = when (primaryAction) {
        AndroidAction.BUILD -> R.string.build
        AndroidAction.INSTALL -> R.string.install
        AndroidAction.RUN -> R.string.run_app
        else -> R.string.build_and_run
    }
    val statusTitle = when {
        state.androidBuildRunning -> androidStageLabel(state.androidBuildStage)
        state.androidBuildStage == AndroidBuildStage.FAILED -> stringResource(R.string.android_build_failed_title)
        apk == null -> stringResource(R.string.android_ready_to_build)
        apk.stale -> stringResource(R.string.android_ready_to_rebuild)
        apk.installedMatches -> stringResource(R.string.android_ready_to_run)
        else -> stringResource(R.string.android_ready_to_install)
    }
    val statusDescription = when {
        state.androidBuildRunning -> state.androidBuildMessage ?: androidStageLabel(state.androidBuildStage)
        apk == null -> stringResource(R.string.android_no_apk_description)
        apk.stale -> stringResource(R.string.android_source_changed_short)
        apk.installedMatches -> stringResource(R.string.android_build_current_installed)
        else -> stringResource(R.string.android_build_current_not_installed)
    }
    val elapsedSeconds = state.androidBuildStartedAtMillis?.let { start ->
        if (state.androidBuildRunning) liveElapsedSeconds?.toLong()
        else ((state.androidBuildFinishedAtMillis ?: start) - start).coerceAtLeast(0L) / 1_000L
    }
    val expectedBuildSeconds = state.androidBuildRecentDurationsMillis
        .sorted()
        .takeIf { it.isNotEmpty() }
        ?.let { durations -> durations[durations.size / 2] / 1_000L }
        ?.coerceAtLeast(1L)
    val estimateText = when {
        state.androidBuildRunning && expectedBuildSeconds != null -> {
            val remaining = (expectedBuildSeconds - (elapsedSeconds ?: 0L)).coerceAtLeast(0L)
            if (remaining > 0L) stringResource(R.string.android_estimated_remaining, formatDuration(remaining))
            else stringResource(R.string.android_finishing_build)
        }
        state.androidBuildRunning -> stringResource(R.string.android_estimating_build)
        primaryAction in setOf(AndroidAction.BUILD, AndroidAction.BUILD_AND_RUN) && expectedBuildSeconds != null ->
            stringResource(R.string.android_usually_takes, formatDuration(expectedBuildSeconds))
        else -> null
    }
    val buildSummary = when {
        state.androidBuildRunning -> stringResource(R.string.android_build_in_progress, formatDuration(elapsedSeconds ?: 0L))
        state.androidBuildStage == AndroidBuildStage.FAILED -> state.androidBuildMessage ?: stringResource(R.string.android_build_failed_title)
        state.androidBuildFinishedAtMillis != null -> stringResource(R.string.android_completed_in, formatDuration(elapsedSeconds ?: 0L))
        else -> stringResource(R.string.android_no_build_yet)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            color = when {
                                state.androidBuildStage == AndroidBuildStage.FAILED -> MaterialTheme.colorScheme.errorContainer
                                apk?.stale == true -> PocketOrange.copy(alpha = 0.18f)
                                else -> PocketGreen.copy(alpha = 0.18f)
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.androidBuildRunning) {
                                    CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                } else {
                                    Icon(
                                        if (state.androidBuildStage == AndroidBuildStage.FAILED || apk?.stale == true) Icons.Default.Warning else Icons.Default.Check,
                                        null,
                                        tint = if (state.androidBuildStage == AndroidBuildStage.FAILED) MaterialTheme.colorScheme.error else if (apk?.stale == true) PocketOrange else PocketGreen,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(statusTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(statusDescription, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            apk?.let {
                                Text(
                                    "${it.fileName} · ${formatFileSize(it.sizeBytes)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                )
                            }
                            estimateText?.let {
                                Text(it, color = PocketOrange, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    if (state.androidBuildRunning) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (!toolsInstalled) {
                        Button(onClick = onInstallTools, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                            Text(stringResource(R.string.install_android_tools))
                        }
                    } else if (state.androidBuildRunning) {
                        OutlinedButton(onClick = onCancelBuild, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                            Icon(Icons.Default.Stop, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.cancel_operation))
                        }
                    } else {
                        Button(
                            onClick = { onAction(primaryAction) },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(primaryLabel), fontWeight = FontWeight.SemiBold)
                        }
                        if (apk != null) {
                            TextButton(onClick = { onAction(AndroidAction.FORCE_BUILD) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text(stringResource(R.string.android_build_again))
                            }
                        }
                    }
                }
            }
        }

        if (state.androidBuildIssues.isNotEmpty()) {
            item { Text(stringResource(R.string.build_issues), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(state.androidBuildIssues) { rawIssue ->
                val issue = rawIssue.localized(LocalContext.current)
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = issue.filePath != null) { onOpenIssue(issue) },
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(issue.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(issue.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                        issue.suggestion?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)) }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp)) {
                AndroidDashboardSummaryRow(
                    icon = Icons.Default.Description,
                    title = stringResource(R.string.android_build_output),
                    subtitle = buildSummary,
                    trailing = stringResource(R.string.android_view),
                    tint = PocketOrange,
                    onClick = onToggleRawLog,
                )
            }
        }

        if (showRawLog) {
            item {
                Surface(color = Color(0xFF11141A), shape = RoundedCornerShape(16.dp)) {
                    SelectionContainer {
                        Text(
                            state.androidBuildLog.ifBlank { stringResource(R.string.android_no_build_output) },
                            Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                            color = Color(0xFFD7DEE9),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidDashboardSummaryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
        }
        trailing?.let {
            Text(it, color = PocketOrange, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AndroidHealthCheckCard(
    check: AndroidHealthCheck,
    clipboard: androidx.compose.ui.platform.ClipboardManager,
    onFix: (AndroidHealthFix) -> Unit,
) {
    val tint = when (check.status) {
        AndroidHealthStatus.PASSED -> PocketGreen
        AndroidHealthStatus.WARNING -> PocketOrange
        AndroidHealthStatus.FAILED -> MaterialTheme.colorScheme.error
        AndroidHealthStatus.RUNNING -> MaterialTheme.colorScheme.primary
    }
    Card {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (check.status == AndroidHealthStatus.PASSED) Icons.Default.Check else Icons.Default.Warning, null, tint = tint)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(check.title, fontWeight = FontWeight.SemiBold)
                Text(check.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (check.fix != AndroidHealthFix.NONE) {
                TextButton(onClick = {
                    if (check.fix == AndroidHealthFix.COPY_LOGCAT_COMMAND) clipboard.setText(AnnotatedString(MainViewModel.LOGCAT_GRANT_COMMAND))
                    else onFix(check.fix)
                }) { Text(stringResource(if (check.fix == AndroidHealthFix.COPY_LOGCAT_COMMAND) R.string.copy_command else R.string.fix)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileViewerScreen(
    file: OpenedFileState,
    editingAllowed: Boolean,
    onClose: () -> Unit,
    onBeginEdit: () -> Unit,
    onDraftChange: (String) -> Unit,
    onCancelEdit: () -> Unit,
    onSave: () -> Unit,
    onReload: () -> Unit,
    onDismissConflict: () -> Unit,
) {
    val fileName = file.path.substringAfterLast('/')
    val ext = fileName.substringAfterLast('.', "")
    val isMarkdown = ext == "md"
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showFind by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var editorValue by remember(file.path, file.editing) { mutableStateOf(TextFieldValue(file.draft)) }
    var undoHistory by remember(file.path, file.editing) { mutableStateOf(emptyList<TextFieldValue>()) }
    var redoHistory by remember(file.path, file.editing) { mutableStateOf(emptyList<TextFieldValue>()) }
    val matches = remember(editorValue.text, findQuery) {
        if (findQuery.isBlank()) emptyList() else buildList {
            var start = 0
            while (start <= editorValue.text.length - findQuery.length) {
                val index = editorValue.text.indexOf(findQuery, start, ignoreCase = true)
                if (index < 0) break
                add(index)
                start = index + findQuery.length.coerceAtLeast(1)
            }
        }
    }
    val currentMatch = matches.indexOfFirst { it >= editorValue.selection.start }.let { if (it < 0 && matches.isNotEmpty()) 0 else it }

    fun leaveEditor() {
        if (file.dirty) showUnsavedDialog = true else onCancelEdit()
    }

    BackHandler {
        if (file.editing) leaveEditor() else onClose()
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text(stringResource(R.string.unsaved_changes)) },
            text = { Text(stringResource(R.string.unsaved_changes_description)) },
            confirmButton = {
                TextButton(onClick = { showUnsavedDialog = false; onSave() }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showUnsavedDialog = false; onCancelEdit() }) { Text(stringResource(R.string.discard)) }
                    TextButton(onClick = { showUnsavedDialog = false }) { Text(stringResource(R.string.keep_editing)) }
                }
            },
        )
    }

    if (file.conflict) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.file_changed_title)) },
            text = { Text(stringResource(R.string.file_changed_description)) },
            confirmButton = { TextButton(onClick = onReload) { Text(stringResource(R.string.reload)) } },
            dismissButton = { TextButton(onClick = onDismissConflict) { Text(stringResource(R.string.cancel)) } },
        )
    }

    // Code palette follows the app theme (light or dark) instead of a fixed dark scheme.
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val codeBackground = if (darkTheme) Color(0xFF0D1117) else MaterialTheme.colorScheme.surface
    val codeText = if (darkTheme) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface
    val gutterText = if (darkTheme) Color(0xFF6E7681) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val toolbarBackground = if (darkTheme) Color(0xFF161B22) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(fileName, fontWeight = FontWeight.SemiBold)
                        Text(file.path, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (file.editing) leaveEditor() else onClose() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.close_file))
                    }
                },
                actions = {
                    if (file.editing) {
                        TextButton(onClick = ::leaveEditor, enabled = !file.saving) { Text(stringResource(R.string.cancel)) }
                        IconButton(onClick = onSave, enabled = file.dirty && !file.saving && editingAllowed) {
                            if (file.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Default.Save, stringResource(R.string.save_file))
                        }
                    } else if (file.content != null) {
                        // Empty files (e.g. just created) can still be edited; there is just nothing to copy.
                        if (file.content.isNotEmpty()) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(file.content))
                                copied = true
                                scope.launch { delay(2000); copied = false }
                            }) {
                                Icon(
                                    if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    stringResource(R.string.copy_file_contents),
                                    tint = if (copied) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (file.readOnlyReason == null) {
                            IconButton(onClick = onBeginEdit, enabled = editingAllowed) {
                                Icon(Icons.Default.Edit, stringResource(R.string.edit_file))
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                file.loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PocketOrange)
                    }
                }
                file.content == null -> {
                    val reason = when (file.readOnlyReason) {
                        FileReadOnlyReason.BINARY -> R.string.file_binary_description
                        FileReadOnlyReason.INVALID_UTF8 -> R.string.file_invalid_utf8_description
                        FileReadOnlyReason.UNSAFE -> R.string.file_unsafe_description
                        else -> R.string.file_could_not_read
                    }
                    EmptyState(Icons.Default.Description, stringResource(R.string.no_content), stringResource(reason))
                }
                file.editing -> {
                    val vertical = rememberScrollState()
                    val horizontal = rememberScrollState()
                    Column(Modifier.fillMaxSize().background(codeBackground)) {
                        CompositionLocalProvider(LocalContentColor provides codeText) {
                        Row(
                            Modifier.fillMaxWidth().background(toolbarBackground).padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    val previous = undoHistory.lastOrNull() ?: return@IconButton
                                    undoHistory = undoHistory.dropLast(1)
                                    redoHistory = (redoHistory + editorValue).takeLast(50)
                                    editorValue = previous
                                    onDraftChange(previous.text)
                                },
                                enabled = undoHistory.isNotEmpty(),
                            ) { Icon(Icons.Default.Undo, stringResource(R.string.undo)) }
                            IconButton(
                                onClick = {
                                    val next = redoHistory.lastOrNull() ?: return@IconButton
                                    redoHistory = redoHistory.dropLast(1)
                                    undoHistory = (undoHistory + editorValue).takeLast(50)
                                    editorValue = next
                                    onDraftChange(next.text)
                                },
                                enabled = redoHistory.isNotEmpty(),
                            ) { Icon(Icons.Default.Redo, stringResource(R.string.redo)) }
                            IconButton(onClick = { showFind = !showFind }) {
                                Icon(Icons.Default.Search, stringResource(R.string.find_in_file))
                            }
                            Text(
                                if (file.dirty) stringResource(R.string.unsaved) else stringResource(R.string.saved),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }
                        if (showFind) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = findQuery,
                                    onValueChange = { findQuery = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.find)) },
                                )
                                Text(
                                    if (matches.isEmpty()) "0/0" else "${currentMatch + 1}/${matches.size}",
                                    Modifier.padding(horizontal = 8.dp),
                                    fontSize = 12.sp,
                                    color = codeText,
                                )
                                IconButton(onClick = {
                                    if (matches.isNotEmpty()) {
                                        val index = if (currentMatch <= 0) matches.lastIndex else currentMatch - 1
                                        editorValue = editorValue.copy(selection = TextRange(matches[index], matches[index] + findQuery.length))
                                    }
                                }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.previous_match)) }
                                IconButton(onClick = {
                                    if (matches.isNotEmpty()) {
                                        val index = if (currentMatch >= matches.lastIndex) 0 else currentMatch + 1
                                        editorValue = editorValue.copy(selection = TextRange(matches[index], matches[index] + findQuery.length))
                                    }
                                }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.next_match)) }
                            }
                        }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            Modifier.fillMaxSize().verticalScroll(vertical),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                (1..editorValue.text.count { it == '\n' } + 1).joinToString("\n"),
                                modifier = Modifier.width(48.dp).padding(horizontal = 8.dp, vertical = 10.dp),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = gutterText,
                                textAlign = TextAlign.End,
                            )
                            BasicTextField(
                                value = editorValue,
                                onValueChange = { next ->
                                    if (next.text != editorValue.text) {
                                        undoHistory = (undoHistory + editorValue).takeLast(50)
                                        redoHistory = emptyList()
                                    }
                                    editorValue = next
                                    onDraftChange(next.text)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(horizontal)
                                    .widthIn(min = 720.dp)
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = codeText,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                visualTransformation = remember(fileName, darkTheme) {
                                    codeHighlightTransformation(
                                        CodeLanguage.fromFileName(fileName),
                                        if (darkTheme) CodePalette.Dark else CodePalette.Light,
                                    )
                                },
                            )
                        }
                    }
                }
                isMarkdown -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item { MarkdownText(markdown = file.content, color = MaterialTheme.colorScheme.onSurface) }
                    }
                }
                else -> {
                    // Code / plain-text viewer
                    val codeListState = rememberLazyListState()
                    val targetIndex = file.targetLine?.minus(1)?.coerceAtLeast(0)
                    LaunchedEffect(file.path, targetIndex) {
                        if (targetIndex != null) codeListState.scrollToItem(targetIndex)
                    }
                    val lines = remember(file.content) { file.content.lines() }
                    val highlightedLines = remember(file.content, fileName, darkTheme) {
                        runCatching {
                            highlightCode(
                                lines,
                                CodeLanguage.fromFileName(fileName),
                                if (darkTheme) CodePalette.Dark else CodePalette.Light,
                            )
                        }.getOrNull()
                    }
                    LazyColumn(
                        state = codeListState,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .background(codeBackground),
                    ) {
                        items(lines.size) { idx ->
                            val isTargetLine = idx == targetIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isTargetLine) PocketOrange.copy(alpha = 0.18f) else Color.Transparent)
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    modifier = Modifier
                                        .width(42.dp)
                                        .padding(start = 8.dp, end = 6.dp),
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = gutterText,
                                    textAlign = TextAlign.End,
                                )
                                Text(
                                    text = highlightedLines?.getOrNull(idx) ?: AnnotatedString(lines[idx]),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = codeText,
                                )
                            }
                        }
                    }
                }
            }
            if (!file.editing && file.readOnlyReason == FileReadOnlyReason.TOO_LARGE) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.file_too_large_description), Modifier.padding(12.dp), fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FilesTab(
    files: List<WorkspaceEntry>,
    loading: Boolean,
    suggestedProjectRoot: String?,
    onRefresh: () -> Unit,
    onLoadDirectory: (String) -> Unit,
    onOpenFile: (WorkspaceEntry) -> Unit,
    onUseSuggestedProjectRoot: () -> Unit,
    selectionMode: Boolean,
    exportSelection: ExportSelection,
    exportRunning: Boolean,
    exportEnabled: Boolean,
    onEnterSelection: () -> Unit,
    onCancelSelection: () -> Unit,
    onToggleSelection: (WorkspaceEntry) -> Unit,
    onSelectAll: () -> Unit,
    onDownloadSelection: () -> Unit,
    fileOpsEnabled: Boolean = false,
    onCreateEntry: (parentPath: String, name: String, isDirectory: Boolean) -> Unit = { _, _, _ -> },
    onRenameEntry: (path: String, newName: String) -> Unit = { _, _ -> },
    onDeleteEntry: (path: String) -> Unit = {},
    onUploadInto: (parentPath: String) -> Unit = {},
    onShareFile: (path: String) -> Unit = {},
    onSaveFileCopy: (path: String) -> Unit = {},
    gitRepository: Boolean = false,
    gitStatus: Map<String, com.jarves.mh.runtime.WorkspaceGitStatus> = emptyMap(),
    onReviewGitDiff: (String) -> Unit = {},
    gitEnabled: Boolean = false,
    onCommitAndPush: (message: String) -> Unit = {},
    onReaTarget: (String) -> ReaTarget?,
    project: Project? = null,
) {
    var expandedDirectories by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showRea by remember { mutableStateOf(false) }
    var reaTarget by remember { mutableStateOf<ReaTarget?>(null) }
    if (showRea) ReaWorkspace(reaTarget) { showRea = false }
    var previewChatMedia by remember { mutableStateOf<Triple<WorkspaceEntry, File, String>?>(null) }
    previewChatMedia?.let { (mediaEntry, mediaFile, mediaKind) ->
        ChatMediaPreviewDialog(
            entry = mediaEntry,
            file = mediaFile,
            mediaKind = mediaKind,
            onDismiss = { previewChatMedia = null },
            onGoToChat = {
                previewChatMedia = null
                onOpenFile(mediaEntry)
            },
        )
    }
    var showCommitDialog by remember { mutableStateOf(false) }
    if (showCommitDialog) {
        var commitMessage by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCommitDialog = false },
            title = { Text(stringResource(R.string.git_commit_push_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.git_commit_push_description), fontSize = 13.sp)
                    OutlinedTextField(
                        value = commitMessage,
                        onValueChange = { commitMessage = it },
                        label = { Text(stringResource(R.string.git_commit_message)) },
                        placeholder = { Text(stringResource(R.string.git_default_commit_message)) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCommitDialog = false
                    onCommitAndPush(commitMessage)
                }) { Text(stringResource(R.string.git_commit_push_action)) }
            },
            dismissButton = {
                TextButton(onClick = { showCommitDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    var nameDialog by remember { mutableStateOf<FileNameDialog?>(null) }
    var deleteTarget by remember { mutableStateOf<WorkspaceEntry?>(null) }
    var rootMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(files.map { it.path }) {
        val directories = files.asSequence().filter { it.isDirectory }.map { it.path }.toSet()
        expandedDirectories = expandedDirectories.filter { it in directories }
    }
    val expandedSet = expandedDirectories.toSet()
    val visibleFiles = files.filter { entry ->
        val segments = entry.path.split('/')
        segments.size == 1 || (1 until segments.size).all { depth ->
            segments.take(depth).joinToString("/") in expandedSet
        }
    }
    fun selectionState(entry: WorkspaceEntry): ToggleableState {
        if (!entry.isDirectory) return if (exportSelection.includes(entry.path)) ToggleableState.On else ToggleableState.Off
        val descendants = files.filter { it.path == entry.path || it.path.startsWith("${entry.path}/") }
        val selected = descendants.count { exportSelection.includes(it.path) }
        return when {
            selected == 0 -> ToggleableState.Off
            selected == descendants.size -> ToggleableState.On
            else -> ToggleableState.Indeterminate
        }
    }
    val hasSelection = files.any { !it.isDirectory && exportSelection.includes(it.path) } ||
        files.any { it.isDirectory && selectionState(it) != ToggleableState.Off }

    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(if (selectionMode) R.string.select_files else R.string.workspace_files),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (selectionMode) {
                        TextButton(onClick = onSelectAll) { Text(stringResource(R.string.select_all), fontSize = 11.sp) }
                        TextButton(onClick = onCancelSelection, enabled = !exportRunning) { Text(stringResource(R.string.cancel), fontSize = 11.sp) }
                    } else if (expandedDirectories.isNotEmpty()) {
                        TextButton(onClick = { expandedDirectories = emptyList() }) {
                            Icon(Icons.Default.KeyboardArrowUp, null, Modifier.size(17.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.collapse_all), fontSize = 11.sp)
                        }
                    }
                    if (!selectionMode && gitRepository) {
                        IconButton(onClick = { showCommitDialog = true }, enabled = gitEnabled) {
                            Icon(Icons.Default.CloudUpload, stringResource(R.string.git_commit_push_title))
                        }
                    }
                    if (!selectionMode) {
                        Box {
                            IconButton(onClick = { rootMenuOpen = true }, enabled = fileOpsEnabled) {
                                Icon(Icons.Default.Add, stringResource(R.string.fm_new))
                            }
                            DropdownMenu(expanded = rootMenuOpen, onDismissRequest = { rootMenuOpen = false }) {
                                FolderActionItems(
                                    onNewFile = { rootMenuOpen = false; nameDialog = FileNameDialog.Create("", isDirectory = false) },
                                    onNewFolder = { rootMenuOpen = false; nameDialog = FileNameDialog.Create("", isDirectory = true) },
                                    onUpload = { rootMenuOpen = false; onUploadInto("") },
                                )
                            }
                        }
                    }
                    if (!selectionMode && !loading && files.any { !it.isDirectory }) {
                        IconButton(onClick = onEnterSelection, enabled = exportEnabled) {
                            Icon(Icons.Default.Download, stringResource(R.string.export_project_zip))
                        }
                    }
                    if (loading) {
                        CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, stringResource(R.string.ws_refresh_files)) }
                    }
                }
            }
            if (!selectionMode) {
                TextButton(onClick = { reaTarget = null; showRea = true }) {
                    Icon(Icons.Default.Search, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.rea_analyze))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (suggestedProjectRoot != null) {
            item(key = "suggested-project-root") {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.ws_project_folder_detected), fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.ws_use_project_root_desc, suggestedProjectRoot),
                            fontSize = 13.sp,
                        )
                        Button(onClick = onUseSuggestedProjectRoot, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.ws_use_project_root, suggestedProjectRoot))
                        }
                    }
                }
            }
        }
        if (!loading && files.isEmpty()) {
            item { EmptyState(Icons.Default.Folder, stringResource(R.string.workspace_no_files), stringResource(R.string.workspace_no_files_description)) }
        }
        items(visibleFiles, key = { it.path }) { entry ->
            var entryMenuOpen by remember { mutableStateOf(false) }
            val filesCtx = LocalContext.current
            val ext = remember(entry.name) { entry.name.substringAfterLast('.', "").lowercase() }
            val isImageFile = !entry.isDirectory && ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
            val isVideoFile = !entry.isDirectory && ext in setOf("mp4", "mov", "mkv", "webm", "3gp", "avi")
            val isAudioFile = !entry.isDirectory && ext in setOf("m4a", "mp3", "wav", "ogg", "aac", "opus", "amr")
            val resolvedFile = remember(project?.id, project?.rootPath, entry.path, isImageFile, isVideoFile, isAudioFile) {
                if (project != null && (isImageFile || isVideoFile || isAudioFile)) {
                    val base = File(filesCtx.filesDir, "workspaces/${project.id}")
                    val root = if (project.rootPath.isBlank()) base else File(base, project.rootPath)
                    File(root, entry.path).takeIf { it.isFile }
                } else null
            }
            val playbackKey = "files:${project?.id.orEmpty()}:${entry.path}"
            val isAudioActive = isAudioFile && InlineAudioPlaybackManager.activeKey == playbackKey
            val isAudioPlaying = isAudioActive && InlineAudioPlaybackManager.isPlaying
            LaunchedEffect(isAudioPlaying) {
                while (isAudioPlaying) {
                    InlineAudioPlaybackManager.pollPosition()
                    kotlinx.coroutines.delay(200)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onLongClick = { if (!selectionMode && fileOpsEnabled) entryMenuOpen = true },
                    ) {
                        if (selectionMode) {
                            onToggleSelection(entry)
                        } else if (entry.isDirectory) {
                            if (entry.path !in expandedSet) onLoadDirectory(entry.path)
                            expandedDirectories = if (entry.path in expandedSet) {
                                expandedDirectories.filterNot { it == entry.path || it.startsWith("${entry.path}/") }
                            } else {
                                expandedDirectories + entry.path
                            }
                        } else {
                            val normPath = entry.path.replace('\\', '/').trimStart('/')
                            val isInChatFolder = normPath.startsWith("Chat/")
                            val mediaKind = when {
                                isImageFile -> "image"
                                isVideoFile -> "video"
                                isAudioFile -> "audio"
                                else -> null
                            }
                            if (isInChatFolder && resolvedFile != null && mediaKind != null) {
                                previewChatMedia = Triple(entry, resolvedFile, mediaKind)
                            } else {
                                onOpenFile(entry)
                            }
                        }
                    }
                    .padding(start = (entry.depth * 20).dp)
                    .padding(vertical = if (isImageFile || isVideoFile) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectionMode) {
                    if (entry.isDirectory) {
                        TriStateCheckbox(
                            state = selectionState(entry),
                            onClick = { onToggleSelection(entry) },
                        )
                    } else {
                        Checkbox(
                            checked = exportSelection.includes(entry.path),
                            onCheckedChange = { onToggleSelection(entry) },
                        )
                    }
                    Spacer(Modifier.width(2.dp))
                }
                if (entry.isDirectory) {
                    Icon(
                        if (entry.path in expandedSet) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        stringResource(if (entry.path in expandedSet) R.string.collapse_folder else R.string.expand_folder),
                        Modifier.size(28.dp).clickable {
                            if (entry.path !in expandedSet) onLoadDirectory(entry.path)
                            expandedDirectories = if (entry.path in expandedSet) {
                                expandedDirectories.filterNot { it == entry.path || it.startsWith("${entry.path}/") }
                            } else expandedDirectories + entry.path
                        }.padding(5.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(5.dp))
                }
                when {
                    resolvedFile != null && isImageFile -> {
                        FilesMediaThumbnail(file = resolvedFile, isVideo = false)
                    }
                    resolvedFile != null && isVideoFile -> {
                        FilesMediaThumbnail(file = resolvedFile, isVideo = true)
                    }
                    resolvedFile != null && isAudioFile -> {
                        Surface(
                            shape = CircleShape,
                            color = if (isAudioPlaying) PocketOrange else PocketOrange.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable {
                                    InlineAudioPlaybackManager.toggle(playbackKey, resolvedFile) {
                                        Toast.makeText(filesCtx, "Could not play audio", Toast.LENGTH_SHORT).show()
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isAudioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isAudioPlaying) "Pause" else "Play",
                                    tint = if (isAudioPlaying) Color(0xFF1F1105) else PocketOrange,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    else -> {
                        Icon(
                            if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                            null,
                            tint = if (entry.isDirectory) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (entry.isDirectory) "${entry.name} (${entry.childCount?.toString() ?: "…"})" else entry.name,
                        color = if (!entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isAudioActive) {
                        val total = InlineAudioPlaybackManager.durationMs.coerceAtLeast(1)
                        val pos = InlineAudioPlaybackManager.positionMs.coerceIn(0, total)
                        val fraction = (pos.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            color = PocketOrange,
                            trackColor = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${formatAudioClock(pos)} / ${formatAudioClock(total)}",
                            fontSize = 10.sp,
                            color = PocketOrange,
                        )
                    }
                }
                if (!entry.isDirectory) {
                    gitStatus[entry.path]?.let { WorkspaceGitBadge(it) }
                    Spacer(Modifier.width(8.dp))
                    Text(formatFileSize(entry.sizeBytes), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!selectionMode) {
                    Box {
                        IconButton(
                            onClick = { entryMenuOpen = true },
                            enabled = fileOpsEnabled,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                stringResource(R.string.fm_more_actions, entry.name),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(expanded = entryMenuOpen, onDismissRequest = { entryMenuOpen = false }) {
                            if (entry.isDirectory) {
                                FolderActionItems(
                                    onNewFile = { entryMenuOpen = false; nameDialog = FileNameDialog.Create(entry.path, isDirectory = false) },
                                    onNewFolder = { entryMenuOpen = false; nameDialog = FileNameDialog.Create(entry.path, isDirectory = true) },
                                    onUpload = { entryMenuOpen = false; onUploadInto(entry.path) },
                                )
                            } else {
                                if (gitStatus.containsKey(entry.path)) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.ws_git_view_diff)) },
                                        leadingIcon = { Icon(Icons.Default.Code, null) },
                                        onClick = { entryMenuOpen = false; onReviewGitDiff(entry.path) },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.rea_analyze)) },
                                    leadingIcon = { Icon(Icons.Default.Search, null) },
                                    onClick = {
                                        entryMenuOpen = false
                                        reaTarget = onReaTarget(entry.path)
                                        showRea = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.fm_share)) },
                                    leadingIcon = { Icon(Icons.Default.Share, null) },
                                    onClick = { entryMenuOpen = false; onShareFile(entry.path) },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.fm_save_copy)) },
                                    leadingIcon = { Icon(Icons.Default.Download, null) },
                                    onClick = { entryMenuOpen = false; onSaveFileCopy(entry.path) },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.fm_rename)) },
                                leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null) },
                                onClick = { entryMenuOpen = false; nameDialog = FileNameDialog.Rename(entry.path, entry.name) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.fm_delete), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { entryMenuOpen = false; deleteTarget = entry },
                            )
                        }
                    }
                }
            }
            if (!entry.isDirectory) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), modifier = Modifier.padding(start = (entry.depth * 20 + 42).dp))
            }
        }
        if (selectionMode) {
            item(key = "download-selection") {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onDownloadSelection,
                    enabled = hasSelection && !exportRunning && exportEnabled,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                ) {
                    if (exportRunning) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Download, null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (exportRunning) R.string.creating_zip else R.string.download_zip))
                }
            }
        }
    }

    nameDialog?.let { dialog ->
        var name by remember(dialog) {
            val initial = (dialog as? FileNameDialog.Rename)?.currentName.orEmpty()
            // Preselect the stem so typing replaces the name but keeps the extension.
            mutableStateOf(TextFieldValue(initial, TextRange(0, initial.substringBeforeLast('.', initial).length)))
        }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(dialog) { focusRequester.requestFocus() }
        val title = when (dialog) {
            is FileNameDialog.Create -> stringResource(if (dialog.isDirectory) R.string.fm_new_folder else R.string.fm_new_file)
            is FileNameDialog.Rename -> stringResource(R.string.fm_rename)
        }
        val confirm = {
            when (dialog) {
                is FileNameDialog.Create -> onCreateEntry(dialog.parentPath, name.text, dialog.isDirectory)
                is FileNameDialog.Rename -> onRenameEntry(dialog.path, name.text)
            }
            nameDialog = null
        }
        AlertDialog(
            onDismissRequest = { nameDialog = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val parent = when (dialog) {
                        is FileNameDialog.Create -> dialog.parentPath
                        is FileNameDialog.Rename -> dialog.path.substringBeforeLast('/', "")
                    }
                    Text(
                        "/" + parent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.fm_name)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (name.text.isNotBlank()) confirm() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = confirm, enabled = name.text.isNotBlank()) {
                    Text(stringResource(if (dialog is FileNameDialog.Rename) R.string.fm_rename else R.string.fm_create))
                }
            },
            dismissButton = { TextButton(onClick = { nameDialog = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.fm_delete_title, entry.name)) },
            text = { Text(stringResource(if (entry.isDirectory) R.string.fm_delete_folder_desc else R.string.fm_delete_file_desc)) },
            confirmButton = {
                TextButton(onClick = { onDeleteEntry(entry.path); deleteTarget = null }) {
                    Text(stringResource(R.string.fm_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

private sealed interface FileNameDialog {
    data class Create(val parentPath: String, val isDirectory: Boolean) : FileNameDialog
    data class Rename(val path: String, val currentName: String) : FileNameDialog
}

@Composable
private fun FolderActionItems(onNewFile: () -> Unit, onNewFolder: () -> Unit, onUpload: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.fm_new_file)) },
        leadingIcon = { Icon(Icons.Default.NoteAdd, null) },
        onClick = onNewFile,
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.fm_new_folder)) },
        leadingIcon = { Icon(Icons.Default.CreateNewFolder, null) },
        onClick = onNewFolder,
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.fm_upload_here)) },
        leadingIcon = { Icon(Icons.Default.Upload, null) },
        onClick = onUpload,
    )
}

/** Creates an empty file in the app cache for the camera app to write into, shared via FileProvider. */
private fun createCameraPhotoUri(context: Context): Uri {
    val folder = File(context.cacheDir, "camera").apply { mkdirs() }
    // Photos are copied into the project as attachments, so older captures are no longer needed.
    val staleBefore = System.currentTimeMillis() - 60 * 60 * 1000L
    folder.listFiles()?.filter { it.lastModified() < staleBefore }?.forEach { it.delete() }
    val file = File(folder, "photo-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

/**
 * Matches `/model`, `/models`, or `/model <filter>` (case-insensitive) in the chat composer.
 * Returns the filter string (empty if none), or null if the draft is not a `/model` command.
 */
private fun slashAntigravityModelQuery(draft: String): String? {
    val trimmed = draft.trimStart()
    if (!trimmed.startsWith('/')) return null
    val match = Regex("^/(models?)(?:\\s+(.*))?$", RegexOption.IGNORE_CASE).matchEntire(trimmed.trimEnd())
        ?: return null
    return match.groupValues.getOrNull(2).orEmpty().trim()
}

@Composable
internal fun AntigravitySlashModelPicker(
    models: List<String>,
    selectedModel: String,
    query: String,
    loading: Boolean,
    signedIn: Boolean,
    onRefresh: () -> Unit,
    onChoose: (String) -> Unit,
    onClose: () -> Unit,
) {
    LaunchedEffect(signedIn) {
        if (signedIn && !loading) onRefresh()
    }
    val filtered = remember(models, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) models
        else models.filter { id ->
            id.lowercase(Locale.ROOT).contains(q) ||
                formatAntigravityModelName(id).lowercase(Locale.ROOT).contains(q)
        }
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        "Antigravity Models (${models.size})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                    Text(
                        when {
                            !signedIn -> "Sign in to Antigravity in Settings to load account models"
                            loading -> "Refreshing models from your account…"
                            query.isNotBlank() -> "Filtered by \"$query\""
                            else -> "Tap a model to switch instantly"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = signedIn && !loading,
                    modifier = Modifier.size(32.dp),
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh models", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(6.dp))
            when {
                !signedIn && models.isEmpty() -> {
                    Text(
                        "Not signed in. Open Settings → Coding agent to sign in with your account.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                }
                loading && models.isEmpty() -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Loading models from your account…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                filtered.isEmpty() -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            if (models.isEmpty()) "No models loaded yet." else "No models match \"$query\".",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (signedIn && !loading) {
                            TextButton(onClick = onRefresh) { Text("Refresh") }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filtered, key = { it }) { modelId ->
                            val isSelected = modelId == selectedModel
                            val tier = formatAntigravityModelTier(modelId)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onChoose(modelId) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                formatAntigravityModelName(modelId),
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (tier.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                ) {
                                                    Text(
                                                        tier,
                                                        fontSize = 9.sp,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            modelId,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatTab(
    messages: List<ChatMessage>,
    approval: ToolRequest?,
    liveProcess: List<ActivityItem>,
    isRunning: Boolean,
    onSend: (String, String?) -> Unit,
    onStop: () -> Unit,
    onApproval: (Boolean) -> Unit,
    listState: LazyListState,
    taskStartedAtMillis: Long?,
    taskFinishedAtMillis: Long?,
    thinkingActive: Boolean,
    agentKind: AgentKind,
    installedAgents: Set<AgentKind> = emptySet(),
    onSwitchAgent: ((AgentKind) -> Unit)? = null,
    bottomMenuOpen: Boolean = false,
    onToggleBottomMenu: (() -> Unit)? = null,
    pendingAttachments: List<ChatAttachment>,
    onAttach: () -> Unit,
    onPickPhotos: () -> Unit = onAttach,
    onUploadLocal: () -> Unit = onAttach,
    allProjects: List<Project> = emptyList(),
    onShareChatToNewProject: (String, Boolean) -> Unit = { _, _ -> },
    onShareChatToProject: (String, Boolean) -> Unit = { _, _ -> },
    onAddAttachments: (List<Uri>) -> Unit = {},
    onAddRecordedAudio: (File) -> Unit = {},
    pendingSharedPrompt: String? = null,
    onConsumeSharedPrompt: () -> Unit = {},
    onRemoveAttachment: (String) -> Unit,
    onMoveAttachment: (String, Int) -> Unit = { _, _ -> },
    onAddNotebookFiles: (List<File>) -> Unit = {},
    onDeliverNotebookText: (String) -> Unit = {},
    showSearchBar: Boolean = false,
    onCloseSearchBar: () -> Unit = {},
    onOpenAttachment: (ChatAttachment) -> Unit,
    onCropAttachment: (ChatAttachment, NormalizedCropRect, Boolean, (ChatAttachment?) -> Unit) -> Unit = { _, _, _, cb -> cb(null) },
    onSaveAttachmentCopy: (ChatAttachment, Uri) -> Unit = { _, _ -> },
    onToggleMessageSaved: (String) -> Unit = {},
    pinnedChatFolders: List<String> = emptyList(),
    onPinMessageToFolder: (String, String?) -> Unit = { _, _ -> },
    onUnpinMessage: (String) -> Unit = {},
    onDeletePinFolder: (String) -> Unit = {},
    savedFolders: List<String> = emptyList(),
    savedMessagesInProject: List<SavedMessageEntry> = emptyList(),
    onSaveMessageToFolder: (String, String) -> Unit = { _, _ -> },
    onRemoveMessageFromSaved: (String) -> Unit = {},
    onOpenSavedFolders: () -> Unit = {},
    pendingJumpMessageId: String? = null,
    onClearPendingJumpMessage: () -> Unit = {},
    onDeleteMessage: (String) -> Unit = {},
    onEditMessage: (String, String) -> Unit = { _, _ -> },
    onReloadMessage: (String) -> Unit = {},
    onRunInTerminal: (String) -> Unit,
    project: Project? = null,
    onTakePhoto: () -> Unit = {},
    selectedSkill: String? = null,
    skillProjectId: String? = null,
    onSelectSkill: (String) -> Unit = {},
    onClearSkill: () -> Unit = {},
    queuedFollowUps: List<QueuedFollowUp> = emptyList(),
    onSteerFollowUp: (String) -> Unit = {},
    onRemoveFollowUp: (String) -> Unit = {},
    onMoveFollowUpToNote: (String) -> Unit = {},
    transcribingFollowUpIds: Set<String> = emptySet(),
    onEnsureFollowUpSummary: (String) -> Unit = {},
    backgroundRunningChatTitle: String? = null,
    onOpenBackgroundChat: () -> Unit = {},
    onSelectAgent: (AgentKind) -> Unit = {},
    modelLabel: String = "",
    antigravityModels: List<String> = emptyList(),
    antigravityModelsLoading: Boolean = false,
    antigravitySignedIn: Boolean = false,
    onSelectAntigravityModel: (String) -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    freeLlmModels: List<String> = listOf("auto", "fusion"),
    freeLlmOtherModels: List<String> = emptyList(),
    freeLlmModelsLoading: Boolean = false,
    onSelectFreeLlmModel: (String) -> Unit = {},
    onRefreshFreeLlmModels: () -> Unit = {},
    onSelectChatGptModel: (String) -> Unit = {},
    permissionMode: AgentPermissionMode = AgentPermissionMode.AUTO,
    onSelectPermissionMode: (AgentPermissionMode) -> Unit = {},
    readOnly: Boolean = false,
    readOnlyBlocked: Boolean = false,
    onContinueHere: () -> Unit = {},
) {
    val chatAgeContext = LocalContext.current
    val chatPrefs = remember(chatAgeContext) { com.jarves.mh.data.AppPreferences(chatAgeContext) }
    var chatAgePalette by remember {
        val (t, y, o) = chatPrefs.loadChatAgeColors()
        val bg = chatPrefs.loadChatBackgroundColor()
        mutableStateOf(
            ChatAgePalette(
                today = Color(t.toInt()),
                yesterday = Color(y.toInt()),
                older = Color(o.toInt()),
                background = bg?.let { Color(it.toInt()) },
            ),
        )
    }
    val view = LocalView.current
    val promptState = rememberTextFieldState()
    val draftContext = LocalContext.current
    val draftPrefs = remember(draftContext) { draftContext.getSharedPreferences("mh_chat_drafts", Context.MODE_PRIVATE) }
    val draftKey = remember(project?.id) { "draft_${project?.id.orEmpty()}" }
    LaunchedEffect(draftKey) {
        val savedDraft = draftPrefs.getString(draftKey, "").orEmpty()
        if (savedDraft.isNotEmpty() && promptState.text.isEmpty()) {
            promptState.setTextAndPlaceCursorAtEnd(savedDraft)
        }
    }
    LaunchedEffect(promptState.text.toString(), draftKey) {
        val currentDraft = promptState.text.toString()
        if (currentDraft.isEmpty()) {
            draftPrefs.edit().remove(draftKey).apply()
        } else {
            draftPrefs.edit().putString(draftKey, currentDraft).apply()
        }
    }
    LaunchedEffect(pendingSharedPrompt) {
        val incoming = pendingSharedPrompt?.trim()
        if (!incoming.isNullOrBlank()) {
            val currentText = promptState.text.toString()
            val merged = if (currentText.isBlank()) incoming else "$currentText\n$incoming"
            promptState.setTextAndPlaceCursorAtEnd(merged)
            onConsumeSharedPrompt()
        }
    }
    val prompt = promptState.text.toString()
    val chatScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var previewAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var previewIsPending by remember { mutableStateOf(false) }
    var pendingPagerIndex by remember { mutableStateOf<Int?>(null) }
    var messagePagerState by remember { mutableStateOf<Pair<List<ChatAttachment>, Int>?>(null) }
    var previewQueuedFollowUp by remember { mutableStateOf<QueuedFollowUp?>(null) }
    var videoPreviewAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var pendingSaveAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var timingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editMessageDraft by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<ChatMessage?>(null) }
    var saveFolderTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var pinTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var shareTargetMessage by remember { mutableStateOf<ChatMessage?>(null) }
    val voiceRecorder = remember(context) { ChatVoiceRecorder(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableStateOf(0L) }
    DisposableEffect(voiceRecorder) {
        onDispose { voiceRecorder.cancel() }
    }
    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            val startedAt = android.os.SystemClock.elapsedRealtime()
            recordingSeconds = 0L
            while (isRecordingVoice) {
                delay(1_000L)
                recordingSeconds = (android.os.SystemClock.elapsedRealtime() - startedAt) / 1_000L
            }
        }
    }
    DisposableEffect(isRunning, isRecordingVoice) {
        view.keepScreenOn = isRunning || isRecordingVoice
        onDispose { view.keepScreenOn = false }
    }
    val startVoiceRecording: () -> Unit = {
        voiceRecorder.start().onSuccess {
            isRecordingVoice = true
        }.onFailure {
            Toast.makeText(context, context.getString(R.string.voice_failed), Toast.LENGTH_LONG).show()
        }
    }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startVoiceRecording()
        else Toast.makeText(context, context.getString(R.string.voice_permission_denied), Toast.LENGTH_LONG).show()
    }
    val dictatePromptText = stringResource(R.string.voice_dictate_prompt)
    val dictateUnavailableText = stringResource(R.string.voice_dictate_unavailable)
    val speechToTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != android.app.Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            val current = promptState.text.toString()
            val updated = if (current.isBlank()) spoken else "$current $spoken"
            promptState.setTextAndPlaceCursorAtEnd(updated)
        }
    }
    val startDictation: () -> Unit = {
        val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "ta-IN")
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, dictatePromptText)
        }
        runCatching { speechToTextLauncher.launch(intent) }
            .onFailure { Toast.makeText(context, dictateUnavailableText, Toast.LENGTH_SHORT).show() }
    }
    val onMicClicked: () -> Unit = {
        if (isRecordingVoice) {
            val recorded = voiceRecorder.stop()
            isRecordingVoice = false
            if (recorded != null) onAddRecordedAudio(recorded)
            else Toast.makeText(context, context.getString(R.string.voice_too_short), Toast.LENGTH_SHORT).show()
        } else {
            val hasPerm = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) startVoiceRecording()
            else recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val saveAttachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val target = pendingSaveAttachment
        pendingSaveAttachment = null
        if (uri != null && target != null) {
            onSaveAttachmentCopy(target, uri)
        }
    }
    val openImagePreview: (ChatAttachment, Boolean) -> Unit = { attachment, isPending ->
        previewAttachment = attachment
        previewIsPending = isPending
    }
    pendingPagerIndex?.let { startIdx ->
        if (pendingAttachments.isNotEmpty() && project != null) {
            PendingAttachmentsPagerDialog(
                attachments = pendingAttachments,
                initialIndex = startIdx.coerceIn(0, pendingAttachments.lastIndex),
                canCrop = !readOnly,
                isImage = ::isImageAttachment,
                isVideo = ::isVideoAttachment,
                isAudio = ::isAudioAttachment,
                resolveFile = { att -> resolveAttachmentFile(context, project, att.relativePath) },
                loadImageBitmap = { att ->
                    rememberAttachmentImage(
                        project = project,
                        attachment = att,
                        maxDimensionPx = 2048,
                        useCache = false,
                    )
                },
                onDismiss = { pendingPagerIndex = null },
                onOpenExternal = if (!readOnly) {
                    { att ->
                        pendingPagerIndex = null
                        onOpenAttachment(att)
                    }
                } else null,
                onSaveCopy = { att ->
                    pendingSaveAttachment = att
                    saveAttachmentLauncher.launch(att.displayName)
                },
                onApplyCrop = if (!readOnly) {
                    { att, cropRect, onDone ->
                        onCropAttachment(att, cropRect, true) { _ ->
                            onDone()
                        }
                    }
                } else null,
                onReorderAttachment = if (!readOnly) onMoveAttachment else null,
            )
        } else {
            pendingPagerIndex = null
        }
    }
    messagePagerState?.let { (msgAttachments, startIdx) ->
        if (msgAttachments.isNotEmpty() && project != null) {
            PendingAttachmentsPagerDialog(
                attachments = msgAttachments,
                initialIndex = startIdx.coerceIn(0, msgAttachments.lastIndex),
                canCrop = !readOnly,
                isImage = ::isImageAttachment,
                isVideo = ::isVideoAttachment,
                isAudio = ::isAudioAttachment,
                resolveFile = { att -> resolveAttachmentFile(context, project, att.relativePath) },
                loadImageBitmap = { att ->
                    rememberAttachmentImage(
                        project = project,
                        attachment = att,
                        maxDimensionPx = 2048,
                        useCache = false,
                    )
                },
                onDismiss = { messagePagerState = null },
                onOpenExternal = if (!readOnly) {
                    { att ->
                        messagePagerState = null
                        onOpenAttachment(att)
                    }
                } else null,
                onSaveCopy = { att ->
                    pendingSaveAttachment = att
                    saveAttachmentLauncher.launch(att.displayName)
                },
                onApplyCrop = if (!readOnly) {
                    { att, cropRect, onDone ->
                        onCropAttachment(att, cropRect, false) { cropped ->
                            onDone()
                            if (cropped != null) {
                                messagePagerState = messagePagerState?.let { (list, idx) ->
                                    list.map { if (it.id == att.id) cropped else it } to idx
                                }
                            }
                        }
                    }
                } else null,
            )
        } else {
            messagePagerState = null
        }
    }
    previewQueuedFollowUp?.let { followUp ->
        val stillQueued = queuedFollowUps.firstOrNull { it.id == followUp.id }
        if (stillQueued == null || project == null) {
            previewQueuedFollowUp = null
        } else {
            QueuedFollowUpPreviewDialog(
                followUp = stillQueued,
                project = project,
                onDismiss = { previewQueuedFollowUp = null },
                onOpenAttachment = { idx ->
                    messagePagerState = stillQueued.attachments to idx
                },
                onSteer = { onSteerFollowUp(stillQueued.id) },
                onMoveToNote = { onMoveFollowUpToNote(stillQueued.id) },
                onRemove = { onRemoveFollowUp(stillQueued.id) },
            )
        }
    }
    videoPreviewAttachment?.let { selectedVideo ->
        val videoFile = remember(project?.id, project?.rootPath, selectedVideo.relativePath) {
            resolveAttachmentFile(context, project, selectedVideo.relativePath)
        }
        AttachmentVideoPreviewDialog(
            displayName = selectedVideo.displayName,
            videoFile = videoFile,
            onDismiss = { videoPreviewAttachment = null },
            onSaveCopy = if (project != null) {
                {
                    pendingSaveAttachment = selectedVideo
                    saveAttachmentLauncher.launch(selectedVideo.displayName)
                }
            } else null,
        )
    }
    previewAttachment?.let { selectedAttachment ->
        val fullPreviewBitmap = rememberAttachmentImage(
            project = project,
            attachment = selectedAttachment,
            maxDimensionPx = 2048,
            useCache = false,
        )
        AttachmentImagePreviewDialog(
            attachment = selectedAttachment,
            previewBitmap = fullPreviewBitmap,
            isPendingAttachment = previewIsPending,
            canCrop = !readOnly && project != null,
            onDismiss = { previewAttachment = null },
            onOpenExternal = if (!readOnly) {
                {
                    previewAttachment = null
                    onOpenAttachment(selectedAttachment)
                }
            } else null,
            onSaveCopy = if (project != null) {
                {
                    pendingSaveAttachment = selectedAttachment
                    saveAttachmentLauncher.launch(selectedAttachment.displayName)
                }
            } else null,
            onApplyCrop = if (!readOnly && project != null) {
                { cropRect, onDone ->
                    onCropAttachment(selectedAttachment, cropRect, previewIsPending) { cropped ->
                        onDone()
                        if (cropped != null) {
                            if (previewIsPending) {
                                previewAttachment = cropped
                            } else {
                                previewAttachment = null
                            }
                        }
                    }
                }
            } else null,
        )
    }
    timingMessage?.let { target ->
        MessageTimingDialog(
            message = target,
            onDismiss = { timingMessage = null },
        )
    }
    editTargetMessage?.let { target ->
        AlertDialog(
            onDismissRequest = { editTargetMessage = null },
            title = { Text("Edit Message") },
            text = {
                OutlinedTextField(
                    value = editMessageDraft,
                    onValueChange = { editMessageDraft = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 260.dp),
                    label = { Text("Message text") },
                )
            },
            confirmButton = {
                Button(
                    enabled = editMessageDraft.isNotBlank(),
                    onClick = {
                        onEditMessage(target.id, editMessageDraft)
                        editTargetMessage = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTargetMessage = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    pinTargetMessage?.let { target ->
        PinMessageToFolderDialog(
            message = target,
            folders = pinnedChatFolders,
            onDismiss = { pinTargetMessage = null },
            onPinToFolder = { folder -> onPinMessageToFolder(target.id, folder) },
            onUnpin = { onUnpinMessage(target.id) },
            onDeleteFolder = onDeletePinFolder,
        )
    }
    shareTargetMessage?.let { target ->
        ShareChatDialog(
            currentProjectId = project?.id,
            defaultNewProjectName = project?.name?.let { "$it Copy" } ?: "Shared Chat",
            projects = allProjects,
            onDismiss = { shareTargetMessage = null },
            onShareToNewProject = onShareChatToNewProject,
            onShareToExistingProject = onShareChatToProject,
            onShareMessageTextExternally = {
                val content = if (target.text.isNotBlank()) {
                    target.text
                } else if (target.workItems.isNotEmpty()) {
                    target.workItems.joinToString("\n\n") { item ->
                        if (item.detail.isBlank()) item.title else "${item.title}\n${item.detail}"
                    }
                } else {
                    target.attachments.joinToString("\n") { it.displayName }
                }
                if (content.isNotBlank()) {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, content)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.chat_action_share)))
                    }
                }
            },
        )
    }
    saveFolderTarget?.let { target ->
        val folderCounts = remember(savedMessagesInProject) {
            savedMessagesInProject.groupingBy { it.folderName }.eachCount()
        }
        SaveToFolderDialog(
            message = target,
            folders = savedFolders,
            folderCounts = folderCounts,
            onDismiss = { saveFolderTarget = null },
            onSaveToFolder = { folderName ->
                onSaveMessageToFolder(target.id, folderName)
            },
            onRemoveBookmark = {
                onRemoveMessageFromSaved(target.id)
            },
            onViewFolders = onOpenSavedFolders,
        )
    }
    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(R.string.chat_delete_title)) },
            text = { Text(stringResource(R.string.chat_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMessage(target.id)
                        deleteCandidate = null
                    },
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    val copyMessageText: (ChatMessage) -> Unit = { target ->
        val content = if (target.text.isNotBlank()) {
            target.text
        } else if (target.workItems.isNotEmpty()) {
            target.workItems.joinToString("\n\n") { item ->
                if (item.detail.isBlank()) item.title else "${item.title}\n${item.detail}"
            }
        } else {
            target.attachments.joinToString("\n") { it.displayName }
        }
        if (content.isNotBlank()) {
            clipboard.setText(AnnotatedString(content))
            Toast.makeText(context, context.getString(R.string.chat_copied_toast), Toast.LENGTH_SHORT).show()
        }
    }
    // True while the newest item (message, live panel, or approval card) is on screen.
    val readerAtBottom by remember {
        derivedStateOf {
            !listState.canScrollForward
        }
    }
    var showTokenUsageDialog by remember { mutableStateOf(false) }
    val tokenStats = remember(messages, liveProcess, prompt, pendingAttachments, agentKind, modelLabel) {
        var inputTokens = 0
        var outputTokens = 0
        messages.forEach { msg ->
            if (msg.fromUser) {
                inputTokens += estimateTokenCount(msg.text)
                msg.attachments.forEach { att ->
                    inputTokens += when {
                        att.mimeType.startsWith("image/") -> 765
                        att.mimeType.startsWith("audio/") -> 250
                        att.mimeType.startsWith("video/") -> 1000
                        else -> 120
                    }
                }
            } else {
                outputTokens += estimateTokenCount(msg.text)
                msg.workItems.forEach { item ->
                    outputTokens += estimateTokenCount(item.title) + estimateTokenCount(item.detail)
                }
            }
        }
        liveProcess.forEach { item ->
            outputTokens += estimateTokenCount(item.title) + estimateTokenCount(item.detail)
        }
        val draftTokens = estimateTokenCount(prompt) + pendingAttachments.sumOf { att ->
            when {
                att.mimeType.startsWith("image/") -> 765
                att.mimeType.startsWith("audio/") -> 250
                att.mimeType.startsWith("video/") -> 1000
                else -> 120
            }
        }
        val totalIn = inputTokens + draftTokens
        val totalOut = outputTokens
        val total = totalIn + totalOut
        val (windowLimit, compactAt) = contextWindowForAgent(agentKind, modelLabel)
        val pct = if (compactAt > 0) ((total * 100.0) / compactAt).toInt().coerceIn(0, 999) else 0
        val progress = if (compactAt > 0) (total.toFloat() / compactAt.toFloat()).coerceIn(0f, 1f) else 0f
        val costUsd = estimateTokenCostUsd(agentKind, modelLabel, totalIn, totalOut)
        ChatTokenStats(
            inputTokens = totalIn,
            outputTokens = totalOut,
            totalTokens = total,
            windowLimit = windowLimit,
            compactAt = compactAt,
            percent = pct,
            progress = progress,
            estimatedCostUsd = costUsd,
            messageCount = messages.size,
        )
    }
    if (showTokenUsageDialog) {
        val modelDisplay = modelLabel.ifBlank { stringResource(agentKind.titleRes()) }
        AlertDialog(
            onDismissRequest = { showTokenUsageDialog = false },
            title = { Text(stringResource(R.string.chat_token_usage_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${stringResource(agentKind.titleRes())} · $modelDisplay",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Context: ${formatTokenCount(tokenStats.totalTokens)} / ${formatTokenCount(tokenStats.windowLimit)} (compact at ${formatTokenCount(tokenStats.compactAt)}, ${tokenStats.percent}%)",
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "Input tokens: ${formatTokenCount(tokenStats.inputTokens)}",
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "Output tokens: ${formatTokenCount(tokenStats.outputTokens)}",
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "Total tokens: ${formatTokenCount(tokenStats.totalTokens)} (${tokenStats.messageCount} messages)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = String.format(Locale.US, "Estimated cost: $%.4f", tokenStats.estimatedCostUsd),
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.chat_token_usage_note),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTokenUsageDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        // Prominent battery/quota-style token bar: starts FULL GREEN -> drains ORANGE (50%+) -> RED (85%+)
        val remainingTokens = (tokenStats.compactAt - tokenStats.totalTokens).coerceAtLeast(0)
        val remainingFraction = if (tokenStats.compactAt > 0) {
            (remainingTokens.toFloat() / tokenStats.compactAt.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        val barColor = when {
            tokenStats.percent >= 85 -> Color(0xFFEF4444)
            tokenStats.percent >= 50 -> Color(0xFFF97316)
            else -> Color(0xFF22C55E)
        }
        val labelColor = when {
            tokenStats.percent >= 85 -> Color(0xFFEF4444)
            tokenStats.percent >= 50 -> Color(0xFFF97316)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        var showTokenBarExpanded by remember { mutableStateOf(false) }
        var showQuickNavExpanded by remember { mutableStateOf(false) }
        var showTopicsDialog by remember { mutableStateOf(false) }

        // Compact minimal top handle row: green/orange/red token dot on left + Topics/Filters pill on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.6.dp, barColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showTokenBarExpanded = !showTokenBarExpanded },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(barColor),
                    )
                    Text(
                        text = "${tokenStats.percent}%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelColor,
                    )
                }
            }
            if (messages.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = if (showQuickNavExpanded) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        0.6.dp,
                        if (showQuickNavExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showQuickNavExpanded = !showQuickNavExpanded },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Toc,
                            contentDescription = "Topics & Filters",
                            tint = if (showQuickNavExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (showQuickNavExpanded) "Hide" else "Topics",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showQuickNavExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showTokenBarExpanded,
            enter = androidx.compose.animation.fadeIn(
                animationSpec = tween(220),
            ) + androidx.compose.animation.slideInHorizontally(
                animationSpec = tween(280),
                initialOffsetX = { fullWidth -> -fullWidth },
            ) + androidx.compose.animation.expandVertically(
                animationSpec = tween(180),
                expandFrom = Alignment.Top,
            ),
            exit = androidx.compose.animation.fadeOut(
                animationSpec = tween(180),
            ) + androidx.compose.animation.slideOutHorizontally(
                animationSpec = tween(240),
                targetOffsetX = { fullWidth -> -fullWidth },
            ) + androidx.compose.animation.shrinkVertically(
                animationSpec = tween(180),
                shrinkTowards = Alignment.Top,
            ),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 1.dp,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (tokenStats.percent >= 85) barColor.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showTokenUsageDialog = true },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (tokenStats.percent >= 100) Color(0xFFEF4444).copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            ),
                    ) {
                        val visibleFraction = when {
                            tokenStats.percent >= 100 -> 1f
                            remainingFraction < 0.04f -> 0.04f
                            else -> remainingFraction
                        }
                        val animatedFraction by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (showTokenBarExpanded) visibleFraction else 0f,
                            animationSpec = tween(durationMillis = 360),
                            label = "token-bar-fill",
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.chat_token_used_summary,
                                formatTokenCount(tokenStats.totalTokens),
                                formatTokenCount(tokenStats.compactAt),
                                tokenStats.percent,
                            ),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (tokenStats.percent >= 100) {
                                stringResource(R.string.chat_token_exhausted)
                            } else {
                                stringResource(
                                    R.string.chat_token_remaining_summary,
                                    formatTokenCount(remainingTokens),
                                    String.format(Locale.US, "%.2f", tokenStats.estimatedCostUsd),
                                )
                            },
                            fontSize = 11.sp,
                            fontWeight = if (tokenStats.percent >= 50) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (tokenStats.percent >= 50) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        var searchQuery by remember { mutableStateOf("") }
        var selectedFilterDate by remember { mutableStateOf<LocalDate?>(null) }
        var showCalendarPicker by remember { mutableStateOf(false) }
        var quickFilter by remember { mutableStateOf(ChatQuickFilter.ALL) }
        var compactMode by remember { mutableStateOf(false) }
        var expandedTiers by remember { mutableStateOf(setOf(ChatAgeTier.TODAY)) }
        val availableDates = remember(messages) {
            messages.map { instantToLocalDate(it.createdAt) }.toSet()
        }
        val folderLabelsByDate = remember(messages) {
            messages.groupBy { instantToLocalDate(it.createdAt) }.mapValues { (_, dayMsgs) ->
                buildList {
                    dayMsgs.forEach { m ->
                        if (m.isPinned && !m.pinFolder.isNullOrBlank()) add("📌 ${m.pinFolder}")
                        if (m.isSaved && !m.savedFolder.isNullOrBlank()) add("🔖 ${m.savedFolder}")
                    }
                }.distinct()
            }
        }
        val quickFilterCounts = remember(messages) {
            ChatQuickFilter.entries.associateWith { f -> messages.count { matchesQuickFilter(it, f) } }
        }
        val filteredMessages = remember(messages, searchQuery, selectedFilterDate, quickFilter) {
            val q = searchQuery.trim()
            messages.filter { msg ->
                val dateOk = selectedFilterDate == null || instantToLocalDate(msg.createdAt) == selectedFilterDate
                val queryOk = q.isEmpty() || msg.text.contains(q, ignoreCase = true) ||
                    msg.attachments.any { it.displayName.contains(q, ignoreCase = true) }
                val quickOk = matchesQuickFilter(msg, quickFilter)
                dateOk && queryOk && quickOk
            }
        }
        val useTierFolders = quickFilter == ChatQuickFilter.ALL && searchQuery.isBlank() && selectedFilterDate == null
        val displayRows = remember(filteredMessages, useTierFolders, expandedTiers) {
            val today = LocalDate.now()
            val out = mutableListOf<Any>() // ChatAgeTier to Int (folder header) OR Pair<Int, ChatMessage>
            if (!useTierFolders) {
                filteredMessages.forEachIndexed { idx, msg -> out.add(idx to msg) }
            } else {
                val grouped = linkedMapOf<ChatAgeTier, MutableList<Pair<Int, ChatMessage>>>()
                filteredMessages.forEachIndexed { idx, msg ->
                    val tier = chatAgeTier(msg.createdAt, today)
                    grouped.getOrPut(tier) { mutableListOf() }.add(idx to msg)
                }
                listOf(ChatAgeTier.OLDER, ChatAgeTier.YESTERDAY, ChatAgeTier.TODAY).forEach { tier ->
                    val bucket = grouped[tier].orEmpty()
                    if (bucket.isNotEmpty()) {
                        out.add(tier to bucket.size)
                        if (tier in expandedTiers) {
                            out.addAll(bucket)
                        }
                    }
                }
            }
            out
        }
        if (messages.size > 1) {
            AnimatedVisibility(
                visible = showQuickNavExpanded || quickFilter != ChatQuickFilter.ALL,
                enter = androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(220),
                ) + androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(280),
                    initialOffsetX = { fullWidth -> fullWidth },
                ),
                exit = androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(180),
                ) + androidx.compose.animation.slideOutHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(240),
                    targetOffsetX = { fullWidth -> fullWidth },
                ),
            ) {
                ChatQuickFilterBar(
                    activeFilter = quickFilter,
                    onSelectFilter = { f ->
                        quickFilter = f
                        if (f != ChatQuickFilter.ALL) {
                            chatScope.launch { listState.animateScrollToItem(0) }
                        }
                    },
                    compactMode = compactMode,
                    onToggleCompact = { compactMode = !compactMode },
                    onOpenTopics = { showTopicsDialog = true },
                    counts = quickFilterCounts,
                )
            }
        }
        val matchIndices = remember(filteredMessages, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else filteredMessages.indices.filter { idx ->
                filteredMessages[idx].text.contains(q, ignoreCase = true)
            }
        }
        var activeMatchCursor by remember(searchQuery, matchIndices.size) { mutableStateOf(0) }
        if (messages.size > 1 && (showSearchBar || searchQuery.isNotEmpty() || selectedFilterDate != null)) {
            ChatSearchAndDateBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                selectedDate = selectedFilterDate,
                onOpenCalendar = { showCalendarPicker = true },
                onClearDate = { selectedFilterDate = null },
                matchCount = matchIndices.size,
                activeMatchIndex = activeMatchCursor,
                onPrevMatch = {
                    if (matchIndices.isNotEmpty()) {
                        val next = (activeMatchCursor - 1 + matchIndices.size) % matchIndices.size
                        activeMatchCursor = next
                        chatScope.launch { listState.animateScrollToItem(matchIndices[next]) }
                    }
                },
                onNextMatch = {
                    if (matchIndices.isNotEmpty()) {
                        val next = (activeMatchCursor + 1) % matchIndices.size
                        activeMatchCursor = next
                        chatScope.launch { listState.animateScrollToItem(matchIndices[next]) }
                    }
                },
            )
        }
        var highlightedMessageId by remember { mutableStateOf<String?>(null) }
        fun jumpToMessageId(targetId: String) {
            val targetMsg = messages.firstOrNull { it.id == targetId } ?: return
            val targetTier = chatAgeTier(targetMsg.createdAt)
            selectedFilterDate = null
            searchQuery = ""
            quickFilter = ChatQuickFilter.ALL
            expandedTiers = expandedTiers + targetTier
            highlightedMessageId = targetId
            chatScope.launch {
                delay(40)
                val today = LocalDate.now()
                val grouped = linkedMapOf<ChatAgeTier, MutableList<ChatMessage>>()
                messages.forEach { m ->
                    grouped.getOrPut(chatAgeTier(m.createdAt, today)) { mutableListOf() }.add(m)
                }
                var rowIdx = 0
                var foundIdx = -1
                val activeTiers = expandedTiers + targetTier
                for (tier in listOf(ChatAgeTier.OLDER, ChatAgeTier.YESTERDAY, ChatAgeTier.TODAY)) {
                    val bucket = grouped[tier].orEmpty()
                    if (bucket.isNotEmpty()) {
                        rowIdx++ // folder header
                        if (tier in activeTiers) {
                            val local = bucket.indexOfFirst { it.id == targetId }
                            if (local >= 0) {
                                foundIdx = rowIdx + local
                                break
                            }
                            rowIdx += bucket.size
                        }
                    }
                }
                if (foundIdx >= 0) {
                    listState.animateScrollToItem(foundIdx)
                }
            }
        }
        if (showTopicsDialog) {
            ChatTopicsIndexDialog(
                messages = messages,
                onSelectMessage = { msg -> jumpToMessageId(msg.id) },
                onDismiss = { showTopicsDialog = false },
            )
        }
        LaunchedEffect(pendingJumpMessageId, messages) {
            val targetId = pendingJumpMessageId ?: return@LaunchedEffect
            val hitIdx = messages.indexOfFirst { it.id == targetId }
            if (hitIdx >= 0) {
                jumpToMessageId(targetId)
                onClearPendingJumpMessage()
            }
        }
        LaunchedEffect(highlightedMessageId) {
            if (highlightedMessageId != null) {
                delay(2_400)
                highlightedMessageId = null
            }
        }
        if (showCalendarPicker) {
            ChatCalendarPickerDialog(
                availableDates = availableDates,
                selectedDate = selectedFilterDate,
                folderLabelsByDate = folderLabelsByDate,
                onSelectDate = { picked -> selectedFilterDate = picked },
                onSelectFolderOnDate = { date, label ->
                    selectedFilterDate = null
                    searchQuery = ""
                    val cleanName = label.removePrefix("📌 ").removePrefix("🔖 ").trim()
                    val hitIdx = messages.indexOfFirst { m ->
                        instantToLocalDate(m.createdAt) == date && (
                            (m.isPinned && m.pinFolder.equals(cleanName, ignoreCase = true)) ||
                                (m.isSaved && m.savedFolder.equals(cleanName, ignoreCase = true))
                            )
                    }
                    if (hitIdx >= 0) {
                        jumpToMessageId(messages[hitIdx].id)
                    }
                },
                onDismiss = { showCalendarPicker = false },
            )
        }
        Box(
            Modifier
                .weight(1f)
                .then(chatAgePalette.background?.let { Modifier.background(it) } ?: Modifier),
        ) {
            CompositionLocalProvider(LocalChatAgePalette provides chatAgePalette) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    displayRows,
                    key = { _, entry ->
                        when (entry) {
                            is Pair<*, *> -> {
                                val first = entry.first
                                if (first is ChatAgeTier) "folder:${first.name}"
                                else (entry.second as ChatMessage).id
                            }
                            else -> entry.hashCode().toString()
                        }
                    },
                ) { _, entry ->
                    if (entry is Pair<*, *> && entry.first is ChatAgeTier) {
                        val tier = entry.first as ChatAgeTier
                        val count = entry.second as Int
                        val title = when (tier) {
                            ChatAgeTier.TODAY -> "Today"
                            ChatAgeTier.YESTERDAY -> "Yesterday Chats"
                            ChatAgeTier.OLDER -> "Older Chats"
                        }
                        val dotColor = when (tier) {
                            ChatAgeTier.TODAY -> chatAgePalette.today
                            ChatAgeTier.YESTERDAY -> chatAgePalette.yesterday
                            ChatAgeTier.OLDER -> chatAgePalette.older
                        }
                        ChatDateFolderCard(
                            title = title,
                            count = count,
                            dotColor = dotColor,
                            isExpanded = tier in expandedTiers,
                            onToggle = {
                                expandedTiers = if (tier in expandedTiers) expandedTiers - tier else expandedTiers + tier
                            },
                        )
                        return@itemsIndexed
                    }
                    @Suppress("UNCHECKED_CAST")
                    val pair = entry as Pair<Int, ChatMessage>
                    val idx = pair.first
                    val message = pair.second
                    if (!useTierFolders) {
                        val currentDate = instantToLocalDate(message.createdAt)
                        val prevDate = if (idx > 0) instantToLocalDate(filteredMessages[idx - 1].createdAt) else null
                        if (prevDate == null || prevDate != currentDate) {
                            ChatDatePill(chatDateBucketLabel(currentDate))
                        }
                    }
                    val isHighlighted = message.id == highlightedMessageId
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isHighlighted) {
                                    Modifier.border(2.dp, PocketOrange, RoundedCornerShape(20.dp)).padding(2.dp)
                                } else Modifier,
                            ),
                    ) {
                    if (message.workItems.isNotEmpty()) {
                        WorkBlockCard(
                            message = message,
                            readOnly = readOnly,
                            onCopy = { copyMessageText(message) },
                            onReload = { onReloadMessage(message.id) },
                            onShowTiming = { timingMessage = message },
                            onToggleSave = { saveFolderTarget = message },
                            onPin = { pinTargetMessage = message },
                            onShare = { shareTargetMessage = message },
                            onDelete = { deleteCandidate = message },
                        )
                    } else {
                        MessageBubble(
                            message = message,
                            project = project,
                            readOnly = readOnly,
                            compactMode = compactMode,
                            readAloudQueueAfter = remember(filteredMessages, idx) {
                                filteredMessages
                                    .drop(idx + 1)
                                    .filter { !it.fromUser && it.text.isNotBlank() }
                                    .map { ReadAloudEntry("proj:${it.id}", it.text) }
                            },
                            onRunInTerminal = onRunInTerminal,
                            onOpenAttachment = { attachment ->
                                when {
                                    isImageAttachment(attachment) && project != null -> {
                                        if (message.attachments.size > 1) {
                                            val startIdx = message.attachments.indexOfFirst { it.id == attachment.id }.coerceAtLeast(0)
                                            messagePagerState = message.attachments to startIdx
                                        } else {
                                            openImagePreview(attachment, false)
                                        }
                                    }
                                    isVideoAttachment(attachment) && project != null -> {
                                        if (message.attachments.size > 1) {
                                            val startIdx = message.attachments.indexOfFirst { it.id == attachment.id }.coerceAtLeast(0)
                                            messagePagerState = message.attachments to startIdx
                                        } else {
                                            videoPreviewAttachment = attachment
                                        }
                                    }
                                    isAudioAttachment(attachment) && project != null -> {
                                        // Audio plays inline inside AttachmentChip — never launch external app.
                                    }
                                    else -> onOpenAttachment(attachment)
                                }
                            },
                            onCopy = { copyMessageText(message) },
                            onEdit = if (!readOnly && message.text.isNotBlank()) {
                                {
                                    editMessageDraft = message.text
                                    editTargetMessage = message
                                }
                            } else null,
                            onReload = { onReloadMessage(message.id) },
                            onShowTiming = { timingMessage = message },
                            onToggleSave = { saveFolderTarget = message },
                            onPin = { pinTargetMessage = message },
                            onShare = { shareTargetMessage = message },
                            onDelete = { deleteCandidate = message },
                        )
                    }
                    }
                }
                if (liveProcess.isNotEmpty() || thinkingActive) {
                    item(key = "live-claude-process") {
                        LiveClaudeProcess(
                            processItems = liveProcess,
                            isRunning = isRunning,
                            startedAtMillis = taskStartedAtMillis,
                            finishedAtMillis = taskFinishedAtMillis,
                            thinkingActive = thinkingActive,
                        )
                    }
                }
                approval?.let { request -> item { ApprovalCard(request, onApproval) } }
            }
            if (filteredMessages.size > 1) {
                val tierCounts = remember(filteredMessages) {
                    val today = LocalDate.now()
                    val t = filteredMessages.count { chatAgeTier(it.createdAt, today) == ChatAgeTier.TODAY }
                    val y = filteredMessages.count { chatAgeTier(it.createdAt, today) == ChatAgeTier.YESTERDAY }
                    val o = filteredMessages.count { chatAgeTier(it.createdAt, today) == ChatAgeTier.OLDER }
                    Triple(t, y, o)
                }
                ChatFloatingJumpControls(
                    onJumpTop = {
                        chatScope.launch { listState.animateScrollToItem(0) }
                    },
                    onJumpPrevTurn = {
                        val currentPos = listState.firstVisibleItemIndex
                        val userRowIndices = displayRows.indices.filter { r ->
                            val e = displayRows[r]
                            e is Pair<*, *> && e.second is ChatMessage && (e.second as ChatMessage).fromUser
                        }
                        val prev = userRowIndices.lastOrNull { it < currentPos } ?: userRowIndices.firstOrNull()
                        if (prev != null) chatScope.launch { listState.animateScrollToItem(prev) }
                    },
                    onJumpNextTurn = {
                        val currentPos = listState.firstVisibleItemIndex
                        val userRowIndices = displayRows.indices.filter { r ->
                            val e = displayRows[r]
                            e is Pair<*, *> && e.second is ChatMessage && (e.second as ChatMessage).fromUser
                        }
                        val next = userRowIndices.firstOrNull { it > currentPos } ?: userRowIndices.lastOrNull()
                        if (next != null) chatScope.launch { listState.animateScrollToItem(next) }
                    },
                    onJumpBottom = {
                        chatScope.launch {
                            listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
                        }
                    },
                    onOpenTopics = { showTopicsDialog = true },
                    compactMode = compactMode,
                    onToggleCompact = { compactMode = !compactMode },
                    extraContent = {
                        ChatAgeColorJumpButton(
                            todayCount = tierCounts.first,
                            yesterdayCount = tierCounts.second,
                            olderCount = tierCounts.third,
                            onJumpToTier = { targetTier ->
                                expandedTiers = expandedTiers + targetTier
                                val today = LocalDate.now()
                                val targetMsg = filteredMessages.firstOrNull { chatAgeTier(it.createdAt, today) == targetTier }
                                if (targetMsg != null) {
                                    jumpToMessageId(targetMsg.id)
                                }
                            },
                            onPaletteChanged = { updated ->
                                chatAgePalette = updated
                                chatPrefs.saveChatAgeColors(
                                    updated.today.toArgb().toLong() and 0xFFFFFFFFL,
                                    updated.yesterday.toArgb().toLong() and 0xFFFFFFFFL,
                                    updated.older.toArgb().toLong() and 0xFFFFFFFFL,
                                )
                                chatPrefs.saveChatBackgroundColor(
                                    updated.background?.let { it.toArgb().toLong() and 0xFFFFFFFFL },
                                )
                            },
                        )
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
            if (!readerAtBottom) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clickable {
                            chatScope.launch {
                                listState.animateScrollToItem(
                                    (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0),
                                )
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
        if (readOnly) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.ws_readonly_history), fontWeight = FontWeight.SemiBold)
                        Text(
                            if (readOnlyBlocked) {
                                stringResource(R.string.ws_readonly_blocked)
                            } else {
                                stringResource(R.string.ws_readonly_finished)
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!readOnlyBlocked) {
                        TextButton(onClick = onContinueHere) { Text(stringResource(R.string.ws_open)) }
                    }
                }
            }
        } else Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                if (!backgroundRunningChatTitle.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable(onClick = onOpenBackgroundChat),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.ws_bg_chat_banner, backgroundRunningChatTitle),
                                modifier = Modifier.weight(1f),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.ws_bg_chat_view),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                var showQueuedFollowUpsExpanded by remember { mutableStateOf(false) }
                LaunchedEffect(queuedFollowUps.isEmpty()) {
                    if (queuedFollowUps.isEmpty()) showQueuedFollowUpsExpanded = false
                }
                if (queuedFollowUps.isNotEmpty()) {
                    // Keep voice-note transcription running in background even while collapsed.
                    queuedFollowUps.forEach { followUp ->
                        androidx.compose.runtime.key(followUp.id) {
                            LaunchedEffect(followUp.id, followUp.voiceSummary) {
                                if (VoiceNoteTranscriber.isPlaceholderPrompt(followUp.prompt) &&
                                    followUp.voiceSummary.isNullOrBlank() &&
                                    followUp.attachments.any { VoiceNoteTranscriber.isAudioMeta(it.displayName, it.mimeType) }
                                ) {
                                    onEnsureFollowUpSummary(followUp.id)
                                }
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        AnimatedVisibility(
                            visible = showQueuedFollowUpsExpanded,
                            modifier = Modifier.fillMaxWidth(),
                            enter = androidx.compose.animation.fadeIn(
                                animationSpec = tween(180),
                            ) + androidx.compose.animation.expandVertically(
                                animationSpec = tween(240),
                                expandFrom = Alignment.Bottom,
                            ) + androidx.compose.animation.slideInVertically(
                                animationSpec = tween(260),
                                initialOffsetY = { fullHeight -> fullHeight / 2 },
                            ),
                            exit = androidx.compose.animation.fadeOut(
                                animationSpec = tween(150),
                            ) + androidx.compose.animation.shrinkVertically(
                                animationSpec = tween(200),
                                shrinkTowards = Alignment.Bottom,
                            ) + androidx.compose.animation.slideOutVertically(
                                animationSpec = tween(200),
                                targetOffsetY = { fullHeight -> fullHeight / 2 },
                            ),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                queuedFollowUps.forEach { followUp ->
                                    QueuedFollowUpCard(
                                        followUp = followUp,
                                        project = project,
                                        isTranscribing = followUp.id in transcribingFollowUpIds,
                                        onPreview = { previewQueuedFollowUp = followUp },
                                        onSteer = { onSteerFollowUp(followUp.id) },
                                        onRemove = { onRemoveFollowUp(followUp.id) },
                                        onMoveToNote = { onMoveFollowUpToNote(followUp.id) },
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (showQueuedFollowUpsExpanded) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            },
                            border = BorderStroke(
                                width = 0.9.dp,
                                color = if (showQueuedFollowUpsExpanded) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                },
                            ),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showQueuedFollowUpsExpanded = !showQueuedFollowUpsExpanded },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = if (showQueuedFollowUpsExpanded) {
                                        "Hide queued messages"
                                    } else {
                                        "Show queued messages"
                                    },
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .height(16.dp)
                                        .widthIn(min = 16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = queuedFollowUps.size.toString(),
                                        fontSize = 9.5.sp,
                                        lineHeight = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                if (pendingAttachments.isNotEmpty()) {
                    val attListState = rememberLazyListState()
                    val attScope = rememberCoroutineScope()
                    val haptic = LocalHapticFeedback.current
                    var draggingAttId by remember { mutableStateOf<String?>(null) }
                    var dragOffsetX by remember { mutableFloatStateOf(0f) }
                    val latestAttachments by rememberUpdatedState(pendingAttachments)

                    LazyRow(
                        state = attListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                    ) {
                        itemsIndexed(pendingAttachments, key = { _, a -> a.id }) { attIdx, attachment ->
                            val isDragging = draggingAttId == attachment.id
                            Box(
                                modifier = Modifier
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .then(
                                        if (!isDragging) {
                                            Modifier.animateItem(
                                                fadeInSpec = null,
                                                placementSpec = spring(
                                                    stiffness = Spring.StiffnessMediumLow,
                                                    visibilityThreshold = IntOffset.VisibilityThreshold,
                                                ),
                                                fadeOutSpec = null,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .graphicsLayer {
                                        translationX = if (isDragging) dragOffsetX else 0f
                                        scaleX = if (isDragging) 1.06f else 1f
                                        scaleY = if (isDragging) 1.06f else 1f
                                    }
                                    .then(
                                        if (isDragging) {
                                            Modifier.border(2.dp, PocketOrange, RoundedCornerShape(12.dp))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .pointerInput(attachment.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                if (latestAttachments.size <= 1) return@detectDragGesturesAfterLongPress
                                                draggingAttId = attachment.id
                                                dragOffsetX = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = {
                                                draggingAttId = null
                                                dragOffsetX = 0f
                                            },
                                            onDragCancel = {
                                                draggingAttId = null
                                                dragOffsetX = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (draggingAttId != attachment.id) return@detectDragGesturesAfterLongPress
                                                dragOffsetX += dragAmount.x

                                                val layoutInfo = attListState.layoutInfo
                                                val visible = layoutInfo.visibleItemsInfo
                                                val draggedInfo = visible.firstOrNull { it.key == attachment.id }
                                                    ?: return@detectDragGesturesAfterLongPress
                                                val currentStart = draggedInfo.offset + dragOffsetX
                                                val currentEnd = currentStart + draggedInfo.size
                                                val currentCenter = (currentStart + currentEnd) / 2f

                                                val currentItems = latestAttachments
                                                val currentIdx = currentItems.indexOfFirst { it.id == attachment.id }
                                                if (currentIdx >= 0) {
                                                    if (dragOffsetX < 0f && currentIdx > 0) {
                                                        val prevItem = currentItems[currentIdx - 1]
                                                        val prevInfo = visible.firstOrNull { it.key == prevItem.id }
                                                        if (prevInfo != null && currentCenter < prevInfo.offset + prevInfo.size / 2f) {
                                                            val offsetDiff = draggedInfo.offset - prevInfo.offset
                                                            onMoveAttachment(attachment.id, -1)
                                                            dragOffsetX += offsetDiff
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    } else if (dragOffsetX > 0f && currentIdx < currentItems.lastIndex) {
                                                        val nextItem = currentItems[currentIdx + 1]
                                                        val nextInfo = visible.firstOrNull { it.key == nextItem.id }
                                                        if (nextInfo != null && currentCenter > nextInfo.offset + nextInfo.size / 2f) {
                                                            val offsetDiff = draggedInfo.offset - nextInfo.offset
                                                            onMoveAttachment(attachment.id, 1)
                                                            dragOffsetX += offsetDiff
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }

                                                val edgePx = 56f
                                                val scrollDelta = when {
                                                    currentStart < layoutInfo.viewportStartOffset + edgePx -> -16f
                                                    currentEnd > layoutInfo.viewportEndOffset - edgePx -> 16f
                                                    else -> 0f
                                                }
                                                if (scrollDelta != 0f) {
                                                    attScope.launch { attListState.scrollBy(scrollDelta) }
                                                }
                                            },
                                        )
                                    },
                            ) {
                                AttachmentChip(
                                    attachment = attachment,
                                    project = project,
                                    onOpen = if (project != null && !isDragging) {
                                        { pendingPagerIndex = attIdx }
                                    } else null,
                                    onRemove = { onRemoveAttachment(attachment.id) },
                                )
                            }
                        }
                    }
                }

                selectedSkill?.let { name ->
                    val title = com.jarves.mh.runtime.featuredSkills.firstOrNull { it.name == name }?.title ?: name
                    androidx.compose.material3.InputChip(
                        selected = true,
                        onClick = onClearSkill,
                        label = { Text(title, maxLines = 1) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, stringResource(R.string.skills_remove_draft), Modifier.size(16.dp))
                        },
                    )
                }
                var showModelPickerFromFooter by remember { mutableStateOf(false) }
                val modelSlashQuery = if (agentKind == AgentKind.ANTIGRAVITY && !readOnly) {
                    slashAntigravityModelQuery(prompt)
                } else {
                    null
                }
                val showModelShortcut = agentKind == AgentKind.ANTIGRAVITY &&
                    !readOnly &&
                    modelSlashQuery == null &&
                    !showModelPickerFromFooter &&
                    prompt.startsWith('/') &&
                    prompt.length <= 6 &&
                    "/model".startsWith(prompt.lowercase(java.util.Locale.ROOT))

                if (modelSlashQuery != null || showModelPickerFromFooter) {
                    AntigravitySlashModelPicker(
                        models = antigravityModels,
                        selectedModel = modelLabel,
                        query = modelSlashQuery.orEmpty(),
                        loading = antigravityModelsLoading,
                        signedIn = antigravitySignedIn,
                        onRefresh = onRefreshAntigravityModels,
                        onChoose = { chosen ->
                            onSelectAntigravityModel(chosen)
                            if (modelSlashQuery != null) promptState.clearText()
                            showModelPickerFromFooter = false
                            Toast.makeText(
                                view.context,
                                "Switched to ${formatAntigravityModelName(chosen)}",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onClose = {
                            if (modelSlashQuery != null) promptState.clearText()
                            showModelPickerFromFooter = false
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                } else {
                    if (showModelShortcut) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    promptState.setTextAndPlaceCursorAtEnd("/model")
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Default.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text("/model", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                    Text("Switch Antigravity account model (${antigravityModels.size} cached)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    val skillQuery = skillProjectId?.let { slashSkillQuery(prompt) }
                    if (skillQuery != null) {
                        ChatSkillPicker(skillProjectId, skillQuery, onChoose = { skill ->
                            onSelectSkill(skill)
                            promptState.clearText()
                        })
                        Spacer(Modifier.height(8.dp))
                    }
                }

                val canSend = (prompt.isNotBlank() && prompt != "/") || pendingAttachments.isNotEmpty()

                var permissionMenuOpen by remember { mutableStateOf(false) }
                val liveSeconds: Long? = if (!readOnly) {
                    when {
                        isRunning && taskStartedAtMillis != null ->
                            rememberLiveElapsedSeconds(taskStartedAtMillis).toLong()
                        taskStartedAtMillis != null && taskFinishedAtMillis != null && taskFinishedAtMillis > taskStartedAtMillis ->
                            ((taskFinishedAtMillis - taskStartedAtMillis) / 1000L).coerceAtLeast(1L)
                        else -> null
                    }
                } else null
                val modeLabelRes = when (permissionMode) {
                    AgentPermissionMode.ASK_EACH_TIME -> R.string.perm_ask_each_time
                    AgentPermissionMode.AUTO_ACCEPT_EDITS -> R.string.perm_auto_accept_edits
                    AgentPermissionMode.PLAN_ONLY -> R.string.perm_plan_only
                    AgentPermissionMode.AUTO -> R.string.perm_auto
                    AgentPermissionMode.ALLOW_EVERYTHING -> R.string.perm_allow_everything
                }
                val modeTint = if (permissionMode == AgentPermissionMode.ALLOW_EVERYTHING) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                val showTopAgentRow = onSwitchAgent != null && !readOnly

                if (showTopAgentRow) {
                    val agentOptions = remember {
                        listOf(
                            AgentKind.ANTIGRAVITY to "Antigravity",
                            AgentKind.CHATGPT to "ChatGPT",
                            AgentKind.FREE_LLM to "FreeLLM",
                            AgentKind.CLAUDE_CODE to "Claude",
                            AgentKind.DEEPSEEK_HARNESS to "DeepSeek",
                        )
                    }
                    var agentMenuExpanded by remember { mutableStateOf(false) }
                    val activeAgentLabel = agentOptions.firstOrNull { it.first == agentKind }?.second ?: "Agent"
                    val fallbackAgentColor = MaterialTheme.colorScheme.primary
                    val agentDotColor: (AgentKind) -> Color = { kind ->
                        when (kind) {
                            AgentKind.ANTIGRAVITY -> Color(0xFF4285F4)
                            AgentKind.CHATGPT -> Color(0xFF10B981)
                            AgentKind.FREE_LLM -> Color(0xFF8B5CF6)
                            AgentKind.CLAUDE_CODE -> PocketOrange
                            AgentKind.DEEPSEEK_HARNESS -> Color(0xFF6366F1)
                            else -> fallbackAgentColor
                        }
                    }
                    val activeAgentDot = agentDotColor(agentKind)
                    var modelDropdownExpanded by remember { mutableStateOf(false) }
                    val pillModelLabel = modelLabel.ifBlank { stringResource(agentKind.titleRes()) }
                    val shortModeLabel = when (permissionMode) {
                        AgentPermissionMode.ASK_EACH_TIME -> "Ask"
                        AgentPermissionMode.AUTO_ACCEPT_EDITS -> "Edits"
                        AgentPermissionMode.PLAN_ONLY -> "Plan"
                        AgentPermissionMode.AUTO -> "Auto"
                        AgentPermissionMode.ALLOW_EVERYTHING -> "Allow"
                    }
                    // Single crisp row: all 4 pills with clean gaps; model pill flex-shrinks with ellipsis
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                                border = BorderStroke(0.8.dp, activeAgentDot.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { agentMenuExpanded = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Switch agent",
                                        tint = activeAgentDot,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(activeAgentDot),
                                    )
                                    Text(
                                        text = activeAgentLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = agentMenuExpanded,
                                onDismissRequest = { agentMenuExpanded = false },
                            ) {
                                agentOptions.forEach { (kind, label) ->
                                    val selected = agentKind == kind
                                    val available = kind == AgentKind.CHATGPT || kind == AgentKind.FREE_LLM || installedAgents.isEmpty() || kind in installedAgents
                                    val dot = agentDotColor(kind)
                                    DropdownMenuItem(
                                        enabled = available,
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(if (available) dot else dot.copy(alpha = 0.35f)),
                                            )
                                        },
                                        trailingIcon = if (selected) {
                                            { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        onClick = {
                                            agentMenuExpanded = false
                                            if (!selected) onSwitchAgent?.invoke(kind)
                                        },
                                    )
                                }
                            }
                        }

                        // Flexible Model Picker pill — shrinks cleanly with ellipsis so other pills NEVER collide or clip
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        when (agentKind) {
                                            AgentKind.ANTIGRAVITY -> {
                                                if (antigravityModels.isNotEmpty()) {
                                                    modelDropdownExpanded = true
                                                } else {
                                                    showModelPickerFromFooter = !showModelPickerFromFooter
                                                }
                                            }
                                            AgentKind.FREE_LLM -> {
                                                if (freeLlmModels.size <= 2 && !freeLlmModelsLoading) {
                                                    onRefreshFreeLlmModels()
                                                }
                                                modelDropdownExpanded = true
                                            }
                                            AgentKind.CHATGPT -> {
                                                modelDropdownExpanded = true
                                            }
                                            else -> Unit
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Select model",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(10.dp),
                                    )
                                    Text(
                                        text = pillModelLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = modelDropdownExpanded,
                                onDismissRequest = { modelDropdownExpanded = false },
                            ) {
                                when (agentKind) {
                                    AgentKind.FREE_LLM -> {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp)) },
                                            text = {
                                                Text(
                                                    if (freeLlmModelsLoading) "Loading FreeLLM models…" else "Refresh FreeLLM models",
                                                    fontSize = 12.sp,
                                                )
                                            },
                                            onClick = {
                                                onRefreshFreeLlmModels()
                                            },
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        Text(
                                            text = "FREE MODELS (Ready Now · ${freeLlmModels.size})",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2E9D72),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                        freeLlmModels.forEach { m ->
                                            val isSelected = m == modelLabel
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = when (m) {
                                                            "auto" -> "auto (Smart Failover)"
                                                            "fusion" -> "fusion (Multi-Model)"
                                                            else -> m
                                                        },
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isSelected) Color(0xFF2E9D72) else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                },
                                                trailingIcon = if (isSelected) {
                                                    { Icon(Icons.Default.Check, null, tint = Color(0xFF2E9D72), modifier = Modifier.size(16.dp)) }
                                                } else null,
                                                onClick = {
                                                    modelDropdownExpanded = false
                                                    onSelectFreeLlmModel(m)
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                            freeLlmOtherModels.forEach { m ->
                                                val isSelected = m == modelLabel
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = m,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    },
                                                    trailingIcon = if (isSelected) {
                                                        { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                                                    } else null,
                                                    onClick = {
                                                        modelDropdownExpanded = false
                                                        onSelectFreeLlmModel(m)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    AgentKind.CHATGPT -> {
                                        Text(
                                            text = "CHATGPT / OPENAI MODELS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10A37F),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                        listOf("gpt-4.1", "gpt-4.1-mini", "gpt-4o", "gpt-4o-mini", "o4-mini", "o3-mini", "gpt-5", "gpt-5-mini").forEach { m ->
                                            val isSelected = m == modelLabel
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = m,
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isSelected) Color(0xFF10A37F) else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                },
                                                trailingIcon = if (isSelected) {
                                                    { Icon(Icons.Default.Check, null, tint = Color(0xFF10A37F), modifier = Modifier.size(16.dp)) }
                                                } else null,
                                                onClick = {
                                                    modelDropdownExpanded = false
                                                    onSelectChatGptModel(m)
                                                },
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = "ANTIGRAVITY MODELS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                        antigravityModels.forEach { m ->
                                            val isSelected = m == modelLabel
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = m,
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                },
                                                trailingIcon = if (isSelected) {
                                                    { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                                                } else null,
                                                onClick = {
                                                    modelDropdownExpanded = false
                                                    onSelectAntigravityModel(m)
                                                },
                                            )
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp)) },
                                            text = { Text("Refresh models", fontSize = 12.sp) },
                                            onClick = {
                                                modelDropdownExpanded = false
                                                onRefreshAntigravityModels()
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Auto · elapsed timer pill (never clipped!)
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                            border = BorderStroke(
                                0.8.dp,
                                if (permissionMode == AgentPermissionMode.ALLOW_EVERYTHING) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                },
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { permissionMenuOpen = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = shortModeLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = modeTint,
                                    maxLines = 1,
                                )
                                if (liveSeconds != null) {
                                    Text(
                                        text = "·",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                    Text(
                                        text = formatDuration(liveSeconds),
                                        fontSize = 10.sp,
                                        fontWeight = if (isRunning) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (onToggleBottomMenu != null) {
                            Surface(
                                shape = CircleShape,
                                color = if (bottomMenuOpen) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    if (bottomMenuOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onToggleBottomMenu() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = if (bottomMenuOpen) Icons.Default.Close else Icons.Default.Menu,
                                        contentDescription = "Toggle bottom menu",
                                        tint = if (bottomMenuOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = if (bottomMenuOpen) "Hide" else "Menu",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (bottomMenuOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canSend) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isRecordingVoice) {
                        VoiceRecordingBar(
                            elapsedSeconds = recordingSeconds,
                            onCancel = {
                                voiceRecorder.cancel()
                                isRecordingVoice = false
                            },
                            onStopAndAttach = onMicClicked,
                        )
                    } else Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        var attachMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = { attachMenuOpen = true },
                                enabled = true,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.chat_attach_files),
                                    modifier = Modifier.size(22.dp),
                                    tint = if (pendingAttachments.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = attachMenuOpen,
                                onDismissRequest = { attachMenuOpen = false },
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Camera", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Outlined.PhotoCamera, null, modifier = Modifier.size(20.dp)) },
                                    onClick = { attachMenuOpen = false; onTakePhoto() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Files", fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(20.dp)) },
                                    onClick = { attachMenuOpen = false; onAttach() },
                                )
                            }
                        }

                        IconButton(
                            onClick = onPickPhotos,
                            enabled = true,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = "Photos",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        BasicTextField(
                            state = promptState,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .heightIn(min = 20.dp, max = 130.dp)
                                .contentReceiver { transferableContent ->
                                    if (!transferableContent.hasMediaType(MediaType.Image)) {
                                        return@contentReceiver transferableContent
                                    }
                                    val pastedUris = mutableListOf<Uri>()
                                    val remaining = transferableContent.consume { item ->
                                        val uri = item.uri
                                        if (uri != null) {
                                            pastedUris.add(uri)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    if (pastedUris.isNotEmpty()) {
                                        onAddAttachments(pastedUris)
                                    }
                                    remaining
                                },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 6),
                            decorator = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (promptState.text.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.chat_message_agent, stringResource(agentKind.titleRes())),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 15.sp,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )

                        Spacer(Modifier.width(4.dp))

                        var micMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = { micMenuOpen = true },
                                enabled = true,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = stringResource(R.string.voice_record),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(expanded = micMenuOpen, onDismissRequest = { micMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.voice_record)) },
                                    leadingIcon = { Icon(Icons.Default.Mic, null) },
                                    onClick = { micMenuOpen = false; onMicClicked() },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.voice_dictate)) },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                                    onClick = { micMenuOpen = false; startDictation() },
                                )
                            }
                        }

                        Spacer(Modifier.width(2.dp))

                        if (isRunning) {
                            var showStopConfirm by remember { mutableStateOf(false) }
                            if (showStopConfirm) {
                                AlertDialog(
                                    onDismissRequest = { showStopConfirm = false },
                                    title = { Text("Stop running task?") },
                                    text = { Text("Are you sure you want to stop the current task? Queued follow-up messages will stay safely in your queue.") },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                showStopConfirm = false
                                                onStop()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        ) {
                                            Text("Stop Task")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showStopConfirm = false }) {
                                            Text(stringResource(R.string.action_cancel))
                                        }
                                    },
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.error,
                                        shape = CircleShape,
                                    )
                                    .clickable(onClick = { showStopConfirm = true }),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = stringResource(R.string.ws_stop_ai_task),
                                    tint = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (canSend) Spacer(Modifier.width(6.dp))
                        }
                        if (!isRunning || canSend) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable(
                                        enabled = canSend,
                                        onClick = {
                                            if (canSend) {
                                                if (agentKind == AgentKind.ANTIGRAVITY && slashAntigravityModelQuery(prompt) != null) {
                                                    showModelPickerFromFooter = true
                                                    onRefreshAntigravityModels()
                                                } else {
                                                    onSend(prompt, selectedSkill)
                                                    promptState.clearText()
                                                    onClearSkill()
                                                }
                                            }
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = stringResource(R.string.chat_send),
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                // Footer status bar: only shown when top pill row is unavailable; Dialog always lives here
                if (!readOnly) {
                    if (!showTopAgentRow) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(modeLabelRes),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = modeTint,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { permissionMenuOpen = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            if (liveSeconds != null) {
                                Text(
                                    text = " · ",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                                Text(
                                    text = formatDuration(liveSeconds),
                                    fontSize = 11.sp,
                                    fontWeight = if (isRunning) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (permissionMenuOpen) {
                        Dialog(
                            onDismissRequest = { permissionMenuOpen = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = { permissionMenuOpen = false })
                                    .padding(horizontal = 16.dp, vertical = 28.dp),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 6.dp,
                                    shadowElevation = 10.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = false, onClick = {}),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    ) {
                                        val options = listOf(
                                            Triple(AgentPermissionMode.ASK_EACH_TIME, R.string.perm_ask_each_time, R.string.perm_ask_each_time_desc),
                                            Triple(AgentPermissionMode.AUTO_ACCEPT_EDITS, R.string.perm_auto_accept_edits, R.string.perm_auto_accept_edits_desc),
                                            Triple(AgentPermissionMode.PLAN_ONLY, R.string.perm_plan_only, R.string.perm_plan_only_desc),
                                            Triple(AgentPermissionMode.AUTO, R.string.perm_auto, R.string.perm_auto_desc),
                                            Triple(AgentPermissionMode.ALLOW_EVERYTHING, R.string.perm_allow_everything, R.string.perm_allow_everything_desc),
                                        )
                                        options.forEach { (mode, titleRes, descRes) ->
                                            val isSelected = permissionMode == mode
                                            val isDangerous = mode == AgentPermissionMode.ALLOW_EVERYTHING
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f) else Color.Transparent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onSelectPermissionMode(mode)
                                                        permissionMenuOpen = false
                                                    },
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = stringResource(titleRes),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isDangerous) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        text = stringResource(descRes),
                                                        fontSize = 12.sp,
                                                        lineHeight = 16.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueuedFollowUpCard(
    followUp: QueuedFollowUp,
    project: Project? = null,
    isTranscribing: Boolean = false,
    onPreview: () -> Unit = {},
    onSteer: () -> Unit,
    onRemove: () -> Unit,
    onMoveToNote: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isPlaceholder = VoiceNoteTranscriber.isPlaceholderPrompt(followUp.prompt)
    val hasVoiceSummary = isPlaceholder && !followUp.voiceSummary.isNullOrBlank()
    val hasAudioAttachment = followUp.attachments.any {
        VoiceNoteTranscriber.isAudioMeta(it.displayName, it.mimeType)
    }
    val fallbackLabel = remember(followUp.id, followUp.attachments, project?.id) {
        if (isPlaceholder && !hasVoiceSummary) {
            VoiceNoteTranscriber.buildFallbackSummary(followUp.attachments) { att ->
                resolveAttachmentFile(context, project, att.relativePath)
            }
        } else {
            ""
        }
    }
    val displayTitle = when {
        !isPlaceholder -> followUp.prompt
        hasVoiceSummary -> followUp.voiceSummary.orEmpty()
        isTranscribing && hasAudioAttachment -> "Transcribing voice note…"
        else -> fallbackLabel
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onPreview,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMoveToNote()
                },
            ),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isPlaceholder && hasAudioAttachment) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice note",
                            modifier = Modifier.size(14.dp),
                            tint = if (hasVoiceSummary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        displayTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp,
                        color = if (isTranscribing && !hasVoiceSummary && isPlaceholder) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                val metaText = buildString {
                    if (followUp.attachments.isNotEmpty()) {
                        append(pluralStringResource(R.plurals.an_attachments, followUp.attachments.size, followUp.attachments.size))
                        append(" · ")
                    }
                    append("Tap to preview · Hold → Note")
                }
                Text(
                    metaText,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onSteer) { Text("Next") }
            IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.an_remove_queued_follow_up),
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QueuedFollowUpPreviewDialog(
    followUp: QueuedFollowUp,
    project: Project,
    onDismiss: () -> Unit,
    onOpenAttachment: (Int) -> Unit,
    onSteer: () -> Unit,
    onMoveToNote: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Queued message preview",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (followUp.attachments.isEmpty()) {
                                "No attachments"
                            } else {
                                pluralStringResource(R.plurals.an_attachments, followUp.attachments.size, followUp.attachments.size)
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val previewIsPlaceholder = VoiceNoteTranscriber.isPlaceholderPrompt(followUp.prompt)
                    if (!previewIsPlaceholder) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        ) {
                            Text(
                                text = followUp.prompt,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else if (!followUp.voiceSummary.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Voice note key points",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = followUp.voiceSummary,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    if (followUp.attachments.isNotEmpty()) {
                        Text(
                            text = "Attachments (${followUp.attachments.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        followUp.attachments.forEachIndexed { idx, att ->
                            val isImg = isImageAttachment(att)
                            val isVid = isVideoAttachment(att)
                            val isAud = isAudioAttachment(att)
                            val resolvedFile = remember(project.id, att.relativePath) {
                                resolveAttachmentFile(context, project, att.relativePath)
                            }
                            val sizeLabel = remember(att.sizeBytes) {
                                when {
                                    att.sizeBytes < 1_024L -> "${att.sizeBytes} B"
                                    att.sizeBytes < 1_048_576L -> "%.1f KB".format(att.sizeBytes / 1_024.0)
                                    else -> "%.1f MB".format(att.sizeBytes / 1_048_576.0)
                                }
                            }
                            if (isAud) {
                                InlineAudioPlayer(
                                    playbackKey = "queued:${followUp.id}:${att.id}",
                                    audioFile = resolvedFile,
                                    displayName = "#${idx + 1} · ${att.displayName}",
                                    sizeLabel = sizeLabel,
                                    onOpen = { onOpenAttachment(idx) },
                                )
                            } else {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenAttachment(idx) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (isImg) {
                                            val thumb = rememberAttachmentImage(
                                                project = project,
                                                attachment = att,
                                                maxDimensionPx = 280,
                                                useCache = true,
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (thumb != null) {
                                                    Image(
                                                        bitmap = thumb,
                                                        contentDescription = att.displayName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Default.Image,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = if (isVid) Icons.Default.Videocam else Icons.Default.InsertDriveFile,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "#${idx + 1} · ${att.displayName}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(sizeLabel)
                                                    append(" · ")
                                                    append(
                                                        when {
                                                            isImg -> "Tap to view full screen"
                                                            isVid -> "Tap to play video"
                                                            else -> "Tap to preview"
                                                        },
                                                    )
                                                },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextButton(onClick = {
                        onDismiss()
                        onMoveToNote()
                    }) {
                        Text("Note", fontSize = 13.sp)
                    }
                    TextButton(onClick = {
                        onDismiss()
                        onRemove()
                    }) {
                        Text("Remove", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            onDismiss()
                            onSteer()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text("Send Next", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveClaudeProcess(
    processItems: List<ActivityItem>,
    isRunning: Boolean,
    startedAtMillis: Long?,
    finishedAtMillis: Long?,
    thinkingActive: Boolean,
) {
    val elapsedSeconds = startedAtMillis?.let { rememberLiveElapsedSeconds(it).toLong() } ?: 0L
    ClaudeActivityDisclosure(
        items = processItems,
        headline = activityHeadline(processItems, elapsedSeconds, thinkingActive),
        isRunning = isRunning,
    )
}

@Composable
private fun WorkBlockCard(
    message: ChatMessage,
    readOnly: Boolean = false,
    onCopy: () -> Unit = {},
    onReload: () -> Unit = {},
    onShowTiming: () -> Unit = {},
    onToggleSave: () -> Unit = {},
    onPin: () -> Unit = {},
    onShare: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val seconds = (message.workedMillis / 1_000L).coerceAtLeast(1L)
    Column {
        ClaudeActivityDisclosure(
            items = message.workItems,
            headline = activityHeadline(message.workItems, seconds, message.workItems.isEmpty()),
        )
        if (message.workItems.lastOrNull()?.title?.startsWith("Task stopped") == true) {
            Text(
                text = stringResource(R.string.ws_worked_for, formatDuration(seconds)),
                modifier = Modifier.padding(start = 29.dp, bottom = 6.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
        MessageActionRow(
            message = message,
            alignEnd = false,
            readOnly = readOnly,
            onCopy = onCopy,
            onReload = onReload,
            onShowTiming = onShowTiming,
            onToggleSave = onToggleSave,
            onPin = onPin,
            onShare = onShare,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun ClaudeActivityDisclosure(
    items: List<ActivityItem>,
    headline: String,
    isRunning: Boolean = false,
) {
    var expandedItems by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    // Older saved chats may contain hundreds of polling steps. Rendering all of them inside
    // one lazy-list item can monopolize the UI thread, so show the latest useful window.
    val visibleItems = items.takeLast(32)
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        if (visibleItems.isEmpty()) {
            ActivitySummaryRow(
                item = null,
                text = headline,
                expanded = 0 in expandedItems,
                showProgress = isRunning,
                onToggle = {
                    expandedItems = if (0 in expandedItems) expandedItems - 0 else expandedItems + 0
                },
            )
            if (0 in expandedItems) ActivityExpandedDetail(null, stringResource(R.string.ws_activity_reviewing_request))
        } else {
            visibleItems.forEachIndexed { index, item ->
                ActivitySummaryRow(
                    item = item,
                    text = compactActivityText(item),
                    expanded = index in expandedItems,
                    showProgress = isRunning && !item.isComplete,
                    onToggle = {
                        expandedItems = if (index in expandedItems) expandedItems - index else expandedItems + index
                    },
                )
                if (index in expandedItems) ActivityExpandedDetail(item, activityDetail(item))
            }
        }
    }
}

@Composable
private fun AnimatedThinkingDots(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val transition = rememberInfiniteTransition(label = "thinking_dots")
    val dot1Offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                -3.5f at 220
                0f at 440
                0f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(0),
        ),
        label = "dot1",
    )
    val dot2Offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                -3.5f at 220
                0f at 440
                0f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(180),
        ),
        label = "dot2",
    )
    val dot3Offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0f at 0
                -3.5f at 220
                0f at 440
                0f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(360),
        ),
        label = "dot3",
    )

    val dot1Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0.35f at 0
                1f at 220
                0.35f at 440
                0.35f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(0),
        ),
        label = "dot1_alpha",
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0.35f at 0
                1f at 220
                0.35f at 440
                0.35f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(180),
        ),
        label = "dot2_alpha",
    )
    val dot3Alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1100
                0.35f at 0
                1f at 220
                0.35f at 440
                0.35f at 1100
            },
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(360),
        ),
        label = "dot3_alpha",
    )

    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(3.5.dp)
                .graphicsLayer { translationY = dot1Offset * density }
                .background(dotColor.copy(alpha = dot1Alpha), CircleShape),
        )
        Box(
            Modifier
                .size(3.5.dp)
                .graphicsLayer { translationY = dot2Offset * density }
                .background(dotColor.copy(alpha = dot2Alpha), CircleShape),
        )
        Box(
            Modifier
                .size(3.5.dp)
                .graphicsLayer { translationY = dot3Offset * density }
                .background(dotColor.copy(alpha = dot3Alpha), CircleShape),
        )
    }
}

@Composable
private fun ActivitySummaryRow(
    item: ActivityItem?,
    text: String,
    expanded: Boolean,
    showProgress: Boolean,
    onToggle: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            activityIcon(item),
            null,
            Modifier.size(16.dp),
            tint = muted,
        )
        Spacer(Modifier.width(9.dp))
        Text(text, Modifier.weight(1f), fontSize = 13.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (showProgress) {
            AnimatedThinkingDots(dotColor = muted)
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            if (expanded) stringResource(R.string.ws_collapse_activity) else stringResource(R.string.ws_expand_activity),
            Modifier.size(18.dp),
            tint = muted,
        )
    }
}

@Composable
private fun activityIcon(item: ActivityItem?): ImageVector {
    // "Files changed" is stored in the language active when it was recorded; match both
    // the current translation and the English title kept in older chat history.
    val filesChangedTitle = stringResource(R.string.vm_files_changed)
    if (item == null) return Icons.Default.AutoAwesome
    val task = item.title
        .removePrefix("Running ")
        .removeSuffix(" completed")
        .trim()
    return when {
        item.isCommand || task.equals("Bash", ignoreCase = true) -> Icons.Default.Terminal
        task.equals("Write", ignoreCase = true) ||
            task.equals("Edit", ignoreCase = true) ||
            task.equals("NotebookEdit", ignoreCase = true) -> Icons.Default.Edit
        task.equals("Read", ignoreCase = true) -> Icons.Default.Description
        task.equals("Glob", ignoreCase = true) ||
            task.equals("Grep", ignoreCase = true) -> Icons.Default.Search
        item.title == filesChangedTitle || task.contains("file", ignoreCase = true) -> Icons.Default.Description
        else -> Icons.Default.AutoAwesome
    }
}

@Composable
private fun ActivityExpandedDetail(item: ActivityItem?, detail: String) {
    if (item?.isCommand == true) {
        Text(
            detail,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 25.dp, end = 8.dp, bottom = 8.dp),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = FontFamily.Monospace,
        )
    } else {
        MarkdownText(
            markdown = detail,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 25.dp, end = 8.dp, bottom = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun compactActivityText(item: ActivityItem): String {
    return tamilActivitySummary(item)
}

/**
 * Formats agent activity steps into concise, natural one-line Tamil status sentences
 * so the user immediately understands what the agent is doing right now.
 */
private fun tamilActivitySummary(item: ActivityItem): String {
    val rawTitle = item.title.trim()
    val t = rawTitle.lowercase(Locale.US)
    val flatDetail = item.detail.replace(Regex("\\s+"), " ").trim()
    val shortTarget = flatDetail
        .substringBefore('\n')
        .let { line ->
            // Extract concise filename if a path is present
            if (line.contains('/') && line.length <= 140) {
                line.substringAfterLast('/').take(48)
            } else {
                line.take(65)
            }
        }
        .trim()
    val isCompleted = t.endsWith("completed") || item.isComplete
    return when {
        t == "think" -> if (item.isComplete) {
            "கோரிக்கையைப் பரிசீலித்து அடுத்த கட்டத்தைத் திட்டமிட்டேன்"
        } else {
            val tail = if (flatDetail.isNotBlank()) " — ${liveTail(flatDetail, 60)}" else ""
            "கோரிக்கையைப் பரிசீலித்து யோசிக்கிறேன்…$tail"
        }
        t.startsWith("task stopped") -> "பணி நிறுத்தப்பட்டது"
        t.startsWith("task completed") -> "பணி வெற்றிகரமாக முடிந்தது"
        t.contains("waiting") && t.contains("approval") -> "உங்கள் அனுமதிக்காகக் காத்திருக்கிறேன்…"
        t.contains("approved") -> "அனுமதி கிடைத்தது — தொடர்ந்து செய்கிறேன்"
        t.contains("rejected") -> "அனுமதி நிராகரிக்கப்பட்டது — வேறு வழியில் தொடர்கிறேன்"
        t.contains("read") || t.contains("view") || t.contains("open") -> {
            if (isCompleted) "$shortTarget கோப்பைப் படித்து முடித்தேன்"
            else "$shortTarget கோப்பைப் படித்துப் பார்க்கிறேன்…"
        }
        t.contains("edit") || t.contains("write") || t.contains("patch") || t.contains("replace") || t.contains("update") -> {
            if (isCompleted) "$shortTarget கோப்பில் மாற்றம் செய்தேன்"
            else "$shortTarget கோப்பில் மாற்றம் செய்கிறேன்…"
        }
        t.contains("bash") || t.contains("command") || t.contains("shell") || t.contains("terminal") || item.isCommand -> {
            val cmd = flatDetail.take(55)
            if (isCompleted) "கட்டளையை இயக்கி முடித்தேன்: $cmd"
            else "கட்டளையை இயக்குகிறேன்: $cmd"
        }
        t.contains("grep") || t.contains("glob") || t.contains("search") || t.contains("find") || t.contains("list") -> {
            if (isCompleted) "கோப்புகளில் தேடி முடித்தேன்: $shortTarget"
            else "கோப்புகளில் தேடிக்கொண்டிருக்கிறேன்: $shortTarget"
        }
        t.contains("web") || t.contains("fetch") || t.contains("browser") -> {
            if (isCompleted) "இணையத் தகவலைப் பெற்று முடித்தேன்"
            else "இணையத்தில் தகவல் தேடுகிறேன்…"
        }
        t.startsWith("running ") -> {
            val tool = rawTitle.removePrefix("Running ").trim()
            "$tool கருவியை இயக்குகிறேன்…"
        }
        t.endsWith(" completed") -> {
            val tool = rawTitle.removeSuffix(" completed").trim()
            "$tool முடிந்தது${if (shortTarget.isNotBlank()) " — $shortTarget" else ""}"
        }
        else -> {
            if (shortTarget.isNotBlank() && shortTarget != rawTitle) "$rawTitle — $shortTarget"
            else rawTitle
        }
    }
}

/** The last [max] characters of [text] on one line, with a leading ellipsis when cut. */
internal fun liveTail(text: String, max: Int): String {
    val flat = text.replace(Regex("\\s+"), " ").trim()
    return if (flat.length <= max) flat else "…" + flat.takeLast(max - 1).trimStart()
}

@Composable
private fun activityDetail(item: ActivityItem): String {
    if (item.title == "Think" && item.detail.contains("reasoning tokens processed", true)) {
        return stringResource(R.string.ws_activity_reviewed_request)
    }
    return item.detail.ifBlank { activityDisplayName(item) }
}

@Composable
private fun activityHeadline(items: List<ActivityItem>, seconds: Long, thinking: Boolean): String {
    val latest = items.lastOrNull()
    if (latest == null) return "கோரிக்கையைப் பரிசீலித்து அடுத்த கட்டத்தைத் திட்டமிடுகிறேன்… · ${formatDuration(seconds)}"
    return "${tamilActivitySummary(latest)} · ${formatDuration(seconds)}"
}

/**
 * Activity titles are stored as written: internal English markers ("Think", "Task stopped",
 * "Running <tool>", "<tool> completed") that the logic above parses, titles already localized
 * by MainViewModel, or English titles persisted by older versions. Translate at display time.
 */
@Composable
private fun activityDisplayName(item: ActivityItem): String {
    val legacyRes = legacyActivityTitles[item.title]
    return when {
        item.title == "Think" -> stringResource(R.string.ws_activity_think)
        item.title.startsWith("Task stopped") -> stringResource(R.string.ws_task_stopped)
        legacyRes != null -> stringResource(legacyRes)
        // "Running <tool>" / "<tool> completed" display as the tool name (a language-neutral ID).
        else -> activityName(item)
    }
}

/** English activity titles emitted by runtime bridges or saved by earlier app versions. */
private val legacyActivityTitles: Map<String, Int> = mapOf(
    "Understanding your request" to R.string.vm_understanding_request,
    "Changes kept" to R.string.vm_changes_kept,
    "Changes undone" to R.string.vm_changes_undone,
    "Undo unavailable" to R.string.vm_undo_unavailable,
    "Waiting for approval" to R.string.vm_waiting_approval,
    "Applying approved changes" to R.string.vm_applying_approved,
    "Action approved" to R.string.vm_action_approved,
    "Action rejected" to R.string.vm_action_rejected,
    "Files changed" to R.string.vm_files_changed,
    "Preview ready" to R.string.vm_preview_ready,
    "Task completed" to R.string.vm_task_completed,
    "Task interrupted" to R.string.vm_task_interrupted,
    "API key switched" to R.string.vm_api_key_switched,
    "Permission denied" to R.string.md_activity_permission_denied,
)

private fun activityName(item: ActivityItem): String = item.title
    .removePrefix("Running ")
    .removeSuffix(" completed")
    .replaceFirstChar { it.uppercase() }

@Composable
private fun completedProcessSummary(
    processItems: List<ActivityItem>,
    startedAtMillis: Long?,
    finishedAtMillis: Long?,
): String {
    val stopped = processItems.lastOrNull()?.title?.startsWith("Task stopped") == true
    val outcome = if (stopped) stringResource(R.string.ws_task_stopped) else stringResource(R.string.ws_task_completed)
    val steps = if (processItems.size == 1) stringResource(R.string.ws_steps_one) else stringResource(R.string.ws_steps_many, processItems.size)
    val duration = startedAtMillis?.let { start ->
        val end = finishedAtMillis ?: System.currentTimeMillis()
        formatDuration(((end - start) / 1000L).coerceAtLeast(0))
    }
    return if (duration != null) "$outcome · $duration · $steps" else "$outcome · $steps"
}

@Composable
private fun rememberLiveElapsedSeconds(startedAtMillis: Long): Int {
    var seconds by remember(startedAtMillis) {
        mutableIntStateOf(((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(0))
    }
    LaunchedEffect(startedAtMillis) {
        while (true) {
            delay(1_000)
            seconds = ((System.currentTimeMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        }
    }
    return seconds
}

@Composable
private fun formatDuration(totalSeconds: Long): String = when {
    totalSeconds >= 3_600 -> stringResource(R.string.ws_duration_hm, totalSeconds / 3_600, (totalSeconds % 3_600) / 60)
    totalSeconds >= 60 -> stringResource(R.string.ws_duration_ms, totalSeconds / 60, totalSeconds % 60)
    else -> stringResource(R.string.ws_duration_s, totalSeconds)
}

private data class ChatTokenStats(
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int,
    val windowLimit: Int,
    val compactAt: Int,
    val percent: Int,
    val progress: Float,
    val estimatedCostUsd: Double,
    val messageCount: Int,
)

private fun estimateTokenCount(text: String): Int {
    if (text.isBlank()) return 0
    var ascii = 0
    var nonAscii = 0
    for (ch in text) {
        if (ch.code < 128) ascii++ else nonAscii++
    }
    return ((ascii / 4.0) + (nonAscii / 1.8)).toInt().coerceAtLeast(1)
}

private fun formatTokenCount(tokens: Int): String = when {
    tokens >= 1_000_000 -> String.format(Locale.US, "%.1fM", tokens / 1_000_000.0)
    tokens >= 10_000 -> "${tokens / 1_000}k"
    tokens >= 1_000 -> String.format(Locale.US, "%.1fk", tokens / 1_000.0)
    else -> "$tokens"
}

private fun contextWindowForAgent(agentKind: AgentKind, model: String): Pair<Int, Int> {
    val m = model.lowercase(Locale.US)
    return when {
        agentKind == AgentKind.ANTIGRAVITY || m.contains("gemini") || m.contains("gpt-4.1") -> 1_000_000 to 838_000
        agentKind == AgentKind.CLAUDE_CODE || m.contains("claude") -> 200_000 to 160_000
        else -> 128_000 to 100_000
    }
}

private fun estimateTokenCostUsd(agentKind: AgentKind, model: String, inputTokens: Int, outputTokens: Int): Double {
    if (agentKind == AgentKind.ANTIGRAVITY) return 0.0
    val m = model.lowercase(Locale.US)
    val (inRate, outRate) = when {
        m.contains("gpt-4.1-mini") -> 0.40 to 1.60
        m.contains("gpt-4.1") -> 2.00 to 8.00
        m.contains("gpt-4o-mini") -> 0.15 to 0.60
        m.contains("gpt-4o") -> 2.50 to 10.00
        m.contains("o3-mini") || m.contains("o4-mini") -> 1.10 to 4.40
        m.contains("deepseek") -> 0.27 to 1.10
        m.contains("claude") || agentKind == AgentKind.CLAUDE_CODE -> 3.00 to 15.00
        else -> 0.0 to 0.0
    }
    return (inputTokens / 1_000_000.0) * inRate + (outputTokens / 1_000_000.0) * outRate
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    project: Project? = null,
    readOnly: Boolean = false,
    compactMode: Boolean = false,
    readAloudQueueAfter: List<ReadAloudEntry> = emptyList(),
    onRunInTerminal: (String) -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onCopy: () -> Unit = {},
    onEdit: (() -> Unit)? = null,
    onReload: () -> Unit = {},
    onShowTiming: () -> Unit = {},
    onToggleSave: () -> Unit = {},
    onPin: () -> Unit = {},
    onShare: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val displayedText = if (!message.fromUser && message.text == "Hi! Tell me what you want to build or change.") {
        stringResource(R.string.chat_welcome)
    } else {
        message.text
    }
    val ageTint = chatBubbleAgeColor(chatAgeTier(message.createdAt), message.fromUser)
    val bubbleTextColor = autoContrastTextColor(ageTint)
    val bubbleSecondaryColor = autoContrastSecondaryTextColor(ageTint)
    val bubbleLinkColor = autoContrastLinkColor(ageTint)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top,
        ) {
        Surface(
            color = ageTint,
            contentColor = bubbleTextColor,
            shape = RoundedCornerShape(18.dp),
            modifier = if (message.fromUser) {
                Modifier.fillMaxWidth(.82f)
            } else {
                Modifier.weight(1f)
            },
        ) {
            Column(Modifier.padding(top = 12.dp)) {
                if (displayedText.isNotBlank()) {
                    if (message.fromUser) {
                        SelectionContainer {
                            Text(
                                text = rememberLinkifiedPlainText(
                                    text = message.text,
                                    linkColor = bubbleLinkColor,
                                ),
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = bubbleTextColor,
                            )
                        }
                    } else {
                        val isCollapsible = compactMode && displayedText.length > 260
                        var expandedInCompact by remember(message.id, compactMode) { mutableStateOf(false) }
                        val shownMarkdown = if (isCollapsible && !expandedInCompact) {
                            displayedText.take(240).substringBeforeLast(' ').ifBlank { displayedText.take(240) } + "…"
                        } else {
                            displayedText
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                        ) {
                            SelectionContainer(Modifier.fillMaxWidth()) {
                                MarkdownText(
                                    markdown = shownMarkdown,
                                    color = bubbleTextColor,
                                    onRunCode = onRunInTerminal,
                                )
                            }
                            if (isCollapsible) {
                                Text(
                                    text = if (expandedInCompact) "Show less ▴" else "Show more ▾",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = bubbleLinkColor,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clickable { expandedInCompact = !expandedInCompact },
                                )
                            }
                        }
                    }
                }
                if (!message.fromUser && message.workedMillis > 0L) {
                    Text(
                        text = stringResource(R.string.ws_worked_for, formatDuration((message.workedMillis / 1_000L).coerceAtLeast(1L))),
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp),
                        color = bubbleSecondaryColor,
                        fontSize = 11.sp,
                    )
                }
                if (message.attachments.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.attachments.forEach { attachment ->
                            AttachmentChip(
                                attachment = attachment,
                                project = project,
                                onOpen = { onOpenAttachment(attachment) },
                                onRemove = null,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        if (!message.fromUser && displayedText.isNotBlank()) {
            Spacer(Modifier.width(6.dp))
            MessageReadAloudButton(
                messageId = "proj:${message.id}",
                text = displayedText,
                queueAfter = readAloudQueueAfter,
                modifier = Modifier.padding(top = 6.dp, end = 2.dp),
            )
        }
        }
        MessageActionRow(
            message = message,
            alignEnd = message.fromUser,
            readOnly = readOnly,
            readAloudQueueAfter = readAloudQueueAfter,
            onCopy = onCopy,
            onEdit = onEdit,
            onReload = onReload,
            onShowTiming = onShowTiming,
            onToggleSave = onToggleSave,
            onPin = onPin,
            onShare = onShare,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun MessageActionRow(
    message: ChatMessage,
    alignEnd: Boolean,
    readOnly: Boolean,
    readAloudQueueAfter: List<ReadAloudEntry> = emptyList(),
    onCopy: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onReload: () -> Unit,
    onShowTiming: () -> Unit,
    onToggleSave: () -> Unit,
    onPin: () -> Unit = {},
    onShare: () -> Unit = {},
    onDelete: () -> Unit,
) {
    val customBg = LocalChatAgePalette.current.background
    val muted = customBg?.let { autoContrastSecondaryTextColor(it) }
        ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    val disabledTint = customBg?.let { autoContrastSecondaryTextColor(it).copy(alpha = 0.35f) }
        ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
    val savedTint = MaterialTheme.colorScheme.primary
    var justCopied by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(1_400)
            justCopied = false
        }
    }
    val pinFolderLabel = message.pinFolder?.takeIf { message.isPinned && it.isNotBlank() }
    val savedFolderLabel = message.savedFolder?.takeIf { message.isSaved && it.isNotBlank() }
    val actionTimestamp = remember(message.createdAt) {
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(message.createdAt.toEpochMilli()))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, start = 4.dp, end = 4.dp),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (alignEnd) {
                Text(
                    text = actionTimestamp,
                    fontSize = 10.sp,
                    color = muted,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
            IconButton(
                onClick = {
                    onCopy()
                    justCopied = true
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (justCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = stringResource(R.string.chat_action_copy),
                    modifier = Modifier.size(17.dp),
                    tint = if (justCopied) savedTint else muted,
                )
            }
            if (onEdit != null) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit message",
                        modifier = Modifier.size(17.dp),
                        tint = muted,
                    )
                }
            }
            IconButton(
                onClick = onReload,
                enabled = !readOnly,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.chat_action_reload),
                    modifier = Modifier.size(18.dp),
                    tint = if (!readOnly) muted else disabledTint,
                )
            }
            IconButton(
                onClick = onShowTiming,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = stringResource(R.string.chat_action_timing),
                    modifier = Modifier.size(18.dp),
                    tint = muted,
                )
            }
            IconButton(
                onClick = onToggleSave,
                enabled = !readOnly,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (message.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (message.isSaved) R.string.chat_action_unsave else R.string.chat_action_save,
                    ),
                    modifier = Modifier.size(18.dp),
                    tint = when {
                        readOnly -> disabledTint
                        message.isSaved -> savedTint
                        else -> muted
                    },
                )
            }
            IconButton(
                onClick = onPin,
                enabled = !readOnly,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (message.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = stringResource(R.string.chat_action_pin),
                    modifier = Modifier.size(17.dp),
                    tint = when {
                        readOnly -> disabledTint
                        message.isPinned -> savedTint
                        else -> muted
                    },
                )
            }
            IconButton(
                onClick = onShare,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(R.string.chat_action_share),
                    modifier = Modifier.size(17.dp),
                    tint = muted,
                )
            }
            IconButton(
                onClick = onDelete,
                enabled = !readOnly,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    modifier = Modifier.size(18.dp),
                    tint = if (!readOnly) muted else disabledTint,
                )
            }
            if (!message.fromUser && message.text.isNotBlank()) {
                MessageReadAloudButton(
                    messageId = "proj:${message.id}",
                    text = message.text,
                    queueAfter = readAloudQueueAfter,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (!alignEnd) {
                Text(
                    text = actionTimestamp,
                    fontSize = 10.sp,
                    color = muted,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        if (pinFolderLabel != null || savedFolderLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 2.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, if (alignEnd) Alignment.End else Alignment.Start),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pinFolderLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = savedTint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .clickable(enabled = !readOnly, onClick = onPin),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(10.dp), tint = savedTint)
                            Text(
                                text = pinFolderLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = savedTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (savedFolderLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = savedTint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .clickable(enabled = !readOnly, onClick = onToggleSave),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(11.dp), tint = savedTint)
                            Text(
                                text = savedFolderLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = savedTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageTimingDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm:ss a", Locale.getDefault()) }
    val formattedDate = remember(message.createdAt) {
        dateFormat.format(Date(message.createdAt.toEpochMilli()))
    }
    val relativeText = remember(message.createdAt) {
        val diffSeconds = ((System.currentTimeMillis() - message.createdAt.toEpochMilli()) / 1_000L).coerceAtLeast(0L)
        when {
            diffSeconds < 60 -> "Just now"
            diffSeconds < 3_600 -> "${diffSeconds / 60}m ago"
            diffSeconds < 86_400 -> "${diffSeconds / 3_600}h ago"
            else -> "${diffSeconds / 86_400}d ago"
        }
    }
    val wordCount = remember(message.text) {
        message.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_timing_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (message.fromUser) stringResource(R.string.chat_timing_sender_user)
                    else stringResource(R.string.chat_timing_sender_agent),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = formattedDate,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
                Text(
                    text = relativeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                if (message.workedMillis > 0L) {
                    Text(
                        text = stringResource(
                            R.string.ws_worked_for,
                            formatDuration((message.workedMillis / 1_000L).coerceAtLeast(1L)),
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.chat_timing_length, wordCount, message.text.length),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
                if (message.attachments.isNotEmpty()) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.an_attachments,
                            message.attachments.size,
                            message.attachments.size,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

private val attachmentImageExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "heif")

private val attachmentPreviewCache = object : LruCache<String, ImageBitmap>(10 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        (value.width * value.height * 4).coerceAtLeast(1)
}

private fun isImageAttachment(attachment: ChatAttachment): Boolean {
    if (attachment.mimeType.startsWith("image/", ignoreCase = true)) return true
    val pathExt = attachment.relativePath.substringAfterLast('.', "").lowercase(Locale.US)
    val nameExt = attachment.displayName.substringAfterLast('.', "").lowercase(Locale.US)
    return pathExt in attachmentImageExtensions || nameExt in attachmentImageExtensions
}

private val attachmentAudioExtensions = setOf("m4a", "mp3", "wav", "ogg", "aac", "flac", "3gp")

private fun isAudioAttachment(attachment: ChatAttachment): Boolean {
    if (attachment.mimeType.startsWith("audio/", ignoreCase = true)) return true
    val pathExt = attachment.relativePath.substringAfterLast('.', "").lowercase(Locale.US)
    val nameExt = attachment.displayName.substringAfterLast('.', "").lowercase(Locale.US)
    return pathExt in attachmentAudioExtensions || nameExt in attachmentAudioExtensions
}

private val attachmentVideoExtensions = setOf("mp4", "m4v", "mov", "mkv", "webm", "avi", "3gp")

private fun isVideoAttachment(attachment: ChatAttachment): Boolean {
    if (attachment.mimeType.startsWith("video/", ignoreCase = true)) return true
    val pathExt = attachment.relativePath.substringAfterLast('.', "").lowercase(Locale.US)
    val nameExt = attachment.displayName.substringAfterLast('.', "").lowercase(Locale.US)
    return pathExt in attachmentVideoExtensions || nameExt in attachmentVideoExtensions
}

private fun decodeAttachmentVideoThumbnail(file: File): ImageBitmap? {
    val cacheKey = "video:${file.absolutePath}:${file.lastModified()}:${file.length()}"
    attachmentPreviewCache.get(cacheKey)?.let { return it }
    val bitmap = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            frame?.asImageBitmap()
        } finally {
            retriever.release()
        }
    }.getOrNull() ?: return null
    attachmentPreviewCache.put(cacheKey, bitmap)
    return bitmap
}

@Composable
private fun rememberAttachmentVideoThumbnail(
    project: Project?,
    attachment: ChatAttachment,
): ImageBitmap? {
    val context = LocalContext.current
    val thumb by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = project?.id,
        key2 = project?.rootPath,
        key3 = "${attachment.relativePath}:${attachment.sizeBytes}",
    ) {
        value = withContext(Dispatchers.IO) {
            val file = resolveAttachmentFile(context, project, attachment.relativePath) ?: return@withContext null
            decodeAttachmentVideoThumbnail(file)
        }
    }
    return thumb
}

private fun resolveAttachmentFile(context: Context, project: Project?, relativePath: String): File? {
    val activeProject = project ?: return null
    if (relativePath.isBlank()) return null
    return runCatching {
        val base = File(context.filesDir, "workspaces/${activeProject.id}").canonicalFile
        val root = if (activeProject.rootPath.isBlank()) {
            base
        } else {
            val selected = File(base, activeProject.rootPath).canonicalFile
            if (!selected.toPath().startsWith(base.toPath())) return null
            selected
        }
        val file = File(root, relativePath).canonicalFile
        if (file.isFile && file.toPath().startsWith(root.toPath())) file else null
    }.getOrNull()
}

private fun decodeAttachmentImage(file: File, maxDimensionPx: Int, useCache: Boolean): ImageBitmap? {
    val cacheKey = "${file.absolutePath}:${file.lastModified()}:${file.length()}:$maxDimensionPx"
    if (useCache) {
        attachmentPreviewCache.get(cacheKey)?.let { return it }
    }
    val bitmap = runCatching {
        val source = ImageDecoder.createSource(file)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcWidth = info.size.width
            val srcHeight = info.size.height
            val longest = maxOf(srcWidth, srcHeight)
            if (longest > maxDimensionPx && maxDimensionPx > 0) {
                val scale = maxDimensionPx.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (srcWidth * scale).toInt().coerceAtLeast(1),
                    (srcHeight * scale).toInt().coerceAtLeast(1),
                )
            }
        }.asImageBitmap()
    }.getOrNull() ?: return null
    if (useCache) {
        attachmentPreviewCache.put(cacheKey, bitmap)
    }
    return bitmap
}

@Composable
private fun rememberAttachmentImage(
    project: Project?,
    attachment: ChatAttachment,
    maxDimensionPx: Int,
    useCache: Boolean = true,
): ImageBitmap? {
    val context = LocalContext.current
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = project?.id,
        key2 = project?.rootPath,
        key3 = "${attachment.relativePath}:${attachment.sizeBytes}:$maxDimensionPx:$useCache",
    ) {
        value = withContext(Dispatchers.IO) {
            val file = resolveAttachmentFile(context, project, attachment.relativePath) ?: return@withContext null
            decodeAttachmentImage(file, maxDimensionPx, useCache)
        }
    }
    return imageBitmap
}

@Composable
private fun AttachmentChip(
    attachment: ChatAttachment,
    project: Project? = null,
    onOpen: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) {
    val isImage = isImageAttachment(attachment)
    val isAudio = isAudioAttachment(attachment)
    val isVideo = isVideoAttachment(attachment)
    val context = LocalContext.current
    if (isAudio && project != null) {
        val audioFile = remember(project.id, project.rootPath, attachment.relativePath, attachment.sizeBytes) {
            resolveAttachmentFile(context, project, attachment.relativePath)
        }
        InlineAudioPlayer(
            playbackKey = "${project.id}:${attachment.id}:${attachment.relativePath}",
            audioFile = audioFile,
            displayName = attachment.displayName,
            sizeLabel = formatFileSize(attachment.sizeBytes),
            compact = onRemove != null,
            onOpen = onOpen,
            onRemove = onRemove,
        )
        return
    }
    if (isVideo && project != null) {
        val videoThumb = rememberAttachmentVideoThumbnail(project = project, attachment = attachment)
        if (onRemove != null) {
            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(Modifier.fillMaxSize()) {
                    if (videoThumb != null) {
                        Image(
                            bitmap = videoThumb,
                            contentDescription = attachment.displayName,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Videocam, null, Modifier.size(26.dp), tint = PocketOrange)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp), tint = Color.White)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .background(Color.Black.copy(alpha = 0.68f), CircleShape)
                            .clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Close, stringResource(R.string.ws_remove_attachment), Modifier.size(14.dp), tint = Color.White)
                    }
                }
            }
            return
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 200.dp)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    if (videoThumb != null) {
                        Image(
                            bitmap = videoThumb,
                            contentDescription = attachment.displayName,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 200.dp),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(Icons.Default.Videocam, null, Modifier.size(36.dp), tint = Color.White.copy(alpha = 0.8f))
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.Black.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.PlayArrow, stringResource(R.string.video_preview_title), Modifier.size(26.dp), tint = Color.White)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Videocam, null, Modifier.size(14.dp), tint = PocketOrange)
                    Text(
                        text = attachment.displayName,
                        modifier = Modifier.weight(1f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${stringResource(R.string.video_attachment)} · ${formatFileSize(attachment.sizeBytes)}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }
    val previewBitmap = if (isImage && project != null) {
        rememberAttachmentImage(
            project = project,
            attachment = attachment,
            maxDimensionPx = if (onRemove != null) 280 else 720,
        )
    } else {
        null
    }

    if (isImage && previewBitmap != null) {
        if (onRemove != null) {
            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(Modifier.fillMaxSize()) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = attachment.displayName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .background(Color.Black.copy(alpha = 0.68f), CircleShape)
                            .clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.ws_remove_attachment),
                            modifier = Modifier.size(14.dp),
                            tint = Color.White,
                        )
                    }
                }
            }
            return
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = attachment.displayName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp),
                    contentScale = ContentScale.Crop,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = attachment.displayName,
                        modifier = Modifier.weight(1f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatFileSize(attachment.sizeBytes),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    val icon = when {
        isImage -> Icons.Default.Image
        isVideo -> Icons.Default.Videocam
        isAudio -> Icons.Default.Mic
        else -> Icons.Default.Description
    }
    Surface(
        modifier = Modifier.then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(start = 9.dp, end = if (onRemove == null) 10.dp else 3.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(17.dp), tint = PocketOrange)
            Spacer(Modifier.width(7.dp))
            Column(Modifier.widthIn(max = 180.dp)) {
                Text(attachment.displayName, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatFileSize(attachment.sizeBytes), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Close, stringResource(R.string.ws_remove_attachment), Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun ApprovalCard(request: ToolRequest, onApproval: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = PocketOrange)
                Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.ws_review_action), fontWeight = FontWeight.Bold)
            }
            Text(request.explanation)
            request.affectedPaths.forEach { Text("• $it", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onApproval(false) }, Modifier.weight(1f)) { Text(stringResource(R.string.ws_reject)) }
                Button(onClick = { onApproval(true) }, Modifier.weight(1f)) { Text(stringResource(R.string.ws_allow_once)) }
            }
        }
    }
}

@Composable
private fun FilesTab(files: List<WorkspaceEntry>, loading: Boolean, onRefresh: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ws_project_files), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, stringResource(R.string.ws_refresh_files)) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (!loading && files.isEmpty()) {
            item { EmptyState(Icons.Default.Folder, stringResource(R.string.workspace_no_files), stringResource(R.string.workspace_no_files_description)) }
        }
        items(files, key = { it.path }) { entry ->
            Row(
                Modifier.fillMaxWidth().padding(start = (entry.depth * 20).dp).padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                    null,
                    tint = if (entry.isDirectory) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(11.dp))
                Text(entry.name, Modifier.weight(1f))
                if (!entry.isDirectory) {
                    Text(formatFileSize(entry.sizeBytes), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> "%.1f KB".format(bytes / 1_024.0)
    else -> "%.1f MB".format(bytes / 1_048_576.0)
}

@Composable
private fun ChangesTab(
    changes: List<ChangeItem>,
    onUndo: () -> Unit,
    onKeep: () -> Unit,
    onUndoFile: (String) -> Unit,
    onKeepFile: (String) -> Unit,
) {
    var expandedPath by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(stringResource(R.string.tab_changes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.ws_review_ai_changes), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (changes.isEmpty()) item { EmptyState(Icons.Default.Code, stringResource(R.string.ws_no_changes_yet), stringResource(R.string.ws_no_changes_desc)) }
        items(changes, key = { it.path }) { change ->
            val expanded = expandedPath == change.path
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable { expandedPath = if (expanded) null else change.path }.padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Description, null)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(change.path, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(
                                if (expanded) stringResource(R.string.ws_hide_diff) else stringResource(R.string.ws_tap_review_diff),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("+${change.additions}", color = PocketGreen)
                        Spacer(Modifier.width(7.dp))
                        Text("-${change.deletions}", color = MaterialTheme.colorScheme.error)
                    }
                    if (expanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(
                            Modifier.fillMaxWidth().background(Color(0xFF0B0E14)).horizontalScroll(rememberScrollState()),
                        ) {
                            change.diffLines.forEach { line -> DiffLineRow(line) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    expandedPath = null
                                    onUndoFile(change.path)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.ws_undo_file)) }
                            Button(
                                onClick = {
                                    expandedPath = null
                                    onKeepFile(change.path)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.ws_keep_file)) }
                        }
                    }
                }
            }
        }
        if (changes.isNotEmpty()) item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedButton(onClick = onUndo, Modifier.weight(1f)) { Text(stringResource(R.string.ws_undo_task)) }
                Button(onClick = onKeep, Modifier.weight(1f)) { Text(stringResource(R.string.chat_keep_changes)) }
            }
        }
    }
}

@Composable
private fun DiffLineRow(line: DiffLine) {
    val marker = when (line.type) {
        DiffLineType.ADDITION -> "+"
        DiffLineType.DELETION -> "-"
        DiffLineType.CONTEXT -> " "
        DiffLineType.INFO -> "·"
    }
    val background = when (line.type) {
        DiffLineType.ADDITION -> Color(0xFF123226)
        DiffLineType.DELETION -> Color(0xFF3A1D22)
        else -> Color.Transparent
    }
    val foreground = when (line.type) {
        DiffLineType.ADDITION -> Color(0xFF83E6B8)
        DiffLineType.DELETION -> Color(0xFFFFA4A4)
        DiffLineType.INFO -> Color(0xFF8993A4)
        DiffLineType.CONTEXT -> Color(0xFFD5DAE3)
    }
    val oldNumber = line.oldLine?.toString().orEmpty().padStart(4)
    val newNumber = line.newLine?.toString().orEmpty().padStart(4)
    Text(
        text = "$oldNumber $newNumber  $marker ${line.text}",
        modifier = Modifier.fillMaxWidth().background(background).padding(horizontal = 8.dp, vertical = 2.dp),
        color = foreground,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        softWrap = false,
    )
}

@Composable
private fun PreviewTab(ready: Boolean, url: String?) {
    var address by rememberSaveable(url) { mutableStateOf(if (ready) url.orEmpty() else "") }
    var activeUrl by rememberSaveable(url) { mutableStateOf(if (ready) url else null) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val localUrlError = stringResource(R.string.ws_preview_use_local_url)
    val externalBlockedError = stringResource(R.string.ws_preview_external_blocked)

    val navigate = {
        val normalized = normalizePreviewUrl(address)
        if (normalized == null) {
            addressError = localUrlError
        } else {
            addressError = null
            address = normalized
            activeUrl = normalized
        }
    }

    LaunchedEffect(ready, url) {
        if (ready && !url.isNullOrBlank() && activeUrl == null) {
            normalizePreviewUrl(url)?.let {
                address = it
                activeUrl = it
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            tonalElevation = 1.dp,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            addressError = null
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(stringResource(R.string.workspace_preview_url)) },
                        placeholder = { Text("localhost:3000") },
                        leadingIcon = {
                            Box(
                                Modifier.size(8.dp).background(
                                    if (activeUrl != null) PocketGreen else MaterialTheme.colorScheme.outline,
                                    CircleShape,
                                ),
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = navigate) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = stringResource(R.string.ws_open_url))
                            }
                        },
                        isError = addressError != null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { navigate() }),
                    )
                    IconButton(
                        onClick = { webView?.reload() ?: navigate() },
                        enabled = address.isNotBlank(),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.ws_refresh_preview))
                    }
                }
                if (addressError != null) {
                    Text(
                        addressError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 16.dp, top = 3.dp),
                    )
                } else if (loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 5.dp))
                }
            }
        }
        val targetUrl = activeUrl
        if (targetUrl == null) {
            EmptyState(Icons.Default.PlayArrow, stringResource(R.string.workspace_preview_not_running), stringResource(R.string.workspace_preview_not_running_description))
        } else {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        webView = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loading = newProgress < 100
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val target = request?.url ?: return true
                                if (!target.isLoopbackPreviewUrl()) {
                                    addressError = externalBlockedError
                                    return true
                                }
                                address = target.toString()
                                return false
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val target = request?.url ?: return blockedPreviewResponse()
                                return if (target.isLoopbackPreviewUrl()) null else blockedPreviewResponse()
                            }
                        }
                        loadUrl(targetUrl)
                    }
                },
                update = { current ->
                    webView = current
                    if (current.url != targetUrl) current.loadUrl(targetUrl)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun normalizePreviewUrl(input: String): String? {
    val raw = input.trim()
    if (raw.isBlank()) return null
    val withScheme = if ("://" in raw) raw else "http://$raw"
    val parsed = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return null
    if (!parsed.isLoopbackPreviewUrl() || parsed.host.isNullOrBlank()) return null
    return if (parsed.host == "0.0.0.0") {
        parsed.buildUpon().encodedAuthority(
            buildString {
                append("127.0.0.1")
                if (parsed.port >= 0) append(":${parsed.port}")
            },
        ).build().toString()
    } else {
        parsed.toString()
    }
}

private fun Uri.isLoopbackPreviewUrl(): Boolean =
    scheme in setOf("data", "blob", "about") ||
        (scheme in setOf("http", "https", "ws", "wss") && host in setOf("127.0.0.1", "localhost", "0.0.0.0"))

private fun blockedPreviewResponse(): WebResourceResponse =
    WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))

@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String) {
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text(title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier, compact: Boolean = false) {
    val size = if (compact) 32.dp else 50.dp
    val iconSize = if (compact) 17.dp else 24.dp
    val cornerRadius = if (compact) 9.dp else 14.dp
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .size(size)
            .background(
                color = primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(cornerRadius),
            )
            .border(
                width = 1.dp,
                color = primary.copy(alpha = 0.32f),
                shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Terminal,
            contentDescription = "Mobile Harness",
            modifier = Modifier.size(iconSize),
            tint = primary,
        )
    }
}

private fun formatAudioClock(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%d:%02d", min, sec)
}

/** Crisp 56x56 rounded thumbnail preview for image and video files inside the Files tab. */
@Composable
private fun FilesMediaThumbnail(
    file: File,
    isVideo: Boolean,
) {
    var thumbnail by remember(file.absolutePath, file.lastModified(), isVideo) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }
    LaunchedEffect(file.absolutePath, file.lastModified(), isVideo) {
        thumbnail = withContext(Dispatchers.IO) {
            runCatching {
                if (isVideo) {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?.let { bmp ->
                                val scaled = android.graphics.Bitmap.createScaledBitmap(bmp, 144, 144, true)
                                if (scaled !== bmp) bmp.recycle()
                                scaled.asImageBitmap()
                            }
                    } finally {
                        runCatching { retriever.release() }
                    }
                } else {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 240) sample *= 2
                    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val img = thumbnail
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = file.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (isVideo) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else {
            Icon(
                imageVector = if (isVideo) Icons.Default.PlayArrow else Icons.Default.Image,
                contentDescription = null,
                tint = PocketOrange.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ChatMediaPreviewDialog(
    entry: WorkspaceEntry,
    file: File,
    mediaKind: String,
    onDismiss: () -> Unit,
    onGoToChat: () -> Unit,
) {
    val ctx = LocalContext.current
    val isImage = mediaKind == "image"
    val isVideo = mediaKind == "video"
    val isAudio = mediaKind == "audio"

    var fullBitmap by remember(file.absolutePath, file.lastModified(), mediaKind) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }
    var loadFailed by remember(file.absolutePath, file.lastModified(), mediaKind) {
        mutableStateOf(false)
    }
    LaunchedEffect(file.absolutePath, file.lastModified(), mediaKind) {
        if (!isImage && !isVideo) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                if (isVideo) {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(file.absolutePath)
                        retriever.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?.asImageBitmap()
                    } finally {
                        runCatching { retriever.release() }
                    }
                } else {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > 2048) sample *= 2
                    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
        fullBitmap = decoded
        loadFailed = decoded == null
    }

    val playbackKey = "preview:${file.absolutePath}"
    val isAudioActive = isAudio && InlineAudioPlaybackManager.activeKey == playbackKey
    val isAudioPlaying = isAudioActive && InlineAudioPlaybackManager.isPlaying
    LaunchedEffect(isAudioPlaying) {
        while (isAudioPlaying) {
            InlineAudioPlaybackManager.pollPosition()
            kotlinx.coroutines.delay(200)
        }
    }

    var scale by remember(file.absolutePath) { mutableStateOf(1f) }
    var offsetX by remember(file.absolutePath) { mutableStateOf(0f) }
    var offsetY by remember(file.absolutePath) { mutableStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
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
                // Top toolbar with file name, size, and Close (X) button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = entry.name,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatFileSize(file.length()),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(onClick = onDismiss),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close preview",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Center preview area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isImage -> {
                            val bmp = fullBitmap
                            when {
                                bmp != null -> Image(
                                    bitmap = bmp,
                                    contentDescription = entry.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            translationX = offsetX
                                            translationY = offsetY
                                        }
                                        .pointerInput(file.absolutePath) {
                                            detectTapGestures(
                                                onDoubleTap = {
                                                    if (scale > 1.05f) {
                                                        scale = 1f
                                                        offsetX = 0f
                                                        offsetY = 0f
                                                    } else {
                                                        scale = 2.5f
                                                    }
                                                },
                                            )
                                        }
                                        .pointerInput(file.absolutePath) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                                scale = nextScale
                                                if (nextScale > 1.01f) {
                                                    offsetX += pan.x
                                                    offsetY += pan.y
                                                } else {
                                                    offsetX = 0f
                                                    offsetY = 0f
                                                }
                                            }
                                        },
                                )
                                loadFailed -> Text(
                                    text = "Unable to preview image",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 14.sp,
                                )
                                else -> CircularProgressIndicator(color = PocketOrange)
                            }
                        }
                        isVideo -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable {
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, "video/*")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            ctx.startActivity(Intent.createChooser(intent, "Play video"))
                                        }.onFailure {
                                            Toast.makeText(ctx, "No video player found", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                val bmp = fullBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = entry.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 460.dp),
                                    )
                                } else {
                                    Spacer(Modifier.height(220.dp))
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Play video",
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp),
                                        )
                                    }
                                }
                            }
                        }
                        isAudio -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF1E1E24),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isAudioPlaying) PocketOrange else PocketOrange.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clickable {
                                                InlineAudioPlaybackManager.toggle(playbackKey, file) {
                                                    Toast.makeText(ctx, "Could not play audio", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isAudioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isAudioPlaying) "Pause" else "Play",
                                                tint = if (isAudioPlaying) Color(0xFF1F1105) else PocketOrange,
                                                modifier = Modifier.size(34.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.name,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isAudioActive) {
                                        val total = InlineAudioPlaybackManager.durationMs.coerceAtLeast(1)
                                        val pos = InlineAudioPlaybackManager.positionMs.coerceIn(0, total)
                                        val fraction = (pos.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                        LinearProgressIndicator(
                                            progress = { fraction },
                                            color = PocketOrange,
                                            trackColor = Color.White.copy(alpha = 0.15f),
                                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                        )
                                        Text(
                                            text = "${formatAudioClock(pos)} / ${formatAudioClock(total)}",
                                            color = Color.White.copy(alpha = 0.75f),
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom action bar: Go to this chat
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onGoToChat,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PocketOrange,
                            contentColor = Color(0xFF1F1105),
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Go to this chat",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
