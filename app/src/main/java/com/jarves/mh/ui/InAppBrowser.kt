package com.jarves.mh.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.zip.ZipFile
import com.jarves.mh.runtime.AndroidAppInstaller
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarves.mh.R
import com.jarves.mh.ui.theme.PocketGreen
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val DEFAULT_BROWSER_HOME_URL = "https://www.google.com"
private const val BROWSER_PREFS_NAME = "in_app_browser_tabs"
private const val DOWNLOAD_HISTORY_PREFS = "in_app_browser_downloads"
private const val KEY_DOWNLOAD_HISTORY = "history_json"
private const val KEY_TABS = "tabs_json"
private const val KEY_ACTIVE_TAB_ID = "active_tab_id"

private val FACEBOOK_ANDROID_PACKAGES = listOf("com.facebook.katana", "com.facebook.lite")

internal fun isFacebookLink(url: String): Boolean {
    val host = runCatching { Uri.parse(url).host?.lowercase(Locale.US).orEmpty() }.getOrDefault("")
    return host == "facebook.com" ||
        host.endsWith(".facebook.com") ||
        host == "fb.com" ||
        host.endsWith(".fb.com") ||
        host == "fb.watch" ||
        host == "fb.me" ||
        host == "fb.gg"
}

internal fun openUrlInFacebookApp(context: Context, rawUrl: String): Boolean {
    val cleanUrl = sanitizeClickableUrl(rawUrl) ?: rawUrl.trim().takeIf { it.startsWith("http", true) } ?: return false
    val installedPackage = FACEBOOK_ANDROID_PACKAGES.firstOrNull { pkg ->
        runCatching {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)
    } ?: return false

    val parsed = runCatching { Uri.parse(cleanUrl) }.getOrNull()
    val unwrapped = if (parsed?.host?.equals("l.facebook.com", ignoreCase = true) == true) {
        parsed.getQueryParameter("u")?.let(::sanitizeClickableUrl)
    } else {
        null
    }
    if (unwrapped != null && !isFacebookLink(unwrapped)) {
        return false
    }
    val targetUrl = unwrapped ?: cleanUrl
    val candidates = buildList {
        add(targetUrl)
        val encoded = runCatching { URLEncoder.encode(targetUrl, "UTF-8") }.getOrNull()
        if (!encoded.isNullOrBlank()) {
            add("fb://facewebmodal/f?href=$encoded")
        }
    }
    for (candidate in candidates) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate)).apply {
            setPackage(installedPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return true
    }
    return false
}

/**
 * Provides a callback to open an HTTP(S) URL inside the in-app Browser tab
 * without leaving the app. Defaults to null outside the workspace screen.
 */
val LocalInAppBrowserOpener = compositionLocalOf<((String) -> Unit)?>(defaultFactory = { null })

private val HTTP_URL_REGEX = Regex(
    """https?://[^\s<>"'`]+""",
    setOf(RegexOption.IGNORE_CASE),
)

private val IPV4_HOST_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d+)?(/.*)?$""")

private val DOMAIN_LIKE_REGEX = Regex(
    """^[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]*[a-zA-Z0-9])?)+(?::\d+)?(?:/.*)?$""",
)

private val LOCALHOST_REGEX = Regex("""^localhost(?::\d+)?(?:/.*)?$""", setOf(RegexOption.IGNORE_CASE))

internal fun findUrlRanges(text: String): List<IntRange> {
    if (!text.contains("://")) return emptyList()
    return HTTP_URL_REGEX.findAll(text).mapNotNull { match ->
        val trimmed = trimTrailingUrlPunctuation(match.value)
        if (sanitizeClickableUrl(trimmed) == null) null
        else match.range.first until (match.range.first + trimmed.length)
    }.toList()
}

internal fun sanitizeClickableUrl(raw: String): String? {
    val cleaned = trimTrailingUrlPunctuation(raw.trim())
    if (cleaned.isEmpty()) return null
    val lower = cleaned.lowercase(Locale.US)
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null
    val afterScheme = cleaned.substringAfter("://")
    if (afterScheme.isBlank() || afterScheme.startsWith("/")) return null
    return cleaned
}

private fun trimTrailingUrlPunctuation(raw: String): String {
    var end = raw.length
    while (end > 0) {
        val ch = raw[end - 1]
        when (ch) {
            '.', ',', ';', ':', '!', '?', ']', '>', '\'', '"' -> end--
            ')' -> {
                val slice = raw.substring(0, end)
                val opens = slice.count { it == '(' }
                val closes = slice.count { it == ')' }
                if (closes > opens) end-- else break
            }
            else -> break
        }
    }
    return raw.substring(0, end)
}

internal fun normalizeBrowserInput(
    input: String,
    defaultHome: String = DEFAULT_BROWSER_HOME_URL,
): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return defaultHome
    val lower = trimmed.lowercase(Locale.US)
    if (lower.startsWith("http://") || lower.startsWith("https://")) {
        return trimmed
    }
    if (!trimmed.any(Char::isWhitespace)) {
        if (LOCALHOST_REGEX.matches(trimmed) || IPV4_HOST_REGEX.matches(trimmed)) {
            return "http://$trimmed"
        }
        if (DOMAIN_LIKE_REGEX.matches(trimmed)) {
            return "https://$trimmed"
        }
    }
    val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
    return "https://www.google.com/search?q=$encoded"
}

internal fun formatChromeLikeUserAgent(rawUserAgent: String): String =
    rawUserAgent
        .replace("; wv)", ")")
        .replace("; wv ", " ")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

private fun isInAppAllowedScheme(scheme: String?): Boolean =
    scheme?.lowercase(Locale.US) in setOf("http", "https", "about", "data", "blob")

private fun isLocalPreviewUrl(url: String): Boolean {
    val host = runCatching { Uri.parse(url).host.orEmpty().lowercase(Locale.US) }.getOrDefault("")
    return host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0"
}

private fun browserTabLabel(title: String, url: String): String {
    if (title.isNotBlank()) return title
    val uri = runCatching { Uri.parse(url) }.getOrNull()
    val host = uri?.host.orEmpty()
    if (isLocalPreviewUrl(url)) {
        val port = uri?.port ?: -1
        return if (port > 0) "localhost:$port" else "Local Preview"
    }
    return host.removePrefix("www.").ifBlank { "New tab" }
}

private fun looksLikeDirectApkUrl(url: String): Boolean {
    val path = runCatching { Uri.parse(url).path.orEmpty() }.getOrDefault(url.substringBefore('?').substringBefore('#'))
    return path.lowercase(Locale.US).endsWith(".apk")
}

private fun extractContentDispositionFileName(contentDisposition: String?): String? {
    if (contentDisposition.isNullOrBlank()) return null
    Regex("""filename\*\s*=\s*(?:UTF-8''|utf-8'')([^;\r\n]+)""")
        .find(contentDisposition)
        ?.groupValues?.getOrNull(1)
        ?.trim(' ', '"', '\'')
        ?.let { raw ->
            runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull()
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.takeIf { it.isNotBlank() }
        }
        ?.let { return it }
    Regex("""filename\s*=\s*(?:"([^"]+)"|'([^']+)'|([^;\r\n]+))""", RegexOption.IGNORE_CASE)
        .find(contentDisposition)
        ?.let { m ->
            val raw = (m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }).trim()
            raw.substringAfterLast('/').substringAfterLast('\\').takeIf { it.isNotBlank() }
        }
        ?.let { return it }
    return null
}

