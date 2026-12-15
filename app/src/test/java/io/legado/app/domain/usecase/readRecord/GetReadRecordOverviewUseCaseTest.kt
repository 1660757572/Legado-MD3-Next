package io.legado.app.domain.usecase.readRecord

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.readRecord.ReadRecord
import io.legado.app.data.entities.readRecord.ReadRecordDetail
import io.legado.app.ui.book.readRecord.ReadPeriod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class GetReadRecordOverviewUseCaseTest {

    private val useCase = GetReadRecordOverviewUseCase()

    @Test
    fun `ALL mode total time uses merged record totals including legacy`() {
        // 每日详情只有新版本数据；旧版遗留时长只存在于 readRecord。
        val details = listOf(
            detail("2026-01-02", readTime = 100_000L),
            detail("2026-01-03", readTime = 200_000L),
        )
        val records = listOf(
            ReadRecord("", "book", "author", readTime = 800_000L, lastRead = 0L)
        )

        val state =
            useCase(ReadPeriod.ALL, LocalDate.of(2026, 1, 3), details, records, emptyList(), emptyList(), 0)

        // 与阅读记录页/首页的总时长同源：100_000 + 200_000 + 遗留 500_000。
        assertEquals(800_000L, state.totalTime)
    }

    @Test
    fun `period mode total time uses filtered details`() {
        val details = listOf(
            detail("2026-01-02", readTime = 100_000L),
            detail("2026-02-02", readTime = 200_000L),
        )
        val records = listOf(
            ReadRecord("", "book", "author", readTime = 300_000L, lastRead = 0L)
        )

        val state =
            useCase(ReadPeriod.MONTH, LocalDate.of(2026, 1, 15), details, records, emptyList(), emptyList(), 0)

        // 周期视图没有日期的旧版时长无法归属，仍按详情统计。
        assertEquals(100_000L, state.totalTime)
    }

    @Test
    fun `ALL mode book count uses latest records instead of daily details`() {
        val details = listOf(
            detail("2026-01-02", readTime = 100_000L),
            detail("2026-01-03", readTime = 200_000L, bookName = "another"),
        )
        val latest = listOf(
            ReadRecord("", "book", "author", readTime = 100_000L, lastRead = 0L)
        )

        val state =
            useCase(ReadPeriod.ALL, LocalDate.of(2026, 1, 3), details, latest, emptyList(), emptyList(), 0)

        // 与阅读记录页「已读 X 本书」同源：按最新记录去重，不用每日详情。
        assertEquals(1, state.totalBooks)
        assertEquals(0, state.finishedBooks)
        assertEquals(1, state.readingBooks)
    }

    @Test
    fun `disabled read record books are hidden from all overview aggregates`() {
        val details = listOf(detail("2026-01-02", readTime = 100_000L, bookName = "secret"))
        val latest = listOf(
            ReadRecord("", "secret", "author", readTime = 100_000L, lastRead = 0L)
        )
        val books = listOf(Book(name = "secret", author = "author", disableReadRecord = true))

        val state =
            useCase(ReadPeriod.ALL, LocalDate.of(2026, 1, 3), details, latest, books, emptyList(), 0)

        assertEquals(0L, state.totalTime)
        assertEquals(0, state.totalBooks)
        assertEquals(0, state.finishedBooks)
    }

    private fun detail(
        date: String,
        readTime: Long,
        bookName: String = "book",
        bookAuthor: String = "author",
    ) = ReadRecordDetail(
        deviceId = "",
        bookName = bookName,
        bookAuthor = bookAuthor,
        date = date,
        readTime = readTime,
        readWords = 0L,
    )
}
