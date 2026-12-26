package io.legado.app.help.storage

import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.BookMatchKey
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isType
import java.io.File
import java.net.URI

internal data class BookRestorePlan(
    val booksToUpdate: List<Book>,
    val booksToInsert: List<Book>,
    val booksToDelete: List<Book>,
) {
    val booksToUpsert: List<Book>
        get() = booksToUpdate + booksToInsert
}

internal enum class LocalBookLocationStatus {
    Available,
    Missing,
    /** 存储离线、权限失效等原因导致无法确认，不能据此删除书籍。 */
    Unknown,
}

/**
 * 规划书架恢复操作，避免旧备份中的本地文件旧路径生成重复书籍。
 */
internal fun planBookRestore(
    restoredBooks: List<Book>,
    existingBooks: List<Book>,
    ignoreLocalBook: Boolean,
    locationStatus: (String) -> LocalBookLocationStatus,
    normalizeLocation: (String) -> String = ::normalizeLocalBookLocation,
): BookRestorePlan {
    val existingBookUrls = existingBooks.mapTo(hashSetOf()) { it.bookUrl }
    val activeBooks = existingBooks.associateByTo(linkedMapOf()) { it.bookUrl }
    val booksToUpsert = linkedMapOf<String, Book>()
    val booksToDelete = linkedMapOf<String, Book>()
    val protectedExistingOnlineUrls = hashSetOf<String>()
    val locationStatusCache = hashMapOf<String, LocalBookLocationStatus>()

    fun cachedLocationStatus(bookUrl: String): LocalBookLocationStatus =
        locationStatusCache.getOrPut(bookUrl) { locationStatus(bookUrl) }

    collapseDuplicateOnlineShelfBooks(restoredBooks, existingBookUrls).forEach { restoredBook ->
        if (ignoreLocalBook && restoredBook.isLocal) return@forEach
        if (!restoredBook.isLocal && restoredBook.isType(BookType.notShelf)) {
            // 备份里的临时阅读记录不能把本机在架书降级为临时书，也不触发删除。
            val existing = activeBooks[restoredBook.bookUrl]
            if (existing != null && !existing.isLocal && !existing.isType(BookType.notShelf)) {
                protectedExistingOnlineUrls += existing.bookUrl
                return@forEach
            }
        }

        val resolution = if (restoredBook.isLocal) {
            resolveLocalBookTarget(
                restoredBook = restoredBook,
                activeBooks = activeBooks.values,
                locationStatus = ::cachedLocationStatus,
                normalizeLocation = normalizeLocation,
            )
        } else {
            LocalBookResolution(restoredBook.bookUrl, emptySet())
        }

        resolution.duplicateBookUrls.forEach duplicateLoop@{ duplicateBookUrl ->
            val duplicateBook = activeBooks.remove(duplicateBookUrl) ?: return@duplicateLoop
            booksToUpsert.remove(duplicateBookUrl)
            if (duplicateBookUrl in existingBookUrls) {
                booksToDelete[duplicateBookUrl] = duplicateBook
            }
        }

        val restoredForSave = restoredBook.copy(bookUrl = resolution.targetBookUrl)
        booksToDelete.remove(restoredForSave.bookUrl)
        booksToUpsert[restoredForSave.bookUrl] = restoredForSave
        activeBooks[restoredForSave.bookUrl] = restoredForSave
    }

    // 备份快照对在线书架具有权威性：设备 A 删除书籍或换源后，设备 B 恢复同一份
    // 快照时不能再保留旧 URL 的在架书，否则旧书会被再次写回备份，在两台设备上
    // 永久残留同名不同源的副本。本地书/临时阅读记录不在这里删除。
    existingBooks.forEach { existing ->
        if (existing.isLocal || existing.isType(BookType.notShelf)) return@forEach
        if (existing.bookUrl in booksToUpsert) return@forEach
        if (existing.bookUrl in protectedExistingOnlineUrls) return@forEach
        if (existing.bookUrl !in booksToDelete) {
            booksToDelete[existing.bookUrl] = existing
        }
    }

    val (booksToUpdate, booksToInsert) = booksToUpsert.values.partition {
        it.bookUrl in existingBookUrls
    }
    return BookRestorePlan(
        booksToUpdate = booksToUpdate,
        booksToInsert = booksToInsert,
        booksToDelete = booksToDelete.values.toList(),
    )
}

/**
 * 旧备份里可能同时带多本同名同作者的在线书（历史遗留的换源副本）。
 * 同一作品在备份内只保留一条在架记录：优先保留本机已存在且备份也带的 URL；
 * 否则取进度最新（再按章节索引）的那一条。临时阅读记录和本地书保持原样。
 */