private fun resolveDownloadFileName(
    url: String,
    contentDisposition: String?,
    mimeType: String?,
): String {
    val fromHeader = extractContentDispositionFileName(contentDisposition)
    val fromPath = runCatching {
        Uri.parse(url).lastPathSegment?.trim()?.takeIf { seg ->
            seg.contains('.') && !seg.startsWith('.') && seg.substringAfterLast('.').length in 1..10
        }
    }.getOrNull()
    val rawName = fromHeader
        ?: fromPath
        ?: URLUtil.guessFileName(url, contentDisposition, mimeType)
    val cleaned = rawName
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .trim('.')
        .ifBlank { if (looksLikeDirectApkUrl(url)) "update.apk" else "download.bin" }
    return if (looksLikeDirectApkUrl(url) && !cleaned.lowercase(Locale.US).endsWith(".apk")) {
        "$cleaned.apk"
    } else {
        cleaned
    }
}

private fun looksLikeZipArchive(file: File): Boolean {
    if (!file.isFile || file.length() < 4L) return false
    return runCatching {
        val magic = ByteArray(4)
        FileInputStream(file).use { it.read(magic) == 4 } &&
            magic[0] == 0x50.toByte() &&
            magic[1] == 0x4B.toByte() &&
            magic[2] == 0x03.toByte() &&
            magic[3] == 0x04.toByte()
    }.getOrDefault(false)
}

