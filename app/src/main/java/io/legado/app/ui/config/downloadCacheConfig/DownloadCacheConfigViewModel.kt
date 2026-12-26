package io.legado.app.ui.config.downloadCacheConfig

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.domain.gateway.DownloadCacheSettingsGateway
import io.legado.app.domain.model.settings.DownloadCacheSettings
import io.legado.app.domain.usecase.ClearBookCacheUseCase
import io.legado.app.domain.usecase.ShrinkDatabaseUseCase
import io.legado.app.help.book.BookHelp
import io.legado.app.help.fontDir
import io.legado.app.help.http.HttpCacheType
import io.legado.app.help.http.clearHttpCache
import io.legado.app.help.http.getHttpCacheSize
import io.legado.app.model.CacheBook
import io.legado.app.model.ImageProvider
import io.legado.app.utils.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import splitties.init.appCtx
import java.io.File

class DownloadCacheConfigViewModel(
    private val clearBookCacheUseCase: ClearBookCacheUseCase,
    private val shrinkDatabaseUseCase: ShrinkDatabaseUseCase,
    private val settingsGateway: DownloadCacheSettingsGateway,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DownloadCacheConfigUiState(settings = settingsGateway.currentSettings)
    )
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsGateway.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        loadCacheSizes()
    }

    fun onIntent(intent: DownloadCacheConfigIntent) {
        when (intent) {
            is DownloadCacheConfigIntent.SetThreadCount ->
                update { it.copy(threadCount = intent.value) }
            is DownloadCacheConfigIntent.SetCacheBookThreadCount -> {
                val value = intent.value.coerceIn(1, CacheBook.maxDownloadConcurrency)
                update { it.copy(cacheBookThreadCount = value) }
            }
            is DownloadCacheConfigIntent.SetPreDownloadNum ->
                update { it.copy(preDownloadNum = intent.value) }
            is DownloadCacheConfigIntent.SetPreDownloadNumPrev ->
                update { it.copy(preDownloadNumPrev = intent.value) }
            is DownloadCacheConfigIntent.SetBitmapCacheSize -> {
                viewModelScope.launch {
                    settingsGateway.update { it.copy(bitmapCacheSize = intent.value) }
                    ImageProvider.bitmapLruCache.resize(ImageProvider.cacheSize)
                }
            }
            is DownloadCacheConfigIntent.SetImageRetainNum ->
                update { it.copy(imageRetainNum = intent.value) }
            is DownloadCacheConfigIntent.SetUserAgent ->
                update { it.copy(userAgent = intent.value) }
            is DownloadCacheConfigIntent.SetCronetEnabled ->
                update { it.copy(cronetEnabled = intent.value) }
            is DownloadCacheConfigIntent.SetAutoCleanBookCache ->
                update { it.copy(autoCleanBookCache = intent.value) }
            is DownloadCacheConfigIntent.ShowDialog ->
                _uiState.update { it.copy(dialog = intent.dialog) }
            DownloadCacheConfigIntent.DismissDialog ->
                _uiState.update { it.copy(dialog = null) }
            DownloadCacheConfigIntent.ConfirmDialog -> confirmDialog()
        }
    }

    private fun update(transform: (DownloadCacheSettings) -> DownloadCacheSettings) {
        viewModelScope.launch { settingsGateway.update(transform) }
    }

    private fun loadCacheSizes() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshCacheSizes()
        }
    }

    private fun refreshCacheSizes() {
        val cover = getHttpCacheSize(HttpCacheType.COVER) / BYTES_PER_MB
        val manga = getHttpCacheSize(HttpCacheType.MANGA) / BYTES_PER_MB
        val book = File(BookHelp.cachePath).directorySizeBytes() / BYTES_PER_MB
        val font = fontDir(appCtx).directorySizeBytes() / BYTES_PER_MB
        _uiState.update {
            it.copy(
                coverCacheSizeMb = cover,
                mangaCacheSizeMb = manga,
                bookCacheSizeMb = book,
                fontCacheSizeMb = font,
                cacheSizesLoading = false,
            )
        }
    }

    private fun confirmDialog() {
        val dialog = _uiState.value.dialog ?: return
        _uiState.update { it.copy(dialog = null) }
        viewModelScope.launch(Dispatchers.IO) {
            when (dialog) {
                DownloadCacheConfigDialog.ClearCoverCache -> clearHttpCache(HttpCacheType.COVER)
                DownloadCacheConfigDialog.ClearMangaCache -> clearHttpCache(HttpCacheType.MANGA)
                DownloadCacheConfigDialog.ClearBookCache -> {
                    clearBookCacheUseCase.executeAll()
                    FileUtils.delete(appCtx.cacheDir.absolutePath)
                    appCtx.externalCacheDir?.deleteRecursively()
                }
                DownloadCacheConfigDialog.ShrinkDatabase -> shrinkDatabaseUseCase.execute()
            }
            refreshCacheSizes()
        }
    }

    private fun File?.directorySizeBytes(): Double {
        val root = this ?: return 0.0
        if (!root.exists()) return 0.0
        return runCatching {
            root.walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length().toDouble() }
        }.getOrDefault(0.0)
    }

    private companion object {
        const val BYTES_PER_MB = 1024.0 * 1024.0
    }
}
