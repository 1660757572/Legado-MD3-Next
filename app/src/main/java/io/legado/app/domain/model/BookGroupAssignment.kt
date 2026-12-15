package io.legado.app.domain.model

data class BookGroupAssignment(
    val bookUrl: String,
    val group: Long,
    /** null 表示不改阅读记录开关；分组变动时由隐私分组默认值填入。 */
    val disableReadRecord: Boolean? = null,
)
