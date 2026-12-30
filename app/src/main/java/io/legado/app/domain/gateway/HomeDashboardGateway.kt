package io.legado.app.domain.gateway

import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.HomeReadingBook
import kotlinx.coroutines.flow.Flow

interface HomeDashboardGateway {
    fun observeTotalReadBooks(): Flow<Int>

    fun observeTotalReadTime(): Flow<Long>

    fun observeReadTime(date: String): Flow<Long>

    fun observeRecentBooks(limit: Int): Flow<List<HomeReadingBook>>

    fun observeDailyGoal(defaultValue: Int): Flow<Int>

    fun observeSelectedSourceSetUrl(): Flow<String?>

    fun observeVisibleSections(): Flow<List<HomeDashboardSection>>

    /** 首页模块（发现页风格的模块流）是否参与首页布局；关闭后连同「首页模块管理」入口一起隐藏。 */
    fun observeHomepageModulesEnabled(): Flow<Boolean>

    /** 首页「随机推荐」是否自动轮播。 */
    fun observeCarouselAutoPlay(): Flow<Boolean>

    /** 首页「随机推荐」的卡片样式：0 = 经典横排，1 = Mochi 轮播。 */
    fun observeCarouselStyle(): Flow<Int>

    /** 首页「最近阅读」进度样式：0 = 横向进度条，1 = 圆环。 */
    fun observeRecentProgressStyle(): Flow<Int>

    /** 首页「最近阅读」布局：0 = 横向封面卡片，1 = 待读清单那样的竖向列表。 */
    fun observeRecentBooksLayout(): Flow<Int>

    /** 横屏首页是否允许长按组件进入拖拽编辑模式。 */
    fun observeLongPressEditEnabled(): Flow<Boolean>

    /** 首页顶栏大标题是否显示；关闭后首页顶部只剩操作按钮。 */
    fun observeHomeHeaderVisible(): Flow<Boolean>

    /** 首页「好书重温」展示的最低评分（默认 4 星）。 */
    fun observeRevisitMinRating(): Flow<Float>

    /** 阅读总览「我的最爱」展示的最低评分（默认 4 星）。 */
    fun observeFavoriteMinRating(): Flow<Float>

    suspend fun updateDailyGoal(minutes: Int)

    suspend fun updateSelectedSourceSetUrl(sourceUrl: String)

    suspend fun updateVisibleSections(sections: List<HomeDashboardSection>)

    suspend fun updateHomepageModulesEnabled(enabled: Boolean)

    suspend fun updateCarouselAutoPlay(enabled: Boolean)

    suspend fun updateCarouselStyle(style: Int)

    suspend fun updateRecentProgressStyle(style: Int)

    suspend fun updateRecentBooksLayout(layout: Int)

    suspend fun updateLongPressEditEnabled(enabled: Boolean)

    suspend fun updateHomeHeaderVisible(visible: Boolean)

    suspend fun updateRevisitMinRating(rating: Float)

    suspend fun updateFavoriteMinRating(rating: Float)
}
