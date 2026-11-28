package com.reiux.moonpair.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reiux.moonpair.prefs.AppThemeStyle
import com.reiux.moonpair.ui.theme.DotoDisplayFamily
import com.reiux.moonpair.ui.theme.JetBrainsMonoFamily
import com.reiux.moonpair.ui.theme.MoondropDesign

/**
 * Lightweight, zero-dependency GitHub Release Markdown parser used for changelog previews.
 * Pure Kotlin so it is fully unit-testable on the JVM without Android dependencies.
 */
internal object MarkdownChangelogParser {

    sealed interface Block {
        data class Heading(val level: Int, val text: String) : Block
        data class BulletItem(val text: String, val indentLevel: Int = 0) : Block
        data class NumberedItem(val number: String, val text: String) : Block
        data class Quote(val text: String) : Block
        data class CodeBlock(val code: String) : Block
        data object Divider : Block
        data class Paragraph(val text: String) : Block
    }

    sealed interface InlineToken {
        data class Text(val text: String) : InlineToken
        data class Bold(val text: String) : InlineToken
        data class Italic(val text: String) : InlineToken
        data class Strike(val text: String) : InlineToken
        data class Code(val text: String) : InlineToken
        data class Link(val label: String, val url: String) : InlineToken
    }

    private const val MAX_MARKDOWN_CHARS = 32_768
    private const val MAX_BLOCKS = 200
    private val ALLOWED_LINK_HOSTS = setOf("github.com", "www.github.com")

    private val HEADING_REGEX = Regex("""^(#{1,6})\s+(.+?)\s*#*$""")
    private val BULLET_REGEX = Regex("""^(\s*)[-*+•]\s+(.+)$""")
    private val NUMBERED_REGEX = Regex("""^\s*(\d+)\.\s+(.+)$""")
    private val DIVIDER_REGEX = Regex("""^\s*(?:---+|\*\*\*+|___+)\s*$""")
    private val QUOTE_REGEX = Regex("""^\s*>\s?(.*)$""")

