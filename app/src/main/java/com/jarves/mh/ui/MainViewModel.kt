package com.jarves.mh.ui

import android.app.Application
import android.app.ActivityManager
import android.Manifest
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.os.SystemClock
import android.os.Build
import android.os.StatFs
import android.os.Debug
import android.system.Os
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.jarves.mh.BuildConfig
import com.jarves.mh.R
import com.jarves.mh.data.ApiKeyVault
import com.jarves.mh.data.ApiKeyInfo
import com.jarves.mh.data.AppPreferences
import com.jarves.mh.model.ActivityItem
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.AgentPermissionMode
import com.jarves.mh.model.ChangeItem
import com.jarves.mh.model.RiskLevel
import com.jarves.mh.model.ChatMessage
import com.jarves.mh.model.ChatAttachment
import com.jarves.mh.model.DevStack
import com.jarves.mh.model.Project
import com.jarves.mh.model.ProjectKind
import com.jarves.mh.model.ProjectType
import com.jarves.mh.model.AndroidTemplate
import com.jarves.mh.model.ProjectChat
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.RuntimeEvent
import com.jarves.mh.model.ToolRequest
import com.jarves.mh.model.WorkspaceEntry
import com.jarves.mh.model.projectSlug
import com.jarves.mh.model.generateQuickChatIdentity
import com.jarves.mh.model.providerProtocolForAgent
import com.jarves.mh.network.ConnectionValidation
import com.jarves.mh.network.ModelDiscoveryResult
import com.jarves.mh.network.ProviderApiClient
import com.jarves.mh.network.GitHubRepository
import com.jarves.mh.runtime.ClaudeRuntimeBridge
import com.jarves.mh.runtime.DshRuntimeBridge
import com.jarves.mh.runtime.AgentRegistry
import com.jarves.mh.runtime.AgentUpdateInfo
import com.jarves.mh.runtime.AntigravityAuthController
import com.jarves.mh.runtime.AntigravityAuthState
import com.jarves.mh.runtime.AntigravityAuthStatus
import com.jarves.mh.runtime.AntigravityRuntimeBridge
import com.jarves.mh.runtime.NativeSpawnProcess
import com.jarves.mh.runtime.WorkspaceGit
import com.jarves.mh.runtime.WorkspaceGitDiff
import com.jarves.mh.runtime.WorkspaceGitStatus
import com.jarves.mh.runtime.RuntimeInstallProgress
import com.jarves.mh.runtime.RuntimeInstaller
import com.jarves.mh.runtime.RuntimeSetupController
import com.jarves.mh.runtime.RuntimeSetupService
import com.jarves.mh.runtime.RuntimeSetupSnapshot
import com.jarves.mh.runtime.RuntimeSetupStatus
import com.jarves.mh.runtime.readHeadBytes
import com.jarves.mh.runtime.readTailText
import com.jarves.mh.runtime.supportsArm64Runtime
import com.jarves.mh.runtime.AndroidAppInstaller
import com.jarves.mh.runtime.AndroidBuildPhase
import com.jarves.mh.runtime.AndroidBuildRecord
import com.jarves.mh.runtime.AndroidAction
import com.jarves.mh.runtime.AndroidApkInfo
import com.jarves.mh.runtime.AndroidBuildIssue
import com.jarves.mh.runtime.AndroidBuildStage
import com.jarves.mh.runtime.AndroidHealthCheck
import com.jarves.mh.runtime.AndroidHealthFix
import com.jarves.mh.runtime.AndroidHealthStatus
import com.jarves.mh.runtime.AndroidLogLevel
import com.jarves.mh.runtime.AndroidLogLine
import com.jarves.mh.runtime.AndroidLogcatState
import com.jarves.mh.runtime.AndroidProjectTemplateGenerator
import com.jarves.mh.runtime.RuntimeExecutionService
import com.jarves.mh.runtime.RuntimeTaskController
import com.jarves.mh.runtime.androidGradleCommand
import com.jarves.mh.runtime.diagnoseAndroidBuildFailure
import com.jarves.mh.runtime.findAndroidProjectRoot
import com.jarves.mh.runtime.findDebugApk
import com.jarves.mh.runtime.findReusableDebugApk
import com.jarves.mh.runtime.inferAndroidBuildStage
import com.jarves.mh.runtime.isDebugApkStale
import com.jarves.mh.runtime.parseAndroidBuildIssues
import com.jarves.mh.update.AppUpdateInfo
import com.jarves.mh.update.AppUpdateNotifier
import com.jarves.mh.update.AppUpdater
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.net.UnknownHostException
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class StartupStage { CHECKING, SETUP_REQUIRED, INSTALLING, MODEL_SETUP, INITIALIZING, READY, ERROR }

private val ANTIGRAVITY_IDLE_AUTH_STATES = setOf(
    AntigravityAuthStatus.SIGNED_IN,
    AntigravityAuthStatus.SIGNED_OUT,
    AntigravityAuthStatus.ERROR,
)

enum class ApiPingStatus { IDLE, PINGING, OK, FAILED }
enum class AppUpdateStatus { AVAILABLE, PERMISSION_REQUIRED, DOWNLOADING, INSTALLING, ERROR }
enum class GitHubAuthStatus { DISCONNECTED, STARTING, AWAITING_USER, CONNECTED, ERROR }

data class ExportSelection(
    val defaultIncluded: Boolean = true,
    val overrides: Map<String, Boolean> = emptyMap(),
) {
    fun includes(path: String): Boolean {
        val normalized = path.trim('/')
        return overrides.entries
            .asSequence()
            .filter { (rule, _) -> normalized == rule || normalized.startsWith("$rule/") }
            .maxByOrNull { it.key.length }
            ?.value ?: defaultIncluded
    }

    fun canContainIncluded(path: String): Boolean {
        val normalized = path.trim('/')
        return includes(normalized) || overrides.any { (rule, included) ->
            included && rule.startsWith("$normalized/")
        }
    }

    fun toggled(path: String, directory: Boolean): ExportSelection {
        val normalized = path.trim('/')
        val nextValue = !includes(normalized)
        val next = overrides.toMutableMap()
        if (directory) next.keys.filter { it.startsWith("$normalized/") }.forEach(next::remove)
        next[normalized] = nextValue
        return copy(overrides = next)
    }
}

data class DeveloperDiagnostics(
    val loading: Boolean = false,
    val appPssBytes: Long = 0L,
    val javaHeapBytes: Long = 0L,
    val javaHeapMaxBytes: Long = 0L,
    val activeProcesses: List<String> = emptyList(),
    val messageCount: Int = 0,
    val liveActivityCount: Int = 0,
    val terminalBufferBytes: Long = 0L,
    val buildLogBytes: Long = 0L,
    val logcatLines: Int = 0,
    val fileEntries: Int = 0,
    val runtimeCacheBytes: Long = 0L,
    val recentExit: String? = null,
    val refreshedAtMillis: Long? = null,
)

/** Counts UTF-8 storage without allocating a second byte array for large logs. */
internal fun utf8SizeInBytes(value: String): Long {
    var bytes = 0L
    var index = 0
    while (index < value.length) {
        val char = value[index]
        when {
            char.code < 0x80 -> bytes += 1
            char.code < 0x800 -> bytes += 2
            char.isHighSurrogate() && index + 1 < value.length && value[index + 1].isLowSurrogate() -> {
                bytes += 4
                index += 1
            }
            else -> bytes += 3
        }
        index += 1
    }
    return bytes
}

enum class FileReadOnlyReason { TOO_LARGE, BINARY, INVALID_UTF8, UNSAFE, READ_ERROR }

data class OpenedFileState(
    val path: String,
    val content: String? = null,
    val draft: String = "",
    val loading: Boolean = true,
    val editing: Boolean = false,
    val saving: Boolean = false,
    val dirty: Boolean = false,
    val conflict: Boolean = false,
    val readOnlyReason: FileReadOnlyReason? = null,
    val originalFingerprint: String? = null,
    val lineEnding: String = "\n",
    val hadTrailingNewline: Boolean = false,
    val targetLine: Int? = null,
    val targetColumn: Int? = null,
)

data class TerminalOutputLine(
    val id: String = java.util.UUID.randomUUID().toString(),
    val command: String,
    val output: String,
    val exitCode: Int = 0,
)

private val ANSI_TERMINAL_SEQUENCE = Regex("\\u001B(?:\\][^\\u0007]*(?:\\u0007|\\u001B\\\\)|\\[[0-?]*[ -/]*[@-~]|[()][A-Z0-9])")

internal fun sanitizeTerminalOutput(text: String): String = text
    .replace(ANSI_TERMINAL_SEQUENCE, "")
    .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 0x20 }

private val ANTIGRAVITY_MODEL_EFFORT = Regex("^(.*)-(low|medium|high|xhigh)$")

private fun antigravityEffortFromModel(model: String): String? =
    ANTIGRAVITY_MODEL_EFFORT.matchEntire(model)?.groupValues?.get(2)

internal fun antigravityModelWithEffort(model: String, effort: String): String? {
    val match = ANTIGRAVITY_MODEL_EFFORT.matchEntire(model) ?: return null
    return "${match.groupValues[1]}-$effort"
}

private data class ProjectTerminalSnapshot(
    val lines: List<TerminalOutputLine> = emptyList(),
    val cwd: String = "/workspace",
)

private data class ProjectTerminalResult(
    val output: String,
    val exitCode: Int,
    val cwd: String,
)

private data class RuntimeRetryRequest(
    val runtime: com.jarves.mh.runtime.RuntimeBridge,
    val project: Project,
    val prompt: String,
    val history: List<ChatMessage>,
    val provider: ProviderProfile,
    val selectedSkill: String?,
)

data class QueuedFollowUp(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val prompt: String,
    val attachments: List<ChatAttachment>,
    val selectedSkill: String? = null,
    val chatId: String? = null,
    val alreadyAddedToTranscript: Boolean = false,
    val voiceSummary: String? = null,
)

private data class ChatRunSnapshot(
    val projectId: String,
    val chatId: String,
    val messages: List<ChatMessage>,
    val liveProcess: List<ActivityItem>,
    val liveThinking: Boolean,
    val activeThinkingBlockId: Long?,
    val lastFinishedThinkingBlockId: Long?,
    val taskStartedAtMillis: Long?,
    val taskFinishedAtMillis: Long?,
    val workSegmentStartedAtMillis: Long?,
    val currentTaskRequest: String?,
    val pendingApproval: ToolRequest?,
    val activity: List<ActivityItem>,
    val activeSessionId: String?,
)

private data class TranscriptWrite(
    val projectId: String,
    val chatId: String,
    val messages: List<ChatMessage>,
)

data class PendingShareChoice(
    val text: String? = null,
    val fileCount: Int = 0,
)

private data class ImportedZipProject(
    val project: Project,
    val sourceAttachment: ChatAttachment,
)

data class AppUiState(
    val startupStage: StartupStage = StartupStage.CHECKING,
    val startupProgress: Float = 0f,
    val startupMessage: String = "Checking this device…",
    val startupBytes: Pair<Long, Long>? = null,
    val startupLogs: List<String> = emptyList(),
    val startupIndeterminate: Boolean = false,
    val startupError: String? = null,
    val startupErrorIsOffline: Boolean = false,
    val showDetailedSetupProgress: Boolean = false,
    val onboardingComplete: Boolean = false,
    val backgroundSetupComplete: Boolean = false,
    val initialLanguageSelected: Boolean = false,
    val provider: ProviderProfile = ProviderProfile(ProviderKind.ANTHROPIC),
    val activeApiKeyName: String? = null,
    val themeMode: com.jarves.mh.ui.theme.AppThemeMode = com.jarves.mh.ui.theme.AppThemeMode.DARK,
    val languageCode: String = "system",
    val apiPingStatus: ApiPingStatus = ApiPingStatus.IDLE,
    val apiPingMessage: String? = null,
    val projects: List<Project> = emptyList(),
    val projectImporting: Boolean = false,
    val projectImportMessage: String? = null,
    val gitCloneRunning: Boolean = false,
    val gitCloneMessage: String? = null,
    val githubAuthStatus: GitHubAuthStatus = GitHubAuthStatus.DISCONNECTED,
    val githubLogin: String? = null,
    val githubUserCode: String? = null,
    val githubVerificationUri: String? = null,
    val githubMessage: String? = null,
    val githubRepositories: List<GitHubRepository> = emptyList(),
    val githubRepositoriesLoading: Boolean = false,
    val activeProject: Project? = null,
    val workspaceVisible: Boolean = false,
    val readOnlyProject: Project? = null,
    val readOnlyProjectChats: List<ProjectChat> = emptyList(),
    val readOnlyChatId: String? = null,
    val readOnlyMessages: List<ChatMessage> = emptyList(),
    val projectChats: List<ProjectChat> = emptyList(),
    val activeChatId: String? = null,
    val workspaceFiles: List<WorkspaceEntry> = emptyList(),
    val workspaceGitStatus: Map<String, WorkspaceGitStatus> = emptyMap(),
    val workspaceGitDiff: WorkspaceGitDiff? = null,
    val androidProjectDetected: Boolean = false,
    /** The open project's workspace is a Git repository (has a .git folder). */
    val activeProjectIsGitRepo: Boolean = false,
    val filesLoading: Boolean = false,
    val diagnostics: DeveloperDiagnostics = DeveloperDiagnostics(),
    val openedFile: OpenedFileState? = null,
    val projectExportRunning: Boolean = false,
    val projectExportSucceededAtMillis: Long? = null,
    val messages: List<ChatMessage> = listOf(
        ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change."),
    ),
    val pendingAttachments: List<ChatAttachment> = emptyList(),
    val pendingSharedPrompt: String? = null,
    val pendingShareChoice: PendingShareChoice? = null,
    val pendingChatGptSharePrompt: String? = null,
    val pendingChatGptShareFilePath: String? = null,
    val pendingChatGptShareFileMime: String? = null,
    val pendingShareNavigateToChatGpt: Boolean = false,
    val pendingStandaloneChatId: String? = null,
    val pendingApproval: ToolRequest? = null,
    val changes: List<ChangeItem> = emptyList(),
    val activity: List<ActivityItem> = emptyList(),
    val liveProcess: List<ActivityItem> = emptyList(),
    val liveThinking: Boolean = false,
    val activeThinkingBlockId: Long? = null,
    val lastFinishedThinkingBlockId: Long? = null,
    val taskStartedAtMillis: Long? = null,
    val taskFinishedAtMillis: Long? = null,
    val workSegmentStartedAtMillis: Long? = null,
    val currentTaskRequest: String? = null,
    val previewReady: Boolean = false,
    val previewUrl: String? = null,
    val isRunning: Boolean = false,
    val runningChatId: String? = null,
    val runningProjectId: String? = null,
    val runningProjectIds: Set<String> = emptySet(),
    val runningChatKeys: Set<String> = emptySet(),
    val savedFolders: List<String> = emptyList(),
    val pinnedChatFolders: List<String> = emptyList(),
    val savedMessagesInProject: List<SavedMessageEntry> = emptyList(),
    val queuedFollowUps: List<QueuedFollowUp> = emptyList(),
    val transcribingFollowUpIds: Set<String> = emptySet(),
    val activeSessionId: String? = null,
    val toastMessage: String? = null,
    val projectTerminalLines: List<TerminalOutputLine> = emptyList(),
    val projectTerminalLiveOutput: String = "",
    val projectTerminalRunning: Boolean = false,
    val projectTerminalCwd: String = "/workspace",
    val projectTerminalCommand: String? = null,
    val projectTerminalDraft: String? = null,
    val pendingTerminalCommand: String? = null,
    val suggestedProjectRoot: String? = null,
    val selectedDevStacks: Set<DevStack> = emptySet(),
    val installedDevStacks: Set<DevStack> = emptySet(),
    val devStackInstalling: DevStack? = null,
    val devStackRemoving: Boolean = false,
    val devStackMessage: String? = null,
    val devStackProgress: Float = 0f,
    val devStackBytes: Pair<Long, Long>? = null,
    val devStackBytesPerSecond: Long? = null,
    val agentKind: AgentKind = AgentKind.CLAUDE_CODE,
    val primaryAgentKind: AgentKind = AgentKind.CLAUDE_CODE,
    val permissionMode: AgentPermissionMode = AgentPermissionMode.AUTO,
    val installedAgentVersions: Map<AgentKind, String> = emptyMap(),
    val agentInstalling: AgentKind? = null,
    val agentMessage: String? = null,
    val agentProgress: Float = 0f,
    val agentDownloadedBytes: Long? = null,
    val agentTotalBytes: Long? = null,
    val agentBytesPerSecond: Long? = null,
    val agentUpdates: Map<AgentKind, AgentUpdateInfo> = emptyMap(),
    val agentUpdatesChecking: Boolean = false,
    val agentUpdating: AgentKind? = null,
    val agentUpdateMessage: String? = null,
    val agentUpdateProgress: Float = 0f,
    val agentUpdateIndeterminate: Boolean = false,
    val agentUpdateDownloadedBytes: Long? = null,
    val agentUpdateTotalBytes: Long? = null,
    val agentUpdateBytesPerSecond: Long? = null,
    val antigravityAuth: AntigravityAuthState = AntigravityAuthState(),
    val antigravityAccounts: List<com.jarves.mh.runtime.AntigravityAccount> = emptyList(),
    val antigravityModel: String = "",
    val antigravityEffort: String = "high",
    val chatGptEffort: String = "medium",
    val antigravityModels: List<String> = emptyList(),
    val antigravityModelsLoading: Boolean = false,
    val freeLlmModel: String = com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_MODEL,
    val freeLlmModels: List<String> = com.jarves.mh.runtime.FreeLlmSetupGuide.BUILT_IN_MODELS,
    val freeLlmOtherModels: List<String> = emptyList(),
    val freeLlmModelsLoading: Boolean = false,
    val androidBuildRunning: Boolean = false,
    val androidBuildMessage: String? = null,
    val androidBuildPhase: AndroidBuildPhase = AndroidBuildPhase.IDLE,
    val androidBuildAction: AndroidAction = AndroidAction.NONE,
    val androidBuildStage: AndroidBuildStage = AndroidBuildStage.IDLE,
    val androidBuildIssues: List<AndroidBuildIssue> = emptyList(),
    val androidBuildLog: String = "",
    val androidBuildStartedAtMillis: Long? = null,
    val androidBuildFinishedAtMillis: Long? = null,
    val androidBuildApkPath: String? = null,
    val androidBuildApkSizeBytes: Long? = null,
    val androidBuildRecentDurationsMillis: List<Long> = emptyList(),
    val pendingJumpMessageId: String? = null,
    val androidApkInfo: AndroidApkInfo? = null,
    val androidHealthChecks: List<AndroidHealthCheck> = emptyList(),
    val androidHealthRunning: Boolean = false,
    val androidLogcat: AndroidLogcatState = AndroidLogcatState(),
    val appUpdate: AppUpdateInfo? = null,
    val appUpdateStatus: AppUpdateStatus? = null,
    val appUpdateDownloadedBytes: Long = 0L,
    val appUpdateTotalBytes: Long = -1L,
    val appUpdateError: String? = null,
    val showWhatsNew: Boolean = false,
    val backupFeatureSeen: Boolean = true,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    /** Resolves a user-visible string in the language selected in the app. */
    private fun str(@StringRes id: Int, vararg args: Any): String = AppStrings.get(getApplication(), id, *args)

    private fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        AppStrings.context(getApplication()).resources.getQuantityString(id, count, *args)
    private data class FolderMetadata(val modifiedAtMillis: Long, val childCount: Int)
    private data class StagedSharedFile(val file: File, val displayName: String, val mimeType: String)

    private var stagedSharedFiles: List<StagedSharedFile> = emptyList()

    private val vault = ApiKeyVault(application)
    private val preferences = AppPreferences(application)
    private val claudeRuntime = ClaudeRuntimeBridge(application) { profile -> vault.get(profile.kind.name) }
    private val dshRuntime = DshRuntimeBridge(application) { profile -> vault.get(profile.kind.name) }
    private val installer = RuntimeInstaller(application)
    private val workspaceGit = WorkspaceGit(installer, application.cacheDir)
    private var workspaceGitRefresh = 0L
    private val antigravityRuntime = AntigravityRuntimeBridge(
        application,
        model = { _state.value.antigravityModel },
        effort = { _state.value.antigravityEffort },
        conversationId = { projectId ->
            _state.value.activeChatId?.let { preferences.loadAgentConversation(AgentKind.ANTIGRAVITY, projectId, it) }
        },
        saveConversationId = { projectId, id ->
            _state.value.activeChatId?.let { preferences.saveAgentConversation(AgentKind.ANTIGRAVITY, projectId, it, id) }
        },
        activeAccountId = { preferences.antigravityActiveAccountId },
    )
    private val chatGptRuntime = com.jarves.mh.runtime.ChatGptRuntimeBridge(
        application,
        apiKey = { vault.get(ProviderKind.OPENAI.name) },
        reasoningEffort = { preferences.chatGptEffort },
    )
    private val freeLlmRuntime = com.jarves.mh.runtime.FreeLlmRuntimeBridge(
        application,
        apiKey = {
            vault.get(ProviderKind.FREE_LLM.name)?.takeIf(String::isNotBlank)
                ?: com.jarves.mh.runtime.FreeLlmServerManager.readLocalUnifiedKey(application.filesDir)
        },
        ensureServerRunning = { baseUrl ->
            val key = vault.get(ProviderKind.FREE_LLM.name)?.takeIf(String::isNotBlank)
                ?: com.jarves.mh.runtime.FreeLlmServerManager.readLocalUnifiedKey(application.filesDir).orEmpty()
            com.jarves.mh.runtime.FreeLlmServerManager.ensureRunning(
                baseUrl = baseUrl,
                apiKey = key,
                installer = installer,
                filesDir = application.filesDir,
            )
        },
    )
    private val agentRegistry = AgentRegistry.builtIns(claudeRuntime, dshRuntime, antigravityRuntime, chatGptRuntime, freeLlmRuntime)
    private fun activeRuntime(): com.jarves.mh.runtime.RuntimeBridge = agentRegistry.require(_state.value.agentKind).runtime
    private val providerApi = ProviderApiClient(application)
    private fun appUpdater(): AppUpdater = AppUpdater(
        getApplication(),
        if (BuildConfig.DEBUG) preferences.debugUpdateManifestUrl else "",
    )
    @Volatile private var projectTerminalProcess: Process? = null
    @Volatile private var terminalProcess: Process? = null
    @Volatile private var projectTerminalProjectId: String? = null
    @Volatile private var projectTerminalStopRequested: Boolean = false
    @Volatile private var androidBuildProcess: Process? = null
    @Volatile private var androidBuildStopRequested: Boolean = false
    @Volatile private var androidLogcatProcess: Process? = null
    private var androidLogcatJob: kotlinx.coroutines.Job? = null
    private var diagnosticsJob: kotlinx.coroutines.Job? = null
    private var lastDiagnosticsRefreshAtElapsedMillis = 0L
    private var cachedRecentExitSummary: String? = null
    private var recentExitLoadedAtElapsedMillis = 0L
    private var pendingAndroidInstallId: String? = null
    private var pendingAndroidInstallLaunch = false
    private var androidLaunchAtMillis: Long? = null
    @Volatile private var setupCompletionHandled: Boolean = false
    @Volatile private var githubAuthProcess: Process? = null
    private var githubAuthJob: kotlinx.coroutines.Job? = null
    @Volatile private var lastOpenedAntigravityAuthUrl: String? = null
    private var activeRuntimeRequest: RuntimeRetryRequest? = null
    private val runningSessions = java.util.concurrent.ConcurrentHashMap<String, ChatRunSnapshot>()
    private val sessionToKey = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val keyToSession = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val pendingFollowUps = java.util.ArrayDeque<QueuedFollowUp>()
    private val audioTranscriptCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val activeAudioTranscriptions = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val attemptedAudioTranscriptions = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private fun chatKey(projectId: String, chatId: String): String = "$projectId::$chatId"

    private fun currentChatKey(state: AppUiState = _state.value): String? {
        val projectId = state.activeProject?.id ?: return null
        val chatId = state.activeChatId ?: return null
        return chatKey(projectId, chatId)
    }

    private fun syncRunningIndicators() {
        val keys = keyToSession.keys.toSet()
        val projectIds = keys.mapTo(mutableSetOf()) { it.substringBefore("::") }
        _state.update { it.copy(runningProjectIds = projectIds, runningChatKeys = keys) }
    }
    @Volatile private var steeringToFollowUp: Boolean = false
    private val manuallyStoppedKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val deletedChatKeys = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val failedApiKeyIds = mutableSetOf<String>()
    private val folderMetadataCache = java.util.concurrent.ConcurrentHashMap<String, FolderMetadata>()
    private val folderCountsInFlight = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    // Writes are drained into a per-chat batch below so rapid activity frames do not
    // serialize hundreds of obsolete snapshots.
    private val transcriptWrites = Channel<TranscriptWrite>(Channel.UNLIMITED)
    private val initialAgentKind = AgentKind.fromStored(preferences.agentKind)
    private val initialPrimaryAgentKind = preferences.primaryAgentKind
        .takeIf(String::isNotBlank)
        ?.let(AgentKind::fromStored)
        ?: initialAgentKind
    private var antigravityModelRefresh: kotlinx.coroutines.Job? = null
    private var attemptedAntigravityUpgrade = false
    private val initialAntigravityAccounts = preferences.loadAntigravityAccounts()
    private val antigravityAuthController = AntigravityAuthController(
        application,
        preferences.antigravitySignedIn,
        preferences.antigravityAccountEmail,
        preferences.antigravityActiveAccountId,
    ) { signedIn, email, accountId ->
        val previousId = preferences.antigravityActiveAccountId
        val previousEmail = preferences.antigravityAccountEmail
        if (!signedIn || previousId != accountId || previousEmail != email.orEmpty()) {
            preferences.clearAntigravityModelCache()
        }
        preferences.antigravityActiveAccountId = accountId
        preferences.antigravitySignedIn = signedIn
        preferences.antigravityAccountEmail = email.orEmpty()
        if (signedIn) {
            val existing = preferences.loadAntigravityAccounts().toMutableList()
            val cleanEmail = email.orEmpty().trim()
            val matchIndex = existing.indexOfFirst {
                it.id == accountId || (cleanEmail.isNotEmpty() && it.email.equals(cleanEmail, ignoreCase = true))
            }
            val updatedEntry = com.jarves.mh.runtime.AntigravityAccount(
                id = accountId,
                email = cleanEmail,
                label = if (matchIndex >= 0) existing[matchIndex].label else "",
                isDefault = accountId == AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID,
            )
            if (matchIndex >= 0) existing[matchIndex] = updatedEntry else existing += updatedEntry
            preferences.saveAntigravityAccounts(existing)
            _state.update { it.copy(antigravityAccounts = existing) }
        } else {
            preferences.clearAgentConversations(AgentKind.ANTIGRAVITY, accountId)
        }
    }
    private val _state = MutableStateFlow(
        AppUiState(
            startupMessage = str(R.string.vm_checking_device),
            onboardingComplete = preferences.onboardingComplete,
            backgroundSetupComplete = preferences.backgroundSetupComplete,
            initialLanguageSelected = preferences.initialLanguageSelected,
            agentKind = initialAgentKind,
            primaryAgentKind = initialPrimaryAgentKind,
            provider = preferences.loadProvider(vault, initialAgentKind),
            activeApiKeyName = vault.list(preferences.loadProvider(vault, initialAgentKind).kind.name)
                .firstOrNull(ApiKeyInfo::isActive)?.name,
            antigravityAuth = AntigravityAuthState(
                status = if (preferences.antigravitySignedIn) AntigravityAuthStatus.SIGNED_IN else AntigravityAuthStatus.SIGNED_OUT,
                message = preferences.antigravityAccountEmail.takeIf(String::isNotBlank)?.let { str(R.string.vm_connected_as, it) },
                accountEmail = preferences.antigravityAccountEmail.takeIf(String::isNotBlank),
                accountId = preferences.antigravityActiveAccountId,
            ),
            antigravityAccounts = initialAntigravityAccounts,
            antigravityModel = preferences.antigravityModel,
            antigravityModels = preferences.antigravityModels,
            antigravityEffort = preferences.antigravityEffort,
            chatGptEffort = preferences.chatGptEffort,
            freeLlmModel = preferences.loadProvider(vault, AgentKind.FREE_LLM).model.ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_MODEL },
            themeMode = runCatching { com.jarves.mh.ui.theme.AppThemeMode.valueOf(preferences.themeMode.uppercase()) }
                .getOrDefault(com.jarves.mh.ui.theme.AppThemeMode.DARK),
            languageCode = preferences.languageCode,
            projects = preferences.loadProjects(),
            savedFolders = emptyList(),
            pinnedChatFolders = emptyList(),
            permissionMode = AgentPermissionMode.fromId(preferences.permissionMode),
            githubAuthStatus = GitHubAuthStatus.DISCONNECTED,
            githubLogin = preferences.githubLogin.takeIf(String::isNotBlank),
            selectedDevStacks = preferences.selectedDevStacks.mapNotNull { name ->
                runCatching { DevStack.valueOf(name) }.getOrNull()
            }.toSet() + DevStack.WEB,
            // Only people updating from an earlier version get the dialog; a new install has nothing "new".
            showWhatsNew = preferences.onboardingComplete && preferences.whatsNewSeenVersionCode < BuildConfig.VERSION_CODE,
            backupFeatureSeen = preferences.backupFeatureSeen,
        ),
    ).also {
        if (!preferences.onboardingComplete) preferences.whatsNewSeenVersionCode = BuildConfig.VERSION_CODE
    }

    fun dismissWhatsNew() {
        preferences.whatsNewSeenVersionCode = BuildConfig.VERSION_CODE
        _state.update { it.copy(showWhatsNew = false) }
    }

    fun markBackupFeatureSeen() {
        if (_state.value.backupFeatureSeen) return
        preferences.backupFeatureSeen = true
        _state.update { it.copy(backupFeatureSeen = true) }
    }

    init {
        val restoredFollowUps = preferences.loadQueuedFollowUps()
        if (restoredFollowUps.isNotEmpty()) {
            pendingFollowUps.clear()
            restoredFollowUps.forEach { pendingFollowUps.addLast(it) }
            _state.update { it.copy(queuedFollowUps = pendingFollowUps.toList()) }
            restoredFollowUps.forEach { followUp ->
                if (VoiceNoteTranscriber.isPlaceholderPrompt(followUp.prompt) &&
                    followUp.voiceSummary.isNullOrBlank() &&
                    followUp.attachments.any { VoiceNoteTranscriber.isAudioMeta(it.displayName, it.mimeType) }
                ) {
                    val proj = _state.value.projects.firstOrNull { it.id == followUp.projectId }
                    if (proj != null) {
                        transcribeQueuedFollowUpAsync(followUp.id, proj, followUp.attachments)
                    }
                }
            }
        }
        viewModelScope.launch {
            AndroidAppInstaller.events.collect { event ->
                if (event.operationId != pendingAndroidInstallId) return@collect
                val project = _state.value.activeProject
                val launchRequested = pendingAndroidInstallLaunch
                pendingAndroidInstallId = null
                pendingAndroidInstallLaunch = false
                if (event.success) {
                    if (event.launched) androidLaunchAtMillis = System.currentTimeMillis()
                    val message = when {
                        event.launched -> str(R.string.an_app_installed_launched)
                        launchRequested -> str(R.string.an_app_installed_no_launcher)
                        else -> str(R.string.an_apk_installed)
                    }
                    _state.update {
                        it.copy(
                            androidBuildRunning = false,
                            androidBuildPhase = AndroidBuildPhase.SUCCEEDED,
                            androidBuildStage = AndroidBuildStage.COMPLETE,
                            androidBuildMessage = message,
                            androidBuildFinishedAtMillis = System.currentTimeMillis(),
                            toastMessage = message,
                        )
                    }
                    project?.let { saveAndroidBuildRecord(it.id) }
                    refreshAndroidApkInfo()
                } else {
                    val message = event.message ?: str(R.string.an_apk_install_failed)
                    _state.update {
                        it.copy(
                            androidBuildRunning = false,
                            androidBuildPhase = AndroidBuildPhase.FAILED,
                            androidBuildStage = AndroidBuildStage.FAILED,
                            androidBuildMessage = message,
                            androidBuildIssues = listOf(AndroidBuildIssue(title = str(R.string.rt_apk_install_failed), detail = message)),
                            androidBuildFinishedAtMillis = System.currentTimeMillis(),
                            toastMessage = message,
                        )
                    }
                    project?.let { saveAndroidBuildRecord(it.id) }
                }
            }
        }
        // GitHub's official CLI owns its OAuth credential. Remove credentials from
        // the retired custom OAuth implementation and discover the real CLI status.
        vault.remove(LEGACY_GITHUB_TOKEN_KEY)
        viewModelScope.launch { refreshGitHubConnection() }
        RuntimeSetupController.restore(application)
        viewModelScope.launch(Dispatchers.IO) {
            for (pending in transcriptWrites) {
                delay(TRANSCRIPT_WRITE_DEBOUNCE_MS)
                val latestByChat = linkedMapOf((pending.projectId to pending.chatId) to pending)
                while (true) {
                    val next = transcriptWrites.tryReceive().getOrNull() ?: break
                    latestByChat[next.projectId to next.chatId] = next
                }
                latestByChat.values.forEach { latest ->
                    if (!deletedChatKeys.contains(chatKey(latest.projectId, latest.chatId))) {
                        preferences.saveMessages(latest.projectId, latest.chatId, latest.messages)
                        runCatching {
                            SkillNotesStore.autoCaptureFromChatMessages(
                                context = getApplication(),
                                messages = latest.messages.map { it.fromUser to it.text },
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val app = getApplication<Application>()
                SkillNotesStore.ensureLoaded(app)
                val projects = preferences.loadProjects()
                for (project in projects) {
                    val chats = preferences.loadProjectChats(project.id)
                    for (chat in chats) {
                        val msgs = preferences.loadMessages(project.id, chat.id)
                        if (msgs.isNotEmpty()) {
                            SkillNotesStore.autoCaptureFromChatMessages(
                                context = app,
                                messages = msgs.map { it.fromUser to it.text },
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch { dshRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { antigravityRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { chatGptRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { freeLlmRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch {
            antigravityAuthController.state.collect { auth ->
                val previous = _state.value.antigravityAuth
                val signedIn = auth.status == AntigravityAuthStatus.SIGNED_IN
                val accountChanged = previous.accountId != auth.accountId || previous.accountEmail != auth.accountEmail
                if ((!signedIn && !auth.isAddingAccount) || (signedIn && accountChanged)) {
                    antigravityModelRefresh?.cancel()
                }
                _state.update { current ->
                    val updated = current.copy(
                        antigravityAuth = auth,
                        antigravityAccounts = preferences.loadAntigravityAccounts(),
                    )
                    if (auth.isAddingAccount) {
                        updated
                    } else if (signedIn && !accountChanged && previous.status == AntigravityAuthStatus.SIGNED_IN) {
                        updated
                    } else {
                        updated.copy(
                            antigravityModelsLoading = false,
                            antigravityModels = if (signedIn) preferences.antigravityModels else emptyList(),
                            antigravityModel = if (signedIn) preferences.antigravityModel else "",
                        )
                    }
                }
                if (signedIn && (accountChanged || previous.status != AntigravityAuthStatus.SIGNED_IN)) {
                    refreshAntigravityModels(quiet = true)
                }
                auth.authorizationUrl?.takeIf { it != lastOpenedAntigravityAuthUrl }?.let { url ->
                    lastOpenedAntigravityAuthUrl = url
                    runCatching {
                        getApplication<Application>().startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure {
                        _state.update { state -> state.copy(toastMessage = str(R.string.vm_browser_open_failed_signin)) }
                    }
                }
            }
        }
        if (!preferences.antigravitySignedIn && antigravityAuthController.hasOfficialCredential() &&
            installer.requiredAntigravityUpdate() == null
        ) {
            viewModelScope.launch { antigravityAuthController.beginLogin() }
        }
        if (!preferences.legacySeededCredentialRemoved) {
            vault.remove(ProviderKind.CUSTOM.name)
            preferences.legacySeededCredentialRemoved = true
            _state.update { current ->
                if (current.provider.kind == ProviderKind.CUSTOM) {
                    current.copy(provider = current.provider.copy(hasSecret = false))
                } else current
            }
        }
        if (
            BuildConfig.TEST_OPENROUTER_API_KEY.isNotBlank() &&
            preferences.testProviderDefaultsVersion < TEST_PROVIDER_DEFAULTS_VERSION
        ) {
            val testProvider = ProviderProfile(
                kind = ProviderKind.CUSTOM,
                baseUrl = TEST_OPENROUTER_BASE_URL,
                model = TEST_OPENROUTER_MODEL,
                hasSecret = true,
            )
            vault.put(ProviderKind.CUSTOM.name, BuildConfig.TEST_OPENROUTER_API_KEY)
            preferences.saveProvider(testProvider, _state.value.agentKind)
            preferences.testProviderDefaultsVersion = TEST_PROVIDER_DEFAULTS_VERSION
            _state.update { it.copy(provider = testProvider) }
        }

        // Remove empty quick projects in the background. Reading every transcript and walking
        // every workspace on the main thread froze startup on a white screen for large projects (#85).
        viewModelScope.launch(Dispatchers.IO) {
            val removedIds = runCatching {
                preferences.loadProjects().filter { project ->
                    project.kind == ProjectKind.QUICK_PROJECT && isEmptyQuickProject(project.id)
                }.map { it.id }.toSet()
            }.getOrDefault(emptySet())
            if (removedIds.isEmpty()) return@launch
            withContext(Dispatchers.Main) {
                val openIds = setOfNotNull(_state.value.activeProject?.id)
                val toRemove = removedIds - openIds
                if (toRemove.isEmpty()) return@withContext
                _state.update { current -> current.copy(projects = current.projects.filterNot { it.id in toRemove }) }
                preferences.saveProjects(_state.value.projects)
                withContext(Dispatchers.IO) {
                    toRemove.forEach { id ->
                        File(application.filesDir, "workspaces/$id").deleteRecursively()
                        terminalHistoryFile(id).delete()
                        preferences.deleteProjectChats(id)
                    }
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            _state.map { current ->
                current.startupStage == StartupStage.READY &&
                    current.agentKind == AgentKind.ANTIGRAVITY &&
                    current.agentInstalling == null && current.agentUpdating == null &&
                    !current.agentUpdatesChecking && !current.isRunning &&
                    current.apiPingStatus != ApiPingStatus.PINGING &&
                    current.antigravityAuth.status in ANTIGRAVITY_IDLE_AUTH_STATES
            }.distinctUntilChanged().collect { eligible ->
                if (eligible && !attemptedAntigravityUpgrade) {
                    attemptedAntigravityUpgrade = true
                    installer.requiredAntigravityUpdate()?.let { update ->
                        _state.update { it.copy(agentUpdates = it.agentUpdates + (AgentKind.ANTIGRAVITY to update)) }
                        updateAgent(AgentKind.ANTIGRAVITY)
                    }
                }
            }
        }
        viewModelScope.launch {
            delay(3_000)
            refreshAntigravityModelsIfStale()
        }
    }

    /** Cheap check: stops at the first chat transcript or user file instead of scanning everything. */
    private fun isEmptyQuickProject(projectId: String): Boolean {
        if (preferences.hasChatContent(projectId)) return false
        val workspaceDir = File(getApplication<Application>().filesDir, "workspaces/$projectId")
        if (!workspaceDir.isDirectory) return true
        return workspaceDir.walkTopDown().none { file ->
                file.isFile && !file.name.startsWith(".claude") && file.name != ".pocket-dev-stacks.json"
            }
    }

    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val _terminalLines = MutableStateFlow<List<TerminalOutputLine>>(emptyList())
    val terminalLines: StateFlow<List<TerminalOutputLine>> = _terminalLines.asStateFlow()

    private val _isTerminalRunning = MutableStateFlow(false)
    val isTerminalRunning: StateFlow<Boolean> = _isTerminalRunning.asStateFlow()

    private val _terminalLiveOutput = MutableStateFlow("")
    val terminalLiveOutput: StateFlow<String> = _terminalLiveOutput.asStateFlow()

    private val _terminalCurrentCommand = MutableStateFlow<String?>(null)
    val terminalCurrentCommand: StateFlow<String?> = _terminalCurrentCommand.asStateFlow()

    fun runTerminalCommand(cmd: String) {
        val command = cmd.trim()
        if (command.isBlank() || _isTerminalRunning.value) return
        if (command == "clear") {
            _terminalLines.value = emptyList()
            return
        }
        _isTerminalRunning.value = true
        _terminalCurrentCommand.value = command
        _terminalLiveOutput.value = ""
        viewModelScope.launch {
            val (output, exitCode) = withContext(Dispatchers.IO) {
                runCatching {
                    if (!installer.isInstalled()) {
                        return@runCatching str(R.string.vm_linux_not_ready) to 1
                    }
                    val runtime = installer.installedRuntime()
                    val workspace = File(getApplication<Application>().filesDir, "workspaces/terminal").apply { mkdirs() }
                    val preparedCommand = prepareInteractiveShellCommand(command)
                    val proc = installer.process(
                        proot = runtime.proot,
                        rootfs = runtime.rootfs,
                        workspace = workspace,
                        environment = emptyMap(),
                        guestCommand = listOf("/usr/bin/bash", "-c", preparedCommand),
                    )
                    terminalProcess = proc
                    val native = proc as? NativeSpawnProcess
                    var offset = 0L
                    val streamed = StringBuilder()
                    var autoConfirmed = false
                    while (proc.isAlive || (native?.outputFile?.length() ?: 0L) > offset) {
                        val file = native?.outputFile
                        val available = (file?.length() ?: 0L) - offset
                        if (file == null || available <= 0) {
                            Thread.sleep(50)
                            continue
                        }
                        val bytes = ByteArray(minOf(available, 16L * 1024).toInt())
                        val count = RandomAccessFile(file, "r").use { input ->
                            input.seek(offset)
                            input.read(bytes)
                        }
                        if (count > 0) {
                            offset += count
                            streamed.append(bytes.decodeToString(0, count))
                            _terminalLiveOutput.value = sanitizeTerminalOutput(streamed.toString())
                                .trimEnd()
                                .takeLast(MAX_PROJECT_TERMINAL_OUTPUT)
                            if (!autoConfirmed && shouldAutoConfirmPackageCommand(command, streamed.toString())) {
                                proc.outputStream.write("y\n".toByteArray())
                                proc.outputStream.flush()
                                autoConfirmed = true
                            }
                        }
                    }
                    val exit = proc.waitFor()
                    runCatching { proc.outputStream.close() }
                    val out = sanitizeTerminalOutput(streamed.toString()).trim()
                    val finalOut = if (out.isNotEmpty() || exit == 0) out else str(R.string.vm_process_exited_code, exit)
                    finalOut to exit
                }.getOrElse { str(R.string.vm_error_with_message, it.message.orEmpty()) to 1 }
            }
            _terminalLines.update { it + TerminalOutputLine(command = command, output = output, exitCode = exitCode) }
            _terminalLiveOutput.value = ""
            _terminalCurrentCommand.value = null
            _isTerminalRunning.value = false
            terminalProcess = null
        }
    }

    fun sendTerminalInput(text: String) {
        sendProcessInput(terminalProcess, text)
    }

    fun interruptTerminalCommand() {
        interruptProcess(terminalProcess)
    }

    fun clearTerminal() {
        _terminalLines.value = emptyList()
    }

    fun requestProjectTerminalCommand(command: String) {
        val normalized = command.trim()
        if (normalized.isBlank() || _state.value.projectTerminalRunning || _state.value.androidBuildRunning || projectTerminalProcess?.isAlive == true) return
        if (requiresAndroidToolchain(normalized) && !installer.isStackInstalled(DevStack.ANDROID)) {
            _state.update {
                it.copy(toastMessage = str(R.string.vm_android_tools_missing))
            }
            return
        }
        if (isDestructiveTerminalCommand(normalized)) {
            _state.update { it.copy(pendingTerminalCommand = normalized) }
        } else {
            runProjectTerminalCommand(normalized)
        }
    }

    fun prepareProjectTerminalCommand(command: String) {
        val project = _state.value.activeProject ?: return
        if (command.isBlank() || _state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        _state.update {
            it.copy(
                projectTerminalCwd = projectGuestRoot(project),
                projectTerminalDraft = command.trim(),
            )
        }
    }

    fun consumeProjectTerminalDraft() {
        _state.update { it.copy(projectTerminalDraft = null) }
    }

    fun openProjectTerminal() {
        val project = _state.value.activeProject ?: return
        if (_state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        _state.update { it.copy(projectTerminalCwd = projectGuestRoot(project)) }
    }

    /**
     * Stages everything, commits with [message] and pushes the current branch (#57, #79).
     * Runs in the project terminal so the user sees git's own output. Uses the GitHub account
     * connected in Settings (through gh's credential helper) when there is one.
     */
    fun commitAndPushProject(message: String) {
        val project = _state.value.activeProject ?: return
        if (_state.value.projectTerminalRunning || _state.value.androidBuildRunning || _state.value.isRunning) return
        val commitMessage = message.trim().ifBlank { str(R.string.git_default_commit_message) }
        val scriptPath = "/tmp/mobile-harness-git-push.sh"
        val written = runCatching {
            val hostScript = File(installer.installedRuntime().rootfs, scriptPath.removePrefix("/"))
            hostScript.parentFile?.mkdirs()
            hostScript.writeText(gitCommitAndPushScript(commitMessage, RuntimeInstaller.GITHUB_CLI_GUEST_PATH))
        }.isSuccess
        if (!written) {
            _state.update { it.copy(toastMessage = str(R.string.vm_linux_not_ready)) }
            return
        }
        _state.update { it.copy(projectTerminalCwd = projectGuestRoot(project), toastMessage = str(R.string.git_push_started)) }
        // Git moves received objects out of quarantine, so they must be real hard links.
        runProjectTerminalCommand("bash $scriptPath", emulateHardLinks = false) { exitCode ->
            _state.update {
                it.copy(toastMessage = if (exitCode == 0) str(R.string.git_push_done) else str(R.string.git_push_failed))
            }
        }
    }

    fun confirmProjectTerminalCommand() {
        val command = _state.value.pendingTerminalCommand ?: return
        _state.update { it.copy(pendingTerminalCommand = null) }
        runProjectTerminalCommand(command)
    }

    fun cancelProjectTerminalCommand() {
        _state.update { it.copy(pendingTerminalCommand = null) }
    }

    private fun runProjectTerminalCommand(
        command: String,
        emulateHardLinks: Boolean = true,
        onFinished: ((Int) -> Unit)? = null,
    ) {
        val project = _state.value.activeProject ?: return
        if (_state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        val startingCwd = _state.value.projectTerminalCwd
        val existingLines = _state.value.projectTerminalLines
        projectTerminalStopRequested = false
        val requestedPreviewUrl = detectServerUrl(command)
        _state.update {
            it.copy(
                projectTerminalRunning = true,
                projectTerminalLiveOutput = "",
                projectTerminalCommand = command,
                pendingTerminalCommand = null,
                previewReady = it.previewReady || requestedPreviewUrl != null,
                previewUrl = requestedPreviewUrl ?: it.previewUrl,
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { runProjectTerminalProcess(project.id, command, startingCwd, emulateHardLinks) }
                    .getOrElse { error ->
                        ProjectTerminalResult(
                            output = str(R.string.vm_terminal_error, error.message ?: error::class.java.simpleName),
                            exitCode = 1,
                            cwd = startingCwd,
                        )
                    }
            }
            val completedLine = TerminalOutputLine(
                command = command,
                output = result.output.ifBlank {
                    if (result.exitCode == 0) "" else str(R.string.vm_process_exited_code, result.exitCode)
                },
                exitCode = result.exitCode,
            )
            val updatedLines = (existingLines + completedLine).takeLast(MAX_PROJECT_TERMINAL_HISTORY)
            saveProjectTerminal(project.id, result.cwd, updatedLines)
            if (_state.value.activeProject?.id == project.id) {
                _state.update {
                    it.copy(
                        projectTerminalLines = updatedLines,
                        projectTerminalLiveOutput = "",
                        projectTerminalRunning = false,
                        projectTerminalCwd = result.cwd,
                        projectTerminalCommand = null,
                    )
                }
                refreshProjectFiles()
            }
            projectTerminalProcess = null
            projectTerminalProjectId = null
            projectTerminalStopRequested = false
            onFinished?.invoke(result.exitCode)
        }
    }

    fun stopProjectTerminalCommand() {
        if (!_state.value.projectTerminalRunning) return
        projectTerminalStopRequested = true
        viewModelScope.launch(Dispatchers.IO) {
            projectTerminalProcess?.destroy()
            delay(400)
            if (projectTerminalProcess?.isAlive == true) projectTerminalProcess?.destroyForcibly()
        }
    }

    fun sendProjectTerminalInput(text: String) {
        sendProcessInput(projectTerminalProcess, text)
    }

    fun interruptProjectTerminalCommand() {
        interruptProcess(projectTerminalProcess)
    }

    fun clearProjectTerminal() {
        val project = _state.value.activeProject ?: return
        if (_state.value.projectTerminalRunning) return
        _state.update { it.copy(projectTerminalLines = emptyList(), projectTerminalLiveOutput = "") }
        saveProjectTerminal(project.id, _state.value.projectTerminalCwd, emptyList())
    }

    fun refreshDeveloperDiagnostics() {
        if (diagnosticsJob?.isActive == true) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastDiagnosticsRefreshAtElapsedMillis < DIAGNOSTICS_REFRESH_COOLDOWN_MS) return
        _state.update { it.copy(diagnostics = it.diagnostics.copy(loading = true)) }
        diagnosticsJob = viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) { collectDeveloperDiagnostics() }
                lastDiagnosticsRefreshAtElapsedMillis = SystemClock.elapsedRealtime()
                _state.update { it.copy(diagnostics = snapshot) }
            } finally {
                diagnosticsJob = null
            }
        }
    }

    fun stopInactiveDeveloperProcesses() {
        viewModelScope.launch(Dispatchers.IO) {
            val current = _state.value
            if (!current.isRunning) {
                runCatching { claudeRuntime.stopActiveSession() }
                runCatching { dshRuntime.stopActiveSession() }
                runCatching { antigravityRuntime.stopActiveSession() }
            }
            if (!current.projectTerminalRunning) {
                projectTerminalProcess?.takeIf(Process::isAlive)?.destroyForcibly()
                projectTerminalProcess = null
            }
            if (!current.androidBuildRunning) {
                androidBuildProcess?.takeIf(Process::isAlive)?.destroyForcibly()
                androidBuildProcess = null
            }
            withContext(Dispatchers.Main) {
                _state.update { it.copy(toastMessage = str(R.string.diagnostics_inactive_stopped)) }
                lastDiagnosticsRefreshAtElapsedMillis = 0L
                refreshDeveloperDiagnostics()
            }
        }
    }

    fun clearDeveloperRuntimeCache() {
        val current = _state.value
        if (current.isRunning || current.projectTerminalRunning || current.androidBuildRunning) {
            _state.update { it.copy(toastMessage = str(R.string.diagnostics_cache_busy)) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            getApplication<Application>().cacheDir.listFiles().orEmpty()
                .filter { it.isFile && it.name.startsWith("runtime-output-") }
                .forEach { runCatching { it.delete() } }
            withContext(Dispatchers.Main) {
                _state.update { it.copy(toastMessage = str(R.string.diagnostics_cache_cleared)) }
                lastDiagnosticsRefreshAtElapsedMillis = 0L
                refreshDeveloperDiagnostics()
            }
        }
    }

    /** Drops only rebuildable or already-persisted data when Android reports memory pressure. */
    fun releaseMemoryCaches() {
        folderMetadataCache.clear()
        cachedRecentExitSummary = null
        _state.update { current ->
            current.copy(
                projectTerminalLines = current.projectTerminalLines.takeLast(MEMORY_PRESSURE_TERMINAL_LINES),
                projectTerminalLiveOutput = current.projectTerminalLiveOutput.takeLast(MEMORY_PRESSURE_TEXT_CHARS),
                androidBuildLog = current.androidBuildLog.takeLast(MEMORY_PRESSURE_TEXT_CHARS),
                androidLogcat = current.androidLogcat.copy(
                    lines = current.androidLogcat.lines.takeLast(MEMORY_PRESSURE_LOGCAT_LINES),
                ),
            )
        }
    }

    private fun collectDeveloperDiagnostics(): DeveloperDiagnostics {
        val current = _state.value
        val memory = Debug.MemoryInfo().also(Debug::getMemoryInfo)
        val runtime = Runtime.getRuntime()
        val active = buildList {
            if (current.isRunning) add(current.agentKind.title)
            if (current.projectTerminalRunning || projectTerminalProcess?.isAlive == true) add(str(R.string.an_process_project_terminal))
            if (terminalProcess?.isAlive == true) add(str(R.string.an_process_quick_terminal))
            if (current.androidBuildRunning || androidBuildProcess?.isAlive == true) add(str(R.string.an_android_build))
            if (current.androidLogcat.running || androidLogcatProcess?.isAlive == true) add(str(R.string.android_logcat_tab))
        }
        val runtimeCache = getApplication<Application>().cacheDir.listFiles().orEmpty()
            .asSequence()
            .filter { it.isFile && it.name.startsWith("runtime-output-") }
            .sumOf(File::length)
        return DeveloperDiagnostics(
            appPssBytes = memory.totalPss.toLong() * 1_024L,
            javaHeapBytes = runtime.totalMemory() - runtime.freeMemory(),
            javaHeapMaxBytes = runtime.maxMemory(),
            activeProcesses = active,
            messageCount = current.messages.size,
            liveActivityCount = current.liveProcess.size,
            terminalBufferBytes = utf8SizeInBytes(current.projectTerminalLiveOutput) +
                current.projectTerminalLines.sumOf { utf8SizeInBytes(it.output) },
            buildLogBytes = utf8SizeInBytes(current.androidBuildLog),
            logcatLines = current.androidLogcat.lines.size,
            fileEntries = current.workspaceFiles.size,
            runtimeCacheBytes = runtimeCache,
            recentExit = recentAppExitSummary(),
            refreshedAtMillis = System.currentTimeMillis(),
        )
    }

    private fun recentAppExitSummary(): String? {
        val now = SystemClock.elapsedRealtime()
        if (now - recentExitLoadedAtElapsedMillis < RECENT_EXIT_CACHE_MS) return cachedRecentExitSummary
        recentExitLoadedAtElapsedMillis = now
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val manager = getApplication<Application>().getSystemService(ActivityManager::class.java)
        val exit = manager.getHistoricalProcessExitReasons(getApplication<Application>().packageName, 0, 8)
            .firstOrNull { info ->
                info.reason == android.app.ApplicationExitInfo.REASON_ANR ||
                    info.reason == android.app.ApplicationExitInfo.REASON_CRASH ||
                    info.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                    info.reason == android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE ||
                    info.reason == android.app.ApplicationExitInfo.REASON_LOW_MEMORY
            } ?: run {
                cachedRecentExitSummary = null
                return null
            }
        val reason = when (exit.reason) {
            android.app.ApplicationExitInfo.REASON_ANR -> "ANR"
            android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> str(R.string.an_exit_low_memory)
            android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> str(R.string.an_exit_excessive_resources)
            android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> str(R.string.an_exit_native_crash)
            else -> str(R.string.an_exit_crash)
        }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(exit.timestamp))
        return ("$reason · $time" + exit.description?.takeIf(String::isNotBlank)?.let { " · ${it.take(160)}" }.orEmpty())
            .also { cachedRecentExitSummary = it }
    }

    private fun runProjectTerminalProcess(
        projectId: String,
        command: String,
        cwd: String,
        emulateHardLinks: Boolean,
    ): ProjectTerminalResult {
        if (!installer.isInstalled()) return ProjectTerminalResult(str(R.string.vm_linux_not_ready), 1, cwd)
        val installed = installer.installedRuntime()
        val project = _state.value.projects.firstOrNull { it.id == projectId }
            ?: _state.value.activeProject?.takeIf { it.id == projectId }
            ?: return ProjectTerminalResult(str(R.string.vm_project_unavailable), 1, cwd)
        val workspace = projectWorkspaceRoot(project)
        val guestWorkspacePath = projectGuestRoot(project)
        val marker = "__POCKETDEV_CWD_${UUID.randomUUID()}__"
        val preparedCommand = prepareInteractiveShellCommand(command)
        val script = """
            cd -- ${shellQuote(cwd)} || exit 1
            $preparedCommand
            pocket_status=${'$'}?
            printf '\n$marker%s\n' "${'$'}PWD"
            exit ${'$'}pocket_status
        """.trimIndent()
        val process = installer.process(
            proot = installed.proot,
            rootfs = installed.rootfs,
            workspace = workspace,
            environment = emptyMap(),
            guestCommand = listOf("/usr/bin/bash", "-lc", script),
            guestWorkspacePath = guestWorkspacePath,
            emulateHardLinks = emulateHardLinks,
        )
        projectTerminalProcess = process
        projectTerminalProjectId = projectId
        if (projectTerminalStopRequested) process.destroy()
        val native = process as? NativeSpawnProcess
            ?: return ProjectTerminalResult(str(R.string.vm_unsupported_terminal_process), 1, cwd)
        var offset = 0L
        val output = StringBuilder()
        var autoConfirmed = false
        while (process.isAlive || native.outputFile.length() > offset) {
            val available = native.outputFile.length() - offset
            if (available <= 0) {
                Thread.sleep(50)
                continue
            }
            val bytes = ByteArray(minOf(available, 16L * 1024).toInt())
            val count = RandomAccessFile(native.outputFile, "r").use { file ->
                file.seek(offset)
                file.read(bytes)
            }
            if (count > 0) {
                offset += count
                output.append(bytes.decodeToString(0, count))
                val visible = sanitizeTerminalOutput(output.toString().substringBefore(marker))
                    .takeLast(MAX_PROJECT_TERMINAL_OUTPUT)
                if (!autoConfirmed && shouldAutoConfirmPackageCommand(command, visible)) {
                    process.outputStream.write("y\n".toByteArray())
                    process.outputStream.flush()
                    autoConfirmed = true
                }
                val detectedPreviewUrl = detectPreviewUrl(visible)
                _state.update { current ->
                    if (current.activeProject?.id == projectId) {
                        current.copy(
                            projectTerminalLiveOutput = visible,
                            previewReady = current.previewReady || detectedPreviewUrl != null,
                            previewUrl = detectedPreviewUrl ?: current.previewUrl,
                        )
                    } else current
                }
            }
        }
        val exitCode = process.waitFor()
        runCatching { process.outputStream.close() }
        val raw = output.toString()
        val cwdAfter = raw.substringAfter(marker, "")
            .lineSequence()
            .firstOrNull()
            ?.trim()
            ?.takeIf { it == guestWorkspacePath || it.startsWith("$guestWorkspacePath/") }
            ?: cwd
        val cleanOutput = sanitizeTerminalOutput(raw.substringBefore(marker))
            .trim()
            .takeLast(MAX_PROJECT_TERMINAL_OUTPUT)
        return ProjectTerminalResult(cleanOutput, exitCode, cwdAfter)
    }

    private fun sendProcessInput(process: Process?, text: String) {
        if (process?.isAlive != true || text.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                process.outputStream.write((text + "\n").toByteArray())
                process.outputStream.flush()
            }.onFailure {
                _state.update { current -> current.copy(toastMessage = str(R.string.vm_process_not_accepting_input)) }
            }
        }
    }

    private fun interruptProcess(process: Process?) {
        if (process?.isAlive != true) return
        viewModelScope.launch(Dispatchers.IO) {
            (process as? NativeSpawnProcess)?.interrupt() ?: process.destroy()
        }
    }

    /**
     * Package management must never block on Y/N, locale, timezone, service-restart,
     * or config-file dialogs in the phone UI. Other commands remain interactive and
     * can receive input through [sendProcessInput].
     */
    private fun prepareInteractiveShellCommand(command: String): String {
        val normalizedApt = command
            .replace(Regex("(?<![\\w-])sudo\\s+apt(?:-get)?\\s+"), "apt-get ")
            .replace(Regex("(?<![\\w-])apt\\s+"), "apt-get ")
            .replace(
                Regex("(?<![\\w-])apt-get\\s+(install|upgrade|full-upgrade|dist-upgrade|remove|autoremove|fix-broken)\\b"),
                "apt-get -y -o Dpkg::Options::=--force-confold $1",
            )
        return "export DEBIAN_FRONTEND=noninteractive APT_LISTCHANGES_FRONTEND=none UCF_FORCE_CONFFOLD=1 NEEDRESTART_MODE=a TZ=Etc/UTC LC_ALL=C.UTF-8; $normalizedApt"
    }

    private fun shouldAutoConfirmPackageCommand(command: String, output: String): Boolean {
        val packageCommand = Regex("(?i)(^|[;&|]\\s*)(sudo\\s+)?(apt|apt-get|dpkg)\\b").containsMatchIn(command)
        if (!packageCommand) return false
        val tail = output.takeLast(500)
        return Regex("(?i)(do you want to continue|continue\\?)\\s*\\[[Yy]/[Nn]\\]").containsMatchIn(tail)
    }

    private fun isDestructiveTerminalCommand(command: String): Boolean {
        val normalized = command.lowercase().replace(Regex("\\s+"), " ")
        return listOf(
            "rm -rf", "rm -fr", "git reset --hard", "git clean -f", "git push --force",
            "mkfs", "dd if=", "chmod -r 777", "shutdown", "reboot", ":(){", "kill \$(pgrep", "pkill -f",
        ).any(normalized::contains) || Regex("(curl|wget).*(\\||>)\\s*(sh|bash)").containsMatchIn(normalized)
    }

    private fun detectPreviewUrl(output: String): String? {
        val match = Regex("https?://(?:localhost|127\\.0\\.0\\.1|0\\.0\\.0\\.0):(\\d{2,5})(?:/[^\\s]*)?")
            .findAll(output)
            .lastOrNull()
            ?: return null
        val port = match.groupValues[1].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
        return "http://127.0.0.1:$port/"
    }

    private fun detectServerUrl(command: String): String? {
        val match = Regex("""python(?:3)?\s+-m\s+http\.server(?:\s+(\d{2,5}))?""")
            .find(command)
            ?: return null
        val port = match.groupValues.getOrNull(1)?.toIntOrNull() ?: 8000
        return port.takeIf { it in 1..65535 }?.let { "http://127.0.0.1:$it/" }
    }

    private fun shellQuote(value: String): String = "'${value.replace("'", "'\\''")}'"

    private fun terminalHistoryFile(projectId: String): File =
        File(getApplication<Application>().filesDir, "terminal-history/$projectId.json")

    private fun loadProjectTerminal(project: Project): ProjectTerminalSnapshot {
        val file = terminalHistoryFile(project.id)
        val guestRoot = projectGuestRoot(project)
        if (!file.isFile) return ProjectTerminalSnapshot(cwd = guestRoot)
        return runCatching {
            val root = JSONObject(file.readText())
            val array = root.optJSONArray("lines") ?: JSONArray()
            val lines = (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                TerminalOutputLine(
                    id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                    command = item.optString("command"),
                    output = item.optString("output"),
                    exitCode = item.optInt("exitCode"),
                )
            }
            ProjectTerminalSnapshot(
                lines = lines.takeLast(MAX_PROJECT_TERMINAL_HISTORY),
                cwd = root.optString("cwd", guestRoot).takeIf {
                    it == guestRoot || it.startsWith("$guestRoot/")
                } ?: guestRoot,
            )
        }.getOrDefault(ProjectTerminalSnapshot(cwd = guestRoot))
    }

    private fun saveProjectTerminal(projectId: String, cwd: String, lines: List<TerminalOutputLine>) {
        runCatching {
            val file = terminalHistoryFile(projectId)
            file.parentFile?.mkdirs()
            val array = JSONArray()
            lines.takeLast(MAX_PROJECT_TERMINAL_HISTORY).forEach { line ->
                array.put(
                    JSONObject()
                        .put("id", line.id)
                        .put("command", line.command)
                        .put("output", line.output.takeLast(MAX_PROJECT_TERMINAL_OUTPUT))
                        .put("exitCode", line.exitCode),
                )
            }
            file.writeText(JSONObject().put("cwd", cwd).put("lines", array).toString())
        }
    }

    private fun projectGuestRoot(project: Project): String = "/workspace/${project.slug}"

    private fun projectWorkspaceRoot(project: Project): File {
        val base = File(getApplication<Application>().filesDir, "workspaces/${project.id}")
            .apply { mkdirs() }
            .canonicalFile
        if (project.rootPath.isBlank()) return base
        val selected = File(base, project.rootPath).canonicalFile
        require(selected.toPath().startsWith(base.toPath())) { str(R.string.vm_unsafe_project_root) }
        return selected.apply { mkdirs() }
    }

    fun buildAndRunAndroidApp() {
        performAndroidAction(AndroidAction.BUILD_AND_RUN)
    }

    fun performAndroidAction(action: AndroidAction) {
        when (action) {
            AndroidAction.BUILD -> {
                if (!completeFromReusableApk(action, launch = false)) startAndroidGradleTask("assembleDebug", action)
            }
            AndroidAction.FORCE_BUILD -> startAndroidGradleTask("assembleDebug", action)
            AndroidAction.INSTALL -> installLatestAndroidApk(launch = false, action = action)
            AndroidAction.RUN -> runLatestAndroidApk()
            AndroidAction.BUILD_AND_RUN -> {
                if (!completeFromReusableApk(action, launch = true)) startAndroidGradleTask("assembleDebug", action)
            }
            AndroidAction.CLEAN -> startAndroidGradleTask("clean", action)
            AndroidAction.NONE -> Unit
        }
    }

    private fun completeFromReusableApk(action: AndroidAction, launch: Boolean): Boolean {
        val current = _state.value
        val project = current.activeProject ?: return false
        if (current.isRunning || current.projectTerminalRunning || current.androidBuildRunning) return false
        val workspace = findAndroidProjectRoot(projectWorkspaceRoot(project)) ?: return false
        val apk = findReusableDebugApk(workspace) ?: return false
        if (launch) {
            if (AndroidAppInstaller.openIfAlreadyInstalled(getApplication(), apk)) {
                androidLaunchAtMillis = System.currentTimeMillis()
            } else {
                beginAndroidInstall(apk, launch = true, action = action)
                return true
            }
        }
        val now = System.currentTimeMillis()
        val message = if (launch) str(R.string.an_no_changes_opened_app) else str(R.string.an_apk_already_current)
        _state.update {
            it.copy(
                androidBuildRunning = false,
                androidBuildPhase = AndroidBuildPhase.SUCCEEDED,
                androidBuildAction = action,
                androidBuildStage = AndroidBuildStage.COMPLETE,
                androidBuildIssues = emptyList(),
                androidBuildMessage = message,
                androidBuildLog = "Gradle skipped: project files have not changed since the last successful build.\n",
                androidBuildStartedAtMillis = now,
                androidBuildFinishedAtMillis = now,
                androidBuildApkPath = apk.absolutePath,
                androidBuildApkSizeBytes = apk.length(),
                toastMessage = message,
            )
        }
        saveAndroidBuildRecord(project.id)
        refreshAndroidApkInfo()
        return true
    }

    fun cleanAndroidProject() {
        performAndroidAction(AndroidAction.CLEAN)
    }

    private fun runLatestAndroidApk() {
        val project = _state.value.activeProject ?: return
        val root = findAndroidProjectRoot(projectWorkspaceRoot(project))
        val apk = root?.let(::findDebugApk)
        if (apk == null) {
            _state.update { it.copy(toastMessage = str(R.string.an_build_apk_before_run)) }
            return
        }
        if (AndroidAppInstaller.openIfAlreadyInstalled(getApplication(), apk)) {
            androidLaunchAtMillis = System.currentTimeMillis()
            val now = System.currentTimeMillis()
            _state.update {
                it.copy(
                    androidBuildAction = AndroidAction.RUN,
                    androidBuildStage = AndroidBuildStage.COMPLETE,
                    androidBuildPhase = AndroidBuildPhase.SUCCEEDED,
                    androidBuildMessage = str(R.string.an_app_launched_without_rebuild),
                    androidBuildStartedAtMillis = now,
                    androidBuildFinishedAtMillis = now,
                    toastMessage = str(R.string.an_app_launched),
                )
            }
        } else {
            beginAndroidInstall(apk, launch = true, action = AndroidAction.RUN)
        }
    }

    private fun installLatestAndroidApk(launch: Boolean, action: AndroidAction) {
        val project = _state.value.activeProject ?: return
        val root = findAndroidProjectRoot(projectWorkspaceRoot(project))
        val apk = root?.let(::findDebugApk)
        if (apk == null) {
            _state.update { it.copy(toastMessage = str(R.string.an_build_apk_before_install)) }
            return
        }
        beginAndroidInstall(apk, launch, action)
    }

    private fun beginAndroidInstall(apk: File, launch: Boolean, action: AndroidAction) {
        if (_state.value.androidBuildRunning && pendingAndroidInstallId != null) return
        val operationId = UUID.randomUUID().toString()
        pendingAndroidInstallId = operationId
        pendingAndroidInstallLaunch = launch
        val now = System.currentTimeMillis()
        _state.update {
            it.copy(
                androidBuildRunning = true,
                androidBuildAction = action,
                androidBuildStage = AndroidBuildStage.INSTALLING,
                androidBuildPhase = AndroidBuildPhase.BUILDING,
                androidBuildMessage = if (launch) str(R.string.an_installing_apk_before_launch) else str(R.string.an_installing_apk),
                androidBuildIssues = emptyList(),
                androidBuildStartedAtMillis = it.androidBuildStartedAtMillis ?: now,
                androidBuildFinishedAtMillis = null,
                androidBuildApkPath = apk.absolutePath,
                androidBuildApkSizeBytes = apk.length(),
            )
        }
        runCatching {
            AndroidAppInstaller.install(getApplication(), apk, launchAfterInstall = launch, operationId = operationId)
        }.onFailure { error ->
            pendingAndroidInstallId = null
            pendingAndroidInstallLaunch = false
            _state.update {
                it.copy(
                    androidBuildRunning = false,
                    androidBuildPhase = AndroidBuildPhase.FAILED,
                    androidBuildStage = AndroidBuildStage.FAILED,
                    androidBuildMessage = error.message ?: str(R.string.an_could_not_start_install),
                    androidBuildIssues = listOf(AndroidBuildIssue(title = str(R.string.rt_apk_install_failed), detail = error.message ?: str(R.string.an_could_not_start_installer))),
                )
            }
        }
    }

    fun cancelAndroidBuild() {
        if (!_state.value.androidBuildRunning) return
        androidBuildStopRequested = true
        _state.update {
            it.copy(
                androidBuildPhase = AndroidBuildPhase.CANCELLING,
                androidBuildStage = AndroidBuildStage.CANCELLING,
                androidBuildMessage = str(R.string.an_stopping_gradle),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            androidBuildProcess?.destroy()
            delay(500)
            if (androidBuildProcess?.isAlive == true) androidBuildProcess?.destroyForcibly()
        }
    }

    private fun startAndroidGradleTask(task: String, action: AndroidAction) {
        val project = _state.value.activeProject ?: return
        if (_state.value.androidBuildRunning) return
        if (!installer.isStackInstalled(DevStack.ANDROID)) {
            _state.update {
                it.copy(toastMessage = str(R.string.vm_android_tools_missing))
            }
            return
        }
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_wait_agent_before_build)) }
            return
        }
        if (_state.value.projectTerminalRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_wait_terminal_before_build)) }
            return
        }
        val startedAt = System.currentTimeMillis()
        androidBuildStopRequested = false
        _state.update {
            it.copy(
                androidBuildRunning = true,
                androidBuildPhase = AndroidBuildPhase.PREPARING,
                androidBuildAction = action,
                androidBuildStage = AndroidBuildStage.PREPARING,
                androidBuildIssues = emptyList(),
                androidBuildMessage = if (task == "clean") str(R.string.an_preparing_clean) else str(R.string.an_preparing_build),
                androidBuildLog = "",
                androidBuildStartedAtMillis = startedAt,
                androidBuildFinishedAtMillis = null,
                androidBuildApkPath = null,
                androidBuildApkSizeBytes = null,
                toastMessage = null,
            )
        }
        saveAndroidBuildRecord(project.id)
        startAndroidBuildForegroundService(project, task)
        viewModelScope.launch(Dispatchers.IO) {
            var buildWorkspace: File? = null
            var finalOutput = ""
            var finalExitCode = -1
            runCatching {
                val installed = installer.installedRuntime()
                val workspace = findAndroidProjectRoot(projectWorkspaceRoot(project))
                    ?: error(str(R.string.vm_no_android_project))
                buildWorkspace = workspace
                val command = androidGradleCommand(workspace, task)
                _state.update {
                    it.copy(
                        androidBuildPhase = AndroidBuildPhase.BUILDING,
                        androidBuildStage = AndroidBuildStage.RESOLVING,
                        androidBuildMessage = if (task == "clean") str(R.string.an_cleaning_project) else str(R.string.an_running_assemble),
                        androidBuildLog = "$ $command\n",
                    )
                }
                val process = installer.process(
                    installed.proot, installed.rootfs, workspace, emptyMap(),
                    listOf("/usr/bin/bash", "-lc", command),
                    projectGuestRoot(project),
                )
                androidBuildProcess = process
                RuntimeTaskController.stopAction = ::cancelAndroidBuild
                val native = process as? NativeSpawnProcess ?: error(str(R.string.an_unsupported_build_process))
                var offset = 0L
                while (process.isAlive || native.outputFile.length() > offset) {
                    val available = native.outputFile.length() - offset
                    if (available <= 0L) {
                        Thread.sleep(75)
                        continue
                    }
                    val bytes = ByteArray(minOf(available, 16L * 1024).toInt())
                    val count = RandomAccessFile(native.outputFile, "r").use { file ->
                        file.seek(offset)
                        file.read(bytes)
                    }
                    if (count > 0) {
                        offset += count
                        val chunk = sanitizeTerminalOutput(bytes.decodeToString(0, count))
                        _state.update { current ->
                            val nextStage = inferAndroidBuildStage(chunk, current.androidBuildStage)
                            current.copy(
                                androidBuildLog = (current.androidBuildLog + chunk).takeLast(MAX_ANDROID_BUILD_LOG),
                                androidBuildStage = nextStage,
                                androidBuildMessage = androidStageMessage(nextStage),
                            )
                        }
                    }
                }
                val exitCode = process.waitFor()
                val buildOutput = sanitizeTerminalOutput(native.outputFile.readTailText(MAX_PROCESS_OUTPUT_BYTES))
                finalExitCode = exitCode
                finalOutput = buildOutput
                if (androidBuildStopRequested) throw java.util.concurrent.CancellationException("Build cancelled")
                check(exitCode == 0) {
                    diagnoseAndroidBuildFailure(buildOutput, exitCode)
                }
                if (task == "clean") null else {
                    _state.update { it.copy(androidBuildStage = AndroidBuildStage.FINDING_APK, androidBuildMessage = str(R.string.an_finding_apk)) }
                    findDebugApk(workspace) ?: error(str(R.string.an_no_debug_apk_found))
                }
            }.onSuccess { apk ->
                val shouldInstallAndRun = apk != null && action == AndroidAction.BUILD_AND_RUN
                val message = if (apk == null) str(R.string.an_project_cleaned) else str(R.string.an_debug_apk_built)
                val buildCompletedAt = System.currentTimeMillis()
                withContext(Dispatchers.Main) {
                    _state.update { current ->
                        val duration = (buildCompletedAt - startedAt).coerceAtLeast(1L)
                        val recentDurations = if (apk != null) {
                            (current.androidBuildRecentDurationsMillis + duration).takeLast(5)
                        } else current.androidBuildRecentDurationsMillis
                        current.copy(
                            androidBuildRunning = shouldInstallAndRun,
                            androidBuildPhase = AndroidBuildPhase.SUCCEEDED,
                            androidBuildStage = if (shouldInstallAndRun) AndroidBuildStage.INSTALLING else AndroidBuildStage.COMPLETE,
                            androidBuildMessage = message,
                            androidBuildIssues = emptyList(),
                            androidBuildFinishedAtMillis = buildCompletedAt,
                            androidBuildApkPath = apk?.absolutePath,
                            androidBuildApkSizeBytes = apk?.length(),
                            androidBuildRecentDurationsMillis = recentDurations,
                            toastMessage = message,
                        )
                    }
                    saveAndroidBuildRecord(project.id)
                    refreshAndroidApkInfo()
                }
                finishAndroidBuildForegroundService(project, message, failed = false)
                if (shouldInstallAndRun) beginAndroidInstall(apk!!, launch = true, action = action)
            }.onFailure { error ->
                val cancelled = error is java.util.concurrent.CancellationException || androidBuildStopRequested
                val message = if (cancelled) str(R.string.an_build_cancelled) else error.message?.let { localizedAndroidBuildText(AppStrings.context(getApplication()), it) } ?: str(R.string.an_could_not_build_apk)
                val issues = if (cancelled) emptyList() else buildWorkspace?.let {
                    parseAndroidBuildIssues(finalOutput.ifBlank { message }, it, finalExitCode)
                }.orEmpty().ifEmpty { listOf(AndroidBuildIssue(title = str(R.string.android_build_failed_title), detail = message)) }
                withContext(Dispatchers.Main) {
                    _state.update {
                        it.copy(
                            androidBuildRunning = false,
                            androidBuildPhase = if (cancelled) AndroidBuildPhase.CANCELLED else AndroidBuildPhase.FAILED,
                            androidBuildStage = if (cancelled) AndroidBuildStage.CANCELLED else AndroidBuildStage.FAILED,
                            androidBuildMessage = message,
                            androidBuildIssues = issues,
                            androidBuildFinishedAtMillis = System.currentTimeMillis(),
                            toastMessage = message,
                        )
                    }
                    saveAndroidBuildRecord(project.id)
                }
                finishAndroidBuildForegroundService(project, message, failed = !cancelled, cancelled = cancelled)
            }.also {
                androidBuildProcess = null
                androidBuildStopRequested = false
                RuntimeTaskController.stopAction = null
                steeringToFollowUp = false
                if (pendingFollowUps.isNotEmpty()) {
                    viewModelScope.launch {
                        delay(150)
                        if (!_state.value.isRunning && !_state.value.androidBuildRunning && !_state.value.projectTerminalRunning) {
                            startNextFollowUp()
                        }
                    }
                }
            }
        }
    }

    private fun requiresAndroidToolchain(command: String): Boolean =
        Regex("(?m)(^|[;&|]\\s*)(?:\\./)?gradle(?:w)?(?:\\s|$)", RegexOption.IGNORE_CASE).containsMatchIn(command)

    private fun androidStageMessage(stage: AndroidBuildStage): String = when (stage) {
        AndroidBuildStage.PREPARING -> str(R.string.an_preparing_build)
        AndroidBuildStage.RESOLVING -> str(R.string.an_resolving_dependencies)
        AndroidBuildStage.COMPILING -> str(R.string.an_compiling_source)
        AndroidBuildStage.RESOURCES -> str(R.string.an_processing_resources)
        AndroidBuildStage.PACKAGING -> str(R.string.an_packaging_apk)
        AndroidBuildStage.FINDING_APK -> str(R.string.an_finding_apk)
        AndroidBuildStage.INSTALLING -> str(R.string.an_installing_apk)
        AndroidBuildStage.LAUNCHING -> str(R.string.an_launching_app)
        AndroidBuildStage.COMPLETE -> str(R.string.android_stage_complete)
        AndroidBuildStage.CANCELLING -> str(R.string.an_stopping_gradle)
        AndroidBuildStage.CANCELLED -> str(R.string.an_build_cancelled)
        AndroidBuildStage.FAILED -> str(R.string.an_operation_failed)
        AndroidBuildStage.IDLE -> str(R.string.android_stage_idle)
    }

    private fun startAndroidBuildForegroundService(project: Project, task: String) {
        ContextCompat.startForegroundService(
            getApplication(),
            Intent(getApplication(), RuntimeExecutionService::class.java)
                .setAction(RuntimeExecutionService.ACTION_START)
                .putExtra(RuntimeExecutionService.EXTRA_PROJECT_NAME, project.name)
                .putExtra(RuntimeExecutionService.EXTRA_TITLE, if (task == "clean") str(R.string.an_notif_cleaning_title) else str(R.string.an_notif_building_title))
                .putExtra(RuntimeExecutionService.EXTRA_DETAIL, if (task == "clean") str(R.string.an_notif_cleaning_detail) else str(R.string.an_notif_building_detail))
                .putExtra(RuntimeExecutionService.EXTRA_CAN_STOP, true),
        )
    }

    private fun finishAndroidBuildForegroundService(
        project: Project,
        detail: String,
        failed: Boolean,
        cancelled: Boolean = false,
    ) {
        runCatching {
            getApplication<Application>().startService(
                Intent(getApplication(), RuntimeExecutionService::class.java)
                    .setAction(
                        when {
                            cancelled -> RuntimeExecutionService.ACTION_CANCELLED
                            failed -> RuntimeExecutionService.ACTION_FAILED
                            else -> RuntimeExecutionService.ACTION_COMPLETE
                        },
                    )
                    .putExtra(RuntimeExecutionService.EXTRA_PROJECT_NAME, project.name)
                    .putExtra(RuntimeExecutionService.EXTRA_DETAIL, detail),
            )
        }
    }

    private fun androidBuildRecordFile(projectId: String): File =
        File(getApplication<Application>().filesDir, "android-builds/$projectId.json")

    private fun saveAndroidBuildRecord(projectId: String) {
        val state = _state.value
        runCatching {
            androidBuildRecordFile(projectId).apply {
                parentFile?.mkdirs()
                writeText(
                    JSONObject()
                        .put("phase", state.androidBuildPhase.name)
                        .put("message", state.androidBuildMessage)
                        .put("log", state.androidBuildLog.takeLast(MAX_ANDROID_BUILD_LOG))
                        .put("startedAtMillis", state.androidBuildStartedAtMillis)
                        .put("finishedAtMillis", state.androidBuildFinishedAtMillis)
                        .put("apkPath", state.androidBuildApkPath)
                        .put("apkSizeBytes", state.androidBuildApkSizeBytes)
                        .put("action", state.androidBuildAction.name)
                        .put("stage", state.androidBuildStage.name)
                        .put("recentDurationsMillis", JSONArray(state.androidBuildRecentDurationsMillis))
                        .put("issues", JSONArray().apply {
                            state.androidBuildIssues.forEach { issue ->
                                put(JSONObject()
                                    .put("severity", issue.severity.name)
                                    .put("title", issue.title)
                                    .put("detail", issue.detail)
                                    .put("suggestion", issue.suggestion)
                                    .put("filePath", issue.filePath)
                                    .put("line", issue.line)
                                    .put("column", issue.column))
                            }
                        })
                        .toString(),
                )
            }
        }
    }

    private fun loadAndroidBuildRecord(projectId: String): AndroidBuildRecord {
        val file = androidBuildRecordFile(projectId)
        if (!file.isFile) return AndroidBuildRecord()
        return runCatching {
            val json = JSONObject(file.readText())
            val phase = runCatching { AndroidBuildPhase.valueOf(json.optString("phase")) }
                .getOrDefault(AndroidBuildPhase.IDLE)
                .let { if (it in setOf(AndroidBuildPhase.PREPARING, AndroidBuildPhase.BUILDING, AndroidBuildPhase.CANCELLING)) AndroidBuildPhase.CANCELLED else it }
            AndroidBuildRecord(
                phase = phase,
                message = if (phase == AndroidBuildPhase.CANCELLED) str(R.string.an_previous_build_interrupted) else json.optString("message").takeIf(String::isNotBlank),
                log = json.optString("log"),
                startedAtMillis = json.optLong("startedAtMillis").takeIf { it > 0L },
                finishedAtMillis = json.optLong("finishedAtMillis").takeIf { it > 0L },
                apkPath = json.optString("apkPath").takeIf { it.isNotBlank() && File(it).isFile },
                apkSizeBytes = json.optLong("apkSizeBytes").takeIf { it > 0L },
                action = runCatching { AndroidAction.valueOf(json.optString("action")) }.getOrDefault(AndroidAction.NONE),
                recentDurationsMillis = json.optJSONArray("recentDurationsMillis")?.let { array ->
                    (0 until array.length()).mapNotNull { index -> array.optLong(index).takeIf { it > 0L } }
                }.orEmpty(),
                stage = runCatching { AndroidBuildStage.valueOf(json.optString("stage")) }.getOrDefault(
                    when (phase) {
                        AndroidBuildPhase.SUCCEEDED -> AndroidBuildStage.COMPLETE
                        AndroidBuildPhase.FAILED -> AndroidBuildStage.FAILED
                        AndroidBuildPhase.CANCELLED -> AndroidBuildStage.CANCELLED
                        else -> AndroidBuildStage.IDLE
                    },
                ),
                issues = json.optJSONArray("issues")?.let { array ->
                    (0 until array.length()).mapNotNull { index ->
                        array.optJSONObject(index)?.let { item ->
                            AndroidBuildIssue(
                                severity = runCatching { com.jarves.mh.runtime.AndroidIssueSeverity.valueOf(item.optString("severity")) }
                                    .getOrDefault(com.jarves.mh.runtime.AndroidIssueSeverity.ERROR),
                                title = item.optString("title"),
                                detail = item.optString("detail"),
                                suggestion = item.optString("suggestion").takeIf(String::isNotBlank),
                                filePath = item.optString("filePath").takeIf(String::isNotBlank),
                                line = item.optInt("line").takeIf { it > 0 },
                                column = item.optInt("column").takeIf { it > 0 },
                            )
                        }
                    }
                }.orEmpty(),
            )
        }.getOrDefault(AndroidBuildRecord())
    }

    fun refreshAndroidDashboard() {
        refreshAndroidApkInfo()
        refreshAndroidHealth()
    }

    fun refreshAndroidApkInfo() {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val info = runCatching {
                val projectRoot = findAndroidProjectRoot(projectWorkspaceRoot(project)) ?: return@runCatching null
                val apk = findDebugApk(projectRoot) ?: return@runCatching null
                val app = getApplication<Application>()
                @Suppress("DEPRECATION")
                val archive = app.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
                val packageName = archive?.packageName ?: AndroidAppInstaller.packageName(app, apk)
                AndroidApkInfo(
                    path = apk.absolutePath,
                    fileName = apk.name,
                    sizeBytes = apk.length(),
                    builtAtMillis = apk.lastModified(),
                    packageName = packageName,
                    versionName = archive?.versionName,
                    versionCode = archive?.let {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong()
                    },
                    minSdk = archive?.applicationInfo?.minSdkVersion,
                    targetSdk = archive?.applicationInfo?.targetSdkVersion,
                    stale = isDebugApkStale(projectRoot, apk),
                    installed = packageName?.let { AndroidAppInstaller.isInstalled(app, it) } == true,
                    installedMatches = AndroidAppInstaller.installedMatches(app, apk),
                )
            }.getOrNull()
            _state.update { it.copy(androidApkInfo = info) }
        }
    }

    fun shareAndroidApk() {
        val info = _state.value.androidApkInfo ?: return
        val file = File(info.path).takeIf(File::isFile) ?: return
        runCatching {
            val app = getApplication<Application>()
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }, str(R.string.an_share_apk)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { error -> _state.update { it.copy(toastMessage = error.message ?: str(R.string.an_could_not_share_apk)) } }
    }

    fun saveAndroidApk(uri: Uri) {
        val info = _state.value.androidApkInfo ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val source = File(info.path).takeIf(File::isFile) ?: error(str(R.string.an_apk_unavailable))
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { output ->
                    source.inputStream().buffered().use { it.copyTo(output) }
                } ?: error(str(R.string.an_location_unavailable))
            }
            _state.update { it.copy(toastMessage = if (result.isSuccess) str(R.string.an_apk_saved) else result.exceptionOrNull()?.message ?: str(R.string.an_could_not_save_apk)) }
        }
    }

    fun openInstalledAndroidAppDetails() {
        val packageName = _state.value.androidApkInfo?.packageName ?: return
        getApplication<Application>().startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun uninstallAndroidApp() {
        val packageName = _state.value.androidApkInfo?.packageName ?: return
        getApplication<Application>().startActivity(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openAndroidIssue(issue: AndroidBuildIssue) {
        val project = _state.value.activeProject ?: return
        val path = issue.filePath ?: return
        val root = projectWorkspaceRoot(project)
        val candidate = File(root, path)
        val resolved = when {
            candidate.isFile -> candidate
            else -> root.walkTopDown().firstOrNull { it.isFile && it.name == File(path).name }
        } ?: return
        val relative = resolved.relativeTo(root).invariantSeparatorsPath
        _state.update { it.copy(openedFile = OpenedFileState(path = relative, targetLine = issue.line, targetColumn = issue.column)) }
        loadOpenedFile(project, relative, issue.line, issue.column)
    }

    fun refreshAndroidHealth() {
        val project = _state.value.activeProject ?: return
        if (_state.value.androidHealthRunning) return
        _state.update { it.copy(androidHealthRunning = true, androidHealthChecks = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val checks = mutableListOf<AndroidHealthCheck>()
            val toolsInstalled = installer.isStackInstalled(DevStack.ANDROID)
            checks += AndroidHealthCheck(
                "tools", str(R.string.an_health_tools_title),
                if (toolsInstalled) str(R.string.an_health_tools_ok) else str(R.string.an_health_tools_missing),
                if (toolsInstalled) AndroidHealthStatus.PASSED else AndroidHealthStatus.FAILED,
                if (toolsInstalled) AndroidHealthFix.NONE else AndroidHealthFix.INSTALL_TOOLS,
            )
            val root = findAndroidProjectRoot(projectWorkspaceRoot(project))
            checks += AndroidHealthCheck(
                "project", str(R.string.an_health_project_title),
                root?.let { str(R.string.an_health_project_ok, it.name) } ?: str(R.string.an_health_project_missing),
                if (root != null) AndroidHealthStatus.PASSED else AndroidHealthStatus.FAILED,
            )
            val launcher = root?.let { File(it, "gradlew").isFile || File(it, "build.gradle").isFile || File(it, "build.gradle.kts").isFile } == true
            checks += AndroidHealthCheck(
                "gradle", str(R.string.an_health_gradle_title),
                if (launcher) str(R.string.an_health_gradle_ok) else str(R.string.an_health_gradle_missing),
                if (launcher) AndroidHealthStatus.PASSED else AndroidHealthStatus.FAILED,
            )
            if (toolsInstalled && root != null) {
                val (toolchainExit, output) = runAndroidGuestCommand(
                    project,
                    "java -version 2>&1 | grep -E '\"17\\.|version 17' >/dev/null && " +
                        "gradle --version >/dev/null && " +
                        "/root/android-sdk/build-tools/35.0.0/aapt2 version >/dev/null && " +
                        "printf POCKETDEV_TOOLCHAIN_OK",
                )
                val ok = toolchainExit == 0 && "POCKETDEV_TOOLCHAIN_OK" in output
                checks += AndroidHealthCheck(
                    "toolchain", str(R.string.an_health_toolchain_title),
                    if (ok) str(R.string.an_health_toolchain_ok) else str(R.string.an_health_toolchain_failed),
                    if (ok) AndroidHealthStatus.PASSED else AndroidHealthStatus.FAILED,
                    if (ok) AndroidHealthFix.NONE else AndroidHealthFix.INSTALL_TOOLS,
                )
                val compileSdk = root.walkTopDown().maxDepth(3).filter { it.isFile && it.name in setOf("build.gradle", "build.gradle.kts") }
                    .mapNotNull { Regex("compileSdk(?:Version)?\\s*(?:=|\\s)\\s*(\\d+)").find(it.readText())?.groupValues?.get(1)?.toIntOrNull() }
                    .maxOrNull()
                val platformAvailable = compileSdk == null || File(installer.installedRuntime().rootfs, "root/android-sdk/platforms/android-$compileSdk/android.jar").isFile
                checks += AndroidHealthCheck(
                    "sdk", str(R.string.an_health_sdk_title),
                    when { compileSdk == null -> str(R.string.an_health_sdk_unknown); platformAvailable -> str(R.string.an_health_sdk_ok, compileSdk); else -> str(R.string.an_health_sdk_missing, compileSdk) },
                    when { compileSdk == null -> AndroidHealthStatus.WARNING; platformAvailable -> AndroidHealthStatus.PASSED; else -> AndroidHealthStatus.FAILED },
                    if (!platformAvailable) AndroidHealthFix.INSTALL_TOOLS else AndroidHealthFix.NONE,
                )
            }
            val connectivity = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
            val online = network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            checks += AndroidHealthCheck(
                "network", str(R.string.an_health_network_title),
                if (online) str(R.string.an_health_network_ok) else str(R.string.an_health_network_offline),
                if (online) AndroidHealthStatus.PASSED else AndroidHealthStatus.WARNING,
                if (online) AndroidHealthFix.NONE else AndroidHealthFix.OPEN_NETWORK_SETTINGS,
            )
            val freeBytes = StatFs(app.filesDir.absolutePath).availableBytes
            val enoughStorage = freeBytes >= 1_500L * 1024L * 1024L
            checks += AndroidHealthCheck(
                "storage", str(R.string.an_health_storage_title),
                str(R.string.an_health_storage_detail, freeBytes / 1024 / 1024),
                if (enoughStorage) AndroidHealthStatus.PASSED else AndroidHealthStatus.WARNING,
                if (enoughStorage) AndroidHealthFix.NONE else AndroidHealthFix.OPEN_STORAGE_SETTINGS,
            )
            val installAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || app.packageManager.canRequestPackageInstalls()
            checks += AndroidHealthCheck(
                "install", str(R.string.an_health_install_title),
                if (installAllowed) str(R.string.an_health_install_ok) else str(R.string.an_health_install_missing),
                if (installAllowed) AndroidHealthStatus.PASSED else AndroidHealthStatus.FAILED,
                if (installAllowed) AndroidHealthFix.NONE else AndroidHealthFix.OPEN_INSTALL_SETTINGS,
            )
            val apk = root?.let(::findDebugApk)
            checks += AndroidHealthCheck(
                "apk", str(R.string.an_health_apk_title),
                when { apk == null -> str(R.string.an_health_apk_missing); isDebugApkStale(root, apk) -> str(R.string.an_health_apk_stale); else -> str(R.string.an_health_apk_ok) },
                when { apk == null -> AndroidHealthStatus.WARNING; isDebugApkStale(root, apk) -> AndroidHealthStatus.WARNING; else -> AndroidHealthStatus.PASSED },
            )
            _state.update { it.copy(androidHealthRunning = false, androidHealthChecks = checks) }
        }
    }

    fun performAndroidHealthFix(fix: AndroidHealthFix) {
        val app = getApplication<Application>()
        when (fix) {
            AndroidHealthFix.INSTALL_TOOLS -> {
                _state.update { current ->
                    current.copy(
                        androidHealthRunning = true,
                        androidHealthChecks = current.androidHealthChecks.map { check ->
                            if (check.fix == AndroidHealthFix.INSTALL_TOOLS) {
                                check.copy(
                                    detail = str(R.string.an_repairing_tools),
                                    status = AndroidHealthStatus.RUNNING,
                                    fix = AndroidHealthFix.NONE,
                                )
                            } else check
                        },
                    )
                }
                installDevStack(DevStack.ANDROID, refreshAndroidHealthAfter = true)
            }
            AndroidHealthFix.OPEN_INSTALL_SETTINGS -> app.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            AndroidHealthFix.OPEN_NETWORK_SETTINGS -> app.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            AndroidHealthFix.OPEN_STORAGE_SETTINGS -> app.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            AndroidHealthFix.CLEAN -> cleanAndroidProject()
            AndroidHealthFix.REFRESH -> refreshAndroidHealth()
            AndroidHealthFix.COPY_LOGCAT_COMMAND, AndroidHealthFix.NONE -> Unit
        }
    }

    private fun runAndroidGuestCommand(project: Project, command: String): Pair<Int, String> {
        return runCatching {
            val runtime = installer.installedRuntime()
            val workspace = projectWorkspaceRoot(project)
            val outputFile = File(getApplication<Application>().cacheDir, "android-health-${System.nanoTime()}.log")
            try {
                val process = installer.process(
                    runtime.proot, runtime.rootfs, workspace, emptyMap(),
                    listOf("/usr/bin/bash", "-lc", command), projectGuestRoot(project), outputFile = outputFile,
                )
                val exit = process.waitFor()
                exit to sanitizeTerminalOutput(outputFile.readTailText(64 * 1024)).trim()
            } finally { outputFile.delete() }
        }.getOrElse { -1 to (it.message ?: "Command failed") }
    }

    private fun hasLogcatAccess(): Boolean {
        val app = getApplication<Application>()
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.READ_LOGS) == PackageManager.PERMISSION_GRANTED) return true
        return runCatching {
            val process = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val finished = process.waitFor(800, TimeUnit.MILLISECONDS)
            if (!finished) process.destroyForcibly()
            finished && process.exitValue() == 0
        }.getOrDefault(false)
    }

    fun startAndroidLogcat() {
        if (androidLogcatJob?.isActive == true) return
        val info = _state.value.androidApkInfo
        val packageName = info?.packageName
        if (packageName.isNullOrBlank() || info.installed.not()) {
            _state.update { it.copy(androidLogcat = it.androidLogcat.copy(available = false, message = str(R.string.an_install_apk_before_logcat))) }
            return
        }
        if (!hasLogcatAccess()) {
            _state.update { it.copy(androidLogcat = it.androidLogcat.copy(available = false, message = LOGCAT_GRANT_COMMAND, packageName = packageName)) }
            return
        }
        val app = getApplication<Application>()
        val uid = runCatching { app.packageManager.getApplicationInfo(packageName, 0).uid }.getOrNull()
        if (uid == null) {
            _state.update { it.copy(androidLogcat = it.androidLogcat.copy(available = false, message = str(R.string.an_installed_app_not_found))) }
            return
        }
        androidLogcatJob = viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val root = ContextCompat.checkSelfPermission(app, Manifest.permission.READ_LOGS) != PackageManager.PERMISSION_GRANTED
                val since = androidLaunchAtMillis?.let {
                    SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date(it))
                } ?: "1"
                val logCommand = "/system/bin/logcat --uid=$uid -v threadtime -T '$since'"
                val process = if (root) ProcessBuilder("su", "-c", logCommand).redirectErrorStream(true).start()
                    else ProcessBuilder("/system/bin/logcat", "--uid=$uid", "-v", "threadtime", "-T", since).redirectErrorStream(true).start()
                androidLogcatProcess = process
                _state.update { it.copy(androidLogcat = it.androidLogcat.copy(available = true, running = true, paused = false, message = null, packageName = packageName)) }
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { raw ->
                        if (!_state.value.androidLogcat.paused) appendAndroidLogLine(raw)
                    }
                }
            }.onFailure { error ->
                _state.update { it.copy(androidLogcat = it.androidLogcat.copy(running = false, message = error.message ?: str(R.string.an_logcat_stopped))) }
            }
            androidLogcatProcess = null
            _state.update { it.copy(androidLogcat = it.androidLogcat.copy(running = false)) }
        }
    }

    private fun appendAndroidLogLine(raw: String) {
        val levelChar = Regex("\\s([VDIWEF])\\s").find(raw)?.groupValues?.getOrNull(1)
        val level = when (levelChar) {
            "D" -> AndroidLogLevel.DEBUG; "I" -> AndroidLogLevel.INFO; "W" -> AndroidLogLevel.WARNING
            "E" -> AndroidLogLevel.ERROR; "F" -> AndroidLogLevel.FATAL; else -> AndroidLogLevel.VERBOSE
        }
        val location = Regex("([A-Za-z0-9_]+\\.(?:kt|java)):(\\d+)").find(raw)
        _state.update { current ->
            val line = AndroidLogLine(
                id = System.nanoTime(), text = raw, level = level,
                filePath = location?.groupValues?.getOrNull(1), line = location?.groupValues?.getOrNull(2)?.toIntOrNull(),
            )
            current.copy(androidLogcat = current.androidLogcat.copy(lines = (current.androidLogcat.lines + line).takeLast(MAX_LOGCAT_LINES)))
        }
    }

    fun stopAndroidLogcat() {
        androidLogcatProcess?.destroy()
        androidLogcatJob?.cancel()
        androidLogcatJob = null
        _state.update { it.copy(androidLogcat = it.androidLogcat.copy(running = false)) }
    }

    fun toggleAndroidLogcatPause() = _state.update { it.copy(androidLogcat = it.androidLogcat.copy(paused = !it.androidLogcat.paused)) }
    fun clearAndroidLogcat() = _state.update { it.copy(androidLogcat = it.androidLogcat.copy(lines = emptyList())) }
    fun setAndroidLogcatQuery(value: String) = _state.update { it.copy(androidLogcat = it.androidLogcat.copy(query = value)) }
    fun setAndroidLogcatLevel(value: AndroidLogLevel) = _state.update { it.copy(androidLogcat = it.androidLogcat.copy(minimumLevel = value)) }

    fun openAndroidLogLine(line: AndroidLogLine) {
        val fileName = line.filePath ?: return
        openAndroidIssue(AndroidBuildIssue(title = "Logcat", detail = line.text, filePath = fileName, line = line.line))
    }


    fun toggleTheme() {
        val next = if (_state.value.themeMode == com.jarves.mh.ui.theme.AppThemeMode.DARK) {
            com.jarves.mh.ui.theme.AppThemeMode.LIGHT
        } else {
            com.jarves.mh.ui.theme.AppThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setThemeMode(mode: com.jarves.mh.ui.theme.AppThemeMode) {
        preferences.themeMode = mode.name.lowercase()
        _state.update { it.copy(themeMode = mode) }
    }

    fun setLanguage(code: String) {
        preferences.languageCode = code
        _state.update { it.copy(languageCode = code) }
    }

    fun finishInitialLanguageSetup() {
        preferences.initialLanguageSelected = true
        _state.update { it.copy(initialLanguageSelected = true) }
    }

    fun reopenInitialLanguageSetup() {
        preferences.initialLanguageSelected = false
        _state.update { it.copy(initialLanguageSelected = false) }
    }

    fun getSavedApiKey(kind: ProviderKind): String = vault.get(kind.name).orEmpty()

    fun getSavedApiKeys(kind: ProviderKind): List<ApiKeyInfo> = vault.list(kind.name)

    fun addApiKey(kind: ProviderKind, name: String, secret: String): List<ApiKeyInfo> {
        vault.add(kind.name, name, secret)
        val keys = vault.list(kind.name)
        refreshActiveApiKey(kind)
        return keys
    }

    fun activateApiKey(kind: ProviderKind, keyId: String): List<ApiKeyInfo> {
        vault.activate(kind.name, keyId)
        refreshActiveApiKey(kind)
        return vault.list(kind.name)
    }

    fun removeApiKey(kind: ProviderKind, keyId: String): List<ApiKeyInfo> {
        vault.remove(kind.name, keyId)
        refreshActiveApiKey(kind)
        return vault.list(kind.name)
    }

    private fun refreshActiveApiKey(kind: ProviderKind) {
        if (_state.value.provider.kind != kind) return
        val keys = vault.list(kind.name)
        _state.update { current ->
            current.copy(
                activeApiKeyName = keys.firstOrNull(ApiKeyInfo::isActive)?.name,
                provider = current.provider.copy(hasSecret = keys.isNotEmpty()),
            )
        }
    }

    /** Keeps both agent bridges mapped to the same workspace root; the active one is used. */
    private fun configureBridgeRoots(projectId: String, rootPath: String) {
        claudeRuntime.configureProjectRoot(projectId, rootPath)
        dshRuntime.configureProjectRoot(projectId, rootPath)
        antigravityRuntime.configureProjectRoot(projectId, rootPath)
        chatGptRuntime.configureProjectRoot(projectId, rootPath)
    }

    init {
        viewModelScope.launch { RuntimeSetupController.snapshot.collect(::onSetupSnapshot) }
        viewModelScope.launch { claudeRuntime.events.collect(::onRuntimeEvent) }
        viewModelScope.launch { bootstrap() }
    }

    private suspend fun bootstrap() {
        if (!supportsArm64Runtime(android.os.Build.SUPPORTED_ABIS, System.getProperty("os.arch"))) {
            _state.update {
                it.copy(
                    startupStage = StartupStage.SETUP_REQUIRED,
                    startupMessage = str(R.string.vm_arm64_required),
                    startupError = null,
                    startupErrorIsOffline = false,
                )
            }
            return
        }
        val setupSnapshot = RuntimeSetupController.snapshot.value
        if (setupSnapshot.status == RuntimeSetupStatus.RUNNING) {
            onSetupSnapshot(setupSnapshot)
            resumeRuntimeSetupService()
            return
        }
        val installed = withContext(Dispatchers.IO) {
            // Upgrades from the old single-bundle layout keep every already-installed tool.
            installer.migrateLegacyToolMarkers()
            installer.isInstalled().also { ready ->
                if (ready) {
                    installer.cleanupLegacyWorkspaceScaffolding()
                    runCatching { com.jarves.mh.backup.BackupManager.applyPendingHome(getApplication<Application>().filesDir) }
                }
            }
        }
        _state.update { current ->
            current.copy(
                installedDevStacks = if (installed) installer.installedStacks() else current.installedDevStacks,
                installedAgentVersions = if (installed) installer.installedAgentVersions() else emptyMap(),
            )
        }
        when {
            !installed && setupSnapshot.status == RuntimeSetupStatus.ERROR -> onSetupSnapshot(setupSnapshot)
            !installed -> _state.update { it.copy(startupStage = StartupStage.SETUP_REQUIRED, startupProgress = 0f) }
            !preferences.onboardingComplete -> {
                preferences.runtimeSetupComplete = true
                _state.update { it.copy(startupStage = StartupStage.MODEL_SETUP, startupProgress = 1f) }
            }
            else -> initializeRuntime()
        }
    }

    fun startRuntimeSetup() {
        if (state.value.startupStage == StartupStage.INSTALLING) return
        setupCompletionHandled = false
        _state.update {
            it.copy(
                startupStage = StartupStage.INSTALLING,
                startupProgress = 0.01f,
                startupMessage = str(R.string.vm_preparing_workspace),
                startupBytes = null,
                startupLogs = listOf("\$ " + str(R.string.vm_preparing_workspace)),
                startupIndeterminate = false,
                startupError = null,
                startupErrorIsOffline = false,
                showDetailedSetupProgress = true,
            )
        }
        resumeRuntimeSetupService()
    }

    fun retryStartup() {
        if (installer.isInstalled()) viewModelScope.launch { initializeRuntime() } else {
            _state.update { it.copy(startupStage = StartupStage.SETUP_REQUIRED, startupError = null) }
            startRuntimeSetup()
        }
    }

    private fun resumeRuntimeSetupService() {
        val stacks = _state.value.selectedDevStacks.joinToString(",") { it.name }
        ContextCompat.startForegroundService(
            getApplication(),
            Intent(getApplication(), RuntimeSetupService::class.java)
                .setAction(RuntimeSetupService.ACTION_START)
                .putExtra(RuntimeSetupService.EXTRA_STACKS, stacks)
                .putExtra(RuntimeSetupService.EXTRA_AGENT, _state.value.agentKind.name),
        )
    }

    private fun onSetupSnapshot(snapshot: RuntimeSetupSnapshot) {
        when (snapshot.status) {
            RuntimeSetupStatus.RUNNING -> _state.update {
                it.copy(
                    startupStage = StartupStage.INSTALLING,
                    startupProgress = snapshot.progress,
                    startupMessage = snapshot.message,
                    startupBytes = snapshot.totalBytes?.let { total -> (snapshot.downloadedBytes ?: 0L) to total },
                    startupLogs = snapshot.logs,
                    startupIndeterminate = snapshot.indeterminate,
                    startupError = null,
                    startupErrorIsOffline = false,
                )
            }
            RuntimeSetupStatus.COMPLETE -> {
                if (setupCompletionHandled) return
                setupCompletionHandled = true
                preferences.runtimeSetupComplete = true
                viewModelScope.launch {
                    val (installedStacks, installedAgents) = withContext(Dispatchers.IO) {
                        installer.installedStacks() to installer.installedAgentVersions()
                    }
                    _state.update {
                        it.copy(
                            installedDevStacks = installedStacks,
                            installedAgentVersions = installedAgents,
                        )
                    }
                    if (preferences.onboardingComplete) {
                        initializeRuntime()
                    } else {
                        _state.update {
                            it.copy(
                                startupStage = StartupStage.MODEL_SETUP,
                                startupProgress = 1f,
                                startupBytes = null,
                                startupIndeterminate = false,
                            )
                        }
                    }
                }
            }
            RuntimeSetupStatus.ERROR -> _state.update {
                it.copy(
                    startupStage = StartupStage.ERROR,
                    startupMessage = snapshot.message,
                    startupProgress = snapshot.progress,
                    startupLogs = snapshot.logs,
                    startupIndeterminate = false,
                    startupError = snapshot.errorMessage,
                    startupErrorIsOffline = snapshot.offline,
                )
            }
            RuntimeSetupStatus.CANCELLED -> _state.update {
                it.copy(
                    startupStage = StartupStage.SETUP_REQUIRED,
                    startupMessage = str(R.string.vm_setup_paused),
                    startupProgress = snapshot.progress,
                    startupLogs = snapshot.logs,
                    startupIndeterminate = false,
                )
            }
            RuntimeSetupStatus.IDLE -> Unit
        }
    }

    private suspend fun initializeRuntime() {
        val startedAt = SystemClock.elapsedRealtime()
        _state.update {
            it.copy(
                startupStage = StartupStage.INITIALIZING,
                startupProgress = 0.05f,
                startupMessage = str(R.string.vm_opening_workspace),
                startupBytes = null,
                startupLogs = listOf("\$ " + str(R.string.vm_opening_workspace)),
                startupIndeterminate = false,
                startupError = null,
                startupErrorIsOffline = false,
            )
        }
        val result = runCatching {
            withContext(Dispatchers.IO) {
                installer.initializeExisting { progress ->
                    _state.update { current ->
                        current.copy(
                            startupProgress = 0.05f + progress.fraction * 0.95f,
                            startupMessage = progress.message,
                            startupBytes = null,
                            startupLogs = mergeStartupLog(current.startupLogs, progress),
                        )
                    }
                }
            }
        }
        if (result.isSuccess) {
            // The real version probe can finish in a fraction of a second on fast phones.
            // Keep the successful loading state visible long enough to be understandable.
            val remaining = MINIMUM_INITIALIZATION_SCREEN_MS - (SystemClock.elapsedRealtime() - startedAt)
            if (remaining > 0) delay(remaining)
            _state.update {
                it.copy(
                    startupStage = StartupStage.READY,
                    startupProgress = 1f,
                    installedDevStacks = installer.installedStacks(),
                    installedAgentVersions = installer.installedAgentVersions(),
                )
            }
            autoPingApi()
            checkForAppUpdate()
            startAppUpdatePolling()
        } else {
            showStartupError(result.exceptionOrNull() ?: IllegalStateException(str(R.string.vm_initialization_failed)))
        }
    }

    private var autoInstallOnUpdateReady = false
    private var appUpdatePollJob: kotlinx.coroutines.Job? = null
    @Volatile private var isPreDownloadingUpdate = false

    private fun startAppUpdatePolling() {
        if (appUpdatePollJob?.isActive == true) return
        appUpdatePollJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                delay(150_000L) // Check every 2.5 min while app is open (well under GitHub 60/hr limit)
                checkForAppUpdate(force = false)
            }
        }
    }

    fun checkForAppUpdate(force: Boolean = false) {
        if (!force && System.currentTimeMillis() - preferences.lastAppUpdateCheckMillis < 2L * 60L * 1000L) return
        if (isPreDownloadingUpdate) {
            if (force) {
                _state.update { it.copy(toastMessage = "Update is already downloading in background…") }
            }
            return
        }
        if (force && !autoInstallOnUpdateReady) {
            _state.update { it.copy(toastMessage = "Checking for updates…") }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val updater = appUpdater()
            val checkResult = runCatching { updater.check() }
            if (checkResult.isFailure) {
                if (force) {
                    _state.update { it.copy(toastMessage = "Update check failed — please retry") }
                }
                return@launch
            }
            val update = checkResult.getOrNull()
            preferences.lastAppUpdateCheckMillis = System.currentTimeMillis()
            if (update != null) {
                // Pre-download, verify SHA-256, unzip, and verify signing cert SILENTLY in background
                // BEFORE showing the "Update Ready" notification so tapping Update installs instantly!
                val alreadyReady = updater.readyApkIfMatches(update)
                if (alreadyReady == null) {
                    isPreDownloadingUpdate = true
                    val downloaded = runCatching {
                        updater.download(update) { _, _ -> }
                    }.getOrNull()
                    isPreDownloadingUpdate = false
                    if (downloaded == null) {
                        // Fall back cleanly: surface update as available so user can retry manually if network dropped.
                        _state.update {
                            it.copy(appUpdate = update, appUpdateStatus = AppUpdateStatus.AVAILABLE, appUpdateError = null)
                        }
                        AppUpdateNotifier.showUpdateAvailable(getApplication(), update, force = force)
                        return@launch
                    }
                }
                _state.update {
                    it.copy(appUpdate = update, appUpdateStatus = AppUpdateStatus.AVAILABLE, appUpdateError = null)
                }
                AppUpdateNotifier.showUpdateAvailable(getApplication(), update, force = force)
                if (autoInstallOnUpdateReady) {
                    autoInstallOnUpdateReady = false
                    installAppUpdate()
                }
            } else {
                autoInstallOnUpdateReady = false
                if (force) {
                    _state.update {
                        it.copy(toastMessage = "Up to date (v${BuildConfig.VERSION_NAME} #${BuildConfig.VERSION_CODE})")
                    }
                }
            }
        }
    }

    fun triggerUpdateFromNotification() {
        AppUpdateNotifier.dismiss(getApplication())
        val current = _state.value.appUpdate
        if (current != null) {
            installAppUpdate()
        } else {
            autoInstallOnUpdateReady = true
            checkForAppUpdate(force = true)
        }
    }

    /** Debug builds only: persist a manifest URL override and re-check immediately. */
    fun setDebugUpdateManifestUrl(url: String) {
        if (!BuildConfig.DEBUG) return
        preferences.debugUpdateManifestUrl = url.trim()
        preferences.lastAppUpdateCheckMillis = 0L
        checkForAppUpdate(force = true)
    }

    /** Debug builds only: clear the manifest URL override and re-check the default channel. */
    fun clearDebugUpdateManifestUrl() {
        if (!BuildConfig.DEBUG) return
        preferences.debugUpdateManifestUrl = ""
        preferences.lastAppUpdateCheckMillis = 0L
        checkForAppUpdate(force = true)
    }

    /** Debug builds only: the currently-active manifest URL override (empty = default). */
    fun debugUpdateManifestUrl(): String = if (BuildConfig.DEBUG) preferences.debugUpdateManifestUrl else ""

    fun installAppUpdate() {
        val info = _state.value.appUpdate ?: return
        AppUpdateNotifier.dismiss(getApplication())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !getApplication<Application>().packageManager.canRequestPackageInstalls()) {
            _state.update { it.copy(appUpdateStatus = AppUpdateStatus.PERMISSION_REQUIRED) }
            return
        }
        if (_state.value.appUpdateStatus == AppUpdateStatus.DOWNLOADING) return
        viewModelScope.launch(Dispatchers.IO) {
            val updater = appUpdater()
            val cachedReadyApk = updater.readyApkIfMatches(info)
            if (cachedReadyApk != null) {
                // Instant 0-wait install straight from silently pre-downloaded & verified APK!
                _state.update { it.copy(appUpdateStatus = AppUpdateStatus.INSTALLING, appUpdateError = null) }
                runCatching { AndroidAppInstaller.install(getApplication(), cachedReadyApk) }.onFailure { error ->
                    _state.update { it.copy(appUpdateStatus = AppUpdateStatus.ERROR, appUpdateError = error.message ?: str(R.string.vm_installer_start_failed)) }
                }
                return@launch
            }
            _state.update {
                it.copy(appUpdateStatus = AppUpdateStatus.DOWNLOADING, appUpdateDownloadedBytes = 0L, appUpdateTotalBytes = info.sizeBytes, appUpdateError = null)
            }
            runCatching {
                updater.download(info) { downloaded, total ->
                    _state.update { current -> current.copy(appUpdateDownloadedBytes = downloaded, appUpdateTotalBytes = total) }
                }
            }.onSuccess { apk ->
                _state.update { it.copy(appUpdateStatus = AppUpdateStatus.INSTALLING) }
                runCatching { AndroidAppInstaller.install(getApplication(), apk) }.onFailure { error ->
                    _state.update { it.copy(appUpdateStatus = AppUpdateStatus.ERROR, appUpdateError = error.message ?: str(R.string.vm_installer_start_failed)) }
                }
            }.onFailure { error ->
                _state.update { it.copy(appUpdateStatus = AppUpdateStatus.ERROR, appUpdateError = error.message ?: str(R.string.vm_update_download_failed)) }
            }
        }
    }

    fun dismissAppUpdateError() {
        _state.update { it.copy(appUpdateStatus = AppUpdateStatus.AVAILABLE, appUpdateError = null) }
    }

    private fun mergeStartupLog(
        existing: List<String>,
        progress: RuntimeInstallProgress,
    ): List<String> {
        val prefix = "\$ ${progress.message}"
        val bytes = progress.totalBytes?.let { total ->
            val downloaded = progress.downloadedBytes ?: 0L
            " — %.1f / %.1f MB".format(downloaded / 1_048_576.0, total / 1_048_576.0)
        }.orEmpty()
        val nextLine = prefix + bytes
        val updated = if (existing.lastOrNull()?.startsWith(prefix) == true) {
            existing.dropLast(1) + nextLine
        } else {
            existing + nextLine
        }
        return updated.takeLast(80)
    }

    private fun showStartupError(error: Throwable) {
        val isOffline = generateSequence(error as Throwable?) { it.cause }
            .any { cause ->
                cause is UnknownHostException ||
                    cause.message.orEmpty().contains("unable to resolve host", ignoreCase = true) ||
                    cause.message.orEmpty().contains("no address associated with hostname", ignoreCase = true)
            }
        val message = if (isOffline) {
            str(R.string.vm_setup_offline)
        } else {
            error.message?.take(300) ?: str(R.string.vm_setup_generic_error)
        }
        _state.update {
            it.copy(
                startupStage = StartupStage.ERROR,
                startupError = message,
                startupErrorIsOffline = isOffline,
            )
        }
    }

    fun finishOnboarding(profile: ProviderProfile, secret: String) {
        if (_state.value.agentKind == AgentKind.CLAUDE_CODE && profile.kind == ProviderKind.CUSTOM) {
            preferences.saveClaudeCustomHeaders(vault, profile)
        }
        vault.put(profile.kind.name, secret)
        val saved = profile.copy(
            hasSecret = secret.isNotBlank() || vault.contains(profile.kind.name),
        )
        preferences.saveProvider(saved, _state.value.agentKind)
        preferences.onboardingComplete = true
        _state.update { it.copy(onboardingComplete = true, provider = saved, startupStage = StartupStage.READY) }
        refreshActiveApiKey(profile.kind)
        autoPingApi()
    }

    fun finishAntigravityOnboarding() {
        check(_state.value.antigravityAuth.status == AntigravityAuthStatus.SIGNED_IN) {
            str(R.string.vm_antigravity_sign_in_first)
        }
        preferences.onboardingComplete = true
        _state.update { it.copy(onboardingComplete = true, startupStage = StartupStage.READY) }
    }

    /** Finishes first run without a provider so it can be configured later from Settings. */
    fun skipOnboarding() {
        preferences.onboardingComplete = true
        _state.update { it.copy(onboardingComplete = true, startupStage = StartupStage.READY) }
    }

    /** Lets first-run users escape a provider/login failure without losing saved credentials. */
    fun chooseOnboardingAgent(kind: AgentKind) {
        selectAgent(kind)
        _state.update {
            it.copy(
                startupStage = if (installer.isAgentInstalled(kind)) {
                    StartupStage.MODEL_SETUP
                } else {
                    StartupStage.SETUP_REQUIRED
                },
                startupError = null,
                startupErrorIsOffline = false,
            )
        }
    }

    fun updateProvider(profile: ProviderProfile, secret: String) = finishOnboarding(profile, secret)

    fun finishBackgroundSetup() {
        preferences.backgroundSetupComplete = true
        _state.update { it.copy(backgroundSetupComplete = true) }
    }

    /** Called from the first-launch setup screen; persists the agent choice for setup and Settings. */
    fun selectAgent(kind: AgentKind) {
        if (_state.value.agentKind == kind) return
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_agent_before_switching)) }
            return
        }
        if (kind == AgentKind.ANTIGRAVITY) attemptedAntigravityUpgrade = false
        val selectingInitialAgent = !preferences.runtimeSetupComplete
        preferences.agentKind = kind.stableId
        if (selectingInitialAgent) preferences.primaryAgentKind = kind.stableId
        _state.update { current ->
            preferences.saveProvider(current.provider, current.agentKind)
            val provider = preferences.loadProvider(vault, kind)
            current.copy(
                agentKind = kind,
                primaryAgentKind = if (selectingInitialAgent) kind else current.primaryAgentKind,
                provider = provider,
                activeApiKeyName = vault.list(provider.kind.name).firstOrNull(ApiKeyInfo::isActive)?.name,
                // Ping results belong to the previous agent; never leak them across.
                apiPingStatus = ApiPingStatus.IDLE,
                apiPingMessage = null,
            )
        }
        if (kind == AgentKind.FREE_LLM) {
            refreshFreeLlmModels(autoStart = true)
        }
    }

    /** Installs the other agent on demand (Settings) with live progress, then switches to it. */
    fun installAgent(kind: AgentKind) {
        if (_state.value.agentInstalling != null || _state.value.agentUpdating != null) return
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_agent_before_switching)) }
            return
        }
        if (installer.isAgentInstalled(kind)) {
            selectAgent(kind)
            return
        }
        _state.update {
            it.copy(
                agentInstalling = kind,
                agentMessage = str(R.string.vm_preparing_named, kind.localizedTitle(getApplication())),
                agentProgress = 0f,
                agentDownloadedBytes = null,
                agentTotalBytes = null,
                agentBytesPerSecond = null,
            )
        }
        viewModelScope.launch {
            var sampleBytes = 0L
            var sampleAt = SystemClock.elapsedRealtime()
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    agentRegistry.require(kind).install(installer) { progress ->
                        val now = SystemClock.elapsedRealtime()
                        val bytes = progress.downloadedBytes
                        val elapsed = now - sampleAt
                        val speed = if (bytes != null && elapsed >= 500L) {
                            ((bytes - sampleBytes).coerceAtLeast(0L) * 1_000L / elapsed.coerceAtLeast(1L)).also {
                                sampleBytes = bytes
                                sampleAt = now
                            }
                        } else _state.value.agentBytesPerSecond
                        _state.update { current ->
                            current.copy(
                                agentMessage = progress.message,
                                agentProgress = progress.fraction.coerceIn(0f, 1f),
                                agentDownloadedBytes = bytes ?: current.agentDownloadedBytes,
                                agentTotalBytes = progress.totalBytes ?: current.agentTotalBytes,
                                agentBytesPerSecond = speed,
                            )
                        }
                    }
                }
            }
            result.onSuccess {
                if (kind == AgentKind.DEEPSEEK_HARNESS) preferences.dshVersion = installer.dshVersion
                selectAgent(kind)
            }
            _state.update { current ->
                current.copy(
                    installedAgentVersions = installer.installedAgentVersions(),
                    agentInstalling = null,
                    agentProgress = 0f,
                    agentDownloadedBytes = null,
                    agentTotalBytes = null,
                    agentBytesPerSecond = null,
                    agentMessage = result.fold(
                        onSuccess = { str(R.string.vm_agent_ready, kind.localizedTitle(getApplication())) },
                        onFailure = { _ -> result.exceptionOrNull()?.message?.take(200) ?: str(R.string.vm_install_failed_named, kind.localizedTitle(getApplication())) },
                    ),
                )
            }
        }
    }

    fun checkAgentUpdates() {
        if (_state.value.agentUpdatesChecking || _state.value.agentUpdating != null || _state.value.isRunning) return
        _state.update { it.copy(agentUpdatesChecking = true, agentUpdateMessage = str(R.string.vm_checking_agent_releases)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { installer.checkAgentUpdates() } }
            _state.update {
                it.copy(
                    agentUpdates = result.getOrDefault(emptyMap()),
                    agentUpdatesChecking = false,
                    agentUpdateMessage = result.fold(
                        onSuccess = { updates -> if (updates.isEmpty()) str(R.string.vm_agents_up_to_date) else plural(R.plurals.vm_agent_updates_available, updates.size, updates.size) },
                        onFailure = { error -> error.message?.take(200) ?: str(R.string.vm_agent_update_check_failed) },
                    ),
                )
            }
        }
    }

    fun updateAgent(kind: AgentKind) {
        val current = _state.value
        val update = current.agentUpdates[kind] ?: return
        if (current.agentUpdating != null || current.agentInstalling != null || current.isRunning) return
        if (kind == AgentKind.ANTIGRAVITY) {
            if (current.antigravityAuth.status !in ANTIGRAVITY_IDLE_AUTH_STATES ||
                (current.agentKind == kind && current.apiPingStatus == ApiPingStatus.PINGING)
            ) return
            antigravityModelRefresh?.cancel()
        }
        _state.update {
            it.copy(
                agentUpdating = kind,
                antigravityModelsLoading = if (kind == AgentKind.ANTIGRAVITY) false else it.antigravityModelsLoading,
                agentUpdateMessage = str(R.string.vm_preparing_version, kind.localizedTitle(getApplication()), update.latestVersion),
                agentUpdateProgress = 0f,
                agentUpdateIndeterminate = false,
                agentUpdateDownloadedBytes = null,
                agentUpdateTotalBytes = null,
                agentUpdateBytesPerSecond = null,
            )
        }
        viewModelScope.launch {
            var sampleBytes = 0L
            var sampleAt = SystemClock.elapsedRealtime()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    installer.updateAgent(kind, update.latestVersion) { progress ->
                        val now = SystemClock.elapsedRealtime()
                        val bytes = progress.downloadedBytes
                        val elapsed = now - sampleAt
                        val speed = if (bytes != null && elapsed >= 500L) {
                            ((bytes - sampleBytes).coerceAtLeast(0L) * 1_000L / elapsed.coerceAtLeast(1L)).also {
                                sampleBytes = bytes
                                sampleAt = now
                            }
                        } else _state.value.agentUpdateBytesPerSecond
                        _state.update {
                            it.copy(
                                agentUpdateMessage = progress.message,
                                agentUpdateProgress = progress.fraction.coerceIn(0f, 1f),
                                agentUpdateIndeterminate = progress.indeterminate,
                                agentUpdateDownloadedBytes = bytes ?: it.agentUpdateDownloadedBytes,
                                agentUpdateTotalBytes = progress.totalBytes ?: it.agentUpdateTotalBytes,
                                agentUpdateBytesPerSecond = speed,
                            )
                        }
                    }
                }
            }
            _state.update { current ->
                current.copy(
                    installedAgentVersions = installer.installedAgentVersions(),
                    agentUpdates = if (result.isSuccess) current.agentUpdates - kind else current.agentUpdates,
                    agentUpdating = null,
                    agentUpdateMessage = result.fold(
                        onSuccess = { str(R.string.vm_agent_updated_to, kind.localizedTitle(getApplication()), update.latestVersion) },
                        onFailure = { error -> error.message?.take(220) ?: str(R.string.vm_update_failed_named, kind.localizedTitle(getApplication())) },
                    ),
                    agentUpdateProgress = if (result.isSuccess) 1f else 0f,
                    agentUpdateIndeterminate = false,
                    agentUpdateDownloadedBytes = null,
                    agentUpdateTotalBytes = null,
                    agentUpdateBytesPerSecond = null,
                )
            }
            if (result.isSuccess && kind == AgentKind.ANTIGRAVITY) {
                preferences.antigravityModelsRefreshedMillis = 0L
                antigravityModelRefresh?.cancel()
                _state.update { it.copy(antigravityModelsLoading = false) }
                refreshAntigravityModels(quiet = true)
            }
        }
    }

    fun startAntigravityLogin() {
        if (_state.value.agentInstalling != null || _state.value.agentUpdating == AgentKind.ANTIGRAVITY ||
            _state.value.isRunning
        ) return
        lastOpenedAntigravityAuthUrl = null
        viewModelScope.launch { antigravityAuthController.beginLogin(addAdditionalAccount = false) }
    }

    fun startAntigravityAddAccount() {
        if (_state.value.agentInstalling != null || _state.value.agentUpdating == AgentKind.ANTIGRAVITY ||
            _state.value.isRunning
        ) return
        lastOpenedAntigravityAuthUrl = null
        val alreadySignedIn = _state.value.antigravityAuth.status == AntigravityAuthStatus.SIGNED_IN
        viewModelScope.launch { antigravityAuthController.beginLogin(addAdditionalAccount = alreadySignedIn) }
    }

    fun cancelAntigravityAddAccount() {
        lastOpenedAntigravityAuthUrl = null
        antigravityAuthController.cancel()
    }

    fun switchAntigravityAccount(accountId: String) {
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_agent_before_switching)) }
            return
        }
        val accounts = preferences.loadAntigravityAccounts()
        val target = accounts.firstOrNull { it.id == accountId } ?: return
        if (target.id == preferences.antigravityActiveAccountId &&
            _state.value.antigravityAuth.status == AntigravityAuthStatus.SIGNED_IN
        ) return
        val switched = antigravityAuthController.switchToAccount(target.id, target.email)
        if (!switched) {
            _state.update {
                it.copy(
                    toastMessage = str(R.string.account_session_expired, target.email.ifBlank { target.label.ifBlank { "Google" } }),
                )
            }
            return
        }
        val label = target.email.ifBlank { target.label.ifBlank { "Google account" } }
        _state.update {
            it.copy(
                apiPingStatus = ApiPingStatus.IDLE,
                apiPingMessage = null,
                toastMessage = str(R.string.account_switched_to, label),
            )
        }
    }

    fun removeAntigravityAccount(accountId: String) {
        if (_state.value.isRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_agent_before_switching)) }
            return
        }
        viewModelScope.launch {
            runCatching {
                antigravityAuthController.removeAccount(accountId)
                val remaining = preferences.loadAntigravityAccounts().filterNot { it.id == accountId }
                preferences.saveAntigravityAccounts(remaining)
                preferences.clearAgentConversations(AgentKind.ANTIGRAVITY, accountId)
                if (preferences.antigravityActiveAccountId == accountId) {
                    val fallback = remaining.firstOrNull { antigravityAuthController.hasOfficialCredential(it.id) }
                    if (fallback != null) {
                        antigravityAuthController.switchToAccount(fallback.id, fallback.email)
                    } else {
                        preferences.clearAntigravityModelCache()
                        preferences.antigravitySignedIn = false
                        preferences.antigravityAccountEmail = ""
                        antigravityAuthController.invalidateSession(str(R.string.rt_agy_signed_out))
                    }
                }
                _state.update {
                    it.copy(
                        antigravityAccounts = remaining,
                        apiPingStatus = ApiPingStatus.IDLE,
                        apiPingMessage = null,
                        toastMessage = str(R.string.account_removed),
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(toastMessage = error.message ?: str(R.string.vm_sign_out_failed)) }
            }
        }
    }

    fun submitAntigravityCode(code: String) {
        runCatching { antigravityAuthController.submitCode(code) }
            .onFailure { error -> _state.update { it.copy(toastMessage = error.message ?: str(R.string.vm_submit_code_failed)) } }
    }

    fun logoutAntigravity() {
        viewModelScope.launch {
            runCatching {
                val targetId = preferences.antigravityActiveAccountId
                antigravityAuthController.logout()
                val remaining = preferences.loadAntigravityAccounts().filterNot { it.id == targetId }
                preferences.saveAntigravityAccounts(remaining)
                val fallback = remaining.firstOrNull { antigravityAuthController.hasOfficialCredential(it.id) }
                if (fallback != null) {
                    antigravityAuthController.switchToAccount(fallback.id, fallback.email)
                }
                _state.update { it.copy(antigravityAccounts = remaining) }
            }.onFailure { error -> _state.update { it.copy(toastMessage = error.message ?: str(R.string.vm_sign_out_failed)) } }
        }
    }

    fun setAntigravityModel(model: String) {
        preferences.antigravityModel = model
        val modelEffort = antigravityEffortFromModel(model)
        if (modelEffort != null) preferences.antigravityEffort = modelEffort
        _state.update {
            it.copy(
                antigravityModel = model,
                antigravityEffort = modelEffort ?: it.antigravityEffort,
            )
        }
    }

    fun setAntigravityEffort(effort: String) {
        if (effort !in setOf("low", "medium", "high", "xhigh")) return
        val current = _state.value
        val matchingModel = antigravityModelWithEffort(current.antigravityModel, effort)
            ?.takeIf { candidate -> current.antigravityModels.isEmpty() || candidate in current.antigravityModels }
        if (current.antigravityModel.isNotBlank() &&
            antigravityEffortFromModel(current.antigravityModel) != null &&
            matchingModel == null
        ) {
            _state.update { it.copy(toastMessage = str(
                R.string.vm_model_no_effort,
                str(
                    when (effort) {
                        "low" -> R.string.vm_effort_low
                        "medium" -> R.string.vm_effort_medium
                        else -> R.string.vm_effort_high
                    },
                ),
            )) }
            return
        }
        preferences.antigravityEffort = effort
        matchingModel?.let { preferences.antigravityModel = it }
        _state.update {
            it.copy(
                antigravityEffort = effort,
                antigravityModel = matchingModel ?: it.antigravityModel,
            )
        }
    }

    fun setChatGptEffort(effort: String) {
        if (effort !in setOf("low", "medium", "high", "xhigh")) return
        preferences.chatGptEffort = effort
        _state.update { it.copy(chatGptEffort = effort) }
    }

    fun setChatGptModel(model: String) {
        val trimmed = model.trim().ifBlank { return }
        val profile = ProviderProfile(
            kind = ProviderKind.OPENAI,
            baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
            model = trimmed,
            hasSecret = vault.get(ProviderKind.OPENAI.name)?.isNotBlank() == true,
        )
        preferences.saveProvider(profile, AgentKind.CHATGPT)
        if (_state.value.agentKind == AgentKind.CHATGPT) {
            _state.update { it.copy(provider = profile) }
        }
    }

    fun setFreeLlmModel(model: String) {
        val trimmed = model.trim().ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_MODEL }
        val currentUrl = _state.value.provider.takeIf { it.kind == ProviderKind.FREE_LLM }?.baseUrl
            ?.ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE }
            ?: com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE
        val hasSecret = vault.get(ProviderKind.FREE_LLM.name)?.isNotBlank() == true ||
            com.jarves.mh.runtime.FreeLlmServerManager.readLocalUnifiedKey(getApplication<Application>().filesDir) != null
        val profile = ProviderProfile(
            kind = ProviderKind.FREE_LLM,
            baseUrl = com.jarves.mh.runtime.FreeLlmSetupGuide.normalizeBaseUrl(currentUrl),
            model = trimmed,
            hasSecret = hasSecret,
        )
        preferences.saveProvider(profile, AgentKind.FREE_LLM)
        _state.update {
            if (it.agentKind == AgentKind.FREE_LLM) {
                it.copy(provider = profile, freeLlmModel = trimmed)
            } else {
                it.copy(freeLlmModel = trimmed)
            }
        }
    }

    fun refreshFreeLlmModels(autoStart: Boolean = true) {
        if (_state.value.freeLlmModelsLoading) return
        _state.update { it.copy(freeLlmModelsLoading = true) }
        viewModelScope.launch {
            val baseUrl = _state.value.provider.takeIf { it.kind == ProviderKind.FREE_LLM }?.baseUrl
                ?.ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE }
                ?: com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE
            val filesDir = getApplication<Application>().filesDir
            val key = vault.get(ProviderKind.FREE_LLM.name)?.takeIf(String::isNotBlank)
                ?: com.jarves.mh.runtime.FreeLlmServerManager.readLocalUnifiedKey(filesDir).orEmpty()
            if (autoStart) {
                com.jarves.mh.runtime.FreeLlmServerManager.ensureRunning(baseUrl, key, installer, filesDir)
            }
            val refreshedKey = vault.get(ProviderKind.FREE_LLM.name)?.takeIf(String::isNotBlank)
                ?: com.jarves.mh.runtime.FreeLlmServerManager.readLocalUnifiedKey(filesDir).orEmpty()
            val groups = com.jarves.mh.runtime.FreeLlmServerManager.fetchGroupedModels(baseUrl, refreshedKey, filesDir)
            _state.update {
                it.copy(
                    freeLlmModels = groups.freeModels,
                    freeLlmOtherModels = groups.otherModels,
                    freeLlmModelsLoading = false,
                )
            }
        }
    }

    fun refreshAntigravityModels(quiet: Boolean = false) {
        val auth = _state.value.antigravityAuth
        if (auth.status != AntigravityAuthStatus.SIGNED_IN || _state.value.antigravityModelsLoading ||
            _state.value.agentUpdating == AgentKind.ANTIGRAVITY || !installer.isAgentInstalled(AgentKind.ANTIGRAVITY)
        ) return
        _state.update { it.copy(antigravityModelsLoading = true) }
        antigravityModelRefresh = viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val runtime = installer.installedRuntime()
                val workspace = File(getApplication<Application>().filesDir, "workspaces/antigravity-models").apply { mkdirs() }
                val process = installer.process(
                    runtime.proot,
                    runtime.rootfs,
                    workspace,
                    emptyMap(),
                    listOf(com.jarves.mh.runtime.RuntimeInstaller.AGY_GUEST_PATH, "models"),
                    guestWorkspacePath = "/workspace/antigravity-models",
                    emulateHardLinks = false,
                    extraBinds = com.jarves.mh.runtime.antigravityProfileBinds(
                        getApplication<Application>().filesDir,
                        preferences.antigravityActiveAccountId,
                    ),
                )
                try {
                    val finished = kotlinx.coroutines.withTimeoutOrNull(ANTIGRAVITY_MODELS_TIMEOUT_MS) {
                        while (process.isAlive) delay(50)
                        true
                    } ?: false
                    check(finished) { str(R.string.vm_antigravity_list_models_failed) }
                } finally {
                    if (process.isAlive) process.destroyForcibly()
                }
                val exitCode = process.waitFor()
                val output = (process as? NativeSpawnProcess)?.outputFile?.readTailText(MAX_PROCESS_OUTPUT_BYTES).orEmpty()
                if (com.jarves.mh.runtime.antigravitySignInCheck(output, exitCode) ==
                    com.jarves.mh.runtime.AntigravitySignInCheck.SIGNED_OUT
                ) {
                    error(str(R.string.vm_antigravity_reconnect))
                }
                check(exitCode == 0) { str(R.string.vm_antigravity_list_models_failed) }
                parseAntigravityModelList(output.lineSequence().map { sanitizeTerminalOutput(it) })
                    .also { check(it.isNotEmpty()) { str(R.string.vm_antigravity_no_models) } }
            }
            withContext(Dispatchers.Main) {
                val currentAuth = _state.value.antigravityAuth
                if (!preferences.antigravitySignedIn || currentAuth.status != AntigravityAuthStatus.SIGNED_IN ||
                    currentAuth.accountId != auth.accountId || currentAuth.accountEmail != auth.accountEmail
                ) return@withContext
                _state.update { current ->
                    result.fold(
                        onSuccess = { models ->
                            val preferred = antigravityModelWithEffort(
                                current.antigravityModel,
                                current.antigravityEffort,
                            )?.takeIf(models::contains)
                            val selected = preferred
                                ?: current.antigravityModel.takeIf(models::contains)
                                ?: models.first()
                            val selectedEffort = antigravityEffortFromModel(selected) ?: current.antigravityEffort
                            preferences.antigravityModel = selected
                            preferences.antigravityEffort = selectedEffort
                            preferences.antigravityModels = models
                            preferences.antigravityModelsRefreshedMillis = System.currentTimeMillis()
                            current.copy(
                                antigravityModelsLoading = false,
                                antigravityModels = models,
                                antigravityModel = selected,
                                antigravityEffort = selectedEffort,
                            )
                        },
                        onFailure = { error -> current.copy(
                            antigravityModelsLoading = false,
                            toastMessage = if (quiet) current.toastMessage
                            else error.message ?: str(R.string.vm_antigravity_models_load_failed),
                        ) },
                    )
                }
            }
        }
    }



    /** Refreshes the account's Antigravity models at most once a day in the background. */
    private fun refreshAntigravityModelsIfStale() {
        if (!preferences.antigravitySignedIn) return
        val age = System.currentTimeMillis() - preferences.antigravityModelsRefreshedMillis
        if (preferences.antigravityModels.isEmpty() || age > ANTIGRAVITY_MODELS_MAX_AGE_MS) {
            refreshAntigravityModels(quiet = true)
        }
    }

    /** Called from the first-launch tool picker; persists the choice for setup and Settings. */
    fun toggleDevStack(stack: DevStack) {
        if (stack == DevStack.WEB) return
        val updated = _state.value.selectedDevStacks.toMutableSet().apply {
            if (!add(stack)) remove(stack)
        }
        preferences.selectedDevStacks = updated.map { it.name }.toSet()
        _state.update { it.copy(selectedDevStacks = updated) }
    }

    /** Installs one development stack on demand (Settings) with live progress. */
    fun installDevStack(stack: DevStack, refreshAndroidHealthAfter: Boolean = false) {
        if (_state.value.devStackInstalling != null) return
        _state.update {
            it.copy(
                devStackInstalling = stack,
                devStackRemoving = false,
                devStackMessage = str(R.string.vm_preparing_named, stack.localizedLabel(getApplication())),
                devStackProgress = 0f,
                devStackBytes = null,
                devStackBytesPerSecond = null,
            )
        }
        viewModelScope.launch {
            var sampleBytes = 0L
            var sampleTime = android.os.SystemClock.elapsedRealtime()
            var latestSpeed: Long? = null
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    installer.ensureStackInstalled(stack) { progress ->
                        val transfer = progress.totalBytes?.let { total ->
                            (progress.downloadedBytes ?: 0L) to total
                        }
                        if (transfer != null) {
                            val now = android.os.SystemClock.elapsedRealtime()
                            val elapsed = now - sampleTime
                            val delta = transfer.first - sampleBytes
                            if (delta < 0L) {
                                sampleBytes = transfer.first
                                sampleTime = now
                                latestSpeed = null
                            } else if (elapsed >= 500L) {
                                latestSpeed = (delta * 1_000L / elapsed).coerceAtLeast(0L)
                                sampleBytes = transfer.first
                                sampleTime = now
                            }
                        } else {
                            sampleBytes = 0L
                            sampleTime = android.os.SystemClock.elapsedRealtime()
                            latestSpeed = null
                        }
                        _state.update { current ->
                            current.copy(
                                devStackMessage = progress.message,
                                devStackProgress = progress.fraction.coerceIn(0f, 1f),
                                devStackBytes = transfer,
                                devStackBytesPerSecond = latestSpeed,
                            )
                        }
                    }
                }
            }
            _state.update { current ->
                current.copy(
                    devStackInstalling = null,
                    devStackRemoving = false,
                    installedDevStacks = if (result.isSuccess) current.installedDevStacks + stack else current.installedDevStacks,
                    devStackProgress = 0f,
                    devStackBytes = null,
                    devStackBytesPerSecond = null,
                    devStackMessage = result.fold(
                        onSuccess = { str(R.string.vm_stack_tools_ready, stack.localizedLabel(getApplication())) },
                        onFailure = { _ -> result.exceptionOrNull()?.message?.take(200) ?: str(R.string.vm_install_failed_named, stack.localizedLabel(getApplication())) },
                    ),
                    androidHealthRunning = if (refreshAndroidHealthAfter) false else current.androidHealthRunning,
                )
            }
            if (refreshAndroidHealthAfter) refreshAndroidHealth()
        }
    }

    /** Removes an optional toolchain after the Settings confirmation dialog. */
    fun removeDevStack(stack: DevStack) {
        if (_state.value.devStackInstalling != null || stack == DevStack.WEB) return
        if (_state.value.isRunning || _state.value.projectTerminalRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_before_removing_tools)) }
            return
        }
        _state.update {
            it.copy(
                devStackInstalling = stack,
                devStackRemoving = true,
                devStackMessage = str(R.string.vm_removing_named, stack.localizedLabel(getApplication())),
                devStackProgress = 0.1f,
                devStackBytes = null,
                devStackBytesPerSecond = null,
            )
        }
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    installer.removeStack(stack) { progress ->
                        _state.update { current ->
                            current.copy(
                                devStackMessage = progress.message,
                                devStackProgress = progress.fraction.coerceIn(0f, 1f),
                            )
                        }
                    }
                }
            }
            if (result.isSuccess) {
                val selected = _state.value.selectedDevStacks - stack
                preferences.selectedDevStacks = selected.map { it.name }.toSet()
            }
            _state.update { current ->
                current.copy(
                    selectedDevStacks = if (result.isSuccess) current.selectedDevStacks - stack else current.selectedDevStacks,
                    installedDevStacks = if (result.isSuccess) current.installedDevStacks - stack else current.installedDevStacks,
                    devStackInstalling = null,
                    devStackRemoving = false,
                    devStackProgress = 0f,
                    devStackMessage = result.fold(
                        onSuccess = { str(R.string.vm_removed_named, stack.localizedLabel(getApplication())) },
                        onFailure = { result.exceptionOrNull()?.message?.take(200) ?: str(R.string.vm_remove_failed_named, stack.localizedLabel(getApplication())) },
                    ),
                    toastMessage = result.fold(
                        onSuccess = { str(R.string.vm_removed_named, stack.localizedLabel(getApplication())) },
                        onFailure = { str(R.string.vm_remove_failed_named, stack.localizedLabel(getApplication())) },
                    ),
                )
            }
        }
    }

    suspend fun discoverModels(profile: ProviderProfile, secret: String): ModelDiscoveryResult {
        val key = secret.ifBlank { vault.get(profile.kind.name).orEmpty() }
        val headers = com.jarves.mh.model.parseCustomProviderHeaders(profile.customHeaders)
            ?: return ModelDiscoveryResult.Failure(str(R.string.provider_custom_headers_invalid))
        return providerApi.discoverModels(
            profile.resolvedBaseUrl, key, providerProtocolForAgent(profile, _state.value.agentKind), headers,
        )
    }

    suspend fun validateProvider(
        profile: ProviderProfile,
        secret: String,
        models: List<com.jarves.mh.network.DiscoveredModel>,
    ): ConnectionValidation {
        val key = secret.ifBlank { vault.get(profile.kind.name).orEmpty() }
        val headers = com.jarves.mh.model.parseCustomProviderHeaders(profile.customHeaders)
            ?: return ConnectionValidation.Failure(str(R.string.provider_custom_headers_invalid))
        return providerApi.validate(
            profile.resolvedBaseUrl,
            profile.model,
            key,
            providerProtocolForAgent(profile, _state.value.agentKind),
            models,
            profile.openRouterProviderOrder,
            profile.openRouterAllowFallbacks,
            headers,
        )
    }

    /**
     * Background check at startup/after setup. Skips Claude subscriptions: their test boots Claude
     * Code (about a minute of heavy work on older phones), so it only runs when the user taps Test.
     */
    private fun autoPingApi() {
        val profile = _state.value.provider
        if (_state.value.agentKind == AgentKind.CLAUDE_CODE && profile.kind == ProviderKind.CLAUDE) return
        if (_state.value.agentKind == AgentKind.ANTIGRAVITY && installer.requiredAntigravityUpdate() != null) return
        pingApi()
    }

    fun pingApi() {
        if (_state.value.agentKind == AgentKind.ANTIGRAVITY) {
            testAntigravityConnection()
            return
        }
        val profile = _state.value.provider
        if (_state.value.agentKind == AgentKind.CLAUDE_CODE && profile.kind == ProviderKind.CLAUDE) {
            testClaudeSubscription(profile)
            return
        }
        if (profile.resolvedBaseUrl.isBlank() || profile.model.isBlank()) return
        if (_state.value.apiPingStatus == ApiPingStatus.PINGING) return
        _state.update { it.copy(apiPingStatus = ApiPingStatus.PINGING, apiPingMessage = str(R.string.vm_ping_sending)) }
        viewModelScope.launch {
            val filesDir = getApplication<Application>().filesDir
            val key = vault.get(profile.kind.name)?.takeIf(String::isNotBlank)
                ?: if (profile.kind == ProviderKind.FREE_LLM) {
                    com.jarves.mh.runtime.FreeLlmServerManager.readLocalUnifiedKey(filesDir).orEmpty()
                } else {
                    ""
                }
            if (profile.kind == ProviderKind.FREE_LLM) {
                val health = com.jarves.mh.runtime.FreeLlmServerManager.ensureRunning(
                    baseUrl = profile.resolvedBaseUrl,
                    apiKey = key,
                    installer = installer,
                    filesDir = filesDir,
                )
                if (!health.online) {
                    _state.update {
                        it.copy(apiPingStatus = ApiPingStatus.FAILED, apiPingMessage = health.message)
                    }
                    return@launch
                }
            }
            val result = providerApi.validate(
                profile.resolvedBaseUrl,
                profile.model,
                key,
                providerProtocolForAgent(profile, _state.value.agentKind),
                emptyList(),
                profile.openRouterProviderOrder,
                profile.openRouterAllowFallbacks,
                com.jarves.mh.model.parseCustomProviderHeaders(profile.customHeaders).orEmpty(),
            )
            when (result) {
                is ConnectionValidation.Success -> _state.update {
                    it.copy(apiPingStatus = ApiPingStatus.OK, apiPingMessage = str(R.string.vm_ping_success))
                }
                is ConnectionValidation.Failure -> _state.update {
                    it.copy(apiPingStatus = ApiPingStatus.FAILED, apiPingMessage = result.message)
                }
            }
        }
    }

    /** Claude subscriptions have no HTTP endpoint to ping, so ask Claude Code itself for a one-word reply. */
    private fun testClaudeSubscription(profile: ProviderProfile) {
        if (_state.value.apiPingStatus == ApiPingStatus.PINGING) return
        _state.update { it.copy(apiPingStatus = ApiPingStatus.PINGING, apiPingMessage = str(R.string.vm_claude_hello)) }
        viewModelScope.launch {
            runCatching { claudeRuntime.hello(profile) }
                .onSuccess {
                    _state.update { it.copy(apiPingStatus = ApiPingStatus.OK, apiPingMessage = str(R.string.vm_claude_working)) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            apiPingStatus = ApiPingStatus.FAILED,
                            apiPingMessage = error.message?.replace(Regex("\\s+"), " ")?.trim()?.take(240)
                                ?: str(R.string.vm_unknown_error),
                        )
                    }
                }
        }
    }

    /** Sends a tiny hello to the agy CLI to prove it actually answers. Silent timeout inside. */
    fun testAntigravityConnection() {
        if (_state.value.agentKind != AgentKind.ANTIGRAVITY || _state.value.agentUpdating == AgentKind.ANTIGRAVITY) return
        if (_state.value.apiPingStatus == ApiPingStatus.PINGING) return
        if (_state.value.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN) {
            _state.update {
                it.copy(
                    apiPingStatus = ApiPingStatus.FAILED,
                    apiPingMessage = str(R.string.vm_antigravity_needs_signin),
                )
            }
            return
        }
        _state.update { it.copy(apiPingStatus = ApiPingStatus.PINGING, apiPingMessage = str(R.string.vm_antigravity_hello)) }
        viewModelScope.launch {
            val result = runCatching { antigravityRuntime.hello() }
            result.onSuccess {
                _state.update {
                    it.copy(
                        apiPingStatus = ApiPingStatus.OK,
                        apiPingMessage = str(R.string.vm_antigravity_working),
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(apiPingStatus = ApiPingStatus.FAILED, apiPingMessage = helloFailureMessage(error.message.orEmpty()))
                }
            }
        }
    }

    private fun helloFailureMessage(raw: String): String {
        val value = raw.replace(Regex("\\s+"), " ").trim()
        return when {
            value.contains("not installed", true) -> str(R.string.vm_antigravity_cli_missing)
            value.contains("sign-in", true) || value.contains("not signed in", true) ||
                value.contains("authentication", true) -> str(R.string.vm_antigravity_reconnect)
            value.contains("did not answer", true) -> str(R.string.vm_antigravity_no_answer)
            value.isBlank() -> str(R.string.vm_antigravity_no_answer)
            else -> value.take(200)
        }
    }

    private fun isRunningInOtherChat(state: AppUiState): Boolean {
        val activeKey = currentChatKey(state) ?: return keyToSession.isNotEmpty()
        return keyToSession.keys.any { it != activeKey }
    }

    private fun isRunningInActiveProject(state: AppUiState): Boolean {
        val projectId = state.activeProject?.id ?: return false
        return keyToSession.keys.any { it.startsWith("$projectId::") } ||
            (state.isRunning && (state.runningProjectId == null || state.runningProjectId == projectId))
    }

    fun openBackgroundChat() {
        val current = _state.value
        val activeKey = currentChatKey(current)
        val otherKey = keyToSession.keys.firstOrNull { it != activeKey }
            ?: run {
                val runningProjectId = current.runningProjectId
                val runningChatId = current.runningChatId
                if (runningProjectId != null && runningChatId != null && chatKey(runningProjectId, runningChatId) != activeKey) {
                    chatKey(runningProjectId, runningChatId)
                } else null
            } ?: return
        val targetProjectId = otherKey.substringBefore("::")
        val targetChatId = otherKey.substringAfter("::")
        if (targetProjectId != current.activeProject?.id) {
            val targetProject = current.projects.firstOrNull { it.id == targetProjectId } ?: return
            openProject(targetProject, preferredChatId = targetChatId)
        } else if (targetChatId != current.activeChatId) {
            switchChat(targetChatId)
        }
    }

    fun openProject(project: Project, preferredChatId: String? = null) {
        workspaceGitRefresh++
        _state.update { it.copy(workspaceGitStatus = emptyMap(), workspaceGitDiff = null) }
        val current = _state.value
        if (current.activeProject?.id == project.id) {
            _state.update {
                it.copy(
                    workspaceVisible = true,
                    readOnlyProject = null,
                    readOnlyProjectChats = emptyList(),
                    readOnlyChatId = null,
                    readOnlyMessages = emptyList(),
                )
            }
            if (preferredChatId != null && preferredChatId != current.activeChatId) {
                switchChat(preferredChatId)
            }
            return
        }
        if (current.projectTerminalRunning || current.androidBuildRunning) {
            val chats = preferences.loadProjectChats(project.id).ifEmpty {
                listOf(ProjectChat(title = str(R.string.vm_main_chat)))
            }
            val chat = chats.first()
            _state.update {
                it.copy(
                    readOnlyProject = project,
                    readOnlyProjectChats = chats,
                    readOnlyChatId = chat.id,
                    readOnlyMessages = preferences.loadMessages(project.id, chat.id),
                )
            }
            return
        }
        snapshotRunningChat(current)?.let { snapshot ->
            val oldKey = chatKey(snapshot.projectId, snapshot.chatId)
            runningSessions[oldKey] = snapshot
            persistBackgroundSnapshot(snapshot)
        } ?: persistMessages()

        configureBridgeRoots(project.id, project.rootPath)
        val terminal = loadProjectTerminal(project)
        val suggestedRoot = if (project.rootPath.isBlank()) detectNestedProjectRoot(project) else null
        val chats = preferences.loadProjectChats(project.id).ifEmpty {
            listOf(ProjectChat(title = str(R.string.vm_main_chat))).also { preferences.saveProjectChats(project.id, it) }
        }
        val runningKeyForProject = keyToSession.keys.firstOrNull { it.startsWith("${project.id}::") }
        val runningChatIdForProject = runningKeyForProject?.substringAfter("::")
        val activeChat = when {
            preferredChatId != null -> chats.firstOrNull { it.id == preferredChatId } ?: chats.first()
            runningChatIdForProject != null -> chats.firstOrNull { it.id == runningChatIdForProject } ?: chats.first()
            else -> chats.first()
        }
        val targetKey = chatKey(project.id, activeChat.id)
        val resumingSessionId = keyToSession[targetKey]
        val resumingRun = if (resumingSessionId != null) runningSessions.remove(targetKey) else null
        val saved = if (resumingRun != null) emptyList() else preferences.loadMessages(project.id, activeChat.id)
        val msgs = resumingRun?.messages ?: saved.ifEmpty {
            listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change."))
        }
        val androidBuild = loadAndroidBuildRecord(project.id)
        val keysNow = keyToSession.keys.toSet()
        val projectIdsNow = keysNow.mapTo(mutableSetOf()) { it.substringBefore("::") }
        _state.update {
            it.copy(
                activeProject = project,
                workspaceVisible = true,
                readOnlyProject = null,
                readOnlyProjectChats = emptyList(),
                readOnlyChatId = null,
                readOnlyMessages = emptyList(),
                projectChats = chats,
                savedFolders = preferences.loadSavedFolders(project.id),
                pinnedChatFolders = preferences.loadPinnedChatFolders(project.id),
                activeChatId = activeChat.id,
                messages = msgs,
                isRunning = resumingSessionId != null,
                runningProjectId = if (resumingSessionId != null) project.id else null,
                runningChatId = if (resumingSessionId != null) activeChat.id else null,
                runningProjectIds = projectIdsNow,
                runningChatKeys = keysNow,
                liveProcess = resumingRun?.liveProcess ?: emptyList(),
                liveThinking = resumingRun?.liveThinking ?: false,
                activeThinkingBlockId = resumingRun?.activeThinkingBlockId,
                lastFinishedThinkingBlockId = resumingRun?.lastFinishedThinkingBlockId,
                taskStartedAtMillis = resumingRun?.taskStartedAtMillis,
                taskFinishedAtMillis = resumingRun?.taskFinishedAtMillis,
                workSegmentStartedAtMillis = resumingRun?.workSegmentStartedAtMillis,
                currentTaskRequest = resumingRun?.currentTaskRequest,
                pendingApproval = resumingRun?.pendingApproval,
                activity = resumingRun?.activity ?: it.activity,
                activeSessionId = resumingSessionId,
                changes = emptyList(),
                workspaceFiles = emptyList(),
                androidProjectDetected = false,
                filesLoading = true,
                projectTerminalLines = terminal.lines,
                projectTerminalLiveOutput = "",
                projectTerminalRunning = false,
                projectTerminalCwd = terminal.cwd,
                projectTerminalCommand = null,
                projectTerminalDraft = null,
                pendingTerminalCommand = null,
                suggestedProjectRoot = suggestedRoot,
                previewReady = false,
                previewUrl = null,
                pendingAttachments = preferences.loadPendingAttachments(project.id, activeChat.id).filter { att ->
                    runCatching { File(projectWorkspaceRoot(project), att.relativePath).isFile }.getOrDefault(false)
                },
                androidBuildRunning = false,
                androidBuildPhase = androidBuild.phase,
                androidBuildAction = androidBuild.action,
                androidBuildStage = androidBuild.stage,
                androidBuildIssues = androidBuild.issues,
                androidBuildMessage = androidBuild.message,
                androidBuildLog = androidBuild.log,
                androidBuildStartedAtMillis = androidBuild.startedAtMillis,
                androidBuildFinishedAtMillis = androidBuild.finishedAtMillis,
                androidBuildApkPath = androidBuild.apkPath,
                androidBuildApkSizeBytes = androidBuild.apkSizeBytes,
                androidBuildRecentDurationsMillis = androidBuild.recentDurationsMillis,
            )
        }
        refreshProjectFiles()
        refreshSavedMessagesInProject()
        syncProjectChatTitles()
        flushStagedSharedFiles(project, activeChat.id)
        viewModelScope.launch {
            val pending = activeRuntime().loadPendingChanges(project.id)
            if (_state.value.activeProject?.id == project.id) _state.update { it.copy(changes = pending) }
        }
    }

    fun closeProject() {
        workspaceGitRefresh++
        _state.update { it.copy(workspaceGitStatus = emptyMap(), workspaceGitDiff = null) }
        val current = _state.value
        val active = current.activeProject
        persistMessages()
        if (current.isRunning || keyToSession.isNotEmpty() || current.projectTerminalRunning || current.androidBuildRunning) {
            _state.update {
                it.copy(
                    workspaceVisible = false,
                    toastMessage = when {
                        it.isRunning || keyToSession.isNotEmpty() -> str(R.string.vm_task_continues_background)
                        it.androidBuildRunning -> str(R.string.an_build_continues_background)
                        projectTerminalStopRequested -> null
                        else -> str(R.string.vm_terminal_continues_background)
                    },
                )
            }
            return
        }

        if (active != null) {
            val chats = preferences.loadProjectChats(active.id)
            val userMessages = chats.sumOf { preferences.loadMessages(active.id, it.id).count { m -> m.fromUser } }
            val workspaceDir = File(getApplication<Application>().filesDir, "workspaces/${active.id}")
            val userFiles = if (workspaceDir.isDirectory) {
                workspaceDir.walkTopDown().filter { file ->
                    file.isFile && !file.name.startsWith(".claude") && file.name != ".pocket-dev-stacks.json"
                }.count()
            } else 0

            if (userMessages == 0 && userFiles == 0 && !_state.value.isRunning && !_state.value.projectTerminalRunning) {
                // Unused empty project; delete immediately so it does not clutter the project list.
                _state.update { current -> current.copy(projects = current.projects.filterNot { it.id == active.id }) }
                preferences.saveProjects(_state.value.projects)
                viewModelScope.launch(Dispatchers.IO) {
                    workspaceDir.deleteRecursively()
                    terminalHistoryFile(active.id).delete()
                    preferences.deleteProjectChats(active.id)
                }
            }
        }

        _state.update {
            it.copy(
                activeProject = null,
                workspaceVisible = false,
                projectChats = emptyList(),
                activeChatId = null,
                changes = emptyList(),
                workspaceFiles = emptyList(),
                androidProjectDetected = false,
                filesLoading = false,
                isRunning = false,
                activeSessionId = null,
                pendingApproval = null,
                projectTerminalLines = emptyList(),
                projectTerminalLiveOutput = "",
                projectTerminalRunning = false,
                projectTerminalCwd = "/workspace",
                projectTerminalCommand = null,
                projectTerminalDraft = null,
                pendingTerminalCommand = null,
                suggestedProjectRoot = null,
                previewReady = false,
                previewUrl = null,
                pendingAttachments = emptyList(),
            )
        }
    }

    fun closeReadOnlyProject() {
        _state.update {
            it.copy(
                readOnlyProject = null,
                readOnlyProjectChats = emptyList(),
                readOnlyChatId = null,
                readOnlyMessages = emptyList(),
            )
        }
    }

    fun switchReadOnlyChat(chatId: String) {
        val project = _state.value.readOnlyProject ?: return
        if (_state.value.readOnlyProjectChats.none { it.id == chatId }) return
        _state.update {
            it.copy(
                readOnlyChatId = chatId,
                readOnlyMessages = preferences.loadMessages(project.id, chatId),
            )
        }
    }

    fun activateReadOnlyProject() {
        if (_state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        val project = _state.value.readOnlyProject ?: return
        closeReadOnlyProject()
        openProject(project)
    }

    fun consumeToast() = _state.update { it.copy(toastMessage = null) }

    fun createProject(name: String) {
        if (name.isBlank()) return
        val current = _state.value
        if (current.projectTerminalRunning || current.androidBuildRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_before_new_project)) }
            return
        }
        snapshotRunningChat(current)?.let { snapshot ->
            runningSessions[chatKey(snapshot.projectId, snapshot.chatId)] = snapshot
            persistBackgroundSnapshot(snapshot)
        } ?: persistMessages()
        val baseSlug = projectSlug(name)
        val usedSlugs = _state.value.projects.mapTo(mutableSetOf()) { it.slug }
        val slug = generateSequence(1) { it + 1 }
            .map { number -> if (number == 1) baseSlug else "$baseSlug-$number" }
            .first { it !in usedSlugs }
        val project = Project(
            name = name.trim(),
            description = str(R.string.vm_starter_web_project),
            language = "TypeScript",
            slug = slug,
        )
        configureBridgeRoots(project.id, project.rootPath)
        val guestRoot = projectGuestRoot(project)
        _state.update {
            it.copy(
                projects = listOf(project) + it.projects,
                activeProject = project,
                workspaceVisible = true,
                messages = listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")),
                liveProcess = emptyList(),
                liveThinking = false,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                changes = emptyList(),
                workspaceFiles = emptyList(),
                androidProjectDetected = false,
                filesLoading = true,
                projectTerminalLines = emptyList(),
                projectTerminalLiveOutput = "",
                projectTerminalRunning = false,
                projectTerminalCwd = guestRoot,
                projectTerminalCommand = null,
                projectTerminalDraft = null,
                pendingTerminalCommand = null,
                suggestedProjectRoot = null,
                previewReady = false,
                previewUrl = null,
            )
        }
        preferences.saveProjects(_state.value.projects)
        File(getApplication<Application>().filesDir, "workspaces/${project.id}").mkdirs()
        val firstChat = ProjectChat(title = str(R.string.vm_new_chat))
        preferences.saveProjectChats(project.id, listOf(firstChat))
        _state.update { it.copy(projectChats = listOf(firstChat), activeChatId = firstChat.id) }
        refreshProjectFiles()
    }

    fun createAndroidProject(name: String, template: AndroidTemplate) {
        if (name.isBlank()) return
        if (_state.value.isRunning || _state.value.projectTerminalRunning || _state.value.androidBuildRunning) {
            _state.update { it.copy(toastMessage = str(R.string.an_stop_before_new_project)) }
            return
        }
        val cleanName = name.replace(Regex("\\s+"), " ").trim().take(60)
        val baseSlug = projectSlug(cleanName)
        val usedSlugs = _state.value.projects.mapTo(mutableSetOf()) { it.slug }
        val slug = generateSequence(1) { it + 1 }
            .map { number -> if (number == 1) baseSlug else "$baseSlug-$number" }
            .first { it !in usedSlugs }
        val project = Project(
            name = cleanName,
            description = if (template == AndroidTemplate.COMPOSE) "Android · Jetpack Compose" else "Android · Kotlin + XML",
            language = "Kotlin",
            slug = slug,
            type = ProjectType.ANDROID,
            androidTemplate = template,
        )
        val workspace = File(getApplication<Application>().filesDir, "workspaces/${project.id}")
        runCatching { AndroidProjectTemplateGenerator.generate(workspace, cleanName, template) }
            .onFailure { error ->
                _state.update { it.copy(toastMessage = str(R.string.an_could_not_create_android_project)) }
                return
            }
        val firstChat = ProjectChat(title = str(R.string.vm_new_chat))
        preferences.saveProjectChats(project.id, listOf(firstChat))
        _state.update { it.copy(projects = listOf(project) + it.projects) }
        preferences.saveProjects(_state.value.projects)
        openProject(project)
        if (!installer.isStackInstalled(DevStack.ANDROID)) {
            _state.update { it.copy(toastMessage = str(R.string.an_android_project_created_install_tools)) }
        }
    }

    fun createQuickProject() {
        if (_state.value.isRunning || _state.value.projectTerminalRunning || _state.value.androidBuildRunning) {
            _state.update { it.copy(toastMessage = str(R.string.vm_stop_before_new_project)) }
            return
        }
        val identity = generateQuickChatIdentity(_state.value.projects.mapTo(mutableSetOf()) { it.slug })
        val project = Project(
            name = identity.displayName,
            description = "Quick project workspace",
            language = str(R.string.vm_language_general),
            slug = identity.slug,
            kind = ProjectKind.QUICK_PROJECT,
        )
        val firstChat = ProjectChat(title = str(R.string.vm_new_chat))
        File(getApplication<Application>().filesDir, "workspaces/${project.id}").mkdirs()
        preferences.saveProjectChats(project.id, listOf(firstChat))
        _state.update { it.copy(projects = listOf(project) + it.projects) }
        preferences.saveProjects(_state.value.projects)
        openProject(project)
    }

    fun importZipProject(uri: Uri) {
        if (_state.value.projectImporting || _state.value.isRunning || _state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        _state.update { it.copy(projectImporting = true, projectImportMessage = str(R.string.vm_reading_archive)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { extractImportedProject(uri) } }
            result.onSuccess { imported ->
                val project = imported.project
                val firstChat = ProjectChat(title = str(R.string.vm_new_chat))
                preferences.saveProjectChats(project.id, listOf(firstChat))
                _state.update { current ->
                    current.copy(
                        projects = listOf(project) + current.projects,
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = str(R.string.vm_project_imported, project.name),
                    )
                }
                preferences.saveProjects(_state.value.projects)
                openProject(project)
                _state.update { it.copy(pendingAttachments = listOf(imported.sourceAttachment)) }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        projectImporting = false,
                        projectImportMessage = null,
                        toastMessage = str(R.string.vm_import_failed, error.message?.take(180) ?: str(R.string.vm_invalid_zip)),
                    )
                }
            }
        }
    }

    private fun extractImportedProject(uri: Uri): ImportedZipProject {
        val app = getApplication<Application>()
        val resolver = app.contentResolver
        var archiveName = "Imported project.zip"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { index ->
                    archiveName = cursor.getString(index) ?: archiveName
                }
            }
        }
        val identity = generateQuickChatIdentity(_state.value.projects.mapTo(mutableSetOf()) { it.slug })
        val projectId = UUID.randomUUID().toString()
        val destination = File(app.filesDir, "workspaces/$projectId")
        destination.mkdirs()
        val destinationPath = destination.canonicalFile.toPath()
        val availableLimit = (destination.usableSpace * 8L / 10L).coerceAtMost(MAX_IMPORTED_PROJECT_BYTES)
        var extractedBytes = 0L
        var entries = 0
        try {
            val source = resolver.openInputStream(uri) ?: error(str(R.string.vm_zip_open_failed))
            source.buffered().use { input ->
                ZipInputStream(input).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entries++
                        require(entries <= MAX_IMPORTED_ZIP_ENTRIES) { str(R.string.vm_zip_too_many_files) }
                        val entryName = entry.name.replace('\\', '/').trimStart('/')
                        require(entryName.isNotBlank() && '\u0000' !in entryName) { str(R.string.vm_zip_invalid_path) }
                        if (entryName.startsWith("__MACOSX/") || entryName.endsWith("/.DS_Store") || entryName == ".DS_Store") {
                            zip.closeEntry()
                            continue
                        }
                        val target = File(destination, entryName).canonicalFile
                        require(target.toPath().startsWith(destinationPath)) { str(R.string.vm_zip_unsafe_path) }
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            target.parentFile?.mkdirs()
                            target.outputStream().buffered().use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    extractedBytes += count
                                    require(extractedBytes <= availableLimit) { str(R.string.vm_zip_too_large) }
                                    output.write(buffer, 0, count)
                                }
                            }
                            if (entry.time > 0) target.setLastModified(entry.time)
                        }
                        zip.closeEntry()
                    }
                }
            }
            require(entries > 0 && destination.walkTopDown().any { it.isFile }) { str(R.string.vm_zip_no_files) }
            val preliminary = Project(
                id = projectId,
                name = identity.displayName,
                description = "Imported project workspace",
                language = str(R.string.vm_language_general),
                slug = identity.slug,
                kind = ProjectKind.QUICK_PROJECT,
            )
            val nestedRoot = detectNestedProjectRoot(preliminary)
            val projectRoot = nestedRoot?.let { File(destination, it) } ?: destination
            val metadata = detectImportedProjectMetadata(projectRoot)
            val safeArchiveName = sanitizeAttachmentName(archiveName).let { name ->
                if (name.endsWith(".zip", ignoreCase = true)) name else "$name.zip"
            }
            val archiveFolder = File(projectRoot, ".pocketdev/imports").apply { mkdirs() }
            val archivedSource = File(archiveFolder, safeArchiveName)
            var sourceBytes = 0L
            resolver.openInputStream(uri)?.buffered()?.use { input ->
                archivedSource.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        sourceBytes += count
                        require(extractedBytes + sourceBytes <= availableLimit) { str(R.string.vm_import_too_large) }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: error(str(R.string.vm_zip_preserve_failed))
            val project = preliminary.copy(
                description = metadata.first,
                language = metadata.second,
                rootPath = nestedRoot.orEmpty(),
            )
            return ImportedZipProject(
                project = project,
                sourceAttachment = ChatAttachment(
                    displayName = archiveName.take(120),
                    relativePath = archivedSource.relativeTo(projectRoot).invariantSeparatorsPath,
                    mimeType = "application/zip",
                    sizeBytes = sourceBytes,
                ),
            )
        } catch (error: Throwable) {
            destination.deleteRecursively()
            throw error
        }
    }

    private fun detectImportedProjectMetadata(root: File): Pair<String, String> {
        val names = root.walkTopDown().maxDepth(3).filter(File::isFile).map { it.name.lowercase() }.toSet()
        return when {
            names.any { it == "settings.gradle.kts" || it == "build.gradle.kts" } -> "Imported Gradle project" to "Kotlin"
            names.any { it == "settings.gradle" || it == "build.gradle" } -> "Imported Gradle project" to "Java"
            "package.json" in names && names.any { it == "tsconfig.json" || it.endsWith(".ts") || it.endsWith(".tsx") } -> "Imported web project" to "TypeScript"
            "package.json" in names -> "Imported web project" to "JavaScript"
            names.any { it == "pyproject.toml" || it == "requirements.txt" || it.endsWith(".py") } -> "Imported Python project" to "Python"
            names.any { it == "cargo.toml" || it.endsWith(".rs") } -> "Imported Rust project" to "Rust"
            names.any { it == "go.mod" || it.endsWith(".go") } -> "Imported Go project" to "Go"
            else -> "Imported ZIP project" to str(R.string.vm_language_general)
        }
    }

    fun clonePublicGitRepository(url: String, customName: String? = null) {
        cloneGitRepository(url = url, repositoryName = null, branch = null, useGitHubCli = false, customProjectName = customName)
    }

    fun cloneGitHubRepository(repository: GitHubRepository) {
        if (_state.value.githubAuthStatus != GitHubAuthStatus.CONNECTED) {
            _state.update { it.copy(githubAuthStatus = GitHubAuthStatus.DISCONNECTED, githubMessage = str(R.string.vm_github_connect_again)) }
            return
        }
        cloneGitRepository(repository.cloneUrl, repository.fullName, repository.defaultBranch, useGitHubCli = true, customProjectName = null)
    }

    private fun cloneGitRepository(url: String, repositoryName: String?, branch: String?, useGitHubCli: Boolean, customProjectName: String? = null) {
        if (_state.value.gitCloneRunning || _state.value.projectImporting || _state.value.isRunning || _state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        val normalized = runCatching { validateGitUrl(url) }.getOrElse { error ->
            _state.update { it.copy(toastMessage = error.message ?: str(R.string.vm_invalid_git_url)) }
            return
        }
        _state.update { it.copy(gitCloneRunning = true, gitCloneMessage = str(R.string.vm_connecting_git)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val repoShortName = repositoryName?.substringAfterLast('/')
                        ?.trim()
                        ?.takeIf(String::isNotBlank)
                        ?: normalized.trimEnd('/').substringAfterLast('/').removeSuffix(".git").trim()
                    val resolvedProjectName = customProjectName?.trim()?.takeIf(String::isNotBlank)
                        ?: repoShortName.ifBlank { "git-project" }
                    val existingSlugs = _state.value.projects.mapTo(mutableSetOf()) { it.slug }
                    val baseSlug = projectSlug(resolvedProjectName).ifBlank { "git-project" }
                    var uniqueSlug = baseSlug
                    var suffix = 2
                    while (uniqueSlug in existingSlugs) {
                        uniqueSlug = "$baseSlug-$suffix"
                        suffix++
                    }
                    val projectId = UUID.randomUUID().toString()
                    val workspace = File(getApplication<Application>().filesDir, "workspaces/$projectId").apply { mkdirs() }
                    val output = File(getApplication<Application>().cacheDir, "git-clone-${System.nanoTime()}.log")
                    try {
                        val environment = mutableMapOf(
                            "GIT_TERMINAL_PROMPT" to "0",
                            "GIT_LFS_SKIP_SMUDGE" to "1",
                            "GH_PROMPT_DISABLED" to "1",
                            "GH_NO_UPDATE_NOTIFIER" to "1",
                        )
                        val installed = installer.installedRuntime()
                        val command = if (useGitHubCli && repositoryName != null) {
                            buildList {
                                addAll(listOf(RuntimeInstaller.GITHUB_CLI_GUEST_PATH, "repo", "clone", repositoryName, ".", "--", "--progress", "--single-branch"))
                                branch?.takeIf(String::isNotBlank)?.let { addAll(listOf("--branch", it)) }
                            }
                        } else {
                            buildList {
                                addAll(listOf("git", "clone", "--progress", "--single-branch"))
                                branch?.takeIf(String::isNotBlank)?.let { addAll(listOf("--branch", it)) }
                                add(normalized)
                                add(".")
                            }
                        }
                        _state.update { it.copy(gitCloneMessage = str(R.string.vm_cloning_named, repositoryName ?: normalized.substringAfterLast('/').removeSuffix(".git"))) }
                        val process = installer.process(
                            installed.proot,
                            installed.rootfs,
                            workspace,
                            environment,
                            command,
                            guestWorkspacePath = "/workspace/$uniqueSlug",
                            outputFile = output,
                        )
                        val exit = process.waitFor()
                        val details = output.readTailText(MAX_PROCESS_OUTPUT_BYTES).trim()
                        check(exit == 0) { details.takeLast(600).ifBlank { str(R.string.vm_git_clone_failed_exit, exit) } }
                        val metadata = detectImportedProjectMetadata(workspace)
                        Project(
                            id = projectId,
                            name = resolvedProjectName,
                            description = repositoryName?.let { "GitHub · $it" } ?: "Imported Git repository",
                            language = metadata.second,
                            slug = uniqueSlug,
                            kind = ProjectKind.QUICK_PROJECT,
                        )
                    } catch (error: Throwable) {
                        workspace.deleteRecursively()
                        throw error
                    } finally {
                        output.delete()
                    }
                }
            }
            result.onSuccess { project ->
                val chat = ProjectChat(title = str(R.string.vm_new_chat))
                preferences.saveProjectChats(project.id, listOf(chat))
                _state.update { current -> current.copy(projects = listOf(project) + current.projects) }
                preferences.saveProjects(_state.value.projects)
                openProject(project)
                _state.update { it.copy(gitCloneRunning = false, gitCloneMessage = null, toastMessage = str(R.string.vm_repository_cloned)) }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        gitCloneRunning = false,
                        gitCloneMessage = null,
                        toastMessage = str(R.string.vm_clone_failed, error.message?.lineSequence()?.lastOrNull()?.take(180) ?: str(R.string.vm_unknown_error)),
                    )
                }
            }
        }
    }

    private fun validateGitUrl(value: String): String {
        val clean = value.trim()
        val uri = URI(clean)
        require(uri.scheme.equals("https", ignoreCase = true)) { str(R.string.vm_git_https_only) }
        require(uri.userInfo == null && uri.fragment == null && uri.host?.isNotBlank() == true) { str(R.string.vm_git_no_credentials) }
        require(uri.host != "localhost" && uri.host != "127.0.0.1" && uri.host != "::1") { str(R.string.vm_git_local_unsupported) }
        require(uri.path.count { it == '/' } >= 2) { str(R.string.vm_git_url_not_repo) }
        return uri.toASCIIString()
    }

    fun startGitHubLogin() {
        if (_state.value.githubAuthStatus == GitHubAuthStatus.STARTING || _state.value.githubAuthStatus == GitHubAuthStatus.AWAITING_USER) return
        _state.update { it.copy(githubAuthStatus = GitHubAuthStatus.STARTING, githubMessage = str(R.string.vm_github_preparing_signin)) }
        startGitHubForegroundOperation()
        githubAuthJob = viewModelScope.launch {
            try {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    installer.ensureGitHubCliInstalled { progress ->
                        _state.update { it.copy(githubMessage = progress.message) }
                    }
                    val runtime = installer.installedRuntime()
                    val outputFile = File(getApplication<Application>().cacheDir, "github-auth-${System.nanoTime()}.log")
                    val workspace = File(getApplication<Application>().filesDir, "workspaces/github-auth").apply { mkdirs() }
                    val process = installer.process(
                        runtime.proot,
                        runtime.rootfs,
                        workspace,
                        githubCliEnvironment(),
                        listOf(
                            RuntimeInstaller.GITHUB_CLI_GUEST_PATH,
                            "auth", "login",
                            "--hostname", "github.com",
                            "--git-protocol", "https",
                            "--web",
                            "--insecure-storage",
                        ),
                        guestWorkspacePath = "/workspace/github-auth",
                        outputFile = outputFile,
                    )
                    githubAuthProcess = process
                    var offset = 0L
                    val captured = StringBuilder()
                    var browserOpened = false
                    try {
                        while (process.isAlive || outputFile.length() > offset) {
                            if (outputFile.length() > offset) {
                                val count = (outputFile.length() - offset).coerceAtMost(16L * 1024).toInt()
                                val bytes = ByteArray(count)
                                RandomAccessFile(outputFile, "r").use { file -> file.seek(offset); file.readFully(bytes) }
                                offset += count
                                captured.append(bytes.toString(Charsets.UTF_8))
                                val clean = sanitizeTerminalOutput(captured.toString()).takeLast(20_000)
                                val code = GITHUB_DEVICE_CODE.find(clean)?.value
                                if (code != null && !browserOpened) {
                                    browserOpened = true
                                    _state.update {
                                        it.copy(
                                            githubAuthStatus = GitHubAuthStatus.AWAITING_USER,
                                            githubUserCode = code,
                                            githubVerificationUri = GITHUB_DEVICE_URL,
                                            githubMessage = str(R.string.vm_github_enter_code),
                                            toastMessage = str(R.string.vm_github_code_copied, code),
                                        )
                                    }
                                    // The browser covers the dialog, so put the code on the clipboard
                                    // and give the user a moment to see it before GitHub asks for it.
                                    copyToClipboard("GitHub code", code)
                                    delay(1_500)
                                    openExternalUrl(GITHUB_DEVICE_URL)
                                }
                            } else {
                                delay(100)
                            }
                        }
                        val exit = process.waitFor()
                        check(exit == 0) {
                            sanitizeTerminalOutput(captured.toString()).lineSequence().lastOrNull { it.isNotBlank() }
                                ?: str(R.string.vm_github_signin_failed_exit, exit)
                        }
                    } finally {
                        githubAuthProcess = null
                        outputFile.delete()
                    }
                    githubAccountLogin() ?: error(str(R.string.vm_github_account_unknown))
                }
            }
            result.onSuccess { login ->
                runCatching { installer.syncGlobalGitHubCredentials(installer.installedRuntime().rootfs) }
                preferences.githubLogin = login
                _state.update {
                    it.copy(
                        githubAuthStatus = GitHubAuthStatus.CONNECTED,
                        githubLogin = login,
                        githubUserCode = null,
                        githubVerificationUri = null,
                        githubMessage = str(R.string.vm_github_connected_as, login),
                    )
                }
                refreshGitHubRepositories()
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        githubAuthStatus = GitHubAuthStatus.ERROR,
                        githubUserCode = null,
                        githubVerificationUri = null,
                        githubMessage = error.message?.take(240) ?: str(R.string.vm_github_signin_failed),
                    )
                }
            }
            } finally {
                stopGitHubForegroundOperation()
                githubAuthJob = null
            }
        }
    }

    fun generateNewGitHubCode() {
        githubAuthProcess?.destroy()
        githubAuthJob?.cancel()
        githubAuthProcess = null
        githubAuthJob = null
        stopGitHubForegroundOperation()
        _state.update {
            it.copy(
                githubAuthStatus = GitHubAuthStatus.DISCONNECTED,
                githubUserCode = null,
                githubVerificationUri = null,
                githubMessage = str(R.string.vm_github_new_code),
            )
        }
        startGitHubLogin()
    }

    fun refreshGitHubRepositories() {
        if (_state.value.githubAuthStatus != GitHubAuthStatus.CONNECTED) return
        if (_state.value.githubRepositoriesLoading) return
        _state.update { it.copy(githubRepositoriesLoading = true, githubMessage = str(R.string.vm_loading_repositories)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { githubRepositoriesFromCli() } }
            result.onSuccess { repositories ->
                _state.update {
                    it.copy(
                        githubRepositories = repositories,
                        githubRepositoriesLoading = false,
                        githubMessage = plural(R.plurals.vm_repositories_available, repositories.size, repositories.size),
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        githubRepositoriesLoading = false,
                        githubMessage = error.message ?: str(R.string.vm_github_repos_failed),
                    )
                }
            }
        }
    }

    fun disconnectGitHub() {
        if (_state.value.githubAuthStatus == GitHubAuthStatus.STARTING) return
        val login = _state.value.githubLogin
        _state.update { it.copy(githubAuthStatus = GitHubAuthStatus.STARTING, githubMessage = str(R.string.vm_github_signing_out)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val command = buildList {
                        addAll(listOf("auth", "logout", "--hostname", "github.com"))
                        login?.takeIf(String::isNotBlank)?.let { addAll(listOf("--user", it)) }
                    }
                    val output = runGitHubCli(command)
                    check(output.first == 0) { output.second.lineSequence().lastOrNull { it.isNotBlank() } ?: str(R.string.vm_github_logout_failed) }
                }
            }
            result.onSuccess {
                runCatching { installer.clearGlobalGitHubCredentials(installer.installedRuntime().rootfs) }
                preferences.githubLogin = ""
                _state.update {
                    it.copy(
                        githubAuthStatus = GitHubAuthStatus.DISCONNECTED,
                        githubLogin = null,
                        githubUserCode = null,
                        githubVerificationUri = null,
                        githubRepositories = emptyList(),
                        githubMessage = str(R.string.vm_signed_out),
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(githubAuthStatus = GitHubAuthStatus.ERROR, githubMessage = error.message ?: str(R.string.vm_sign_out_failed)) }
            }
        }
    }

    private suspend fun refreshGitHubConnection() = withContext(Dispatchers.IO) {
        if (!installer.isGitHubCliInstalled()) return@withContext
        val login = runCatching { githubAccountLogin() }.getOrNull()
        if (login.isNullOrBlank()) {
            preferences.githubLogin = ""
            _state.update { it.copy(githubAuthStatus = GitHubAuthStatus.DISCONNECTED, githubLogin = null) }
        } else {
            runCatching { installer.syncGlobalGitHubCredentials(installer.installedRuntime().rootfs) }
            preferences.githubLogin = login
            _state.update {
                it.copy(
                    githubAuthStatus = GitHubAuthStatus.CONNECTED,
                    githubLogin = login,
                    githubMessage = str(R.string.vm_github_connected_as, login),
                )
            }
        }
    }

    private fun githubCliEnvironment(): Map<String, String> = mapOf(
        "GH_PROMPT_DISABLED" to "1",
        "GH_NO_UPDATE_NOTIFIER" to "1",
        // Android PRoot has no Secret Service. This keeps the official gh-owned
        // credential in PocketDev's private Linux home instead of exporting it.
        "BROWSER" to "/bin/false",
    )

    private fun runGitHubCli(arguments: List<String>): Pair<Int, String> {
        check(installer.isGitHubCliInstalled()) { str(R.string.vm_github_cli_missing) }
        val runtime = installer.installedRuntime()
        val outputFile = File(getApplication<Application>().cacheDir, "github-cli-${System.nanoTime()}.log")
        val workspace = File(getApplication<Application>().filesDir, "workspaces/github-auth").apply { mkdirs() }
        return try {
            val process = installer.process(
                runtime.proot,
                runtime.rootfs,
                workspace,
                githubCliEnvironment(),
                listOf(RuntimeInstaller.GITHUB_CLI_GUEST_PATH) + arguments,
                guestWorkspacePath = "/workspace/github-auth",
                outputFile = outputFile,
            )
            val exit = process.waitFor()
            exit to sanitizeTerminalOutput(outputFile.readTailText(MAX_PROCESS_OUTPUT_BYTES)).trim()
        } finally {
            outputFile.delete()
        }
    }

    private fun githubAccountLogin(): String? {
        val (exit, output) = runGitHubCli(listOf("api", "user", "--jq", ".login"))
        return output.lineSequence().lastOrNull { it.isNotBlank() }?.trim().takeIf { exit == 0 && !it.isNullOrBlank() }
    }

    private fun githubRepositoriesFromCli(): List<GitHubRepository> {
        val endpoint = "user/repos?visibility=all&affiliation=owner,collaborator,organization_member&sort=updated&per_page=100"
        val (exit, output) = runGitHubCli(listOf("api", "--paginate", "--slurp", endpoint))
        check(exit == 0) { output.lineSequence().lastOrNull { it.isNotBlank() } ?: str(R.string.vm_github_repos_failed) }
        val pages = JSONArray(output)
        val repositories = LinkedHashMap<String, GitHubRepository>()
        for (pageIndex in 0 until pages.length()) {
            val page = pages.optJSONArray(pageIndex) ?: continue
            for (index in 0 until page.length()) {
                val item = page.optJSONObject(index) ?: continue
                val fullName = item.optString("full_name").takeIf(String::isNotBlank) ?: continue
                repositories[fullName] = GitHubRepository(
                    fullName = fullName,
                    cloneUrl = item.optString("clone_url", "https://github.com/$fullName.git"),
                    private = item.optBoolean("private"),
                    defaultBranch = item.optString("default_branch", "main"),
                    description = item.optString("description"),
                    updatedAt = item.optString("updated_at"),
                )
            }
        }
        return repositories.values.toList()
    }

    private fun copyToClipboard(label: String, text: String) {
        runCatching {
            val clipboard = getApplication<Application>().getSystemService(android.content.ClipboardManager::class.java)
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            getApplication<Application>().startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            _state.update { state -> state.copy(toastMessage = str(R.string.vm_browser_open_failed_url)) }
        }
    }

    private fun startGitHubForegroundOperation() {
        ContextCompat.startForegroundService(
            getApplication(),
            Intent(getApplication(), com.jarves.mh.runtime.RuntimeExecutionService::class.java)
                .setAction(com.jarves.mh.runtime.RuntimeExecutionService.ACTION_START)
                .putExtra(com.jarves.mh.runtime.RuntimeExecutionService.EXTRA_PROJECT_NAME, str(R.string.vm_notif_github_signin))
                .putExtra(com.jarves.mh.runtime.RuntimeExecutionService.EXTRA_TITLE, str(R.string.vm_notif_connecting_github))
                .putExtra(com.jarves.mh.runtime.RuntimeExecutionService.EXTRA_CAN_STOP, false),
        )
    }

    private fun stopGitHubForegroundOperation() {
        runCatching {
            getApplication<Application>().startService(
                Intent(getApplication(), com.jarves.mh.runtime.RuntimeExecutionService::class.java)
                    .setAction(com.jarves.mh.runtime.RuntimeExecutionService.ACTION_CANCELLED),
            )
        }.onFailure {
            getApplication<Application>().stopService(
                Intent(getApplication(), com.jarves.mh.runtime.RuntimeExecutionService::class.java),
            )
        }
    }

    fun renameProject(projectId: String, newName: String) {
        val clean = newName.replace(Regex("\\s+"), " ").trim().take(60)
        if (clean.isBlank()) return
        _state.update { current ->
            val projects = current.projects.map { project ->
                if (project.id == projectId) project.copy(name = clean) else project
            }
            val active = current.activeProject?.let { project ->
                if (project.id == projectId) project.copy(name = clean) else project
            }
            current.copy(projects = projects, activeProject = active)
        }
        preferences.saveProjects(_state.value.projects)
    }

    fun deleteProject(projectId: String) {
        val project = _state.value.projects.firstOrNull { it.id == projectId } ?: return
        if (_state.value.activeProject?.id == projectId || _state.value.isRunning || _state.value.projectTerminalRunning || _state.value.androidBuildRunning) return
        _state.update { current -> current.copy(projects = current.projects.filterNot { it.id == projectId }) }
        preferences.saveProjects(_state.value.projects)
        folderMetadataCache.keys.removeAll { it.startsWith("$projectId:") }
        viewModelScope.launch(Dispatchers.IO) {
            val filesDir = getApplication<Application>().filesDir
            File(filesDir, "workspaces/${project.id}").deleteRecursively()
            terminalHistoryFile(project.id).delete()
            androidBuildRecordFile(project.id).delete()
            preferences.deleteProjectChats(project.id)
        }
    }

    private fun detectNestedProjectRoot(project: Project): String? {
        val base = File(getApplication<Application>().filesDir, "workspaces/${project.id}")
        if (!base.isDirectory) return null
        val visible = base.listFiles().orEmpty().filterNot { file ->
            file.name == ".claude" || file.name == ".claude.json"
        }
        val onlyDirectory = visible.singleOrNull()?.takeIf(File::isDirectory) ?: return null
        val containsProjectFiles = onlyDirectory.walkTopDown()
            .maxDepth(2)
            .any { it.isFile && it.name !in setOf(".DS_Store", ".claude.json") }
        return onlyDirectory.name.takeIf { containsProjectFiles && !it.contains("..") }
    }

    fun useSuggestedProjectRoot() {
        val current = _state.value
        val project = current.activeProject ?: return
        val root = current.suggestedProjectRoot ?: return
        if (current.isRunning || current.projectTerminalRunning) return
        val updated = project.copy(rootPath = root)
        configureBridgeRoots(updated.id, updated.rootPath)
        val projects = current.projects.map { if (it.id == updated.id) updated else it }
        val guestRoot = projectGuestRoot(updated)
        preferences.saveProjects(projects)
        saveProjectTerminal(updated.id, guestRoot, current.projectTerminalLines)
        _state.update {
            it.copy(
                projects = projects,
                activeProject = updated,
                suggestedProjectRoot = null,
                projectTerminalCwd = guestRoot,
                changes = emptyList(),
                toastMessage = str(R.string.vm_project_root_set, root),
            )
        }
        refreshProjectFiles()
    }

    fun exportActiveProject(uri: Uri, selection: ExportSelection) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.isRunning || current.projectTerminalRunning || current.androidBuildRunning ||
            current.projectExportRunning || current.openedFile?.saving == true
        ) {
            _state.update { it.copy(toastMessage = str(R.string.export_busy)) }
            return
        }
        _state.update { it.copy(projectExportRunning = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val root = projectWorkspaceRoot(project)
                    val rootPath = root.canonicalFile.toPath()
                    val output = getApplication<Application>().contentResolver.openOutputStream(uri)
                        ?: error(str(R.string.vm_export_location_failed))
                    output.buffered().use { stream ->
                        ZipOutputStream(stream).use { zip ->
                            zip.putNextEntry(ZipEntry("${project.slug}/"))
                            zip.closeEntry()
                            root.walkTopDown()
                                .onEnter { directory ->
                                    if (directory == root) {
                                        true
                                    } else {
                                        val relative = directory.relativeTo(root).invariantSeparatorsPath
                                        selection.canContainIncluded(relative) &&
                                            !isClaudeRuntimeMetadata(relative) &&
                                            !Files.isSymbolicLink(directory.toPath()) &&
                                            runCatching { directory.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false)
                                    }
                                }
                                .drop(1)
                                .filter { file ->
                                    !Files.isSymbolicLink(file.toPath()) &&
                                        runCatching { file.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false) &&
                                        !isClaudeRuntimeMetadata(file.relativeTo(root).invariantSeparatorsPath) &&
                                        if (file.isDirectory) {
                                            selection.canContainIncluded(file.relativeTo(root).invariantSeparatorsPath)
                                        } else {
                                            selection.includes(file.relativeTo(root).invariantSeparatorsPath)
                                        }
                                }
                                .forEach { file ->
                                    val relative = file.relativeTo(root).invariantSeparatorsPath
                                    val entryName = "${project.slug}/$relative" + if (file.isDirectory) "/" else ""
                                    zip.putNextEntry(ZipEntry(entryName).apply { time = file.lastModified() })
                                    if (file.isFile) file.inputStream().buffered().use { it.copyTo(zip) }
                                    zip.closeEntry()
                                }
                        }
                    }
                }
            }
            _state.update {
                it.copy(
                    projectExportRunning = false,
                    projectExportSucceededAtMillis = result.getOrNull()?.let { System.currentTimeMillis() },
                    toastMessage = result.fold(
                        onSuccess = { str(R.string.export_success, "${project.slug}.zip") },
                        onFailure = { error -> str(R.string.export_failed, error.message ?: str(R.string.unknown_error)) },
                    ),
                )
            }
        }
    }

    private fun snapshotRunningChat(state: AppUiState): ChatRunSnapshot? {
        val project = state.activeProject ?: return null
        val chatId = state.activeChatId ?: return null
        if (!state.isRunning ||
            (state.runningProjectId != null && state.runningProjectId != project.id) ||
            (state.runningChatId != null && state.runningChatId != chatId)
        ) return null
        return ChatRunSnapshot(
            projectId = state.runningProjectId ?: project.id,
            chatId = chatId,
            messages = state.messages,
            liveProcess = state.liveProcess,
            liveThinking = state.liveThinking,
            activeThinkingBlockId = state.activeThinkingBlockId,
            lastFinishedThinkingBlockId = state.lastFinishedThinkingBlockId,
            taskStartedAtMillis = state.taskStartedAtMillis,
            taskFinishedAtMillis = state.taskFinishedAtMillis,
            workSegmentStartedAtMillis = state.workSegmentStartedAtMillis,
            currentTaskRequest = state.currentTaskRequest,
            pendingApproval = state.pendingApproval,
            activity = state.activity,
            activeSessionId = state.activeSessionId,
        )
    }

    private fun persistBackgroundSnapshot(snapshot: ChatRunSnapshot, includeLiveProcess: Boolean = true) {
        val liveItems = if (includeLiveProcess) {
            snapshot.liveProcess.takeLast(MAX_VISIBLE_WORK_ITEMS)
                .map(::boundedActivityItem)
                .filterNot(::isNoisyRuntimeItem)
        } else {
            emptyList()
        }
        val messages = if (liveItems.isEmpty() && !snapshot.liveThinking) {
            snapshot.messages
        } else {
            val startedAt = snapshot.workSegmentStartedAtMillis ?: snapshot.taskStartedAtMillis ?: System.currentTimeMillis()
            snapshot.messages + ChatMessage(
                id = "interrupted-${snapshot.activeSessionId ?: snapshot.chatId}",
                fromUser = false,
                text = "",
                workItems = liveItems.map { it.copy(isComplete = true) } + ActivityItem(
                    str(R.string.vm_task_interrupted),
                    str(R.string.vm_task_interrupted_detail),
                ),
                workedMillis = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
            )
        }
        transcriptWrites.trySend(TranscriptWrite(snapshot.projectId, snapshot.chatId, messages))
    }

    fun deleteProjectChat(chatId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.projectChats.none { it.id == chatId }) return
        val key = chatKey(project.id, chatId)
        deletedChatKeys.add(key)

        val runningSessionId = keyToSession.remove(key)
        if (runningSessionId != null) {
            sessionToKey.remove(runningSessionId)
            manuallyStoppedKeys.add(key)
            viewModelScope.launch {
                runCatching { claudeRuntime.stopSession(runningSessionId) }
                runCatching { dshRuntime.stopSession(runningSessionId) }
                runCatching { antigravityRuntime.stopSession(runningSessionId) }
                runCatching { chatGptRuntime.stopSession(runningSessionId) }
            }
        }
        runningSessions.remove(key)

        val removedFollowUps = pendingFollowUps.removeAll { it.projectId == project.id && it.chatId == chatId }
        if (removedFollowUps) persistQueuedFollowUps()

        val remaining = current.projectChats.filterNot { it.id == chatId }
        val wasActive = current.activeChatId == chatId
        val nextChats = remaining.ifEmpty {
            listOf(ProjectChat(title = str(R.string.vm_new_chat)))
        }
        preferences.saveProjectChats(project.id, nextChats)

        val keysNow = keyToSession.keys.toSet()
        val projectIdsNow = keysNow.mapTo(mutableSetOf()) { it.substringBefore("::") }

        if (wasActive) {
            val targetChat = nextChats.first()
            val targetKey = chatKey(project.id, targetChat.id)
            val resumingSessionId = keyToSession[targetKey]
            val resumingRun = if (resumingSessionId != null) runningSessions.remove(targetKey) else null
            if (resumingRun != null && resumingSessionId != null) {
                _state.update {
                    it.copy(
                        projectChats = nextChats,
                        activeChatId = targetChat.id,
                        messages = resumingRun.messages,
                        isRunning = true,
                        runningProjectId = project.id,
                        runningChatId = targetChat.id,
                        runningProjectIds = projectIdsNow,
                        runningChatKeys = keysNow,
                        liveProcess = resumingRun.liveProcess,
                        liveThinking = resumingRun.liveThinking,
                        activeThinkingBlockId = resumingRun.activeThinkingBlockId,
                        lastFinishedThinkingBlockId = resumingRun.lastFinishedThinkingBlockId,
                        taskStartedAtMillis = resumingRun.taskStartedAtMillis,
                        taskFinishedAtMillis = resumingRun.taskFinishedAtMillis,
                        workSegmentStartedAtMillis = resumingRun.workSegmentStartedAtMillis,
                        currentTaskRequest = resumingRun.currentTaskRequest,
                        pendingApproval = resumingRun.pendingApproval,
                        activity = resumingRun.activity,
                        activeSessionId = resumingSessionId,
                        pendingAttachments = emptyList(),
                        queuedFollowUps = if (removedFollowUps) pendingFollowUps.toList() else it.queuedFollowUps,
                        toastMessage = str(R.string.chat_deleted),
                    )
                }
            } else {
                val saved = if (remaining.isEmpty()) emptyList() else preferences.loadMessages(project.id, targetChat.id)
                _state.update {
                    it.copy(
                        projectChats = nextChats,
                        activeChatId = targetChat.id,
                        messages = saved.ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) },
                        isRunning = false,
                        runningProjectId = null,
                        runningChatId = null,
                        runningProjectIds = projectIdsNow,
                        runningChatKeys = keysNow,
                        activeSessionId = null,
                        liveProcess = emptyList(),
                        liveThinking = false,
                        activeThinkingBlockId = null,
                        lastFinishedThinkingBlockId = null,
                        taskStartedAtMillis = null,
                        taskFinishedAtMillis = null,
                        workSegmentStartedAtMillis = null,
                        currentTaskRequest = null,
                        pendingApproval = null,
                        pendingAttachments = emptyList(),
                        queuedFollowUps = if (removedFollowUps) pendingFollowUps.toList() else it.queuedFollowUps,
                        toastMessage = str(R.string.chat_deleted),
                    )
                }
            }
        } else {
            _state.update {
                it.copy(
                    projectChats = nextChats,
                    runningProjectIds = projectIdsNow,
                    runningChatKeys = keysNow,
                    queuedFollowUps = if (removedFollowUps) pendingFollowUps.toList() else it.queuedFollowUps,
                    toastMessage = str(R.string.chat_deleted),
                )
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            preferences.deleteProjectChat(project.id, chatId)
        }
    }

    fun createChat() {
        val current = _state.value
        val project = current.activeProject ?: return
        snapshotRunningChat(current)?.let { snapshot ->
            runningSessions[chatKey(snapshot.projectId, snapshot.chatId)] = snapshot
            persistBackgroundSnapshot(snapshot)
        } ?: persistMessages()
        val chat = ProjectChat(title = str(R.string.vm_new_chat))
        val chats = listOf(chat) + current.projectChats
        preferences.saveProjectChats(project.id, chats)
        _state.update {
            it.copy(
                projectChats = chats,
                activeChatId = chat.id,
                messages = listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")),
                isRunning = false,
                runningProjectId = null,
                runningChatId = null,
                activeSessionId = null,
                liveProcess = emptyList(),
                liveThinking = false,
                activeThinkingBlockId = null,
                lastFinishedThinkingBlockId = null,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                workSegmentStartedAtMillis = null,
                currentTaskRequest = null,
                pendingApproval = null,
                pendingAttachments = emptyList(),
            )
        }
    }

    fun switchChat(chatId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        if (current.activeChatId == chatId) return
        val chat = current.projectChats.firstOrNull { it.id == chatId } ?: return
        snapshotRunningChat(current)?.let { snapshot ->
            runningSessions[chatKey(snapshot.projectId, snapshot.chatId)] = snapshot
            persistBackgroundSnapshot(snapshot)
        } ?: persistMessages()

        val targetKey = chatKey(project.id, chat.id)
        val resumingSessionId = keyToSession[targetKey]
        val resumingRun = if (resumingSessionId != null) runningSessions.remove(targetKey) else null
        if (resumingRun != null && resumingSessionId != null) {
            _state.update {
                it.copy(
                    activeChatId = chat.id,
                    messages = resumingRun.messages,
                    isRunning = true,
                    runningProjectId = project.id,
                    runningChatId = chat.id,
                    liveProcess = resumingRun.liveProcess,
                    liveThinking = resumingRun.liveThinking,
                    activeThinkingBlockId = resumingRun.activeThinkingBlockId,
                    lastFinishedThinkingBlockId = resumingRun.lastFinishedThinkingBlockId,
                    taskStartedAtMillis = resumingRun.taskStartedAtMillis,
                    taskFinishedAtMillis = resumingRun.taskFinishedAtMillis,
                    workSegmentStartedAtMillis = resumingRun.workSegmentStartedAtMillis,
                    currentTaskRequest = resumingRun.currentTaskRequest,
                    pendingApproval = resumingRun.pendingApproval,
                    activity = resumingRun.activity,
                    activeSessionId = resumingSessionId,
                    pendingAttachments = emptyList(),
                )
            }
            return
        }

        val saved = preferences.loadMessages(project.id, chat.id)
        _state.update {
            it.copy(
                activeChatId = chat.id,
                messages = saved.ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) },
                isRunning = false,
                runningProjectId = null,
                runningChatId = null,
                activeSessionId = null,
                liveProcess = emptyList(),
                liveThinking = false,
                activeThinkingBlockId = null,
                lastFinishedThinkingBlockId = null,
                taskStartedAtMillis = null,
                taskFinishedAtMillis = null,
                workSegmentStartedAtMillis = null,
                currentTaskRequest = null,
                pendingApproval = null,
                pendingAttachments = emptyList(),
            )
        }
    }

    fun refreshProjectFiles() {
        val project = _state.value.activeProject ?: return
        val request = ++workspaceGitRefresh
        _state.update { it.copy(filesLoading = true, workspaceGitStatus = emptyMap()) }
        viewModelScope.launch {
            val (entries, suggestedRoot, androidProjectDetected) = withContext(Dispatchers.IO) {
                syncProjectChatMediaFolders(project)
                Triple(
                    readWorkspaceDirectory(project, ""),
                    if (project.rootPath.isBlank()) detectNestedProjectRoot(project) else null,
                    findAndroidProjectRoot(projectWorkspaceRoot(project)) != null,
                )
            }
            val isGitRepo = withContext(Dispatchers.IO) {
                runCatching { File(projectWorkspaceRoot(project), ".git").exists() }.getOrDefault(false)
            }
            if (_state.value.activeProject?.id == project.id) {
                _state.update {
                    it.copy(
                        workspaceFiles = entries,
                        filesLoading = false,
                        suggestedProjectRoot = suggestedRoot,
                        androidProjectDetected = androidProjectDetected,
                        activeProjectIsGitRepo = isGitRepo,
                    )
                }
                loadMissingFolderCounts(project, entries)
            }
            if (isGitRepo && request == workspaceGitRefresh) {
                val status = withContext(Dispatchers.IO) {
                    runCatching { workspaceGit.status(projectWorkspaceRoot(project), projectGuestRoot(project)) }
                        .getOrDefault(emptyMap())
                }
                if (request == workspaceGitRefresh && _state.value.activeProject?.id == project.id &&
                    _state.value.activeProject?.rootPath == project.rootPath
                ) {
                    _state.update { it.copy(workspaceGitStatus = status) }
                }
            }
        }
    }

    fun reviewWorkspaceGitDiff(path: String) {
        val project = _state.value.activeProject ?: return
        val pending = WorkspaceGitDiff(path)
        _state.update { it.copy(workspaceGitDiff = pending) }
        viewModelScope.launch {
            val diff = withContext(Dispatchers.IO) {
                runCatching {
                    checkNotNull(safeWorkspaceFile(project, path))
                    val folder = projectWorkspaceRoot(project)
                    val guest = projectGuestRoot(project)
                    val status = workspaceGit.status(folder, guest)[path]
                    if (status == null) pending.copy(loading = false)
                    else workspaceGit.diff(folder, guest, path, status)
                }.getOrElse { pending.copy(loading = false, failed = true) }
            }
            if (_state.value.activeProject?.id == project.id && _state.value.workspaceGitDiff === pending) {
                _state.update { it.copy(workspaceGitDiff = diff) }
            }
        }
    }

    fun closeWorkspaceGitDiff() {
        _state.update { it.copy(workspaceGitDiff = null) }
    }

    fun loadProjectDirectory(relativePath: String) {
        val project = _state.value.activeProject ?: return
        val existingEntries = _state.value.workspaceFiles
        viewModelScope.launch {
            val (children, updatedEntries) = withContext(Dispatchers.IO) {
                val loadedChildren = readWorkspaceDirectory(project, relativePath)
                val prefix = relativePath.trim('/').let { if (it.isBlank()) "" else "$it/" }
                val retained = existingEntries.filterNot { entry ->
                    entry.path.startsWith(prefix) && entry.path.removePrefix(prefix).let { !it.contains('/') }
                }
                val sorted = sortWorkspaceEntries((retained + loadedChildren).distinctBy { it.path }).map { entry ->
                    if (entry.path == relativePath) entry.copy(childCount = loadedChildren.size) else entry
                }
                loadedChildren to sorted
            }
            if (_state.value.activeProject?.id != project.id) return@launch
            _state.update { current -> current.copy(workspaceFiles = updatedEntries) }
            updateFolderMetadata(project, relativePath, children.size)
            loadMissingFolderCounts(project, children)
        }
    }

    fun clearPendingJumpMessage() {
        _state.update { it.copy(pendingJumpMessageId = null) }
    }

    private fun chatMediaSubfolder(displayName: String, mimeType: String): String? {
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = mimeType.lowercase(Locale.ROOT)
        return when {
            mime.startsWith("audio/") || ext in setOf("m4a", "mp3", "wav", "ogg", "aac", "opus", "amr") -> "Voice"
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic") -> "Images"
            mime.startsWith("video/") || ext in setOf("mp4", "mov", "mkv", "webm", "3gp", "avi") -> "Videos"
            else -> null
        }
    }

    /**
     * Ensures every project (new or existing) has Chat/Voice, Chat/Images, and Chat/Videos
     * populated from chat attachments, plus Chat/.media_index.json for jumping back to the exact message.
     */
    private fun syncProjectChatMediaFolders(project: Project) {
        runCatching {
            val root = projectWorkspaceRoot(project)
            val chatDir = File(root, "Chat").apply { mkdirs() }
            File(chatDir, "Voice").mkdirs()
            File(chatDir, "Images").mkdirs()
            File(chatDir, "Videos").mkdirs()

            val indexObj = org.json.JSONObject()
            val chats = preferences.loadProjectChats(project.id)
            chats.forEach { chat ->
                val msgs = preferences.loadMessages(project.id, chat.id)
                msgs.forEach { msg ->
                    msg.attachments.forEach { att ->
                        val subfolder = chatMediaSubfolder(att.displayName, att.mimeType) ?: return@forEach
                        val src = File(root, att.relativePath)
                        if (!src.isFile) return@forEach
                        val safeName = sanitizeAttachmentName(att.displayName)
                        val destDir = File(chatDir, subfolder).apply { mkdirs() }
                        val dest = File(destDir, safeName)
                        if (!dest.isFile || dest.length() != src.length()) {
                            runCatching { src.copyTo(dest, overwrite = true) }
                        }
                        val relPath = "Chat/$subfolder/$safeName"
                        indexObj.put(
                            relPath,
                            org.json.JSONObject()
                                .put("chatId", chat.id)
                                .put("messageId", msg.id)
                                .put("displayName", att.displayName)
                                .put("createdAt", msg.createdAt.toEpochMilli()),
                        )
                    }
                }
            }
            File(chatDir, ".media_index.json").writeText(indexObj.toString())
        }
    }

    private fun lookupChatMediaJumpTarget(project: Project, relativePath: String): Pair<String, String>? {
        val normalized = relativePath.replace('\\', '/').trimStart('/')
        if (!normalized.startsWith("Chat/")) return null
        return runCatching {
            val indexFile = File(projectWorkspaceRoot(project), "Chat/.media_index.json")
            if (!indexFile.isFile) return null
            val obj = org.json.JSONObject(indexFile.readText())
            val entry = obj.optJSONObject(normalized) ?: return null
            val chatId = entry.optString("chatId").takeIf(String::isNotBlank) ?: return null
            val messageId = entry.optString("messageId").takeIf(String::isNotBlank) ?: return null
            chatId to messageId
        }.getOrNull()
    }

    fun openFile(entry: WorkspaceEntry) {
        if (entry.isDirectory) return
        val project = _state.value.activeProject ?: return
        // Tapping a voice/image/video inside Chat/{Voice,Images,Videos} jumps straight to that message in Chat!
        lookupChatMediaJumpTarget(project, entry.path)?.let { (chatId, messageId) ->
            if (_state.value.activeChatId != chatId) {
                switchChat(chatId)
            }
            _state.update {
                it.copy(
                    pendingJumpMessageId = messageId,
                    toastMessage = "சாட் மெசேஜுக்குச் செல்கிறது…",
                )
            }
            return
        }
        _state.update { it.copy(openedFile = OpenedFileState(path = entry.path)) }
        loadOpenedFile(project, entry.path)
    }

    private fun loadOpenedFile(project: Project, path: String, targetLine: Int? = null, targetColumn: Int? = null) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val file = safeWorkspaceFile(project, path)
                    ?: return@withContext OpenedFileState(path = path, loading = false, readOnlyReason = FileReadOnlyReason.UNSAFE)
                runCatching {
                    val tooLarge = file.length() > MAX_EDITABLE_FILE_BYTES
                    val bytes = if (tooLarge) file.readHeadBytes(MAX_EDITABLE_FILE_BYTES.toInt()) else file.readBytes()
                    if (bytes.any { it == 0.toByte() }) {
                        OpenedFileState(path = path, loading = false, readOnlyReason = FileReadOnlyReason.BINARY)
                    } else {
                        val decoder = Charsets.UTF_8.newDecoder()
                            .onMalformedInput(CodingErrorAction.REPORT)
                            .onUnmappableCharacter(CodingErrorAction.REPORT)
                        val decoded = runCatching { decoder.decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull()
                        if (decoded == null) {
                            OpenedFileState(path = path, loading = false, readOnlyReason = FileReadOnlyReason.INVALID_UTF8)
                        } else {
                            val content = if (tooLarge) decoded + "\n\n…" else decoded
                            OpenedFileState(
                                path = path,
                                content = content,
                                draft = content,
                                loading = false,
                                readOnlyReason = FileReadOnlyReason.TOO_LARGE.takeIf { tooLarge },
                                originalFingerprint = if (tooLarge) null else fingerprint(file),
                                lineEnding = if (decoded.contains("\r\n")) "\r\n" else "\n",
                                hadTrailingNewline = decoded.endsWith("\n") || decoded.endsWith("\r"),
                            )
                        }
                    }
                }.getOrElse {
                    OpenedFileState(path = path, loading = false, readOnlyReason = FileReadOnlyReason.READ_ERROR)
                }
            }
            if (_state.value.openedFile?.path == path) {
                _state.update { it.copy(openedFile = loaded.copy(targetLine = targetLine, targetColumn = targetColumn)) }
            }
        }
    }

    fun closeFile() {
        _state.update { it.copy(openedFile = null) }
    }

    fun beginFileEdit() {
        val current = _state.value
        val opened = current.openedFile ?: return
        if (opened.loading || opened.readOnlyReason != null || opened.content == null ||
            current.isRunning || current.projectTerminalRunning || current.androidBuildRunning
        ) return
        _state.update { it.copy(openedFile = opened.copy(editing = true, draft = opened.content, dirty = false, conflict = false)) }
    }

    fun updateFileDraft(value: String) {
        val opened = _state.value.openedFile ?: return
        if (!opened.editing || opened.saving) return
        _state.update { it.copy(openedFile = opened.copy(draft = value, dirty = value != opened.content, conflict = false)) }
    }

    fun cancelFileEdit() {
        val opened = _state.value.openedFile ?: return
        _state.update { it.copy(openedFile = opened.copy(editing = false, draft = opened.content.orEmpty(), dirty = false, conflict = false)) }
    }

    fun reloadOpenedFile() {
        val project = _state.value.activeProject ?: return
        val path = _state.value.openedFile?.path ?: return
        _state.update { it.copy(openedFile = OpenedFileState(path = path)) }
        loadOpenedFile(project, path)
    }

    fun dismissFileConflict() {
        val opened = _state.value.openedFile ?: return
        _state.update { it.copy(openedFile = opened.copy(conflict = false, saving = false)) }
    }

    fun saveOpenedFile() {
        val current = _state.value
        val project = current.activeProject ?: return
        val opened = current.openedFile ?: return
        if (!opened.editing || opened.saving || !opened.dirty || current.isRunning ||
            current.projectTerminalRunning || current.androidBuildRunning
        ) return
        _state.update { it.copy(openedFile = opened.copy(saving = true, conflict = false)) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = safeWorkspaceFile(project, opened.path) ?: error("unsafe_path")
                    if (opened.originalFingerprint == null || fingerprint(file) != opened.originalFingerprint) {
                        return@runCatching false
                    }
                    var normalized = opened.draft.replace("\r\n", "\n").replace('\r', '\n')
                    normalized = normalized.trimEnd('\n') + if (opened.hadTrailingNewline) "\n" else ""
                    if (opened.lineEnding == "\r\n") normalized = normalized.replace("\n", "\r\n")
                    val temporary = File(file.parentFile, ".${file.name}.${UUID.randomUUID()}.tmp")
                    try {
                        temporary.writeText(normalized, Charsets.UTF_8)
                        if (file.canExecute()) temporary.setExecutable(true, false)
                        runCatching {
                            Files.move(
                                temporary.toPath(), file.toPath(),
                                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING,
                            )
                        }.getOrElse {
                            Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                        }
                    } finally {
                        temporary.delete()
                    }
                    true
                }
            }
            when {
                result.getOrNull() == false -> _state.update {
                    it.copy(openedFile = it.openedFile?.copy(saving = false, conflict = true))
                }
                result.isSuccess -> {
                    _state.update { it.copy(toastMessage = str(R.string.file_saved)) }
                    invalidateFolderMetadata(project.id, listOf(opened.path))
                    refreshProjectFiles()
                    loadOpenedFile(project, opened.path)
                }
                else -> _state.update {
                    it.copy(
                        openedFile = it.openedFile?.copy(saving = false),
                        toastMessage = str(R.string.file_save_failed),
                    )
                }
            }
        }
    }


    private fun readWorkspaceDirectory(project: Project, relativePath: String): List<WorkspaceEntry> {
        val root = projectWorkspaceRoot(project)
        if (!root.isDirectory) return emptyList()
        val rootPath = root.canonicalFile.toPath()
        val directory = if (relativePath.isBlank()) root else File(root, relativePath)
        if (!directory.isDirectory || Files.isSymbolicLink(directory.toPath()) ||
            !runCatching { directory.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false)
        ) return emptyList()
        fun isVisibleSafeEntry(file: File): Boolean {
            val relative = file.relativeTo(root).invariantSeparatorsPath
            return !isClaudeRuntimeMetadata(relative) &&
                !Files.isSymbolicLink(file.toPath()) &&
                runCatching { file.canonicalFile.toPath().startsWith(rootPath) }.getOrDefault(false)
        }
        return directory.listFiles().orEmpty()
            .asSequence()
            .filter(::isVisibleSafeEntry)
            .map { file ->
                val relative = file.relativeTo(root).invariantSeparatorsPath
                WorkspaceEntry(
                    path = relative,
                    name = file.name,
                    isDirectory = file.isDirectory,
                    depth = relative.count { it == '/' },
                    sizeBytes = if (file.isFile) file.length() else 0,
                    childCount = if (file.isDirectory) {
                        folderMetadataCache[folderMetadataKey(project.id, relative)]
                            ?.takeIf { it.modifiedAtMillis == file.lastModified() }
                            ?.childCount
                    } else {
                        null
                    },
                )
            }
            .sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
            .toList()
    }

    private fun loadMissingFolderCounts(project: Project, entries: List<WorkspaceEntry>) {
        entries.asSequence()
            .filter { it.isDirectory && it.childCount == null && !isDeferredMetadataPath(it.path) }
            .forEach { entry ->
                val key = folderMetadataKey(project.id, entry.path)
                if (!folderCountsInFlight.add(key)) return@forEach
                viewModelScope.launch {
                    val metadata = withContext(Dispatchers.IO) {
                        val directory = safeWorkspaceDirectory(project, entry.path)
                        directory?.let {
                            FolderMetadata(
                                modifiedAtMillis = it.lastModified(),
                                childCount = countVisibleChildren(project, it),
                            )
                        }
                    }
                    folderCountsInFlight.remove(key)
                    if (metadata == null || _state.value.activeProject?.id != project.id) return@launch
                    folderMetadataCache[key] = metadata
                    _state.update { current ->
                        current.copy(
                            workspaceFiles = current.workspaceFiles.map { item ->
                                if (item.path == entry.path) item.copy(childCount = metadata.childCount) else item
                            },
                        )
                    }
                }
            }
    }

    private fun updateFolderMetadata(project: Project, relativePath: String, count: Int) {
        val directory = safeWorkspaceDirectory(project, relativePath) ?: return
        folderMetadataCache[folderMetadataKey(project.id, relativePath)] = FolderMetadata(
            modifiedAtMillis = directory.lastModified(),
            childCount = count,
        )
    }

    private fun countVisibleChildren(project: Project, directory: File): Int {
        val root = projectWorkspaceRoot(project).canonicalFile.toPath()
        return directory.listFiles().orEmpty().count { file ->
            val relative = runCatching { file.relativeTo(projectWorkspaceRoot(project)).invariantSeparatorsPath }
                .getOrNull() ?: return@count false
            !isClaudeRuntimeMetadata(relative) &&
                !Files.isSymbolicLink(file.toPath()) &&
                runCatching { file.canonicalFile.toPath().startsWith(root) }.getOrDefault(false)
        }
    }

    private fun safeWorkspaceDirectory(project: Project, relativePath: String): File? {
        val root = projectWorkspaceRoot(project).canonicalFile
        if (relativePath.isBlank()) return root.takeIf(File::isDirectory)
        return safeWorkspacePath(project, relativePath)?.takeIf(File::isDirectory)
    }

    private fun folderMetadataKey(projectId: String, path: String): String = "$projectId:${path.trim('/')}"

    private fun invalidateFolderMetadata(projectId: String, paths: List<String>) {
        paths.forEach { changedPath ->
            val normalized = changedPath.trim('/')
            val parent = normalized.substringBeforeLast('/', "")
            folderMetadataCache.remove(folderMetadataKey(projectId, parent))
            folderMetadataCache.remove(folderMetadataKey(projectId, normalized))
        }
    }

    private fun isDeferredMetadataPath(path: String): Boolean {
        val segments = path.split('/')
        return segments.any { it in DEFERRED_FOLDER_METADATA_NAMES }
    }

    private fun sortWorkspaceEntries(entries: List<WorkspaceEntry>): List<WorkspaceEntry> {
        val childrenByParent = entries.groupBy { entry -> entry.path.substringBeforeLast('/', "") }
        val siblingOrder = compareByDescending<WorkspaceEntry> { it.isDirectory }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            .thenBy { it.name }
        return buildList(entries.size) {
            fun appendChildren(parentPath: String) {
                childrenByParent[parentPath].orEmpty().sortedWith(siblingOrder).forEach { entry ->
                    add(entry)
                    appendChildren(entry.path)
                }
            }
            appendChildren("")
        }
    }

    private fun isClaudeRuntimeMetadata(relativePath: String): Boolean {
        return relativePath == ".claude" ||
            relativePath == ".claude.json" ||
            relativePath.startsWith(".claude/")
    }

    private fun safeWorkspaceFile(project: Project, relativePath: String): File? {
        if (relativePath.isBlank() || isClaudeRuntimeMetadata(relativePath)) return null
        val root = projectWorkspaceRoot(project).canonicalFile
        var cursor = root
        for (segment in relativePath.replace('\\', '/').split('/')) {
            if (segment.isBlank() || segment == "." || segment == "..") return null
            cursor = File(cursor, segment)
            if (Files.isSymbolicLink(cursor.toPath())) return null
        }
        val canonical = runCatching { cursor.canonicalFile }.getOrNull() ?: return null
        return canonical.takeIf { it.toPath().startsWith(root.toPath()) && it.isFile }
    }

    private fun fingerprint(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    // ---- Manual file management (Files tab) ----

    /** Resolves a workspace path (file or folder) inside the project root, rejecting symlinks and traversal. */
    private fun safeWorkspacePath(project: Project, relativePath: String): File? {
        val root = projectWorkspaceRoot(project).canonicalFile
        val clean = relativePath.replace('\\', '/').trim('/')
        if (clean.isBlank()) return root
        if (isClaudeRuntimeMetadata(clean)) return null
        var cursor = root
        for (segment in clean.split('/')) {
            if (segment.isBlank() || segment == "." || segment == "..") return null
            cursor = File(cursor, segment)
            if (Files.isSymbolicLink(cursor.toPath())) return null
        }
        val canonical = runCatching { cursor.canonicalFile }.getOrNull() ?: return null
        return canonical.takeIf { it.toPath().startsWith(root.toPath()) }
    }

    private fun isValidEntryName(name: String): Boolean =
        name.isNotBlank() && name != "." && name != ".." && name.length <= 255 &&
            name.none { it == '/' || it == '\\' || it == '\u0000' } &&
            !isClaudeRuntimeMetadata(name)

    private fun fileOpsBlocked(): Boolean {
        val current = _state.value
        val busy = current.isRunning || current.projectTerminalRunning || current.androidBuildRunning ||
            current.projectExportRunning
        if (busy) _state.update { it.copy(toastMessage = str(R.string.fm_busy)) }
        return busy
    }

    private fun parentPathOf(path: String): String = path.trim('/').substringBeforeLast('/', "")

    private fun childPath(parent: String, name: String): String =
        parent.trim('/').let { if (it.isBlank()) name else "$it/$name" }

    /** Reloads one folder after a change; drops stale entries under a removed path first. */
    private fun reloadWorkspaceFolder(project: Project, parent: String, removedPath: String? = null) {
        invalidateFolderMetadata(project.id, listOfNotNull(parent, removedPath))
        if (removedPath != null) {
            _state.update { current ->
                current.copy(
                    workspaceFiles = current.workspaceFiles.filterNot {
                        it.path == removedPath || it.path.startsWith("$removedPath/")
                    },
                )
            }
        }
        loadProjectDirectory(parent)
        if (parent.isNotBlank()) {
            val grandParent = parentPathOf(parent)
            invalidateFolderMetadata(project.id, listOf(grandParent))
            loadProjectDirectory(grandParent)
        }
    }

    private fun runFileOperation(
        project: Project,
        reloadParent: String,
        removedPath: String? = null,
        operation: () -> String,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching(operation) }
            if (_state.value.activeProject?.id != project.id) return@launch
            result
                .onSuccess { message -> _state.update { it.copy(toastMessage = message) } }
                .onFailure { error ->
                    _state.update {
                        it.copy(toastMessage = str(R.string.fm_failed, error.message ?: str(R.string.vm_unknown_error)))
                    }
                }
            reloadWorkspaceFolder(project, reloadParent, removedPath.takeIf { result.isSuccess })
        }
    }

    fun createWorkspaceEntry(parentPath: String, name: String, isDirectory: Boolean) {
        val project = _state.value.activeProject ?: return
        val trimmed = name.trim()
        if (!isValidEntryName(trimmed)) {
            _state.update { it.copy(toastMessage = str(R.string.fm_invalid_name)) }
            return
        }
        if (fileOpsBlocked()) return
        runFileOperation(project, parentPath) {
            val parent = safeWorkspacePath(project, parentPath)?.takeIf(File::isDirectory)
                ?: error(str(R.string.fm_protected))
            val target = File(parent, trimmed)
            check(!target.exists()) { str(R.string.fm_exists, trimmed) }
            val created = if (isDirectory) target.mkdir() else target.createNewFile()
            check(created) { str(R.string.fm_protected) }
            str(R.string.fm_created, trimmed)
        }
    }

    fun renameWorkspaceEntry(path: String, newName: String) {
        val project = _state.value.activeProject ?: return
        val trimmed = newName.trim()
        if (!isValidEntryName(trimmed)) {
            _state.update { it.copy(toastMessage = str(R.string.fm_invalid_name)) }
            return
        }
        if (trimmed == path.substringAfterLast('/')) return
        if (fileOpsBlocked()) return
        val parentPath = parentPathOf(path)
        runFileOperation(project, parentPath, removedPath = path) {
            val source = safeWorkspacePath(project, path)?.takeIf { it.exists() && path.isNotBlank() }
                ?: error(str(R.string.fm_protected))
            val target = File(source.parentFile, trimmed)
            // Allow case-only renames on case-insensitive storage.
            check(!target.exists() || target.canonicalPath.equals(source.canonicalPath, ignoreCase = true)) {
                str(R.string.fm_exists, trimmed)
            }
            Files.move(source.toPath(), target.toPath())
            str(R.string.fm_renamed, trimmed)
        }
    }

    fun deleteWorkspaceEntry(path: String) {
        val project = _state.value.activeProject ?: return
        if (path.isBlank() || fileOpsBlocked()) return
        val name = path.substringAfterLast('/')
        runFileOperation(project, parentPathOf(path), removedPath = path) {
            val target = safeWorkspacePath(project, path)?.takeIf(File::exists) ?: error(str(R.string.fm_protected))
            check(target != projectWorkspaceRoot(project).canonicalFile) { str(R.string.fm_protected) }
            // deleteRecursively does not follow symlinks out of the folder; it deletes the link itself.
            check(target.deleteRecursively()) { str(R.string.fm_protected) }
            str(R.string.fm_deleted, name)
        }
    }

    fun uploadToWorkspace(parentPath: String, uris: List<Uri>) {
        val project = _state.value.activeProject ?: return
        if (uris.isEmpty() || fileOpsBlocked()) return
        val resolver = getApplication<Application>().contentResolver
        runFileOperation(project, parentPath) {
            val parent = safeWorkspacePath(project, parentPath)?.takeIf(File::isDirectory)
                ?: error(str(R.string.fm_protected))
            var uploaded = 0
            uris.forEach { uri ->
                var displayName = "upload"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }
                            ?.let { displayName = cursor.getString(it) ?: displayName }
                    }
                }
                val safeName = sanitizeAttachmentName(displayName)
                val stem = safeName.substringBeforeLast('.', safeName)
                val extension = safeName.substringAfterLast('.', "").let { if (it.isBlank()) "" else ".$it" }
                var destination = File(parent, safeName)
                var suffix = 2
                while (destination.exists()) destination = File(parent, "$stem-${suffix++}$extension")
                var copied = 0L
                // Uploads stream straight to disk, so the only real limit is free storage.
                val uploadLimit = (parent.usableSpace * 8L / 10L).coerceAtMost(MAX_UPLOAD_BYTES)
                val uploadLimitText = android.text.format.Formatter.formatShortFileSize(getApplication(), uploadLimit)
                try {
                    resolver.openInputStream(uri)?.buffered()?.use { input ->
                        destination.outputStream().buffered().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                copied += count
                                check(copied <= uploadLimit) { str(R.string.fm_too_large, displayName, uploadLimitText) }
                                output.write(buffer, 0, count)
                            }
                        }
                    } ?: error(str(R.string.vm_read_named_failed, displayName))
                } catch (error: Throwable) {
                    destination.delete()
                    throw error
                }
                uploaded++
            }
            AppStrings.context(getApplication()).resources.getQuantityString(R.plurals.fm_uploaded, uploaded, uploaded)
        }
    }

    internal fun reaTarget(path: String): com.jarves.mh.network.ReaTarget? {
        val project = _state.value.activeProject ?: return null
        val file = safeWorkspaceFile(project, path) ?: return null
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        return com.jarves.mh.network.ReaTarget(uri, file.name)
    }

    fun shareWorkspaceFile(path: String) {
        val project = _state.value.activeProject ?: return
        runCatching {
            val file = safeWorkspaceFile(project, path) ?: error(str(R.string.fm_protected))
            val app = getApplication<Application>()
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            val mimeType = android.webkit.MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(file.extension.lowercase())
                ?: "application/octet-stream"
            app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }, str(R.string.fm_share_title, file.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { error ->
            _state.update { it.copy(toastMessage = str(R.string.fm_failed, error.message ?: str(R.string.vm_unknown_error))) }
        }
    }

    fun saveWorkspaceFileCopy(path: String, destination: Uri) {
        val project = _state.value.activeProject ?: return
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = safeWorkspaceFile(project, path) ?: error(str(R.string.fm_protected))
                    resolver.openOutputStream(destination, "wt")?.use { output ->
                        file.inputStream().buffered().use { it.copyTo(output) }
                    } ?: error(str(R.string.fm_protected))
                    file.name
                }
            }
            _state.update {
                it.copy(
                    toastMessage = result.fold(
                        onSuccess = { name -> str(R.string.fm_saved_copy, name) },
                        onFailure = { error -> str(R.string.fm_failed, error.message ?: str(R.string.vm_unknown_error)) },
                    ),
                )
            }
        }
    }

    fun addChatAttachments(uris: List<Uri>) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        if (uris.isEmpty()) return
        val remaining = (MAX_ATTACHMENTS_PER_MESSAGE - current.pendingAttachments.size).coerceAtLeast(0)
        if (remaining == 0) {
            _state.update { it.copy(toastMessage = str(R.string.vm_max_attachments, MAX_ATTACHMENTS_PER_MESSAGE)) }
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val added = mutableListOf<ChatAttachment>()
                val errors = mutableListOf<String>()
                uris.take(remaining).forEach { uri ->
                    runCatching { copyChatAttachment(project, chatId, uri) }
                        .onSuccess(added::add)
                        .onFailure { errors += (it.message ?: str(R.string.vm_attach_failed)) }
                }
                added to errors
            }
            val (added, errors) = result
            _state.update { state ->
                state.copy(
                    pendingAttachments = state.pendingAttachments + added,
                    toastMessage = errors.firstOrNull() ?: if (uris.size > remaining) plural(R.plurals.vm_more_files_can_be_added, remaining, remaining) else null,
                )
            }
            if (added.isNotEmpty()) {
                persistPendingAttachments()
                refreshProjectFiles()
            }
        }
    }

    fun addRecordedAudioAttachment(audioFile: File) {
        val current = _state.value
        val project = current.activeProject
        val chatId = current.activeChatId
        if (project == null || chatId == null || !audioFile.isFile || audioFile.length() <= 0L) {
            runCatching { audioFile.delete() }
            return
        }
        if (current.pendingAttachments.size >= MAX_ATTACHMENTS_PER_MESSAGE) {
            runCatching { audioFile.delete() }
            _state.update { it.copy(toastMessage = str(R.string.vm_max_attachments, MAX_ATTACHMENTS_PER_MESSAGE)) }
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
                    val displayName = "voice_$stamp.m4a"
                    audioFile.inputStream().buffered().use { input ->
                        saveAttachmentStream(project, chatId, displayName, "audio/mp4", input, unlimitedSize = true)
                    }
                }.also {
                    runCatching { audioFile.delete() }
                }
            }
            result.onSuccess { attachment ->
                _state.update { state ->
                    state.copy(
                        pendingAttachments = state.pendingAttachments + attachment,
                        toastMessage = str(R.string.voice_attached),
                    )
                }
                persistPendingAttachments()
                refreshProjectFiles()
                preTranscribeAudioAttachment(project, attachment)
            }.onFailure { error ->
                _state.update { it.copy(toastMessage = error.message ?: str(R.string.voice_failed)) }
            }
        }
    }

    private fun persistPendingAttachments() {
        val current = _state.value
        val projectId = current.activeProject?.id ?: return
        val chatId = current.activeChatId ?: return
        preferences.savePendingAttachments(projectId, chatId, current.pendingAttachments)
    }

    fun movePendingAttachment(attachmentId: String, delta: Int) {
        _state.update { state ->
            val list = state.pendingAttachments.toMutableList()
            val idx = list.indexOfFirst { it.id == attachmentId }
            val target = idx + delta
            if (idx < 0 || target !in list.indices) return@update state
            val item = list.removeAt(idx)
            list.add(target, item)
            state.copy(pendingAttachments = list)
        }
        persistPendingAttachments()
    }

    fun deliverNotebookTextToChat(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _state.update { state ->
            val prev = state.pendingSharedPrompt?.trim().orEmpty()
            val merged = if (prev.isEmpty()) clean else "$prev\n$clean"
            state.copy(pendingSharedPrompt = merged)
        }
    }

    fun moveQueuedFollowUpToNotebook(id: String) {
        val selected = pendingFollowUps.firstOrNull { it.id == id } ?: return
        val project = _state.value.projects.firstOrNull { it.id == selected.projectId }
            ?: _state.value.activeProject
        val app = getApplication<Application>()
        viewModelScope.launch {
            val savedFolder = withContext(Dispatchers.IO) {
                val resolvedFiles = selected.attachments.mapNotNull { att ->
                    val root = project?.let { runCatching { projectWorkspaceRoot(it) }.getOrNull() } ?: return@mapNotNull null
                    val file = runCatching { File(root, att.relativePath).canonicalFile }.getOrNull() ?: return@mapNotNull null
                    if (file.isFile) file to att.displayName else null
                }
                val noteBody = if (VoiceNoteTranscriber.isPlaceholderPrompt(selected.prompt) && !selected.voiceSummary.isNullOrBlank()) {
                    selected.voiceSummary
                } else {
                    selected.prompt
                }
                saveQueuedFollowUpToNotebook(app, noteBody, resolvedFiles)
            }
            pendingFollowUps.remove(selected)
            persistQueuedFollowUps()
            _state.update {
                it.copy(
                    queuedFollowUps = pendingFollowUps.toList(),
                    toastMessage = "Saved to Notebook ($savedFolder) — tap Go to bring back",
                )
            }
        }
    }

    fun addNotebookFilesToPending(files: List<File>) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        if (files.isEmpty()) return
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) {
                files.mapNotNull { file ->
                    if (!file.isFile || file.length() <= 0L) return@mapNotNull null
                    runCatching {
                        val ext = file.extension.lowercase(java.util.Locale.US)
                        val mime = when (ext) {
                            "jpg", "jpeg" -> "image/jpeg"
                            "png" -> "image/png"
                            "webp" -> "image/webp"
                            "mp4", "mov", "mkv", "webm" -> "video/mp4"
                            "m4a", "mp3", "wav", "ogg", "aac" -> "audio/mp4"
                            else -> "application/octet-stream"
                        }
                        val att = file.inputStream().buffered().use { input ->
                            saveAttachmentStream(project, chatId, file.name, mime, input, unlimitedSize = true)
                        }
                        // Keep the original Notebook file safe until the user explicitly deletes it.
                        att
                    }.getOrNull()
                }
            }
            if (added.isNotEmpty()) {
                _state.update { state ->
                    state.copy(
                        pendingAttachments = state.pendingAttachments + added,
                        toastMessage = "Added ${added.size} item(s) to chat (kept safe in Notebook)",
                    )
                }
                persistPendingAttachments()
                refreshProjectFiles()
            }
        }
    }

    fun removePendingAttachment(attachmentId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val attachment = current.pendingAttachments.firstOrNull { it.id == attachmentId } ?: return
        _state.update { it.copy(pendingAttachments = it.pendingAttachments.filterNot { item -> item.id == attachmentId }) }
        persistPendingAttachments()
        viewModelScope.launch(Dispatchers.IO) {
            val root = projectWorkspaceRoot(project)
            val file = File(root, attachment.relativePath).canonicalFile
            if (file.toPath().startsWith(root.canonicalFile.toPath())) file.delete()
        }
    }

    fun openChatAttachment(attachment: ChatAttachment) {
        val project = _state.value.activeProject ?: return
        runCatching {
            val root = projectWorkspaceRoot(project).canonicalFile
            val file = File(root, attachment.relativePath).canonicalFile
            require(file.isFile && file.toPath().startsWith(root.toPath())) { str(R.string.vm_attachment_unavailable) }
            val app = getApplication<Application>()
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, attachment.mimeType.ifBlank { "application/octet-stream" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }.onFailure { error ->
            _state.update { it.copy(toastMessage = error.message ?: str(R.string.vm_no_app_for_attachment)) }
        }
    }

    fun cropChatAttachment(
        attachment: ChatAttachment,
        cropRect: NormalizedCropRect,
        replacePending: Boolean,
        onComplete: (ChatAttachment?) -> Unit = {},
    ) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        if (!replacePending && current.pendingAttachments.size >= MAX_ATTACHMENTS_PER_MESSAGE) {
            _state.update { it.copy(toastMessage = str(R.string.vm_max_attachments, MAX_ATTACHMENTS_PER_MESSAGE)) }
            onComplete(null)
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val root = projectWorkspaceRoot(project).canonicalFile
                    val sourceFile = File(root, attachment.relativePath).canonicalFile
                    require(sourceFile.isFile && sourceFile.toPath().startsWith(root.toPath())) {
                        str(R.string.vm_attachment_unavailable)
                    }
                    val decoded = ImageDecoder.decodeBitmap(ImageDecoder.createSource(sourceFile)) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                    val pixels = cropRect.toPixelBounds(decoded.width, decoded.height)
                    val cropped = Bitmap.createBitmap(
                        decoded,
                        pixels.left,
                        pixels.top,
                        pixels.width,
                        pixels.height,
                    )
                    val sourceExt = attachment.displayName.substringAfterLast('.', "").lowercase(java.util.Locale.US)
                    val useJpeg = sourceExt in setOf("jpg", "jpeg") ||
                        attachment.mimeType.equals("image/jpeg", ignoreCase = true)
                    val ext = if (useJpeg) "jpg" else "png"
                    val outMime = if (useJpeg) "image/jpeg" else "image/png"
                    val format = if (useJpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                    val quality = if (useJpeg) 92 else 100
                    val baseName = attachment.displayName.substringBeforeLast('.', attachment.displayName)
                        .removeSuffix("-crop")
                        .ifBlank { "image" }
                    val outName = "$baseName-crop.$ext"
                    val buffer = java.io.ByteArrayOutputStream()
                    try {
                        cropped.compress(format, quality, buffer)
                    } finally {
                        if (cropped !== decoded) cropped.recycle()
                        decoded.recycle()
                    }
                    val saved = buffer.toByteArray().inputStream().use { input ->
                        saveAttachmentStream(project, chatId, outName, outMime, input)
                    }
                    if (replacePending) {
                        val oldFile = File(root, attachment.relativePath).canonicalFile
                        if (oldFile != File(root, saved.relativePath).canonicalFile &&
                            oldFile.toPath().startsWith(root.toPath())
                        ) {
                            oldFile.delete()
                        }
                    }
                    saved
                }
            }
            result.onSuccess { croppedAttachment ->
                _state.update { state ->
                    val updatedPending = if (replacePending) {
                        state.pendingAttachments.map { item ->
                            if (item.id == attachment.id) croppedAttachment else item
                        }
                    } else {
                        (state.pendingAttachments + croppedAttachment).take(MAX_ATTACHMENTS_PER_MESSAGE)
                    }
                    state.copy(
                        pendingAttachments = updatedPending,
                        toastMessage = str(
                            if (replacePending) R.string.crop_replaced_toast else R.string.crop_attached_toast,
                        ),
                    )
                }
                refreshProjectFiles()
                onComplete(croppedAttachment)
            }.onFailure { error ->
                _state.update {
                    it.copy(toastMessage = error.message ?: str(R.string.crop_failed_toast))
                }
                onComplete(null)
            }
        }
    }

    fun saveChatAttachmentCopy(attachment: ChatAttachment, destinationUri: Uri) {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val root = projectWorkspaceRoot(project).canonicalFile
                    val sourceFile = File(root, attachment.relativePath).canonicalFile
                    require(sourceFile.isFile && sourceFile.toPath().startsWith(root.toPath())) {
                        str(R.string.vm_attachment_unavailable)
                    }
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(destinationUri, "wt")?.buffered()?.use { output ->
                        sourceFile.inputStream().buffered().use { input ->
                            input.copyTo(output)
                        }
                    } ?: error(str(R.string.vm_attach_failed))
                }
            }
            result.onSuccess {
                _state.update { it.copy(toastMessage = str(R.string.crop_saved_toast)) }
            }.onFailure { error ->
                _state.update { it.copy(toastMessage = error.message ?: str(R.string.crop_failed_toast)) }
            }
        }
    }

    fun createSavedFolder(name: String) {
        val project = _state.value.activeProject ?: return
        val normalized = normalizeSavedFolderName(name) ?: return
        val updated = mergeSavedFolders(_state.value.savedFolders, normalized)
        preferences.saveSavedFolders(updated, project.id)
        _state.update { it.copy(savedFolders = updated) }
    }

    fun createPinnedChatFolder(name: String) {
        val project = _state.value.activeProject ?: return
        val normalized = normalizeSavedFolderName(name) ?: return
        val updated = mergeSavedFolders(_state.value.pinnedChatFolders, normalized)
        preferences.savePinnedChatFolders(updated, project.id)
        _state.update { it.copy(pinnedChatFolders = updated) }
    }

    fun pinChatToFolder(chatId: String, folderName: String?) {
        val current = _state.value
        val project = current.activeProject ?: return
        val normalized = folderName?.let(::normalizeSavedFolderName)
        val updatedFolders = if (normalized != null) {
            mergeSavedFolders(current.pinnedChatFolders, normalized)
        } else {
            current.pinnedChatFolders
        }
        val canonicalFolder = normalized?.let { target ->
            updatedFolders.firstOrNull { it.equals(target, ignoreCase = true) } ?: target
        }
        if (normalized != null) preferences.savePinnedChatFolders(updatedFolders, project.id)
        val updatedChats = current.projectChats.map { chat ->
            if (chat.id == chatId) chat.copy(isPinned = true, pinFolder = canonicalFolder) else chat
        }
        preferences.saveProjectChats(project.id, updatedChats)
        _state.update { it.copy(projectChats = updatedChats, pinnedChatFolders = updatedFolders) }
    }

    fun unpinChat(chatId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val updatedChats = current.projectChats.map { chat ->
            if (chat.id == chatId) chat.copy(isPinned = false, pinFolder = null) else chat
        }
        preferences.saveProjectChats(project.id, updatedChats)
        _state.update { it.copy(projectChats = updatedChats) }
    }

    fun renameProjectChat(chatId: String, newTitle: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val clean = newTitle.replace(Regex("\\s+"), " ").trim().take(80)
        if (clean.isEmpty()) return
        val updatedChats = current.projectChats.map { chat ->
            if (chat.id == chatId) chat.copy(title = clean, isCustomTitle = true) else chat
        }
        preferences.saveProjectChats(project.id, updatedChats)
        _state.update { it.copy(projectChats = updatedChats, toastMessage = "Chat renamed") }
    }

    fun moveProjectChatToFolder(chatId: String, folderName: String?) {
        val current = _state.value
        val project = current.activeProject ?: return
        val normalized = folderName?.let(::normalizeSavedFolderName)
        val updatedFolders = if (normalized != null) {
            mergeSavedFolders(current.pinnedChatFolders, normalized)
        } else {
            current.pinnedChatFolders
        }
        val canonicalFolder = normalized?.let { target ->
            updatedFolders.firstOrNull { it.equals(target, ignoreCase = true) } ?: target
        }
        if (normalized != null) preferences.savePinnedChatFolders(updatedFolders, project.id)
        val updatedChats = current.projectChats.map { chat ->
            if (chat.id == chatId) chat.copy(pinFolder = canonicalFolder) else chat
        }
        preferences.saveProjectChats(project.id, updatedChats)
        val toast = if (canonicalFolder != null) "Moved to $canonicalFolder" else "Removed from folder"
        _state.update {
            it.copy(
                projectChats = updatedChats,
                pinnedChatFolders = updatedFolders,
                toastMessage = toast,
            )
        }
    }

    fun pinMessageToFolder(messageId: String, folderName: String?) {
        val normalized = folderName?.let(::normalizeSavedFolderName)
        val current = _state.value
        val project = current.activeProject ?: return
        val updatedFolders = if (normalized != null) {
            mergeSavedFolders(current.pinnedChatFolders, normalized)
        } else {
            current.pinnedChatFolders
        }
        val canonicalFolder = normalized?.let { target ->
            updatedFolders.firstOrNull { it.equals(target, ignoreCase = true) } ?: target
        }
        if (normalized != null) preferences.savePinnedChatFolders(updatedFolders, project.id)
        var changed = false
        _state.update { state ->
            val updatedMessages = state.messages.map { message ->
                if (message.id == messageId) {
                    changed = true
                    message.copy(isPinned = true, pinFolder = canonicalFolder)
                } else message
            }
            val label = canonicalFolder ?: str(R.string.chat_pin_folder_general)
            state.copy(
                pinnedChatFolders = updatedFolders,
                messages = if (changed) updatedMessages else state.messages,
                toastMessage = if (changed) str(R.string.chat_message_pinned_to, label) else state.toastMessage,
            )
        }
        if (changed) {
            persistMessages()
            val savedMsg = _state.value.messages.firstOrNull { it.id == messageId }
            val activeProject = _state.value.activeProject
            if (savedMsg != null && activeProject != null) {
                deleteMessageFromProjectFolders(activeProject, messageId, listOf("bookmarks/Pin", "pinned"))
                writeMessageToProjectFolder(activeProject, "bookmarks/Pin", canonicalFolder ?: "General", savedMsg)
            }
        }
    }

    private fun deleteMessageFromProjectFolders(
        project: Project,
        messageId: String,
        bucketPaths: List<String>,
    ) {
        val suffix = "-${messageId.take(6)}.md"
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val root = projectWorkspaceRoot(project).canonicalFile
                var deletedAny = false
                for (bucket in bucketPaths) {
                    val bucketDir = File(root, bucket)
                    if (!bucketDir.exists()) continue
                    val canonicalBucket = bucketDir.canonicalFile
                    if (!canonicalBucket.toPath().startsWith(root.toPath())) continue
                    val toDelete = canonicalBucket.walkBottomUp().filter { f ->
                        f.isFile && f.name.endsWith(suffix)
                    }.toList()
                    toDelete.forEach { file ->
                        if (file.delete()) deletedAny = true
                    }
                    // Prune empty subfolders while keeping top-level bucket structure tidy
                    canonicalBucket.walkBottomUp().forEach { dir ->
                        if (dir.isDirectory && dir != canonicalBucket && dir.listFiles().isNullOrEmpty()) {
                            dir.delete()
                        }
                    }
                    if (canonicalBucket.isDirectory && canonicalBucket != root && canonicalBucket.listFiles().isNullOrEmpty()) {
                        canonicalBucket.delete()
                    }
                }
                if (deletedAny) refreshProjectFiles()
            }
        }
    }

    private fun writeMessageToProjectFolder(
        project: Project,
        bucket: String,
        folderPath: String,
        message: ChatMessage,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val root = projectWorkspaceRoot(project).canonicalFile
                val safeSegments = folderPath.split('/')
                    .map { it.trim().replace(Regex("[^A-Za-z0-9._ -]"), "_").trim('.') }
                    .filter { it.isNotBlank() && it != "." && it != ".." }
                    .ifEmpty { listOf("General") }
                var targetDir = File(root, bucket)
                safeSegments.forEach { seg -> targetDir = File(targetDir, seg) }
                targetDir.mkdirs()
                val canonicalDir = targetDir.canonicalFile
                if (!canonicalDir.toPath().startsWith(root.toPath())) return@runCatching
                val titleSnippet = message.text.lineSequence().firstOrNull().orEmpty()
                    .replace(Regex("[^A-Za-z0-9._ -]"), "_")
                    .trim()
                    .take(32)
                    .ifBlank { "message" }
                val file = File(canonicalDir, "${titleSnippet}-${message.id.take(6)}.md")
                val body = buildString {
                    appendLine("# ${if (message.fromUser) "User" else "Assistant"}")
                    appendLine()
                    if (message.text.isNotBlank()) appendLine(message.text)
                    if (message.attachments.isNotEmpty()) {
                        appendLine()
                        appendLine("## Attachments")
                        message.attachments.forEach { att ->
                            appendLine("- ${att.displayName} (`${att.relativePath}`)")
                        }
                    }
                }
                file.writeText(body)
            }
            refreshProjectFiles()
        }
    }

    fun unpinMessage(messageId: String) {
        var changed = false
        _state.update { state ->
            val updatedMessages = state.messages.map { message ->
                if (message.id == messageId) {
                    changed = true
                    message.copy(isPinned = false, pinFolder = null)
                } else message
            }
            state.copy(
                messages = if (changed) updatedMessages else state.messages,
                toastMessage = if (changed) str(R.string.chat_message_unpinned) else state.toastMessage,
            )
        }
        if (changed) {
            persistMessages()
            _state.value.activeProject?.let { project ->
                deleteMessageFromProjectFolders(project, messageId, listOf("bookmarks/Pin", "pinned"))
            }
        }
    }

    fun saveChatGptApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) return
        vault.put(ProviderKind.OPENAI.name, trimmed)
        val profile = ProviderProfile(
            kind = ProviderKind.OPENAI,
            baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
            model = _state.value.provider.takeIf { it.kind == ProviderKind.OPENAI }?.model ?: ProviderKind.OPENAI.defaultModel,
            hasSecret = true,
        )
        preferences.saveProvider(profile, AgentKind.CHATGPT)
        _state.update {
            it.copy(
                agentKind = AgentKind.CHATGPT,
                provider = profile,
                toastMessage = str(R.string.chatgpt_connected),
            )
        }
    }

    fun renamePinnedChatFolder(oldName: String, newName: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val normalized = normalizeSavedFolderName(newName) ?: return
        if (current.pinnedChatFolders.any { it.equals(normalized, ignoreCase = true) && !it.equals(oldName, ignoreCase = true) }) {
            return
        }
        val updatedFolders = current.pinnedChatFolders.map {
            if (it.equals(oldName, ignoreCase = true)) normalized else it
        }.let { list ->
            if (list.none { it.equals(normalized, ignoreCase = true) }) list + normalized else list
        }
        preferences.savePinnedChatFolders(updatedFolders, project.id)
        val updatedActiveChats = current.projectChats.map { chat ->
            if (chat.pinFolder.equals(oldName, ignoreCase = true)) chat.copy(pinFolder = normalized) else chat
        }
        preferences.saveProjectChats(project.id, updatedActiveChats)
        val updatedMessages = current.messages.map { msg ->
            if (msg.pinFolder.equals(oldName, ignoreCase = true)) msg.copy(pinFolder = normalized) else msg
        }
        val messagesChanged = updatedMessages != current.messages
        _state.update {
            it.copy(
                pinnedChatFolders = updatedFolders,
                projectChats = updatedActiveChats,
                messages = if (messagesChanged) updatedMessages else it.messages,
            )
        }
        if (messagesChanged) persistMessages()
    }

    fun deletePinnedChatFolder(folderName: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val remaining = current.pinnedChatFolders.filterNot { it.equals(folderName, ignoreCase = true) }
        preferences.savePinnedChatFolders(remaining, project.id)
        val updatedActiveChats = current.projectChats.map { chat ->
            if (chat.pinFolder.equals(folderName, ignoreCase = true)) chat.copy(pinFolder = null) else chat
        }
        preferences.saveProjectChats(project.id, updatedActiveChats)
        val updatedMessages = current.messages.map { msg ->
            if (msg.pinFolder.equals(folderName, ignoreCase = true)) msg.copy(pinFolder = null) else msg
        }
        val messagesChanged = updatedMessages != current.messages
        _state.update {
            it.copy(
                pinnedChatFolders = remaining,
                projectChats = updatedActiveChats,
                messages = if (messagesChanged) updatedMessages else it.messages,
            )
        }
        if (messagesChanged) persistMessages()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val activeChatId = current.activeChatId
                updatedActiveChats.filter { it.id != activeChatId }.forEach { chat ->
                    val msgs = preferences.loadMessages(project.id, chat.id)
                    if (msgs.any { it.pinFolder.equals(folderName, ignoreCase = true) }) {
                        preferences.saveMessages(
                            project.id,
                            chat.id,
                            msgs.map { if (it.pinFolder.equals(folderName, ignoreCase = true)) it.copy(pinFolder = null) else it },
                        )
                    }
                }
                val root = projectWorkspaceRoot(project).canonicalFile
                val safeSegments = folderName.split('/')
                    .map { it.trim().replace(Regex("[^A-Za-z0-9._ -]"), "_").trim('.') }
                    .filter { it.isNotBlank() && it != "." && it != ".." }
                if (safeSegments.isNotEmpty()) {
                    listOf("bookmarks/Pin", "pinned").forEach { bucket ->
                        val bucketRoot = File(root, bucket).canonicalFile
                        var targetDir = bucketRoot
                        safeSegments.forEach { seg -> targetDir = File(targetDir, seg) }
                        val canonicalDir = targetDir.canonicalFile
                        if (canonicalDir != bucketRoot &&
                            canonicalDir.toPath().startsWith(bucketRoot.toPath()) &&
                            canonicalDir.exists()
                        ) {
                            canonicalDir.deleteRecursively()
                        }
                    }
                    refreshProjectFiles()
                }
            }
        }
    }

    fun saveMessageToFolder(messageId: String, folderName: String) {
        val project = _state.value.activeProject ?: return
        val normalized = normalizeSavedFolderName(folderName) ?: str(R.string.saved_folder_default)
        val updatedFolders = mergeSavedFolders(_state.value.savedFolders, normalized)
        val canonicalFolder = updatedFolders.firstOrNull { it.equals(normalized, ignoreCase = true) } ?: normalized
        preferences.saveSavedFolders(updatedFolders, project.id)
        var changed = false
        _state.update { state ->
            val updatedMessages = state.messages.map { message ->
                if (message.id == messageId) {
                    changed = true
                    message.copy(isSaved = true, savedFolder = canonicalFolder)
                } else {
                    message
                }
            }
            state.copy(
                savedFolders = updatedFolders,
                messages = if (changed) updatedMessages else state.messages,
                toastMessage = if (changed) str(R.string.saved_folder_saved_to, canonicalFolder) else state.toastMessage,
            )
        }
        if (changed) {
            persistMessages()
            refreshSavedMessagesInProject()
            val savedMsg = _state.value.messages.firstOrNull { it.id == messageId }
            val activeProject = _state.value.activeProject
            if (savedMsg != null && activeProject != null) {
                deleteMessageFromProjectFolders(activeProject, messageId, listOf("bookmarks/Bookmark"))
                writeMessageToProjectFolder(activeProject, "bookmarks/Bookmark", canonicalFolder, savedMsg)
            }
        }
    }

    fun removeMessageFromSaved(chatId: String, messageId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        deleteMessageFromProjectFolders(project, messageId, listOf("bookmarks/Bookmark", "bookmarks"))
        if (current.activeChatId == chatId) {
            _state.update { state ->
                state.copy(
                    messages = state.messages.map { message ->
                        if (message.id == messageId) message.copy(isSaved = false, savedFolder = null) else message
                    },
                    toastMessage = str(R.string.chat_message_unsaved),
                )
            }
            persistMessages()
            refreshSavedMessagesInProject()
            return
        }
        runningSessions[chatKey(project.id, chatId)]?.let { snapshot ->
            val updated = snapshot.copy(
                messages = snapshot.messages.map { message ->
                    if (message.id == messageId) message.copy(isSaved = false, savedFolder = null) else message
                },
            )
            runningSessions[chatKey(project.id, chatId)] = updated
            persistBackgroundSnapshot(updated)
            _state.update { it.copy(toastMessage = str(R.string.chat_message_unsaved)) }
            refreshSavedMessagesInProject()
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val loaded = preferences.loadMessages(project.id, chatId)
                val updated = loaded.map { message ->
                    if (message.id == messageId) message.copy(isSaved = false, savedFolder = null) else message
                }
                preferences.saveMessages(project.id, chatId, updated)
            }
            _state.update { it.copy(toastMessage = str(R.string.chat_message_unsaved)) }
            refreshSavedMessagesInProject()
        }
    }

    fun deleteSavedFolder(folderName: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val remaining = current.savedFolders.filterNot { it.equals(folderName, ignoreCase = true) }
        preferences.saveSavedFolders(remaining, project.id)
        val clearedActive = current.messages.map { message ->
            if (message.savedFolder.equals(folderName, ignoreCase = true)) {
                message.copy(isSaved = false, savedFolder = null)
            } else {
                message
            }
        }
        _state.update {
            it.copy(
                savedFolders = remaining,
                messages = clearedActive,
                toastMessage = str(R.string.saved_folder_deleted),
            )
        }
        persistMessages()
        val activeChatId = current.activeChatId
        val projectBgIds = mutableSetOf<String>()
        runningSessions.entries.filter { it.value.projectId == project.id }.forEach { (k, snapshot) ->
            projectBgIds += snapshot.chatId
            val updated = snapshot.copy(
                messages = snapshot.messages.map { message ->
                    if (message.savedFolder.equals(folderName, ignoreCase = true)) {
                        message.copy(isSaved = false, savedFolder = null)
                    } else {
                        message
                    }
                },
            )
            runningSessions[k] = updated
            persistBackgroundSnapshot(updated)
        }
        val otherChats = current.projectChats.filter {
            it.id != activeChatId && it.id !in projectBgIds
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                otherChats.forEach { chat ->
                    val loaded = preferences.loadMessages(project.id, chat.id)
                    if (loaded.any { it.savedFolder.equals(folderName, ignoreCase = true) }) {
                        val updated = loaded.map { message ->
                            if (message.savedFolder.equals(folderName, ignoreCase = true)) {
                                message.copy(isSaved = false, savedFolder = null)
                            } else {
                                message
                            }
                        }
                        preferences.saveMessages(project.id, chat.id, updated)
                    }
                }
                val root = projectWorkspaceRoot(project).canonicalFile
                val safeSegments = folderName.split('/')
                    .map { it.trim().replace(Regex("[^A-Za-z0-9._ -]"), "_").trim('.') }
                    .filter { it.isNotBlank() && it != "." && it != ".." }
                if (safeSegments.isNotEmpty()) {
                    listOf("bookmarks/Bookmark", "bookmarks").forEach { bucket ->
                        val bucketRoot = File(root, bucket).canonicalFile
                        var targetDir = bucketRoot
                        safeSegments.forEach { seg -> targetDir = File(targetDir, seg) }
                        val canonicalDir = targetDir.canonicalFile
                        if (canonicalDir != bucketRoot &&
                            canonicalDir.toPath().startsWith(bucketRoot.toPath()) &&
                            canonicalDir.exists()
                        ) {
                            canonicalDir.deleteRecursively()
                        }
                    }
                    refreshProjectFiles()
                }
            }
            refreshSavedMessagesInProject()
        }
    }

    fun refreshSavedMessagesInProject() {
        val current = _state.value
        val project = current.activeProject ?: run {
            _state.update { it.copy(savedMessagesInProject = emptyList()) }
            return
        }
        val chats = current.projectChats
        val activeChatId = current.activeChatId
        val activeMessages = current.messages
        val bgSnapshotsByChat = runningSessions.values
            .filter { it.projectId == project.id }
            .associateBy { it.chatId }
        val defaultFolder = str(R.string.saved_folder_default)
        viewModelScope.launch {
            val collected = withContext(Dispatchers.IO) {
                val entries = mutableListOf<SavedMessageEntry>()
                chats.forEach { chat ->
                    val messages = when {
                        chat.id == activeChatId -> activeMessages
                        bgSnapshotsByChat.containsKey(chat.id) -> bgSnapshotsByChat.getValue(chat.id).messages
                        else -> preferences.loadMessages(project.id, chat.id)
                    }
                    messages.forEach { message ->
                        if (message.isSaved) {
                            entries += SavedMessageEntry(
                                chatId = chat.id,
                                chatTitle = chat.title,
                                message = message,
                                folderName = message.savedFolder?.takeIf(String::isNotBlank) ?: defaultFolder,
                            )
                        }
                    }
                }
                entries.sortedByDescending { it.message.createdAt.toEpochMilli() }
            }
            if (_state.value.activeProject?.id == project.id) {
                val mergedFolders = collected.fold(_state.value.savedFolders) { acc, entry ->
                    mergeSavedFolders(acc, entry.folderName)
                }
                if (mergedFolders != _state.value.savedFolders) {
                    preferences.saveSavedFolders(mergedFolders, project.id)
                }
                _state.update { it.copy(savedFolders = mergedFolders, savedMessagesInProject = collected) }
            }
        }
    }

    fun toggleMessageSaved(messageId: String) {
        val message = _state.value.messages.firstOrNull { it.id == messageId } ?: return
        val chatId = _state.value.activeChatId ?: return
        if (message.isSaved) {
            removeMessageFromSaved(chatId, messageId)
        } else {
            saveMessageToFolder(messageId, _state.value.savedFolders.firstOrNull() ?: str(R.string.saved_folder_default))
        }
    }

    fun editChatMessage(messageId: String, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        var updatedAny = false
        _state.update { state ->
            val updated = state.messages.map { m ->
                if (m.id == messageId && m.text != cleaned) {
                    updatedAny = true
                    m.copy(text = cleaned)
                } else m
            }
            if (!updatedAny) state else state.copy(messages = updated, toastMessage = "Message updated")
        }
        if (updatedAny) {
            persistMessages()
            syncActiveChatTitleFromMessages()
        }
    }

    fun deleteChatMessage(messageId: String) {
        var removed = false
        _state.update { state ->
            val updated = state.messages.filterNot { it.id == messageId }
            removed = updated.size != state.messages.size
            if (!removed) state else state.copy(messages = updated)
        }
        if (removed) {
            persistMessages()
            syncActiveChatTitleFromMessages()
            _state.value.activeProject?.let { project ->
                deleteMessageFromProjectFolders(project, messageId, listOf("bookmarks/Bookmark", "bookmarks/Pin", "bookmarks", "pinned"))
            }
            _state.update { it.copy(toastMessage = str(R.string.chat_message_deleted)) }
        }
    }

    fun reloadChatMessage(messageId: String) {
        val current = _state.value
        val project = current.activeProject ?: return
        val index = current.messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        val target = current.messages[index]
        val sourceUserMessage = if (target.fromUser) {
            target
        } else {
            current.messages.take(index).lastOrNull { it.fromUser }
        }
        if (sourceUserMessage == null) {
            _state.update { it.copy(toastMessage = str(R.string.chat_reload_unavailable)) }
            return
        }
        if (current.isRunning || current.androidBuildRunning) {
            _state.update { it.copy(toastMessage = str(R.string.chat_reload_wait_running)) }
            return
        }
        val isReloadHttpAgent = current.agentKind == AgentKind.FREE_LLM || current.agentKind == AgentKind.CHATGPT
        if (current.projectTerminalRunning && !isReloadHttpAgent) {
            _state.update { it.copy(toastMessage = str(R.string.an_wait_terminal_then_send)) }
            return
        }
        if (current.agentKind == AgentKind.ANTIGRAVITY &&
            current.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN
        ) {
            _state.update { it.copy(toastMessage = str(R.string.vm_antigravity_signin_before_task)) }
            return
        }
        if (current.agentKind == AgentKind.DEEPSEEK_HARNESS && current.provider.kind == ProviderKind.CLAUDE) {
            _state.update { it.copy(toastMessage = str(R.string.vm_dsh_claude_unsupported)) }
            return
        }
        if (!target.fromUser && target.text.isNotBlank()) {
            val tail = target.text.trimEnd().takeLast(600)
            val continuePrompt =
                "Continue exactly from where you stopped without repeating what you already wrote. " +
                    "End of previous output:\n\n$tail"
            startPrompt(
                project,
                continuePrompt,
                emptyList(),
                selectedSkill = null,
                alreadyAddedToTranscript = true,
                preservePendingAttachments = true,
            )
            return
        }
        val root = projectWorkspaceRoot(project).canonicalFile
        val existingAttachments = sourceUserMessage.attachments.filter { att ->
            runCatching {
                val f = File(root, att.relativePath).canonicalFile
                f.isFile && f.toPath().startsWith(root.toPath())
            }.getOrDefault(false)
        }
        val promptText = sourceUserMessage.text.trim()
        if (promptText.isBlank() && existingAttachments.isEmpty()) {
            _state.update { it.copy(toastMessage = str(R.string.chat_reload_unavailable)) }
            return
        }
        startPrompt(
            project,
            promptText,
            existingAttachments,
            selectedSkill = null,
            alreadyAddedToTranscript = true,
            preservePendingAttachments = true,
        )
    }

    fun consumePendingSharedPrompt() {
        _state.update { it.copy(pendingSharedPrompt = null) }
    }

    fun consumePendingChatGptShare() {
        _state.update {
            it.copy(
                pendingChatGptSharePrompt = null,
                pendingChatGptShareFilePath = null,
                pendingChatGptShareFileMime = null,
                pendingShareNavigateToChatGpt = false,
            )
        }
    }

    fun openStandaloneChatFromShortcut(chatId: String?) {
        val clean = chatId?.trim()?.takeIf { it.isNotEmpty() } ?: return
        _state.update { it.copy(pendingStandaloneChatId = clean) }
    }

    fun consumePendingStandaloneChatId() {
        _state.update { it.copy(pendingStandaloneChatId = null) }
    }

    fun dismissPendingShare() {
        stagedSharedFiles.forEach { runCatching { it.file.delete() } }
        stagedSharedFiles = emptyList()
        _state.update { it.copy(pendingShareChoice = null, pendingSharedPrompt = null) }
    }

    fun routePendingShareToProject(project: Project, chosenAgent: AgentKind?) {
        val choice = _state.value.pendingShareChoice ?: return
        if (chosenAgent != null && chosenAgent != _state.value.agentKind && !_state.value.isRunning) {
            selectAgent(chosenAgent)
        }
        _state.update { state ->
            state.copy(
                pendingShareChoice = null,
                pendingSharedPrompt = choice.text,
            )
        }
        openProject(project)
    }

    fun routePendingShareToChatGpt(chosenAgent: AgentKind?, targetChatId: String? = null) {
        val choice = _state.value.pendingShareChoice ?: return
        val app = getApplication<Application>()
        val cgptPrefs = app.getSharedPreferences("standalone_chatgpt_chats", android.content.Context.MODE_PRIVATE)
        cgptPrefs.edit().apply {
            if (chosenAgent != null) putString("selected_agent", chosenAgent.name)
            if (!targetChatId.isNullOrBlank()) putString("active_chat_id", targetChatId)
        }.apply()
        val attachDir = File(app.filesDir, "workspaces/standalone-chat/attachments").apply { mkdirs() }
        val copiedFiles = stagedSharedFiles.mapNotNull { staged ->
            runCatching {
                val safeName = sanitizeAttachmentName(staged.displayName)
                val dest = File(attachDir, "shared_${System.currentTimeMillis()}_$safeName")
                staged.file.copyTo(dest, overwrite = true)
                staged.file.delete()
                Triple(dest, dest.name, staged.mimeType)
            }.getOrNull()
        }
        stagedSharedFiles.forEach { runCatching { it.file.delete() } }
        stagedSharedFiles = emptyList()
        val firstFile = copiedFiles.firstOrNull()
        val extraNames = copiedFiles.drop(1).map { it.second }
        val combined = buildString {
            if (!choice.text.isNullOrBlank()) append(choice.text)
            if (extraNames.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append("Shared files: ${extraNames.joinToString(", ")}")
            }
        }.trim().ifBlank { null }
        _state.update {
            it.copy(
                pendingShareChoice = null,
                pendingSharedPrompt = null,
                pendingChatGptSharePrompt = combined,
                pendingChatGptShareFilePath = firstFile?.first?.absolutePath,
                pendingChatGptShareFileMime = firstFile?.third,
                pendingShareNavigateToChatGpt = true,
                workspaceVisible = false,
            )
        }
    }

    fun handleIncomingShare(uris: List<Uri>, sharedText: String?) {
        val trimmedText = sharedText?.trim()?.takeIf { it.isNotBlank() }
        if (uris.isEmpty() && trimmedText == null) return
        // If the fullscreen Magic Image Editor is open, route shares (e.g. Pinterest / gallery) directly into its reference slot!
        val editorShareHandler = ImageMagicShareBridge.activeHandler
        if (editorShareHandler != null) {
            editorShareHandler(uris, trimmedText)
            return
        }
        viewModelScope.launch {
            val (staged, errors) = withContext(Dispatchers.IO) {
                val inbox = File(getApplication<Application>().cacheDir, "shared-inbox").apply { mkdirs() }.canonicalFile
                val stagedList = mutableListOf<StagedSharedFile>()
                val errorList = mutableListOf<String>()
                uris.take(MAX_ATTACHMENTS_PER_MESSAGE).forEach { uri ->
                    runCatching { stageSharedUri(inbox, uri) }
                        .onSuccess(stagedList::add)
                        .onFailure { errorList += (it.message ?: str(R.string.vm_attach_failed)) }
                }
                stagedList to errorList
            }
            if (staged.isNotEmpty()) {
                stagedSharedFiles = stagedSharedFiles + staged
            }
            // Always let the user choose which Project (or ChatGPT tab) & Agent receives the share!
            _state.update { state ->
                val combinedText = listOfNotNull(
                    state.pendingShareChoice?.text?.takeIf { it.isNotBlank() },
                    trimmedText,
                ).joinToString("\n").ifBlank { null }
                state.copy(
                    pendingShareChoice = PendingShareChoice(
                        text = combinedText,
                        fileCount = stagedSharedFiles.size,
                    ),
                    toastMessage = errors.firstOrNull() ?: state.toastMessage,
                )
            }
        }
    }

    private fun flushStagedSharedFiles(project: Project, chatId: String) {
        val pending = stagedSharedFiles
        if (pending.isEmpty()) return
        stagedSharedFiles = emptyList()
        val current = _state.value
        val remaining = (MAX_ATTACHMENTS_PER_MESSAGE - current.pendingAttachments.size).coerceAtLeast(0)
        if (remaining == 0) {
            pending.forEach { it.file.delete() }
            _state.update { it.copy(toastMessage = str(R.string.vm_max_attachments, MAX_ATTACHMENTS_PER_MESSAGE)) }
            return
        }
        viewModelScope.launch {
            val (added, errors) = withContext(Dispatchers.IO) {
                val addedList = mutableListOf<ChatAttachment>()
                val errorList = mutableListOf<String>()
                pending.forEachIndexed { index, item ->
                    if (index >= remaining) {
                        item.file.delete()
                    } else {
                        runCatching {
                            item.file.inputStream().buffered().use { input ->
                                saveAttachmentStream(project, chatId, item.displayName, item.mimeType, input)
                            }
                        }.onSuccess { attachment ->
                            item.file.delete()
                            addedList += attachment
                        }.onFailure { err ->
                            item.file.delete()
                            errorList += (err.message ?: str(R.string.vm_attach_failed))
                        }
                    }
                }
                addedList to errorList
            }
            _state.update { state ->
                state.copy(
                    pendingAttachments = state.pendingAttachments + added,
                    toastMessage = errors.firstOrNull()
                        ?: if (pending.size > remaining) plural(R.plurals.vm_more_files_can_be_added, remaining, remaining) else state.toastMessage,
                )
            }
            if (added.isNotEmpty()) refreshProjectFiles()
        }
    }

    fun addUploadedChatAttachments(uris: List<Uri>) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        if (uris.isEmpty()) return
        val remaining = (MAX_ATTACHMENTS_PER_MESSAGE - current.pendingAttachments.size).coerceAtLeast(0)
        if (remaining == 0) {
            _state.update { it.copy(toastMessage = str(R.string.vm_max_attachments, MAX_ATTACHMENTS_PER_MESSAGE)) }
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val added = mutableListOf<ChatAttachment>()
                val errors = mutableListOf<String>()
                uris.take(remaining).forEach { uri ->
                    runCatching { copyChatAttachment(project, chatId, uri, allowAnyMime = true) }
                        .onSuccess(added::add)
                        .onFailure { errors += (it.message ?: str(R.string.vm_attach_failed)) }
                }
                added to errors
            }
            val (added, errors) = result
            _state.update { state ->
                state.copy(
                    pendingAttachments = state.pendingAttachments + added,
                    toastMessage = errors.firstOrNull() ?: if (uris.size > remaining) {
                        plural(R.plurals.vm_more_files_can_be_added, remaining, remaining)
                    } else null,
                )
            }
            if (added.isNotEmpty()) refreshProjectFiles()
        }
    }

    fun shareChatToNewProject(newName: String, openAfter: Boolean = false) {
        val current = _state.value
        val sourceProject = current.activeProject ?: return
        val sourceMessages = current.messages
        val sourceChatTitle = current.projectChats.firstOrNull { it.id == current.activeChatId }?.title
            ?: str(R.string.vm_main_chat)
        val trimmedName = newName.trim().ifBlank { "${sourceProject.name} Copy" }
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                val baseSlug = projectSlug(trimmedName)
                val usedSlugs = _state.value.projects.mapTo(mutableSetOf()) { it.slug }
                val slug = generateSequence(1) { it + 1 }
                    .map { number -> if (number == 1) baseSlug else "$baseSlug-$number" }
                    .first { it !in usedSlugs }
                val targetProject = Project(
                    name = trimmedName,
                    description = str(R.string.vm_starter_web_project),
                    language = sourceProject.language,
                    slug = slug,
                )
                File(getApplication<Application>().filesDir, "workspaces/${targetProject.id}").mkdirs()
                val newChat = ProjectChat(title = sourceChatTitle)
                val copiedMessages = copyMessagesAndAttachments(sourceProject, targetProject, newChat.id, sourceMessages)
                preferences.saveProjectChats(targetProject.id, listOf(newChat))
                preferences.saveMessages(targetProject.id, newChat.id, copiedMessages)
                targetProject to newChat.id
            }
            val (targetProject, newChatId) = created
            val updatedProjects = listOf(targetProject) + _state.value.projects
            preferences.saveProjects(updatedProjects)
            _state.update {
                it.copy(
                    projects = updatedProjects,
                    toastMessage = str(R.string.chat_shared_to_project, targetProject.name),
                )
            }
            if (openAfter) {
                openProject(targetProject, preferredChatId = newChatId)
            }
        }
    }

    fun shareChatToProject(targetProjectId: String, openAfter: Boolean = false) {
        val current = _state.value
        val sourceProject = current.activeProject ?: return
        val targetProject = current.projects.firstOrNull { it.id == targetProjectId } ?: return
        val sourceMessages = current.messages
        val sourceChatTitle = current.projectChats.firstOrNull { it.id == current.activeChatId }?.title
            ?: str(R.string.vm_main_chat)
        viewModelScope.launch {
            val newChatId = withContext(Dispatchers.IO) {
                val existingChats = preferences.loadProjectChats(targetProject.id)
                val newChat = ProjectChat(title = sourceChatTitle)
                val copiedMessages = copyMessagesAndAttachments(sourceProject, targetProject, newChat.id, sourceMessages)
                val mergedChats = listOf(newChat) + existingChats
                preferences.saveProjectChats(targetProject.id, mergedChats)
                preferences.saveMessages(targetProject.id, newChat.id, copiedMessages)
                newChat.id
            }
            touchProject(targetProject.id)
            _state.update { state ->
                state.copy(
                    projectChats = if (state.activeProject?.id == targetProject.id) {
                        preferences.loadProjectChats(targetProject.id)
                    } else state.projectChats,
                    toastMessage = str(R.string.chat_shared_to_project, targetProject.name),
                )
            }
            if (openAfter) {
                openProject(targetProject, preferredChatId = newChatId)
            }
        }
    }

    private fun copyMessagesAndAttachments(
        sourceProject: Project,
        targetProject: Project,
        targetChatId: String,
        sourceMessages: List<ChatMessage>,
    ): List<ChatMessage> {
        val sourceRoot = projectWorkspaceRoot(sourceProject).canonicalFile
        val targetRoot = projectWorkspaceRoot(targetProject).canonicalFile
        val targetAttachDir = File(targetRoot, "attachments/$targetChatId").apply { mkdirs() }.canonicalFile
        return sourceMessages.map { message ->
            if (message.attachments.isEmpty()) {
                message.copy(id = UUID.randomUUID().toString())
            } else {
                val copiedAttachments = message.attachments.map { attachment ->
                    val copiedRel = runCatching {
                        val srcFile = File(sourceRoot, attachment.relativePath).canonicalFile
                        if (!srcFile.isFile || !srcFile.toPath().startsWith(sourceRoot.toPath())) return@runCatching attachment.relativePath
                        val safeName = sanitizeAttachmentName(srcFile.name)
                        val stem = safeName.substringBeforeLast('.', safeName)
                        val ext = safeName.substringAfterLast('.', "").let { if (it.isBlank()) "" else ".$it" }
                        var dest = File(targetAttachDir, safeName)
                        var suffix = 2
                        while (dest.exists()) dest = File(targetAttachDir, "$stem-${suffix++}$ext")
                        srcFile.copyTo(dest, overwrite = false)
                        dest.relativeTo(targetRoot).invariantSeparatorsPath
                    }.getOrDefault(attachment.relativePath)
                    attachment.copy(id = UUID.randomUUID().toString(), relativePath = copiedRel)
                }
                message.copy(id = UUID.randomUUID().toString(), attachments = copiedAttachments)
            }
        }
    }

    private fun resolveUriMeta(uri: Uri, allowAnyMime: Boolean = false): Triple<String, Long, String> {
        val resolver = getApplication<Application>().contentResolver
        var displayName = "attachment"
        var declaredSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { displayName = cursor.getString(it) ?: displayName }
                cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { declaredSize = cursor.getLong(it) }
            }
        }
        val rawMimeType = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
        val extensionLower = displayName.substringAfterLast('.', "").lowercase()
        val videoMimeByExt = mapOf(
            "mp4" to "video/mp4",
            "m4v" to "video/mp4",
            "mov" to "video/quicktime",
            "mkv" to "video/x-matroska",
            "webm" to "video/webm",
            "avi" to "video/x-msvideo",
            "3gp" to "video/3gpp",
        )
        var mimeType = if (rawMimeType == "application/octet-stream" && extensionLower in videoMimeByExt) {
            videoMimeByExt.getValue(extensionLower)
        } else {
            rawMimeType
        }
        if (mimeType == "application/octet-stream" || (!displayName.contains('.') && !mimeType.startsWith("image/") && !mimeType.startsWith("video/") && !mimeType.startsWith("audio/"))) {
            val sniffedImageMime = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    val header = ByteArray(12)
                    val read = stream.read(header)
                    when {
                        read >= 3 && (header[0].toInt() and 0xFF) == 0xFF && (header[1].toInt() and 0xFF) == 0xD8 && (header[2].toInt() and 0xFF) == 0xFF -> "image/jpeg"
                        read >= 4 && (header[0].toInt() and 0xFF) == 0x89 && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte() -> "image/png"
                        read >= 4 && header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 'F'.code.toByte() && header[3] == '8'.code.toByte() -> "image/gif"
                        read >= 12 && header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 'F'.code.toByte() && header[3] == 'F'.code.toByte() &&
                            header[8] == 'W'.code.toByte() && header[9] == 'E'.code.toByte() && header[10] == 'B'.code.toByte() && header[11] == 'P'.code.toByte() -> "image/webp"
                        read >= 2 && header[0] == 'B'.code.toByte() && header[1] == 'M'.code.toByte() -> "image/bmp"
                        else -> null
                    }
                }
            }.getOrNull()
            if (sniffedImageMime != null) mimeType = sniffedImageMime
        }
        if (!displayName.contains('.') && (mimeType.startsWith("image/") || mimeType.startsWith("video/") || mimeType.startsWith("audio/"))) {
            val fallbackExt = when {
                mimeType.startsWith("video/") -> "mp4"
                mimeType.startsWith("audio/") -> "m4a"
                mimeType == "image/jpeg" -> "jpg"
                else -> "png"
            }
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.takeIf { it.isNotBlank() } ?: fallbackExt
            val cleanBase = when {
                displayName.isBlank() || displayName.equals("attachment", ignoreCase = true) || displayName.all { it.isDigit() } -> {
                    val prefix = when {
                        mimeType.startsWith("video/") -> "video"
                        mimeType.startsWith("audio/") -> "audio"
                        else -> "image"
                    }
                    if (displayName.isNotBlank() && displayName.all { it.isDigit() }) "${prefix}_$displayName" else "${prefix}_${System.currentTimeMillis()}"
                }
                else -> displayName
            }
            displayName = "$cleanBase.$ext"
        }
        val extension = displayName.substringAfterLast('.', "").lowercase()
        val supportedTextExtensions = setOf(
            "txt", "md", "markdown", "json", "jsonl", "csv", "tsv", "xml", "yaml", "yml", "log",
            "kt", "kts", "java", "py", "js", "mjs", "cjs", "ts", "tsx", "jsx", "html", "htm",
            "css", "scss", "sass", "less", "c", "cc", "cpp", "h", "hpp", "sh", "bash", "zsh",
            "gradle", "properties", "toml", "ini", "conf", "sql",
        )
        val supported = allowAnyMime ||
            mimeType.startsWith("image/") ||
            mimeType.startsWith("audio/") ||
            mimeType.startsWith("video/") ||
            mimeType.startsWith("text/") || mimeType == "application/json" || mimeType == "application/xml" ||
            mimeType.endsWith("+json") || mimeType.endsWith("+xml") || extension in supportedTextExtensions ||
            extension in videoMimeByExt
        require(supported) { str(R.string.vm_attachment_unsupported_type) }
        val maxAllowedBytes = when {
            allowAnyMime || mimeType.startsWith("video/") -> MAX_VIDEO_ATTACHMENT_BYTES
            else -> MAX_ATTACHMENT_BYTES
        }
        require(mimeType.startsWith("audio/") || declaredSize <= maxAllowedBytes || declaredSize < 0) {
            str(R.string.vm_attachment_too_large, displayName)
        }
        return Triple(displayName, declaredSize, mimeType)
    }

    private fun copyStreamLimited(
        input: java.io.InputStream,
        destination: File,
        displayName: String,
        unlimitedSize: Boolean = false,
        maxBytes: Long = MAX_ATTACHMENT_BYTES,
    ): Long {
        var copied = 0L
        try {
            destination.outputStream().buffered().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    copied += count
                    if (!unlimitedSize) {
                        require(copied <= maxBytes) { str(R.string.vm_attachment_too_large, displayName) }
                    }
                    output.write(buffer, 0, count)
                }
            }
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
        return copied
    }

    private fun stageSharedUri(inbox: File, uri: Uri): StagedSharedFile {
        val (displayName, _, mimeType) = resolveUriMeta(uri)
        val resolver = getApplication<Application>().contentResolver
        val safeName = sanitizeAttachmentName(displayName)
        val tempFile = File(inbox, "${UUID.randomUUID()}-$safeName")
        resolver.openInputStream(uri)?.buffered()?.use { input ->
            copyStreamLimited(
                input,
                tempFile,
                displayName,
                unlimitedSize = mimeType.startsWith("audio/"),
                maxBytes = if (mimeType.startsWith("video/")) MAX_VIDEO_ATTACHMENT_BYTES else MAX_ATTACHMENT_BYTES,
            )
        } ?: error(str(R.string.vm_read_named_failed, displayName))
        return StagedSharedFile(tempFile, displayName, mimeType)
    }

    private fun copyChatAttachment(
        project: Project,
        chatId: String,
        uri: Uri,
        allowAnyMime: Boolean = false,
    ): ChatAttachment {
        val (displayName, _, mimeType) = resolveUriMeta(uri, allowAnyMime = allowAnyMime)
        val resolver = getApplication<Application>().contentResolver
        return resolver.openInputStream(uri)?.buffered()?.use { input ->
            saveAttachmentStream(
                project,
                chatId,
                displayName,
                mimeType,
                input,
                unlimitedSize = mimeType.startsWith("audio/"),
                maxBytes = if (allowAnyMime || mimeType.startsWith("video/")) MAX_VIDEO_ATTACHMENT_BYTES else MAX_ATTACHMENT_BYTES,
            )
        } ?: error(str(R.string.vm_read_named_failed, displayName))
    }

    private fun saveAttachmentStream(
        project: Project,
        chatId: String,
        displayName: String,
        mimeType: String,
        input: java.io.InputStream,
        unlimitedSize: Boolean = false,
        maxBytes: Long = MAX_ATTACHMENT_BYTES,
    ): ChatAttachment {
        val safeName = sanitizeAttachmentName(displayName)
        val root = projectWorkspaceRoot(project).canonicalFile
        val folder = File(root, "attachments/$chatId").apply { mkdirs() }.canonicalFile
        require(folder.toPath().startsWith(root.toPath())) { str(R.string.vm_unsafe_attachment_folder) }
        val stem = safeName.substringBeforeLast('.', safeName)
        val safeExtension = safeName.substringAfterLast('.', "").let { if (it.isBlank()) "" else ".$it" }
        var destination = File(folder, safeName)
        var suffix = 2
        while (destination.exists()) destination = File(folder, "$stem-${suffix++}$safeExtension")
        val copied = copyStreamLimited(input, destination, displayName, unlimitedSize = unlimitedSize, maxBytes = maxBytes)
        return ChatAttachment(
            displayName = displayName.take(120),
            relativePath = destination.relativeTo(root).invariantSeparatorsPath,
            mimeType = mimeType,
            sizeBytes = copied,
        )
    }

    private fun sanitizeAttachmentName(name: String): String {
        val clean = name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().trim('.').take(100)
        return clean.ifBlank { "attachment-${UUID.randomUUID().toString().take(8)}" }
    }

    fun sendPrompt(prompt: String, selectedSkill: String?) {
        val project = state.value.activeProject ?: return
        if (_state.value.agentKind == AgentKind.ANTIGRAVITY && _state.value.agentUpdating == AgentKind.ANTIGRAVITY) {
            _state.update { it.copy(toastMessage = it.agentUpdateMessage) }
            return
        }
        if (_state.value.agentKind == AgentKind.ANTIGRAVITY &&
            _state.value.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN) {
            _state.update { it.copy(toastMessage = str(R.string.vm_antigravity_signin_before_task)) }
            return
        }
        if (_state.value.agentKind == AgentKind.DEEPSEEK_HARNESS && _state.value.provider.kind == ProviderKind.CLAUDE) {
            _state.update { it.copy(toastMessage = str(R.string.vm_dsh_claude_unsupported)) }
            return
        }
        val attachments = state.value.pendingAttachments
        if (prompt.isBlank() && attachments.isEmpty()) return
        val activeChatId = state.value.activeChatId
        val activeKey = activeChatId?.let { chatKey(project.id, it) }
        val thisChatRunning = activeKey != null && keyToSession.containsKey(activeKey)
        val otherChatRunning = keyToSession.keys.any { it != activeKey }
        val isAntigravity = _state.value.agentKind == AgentKind.ANTIGRAVITY
        val isChatGpt = _state.value.agentKind == AgentKind.CHATGPT
        val isFreeLlm = _state.value.agentKind == AgentKind.FREE_LLM

        // True per-project / per-chat concurrency for Antigravity, ChatGPT & FreeLLM:
        // Only queue if THIS exact chat is already busy or a build is running.
        // Never block, queue behind, or stop another running project!
        if (state.value.androidBuildRunning || thisChatRunning || (!(isAntigravity || isChatGpt || isFreeLlm) && otherChatRunning)) {
            if (!(isAntigravity || isChatGpt || isFreeLlm) && otherChatRunning && !thisChatRunning) {
                val userMsg = ChatMessage(fromUser = true, text = prompt.trim(), attachments = attachments)
                val updatedMessages = state.value.messages + userMsg
                _state.update { it.copy(messages = updatedMessages) }
                updateChatTitleFromMessages(project.id, activeChatId ?: state.value.activeChatId, updatedMessages)
                persistMessages()
                queueFollowUp(
                    project = project,
                    prompt = prompt,
                    attachments = attachments,
                    selectedSkill = selectedSkill,
                    chatId = activeChatId,
                    alreadyAddedToTranscript = true,
                    toastOverride = str(R.string.ws_chat_queued_bg),
                )
            } else {
                queueFollowUp(
                    project = project,
                    prompt = prompt,
                    attachments = attachments,
                    selectedSkill = selectedSkill,
                    chatId = activeChatId,
                )
            }
            clearSentNotebookEntries(getApplication(), prompt, attachments)
            return
        }
        val isSendHttpAgent = state.value.agentKind == AgentKind.FREE_LLM || state.value.agentKind == AgentKind.CHATGPT
        if (state.value.projectTerminalRunning && !isSendHttpAgent) {
            _state.update { it.copy(toastMessage = str(R.string.an_wait_terminal_then_send)) }
            return
        }
        clearSentNotebookEntries(getApplication(), prompt, attachments)
        startPrompt(project, prompt, attachments, selectedSkill)
    }

    private fun persistQueuedFollowUps() {
        preferences.saveQueuedFollowUps(pendingFollowUps.toList())
    }

    private fun preTranscribeAudioAttachment(project: Project, attachment: ChatAttachment) {
        if (!VoiceNoteTranscriber.isAudioMeta(attachment.displayName, attachment.mimeType)) return
        val cacheKey = "${project.id}:${attachment.relativePath}"
        if (audioTranscriptCache.containsKey(cacheKey) || !activeAudioTranscriptions.add(cacheKey)) return
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    runCatching {
                        File(projectWorkspaceRoot(project), attachment.relativePath).canonicalFile
                    }.getOrNull()
                } ?: return@launch
                if (!file.isFile || file.length() <= 0L) return@launch
                val transcript = VoiceNoteTranscriber.transcribeAudioFile(getApplication(), file)
                val summary = transcript?.let { VoiceNoteTranscriber.summarizeMainPoints(it) }?.takeIf { it.isNotBlank() }
                if (summary != null) {
                    audioTranscriptCache[cacheKey] = summary
                    applyVoiceSummaryToMatchingFollowUps(project.id, attachment.relativePath, summary)
                }
            } finally {
                activeAudioTranscriptions.remove(cacheKey)
                attemptedAudioTranscriptions.add(cacheKey)
            }
        }
    }

    private fun applyVoiceSummaryToMatchingFollowUps(projectId: String, relativePath: String, summary: String) {
        var changed = false
        val updated = pendingFollowUps.map { item ->
            if (item.projectId == projectId &&
                item.voiceSummary.isNullOrBlank() &&
                item.attachments.any { it.relativePath == relativePath }
            ) {
                changed = true
                item.copy(voiceSummary = summary)
            } else {
                item
            }
        }
        if (changed) {
            pendingFollowUps.clear()
            updated.forEach { pendingFollowUps.addLast(it) }
            persistQueuedFollowUps()
            _state.update { it.copy(queuedFollowUps = pendingFollowUps.toList()) }
        }
    }

    fun ensureQueuedFollowUpSummary(id: String) {
        val followUp = pendingFollowUps.firstOrNull { it.id == id } ?: return
        if (!VoiceNoteTranscriber.isPlaceholderPrompt(followUp.prompt) || !followUp.voiceSummary.isNullOrBlank()) return
        val proj = _state.value.projects.firstOrNull { it.id == followUp.projectId }
            ?: _state.value.activeProject?.takeIf { it.id == followUp.projectId }
            ?: return
        val audioAtt = followUp.attachments.firstOrNull { VoiceNoteTranscriber.isAudioMeta(it.displayName, it.mimeType) } ?: return
        val cacheKey = "${proj.id}:${audioAtt.relativePath}"
        val cached = audioTranscriptCache[cacheKey]
        if (!cached.isNullOrBlank()) {
            applyVoiceSummaryToMatchingFollowUps(proj.id, audioAtt.relativePath, cached)
            return
        }
        if (cacheKey in attemptedAudioTranscriptions) return
        transcribeQueuedFollowUpAsync(followUp.id, proj, followUp.attachments)
    }

    private fun transcribeQueuedFollowUpAsync(
        followUpId: String,
        project: Project,
        attachments: List<ChatAttachment>,
    ) {
        val audioAtt = attachments.firstOrNull { VoiceNoteTranscriber.isAudioMeta(it.displayName, it.mimeType) } ?: return
        val cacheKey = "${project.id}:${audioAtt.relativePath}"
        audioTranscriptCache[cacheKey]?.let { cached ->
            applyVoiceSummaryToMatchingFollowUps(project.id, audioAtt.relativePath, cached)
            return
        }
        _state.update { it.copy(transcribingFollowUpIds = it.transcribingFollowUpIds + followUpId) }
        if (!activeAudioTranscriptions.add(cacheKey)) {
            // Pre-transcription is already running; clear spinner when it finishes.
            viewModelScope.launch {
                repeat(60) {
                    if (cacheKey !in activeAudioTranscriptions) {
                        audioTranscriptCache[cacheKey]?.let { cached ->
                            applyVoiceSummaryToMatchingFollowUps(project.id, audioAtt.relativePath, cached)
                        }
                        _state.update { it.copy(transcribingFollowUpIds = it.transcribingFollowUpIds - followUpId) }
                        return@launch
                    }
                    kotlinx.coroutines.delay(400L)
                }
                _state.update { it.copy(transcribingFollowUpIds = it.transcribingFollowUpIds - followUpId) }
            }
            return
        }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    runCatching {
                        File(projectWorkspaceRoot(project), audioAtt.relativePath).canonicalFile
                    }.getOrNull()
                }
                val summary = if (file != null && file.isFile && file.length() > 0L) {
                    VoiceNoteTranscriber.transcribeAudioFile(getApplication(), file)
                        ?.let { VoiceNoteTranscriber.summarizeMainPoints(it) }
                        ?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                if (summary != null) {
                    audioTranscriptCache[cacheKey] = summary
                    applyVoiceSummaryToMatchingFollowUps(project.id, audioAtt.relativePath, summary)
                }
            } finally {
                activeAudioTranscriptions.remove(cacheKey)
                attemptedAudioTranscriptions.add(cacheKey)
                _state.update { it.copy(transcribingFollowUpIds = it.transcribingFollowUpIds - followUpId) }
            }
        }
    }

    private fun queueFollowUp(
        project: Project,
        prompt: String,
        attachments: List<ChatAttachment>,
        selectedSkill: String?,
        chatId: String? = null,
        alreadyAddedToTranscript: Boolean = false,
        toastOverride: String? = null,
    ) {
        val requestText = prompt.trim().ifBlank { VoiceNoteTranscriber.DEFAULT_ATTACHMENT_PROMPT }
        val isPlaceholder = VoiceNoteTranscriber.isPlaceholderPrompt(requestText)
        val firstAudio = if (isPlaceholder) {
            attachments.firstOrNull { VoiceNoteTranscriber.isAudioMeta(it.displayName, it.mimeType) }
        } else {
            null
        }
        val cachedSummary = firstAudio?.let { audioTranscriptCache["${project.id}:${it.relativePath}"] }
        val followUp = QueuedFollowUp(
            projectId = project.id,
            prompt = requestText,
            attachments = attachments,
            selectedSkill = selectedSkill,
            chatId = chatId,
            alreadyAddedToTranscript = alreadyAddedToTranscript,
            voiceSummary = cachedSummary,
        )
        pendingFollowUps.addLast(followUp)
        persistQueuedFollowUps()
        _state.update {
            it.copy(
                pendingAttachments = emptyList(),
                queuedFollowUps = pendingFollowUps.toList(),
                toastMessage = toastOverride ?: str(R.string.an_follow_up_queued),
            )
        }
        persistPendingAttachments()
        if (firstAudio != null && cachedSummary.isNullOrBlank()) {
            transcribeQueuedFollowUpAsync(followUp.id, project, attachments)
        }
    }

    fun steerQueuedFollowUp(id: String) {
        val selected = pendingFollowUps.firstOrNull { it.id == id } ?: return
        pendingFollowUps.remove(selected)
        pendingFollowUps.addFirst(selected)
        persistQueuedFollowUps()
        val targetKey = selected.chatId?.let { chatKey(selected.projectId, it) }
        val targetRunning = targetKey != null && keyToSession.containsKey(targetKey)
        when {
            targetRunning || _state.value.androidBuildRunning -> {
                // Never interrupt/stop an active task! Just move this follow-up to the front so it runs next.
                _state.update {
                    it.copy(
                        queuedFollowUps = pendingFollowUps.toList(),
                        toastMessage = "Moved to next — will start automatically after current task finishes",
                    )
                }
            }
            else -> {
                _state.update {
                    it.copy(
                        queuedFollowUps = pendingFollowUps.toList(),
                        toastMessage = str(R.string.an_steering_to_follow_up),
                    )
                }
                startNextFollowUp(preferredKey = targetKey)
            }
        }
    }

    fun removeQueuedFollowUp(id: String) {
        val selected = pendingFollowUps.firstOrNull { it.id == id } ?: return
        pendingFollowUps.remove(selected)
        persistQueuedFollowUps()
        _state.update { it.copy(queuedFollowUps = pendingFollowUps.toList()) }
    }

    private fun startPrompt(
        project: Project,
        prompt: String,
        attachments: List<ChatAttachment>,
        selectedSkill: String?,
        targetChatId: String? = null,
        alreadyAddedToTranscript: Boolean = false,
        preservePendingAttachments: Boolean = false,
    ) {
        val effectiveChatId = targetChatId ?: _state.value.activeChatId ?: return
        val runKey = chatKey(project.id, effectiveChatId)
        val sessionId = UUID.randomUUID().toString()
        val isAntigravity = _state.value.agentKind == AgentKind.ANTIGRAVITY
        val isChatGpt = _state.value.agentKind == AgentKind.CHATGPT
        val isFreeLlm = _state.value.agentKind == AgentKind.FREE_LLM
        val isTargetDifferent = (project.id != _state.value.activeProject?.id) ||
            (_state.value.activeChatId != effectiveChatId)
        val requestText = prompt.trim().ifBlank { "Please review the attached files." }
        val mode = _state.value.permissionMode
        val modeNote = when (mode) {
            AgentPermissionMode.PLAN_ONLY -> "\n\n<permission_mode>Plan only: stay read-only, do NOT edit files or run mutating commands. Present a clear plan and wait for user approval.</permission_mode>"
            AgentPermissionMode.ASK_EACH_TIME -> "\n\n<permission_mode>Ask each time: read freely, ask the user before editing files, running commands, or going online.</permission_mode>"
            AgentPermissionMode.AUTO_ACCEPT_EDITS -> "\n\n<permission_mode>Auto-accept edits: you may edit files directly, still ask before running shell commands.</permission_mode>"
            AgentPermissionMode.ALLOW_EVERYTHING -> "\n\n<permission_mode>Allow everything: proceed directly without asking for confirmations.</permission_mode>"
            AgentPermissionMode.AUTO -> ""
        }
        val basePrompt = if (attachments.isEmpty()) requestText else buildString {
            appendLine(requestText)
            appendLine()
            appendLine("<attached_files>")
            attachments.forEach { attachment ->
                appendLine("- ${attachment.displayName}: ${projectGuestRoot(project)}/${attachment.relativePath} (${attachment.mimeType})")
            }
            appendLine("These files were explicitly attached by the user. Inspect them only as needed for the request.")
            appendLine("</attached_files>")
        }
        val runtimePrompt = basePrompt + modeNote

        val startedAt = System.currentTimeMillis()
        if (isTargetDifferent) {
            val saved = preferences.loadMessages(project.id, effectiveChatId)
            val initialMsgs = saved.ifEmpty { listOf(ChatMessage(fromUser = false, text = "Hi! Tell me what you want to build or change.")) }
            val messagesForRun = if (alreadyAddedToTranscript) {
                initialMsgs
            } else {
                initialMsgs + ChatMessage(fromUser = true, text = prompt.trim(), attachments = attachments)
            }
            val bgSnapshot = ChatRunSnapshot(
                projectId = project.id,
                chatId = effectiveChatId,
                messages = messagesForRun,
                liveProcess = listOf(ActivityItem("Think", requestPlanningSummary(requestText, _state.value.agentKind), false)),
                liveThinking = true,
                activeThinkingBlockId = null,
                lastFinishedThinkingBlockId = null,
                taskStartedAtMillis = startedAt,
                taskFinishedAtMillis = null,
                workSegmentStartedAtMillis = startedAt,
                currentTaskRequest = requestText,
                pendingApproval = null,
                activity = listOf(ActivityItem(str(R.string.vm_understanding_request), str(R.string.vm_preparing_safe_plan), false)),
                activeSessionId = sessionId,
            )
            sessionToKey[sessionId] = runKey
            keyToSession[runKey] = sessionId
            runningSessions[runKey] = bgSnapshot
            updateChatTitleFromMessages(project.id, effectiveChatId, messagesForRun)
            syncRunningIndicators()
            persistBackgroundSnapshot(bgSnapshot)
            val providerSnapshot = state.value.provider
            if (isAntigravity) {
                val savedConversationId = preferences.loadAgentConversation(AgentKind.ANTIGRAVITY, project.id, effectiveChatId)
                viewModelScope.launch {
                    antigravityRuntime.startSessionForChat(
                        sessionId = sessionId,
                        projectId = project.id,
                        projectSlug = project.slug,
                        projectKind = project.kind,
                        prompt = runtimePrompt,
                        conversationHistory = messagesForRun,
                        provider = providerSnapshot,
                        selectedSkill = selectedSkill,
                        initialConversationId = savedConversationId,
                        onConversationId = { id ->
                            preferences.saveAgentConversation(AgentKind.ANTIGRAVITY, project.id, effectiveChatId, id)
                        },
                    )
                }
            } else if (isChatGpt) {
                viewModelScope.launch {
                    chatGptRuntime.startSessionWithId(
                        sessionId = sessionId,
                        projectId = project.id,
                        projectSlug = project.slug,
                        prompt = runtimePrompt,
                        conversationHistory = messagesForRun,
                        provider = providerSnapshot,
                    )
                }
            } else if (isFreeLlm) {
                viewModelScope.launch {
                    freeLlmRuntime.startSessionWithId(
                        sessionId = sessionId,
                        projectId = project.id,
                        projectSlug = project.slug,
                        projectKind = project.kind,
                        prompt = runtimePrompt,
                        conversationHistory = messagesForRun,
                        provider = providerSnapshot,
                    )
                }
            } else {
                failedApiKeyIds.clear()
                activeRuntimeRequest = RuntimeRetryRequest(
                    runtime = activeRuntime(),
                    project = project,
                    prompt = runtimePrompt,
                    history = messagesForRun,
                    provider = providerSnapshot,
                    selectedSkill = selectedSkill,
                )
                viewModelScope.launch {
                    activeRuntimeRequest?.let { request ->
                        val actualSessionId = request.runtime.startSessionWithId(
                            sessionId,
                            request.project.id,
                            request.project.slug,
                            request.project.kind,
                            request.prompt,
                            request.history,
                            request.provider,
                            request.selectedSkill,
                        )
                        if (actualSessionId != sessionId) {
                            sessionToKey.remove(sessionId)
                            sessionToKey[actualSessionId] = runKey
                            keyToSession[runKey] = actualSessionId
                            runningSessions[runKey]?.let { snap ->
                                runningSessions[runKey] = snap.copy(activeSessionId = actualSessionId)
                            }
                        }
                    }
                }
            }
            return
        }

        // Foreground launch in the currently open project/chat
        runningSessions.remove(runKey)
        sessionToKey[sessionId] = runKey
        keyToSession[runKey] = sessionId
        val keysNow = keyToSession.keys.toSet()
        val projectIdsNow = keysNow.mapTo(mutableSetOf()) { it.substringBefore("::") }
        var launchedMessages: List<ChatMessage> = emptyList()
        _state.update {
            val updatedMessages = if (alreadyAddedToTranscript) {
                it.messages
            } else {
                it.messages + ChatMessage(fromUser = true, text = prompt.trim(), attachments = attachments)
            }
            launchedMessages = updatedMessages
            it.copy(
                messages = updatedMessages,
                pendingAttachments = if (preservePendingAttachments) it.pendingAttachments else emptyList(),
                isRunning = true,
                runningChatId = effectiveChatId,
                runningProjectId = project.id,
                runningProjectIds = projectIdsNow,
                runningChatKeys = keysNow,
                activeSessionId = sessionId,
                activity = listOf(ActivityItem(str(R.string.vm_understanding_request), str(R.string.vm_preparing_safe_plan), false)) + it.activity,
                liveProcess = listOf(ActivityItem("Think", requestPlanningSummary(requestText, it.agentKind), false)),
                liveThinking = true,
                activeThinkingBlockId = null,
                lastFinishedThinkingBlockId = null,
                taskStartedAtMillis = startedAt,
                taskFinishedAtMillis = null,
                workSegmentStartedAtMillis = startedAt,
                currentTaskRequest = requestText,
            )
        }
        touchProject(project.id)
        updateChatTitleFromMessages(project.id, effectiveChatId, launchedMessages)
        persistMessages()
        if (attachments.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) { syncProjectChatMediaFolders(project) }
        }
        if (!preservePendingAttachments) persistPendingAttachments()
        val history = state.value.messages
        val providerSnapshot = state.value.provider
        if (isAntigravity) {
            val savedConversationId = preferences.loadAgentConversation(AgentKind.ANTIGRAVITY, project.id, effectiveChatId)
            viewModelScope.launch {
                antigravityRuntime.startSessionForChat(
                    sessionId = sessionId,
                    projectId = project.id,
                    projectSlug = project.slug,
                    projectKind = project.kind,
                    prompt = runtimePrompt,
                    conversationHistory = history,
                    provider = providerSnapshot,
                    selectedSkill = selectedSkill,
                    initialConversationId = savedConversationId,
                    onConversationId = { id ->
                        preferences.saveAgentConversation(AgentKind.ANTIGRAVITY, project.id, effectiveChatId, id)
                    },
                )
            }
        } else if (isChatGpt) {
            viewModelScope.launch {
                chatGptRuntime.startSessionWithId(
                    sessionId = sessionId,
                    projectId = project.id,
                    projectSlug = project.slug,
                    prompt = runtimePrompt,
                    conversationHistory = history,
                    provider = providerSnapshot,
                )
            }
        } else if (isFreeLlm) {
            viewModelScope.launch {
                freeLlmRuntime.startSessionWithId(
                    sessionId = sessionId,
                    projectId = project.id,
                    projectSlug = project.slug,
                    projectKind = project.kind,
                    prompt = runtimePrompt,
                    conversationHistory = history,
                    provider = providerSnapshot,
                )
            }
        } else {
            failedApiKeyIds.clear()
            activeRuntimeRequest = RuntimeRetryRequest(
                runtime = activeRuntime(),
                project = project,
                prompt = runtimePrompt,
                history = history,
                provider = providerSnapshot,
                selectedSkill = selectedSkill,
            )
            viewModelScope.launch {
                activeRuntimeRequest?.let { request ->
                    val actualSessionId = request.runtime.startSessionWithId(
                        sessionId,
                        request.project.id,
                        request.project.slug,
                        request.project.kind,
                        request.prompt,
                        request.history,
                        request.provider,
                        request.selectedSkill,
                    )
                    if (actualSessionId != sessionId) {
                        sessionToKey.remove(sessionId)
                        sessionToKey[actualSessionId] = runKey
                        keyToSession[runKey] = actualSessionId
                        if (currentChatKey() == runKey) {
                            _state.update { it.copy(activeSessionId = actualSessionId) }
                        } else {
                            runningSessions[runKey]?.let { snap ->
                                runningSessions[runKey] = snap.copy(activeSessionId = actualSessionId)
                            }
                        }
                    }
                }
            }
        }
    }

    fun answerApproval(approved: Boolean) {
        val request = state.value.pendingApproval ?: return
        viewModelScope.launch { activeRuntime().respondToApproval(request, approved) }
    }

    fun selectPermissionMode(mode: AgentPermissionMode) {
        preferences.permissionMode = mode.id
        _state.update { it.copy(permissionMode = mode) }
    }

    private fun shouldAutoApprove(request: ToolRequest, mode: AgentPermissionMode): Boolean = when (mode) {
        AgentPermissionMode.ALLOW_EVERYTHING -> true
        AgentPermissionMode.AUTO_ACCEPT_EDITS -> {
            val toolLower = request.toolName.lowercase()
            request.commandPreview.isNullOrBlank() &&
                !toolLower.contains("bash") &&
                !toolLower.contains("command") &&
                !toolLower.contains("shell") &&
                !toolLower.contains("terminal") &&
                !toolLower.contains("fetch") &&
                !toolLower.contains("web")
        }
        AgentPermissionMode.AUTO -> request.risk == RiskLevel.SAFE
        AgentPermissionMode.PLAN_ONLY,
        AgentPermissionMode.ASK_EACH_TIME -> false
    }

    fun stopTask() {
        val activeKey = currentChatKey() ?: return
        val sessionId = keyToSession[activeKey] ?: _state.value.activeSessionId ?: return
        steeringToFollowUp = false
        // Mark as manually stopped so we keep queued follow-ups safe without auto-launching them.
        manuallyStoppedKeys.add(activeKey)
        viewModelScope.launch { activeRuntime().stopSession(sessionId) }
    }

    private fun startNextFollowUp(preferredKey: String? = null) {
        val next = when {
            pendingFollowUps.isEmpty() -> null
            preferredKey != null -> {
                val match = pendingFollowUps.firstOrNull {
                    it.chatId != null && chatKey(it.projectId, it.chatId) == preferredKey
                }
                if (match != null) {
                    pendingFollowUps.remove(match)
                    match
                } else null
            }
            else -> pendingFollowUps.removeFirst()
        }
        persistQueuedFollowUps()
        if (next == null) {
            _state.update { it.copy(queuedFollowUps = pendingFollowUps.toList()) }
            return
        }
        val project = _state.value.projects.firstOrNull { it.id == next.projectId }
            ?: _state.value.activeProject?.takeIf { it.id == next.projectId }
        if (project == null) {
            startNextFollowUp(preferredKey)
            return
        }
        _state.update { it.copy(queuedFollowUps = pendingFollowUps.toList()) }
        startPrompt(
            project = project,
            prompt = next.prompt,
            attachments = next.attachments,
            selectedSkill = next.selectedSkill,
            targetChatId = next.chatId,
            alreadyAddedToTranscript = next.alreadyAddedToTranscript,
        )
    }

    fun undoLastChanges() {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            val restored = activeRuntime().undoLastChanges(project.id)
            _state.update { current ->
                current.copy(
                    changes = if (restored) emptyList() else current.changes,
                    activity = listOf(
                        ActivityItem(
                            if (restored) str(R.string.vm_changes_undone) else str(R.string.vm_undo_unavailable),
                            if (restored) str(R.string.vm_files_restored) else str(R.string.vm_no_checkpoint),
                        ),
                    ) + current.activity,
                )
            }
            if (restored) refreshProjectFiles()
        }
    }

    fun keepLastChanges() {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            activeRuntime().acceptLastChanges(project.id)
            _state.update {
                it.copy(
                    changes = emptyList(),
                    activity = listOf(ActivityItem(str(R.string.vm_changes_kept), str(R.string.vm_changes_kept_detail))) + it.activity,
                )
            }
        }
    }

    fun undoFileChange(path: String) {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            if (activeRuntime().undoFileChange(project.id, path)) {
                _state.update { current -> current.copy(changes = current.changes.filterNot { it.path == path }) }
                refreshProjectFiles()
            }
        }
    }

    fun keepFileChange(path: String) {
        val project = _state.value.activeProject ?: return
        viewModelScope.launch {
            if (activeRuntime().acceptFileChange(project.id, path)) {
                _state.update { current -> current.copy(changes = current.changes.filterNot { it.path == path }) }
            }
        }
    }

    private fun isNoisyRuntimeItem(item: ActivityItem): Boolean {
        // Never allocate or scan an entire command/result just to classify the row.
        val combined = "${item.title} ${item.detail.take(NOISY_ITEM_SCAN_CHARS)}"
        return combined.contains("Starting Claude Code", true) ||
            combined.contains("Agent process started", true) ||
            combined.contains("Claude Code connected", true) ||
            combined.contains("Runtime warning", true) ||
            combined.contains("unrecognized_model", true) ||
            combined.contains("Writing response", true) ||
            combined.contains("Claude Code finished", true) ||
            combined.contains("Task completed", true) ||
            combined.contains(str(R.string.vm_task_completed), true)
    }

    private fun toolPlanSummary(toolName: String, detail: String): String {
        val clean = detail.replace(Regex("\\s+"), " ").trim()
        val short = clean.take(90).ifBlank { str(R.string.vm_plan_current_project) }
        return when (toolName) {
            "Write" -> str(R.string.vm_plan_create, clean.substringAfterLast('/').ifBlank { str(R.string.vm_plan_a_project_file) })
            "Edit", "NotebookEdit" -> str(R.string.vm_plan_update, clean.substringAfterLast('/').ifBlank { str(R.string.vm_plan_a_project_file) })
            "Read" -> str(R.string.vm_plan_inspect, clean.substringAfterLast('/').ifBlank { str(R.string.vm_plan_a_project_file) })
            "Glob" -> str(R.string.vm_plan_find)
            "Grep" -> str(R.string.vm_plan_search, short)
            "Bash" -> if (clean.contains("cat ", true) || clean.contains("printf ", true) || clean.contains(" >")) {
                str(R.string.vm_plan_bash_files)
            } else {
                str(R.string.vm_plan_run, short)
            }
            else -> str(R.string.vm_plan_use_tool, toolName)
        }
    }

    private fun requestPlanningSummary(
        request: String,
        agentKind: AgentKind,
        toolName: String? = null,
        detail: String = "",
    ): String {
        val agentName = agentKind.localizedTitle(getApplication())
        val cleanRequest = request.replace(Regex("\\s+"), " ").trim().take(110)
        val requestPart = if (cleanRequest.isBlank()) {
            str(R.string.vm_plan_agent_reviewing, agentName)
        } else {
            str(R.string.vm_plan_user_asking, cleanRequest)
        }
        return if (toolName == null) {
            str(R.string.vm_plan_deciding, requestPart, agentName)
        } else {
            str(R.string.vm_plan_with_tool, requestPart, toolPlanSummary(toolName, detail))
        }
    }

    private fun finishWorkSegment(current: AppUiState, finishedAt: Long = System.currentTimeMillis()): AppUiState {
        val meaningfulItems = current.liveProcess.filterNot(::isNoisyRuntimeItem)
            .map(::boundedActivityItem)
            .map { if (it.isComplete) it else it.copy(isComplete = true) }
            .takeLast(MAX_VISIBLE_WORK_ITEMS)
        if (!current.liveThinking && meaningfulItems.isEmpty()) {
            return current.copy(liveProcess = emptyList(), workSegmentStartedAtMillis = null)
        }
        val startedAt = current.workSegmentStartedAtMillis ?: current.taskStartedAtMillis ?: finishedAt
        val block = ChatMessage(
            fromUser = false,
            text = "",
            workItems = meaningfulItems,
            workedMillis = (finishedAt - startedAt).coerceAtLeast(0L),
        )
        return current.copy(
            messages = current.messages + block,
            liveProcess = emptyList(),
            liveThinking = false,
            activeThinkingBlockId = null,
            workSegmentStartedAtMillis = null,
        )
    }

    /** Adds the complete request duration to the response produced after the latest user message. */
    private fun attachTaskDuration(current: AppUiState, finishedAt: Long): AppUiState {
        val startedAt = current.taskStartedAtMillis ?: return current
        val lastUserIndex = current.messages.indexOfLast { it.fromUser }
        val responseIndex = current.messages.indices.lastOrNull { index ->
            index > lastUserIndex && !current.messages[index].fromUser && current.messages[index].text.isNotBlank()
        } ?: return current
        val updated = current.messages.toMutableList()
        updated[responseIndex] = updated[responseIndex].copy(
            workedMillis = (finishedAt - startedAt).coerceAtLeast(1L),
        )
        return current.copy(messages = updated)
    }

    private fun appendWorkItem(current: AppUiState, item: ActivityItem): AppUiState {
        val boundedItem = boundedActivityItem(item)
        if (isNoisyRuntimeItem(boundedItem)) return current
        return current.copy(
            liveProcess = (current.liveProcess
                .map { if (!it.isComplete) it.copy(isComplete = true) else it } + boundedItem)
                .takeLast(MAX_VISIBLE_WORK_ITEMS),
            liveThinking = false,
            workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
        )
    }

    private var activeStandaloneSessionId: String? = null
    private var activeStandaloneAgent: AgentKind? = null
    private var standaloneStreamCallback: ((delta: String?, status: String?, error: String?, done: Boolean) -> Unit)? = null

    fun startStandaloneAgentChat(
        agent: AgentKind,
        prompt: String,
        chatGptModel: String,
        history: List<ChatMessage>,
        standaloneChatId: String = "default",
        onUpdate: (delta: String?, status: String?, error: String?, done: Boolean) -> Unit,
    ) {
        val currentState = _state.value
        val sessionId = UUID.randomUUID().toString()
        activeStandaloneSessionId = sessionId
        activeStandaloneAgent = agent
        standaloneStreamCallback = onUpdate
        val projectId = "standalone-chat"
        val projectSlug = "standalone-chat"
        runCatching { java.io.File(getApplication<Application>().filesDir, "workspaces/$projectId").mkdirs() }
        val providerForRun = when (agent) {
            AgentKind.CHATGPT -> currentState.provider.copy(model = chatGptModel.ifBlank { "gpt-4o-mini" })
            AgentKind.FREE_LLM -> preferences.loadProvider(vault, AgentKind.FREE_LLM)
            else -> currentState.provider
        }
        val isFastImageGen = prompt.contains("[FAST_IMAGE_GEN]")
        val cleanedPrompt = prompt.replace("[FAST_IMAGE_GEN]", "").trim()
        val conversationalPrompt = if (isFastImageGen) {
            "Generate the requested styled image RIGHT NOW from the attached reference photo using your image-generator subagent/tool. " +
                "CRITICAL IDENTITY & POSE PRESERVATION (MANDATORY — 100% STRICT): " +
                "Keep the EXACT SAME person from the attached reference photo — preserve 100% identical face, facial structure, eyes, eyebrows, nose, lips, ears, jawline, beard/mustache, hairline, skin tone, and natural facial expression. " +
                "Keep the EXACT SAME body proportions, posture, head angle, hand positions, and body language/pose from the reference photo (do NOT invent a different pose or body stance). " +
                "Do NOT replace, swap, genericize, beautify, or invent a different person's face. " +
                "Apply ONLY the requested style, clothing, lighting, color grading, and background environment onto the exact preserved subject from the reference photo. " +
                "Pass the attached reference photo path explicitly to image-generator with this strict face-and-pose-lock instruction. " +
                "Do NOT explore the workspace or write scripts. After the image is generated, copy it into /workspace/standalone-chat/attachments/ if possible (or keep its exact saved path) and reply with a markdown image embed using `![short caption](/workspace/standalone-chat/attachments/<filename>)` (or the exact full saved path in `![short caption](<path>)`) plus a very short caption in the user's language (Tamil or English).\n\n$cleanedPrompt"
        } else {
            "Respond conversationally as a helpful assistant (no project editing needed unless asked). Reply in the user's language (Tamil or English).\n\n$cleanedPrompt"
        }
        val targetRuntime = agentRegistry.require(agent).runtime
        val convKey = standaloneChatId.trim().ifBlank { "default" }
        viewModelScope.launch {
            when (agent) {
                AgentKind.ANTIGRAVITY -> {
                    val savedId = preferences.loadAgentConversation(AgentKind.ANTIGRAVITY, projectId, convKey)
                    antigravityRuntime.startSessionForChat(
                        sessionId = sessionId,
                        projectId = projectId,
                        projectSlug = projectSlug,
                        projectKind = ProjectKind.QUICK_PROJECT,
                        prompt = conversationalPrompt,
                        conversationHistory = history,
                        provider = providerForRun,
                        selectedSkill = null,
                        initialConversationId = savedId,
                        onConversationId = { id ->
                            preferences.saveAgentConversation(AgentKind.ANTIGRAVITY, projectId, convKey, id)
                        },
                    )
                }
                AgentKind.CHATGPT -> {
                    chatGptRuntime.startSessionWithId(
                        sessionId = sessionId,
                        projectId = projectId,
                        projectSlug = projectSlug,
                        prompt = prompt,
                        conversationHistory = history,
                        provider = providerForRun,
                    )
                }
                AgentKind.FREE_LLM -> {
                    freeLlmRuntime.startSessionWithId(
                        sessionId = sessionId,
                        projectId = projectId,
                        projectSlug = projectSlug,
                        projectKind = ProjectKind.QUICK_PROJECT,
                        prompt = prompt,
                        conversationHistory = history,
                        provider = providerForRun,
                    )
                }
                else -> {
                    val actualId = targetRuntime.startSessionWithId(
                        sessionId,
                        projectId,
                        projectSlug,
                        ProjectKind.QUICK_PROJECT,
                        conversationalPrompt,
                        history,
                        providerForRun,
                        null,
                    )
                    if (actualId != sessionId) {
                        activeStandaloneSessionId = actualId
                    }
                }
            }
        }
    }

    fun stopStandaloneAgentChat() {
        val sid = activeStandaloneSessionId ?: return
        val agent = activeStandaloneAgent ?: _state.value.agentKind
        activeStandaloneSessionId = null
        activeStandaloneAgent = null
        standaloneStreamCallback?.invoke(null, null, null, true)
        standaloneStreamCallback = null
        viewModelScope.launch { agentRegistry.require(agent).runtime.stopSession(sid) }
    }

    private fun handleStandaloneRuntimeEvent(event: RuntimeEvent) {
        val cb = standaloneStreamCallback ?: return
        val agent = activeStandaloneAgent ?: _state.value.agentKind
        when (event) {
            is RuntimeEvent.AssistantDelta -> cb(event.text, null, null, false)
            is RuntimeEvent.ReasoningSummary -> cb(null, "யோசிக்கிறேன்…", null, false)
            is RuntimeEvent.ToolStarted -> cb(null, "${event.toolName}…", null, false)
            is RuntimeEvent.ToolRequested -> {
                viewModelScope.launch { agentRegistry.require(agent).runtime.respondToApproval(event.request, true) }
            }
            is RuntimeEvent.SessionCompleted -> {
                activeStandaloneSessionId = null
                activeStandaloneAgent = null
                standaloneStreamCallback = null
                cb(null, null, null, true)
            }
            is RuntimeEvent.SessionFailed -> {
                activeStandaloneSessionId = null
                activeStandaloneAgent = null
                standaloneStreamCallback = null
                cb(null, null, event.reason, true)
            }
            else -> Unit
        }
    }

    private fun onRuntimeEvent(event: RuntimeEvent) {
        if (activeStandaloneSessionId != null && event.sessionId == activeStandaloneSessionId) {
            handleStandaloneRuntimeEvent(event)
            return
        }
        val isTerminal = event is RuntimeEvent.SessionCompleted || event is RuntimeEvent.SessionFailed
        val eventKey = sessionToKey[event.sessionId]
        val activeKey = currentChatKey(_state.value)

        if (event is RuntimeEvent.SessionFailed && _state.value.agentKind == AgentKind.ANTIGRAVITY &&
            event.reason == com.jarves.mh.runtime.ANTIGRAVITY_SIGN_IN_MESSAGE) {
            // Only a confirmed sign-in failure clears the saved account; quota or model
            // errors that merely mention authentication no longer sign the user out (#95).
            antigravityAuthController.invalidateSession(event.reason)
        }
        if (event is RuntimeEvent.SessionFailed && retryWithNextApiKey(event)) return

        // Strictly route background session events ONLY to their own project/chat snapshot!
        if (eventKey != null && eventKey != activeKey) {
            val snapshot = runningSessions[eventKey] ?: return
            val isSnapshotActiveProject = snapshot.projectId == _state.value.activeProject?.id
            val synthetic = _state.value.copy(
                isRunning = true,
                activeProject = _state.value.projects.firstOrNull { it.id == snapshot.projectId } ?: _state.value.activeProject,
                activeChatId = snapshot.chatId,
                messages = snapshot.messages,
                liveProcess = snapshot.liveProcess,
                liveThinking = snapshot.liveThinking,
                activeThinkingBlockId = snapshot.activeThinkingBlockId,
                lastFinishedThinkingBlockId = snapshot.lastFinishedThinkingBlockId,
                taskStartedAtMillis = snapshot.taskStartedAtMillis,
                taskFinishedAtMillis = snapshot.taskFinishedAtMillis,
                workSegmentStartedAtMillis = snapshot.workSegmentStartedAtMillis,
                currentTaskRequest = snapshot.currentTaskRequest,
                pendingApproval = snapshot.pendingApproval,
                activity = snapshot.activity,
                activeSessionId = event.sessionId,
            )
            val next = reduceRuntimeEvent(synthetic, event)
            val updatedSnapshot = ChatRunSnapshot(
                projectId = snapshot.projectId,
                chatId = snapshot.chatId,
                messages = next.messages,
                liveProcess = next.liveProcess,
                liveThinking = next.liveThinking,
                activeThinkingBlockId = next.activeThinkingBlockId,
                lastFinishedThinkingBlockId = next.lastFinishedThinkingBlockId,
                taskStartedAtMillis = next.taskStartedAtMillis,
                taskFinishedAtMillis = next.taskFinishedAtMillis,
                workSegmentStartedAtMillis = next.workSegmentStartedAtMillis,
                currentTaskRequest = next.currentTaskRequest,
                pendingApproval = next.pendingApproval,
                activity = next.activity,
                activeSessionId = if (isTerminal) null else event.sessionId,
            )
            if (isTerminal) {
                sessionToKey.remove(event.sessionId)
                keyToSession.remove(eventKey, event.sessionId)
                runningSessions.remove(eventKey)
                persistBackgroundSnapshot(updatedSnapshot, includeLiveProcess = false)
                val finishedChatTitle = if (isSnapshotActiveProject) {
                    _state.value.projectChats.firstOrNull { it.id == snapshot.chatId }?.title
                } else {
                    preferences.loadProjectChats(snapshot.projectId).firstOrNull { it.id == snapshot.chatId }?.title
                } ?: str(R.string.vm_new_chat)
                val finishedLabel = if (isSnapshotActiveProject) {
                    finishedChatTitle
                } else {
                    val projectName = _state.value.projects.firstOrNull { it.id == snapshot.projectId }?.name
                    if (projectName.isNullOrBlank()) finishedChatTitle else "$projectName · $finishedChatTitle"
                }
                val keysNow = keyToSession.keys.toSet()
                val projectIdsNow = keysNow.mapTo(mutableSetOf()) { it.substringBefore("::") }
                _state.update {
                    it.copy(
                        runningProjectIds = projectIdsNow,
                        runningChatKeys = keysNow,
                        changes = if (isSnapshotActiveProject) next.changes else it.changes,
                        toastMessage = next.toastMessage ?: str(R.string.ws_bg_chat_finished, finishedLabel),
                    )
                }
                if (pendingFollowUps.any { it.chatId != null && chatKey(it.projectId, it.chatId) == eventKey }) {
                    viewModelScope.launch {
                        delay(150)
                        if (!keyToSession.containsKey(eventKey)) startNextFollowUp(preferredKey = eventKey)
                    }
                }
            } else {
                runningSessions[eventKey] = updatedSnapshot
                if (isSnapshotActiveProject) {
                    _state.update { it.copy(changes = next.changes) }
                }
                persistBackgroundSnapshot(updatedSnapshot, includeLiveProcess = true)
            }
            if (event is RuntimeEvent.FilesChanged || event is RuntimeEvent.SessionCompleted) {
                if (event is RuntimeEvent.FilesChanged) invalidateFolderMetadata(snapshot.projectId, event.paths)
                touchProject(snapshot.projectId)
                if (isSnapshotActiveProject) refreshProjectFiles()
            }
            return
        }

        // Ignore stale events that do not belong to the active chat's session.
        if (eventKey == null && _state.value.activeSessionId != null && _state.value.activeSessionId != event.sessionId) {
            return
        }

        _state.update { current -> reduceRuntimeEvent(current, event) }
        if (isTerminal) {
            val finishedKey = eventKey ?: activeKey
            sessionToKey.remove(event.sessionId)
            if (finishedKey != null) {
                keyToSession.remove(finishedKey, event.sessionId)
                runningSessions.remove(finishedKey)
            }
            syncRunningIndicators()
            activeRuntimeRequest = null
            failedApiKeyIds.clear()
            steeringToFollowUp = false
            val wasManuallyStopped = finishedKey != null && manuallyStoppedKeys.remove(finishedKey)
            if (!wasManuallyStopped && finishedKey != null && pendingFollowUps.any {
                    it.chatId != null && chatKey(it.projectId, it.chatId) == finishedKey
                }
            ) {
                viewModelScope.launch {
                    delay(150)
                    if (!keyToSession.containsKey(finishedKey)) startNextFollowUp(preferredKey = finishedKey)
                }
            }
        }
        if (event is RuntimeEvent.FilesChanged || event is RuntimeEvent.SessionCompleted) {
            _state.value.activeProject?.id?.let { projectId ->
                if (event is RuntimeEvent.FilesChanged) invalidateFolderMetadata(projectId, event.paths)
                touchProject(projectId)
            }
            refreshProjectFiles()
        }
        persistMessages(includeLiveProcess = true)
    }

    private fun reduceRuntimeEvent(current: AppUiState, event: RuntimeEvent): AppUiState {
        return if (!current.isRunning) {
            current
        } else if (current.activeSessionId != null && current.activeSessionId != event.sessionId) {
            current
        } else when (event) {
                is RuntimeEvent.SessionStarted -> current.copy(
                    activeSessionId = event.sessionId,
                    activity = current.activity.mapIndexed { index, item -> if (index == 0) item.copy(isComplete = true) else item },
                )
                is RuntimeEvent.AssistantDelta -> {
                    val timeline = if (current.liveThinking || current.liveProcess.any { !isNoisyRuntimeItem(it) }) {
                        finishWorkSegment(current)
                    } else {
                        current
                    }
                    val lastMessage = timeline.messages.lastOrNull()
                    if (lastMessage != null && !lastMessage.fromUser && lastMessage.workItems.isEmpty() && lastMessage.workedMillis == 0L) {
                        timeline.copy(messages = timeline.messages.dropLast(1) + lastMessage.copy(text = lastMessage.text + event.text))
                    } else {
                        timeline.copy(messages = timeline.messages + ChatMessage(fromUser = false, text = event.text))
                    }
                }
                is RuntimeEvent.ReasoningProgress -> {
                    val existingIndex = current.liveProcess.indexOfLast { it.title == "Think" }
                    // The request-level Think summary is seeded once in sendPrompt.
                    // After that segment has been committed to the timeline, later
                    // agent turns must not repeat the same request summary.
                    if (existingIndex < 0) return current
                    val reasoning = ActivityItem(
                        title = "Think",
                        detail = current.liveProcess.getOrNull(existingIndex)?.detail
                            ?: requestPlanningSummary(current.currentTaskRequest.orEmpty(), current.agentKind),
                        isComplete = false,
                    )
                    val process = if (existingIndex >= 0) {
                        current.liveProcess.toMutableList().also { it[existingIndex] = reasoning }
                    } else {
                        current.liveProcess + reasoning
                    }
                    current.copy(
                        liveProcess = process,
                        liveThinking = true,
                        workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                    )
                }
                is RuntimeEvent.ReasoningSummary -> {
                    val summary = event.summary.trim()
                    val process = current.liveProcess.toMutableList()
                    val existingIndex = process.indexOfLast { !it.isComplete && it.title == "Think" }
                    if (event.startsNewBlock) {
                        process.indices.forEach { index ->
                            if (!process[index].isComplete) process[index] = process[index].copy(isComplete = true)
                        }
                        val initial = summary.ifBlank { str(R.string.vm_thinking) }
                        val replaceFallback = current.activeThinkingBlockId == null &&
                            process.size == 1 && process.first().title == "Think"
                        if (replaceFallback) {
                            process[0] = ActivityItem("Think", initial, event.isFinal)
                        } else {
                            process += ActivityItem("Think", initial, event.isFinal)
                        }
                    } else if (current.activeThinkingBlockId == event.blockId && existingIndex >= 0 && summary.isNotBlank()) {
                        process[existingIndex] = process[existingIndex].copy(
                            detail = summary,
                            isComplete = event.isFinal,
                        )
                    } else if (summary.isNotBlank() && event.blockId != current.lastFinishedThinkingBlockId) {
                        // The block's opening frame was lost or throttled away. Show the
                        // thinking anyway instead of dropping every update (#88).
                        process.indices.forEach { index ->
                            if (!process[index].isComplete) process[index] = process[index].copy(isComplete = true)
                        }
                        process += ActivityItem("Think", summary, event.isFinal)
                    } else if (event.isFinal && existingIndex >= 0 && current.activeThinkingBlockId == event.blockId) {
                        process[existingIndex] = process[existingIndex].copy(isComplete = true)
                    } else {
                        return current
                    }
                    current.copy(
                        liveProcess = process,
                        liveThinking = !event.isFinal,
                        activeThinkingBlockId = if (event.isFinal) null else event.blockId,
                        lastFinishedThinkingBlockId = if (event.isFinal) event.blockId else current.lastFinishedThinkingBlockId,
                        workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                    )
                }
                is RuntimeEvent.ToolStarted -> {
                    val planned = current.copy(
                        liveProcess = current.liveProcess.map { item ->
                            if (!item.isComplete) item.copy(isComplete = true) else item
                        },
                        liveThinking = false,
                        activeThinkingBlockId = null,
                        activity = (listOf(
                            ActivityItem("Running ${event.toolName}", event.detail, false, isCommand = event.toolName == "Bash"),
                        ) + current.activity.map { if (!it.isComplete) it.copy(isComplete = true) else it })
                            .take(MAX_VISIBLE_WORK_ITEMS),
                    )
                    appendWorkItem(
                        planned,
                        ActivityItem("Running ${event.toolName}", event.detail, false, isCommand = event.toolName == "Bash"),
                    )
                }
                is RuntimeEvent.ToolProgress -> {
                    val runningIndex = current.liveProcess.indexOfLast {
                        !it.isComplete && it.title == "Running ${event.toolName}"
                    }
                    if (runningIndex < 0) current else current.copy(
                        liveProcess = current.liveProcess.toMutableList().also { items ->
                            items[runningIndex] = boundedActivityItem(
                                items[runningIndex].copy(detail = event.detail),
                            )
                        },
                    )
                }
                is RuntimeEvent.RuntimeLog -> appendWorkItem(
                    current.copy(activity = listOf(ActivityItem(event.title, event.detail)) + current.activity),
                    ActivityItem(event.title, event.detail),
                )
                is RuntimeEvent.ToolRequested -> {
                    if (shouldAutoApprove(event.request, current.permissionMode)) {
                        viewModelScope.launch { activeRuntime().respondToApproval(event.request, true) }
                        appendWorkItem(
                            current.copy(
                                pendingApproval = null,
                                activity = listOf(ActivityItem(str(R.string.vm_action_approved), event.request.explanation, false)) + current.activity,
                            ),
                            ActivityItem(str(R.string.vm_action_approved), event.request.explanation, false),
                        )
                    } else {
                        appendWorkItem(current.copy(
                            pendingApproval = event.request,
                            activity = listOf(ActivityItem(str(R.string.vm_waiting_approval), event.request.explanation, false)) + current.activity,
                        ), ActivityItem(str(R.string.vm_waiting_approval), event.request.explanation, false))
                    }
                }
                is RuntimeEvent.ToolApproved -> appendWorkItem(current.copy(
                    pendingApproval = null,
                    activity = listOf(ActivityItem(str(R.string.vm_applying_approved), str(R.string.vm_editing_project_files), false)) + current.activity,
                ), ActivityItem(str(R.string.vm_action_approved), str(R.string.vm_agent_continuing, current.agentKind.localizedTitle(getApplication())), false))
                is RuntimeEvent.ToolRejected -> appendWorkItem(current.copy(
                    pendingApproval = null,
                ), ActivityItem(str(R.string.vm_action_rejected), str(R.string.vm_agent_continue_without, current.agentKind.localizedTitle(getApplication()))))
                is RuntimeEvent.ToolCompleted -> {
                    // Bridges fill empty tool results with English placeholders; translate for display.
                    val summary = when (event.summary) {
                        "Tool failed" -> str(R.string.md_tool_failed)
                        "Completed successfully" -> str(R.string.md_tool_completed_successfully)
                        else -> event.summary
                    }
                    val runningIndex = current.liveProcess.indexOfLast {
                        !it.isComplete && it.title == "Running ${event.toolName}"
                    }
                    val process = if (runningIndex >= 0) {
                        current.liveProcess.toMutableList().also { items ->
                            val runningItem = items[runningIndex]
                            items[runningIndex] = ActivityItem(
                                "${event.toolName} completed",
                                runningItem.detail.ifBlank { summary },
                                isCommand = event.toolName == "Bash",
                            ).let(::boundedActivityItem)
                        }
                    } else {
                        current.liveProcess + boundedActivityItem(ActivityItem(
                            "${event.toolName} completed",
                            summary,
                            isCommand = event.toolName == "Bash",
                        ))
                    }
                    current.copy(
                        activity = (listOf(ActivityItem(summary, event.toolName)) + current.activity)
                            .take(MAX_VISIBLE_WORK_ITEMS),
                        liveProcess = process.takeLast(MAX_VISIBLE_WORK_ITEMS),
                        liveThinking = false,
                        workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                    )
                }
                is RuntimeEvent.FilesChanged -> current.copy(
                    changes = event.changes,
                    liveThinking = false,
                    liveProcess = if (event.paths.isEmpty()) current.liveProcess else current.liveProcess +
                        ActivityItem(
                            str(R.string.vm_files_changed),
                            event.paths.take(4).joinToString(", ") + if (event.paths.size > 4) " " + str(R.string.vm_files_more, event.paths.size - 4) else "",
                        ),
                    workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                )
                is RuntimeEvent.PreviewStarted -> current.copy(
                    previewReady = true,
                    previewUrl = event.url,
                    activity = listOf(ActivityItem(str(R.string.vm_preview_ready), event.url)) + current.activity,
                    liveProcess = current.liveProcess + ActivityItem(str(R.string.vm_preview_ready), event.url),
                    liveThinking = false,
                    workSegmentStartedAtMillis = current.workSegmentStartedAtMillis ?: System.currentTimeMillis(),
                )
                is RuntimeEvent.SessionCompleted -> {
                    val finishedAt = System.currentTimeMillis()
                    attachTaskDuration(finishWorkSegment(current, finishedAt), finishedAt).copy(
                        isRunning = false,
                        runningChatId = null,
                        runningProjectId = null,
                        activeSessionId = null,
                        activity = listOf(ActivityItem(str(R.string.vm_task_completed), str(R.string.vm_agent_finished, current.agentKind.localizedTitle(getApplication())))) +
                            current.activity.map { if (!it.isComplete) it.copy(isComplete = true) else it },
                        taskFinishedAtMillis = finishedAt,
                        currentTaskRequest = null,
                    )
                }
                is RuntimeEvent.SessionFailed -> {
                    val finishedAt = System.currentTimeMillis()
                    val displayReason = localizedFailureReason(event.reason)
                    attachTaskDuration(
                        finishWorkSegment(
                            appendWorkItem(current, ActivityItem("Task stopped", displayReason)),
                            finishedAt,
                        ),
                        finishedAt,
                    ).copy(
                        isRunning = false,
                        runningChatId = null,
                        runningProjectId = null,
                        activeSessionId = null,
                        pendingApproval = null,
                        toastMessage = displayReason.takeIf {
                            event.reason.contains("user not found", true) ||
                                event.reason.contains("API key", true) ||
                                event.reason.contains("authentication", true)
                        },
                        activity = listOf(ActivityItem("Task stopped", displayReason)) + current.activity,
                        taskFinishedAtMillis = finishedAt,
                        currentTaskRequest = null,
                    )
                }
            }
    }

    private fun retryWithNextApiKey(event: RuntimeEvent.SessionFailed): Boolean {
        val current = _state.value
        if (current.agentKind == AgentKind.ANTIGRAVITY) return false
        if (!current.isRunning || current.activeSessionId != event.sessionId) return false
        if (!isApiKeyFailure(event.reason)) return false
        val request = activeRuntimeRequest ?: return false
        val credentials = vault.credentials(request.provider.kind.name)
        val active = credentials.firstOrNull { it.isActive } ?: return false
        failedApiKeyIds += active.id
        val next = credentials.firstOrNull { it.id !in failedApiKeyIds } ?: return false
        if (!vault.activate(request.provider.kind.name, next.id)) return false
        _state.update {
            it.copy(
                activeSessionId = null,
                activeApiKeyName = next.name,
                toastMessage = str(R.string.vm_key_switched_toast, active.name, next.name),
                liveProcess = it.liveProcess + ActivityItem(str(R.string.vm_api_key_switched), str(R.string.vm_using_key, next.name), true),
            )
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            request.runtime.startSession(
                request.project.id,
                request.project.slug,
                request.project.kind,
                request.prompt,
                request.history,
                request.provider,
                request.selectedSkill,
            )
        }
        return true
    }

    /**
     * Runtime bridges report failures in English (matched by [isApiKeyFailure] and the toast
     * check), so known reasons are translated only for display.
     */
    private fun localizedFailureReason(reason: String): String {
        val trimmed = reason.trim()
        Regex("^No API key is saved for (.+)\\.$").matchEntire(trimmed)?.let { match ->
            val name = match.groupValues[1]
            val kind = ProviderKind.entries.firstOrNull { it.title == name }
            return str(R.string.md_reason_no_api_key, kind?.localizedTitle(getApplication()) ?: name)
        }
        Regex("^(Claude Code|DeepSeek Harness) stopped with exit code (-?\\d+)$").matchEntire(trimmed)?.let { match ->
            return str(R.string.md_reason_agent_exit_code, match.groupValues[1], match.groupValues[2].toInt())
        }
        Regex("^Antigravity exited with code (-?\\d+)$").matchEntire(trimmed)?.let { match ->
            return str(R.string.md_reason_antigravity_exit_code, match.groupValues[1].toInt())
        }
        return when (trimmed) {
            "Stopped by user" -> str(R.string.md_reason_stopped_by_user)
            "User not found. Check the API key and provider account." -> str(R.string.md_reason_user_not_found)
            "The provider rejected the saved API key." -> str(R.string.md_reason_key_rejected)
            "Runtime verification failed. Nothing unverified was executed." -> str(R.string.md_reason_verification_failed)
            "The real Claude Code runtime could not start." -> str(R.string.md_reason_claude_could_not_start)
            "Claude Code reported an error" -> str(R.string.md_reason_claude_reported_error)
            "Antigravity CLI is not installed." -> str(R.string.md_reason_antigravity_cli_missing_short)
            "Antigravity needs Google sign-in. Open Settings → Coding agent." -> str(R.string.md_reason_antigravity_signin)
            "Your Antigravity account is out of credits. Check the account plan or wait for credits to reset." -> str(R.string.md_reason_antigravity_no_credits)
            "Antigravity reached the 60-minute task limit. Your files were kept." -> str(R.string.md_reason_antigravity_time_limit)
            "The selected Antigravity model is unavailable. Refresh models in Settings." -> str(R.string.md_reason_antigravity_model_unavailable)
            "Antigravity could not complete the task." -> str(R.string.md_reason_antigravity_failed)
            "Claude subscription login is not supported by DeepSeek Harness. Pick a key-based provider in Settings." -> str(R.string.vm_dsh_claude_unsupported)
            "DeepSeek Harness stopped before processing the prompt" -> str(R.string.md_reason_dsh_stopped_before_prompt)
            "No API key reached DeepSeek Harness. Re-save the provider key in Settings." -> str(R.string.md_reason_dsh_no_key)
            "DeepSeek Harness could not start." -> str(R.string.md_reason_dsh_could_not_start)
            "DeepSeek Harness reported an unspecified error" -> str(R.string.md_reason_dsh_unspecified)
            "DeepSeek Harness turn failed" -> str(R.string.md_reason_dsh_turn_failed)
            "DeepSeek Harness was blocked from completing the task" -> str(R.string.md_reason_dsh_blocked)
            "No Claude subscription token is saved. Add one from Agent → AI provider." -> str(R.string.md_reason_no_claude_token)
            "DeepSeek Harness is not installed. Open Settings → Coding agent to install it." -> str(R.string.md_reason_dsh_not_installed)
            "Antigravity CLI is not installed. Open Settings → Coding agent to install it." -> str(R.string.md_reason_antigravity_not_installed)
            "Antigravity did not answer. Try again." -> str(R.string.vm_antigravity_no_answer)
            else -> reason
        }
    }

    private fun isApiKeyFailure(reason: String): Boolean {
        val value = reason.lowercase()
        return "api key" in value || "authentication" in value || "user not found" in value ||
            "http 401" in value || "http 403" in value || "http 429" in value ||
            "expired" in value || "quota" in value || "rate limit" in value
    }

    private fun touchProject(projectId: String) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            val updatedProjects = current.projects.map { p ->
                if (p.id == projectId) p.copy(updatedAtMillis = now) else p
            }
            val active = if (current.activeProject?.id == projectId) current.activeProject?.copy(updatedAtMillis = now) else current.activeProject
            current.copy(projects = updatedProjects, activeProject = active)
        }
        preferences.saveProjects(_state.value.projects)
    }

    private fun persistMessages(includeLiveProcess: Boolean = true) {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        val liveItems = if (includeLiveProcess) {
            current.liveProcess.takeLast(MAX_VISIBLE_WORK_ITEMS)
                .map(::boundedActivityItem)
                .filterNot(::isNoisyRuntimeItem)
        } else {
            emptyList()
        }
        val messages = if (liveItems.isEmpty() && !current.liveThinking) {
            current.messages
        } else {
            val startedAt = current.workSegmentStartedAtMillis ?: current.taskStartedAtMillis ?: System.currentTimeMillis()
            current.messages + ChatMessage(
                id = "interrupted-${current.activeSessionId ?: chatId}",
                fromUser = false,
                text = "",
                workItems = liveItems.map { it.copy(isComplete = true) } + ActivityItem(
                    str(R.string.vm_task_interrupted),
                    str(R.string.vm_task_interrupted_detail),
                ),
                workedMillis = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
            )
        }
        transcriptWrites.trySend(TranscriptWrite(project.id, chatId, messages))
    }

    private fun boundedActivityItem(item: ActivityItem): ActivityItem {
        if (item.detail.length <= MAX_ACTIVITY_DETAIL_CHARS) return item
        return item.copy(
            detail = "… Earlier output omitted …\n" + item.detail.takeLast(MAX_ACTIVITY_DETAIL_CHARS),
        )
    }

    private fun updateChatTitleFromMessages(
        projectId: String,
        chatId: String?,
        messages: List<ChatMessage>,
        touchTimestamp: Boolean = true,
    ) {
        if (chatId == null) return
        val newTitle = preferences.latestChatPreviewTitle(messages) ?: str(R.string.vm_new_chat)
        val now = System.currentTimeMillis()
        val isActiveProject = _state.value.activeProject?.id == projectId
        if (isActiveProject) {
            _state.update { current ->
                val chats = current.projectChats.map { chat ->
                    if (chat.id == chatId) {
                        chat.copy(
                            title = if (chat.isCustomTitle) chat.title else newTitle,
                            updatedAtMillis = if (touchTimestamp) now else chat.updatedAtMillis,
                        )
                    } else chat
                }.sortedByDescending { it.updatedAtMillis }
                current.copy(projectChats = chats)
            }
            preferences.saveProjectChats(projectId, _state.value.projectChats)
        } else {
            val chats = preferences.loadProjectChats(projectId).map { chat ->
                if (chat.id == chatId) {
                    chat.copy(
                        title = if (chat.isCustomTitle) chat.title else newTitle,
                        updatedAtMillis = if (touchTimestamp) now else chat.updatedAtMillis,
                    )
                } else chat
            }.sortedByDescending { it.updatedAtMillis }
            preferences.saveProjectChats(projectId, chats)
        }
    }

    private fun syncActiveChatTitleFromMessages() {
        val current = _state.value
        val project = current.activeProject ?: return
        val chatId = current.activeChatId ?: return
        updateChatTitleFromMessages(project.id, chatId, current.messages, touchTimestamp = false)
    }

    fun syncProjectChatTitles() {
        val snapshot = _state.value
        val project = snapshot.activeProject ?: return
        val activeChatId = snapshot.activeChatId
        val activeMessages = snapshot.messages
        val chatsSnapshot = snapshot.projectChats
        val runningSnapshots = runningSessions.toMap()
        viewModelScope.launch(Dispatchers.IO) {
            var changed = false
            val updated = chatsSnapshot.map { chat ->
                if (chat.isCustomTitle) return@map chat
                val msgs = when {
                    chat.id == activeChatId -> activeMessages
                    else -> runningSnapshots[chatKey(project.id, chat.id)]?.messages
                        ?: preferences.loadMessages(project.id, chat.id)
                }
                val latestTitle = preferences.latestChatPreviewTitle(msgs) ?: return@map chat
                if (chat.title != latestTitle) {
                    changed = true
                    chat.copy(title = latestTitle)
                } else {
                    chat
                }
            }
            if (!changed) return@launch
            if (_state.value.activeProject?.id != project.id) return@launch
            _state.update { current ->
                val byId = updated.associateBy { it.id }
                val snapshotById = chatsSnapshot.associateBy { it.id }
                val merged = current.projectChats.map { chat ->
                    val refreshed = byId[chat.id] ?: return@map chat
                    val orig = snapshotById[chat.id] ?: return@map chat
                    if (!chat.isCustomTitle && refreshed.title != chat.title && chat.updatedAtMillis == orig.updatedAtMillis) {
                        chat.copy(title = refreshed.title)
                    } else chat
                }
                current.copy(projectChats = merged)
            }
            preferences.saveProjectChats(project.id, _state.value.projectChats)
        }
    }

    override fun onCleared() {
        stopAndroidLogcat()
        super.onCleared()
    }

    companion object {
        /** A long-running agent can poll a managed command hundreds of times. Keep the chat
         * responsive by retaining the latest useful steps instead of composing an unbounded list. */
        private const val MAX_VISIBLE_WORK_ITEMS = 32
        private val DEFERRED_FOLDER_METADATA_NAMES = setOf(".git", ".gradle", "build", "node_modules")
        private const val MAX_ACTIVITY_DETAIL_CHARS = 8_000
        private const val NOISY_ITEM_SCAN_CHARS = 320
        private const val TRANSCRIPT_WRITE_DEBOUNCE_MS = 500L
        private const val DIAGNOSTICS_REFRESH_COOLDOWN_MS = 1_000L
        private const val RECENT_EXIT_CACHE_MS = 60_000L
        private const val MINIMUM_INITIALIZATION_SCREEN_MS = 3_000L
        private const val MAX_EDITABLE_FILE_BYTES = 512_000L
        private const val MAX_PROJECT_TERMINAL_HISTORY = 100
        private const val MAX_PROJECT_TERMINAL_OUTPUT = 200_000
        private const val MAX_ANDROID_BUILD_LOG = 300_000
        private const val MAX_LOGCAT_LINES = 5_000
        private const val MEMORY_PRESSURE_TERMINAL_LINES = 20
        private const val MEMORY_PRESSURE_LOGCAT_LINES = 500
        private const val MEMORY_PRESSURE_TEXT_CHARS = 64 * 1024
        const val LOGCAT_GRANT_COMMAND = "adb shell pm grant com.jarves.mh android.permission.READ_LOGS"
        private const val MAX_ATTACHMENTS_PER_MESSAGE = 500
        private const val MAX_PROCESS_OUTPUT_BYTES = 512 * 1024
        private const val ANTIGRAVITY_MODELS_TIMEOUT_MS = 90_000L
        private const val ANTIGRAVITY_MODELS_MAX_AGE_MS = 24 * 60 * 60_000L
        private const val MAX_ATTACHMENT_BYTES = 25L * 1024L * 1024L
        private const val MAX_VIDEO_ATTACHMENT_BYTES = 200L * 1024L * 1024L
        private const val MAX_UPLOAD_BYTES = 8L * 1024L * 1024L * 1024L
        private const val MAX_IMPORTED_PROJECT_BYTES = 8L * 1024L * 1024L * 1024L
        private const val MAX_IMPORTED_ZIP_ENTRIES = 100_000
        private const val LEGACY_GITHUB_TOKEN_KEY = "GITHUB_APP"
        private const val GITHUB_DEVICE_URL = "https://github.com/login/device"
        private val GITHUB_DEVICE_CODE = Regex("\\b[A-Z0-9]{4}-[A-Z0-9]{4}\\b")
        private const val TEST_PROVIDER_DEFAULTS_VERSION = 1
        private const val TEST_OPENROUTER_BASE_URL = "https://openrouter.ai/api"
        private const val TEST_OPENROUTER_MODEL = "stealth/ox-alpha"
    }
}

/**
 * Pulls model ids out of `agy models` output. Tolerates bullets ("*", "-", "•", ">"), a header
 * line, and "Display Name (model-id)" rows so new model families appear as agy lists them.
 */
internal fun parseAntigravityModelList(lines: Sequence<String>): List<String> {
    val id = Regex("[a-z0-9][a-z0-9._-]*[a-z0-9]")
    val inParentheses = Regex("\\(([a-z0-9][a-z0-9._-]*[a-z0-9])\\)")
    return lines.mapNotNull { raw ->
        val line = raw.trim().trimStart('*', '-', '•', '>', '·', ' ', '\t').trim()
        if (line.isEmpty() || line.endsWith(":") || line.startsWith("error", ignoreCase = true)) return@mapNotNull null
        inParentheses.find(line)?.groupValues?.get(1)?.takeIf { it.contains('-') }
            ?: line.split(Regex("\\s+"), limit = 2).first().takeIf { token ->
                id.matches(token) && token.contains('-')
            }
    }.distinct().toList()
}

/** Bash script for the Files tab's "Commit & push" action. [message] is quoted safely. */
internal fun gitCommitAndPushScript(message: String, ghPath: String): String {
    val quotedMessage = "'" + message.replace("'", "'\\''") + "'"
    return """
        set -u
        gh=${'$'}{MH_GH:-$ghPath}
        if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
          echo "This project is not a Git repository."; exit 1
        fi
        login=""
        if [ -x "${'$'}gh" ] && "${'$'}gh" auth status >/dev/null 2>&1; then
          "${'$'}gh" auth setup-git >/dev/null 2>&1 || true
          login=${'$'}("${'$'}gh" api user --jq .login 2>/dev/null || true)
        fi
        git config user.name >/dev/null 2>&1 || git config user.name "${'$'}{login:-Mobile Harness}"
        git config user.email >/dev/null 2>&1 || git config user.email "${'$'}{login:-mobile-harness}@users.noreply.github.com"
        git add -A || exit 1
        if git diff --cached --quiet; then
          echo "Nothing new to commit."
        else
          git commit -m $quotedMessage || exit 1
        fi
        if ! git remote get-url origin >/dev/null 2>&1; then
          echo "No 'origin' remote is set. Add one with: git remote add origin <url>"; exit 1
        fi
        GIT_TERMINAL_PROMPT=0 git push -u origin HEAD
    """.trimIndent() + "\n"
}

