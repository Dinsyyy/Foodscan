package com.dinsy.foodscan.ui.guide

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

internal enum class GuideBlockType {
    TITLE,
    HEADING,
    SUBHEADING,
    BULLET,
    NUMBER,
    PARAGRAPH,
    SPACER,
}

internal data class GuideBlock(
    val type: GuideBlockType,
    val text: String = "",
)

private val numberedLine = Regex("^\\d+\\.\\s+.*")

internal fun parseGuideMarkdown(markdown: String): List<GuideBlock> {
    val blocks = mutableListOf<GuideBlock>()
    var inCode = false

    markdown.lines().forEach { raw ->
        val line = raw.trim()
        when {
            line.startsWith("```") -> inCode = !inCode
            inCode -> if (line.isNotEmpty()) blocks += GuideBlock(GuideBlockType.PARAGRAPH, line)
            line.isEmpty() || line == "---" -> {
                if (blocks.isNotEmpty() && blocks.last().type != GuideBlockType.SPACER) {
                    blocks += GuideBlock(GuideBlockType.SPACER)
                }
            }
            line.startsWith("# ") -> blocks += GuideBlock(GuideBlockType.TITLE, line.removePrefix("# ").trim())
            line.startsWith("## ") -> blocks += GuideBlock(GuideBlockType.HEADING, line.removePrefix("## ").trim())
            line.startsWith("### ") -> blocks += GuideBlock(GuideBlockType.SUBHEADING, line.removePrefix("### ").trim())
            line.startsWith("- ") || line.startsWith("* ") ->
                blocks += GuideBlock(GuideBlockType.BULLET, line.drop(2).trim())
            numberedLine.matches(line) -> blocks += GuideBlock(GuideBlockType.NUMBER, line)
            else -> blocks += GuideBlock(GuideBlockType.PARAGRAPH, line)
        }
    }

    return blocks.dropLastWhile { it.type == GuideBlockType.SPACER }
}

internal fun guideAnnotated(text: String): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("\\*\\*(.+?)\\*\\*|`(.+?)`")
    var cursor = 0
    pattern.findAll(text).forEach { match ->
        append(text.substring(cursor, match.range.first))
        val bold = match.groups[1]?.value
        if (bold != null) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(bold) }
        } else {
            withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                append(match.groups[2]?.value.orEmpty())
            }
        }
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}
