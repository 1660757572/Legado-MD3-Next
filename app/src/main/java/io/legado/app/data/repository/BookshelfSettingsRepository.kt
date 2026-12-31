package io.legado.app.data.repository

import androidx.datastore.preferences.core.Preferences
import io.legado.app.constant.PreferKey
import io.legado.app.data.entities.BookGroup
import io.legado.app.domain.gateway.BookshelfSettingsGateway
import io.legado.app.domain.model.settings.BookshelfHeaderStyle
import io.legado.app.domain.model.settings.BookshelfSettings
import io.legado.app.help.config.AppConfigStore
import io.legado.app.help.config.compatDsBoolean
import io.legado.app.help.config.compatDsString
import io.legado.app.help.config.compatDsInt
import io.legado.app.help.config.compatDsLong
import io.legado.app.help.config.rawPrefValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class BookshelfSettingsRepository : BookshelfSettingsGateway {
    override val currentSettings: BookshelfSettings
        get() = AppConfigStore.preferences.toBookshelfSettings()

    override val settings: Flow<BookshelfSettings> = AppConfigStore.preferencesFlow
        .map(Preferences::toBookshelfSettings)
        .distinctUntilChanged()

    override suspend fun update(transform: (BookshelfSettings) -> BookshelfSettings) {
        AppConfigStore.atomicUpdate(
            read = Preferences::toBookshelfSettings,
            toPrefMap = BookshelfSettings::toPrefMap,
            transform = transform,
        )
    }
}

