package com.example.web

import android.webkit.JavascriptInterface
import android.webkit.WebView

/**
 * The `AndroidApp` JavaScript bridge.
 *
 * Name and method set are unchanged from the previous release, because the
 * in-page menu depends on them. Every method is deliberately narrow: navigation
 * and the settings sheet only. No filesystem, shell, intent or arbitrary URL
 * surface is exposed to page content, and every call hops to the UI thread.
 */
class WebAppInterface(
    private val webView: WebView,
    private val onSettingsClick: () -> Unit,
) {
    @JavascriptInterface
    fun goBack() {
        webView.post {
            if (webView.canGoBack()) webView.goBack()
        }
    }

    @JavascriptInterface
    fun goForward() {
        webView.post {
            if (webView.canGoForward()) webView.goForward()
        }
    }

    @JavascriptInterface
    fun reload() {
        webView.post { webView.reload() }
    }

    @JavascriptInterface
    fun goHome() {
        webView.post { webView.loadUrl(HOME_URL) }
    }

    @JavascriptInterface
    fun openSettings() {
        webView.post { onSettingsClick() }
    }

    companion object {
        const val HOME_URL = "https://arena.ai/"
    }
}
