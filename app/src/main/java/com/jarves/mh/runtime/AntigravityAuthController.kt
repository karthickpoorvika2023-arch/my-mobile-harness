package com.jarves.mh.runtime

import android.content.Context
import com.jarves.mh.R
import com.jarves.mh.data.AppPreferences
import com.jarves.mh.ui.AppStrings
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Drives only agy's official interactive OAuth flow; it never reads the resulting credentials. */
class AntigravityAuthController(
    private val context: Context,
    initiallySignedIn: Boolean,
    initialAccountEmail: String,
    initialAccountId: String = AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID,
    private val onSignedInChanged: (Boolean, String?, String) -> Unit,
) {
    private val installer = RuntimeInstaller(context)
    @Volatile private var currentAccountId: String = sanitizeAntigravityAccountId(initialAccountId)
    @Volatile private var pendingAccountId: String? = null
    @Volatile private var pendingRestoreState: AntigravityAuthState? = null
    private val mutableState = MutableStateFlow(
        AntigravityAuthState(
            status = if (initiallySignedIn) AntigravityAuthStatus.SIGNED_IN else AntigravityAuthStatus.SIGNED_OUT,
            message = initialAccountEmail.takeIf(String::isNotBlank)?.let { AppStrings.get(context, R.string.rt_agy_connected_as, it) },
            accountEmail = initialAccountEmail.takeIf(String::isNotBlank),
            accountId = currentAccountId,
        ),
    )
    val state: StateFlow<AntigravityAuthState> = mutableState.asStateFlow()
    private fun str(@androidx.annotation.StringRes id: Int, vararg args: Any): String = AppStrings.get(context, id, *args)
    private val authOutput = File(context.cacheDir, "antigravity-auth-output.log")
    private val logoutOutput = File(context.cacheDir, "antigravity-logout-output.log")
    @Volatile private var process: Process? = null
    @Volatile private var codeSubmitted = false

    init {
        // Remove output left by an app/process crash before starting a new OAuth flow.
        authOutput.delete()
        logoutOutput.delete()
        // A saved "signed in" flag without agy's credential file can only fail
        // every task with "authentication required"; show it as signed out.
        if (initiallySignedIn && !hasOfficialCredential(currentAccountId)) {
            onSignedInChanged(false, null, currentAccountId)
            mutableState.value = AntigravityAuthState(
                status = AntigravityAuthStatus.SIGNED_OUT,
                accountId = currentAccountId,
            )
        }
    }

    private fun officialCredentialFile(accountId: String = currentAccountId) = File(
        antigravityProfileDir(context.filesDir, accountId),
        "antigravity-oauth-token",
    )

    fun hasOfficialCredential(accountId: String = currentAccountId): Boolean =
        officialCredentialFile(accountId).isFile

    suspend fun beginLogin(addAdditionalAccount: Boolean = false) = withContext(Dispatchers.IO) {
        if (process?.isAlive == true) return@withContext
        if (!installer.isAgentInstalled(com.jarves.mh.model.AgentKind.ANTIGRAVITY)) {
            mutableState.value = mutableState.value.copy(
                status = if (addAdditionalAccount && mutableState.value.status == AntigravityAuthStatus.SIGNED_IN) {
                    mutableState.value.status
                } else {
                    AntigravityAuthStatus.ERROR
                },
                message = str(R.string.rt_agy_install_first),
            )
            return@withContext
        }
        val previousState = mutableState.value
        val adding = addAdditionalAccount && previousState.status == AntigravityAuthStatus.SIGNED_IN
        val targetAccountId = if (adding) {
            "acc-${UUID.randomUUID().toString().take(8)}"
        } else {
            currentAccountId
        }
        pendingAccountId = if (adding) targetAccountId else null
        pendingRestoreState = if (adding) previousState else null

        mutableState.value = AntigravityAuthState(
            status = AntigravityAuthStatus.STARTING,
            message = str(R.string.rt_agy_starting),
            accountEmail = if (adding) previousState.accountEmail else null,
            accountId = if (adding) previousState.accountId else targetAccountId,
            isAddingAccount = adding,
        )
        codeSubmitted = false
        authOutput.delete()
        val runtime = installer.installedRuntime()
        val workspace = java.io.File(context.filesDir, "workspaces/antigravity-auth").apply { mkdirs() }
        val profileBinds = antigravityProfileBinds(context.filesDir, targetAccountId)
        val running = installer.process(
            runtime.proot,
            runtime.rootfs,
            workspace,
            // SSH selects agy's official manual browser URL + one-time code flow.
            // NativeSpawn supplies a real PTY; PocketDev remains only the terminal.
            mapOf(
                "SSH_CONNECTION" to "127.0.0.1 1 127.0.0.1 1",
                "TERM" to "xterm-256color",
                "NO_COLOR" to "1",
            ),
            listOf(RuntimeInstaller.AGY_GUEST_PATH),
            guestWorkspacePath = "/workspace/antigravity-auth",
            emulateHardLinks = false,
            outputFile = authOutput,
            pseudoTerminal = true,
            ptyRows = 40,
            ptyColumns = 120,
            extraBinds = profileBinds,
        )
        process = running
        val native = running as? NativeSpawnProcess ?: error("Unsupported Antigravity authentication process")
        var offset = 0L
        val output = StringBuilder()
        var handshakeReplies = 0
        var lastHandshakeReplyLength = 0
        var loginMenuAdvanced = false
        var colorScreenCompleted = false
        var renderingScreenCompleted = false
        var privacyScreenCompleted = false
        var workspaceTrustCompleted = false
        var licenseAnswered = false
        var loginSucceeded = false
        try {
            while (running.isAlive || native.outputFile.length() > offset) {
                val available = native.outputFile.length() - offset
                if (available <= 0) {
                    delay(80)
                    continue
                }
                val bytes = ByteArray(minOf(available, 16L * 1024).toInt())
                val count = RandomAccessFile(native.outputFile, "r").use { file ->
                    file.seek(offset)
                    file.read(bytes)
                }
                if (count <= 0) continue
                offset += count
                output.append(bytes.decodeToString(0, count))
                val clean = sanitizeTerminalOutput(output.toString()).takeLast(40_000)
                if (handshakeReplies < 5 &&
                    output.length - lastHandshakeReplyLength > 200 &&
                    output.substring(lastHandshakeReplyLength).contains("\u001B[?u")
                ) {
                    running.outputStream.write(TERMINAL_HANDSHAKE_REPLY.toByteArray())
                    running.outputStream.flush()
                    handshakeReplies++
                    lastHandshakeReplyLength = output.length
                }
                if (handshakeReplies > 0 &&
                    !loginMenuAdvanced &&
                    clean.contains("Select login method", true) &&
                    clean.contains("> 1. Google OAuth", true) &&
                    extractGoogleOAuthUrl(clean) == null
                ) {
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    loginMenuAdvanced = true
                    if (mutableState.value.status == AntigravityAuthStatus.STARTING) {
                        mutableState.value = mutableState.value.copy(
                            message = str(R.string.rt_agy_oauth_selected),
                        )
                    }
                }
                val url = extractGoogleOAuthUrl(clean)
                if (url != null && mutableState.value.authorizationUrl == null) {
                    mutableState.value = AntigravityAuthState(
                        AntigravityAuthStatus.AWAITING_CODE,
                        authorizationUrl = url,
                        message = str(R.string.rt_agy_finish_sign_in),
                        accountEmail = if (adding) previousState.accountEmail else null,
                        accountId = if (adding) previousState.accountId else targetAccountId,
                        isAddingAccount = adding,
                    )
                }
                val licensePromptAt = latestLicensePrompt(clean)
                if (!licenseAnswered && licensePromptAt >= 0 &&
                    clean.length - licensePromptAt > LICENSE_PROMPT_MIN_CHARS
                ) {
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    licenseAnswered = true
                    mutableState.value = mutableState.value.copy(
                        message = str(R.string.rt_agy_selecting_license),
                    )
                }
                if (clean.contains("Account ineligible", true)) {
                    val reason = clean.substringAfterLast("Account ineligible", "")
                        .trimStart(':', ' ').lineSequence().firstOrNull().orEmpty().take(200)
                    error(str(R.string.rt_agy_account_ineligible, reason.ifBlank { "-" }))
                }
                if (isSignedInScreen(clean, licensePromptAt)) {
                    val email = extractSignedInEmail(clean)
                    mutableState.value = AntigravityAuthState(
                        AntigravityAuthStatus.COMPLETING,
                        message = str(R.string.rt_agy_checking_sign_in),
                        accountEmail = if (adding) previousState.accountEmail else email,
                        accountId = if (adding) previousState.accountId else targetAccountId,
                        isAddingAccount = adding,
                    )
                    awaitCredentialSettled(running, targetAccountId)
                    runCatching {
                        running.outputStream.write("/quit\r\n".toByteArray())
                        running.outputStream.flush()
                    }
                    repeat(QUIT_WAIT_STEPS) {
                        if (!running.isAlive) return@repeat
                        delay(100)
                    }
                    if (running.isAlive) running.destroy()
                    if (verifySignIn(runtime, profileBinds) == AntigravitySignInCheck.SIGNED_OUT) {
                        if (adding) {
                            cleanupPendingProfile(targetAccountId)
                            mutableState.value = previousState.copy(
                                message = str(R.string.rt_agy_sign_in_not_kept),
                                isAddingAccount = false,
                            )
                        } else {
                            onSignedInChanged(false, null, targetAccountId)
                            mutableState.value = AntigravityAuthState(
                                AntigravityAuthStatus.ERROR,
                                message = str(R.string.rt_agy_sign_in_not_kept),
                                accountId = targetAccountId,
                            )
                        }
                    } else {
                        loginSucceeded = true
                        currentAccountId = targetAccountId
                        onSignedInChanged(true, email, targetAccountId)
                        mutableState.value = AntigravityAuthState(
                            AntigravityAuthStatus.SIGNED_IN,
                            message = email?.let { str(R.string.rt_agy_connected_as, it) } ?: str(R.string.rt_agy_google_connected),
                            accountEmail = email,
                            accountId = targetAccountId,
                            isAddingAccount = false,
                        )
                    }
                    break
                }
                if (!colorScreenCompleted && clean.contains("Choose your color scheme", true)) {
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    colorScreenCompleted = true
                }
                if (!renderingScreenCompleted &&
                    clean.contains("no flickering (altscreen)", true) &&
                    clean.contains("Native Terminal experience (inline)", true)
                ) {
                    running.outputStream.write("\u001B[B\r\n".toByteArray())
                    running.outputStream.flush()
                    renderingScreenCompleted = true
                }
                if (!privacyScreenCompleted &&
                    clean.contains("Terms of Service & Data Use", true) &&
                    clean.contains("help improve Antigravity CLI", true)
                ) {
                    val optOutAndFinish = if (clean.contains("[x] Yes", true)) {
                        " \t\t\r\n"
                    } else {
                        "\t\t\r\n"
                    }
                    running.outputStream.write(optOutAndFinish.toByteArray())
                    running.outputStream.flush()
                    privacyScreenCompleted = true
                    mutableState.value = mutableState.value.copy(
                        message = str(R.string.rt_agy_finishing_setup),
                    )
                }
                if (!workspaceTrustCompleted &&
                    clean.contains("Do you trust the contents of this project", true) &&
                    clean.contains("Yes, I trust this folder", true)
                ) {
                    running.outputStream.write("\r\n".toByteArray())
                    running.outputStream.flush()
                    workspaceTrustCompleted = true
                }
                if (clean.contains("authentication failed", true) || clean.contains("failed to exchange", true)) {
                    error(str(R.string.rt_agy_auth_failed))
                }
            }
            if (!codeSubmitted && mutableState.value.status == AntigravityAuthStatus.STARTING) {
                val exit = running.waitFor()
                error(str(R.string.rt_agy_closed_early, exit))
            }
        } catch (error: Throwable) {
            if (!loginSucceeded && mutableState.value.status != AntigravityAuthStatus.SIGNED_IN) {
                if (adding) {
                    cleanupPendingProfile(targetAccountId)
                    mutableState.value = previousState.copy(
                        message = error.message?.take(240) ?: str(R.string.rt_agy_sign_in_failed),
                        isAddingAccount = false,
                    )
                } else {
                    mutableState.value = AntigravityAuthState(
                        AntigravityAuthStatus.ERROR,
                        message = error.message?.take(240) ?: str(R.string.rt_agy_sign_in_failed),
                        accountId = targetAccountId,
                    )
                }
            }
        } finally {
            if (running.isAlive) running.destroy()
            runCatching { running.outputStream.close() }
            native.outputFile.delete() // OAuth terminal output is intentionally ephemeral.
            if (adding && !loginSucceeded) {
                cleanupPendingProfile(targetAccountId)
                if (mutableState.value.isAddingAccount) {
                    mutableState.value = previousState.copy(isAddingAccount = false)
                }
            }
            pendingAccountId = null
            pendingRestoreState = null
            process = null
            codeSubmitted = false
        }
    }

    private fun cleanupPendingProfile(accountId: String) {
        if (sanitizeAntigravityAccountId(accountId) == AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID) return
        val dir = antigravityProfileDir(context.filesDir, accountId).parentFile
        runCatching { dir?.deleteRecursively() }
    }

    /** Waits until agy has written its credential file and stopped changing it. */
    private suspend fun awaitCredentialSettled(running: Process, accountId: String) {
        val credential = officialCredentialFile(accountId)
        var lastSignature = -1L to -1L
        var stableSince = 0L
        val startedAt = System.currentTimeMillis()
        while (running.isAlive && System.currentTimeMillis() - startedAt < CREDENTIAL_SETTLE_TIMEOUT_MS) {
            delay(250)
            val signature = if (credential.isFile) {
                val files = credential.parentFile?.walkTopDown()?.filter(File::isFile)?.toList().orEmpty()
                files.sumOf(File::length) to (files.maxOfOrNull(File::lastModified) ?: -1L)
            } else {
                -1L to -1L
            }
            val now = System.currentTimeMillis()
            if (signature != lastSignature) {
                lastSignature = signature
                stableSince = now
            } else if (signature.first > 0L && now - stableSince >= CREDENTIAL_STABLE_MS) {
                return
            }
        }
    }

    private suspend fun verifySignIn(
        runtime: InstalledRuntime,
        extraBinds: List<Pair<File, String>> = emptyList(),
    ): AntigravitySignInCheck = runCatching {
        val workspace = File(context.filesDir, "workspaces/antigravity-auth").apply { mkdirs() }
        val outputFile = File(context.cacheDir, "antigravity-auth-check-${System.nanoTime()}.log")
        val check = installer.process(
            runtime.proot,
            runtime.rootfs,
            workspace,
            emptyMap(),
            listOf(RuntimeInstaller.AGY_GUEST_PATH, "models"),
            guestWorkspacePath = "/workspace/antigravity-auth",
            emulateHardLinks = false,
            outputFile = outputFile,
            extraBinds = extraBinds,
        )
        try {
            runCatching { check.outputStream.close() }
            val finished = withTimeoutOrNull(SIGN_IN_CHECK_TIMEOUT_MS) {
                while (check.isAlive) delay(100)
                true
            } ?: false
            if (!finished) return@runCatching AntigravitySignInCheck.UNKNOWN
            antigravitySignInCheck(outputFile.readTailText(4_000), check.waitFor())
        } finally {
            if (check.isAlive) check.destroyForcibly()
            outputFile.delete()
        }
    }.getOrDefault(AntigravitySignInCheck.UNKNOWN)

    fun submitCode(code: String) {
        val value = code.trim()
        require(value.isNotBlank()) { str(R.string.rt_agy_paste_code) }
        val running = process ?: error(str(R.string.rt_agy_start_again))
        check(running.isAlive) { str(R.string.rt_agy_session_expired) }
        running.outputStream.write((value + "\r\n").toByteArray())
        running.outputStream.flush()
        codeSubmitted = true
        mutableState.value = mutableState.value.copy(
            status = AntigravityAuthStatus.COMPLETING,
            message = str(R.string.rt_agy_completing),
        )
    }

    /** Switches the active profile immediately without touching or deleting any credentials. */
    fun switchToAccount(accountId: String, email: String): Boolean {
        val cleanId = sanitizeAntigravityAccountId(accountId)
        if (!hasOfficialCredential(cleanId)) {
            return false
        }
        process?.destroy()
        process = null
        pendingAccountId = null
        pendingRestoreState = null
        currentAccountId = cleanId
        onSignedInChanged(true, email.takeIf(String::isNotBlank), cleanId)
        mutableState.value = AntigravityAuthState(
            status = AntigravityAuthStatus.SIGNED_IN,
            message = email.takeIf(String::isNotBlank)?.let { str(R.string.rt_agy_connected_as, it) }
                ?: str(R.string.rt_agy_google_connected),
            accountEmail = email.takeIf(String::isNotBlank),
            accountId = cleanId,
        )
        return true
    }

    suspend fun removeAccount(accountId: String) = withContext(Dispatchers.IO) {
        val cleanId = sanitizeAntigravityAccountId(accountId)
        if (cleanId == AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID) {
            val credential = officialCredentialFile(cleanId)
            if (credential.exists()) {
                check(credential.delete()) { str(R.string.rt_agy_remove_credential_failed) }
            }
            check(!hasOfficialCredential(cleanId)) { str(R.string.rt_agy_logout_incomplete) }
        } else {
            val profileRoot = antigravityProfileDir(context.filesDir, cleanId).parentFile
            if (profileRoot?.exists() == true) {
                profileRoot.deleteRecursively()
            }
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        process?.destroy()
        val previousEmail = mutableState.value.accountEmail
        val targetId = currentAccountId
        mutableState.value = AntigravityAuthState(
            status = AntigravityAuthStatus.STARTING,
            message = str(R.string.rt_agy_signing_out),
            accountEmail = previousEmail,
            accountId = targetId,
        )
        try {
            removeAccount(targetId)
            onSignedInChanged(false, null, targetId)
            mutableState.value = AntigravityAuthState(
                status = AntigravityAuthStatus.SIGNED_OUT,
                message = str(R.string.rt_agy_signed_out),
                accountId = targetId,
            )
        } catch (error: Throwable) {
            mutableState.value = AntigravityAuthState(
                status = AntigravityAuthStatus.SIGNED_IN,
                message = error.message?.take(240) ?: str(R.string.rt_agy_logout_failed),
                accountEmail = previousEmail,
                accountId = targetId,
            )
            throw error
        } finally {
            process = null
            logoutOutput.delete()
        }
    }

    fun cancel() {
        process?.destroy()
        process = null
        val pending = pendingAccountId
        val restore = pendingRestoreState
        if (pending != null) cleanupPendingProfile(pending)
        pendingAccountId = null
        pendingRestoreState = null
        mutableState.value = restore?.copy(isAddingAccount = false)
            ?: AntigravityAuthState(AntigravityAuthStatus.SIGNED_OUT, accountId = currentAccountId)
    }

    fun invalidateSession(message: String) {
        onSignedInChanged(false, null, currentAccountId)
        mutableState.value = AntigravityAuthState(
            AntigravityAuthStatus.ERROR,
            message = message,
            accountId = currentAccountId,
        )
    }
}

internal fun extractGoogleOAuthUrl(output: String): String? {
    val compact = output.replace(Regex("[\\r\\n\\t ]+"), "")
    // agy's Ink renderer wraps the URL across terminal rows. Removing that
    // whitespace reconstructs it, but the next rendered labels may then become
    // adjacent to the URL. The PKCE `state` value is the final parameter emitted
    // by agy, so terminate at its base64url-safe value instead of consuming TUI
    // copy such as "Copy and paste the URL".
    GOOGLE_OAUTH_URL.find(compact)?.value
        ?.takeIf { "client_id=" in it && "code_challenge=" in it }
        ?.let { return it }
    // Fallback for post-menu screens that print the browser URL in a different
    // shape (wrapped lines, shortened query display). Only apply once the login
    // menu has left the screen so help text cannot produce a false positive.
    if (!output.contains("Select login method", true) &&
        (output.contains("browser", true) || output.contains("visit", true) ||
            output.contains("open", true) || output.contains("code", true) ||
            output.contains("paste", true))
    ) {
        val candidates = Regex("https://[^\\s\"']{20,}")
            .findAll(compact)
            .map { it.value.trimEnd { char -> char !in URL_CHARACTERS } }
            .filter { it.length >= 30 && "." in it }
            .toList()
        return candidates.firstOrNull { "google" in it } ?: candidates.firstOrNull()
    }
    return null
}

internal enum class AntigravitySignInCheck { SIGNED_IN, SIGNED_OUT, UNKNOWN }

/**
 * Classifies `agy models`, which needs a usable sign-in but no model call. Only
 * an explicit "not signed in" answer counts as failure; network trouble must not
 * sign the user out.
 */
internal fun antigravitySignInCheck(output: String, exitCode: Int): AntigravitySignInCheck {
    val value = output.replace(Regex("\\s+"), " ")
    return when {
        AGY_SIGNED_OUT_MARKERS.any { value.contains(it, ignoreCase = true) } -> AntigravitySignInCheck.SIGNED_OUT
        exitCode == 0 -> AntigravitySignInCheck.SIGNED_IN
        else -> AntigravitySignInCheck.UNKNOWN
    }
}

private val AGY_SIGNED_OUT_MARKERS = listOf(
    "please sign in",
    "sign in required",
    "authentication required",
    "not logged in",
    "not logged into",
    "not signed in",
)

private const val CREDENTIAL_SETTLE_TIMEOUT_MS = 20_000L
private const val CREDENTIAL_STABLE_MS = 5_000L
private const val QUIT_WAIT_STEPS = 100 // 10 seconds
private const val SIGN_IN_CHECK_TIMEOUT_MS = 90_000L

private const val LICENSE_PROMPT_MIN_CHARS = 40

/** Index of the most recent license-picker prompt, or -1. */
internal fun latestLicensePrompt(output: String): Int = maxOf(
    output.lastIndexOf("Select available license", ignoreCase = true),
    output.lastIndexOf("Select License", ignoreCase = true),
)

/**
 * After a license prompt only agy's real main screen ("? for shortcuts") counts: the picker
 * itself lists "Google AI Pro" and used to be mistaken for a finished sign-in.
 */
internal fun isSignedInScreen(output: String, licensePromptAt: Int = latestLicensePrompt(output)): Boolean {
    if (output.contains("Account ineligible", true)) return false
    if (licensePromptAt >= 0) {
        return output.substring(licensePromptAt).contains("for shortcuts", true)
    }
    return output.contains("for shortcuts", true) ||
        (output.contains("Antigravity CLI", true) && output.contains("Google AI", true))
}

private fun extractSignedInEmail(output: String): String? =
    Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
        .findAll(output)
        .map { it.value }
        .firstOrNull { !it.endsWith(".apps.googleusercontent.com", ignoreCase = true) }

private val URL_CHARACTERS = ("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789" +
    "-._~:/?#[]@!$&'()*+,;=%").toSet()

private val GOOGLE_OAUTH_URL = Regex(
    "https://accounts\\.google\\.com/[^\\s\\\"'<>]*?[?&]state=[A-Za-z0-9._~-]+",
)

private const val TERMINAL_HANDSHAKE_REPLY = "\u001B[?2026;1\$y\u001B[?2027;1\$y\u001B[?1u\n"

private val AUTH_ANSI = Regex("\\u001B(?:\\][^\\u0007]*(?:\\u0007|\\u001B\\\\)|\\[[0-?]*[ -/]*[@-~]|[()][A-Z0-9])")
private fun sanitizeTerminalOutput(text: String): String = text
    .replace(AUTH_ANSI, "")
    .filter { it == '\n' || it == '\r' || it == '\t' || it.code >= 0x20 }
