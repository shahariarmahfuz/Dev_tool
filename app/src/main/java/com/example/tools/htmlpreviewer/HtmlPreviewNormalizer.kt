package com.example.tools.htmlpreviewer

/**
 * Non-destructive pre-render HTML normalizer applied right before passing HTML to the preview
 * iframe (never mutating the code displayed in the user's editor).
 *
 * Guarantees reliable external online resource loading (Google Fonts, Unsplash/CDN images,
 * icon libraries, and CDN CSS/JS) under isolated `about:srcdoc` rendering.
 */
object HtmlPreviewNormalizer {

    private const val REFERRER_META_TAG = """<meta name="referrer" content="no-referrer">"""

    // Matches src="//...", href="//...", poster="//...", action="//..."
    private val PROTOCOL_RELATIVE_ATTR_REGEX = Regex(
        pattern = """(\b(?:src|href|poster|action)\s*=\s*["'])//""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Matches CSS url(//...), url("//..."), url('//...')
    private val PROTOCOL_RELATIVE_CSS_URL_REGEX = Regex(
        pattern = """(\burl\(\s*["']?)//""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Matches CSS @import "//..." or @import '//...'
    private val PROTOCOL_RELATIVE_IMPORT_REGEX = Regex(
        pattern = """(@import\s+["'])//""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Detects if user HTML already declares a referrer meta tag
    private val EXISTING_REFERRER_META_REGEX = Regex(
        pattern = """<meta\b[^>]*\bname\s*=\s*["']referrer["'][^>]*>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Matches opening <head> tag (with optional attributes)
    private val HEAD_OPEN_REGEX = Regex(
        pattern = """<head\b[^>]*>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    // Matches opening <html> tag (with optional attributes)
    private val HTML_OPEN_REGEX = Regex(
        pattern = """<html\b[^>]*>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun normalizeForPreview(rawHtml: String): String {
        if (rawHtml.isBlank()) return rawHtml

        var normalized = rawHtml
            .replace(PROTOCOL_RELATIVE_ATTR_REGEX, "$1https://")
            .replace(PROTOCOL_RELATIVE_CSS_URL_REGEX, "$1https://")
            .replace(PROTOCOL_RELATIVE_IMPORT_REGEX, "$1https://")

        if (!EXISTING_REFERRER_META_REGEX.containsMatchIn(normalized)) {
            normalized = injectReferrerMeta(normalized)
        }

        return normalized
    }

    private fun injectReferrerMeta(html: String): String {
        val headMatch = HEAD_OPEN_REGEX.find(html)
        if (headMatch != null) {
            val insertPos = headMatch.range.last + 1
            return buildString(html.length + REFERRER_META_TAG.length + 1) {
                append(html, 0, insertPos)
                append('\n')
                append(REFERRER_META_TAG)
                append(html, insertPos, html.length)
            }
        }

        val htmlMatch = HTML_OPEN_REGEX.find(html)
        if (htmlMatch != null) {
            val insertPos = htmlMatch.range.last + 1
            val injectedHead = "\n<head>$REFERRER_META_TAG</head>"
            return buildString(html.length + injectedHead.length) {
                append(html, 0, insertPos)
                append(injectedHead)
                append(html, insertPos, html.length)
            }
        }

        // Plain HTML snippet without <html>/<head>
        return "$REFERRER_META_TAG\n$html"
    }
}
