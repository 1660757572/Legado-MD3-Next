package io.legado.app.domain.model.settings

data class ThemeSettings(
    val appTheme: String = "0",
    val useMiuixMonet: Boolean = false,
    val isPureBlack: Boolean = false,
    val paletteStyle: String = "tonalSpot",
    val materialVersion: String = "material3",
    val customContrast: String = "Default",
    val customMode: String = "tonalSpot",
    val appFontPath: String? = null,
    val customPrimary: Int = 0,
    val customNightPrimary: Int = 0,
    val enableDeepPersonalization: Boolean = false,
    val themeColor: Int = 0,
    val secondaryThemeColor: Int = 0,
    val primaryTextColor: Int = 0,
    val secondaryTextColor: Int = 0,
    val themeBackgroundColor: Int = 0,
    val labelContainerColor: Int = 0,
    val themeColorNight: Int = 0,
    val secondaryThemeColorNight: Int = 0,
    val primaryTextColorNight: Int = 0,
    val secondaryTextColorNight: Int = 0,
    val themeBackgroundColorNight: Int = 0,
    val labelContainerColorNight: Int = 0,
    val containerOpacity: Int = 100,
    /** Mochi 按压高光强度（百分比，100 = 默认亮度）。 */
    val mochiPressGlowStrength: Int = 100,
    val overrideBaseCardCornerRadius: Boolean = false,
    val baseCardCornerRadius: Float = 16f,
    val overrideBaseCardBorder: Boolean = false,
    val baseCardBorderWidth: Float = 1f,
    val baseCardBorderColor: Int = 0,
    val baseCardBorderColorNight: Int = 0,
    val disableSplicedColumnGroupCornerRadius: Boolean = false,
    val topBarOpacity: Int = 100,
    val bottomBarOpacity: Int = 100,
    val enableBlur: Boolean = false,
    val enableProgressiveBlur: Boolean = false,
    val topBarBlurRadius: Int = 24,
    val bottomBarBlurRadius: Int = 8,
    val topBarBlurAlpha: Int = 73,
    val bottomBarBlurAlpha: Int = 40,
    val bottomBarLensRadius: Float = 24f,
    val useFlexibleTopAppBar: Boolean = true,
    val topBarButtonStyle: String = "tonal",
    val mergeTopBarActions: Boolean = false,
    val mochiTopBarLiquidGlass: Boolean = true,
    val mochiMergeTopBarActions: Boolean = false,
    val mochiScrollEdgeBlurEnabled: Boolean = true,
    /** Legacy value for older builds. Current top bars use [useHyperOs4Components]. */
    val miuixTopBarLiquidGlass: Boolean = false,
    val useHyperOs4Components: Boolean = false,
    val bookInfoFollowCoverColor: Boolean = true,
    val bookInfoNetworkCoverBackground: String = "off",
    val bookInfoDefaultCoverBackground: String = "on",
    val bookInfoAuthorSearchFallback: Boolean = false,
    /** 书籍详情页头部：true 时封面居中、书名 / 作者 / 书源居中排在封面下方；false 为封面在左、信息在右。 */
    val bookInfoCenteredLayout: Boolean = true,
    /** 详情页头部封面缩放，100–150（百分比）。 */
    val bookInfoCoverScalePercent: Int = 100,
    /** 隐藏详情页头部封面，但保留其占位，书名位置不变。 */
    val bookInfoHideCover: Boolean = true,
    /** 详情页背景大图的取色遮罩；关闭后只保留由封面到页面底色的渐变。 */
    val bookInfoBackdropOverlay: Boolean = false,
    /** 详情页头部标签行是否显示书籍所属分组（右上角菜单可开关）。 */
    val bookInfoShowGroupTag: Boolean = true,
    /** 详情页封面四角圆角（dp），四个角可分别设置。 */
    val bookInfoCoverCornerTopStart: Int = 4,
    val bookInfoCoverCornerTopEnd: Int = 4,
    val bookInfoCoverCornerBottomEnd: Int = 4,
    val bookInfoCoverCornerBottomStart: Int = 4,
    val bookInfoInputColor: Int = 0,
    val backgroundImageLight: String? = null,
    val backgroundImageDark: String? = null,
    /** 开屏遮罩的自定义背景图；为空时开屏只用主题底色。 */
    val splashMaskImage: String? = null,
    /** 侧栏按当前背景图取色，形成半透明沉浸底色；关闭时沿用主题 surface。 */
    val navRailTintFromBackground: Boolean = false,
    val backgroundImageBlurring: Int = 0,
    val backgroundImageDarkBlurring: Int = 0,
    val largeContainerBackgroundImageLight: String? = null,
    val largeContainerBackgroundImageDark: String? = null,
    val itemBackgroundImageLight: String? = null,
    val itemBackgroundImageDark: String? = null,
    val enableContainerBackgroundImage: Boolean = false,
    val appColumnBackgroundOpacity: Int = 100,
    val glassCardBackgroundOpacity: Int = 100,
    val enableItemDivider: Boolean = false,
    val itemDividerWidth: Float = 1f,
    val itemDividerLength: Float = 80f,
    val itemDividerColor: Int = 0,
    val eyeProtectionEnabled: Boolean = false,
    /** 0=最冷，50=中性，100=最暖；中性原点用于色温滑杆。 */
    val colorTemperature: Int = 50,
    val eyeProtectionSoftTintEnabled: Boolean = false,
    val eyeProtectionSoftTint: Int = 30,
    val eyeProtectionPaperEnabled: Boolean = false,
    val eyeProtectionPaperStrength: Int = 30,
    /** 纸纹开启时是否柔化文字边缘；仅在 Android 12 及以上真正生效。 */
    val eyeProtectionPaperSoftText: Boolean = false,
    val eyeProtectionTransparencyEnabled: Boolean = false,
    val eyeProtectionTransparency: Int = 18,
    val eyeProtectionAutoNight: Boolean = false,
    /** 仅在阅读界面启用护眼；离开阅读页立即恢复原色。 */
    val eyeProtectionOnlyInReader: Boolean = false,
    val eyeProtectionSchedule: Boolean = false,
    val eyeProtectionStartTime: String = "22:00",
    val eyeProtectionEndTime: String = "07:00",
    /** 全局触感反馈：关闭后应用自绘的震动反馈（滚动刻度、长按、选择确认等）不再触发。 */
    val hapticFeedbackEnabled: Boolean = true,
    val showRefactorTip: Boolean = true,
    val enableCustomTagColors: Boolean = false,
    val customTagColorsJson: String? = null,
)

