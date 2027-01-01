package com.jarves.mh.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import com.jarves.mh.R
import com.jarves.mh.data.ApiKeyInfo
import com.jarves.mh.model.AgentKind
import com.jarves.mh.model.DSH_PROTOCOL_PROVIDERS
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.defaultDshApiForProvider
import com.jarves.mh.model.inferredDshApiForUrl
import com.jarves.mh.model.providersForAgent
import com.jarves.mh.network.ConnectionValidation
import com.jarves.mh.network.DiscoveredModel
import com.jarves.mh.network.ModelDiscoveryResult
import com.jarves.mh.runtime.AntigravityAuthStatus
import com.jarves.mh.ui.theme.PocketBlue
import com.jarves.mh.ui.theme.PocketOrange
import kotlinx.coroutines.launch

private data class KeyConnectionStatus(
    val message: String,
    val successful: Boolean? = null,
    val providerMessage: String? = null,
    val label: String = if (successful == true) "Verified" else "Failed",
)

@Composable
private fun localizeAgentInstallMessage(message: String): String {
    val trimmed = message.trim().removePrefix("• ").removePrefix("- ").trim()
    return if (trimmed.startsWith("Downloading ") && trimmed.endsWith(" bundle")) {
        stringResource(
            R.string.runtime_msg_downloading_bundle,
            trimmed.removePrefix("Downloading ").removeSuffix(" bundle"),
        )
    } else {
        message
    }
}

/**
 * Formats Antigravity model identifiers into human-friendly names without a fixed table, so new
 * families agy starts listing (for example gemini-4-argon or claude-sonnet-5-5) read correctly.
 * "gemini-3.8-flash-high" → "Gemini 3.8 Flash (High)", "claude-opus-4-6-thinking" →
 * "Claude Opus 4.6 (Thinking)". The medium effort is the default and is not labelled.
 */
internal fun formatAntigravityModelName(id: String): String {
    val tokens = id.trim().split('-').filter(String::isNotEmpty).toMutableList()
    if (tokens.isEmpty()) return id
    val qualifiers = mutableListOf<String>()
    while (tokens.size > 1) {
        when (tokens.last().lowercase(java.util.Locale.ROOT)) {
            "high" -> qualifiers.add(0, "High")
            "low" -> qualifiers.add(0, "Low")
            "minimal" -> qualifiers.add(0, "Minimal")
            "thinking" -> qualifiers.add(0, "Thinking")
            "medium" -> Unit
            else -> break
        }
        tokens.removeAt(tokens.lastIndex)
    }
    val words = mutableListOf<String>()
    for (token in tokens) {
        val previous = words.lastOrNull()
        // Claude-style versions are split into separate numbers: "4-6" means 4.6.
        if (token.all(Char::isDigit) && token.length <= 2 && previous != null &&
            previous.all { it.isDigit() } && !previous.contains('.')
        ) {
            words[words.lastIndex] = "$previous.$token"
            continue
        }
        words += when (token.lowercase(java.util.Locale.ROOT)) {
            "gpt" -> "GPT"
            "oss" -> "OSS"
            else -> if (token.any(Char::isDigit) && token.any(Char::isLetter)) {
                token.uppercase(java.util.Locale.ROOT)
            } else {
                token.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString() }
            }
        }
    }
    val name = words.joinToString(" ")
    return if (qualifiers.isEmpty()) name else "$name (${qualifiers.joinToString(", ")})"
}

/** Returns tier classification badges for Antigravity models. */
@Composable
internal fun formatAntigravityModelTier(id: String): String {
    val geminiMajor = Regex("gemini-(\\d+)").find(id)?.groupValues?.get(1)?.toIntOrNull()
    return when {
        id.contains("claude") -> "Anthropic"
        id.contains("gpt") -> stringResource(R.string.st_tier_open_source)
        id.contains("-pro") -> stringResource(R.string.st_tier_pro_reasoning)
        geminiMajor != null && geminiMajor >= 4 -> stringResource(R.string.agent_recommended)
        id.contains("3.8") -> stringResource(R.string.agent_recommended)
        id.contains("3.6") -> stringResource(R.string.st_tier_stable)
        else -> ""
    }
}

