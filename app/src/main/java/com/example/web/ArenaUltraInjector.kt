package com.example.web

import android.content.Context
import android.webkit.WebView
import com.example.core.AppPreferences
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicReference

/**
 * The single injection path for the Arena Ultra web theme.
 *
 * Design constraints (see AGENTS.md §5.1 for the history):
 * - CSS and JS stay in `assets/arena-ultra/`, never inline Kotlin strings.
 * - Both are read once per process and cached; the WebView never re-reads the
 *   APK on every navigation.
 * - Injection is restricted to Arena hosts by [ArenaHostPolicy], re-checked
 *   inside the script itself.
 * - Every call is idempotent: the script keeps one `<style>`, one panel and one
 *   observer per document.
 * - Call from the UI thread only (`onPageFinished`, `doUpdateVisitedHistory`, or
 *   a Compose effect). `evaluateJavascript` is not thread safe.
 *
 * The existing `AndroidApp` bridge is unchanged: the injected panel only calls
 * methods that already existed.
 */
object ArenaUltraInjector {

    private const val CSS_ASSET = "arena-ultra/arena-ultra.css"
    private const val JS_ASSET = "arena-ultra/arena-ultra.js"
    private const val THEME_JS_ASSET = "arena-ultra/arena-ultra-theme.js"

    private val styleScriptCache = AtomicReference<String?>(null)
    private val themeSourceCache = AtomicReference<String?>(null)

    /**
     * Applies the Ultra stylesheet and in-page menu to [url].
     * No-op on any non-Arena host, so OAuth, CAPTCHA and error pages are never
     * touched.
     */
    fun stylePage(webView: WebView?, url: String?) {
        val view = webView ?: return
        if (!ArenaHostPolicy.isStylableUrl(url)) return
        val script = styleScriptCache.get()
            ?: buildStyleScript(view)?.also { styleScriptCache.set(it) }
            ?: return
        view.evaluateJavascript(script, null)
    }

    /**
     * Synchronises the app appearance with the rendered page and lets the page
     * reload once when it needs to boot into the requested palette.
     */
    fun syncTheme(webView: WebView?, themePreference: String) {
        val view = webView ?: return
        val source = themeSourceCache.get()
            ?: readAsset(view.context, THEME_JS_ASSET)?.also { themeSourceCache.set(it) }
            ?: return
        val mode = when (themePreference) {
            AppPreferences.THEME_LIGHT -> "light"
            AppPreferences.THEME_DARK -> "dark"
            else -> "system"
        }
        val script = buildString {
            append(source)
            append("\n;window.__ArenaUltraTheme && window.__ArenaUltraTheme(")
            append(JSONObject.quote(mode))
            append(");")
        }
        view.evaluateJavascript(script) { result ->
            // The page asks for one guarded reload when its own palette had to
            // be replaced; the script's sessionStorage guard prevents a loop.
            if (result != null && result.contains("reload")) {
                view.post { view.reload() }
            }
        }
    }

    /** Drops the cached scripts (assets cannot change without a reinstall). */
    fun invalidate() {
        styleScriptCache.set(null)
        themeSourceCache.set(null)
    }

    private fun buildStyleScript(view: WebView): String? {
        val context: Context = view.context ?: return null
        val css = readAsset(context, CSS_ASSET) ?: return null
        val js = readAsset(context, JS_ASSET) ?: return null
        // Same shape as tools/arena-ultra/test-injection.mjs: the asset defines
        // window.__ArenaUltra, then one call applies the stylesheet. The trailing
        // statement means WebView.evaluateJavascript reports apply()'s result.
        return buildString(js.length + css.length + 96) {
            append("(function(){\n")
            append(js)
            append("\n;window.__ArenaUltra&&window.__ArenaUltra.apply(")
            append(JSONObject.quote(css))
            append(");\n})();")
        }
    }

    private fun readAsset(context: Context, path: String): String? = try {
        context.assets.open(path).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        // A missing/corrupt asset must never break the page: the app falls back
        // to the site's own styling.
        null
    }
}