internal fun Preferences.toBookshelfSettings() = BookshelfSettings(
    bookGroupStyle = compatDsInt(PreferKey.bookGroupStyle) ?: 0,
    hideEmptyGroups = compatDsBoolean(PreferKey.hideEmptyGroups) ?: true,
    bookshelfSort = compatDsInt(PreferKey.bookshelfSort) ?: 0,
    bookshelfSortOrder = compatDsInt(PreferKey.bookshelfSortOrder) ?: 1,
    bookshelfAlphabetIndex = compatDsBoolean(PreferKey.bookshelfAlphabetIndex) ?: false,
    showUnread = compatDsBoolean(PreferKey.showUnread) ?: true,
    showUnreadNew = compatDsBoolean(PreferKey.showUnreadNew) ?: true,
    showDropBadge = compatDsBoolean(PreferKey.showDropBadge) ?: true,
    showRatingBadge = compatDsBoolean(PreferKey.showRatingBadge) ?: true,
    showTip = compatDsBoolean(PreferKey.showTip) ?: false,
    showBookCount = compatDsBoolean(PreferKey.showBookCount) ?: true,
    showLastUpdateTime = compatDsBoolean(PreferKey.showLastUpdateTime) ?: false,
    showBookIntro = compatDsBoolean(PreferKey.showBookIntro) ?: false,
    bookshelfShowIntro = compatDsBoolean(PreferKey.bookshelfShowIntro) ?: true,
    bookshelfShowTag = compatDsBoolean(PreferKey.bookshelfShowTag) ?: true,
    bookshelfShowCustomTags = compatDsBoolean(PreferKey.bookshelfShowCustomTags) ?: true,
    bookshelfShowSourceTags = compatDsBoolean(PreferKey.bookshelfShowSourceTags) ?: true,
    bookshelfShowWordCount = compatDsBoolean(PreferKey.bookshelfShowWordCount) ?: true,
    bookshelfShowLatestChapter = compatDsBoolean(PreferKey.bookshelfShowLatestChapter) ?: true,
    bookshelfIntroMaxLines = compatDsInt(PreferKey.bookshelfIntroMaxLines) ?: 0,
    showWaitUpCount = compatDsBoolean(PreferKey.showWaitUpCount) ?: false,
    showBookshelfFastScroller = compatDsBoolean(PreferKey.showBookshelfFastScroller) ?: false,
    shouldShowExpandButton = compatDsBoolean(PreferKey.shouldShowExpandButton) ?: false,
    bookshelfRefreshingLimit = compatDsInt(PreferKey.bookshelfRefreshingLimit) ?: 0,
    bookshelfLayoutModePortrait = compatDsInt(PreferKey.bookshelfLayoutModePortrait) ?: 1,
    bookshelfLayoutGridPortrait = compatDsInt(PreferKey.bookshelfLayoutGridPortrait) ?: 3,
    bookshelfLayoutModeLandscape = compatDsInt(PreferKey.bookshelfLayoutModeLandscape) ?: 1,
    bookshelfLayoutGridLandscape = compatDsInt(PreferKey.bookshelfLayoutGridLandscape) ?: 7,
    bookshelfLayoutListPortrait = compatDsInt(PreferKey.bookshelfLayoutListPortrait) ?: 1,
    bookshelfLayoutListLandscape = compatDsInt(PreferKey.bookshelfLayoutListLandscape) ?: 1,
    bookshelfFolderLayoutModePortrait = compatDsInt(PreferKey.bookshelfFolderLayoutModePortrait) ?: 1,
    bookshelfFolderLayoutGridPortrait = compatDsInt(PreferKey.bookshelfFolderLayoutGridPortrait) ?: 3,
    bookshelfFolderLayoutModeLandscape = compatDsInt(PreferKey.bookshelfFolderLayoutModeLandscape) ?: 1,
    bookshelfFolderLayoutGridLandscape = compatDsInt(PreferKey.bookshelfFolderLayoutGridLandscape) ?: 7,
    bookshelfFolderLayoutListPortrait = compatDsInt(PreferKey.bookshelfFolderLayoutListPortrait) ?: 1,
    bookshelfFolderLayoutListLandscape = compatDsInt(PreferKey.bookshelfFolderLayoutListLandscape) ?: 1,
    bookshelfGridLayout = compatDsInt(PreferKey.bookshelfGridLayout) ?: 0,
    bookshelfLayoutCompact = compatDsBoolean(PreferKey.bookshelfLayoutCompact) ?: false,
    bookshelfListCoverCenter = compatDsBoolean(PreferKey.bookshelfListCoverCenter) ?: true,
    bookshelfListIntroBelowContent = compatDsBoolean(PreferKey.bookshelfListIntroBelowContent)
        ?: false,
    bookshelfShowDivider = compatDsBoolean(PreferKey.bookshelfShowDivider) ?: true,
    bookshelfTitleSmallFont = compatDsBoolean(PreferKey.bookshelfTitleSmallFont) ?: false,
    bookshelfTitleCenter = compatDsBoolean(PreferKey.bookshelfTitleCenter) ?: true,
    bookshelfTitleMaxLines = compatDsInt(PreferKey.bookshelfTitleMaxLines) ?: 2,
    bookshelfCoverShadow = compatDsBoolean(PreferKey.bookshelfCoverShadow) ?: false,
    // 新键优先；旧版本只有布尔开关，读不到新键时按旧的立体书架开关迁移一次。
    bookshelfHeaderStyle = BookshelfHeaderStyle.fromStorage(
        compatDsString(PreferKey.bookshelfHeaderStyle),
    ) ?: if (compatDsBoolean(PreferKey.bookshelfDimensionalShelf) == true) {
        BookshelfHeaderStyle.Dimensional
    } else {
        BookshelfHeaderStyle.Hidden
    },
    bookshelfDimensionalShelfOpenDetail =
        compatDsBoolean(PreferKey.bookshelfDimensionalShelfOpenDetail) ?: true,
    bookshelfDimensionalShelfImmersive =
        compatDsBoolean(PreferKey.bookshelfDimensionalShelfImmersive) ?: false,
    bookshelfDimensionalShelfHaptic =
        compatDsBoolean(PreferKey.bookshelfDimensionalShelfHaptic) ?: true,
    bookshelfDimensionalShelfSerifTitle =
        compatDsBoolean(PreferKey.bookshelfDimensionalShelfSerifTitle) ?: false,
    bookshelfSpineEffect = compatDsBoolean(PreferKey.bookshelfSpineEffect) ?: false,
    bookshelfCoverShadowStrength =
        (compatDsInt(PreferKey.bookshelfCoverShadowStrength) ?: 40).coerceIn(0, 100),
    bookshelfCardColor = compatDsInt(PreferKey.bookshelfCardColor) ?: 0,
    bookshelfCardColorDark = compatDsInt(PreferKey.bookshelfCardColorDark) ?: 0,
    bookshelfGroupListStyle = compatDsInt(PreferKey.bookshelfGroupListStyle) ?: 0,
    bookshelfGroupCoverCount = compatDsInt(PreferKey.bookshelfGroupCoverCount) ?: 4,
    bookshelfListCoverWidth = compatDsInt(PreferKey.bookshelfListCoverWidth) ?: 84,
    bookshelfGridCoverWidth = compatDsInt(PreferKey.bookshelfGridCoverWidth) ?: 120,
    bookshelfBadgePosition = (compatDsInt(PreferKey.bookshelfBadgePosition) ?: 0).coerceIn(0, 3),
    bookshelfTypeBadgePosition =
        (compatDsInt(PreferKey.bookshelfTypeBadgePosition) ?: 3).coerceIn(0, 3),
    bookshelfGridFixedColumns = compatDsBoolean(PreferKey.bookshelfGridFixedColumns) ?: true,
    bookshelfGridFixedCoverWidth = compatDsBoolean(PreferKey.bookshelfGridFixedCoverWidth) ?: true,
    bookshelfGridImmersive = compatDsBoolean(PreferKey.bookshelfGridImmersive) ?: false,
    bookshelfCoverCornerTopStart =
        (compatDsInt(PreferKey.bookshelfCoverCornerTopStart) ?: 4).coerceIn(0, 48),
    bookshelfCoverCornerTopEnd =
        (compatDsInt(PreferKey.bookshelfCoverCornerTopEnd) ?: 4).coerceIn(0, 48),
    bookshelfCoverCornerBottomEnd =
        (compatDsInt(PreferKey.bookshelfCoverCornerBottomEnd) ?: 4).coerceIn(0, 48),
    bookshelfCoverCornerBottomStart =
        (compatDsInt(PreferKey.bookshelfCoverCornerBottomStart) ?: 4).coerceIn(0, 48),
    bookshelfSearchActionDirectToSearch = compatDsBoolean(PreferKey.bookshelfSearchActionDirectToSearch) ?: true,
    bookshelfSearchShowKeyboard = compatDsBoolean(PreferKey.bookshelfSearchShowKeyboard) ?: true,
    autoRefreshBook = compatDsBoolean(PreferKey.autoRefresh) ?: false,
    saveTabPosition = compatDsLong(PreferKey.bookshelfSelectedGroupId)
        ?: (rawPrefValue(PreferKey.saveTabPosition) as? Long)
        ?: BookGroup.IdAll,
)