val ThemeSettings.isEyeProtectionConfigured: Boolean
    get() = eyeProtectionEnabled || eyeProtectionAutoNight

data class ThemeCustomColors(
    val primary: Int,
    val secondary: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val background: Int,
    val labelContainer: Int,
) {
    val hasCustomColor: Boolean
        get() = primary != 0 || secondary != 0 || primaryText != 0 ||
            secondaryText != 0 || background != 0 || labelContainer != 0
}

fun ThemeSettings.customColors(isDark: Boolean): ThemeCustomColors =
    if (isDark) {
        ThemeCustomColors(
            primary = themeColorNight.takeIf { it != 0 } ?: themeColor,
            secondary = secondaryThemeColorNight.takeIf { it != 0 } ?: secondaryThemeColor,
            primaryText = primaryTextColorNight.takeIf { it != 0 } ?: primaryTextColor,
            secondaryText = secondaryTextColorNight.takeIf { it != 0 } ?: secondaryTextColor,
            background = themeBackgroundColorNight.takeIf { it != 0 } ?: themeBackgroundColor,
            labelContainer = labelContainerColorNight.takeIf { it != 0 } ?: labelContainerColor,
        )
    } else {
        ThemeCustomColors(
            primary = themeColor,
            secondary = secondaryThemeColor,
            primaryText = primaryTextColor,
            secondaryText = secondaryTextColor,
            background = themeBackgroundColor,
            labelContainer = labelContainerColor,
        )
    }

fun ThemeSettings.hasBackgroundImage(isDark: Boolean): Boolean =
    if (isDark) !backgroundImageDark.isNullOrBlank() else !backgroundImageLight.isNullOrBlank()
