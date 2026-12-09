package com.dinsy.foodscan.ui.guide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideMarkdownTest {

    @Test
    fun parsesHeadingsListsAndParagraphs() {
        val blocks = parseGuideMarkdown(
            """
            # Judul
            ## Bagian
            ### Sub
            - poin
            1. langkah
            paragraf
            """.trimIndent()
        )

        assertEquals(GuideBlockType.TITLE, blocks[0].type)
        assertEquals("Judul", blocks[0].text)
        assertEquals(GuideBlockType.HEADING, blocks[1].type)
        assertEquals(GuideBlockType.SUBHEADING, blocks[2].type)
        assertEquals(GuideBlockType.BULLET, blocks[3].type)
        assertEquals("poin", blocks[3].text)
        assertEquals(GuideBlockType.NUMBER, blocks[4].type)
        assertEquals(GuideBlockType.PARAGRAPH, blocks[5].type)
    }

    @Test
    fun collapsesBlankLinesAndTrailingSpacers() {
        val blocks = parseGuideMarkdown("pertama\n\n\nkedua\n\n")
        assertEquals(3, blocks.size)
        assertEquals(GuideBlockType.SPACER, blocks[1].type)
        assertEquals(GuideBlockType.PARAGRAPH, blocks.last().type)
    }

    @Test
    fun stripsInlineBoldAndCodeMarkers() {
        val annotated = guideAnnotated("Baca **label** dan `E621`.")
        assertEquals("Baca label dan E621.", annotated.text)
        assertTrue(annotated.spanStyles.isNotEmpty())
    }
}
