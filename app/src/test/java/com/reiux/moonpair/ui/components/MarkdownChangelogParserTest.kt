package com.reiux.moonpair.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownChangelogParserTest {

    @Test
    fun parseBlocks_handlesGitHubReleaseMarkdown() {
        val md = """
            ## What's New
            - Added **Airoha PEQ** for `MOONDROP The Garden`
              - Supports 44.1 / 48 / 96 / 192 kHz
            1. First improvement
            2. Second improvement

            > Note: Firmware checks stay read-only.

            ---

            ```
            ./gradlew assembleRelease
            ```

            See [GitHub Releases](https://github.com/Reiux/MoonPair/releases).
        """.trimIndent()

        val blocks = MarkdownChangelogParser.parseBlocks(md)
        assertEquals(
            listOf(
                MarkdownChangelogParser.Block.Heading(2, "What's New"),
                MarkdownChangelogParser.Block.BulletItem("Added **Airoha PEQ** for `MOONDROP The Garden`", indentLevel = 0),
                MarkdownChangelogParser.Block.BulletItem("Supports 44.1 / 48 / 96 / 192 kHz", indentLevel = 1),
                MarkdownChangelogParser.Block.NumberedItem("1", "First improvement"),
                MarkdownChangelogParser.Block.NumberedItem("2", "Second improvement"),
                MarkdownChangelogParser.Block.Quote("Note: Firmware checks stay read-only."),
                MarkdownChangelogParser.Block.Divider,
                MarkdownChangelogParser.Block.CodeBlock("./gradlew assembleRelease"),
                MarkdownChangelogParser.Block.Paragraph("See [GitHub Releases](https://github.com/Reiux/MoonPair/releases)."),
            ),
            blocks,
        )
    }

    @Test
    fun parseInline_parsesBoldItalicStrikeCodeAndSafeLinksOnly() {
        val tokens = MarkdownChangelogParser.parseInline(
            "Fixed **bold**, *italic*, ~~old~~, `PEQ_V3`, and [Release](https://github.com/Reiux/MoonPair) plus [bad](javascript:alert(1))",
        )
        assertTrue(tokens.contains(MarkdownChangelogParser.InlineToken.Bold("bold")))
        assertTrue(tokens.contains(MarkdownChangelogParser.InlineToken.Italic("italic")))
        assertTrue(tokens.contains(MarkdownChangelogParser.InlineToken.Strike("old")))
        assertTrue(tokens.contains(MarkdownChangelogParser.InlineToken.Code("PEQ_V3")))
        assertTrue(tokens.contains(MarkdownChangelogParser.InlineToken.Link("Release", "https://github.com/Reiux/MoonPair")))
        // Unsafe javascript: scheme must be stripped to plain text, never a Link token
        assertFalse(tokens.any { it is MarkdownChangelogParser.InlineToken.Link && it.url.startsWith("javascript:") })
        assertTrue(tokens.contains(MarkdownChangelogParser.InlineToken.Text("bad")))
    }

    @Test
    fun parseInline_doesNotSplitSnakeCaseIdentifiersIntoItalics() {
        val tokens = MarkdownChangelogParser.parseInline("Updated foo_bar_baz flag")
        assertEquals(listOf(MarkdownChangelogParser.InlineToken.Text("Updated foo_bar_baz flag")), tokens)
    }

    @Test
    fun isSafeWebUrl_blocksHttpAndExternalHosts() {
        assertTrue(MarkdownChangelogParser.isSafeWebUrl("https://github.com/Reiux/MoonPair/releases/tag/v1.0.0"))
        assertFalse(MarkdownChangelogParser.isSafeWebUrl("http://github.com/Reiux/MoonPair"))
        assertFalse(MarkdownChangelogParser.isSafeWebUrl("https://evil.example.com/payload.apk"))
        assertFalse(MarkdownChangelogParser.isSafeWebUrl("javascript:alert(1)"))
    }

    @Test
    fun parseInline_handlesPathologicalUnmatchedDelimitersLinearly() {
        val pathological = "[".repeat(40_000) + "*".repeat(10_000)
        val startMs = System.currentTimeMillis()
        val tokens = MarkdownChangelogParser.parseInline(pathological)
        val elapsedMs = System.currentTimeMillis() - startMs
        assertTrue("Expected linear parse (< 500ms), took ${elapsedMs}ms", elapsedMs < 500L)
        assertTrue(tokens.isNotEmpty())
    }
}
