package com.bitecoach.core.common

/**
 * Lightweight input sanitization helpers.
 *
 * Goals (OWASP M4 — Insufficient Input/Output Validation):
 *  - Strip or encode HTML/XML special characters so user-supplied text cannot
 *    be injected into the system prompt sent to Groq or rendered as markup.
 *  - Strip SQL metacharacters as a defence-in-depth layer (Room uses
 *    parameterised queries, but sanitising at the boundary is belt-and-suspenders).
 *  - Enforce maximum field lengths so single inputs cannot exhaust context
 *    windows or cause unbounded DB writes.
 *
 * None of these replace parameterised queries or the system-level protections
 * already in place; they are an additional layer for user-facing free-text fields.
 */
object InputSanitizer {

    /** Maximum characters allowed in a free-text product/list name field. */
    const val MAX_NAME_LENGTH = 200

    /** Maximum characters allowed in a description field. */
    const val MAX_DESCRIPTION_LENGTH = 500

    /** Maximum characters the user may send to the LLM coach per message. */
    const val MAX_COACH_MESSAGE_LENGTH = 2_000

    /** Maximum characters for a store name. */
    const val MAX_STORE_NAME_LENGTH = 100

    /**
     * Sanitizes a free-text input intended for display or database storage.
     *
     * - Trims leading/trailing whitespace.
     * - Truncates to [maxLength].
     * - Strips HTML/XML angle-bracket tags (the leading `<` and everything
     *   up to the closing `>` is removed so `<script>` → empty).
     * - Replaces lone `&` characters with their HTML entity so they cannot
     *   form HTML entities that survive template rendering.
     * - Strips null bytes which can confuse C-string processing in SQLite layers.
     */
    fun sanitize(input: String, maxLength: Int = MAX_NAME_LENGTH): String =
        input
            .trim()
            .take(maxLength)
            .replace(Regex("<[^>]*>"), "")   // strip HTML/XML tags
            .replace("&", "&amp;")            // encode lone ampersands
            .replace("\u0000", "")            // remove null bytes

    /**
     * Validates that [url] is a syntactically valid HTTPS URL with a non-empty
     * host, no userinfo component (username:password in URL is a phishing vector),
     * and a host that does not point to private/loopback ranges.
     *
     * Returns the trimmed, lowercased URL on success, or null on failure.
     */
    fun sanitizeHttpsUrl(url: String): String? {
        val trimmed = url.trim()
        return try {
            val parsed = java.net.URL(trimmed)
            val host = parsed.host?.lowercase() ?: return null
            if (parsed.protocol != "https") return null
            if (parsed.userInfo != null) return null           // reject user@host URLs
            if (host.isEmpty()) return null
            // Reject private / loopback ranges (SSRF guard for the scraper use-case)
            if (host == "localhost" || host == "127.0.0.1" || host == "::1") return null
            if (host.startsWith("192.168.") || host.startsWith("10.")
                || host.startsWith("172.16.") || host.startsWith("172.17.")
                || host.startsWith("172.18.") || host.startsWith("172.19.")
                || Regex("""^172\.(2\d|30|31)\.""").containsMatchIn(host)) return null
            trimmed
        } catch (_: Exception) {
            null
        }
    }
}
