package com.example.web

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.MainActivity
import com.example.downloads.DownloadTracker

/**
 * The Arena website inside a tuned WebView.
 *
 * This is the *same* engine as before the redesign — same settings, same client,
 * same download and file-chooser handling, same traffic policy — with three
 * changes:
 *  1. the traffic policy now comes from [ArenaHostPolicy] (host-suffix based),
 *  2. the Ultra theme is injected on page finish and on SPA history changes,
 *  3. lifecycle: the WebView is destroyed when it leaves composition instead of
 *     leaking the previous instance.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun ArenaWebViewContainer(
    url: String,
    isHardwareAccelerated: Boolean,
    isDarkTheme: Boolean,
    themePreference: String,
    onWebViewCreated: (WebView?) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onPageStateChanged: (canGoBack: Boolean, canGoForward: Boolean, url: String) -> Unit,
    onPageLoadStarted: () -> Unit,
    onPageLoadFinished: () -> Unit,
    onMainFrameError: (String?) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val context = LocalContext.current
    val currentDarkTheme = rememberUpdatedState(isDarkTheme)
    val currentThemePreference = rememberUpdatedState(themePreference)

    AndroidView(
        factory = { ctx ->
            val swipeRefreshLayout = SwipeRefreshLayout(ctx).apply {
                setColorSchemeColors(android.graphics.Color.parseColor("#A78BFA"))
                setProgressBackgroundColorSchemeColor(android.graphics.Color.parseColor("#12121D"))
                // Drag-to-refresh stays disabled: it used to drop active chats.
                isEnabled = false
            }

            val webView = WebView(ctx)
            webView.apply {
                overScrollMode = View.OVER_SCROLL_NEVER
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                isClickable = true
                isFocusable = true
                isFocusableInTouchMode = true

                addJavascriptInterface(WebAppInterface(this, onSettingsClick), "AndroidApp")
                setBackgroundColor(backgroundColorFor(isDarkTheme))

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    allowFileAccess = true
                    allowContentAccess = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                    javaScriptCanOpenWindowsAutomatically = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }

                    // Desktop-Chrome-on-Android UA: arena.ai serves its mobile
                    // layout to this string, and uploads/downloads depend on it.
                    userAgentString =
                        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                }

                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(this, true)

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        onPageLoadStarted()
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        swipeRefreshLayout.isRefreshing = false
                        onPageStateChanged(canGoBack(), canGoForward(), url ?: "")

                        // Order matters: the stylesheet is in place *before* the
                        // appearance script probes the page polarity, so the probe
                        // sees Arena Ultra's own background instead of a flash.
                        ArenaUltraInjector.stylePage(view ?: webView, url)
                        ArenaUltraInjector.syncTheme(view ?: webView, currentThemePreference.value)

                        onPageLoadFinished()

                        // Persist the session immediately after a login round-trip.
                        try {
                            CookieManager.getInstance().flush()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        // SPA route change: no new page load, but the document is
                        // reused. Injection is idempotent, so this is a cheap refresh.
                        onPageStateChanged(canGoBack(), canGoForward(), url ?: "")
                        ArenaUltraInjector.stylePage(view, url)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        swipeRefreshLayout.isRefreshing = false
                        if (request?.isForMainFrame == true) {
                            onMainFrameError(request.url?.toString())
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val targetUrl = request?.url?.toString() ?: return false

                        // Arena, its auth providers and bot verification stay inside.
                        if (ArenaHostPolicy.shouldStayInWebView(targetUrl)) {
                            return false
                        }

                        // Non-http schemes (mailto, tel, intent, market) go to the
                        // system, with browser_fallback_url honoured when present.
                        if (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")) {
                            try {
                                val intent = Intent.parseUri(targetUrl, Intent.URI_INTENT_SCHEME).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                val currentContext = view?.context ?: context
                                currentContext.startActivity(intent)
                                return true
                            } catch (e: Exception) {
                                try {
                                    val intent = Intent.parseUri(targetUrl, Intent.URI_INTENT_SCHEME)
                                    val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                                    if (fallbackUrl != null) {
                                        view?.loadUrl(fallbackUrl)
                                        return true
                                    }
                                } catch (ex: Exception) {
                                    // Ignore: nothing can handle this scheme.
                                }
                            }
                            return true
                        }

                        // Everything else leaves the app for the system browser.
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            val currentContext = view?.context ?: context
                            currentContext.startActivity(intent)
                            return true
                        } catch (e: Exception) {
                            return false
                        }
                    }
                }

                setDownloadListener(DownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, _ ->
                    val fileName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimetype)

                    val hasNotificationPermission =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ContextCompat.checkSelfPermission(
                                ctx,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                        } else {
                            true
                        }
                    if (!hasNotificationPermission) {
                        Toast.makeText(
                            ctx,
                            "Notifications are off, so this download won't show progress.",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    try {
                        val request = android.app.DownloadManager.Request(Uri.parse(downloadUrl)).apply {
                            setMimeType(mimetype)
                            addRequestHeader("cookie", CookieManager.getInstance().getCookie(downloadUrl))
                            addRequestHeader("User-Agent", userAgent)
                            setDescription("Downloading: $fileName")
                            setTitle(fileName)
                            setNotificationVisibility(
                                android.app.DownloadManager.Request.VISIBILITY_HIDDEN
                            )
                            setDestinationInExternalPublicDir(
                                Environment.DIRECTORY_DOWNLOADS,
                                fileName
                            )
                        }
                        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE)
                            as android.app.DownloadManager
                        val downloadId = dm.enqueue(request)
                        Toast.makeText(ctx, "Download started: $fileName", Toast.LENGTH_SHORT).show()
                        DownloadTracker.track(ctx, dm, downloadId, fileName)
                    } catch (e: Exception) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            ctx.startActivity(intent)
                        } catch (ex: Exception) {
                            Toast.makeText(ctx, "Unable to start download", Toast.LENGTH_SHORT).show()
                        }
                    }
                })

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        onProgressChanged(newProgress)
                    }

                    override fun onCreateWindow(
                        view: WebView?,
                        isDialog: Boolean,
                        isUserGesture: Boolean,
                        resultMsg: Message?
                    ): Boolean {
                        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                        // Verification challenges and target=_blank links ask for
                        // a popup: render it in this WebView so the challenge can
                        // finish instead of freezing the page.
                        transport.webView = view
                        resultMsg.sendToTarget()
                        return true
                    }

                    override fun onShowFileChooser(
                        webView: WebView?,
                        filePathCallback: android.webkit.ValueCallback<Array<Uri>>?,
                        fileChooserParams: FileChooserParams?
                    ): Boolean {
                        val activity = context as? MainActivity ?: return false
                        activity.filePathCallback?.onReceiveValue(null)
                        activity.filePathCallback = filePathCallback
                        try {
                            activity.fileChooserLauncher.launch("*/*")
                        } catch (e: Exception) {
                            activity.filePathCallback?.onReceiveValue(null)
                            activity.filePathCallback = null
                            return false
                        }
                        return true
                    }
                }

                loadUrl(url)
            }

            swipeRefreshLayout.addView(webView)
            swipeRefreshLayout.setOnRefreshListener { webView.reload() }

            // Never steal touches from the page: the disabled refresh layout must
            // not intercept gestures while the WebView is scrolled.
            swipeRefreshLayout.setOnChildScrollUpCallback { _, _ ->
                webView.canScrollVertically(-1)
            }

            onWebViewCreated(webView)

            swipeRefreshLayout
        },
        modifier = Modifier.fillMaxSize(),
        update = { swipeRefreshLayout ->
            val web = swipeRefreshLayout.getChildAt(0) as? WebView
            web?.let { w ->
                val targetLayerType =
                    if (isHardwareAccelerated) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_SOFTWARE
                if (w.layerType != targetLayerType) {
                    w.setLayerType(targetLayerType, null)
                }
                // Keep the WebView backdrop in step with the appearance without
                // repainting it on every recomposition.
                val background = backgroundColorFor(currentDarkTheme.value)
                if (w.tag != background) {
                    w.tag = background
                    w.setBackgroundColor(background)
                }
            }
        },
        onRelease = { swipeRefreshLayout ->
            onWebViewCreated(null)
            val web = swipeRefreshLayout.getChildAt(0) as? WebView
            try {
                web?.stopLoading()
                web?.removeAllViews()
                web?.destroy()
            } catch (e: Exception) {
                // A destroy failure must never crash teardown.
            }
        },
    )
}

private fun backgroundColorFor(dark: Boolean): Int =
    if (dark) 0xFF080810.toInt() else 0xFFF5F4FB.toInt()