/**
 * Dedicated Agent + AI connection hub.
 *
 * Replaces the old dashboard Terminal tab. Terminal is now a FAB
 * on the project/workspace screen; this screen owns:
 *  1. Status hero (active agent + model + connectivity)
 *  2. Coding agent picker + installs + updates
 *  3. AI connection (Antigravity OAuth OR provider + model + API keys)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    state: AppUiState,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    onDiscoverModels: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidateProvider: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onPing: () -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
    getSavedApiKeys: (ProviderKind) -> List<ApiKeyInfo>,
    onAddApiKey: (ProviderKind, String, String) -> List<ApiKeyInfo>,
    onActivateApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onRemoveApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onSelectAgent: (AgentKind) -> Unit = {},
    onInstallAgent: (AgentKind) -> Unit = {},
    onCheckAgentUpdates: () -> Unit = {},
    onUpdateAgent: (AgentKind) -> Unit = {},
    onStartAntigravityLogin: () -> Unit = {},
    onAddAntigravityAccount: () -> Unit = {},
    onCancelAntigravityAddAccount: () -> Unit = {},
    onSwitchAntigravityAccount: (String) -> Unit = {},
    onRemoveAntigravityAccount: (String) -> Unit = {},
    onSubmitAntigravityCode: (String) -> Unit = {},
    onLogoutAntigravity: () -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    onSetAntigravityModel: (String) -> Unit = {},
    onSetAntigravityEffort: (String) -> Unit = {},
    onSetChatGptEffort: (String) -> Unit = {},
    onOpenMcpServers: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedKind by rememberSaveable(state.provider.kind) { mutableStateOf(state.provider.kind) }
    val selectedProviderTitle = stringResource(selectedKind.titleRes())
    val selectedProviderVerifiedMessage = stringResource(
        R.string.agent_connection_verified,
        selectedProviderTitle,
    )
    val verifiedStatusLabel = stringResource(R.string.agent_status_verified)
    var baseUrl by rememberSaveable(state.provider.baseUrl) { mutableStateOf(state.provider.baseUrl) }
    var model by rememberSaveable(state.provider.model) { mutableStateOf(state.provider.model) }
    var dshApi by rememberSaveable(state.provider.dshApi) { mutableStateOf(state.provider.dshApi) }
    var openRouterProviderOrder by rememberSaveable(state.provider.openRouterProviderOrder) {
        mutableStateOf(state.provider.openRouterProviderOrder)
    }
    var openRouterAllowFallbacks by rememberSaveable(state.provider.openRouterAllowFallbacks) {
        mutableStateOf(state.provider.openRouterAllowFallbacks)
    }
    var customHeaders by remember(state.provider.customHeaders) { mutableStateOf(state.provider.customHeaders) }
    var apiKey by rememberSaveable(selectedKind) { mutableStateOf(getSavedApiKey(selectedKind)) }
    var savedKeys by remember(selectedKind, state.activeApiKeyName) {
        mutableStateOf(getSavedApiKeys(selectedKind))
    }
    var newKeyName by rememberSaveable(selectedKind) { mutableStateOf("") }
    var newApiKey by rememberSaveable(selectedKind) { mutableStateOf("") }
    var newKeyVisible by rememberSaveable(selectedKind, savedKeys.isEmpty()) { mutableStateOf(savedKeys.isEmpty()) }
    var models by remember(selectedKind, baseUrl) { mutableStateOf(emptyList<DiscoveredModel>()) }
    var modelSearch by rememberSaveable(selectedKind) { mutableStateOf("") }
    var showModels by rememberSaveable { mutableStateOf(false) }
    var isDiscovering by remember { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }
    var statusProviderMessage by remember { mutableStateOf<String?>(null) }
    var keyConnectionStatuses by remember(selectedKind) {
        mutableStateOf<Map<String, KeyConnectionStatus>>(emptyMap())
    }
    // Antigravity model sheet state
    var showAntigravityModelSheet by rememberSaveable { mutableStateOf(false) }
    var antigravitySearch by rememberSaveable { mutableStateOf("") }
    var antigravityCode by rememberSaveable { mutableStateOf("") }
    var viewedAgent by rememberSaveable { mutableStateOf(state.agentKind) }

    val orderedAgents = remember(state.primaryAgentKind) {
        listOf(state.primaryAgentKind) + AgentKind.entries.filterNot { it == state.primaryAgentKind }
    }
    val viewedAgentInstalled = state.installedAgentVersions.containsKey(viewedAgent)

    val providerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val antigravitySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filteredModels = remember(models, modelSearch) {
        val q = modelSearch.trim()
        if (q.isBlank()) models else models.filter {
            it.id.contains(q, true) || it.displayName.contains(q, true)
        }
    }

    val antigravityModelList = remember(state.antigravityModels) {
        if (state.antigravityModels.isNotEmpty()) state.antigravityModels
        else listOf(
            "gemini-3.8-flash-high",
            "gemini-3.8-flash-medium",
            "gemini-3.6-flash-high",
            "gemini-3.6-flash-medium",
            "gemini-3.6-flash-low",
            "gemini-3.1-pro-high",
            "gemini-3.1-pro-low",
            "claude-sonnet-4-6",
            "claude-opus-4-6-thinking",
            "gpt-oss-120b-medium",
        )
    }

    val filteredAntigravityModels = remember(antigravityModelList, antigravitySearch) {
        val q = antigravitySearch.trim()
        if (q.isBlank()) antigravityModelList
        else antigravityModelList.filter {
            it.contains(q, true) || formatAntigravityModelName(it).contains(q, true)
        }
    }

    fun discoverModels() {
        val effectiveKey = apiKey.trim().ifBlank { newApiKey.trim() }
        val supportsPublicDiscovery = selectedKind == ProviderKind.LLM_ROUTER ||
            selectedKind == ProviderKind.OPENCODE_ZEN ||
            selectedKind == ProviderKind.OPENCODE_GO ||
            selectedKind == ProviderKind.CUSTOM // self-hosted servers often need no key
        if (effectiveKey.isBlank() && !supportsPublicDiscovery) {
            status = context.getString(R.string.st_discover_need_key)
            statusOk = false
            statusProviderMessage = null
            newKeyVisible = true
            showModels = true
            return
        }
        scope.launch {
            isDiscovering = true
            status = context.getString(R.string.st_discovering_models_from, context.getString(selectedKind.titleRes()))
            statusOk = true
            statusProviderMessage = null
            val kind = selectedKind
            val url = if (kind.fixedBaseUrl) kind.defaultBaseUrl else baseUrl.trim()
            val profile = ProviderProfile(
                kind,
                url,
                model.trim(),
                dshApi = dshApi,
                openRouterProviderOrder = openRouterProviderOrder,
                openRouterAllowFallbacks = openRouterAllowFallbacks,
                customHeaders = customHeaders,
            )
            when (val result = onDiscoverModels(profile, effectiveKey)) {
                is ModelDiscoveryResult.Success -> {
                    models = result.models
                    if (apiKey.isBlank() && newApiKey.isNotBlank()) {
                        val keyName = newKeyName.trim().ifBlank { context.getString(R.string.st_key_default_name, context.getString(kind.titleRes())) }
                        savedKeys = onAddApiKey(kind, keyName, newApiKey.trim())
                        apiKey = getSavedApiKey(kind)
                        newKeyName = ""
                        newApiKey = ""
                        newKeyVisible = false
                    }
                    status = context.getString(R.string.st_discovered_models_from, result.models.size, context.getString(selectedKind.titleRes()))
                    statusOk = true
                    statusProviderMessage = null
                    showModels = true
                }
                is ModelDiscoveryResult.Failure -> {
                    status = result.message
                    statusOk = false
                    statusProviderMessage = result.providerMessage
                }
            }
            isDiscovering = false
        }
    }

    // ── Live connection status calculations ──
    val isAntigravity = state.agentKind == AgentKind.ANTIGRAVITY
    val antigravityTesting = isAntigravity && state.apiPingStatus == ApiPingStatus.PINGING
    val antigravityHelloFailed = isAntigravity && state.apiPingStatus == ApiPingStatus.FAILED
    val pillLoading = antigravityTesting || (!isAntigravity && state.apiPingStatus == ApiPingStatus.PINGING)

    val (dot, label, pillBg) = if (isAntigravity) {
        when {
            antigravityTesting -> Triple(PocketOrange, stringResource(R.string.agent_status_testing), PocketOrange.copy(alpha = 0.13f))
            state.antigravityAuth.status != AntigravityAuthStatus.SIGNED_IN || antigravityHelloFailed ->
                Triple(MaterialTheme.colorScheme.error, stringResource(R.string.agent_status_attention), MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
            else -> Triple(Color(0xFF58C9A3), stringResource(R.string.agent_status_online), Color(0xFF58C9A3).copy(alpha = 0.13f))
        }
    } else {
        when (state.apiPingStatus) {
            ApiPingStatus.OK -> Triple(Color(0xFF58C9A3), stringResource(R.string.agent_status_online), Color(0xFF58C9A3).copy(alpha = 0.13f))
            ApiPingStatus.FAILED -> Triple(MaterialTheme.colorScheme.error, stringResource(R.string.agent_status_attention), MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
            ApiPingStatus.PINGING -> Triple(PocketOrange, stringResource(R.string.agent_status_testing), PocketOrange.copy(alpha = 0.13f))
            ApiPingStatus.IDLE -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.agent_status_not_tested), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        }
    }

    // ── Antigravity Model Modal Bottom Sheet ──
    if (showAntigravityModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAntigravityModelSheet = false },
            sheetState = antigravitySheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(horizontal = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.st_select_model), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            stringResource(R.string.st_available_for_antigravity, filteredAntigravityModels.size),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefreshAntigravityModels, enabled = !state.antigravityModelsLoading) {
                        if (state.antigravityModelsLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, stringResource(R.string.provider_refresh_models))
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = antigravitySearch,
                    onValueChange = { antigravitySearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text(stringResource(R.string.st_search_model_or_series)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(12.dp))

                if (filteredAntigravityModels.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.st_no_matching_models_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredAntigravityModels, key = { it }) { modelId ->
                            val isSelected = state.antigravityModel == modelId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) PocketOrange.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetAntigravityModel(modelId)
                                        showAntigravityModelSheet = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatAntigravityModelName(modelId),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                            )
                                            val tier = formatAntigravityModelTier(modelId)
                                            if (tier.isNotEmpty()) {
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    color = if (isSelected) PocketOrange.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(4.dp),
                                                ) {
                                                    Text(
                                                        tier,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            modelId,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    AgentSelectionDot(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Provider Models Modal Bottom Sheet ──
    if (showModels) {
        ModalBottomSheet(
            onDismissRequest = { showModels = false },
            sheetState = providerSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(horizontal = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.provider_available_models), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (models.isEmpty()) selectedKind.localizedTitle() else stringResource(R.string.st_models_filtered_count, filteredModels.size, models.size),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = ::discoverModels, enabled = !isDiscovering) {
                        if (isDiscovering) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = PocketOrange)
                        } else {
                            Icon(Icons.Default.Refresh, stringResource(R.string.provider_refresh_models))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = modelSearch,
                    onValueChange = { modelSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text(stringResource(R.string.st_search_model_or_custom)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(12.dp))

                if (status != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (statusOk) PocketOrange.copy(alpha = 0.09f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (statusOk) PocketOrange.copy(alpha = 0.28f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isDiscovering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 1.6.dp,
                                    color = PocketOrange,
                                )
                            } else {
                                Icon(
                                    if (statusOk) Icons.Default.Info else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (statusOk) PocketOrange else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                status.orEmpty(),
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            }
                            statusProviderMessage?.let { providerMessage ->
                                Text(
                                    stringResource(R.string.st_provider_message, providerMessage),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 23.dp, top = 5.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (isDiscovering) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(32.dp), color = PocketOrange, strokeWidth = 3.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                stringResource(R.string.st_discovering_models_from, selectedKind.localizedTitle()),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (filteredModels.isEmpty()) {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (modelSearch.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PocketOrange.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        model = modelSearch.trim()
                                        modelSearch = ""
                                        showModels = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Check, null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.st_use_custom_model_id), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(modelSearch.trim(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PocketOrange)
                                    }
                                }
                            }
                        }


                        Button(
                            onClick = ::discoverModels,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.st_discover_models_from_api))
                        }

                        val recommended = remember(selectedKind, context) { defaultModelsForProvider(selectedKind, context) }
                        if (recommended.isNotEmpty()) {
                            Text(
                                stringResource(R.string.st_recommended_models),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            recommended.forEach { opt ->
                                val isSelected = model == opt.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) PocketOrange.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            model = opt.id
                                            modelSearch = ""
                                            showModels = false
                                        },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                opt.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                opt.id,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        AgentSelectionDot(selected = isSelected)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (modelSearch.isNotBlank() && filteredModels.none { it.id.equals(modelSearch.trim(), ignoreCase = true) }) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PocketOrange.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            model = modelSearch.trim()
                                            modelSearch = ""
                                            showModels = false
                                        },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.Check, null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(R.string.st_use_custom_model_id), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(modelSearch.trim(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PocketOrange)
                                        }
                                    }
                                }
                            }
                        }
                        items(filteredModels, key = { it.id }) { option ->
                            val isSelected = model == option.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) PocketOrange.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        model = option.id
                                        modelSearch = ""
                                        showModels = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                option.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (option.isFree) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.st_free), color = Color(0xFF58C99C), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (option.displayName != option.id) {
                                            Text(
                                                option.id,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    AgentSelectionDot(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.padding(top = 4.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(stringResource(R.string.agent_screen_title), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(
                                if (isAntigravity) {
                                    "Antigravity · ${formatAntigravityModelName(state.antigravityModel)}"
                                } else {
                                    "${state.agentKind.localizedTitle()} · ${model.ifBlank { selectedKind.localizedTitle() }}"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    // Top Bar Live Status Pill
                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, dot.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(6.5.dp).background(dot, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (pillLoading) stringResource(R.string.provider_checking) else label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = dot,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── 1. Compact 3-Way Segmented Engine Selector ──
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            orderedAgents.forEach { agent ->
                                val isSelected = viewedAgent == agent
                                val installedVersion = state.installedAgentVersions[agent]
                                val isInstalled = installedVersion != null
                                val updateAvailable = state.agentUpdates.containsKey(agent)
                                val shortTitle = when (agent) {
                                    AgentKind.ANTIGRAVITY -> "Antigravity"
                                    AgentKind.DEEPSEEK_HARNESS -> "DeepSeek"
                                    AgentKind.CLAUDE_CODE -> "Claude Code"
                                    AgentKind.CHATGPT -> "ChatGPT"
                                    AgentKind.FREE_LLM -> "FreeLLM"
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
                                    modifier = Modifier
                                        .clickable(enabled = state.agentInstalling == null) {
                                            viewedAgent = agent
                                            if (isInstalled) onSelectAgent(agent)
                                        },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                shortTitle,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                            if (updateAvailable) {
                                                Spacer(Modifier.width(3.dp))
                                                Box(Modifier.size(5.dp).background(PocketOrange, CircleShape))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.agentInstalling == viewedAgent) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.6.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        state.agentMessage?.let { localizeAgentInstallMessage(it) }
                                            ?: stringResource(R.string.agent_installing_binary),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { state.agentProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val downloaded = state.agentDownloadedBytes
                                val total = state.agentTotalBytes
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth()) {
                                    Text(
                                        if (downloaded != null || total != null) {
                                            buildString {
                                                append(formatAgentBytes(downloaded ?: 0L))
                                                total?.let { append(" / ${formatAgentBytes(it)}") }
                                            }
                                        } else {
                                            stringResource(R.string.st_processing_files)
                                        },
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        buildString {
                                            append("${(state.agentProgress * 100).toInt()}%")
                                            state.agentBytesPerSecond?.takeIf { it > 0L }?.let {
                                                append(" · ${formatAgentBytes(it)}/s")
                                            }
                                        },
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else if (!viewedAgentInstalled) {
                        val viewedAgentTitle = stringResource(
                            when (viewedAgent) {
                                AgentKind.CLAUDE_CODE -> R.string.agent_title_claude
                                AgentKind.DEEPSEEK_HARNESS -> R.string.agent_title_deepseek
                                AgentKind.ANTIGRAVITY -> R.string.agent_title_antigravity
                                AgentKind.CHATGPT -> R.string.agent_title_chatgpt
                                AgentKind.FREE_LLM -> R.string.agent_title_freellm
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    stringResource(R.string.agent_not_installed, viewedAgentTitle),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.agent_install_description, viewedAgent.downloadNote),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { onInstallAgent(viewedAgent) },
                                    enabled = state.agentInstalling == null,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(stringResource(R.string.agent_install_action, viewedAgentTitle), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Primary Configuration Card (Antigravity OR ChatGPT OR Provider) ──
            item {
                if (!viewedAgentInstalled || viewedAgent != state.agentKind) {
                    // Switching happens directly from the top tab bar.
                } else if (state.agentKind == AgentKind.CHATGPT) {
                    var chatGptKeyDraft by remember { mutableStateOf("") }
                    var chatGptAccountName by remember { mutableStateOf("") }
                    var showChatGptKey by remember { mutableStateOf(false) }
                    var showChatGptSwitcher by remember { mutableStateOf(false) }
                    var showChatGptAddDialog by remember { mutableStateOf(false) }
                    var showChatGptModelSheet by remember { mutableStateOf(false) }
                    var chatGptModelSearch by remember { mutableStateOf("") }
                    var chatGptModelsLoading by remember { mutableStateOf(false) }
                    var chatGptKeys by remember(state.activeApiKeyName, state.provider.kind) {
                        mutableStateOf(getSavedApiKeys(ProviderKind.OPENAI))
                    }
                    val activeChatGptKey = chatGptKeys.firstOrNull { it.isActive }
                    val hasSavedKey = chatGptKeys.isNotEmpty() || (state.provider.kind == ProviderKind.OPENAI && state.provider.hasSecret)
                    val defaultChatGptModels = remember {
                        listOf("gpt-4.1", "gpt-4.1-mini", "gpt-4o", "gpt-4o-mini", "o4-mini", "o3-mini", "gpt-5", "gpt-5-mini")
                    }
                    var chatGptModels by remember { mutableStateOf(defaultChatGptModels) }
                    var selectedChatGptModel by remember(state.provider.model) {
                        mutableStateOf(
                            state.provider.takeIf { it.kind == ProviderKind.OPENAI }?.model?.ifBlank { "gpt-4.1" } ?: "gpt-4.1",
                        )
                    }
                    val chatGptAccent = Color(0xFF10A37F)
                    val chatGptSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    val syncChatGptModels: () -> Unit = {
                        if (!chatGptModelsLoading) {
                            chatGptModelsLoading = true
                            scope.launch {
                                val profile = ProviderProfile(
                                    kind = ProviderKind.OPENAI,
                                    baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
                                    model = selectedChatGptModel,
                                    hasSecret = hasSavedKey,
                                )
                                val result = onDiscoverModels(profile, getSavedApiKey(ProviderKind.OPENAI))
                                if (result is ModelDiscoveryResult.Success && result.models.isNotEmpty()) {
                                    val fetched = result.models.map { it.id }.distinct()
                                    chatGptModels = (fetched + defaultChatGptModels).distinct()
                                }
                                chatGptModelsLoading = false
                            }
                        }
                    }
                    if (showChatGptModelSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showChatGptModelSheet = false },
                            sheetState = chatGptSheetState,
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    stringResource(R.string.st_active_intelligence_model),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                                OutlinedTextField(
                                    value = chatGptModelSearch,
                                    onValueChange = { chatGptModelSearch = it },
                                    placeholder = { Text(stringResource(R.string.agent_select_model)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                val filteredModels = chatGptModels.filter {
                                    chatGptModelSearch.isBlank() || it.contains(chatGptModelSearch.trim(), ignoreCase = true)
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(filteredModels, key = { it }) { m ->
                                        val isSelected = selectedChatGptModel == m
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) PocketOrange.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedChatGptModel = m
                                                    if (hasSavedKey) {
                                                        val profile = ProviderProfile(
                                                            kind = ProviderKind.OPENAI,
                                                            baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
                                                            model = m,
                                                            hasSecret = true,
                                                        )
                                                        onSaveProvider(profile, "")
                                                    }
                                                    chatGptModelSearch = ""
                                                    showChatGptModelSheet = false
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        formatAntigravityModelName(m),
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp,
                                                        color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        m,
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                AgentSelectionDot(selected = isSelected)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (showChatGptSwitcher) {
                        AccountSwitcherSheet(
                            title = stringResource(R.string.account_switch_provider_title, "ChatGPT"),
                            subtitle = stringResource(R.string.account_saved_count, chatGptKeys.size),
                            accounts = chatGptKeys.map { info ->
                                SwitchableAccountItem(
                                    id = info.id,
                                    title = info.name,
                                    subtitle = if (info.isActive) stringResource(R.string.st_active) else stringResource(R.string.account_tap_to_switch),
                                    isActive = info.isActive,
                                    badgeLetter = info.name.firstOrNull()?.uppercase() ?: "O",
                                    badgeColor = chatGptAccent,
                                )
                            },
                            onSelect = { keyId ->
                                chatGptKeys = onActivateApiKey(ProviderKind.OPENAI, keyId)
                                val profile = ProviderProfile(
                                    kind = ProviderKind.OPENAI,
                                    baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
                                    model = selectedChatGptModel,
                                    hasSecret = chatGptKeys.isNotEmpty(),
                                )
                                onSaveProvider(profile, "")
                                showChatGptSwitcher = false
                            },
                            onRemove = { keyId ->
                                chatGptKeys = onRemoveApiKey(ProviderKind.OPENAI, keyId)
                                if (chatGptKeys.isEmpty()) showChatGptSwitcher = false
                            },
                            onAddAccount = {
                                showChatGptSwitcher = false
                                showChatGptAddDialog = true
                            },
                            onDismiss = { showChatGptSwitcher = false },
                        )
                    }
                    if (showChatGptAddDialog) {
                        AddKeyAccountDialog(
                            title = stringResource(R.string.account_add_provider_title, "ChatGPT"),
                            nameLabel = stringResource(R.string.account_name_label),
                            namePlaceholder = stringResource(R.string.account_name_placeholder),
                            secretLabel = "OpenAI API Key (sk-…)",
                            onDismiss = { showChatGptAddDialog = false },
                            onSave = { name, secret ->
                                val resolvedName = name.trim().ifBlank { "ChatGPT ${chatGptKeys.size + 1}" }
                                chatGptKeys = onAddApiKey(ProviderKind.OPENAI, resolvedName, secret)
                                chatGptKeys.lastOrNull()?.id?.let { addedId ->
                                    chatGptKeys = onActivateApiKey(ProviderKind.OPENAI, addedId)
                                }
                                val profile = ProviderProfile(
                                    kind = ProviderKind.OPENAI,
                                    baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
                                    model = selectedChatGptModel,
                                    hasSecret = true,
                                )
                                onSaveProvider(profile, "")
                                showChatGptAddDialog = false
                            },
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text("OpenAI accounts", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(chatGptAccent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                        .border(1.dp, chatGptAccent.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        (activeChatGptKey?.name?.firstOrNull() ?: 'C').uppercase(),
                                        color = chatGptAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        activeChatGptKey?.name ?: if (hasSavedKey) stringResource(R.string.st_connected) else stringResource(R.string.st_not_signed_in),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        if (hasSavedKey) {
                                            if (chatGptKeys.size > 1) {
                                                "Connected with OpenAI · ${chatGptKeys.size} saved"
                                            } else {
                                                "Connected with OpenAI"
                                            }
                                        } else {
                                            stringResource(R.string.chatgpt_api_key_hint)
                                        },
                                        fontSize = 11.sp,
                                        color = if (hasSavedKey) chatGptAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                    )
                                }
                            }
                            if (hasSavedKey) {
                                AccountActionButtons(
                                    savedCount = chatGptKeys.size,
                                    onAddAccount = { showChatGptAddDialog = true },
                                    onSwitchAccount = { showChatGptSwitcher = true },
                                )
                            } else {
                                OutlinedTextField(
                                    value = chatGptAccountName,
                                    onValueChange = { chatGptAccountName = it },
                                    label = { Text(stringResource(R.string.account_name_label)) },
                                    placeholder = { Text(stringResource(R.string.account_name_placeholder)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                OutlinedTextField(
                                    value = chatGptKeyDraft,
                                    onValueChange = { chatGptKeyDraft = it.trim() },
                                    label = { Text("OpenAI API Key (sk-…)") },
                                    placeholder = { Text("sk-...") },
                                    singleLine = true,
                                    visualTransformation = if (showChatGptKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showChatGptKey = !showChatGptKey }) {
                                            Icon(
                                                if (showChatGptKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = null,
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Button(
                                    onClick = {
                                        val label = chatGptAccountName.trim().ifBlank { "ChatGPT 1" }
                                        chatGptKeys = onAddApiKey(ProviderKind.OPENAI, label, chatGptKeyDraft)
                                        val profile = ProviderProfile(
                                            kind = ProviderKind.OPENAI,
                                            baseUrl = ProviderKind.OPENAI.defaultBaseUrl,
                                            model = selectedChatGptModel,
                                            hasSecret = true,
                                        )
                                        onSaveProvider(profile, "")
                                        chatGptAccountName = ""
                                        chatGptKeyDraft = ""
                                    },
                                    enabled = chatGptKeyDraft.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(stringResource(R.string.chatgpt_connect_save), fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            // Active Intelligence Model Tile (matches Antigravity)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.st_active_intelligence_model),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable(enabled = hasSavedKey && !chatGptModelsLoading) { syncChatGptModels() }
                                            .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                                    ) {
                                        if (chatGptModelsLoading) {
                                            CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.4.dp)
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            stringResource(R.string.st_sync),
                                            fontSize = 11.sp,
                                            color = PocketOrange,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showChatGptModelSheet = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(PocketOrange.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = PocketOrange,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                formatAntigravityModelName(selectedChatGptModel),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                selectedChatGptModel,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.st_choose_model),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            // Reasoning Depth (matches Antigravity)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val effortCaption = when (state.chatGptEffort) {
                                    "low" -> stringResource(R.string.st_effort_low_caption)
                                    "medium" -> stringResource(R.string.st_effort_medium_caption)
                                    "high" -> stringResource(R.string.st_effort_high_caption)
                                    "xhigh" -> stringResource(R.string.st_effort_extra_high)
                                    else -> stringResource(R.string.st_effort_medium_caption)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.st_reasoning_depth),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        effortCaption,
                                        fontSize = 11.sp,
                                        color = PocketOrange,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        listOf("low", "medium", "high", "xhigh").forEach { effort ->
                                            val isSelected = state.chatGptEffort == effort
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isSelected) PocketOrange else Color.Transparent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onSetChatGptEffort(effort) },
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 7.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        when (effort) {
                                                            "low" -> stringResource(R.string.st_effort_low)
                                                            "medium" -> stringResource(R.string.st_effort_medium)
                                                            "high" -> stringResource(R.string.st_effort_high)
                                                            "xhigh" -> stringResource(R.string.st_effort_extra_high)
                                                            else -> effort
                                                        },
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (hasSavedKey) {
                                OutlinedButton(
                                    onClick = onPing,
                                    enabled = state.apiPingStatus != ApiPingStatus.PINGING,
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
                                ) {
                                    if (state.apiPingStatus == ApiPingStatus.PINGING) {
                                        CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Icon(Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        if (state.apiPingStatus == ApiPingStatus.PINGING) stringResource(R.string.st_testing_connection) else stringResource(R.string.agent_test_connection),
                                        color = PocketOrange,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else Color(0xFF2E9D72),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            message,
                                            fontSize = 10.sp,
                                            lineHeight = 14.sp,
                                            color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            val chatGptUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                            val browserOpener = LocalInAppBrowserOpener.current
                            TextButton(
                                onClick = {
                                    val url = "https://chatgpt.com"
                                    if (browserOpener != null) browserOpener(url)
                                    else chatGptUriHandler.openUri(url)
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(stringResource(R.string.chatgpt_sign_in_web), fontSize = 12.sp)
                            }
                            Text(
                                stringResource(R.string.agent_approval_footer),
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else if (state.agentKind == AgentKind.FREE_LLM) {
                    val freeAccent = Color(0xFF8B5CF6)
                    var freeBaseUrl by rememberSaveable(state.provider.baseUrl) {
                        mutableStateOf(
                            state.provider.takeIf { it.kind == ProviderKind.FREE_LLM }?.baseUrl
                                ?.ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE }
                                ?: com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE,
                        )
                    }
                    var freeModel by rememberSaveable(state.provider.model) {
                        mutableStateOf(
                            state.provider.takeIf { it.kind == ProviderKind.FREE_LLM }?.model
                                ?.ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_MODEL }
                                ?: com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_MODEL,
                        )
                    }
                    var freeKeyDraft by remember { mutableStateOf("") }
                    var freeKeyName by remember { mutableStateOf("") }
                    var showFreeKey by remember { mutableStateOf(false) }
                    var showFreeSwitcher by remember { mutableStateOf(false) }
                    var showFreeAddDialog by remember { mutableStateOf(false) }
                    var showFreeModelSheet by remember { mutableStateOf(false) }
                    var freeModelSearch by remember { mutableStateOf("") }
                    var freeModelsLoading by remember { mutableStateOf(false) }
                    var freeModels by remember {
                        mutableStateOf(com.jarves.mh.runtime.FreeLlmSetupGuide.BUILT_IN_MODELS)
                    }
                    var freeHealth by remember {
                        mutableStateOf<com.jarves.mh.runtime.FreeLlmHealth?>(null)
                    }
                    var freeHealthChecking by remember { mutableStateOf(false) }
                    var freeKeys by remember(state.activeApiKeyName, state.provider.kind) {
                        mutableStateOf(getSavedApiKeys(ProviderKind.FREE_LLM))
                    }
                    val activeFreeKey = freeKeys.firstOrNull { it.isActive }
                    val hasFreeKey = freeKeys.isNotEmpty() || (state.provider.kind == ProviderKind.FREE_LLM && state.provider.hasSecret)
                    val freeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    val checkFreeHealth: () -> Unit = {
                        if (!freeHealthChecking) {
                            freeHealthChecking = true
                            scope.launch {
                                freeHealth = com.jarves.mh.runtime.FreeLlmSetupGuide.checkHealth(
                                    freeBaseUrl,
                                    getSavedApiKey(ProviderKind.FREE_LLM),
                                )
                                freeHealthChecking = false
                            }
                        }
                    }
                    val saveFreeProfile: (String, String) -> Unit = { nextUrl, nextModel ->
                        val profile = ProviderProfile(
                            kind = ProviderKind.FREE_LLM,
                            baseUrl = com.jarves.mh.runtime.FreeLlmSetupGuide.normalizeBaseUrl(nextUrl),
                            model = nextModel.ifBlank { com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_MODEL },
                            hasSecret = hasFreeKey,
                        )
                        onSaveProvider(profile, "")
                    }
                    val syncFreeModels: () -> Unit = {
                        if (!freeModelsLoading) {
                            freeModelsLoading = true
                            scope.launch {
                                val normalized = com.jarves.mh.runtime.FreeLlmSetupGuide.normalizeBaseUrl(freeBaseUrl)
                                val profile = ProviderProfile(
                                    kind = ProviderKind.FREE_LLM,
                                    baseUrl = normalized,
                                    model = freeModel,
                                    hasSecret = hasFreeKey,
                                )
                                val result = onDiscoverModels(profile, getSavedApiKey(ProviderKind.FREE_LLM))
                                if (result is ModelDiscoveryResult.Success && result.models.isNotEmpty()) {
                                    val fetched = result.models.map { it.id }.distinct()
                                    freeModels = (com.jarves.mh.runtime.FreeLlmSetupGuide.BUILT_IN_MODELS + fetched).distinct()
                                }
                                freeHealth = com.jarves.mh.runtime.FreeLlmSetupGuide.checkHealth(
                                    normalized,
                                    getSavedApiKey(ProviderKind.FREE_LLM),
                                )
                                freeModelsLoading = false
                            }
                        }
                    }
                    LaunchedEffect(freeBaseUrl) {
                        freeHealth = com.jarves.mh.runtime.FreeLlmSetupGuide.checkHealth(
                            freeBaseUrl,
                            getSavedApiKey(ProviderKind.FREE_LLM),
                        )
                    }
                    if (showFreeModelSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showFreeModelSheet = false },
                            sheetState = freeSheetState,
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    stringResource(R.string.st_active_intelligence_model),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                                OutlinedTextField(
                                    value = freeModelSearch,
                                    onValueChange = { freeModelSearch = it },
                                    placeholder = { Text("auto, fusion, or model ID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                val filtered = freeModels.filter {
                                    freeModelSearch.isBlank() || it.contains(freeModelSearch.trim(), ignoreCase = true)
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(filtered, key = { it }) { m ->
                                        val isSelected = freeModel == m
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) freeAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) freeAccent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    freeModel = m
                                                    saveFreeProfile(freeBaseUrl, m)
                                                    freeModelSearch = ""
                                                    showFreeModelSheet = false
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        when (m) {
                                                            "auto" -> "Auto (Smart Failover)"
                                                            "fusion" -> "Fusion (Multi-Model)"
                                                            else -> m
                                                        },
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp,
                                                        color = if (isSelected) freeAccent else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        m,
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                AgentSelectionDot(selected = isSelected)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (showFreeSwitcher) {
                        AccountSwitcherSheet(
                            title = stringResource(R.string.account_switch_provider_title, "FreeLLMAPI"),
                            subtitle = stringResource(R.string.account_saved_count, freeKeys.size),
                            accounts = freeKeys.map { info ->
                                SwitchableAccountItem(
                                    id = info.id,
                                    title = info.name,
                                    subtitle = if (info.isActive) stringResource(R.string.st_active) else stringResource(R.string.account_tap_to_switch),
                                    isActive = info.isActive,
                                    badgeLetter = "F",
                                    badgeColor = freeAccent,
                                )
                            },
                            onSelect = { keyId ->
                                freeKeys = onActivateApiKey(ProviderKind.FREE_LLM, keyId)
                                saveFreeProfile(freeBaseUrl, freeModel)
                                showFreeSwitcher = false
                            },
                            onRemove = { keyId ->
                                freeKeys = onRemoveApiKey(ProviderKind.FREE_LLM, keyId)
                                if (freeKeys.isEmpty()) showFreeSwitcher = false
                            },
                            onAddAccount = {
                                showFreeSwitcher = false
                                showFreeAddDialog = true
                            },
                            onDismiss = { showFreeSwitcher = false },
                        )
                    }
                    if (showFreeAddDialog) {
                        AddKeyAccountDialog(
                            title = stringResource(R.string.account_add_provider_title, "FreeLLMAPI"),
                            nameLabel = stringResource(R.string.account_name_label),
                            namePlaceholder = "Local Router",
                            secretLabel = "Unified API Key (freellmapi-…)",
                            onDismiss = { showFreeAddDialog = false },
                            onSave = { name, secret ->
                                val resolvedName = name.trim().ifBlank { "FreeLLM ${freeKeys.size + 1}" }
                                freeKeys = onAddApiKey(ProviderKind.FREE_LLM, resolvedName, secret)
                                freeKeys.lastOrNull()?.id?.let { addedId ->
                                    freeKeys = onActivateApiKey(ProviderKind.FREE_LLM, addedId)
                                }
                                saveFreeProfile(freeBaseUrl, freeModel)
                                showFreeAddDialog = false
                            },
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("FreeLLMAPI Bridge", fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (freeHealth?.online == true) Color(0xFF2E9D72).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                ) {
                                    Text(
                                        text = when {
                                            freeHealthChecking -> "Checking…"
                                            freeHealth?.online == true -> "Online"
                                            else -> "Offline"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (freeHealth?.online == true) Color(0xFF2E9D72) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            freeHealth?.message ?: "Local router pools free Google AI Studio, Groq, Mistral & NVIDIA keys.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 16.sp,
                                        )
                                        Text(
                                            "ChatGPT & Antigravity stay untouched.",
                                            fontSize = 10.sp,
                                            color = freeAccent,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = checkFreeHealth,
                                        enabled = !freeHealthChecking,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(if (freeHealthChecking) "…" else "Check", fontSize = 11.sp)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = freeBaseUrl,
                                onValueChange = { freeBaseUrl = it },
                                label = { Text("Router Base URL") },
                                placeholder = { Text(com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_API_BASE) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            if (hasFreeKey) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(freeAccent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                            .border(1.dp, freeAccent.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("F", color = freeAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(activeFreeKey?.name ?: "Unified key saved", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("Unified key active · ${freeKeys.size} saved", fontSize = 11.sp, color = freeAccent)
                                    }
                                }
                                AccountActionButtons(
                                    savedCount = freeKeys.size,
                                    onAddAccount = { showFreeAddDialog = true },
                                    onSwitchAccount = { showFreeSwitcher = true },
                                )
                            } else {
                                OutlinedTextField(
                                    value = freeKeyName,
                                    onValueChange = { freeKeyName = it },
                                    label = { Text(stringResource(R.string.account_name_label)) },
                                    placeholder = { Text("Local Router") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                OutlinedTextField(
                                    value = freeKeyDraft,
                                    onValueChange = { freeKeyDraft = it.trim() },
                                    label = { Text("Unified API Key (freellmapi-…)") },
                                    placeholder = { Text("freellmapi-...") },
                                    singleLine = true,
                                    visualTransformation = if (showFreeKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showFreeKey = !showFreeKey }) {
                                            Icon(
                                                if (showFreeKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = null,
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                Button(
                                    onClick = {
                                        val label = freeKeyName.trim().ifBlank { "Local Router" }
                                        freeKeys = onAddApiKey(ProviderKind.FREE_LLM, label, freeKeyDraft)
                                        saveFreeProfile(freeBaseUrl, freeModel)
                                        freeKeyName = ""
                                        freeKeyDraft = ""
                                    },
                                    enabled = freeKeyDraft.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Save Unified Key & URL", fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.st_active_intelligence_model),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable(enabled = !freeModelsLoading) { syncFreeModels() }
                                            .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                                    ) {
                                        if (freeModelsLoading) {
                                            CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.4.dp)
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            stringResource(R.string.st_sync),
                                            fontSize = 11.sp,
                                            color = PocketOrange,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showFreeModelSheet = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(freeAccent.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = freeAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                when (freeModel) {
                                                    "auto" -> "Auto (Smart Failover)"
                                                    "fusion" -> "Fusion (Multi-Model)"
                                                    else -> freeModel
                                                },
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                freeModel,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    saveFreeProfile(freeBaseUrl, freeModel)
                                    onPing()
                                },
                                enabled = state.apiPingStatus != ApiPingStatus.PINGING,
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
                            ) {
                                if (state.apiPingStatus == ApiPingStatus.PINGING) {
                                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                                    Spacer(Modifier.width(8.dp))
                                } else {
                                    Icon(Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    if (state.apiPingStatus == ApiPingStatus.PINGING) stringResource(R.string.st_testing_connection) else stringResource(R.string.agent_test_connection),
                                    color = PocketOrange,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else Color(0xFF2E9D72),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        message,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp,
                                        color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            val freeUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                            val freeBrowserOpener = LocalInAppBrowserOpener.current
                            Text("Start FreeLLMAPI in Terminal / Termux:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    com.jarves.mh.runtime.FreeLlmSetupGuide.SETUP_COMMAND,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 14.sp,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cb = context.getSystemService(android.content.ClipboardManager::class.java)
                                        cb?.setPrimaryClip(
                                            android.content.ClipData.newPlainText(
                                                "FreeLLMAPI Setup",
                                                com.jarves.mh.runtime.FreeLlmSetupGuide.SETUP_COMMAND,
                                            ),
                                        )
                                        android.widget.Toast.makeText(context, "Setup command copied", android.widget.Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(11.dp),
                                ) {
                                    Text("Copy Command", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val url = com.jarves.mh.runtime.FreeLlmSetupGuide.DEFAULT_DASHBOARD_URL
                                        if (freeBrowserOpener != null) freeBrowserOpener(url)
                                        else freeUriHandler.openUri(url)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(11.dp),
                                ) {
                                    Text("Open Dashboard", fontSize = 11.sp)
                                }
                            }
                            Text(
                                "Paste your Google AI Studio API key (+ Groq / Mistral / NVIDIA free keys) in the FreeLLMAPI dashboard, then copy the Unified key above.",
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else if (state.agentKind == AgentKind.ANTIGRAVITY) {
                    AgentAntigravityCard(
                        state = state,
                        code = antigravityCode,
                        onCode = { antigravityCode = it },
                        onStartLogin = onStartAntigravityLogin,
                        onAddAccount = onAddAntigravityAccount,
                        onCancelAddAccount = onCancelAntigravityAddAccount,
                        onSwitchAccount = onSwitchAntigravityAccount,
                        onRemoveAccount = onRemoveAntigravityAccount,
                        onSubmitCode = { onSubmitAntigravityCode(antigravityCode); antigravityCode = "" },
                        onLogout = onLogoutAntigravity,
                        onRefreshModels = onRefreshAntigravityModels,
                        onOpenModelSheet = { showAntigravityModelSheet = true },
                        onSetEffort = onSetAntigravityEffort,
                        onTest = onPing,
                    )
                } else {
                    AgentProviderCard(
                        onTest = onPing,
                        state = state,
                        selectedKind = selectedKind,
                        baseUrl = baseUrl,
                        model = model,
                        dshApi = dshApi,
                        openRouterProviderOrder = openRouterProviderOrder,
                        openRouterAllowFallbacks = openRouterAllowFallbacks,
                        apiKey = apiKey,
                        customHeaders = customHeaders,
                        models = models,
                        isDiscovering = isDiscovering,
                        isValidating = isValidating,
                        status = status,
                        statusOk = statusOk,
                        statusProviderMessage = statusProviderMessage,
                        keyConnectionStatuses = keyConnectionStatuses,
                        savedKeys = savedKeys,
                        newKeyName = newKeyName,
                        newApiKey = newApiKey,
                        newKeyVisible = newKeyVisible,
                        onProvider = { kind ->
                            selectedKind = kind
                            baseUrl = kind.defaultBaseUrl
                            model = kind.defaultModel
                            dshApi = defaultDshApiForProvider(kind)
                            openRouterProviderOrder = ""
                            openRouterAllowFallbacks = true
                            customHeaders = if (kind == state.provider.kind && baseUrl == state.provider.baseUrl) {
                                state.provider.customHeaders
                            } else {
                                ""
                            }
                            models = emptyList()
                            modelSearch = ""
                            showModels = false
                            newKeyName = ""
                            newApiKey = ""
                            status = null
                            statusProviderMessage = null
                        },
                        onBaseUrl = {
                            baseUrl = it
                            customHeaders = ""
                            if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind == ProviderKind.CUSTOM) {
                                dshApi = inferredDshApiForUrl(it)
                            }
                            models = emptyList()
                            status = null
                            statusProviderMessage = null
                            keyConnectionStatuses = emptyMap()
                        },
                        onModel = { model = it; status = null; statusProviderMessage = null; keyConnectionStatuses = emptyMap() },
                        onCustomHeaders = {
                            customHeaders = it
                            models = emptyList()
                            status = null
                            statusProviderMessage = null
                            keyConnectionStatuses = emptyMap()
                        },
                        onDshApi = { dshApi = it; status = null; statusProviderMessage = null; keyConnectionStatuses = emptyMap() },
                        onOpenRouterProviderOrder = {
                            openRouterProviderOrder = it
                            status = null
                            statusProviderMessage = null
                            keyConnectionStatuses = emptyMap()
                        },
                        onOpenRouterAllowFallbacks = {
                            openRouterAllowFallbacks = it
                            status = null
                            statusProviderMessage = null
                            keyConnectionStatuses = emptyMap()
                        },
                        onNewKeyName = { newKeyName = it },
                        onNewApiKey = { newApiKey = it },
                        onToggleNewKey = { newKeyVisible = !newKeyVisible },
                        onAddKey = {
                            savedKeys = onAddApiKey(selectedKind, newKeyName, newApiKey.trim())
                            newKeyName = ""
                            newApiKey = ""
                            apiKey = getSavedApiKey(selectedKind)
                            status = context.getString(R.string.st_api_key_added_for, context.getString(selectedKind.titleRes()))
                            statusOk = true
                        },
                        onAddKeyDirect = { name, secret ->
                            savedKeys = onAddApiKey(selectedKind, name, secret.trim())
                            savedKeys.lastOrNull()?.id?.let { addedId ->
                                savedKeys = onActivateApiKey(selectedKind, addedId)
                            }
                            apiKey = getSavedApiKey(selectedKind)
                            status = context.getString(R.string.st_api_key_added_for, context.getString(selectedKind.titleRes()))
                            statusOk = true
                        },
                        onActivateKey = { keyId ->
                            savedKeys = onActivateApiKey(selectedKind, keyId)
                            apiKey = getSavedApiKey(selectedKind)
                            status = context.getString(R.string.st_active_key_changed_for, context.getString(selectedKind.titleRes()))
                            statusOk = true
                        },
                        onRemoveKey = { keyId ->
                            savedKeys = onRemoveApiKey(selectedKind, keyId)
                            apiKey = getSavedApiKey(selectedKind)
                            keyConnectionStatuses = keyConnectionStatuses - keyId
                            status = context.getString(R.string.st_api_key_removed_from, context.getString(selectedKind.titleRes()))
                            statusOk = true
                        },
                        onOpenModelSheet = {
                            showModels = true
                        },
                        onDiscover = ::discoverModels,
                        onValidate = {
                            scope.launch {
                                isValidating = true
                                val activeKeyId = savedKeys.firstOrNull { it.isActive }?.id
                                if (activeKeyId != null) {
                                    keyConnectionStatuses = keyConnectionStatuses +
                                        (activeKeyId to KeyConnectionStatus(context.getString(R.string.st_checking_connection)))
                                    status = null
                                } else {
                                    status = context.getString(R.string.st_checking_connection)
                                    statusOk = true
                                }
                                val kind = selectedKind
                                val url = if (kind.fixedBaseUrl) kind.defaultBaseUrl else baseUrl.trim()
                                val profile = ProviderProfile(
                                    kind,
                                    url,
                                    model.trim(),
                                    dshApi = dshApi,
                                    openRouterProviderOrder = openRouterProviderOrder,
                                    openRouterAllowFallbacks = openRouterAllowFallbacks,
                                    customHeaders = customHeaders,
                                )
                                if (kind == ProviderKind.CLAUDE) {
                                    onSaveProvider(profile, apiKey.trim())
                                    status = context.getString(R.string.st_claude_token_saved_status)
                                    statusOk = true
                                    activeKeyId?.let {
                                        keyConnectionStatuses = keyConnectionStatuses +
                                            (it to KeyConnectionStatus(context.getString(R.string.st_subscription_token_saved), true, label = context.getString(R.string.st_saved)))
                                    }
                                } else when (val result = onValidateProvider(profile, apiKey.trim(), models)) {
                                    is ConnectionValidation.Success -> {
                                        onSaveProvider(profile, apiKey.trim())
                                        if (activeKeyId != null) {
                                            keyConnectionStatuses = keyConnectionStatuses +
                                                (activeKeyId to KeyConnectionStatus(selectedProviderVerifiedMessage, true, label = verifiedStatusLabel))
                                        } else {
                                            status = selectedProviderVerifiedMessage
                                            statusOk = true
                                        }
                                    }
                                    is ConnectionValidation.Failure -> {
                                        if (activeKeyId != null) {
                                            keyConnectionStatuses = keyConnectionStatuses +
                                                (activeKeyId to KeyConnectionStatus(result.message, false, result.providerMessage, result.label))
                                        } else {
                                            status = result.message
                                            statusOk = false
                                            statusProviderMessage = result.providerMessage
                                        }
                                    }
                                }
                                isValidating = false
                            }
                        },
                    )
                }
            }

            item(key = "mcp-servers") {
                OutlinedButton(onClick = onOpenMcpServers, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Link, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.mcp_title))
                }
            }

            // ── 3. Runtime Updates Card ──
            item {
                AgentUpdateBlock(
                    state = state,
                    onCheck = onCheckAgentUpdates,
                    onUpdate = onUpdateAgent,
                )
            }

            // ── 4. Subtle Footer ──
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.agent_security_footer),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}

/**
 * Modern Antigravity Configuration Bento Card.
 */
