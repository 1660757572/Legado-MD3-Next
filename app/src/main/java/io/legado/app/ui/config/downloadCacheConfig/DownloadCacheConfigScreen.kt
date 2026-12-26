package io.legado.app.ui.config.downloadCacheConfig

import io.legado.app.feature.settings.search.SearchableSetting
import io.legado.app.feature.settings.search.SearchableSettingsList
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.model.CacheBook
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.InputSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.text.AnimatedText
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import org.koin.androidx.compose.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ui.feice.mochi.basic.MochiSkeleton
import ui.feice.mochi.shape.MochiRoundedRectangle

@Composable
fun DownloadCacheConfigRouteScreen(
    onBackClick: () -> Unit,
    onNavigateToMaintenance: () -> Unit,
    viewModel: DownloadCacheConfigViewModel = koinViewModel(),
) {
    DownloadCacheConfigScreen(
        state = viewModel.uiState.collectAsStateWithLifecycle().value,
        onIntent = viewModel::onIntent,
        onBackClick = onBackClick,
        onNavigateToMaintenance = onNavigateToMaintenance,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadCacheConfigScreen(
    state: DownloadCacheConfigUiState,
    onIntent: (DownloadCacheConfigIntent) -> Unit,
    onBackClick: () -> Unit,
    onNavigateToMaintenance: () -> Unit,
) {
    val settings = state.settings
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.download_cache_config),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBackClick)
                }
            )
        }
    ) { paddingValues ->
        SearchableSettingsList(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding(),
                bottom = 120.dp
            )
        ) {
            item {
                HttpCacheOverviewCard(
                    coverCacheSizeMb = state.coverCacheSizeMb,
                    mangaCacheSizeMb = state.mangaCacheSizeMb,
                    bookCacheSizeMb = state.bookCacheSizeMb,
                    fontCacheSizeMb = state.fontCacheSizeMb,
                    isLoading = state.cacheSizesLoading,
                    onClearCoverCache = {
                        onIntent(
                            DownloadCacheConfigIntent.ShowDialog(
                                DownloadCacheConfigDialog.ClearCoverCache
                            )
                        )
                    },
                    onClearMangaCache = {
                        onIntent(
                            DownloadCacheConfigIntent.ShowDialog(
                                DownloadCacheConfigDialog.ClearMangaCache
                            )
                        )
                    },
                )

                SplicedColumnGroup(title = stringResource(R.string.cache_management)) {
                    SwitchSettingItem(
                        title = stringResource(R.string.auto_clean_book_cache),
                        description = stringResource(R.string.auto_clean_book_cache_summary),
                        checked = settings.autoCleanBookCache,
                        onCheckedChange = {
                            onIntent(DownloadCacheConfigIntent.SetAutoCleanBookCache(it))
                        }
                    )
                }

                SplicedColumnGroup(title = stringResource(R.string.download_setting)) {
                    SearchableSetting("download.threads_num_title") {
                        SliderSettingItem(
                            title = stringResource(R.string.threads_num_title),
                            description = stringResource(R.string.threads_num_summary),
                            value = settings.threadCount.toFloat(),
                            defaultValue = 8f,
                            valueRange = 1f..256f,
                            onValueChange = {
                                onIntent(DownloadCacheConfigIntent.SetThreadCount(it.toInt()))
                            }
                        )
                    }

                    SearchableSetting("download.cache_book_threads_num_title") {
                        SliderSettingItem(
                            title = stringResource(R.string.cache_book_threads_num_title),
                            description = stringResource(R.string.cache_book_threads_num_summary),
                            value = settings.cacheBookThreadCount
                                .coerceIn(1, CacheBook.maxDownloadConcurrency)
                                .toFloat(),
                            defaultValue = CacheBook.maxDownloadConcurrency.toFloat(),
                            valueRange = 1f..CacheBook.maxDownloadConcurrency.toFloat(),
                            onValueChange = {
                                onIntent(
                                    DownloadCacheConfigIntent.SetCacheBookThreadCount(it.toInt())
                                )
                            }
                        )
                    }

                    SearchableSetting("download.pre_download") {
                        SliderSettingItem(
                            title = stringResource(R.string.pre_download),
                            description = stringResource(
                                R.string.pre_download_s,
                                settings.preDownloadNum
                            ),
                            value = settings.preDownloadNum.toFloat(),
                            defaultValue = 10f,
                            valueRange = 0f..100f,
                            onValueChange = {
                                onIntent(DownloadCacheConfigIntent.SetPreDownloadNum(it.toInt()))
                            }
                        )
                    }

                    SearchableSetting("download.pre_download_prev") {
                        SliderSettingItem(
                            title = stringResource(R.string.pre_download_prev),
                            description = stringResource(
                                R.string.pre_download_prev_s,
                                settings.preDownloadNumPrev
                            ),
                            value = settings.preDownloadNumPrev.toFloat(),
                            defaultValue = 0f,
                            valueRange = 0f..100f,
                            onValueChange = {
                                onIntent(DownloadCacheConfigIntent.SetPreDownloadNumPrev(it.toInt()))
                            }
                        )
                    }
                }

                SplicedColumnGroup(title = stringResource(R.string.image_cache)) {
                    SearchableSetting("download.bitmap_cache_size") {
                        SliderSettingItem(
                            title = stringResource(R.string.bitmap_cache_size),
                            description = stringResource(
                                R.string.bitmap_cache_size_summary,
                                settings.bitmapCacheSize
                            ),
                            value = settings.bitmapCacheSize.toFloat(),
                            defaultValue = 32f,
                            valueRange = 1f..2047f,
                            onValueChange = {
                                onIntent(DownloadCacheConfigIntent.SetBitmapCacheSize(it.toInt()))
                            }
                        )
                    }

                    SearchableSetting("download.image_retain_number") {
                        SliderSettingItem(
                            title = stringResource(R.string.image_retain_number),
                            description = stringResource(
                                R.string.image_retain_number_summary,
                                settings.imageRetainNum
                            ),
                            value = settings.imageRetainNum.toFloat(),
                            defaultValue = 10f,
                            valueRange = 0f..100f,
                            onValueChange = {
                                onIntent(DownloadCacheConfigIntent.SetImageRetainNum(it.toInt()))
                            }
                        )
                    }
                }

                SplicedColumnGroup(title = stringResource(R.string.network)) {
                    SearchableSetting("download.user_agent") {
                        InputSettingItem(
                            title = stringResource(R.string.user_agent),
                            value = settings.userAgent,
                            onConfirm = { onIntent(DownloadCacheConfigIntent.SetUserAgent(it)) }
                        )
                    }

                    SwitchSettingItem(
                        title = "Cronet",
                        description = stringResource(R.string.pref_cronet_summary),
                        checked = settings.cronetEnabled,
                        onCheckedChange = {
                            onIntent(DownloadCacheConfigIntent.SetCronetEnabled(it))
                        }
                    )
                }

                SplicedColumnGroup(title = stringResource(R.string.other_setting)) {
                    SearchableSetting("download.clear_cache") {
                        ClickableSettingItem(
                            title = stringResource(R.string.clear_cache),
                            description = stringResource(R.string.clear_cache_summary),
                            onClick = {
                                onIntent(
                                    DownloadCacheConfigIntent.ShowDialog(
                                        DownloadCacheConfigDialog.ClearBookCache
                                    )
                                )
                            }
                        )
                    }

                    SearchableSetting("download.shrink_database") {
                        ClickableSettingItem(
                            title = stringResource(R.string.shrink_database),
                            description = stringResource(R.string.shrink_database_summary),
                            onClick = {
                                onIntent(
                                    DownloadCacheConfigIntent.ShowDialog(
                                        DownloadCacheConfigDialog.ShrinkDatabase
                                    )
                                )
                            }
                        )
                    }
                    SearchableSetting("download.cache_maintenance_title") {
                        ClickableSettingItem(
                            title = stringResource(R.string.cache_maintenance_title),
                            description = stringResource(R.string.cache_maintenance_summary),
                            onClick = onNavigateToMaintenance,
                        )
                    }
                }
            }
        }

        AppAlertDialog(
            show = state.dialog == DownloadCacheConfigDialog.ClearBookCache,
            onDismissRequest = { onIntent(DownloadCacheConfigIntent.DismissDialog) },
            title = stringResource(R.string.clear_cache),
            text = stringResource(R.string.sure_del),
            onConfirm = {
                onIntent(DownloadCacheConfigIntent.ConfirmDialog)
            },
            onDismiss = { onIntent(DownloadCacheConfigIntent.DismissDialog) }
        )

        AppAlertDialog(
            show = state.dialog == DownloadCacheConfigDialog.ClearCoverCache,
            onDismissRequest = { onIntent(DownloadCacheConfigIntent.DismissDialog) },
            title = stringResource(R.string.cover_cache),
            text = stringResource(R.string.sure_del),
            onConfirm = {
                onIntent(DownloadCacheConfigIntent.ConfirmDialog)
            },
            onDismiss = { onIntent(DownloadCacheConfigIntent.DismissDialog) }
        )

        AppAlertDialog(
            show = state.dialog == DownloadCacheConfigDialog.ClearMangaCache,
            onDismissRequest = { onIntent(DownloadCacheConfigIntent.DismissDialog) },
            title = stringResource(R.string.manga_cache),
            text = stringResource(R.string.sure_del),
            onConfirm = {
                onIntent(DownloadCacheConfigIntent.ConfirmDialog)
            },
            onDismiss = { onIntent(DownloadCacheConfigIntent.DismissDialog) }
        )

        AppAlertDialog(
            show = state.dialog == DownloadCacheConfigDialog.ShrinkDatabase,
            onDismissRequest = { onIntent(DownloadCacheConfigIntent.DismissDialog) },
            title = stringResource(R.string.shrink_database),
            text = stringResource(R.string.sure),
            onConfirm = {
                onIntent(DownloadCacheConfigIntent.ConfirmDialog)
            },
            onDismiss = { onIntent(DownloadCacheConfigIntent.DismissDialog) }
        )
    }
}

