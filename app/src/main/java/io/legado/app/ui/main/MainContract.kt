package io.legado.app.ui.main

import androidx.compose.runtime.Stable
import io.legado.app.data.entities.Book
import io.legado.app.ui.main.my.PrefClickEvent
import kotlinx.collections.immutable.ImmutableList

@Stable
data class MainUiState(
    val destinations: ImmutableList<MainDestination> = MainDestination.mainDestinations,
    val defaultHomePage: String = "bookshelf",
    val showBottomView: Boolean = true,
    val useFloatingBottomBar: Boolean = true,
    val mochiNavAccessory: Boolean = false,
    /** Mochi 底部标签栏胶囊高度（dp，52–72）；附件条内容按同比例缩放。 */
    val mochiNavBarHeight: Int = 64,
    val mochiSelectedLabelLayout: String = "vertical",
    val recentBook: MainRecentBookUi? = null,
    val useFloatingBottomBarLiquidGlass: Boolean = true,
    val mochiNavCollapseOnScroll: Boolean = false,
    val pagerSwipeEnabled: Boolean = true,
    val labelVisibilityMode: String = "auto",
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
    val deepPersonalizationActive: Boolean = false,
    val secondaryThemeColor: Int = 0,
    val secondaryThemeColorNight: Int = 0,
) {
    fun customIconPath(destination: MainDestination): String = when (destination) {
        MainDestination.Home -> navIconHome
        MainDestination.Bookshelf -> navIconBookshelf
        MainDestination.Explore -> navIconExplore
        MainDestination.Rss -> navIconRss
        MainDestination.My -> navIconMy
        MainDestination.Statistics, MainDestination.Achievement,
        MainDestination.Notes, MainDestination.Authors -> ""
    }

    fun selectedCustomIconPath(destination: MainDestination): String = when (destination) {
        MainDestination.Home -> navIconHomeSelected
        MainDestination.Bookshelf -> navIconBookshelfSelected
        MainDestination.Explore -> navIconExploreSelected
        MainDestination.Rss -> navIconRssSelected
        MainDestination.My -> navIconMySelected
        MainDestination.Statistics, MainDestination.Achievement,
        MainDestination.Notes, MainDestination.Authors -> ""
    }
}

@Stable
data class MainRecentBookUi(
    val bookUrl: String,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
    /** 整本书的阅读进度 0..1；附件条右侧圆环用它画百分比。 */
    val progress: Float = 0f,
)

sealed interface MainUiIntent {
    data object OpenRecentBook : MainUiIntent
    data class SetNavigationRailExpanded(val expanded: Boolean) : MainUiIntent
    data class HandlePreferenceClick(val event: PrefClickEvent) : MainUiIntent
}

sealed interface MainEffect {
    data class OpenBook(val book: Book) : MainEffect
    data class OpenUrl(val url: String) : MainEffect
    data class CopyUrl(val url: String) : MainEffect
    data class StartActivity(val destination: Class<*>, val configTag: String? = null) : MainEffect
    data object ExitApp : MainEffect
    data object NavigateToReadRecord : MainEffect
    data object NavigateToHighlightTagRule : MainEffect
    data object NavigateToTagLibrary : MainEffect
    data object NavigateToAbout : MainEffect
}