private fun formatByteCount(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

@Stable
internal data class BrowserDownloadState(
    val fileName: String,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val isDownloading: Boolean = true,
    val isExtracting: Boolean = false,
    val completedApkFile: File? = null,
    val savedFile: File? = null,
    val savedUriString: String? = null,
    val locationLabel: String = "App Downloads",
    val error: String? = null,
)

@Stable
internal data class PendingBrowserDownload(
    val url: String,
    val fileName: String,
    val userAgent: String,
    val contentDisposition: String?,
    val mimeType: String?,
)

@Stable
internal data class BrowserDownloadHistoryEntry(
    val id: String,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val sizeBytes: Long,
    val savedUriString: String? = null,
    val savedFilePath: String? = null,
    val locationLabel: String = "App Downloads",
    val timestampMillis: Long = System.currentTimeMillis(),
)

private object BrowserDownloadHistoryStore {
    val entries = mutableStateListOf<BrowserDownloadHistoryEntry>()
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(DOWNLOAD_HISTORY_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DOWNLOAD_HISTORY, null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                entries.add(
                    BrowserDownloadHistoryEntry(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        fileName = obj.optString("fileName").ifBlank { "download" },
                        url = obj.optString("url"),
                        mimeType = obj.optString("mimeType").ifBlank { "*/*" },
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        savedUriString = obj.optString("savedUri").takeIf(String::isNotBlank),
                        savedFilePath = obj.optString("savedPath").takeIf(String::isNotBlank),
                        locationLabel = obj.optString("locationLabel").ifBlank { "App Downloads" },
                        timestampMillis = obj.optLong("ts", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }

    fun add(context: Context, entry: BrowserDownloadHistoryEntry) {
        ensureLoaded(context)
        entries.add(0, entry)
        while (entries.size > 200) entries.removeAt(entries.lastIndex)
        persist(context)
    }

    fun remove(context: Context, id: String) {
        ensureLoaded(context)
        entries.removeAll { it.id == id }
        persist(context)
    }

    fun clear(context: Context) {
        ensureLoaded(context)
        entries.clear()
        persist(context)
    }

    private fun persist(context: Context) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("fileName", e.fileName)
                    .put("url", e.url)
                    .put("mimeType", e.mimeType)
                    .put("sizeBytes", e.sizeBytes)
                    .put("savedUri", e.savedUriString.orEmpty())
                    .put("savedPath", e.savedFilePath.orEmpty())
                    .put("locationLabel", e.locationLabel)
                    .put("ts", e.timestampMillis),
            )
        }
        context.applicationContext.getSharedPreferences(DOWNLOAD_HISTORY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DOWNLOAD_HISTORY, arr.toString())
            .apply()
    }
}

@Stable
internal class PersistentBrowserTab(
    val id: String,
    initialUrl: String,
    initialTitle: String = "",
) {
    var url by mutableStateOf(initialUrl)
        internal set
    var title by mutableStateOf(initialTitle)
        internal set
    var canGoBack by mutableStateOf(false)
        internal set
    var canGoForward by mutableStateOf(false)
        internal set
    var progress by mutableIntStateOf(0)
        internal set
    var isLoading by mutableStateOf(false)
        internal set

    var webView: WebView? = null
    private var loadedOnce = false

    @SuppressLint("SetJavaScriptEnabled")
    fun ensureWebView(
        context: Context,
        externalBlockedMessage: String,
        backgroundColor: Int,
        onStateChanged: () -> Unit,
        onDownloadRequest: (url: String, userAgent: String, contentDisposition: String?, mimeType: String?) -> Unit,
    ): WebView {
        webView?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            existing.setBackgroundColor(backgroundColor)
            runCatching {
                existing.onResume()
                existing.resumeTimers()
            }
            if (existing.url.isNullOrBlank() || existing.url == "about:blank") {
                val target = url.ifBlank { DEFAULT_BROWSER_HOME_URL }
                url = target
                existing.loadUrl(target)
            }
            return existing
        }
        val created = WebView(context).apply {
            setBackgroundColor(backgroundColor)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                loadsImagesAutomatically = true
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportMultipleWindows(true)
                javaScriptCanOpenWindowsAutomatically = true
                userAgentString = formatChromeLikeUserAgent(userAgentString.orEmpty())
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            setDownloadListener { dlUrl, userAgent, contentDisposition, mimeType, _ ->
                if (!dlUrl.isNullOrBlank()) {
                    onDownloadRequest(dlUrl, userAgent.orEmpty(), contentDisposition, mimeType)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    this@PersistentBrowserTab.progress = newProgress
                    this@PersistentBrowserTab.isLoading = newProgress in 1..99
                }

                override fun onReceivedTitle(view: WebView?, receivedTitle: String?) {
                    if (!receivedTitle.isNullOrBlank()) {
                        this@PersistentBrowserTab.title = receivedTitle
                        onStateChanged()
                    }
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    val mainView = view ?: return false
                    val hitUrl = mainView.hitTestResult.extra?.let(::sanitizeClickableUrl)
                    if (hitUrl != null) {
                        mainView.loadUrl(hitUrl)
                        return false
                    }
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    val temp = WebView(mainView.context)
                    temp.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            popupView: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val targetUrl = request?.url?.toString()
                            if (targetUrl != null) {
                                if (looksLikeDirectApkUrl(targetUrl)) {
                                    onDownloadRequest(targetUrl, mainView.settings.userAgentString.orEmpty(), null, "application/vnd.android.package-archive")
                                } else {
                                    handleNavigation(mainView, targetUrl, request.url?.scheme, externalBlockedMessage, onDownloadRequest)
                                }
                            }
                            popupView?.destroy()
                            return true
                        }

                        override fun onPageStarted(popupView: WebView?, pageUrl: String?, favicon: Bitmap?) {
                            if (pageUrl != null && pageUrl != "about:blank") {
                                mainView.loadUrl(pageUrl)
                                popupView?.stopLoading()
                                popupView?.destroy()
                            }
                        }
                    }
                    transport.webView = temp
                    resultMsg.sendToTarget()
                    return true
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return true
                    val hostView = view ?: return true
                    return handleNavigation(hostView, uri.toString(), uri.scheme, externalBlockedMessage, onDownloadRequest)
                }

                override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                    this@PersistentBrowserTab.isLoading = true
                    if (!pageUrl.isNullOrBlank()) this@PersistentBrowserTab.url = pageUrl
                    this@PersistentBrowserTab.canGoBack = view?.canGoBack() == true
                    this@PersistentBrowserTab.canGoForward = view?.canGoForward() == true
                    onStateChanged()
                }

                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                    this@PersistentBrowserTab.isLoading = false
                    this@PersistentBrowserTab.progress = 100
                    if (!pageUrl.isNullOrBlank()) this@PersistentBrowserTab.url = pageUrl
                    this@PersistentBrowserTab.canGoBack = view?.canGoBack() == true
                    this@PersistentBrowserTab.canGoForward = view?.canGoForward() == true
                    onStateChanged()
                }

                override fun doUpdateVisitedHistory(view: WebView?, pageUrl: String?, isReload: Boolean) {
                    if (!pageUrl.isNullOrBlank()) this@PersistentBrowserTab.url = pageUrl
                    this@PersistentBrowserTab.canGoBack = view?.canGoBack() == true
                    this@PersistentBrowserTab.canGoForward = view?.canGoForward() == true
                    onStateChanged()
                }
            }
        }
        webView = created
        if (!loadedOnce) {
            loadedOnce = true
            created.loadUrl(url)
        }
        return created
    }

    fun load(targetUrl: String) {
        url = targetUrl
        loadedOnce = true
        webView?.loadUrl(targetUrl)
    }

    fun destroy() {
        webView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
            view.stopLoading()
            view.webChromeClient = null
            view.destroy()
        }
        webView = null
    }

    private fun handleNavigation(
        targetView: WebView,
        targetUrl: String,
        scheme: String?,
        externalBlockedMessage: String,
        onDownloadRequest: (url: String, userAgent: String, contentDisposition: String?, mimeType: String?) -> Unit,
    ): Boolean {
        if (isInAppAllowedScheme(scheme)) {
            if (isFacebookLink(targetUrl) && !isFacebookLink(url) && openUrlInFacebookApp(targetView.context, targetUrl)) {
                return true
            }
            if (looksLikeDirectApkUrl(targetUrl)) {
                onDownloadRequest(
                    targetUrl,
                    targetView.settings.userAgentString.orEmpty(),
                    null,
                    "application/vnd.android.package-archive",
                )
                return true
            }
            return false
        }
        if (scheme.equals("intent", ignoreCase = true)) {
            val fallback = runCatching {
                Intent.parseUri(targetUrl, Intent.URI_INTENT_SCHEME).getStringExtra("browser_fallback_url")
            }.getOrNull()?.let(::sanitizeClickableUrl)
            if (fallback != null) {
                targetView.loadUrl(fallback)
                return true
            }
        }
        if (externalBlockedMessage.isNotBlank()) {
            Toast.makeText(targetView.context, externalBlockedMessage, Toast.LENGTH_SHORT).show()
        }
        return true
    }
}

/**
 * Process-scoped persistent browser controller. Tabs and their WebViews remain
 * alive across workspace tab switches, project switches, and app backgrounding.
 * A tab is ONLY closed when the user explicitly taps its close (×) button.
 */
