package com.example.tools.htmlpreviewer

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

@Immutable
data class SyntaxColorScheme(
    val plain: Color,
    val comment: Color,
    val punctuation: Color,
    val htmlTag: Color,
    val htmlAttribute: Color,
    val stringValue: Color,
    val doctypeEntity: Color,
    val cssSelector: Color,
    val cssProperty: Color,
    val cssValue: Color,
    val cssAtRule: Color,
    val jsKeyword: Color,
    val jsFunction: Color,
    val numberLiteral: Color
)

val LightSyntaxColors = SyntaxColorScheme(
    plain = Color(0xFF111111),
    comment = Color(0xFF7A7A7A),
    punctuation = Color(0xFF666666),
    htmlTag = Color(0xFF0D5C63),
    htmlAttribute = Color(0xFF8A4600),
    stringValue = Color(0xFF116329),
    doctypeEntity = Color(0xFF6E40C9),
    cssSelector = Color(0xFF5B21B6),
    cssProperty = Color(0xFF8A4600),
    cssValue = Color(0xFF0550AE),
    cssAtRule = Color(0xFFA61B4D),
    jsKeyword = Color(0xFFA61B4D),
    jsFunction = Color(0xFF0550AE),
    numberLiteral = Color(0xFF0550AE)
)

val DarkSyntaxColors = SyntaxColorScheme(
    plain = Color(0xFFF0F0F0),
    comment = Color(0xFF737373),
    punctuation = Color(0xFF8A8A8A),
    htmlTag = Color(0xFF5EEAD4),
    htmlAttribute = Color(0xFFFDBA74),
    stringValue = Color(0xFF86EFAC),
    doctypeEntity = Color(0xFFD8B4FE),
    cssSelector = Color(0xFFC4B5FD),
    cssProperty = Color(0xFFFDBA74),
    cssValue = Color(0xFF7DD3FC),
    cssAtRule = Color(0xFFF9A8D4),
    jsKeyword = Color(0xFFF9A8D4),
    jsFunction = Color(0xFF93C5FD),
    numberLiteral = Color(0xFF7DD3FC)
)

/**
 * Memoized VisualTransformation that renders syntax-highlighted HTML, embedded <style> CSS,
 * and embedded <script> JavaScript without modifying the underlying plain text buffer.
 */