@Composable
private fun HttpCacheOverviewCard(
    coverCacheSizeMb: Double,
    mangaCacheSizeMb: Double,
    bookCacheSizeMb: Double,
    fontCacheSizeMb: Double,
    isLoading: Boolean,
    onClearCoverCache: () -> Unit,
    onClearMangaCache: () -> Unit,
) {
    val totalMb = coverCacheSizeMb + mangaCacheSizeMb + bookCacheSizeMb + fontCacheSizeMb
    val coverColor = LegadoTheme.colorScheme.primary
    val mangaColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.65f)
    val bookColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.4f)
    val fontColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.2f)
    val coverTarget = if (!isLoading && totalMb > 0.0) (coverCacheSizeMb / totalMb).toFloat() else 0f
    val mangaTarget = if (!isLoading && totalMb > 0.0) (mangaCacheSizeMb / totalMb).toFloat() else 0f
    val bookTarget = if (!isLoading && totalMb > 0.0) (bookCacheSizeMb / totalMb).toFloat() else 0f
    val fontTarget = if (!isLoading && totalMb > 0.0) (fontCacheSizeMb / totalMb).toFloat() else 0f
    val coverFraction by animateFloatAsState(coverTarget, tween(600), label = "coverCacheFraction")
    val mangaFraction by animateFloatAsState(mangaTarget, tween(600), label = "mangaCacheFraction")
    val bookFraction by animateFloatAsState(bookTarget, tween(600), label = "bookCacheFraction")
    val fontFraction by animateFloatAsState(fontTarget, tween(600), label = "fontCacheFraction")
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            AppText(
                text = stringResource(R.string.cache_usage),
                style = LegadoTheme.typography.titleSmallEmphasized,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    AppText(
                        text = stringResource(R.string.http_cache_current_usage),
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(contentAlignment = Alignment.CenterStart) {
                        AnimatedText(
                            // 加载期间用占位值保持节点存在但透明；数据到位时文字从占位值
                            // 变成真实占用，逐字符 Mochi 文字动画才会真正播放。
                            text = if (isLoading) "0.00 MB" else formatCacheSize(totalMb),
                            modifier = Modifier.alpha(if (isLoading) 0f else 1f),
                            style = LegadoTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        if (isLoading) {
                            CacheValueSkeleton(width = 104.dp, height = 26.dp)
                        }
                    }
                }
                AppText(
                    text = stringResource(R.string.http_cache_local_only),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(LegadoTheme.colorScheme.surfaceContainerHigh),
            ) {
                val barWidth = maxWidth
                Row(modifier = Modifier.fillMaxSize()) {
                    CacheSegment(coverFraction, barWidth, coverColor)
                    CacheSegment(mangaFraction, barWidth, mangaColor)
                    CacheSegment(bookFraction, barWidth, bookColor)
                    CacheSegment(fontFraction, barWidth, fontColor)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CacheLegend(
                    color = coverColor,
                    label = stringResource(R.string.cover_cache),
                    sizeText = formatCacheSize(coverCacheSizeMb),
                    isLoading = isLoading,
                )
                CacheLegend(
                    color = mangaColor,
                    label = stringResource(R.string.manga_cache),
                    sizeText = formatCacheSize(mangaCacheSizeMb),
                    isLoading = isLoading,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CacheLegend(
                    color = bookColor,
                    label = stringResource(R.string.book_cache_size),
                    sizeText = formatCacheSize(bookCacheSizeMb),
                    isLoading = isLoading,
                )
                CacheLegend(
                    color = fontColor,
                    label = stringResource(R.string.font_cache_size),
                    sizeText = formatCacheSize(fontCacheSizeMb),
                    isLoading = isLoading,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            SearchableSetting("download.cover_cache") {
                CacheClearRow(
                    title = stringResource(R.string.cover_cache),
                    sizeText = formatCacheSize(coverCacheSizeMb),
                    enabled = !isLoading && coverCacheSizeMb > 0.0,
                    isLoading = isLoading,
                    onClick = onClearCoverCache,
                )
            }
            SearchableSetting("download.manga_cache") {
                CacheClearRow(
                    title = stringResource(R.string.manga_cache),
                    sizeText = formatCacheSize(mangaCacheSizeMb),
                    enabled = !isLoading && mangaCacheSizeMb > 0.0,
                    isLoading = isLoading,
                    onClick = onClearMangaCache,
                )
            }
        }
    }
}

@Composable
private fun RowScope.CacheSegment(fraction: Float, containerWidth: Dp, color: androidx.compose.ui.graphics.Color) {
    if (fraction <= 0.001f) return
    Box(
        modifier = Modifier
            .width(containerWidth * fraction.coerceIn(0f, 1f))
            .fillMaxHeight()
            .background(color)
    )
}

@Composable
private fun CacheLegend(
    color: androidx.compose.ui.graphics.Color,
    label: String,
    sizeText: String,
    isLoading: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        AppText(
            text = label,
            style = LegadoTheme.typography.labelSmall,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Box(contentAlignment = Alignment.CenterStart) {
            AnimatedText(
                text = if (isLoading) "0.00 MB" else sizeText,
                modifier = Modifier.alpha(if (isLoading) 0f else 1f),
                style = LegadoTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            if (isLoading) {
                CacheValueSkeleton(width = 42.dp, height = 11.dp)
            }
        }
    }
}

@Composable
private fun CacheValueSkeleton(width: Dp, height: Dp) {
    MochiSkeleton(
        loading = true,
        shape = MochiRoundedRectangle(6.dp),
        modifier = Modifier.size(width, height),
    ) {
        Spacer(modifier = Modifier.size(width, height))
    }
}

@Composable
private fun CacheClearRow(
    title: String,
    sizeText: String,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            AppText(
                text = title,
                style = LegadoTheme.typography.bodyMedium,
            )
            Box(contentAlignment = Alignment.CenterStart) {
                AnimatedText(
                    text = if (isLoading) "0.00 MB" else sizeText,
                    modifier = Modifier.alpha(if (isLoading) 0f else 1f),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (isLoading) {
                    CacheValueSkeleton(width = 52.dp, height = 12.dp)
                }
            }
        }
        AppText(
            text = stringResource(R.string.http_cache_clear),
            style = LegadoTheme.typography.labelLarge,
            color = if (enabled) {
                LegadoTheme.colorScheme.primary
            } else {
                LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            },
        )
    }
}

private fun formatCacheSize(sizeMb: Double): String =
    when {
        sizeMb <= 0.0 -> "0 MB"
        sizeMb >= 100.0 -> "%.0f MB".format(sizeMb)
        else -> "%.2f MB".format(sizeMb)
    }