@Composable
private fun AgentAntigravityCard(
    state: AppUiState,
    code: String,
    onCode: (String) -> Unit,
    onStartLogin: () -> Unit,
    onAddAccount: () -> Unit,
    onCancelAddAccount: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onSubmitCode: () -> Unit,
    onLogout: () -> Unit,
    onRefreshModels: () -> Unit,
    onOpenModelSheet: () -> Unit,
    onSetEffort: (String) -> Unit,
    onTest: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val auth = state.antigravityAuth
    var showAccountSwitcher by rememberSaveable { mutableStateOf(false) }

    val savedAccounts = remember(state.antigravityAccounts, auth.accountId, auth.accountEmail, auth.status) {
        val list = state.antigravityAccounts.toMutableList()
        if (auth.status == AntigravityAuthStatus.SIGNED_IN && list.none { it.id == auth.accountId }) {
            list += com.jarves.mh.runtime.AntigravityAccount(
                id = auth.accountId,
                email = auth.accountEmail.orEmpty(),
                isDefault = auth.accountId == com.jarves.mh.data.AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID,
            )
        }
        list
    }
    val googleGreen = Color(0xFF34A853)
    val isSignedInOrAdding = auth.status == AntigravityAuthStatus.SIGNED_IN || auth.isAddingAccount

    if (showAccountSwitcher) {
        AccountSwitcherSheet(
            title = stringResource(R.string.account_switch_provider_title, "Google"),
            subtitle = stringResource(R.string.account_saved_count, savedAccounts.size),
            accounts = savedAccounts.map { account ->
                val active = account.id == auth.accountId && auth.status == AntigravityAuthStatus.SIGNED_IN
                val displayEmail = account.email.ifBlank { account.label.ifBlank { stringResource(R.string.st_google_account) } }
                SwitchableAccountItem(
                    id = account.id,
                    title = displayEmail,
                    subtitle = if (active) stringResource(R.string.st_active) else stringResource(R.string.account_tap_to_switch),
                    isActive = active,
                    badgeLetter = displayEmail.firstOrNull()?.uppercase() ?: "G",
                    badgeColor = googleGreen,
                )
            },
            onSelect = { accountId ->
                onSwitchAccount(accountId)
                showAccountSwitcher = false
            },
            onRemove = { accountId ->
                onRemoveAccount(accountId)
                if (savedAccounts.size <= 1) showAccountSwitcher = false
            },
            onAddAccount = {
                showAccountSwitcher = false
                onAddAccount()
            },
            onDismiss = { showAccountSwitcher = false },
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(if (savedAccounts.size > 1) R.string.account_google_accounts else R.string.st_google_account),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            // Active Google Account Row (no bare Disconnect button — use Switch / Add account)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(googleGreen.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .border(1.dp, googleGreen.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (auth.accountEmail?.firstOrNull() ?: 'G').uppercase(),
                        color = googleGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val email = auth.accountEmail
                    Text(
                        email ?: if (isSignedInOrAdding) stringResource(R.string.st_connected) else stringResource(R.string.st_not_signed_in),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (isSignedInOrAdding) {
                            if (savedAccounts.size > 1) {
                                "${stringResource(R.string.st_connected_with_google)} · ${stringResource(R.string.account_saved_count, savedAccounts.size)}"
                            } else {
                                stringResource(R.string.st_connected_with_google)
                            }
                        } else {
                            stringResource(R.string.st_required_for_antigravity)
                        },
                        fontSize = 11.sp,
                        color = if (isSignedInOrAdding) Color(0xFF2E9D72) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Prominent Add account + Switch buttons when signed in
            if (auth.status == AntigravityAuthStatus.SIGNED_IN && !auth.isAddingAccount) {
                AccountActionButtons(
                    savedCount = savedAccounts.size,
                    enabled = !state.isRunning && state.agentUpdating != AgentKind.ANTIGRAVITY,
                    onAddAccount = onAddAccount,
                    onSwitchAccount = { showAccountSwitcher = true },
                )
            }

            // Inline Add-account / initial sign-in OAuth flow
            when (auth.status) {
                AntigravityAuthStatus.STARTING, AntigravityAuthStatus.COMPLETING -> {
                    if (auth.isAddingAccount) {
                        Text(
                            auth.message ?: stringResource(R.string.account_adding_google),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (auth.isAddingAccount) {
                        OutlinedButton(
                            onClick = onCancelAddAccount,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text(stringResource(R.string.action_cancel)) }
                    }
                }
                AntigravityAuthStatus.AWAITING_CODE -> {
                    if (auth.isAddingAccount) {
                        Text(
                            stringResource(R.string.account_adding_google),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PocketOrange,
                        )
                    }
                    auth.authorizationUrl?.let { url ->
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(url)) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(stringResource(R.string.st_copy_google_signin_url))
                        }
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = onCode,
                        label = { Text(stringResource(R.string.st_one_time_auth_code)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        onClick = onSubmitCode,
                        enabled = code.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(stringResource(R.string.st_complete_signin))
                    }
                    if (auth.isAddingAccount) {
                        OutlinedButton(
                            onClick = onCancelAddAccount,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text(stringResource(R.string.action_cancel)) }
                    }
                }
                AntigravityAuthStatus.SIGNED_OUT, AntigravityAuthStatus.ERROR -> {
                    Button(
                        onClick = onStartLogin,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(if (auth.status == AntigravityAuthStatus.ERROR) stringResource(R.string.st_reconnect_google) else stringResource(R.string.agent_google_signin))
                    }
                    if (savedAccounts.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showAccountSwitcher = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.account_switch_button_count, savedAccounts.size))
                        }
                    }
                }
                AntigravityAuthStatus.SIGNED_IN -> {}
            }

            if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                // Active Intelligence Model Tile
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.st_active_intelligence_model),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(enabled = !state.antigravityModelsLoading) { onRefreshModels() }
                                .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                        ) {
                            if (state.antigravityModelsLoading) {
                                CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.4.dp)
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                stringResource(R.string.st_sync),
                                fontSize = 11.sp,
                                color = PocketOrange,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenModelSheet() },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(PocketOrange.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PocketOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                val currentModel = state.antigravityModel.ifBlank { stringResource(R.string.st_select_model_placeholder) }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatAntigravityModelName(currentModel),
                                        modifier = Modifier.weight(1f),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    currentModel,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.st_choose_model),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                // Reasoning Depth (Effort) Segmented Capsule
                Column(modifier = Modifier.fillMaxWidth()) {
                    val effortCaption = when (state.antigravityEffort) {
                        "low" -> stringResource(R.string.st_effort_low_caption)
                        "medium" -> stringResource(R.string.st_effort_medium_caption)
                        "high" -> stringResource(R.string.st_effort_high_caption)
                        "xhigh" -> stringResource(R.string.st_effort_extra_high)
                        else -> stringResource(R.string.st_effort_medium_caption)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.st_reasoning_depth),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            effortCaption,
                            fontSize = 11.sp,
                            color = PocketOrange,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            val extraHigh = antigravityModelWithEffort(state.antigravityModel, "xhigh")
                            val efforts = if (extraHigh != null && extraHigh in state.antigravityModels) {
                                listOf("low", "medium", "high", "xhigh")
                            } else {
                                listOf("low", "medium", "high")
                            }
                            efforts.forEach { effort ->
                                val isSelected = state.antigravityEffort == effort
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) PocketOrange else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetEffort(effort) },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            when (effort) {
                                                "low" -> stringResource(R.string.st_effort_low)
                                                "medium" -> stringResource(R.string.st_effort_medium)
                                                "high" -> stringResource(R.string.st_effort_high)
                                                "xhigh" -> stringResource(R.string.st_effort_extra_high)
                                                else -> effort
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color(0xFF241107) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                OutlinedButton(
                    onClick = onTest,
                    enabled = state.apiPingStatus != ApiPingStatus.PINGING,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
                ) {
                    if (state.apiPingStatus == ApiPingStatus.PINGING) {
                        CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.apiPingStatus == ApiPingStatus.PINGING) stringResource(R.string.st_testing_connection) else stringResource(R.string.agent_test_connection),
                        color = PocketOrange,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else Color(0xFF2E9D72),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            message,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Text(
                stringResource(R.string.agent_approval_footer),
                fontSize = 10.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun CustomProviderHeadersField(value: String, onValueChange: (String) -> Unit) {
    val invalid = remember(value) { com.jarves.mh.model.parseCustomProviderHeaders(value) == null }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.provider_custom_headers)) },
        supportingText = {
            Text(stringResource(if (invalid) R.string.provider_custom_headers_invalid else R.string.provider_custom_headers_help))
        },
        isError = invalid,
        minLines = 2,
        maxLines = 4,
        visualTransformation = VisualTransformation { text ->
            val masked = text.text.split('\n').joinToString("\n") { line ->
                val separator = line.indexOf(':')
                if (separator < 0) line else line.take(separator + 1) + "•".repeat(line.length - separator - 1)
            }
            TransformedText(AnnotatedString(masked), OffsetMapping.Identity)
        },
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
private fun AgentProviderCard(
    onTest: () -> Unit = {},
    state: AppUiState,
    selectedKind: ProviderKind,
    baseUrl: String,
    model: String,
    dshApi: String,
    openRouterProviderOrder: String,
    openRouterAllowFallbacks: Boolean,
    apiKey: String,
    customHeaders: String,
    models: List<DiscoveredModel>,
    isDiscovering: Boolean,
    isValidating: Boolean,
    status: String?,
    statusOk: Boolean,
    statusProviderMessage: String?,
    keyConnectionStatuses: Map<String, KeyConnectionStatus>,
    savedKeys: List<ApiKeyInfo>,
    newKeyName: String,
    newApiKey: String,
    newKeyVisible: Boolean,
    onProvider: (ProviderKind) -> Unit,
    onBaseUrl: (String) -> Unit,
    onCustomHeaders: (String) -> Unit,
    onModel: (String) -> Unit,
    onDshApi: (String) -> Unit,
    onOpenRouterProviderOrder: (String) -> Unit,
    onOpenRouterAllowFallbacks: (Boolean) -> Unit,
    onNewKeyName: (String) -> Unit,
    onNewApiKey: (String) -> Unit,
    onToggleNewKey: () -> Unit,
    onAddKey: () -> Unit,
    onAddKeyDirect: (String, String) -> Unit = { _, _ -> },
    onActivateKey: (String) -> Unit,
    onRemoveKey: (String) -> Unit,
    onOpenModelSheet: () -> Unit,
    onDiscover: () -> Unit,
    onValidate: () -> Unit,
) {
    val visibleKinds = remember(state.agentKind) { providersForAgent(state.agentKind) }
    var connectionExpanded by rememberSaveable(selectedKind) { mutableStateOf(false) }
    // Keep this state across provider changes so selecting Custom API can
    // immediately reveal its required setup instead of resetting on recomposition.
    var endpointExpanded by rememberSaveable(state.agentKind) { mutableStateOf(false) }
    var keysExpanded by rememberSaveable(state.agentKind, selectedKind) { mutableStateOf(false) }
    var addKeyExpanded by rememberSaveable(savedKeys.isEmpty()) { mutableStateOf(savedKeys.isEmpty()) }
    val activeKey = savedKeys.firstOrNull { it.isActive }
    val activeKeyStatus = activeKey?.let { keyConnectionStatuses[it.id] }
    val context = LocalContext.current
    var showAccountSwitcher by rememberSaveable(state.agentKind, selectedKind) { mutableStateOf(false) }
    var showAddAccountDialog by rememberSaveable(state.agentKind, selectedKind) { mutableStateOf(false) }
    val providerTitle = stringResource(selectedKind.titleRes())
    val agentAccent = when (state.agentKind) {
        AgentKind.CLAUDE_CODE -> PocketOrange
        AgentKind.DEEPSEEK_HARNESS -> PocketBlue
        else -> PocketOrange
    }

    if (showAccountSwitcher) {
        AccountSwitcherSheet(
            title = stringResource(R.string.account_switch_provider_title, providerTitle),
            subtitle = stringResource(R.string.account_saved_count, savedKeys.size),
            accounts = savedKeys.map { key ->
                SwitchableAccountItem(
                    id = key.id,
                    title = key.name,
                    subtitle = if (key.isActive) stringResource(R.string.st_active) else stringResource(R.string.account_tap_to_switch),
                    isActive = key.isActive,
                    badgeLetter = key.name.firstOrNull()?.uppercase() ?: providerTitle.firstOrNull()?.uppercase() ?: "A",
                    badgeColor = agentAccent,
                )
            },
            onSelect = { keyId ->
                onActivateKey(keyId)
                showAccountSwitcher = false
            },
            onRemove = { keyId ->
                onRemoveKey(keyId)
                if (savedKeys.size <= 1) showAccountSwitcher = false
            },
            onAddAccount = {
                showAccountSwitcher = false
                showAddAccountDialog = true
            },
            onDismiss = { showAccountSwitcher = false },
        )
    }

    if (showAddAccountDialog) {
        AddKeyAccountDialog(
            title = stringResource(R.string.account_add_provider_title, providerTitle),
            nameLabel = if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_token_name) else stringResource(R.string.account_name_label),
            namePlaceholder = stringResource(R.string.account_name_placeholder),
            secretLabel = if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.provider_claude_token) else stringResource(R.string.provider_api_key),
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, secret ->
                val resolvedName = name.trim().ifBlank { "$providerTitle ${savedKeys.size + 1}" }
                onAddKeyDirect(resolvedName, secret)
                showAddAccountDialog = false
            },
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            // ── Unified Account header (same Add account + Switch pattern across all agents) ──
            Text(
                stringResource(if (savedKeys.size > 1) R.string.account_accounts_title else R.string.account_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(agentAccent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .border(1.dp, agentAccent.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (activeKey?.name?.firstOrNull() ?: providerTitle.firstOrNull() ?: 'A').uppercase(),
                        color = agentAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        activeKey?.name ?: if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_no_subscription_token_saved) else stringResource(R.string.st_no_api_key_saved),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (activeKey != null) {
                            if (savedKeys.size > 1) {
                                "$providerTitle · ${stringResource(R.string.account_saved_count, savedKeys.size)}"
                            } else {
                                "$providerTitle · ${stringResource(R.string.st_active)}"
                            }
                        } else {
                            providerTitle
                        },
                        fontSize = 11.sp,
                        color = if (activeKey != null) Color(0xFF2E9D72) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            AccountActionButtons(
                savedCount = savedKeys.size,
                onAddAccount = { showAddAccountDialog = true },
                onSwitchAccount = { showAccountSwitcher = true },
            )
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Spacer(Modifier.height(14.dp))

            Text(stringResource(R.string.agent_provider_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            PremiumSummaryRow(
                icon = Icons.Default.Link,
                title = stringResource(selectedKind.titleRes()),
                subtitle = stringResource(selectedKind.subtitleRes()),
                expanded = connectionExpanded,
                onClick = { connectionExpanded = !connectionExpanded },
            )

            AnimatedVisibility(connectionExpanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                    ) {
                        Column {
                            visibleKinds.forEachIndexed { index, kind ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onProvider(kind)
                                            connectionExpanded = false
                                            endpointExpanded = kind == ProviderKind.CUSTOM
                                        }
                                        .padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(kind.titleRes()), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text(stringResource(kind.subtitleRes()), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    AgentSelectionDot(selectedKind == kind)
                                }
                                if (index != visibleKinds.lastIndex) {
                                    HorizontalDivider(Modifier.padding(start = 13.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }

                }
            }

            if (selectedKind != ProviderKind.CLAUDE) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                PremiumSummaryRow(
                    icon = Icons.Default.Info,
                    title = stringResource(if (selectedKind == ProviderKind.CUSTOM) R.string.agent_custom_api_settings else R.string.agent_endpoint_protocol),
                    subtitle = buildString {
                        append(baseUrl.ifBlank { stringResource(R.string.st_base_url_required) })
                        if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind in DSH_PROTOCOL_PROVIDERS) {
                            append(" · ")
                            append(if (selectedKind.fixedProtocol) defaultDshApiForProvider(selectedKind) else dshApi)
                        }
                    },
                    expanded = endpointExpanded,
                    onClick = { endpointExpanded = !endpointExpanded },
                )

                AnimatedVisibility(endpointExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (selectedKind == ProviderKind.CUSTOM) {
                            Text(
                                stringResource(R.string.st_custom_endpoint_hint),
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { if (!selectedKind.fixedBaseUrl) onBaseUrl(it) },
                            label = { Text(stringResource(R.string.provider_base_url)) },
                            supportingText = if (selectedKind.fixedBaseUrl) ({ Text(stringResource(R.string.provider_fixed_by, stringResource(selectedKind.titleRes()))) }) else null,
                            readOnly = selectedKind.fixedBaseUrl,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        if (selectedKind == ProviderKind.CUSTOM && state.agentKind == AgentKind.CLAUDE_CODE) {
                            CustomProviderHeadersField(customHeaders, onCustomHeaders)
                        }
                        if (selectedKind == ProviderKind.LLM_ROUTER) {
                            OutlinedTextField(
                                value = openRouterProviderOrder,
                                onValueChange = onOpenRouterProviderOrder,
                                label = { Text(stringResource(R.string.st_provider_order)) },
                                placeholder = { Text("exacto, together") },
                                supportingText = {
                                    Text(stringResource(R.string.st_provider_order_help))
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.st_allow_provider_fallbacks), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        stringResource(R.string.st_allow_provider_fallbacks_help),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = openRouterAllowFallbacks,
                                    onCheckedChange = onOpenRouterAllowFallbacks,
                                    enabled = openRouterProviderOrder.isNotBlank(),
                                )
                            }
                        }
                        if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind in DSH_PROTOCOL_PROVIDERS && !selectedKind.fixedProtocol) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.provider_gateway_protocol), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(5.dp))
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)) {
                                    Column {
                                        listOf("anthropic-messages", "openai-completions", "openai-responses").forEach { option ->
                                            Row(
                                                Modifier.fillMaxWidth().clickable { onDshApi(option) }.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(option, Modifier.weight(1f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                AgentSelectionDot(dshApi == option)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.agent_model_access), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        if (isDiscovering) stringResource(R.string.agent_discovering) else if (models.isEmpty()) stringResource(R.string.agent_discover_models) else stringResource(R.string.agent_models_count, models.size),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PocketOrange,
                        modifier = Modifier.clickable(enabled = !isDiscovering, onClick = onDiscover).padding(6.dp),
                    )
                }

                PremiumSummaryRow(
                    icon = Icons.Default.AutoAwesome,
                    title = stringResource(R.string.agent_ai_model),
                    subtitle = model.ifBlank { stringResource(R.string.agent_select_model) },
                    expanded = false,
                    onClick = onOpenModelSheet,
                )
            } else {
                Text(
                    stringResource(R.string.st_claude_setup_token_hint),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            if (status != null) {
                Column(modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (statusOk) Icons.Default.Info else Icons.Default.Warning, null, tint = if (statusOk) PocketOrange else MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(status, fontSize = 10.sp, lineHeight = 14.sp, color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    }
                    statusProviderMessage?.let { providerMessage ->
                        Text(stringResource(R.string.st_provider_message, providerMessage), fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 21.dp, top = 4.dp))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            PremiumSummaryRow(
                icon = Icons.Default.Key,
                title = stringResource(if (selectedKind == ProviderKind.CLAUDE) R.string.agent_subscription_token else R.string.agent_credentials),
                subtitle = buildString {
                    append(activeKey?.name ?: if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_no_subscription_token_saved) else stringResource(R.string.st_no_api_key_saved))
                    if (activeKey != null) {
                        append(" · ")
                        append(stringResource(R.string.st_active))
                    }
                    activeKeyStatus?.let {
                        append(" · ")
                        append(when (it.successful) { true -> stringResource(R.string.agent_status_verified); false -> it.label; null -> stringResource(R.string.provider_checking) })
                    }
                },
                positive = activeKeyStatus?.successful == true,
                error = activeKeyStatus?.successful == false,
                expanded = keysExpanded,
                onClick = { keysExpanded = !keysExpanded },
            )

            activeKeyStatus?.let { keyStatus ->
                if (!keysExpanded) {
                    Text(
                        keyStatus.message,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = when (keyStatus.successful) {
                            true -> Color(0xFF2E9D72)
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp),
                    )
                    keyStatus.providerMessage?.let { providerMessage ->
                        Text(
                            stringResource(R.string.st_provider_message, providerMessage),
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(keysExpanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_saved_tokens_count, savedKeys.size) else stringResource(R.string.st_saved_keys_count, savedKeys.size), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(
                            if (addKeyExpanded) stringResource(R.string.action_cancel) else stringResource(R.string.st_add_key_plus),
                            fontSize = 11.sp,
                            color = PocketOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { addKeyExpanded = !addKeyExpanded }.padding(6.dp),
                        )
                    }
                    savedKeys.forEach { key ->
                        val keyStatus = keyConnectionStatuses[key.id]
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)) {
                            Column {
                                Row(
                                    Modifier.fillMaxWidth().clickable { onActivateKey(key.id) }.padding(start = 12.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(key.name, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text(if (key.isActive) stringResource(R.string.st_active) else stringResource(R.string.st_tap_to_activate), fontSize = 10.sp, color = if (key.isActive) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    AgentSelectionDot(key.isActive)
                                    IconButton(onClick = { onRemoveKey(key.id) }) {
                                        Icon(Icons.Default.DeleteSweep, stringResource(R.string.action_remove), Modifier.size(17.dp))
                                    }
                                }
                                keyStatus?.let {
                                    Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (it.successful == null) CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.5.dp)
                                        else Icon(if (it.successful) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = if (it.successful) Color(0xFF2E9D72) else MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(it.message, fontSize = 10.sp, lineHeight = 14.sp, color = if (it.successful == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                            it.providerMessage?.let { providerMessage ->
                                                Text(stringResource(R.string.st_provider_message, providerMessage), fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(addKeyExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newKeyName,
                                onValueChange = { input ->
                                    if ((input.startsWith("sk-") || input.startsWith("ant-") || input.length > 30) && !input.contains(" ") && newApiKey.isBlank()) {
                                        onNewApiKey(input.trim())
                                        onNewKeyName(context.getString(R.string.st_key_default_name, context.getString(selectedKind.titleRes())))
                                    } else onNewKeyName(input)
                                },
                                label = { Text(if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_token_name) else stringResource(R.string.provider_key_name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = newApiKey,
                                onValueChange = onNewApiKey,
                                label = { Text(if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.provider_claude_token) else stringResource(R.string.provider_api_key)) },
                                singleLine = true,
                                visualTransformation = if (newKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = { IconButton(onClick = onToggleNewKey) { Icon(if (newKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, stringResource(R.string.st_toggle_visibility)) } },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Button(
                                onClick = { onAddKey(); addKeyExpanded = false },
                                enabled = newKeyName.isNotBlank() && newApiKey.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            ) { Text(if (selectedKind == ProviderKind.CLAUDE) stringResource(R.string.st_save_token) else stringResource(R.string.st_save_api_key)) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onValidate,
                enabled = (apiKey.isNotBlank() || selectedKind == ProviderKind.CUSTOM) && !isDiscovering && !isValidating &&
                    (selectedKind == ProviderKind.CLAUDE || (baseUrl.isNotBlank() && model.isNotBlank())),
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
            ) {
                if (isValidating) {
                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(if (selectedKind == ProviderKind.CLAUDE) Icons.Default.Check else Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when {
                        isValidating && selectedKind == ProviderKind.CLAUDE -> stringResource(R.string.st_saving_token)
                        isValidating -> stringResource(R.string.st_testing_connection)
                        selectedKind == ProviderKind.CLAUDE -> stringResource(R.string.st_save_subscription_token)
                        else -> stringResource(R.string.agent_test_connection)
                    },
                    color = PocketOrange,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            // Claude subscriptions can't be pinged over HTTP; this runs a one-word Claude Code prompt.
            if (selectedKind == ProviderKind.CLAUDE && savedKeys.isNotEmpty() && state.provider.kind == ProviderKind.CLAUDE) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onTest,
                    enabled = state.apiPingStatus != ApiPingStatus.PINGING && !isValidating,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
                ) {
                    if (state.apiPingStatus == ApiPingStatus.PINGING) {
                        CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                    } else {
                        Icon(Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (state.apiPingStatus == ApiPingStatus.PINGING) R.string.st_testing_connection else R.string.agent_test_connection),
                        color = PocketOrange,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else Color(0xFF2E9D72),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            message,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private data class SwitchableAccountItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val isActive: Boolean,
    val badgeLetter: String,
    val badgeColor: Color,
)

@Composable
private fun AccountActionButtons(
    savedCount: Int,
    enabled: Boolean = true,
    onAddAccount: () -> Unit,
    onSwitchAccount: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onAddAccount,
            enabled = enabled,
            modifier = Modifier.weight(1f).height(42.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                stringResource(R.string.account_add),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onSwitchAccount,
            enabled = enabled && savedCount > 0,
            modifier = Modifier.weight(1f).height(42.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (enabled && savedCount > 0) PocketOrange.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
            Icon(
                Icons.Default.SwapHoriz,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (enabled && savedCount > 0) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(5.dp))
            Text(
                if (savedCount > 1) stringResource(R.string.account_switch_button_count, savedCount)
                else stringResource(R.string.account_switch),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled && savedCount > 0) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSwitcherSheet(
    title: String,
    subtitle: String,
    accounts: List<SwitchableAccountItem>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAddAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingRemove by remember { mutableStateOf<SwitchableAccountItem?>(null) }

    pendingRemove?.let { account ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(R.string.account_remove_confirm_title)) },
            text = { Text(stringResource(R.string.account_remove_confirm_body, account.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemove = null
                        onRemove(account.id)
                    },
                ) {
                    Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (accounts.isEmpty()) {
                Text(
                    stringResource(R.string.account_empty_hint),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.isActive) PocketOrange.copy(alpha = 0.10f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                if (item.isActive) PocketOrange.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(item.badgeColor.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                        .border(1.dp, item.badgeColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(item.badgeLetter, color = item.badgeColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        item.subtitle,
                                        fontSize = 11.sp,
                                        color = if (item.isActive) Color(0xFF2E9D72) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AgentSelectionDot(selected = item.isActive)
                                IconButton(onClick = { pendingRemove = item }) {
                                    Icon(
                                        Icons.Default.DeleteSweep,
                                        contentDescription = stringResource(R.string.action_remove),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = onAddAccount,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.account_add), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AddKeyAccountDialog(
    title: String,
    nameLabel: String,
    namePlaceholder: String,
    secretLabel: String,
    onDismiss: () -> Unit,
    onSave: (name: String, secret: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { input ->
                        if ((input.startsWith("sk-") || input.startsWith("ant-") || input.length > 30) &&
                            !input.contains(" ") && secret.isBlank()
                        ) {
                            secret = input.trim()
                        } else {
                            name = input
                        }
                    },
                    label = { Text(nameLabel) },
                    placeholder = { Text(namePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it.trim() },
                    label = { Text(secretLabel) },
                    singleLine = true,
                    visualTransformation = if (secretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { secretVisible = !secretVisible }) {
                            Icon(
                                if (secretVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stringResource(R.string.st_toggle_visibility),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, secret) },
                enabled = secret.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(stringResource(R.string.account_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun PremiumSummaryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    positive: Boolean = false,
    error: Boolean = false,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).background(PocketOrange.copy(alpha = 0.10f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = PocketOrange, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                subtitle,
                fontSize = 11.sp,
                color = when {
                    error -> MaterialTheme.colorScheme.error
                    positive -> Color(0xFF2E9D72)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) stringResource(R.string.st_collapse) else stringResource(R.string.st_expand),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Compact Runtime Updates Card.
 */
@Composable
private fun AgentUpdateBlock(
    state: AppUiState,
    onCheck: () -> Unit,
    onUpdate: (AgentKind) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.agent_runtime_updates), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text(
                    state.agentUpdateMessage ?: stringResource(R.string.agent_updates_current),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val canCheck = !state.agentUpdatesChecking && state.agentUpdating == null && state.agentInstalling == null
            Row(
                modifier = Modifier
                    .clickable(enabled = canCheck, onClick = onCheck)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.agentUpdatesChecking) {
                    CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.6.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = PocketOrange, modifier = Modifier.size(14.dp))
                }
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.agent_check_updates), color = PocketOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        state.agentUpdates.forEach { (agent, update) ->
                val updating = state.agentUpdating == agent
                val downloaded = state.agentUpdateDownloadedBytes
                val total = state.agentUpdateTotalBytes
                val fraction = if (updating && downloaded != null && total != null && total > 0L) {
                    (downloaded.toFloat() / total).coerceIn(0f, 1f)
                } else state.agentUpdateProgress.coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PocketOrange.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.28f)),
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(agent.localizedTitle(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("v${update.installedVersion} → v${update.latestVersion}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(stringResource(R.string.st_update_badge), color = PocketOrange, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        if (updating) {
                            state.agentUpdateMessage?.let { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            if (state.agentUpdateIndeterminate) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            } else {
                                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (downloaded != null || total != null) {
                                        buildString {
                                            append(formatAgentBytes(downloaded ?: 0L))
                                            total?.let { append(" / ${formatAgentBytes(it)}") }
                                        }
                                    } else {
                                        stringResource(R.string.st_processing_files)
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    buildString {
                                        append("${(fraction * 100).toInt()}%")
                                        state.agentUpdateBytesPerSecond?.takeIf { it > 0L }?.let {
                                            append(" · ${formatAgentBytes(it)}/s")
                                        }
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Button(
                                onClick = { onUpdate(agent) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = state.agentUpdating == null && state.agentInstalling == null,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(stringResource(R.string.st_update_agent, agent.localizedTitle()), fontSize = 12.sp)
                            }
                        }
                    }
                }
        }
    }
}

private fun formatAgentBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1_024L -> "%.1f KB".format(bytes / 1_024.0)
    else -> "$bytes B"
}

/**
 * Fixed-size three-dot wave. All three dots are always laid out, only their
 * alpha animates — so surrounding text never shifts while loading.
 */
@Composable
private fun AgentTypingDots(
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: androidx.compose.ui.unit.Dp = 6.dp,
    spacing: androidx.compose.ui.unit.Dp = 4.dp,
) {
    val transition = rememberInfiniteTransition(label = "agent-typing")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(900, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "wave",
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing)) {
        repeat(3) { index ->
            val alpha = 0.25f + 0.75f * ((phase + index / 3f) % 1f)
            Box(Modifier.size(dotSize).background(color.copy(alpha = alpha), CircleShape))
        }
    }
}

@Composable
private fun AgentSelectionDot(selected: Boolean) {
    Box(
        Modifier.size(22.dp).border(if (selected) 2.dp else 1.5.dp, if (selected) PocketOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(10.dp).background(PocketOrange, CircleShape))
    }
}

/** Provides popular default models for providers when discovery hasn't been run or is unavailable. */
private fun defaultModelsForProvider(kind: ProviderKind, context: android.content.Context): List<DiscoveredModel> = when (kind) {
    ProviderKind.DEEPSEEK -> listOf(
        DiscoveredModel("deepseek-v4-flash", "DeepSeek-V4 Flash"),
    )
    ProviderKind.OPENCODE_ZEN -> listOf(
        DiscoveredModel(ProviderKind.OPENCODE_ZEN.defaultModel, context.getString(R.string.md_model_opencode_default)),
    )
    ProviderKind.OPENCODE_GO -> listOf(
        DiscoveredModel("deepseek-v4.1-flash", "DeepSeek V4.1 Flash"),
        DiscoveredModel("kimi-k3.1-pro", "Kimi K3.1 Pro"),
        DiscoveredModel("gpt-6-luna", "GPT-6 Luna"),
        DiscoveredModel("claude-haiku-5-5", "Claude Haiku 5.5"),
    )
    ProviderKind.NVIDIA_NIM -> listOf(
        DiscoveredModel(ProviderKind.NVIDIA_NIM.defaultModel, "Qwen 2.5 Coder 32B"),
    )
    ProviderKind.ANTHROPIC -> listOf(
        DiscoveredModel("claude-3-7-sonnet-20250219", "Claude 3.7 Sonnet (Hybrid)"),
        DiscoveredModel("claude-3-5-sonnet-20241022", "Claude 3.5 Sonnet v2"),
        DiscoveredModel("claude-3-5-haiku-20241022", "Claude 3.5 Haiku"),
    )
    ProviderKind.LLM_ROUTER -> listOf(
        DiscoveredModel("deepseek/deepseek-r1", "DeepSeek R1 (via OpenRouter)"),
        DiscoveredModel("anthropic/claude-3.7-sonnet", "Claude 3.7 Sonnet"),
        DiscoveredModel("openai/gpt-4o", "GPT-4o"),
        DiscoveredModel("meta-llama/llama-3.3-70b-instruct", "Llama 3.3 70B"),
    )
    ProviderKind.KIMI -> listOf(
        DiscoveredModel("kimi-k2.6", "Kimi K2.6"),
        DiscoveredModel("moonshot-v1-8k", "Moonshot v1 8K"),
        DiscoveredModel("moonshot-v1-32k", "Moonshot v1 32K"),
    )
    else -> if (kind.defaultModel.isNotBlank()) listOf(
        DiscoveredModel(kind.defaultModel, context.getString(R.string.md_model_default, context.getString(kind.titleRes()), kind.defaultModel))
    ) else emptyList()
}

