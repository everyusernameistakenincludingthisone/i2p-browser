package com.example.core

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

enum class UrlDecisionKind {
    ALLOWED_I2P,
    ALLOWED_ROUTER_CONSOLE,
    INTERNAL_PAGE,
    BLOCKED_CLEARNET,
    BLOCKED_SCHEME,
    BLOCKED_INVALID,
}

data class UrlDecision(
    val kind: UrlDecisionKind,
    val normalizedUrl: String,
    val host: String,
    val reason: String,
    val isB32: Boolean = false,
    val jumpLinkParam: String? = null,
) {
    val isAllowed: Boolean
        get() = kind == UrlDecisionKind.ALLOWED_I2P ||
            kind == UrlDecisionKind.ALLOWED_ROUTER_CONSOLE ||
            kind == UrlDecisionKind.INTERNAL_PAGE
}

data class JumpLinkInfo(
    val hostname: String,
    val base64Destination: String,
    val cleanUrl: String,
)

data class RouterConsolePolicy(
    val allowed: Boolean = false,
    val consolePort: Int = 7657,
    val secondaryConsolePort: Int = 7070,
)

object I2pUrlPolicy {
    const val INTERNAL_HOME = "i2p://home"
    const val INTERNAL_OFFLINE = "i2p://offline"
    const val INTERNAL_BLOCKED = "i2p://blocked"
    const val INTERNAL_BLANK = "about:blank"

