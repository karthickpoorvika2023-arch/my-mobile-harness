package com.jarves.mh.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarves.mh.R
import com.jarves.mh.ui.theme.PocketGreen
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

internal const val DEFAULT_BROWSER_HOME_URL = "https://www.google.com"
private const val BROWSER_PREFS_NAME = "in_app_browser_tabs"
private const val KEY_TABS = "tabs_json"
private const val KEY_ACTIVE_TAB_ID = "active_tab_id"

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

private fun browserTabLabel(title: String, url: String): String {
    if (title.isNotBlank()) return title
    val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
    return host.removePrefix("www.").ifBlank { "New tab" }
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
                                handleNavigation(mainView, targetUrl, request.url?.scheme, externalBlockedMessage)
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
                    return handleNavigation(hostView, uri.toString(), uri.scheme, externalBlockedMessage)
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
    ): Boolean {
        if (isInAppAllowedScheme(scheme)) return false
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
internal class InAppBrowserController(private val appContext: Context) {
    val tabs = mutableStateListOf<PersistentBrowserTab>()
    var activeTabId by mutableStateOf("")
        private set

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

    private val prefs = appContext.getSharedPreferences(BROWSER_PREFS_NAME, Context.MODE_PRIVATE)
    private val externalBlockedMessage = appContext.getString(R.string.ws_browser_external_blocked)

    init {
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
        return tab.ensureWebView(context, externalBlockedMessage, backgroundColor, ::persistTabs)
    }

    fun openUrl(url: String) {
        val target = normalizeBrowserInput(url)
        val tab = activeTab ?: run {
            openNewTab(target)
            return
        }
        tab.load(target)
        persistTabs()
    }

    fun openLinkInPersistentTab(url: String) {
        val target = normalizeBrowserInput(url)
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

private object InAppBrowserStore {
    @Volatile
    private var instance: InAppBrowserController? = null

    fun get(context: Context): InAppBrowserController {
        return instance ?: synchronized(this) {
            instance ?: InAppBrowserController(context.applicationContext).also { instance = it }
        }
    }
}

@Composable
internal fun rememberInAppBrowserController(initialUrl: String = DEFAULT_BROWSER_HOME_URL): InAppBrowserController {
    val context = LocalContext.current
    return remember(context.applicationContext) {
        InAppBrowserStore.get(context.applicationContext)
    }
}

@Composable
internal fun InAppBrowserTab(controller: InAppBrowserController) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val activeTab = controller.activeTab
    var addressFocused by remember { mutableStateOf(false) }
    var addressDraft by remember(activeTab?.id) { mutableStateOf(controller.currentUrl) }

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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    controller.tabs.forEach { tab ->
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
                                    .widthIn(min = 90.dp, max = 180.dp)
                                    .padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        onClick = { controller.reloadOrStop() },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (controller.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            contentDescription = stringResource(
                                if (controller.isLoading) R.string.ws_browser_stop else R.string.ws_browser_refresh,
                            ),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            controller.goHome()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = stringResource(R.string.ws_browser_home),
                            modifier = Modifier.size(20.dp),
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
                        FrameLayout(ctx).apply {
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
        }
    }
}
