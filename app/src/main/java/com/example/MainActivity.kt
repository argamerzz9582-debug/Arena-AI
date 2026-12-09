package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.core.AppPreferences
import com.example.ui.components.ArenaBootOverlay
import com.example.ui.components.UltraTopBar
import com.example.ui.screens.ArenaSettingsSheet
import com.example.ui.screens.LoadErrorScreen
import com.example.ui.screens.OfflineScreen
import com.example.ui.screens.UpdateAvailableDialog
import com.example.ui.theme.ArenaUltraTheme
import com.example.ui.theme.UltraTheme
import com.example.web.ArenaWebViewContainer
import com.example.web.WebAppInterface
import kotlinx.coroutines.launch

/**
 * Arena Ultra shell.
 *
 * The Arena website, rendered in the tuned WebView (`web/ArenaWebView.kt`),
 * stays the single chat engine. This file only owns:
 *  - the native chrome around it (top bar, boot overlay, offline/error states),
 *  - appearance/theme routing into `core/AppPreferences` and the web injector,
 *  - the settings sheet, update prompt and permission warnings,
 *  - network monitoring, deep links and the file chooser bridge.
 *
 * The activity does not build, scrape or simulate chat content of any kind.
 */
class MainActivity : ComponentActivity() {

    private var webView: WebView? = null
    private val isOnline = mutableStateOf(true)
    private var backPressedTime = 0L

    // Default target website
    private val targetUrl = WebAppInterface.HOME_URL

    // Callback for WebView file picker
    var filePathCallback: android.webkit.ValueCallback<Array<Uri>>? = null

