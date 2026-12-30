package io.legado.app.domain.model

import kotlin.math.abs

/** 「好书重温」「我的最爱」共用的评分档位；默认 4 星以上。 */
const val DEFAULT_BOOK_RATING_RANGE_MIN = 4f

val BOOK_RATING_RANGE_OPTIONS: List<Float> = listOf(3f, 4f, 4.5f, 5f)

fun coerceBookRatingRange(value: Float): Float {
    return BOOK_RATING_RANGE_OPTIONS.minByOrNull { abs(it - value) }
        ?: DEFAULT_BOOK_RATING_RANGE_MIN
}
