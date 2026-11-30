package com.example.tools.htmlpreviewer

/**
 * Non-destructive pre-render HTML normalizer applied off the Main Thread (Dispatchers.Default)
 * right before handing HTML to the preview WebView. Never mutates editor text.
 *
 * All patterns are bounded linear scans with zero nested quantifiers so even 10,000+ line
 * documents normalize in milliseconds without backtracking risk.
 */
object HtmlPreviewNormalizer {

    private const val REFERRER_META_TAG = """<meta name="referrer" content="no-referrer">"""

    // Bounded whitespace quantifiers prevent any catastrophic backtracking on malformed inputs
    private val PROTOCOL_RELATIVE_ATTR_REGEX = Regex(
        pattern = """(\b(?:src|href|poster|action)\s{0,8}=\s{0,8}["'])//""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val PROTOCOL_RELATIVE_CSS_URL_REGEX = Regex(
        pattern = """(\burl\(\s{0,8}["']?)//""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val PROTOCOL_RELATIVE_IMPORT_REGEX = Regex(
        pattern = """(@import\s{1,8}["'])//""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val EXISTING_REFERRER_META_REGEX = Regex(
        pattern = """<meta\b[^>]{0,256}\bname\s{0,4}=\s{0,4}["']referrer["'][^>]{0,256}>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val HEAD_OPEN_REGEX = Regex(
        pattern = """<head\b[^>]{0,128}>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val HTML_OPEN_REGEX = Regex(
        pattern = """<html\b[^>]{0,256}>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun normalizeForPreview(rawHtml: String): String {
        if (rawHtml.isBlank()) return rawHtml

        var normalized = if (rawHtml.contains("//")) {
            rawHtml
                .replace(PROTOCOL_RELATIVE_ATTR_REGEX, "$1https://")
                .replace(PROTOCOL_RELATIVE_CSS_URL_REGEX, "$1https://")
                .replace(PROTOCOL_RELATIVE_IMPORT_REGEX, "$1https://")
        } else {
            rawHtml
        }

        // Only inspect the head/prefix region (first 8KB) for existing referrer meta to keep O(1) on huge files
        val headerSlice = if (normalized.length > 8192) normalized.substring(0, 8192) else normalized
        if (!EXISTING_REFERRER_META_REGEX.containsMatchIn(headerSlice)) {
            normalized = injectReferrerMeta(normalized, headerSlice)
        }

        return normalized
    }

    private fun injectReferrerMeta(html: String, headerSlice: String): String {
        val headMatch = HEAD_OPEN_REGEX.find(headerSlice)
        if (headMatch != null) {
            val insertPos = headMatch.range.last + 1
            return buildString(html.length + REFERRER_META_TAG.length + 1) {
                append(html, 0, insertPos)
                append('\n')
                append(REFERRER_META_TAG)
                append(html, insertPos, html.length)
            }
        }

        val htmlMatch = HTML_OPEN_REGEX.find(headerSlice)
        if (htmlMatch != null) {
            val insertPos = htmlMatch.range.last + 1
            val injectedHead = "\n<head>$REFERRER_META_TAG</head>"
            return buildString(html.length + injectedHead.length) {
                append(html, 0, insertPos)
                append(injectedHead)
                append(html, insertPos, html.length)
            }
        }

        return "$REFERRER_META_TAG\n$html"
    }
}
