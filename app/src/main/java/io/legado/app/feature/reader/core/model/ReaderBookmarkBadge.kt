package io.legado.app.feature.reader.core.model

import androidx.compose.runtime.Stable

/** Per-page decoration, so page transforms and curl clipping also apply to the bookmark. */
@Stable
data class ReaderBookmarkBadge(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Int,
    val heightPx: Int,
    val imageSource: String = "",
    val imageVersion: String = "",
    /** 0 右上 / 1 左上 / 2 右下 / 3 左下。 */
    val corner: Int = 0,
) {
    companion object {
        fun create(
            hasBookmark: Boolean,
            isScroll: Boolean,
            pageWidthPx: Int,
            pageHeightPx: Int = 0,
            headerBottomPx: Float,
            contentRightPaddingPx: Int,
            contentBottomPaddingPx: Int = 0,
            density: Float,
            sizeDp: Int,
            corner: Int = 0,
            offsetTopDp: Int = 0,
            offsetBottomDp: Int = 0,
            offsetLeftDp: Int = 0,
            offsetRightDp: Int = 0,
            imageSource: String = "",
            imageVersion: String = "",
        ): ReaderBookmarkBadge? {
            // A zero-size badge explicitly hides the decoration while preserving the bookmark.
            if (!hasBookmark || isScroll || sizeDp <= 0) return null
            val width = (sizeDp * density).toInt().coerceAtLeast(1)
            val height = width * 2
            val isLeft = corner == 1 || corner == 3
            val isBottom = corner == 2 || corner == 3
            val marginLeft = contentRightPaddingPx
            val marginRight = contentRightPaddingPx
            val baseLeft = if (isLeft) {
                marginLeft + 6 * density
            } else {
                pageWidthPx - marginRight - 6 * density - width
            }
            val baseTop = if (isBottom && pageHeightPx > 0) {
                pageHeightPx - contentBottomPaddingPx - 6 * density - height
            } else {
                headerBottomPx
            }
            return ReaderBookmarkBadge(
                leftPx = baseLeft + (offsetLeftDp - offsetRightDp) * density,
                topPx = baseTop + (offsetTopDp - offsetBottomDp) * density,
                widthPx = width,
                heightPx = height,
                imageSource = imageSource,
                imageVersion = imageVersion,
                corner = corner,
            )
        }
    }
}