@Stable
internal class InAppBrowserController(
    private val appContext: Context,
    private val prefsName: String = BROWSER_PREFS_NAME,
) {
    val tabs = mutableStateListOf<PersistentBrowserTab>()
    var activeTabId by mutableStateOf("")
        private set
    var downloadState by mutableStateOf<BrowserDownloadState?>(null)
        private set
    var pendingDownload by mutableStateOf<PendingBrowserDownload?>(null)
        private set
    private val mainHandler = Handler(Looper.getMainLooper())

    val downloadHistory: List<BrowserDownloadHistoryEntry>
        get() = BrowserDownloadHistoryStore.entries

    val activeTab: PersistentBrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    val currentUrl: String
        get() = activeTab?.url ?: DEFAULT_BROWSER_HOME_URL

    val canGoBack: Boolean
        get() = activeTab?.canGoBack == true

    val canGoForward: Boolean
        get() = activeTab?.canGoForward == true

    val isLoading: Boolean
        get() = activeTab?.isLoading == true

    val progress: Int
        get() = activeTab?.progress ?: 0

    private val prefs = appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val externalBlockedMessage = appContext.getString(R.string.ws_browser_external_blocked)

    init {
        BrowserDownloadHistoryStore.ensureLoaded(appContext)
        restoreTabs()
        if (tabs.isEmpty()) {
            val first = PersistentBrowserTab(UUID.randomUUID().toString(), DEFAULT_BROWSER_HOME_URL)
            tabs.add(first)
            activeTabId = first.id
        } else if (tabs.none { it.id == activeTabId }) {
            activeTabId = tabs.first().id
        }
    }

    fun ensureActiveWebView(context: Context, backgroundColor: Int): WebView? {
        val tab = activeTab ?: return null
        return tab.ensureWebView(
            context = context,
            externalBlockedMessage = externalBlockedMessage,
            backgroundColor = backgroundColor,
            onStateChanged = ::persistTabs,
            onDownloadRequest = { url, ua, cd, mime -> requestDownload(url, ua, cd, mime) },
        )
    }

    fun requestDownload(
        url: String,
        userAgent: String = activeTab?.webView?.settings?.userAgentString.orEmpty(),
        contentDisposition: String? = null,
        mimeType: String? = null,
    ) {
        val sanitized = sanitizeClickableUrl(url) ?: return
        val fileName = resolveDownloadFileName(sanitized, contentDisposition, mimeType)
        pendingDownload = PendingBrowserDownload(
            url = sanitized,
            fileName = fileName,
            userAgent = userAgent,
            contentDisposition = contentDisposition,
            mimeType = mimeType,
        )
    }

    fun dismissPendingDownload() {
        pendingDownload = null
    }

    fun openDownloadHistoryEntry(entry: BrowserDownloadHistoryEntry) {
        val uri = when {
            !entry.savedUriString.isNullOrBlank() -> runCatching { Uri.parse(entry.savedUriString) }.getOrNull()
            !entry.savedFilePath.isNullOrBlank() -> {
                val file = File(entry.savedFilePath)
                if (!file.isFile) {
                    Toast.makeText(appContext, "File no longer exists", Toast.LENGTH_SHORT).show()
                    return
                }
                if (file.name.lowercase(Locale.US).endsWith(".apk")) {
                    installApk(file)
                    return
                }
                runCatching {
                    FileProvider.getUriForFile(appContext, "${appContext.packageName}.files", file)
                }.getOrNull()
            }
            else -> null
        }
        if (uri == null) {
            Toast.makeText(appContext, "Could not open file", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, entry.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            appContext.startActivity(Intent.createChooser(intent, "Open ${entry.fileName}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(appContext, "No app found to open this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun removeDownloadHistoryEntry(id: String) {
        BrowserDownloadHistoryStore.remove(appContext, id)
    }

    fun clearDownloadHistory() {
        BrowserDownloadHistoryStore.clear(appContext)
    }

    fun dismissDownload() {
        downloadState = null
    }

    fun installApk(apkFile: File) {
        if (!apkFile.isFile) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appContext.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                appContext,
                appContext.getString(R.string.ws_browser_allow_install, apkFile.name),
                Toast.LENGTH_LONG,
            ).show()
            runCatching {
                appContext.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${appContext.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }
        Toast.makeText(
            appContext,
            appContext.getString(R.string.ws_browser_install_started, apkFile.name),
            Toast.LENGTH_SHORT,
        ).show()
        runCatching {
            AndroidAppInstaller.install(appContext, apkFile, launchAfterInstall = false)
        }.onFailure { err ->
            Toast.makeText(
                appContext,
                appContext.getString(R.string.ws_browser_download_failed, err.localizedMessage ?: "install error"),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun startDownload(
        url: String,
        userAgent: String = "",
        contentDisposition: String? = null,
        mimeType: String? = null,
        targetUri: Uri? = null,
        locationLabel: String = "App Downloads",
    ) {
        val sanitized = sanitizeClickableUrl(url) ?: return
        val fileName = resolveDownloadFileName(sanitized, contentDisposition, mimeType)
        downloadState = BrowserDownloadState(fileName = fileName, isDownloading = true, locationLabel = locationLabel)
        Toast.makeText(
            appContext,
            appContext.getString(R.string.ws_browser_downloading, fileName),
            Toast.LENGTH_SHORT,
        ).show()

        Thread {
            val updatesDir = File(appContext.filesDir, "updates").apply { mkdirs() }
            val destFile = File(updatesDir, fileName)
            var displayFileName = fileName
            var responseContentDisposition: String? = null
            var detectedMime = mimeType.orEmpty().ifBlank { "*/*" }
            try {
                var currentUrl = sanitized
                val initialHost = runCatching { URL(sanitized).host }.getOrNull()
                var conn: HttpURLConnection? = null
                for (hop in 0 until 8) {
                    val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 15_000
                        readTimeout = 60_000
                        if (userAgent.isNotBlank()) setRequestProperty("User-Agent", userAgent)
                        val hostNow = runCatching { URL(currentUrl).host }.getOrNull()
                        if (hostNow == initialHost) {
                            CookieManager.getInstance().getCookie(currentUrl)?.takeIf { it.isNotBlank() }?.let {
                                setRequestProperty("Cookie", it)
                            }
                        }
                    }
                    val code = c.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        val next = c.getHeaderField("Location")
                        c.disconnect()
                        if (next.isNullOrBlank()) throw IllegalStateException("Empty redirect")
                        currentUrl = URL(URL(currentUrl), next).toString()
                        continue
                    }
                    conn = c
                    break
                }
                val finalConn = conn ?: throw IllegalStateException("Too many redirects")
                var bytesWritten = 0L
                try {
                    val status = finalConn.responseCode
                    if (status !in 200..299) {
                        throw IllegalStateException("HTTP $status")
                    }
                    finalConn.contentType?.substringBefore(';')?.trim()?.takeIf(String::isNotBlank)?.let {
                        detectedMime = it
                    }
                    responseContentDisposition = finalConn.getHeaderField("Content-Disposition")
                    if (displayFileName.lowercase(Locale.US).endsWith(".bin")) {
                        extractContentDispositionFileName(responseContentDisposition)?.let { hdr ->
                            val cleanHdr = hdr.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('.')
                            if (cleanHdr.isNotBlank()) displayFileName = cleanHdr
                        }
                    }
                    val total = finalConn.contentLengthLong
                    var lastReportAt = 0L
                    val outputStream = if (targetUri != null) {
                        appContext.contentResolver.openOutputStream(targetUri)
                            ?: throw IllegalStateException("Could not open selected save location")
                    } else {
                        FileOutputStream(destFile)
                    }
                    finalConn.inputStream.buffered().use { input ->
                        outputStream.use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                bytesWritten += read
                                val now = System.currentTimeMillis()
                                if (now - lastReportAt >= 200L) {
                                    lastReportAt = now
                                    val snapshot = bytesWritten
                                    val nameNow = displayFileName
                                    mainHandler.post {
                                        downloadState = BrowserDownloadState(
                                            fileName = nameNow,
                                            bytesDownloaded = snapshot,
                                            totalBytes = total,
                                            isDownloading = true,
                                            locationLabel = locationLabel,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    finalConn.disconnect()
                }

                // If the user picked a custom SAF folder/location, record history and finish cleanly!
                if (targetUri != null) {
                    val savedName = displayFileName
                    val savedSize = bytesWritten
                    val savedMime = detectedMime
                    val savedUriStr = targetUri.toString()
                    mainHandler.post {
                        BrowserDownloadHistoryStore.add(
                            appContext,
                            BrowserDownloadHistoryEntry(
                                id = UUID.randomUUID().toString(),
                                fileName = savedName,
                                url = sanitized,
                                mimeType = savedMime,
                                sizeBytes = savedSize,
                                savedUriString = savedUriStr,
                                savedFilePath = null,
                                locationLabel = locationLabel,
                            ),
                        )
                        downloadState = BrowserDownloadState(
                            fileName = savedName,
                            bytesDownloaded = savedSize,
                            totalBytes = savedSize,
                            isDownloading = false,
                            savedUriString = savedUriStr,
                            locationLabel = locationLabel,
                        )
                        Toast.makeText(
                            appContext,
                            appContext.getString(R.string.ws_browser_download_complete, savedName),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    return@Thread
                }

                // Local app storage path: detect APK directly OR inspect ZIP archives
                var apkToInstall: File? = null
                var finalSavedFile = destFile
                val lowerDisplay = displayFileName.lowercase(Locale.US)
                if (lowerDisplay != fileName.lowercase(Locale.US)) {
                    val renamed = File(updatesDir, displayFileName)
                    if (renamed != destFile && destFile.renameTo(renamed)) {
                        finalSavedFile = renamed
                    }
                }
                if (lowerDisplay.endsWith(".apk") ||
                    detectedMime.equals("application/vnd.android.package-archive", ignoreCase = true)
                ) {
                    apkToInstall = finalSavedFile
                } else if (lowerDisplay.endsWith(".zip") ||
                    detectedMime.equals("application/zip", ignoreCase = true) ||
                    looksLikeZipArchive(finalSavedFile)
                ) {
                    mainHandler.post {
                        downloadState = BrowserDownloadState(
                            fileName = displayFileName,
                            bytesDownloaded = finalSavedFile.length(),
                            totalBytes = finalSavedFile.length(),
                            isDownloading = false,
                            isExtracting = true,
                            locationLabel = locationLabel,
                        )
                    }
                    runCatching {
                        ZipFile(finalSavedFile).use { zf ->
                            if (zf.getEntry("AndroidManifest.xml") != null) {
                                val base = displayFileName.substringBeforeLast('.').ifBlank { "update" }
                                val apkFile = File(updatesDir, "$base.apk")
                                if (finalSavedFile.renameTo(apkFile)) {
                                    finalSavedFile = apkFile
                                    apkToInstall = apkFile
                                } else {
                                    finalSavedFile.copyTo(apkFile, overwrite = true)
                                    apkToInstall = apkFile
                                }
                            } else {
                                val entry = zf.entries().asSequence().firstOrNull {
                                    !it.isDirectory && it.name.lowercase(Locale.US).endsWith(".apk")
                                }
                                if (entry != null) {
                                    val extractedName = entry.name.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
                                    val extractedFile = File(updatesDir, extractedName.ifBlank { "update.apk" })
                                    zf.getInputStream(entry).use { zin ->
                                        FileOutputStream(extractedFile).use { out -> zin.copyTo(out) }
                                    }
                                    apkToInstall = extractedFile
                                }
                            }
                        }
                    }
                }

                val readyApk = apkToInstall
                val savedTarget = readyApk ?: finalSavedFile
                val finalSize = savedTarget.length()
                val shownName = savedTarget.name
                val savedMime = if (readyApk != null) "application/vnd.android.package-archive" else detectedMime
                mainHandler.post {
                    BrowserDownloadHistoryStore.add(
                        appContext,
                        BrowserDownloadHistoryEntry(
                            id = UUID.randomUUID().toString(),
                            fileName = shownName,
                            url = sanitized,
                            mimeType = savedMime,
                            sizeBytes = finalSize,
                            savedUriString = null,
                            savedFilePath = savedTarget.absolutePath,
                            locationLabel = locationLabel,
                        ),
                    )
                    downloadState = BrowserDownloadState(
                        fileName = shownName,
                        bytesDownloaded = finalSize,
                        totalBytes = finalSize,
                        isDownloading = false,
                        isExtracting = false,
                        completedApkFile = readyApk,
                        savedFile = finalSavedFile,
                        locationLabel = locationLabel,
                    )
                    if (readyApk != null) {
                        installApk(readyApk)
                    } else {
                        Toast.makeText(
                            appContext,
                            appContext.getString(R.string.ws_browser_download_complete, shownName),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            } catch (err: Exception) {
                if (targetUri == null) runCatching { destFile.delete() }
                mainHandler.post {
                    val reason = err.localizedMessage ?: err.javaClass.simpleName
                    downloadState = BrowserDownloadState(
                        fileName = fileName,
                        isDownloading = false,
                        error = reason,
                    )
                    Toast.makeText(
                        appContext,
                        appContext.getString(R.string.ws_browser_download_failed, reason),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }.start()
    }

    fun openUrl(url: String) {
        val target = normalizeBrowserInput(url)
        if (looksLikeDirectApkUrl(target)) {
            requestDownload(target, activeTab?.webView?.settings?.userAgentString.orEmpty(), null, "application/vnd.android.package-archive")
            return
        }
        val tab = activeTab ?: run {
            openNewTab(target)
            return
        }
        tab.load(target)
        persistTabs()
    }

    fun openLinkInPersistentTab(url: String) {
        val target = normalizeBrowserInput(url)
        if (looksLikeDirectApkUrl(target)) {
            requestDownload(target, activeTab?.webView?.settings?.userAgentString.orEmpty(), null, "application/vnd.android.package-archive")
            return
        }
        val existing = tabs.firstOrNull { it.url == target }
        if (existing != null) {
            activeTabId = existing.id
            persistTabs()
            return
        }
        // Reuse the initial idle Google home tab if untouched; otherwise add a new persistent tab.
        val soleHomeTab = tabs.singleOrNull()?.takeIf {
            it.url == DEFAULT_BROWSER_HOME_URL && !it.canGoBack
        }
        if (soleHomeTab != null) {
            soleHomeTab.load(target)
            activeTabId = soleHomeTab.id
            persistTabs()
            return
        }
        openNewTab(target)
    }

    fun openNewTab(url: String = DEFAULT_BROWSER_HOME_URL) {
        val target = normalizeBrowserInput(url)
        val tab = PersistentBrowserTab(UUID.randomUUID().toString(), target)
        tabs.add(tab)
        activeTabId = tab.id
        persistTabs()
    }

    fun selectTab(tabId: String) {
        if (tabs.any { it.id == tabId }) {
            activeTabId = tabId
            persistTabs()
        }
    }

    fun closeTab(tabId: String) {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index < 0) return
        val removed = tabs.removeAt(index)
        removed.destroy()
        if (tabs.isEmpty()) {
            val replacement = PersistentBrowserTab(UUID.randomUUID().toString(), DEFAULT_BROWSER_HOME_URL)
            tabs.add(replacement)
            activeTabId = replacement.id
        } else if (activeTabId == tabId) {
            activeTabId = tabs[(index - 1).coerceAtLeast(0)].id
        }
        persistTabs()
    }

    fun goBack(): Boolean {
        val view = activeTab?.webView ?: return false
        if (!view.canGoBack()) return false
        view.goBack()
        return true
    }

    fun goForward() {
        activeTab?.webView?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reload() {
        val tab = activeTab ?: return
        tab.webView?.reload()
    }

    fun reloadOrStop() {
        val tab = activeTab ?: return
        val view = tab.webView ?: return
        if (tab.isLoading) view.stopLoading() else view.reload()
    }

    fun goHome() {
        openUrl(DEFAULT_BROWSER_HOME_URL)
    }

    private fun restoreTabs() {
        val raw = prefs.getString(KEY_TABS, null) ?: return
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                val url = obj.optString("url").ifBlank { DEFAULT_BROWSER_HOME_URL }
                val title = obj.optString("title")
                tabs.add(PersistentBrowserTab(id, url, title))
            }
            activeTabId = prefs.getString(KEY_ACTIVE_TAB_ID, "").orEmpty()
        }
    }

    private fun persistTabs() {
        val array = JSONArray()
        tabs.forEach { tab ->
            array.put(
                JSONObject()
                    .put("id", tab.id)
                    .put("url", tab.url)
                    .put("title", tab.title),
            )
        }
        prefs.edit()
            .putString(KEY_TABS, array.toString())
            .putString(KEY_ACTIVE_TAB_ID, activeTabId)
            .apply()
    }
}

internal const val STANDALONE_BROWSER_PREFS_NAME = "standalone_browser_tabs"

private object InAppBrowserStore {
    private val instances = mutableMapOf<String, InAppBrowserController>()

    fun get(context: Context, prefsName: String = BROWSER_PREFS_NAME): InAppBrowserController {
        return synchronized(this) {
            instances.getOrPut(prefsName) {
                InAppBrowserController(context.applicationContext, prefsName)
            }
        }
    }
}

@Composable
internal fun rememberInAppBrowserController(
    initialUrl: String = DEFAULT_BROWSER_HOME_URL,
    prefsName: String = BROWSER_PREFS_NAME,
): InAppBrowserController {
    val context = LocalContext.current
    return remember(context.applicationContext, prefsName) {
        InAppBrowserStore.get(context.applicationContext, prefsName)
    }
}

private class PullToRefreshWebContainer(
    context: Context,
    private val onPullChanged: (Float) -> Unit,
    private val onTriggerRefresh: () -> Unit,
) : FrameLayout(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val triggerDistancePx = context.resources.displayMetrics.density * 100f
    private var startX = 0f
    private var startY = 0f
    private var isPulling = false
    private var currentFraction = 0f

    private fun isWebViewAtTop(): Boolean {
        val wv = (0 until childCount).asSequence().map { getChildAt(it) }.filterIsInstance<WebView>().firstOrNull()
            ?: return false
        return wv.scrollY == 0 && !wv.canScrollVertically(-1)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = ev.rawX
                startY = ev.rawY
                isPulling = false
                currentFraction = 0f
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - startX
                val dy = ev.rawY - startY
                if (!isPulling && dy > touchSlop * 2f && dy > abs(dx) * 1.5f && isWebViewAtTop()) {
                    isPulling = true
                }
                if (isPulling) {
                    if (dy <= 0f) {
                        currentFraction = 0f
                        onPullChanged(0f)
                    } else {
                        currentFraction = (dy / triggerDistancePx).coerceIn(0f, 1.25f)
                        onPullChanged(currentFraction)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isPulling) {
                    val shouldRefresh = ev.actionMasked == MotionEvent.ACTION_UP && currentFraction >= 1f
                    isPulling = false
                    currentFraction = 0f
                    onPullChanged(0f)
                    if (shouldRefresh) {
                        onTriggerRefresh()
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }
}

@Composable
internal fun InAppBrowserTab(
    controller: InAppBrowserController,
    localPreviewUrl: String? = null,
    showLocalhostButton: Boolean = true,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val activeTab = controller.activeTab
    var addressFocused by remember { mutableStateOf(false) }
    var addressDraft by remember(activeTab?.id) { mutableStateOf(controller.currentUrl) }
    var showLocalPreviewDialog by remember { mutableStateOf(false) }
    var customPortDraft by remember { mutableStateOf("3000") }
    var showDownloadsDialog by remember { mutableStateOf(false) }
    var manualDownloadUrl by remember { mutableStateOf("") }
    var pullFraction by remember { mutableFloatStateOf(0f) }
    var pendingForSaf by remember { mutableStateOf<PendingBrowserDownload?>(null) }

    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { destUri ->
        val req = pendingForSaf
        pendingForSaf = null
        if (destUri != null && req != null) {
            controller.startDownload(
                url = req.url,
                userAgent = req.userAgent,
                contentDisposition = req.contentDisposition,
                mimeType = req.mimeType,
                targetUri = destUri,
                locationLabel = "Selected folder",
            )
        }
    }

    controller.pendingDownload?.let { req ->
        AlertDialog(
            onDismissRequest = { controller.dismissPendingDownload() },
            title = { Text("Save download") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = req.fileName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = req.url,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Button(
                        onClick = {
                            pendingForSaf = req
                            controller.dismissPendingDownload()
                            saveAsLauncher.launch(req.fileName)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Folder / Location…")
                    }
                    OutlinedButton(
                        onClick = {
                            controller.dismissPendingDownload()
                            controller.startDownload(
                                url = req.url,
                                userAgent = req.userAgent,
                                contentDisposition = req.contentDisposition,
                                mimeType = req.mimeType,
                                targetUri = null,
                                locationLabel = "App Downloads",
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to App Downloads")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { controller.dismissPendingDownload() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDownloadsDialog) {
        val history = controller.downloadHistory
        val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showDownloadsDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.History, null, modifier = Modifier.size(20.dp))
                    Text("Downloads & History", modifier = Modifier.weight(1f))
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { controller.clearDownloadHistory() }) {
                            Text("Clear", fontSize = 12.sp)
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = manualDownloadUrl,
                            onValueChange = { manualDownloadUrl = it },
                            placeholder = { Text("Paste file URL to download…", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = sanitizeClickableUrl(manualDownloadUrl) != null,
                            onClick = {
                                val u = manualDownloadUrl.trim()
                                manualDownloadUrl = ""
                                showDownloadsDialog = false
                                controller.requestDownload(u)
                            },
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Download URL")
                        }
                    }
                    HorizontalDivider()
                    if (history.isEmpty()) {
                        Text(
                            text = "No downloads yet. Files you download will appear here with their saved location.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        history.forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { controller.openDownloadHistoryEntry(entry) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = entry.fileName,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${formatByteCount(entry.sizeBytes)} • ${entry.locationLabel} • ${timeFmt.format(Date(entry.timestampMillis))}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { controller.removeDownloadHistoryEntry(entry.id) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove from history",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDownloadsDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showLocalPreviewDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLocalPreviewDialog = false },
            title = { Text("Localhost Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Tap a port to preview your local dev server inside Browser:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("3000", "5173", "8080", "8000", "4173", "4200").forEach { port ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PocketGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, PocketGreen.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    controller.openLinkInPersistentTab("http://localhost:$port")
                                    showLocalPreviewDialog = false
                                },
                            ) {
                                Text(
                                    text = ":$port",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PocketGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = customPortDraft,
                            onValueChange = { customPortDraft = it.filter(Char::isDigit).take(5) },
                            label = { Text("Custom port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        androidx.compose.material3.TextButton(
                            enabled = customPortDraft.isNotBlank(),
                            onClick = {
                                controller.openLinkInPersistentTab("http://localhost:$customPortDraft")
                                showLocalPreviewDialog = false
                            },
                        ) {
                            Text("Open")
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showLocalPreviewDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    LaunchedEffect(controller.currentUrl, activeTab?.id, addressFocused) {
        if (!addressFocused) {
            addressDraft = controller.currentUrl
        }
    }

    val submitAddress = {
        focusManager.clearFocus()
        controller.openUrl(addressDraft)
    }

    val isSecure = controller.currentUrl.startsWith("https://", ignoreCase = true)

    Column(Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
        ) {
            Column(Modifier.fillMaxWidth()) {
                // Persistent browser tab strip — tabs stay open until the user taps ×
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val pinnedTab = controller.tabs.firstOrNull()
                    val extraTabs = if (controller.tabs.size > 1) controller.tabs.drop(1) else emptyList()
                    // Pinned first tab (Google home) stays static on the left
                    pinnedTab?.let { tab ->
                        val isSelected = tab.id == activeTab?.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = if (isSelected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                            } else null,
                            modifier = Modifier.clickable { controller.selectTab(tab.id) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(min = 78.dp, max = 140.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (tab.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.5.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = if (!showLocalhostButton && tab.url.contains("google.com", true)) "Google" else browserTabLabel(tab.title, tab.url),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    // Extra tabs scroll horizontally right next to the pinned Google tab
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        extraTabs.forEach { tab ->
                            val isSelected = tab.id == activeTab?.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                } else null,
                                modifier = Modifier.clickable { controller.selectTab(tab.id) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = 82.dp, max = 165.dp)
                                        .padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (tab.isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.5.dp,
                                        )
                                    } else {
                                        val isLocal = isLocalPreviewUrl(tab.url)
                                        Icon(
                                            imageVector = Icons.Default.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = when {
                                                isLocal -> PocketGreen
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    Text(
                                        text = browserTabLabel(tab.title, tab.url),
                                        modifier = Modifier.weight(1f, fill = false),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    IconButton(
                                        onClick = { controller.closeTab(tab.id) },
                                        modifier = Modifier.size(20.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.ws_browser_close_tab),
                                            modifier = Modifier.size(13.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = { controller.openNewTab() },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.ws_browser_new_tab),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (showLocalhostButton) {
                        // Localhost / Preview button only inside the Project Workspace browser
                        val hasRunningPreview = !localPreviewUrl.isNullOrBlank()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasRunningPreview) PocketGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (hasRunningPreview) PocketGreen.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.clickable {
                                if (hasRunningPreview) {
                                    controller.openLinkInPersistentTab(localPreviewUrl!!)
                                } else {
                                    showLocalPreviewDialog = true
                                }
                            },
                        ) {
                            Text(
                                text = if (hasRunningPreview) browserTabLabel("", localPreviewUrl!!) else "Localhost",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasRunningPreview) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                // Navigation + address bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = { controller.goBack() },
                        enabled = controller.canGoBack,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.ws_browser_back),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { controller.goForward() },
                        enabled = controller.canGoForward,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.ws_browser_forward),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isSecure) Icons.Default.Lock else Icons.Default.Language,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (isSecure) PocketGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (addressDraft.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.ws_browser_address_hint),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            BasicTextField(
                                value = addressDraft,
                                onValueChange = { addressDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go,
                                ),
                                keyboardActions = KeyboardActions(onGo = { submitAddress() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { state ->
                                        addressFocused = state.isFocused
                                    },
                            )
                        }
                        if (addressFocused && addressDraft.isNotEmpty()) {
                            IconButton(
                                onClick = { addressDraft = "" },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showDownloadsDialog = true },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Downloads & history",
                                tint = if (controller.downloadState?.isDownloading == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                            if (controller.downloadHistory.isNotEmpty() || controller.downloadState?.isDownloading == true) {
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
                    IconButton(
                        onClick = { controller.reloadOrStop() },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = if (controller.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            contentDescription = stringResource(
                                if (controller.isLoading) R.string.ws_browser_stop else R.string.ws_browser_refresh,
                            ),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            controller.goHome()
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = stringResource(R.string.ws_browser_home),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (controller.isLoading) {
                    val normalizedProgress = (controller.progress / 100f).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { normalizedProgress },
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                    )
                }
                controller.downloadState?.let { dl ->
                    Surface(
                        color = if (dl.error != null) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = when {
                                        dl.error != null -> stringResource(R.string.ws_browser_download_failed, dl.error)
                                        dl.isExtracting -> stringResource(R.string.ws_browser_download_extracting, dl.fileName)
                                        dl.isDownloading && dl.totalBytes > 0L -> {
                                            val pct = ((dl.bytesDownloaded * 100L) / dl.totalBytes).toInt().coerceIn(0, 100)
                                            "${stringResource(R.string.ws_browser_downloading_pct, dl.fileName, pct)} (${formatByteCount(dl.bytesDownloaded)} / ${formatByteCount(dl.totalBytes)})"
                                        }
                                        dl.isDownloading -> "${stringResource(R.string.ws_browser_downloading, dl.fileName)} (${formatByteCount(dl.bytesDownloaded)})"
                                        else -> stringResource(R.string.ws_browser_download_complete, dl.fileName)
                                    },
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (dl.error != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                dl.completedApkFile?.takeIf { !dl.isDownloading && !dl.isExtracting }?.let { apk ->
                                    androidx.compose.material3.TextButton(
                                        onClick = { controller.installApk(apk) },
                                    ) {
                                        Text(stringResource(R.string.ws_browser_download_install), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                }
                                if (!dl.isDownloading && !dl.isExtracting) {
                                    IconButton(
                                        onClick = { controller.dismissDownload() },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = stringResource(R.string.action_clear),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            if (dl.isDownloading || dl.isExtracting) {
                                if (dl.totalBytes > 0L && dl.isDownloading) {
                                    LinearProgressIndicator(
                                        progress = { (dl.bytesDownloaded.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(3.dp),
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        val bgColorArgb = MaterialTheme.colorScheme.background.toArgb()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
        ) {
            if (activeTab != null) {
                AndroidView(
                    factory = { ctx ->
                        PullToRefreshWebContainer(
                            context = ctx,
                            onPullChanged = { pullFraction = it },
                            onTriggerRefresh = { controller.reload() },
                        ).apply {
                            setBackgroundColor(bgColorArgb)
                            controller.ensureActiveWebView(ctx, bgColorArgb)?.let { view ->
                                (view.parent as? ViewGroup)?.removeView(view)
                                addView(
                                    view,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    ),
                                )
                            }
                        }
                    },
                    update = { container ->
                        container.setBackgroundColor(bgColorArgb)
                        val desired = controller.ensureActiveWebView(container.context, bgColorArgb)
                        if (desired != null && (container.childCount != 1 || container.getChildAt(0) !== desired)) {
                            container.removeAllViews()
                            (desired.parent as? ViewGroup)?.removeView(desired)
                            container.addView(
                                desired,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (pullFraction > 0.05f) {
                val ready = pullFraction >= 1f
                Surface(
                    shape = CircleShape,
                    shadowElevation = 6.dp,
                    color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, (pullFraction * 54f).roundToInt() - 18) }
                        .size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Release to refresh",
                            tint = if (ready) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(pullFraction * 270f),
                        )
                    }
                }
            }
        }
    }
}