internal fun BookshelfSettings.toPrefMap(): Map<String, Any?> = mapOf(
    PreferKey.bookGroupStyle to bookGroupStyle,
    PreferKey.hideEmptyGroups to hideEmptyGroups,
    PreferKey.bookshelfSort to bookshelfSort,
    PreferKey.bookshelfSortOrder to bookshelfSortOrder,
    PreferKey.bookshelfAlphabetIndex to bookshelfAlphabetIndex,
    PreferKey.showUnread to showUnread,
    PreferKey.showUnreadNew to showUnreadNew,
    PreferKey.showDropBadge to showDropBadge,
    PreferKey.showRatingBadge to showRatingBadge,
    PreferKey.showTip to showTip,
    PreferKey.showBookCount to showBookCount,
    PreferKey.showLastUpdateTime to showLastUpdateTime,
    PreferKey.showBookIntro to showBookIntro,
    PreferKey.bookshelfShowIntro to bookshelfShowIntro,
    PreferKey.bookshelfShowTag to bookshelfShowTag,
    PreferKey.bookshelfShowCustomTags to bookshelfShowCustomTags,
    PreferKey.bookshelfShowSourceTags to bookshelfShowSourceTags,
    PreferKey.bookshelfShowWordCount to bookshelfShowWordCount,
    PreferKey.bookshelfShowLatestChapter to bookshelfShowLatestChapter,
    PreferKey.bookshelfIntroMaxLines to bookshelfIntroMaxLines,
    PreferKey.showWaitUpCount to showWaitUpCount,
    PreferKey.showBookshelfFastScroller to showBookshelfFastScroller,
    PreferKey.shouldShowExpandButton to shouldShowExpandButton,
    PreferKey.bookshelfRefreshingLimit to bookshelfRefreshingLimit,
    PreferKey.bookshelfLayoutModePortrait to bookshelfLayoutModePortrait,
    PreferKey.bookshelfLayoutGridPortrait to bookshelfLayoutGridPortrait,
    PreferKey.bookshelfLayoutModeLandscape to bookshelfLayoutModeLandscape,
    PreferKey.bookshelfLayoutGridLandscape to bookshelfLayoutGridLandscape,
    PreferKey.bookshelfLayoutListPortrait to bookshelfLayoutListPortrait,
    PreferKey.bookshelfLayoutListLandscape to bookshelfLayoutListLandscape,
    PreferKey.bookshelfFolderLayoutModePortrait to bookshelfFolderLayoutModePortrait,
    PreferKey.bookshelfFolderLayoutGridPortrait to bookshelfFolderLayoutGridPortrait,
    PreferKey.bookshelfFolderLayoutModeLandscape to bookshelfFolderLayoutModeLandscape,
    PreferKey.bookshelfFolderLayoutGridLandscape to bookshelfFolderLayoutGridLandscape,
    PreferKey.bookshelfFolderLayoutListPortrait to bookshelfFolderLayoutListPortrait,
    PreferKey.bookshelfFolderLayoutListLandscape to bookshelfFolderLayoutListLandscape,
    PreferKey.bookshelfGridLayout to bookshelfGridLayout,
    PreferKey.bookshelfLayoutCompact to bookshelfLayoutCompact,
    PreferKey.bookshelfListCoverCenter to bookshelfListCoverCenter,
    PreferKey.bookshelfListIntroBelowContent to bookshelfListIntroBelowContent,
    PreferKey.bookshelfShowDivider to bookshelfShowDivider,
    PreferKey.bookshelfTitleSmallFont to bookshelfTitleSmallFont,
    PreferKey.bookshelfTitleCenter to bookshelfTitleCenter,
    PreferKey.bookshelfTitleMaxLines to bookshelfTitleMaxLines,
    PreferKey.bookshelfCoverShadow to bookshelfCoverShadow,
    PreferKey.bookshelfHeaderStyle to bookshelfHeaderStyle.storageValue,
    // 旧布尔键继续同步，保证旧备份/旧版本回退时仍能还原立体书架。
    PreferKey.bookshelfDimensionalShelf to bookshelfDimensionalShelf,
    PreferKey.bookshelfDimensionalShelfOpenDetail to bookshelfDimensionalShelfOpenDetail,
    PreferKey.bookshelfDimensionalShelfImmersive to bookshelfDimensionalShelfImmersive,
    PreferKey.bookshelfDimensionalShelfHaptic to bookshelfDimensionalShelfHaptic,
    PreferKey.bookshelfDimensionalShelfSerifTitle to bookshelfDimensionalShelfSerifTitle,
    PreferKey.bookshelfSpineEffect to bookshelfSpineEffect,
    PreferKey.bookshelfCoverShadowStrength to bookshelfCoverShadowStrength,
    PreferKey.bookshelfCardColor to bookshelfCardColor,
    PreferKey.bookshelfCardColorDark to bookshelfCardColorDark,
    PreferKey.bookshelfGroupListStyle to bookshelfGroupListStyle,
    PreferKey.bookshelfGroupCoverCount to bookshelfGroupCoverCount,
    PreferKey.bookshelfListCoverWidth to bookshelfListCoverWidth,
    PreferKey.bookshelfGridCoverWidth to bookshelfGridCoverWidth,
    PreferKey.bookshelfBadgePosition to bookshelfBadgePosition,
    PreferKey.bookshelfTypeBadgePosition to bookshelfTypeBadgePosition,
    PreferKey.bookshelfCoverCornerTopStart to bookshelfCoverCornerTopStart,
    PreferKey.bookshelfCoverCornerTopEnd to bookshelfCoverCornerTopEnd,
    PreferKey.bookshelfCoverCornerBottomEnd to bookshelfCoverCornerBottomEnd,
    PreferKey.bookshelfCoverCornerBottomStart to bookshelfCoverCornerBottomStart,
    PreferKey.bookshelfGridFixedColumns to bookshelfGridFixedColumns,
    PreferKey.bookshelfGridFixedCoverWidth to bookshelfGridFixedCoverWidth,
    PreferKey.bookshelfGridImmersive to bookshelfGridImmersive,
    PreferKey.bookshelfSearchActionDirectToSearch to bookshelfSearchActionDirectToSearch,
    PreferKey.bookshelfSearchShowKeyboard to bookshelfSearchShowKeyboard,
    PreferKey.autoRefresh to autoRefreshBook,
    PreferKey.bookshelfSelectedGroupId to saveTabPosition,
)
