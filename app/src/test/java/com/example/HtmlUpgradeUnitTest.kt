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
                .hero { background-image: url(//images.unsplash.com/photo-1); width: 100%; color: #111111; }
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
        assertTrue(result.contains("width: 100%; color: #111111;"))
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
    fun normalizerAndFastModeThresholdHandle10000LinesSafely() {
        val hugeHtml = buildString(500_000) {
            appendLine("<!DOCTYPE html><html><head><style>")
            repeat(2000) { idx ->
                appendLine(".row-$idx { width: 100%; color: #111111; }")
            }
            appendLine("</style></head><body>")
            repeat(8000) { idx ->
                appendLine("""<div class="row-$idx"><img src="//cdn.example.com/$idx.png" /></div>""")
            }
            appendLine("</body></html>")
        }

        assertTrue(hugeHtml.length > HtmlCssJsHighlighter.FAST_MODE_CHAR_THRESHOLD)
        val normalized = HtmlPreviewNormalizer.normalizeForPreview(hugeHtml)
        assertTrue(normalized.contains("""<meta name="referrer" content="no-referrer">"""))
        assertTrue(normalized.contains("""https://cdn.example.com/7999.png"""))
        assertFalse(normalized.contains("""src="//cdn.example.com/"""))
    }
}
