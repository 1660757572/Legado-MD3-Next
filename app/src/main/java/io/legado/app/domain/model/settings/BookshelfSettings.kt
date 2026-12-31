package io.legado.app.domain.model.settings

import io.legado.app.data.entities.BookGroup

data class BookshelfSettings(
    val bookGroupStyle: Int = 0,
    val hideEmptyGroups: Boolean = true,
    val bookshelfSort: Int = 0,
    val bookshelfSortOrder: Int = 1,
    /** 字母索引：按书名/作者排序时在书架右侧显示首字母条，便于跳转。 */
    val bookshelfAlphabetIndex: Boolean = false,
    val showUnread: Boolean = true,
    val showUnreadNew: Boolean = true,
    /** 书架上是否显示「弃读」角标（书籍详情页更多菜单里标记）。 */
    val showDropBadge: Boolean = true,
    val showRatingBadge: Boolean = true,
    val showTip: Boolean = false,
    val showBookCount: Boolean = true,
    val showLastUpdateTime: Boolean = false,
    val showBookIntro: Boolean = false,
    val bookshelfShowIntro: Boolean = true,
    val bookshelfShowTag: Boolean = true,
    val bookshelfShowCustomTags: Boolean = true,
    val bookshelfShowSourceTags: Boolean = true,
    val bookshelfShowWordCount: Boolean = true,
    val bookshelfShowLatestChapter: Boolean = true,
    val bookshelfIntroMaxLines: Int = 0,
    val showWaitUpCount: Boolean = false,
    val showBookshelfFastScroller: Boolean = false,
    val shouldShowExpandButton: Boolean = false,
    val bookshelfRefreshingLimit: Int = 0,
    val bookshelfLayoutModePortrait: Int = 1,
    val bookshelfLayoutGridPortrait: Int = 3,
    val bookshelfLayoutModeLandscape: Int = 1,
    val bookshelfLayoutGridLandscape: Int = 7,
    val bookshelfLayoutListPortrait: Int = 1,
    val bookshelfLayoutListLandscape: Int = 1,
    val bookshelfFolderLayoutModePortrait: Int = 1,
    val bookshelfFolderLayoutGridPortrait: Int = 3,
    val bookshelfFolderLayoutModeLandscape: Int = 1,
    val bookshelfFolderLayoutGridLandscape: Int = 7,
    val bookshelfFolderLayoutListPortrait: Int = 1,
    val bookshelfFolderLayoutListLandscape: Int = 1,
    val bookshelfGridLayout: Int = 0,
    val bookshelfLayoutCompact: Boolean = false,
    val bookshelfListCoverCenter: Boolean = true,
    val bookshelfListIntroBelowContent: Boolean = false,
    val bookshelfShowDivider: Boolean = true,
    val bookshelfTitleSmallFont: Boolean = false,
    val bookshelfTitleCenter: Boolean = true,
    val bookshelfTitleMaxLines: Int = 2,
    val bookshelfCoverShadow: Boolean = false,
    /** 书架顶部展示样式：不显示 / 立体书架 / 斜向封面。 */
    val bookshelfHeaderStyle: BookshelfHeaderStyle = BookshelfHeaderStyle.Hidden,
    /** 立体书架/首页书架的点击行为：false 直接阅读，true 进入详情页。 */
    val bookshelfDimensionalShelfOpenDetail: Boolean = true,
    /** 立体书架沉浸模式：只显示立体书架，隐藏下方原始书架与分类 chip 栏。 */
    val bookshelfDimensionalShelfImmersive: Boolean = false,
    /** 立体书架滑动时每划过一本给一次短促震动。 */
    val bookshelfDimensionalShelfHaptic: Boolean = true,
    /** 立体书架下方书名改用衬线字体（随包思源宋体）。 */
    val bookshelfDimensionalShelfSerifTitle: Boolean = false,
    /** 全局书脊光影：所有封面左侧绘制书脊高光与阴影。 */
    val bookshelfSpineEffect: Boolean = false,
    /** 封面投影强度（0–100），越大越深、扩散越广。 */
    val bookshelfCoverShadowStrength: Int = 40,
    val bookshelfCardColor: Int = 0,
    val bookshelfCardColorDark: Int = 0,
    val bookshelfGroupListStyle: Int = 0,
    val bookshelfGroupCoverCount: Int = 4,
    val bookshelfListCoverWidth: Int = 84,
    val bookshelfGridCoverWidth: Int = 120,
    /** 未读/更新角标位置：0 右上、1 左上、2 右下、3 左下。 */
    val bookshelfBadgePosition: Int = 0,
    /** 书籍类型角标位置，取值同 [bookshelfBadgePosition]。 */
    val bookshelfTypeBadgePosition: Int = 3,
    /** 网格固定列数；关闭后列数由 [bookshelfGridCoverWidth] 推出（两者至少开一个）。 */
    val bookshelfGridFixedColumns: Boolean = true,
    /** 网格固定封面宽度；关闭后封面铺满列宽（两者至少开一个）。 */
    val bookshelfGridFixedCoverWidth: Boolean = true,
    /**
     * 网格沉浸模式：封面之间只留 1dp、去掉左右屏幕边距与封面圆角。
     * 只在紧凑/仅封面样式下有效，统一走 [gridImmersiveActive]。
     */
    val bookshelfGridImmersive: Boolean = false,
    /** 书架封面四角圆角（dp），四个角可分别设置。 */
    val bookshelfCoverCornerTopStart: Int = 4,
    val bookshelfCoverCornerTopEnd: Int = 4,
    val bookshelfCoverCornerBottomEnd: Int = 4,
    val bookshelfCoverCornerBottomStart: Int = 4,
    val bookshelfSearchActionDirectToSearch: Boolean = true,
    /** 弹出搜索框时是否同时拉起输入法键盘。 */
    val bookshelfSearchShowKeyboard: Boolean = true,
    val autoRefreshBook: Boolean = false,
    val saveTabPosition: Long = BookGroup.IdAll,
) {
    /** 沉浸网格是否真正生效：样式为紧凑(1)/仅封面(2)时才贴边排布。 */
    val gridImmersiveActive: Boolean
        get() = bookshelfGridImmersive && bookshelfGridLayout != 0

    /** 顶部展示为立体书架，供既有书脊相关逻辑（点击行为、沉浸、震动）继续复用。 */
    val bookshelfDimensionalShelf: Boolean
        get() = bookshelfHeaderStyle == BookshelfHeaderStyle.Dimensional
}

/** 书架/首页顶部展示样式。 */
enum class BookshelfHeaderStyle(val storageValue: String) {
    Hidden("hidden"),
    Dimensional("dimensional"),
    Diagonal("diagonal");

    companion object {
        fun fromStorage(value: String?): BookshelfHeaderStyle? =
            entries.firstOrNull { it.storageValue == value }
    }
}
