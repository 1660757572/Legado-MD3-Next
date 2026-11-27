package io.legado.app.ui.book.info

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.data.entities.readRecord.ReadRecordSession
import io.legado.app.data.entities.readRecord.ReadRecordTimelineDay
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.formatReadDuration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import io.legado.app.ui.widget.components.icon.AppIcon

@Composable
fun BookReadRecordSheet(
    show: Boolean,
    totalReadTime: Long,
    timelineDays: List<ReadRecordTimelineDay>,
    onDismissRequest: () -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.read_record),
    ) {
        BookReadRecordContent(
            totalReadTime = totalReadTime,
            timelineDays = timelineDays,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** 阅读记录顶部的总阅读时间卡片；详情页把它和分段选择器一起吸顶。 */
@Composable
fun BookReadRecordSummary(
    totalReadTime: Long,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIcon(
                imageVector = Icons.Default.Timeline,
                contentDescription = null,
                tint = LegadoTheme.colorScheme.primary,
            )
            Column {
                AppText(
                    text = stringResource(R.string.all_read_time),
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.primary,
                )
                AppText(
                    text = formatReadDuration(totalReadTime),
                    style = LegadoTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * 阅读记录正文：详情页内嵌分段与独立 Sheet 共用同一份渲染。
 */
@Composable
fun BookReadRecordContent(
    totalReadTime: Long,
    timelineDays: List<ReadRecordTimelineDay>,
    modifier: Modifier = Modifier,
    showSummary: Boolean = true,
    /** 横屏详情右栏给满剩余高度，避免 460dp 截断后在下方留下空白块。 */
    fillAvailableHeight: Boolean = false,
    /** 嵌在外层 LazyColumn 里使用时不要再自己限高/滚动，否则嵌套滚动会留下一块空白。 */
    embeddedInParentScroll: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showSummary) {
            BookReadRecordSummary(totalReadTime = totalReadTime)
            Spacer(modifier = Modifier.height(12.dp))
        }
        if (timelineDays.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyMessage(message = stringResource(R.string.empty))
            }
        } else {
            // 会话条数有限，普通 Column 就够了。横屏详情靠外层限高 + 滚动；
            // 竖屏详情嵌在外层 LazyColumn 的 item 里，自己再套一层限高滚动会出现
            // “滚到底后整块空白”的嵌套滚动，所以这里交给外层列表。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            fillAvailableHeight -> Modifier.weight(1f)
                            embeddedInParentScroll -> Modifier
                            else -> Modifier.heightIn(max = 460.dp)
                        }
                    )
                    .then(
                        if (embeddedInParentScroll) Modifier
                        else Modifier.verticalScroll(rememberScrollState())
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                timelineDays.forEach { day ->
                    AppText(
                        text = day.date,
                        style = LegadoTheme.typography.titleSmall,
                        color = LegadoTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                    day.sessions.forEach { session ->
                        TimelineSessionRow(session = session)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineSessionRow(session: ReadRecordSession) {
    val lineColor = LegadoTheme.colorScheme.surfaceContainerHigh
    val nodeColor = LegadoTheme.colorScheme.primary
    val duration = (session.endTime - session.startTime).coerceAtLeast(0L)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = 12.dp.toPx()
                val centerY = size.height / 2f
                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = nodeColor,
                    radius = 4.dp.toPx(),
                    center = Offset(x, centerY)
                )
            }
            .padding(start = 28.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = Instant.ofEpochMilli(session.endTime)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm")),
                style = LegadoTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            AppText(
                text = formatReadDuration(duration),
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant
            )
        }
        if (session.words > 0) {
            TextCard(
                text = "第${session.words}章",
                textStyle = LegadoTheme.typography.labelSmall,
                backgroundColor = LegadoTheme.colorScheme.secondaryContainer,
                contentColor = LegadoTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