    private val I2P_HOST_REGEX = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)*\\.i2p$")
    private val B32_HOST_REGEX = Regex("^[a-z2-7]{52,60}\\.b32\\.i2p$")
    private val IPV4_REGEX = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}$")
    private val KNOWN_TRACKER_PATTERNS = listOf(
        "doubleclick", "analytics", "googlesyndication", "googletagmanager",
        "facebook.net", "fbcdn", "track.", "tracker.", "pixel.", "beacon.",
        "telemetry", "adservice", "ads.", "adserver", "matomo", "piwik",
        "fingerprint", "mixpanel", "hotjar", "sentry", "clarity.ms",
        "fonts.googleapis", "fonts.gstatic", "cloudflareinsights", "cdn.",
    )
    private val ALLOWED_SCHEMES = setOf("http", "https")

    fun evaluate(
        rawUrl: String?,
        consolePolicy: RouterConsolePolicy = RouterConsolePolicy(),
    ): UrlDecision {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, "", "", "Empty address")
        }
        if (trimmed == INTERNAL_HOME || trimmed == INTERNAL_OFFLINE || trimmed == INTERNAL_BLOCKED || trimmed == INTERNAL_BLANK) {
            return UrlDecision(UrlDecisionKind.INTERNAL_PAGE, trimmed, "internal", "Internal browser view")
        }

        // Reject control characters or backslash host-confusion tricks
        if (trimmed.any { it < ' ' || it == '\u007f' } || trimmed.contains('\\')) {
            return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Invalid characters blocked for safety")
        }

        val schemeSplit = trimmed.indexOf(':')
        if (schemeSplit <= 0) {
            return UrlDecision(UrlDecisionKind.BLOCKED_SCHEME, trimmed, "", "Missing URL scheme")
        }
        val scheme = trimmed.substring(0, schemeSplit).lowercase(Locale.ROOT)
        if (scheme !in ALLOWED_SCHEMES) {
            return UrlDecision(UrlDecisionKind.BLOCKED_SCHEME, trimmed, "", "Scheme '$scheme:' is blocked to prevent leaks")
        }

        // Strict authority check before URI parsing
        val afterScheme = trimmed.substring(schemeSplit + 1)
        if (!afterScheme.startsWith("//")) {
            return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Malformed URL authority")
        }
        val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#'), startIndex = 2).let { if (it == -1) afterScheme.length else it }
        val rawAuthority = afterScheme.substring(2, authorityEnd)
        val decodedAuthority = runCatching { URLDecoder.decode(rawAuthority, "UTF-8") }.getOrDefault(rawAuthority)
        if (rawAuthority.contains('@') || decodedAuthority.contains('@')) {
            return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Credentials in URL (@) are blocked to prevent host spoofing")
        }

        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Unable to parse URL safely")

        if (uri.userInfo != null) {
            return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Userinfo in URL is blocked")
        }

        val rawHost = uri.host?.lowercase(Locale.ROOT)?.trimEnd('.')
            ?: return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Missing host name")

        if (rawHost.isEmpty() || rawHost.contains('%')) {
            return UrlDecision(UrlDecisionKind.BLOCKED_INVALID, trimmed, "", "Invalid host encoding")
        }

        val normalizedScheme = uri.scheme?.lowercase(Locale.ROOT) ?: scheme
        val port = uri.port
        val isLoopbackHost = rawHost == "127.0.0.1" || rawHost == "localhost" || rawHost == "::1" || rawHost == "[::1]"

        if (isLoopbackHost) {
            val allowedPorts = setOf(consolePolicy.consolePort, consolePolicy.secondaryConsolePort)
            return if (consolePolicy.allowed && port in allowedPorts && normalizedScheme == "http") {
                UrlDecision(
                    kind = UrlDecisionKind.ALLOWED_ROUTER_CONSOLE,
                    normalizedUrl = trimmed,
                    host = rawHost,
                    reason = "User-allowed local I2P router console",
                )
            } else {
                UrlDecision(
                    kind = UrlDecisionKind.BLOCKED_CLEARNET,
                    normalizedUrl = trimmed,
                    host = rawHost,
                    reason = "Local address blocked unless router console access is enabled in Settings",
                )
            }
        }

        // Reject any direct IP address (IPv4/IPv6) outside allowed loopback console
        if (IPV4_REGEX.matches(rawHost) || rawHost.contains(':')) {
            return UrlDecision(
                kind = UrlDecisionKind.BLOCKED_CLEARNET,
                normalizedUrl = trimmed,
                host = rawHost,
                reason = "Direct IP addresses are strictly blocked to keep traffic inside I2P",
            )
        }

        // Strictly allow only valid .i2p / .b32.i2p hostnames
        if (!I2P_HOST_REGEX.matches(rawHost)) {
            return UrlDecision(
                kind = UrlDecisionKind.BLOCKED_CLEARNET,
                normalizedUrl = trimmed,
                host = rawHost,
                reason = "Only .i2p sites are allowed. Regular internet sites are blocked.",
            )
        }

        val jumpParam = extractQueryParam(uri.rawQuery, "i2paddresshelper")
        val normalizedUrl = buildString {
            append(normalizedScheme)
            append("://")
            append(rawHost)
            if (port > 0) append(':').append(port)
            append(uri.rawPath?.ifEmpty { "/" } ?: "/")
            if (!uri.rawQuery.isNullOrEmpty()) append('?').append(uri.rawQuery)
            if (!uri.rawFragment.isNullOrEmpty()) append('#').append(uri.rawFragment)
        }

        return UrlDecision(
            kind = UrlDecisionKind.ALLOWED_I2P,
            normalizedUrl = normalizedUrl,
            host = rawHost,
            reason = if (B32_HOST_REGEX.matches(rawHost)) "Verified Base32 I2P address" else "I2P site",
            isB32 = B32_HOST_REGEX.matches(rawHost),
            jumpLinkParam = jumpParam,
        )
    }

    /**
     * Converts omnibox user text into either a strict .i2p URL or a search URL on the
     * selected .i2p search engine. Clearnet domains are rejected explicitly if typed
     * as URLs, or searched via the .i2p search engine if plain keywords.
     */
    fun resolveOmniboxInput(
        input: String,
        searchEngineTemplate: String,
        consolePolicy: RouterConsolePolicy = RouterConsolePolicy(),
    ): UrlDecision {
        val raw = input.trim()
        if (raw.isEmpty()) return evaluate(INTERNAL_HOME, consolePolicy)

        if (raw.startsWith("i2p://", ignoreCase = true) || raw == INTERNAL_BLANK) {
            return evaluate(raw, consolePolicy)
        }

        val hasScheme = raw.contains("://") || raw.startsWith("javascript:", ignoreCase = true) ||
            raw.startsWith("data:", ignoreCase = true) || raw.startsWith("file:", ignoreCase = true) ||
            raw.startsWith("intent:", ignoreCase = true) || raw.startsWith("content:", ignoreCase = true)
        if (hasScheme) {
            return evaluate(raw, consolePolicy)
        }

        val firstToken = raw.substringBefore('/').substringBefore('?').substringBefore('#')
        val looksLikeI2pHost = firstToken.lowercase(Locale.ROOT).trimEnd('.').endsWith(".i2p")
        val looksLikeLoopback = firstToken.startsWith("127.0.0.1:") || firstToken.startsWith("localhost:")
        if (looksLikeI2pHost || looksLikeLoopback) {
            return evaluate("http://$raw", consolePolicy)
        }

        // If the user explicitly typed a clearnet domain like example.com, www.example.com or 1.1.1.1, fail closed!
        val looksLikeClearnetDomain = !raw.contains(' ') && (
            IPV4_REGEX.matches(firstToken.substringBefore(':')) ||
                Regex("^[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)*\\.[a-zA-Z]{2,24}(?::\\d+)?$").matches(firstToken)
            )
        if (looksLikeClearnetDomain) {
            return evaluate("https://$raw", consolePolicy)
        }

        // Otherwise treat as a search query sent exclusively to the configured .i2p search engine
        val encoded = URLEncoder.encode(raw, "UTF-8")
        val target = if (searchEngineTemplate.contains("%s")) {
            searchEngineTemplate.replace("%s", encoded)
        } else {
            "$searchEngineTemplate$encoded"
        }
        return evaluate(target, consolePolicy)
    }

    fun parseJumpLink(url: String): JumpLinkInfo? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val helper = extractQueryParam(uri.rawQuery, "i2paddresshelper") ?: return null
        val host = uri.host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return null
        if (!I2P_HOST_REGEX.matches(host) || helper.length < 20) return null

        val remainingQuery = uri.rawQuery
            ?.split('&')
            ?.filterNot { it.startsWith("i2paddresshelper=") }
            ?.joinToString("&")
            .orEmpty()
        val cleanUrl = buildString {
            append(uri.scheme ?: "http")
            append("://")
            append(host)
            if (uri.port > 0) append(':').append(uri.port)
            append(uri.rawPath?.ifEmpty { "/" } ?: "/")
            if (remainingQuery.isNotEmpty()) append('?').append(remainingQuery)
        }
        return JumpLinkInfo(hostname = host, base64Destination = helper, cleanUrl = cleanUrl)
    }

    fun isLikelyTrackerOrExternalCdn(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return KNOWN_TRACKER_PATTERNS.any { lower.contains(it) }
    }

    fun isThirdPartySubresource(pageHost: String, requestHost: String): Boolean {
        val p = pageHost.lowercase(Locale.ROOT).trimEnd('.')
        val r = requestHost.lowercase(Locale.ROOT).trimEnd('.')
        if (p.isEmpty() || r.isEmpty() || p == r) return false
        return !r.endsWith(".$p")
    }

    fun extractHost(url: String): String {
        return runCatching { URI(url).host?.lowercase(Locale.ROOT)?.trimEnd('.').orEmpty() }.getOrDefault("")
    }

    private fun extractQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrEmpty()) return null
        val prefix = "$key="
        return rawQuery.split('&')
            .firstOrNull { it.startsWith(prefix) }
            ?.substring(prefix.length)
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
    }
}