private fun collapseDuplicateOnlineShelfBooks(
    restoredBooks: List<Book>,
    existingBookUrls: Set<String>,
): List<Book> {
    val selectedByWork = hashMapOf<OnlineWorkKey, Book>()
    restoredBooks.forEach { book ->
        if (book.isLocal || book.isType(BookType.notShelf)) return@forEach
        val key = onlineWorkKeyOf(book) ?: return@forEach
        val current = selectedByWork[key]
        if (current == null || isPreferredOnlineCopy(book, current, existingBookUrls)) {
            selectedByWork[key] = book
        }
    }
    val selectedUrls = selectedByWork.values.mapTo(hashSetOf()) { it.bookUrl }
    return restoredBooks.filter { book ->
        if (book.isLocal || book.isType(BookType.notShelf)) return@filter true
        val key = onlineWorkKeyOf(book) ?: return@filter true
        book.bookUrl in selectedUrls || selectedByWork[key]?.bookUrl == book.bookUrl
    }
}

private fun isPreferredOnlineCopy(
    candidate: Book,
    current: Book,
    existingBookUrls: Set<String>,
): Boolean {
    val candidateExists = candidate.bookUrl in existingBookUrls
    val currentExists = current.bookUrl in existingBookUrls
    if (candidateExists != currentExists) return candidateExists
    if (candidate.durChapterTime != current.durChapterTime) {
        return candidate.durChapterTime > current.durChapterTime
    }
    return candidate.durChapterIndex > current.durChapterIndex
}

private data class OnlineWorkKey(
    val nameKey: String,
    val authorKey: String,
    val categoryBits: Int,
)

private fun onlineWorkKeyOf(book: Book): OnlineWorkKey? {
    if (book.isLocal) return null
    val nameKey = BookMatchKey.of(book.name)
    val authorKey = BookMatchKey.of(book.author)
    if (nameKey.isBlank() || authorKey.isBlank()) return null
    return OnlineWorkKey(
        nameKey = nameKey,
        authorKey = authorKey,
        categoryBits = book.type and (BookType.allBookType or BookType.video),
    )
}

private data class LocalBookResolution(
    val targetBookUrl: String,
    val duplicateBookUrls: Set<String>,
)

private fun resolveLocalBookTarget(
    restoredBook: Book,
    activeBooks: Collection<Book>,
    locationStatus: (String) -> LocalBookLocationStatus,
    normalizeLocation: (String) -> String,
): LocalBookResolution {
    val exactBook = activeBooks.firstOrNull { it.bookUrl == restoredBook.bookUrl }
    val restoredLocation = normalizeLocation(restoredBook.bookUrl)
    val sameLocationBooks = activeBooks.filter {
        it.isLocal && normalizeLocation(it.bookUrl) == restoredLocation
    }
    val hasSameLocationAlias = sameLocationBooks.any { it.bookUrl != restoredBook.bookUrl }
    if (sameLocationBooks.isNotEmpty() &&
        (locationStatus(restoredBook.bookUrl) == LocalBookLocationStatus.Available ||
                hasSameLocationAlias)
    ) {
        val targetBook = exactBook
            ?: sameLocationBooks.firstOrNull {
                locationStatus(it.bookUrl) == LocalBookLocationStatus.Available
            }
            ?: sameLocationBooks.first()
        return LocalBookResolution(
            targetBookUrl = targetBook.bookUrl,
            duplicateBookUrls = sameLocationBooks
                .asSequence()
                .map { it.bookUrl }
                .filterNot { it == targetBook.bookUrl }
                .toSet(),
        )
    }

    val compatibleBooks = activeBooks.filter { it.isRelocatedCopyOf(restoredBook) }
    val candidateBookUrls = buildSet {
        add(restoredBook.bookUrl)
        compatibleBooks.forEach { add(it.bookUrl) }
    }
    val candidateStatuses = candidateBookUrls.associateWith(locationStatus)
    val availableLocations = candidateStatuses
        .filterValues { it == LocalBookLocationStatus.Available }
        .keys
    val hasUnknownLocation = candidateStatuses.values.any {
        it == LocalBookLocationStatus.Unknown
    }
    if (!hasUnknownLocation && availableLocations.size == 1) {
        val targetBookUrl = availableLocations.single()
        return LocalBookResolution(
            targetBookUrl = targetBookUrl,
            duplicateBookUrls = compatibleBooks
                .asSequence()
                .map { it.bookUrl }
                .filterNot { it == targetBookUrl }
                .filter {
                    candidateStatuses[it] == LocalBookLocationStatus.Missing
                }
                .toSet(),
        )
    }

    return LocalBookResolution(
        targetBookUrl = exactBook?.bookUrl ?: restoredBook.bookUrl,
        duplicateBookUrls = emptySet(),
    )
}

private fun Book.isRelocatedCopyOf(other: Book): Boolean {
    return isLocal &&
            originName.isNotBlank() &&
            originName == other.originName &&
            name.isNotBlank() &&
            name == other.name &&
            author == other.author
}

internal fun normalizeLocalBookLocation(bookUrl: String): String {
    val value = bookUrl.trim()
    if (value.isEmpty()) return value
    if (value.startsWith("content://", ignoreCase = true)) return value
    val path = if (value.startsWith("file://", ignoreCase = true)) {
        runCatching { File(URI(value)).path }
            .getOrElse { value.substringAfter("file://") }
    } else {
        value
    }
    return runCatching { File(path).canonicalPath }
        .getOrElse { File(path).absolutePath }
}
