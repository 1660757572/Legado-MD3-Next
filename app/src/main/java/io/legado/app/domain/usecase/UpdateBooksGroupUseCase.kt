package io.legado.app.domain.usecase

import io.legado.app.data.repository.BookGroupRepository
import io.legado.app.domain.repository.BookDomainRepository

class UpdateBooksGroupUseCase(
    private val bookRepository: BookDomainRepository,
    private val bookGroupRepository: BookGroupRepository,
) {

    suspend fun replaceGroup(bookUrls: Set<String>, groupId: Long) {
        updateGroups(bookUrls) { groupId }
    }

    suspend fun updateGroups(bookUrls: Set<String>, transform: (Long) -> Long) {
        if (bookUrls.isEmpty()) return
        val assignments = bookRepository.getBookGroupAssignments(bookUrls)
        val targetGroupIds = assignments.map { transform(it.group) }.distinct()
        val privateGroups = targetGroupIds
            .filter { it > 0L }
            .mapNotNull { groupId ->
                bookGroupRepository.getByID(groupId)?.takeIf { it.isPrivate }?.groupId
            }
            .toSet()
        val updateGroups = assignments.mapNotNull { book ->
            val targetGroup = transform(book.group)
            if (targetGroup == book.group) {
                null
            } else {
                book.copy(
                    group = targetGroup,
                    // 移入隐私分组默认关闭阅读记录，移出后恢复记录。
                    disableReadRecord = targetGroup in privateGroups,
                )
            }
        }
        bookRepository.updateBookGroups(updateGroups)
    }
}
