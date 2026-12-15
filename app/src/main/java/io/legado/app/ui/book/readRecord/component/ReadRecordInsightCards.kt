package io.legado.app.ui.book.readRecord.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.ui.book.readRecord.ReadCategoryRanking
import io.legado.app.ui.book.readRecord.ReadRecordFormatter
import io.legado.app.ui.book.readRecord.ReadingDayPart
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.AppThemeMode
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout
import io.legado.app.ui.widget.components.settingItem.TinySwitchSettingItem
import io.legado.app.ui.widget.components.text.AnimatedText
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import io.legado.app.ui.widget.components.text.AppText
import kotlin.math.roundToInt
import io.legado.app.ui.widget.components.icon.AppIcon

@Composable
fun ReadingTimeOfDayCard(
    hourlyMillis: List<Long>,
    mostReadHour: Int?,
    mostReadDayPart: ReadingDayPart?,
    averageStartMinute: Int?,
    nightShare: Float,
    modifier: Modifier = Modifier,
    applyAdaptiveHorizontalPadding: Boolean = true,
    horizontalPadding: Dp? = null,
) {
    val normalized = remember(hourlyMillis) {
        if (hourlyMillis.size == 24) hourlyMillis else List(24) { hourlyMillis.getOrElse(it) { 0L } }
    }
    val rawMax = normalized.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val scaleMax = when {
        rawMax < 15 * 60_000L -> 15 * 60_000L
        rawMax < 30 * 60_000L -> 30 * 60_000L
        rawMax < 60 * 60_000L -> 60 * 60_000L
        rawMax < 2 * 60 * 60_000L -> 2 * 60 * 60_000L
        rawMax < 4 * 60 * 60_000L -> 4 * 60 * 60_000L
        else -> ((rawMax + 60 * 60_000L - 1) / (60 * 60_000L)) * 60 * 60_000L
    }
    val peakLabel = mostReadHour?.let { formatHour(it) } ?: "—"
    val distributionDescription = stringResource(
        R.string.a11y_time_of_day_distribution,
        peakLabel,
    )

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (applyAdaptiveHorizontalPadding) {
                    Modifier.adaptiveHorizontalPadding(
                        vertical = 8.dp,
                        horizontal = horizontalPadding,
                    )
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics { contentDescription = distributionDescription },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(
                    text = stringResource(R.string.reading_time_of_day),
                    style = LegadoTheme.typography.titleMedium,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp),
            ) {
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .padding(bottom = 22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    AnimatedTextLine(
                        text = ReadRecordFormatter.formatDuration(scaleMax),
                        style = LegadoTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                    AppText(
                        text = "0",
                        style = LegadoTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        normalized.forEachIndexed { hour, millis ->
                            val factor by animateFloatAsState(
                                targetValue = (millis.toFloat() / scaleMax).coerceIn(0f, 1f),
                                animationSpec = tween(durationMillis = 260, delayMillis = hour * 8),
                                label = "HourBar",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .fillMaxHeight(if (millis > 0L) factor.coerceAtLeast(0.02f) else 0.01f)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(
                                            if (millis > 0L) {
                                                LegadoTheme.colorScheme.primary
                                            } else {
                                                LegadoTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                            }
                                        ),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("0", "6", "12", "18", "24").forEach { label ->
                            AppText(
                                text = label,
                                style = LegadoTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TimeOfDayStat(
                    label = stringResource(R.string.most_read_time),
                    value = peakLabel,
                    modifier = Modifier.weight(1f),
                )
                TimeOfDayStat(
                    label = stringResource(R.string.most_read_period),
                    value = mostReadDayPart?.label() ?: "—",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TimeOfDayStat(
                    label = stringResource(R.string.average_start_time),
                    value = averageStartMinute?.let(::formatMinuteOfDay) ?: "—",
                    modifier = Modifier.weight(1f),
                )
                TimeOfDayStat(
                    label = stringResource(R.string.night_reading_share),
                    value = "${(nightShare * 100).roundToInt()}%",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun ReadingPeriodShareCard(
    hourlyMillis: List<Long>,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp? = null,
) {
    val normalized = remember(hourlyMillis) {
        if (hourlyMillis.size == 24) hourlyMillis else List(24) { hourlyMillis.getOrElse(it) { 0L } }
    }
    val parts = listOf(
        ReadingDayPart.DAWN to normalized.take(6).sum(),
        ReadingDayPart.MORNING to normalized.drop(6).take(6).sum(),
        ReadingDayPart.AFTERNOON to normalized.drop(12).take(6).sum(),
        ReadingDayPart.EVENING to normalized.drop(18).take(6).sum(),
    )
    val total = parts.sumOf { it.second }.coerceAtLeast(1L)
    // 现代黑白主题下 primary / secondary / tertiary 全被压成同一个黑白，
    // 四段会糊成一块；那三档改用「底色→前景色」的明度阶梯，深浅色都分得开。
    val monochrome = ThemeResolver.resolveThemeMode(
        LocalAppUiConfiguration.current.theme.appTheme
    ) == AppThemeMode.Monochrome
    val colors = if (monochrome) {
        val background = LegadoTheme.colorScheme.background
        val foreground = LegadoTheme.colorScheme.onSurface
        listOf(
            foreground,
            lerp(background, foreground, 0.72f),
            lerp(background, foreground, 0.48f),
            lerp(background, foreground, 0.26f),
        )
    } else {
        listOf(
            LegadoTheme.colorScheme.primary,
            LegadoTheme.colorScheme.tertiary,
            LegadoTheme.colorScheme.secondary,
            LegadoTheme.colorScheme.primary.copy(alpha = 0.45f),
        )
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .adaptiveHorizontalPadding(vertical = 8.dp, horizontal = horizontalPadding)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(
                    text = stringResource(R.string.reading_period_share),
                    style = LegadoTheme.typography.titleMedium,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // 与「书架完成进度」一致：分段之间留缝，每段独立圆角，浅色下也能一眼分清。
            // 各段占比单独做补间：切换时间范围时分段宽度跟着过渡，不再硬切。
            val animatedShares = parts.map { (_, millis) ->
                animateFloatAsState(
                    targetValue = (millis.toFloat() / total).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 320),
                    label = "PeriodShare",
                ).value
            }
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            ) {
                val gapPx = 2.dp.toPx()
                val visibleParts = parts.filter { it.second > 0L }
                val usable = (size.width - gapPx * (visibleParts.size - 1).coerceAtLeast(0))
                    .coerceAtLeast(0f)
                val radius = size.height / 2f
                var x = 0f
                var drawn = 0
                parts.forEachIndexed { index, (_, millis) ->
                    if (millis <= 0L) return@forEachIndexed
                    val width = (usable * animatedShares[index]).coerceAtLeast(0f)
                    if (width > 0.5f) {
                        drawRoundRect(
                            color = colors[index],
                            topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                            size = androidx.compose.ui.geometry.Size(width, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                        )
                    }
                    x += width + if (drawn < visibleParts.lastIndex) gapPx else 0f
                    drawn++
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                parts.withIndex().chunked(2).forEach { rowParts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        rowParts.forEach { (globalIndex, pair) ->
                            val (part, millis) = pair
                            PeriodLegend(
                                part = part,
                                millis = millis,
                                total = total,
                                color = colors[globalIndex],
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadingCategoryRankingCard(
    items: List<ReadCategoryRanking>,
    totalTime: Long,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp? = null,
    /** 未过滤的完整排行；有它才提供「编辑」入口。 */
    allItems: List<ReadCategoryRanking> = emptyList(),
    onCategoryExcludedChange: (tag: String, excluded: Boolean) -> Unit = { _, _ -> },
) {
    if (items.isEmpty()) return
    val maxTime = items.maxOf { it.readTime }.coerceAtLeast(1L)
    val otherLabel = stringResource(R.string.category_other)
    val editableTags = allItems.mapNotNull { it.tag }.distinct()
    val visibleTags = items.mapNotNull { it.tag }.toSet()
    var showEditor by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .adaptiveHorizontalPadding(vertical = 8.dp, horizontal = horizontalPadding)
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    imageVector = Icons.Default.Leaderboard,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(
                    text = stringResource(R.string.reading_category_ranking),
                    style = LegadoTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (editableTags.size > 1) {
                    // 编辑只做「排除」：关掉某个分类后排行里不再出现，并记住这个选择。
                    AppText(
                        text = stringResource(R.string.edit),
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showEditor = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            items.forEachIndexed { index, item ->
                // 进度条补间 + 逐行错峰，切换时间范围时不再硬切。
                val share by animateFloatAsState(
                    targetValue = (item.readTime.toFloat() / maxTime).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 320, delayMillis = index * 40),
                    label = "CategoryShare",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = "${index + 1}",
                        style = LegadoTheme.typography.labelMedium,
                        color = if (index < 3) {
                            LegadoTheme.colorScheme.primary
                        } else {
                            LegadoTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(26.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedTextLine(
                                text = item.tag ?: otherLabel,
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            AnimatedText(
                                text = ReadRecordFormatter.formatDuration(item.readTime),
                                style = LegadoTheme.typography.labelSmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(LegadoTheme.colorScheme.surfaceVariant),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(share)
                                    .fillMaxHeight()
                                    .background(
                                        if (index < 3) {
                                            LegadoTheme.colorScheme.primary
                                        } else {
                                            LegadoTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        }
                                    ),
                            )
                        }
                    }
                    if (totalTime > 0L) {
                        AnimatedText(
                            text = "${(item.readTime * 100.0 / totalTime).roundToInt()}%",
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        AppModalBottomSheet(
            show = true,
            onDismissRequest = { showEditor = false },
            title = stringResource(R.string.reading_category_ranking_edit),
            mochiLayout = MochiSheetLayout.FitContent,
        ) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                editableTags.forEach { tag ->
                    TinySwitchSettingItem(
                        title = tag,
                        checked = tag in visibleTags,
                        onCheckedChange = { checked ->
                            onCategoryExcludedChange(tag, !checked)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeOfDayStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        AppText(
            text = label,
            style = LegadoTheme.typography.labelSmall,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        // 数值走逐字符动画，和「阅读数据」保持同一套文字动画等级（等级为 Off 时自动静态）。
        AnimatedText(
            text = value,
            style = LegadoTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = LegadoTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun PeriodLegend(
    part: ReadingDayPart,
    millis: Long,
    total: Long,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color),
        )
        Spacer(modifier = Modifier.width(7.dp))
        AppText(
            text = part.label(),
            style = LegadoTheme.typography.labelSmall,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(6.dp))
        AnimatedText(
            text = "${(millis * 100.0 / total).roundToInt()}%",
            style = LegadoTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = LegadoTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ReadingDayPart.label(): String = when (this) {
    ReadingDayPart.DAWN -> stringResource(R.string.period_dawn)
    ReadingDayPart.MORNING -> stringResource(R.string.period_morning)
    ReadingDayPart.AFTERNOON -> stringResource(R.string.period_afternoon)
    ReadingDayPart.EVENING -> stringResource(R.string.period_evening)
}

private fun formatHour(hour: Int): String = "%02d:00".format(hour)

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val hour = minuteOfDay / 60
    val minute = minuteOfDay % 60
    return "%02d:%02d".format(hour, minute)
}