    fun isSafeWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
        return try {
            val uri = java.net.URI(trimmed).normalize()
            val scheme = uri.scheme?.lowercase(java.util.Locale.US) ?: return false
            val host = uri.host?.lowercase(java.util.Locale.US) ?: return false
            scheme == "https" && uri.userInfo == null && host in ALLOWED_LINK_HOSTS
        } catch (_: Throwable) {
            false
        }
    }

    fun parseBlocks(raw: String): List<Block> {
        if (raw.isBlank()) return emptyList()
        val bounded = if (raw.length > MAX_MARKDOWN_CHARS) raw.substring(0, MAX_MARKDOWN_CHARS) else raw
        val normalized = bounded.replace("\r\n", "\n").replace('\r', '\n')
        val lines = normalized.split('\n')
        val blocks = mutableListOf<Block>()
        val paragraphBuf = StringBuilder()
        var i = 0

        fun flushParagraph() {
            val text = paragraphBuf.toString().trim()
            if (text.isNotEmpty() && blocks.size < MAX_BLOCKS) {
                blocks.add(Block.Paragraph(text))
            }
            paragraphBuf.setLength(0)
        }

        while (i < lines.size && blocks.size < MAX_BLOCKS) {
            val line = lines[i]
            val trimmed = line.trim()

            // Fenced code block ```...```
            if (trimmed.startsWith("```")) {
                flushParagraph()
                val codeBuf = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    if (codeBuf.isNotEmpty()) codeBuf.append('\n')
                    codeBuf.append(lines[i])
                    i++
                }
                if (codeBuf.isNotEmpty()) {
                    blocks.add(Block.CodeBlock(codeBuf.toString()))
                }
                i++
                continue
            }

            if (trimmed.isEmpty()) {
                flushParagraph()
                i++
                continue
            }

            if (DIVIDER_REGEX.matches(line)) {
                flushParagraph()
                blocks.add(Block.Divider)
                i++
                continue
            }

            val headingMatch = HEADING_REGEX.matchEntire(trimmed)
            if (headingMatch != null) {
                flushParagraph()
                blocks.add(
                    Block.Heading(
                        level = headingMatch.groupValues[1].length.coerceIn(1, 6),
                        text = headingMatch.groupValues[2].trim(),
                    ),
                )
                i++
                continue
            }

            val bulletMatch = BULLET_REGEX.matchEntire(line)
            if (bulletMatch != null) {
                flushParagraph()
                val spaces = bulletMatch.groupValues[1].replace("\t", "  ").length
                val indent = (spaces / 2).coerceIn(0, 3)
                blocks.add(Block.BulletItem(text = bulletMatch.groupValues[2].trim(), indentLevel = indent))
                i++
                continue
            }

            val numberedMatch = NUMBERED_REGEX.matchEntire(line)
            if (numberedMatch != null) {
                flushParagraph()
                blocks.add(
                    Block.NumberedItem(
                        number = numberedMatch.groupValues[1],
                        text = numberedMatch.groupValues[2].trim(),
                    ),
                )
                i++
                continue
            }

            val quoteMatch = QUOTE_REGEX.matchEntire(line)
            if (quoteMatch != null) {
                flushParagraph()
                val quoteBuf = StringBuilder(quoteMatch.groupValues[1].trim())
                while (i + 1 < lines.size) {
                    val nextQuote = QUOTE_REGEX.matchEntire(lines[i + 1]) ?: break
                    val nextText = nextQuote.groupValues[1].trim()
                    if (nextText.isNotEmpty()) {
                        if (quoteBuf.isNotEmpty()) quoteBuf.append('\n')
                        quoteBuf.append(nextText)
                    }
                    i++
                }
                if (quoteBuf.isNotEmpty()) {
                    blocks.add(Block.Quote(quoteBuf.toString()))
                }
                i++
                continue
            }

            if (paragraphBuf.isNotEmpty()) paragraphBuf.append(' ')
            paragraphBuf.append(trimmed)
            i++
        }
        flushParagraph()
        return blocks
    }

    fun parseInline(text: String): List<InlineToken> {
        if (text.isEmpty()) return emptyList()
        val bounded = if (text.length > MAX_MARKDOWN_CHARS) text.substring(0, MAX_MARKDOWN_CHARS) else text
        val tokens = mutableListOf<InlineToken>()
        val plainBuf = StringBuilder()
        var i = 0
        val len = bounded.length

        // Track failed delimiter searches so pathological inputs remain O(N) worst case.
        var noBacktickAfter = Int.MAX_VALUE
        var noCloseBracketAfter = Int.MAX_VALUE
        var noCloseParenAfter = Int.MAX_VALUE
        var noDoubleStarAfter = Int.MAX_VALUE
        var noDoubleUnderAfter = Int.MAX_VALUE
        var noDoubleTildeAfter = Int.MAX_VALUE
        var noSingleStarAfter = Int.MAX_VALUE
        var noSingleUnderAfter = Int.MAX_VALUE

        fun flushPlain() {
            if (plainBuf.isNotEmpty()) {
                tokens.add(InlineToken.Text(plainBuf.toString()))
                plainBuf.setLength(0)
            }
        }

        while (i < len) {
            val ch = bounded[i]

            // Inline code: `...`
            if (ch == '`' && i < noBacktickAfter) {
                val end = bounded.indexOf('`', i + 1)
                if (end > i + 1) {
                    flushPlain()
                    tokens.add(InlineToken.Code(bounded.substring(i + 1, end)))
                    i = end + 1
                    continue
                } else if (end < 0) {
                    noBacktickAfter = i
                }
            }

            // Markdown link: [label](url)
            if (ch == '[' && i < noCloseBracketAfter && i < noCloseParenAfter) {
                val closeBracket = bounded.indexOf(']', i + 1)
                if (closeBracket < 0) {
                    noCloseBracketAfter = i
                } else if (closeBracket > i + 1 && closeBracket + 1 < len && bounded[closeBracket + 1] == '(') {
                    val closeParen = bounded.indexOf(')', closeBracket + 2)
                    if (closeParen < 0) {
                        noCloseParenAfter = i
                    } else if (closeParen > closeBracket + 2) {
                        val label = bounded.substring(i + 1, closeBracket)
                        val url = bounded.substring(closeBracket + 2, closeParen).trim()
                        if (isSafeWebUrl(url)) {
                            flushPlain()
                            tokens.add(InlineToken.Link(label = label, url = url))
                            i = closeParen + 1
                            continue
                        } else {
                            flushPlain()
                            tokens.add(InlineToken.Text(label))
                            i = closeParen + 1
                            continue
                        }
                    }
                } else {
                    // No '](' directly at this bracket; avoid rescanning the same unlinked span quadratically
                    val nextLinkOpen = bounded.indexOf("](", i + 1)
                    if (nextLinkOpen < 0) {
                        noCloseBracketAfter = i
                    }
                }
            }

            // Bold: **...** or __...__
            if ((ch == '*' || ch == '_') && i + 1 < len && bounded[i + 1] == ch) {
                val limit = if (ch == '*') noDoubleStarAfter else noDoubleUnderAfter
                if (i < limit) {
                    val delim = if (ch == '*') "**" else "__"
                    val end = bounded.indexOf(delim, i + 2)
                    if (end > i + 2) {
                        flushPlain()
                        tokens.add(InlineToken.Bold(bounded.substring(i + 2, end)))
                        i = end + 2
                        continue
                    } else if (end < 0) {
                        if (ch == '*') noDoubleStarAfter = i else noDoubleUnderAfter = i
                    }
                }
            }

            // Strikethrough: ~~...~~
            if (ch == '~' && i + 1 < len && bounded[i + 1] == '~' && i < noDoubleTildeAfter) {
                val end = bounded.indexOf("~~", i + 2)
                if (end > i + 2) {
                    flushPlain()
                    tokens.add(InlineToken.Strike(bounded.substring(i + 2, end)))
                    i = end + 2
                    continue
                } else if (end < 0) {
                    noDoubleTildeAfter = i
                }
            }

            // Italic: *...* or _..._ (avoid splitting snake_case words for '_')
            if (ch == '*' || (ch == '_' && (i == 0 || !bounded[i - 1].isLetterOrDigit()))) {
                val limit = if (ch == '*') noSingleStarAfter else noSingleUnderAfter
                if (i < limit) {
                    val end = bounded.indexOf(ch, i + 1)
                    if (end < 0) {
                        if (ch == '*') noSingleStarAfter = i else noSingleUnderAfter = i
                    } else {
                        val validEnd = end > i + 1 && (ch == '*' || end + 1 == len || !bounded[end + 1].isLetterOrDigit())
                        if (validEnd) {
                            flushPlain()
                            tokens.add(InlineToken.Italic(bounded.substring(i + 1, end)))
                            i = end + 1
                            continue
                        }
                    }
                }
            }

            plainBuf.append(ch)
            i++
        }
        flushPlain()
        return tokens
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MarkdownChangelogText(
    markdown: String,
    modifier: Modifier = Modifier,
    onOpenUrl: ((String) -> Unit)? = null,
) {
    val style = MoondropDesign.style
    val tokens = MoondropDesign.tokens
    val isExpressive = style == AppThemeStyle.EXPRESSIVE
    val isMonolith = style == AppThemeStyle.MONOLITH
    val blocks = remember(markdown) { MarkdownChangelogParser.parseBlocks(markdown) }

    val primaryColor = if (isExpressive) MaterialTheme.colorScheme.onSurface else tokens.fgPrimary
    val secondaryColor = if (isExpressive) MaterialTheme.colorScheme.onSurfaceVariant else tokens.fgSecondary
    val accentColor = if (isExpressive) MaterialTheme.colorScheme.primary else tokens.accent
    val codeBg = if (isExpressive) MaterialTheme.colorScheme.surfaceContainerHighest else tokens.track
    val dividerColor = if (isExpressive) MaterialTheme.colorScheme.outlineVariant else tokens.divider

    val bodyStyle = MaterialTheme.typography.bodySmall.copy(
        lineHeight = 19.sp,
        fontFamily = if (isMonolith) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
    )

    fun buildInlineAnnotated(
        rawText: String,
        baseColor: Color,
        uppercaseDisplay: Boolean = false,
    ): AnnotatedString = buildAnnotatedString {
        val inlineTokens = MarkdownChangelogParser.parseInline(rawText)
        fun display(s: String): String = if (uppercaseDisplay) s.uppercase() else s
        for (tok in inlineTokens) {
            when (tok) {
                is MarkdownChangelogParser.InlineToken.Text -> {
                    withStyle(SpanStyle(color = baseColor)) { append(display(tok.text)) }
                }
                is MarkdownChangelogParser.InlineToken.Bold -> {
                    withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                        append(display(tok.text))
                    }
                }
                is MarkdownChangelogParser.InlineToken.Italic -> {
                    withStyle(SpanStyle(color = baseColor, fontStyle = FontStyle.Italic)) {
                        append(display(tok.text))
                    }
                }
                is MarkdownChangelogParser.InlineToken.Strike -> {
                    withStyle(SpanStyle(color = baseColor.copy(alpha = 0.7f), textDecoration = TextDecoration.LineThrough)) {
                        append(display(tok.text))
                    }
                }
                is MarkdownChangelogParser.InlineToken.Code -> {
                    withStyle(
                        SpanStyle(
                            color = primaryColor,
                            background = codeBg,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                        ),
                    ) {
                        append(" ${display(tok.text)} ")
                    }
                }
                is MarkdownChangelogParser.InlineToken.Link -> {
                    val linkStyles = TextLinkStyles(
                        style = SpanStyle(
                            color = accentColor,
                            fontWeight = FontWeight.Medium,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                    val annotation = LinkAnnotation.Url(
                        url = tok.url,
                        styles = linkStyles,
                        linkInteractionListener = onOpenUrl?.let { opener ->
                            { opener(tok.url) }
                        },
                    )
                    withLink(annotation) {
                        append(display(tok.label))
                    }
                }
            }
        }
    }

    val renderedInlineBlocks = remember(blocks, primaryColor, secondaryColor, accentColor, codeBg, isMonolith, onOpenUrl) {
        blocks.map { block ->
            when (block) {
                is MarkdownChangelogParser.Block.Heading ->
                    buildInlineAnnotated(block.text, primaryColor, uppercaseDisplay = isMonolith)
                is MarkdownChangelogParser.Block.BulletItem ->
                    buildInlineAnnotated(block.text, secondaryColor)
                is MarkdownChangelogParser.Block.NumberedItem ->
                    buildInlineAnnotated(block.text, secondaryColor)
                is MarkdownChangelogParser.Block.Quote ->
                    buildInlineAnnotated(block.text, secondaryColor)
                is MarkdownChangelogParser.Block.Paragraph ->
                    buildInlineAnnotated(block.text, secondaryColor)
                else -> null
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is MarkdownChangelogParser.Block.Heading -> {
                    if (idx > 0) Spacer(modifier = Modifier.height(2.dp))
                    val headingStyle = when {
                        isMonolith -> MaterialTheme.typography.titleSmall.copy(
                            fontFamily = if (block.level <= 2) DotoDisplayFamily else JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        )
                        isExpressive && block.level <= 2 -> MaterialTheme.typography.titleSmallEmphasized
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = renderedInlineBlocks[idx] ?: AnnotatedString(block.text),
                        style = headingStyle,
                        color = primaryColor,
                    )
                }

                is MarkdownChangelogParser.Block.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = if (block.indentLevel > 0) "◦" else "•",
                            style = bodyStyle.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                        )
                        Text(
                            text = renderedInlineBlocks[idx] ?: AnnotatedString(block.text),
                            style = bodyStyle,
                            color = secondaryColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownChangelogParser.Block.NumberedItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = bodyStyle.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = JetBrainsMonoFamily,
                            ),
                            color = accentColor,
                        )
                        Text(
                            text = renderedInlineBlocks[idx] ?: AnnotatedString(block.text),
                            style = bodyStyle,
                            color = secondaryColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownChangelogParser.Block.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(8.dp))
                            .background(codeBg.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentColor),
                        )
                        Text(
                            text = renderedInlineBlocks[idx] ?: AnnotatedString(block.text),
                            style = bodyStyle,
                            color = secondaryColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownChangelogParser.Block.CodeBlock -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(codeBg)
                            .border(0.75.dp, dividerColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            ),
                            color = primaryColor,
                        )
                    }
                }

                is MarkdownChangelogParser.Block.Divider -> {
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }

                is MarkdownChangelogParser.Block.Paragraph -> {
                    Text(
                        text = renderedInlineBlocks[idx] ?: AnnotatedString(block.text),
                        style = bodyStyle,
                        color = secondaryColor,
                    )
                }
            }
        }
    }
}
