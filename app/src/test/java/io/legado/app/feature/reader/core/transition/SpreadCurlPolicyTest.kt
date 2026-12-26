package io.legado.app.feature.reader.core.transition

import io.legado.app.feature.reader.core.model.ReaderElement
import io.legado.app.feature.reader.core.model.ReaderPage
import io.legado.app.feature.reader.core.model.ReaderPageId
import io.legado.app.feature.reader.core.model.ReaderRect
import io.legado.app.feature.reader.core.model.ReaderTextStyle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadCurlPolicyTest {
    private val textStyle = ReaderTextStyle(colorArgb = 0xFF000000.toInt(), fontSizePx = 24f)

    private fun page(images: List<ReaderElement.Image>, texts: Int = 20, index: Int = 0) = ReaderPage(
        id = ReaderPageId(0, index),
        chapterTitle = "chapter",
        text = "body",
        widthPx = 1600,
        heightPx = 2400,
        contentTopPx = 120f,
        contentBottomPx = 2280f,
        elements = buildList {
            addAll(images)
            repeat(texts) { line ->
                add(
                    ReaderElement.Text(
                        bounds = ReaderRect(60f, 140f + line * 60f, 700f, 170f + line * 60f),
                        baselinePx = 165f + line * 60f,
                        value = "正文",
                        style = textStyle,
                        selected = false,
                        emphasized = false,
                        chapterPosition = line * 10,
                    )
                )
            }
        },
        revision = 1L,
    )

    private fun image(left: Float, top: Float, right: Float, bottom: Float, inline: Boolean = false) =
        ReaderElement.Image(
            bounds = ReaderRect(left, top, right, bottom),
            source = "img.png",
            action = null,
            inline = inline,
        )

    @Test
    fun onlySimulationAndIosCurlSupportSpread() {
        assertTrue(SpreadCurlPolicy.supportsMode(ReaderTransitionMode.SIMULATION))
        assertTrue(SpreadCurlPolicy.supportsMode(ReaderTransitionMode.IOS_CURL))
        assertFalse(SpreadCurlPolicy.supportsMode(ReaderTransitionMode.COVER))
        assertFalse(SpreadCurlPolicy.supportsMode(ReaderTransitionMode.SCROLL))
        assertFalse(SpreadCurlPolicy.supportsMode(ReaderTransitionMode.NONE))
    }

    @Test
    fun spreadTurnRequiresTwoColumnsAndEligiblePages() {
        val current = page(emptyList())
        val target = page(emptyList(), index = 1)
        assertTrue(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.SIMULATION, true, current, target))
        assertTrue(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.IOS_CURL, true, current, target))
        assertFalse(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.SIMULATION, false, current, target))
        assertFalse(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.COVER, true, current, target))
        assertFalse(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.IOS_CURL, true, current, null))
    }

    @Test
    fun comicOrFullPageImageFallsBackToSinglePageTurn() {
        val textPage = page(emptyList())
        val fullPageImage = page(listOf(image(20f, 120f, 1580f, 2280f)), texts = 0)
        assertTrue(SpreadCurlPolicy.isImageDominant(fullPageImage))
        // Cross-column wide picture in a column layout would be split at the gutter.
        val wideImage = page(listOf(image(60f, 200f, 1300f, 900f)))
        assertTrue(SpreadCurlPolicy.isImageDominant(wideImage))
        assertFalse(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.IOS_CURL, true, fullPageImage, textPage))
        assertFalse(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.SIMULATION, true, textPage, fullPageImage))
    }

    @Test
    fun smallInlineIllustrationDoesNotDisableSpread() {
        val withInline = page(listOf(image(100f, 300f, 180f, 380f, inline = true)))
        val withSmallFigure = page(listOf(image(500f, 300f, 620f, 460f)))
        assertFalse(SpreadCurlPolicy.isImageDominant(withInline))
        assertFalse(SpreadCurlPolicy.isImageDominant(withSmallFigure))
        assertTrue(SpreadCurlPolicy.shouldUseSpreadTurn(ReaderTransitionMode.IOS_CURL, true, withSmallFigure, textPage2()))
    }

    private fun textPage2() = page(emptyList(), index = 2)
}
