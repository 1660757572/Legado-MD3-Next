package io.legado.app.data.repository

import io.legado.app.data.local.preferences.LocalPreferencesKeys
import io.legado.app.domain.gateway.ExploreVisualSettingsGateway
import io.legado.app.domain.model.settings.ExploreVisualSettings
import kotlinx.coroutines.flow.first

class ExploreVisualSettingsRepository(
    private val settingsRepository: SettingsRepository,
) : ExploreVisualSettingsGateway {

    override suspend fun current(): ExploreVisualSettings = ExploreVisualSettings(
        gridStyle = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_GRID_STYLE, 0,
        ).first(),
        titleSmallFont = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_TITLE_SMALL_FONT, false,
        ).first(),
        titleCenter = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_TITLE_CENTER, true,
        ).first(),
        titleMaxLines = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_TITLE_MAX_LINES, 2,
        ).first(),
        coverShadow = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_COVER_SHADOW, false,
        ).first(),
        coverShadowStrength = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_COVER_SHADOW_STRENGTH, 40,
        ).first(),
        coverCorner = settingsRepository.getPreference(
            LocalPreferencesKeys.EXPLORE_COVER_CORNER, 4f,
        ).first(),
    )

    override suspend fun update(transform: (ExploreVisualSettings) -> ExploreVisualSettings) {
        val next = transform(current())
        settingsRepository.updatePreference(LocalPreferencesKeys.EXPLORE_GRID_STYLE, next.gridStyle)
        settingsRepository.updatePreference(
            LocalPreferencesKeys.EXPLORE_TITLE_SMALL_FONT, next.titleSmallFont,
        )
        settingsRepository.updatePreference(
            LocalPreferencesKeys.EXPLORE_TITLE_CENTER, next.titleCenter,
        )
        settingsRepository.updatePreference(
            LocalPreferencesKeys.EXPLORE_TITLE_MAX_LINES, next.titleMaxLines,
        )
        settingsRepository.updatePreference(
            LocalPreferencesKeys.EXPLORE_COVER_SHADOW, next.coverShadow,
        )
        settingsRepository.updatePreference(
            LocalPreferencesKeys.EXPLORE_COVER_SHADOW_STRENGTH, next.coverShadowStrength,
        )
        settingsRepository.updatePreference(
            LocalPreferencesKeys.EXPLORE_COVER_CORNER, next.coverCorner,
        )
    }
}
