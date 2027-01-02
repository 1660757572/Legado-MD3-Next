package io.legado.app.domain.model.settings

data class AppShellSettings(
    val themeMode: String = "0",
    val fontScale: Int = 10,
    val composeEngine: String = "mochi",
    val showHome: Boolean = true,
    val showDiscovery: Boolean = true,
    val showRss: Boolean = true,
    /** 「笔记」一级页；允许在「首页与导航」里关掉，默认保留（沿用既有行为）。 */
    val showNotes: Boolean = true,
    /** 阅读统计（总览）与成就作为可选一级页；默认关闭，避免挤占手机底栏。 */
    val showStatistics: Boolean = false,
    val showAchievement: Boolean = false,
    /** 「作者」一级页；默认关闭，可在「导航栏按钮」中启用。 */
    val showAuthors: Boolean = false,
    val showStatusBar: Boolean = true,
    val showNavigationBar: Boolean = true,
    val swipeAnimation: Boolean = true,
    val predictiveBackEnabled: Boolean = true,
    val readerSharedElementEnabled: Boolean = true,
    val showBottomView: Boolean = true,
    val useFloatingBottomBar: Boolean = true,
    /** Mochi 导航栏右侧的最近阅读附件入口。 */
    val mochiNavAccessory: Boolean = false,
    val useFloatingBottomBarLiquidGlass: Boolean = true,
    /** Mochi 悬浮底栏随内容滚动收起为仅当前图标的小胶囊。 */
    val mochiNavCollapseOnScroll: Boolean = false,
    /** 是否允许在主页各页面之间左右滑动切换 */
    val pagerSwipeEnabled: Boolean = true,
    /** 笔记页排序方式（bookmark 模块的本机用户偏好），空串按书名排序。 */
    val notesSortMode: String = "title",
    /** 作者详情页书籍布局：list / grid，退出重进保持上次选择。 */
    val authorViewMode: String = "list",
    val tabletInterface: String = "auto",
    val multiPaneMode: String = "auto",
    val labelVisibilityMode: String = "auto",
    /** Mochi 底部标签栏胶囊高度，单位 dp；52–72，默认 64。 */
    val mochiNavBarHeight: Int = 64,
    /** 「选中时显示」标签的排版：vertical = 图标下方，horizontal = 图标右侧。 */
    val mochiSelectedLabelLayout: String = "vertical",
    val defaultHomePage: String = "bookshelf",
    val mainNavigationOrder: String = "home,bookshelf,explore,rss,my",
    val navExtended: Boolean = false,
    val navIconHome: String = "",
    val navIconBookshelf: String = "",
    val navIconExplore: String = "",
    val navIconRss: String = "",
    val navIconMy: String = "",
    val navIconHomeSelected: String = "",
    val navIconBookshelfSelected: String = "",
    val navIconExploreSelected: String = "",
    val navIconRssSelected: String = "",
    val navIconMySelected: String = "",
    val launcherIcon: String = "ic_launcher",
    val navigationAnimationStyle: NavigationAnimationStyle = NavigationAnimationStyle.Default,
    /** 进入/返回转场的快慢档位；只缩放时长，不改曲线与位移比例。 */
    val navigationAnimationSpeed: NavigationAnimationSpeed = NavigationAnimationSpeed.Default,
    val navigationAnimationCurve: NavigationAnimationCurve = NavigationAnimationCurve.Emphasized,
    val textAnimationLevel: TextAnimationLevel = TextAnimationLevel.Slide,
    /** Mochi 分类 chip 之间以及内容左右的间距，单位 dp。 */
    val categoryChipSpacing: Int = 12,
    /** Mochi 分类 chip 的整体尺寸百分比；80–120，默认 100。 */
    val categoryChipScale: Int = 100,
)

enum class TextAnimationLevel(val storedValue: String) {
    Slide("slide"),
    Off("off"),
    Subtle("subtle"),
    Standard("standard"),
    Strong("strong");

    companion object {
        fun fromStoredValue(value: String?): TextAnimationLevel =
            entries.firstOrNull { it.storedValue == value } ?: Slide
    }
}

enum class NavigationAnimationStyle(val storedValue: String) {
    Default("default"),
    Miuix("miuix"),
    Scale("scale"),

    /** Mochi 风格的预测性返回：退场页缩小 + 圆角收起，配合玻璃投影。 */
    Mochi("mochi_predictive"),

    /** 跟随系统的预测性返回观感（无缩放/圆角，滑入滑出为主）。 */
    System("system_predictive");

    companion object {
        fun fromStoredValue(value: String?): NavigationAnimationStyle = when (value) {
            "mochi" -> Miuix
            "aosp" -> Scale
            else -> entries.firstOrNull { it.storedValue == value } ?: Default
        }
    }
}

/**
 * 转场速率档位。
 *
 * [durationScale] 直接乘在转场时长上（弹簧 response、tween 时长、预测性返回 seek 时长），
 * 位移比例、缩放比例与缓动曲线都不动，所以三档只是「快/慢」，观感形状完全一致。
 * 1f 即 3.27.64 及以前的手感（用户反馈「一闪而过」），默认档在此基础上放慢到 1.45 倍，
 * 优雅档 1.8 倍。
 */
enum class NavigationAnimationSpeed(val storedValue: String, val durationScale: Float) {
    Elegant("elegant", 1.8f),
    Default("default", 1.45f),
    Efficient("efficient", 1.0f);

    companion object {
        fun fromStoredValue(value: String?): NavigationAnimationSpeed =
            entries.firstOrNull { it.storedValue == value } ?: Default
    }
}

/**
 * 转场位移曲线档位。
 *
 * 只描述「速度怎么变」，不描述时长（时长由 [NavigationAnimationSpeed] 决定），
 * 两者正交：同一条曲线配任何速度档位都成立。
 *
 * 这里刻意只存枚举值、不存 Compose 的 Easing 对象——domain 层不依赖 Compose，
 * 具体 cubic-bezier 由 UI 层（MainNavigationTransition）按枚举映射。
 */
enum class NavigationAnimationCurve(val storedValue: String) {
    /** Material 3 emphasized decelerate：起步快、尾巴长，落位前有一小段贴合期。 */
    Emphasized("emphasized"),

    /** iOS 风格：极长的减速尾巴，几乎全程在减速，收尾最柔。 */
    Ios("ios"),

    /** 柔和：标准减速，前段没那么急，整体更平缓。 */
    Gentle("gentle"),

    /** 线性：用于排障或喜欢机械感；跟手（预测性返回）本身也走线性。 */
    Linear("linear");

    companion object {
        fun fromStoredValue(value: String?): NavigationAnimationCurve =
            entries.firstOrNull { it.storedValue == value } ?: Emphasized
    }
}