    val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNullOrEmpty()) {
            filePathCallback?.onReceiveValue(null)
        } else {
            filePathCallback?.onReceiveValue(uris.toTypedArray())
        }
        filePathCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Pre-create and clear WebView Code Cache directories to resolve Chromium simple_file_enumerator errors
        try {
            val codeCacheDir = java.io.File(cacheDir, "WebView/Default/HTTP Cache/Code Cache")
            if (codeCacheDir.exists()) {
                codeCacheDir.deleteRecursively()
            }
            val wasmCacheDir = java.io.File(codeCacheDir, "wasm")
            wasmCacheDir.mkdirs()
            val jsCacheDir = java.io.File(codeCacheDir, "js")
            jsCacheDir.mkdirs()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Initialize connection state correctly on startup
        isOnline.value = isHasNetworkConnection(this)

        // Monitor Network Connectivity
        registerNetworkCallback()

        setContent {
            var themePreference by remember { mutableStateOf(AppPreferences.loadThemePreference(this)) }
            val systemInDarkTheme = isSystemInDarkTheme()
            val darkTheme = AppPreferences.resolveDarkTheme(themePreference, systemInDarkTheme)
            var immersiveMode by remember { mutableStateOf(AppPreferences.loadImmersiveMode(this)) }

            // Keep the system bars readable; the page itself is re-themed inside
            // ArenaWebView through the Ultra injector.
            LaunchedEffect(darkTheme) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            ArenaUltraTheme(darkTheme = darkTheme) {
                UltraAppContent(
                    targetUrl = targetUrl,
                    themePreference = themePreference,
                    darkTheme = darkTheme,
                    immersiveMode = immersiveMode,
                    onImmersiveModeChange = { enabled ->
                        immersiveMode = enabled
                        AppPreferences.saveImmersiveMode(this@MainActivity, enabled)
                    },
                    onThemePreferenceChange = { value ->
                        themePreference = value
                        AppPreferences.saveThemePreference(this@MainActivity, value)
                    },
                    isOnlineState = isOnline,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = intent.getStringExtra(MyFirebaseMessagingService.EXTRA_URL)
        if (url != null) {
            webView?.loadUrl(url)
        }
    }

    private fun registerNetworkCallback() {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        try {
            connectivityManager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    runOnUiThread { isOnline.value = true }
                }

                override fun onLost(network: Network) {
                    // Re-verify network status to prevent false-positives during network handover
                    val hasConn = isHasNetworkConnection(this@MainActivity)
                    runOnUiThread { isOnline.value = hasConn }
                }
            })
        } catch (e: Exception) {
            val builder = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            connectivityManager.registerNetworkCallback(builder.build(), object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    runOnUiThread { isOnline.value = true }
                }

                override fun onLost(network: Network) {
                    val hasConn = isHasNetworkConnection(this@MainActivity)
                    runOnUiThread { isOnline.value = hasConn }
                }
            })
        }
    }

    private fun isHasNetworkConnection(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @Composable
    private fun UltraAppContent(
        targetUrl: String,
        themePreference: String,
        darkTheme: Boolean,
        immersiveMode: Boolean,
        onImmersiveModeChange: (Boolean) -> Unit,
        onThemePreferenceChange: (String) -> Unit,
        isOnlineState: androidx.compose.runtime.MutableState<Boolean>,
    ) {
        val colors = UltraTheme.colors

        var canGoBack by remember { mutableStateOf(false) }
        var canGoForward by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(true) }
        var loadingProgress by remember { mutableFloatStateOf(0f) }
        var showSettings by remember { mutableStateOf(false) }
        var isHardwareAccelerated by remember { mutableStateOf(true) }
        var showBootOverlay by remember { mutableStateOf(true) }
        var mainFrameError by remember { mutableStateOf<String?>(null) }

        // Track current webview page url
        var currentUrl by remember { mutableStateOf(targetUrl) }

        // Check and handle deep linking URLs from notifications on app launch
        val initialUrl = intent?.getStringExtra(MyFirebaseMessagingService.EXTRA_URL) ?: targetUrl

        // Warn user if notification permission is not granted on app startup
        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val isGranted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!isGranted) {
                    Toast.makeText(
                        this@MainActivity,
                        "Warning: Notification permission is not granted! You won't be able to monitor download progress.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Automatic GitHub release check (once on startup, plus the manual action in Settings)
        var availableUpdate by remember { mutableStateOf<GitHubRelease?>(null) }
        var isCheckingForUpdates by remember { mutableStateOf(false) }
        val updateScope = rememberCoroutineScope()
        val checkForUpdates: (Boolean) -> Unit = { manual ->
            if (!isCheckingForUpdates) {
                isCheckingForUpdates = true
                updateScope.launch {
                    val release = ReleaseUpdateChecker.fetchLatestRelease()
                        ?.takeIf {
                            ReleaseUpdateChecker.isNewerVersion(it.version, BuildConfig.VERSION_NAME)
                        }
                    isCheckingForUpdates = false
                    if (release != null) {
                        availableUpdate = release
                    } else if (manual) {
                        Toast.makeText(
                            this@MainActivity,
                            "You are already using the latest version (v${BuildConfig.VERSION_NAME}).",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
        LaunchedEffect(Unit) { checkForUpdates(false) }

        // Back Button Interceptor
        BackHandler {
            val web = webView
            if (web != null && web.canGoBack()) {
                web.goBack()
            } else {
                val currentTime = System.currentTimeMillis()
                if (currentTime - backPressedTime < 2000) {
                    finish()
                } else {
                    backPressedTime = currentTime
                    Toast.makeText(this@MainActivity, "Press back again to exit", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                if (!immersiveMode) {
                    UltraTopBar(
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        progress = loadingProgress,
                        isLoading = isLoading,
                        onBack = { webView?.goBack() },
                        onForward = { webView?.goForward() },
                        onReload = { webView?.reload() },
                        onOpenSettings = { showSettings = true },
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    val online = isOnlineState.value
                    when {
                        !online -> OfflineScreen(
                            onRetryClick = {
                                // Recomposes the WebView branch, which reloads the site.
                                isOnlineState.value = isHasNetworkConnection(this@MainActivity)
                            }
                        )

                        mainFrameError != null -> LoadErrorScreen(
                            failedUrl = mainFrameError,
                            onRetryClick = {
                                // Recomposes the WebView branch, which reloads the site.
                                mainFrameError = null
                            }
                        )

                        else -> ArenaWebViewContainer(
                            url = initialUrl,
                            isHardwareAccelerated = isHardwareAccelerated,
                            isDarkTheme = darkTheme,
                            themePreference = themePreference,
                            onWebViewCreated = { web -> webView = web },
                            onProgressChanged = { progress ->
                                loadingProgress = progress / 100f
                                isLoading = progress < 100
                            },
                            onPageStateChanged = { backState, forwardState, currentActiveUrl ->
                                canGoBack = backState
                                canGoForward = forwardState
                                currentUrl = currentActiveUrl
                            },
                            onPageLoadStarted = {
                                isLoading = true
                            },
                            onPageLoadFinished = {
                                showBootOverlay = false
                            },
                            onMainFrameError = { failedUrl ->
                                isOnlineState.value = isHasNetworkConnection(this@MainActivity)
                                mainFrameError = failedUrl ?: currentUrl
                                showBootOverlay = false
                            },
                            onSettingsClick = { showSettings = true }
                        )
                    }

                    // First-load surface: only until the page reports onPageFinished
                    if (showBootOverlay && online && mainFrameError == null) {
                        ArenaBootOverlay(progress = loadingProgress)
                    }
                }
            }

            // Settings Bottom Sheet
            if (showSettings) {
                ArenaSettingsSheet(
                    themePreference = themePreference,
                    onThemePreferenceChange = onThemePreferenceChange,
                    isHardwareAccelerated = isHardwareAccelerated,
                    onHardwareAcceleratedChange = { enabled ->
                        isHardwareAccelerated = enabled
                        webView?.let { web ->
                            web.setLayerType(
                                if (enabled) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_SOFTWARE,
                                null
                            )
                        }
                    },
                    immersiveMode = immersiveMode,
                    onImmersiveModeChange = onImmersiveModeChange,
                    onClearCacheClick = {
                        webView?.let { web ->
                            web.clearCache(true)
                            web.clearHistory()
                            val cookieManager = CookieManager.getInstance()
                            cookieManager.removeAllCookies(null)
                            cookieManager.flush()
                            Toast.makeText(this@MainActivity, "Cache and cookies cleared!", Toast.LENGTH_SHORT).show()
                            web.loadUrl(targetUrl)
                        }
                    },
                    onCheckForUpdates = { checkForUpdates(true) },
                    isCheckingForUpdates = isCheckingForUpdates,
                    currentUrl = currentUrl,
                    onDismiss = { showSettings = false }
                )
            }

            // Shown once when a newer GitHub release is found, and on demand from Settings
            availableUpdate?.let { release ->
                UpdateAvailableDialog(
                    release = release,
                    currentVersion = BuildConfig.VERSION_NAME,
                    onDismiss = { availableUpdate = null }
                )
            }
        }
    }
}
