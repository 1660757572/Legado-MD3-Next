package io.legado.app.ui.config.downloadCacheConfig

import io.legado.app.feature.settings.search.SearchableSetting
import io.legado.app.feature.settings.search.SearchableSettingsList
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import org.koin.androidx.compose.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
    onClearCoverCache: () -> Unit,
    onClearMangaCache: () -> Unit,
) {
    val totalMb = coverCacheSizeMb + mangaCacheSizeMb + bookCacheSizeMb + fontCacheSizeMb
    val coverColor = LegadoTheme.colorScheme.primary
    val mangaColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.65f)
    val bookColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.4f)
    val fontColor = LegadoTheme.colorScheme.primary.copy(alpha = 0.2f)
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
                    AppText(
                        text = formatCacheSize(totalMb),
                        style = LegadoTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                AppText(
                    text = stringResource(R.string.http_cache_local_only),
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            if (totalMb > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                ) {
                    CacheSegment(coverCacheSizeMb, coverColor)
                    CacheSegment(mangaCacheSizeMb, mangaColor)
                    CacheSegment(bookCacheSizeMb, bookColor)
                    CacheSegment(fontCacheSizeMb, fontColor)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(LegadoTheme.colorScheme.surfaceContainerHigh)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CacheLegend(
                    color = coverColor,
                    label = stringResource(R.string.cover_cache),
                    sizeText = formatCacheSize(coverCacheSizeMb),
                )
                CacheLegend(
                    color = mangaColor,
                    label = stringResource(R.string.manga_cache),
                    sizeText = formatCacheSize(mangaCacheSizeMb),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CacheLegend(
                    color = bookColor,
                    label = stringResource(R.string.book_cache_size),
                    sizeText = formatCacheSize(bookCacheSizeMb),
                )
                CacheLegend(
                    color = fontColor,
                    label = stringResource(R.string.font_cache_size),
                    sizeText = formatCacheSize(fontCacheSizeMb),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            SearchableSetting("download.cover_cache") {
                CacheClearRow(
                    title = stringResource(R.string.cover_cache),
                    sizeText = formatCacheSize(coverCacheSizeMb),
                    enabled = coverCacheSizeMb > 0.0,
                    onClick = onClearCoverCache,
                )
            }
            SearchableSetting("download.manga_cache") {
                CacheClearRow(
                    title = stringResource(R.string.manga_cache),
                    sizeText = formatCacheSize(mangaCacheSizeMb),
                    enabled = mangaCacheSizeMb > 0.0,
                    onClick = onClearMangaCache,
                )
            }
        }
    }
}

@Composable
private fun RowScope.CacheSegment(sizeMb: Double, color: androidx.compose.ui.graphics.Color) {
    if (sizeMb <= 0.0) return
    Box(
        modifier = Modifier
            .weight(sizeMb.toFloat())
            .fillMaxHeight()
            .background(color)
    )
}

@Composable
private fun CacheLegend(
    color: androidx.compose.ui.graphics.Color,
    label: String,
    sizeText: String,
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
        AppText(
            text = sizeText,
            style = LegadoTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CacheClearRow(
    title: String,
    sizeText: String,
    enabled: Boolean,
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
            AppText(
                text = sizeText,
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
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
