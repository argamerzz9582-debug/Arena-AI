package com.example.web

import java.net.URI

/**
 * Single source of truth for two different questions:
 *
 * 1. **Navigation** — which URLs stay inside the WebView (the site, its auth
 *    providers and the bot-verification challenges). Everything else is handed
 *    to the system browser.
 * 2. **Styling** — which hosts may receive the injected Arena Ultra CSS/JS.
 *    This is deliberately narrower: only the Arena pages themselves, never an
 *    OAuth or CAPTCHA page that happens to load in the same WebView.
 *
 * Host matching uses dotted-suffix comparison (`host == suffix` or
 * `host.endsWith("." + suffix)`), so `arena.ai` matches but
 * `notarena.ai` / `arena.ai.evil.tld` do not. The legacy substring nets are
 * kept for provider URLs that are identified by path rather than host
 * (OAuth callbacks, Cloudflare challenge paths) so no existing flow regresses.
 */
object ArenaHostPolicy {

    /** Hosts that may receive the Ultra stylesheet and script. */
    private val STYLABLE_HOSTS = listOf("arena.ai", "lmarena.ai")

    /** Sign-in and account providers that must complete inside the WebView. */
    private val AUTH_HOSTS = listOf(
        "google.com",
        "google.it",
        "huggingface.co",
        "github.com",
        "apple.com",
        "gstatic.com",
        "recaptcha.net",
    )

    /** Bot-verification hosts; sending these outside the app breaks the page. */
    private val VERIFICATION_HOSTS = listOf(
        "cloudflare.com",
        "hcaptcha.com",
        "challenges.cloudflare.com",
        "turnstile.com",
    )

    /** Arena's own non-arena.ai domain (docs / redirects). */
    private val ECOSYSTEM_HOSTS = listOf("lmsys.org")

    /**
     * URL substrings used by the pre-existing navigation policy. They cover
     * providers that identify flows by path (`/oauth`, `/checkpoint`,
     * `/cdn-cgi/challenge-platform`) instead of host.
     */
    private val LEGACY_PATH_TOKENS = listOf(
        "oauth",
        "login",
        "signin",
        "signup",
        "auth",
        "checkpoint",
        "recaptcha",
        "captcha",
        "turnstile",
        "gstatic",
        "cdn-cgi/challenge-platform",
    )

    /** Extracts a lower-case host, or null for non-http or malformed URLs. */
    fun hostOf(url: String?): String? {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return try {
            URI(raw).host?.lowercase()?.trimEnd('.')
        } catch (e: Exception) {
            null
        }
    }

    private fun matches(host: String, suffix: String): Boolean =
        host == suffix || host.endsWith(".$suffix")

    private fun matchesAny(host: String, suffixes: List<String>): Boolean =
        suffixes.any { matches(host, it) }

    /** True when the page is an Arena page that may be restyled. */
    fun isStylableHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        return matchesAny(host, STYLABLE_HOSTS)
    }

    /** Convenience overload used by the injector. */
    fun isStylableUrl(url: String?): Boolean = isStylableHost(hostOf(url))

    /** Hosts that must stay inside the app rather than going to the browser. */
    fun isInAppHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        return matchesAny(host, STYLABLE_HOSTS) ||
            matchesAny(host, AUTH_HOSTS) ||
            matchesAny(host, VERIFICATION_HOSTS) ||
            matchesAny(host, ECOSYSTEM_HOSTS)
    }

    /**
     * WebView traffic policy: `true` = keep in the WebView,
     * `false` = hand to the system browser (or to the intent handler).
     */
    fun shouldStayInWebView(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val host = hostOf(raw)
        if (host != null && isInAppHost(host)) return true
        val lower = raw.lowercase()
        return LEGACY_PATH_TOKENS.any { lower.contains(it) }
    }
}
