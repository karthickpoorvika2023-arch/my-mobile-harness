package com.jarves.mh.data

import android.content.Context
import com.jarves.mh.R
import com.jarves.mh.model.AgentKind
import com.jarves.mh.ui.AppStrings
import com.jarves.mh.model.ChatMessage
import com.jarves.mh.model.ChatAttachment
import com.jarves.mh.model.Project
import com.jarves.mh.model.ProjectKind
import com.jarves.mh.model.ProjectType
import com.jarves.mh.model.AndroidTemplate
import com.jarves.mh.model.ProjectChat
import com.jarves.mh.model.ProviderKind
import com.jarves.mh.model.ProviderProfile
import com.jarves.mh.model.defaultDshApiForProvider
import com.jarves.mh.model.projectSlug
import com.jarves.mh.model.providersForAgent
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant

private const val CLAUDE_CUSTOM_HEADERS_ID = "claude_custom_provider_headers"

class AppPreferences(private val context: Context) {
    private val preferences = context.getSharedPreferences("pocket_preferences", Context.MODE_PRIVATE)

    var onboardingComplete: Boolean
        get() = preferences.getBoolean("onboarding_complete", false)
        set(value) { preferences.edit().putBoolean("onboarding_complete", value).apply() }

    var runtimeSetupComplete: Boolean
        get() = preferences.getBoolean("runtime_setup_complete", false)
        set(value) { preferences.edit().putBoolean("runtime_setup_complete", value).apply() }

    var backgroundSetupComplete: Boolean
        get() = preferences.getBoolean("background_setup_complete", false)
        set(value) { preferences.edit().putBoolean("background_setup_complete", value).apply() }

    var initialLanguageSelected: Boolean
        get() = preferences.getBoolean("initial_language_selected", onboardingComplete || runtimeSetupComplete)
        set(value) { preferences.edit().putBoolean("initial_language_selected", value).apply() }

    /** Coding agent engine the user picked during setup. Absent = pre-agent-choice install → Claude. */
    var agentKind: String
        get() = preferences.getString("agent_kind", AgentKind.CLAUDE_CODE.stableId) ?: AgentKind.CLAUDE_CODE.stableId
        set(value) { preferences.edit().putString("agent_kind", value).apply() }

    /** Agent chosen for the initial runtime installation; used as the leading UI tab. */
    var primaryAgentKind: String
        get() = preferences.getString("primary_agent_kind", "") ?: ""
        set(value) { preferences.edit().putString("primary_agent_kind", value).apply() }

    var antigravityModel: String
        get() = preferences.getString("agent_antigravity_model", "") ?: ""
        set(value) { preferences.edit().putString("agent_antigravity_model", value).apply() }

    var antigravityEffort: String
        get() = preferences.getString("agent_antigravity_effort", "high") ?: "high"
        set(value) { preferences.edit().putString("agent_antigravity_effort", value).apply() }

    var chatGptEffort: String
        get() = preferences.getString("agent_chatgpt_effort", "medium") ?: "medium"
        set(value) { preferences.edit().putString("agent_chatgpt_effort", value).apply() }

    /** Raw MCP server configuration ({"mcpServers": {...}}) passed to Claude Code (#78). */
    var mcpServersJson: String
        get() = preferences.getString("agent_mcp_servers_json", "").orEmpty()
        set(value) { preferences.edit().putString("agent_mcp_servers_json", value).apply() }

    /** Models the signed-in account offered on the last `agy models` run, in agy's order. */
    var antigravityModels: List<String>
        get() = preferences.getString("agent_antigravity_models", "").orEmpty()
            .split('\n').map(String::trim).filter(String::isNotEmpty)
        set(value) { preferences.edit().putString("agent_antigravity_models", value.joinToString("\n")).apply() }

    var antigravityModelsRefreshedMillis: Long
        get() = preferences.getLong("agent_antigravity_models_refreshed", 0L)
        set(value) { preferences.edit().putLong("agent_antigravity_models_refreshed", value).apply() }

    fun clearAntigravityModelCache() {
        preferences.edit()
            .remove("agent_antigravity_model")
            .remove("agent_antigravity_models")
            .remove("agent_antigravity_models_refreshed")
            .apply()
    }

    var antigravitySignedIn: Boolean
        get() = preferences.getBoolean("agent_antigravity_signed_in", false)
        set(value) { preferences.edit().putBoolean("agent_antigravity_signed_in", value).apply() }

    var antigravityAccountEmail: String
        get() = preferences.getString("agent_antigravity_account_email", "") ?: ""
        set(value) { preferences.edit().putString("agent_antigravity_account_email", value).apply() }

    /** ID of the currently active Antigravity profile ("default" uses /root/.gemini/antigravity-cli). */
    var antigravityActiveAccountId: String
        get() = preferences.getString("agent_antigravity_active_account_id", DEFAULT_ANTIGRAVITY_ACCOUNT_ID)
            ?.takeIf(String::isNotBlank) ?: DEFAULT_ANTIGRAVITY_ACCOUNT_ID
        set(value) {
            preferences.edit()
                .putString("agent_antigravity_active_account_id", value.ifBlank { DEFAULT_ANTIGRAVITY_ACCOUNT_ID })
                .apply()
        }

