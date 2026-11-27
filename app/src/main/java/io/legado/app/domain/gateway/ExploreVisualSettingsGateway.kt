package io.legado.app.domain.gateway

import io.legado.app.domain.model.settings.ExploreVisualSettings

interface ExploreVisualSettingsGateway {
    suspend fun current(): ExploreVisualSettings
    suspend fun update(transform: (ExploreVisualSettings) -> ExploreVisualSettings)
}