class SyntaxHighlightVisualTransformation(
    private val isDarkTheme: Boolean
) : VisualTransformation {

    private var cachedText: String? = null
    private var cachedAnnotated: AnnotatedString? = null

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val highlighted = if (raw == cachedText && cachedAnnotated != null) {
            cachedAnnotated!!
        } else {
            val colors = if (isDarkTheme) DarkSyntaxColors else LightSyntaxColors
            HtmlCssJsHighlighter.highlight(raw, colors).also {
                cachedText = raw
                cachedAnnotated = it
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is SyntaxHighlightVisualTransformation && other.isDarkTheme == isDarkTheme
    }

    override fun hashCode(): Int = isDarkTheme.hashCode()
}

/**
 * Fast, single-pass O(N) HTML + embedded CSS + embedded JS syntax highlighter.
 * Produces zero string copies by constructing AnnotatedString directly from SpanStyle ranges.
 */
object HtmlCssJsHighlighter {

    private val JS_KEYWORDS = hashSetOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue",
        "debugger", "default", "delete", "do", "else", "export", "extends", "false",
        "finally", "for", "from", "function", "if", "import", "in", "instanceof",
        "let", "new", "null", "of", "return", "static", "super", "switch", "this",
        "throw", "true", "try", "typeof", "undefined", "var", "void", "while", "yield"
    )

    fun highlight(code: String, colors: SyntaxColorScheme): AnnotatedString {
        if (code.isEmpty()) return AnnotatedString("")

        val spans = ArrayList<AnnotatedString.Range<SpanStyle>>(code.length / 8 + 16)
        val styles = CompiledStyles(colors)

        var i = 0
        val n = code.length

        while (i < n) {
            val ch = code[i]
            when {
                // HTML comment <!-- ... -->
                ch == '<' && code.startsWith("<!--", i) -> {
                    val endIdx = code.indexOf("-->", i + 4)
                    val end = if (endIdx == -1) n else endIdx + 3
                    spans.add(AnnotatedString.Range(styles.comment, i, end))
                    i = end
                }

                // DOCTYPE / CDATA / Processing instructions <!...> or <?...>
                ch == '<' && i + 1 < n && (code[i + 1] == '!' || code[i + 1] == '?') -> {
                    val endIdx = code.indexOf('>', i + 2)
                    val end = if (endIdx == -1) n else endIdx + 1
                    spans.add(AnnotatedString.Range(styles.doctypeEntity, i, end))
                    i = end
                }

                // HTML opening or closing tag <tag ...> or </tag>
                ch == '<' && i + 1 < n && (code[i + 1] == '/' || code[i + 1].isLetter()) -> {
                    val tagStart = i
                    val isClosing = code[i + 1] == '/'
                    val bracketEnd = if (isClosing) i + 2 else i + 1
                    spans.add(AnnotatedString.Range(styles.punctuation, tagStart, bracketEnd))

                    var pos = bracketEnd
                    val nameStart = pos
                    while (pos < n && isTagNameChar(code[pos])) pos++
                    val tagName = code.substring(nameStart, pos).lowercase()
                    if (pos > nameStart) {
                        spans.add(AnnotatedString.Range(styles.htmlTag, nameStart, pos))
                    }

                    // Scan attributes until '>'
                    var selfClosing = false
                    while (pos < n) {
                        val c = code[pos]
                        if (c == '>') {
                            spans.add(AnnotatedString.Range(styles.punctuation, pos, pos + 1))
                            pos++
                            break
                        }
                        if (c == '/' && pos + 1 < n && code[pos + 1] == '>') {
                            selfClosing = true
                            spans.add(AnnotatedString.Range(styles.punctuation, pos, pos + 2))
                            pos += 2
                            break
                        }
                        if (c.isWhitespace()) {
                            pos++
                            continue
                        }
                        if (c == '=') {
                            spans.add(AnnotatedString.Range(styles.punctuation, pos, pos + 1))
                            pos++
                            continue
                        }
                        if (c == '"' || c == '\'') {
                            val strEnd = scanQuoted(code, pos, c)
                            spans.add(AnnotatedString.Range(styles.stringValue, pos, strEnd))
                            pos = strEnd
                            continue
                        }
                        // Attribute name
                        val attrStart = pos
                        while (pos < n && !code[pos].isWhitespace() && code[pos] != '=' && code[pos] != '>' && code[pos] != '/') {
                            pos++
                        }
                        if (pos > attrStart) {
                            spans.add(AnnotatedString.Range(styles.htmlAttribute, attrStart, pos))
                        } else {
                            pos++
                        }
                    }

                    i = pos

                    // Switch to embedded CSS or JS highlighter if entering <style> or <script>
                    if (!isClosing && !selfClosing && (tagName == "style" || tagName == "script")) {
                        val closePattern = "</$tagName"
                        val closeIdx = indexOfIgnoreCase(code, closePattern, i)
                        val blockEnd = if (closeIdx == -1) n else closeIdx
                        if (blockEnd > i) {
                            if (tagName == "style") {
                                highlightCssBlock(code, i, blockEnd, spans, styles)
                            } else {
                                highlightJsBlock(code, i, blockEnd, spans, styles)
                            }
                        }
                        i = blockEnd
                    }
                }

                // HTML character entity (&amp; &#9776; etc.)
                ch == '&' -> {
                    val semi = findEntityEnd(code, i)
                    if (semi != -1) {
                        spans.add(AnnotatedString.Range(styles.doctypeEntity, i, semi + 1))
                        i = semi + 1
                    } else {
                        i++
                    }
                }

                else -> i++
            }
        }

        return AnnotatedString(text = code, spanStyles = spans)
    }

    private fun highlightCssBlock(
        code: String,
        start: Int,
        end: Int,
        spans: MutableList<AnnotatedString.Range<SpanStyle>>,
        styles: CompiledStyles
    ) {
        var i = start
        var braceDepth = 0
        var expectValue = false

        while (i < end) {
            val c = code[i]
            when {
                // Block comment /* ... */
                c == '/' && i + 1 < end && code[i + 1] == '*' -> {
                    val close = code.indexOf("*/", i + 2)
                    val commentEnd = if (close == -1 || close + 2 > end) end else close + 2
                    spans.add(AnnotatedString.Range(styles.comment, i, commentEnd))
                    i = commentEnd
                }

                // Strings
                c == '"' || c == '\'' -> {
                    val strEnd = scanQuoted(code, i, c, end)
                    spans.add(AnnotatedString.Range(styles.stringValue, i, strEnd))
                    i = strEnd
                }

                c == '{' -> {
                    spans.add(AnnotatedString.Range(styles.punctuation, i, i + 1))
                    braceDepth++
                    expectValue = false
                    i++
                }

                c == '}' -> {
                    spans.add(AnnotatedString.Range(styles.punctuation, i, i + 1))
                    if (braceDepth > 0) braceDepth--
                    expectValue = false
                    i++
                }

                c == ':' && braceDepth > 0 && !expectValue -> {
                    spans.add(AnnotatedString.Range(styles.punctuation, i, i + 1))
                    expectValue = true
                    i++
                }

                c == ';' -> {
                    spans.add(AnnotatedString.Range(styles.punctuation, i, i + 1))
                    expectValue = false
                    i++
                }

                // At-rules (@media, @import, @keyframes)
                c == '@' -> {
                    val atStart = i
                    i++
                    while (i < end && (code[i].isLetterOrDigit() || code[i] == '-')) i++
                    spans.add(AnnotatedString.Range(styles.cssAtRule, atStart, i))
                }

                // Hex colors (#ffffff) or ID selectors (#grid)
                c == '#' -> {
                    val tokStart = i
                    i++
                    while (i < end && (code[i].isLetterOrDigit() || code[i] == '-' || code[i] == '_')) i++
                    val style = if (expectValue) styles.cssValue else styles.cssSelector
                    spans.add(AnnotatedString.Range(style, tokStart, i))
                }

                // Numbers & CSS units (1440px, 1.5rem, 100%, 0.15s)
                c.isDigit() || (c == '.' && i + 1 < end && code[i + 1].isDigit()) -> {
                    val numStart = i
                    while (i < end && (code[i].isDigit() || code[i] == '.' || code[i].isLetter() || code[i] == '%')) {
                        i++
                    }
                    spans.add(AnnotatedString.Range(styles.numberLiteral, numStart, i))
                }

                c.isWhitespace() -> i++

                c == '(' || c == ')' || c == ',' -> {
                    spans.add(AnnotatedString.Range(styles.punctuation, i, i + 1))
                    i++
                }

                // Identifiers: selectors vs properties vs values
                c.isLetter() || c == '-' || c == '_' || c == '.' || c == '*' -> {
                    val tokStart = i
                    while (i < end && isCssIdentChar(code[i])) i++
                    val style = when {
                        braceDepth == 0 -> styles.cssSelector
                        !expectValue -> {
                            // Inside @media { .selector { ... } }, look ahead to distinguish selector from property
                            if (looksLikeCssProperty(code, i, end)) styles.cssProperty else styles.cssSelector
                        }
                        else -> styles.cssValue
                    }
                    spans.add(AnnotatedString.Range(style, tokStart, i))
                }

                else -> i++
            }
        }
    }

    private fun highlightJsBlock(
        code: String,
        start: Int,
        end: Int,
        spans: MutableList<AnnotatedString.Range<SpanStyle>>,
        styles: CompiledStyles
    ) {
        var i = start
        while (i < end) {
            val c = code[i]
            when {
                // Line comment // ...
                c == '/' && i + 1 < end && code[i + 1] == '/' -> {
                    val nl = code.indexOf('\n', i + 2)
                    val commentEnd = if (nl == -1 || nl > end) end else nl
                    spans.add(AnnotatedString.Range(styles.comment, i, commentEnd))
                    i = commentEnd
                }

                // Block comment /* ... */
                c == '/' && i + 1 < end && code[i + 1] == '*' -> {
                    val close = code.indexOf("*/", i + 2)
                    val commentEnd = if (close == -1 || close + 2 > end) end else close + 2
                    spans.add(AnnotatedString.Range(styles.comment, i, commentEnd))
                    i = commentEnd
                }

                // String & template literals
                c == '"' || c == '\'' || c == '`' -> {
                    val strEnd = scanQuoted(code, i, c, end)
                    spans.add(AnnotatedString.Range(styles.stringValue, i, strEnd))
                    i = strEnd
                }

                // Numeric literals
                c.isDigit() -> {
                    val numStart = i
                    while (i < end && (code[i].isLetterOrDigit() || code[i] == '.' || code[i] == '_')) {
                        i++
                    }
                    spans.add(AnnotatedString.Range(styles.numberLiteral, numStart, i))
                }

                // Identifiers, keywords, and function calls
                c.isLetter() || c == '_' || c == '$' -> {
                    val idStart = i
                    while (i < end && (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '$')) {
                        i++
                    }
                    val word = code.substring(idStart, i)
                    when {
                        word in JS_KEYWORDS -> spans.add(AnnotatedString.Range(styles.jsKeyword, idStart, i))
                        nextNonWhitespaceChar(code, i, end) == '(' -> {
                            spans.add(AnnotatedString.Range(styles.jsFunction, idStart, i))
                        }
                    }
                }

                c == '{' || c == '}' || c == '(' || c == ')' || c == '[' || c == ']' || c == ';' -> {
                    spans.add(AnnotatedString.Range(styles.punctuation, i, i + 1))
                    i++
                }

                else -> i++
            }
        }
    }

    private fun looksLikeCssProperty(code: String, afterIdent: Int, end: Int): Boolean {
        var pos = afterIdent
        while (pos < end && code[pos].isWhitespace()) pos++
        if (pos >= end || code[pos] != ':') return false
        // Pseudo-selectors like :hover or ::before are followed by '{' before ';'
        if (pos + 1 < end && code[pos + 1] == ':') return false
        var scan = pos + 1
        while (scan < end) {
            val ch = code[scan]
            if (ch == ';') return true
            if (ch == '{') return false
            if (ch == '}') return true
            scan++
        }
        return true
    }

    private fun nextNonWhitespaceChar(code: String, from: Int, end: Int): Char? {
        var pos = from
        while (pos < end && code[pos].isWhitespace()) pos++
        return if (pos < end) code[pos] else null
    }

    private fun scanQuoted(code: String, start: Int, quote: Char, limit: Int = code.length): Int {
        var pos = start + 1
        while (pos < limit) {
            val ch = code[pos]
            if (ch == '\\' && pos + 1 < limit) {
                pos += 2
                continue
            }
            if (ch == quote) return pos + 1
            pos++
        }
        return limit
    }

    private fun findEntityEnd(code: String, ampIndex: Int): Int {
        val maxEnd = (ampIndex + 12).coerceAtMost(code.length)
        for (idx in (ampIndex + 1) until maxEnd) {
            val ch = code[idx]
            if (ch == ';') return if (idx > ampIndex + 1) idx else -1
            if (!(ch.isLetterOrDigit() || ch == '#')) return -1
        }
        return -1
    }

    private fun indexOfIgnoreCase(source: String, target: String, startIndex: Int): Int {
        val maxStart = source.length - target.length
        for (i in startIndex..maxStart) {
            if (source.regionMatches(i, target, 0, target.length, ignoreCase = true)) {
                return i
            }
        }
        return -1
    }

    private fun isTagNameChar(c: Char): Boolean =
        c.isLetterOrDigit() || c == '-' || c == '_' || c == ':'

    private fun isCssIdentChar(c: Char): Boolean =
        c.isLetterOrDigit() || c == '-' || c == '_' || c == '.' || c == '*'

    private class CompiledStyles(colors: SyntaxColorScheme) {
        val comment = SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic)
        val punctuation = SpanStyle(color = colors.punctuation)
        val htmlTag = SpanStyle(color = colors.htmlTag, fontWeight = FontWeight.SemiBold)
        val htmlAttribute = SpanStyle(color = colors.htmlAttribute)
        val stringValue = SpanStyle(color = colors.stringValue)
        val doctypeEntity = SpanStyle(color = colors.doctypeEntity)
        val cssSelector = SpanStyle(color = colors.cssSelector, fontWeight = FontWeight.Medium)
        val cssProperty = SpanStyle(color = colors.cssProperty)
        val cssValue = SpanStyle(color = colors.cssValue)
        val cssAtRule = SpanStyle(color = colors.cssAtRule, fontWeight = FontWeight.SemiBold)
        val jsKeyword = SpanStyle(color = colors.jsKeyword, fontWeight = FontWeight.SemiBold)
        val jsFunction = SpanStyle(color = colors.jsFunction)
        val numberLiteral = SpanStyle(color = colors.numberLiteral)
    }
}
