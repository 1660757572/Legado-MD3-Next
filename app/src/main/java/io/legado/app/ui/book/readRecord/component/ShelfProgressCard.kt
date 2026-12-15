package io.legado.app.ui.book.readRecord.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.domain.model.ShelfProgressCounts
import io.legado.app.help.book.isDropped
import io.legado.app.help.book.isNotShelf
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.text.AppText
import kotlin.math.roundToInt

/**
 * 书架完成进度：已读 / 在读 / 未读 三档占比。
 *
 * 口径与书架的系统分组完全一致（同一套 SQL 条件在内存里重算一遍），避免首页 / 总览
 * 与书架列表出现两个不一样的数字：
 * - 已读 = 读完最后一章（或用「弃读」标记过的书，它们也归在书架的已读分组）
 * - 在读 = 已经开始但没读完
 * - 未读 = 还没翻过（`durChapterIndex` 与 `durChapterPos` 都是 0）
 * 临时阅读的书（`notShelf`）不属于书架，不计入。
 */
@Stable
data class ShelfProgressStat(
    val total: Int = 0,
    val finished: Int = 0,
    val reading: Int = 0,
    val unread: Int = 0,
) {
    fun finishedShare(): Float = share(finished)
    fun readingShare(): Float = share(reading)
    fun unreadShare(): Float = share(unread)

    private fun share(value: Int): Float =
        if (total <= 0) 0f else value.toFloat() / total
}

fun ShelfProgressCounts.toShelfProgressStat(): ShelfProgressStat = ShelfProgressStat(
    total = total,
    finished = finished,
    reading = reading,
    unread = unread,
)

fun List<Book>.toShelfProgressStat(): ShelfProgressStat {
    var finished = 0
    var reading = 0
    var unread = 0
    var total = 0
    forEach { book ->
        if (book.isNotShelf) return@forEach
        total++
        when {
            book.isDropped || book.isFinishedForShelf() -> finished++
            book.durChapterIndex == 0 && book.durChapterPos == 0 -> unread++
            else -> reading++
        }
    }
    return ShelfProgressStat(
        total = total,
        finished = finished,
        reading = reading,
        unread = unread,
    )
}

private fun Book.isFinishedForShelf(): Boolean =
    totalChapterNum > 0 &&
        durChapterIndex >= totalChapterNum - 1 &&
        (durChapterIndex > totalChapterNum - 1 || durChapterPos > 0)

@Composable
fun ShelfProgressCard(
    stat: ShelfProgressStat,
    modifier: Modifier = Modifier,
    applyAdaptiveHorizontalPadding: Boolean = true,
    horizontalPadding: Dp? = null,
) {
    val finishedShare = stat.finishedShare()
    val readingShare = stat.readingShare()
    val unreadShare = stat.unreadShare()
    val animatedFinished by animateFloatAsState(
        targetValue = finishedShare,
        animationSpec = tween(durationMillis = 520),
        label = "shelfProgressFinished",
    )
    val animatedReading by animateFloatAsState(
        targetValue = readingShare,
        animationSpec = tween(durationMillis = 520),
        label = "shelfProgressReading",
    )
    val colors = LegadoTheme.colorScheme
    val finishedColor = colors.primary
    val readingColor = colors.tertiary
    val unreadColor = colors.onSurfaceVariant.copy(alpha = 0.32f)
    val description = stringResource(
        R.string.a11y_shelf_progress,
        stat.finished,
        stat.total,
        (finishedShare * 100).roundToInt(),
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
                .semantics { contentDescription = description },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    imageVector = Icons.Default.LibraryBooks,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(
                    text = stringResource(R.string.shelf_progress_title),
                    style = LegadoTheme.typography.titleMedium,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                AppText(
                    text = "${(finishedShare * 100).roundToInt()}%",
                    style = LegadoTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = finishedColor,
                )
                Spacer(modifier = Modifier.width(8.dp))
                AppText(
                    text = stringResource(
                        R.string.shelf_progress_summary,
                        stat.finished,
                        stat.total,
                    ),
                    style = LegadoTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            // 一条三段式堆叠条：段与段之间留 2dp 缝，避免同色相邻时看不出分界。
            val barHeight = 10.dp
            val gap = 2.dp
            if (stat.total > 0) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                ) {
                    val gapPx = gap.toPx()
                    val usable = size.width - gapPx * 2
                    val radius = size.height / 2f
                    val shares = listOf(
                        animatedFinished to finishedColor,
                        animatedReading to readingColor,
                        (1f - animatedFinished - animatedReading).coerceIn(0f, 1f) to unreadColor,
                    )
                    var x = 0f
                    shares.forEachIndexed { index, (share, color) ->
                        val width = (usable * share).coerceAtLeast(0f)
                        if (width > 0.5f) {
                            drawRoundRect(
                                color = color,
                                topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                                size = androidx.compose.ui.geometry.Size(width, size.height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                            )
                        }
                        x += width + if (index < shares.lastIndex) gapPx else 0f
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .clip(RoundedCornerShape(50))
                        .background(unreadColor)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ShelfProgressLegend(
                    color = finishedColor,
                    label = stringResource(R.string.shelf_progress_finished),
                    count = stat.finished,
                    share = finishedShare,
                    modifier = Modifier.weight(1f),
                )
                ShelfProgressLegend(
                    color = readingColor,
                    label = stringResource(R.string.shelf_progress_reading),
                    count = stat.reading,
                    share = readingShare,
                    modifier = Modifier.weight(1f),
                )
                ShelfProgressLegend(
                    color = unreadColor,
                    label = stringResource(R.string.shelf_progress_unread),
                    count = stat.unread,
                    share = unreadShare,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ShelfProgressLegend(
    color: Color,
    label: String,
    count: Int,
    share: Float,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            AppText(
                text = label,
                style = LegadoTheme.typography.labelMedium,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            AppText(
                text = "$count · ${(share * 100).roundToInt()}%",
                style = LegadoTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Start,
            )
        }
    }
}
