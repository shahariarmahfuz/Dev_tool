package com.example

import com.example.tools.htmlpreviewer.DarkSyntaxColors
import com.example.tools.htmlpreviewer.HtmlCssJsHighlighter
import com.example.tools.htmlpreviewer.HtmlPreviewNormalizer
import com.example.tools.htmlpreviewer.LightSyntaxColors
import com.example.tools.htmlpreviewer.SampleHtml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlUpgradeUnitTest {

    @Test
    fun normalizerUpgradesProtocolRelativeUrlsAndInjectsReferrerMeta() {
        val input = """
            <!DOCTYPE html>
            <html>
            <head>
              <link href="//fonts.googleapis.com/css2?family=Inter" rel="stylesheet" />
              <style>
                @import "//cdn.example.com/reset.css";
                .hero { background-image: url(//images.unsplash.com/photo-1); }
              </style>
            </head>
            <body>
              <img src="//cdn.example.com/pic.jpg" />
            </body>
            </html>
        """.trimIndent()

        val result = HtmlPreviewNormalizer.normalizeForPreview(input)

        assertTrue(result.contains("""href="https://fonts.googleapis.com/css2?family=Inter""""))
        assertTrue(result.contains("""src="https://cdn.example.com/pic.jpg""""))
        assertTrue(result.contains("""url(https://images.unsplash.com/photo-1)"""))
        assertTrue(result.contains("""@import "https://cdn.example.com/reset.css";"""))
        assertTrue(result.contains("""<meta name="referrer" content="no-referrer">"""))
    }

    @Test
    fun normalizerDoesNotDuplicateExistingReferrerMeta() {
        val input = """<html><head><meta name="referrer" content="origin"></head><body>Hi</body></html>"""
        val result = HtmlPreviewNormalizer.normalizeForPreview(input)
        assertEquals(input, result)
    }

    @Test
    fun normalizerHandlesHtmlFragmentWithoutHead() {
        val input = """<img src="//picsum.photos/400/300" />"""
        val result = HtmlPreviewNormalizer.normalizeForPreview(input)
        assertTrue(result.startsWith("""<meta name="referrer" content="no-referrer">"""))
        assertTrue(result.contains("""src="https://picsum.photos/400/300""""))
    }

    @Test
    fun highlighterTokenizesHtmlEmbeddedCssAndJsCleanly() {
        val sample = SampleHtml.DEFAULT_RESPONSIVE_PAGE
        val light = HtmlCssJsHighlighter.highlight(sample, LightSyntaxColors)
        val dark = HtmlCssJsHighlighter.highlight(sample, DarkSyntaxColors)

        assertEquals(sample, light.text)
        assertEquals(sample, dark.text)
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.htmlTag })
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.htmlAttribute })
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.stringValue })
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.cssProperty })
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.cssAtRule })
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.jsKeyword })
        assertTrue(light.spanStyles.any { it.item.color == LightSyntaxColors.comment })
        assertFalse(dark.spanStyles.isEmpty())
    }

    @Test
    fun highlighterHandles600PlusLinesQuickly() {
        val bigHtml = buildString {
            appendLine("<!DOCTYPE html><html><head><style>")
            repeat(200) { idx ->
                appendLine(".card-$idx { padding: ${idx}px; color: #111111; }")
            }
            appendLine("</style></head><body>")
            repeat(300) { idx ->
                appendLine("""<div class="card-$idx" data-id="$idx">Item $idx</div>""")
            }
            appendLine("<script>")
            repeat(120) { idx ->
                appendLine("const item$idx = document.getElementById('el-$idx'); // line $idx")
            }
            appendLine("</script></body></html>")
        }

        val highlighted = HtmlCssJsHighlighter.highlight(bigHtml, DarkSyntaxColors)
        assertEquals(bigHtml, highlighted.text)
        assertTrue(highlighted.spanStyles.size > 1000)
    }
}
