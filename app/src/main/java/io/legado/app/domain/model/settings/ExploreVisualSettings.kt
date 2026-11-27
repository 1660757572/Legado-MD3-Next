package io.legado.app.domain.model.settings

/** 发现页独立的封面/标题视觉设置，与书架设置互不影响。 */
data class ExploreVisualSettings(
    val gridStyle: Int = 0,
    val titleSmallFont: Boolean = false,
    val titleCenter: Boolean = true,
    val titleMaxLines: Int = 2,
    val coverShadow: Boolean = false,
    val coverShadowStrength: Int = 40,
    val coverCorner: Float = 4f,
)
