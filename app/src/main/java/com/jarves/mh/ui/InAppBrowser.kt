package com.jarves.mh.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarves.mh.R
import com.jarves.mh.ui.theme.PocketGreen
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

internal const val DEFAULT_BROWSER_HOME_URL = "https://www.google.com"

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

/**
 * Strips WebView's "; wv" token from the system Chromium user agent so sites
 * render their standard mobile Chrome experience inside the app.
 */
internal fun formatChromeLikeUserAgent(rawUserAgent: String): String =
    rawUserAgent
        .replace("; wv)", ")")
        .replace("; wv ", " ")
        .replace(Regex("\\s{2,}"), " ")
        .trim()

private fun isInAppAllowedScheme(scheme: String?): Boolean =
    scheme?.lowercase(Locale.US) in setOf("http", "https", "about", "data", "blob")

@Stable
internal class InAppBrowserController(initialUrl: String) {
    var currentUrl by mutableStateOf(initialUrl)
        internal set
    var pageTitle by mutableStateOf("")
        internal set
    var canGoBack by mutableStateOf(false)
        internal set
    var canGoForward by mutableStateOf(false)
        internal set
    var progress by mutableIntStateOf(0)
        internal set
    var isLoading by mutableStateOf(false)
        internal set

    private var webView: WebView? = null
    private var pendingUrl: String? = null
    private var externalBlockedMessage: String = ""

    fun ensureWebView(context: Context): WebView {
        webView?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }
        externalBlockedMessage = context.getString(R.string.ws_browser_external_blocked)
        return createConfiguredWebView(context).also { created ->
            webView = created
            val target = pendingUrl ?: currentUrl
            pendingUrl = null
            created.loadUrl(target)
        }
    }

    fun openUrl(url: String) {
        val target = normalizeBrowserInput(url)
        currentUrl = target
        val view = webView
        if (view != null) {
            pendingUrl = null
            view.loadUrl(target)
        } else {
            pendingUrl = target
        }
    }

    fun goBack(): Boolean {
        val view = webView ?: return false
        if (!view.canGoBack()) return false
        view.goBack()
        return true
    }

    fun goForward() {
        webView?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reloadOrStop() {
        val view = webView ?: return
        if (isLoading) view.stopLoading() else view.reload()
    }

    fun goHome() {
        openUrl(DEFAULT_BROWSER_HOME_URL)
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

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(context: Context): WebView = WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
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
                this@InAppBrowserController.progress = newProgress
                isLoading = newProgress in 1..99
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) pageTitle = title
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
                        val url = request?.url?.toString()
                        if (url != null) {
                            handleNavigation(mainView, url, request.url?.scheme)
                        }
                        popupView?.destroy()
                        return true
                    }

                    override fun onPageStarted(
                        popupView: WebView?,
                        url: String?,
                        favicon: Bitmap?,
                    ) {
                        if (url != null && url != "about:blank") {
                            mainView.loadUrl(url)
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
                return handleNavigation(hostView, uri.toString(), uri.scheme)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                isLoading = true
                if (!url.isNullOrBlank()) currentUrl = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                isLoading = false
                this@InAppBrowserController.progress = 100
                if (!url.isNullOrBlank()) currentUrl = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (!url.isNullOrBlank()) currentUrl = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
            }
        }
    }

    private fun handleNavigation(targetView: WebView, url: String, scheme: String?): Boolean {
        if (isInAppAllowedScheme(scheme)) {
            return false
        }
        if (scheme.equals("intent", ignoreCase = true)) {
            val fallback = runCatching {
                Intent.parseUri(url, Intent.URI_INTENT_SCHEME).getStringExtra("browser_fallback_url")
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

@Composable
internal fun rememberInAppBrowserController(initialUrl: String): InAppBrowserController {
    val controller = remember { InAppBrowserController(initialUrl) }
    DisposableEffect(controller) {
        onDispose { controller.destroy() }
    }
    return controller
}

@Composable
internal fun InAppBrowserTab(controller: InAppBrowserController) {
    val focusManager = LocalFocusManager.current
    var addressFocused by remember { mutableStateOf(false) }
    var addressDraft by remember { mutableStateOf(controller.currentUrl) }

    LaunchedEffect(controller.currentUrl, addressFocused) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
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
        AndroidView(
            factory = { context -> controller.ensureWebView(context) },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
