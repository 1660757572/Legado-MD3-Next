package io.legado.app.ui.book.readRecord

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.readRecord.ReadRecordDetail
import io.legado.app.data.entities.readRecord.ReadRecordIdentity
import io.legado.app.data.entities.readRecord.ReadRecordPrivacy
import io.legado.app.domain.model.isPrivateBook
import io.legado.app.help.book.isNotShelf
import io.legado.app.ui.book.readRecord.component.ReadFavoriteBookUi
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal data class FavoriteBooksConfig(
    val minRating: Float,
    val ratings: Map<String, Float>,
    val privateBookUrls: Set<String>,
    val privateGroupMask: Long,
)

/**
 * 计算「我的最爱」列表：
 * - 总视图：书架上评分达到范围的书；
 * - 月/年视图：该周期内有阅读记录、且评分达到范围的书架上书。
 */
internal fun computeFavoriteBooks(
    allBooks: List<Book>,
    details: List<ReadRecordDetail>,
    config: FavoriteBooksConfig,
    period: ReadPeriod,
    referenceDate: LocalDate,
    periodRange: (ReadPeriod, LocalDate) -> Pair<LocalDate, LocalDate>,
): List<ReadFavoriteBookUi> {
    val eligible = allBooks.asSequence().filter { book ->
        !book.isNotShelf &&
            (config.ratings[book.bookUrl] ?: 0f) >= config.minRating &&
            !isPrivateBook(
                bookUrl = book.bookUrl,
                group = book.group,
                privateBookUrls = config.privateBookUrls,
                privateGroupMask = config.privateGroupMask,
            )
    }

    val periodReadTimes: Map<String, Long>? = if (period == ReadPeriod.ALL) {
        null
    } else {
        val (start, end) = periodRange(period, referenceDate)
        val disabledKeys = ReadRecordPrivacy.disabledKeys(allBooks)
        val visibleDetails = ReadRecordPrivacy.visibleDetails(details, disabledKeys)
        visibleDetails.asSequence().mapNotNull { detail ->
            if (detail.readTime <= 0L) return@mapNotNull null
            val date = try {
                LocalDate.parse(detail.date, DateTimeFormatter.ISO_LOCAL_DATE)
            } catch (_: Exception) {
                return@mapNotNull null
            }
            if (date.isBefore(start) || date.isAfter(end)) return@mapNotNull null
            ReadRecordIdentity.key(detail.bookName, detail.bookAuthor) to detail.readTime
        }.groupBy({ it.first }, { it.second })
            .mapValues { (_, times) -> times.sum() }
    }

    val filtered = if (periodReadTimes == null) {
        eligible
    } else {
        eligible.filter { book ->
            ReadRecordIdentity.key(book.name, book.author) in periodReadTimes
        }
    }

    val sorted = if (periodReadTimes == null) {
        filtered.sortedWith(
            compareByDescending<Book> { config.ratings[it.bookUrl] ?: 0f }
                .thenByDescending { it.durChapterTime }
        )
    } else {
        filtered.sortedWith(
            compareByDescending<Book> { book ->
                periodReadTimes[ReadRecordIdentity.key(book.name, book.author)] ?: 0L
            }.thenByDescending { config.ratings[it.bookUrl] ?: 0f }
                .thenByDescending { it.durChapterTime }
        )
    }

    return sorted.map { book ->
        ReadFavoriteBookUi(
            bookUrl = book.bookUrl,
            name = book.name,
            author = book.author,
            origin = book.origin,
            coverPath = book.getDisplayCover(),
        )
    }.toList()
}
