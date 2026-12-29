package com.jarves.mh

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.ComponentCallbacks2
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.LayoutDirection.Ltr
import androidx.compose.ui.unit.LayoutDirection.Rtl
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarves.mh.ui.AppStrings
import com.jarves.mh.ui.LocaleHelper
import com.jarves.mh.ui.MainViewModel
import com.jarves.mh.ui.PocketDevApp
import com.jarves.mh.ui.RecoveryScreen
import com.jarves.mh.ui.theme.AppThemeMode
import com.jarves.mh.ui.theme.PocketTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var appliedLanguageCode: String? = null

    // Apply the in-app language to the Activity itself, not only to the Compose tree:
    // dialogs, dropdown menus and popups get their own window whose context is the Activity.
    override fun attachBaseContext(newBase: Context) {
        appliedLanguageCode = AppStrings.languageCode(newBase)
        super.attachBaseContext(AppStrings.context(newBase))
    }
    private val mainViewModel: MainViewModel by viewModels()
    private var inRecovery = false

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashGuard.install(this)
        if (savedInstanceState == null) CrashGuard.onLaunch(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (CrashGuard.shouldShowRecovery(this)) {
            inRecovery = true
            setContent {
                PocketTheme(themeMode = AppThemeMode.DARK) {
                    RecoveryScreen(onTryAgain = {
                        CrashGuard.markHealthy(this)
                        inRecovery = false
                        recreate()
                    })
                }
            }
            return
        }
        setContent {
            LaunchedEffect(Unit) {
                delay(CrashGuard.HEALTHY_AFTER_MILLIS)
                CrashGuard.markHealthy(this@MainActivity)
            }
            val vm = mainViewModel
            val state by vm.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.languageCode) {
                if (state.languageCode != appliedLanguageCode) recreate()
            }
            val context = LocalContext.current
            val localizedContext = remember(state.languageCode, context) {
                LocaleHelper.applyLanguage(context, state.languageCode)
            }
            val localizedConfiguration = localizedContext.resources.configuration
            val layoutDirection: LayoutDirection =
                if (localizedConfiguration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL) Rtl else Ltr
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfiguration,
                LocalLayoutDirection provides layoutDirection,
                LocalActivityResultRegistryOwner provides this,
            ) {
                PocketTheme(themeMode = state.themeMode) {
                    PocketDevApp(vm)
                }
            }
        }
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!inRecovery) {
            mainViewModel.checkForAppUpdate(force = false)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action == ACTION_INSTALL_APP_UPDATE) {
            mainViewModel.triggerUpdateFromNotification()
            return
        }
        if (action == ACTION_OPEN_STANDALONE_CHAT) {
            val chatId = intent.getStringExtra(EXTRA_STANDALONE_CHAT_ID)
            mainViewModel.openStandaloneChatFromShortcut(chatId)
            return
        }
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) return
        val uris = linkedSetOf<Uri>()
        if (action == Intent.ACTION_SEND) {
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(uris::add)
        } else {
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(uris::addAll)
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let(uris::add)
            }
        }
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (uris.isNotEmpty() || !sharedText.isNullOrBlank()) {
            mainViewModel.handleIncomingShare(uris.toList(), sharedText)
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!inRecovery && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            mainViewModel.releaseMemoryCaches()
        }
    }

    companion object {
        const val ACTION_OPEN_STANDALONE_CHAT = "com.jarves.mh.ACTION_OPEN_STANDALONE_CHAT"
        const val EXTRA_STANDALONE_CHAT_ID = "standalone_chat_id"
        const val ACTION_INSTALL_APP_UPDATE = "com.jarves.mh.ACTION_INSTALL_APP_UPDATE"
    }
}