    /** Saved Antigravity Google account metadata only (never stores OAuth tokens). */
    fun loadAntigravityAccounts(): List<com.jarves.mh.runtime.AntigravityAccount> {
        val raw = preferences.getString("agent_antigravity_accounts", "").orEmpty()
        val parsed = runCatching {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val id = obj.optString("id").trim()
                if (id.isEmpty()) return@mapNotNull null
                com.jarves.mh.runtime.AntigravityAccount(
                    id = id,
                    email = obj.optString("email").trim(),
                    label = obj.optString("label").trim(),
                    isDefault = obj.optBoolean("isDefault", id == DEFAULT_ANTIGRAVITY_ACCOUNT_ID),
                )
            }
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) return parsed
        return if (antigravitySignedIn) {
            listOf(
                com.jarves.mh.runtime.AntigravityAccount(
                    id = DEFAULT_ANTIGRAVITY_ACCOUNT_ID,
                    email = antigravityAccountEmail,
                    isDefault = true,
                ),
            )
        } else {
            emptyList()
        }
    }

    fun saveAntigravityAccounts(accounts: List<com.jarves.mh.runtime.AntigravityAccount>) {
        val array = org.json.JSONArray()
        accounts.forEach { account ->
            array.put(
                org.json.JSONObject()
                    .put("id", account.id)
                    .put("email", account.email)
                    .put("label", account.label)
                    .put("isDefault", account.isDefault),
            )
        }
        preferences.edit().putString("agent_antigravity_accounts", array.toString()).apply()
    }

    /** versionCode whose "What's new" dialog the user has already seen. */
    var whatsNewSeenVersionCode: Int
        get() = preferences.getInt("whats_new_seen_code", 0)
        set(value) { preferences.edit().putInt("whats_new_seen_code", value).apply() }

    /** Whether the user has opened Backup & Restore since it was introduced (clears the "new" dot). */
    var backupFeatureSeen: Boolean
        get() = preferences.getBoolean("backup_feature_seen", false)
        set(value) { preferences.edit().putBoolean("backup_feature_seen", value).apply() }

    var githubLogin: String
        get() = preferences.getString("github_login", "") ?: ""
        set(value) { preferences.edit().putString("github_login", value).apply() }

    fun saveAgentConversation(agent: AgentKind, projectId: String, chatId: String, conversationId: String?) {
        val key = agentConversationKey(agent, projectId, chatId)
        preferences.edit().apply {
            if (conversationId.isNullOrBlank()) remove(key) else putString(key, conversationId)
        }.commit()
    }

    fun loadAgentConversation(agent: AgentKind, projectId: String, chatId: String): String? =
        preferences.getString(agentConversationKey(agent, projectId, chatId), null)

    fun clearAgentConversations(agent: AgentKind, accountId: String? = null) {
        val stable = agent.stableId
        val prefix = if (agent == AgentKind.ANTIGRAVITY && !accountId.isNullOrBlank() && accountId != DEFAULT_ANTIGRAVITY_ACCOUNT_ID) {
            "agent_conversation_v2_${accountId}_${stable}_"
        } else {
            null
        }
        val keys = preferences.all.keys.filter { key ->
            if (prefix != null) {
                key.startsWith(prefix)
            } else {
                key.startsWith("agent_conversation_${stable}_") ||
                    key.startsWith("agent_conversation_v2_${stable}_")
            }
        }
        if (keys.isEmpty()) return
        preferences.edit().apply { keys.forEach(::remove) }.apply()
    }

    private fun agentConversationKey(agent: AgentKind, projectId: String, chatId: String): String {
        // Antigravity v2 sessions are created with an explicit CLI project so
        // old default-project conversations cannot redirect writes to scratch.
        // Non-default accounts get an account-scoped prefix so switching never mixes threads.
        val version = if (agent == AgentKind.ANTIGRAVITY) {
            val activeId = antigravityActiveAccountId
            if (activeId == DEFAULT_ANTIGRAVITY_ACCOUNT_ID) "v2_" else "v2_${activeId}_"
        } else {
            ""
        }
        return "agent_conversation_${version}${agent.stableId}_${projectId}_$chatId"
    }

    /** Pinned dsh version recorded when DeepSeek Harness was installed. */
    var dshVersion: String
        get() = preferences.getString("dsh_version", "") ?: ""
        set(value) { preferences.edit().putString("dsh_version", value).apply() }

    var themeMode: String
        get() = preferences.getString("theme_mode", "dark") ?: "dark"
        set(value) { preferences.edit().putString("theme_mode", value).apply() }

    var languageCode: String
        get() = preferences.getString("language_code", "system") ?: "system"
        set(value) { preferences.edit().putString("language_code", value).apply() }

    var legacySeededCredentialRemoved: Boolean
        get() = preferences.getBoolean("legacy_seeded_credential_removed", false)
        set(value) { preferences.edit().putBoolean("legacy_seeded_credential_removed", value).apply() }

    var testProviderDefaultsVersion: Int
        get() = preferences.getInt("test_provider_defaults_version", 0)
        set(value) { preferences.edit().putInt("test_provider_defaults_version", value).apply() }

    var lastAppUpdateCheckMillis: Long
        get() = preferences.getLong("last_app_update_check_millis", 0L)
        set(value) { preferences.edit().putLong("last_app_update_check_millis", value).apply() }

    /**
     * Debug-only manifest URL override. Empty in release builds; populated via
     * Settings → Update channel in debug builds so a local server (exposed via
     * Cloudflare Tunnel or ngrok) can be tested without publishing a release.
     */
    var debugUpdateManifestUrl: String
        get() = preferences.getString("debug_update_manifest_url", "") ?: ""
        set(value) { preferences.edit().putString("debug_update_manifest_url", value).apply() }

    /** Development stacks the user picked during onboarding (names of DevStack). */
    var selectedDevStacks: Set<String>
        get() {
            val raw = preferences.getString("selected_dev_stacks", null) ?: return emptySet()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }.toSet()
            }.getOrDefault(emptySet())
        }
        set(value) {
            val arr = JSONArray()
            value.sorted().forEach(arr::put)
            preferences.edit().putString("selected_dev_stacks", arr.toString()).apply()
        }


    /** Every portable setting, typed, for backups. Device-only state stays out. */
    fun exportAll(): JSONObject {
        val result = JSONObject()
        preferences.all.forEach { (key, value) ->
            if (key in DEVICE_ONLY_KEYS || value == null) return@forEach
            val (type, encoded) = when (value) {
                is Boolean -> "bool" to value
                is Int -> "int" to value
                is Long -> "long" to value
                is Float -> "float" to value.toDouble()
                is String -> "string" to value
                is Set<*> -> "set" to JSONArray(value.filterIsInstance<String>())
                else -> return@forEach
            }
            result.put(key, JSONObject().put("t", type).put("v", encoded))
        }
        return result
    }

    /** Replaces portable settings with [backup] while keeping this device's install state. */
    fun importAll(backup: JSONObject) {
        val kept = preferences.all.filterKeys { it in DEVICE_ONLY_KEYS }
        val editor = preferences.edit().clear()
        kept.forEach { (key, value) -> editor.putTyped(key, value) }
        backup.keys().forEach { key ->
            if (key in DEVICE_ONLY_KEYS) return@forEach
            val item = backup.optJSONObject(key) ?: return@forEach
            when (item.optString("t")) {
                "bool" -> editor.putBoolean(key, item.optBoolean("v"))
                "int" -> editor.putInt(key, item.optInt("v"))
                "long" -> editor.putLong(key, item.optLong("v"))
                "float" -> editor.putFloat(key, item.optDouble("v").toFloat())
                "string" -> editor.putString(key, item.optString("v"))
                "set" -> item.optJSONArray("v")?.let { array ->
                    editor.putStringSet(key, (0 until array.length()).map(array::optString).toSet())
                }
            }
        }
        editor.commit()
    }

    private fun android.content.SharedPreferences.Editor.putTyped(key: String, value: Any?) {
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Float -> putFloat(key, value)
            is String -> putString(key, value)
            is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
        }
    }

    fun saveProvider(profile: ProviderProfile, agent: AgentKind? = null) {
        val editor = preferences.edit()
            .putString("provider_kind", profile.kind.name)
            .putString("provider_base_url", profile.baseUrl)
            .putString("provider_model", profile.model)
            .putString("provider_dsh_api", profile.dshApi)
            .putString("provider_openrouter_order", profile.openRouterProviderOrder)
            .putBoolean("provider_openrouter_allow_fallbacks", profile.openRouterAllowFallbacks)
        if (agent != null) {
            val prefix = providerPrefix(agent)
            editor
                .putString("${prefix}kind", profile.kind.name)
                .putString("${prefix}base_url", profile.baseUrl)
                .putString("${prefix}model", profile.model)
                .putString("${prefix}dsh_api", profile.dshApi)
                .putString("${prefix}openrouter_order", profile.openRouterProviderOrder)
                .putBoolean("${prefix}openrouter_allow_fallbacks", profile.openRouterAllowFallbacks)
        }
        editor.apply()
    }

    fun saveClaudeCustomHeaders(vault: ApiKeyVault, profile: ProviderProfile) {
        if (profile.customHeaders.isBlank()) {
            vault.remove(CLAUDE_CUSTOM_HEADERS_ID)
        } else {
            val value = "${profile.resolvedBaseUrl.trim().trimEnd('/')}\n${profile.customHeaders}"
            vault.put(CLAUDE_CUSTOM_HEADERS_ID, java.util.Base64.getUrlEncoder().encodeToString(value.toByteArray()))
        }
    }

    private fun loadClaudeCustomHeaders(vault: ApiKeyVault, baseUrl: String): String {
        val encoded = vault.get(CLAUDE_CUSTOM_HEADERS_ID) ?: return ""
        val decoded = runCatching { java.util.Base64.getUrlDecoder().decode(encoded).decodeToString() }
            .getOrDefault("")
        val prefix = "${baseUrl.trim().trimEnd('/')}\n"
        return if (decoded.startsWith(prefix)) decoded.removePrefix(prefix) else ""
    }

    fun loadProvider(vault: ApiKeyVault, agent: AgentKind? = null): ProviderProfile {
        val prefix = agent?.let(::providerPrefix)
        val hasAgentProfile = prefix != null && preferences.contains("${prefix}kind")
        val sourcePrefix = if (hasAgentProfile) prefix.orEmpty() else "provider_"
        val storedKind = runCatching {
            ProviderKind.valueOf(preferences.getString("${sourcePrefix}kind", null).orEmpty())
        }.getOrNull()
        val storedBaseUrl = storedKind?.let {
            preferences.getString("${sourcePrefix}base_url", it.defaultBaseUrl) ?: it.defaultBaseUrl
        }.orEmpty()
        val storedModel = storedKind?.let {
            preferences.getString("${sourcePrefix}model", it.defaultModel) ?: it.defaultModel
        }.orEmpty()
        // Older builds copied the global Claude/Anthropic default into a new
        // DeepSeek Harness profile. Treat that untouched, keyless placeholder
        // as unconfigured so DeepSeek opens on its own official provider.
        val legacyClaudeDefaultInDeepSeek = agent == AgentKind.DEEPSEEK_HARNESS &&
            storedKind == ProviderKind.ANTHROPIC &&
            !vault.contains(ProviderKind.ANTHROPIC.name) &&
            storedBaseUrl == ProviderKind.ANTHROPIC.defaultBaseUrl &&
            storedModel == ProviderKind.ANTHROPIC.defaultModel
        val kind = when {
            agent == null -> storedKind ?: ProviderKind.ANTHROPIC
            agent == AgentKind.DEEPSEEK_HARNESS && (!hasAgentProfile || legacyClaudeDefaultInDeepSeek) -> ProviderKind.DEEPSEEK
            agent == AgentKind.CHATGPT -> ProviderKind.OPENAI
            agent == AgentKind.FREE_LLM -> ProviderKind.FREE_LLM
            storedKind != null && storedKind in providersForAgent(agent) -> storedKind
            agent == AgentKind.DEEPSEEK_HARNESS -> ProviderKind.DEEPSEEK
            else -> ProviderKind.ANTHROPIC
        }
        val useStoredValues = storedKind == kind
        val savedModel = if (useStoredValues) {
            preferences.getString("${sourcePrefix}model", kind.defaultModel) ?: kind.defaultModel
        } else {
            kind.defaultModel
        }
        // DeepSeek retired its legacy alias. Migrate only DeepSeek profiles so
        // custom and gateway providers keep their independently selected model.
        val model = if (
            kind == ProviderKind.DEEPSEEK &&
            savedModel in setOf("deepseek-chat", "deepseek-reasoner")
        ) {
            kind.defaultModel.also {
                preferences.edit().putString("${sourcePrefix}model", it).apply()
            }
        } else {
            savedModel
        }
        val baseUrl = if (useStoredValues) {
            preferences.getString("${sourcePrefix}base_url", kind.defaultBaseUrl) ?: kind.defaultBaseUrl
        } else {
            kind.defaultBaseUrl
        }
        return ProviderProfile(
            kind = kind,
            baseUrl = baseUrl,
            customHeaders = if (agent == AgentKind.CLAUDE_CODE && kind == ProviderKind.CUSTOM) {
                loadClaudeCustomHeaders(vault, baseUrl)
            } else {
                ""
            },
            model = model,
            hasSecret = vault.contains(kind.name),
            dshApi = if (useStoredValues) {
                preferences.getString("${sourcePrefix}dsh_api", defaultDshApiForProvider(kind))
                    ?: defaultDshApiForProvider(kind)
            } else {
                defaultDshApiForProvider(kind)
            },
            openRouterProviderOrder = if (useStoredValues) {
                preferences.getString("${sourcePrefix}openrouter_order", "").orEmpty()
            } else {
                ""
            },
            openRouterAllowFallbacks = if (useStoredValues) {
                preferences.getBoolean("${sourcePrefix}openrouter_allow_fallbacks", true)
            } else {
                true
            },
        )
    }

    private fun providerPrefix(agent: AgentKind): String = "provider_${agent.stableId.replace('-', '_')}_"

    fun saveProjects(projects: List<Project>) {
        val arr = JSONArray()
        projects.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("description", p.description)
                put("language", p.language)
                put("slug", p.slug)
                put("rootPath", p.rootPath)
                put("updatedAtMillis", p.updatedAtMillis)
                put("kind", p.kind.name)
                put("type", p.type.name)
                p.androidTemplate?.let { put("androidTemplate", it.name) }
            })
        }
        preferences.edit().putString("projects_json", arr.toString()).apply()
    }

    fun loadProjects(): List<Project> {
        val raw = preferences.getString("projects_json", null) ?: return emptyList()
        var needsSave = false
        var droppedEntries = false
        val list = runCatching {
            val arr = JSONArray(raw)
            val usedSlugs = mutableSetOf<String>()
            (0 until arr.length()).mapNotNull { i -> runCatching {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.getString("name")
                val storedKind = obj.optString("kind", ProjectKind.PROJECT.name)
                if (!obj.has("kind") || storedKind == "QUICK_CHAT") needsSave = true
                val requestedSlug = obj.optString("slug").ifBlank { projectSlug(name) }
                var slug = requestedSlug
                if (!usedSlugs.add(slug)) {
                    slug = "$requestedSlug-${id.take(6)}"
                    var suffix = 2
                    while (!usedSlugs.add(slug)) slug = "$requestedSlug-${suffix++}"
                }
                if (slug != obj.optString("slug")) needsSave = true
                var millis = obj.optLong("updatedAtMillis", 0L)
                if (millis <= 0L) {
                    val workspaceDir = File(context.filesDir, "workspaces/$id")
                    millis = if (workspaceDir.exists() && workspaceDir.lastModified() > 0L) {
                        workspaceDir.lastModified()
                    } else {
                        System.currentTimeMillis() - 3600_000L
                    }
                    needsSave = true
                }
                Project(
                    id = id,
                    name = name,
                    description = obj.optString("description", ""),
                    language = obj.optString("language", ""),
                    slug = slug,
                    rootPath = obj.optString("rootPath", "").takeIf { root ->
                        root.isBlank() || (!root.startsWith('/') && !root.contains(".."))
                    } ?: "",
                    updatedAtMillis = millis,
                    kind = when (storedKind) {
                        "QUICK_CHAT" -> ProjectKind.QUICK_PROJECT
                        else -> runCatching { ProjectKind.valueOf(storedKind) }
                            .getOrDefault(ProjectKind.PROJECT)
                    },
                    type = runCatching {
                        ProjectType.valueOf(obj.optString("type", ProjectType.GENERAL.name))
                    }.getOrDefault(ProjectType.GENERAL),
                    androidTemplate = obj.optString("androidTemplate").takeIf(String::isNotBlank)?.let {
                        runCatching { AndroidTemplate.valueOf(it) }.getOrNull()
                    },
                )
            }.onFailure { droppedEntries = true }.getOrNull() }
        }.getOrElse {
            droppedEntries = true
            emptyList()
        }

        if (droppedEntries) {
            // Keep the unreadable original so a later save can never silently destroy it.
            preferences.edit().putString("projects_json_corrupt_backup", raw).apply()
            android.util.Log.w("AppPreferences", "Skipped unreadable project entries; original kept as backup")
        }
        if (needsSave && list.isNotEmpty() && !droppedEntries) {
            saveProjects(list)
        }
        return list
    }

    private val chatsDir = File(context.filesDir, "chats").also { it.mkdirs() }

    fun saveProjectChats(projectId: String, chats: List<ProjectChat>) {
        val projectDir = File(chatsDir, projectId).also { it.mkdirs() }
        val arr = JSONArray()
        chats.forEach { chat ->
            arr.put(JSONObject().apply {
                put("id", chat.id)
                put("title", chat.title)
                put("createdAtMillis", chat.createdAtMillis)
                put("updatedAtMillis", chat.updatedAtMillis)
                put("isPinned", chat.isPinned)
                put("isCustomTitle", chat.isCustomTitle)
                if (!chat.pinFolder.isNullOrBlank()) put("pinFolder", chat.pinFolder)
            })
        }
        File(projectDir, "index.json").writeText(arr.toString())
    }

    fun loadProjectChats(projectId: String): List<ProjectChat> {
        val projectDir = File(chatsDir, projectId).also { it.mkdirs() }
        val index = File(projectDir, "index.json")
        if (index.exists()) {
            val parsed = runCatching {
                val arr = JSONArray(index.readText())
                (0 until arr.length()).mapNotNull { i ->
                    runCatching {
                        val obj = arr.getJSONObject(i)
                        ProjectChat(
                            id = obj.getString("id"),
                            title = obj.optString("title", "Chat"),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                            isPinned = obj.optBoolean("isPinned", false),
                            pinFolder = obj.optString("pinFolder").takeIf(String::isNotBlank),
                            isCustomTitle = obj.optBoolean("isCustomTitle", false),
                        )
                    }.getOrNull()
                }.sortedByDescending { it.updatedAtMillis }
            }.getOrNull()
            if (parsed != null) return parsed
            // The index is unreadable: rebuild it from the chat files so conversations are not lost.
            runCatching { index.copyTo(File(projectDir, "index.json.corrupt-${System.currentTimeMillis()}")) }
            val rebuilt = rebuildChatIndex(projectDir)
            saveProjectChats(projectId, rebuilt)
            return rebuilt
        }

        // Migrate the original one-file-per-project conversation without losing it.
        val legacy = File(chatsDir, "$projectId.json")
        val legacyMessages = loadLegacyMessages(legacy)
        val now = System.currentTimeMillis()
        val chat = ProjectChat(
            id = "main",
            title = latestChatPreviewTitle(legacyMessages) ?: "Main chat",
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        saveProjectChats(projectId, listOf(chat))
        if (legacyMessages.isNotEmpty()) saveMessages(projectId, chat.id, legacyMessages)
        return listOf(chat)
    }

    private fun rebuildChatIndex(projectDir: File): List<ProjectChat> =
        projectDir.listFiles { file ->
            file.isFile && file.name.endsWith(".json") && file.name != "index.json" && !file.name.startsWith(".")
        }.orEmpty().map { file ->
            val id = file.name.removeSuffix(".json")
            val latestUserText = latestChatPreviewTitle(loadLegacyMessages(file))
            ProjectChat(
                id = id,
                title = latestUserText ?: "Recovered chat",
                createdAtMillis = file.lastModified(),
                updatedAtMillis = file.lastModified(),
            )
        }.sortedByDescending { it.updatedAtMillis }

    /** True when the project has at least one chat transcript file with content, without parsing it. */
    fun hasChatContent(projectId: String): Boolean {
        val projectDir = File(chatsDir, projectId)
        val legacy = File(chatsDir, "$projectId.json")
        if (legacy.isFile && legacy.length() > 2) return true
        return projectDir.listFiles { file ->
            file.isFile && file.name.endsWith(".json") && file.name != "index.json" &&
                !file.name.startsWith(".") && file.length() > 2
        }?.isNotEmpty() == true
    }

    @Synchronized
    fun saveMessages(projectId: String, chatId: String, messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("fromUser", m.fromUser)
                put("text", m.text)
                put("createdAt", m.createdAt.toString())
                put("attachments", JSONArray().apply {
                    m.attachments.forEach { attachment ->
                        put(JSONObject().apply {
                            put("id", attachment.id)
                            put("displayName", attachment.displayName)
                            put("relativePath", attachment.relativePath)
                            put("mimeType", attachment.mimeType)
                            put("sizeBytes", attachment.sizeBytes)
                        })
                    }
                })
                put("workedMillis", m.workedMillis)
                put("isSaved", m.isSaved)
                if (!m.savedFolder.isNullOrBlank()) put("savedFolder", m.savedFolder)
                put("isPinned", m.isPinned)
                if (!m.pinFolder.isNullOrBlank()) put("pinFolder", m.pinFolder)
                put("workItems", JSONArray().apply {
                    m.workItems.forEach { item ->
                        put(JSONObject().apply {
                            put("title", item.title)
                            put("detail", item.detail)
                            put("isComplete", item.isComplete)
                            put("isCommand", item.isCommand)
                        })
                    }
                })
            })
        }
        val projectDir = File(chatsDir, projectId).also { it.mkdirs() }
        val destination = File(projectDir, "$chatId.json")
        val temporary = File(projectDir, ".$chatId.json.tmp")
        temporary.writeText(arr.toString())
        if (!temporary.renameTo(destination)) {
            temporary.copyTo(destination, overwrite = true)
            temporary.delete()
        }
    }

    fun loadMessages(projectId: String, chatId: String): List<ChatMessage> {
        val file = File(File(chatsDir, projectId), "$chatId.json")
        return loadLegacyMessages(file)
    }

    fun deleteProjectChats(projectId: String) {
        File(chatsDir, projectId).deleteRecursively()
        File(chatsDir, "$projectId.json").delete()
    }

    @Synchronized
    fun deleteProjectChat(projectId: String, chatId: String) {
        val projectDir = File(chatsDir, projectId)
        File(projectDir, "$chatId.json").delete()
        File(projectDir, ".$chatId.json.tmp").delete()
        AgentKind.entries.forEach { agent ->
            saveAgentConversation(agent, projectId, chatId, null)
        }
        saveDraftPrompt(projectId, chatId, "")
        savePendingAttachments(projectId, chatId, emptyList())
    }

    private fun loadLegacyMessages(file: File): List<ChatMessage> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i -> runCatching {
                val obj = arr.getJSONObject(i)
                ChatMessage(
                    id = obj.getString("id"),
                    fromUser = obj.getBoolean("fromUser"),
                    text = obj.getString("text"),
                    createdAt = runCatching { Instant.parse(obj.getString("createdAt")) }
                        .getOrDefault(Instant.now()),
                    attachments = obj.optJSONArray("attachments")?.let { attachments ->
                        (0 until attachments.length()).mapNotNull { index ->
                            runCatching {
                                attachments.getJSONObject(index).let { attachment ->
                                    ChatAttachment(
                                        id = attachment.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                        displayName = attachment.getString("displayName"),
                                        relativePath = attachment.getString("relativePath"),
                                        mimeType = attachment.optString("mimeType", "application/octet-stream"),
                                        sizeBytes = attachment.optLong("sizeBytes", 0L),
                                    )
                                }
                            }.getOrNull()
                        }
                    }.orEmpty(),
                    workedMillis = obj.optLong("workedMillis", 0L),
                    isSaved = obj.optBoolean("isSaved", false),
                    savedFolder = obj.optString("savedFolder", "").takeIf(String::isNotBlank),
                    isPinned = obj.optBoolean("isPinned", false),
                    pinFolder = obj.optString("pinFolder", "").takeIf(String::isNotBlank),
                    workItems = obj.optJSONArray("workItems")?.let { workItems ->
                        (0 until workItems.length()).mapNotNull { index ->
                            runCatching {
                                workItems.getJSONObject(index).let { item ->
                                    com.jarves.mh.model.ActivityItem(
                                        title = item.optString("title"),
                                        detail = item.optString("detail"),
                                        isComplete = item.optBoolean("isComplete", true),
                                        isCommand = item.optBoolean("isCommand", false),
                                    )
                                }
                            }.getOrNull()
                        }
                    }.orEmpty(),
                )
            }.getOrNull() }
        }.getOrElse {
            // Keep a copy before a later save overwrites the unreadable transcript.
            runCatching { file.copyTo(File(file.parentFile, "${file.name}.corrupt-${System.currentTimeMillis()}")) }
            emptyList()
        }
    }

    fun loadSavedFolders(projectId: String? = null): List<String> {
        val key = if (!projectId.isNullOrBlank()) "saved_message_folders_$projectId" else "saved_message_folders"
        val raw = preferences.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { index ->
                arr.optString(index).trim().takeIf(String::isNotBlank)
            }.distinctBy { it.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun saveSavedFolders(folders: List<String>, projectId: String? = null) {
        val key = if (!projectId.isNullOrBlank()) "saved_message_folders_$projectId" else "saved_message_folders"
        val arr = JSONArray()
        folders.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }.forEach(arr::put)
        preferences.edit().putString(key, arr.toString()).apply()
    }

    fun loadPinnedChatFolders(projectId: String? = null): List<String> {
        val key = if (!projectId.isNullOrBlank()) "pinned_chat_folders_$projectId" else "pinned_chat_folders"
        val raw = preferences.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { index ->
                arr.optString(index).trim().takeIf(String::isNotBlank)
            }.distinctBy { it.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun savePinnedChatFolders(folders: List<String>, projectId: String? = null) {
        val key = if (!projectId.isNullOrBlank()) "pinned_chat_folders_$projectId" else "pinned_chat_folders"
        val arr = JSONArray()
        folders.map(String::trim).filter(String::isNotBlank).distinctBy { it.lowercase() }.forEach(arr::put)
        preferences.edit().putString(key, arr.toString()).apply()
    }

    fun loadDraftPrompt(projectId: String, chatId: String): String =
        preferences.getString("draft_prompt_${projectId}_$chatId", "").orEmpty()

    fun saveDraftPrompt(projectId: String, chatId: String, text: String) {
        val key = "draft_prompt_${projectId}_$chatId"
        if (text.isEmpty()) {
            preferences.edit().remove(key).apply()
        } else {
            preferences.edit().putString(key, text).apply()
        }
    }

    fun loadPendingAttachments(projectId: String, chatId: String): List<ChatAttachment> {
        val raw = preferences.getString("pending_attachments_${projectId}_$chatId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val rel = obj.optString("relativePath").takeIf(String::isNotBlank) ?: return@mapNotNull null
                ChatAttachment(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    displayName = obj.optString("displayName").ifBlank { File(rel).name },
                    relativePath = rel,
                    mimeType = obj.optString("mimeType").ifBlank { "application/octet-stream" },
                    sizeBytes = obj.optLong("sizeBytes", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePendingAttachments(projectId: String, chatId: String, attachments: List<ChatAttachment>) {
        val key = "pending_attachments_${projectId}_$chatId"
        if (attachments.isEmpty()) {
            preferences.edit().remove(key).apply()
            return
        }
        val arr = JSONArray()
        attachments.forEach { att ->
            arr.put(
                JSONObject()
                    .put("id", att.id)
                    .put("displayName", att.displayName)
                    .put("relativePath", att.relativePath)
                    .put("mimeType", att.mimeType)
                    .put("sizeBytes", att.sizeBytes),
            )
        }
        preferences.edit().putString(key, arr.toString()).apply()
    }

    var permissionMode: String
        get() = preferences.getString("agent_permission_mode", "auto") ?: "auto"
        set(value) {
            preferences.edit().putString("agent_permission_mode", value).apply()
        }

    fun loadChatAgeColors(): Triple<Long, Long, Long> = Triple(
        preferences.getLong("chat_age_today_color", 0xFF4CAF50L),
        preferences.getLong("chat_age_yesterday_color", 0xFFFFCA28L),
        preferences.getLong("chat_age_older_color", 0xFFF06292L),
    )

    fun saveChatAgeColors(todayArgb: Long, yesterdayArgb: Long, olderArgb: Long) {
        preferences.edit()
            .putLong("chat_age_today_color", todayArgb)
            .putLong("chat_age_yesterday_color", yesterdayArgb)
            .putLong("chat_age_older_color", olderArgb)
            .apply()
    }

    fun loadChatBackgroundColor(): Long? =
        if (preferences.contains("chat_age_bg_color")) preferences.getLong("chat_age_bg_color", 0L) else null

    fun saveChatBackgroundColor(argb: Long?) {
        val editor = preferences.edit()
        if (argb == null) editor.remove("chat_age_bg_color") else editor.putLong("chat_age_bg_color", argb)
        editor.apply()
    }

    /** Persists queued/staged follow-up prompts across app minimize, restart, and APK updates. */
    fun saveQueuedFollowUps(items: List<com.jarves.mh.ui.QueuedFollowUp>) {
        if (items.isEmpty()) {
            preferences.edit().remove("queued_follow_ups_v1").commit()
            return
        }
        val array = JSONArray()
        items.forEach { item ->
            val attArray = JSONArray()
            item.attachments.forEach { att ->
                attArray.put(
                    JSONObject()
                        .put("id", att.id)
                        .put("displayName", att.displayName)
                        .put("relativePath", att.relativePath)
                        .put("mimeType", att.mimeType)
                        .put("sizeBytes", att.sizeBytes),
                )
            }
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("projectId", item.projectId)
                    .put("prompt", item.prompt)
                    .put("attachments", attArray)
                    .put("selectedSkill", item.selectedSkill ?: "")
                    .put("chatId", item.chatId ?: "")
                    .put("alreadyAddedToTranscript", item.alreadyAddedToTranscript)
                    .put("voiceSummary", item.voiceSummary ?: ""),
            )
        }
        preferences.edit().putString("queued_follow_ups_v1", array.toString()).commit()
    }

    fun loadQueuedFollowUps(): List<com.jarves.mh.ui.QueuedFollowUp> {
        val raw = preferences.getString("queued_follow_ups_v1", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                val projectId = obj.optString("projectId").takeIf(String::isNotBlank) ?: return@mapNotNull null
                val attArray = obj.optJSONArray("attachments") ?: JSONArray()
                val attachments = (0 until attArray.length()).mapNotNull { j ->
                    val attObj = attArray.optJSONObject(j) ?: return@mapNotNull null
                    val rel = attObj.optString("relativePath").takeIf(String::isNotBlank) ?: return@mapNotNull null
                    ChatAttachment(
                        id = attObj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        displayName = attObj.optString("displayName").ifBlank { File(rel).name },
                        relativePath = rel,
                        mimeType = attObj.optString("mimeType").ifBlank { "application/octet-stream" },
                        sizeBytes = attObj.optLong("sizeBytes", 0L),
                    )
                }
                com.jarves.mh.ui.QueuedFollowUp(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    projectId = projectId,
                    prompt = obj.optString("prompt"),
                    attachments = attachments,
                    selectedSkill = obj.optString("selectedSkill").takeIf(String::isNotBlank),
                    chatId = obj.optString("chatId").takeIf(String::isNotBlank),
                    alreadyAddedToTranscript = obj.optBoolean("alreadyAddedToTranscript", false),
                    voiceSummary = obj.optString("voiceSummary").takeIf(String::isNotBlank),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun latestChatPreviewTitle(messages: List<ChatMessage>): String? {
        val userMessages = messages.asReversed().filter { it.fromUser }
        val latestText = userMessages.firstOrNull { it.text.isNotBlank() }?.text
        if (!latestText.isNullOrBlank()) return latestText.toChatTitle()
        val latestWithAttachment = userMessages.firstOrNull { it.attachments.isNotEmpty() } ?: return null
        return attachmentSummaryLabel(latestWithAttachment.attachments)
    }

    fun attachmentSummaryLabel(attachments: List<ChatAttachment>): String {
        val hasAudio = attachments.any {
            val ext = it.displayName.substringAfterLast('.', "").lowercase()
            it.mimeType.startsWith("audio/", ignoreCase = true) || ext in setOf("m4a", "mp3", "wav", "ogg", "aac", "opus", "amr")
        }
        val hasImage = attachments.any {
            val ext = it.displayName.substringAfterLast('.', "").lowercase()
            it.mimeType.startsWith("image/", ignoreCase = true) || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic")
        }
        val hasVideo = attachments.any {
            val ext = it.displayName.substringAfterLast('.', "").lowercase()
            it.mimeType.startsWith("video/", ignoreCase = true) || ext in setOf("mp4", "mov", "mkv", "webm", "3gp", "avi")
        }
        val res = when {
            hasAudio && !hasImage && !hasVideo -> R.string.chat_title_voice
            hasImage && !hasAudio && !hasVideo -> R.string.chat_title_image
            hasVideo && !hasAudio && !hasImage -> R.string.chat_title_video
            else -> R.string.md_chat_title_attachments
        }
        return AppStrings.get(context, res)
    }

    fun formatChatTitle(raw: String): String = raw.toChatTitle()

    private fun String.toChatTitle(): String {
        val clean = replace(Regex("\\s+"), " ").trim()
        return if (clean.length <= MAX_CHAT_TITLE_CHARS) clean else clean.take(MAX_CHAT_TITLE_CHARS - 1).trimEnd() + "…"
    }

    companion object {
        const val DEFAULT_ANTIGRAVITY_ACCOUNT_ID = "default"
        private const val MAX_CHAT_TITLE_CHARS = 120

        /** Install and update state that describes this phone, not the user's work. */
        val DEVICE_ONLY_KEYS = setOf(
            "runtime_setup_complete",
            "background_setup_complete",
            "last_app_update_check_millis",
            "debug_update_manifest_url",
            "test_provider_defaults_version",
            "dsh_version",
            "whats_new_seen_code",
            "backup_feature_seen",
        )
    }
}
