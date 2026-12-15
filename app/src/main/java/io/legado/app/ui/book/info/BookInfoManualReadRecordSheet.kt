package io.legado.app.ui.book.info

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.PrimaryButton
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.formatReadDuration
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.picker.MochiDate
import ui.feice.mochi.picker.MochiDateField
import ui.feice.mochi.picker.MochiTime
import ui.feice.mochi.picker.MochiTimeField
import ui.feice.mochi.picker.toLocalDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 详情页「补录阅读记录」。
 *
 * 只补录「哪几天读了多久」，不伪造章节进度；开启「记录到时间段」时再把每天时长落到
 * 一个具体起始时刻，用于阅读记录的小时分布。写入仍走 ReadRecordRepository，补录内容
 * 会像正常阅读一样出现在阅读记录与时长统计里。
 */
@Composable
fun BookInfoManualReadRecordSheet(
    show: Boolean,
    book: BookInfoBookUi?,
    onDismissRequest: () -> Unit,
    onSave: (dates: List<String>, minutesPerDay: Int, startMinuteOfDay: Int?) -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = "补录阅读",
        contentPaddingEnabled = false,
    ) {
        if (book != null) {
            ManualReadRecordContent(
                book = book,
                onSave = onSave,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ManualReadRecordContent(
    book: BookInfoBookUi,
    onSave: (dates: List<String>, minutesPerDay: Int, startMinuteOfDay: Int?) -> Unit,
) {
    val today = remember { LocalDate.now() }
    var multiDay by rememberSaveable { mutableStateOf(false) }
    var singleDateText by rememberSaveable { mutableStateOf(today.toString()) }
    var rangeStartText by rememberSaveable { mutableStateOf(today.toString()) }
    var rangeEndText by rememberSaveable { mutableStateOf(today.toString()) }
    var hours by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(30) }
    var trackTime by rememberSaveable { mutableStateOf(false) }
    var startTimeText by rememberSaveable { mutableStateOf("20:00") }

    val singleDate = parseDate(singleDateText) ?: today
    val rangeStart = parseDate(rangeStartText) ?: today
    val rangeEnd = parseDate(rangeEndText) ?: today
    val dayCount = if (multiDay) {
        (ChronoUnit.DAYS.between(rangeStart, rangeEnd) + 1).toInt().coerceAtLeast(0)
    } else {
        1
    }
    val dates = remember(multiDay, singleDateText, rangeStartText, rangeEndText) {
        if (!multiDay) {
            listOf(singleDateText)
        } else if (rangeStart.isAfter(rangeEnd)) {
            emptyList()
        } else {
            buildList {
                var date = rangeStart
                while (!date.isAfter(rangeEnd) && size < 366) {
                    add(date.toString())
                    date = date.plusDays(1)
                }
            }
        }
    }
    val totalMinutes = hours * 60 + minutes
    val startMinuteOfDay = remember(startTimeText) { parseMinuteOfDay(startTimeText) }
    // 补录时段必须落在选中的那一天内；时长太长时自动把起点提前，避免跨到第二天。
    val effectiveStartMinute = startMinuteOfDay.coerceAtMost((24 * 60 - totalMinutes).coerceAtLeast(0))
    val endTimeText = formatMinuteOfDay(effectiveStartMinute + totalMinutes)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 600.dp)
            .navigationBarsPadding(),
    ) {
        // 内容单独滚动，底部「保存补录」固定在 sheet 底栏：内容再长也不会把按钮裁掉。
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
        BookSummaryCard(book = book)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("日期")
            CardTabRow(
                tabTitles = listOf("单日", "连续多天"),
                selectedTabIndex = if (multiDay) 1 else 0,
                onTabSelected = { index ->
                    val nextMultiDay = index == 1
                    if (nextMultiDay && !multiDay) {
                        rangeStartText = singleDateText
                        rangeEndText = singleDateText
                    }
                    multiDay = nextMultiDay
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (!multiDay) {
                DateStepperRow(
                    label = "日期",
                    date = singleDate,
                    canGoNext = singleDate.isBefore(today),
                    onPrevious = {
                        singleDateText = singleDate.minusDays(1).toString()
                    },
                    onNext = {
                        if (singleDate.isBefore(today)) {
                            singleDateText = singleDate.plusDays(1).toString()
                        }
                    },
                    onPick = { picked ->
                        singleDateText = picked.toString()
                    },
                    maxDate = today,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickChip("今天", Modifier.weight(1f)) { singleDateText = today.toString() }
                    QuickChip("昨天", Modifier.weight(1f)) {
                        singleDateText = today.minusDays(1).toString()
                    }
                    QuickChip("前天", Modifier.weight(1f)) {
                        singleDateText = today.minusDays(2).toString()
                    }
                }
            } else {
                DateStepperRow(
                    label = "开始",
                    date = rangeStart,
                    canGoNext = rangeStart.isBefore(today),
                    onPrevious = {
                        rangeStartText = rangeStart.minusDays(1).toString()
                        if (rangeEnd.isBefore(rangeStart.minusDays(1))) {
                            rangeEndText = rangeStart.minusDays(1).toString()
                        }
                    },
                    onNext = {
                        if (rangeStart.isBefore(today)) {
                            val next = rangeStart.plusDays(1)
                            rangeStartText = next.toString()
                            if (rangeEnd.isBefore(next)) rangeEndText = next.toString()
                        }
                    },
                    onPick = { picked ->
                        rangeStartText = picked.toString()
                        if (rangeEnd.isBefore(picked)) rangeEndText = picked.toString()
                    },
                    maxDate = today,
                )
                DateStepperRow(
                    label = "结束",
                    date = rangeEnd,
                    canGoNext = rangeEnd.isBefore(today),
                    onPrevious = {
                        if (rangeEnd.isAfter(rangeStart)) {
                            rangeEndText = rangeEnd.minusDays(1).toString()
                        }
                    },
                    onNext = {
                        if (rangeEnd.isBefore(today)) {
                            rangeEndText = rangeEnd.plusDays(1).toString()
                        }
                    },
                    onPick = { picked ->
                        rangeEndText = picked.toString()
                        if (rangeStart.isAfter(picked)) rangeStartText = picked.toString()
                    },
                    maxDate = today,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = "共 $dayCount 天",
                        style = LegadoTheme.typography.labelLarge,
                        color = LegadoTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    QuickChip("最近 3 天") {
                        rangeStartText = today.minusDays(2).toString()
                        rangeEndText = today.toString()
                    }
                    QuickChip("最近 7 天") {
                        rangeStartText = today.minusDays(6).toString()
                        rangeEndText = today.toString()
                    }
                }
            }
        }

        HorizontalDivider(color = LegadoTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionTitle("时段")
                AppText(
                    text = "精确到分钟，写入小时分布",
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
            MochiSwitch(
                checked = trackTime,
                onCheckedChange = { trackTime = it },
                modifier = Modifier.semantics { contentDescription = "记录到时间段" },
            )
        }
        if (trackTime) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MochiTimeField(
                    time = MochiTime(
                        hour = startMinuteOfDay / 60,
                        minute = startMinuteOfDay % 60,
                    ),
                    onTimeChange = { time ->
                        startTimeText = formatMinuteOfDay(time.hour * 60 + time.minute)
                    },
                    modifier = Modifier.weight(1f),
                    minuteInterval = 5,
                    format = { time -> formatMinuteOfDay(time.hour * 60 + time.minute) },
                )
                AppText(
                    text = "—",
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                AppText(
                    text = endTimeText,
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LegadoTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionTitle("时长", modifier = Modifier.weight(1f))
                AnimatedTextLine(
                    text = formatReadDuration(totalMinutes * 60_000L),
                    style = LegadoTheme.typography.labelLarge,
                    color = LegadoTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NumberStepper(
                    label = "小时",
                    value = hours,
                    modifier = Modifier.weight(1f),
                    onDecrease = { hours = (hours - 1).coerceAtLeast(0) },
                    onIncrease = { hours = (hours + 1).coerceAtMost(23) },
                )
                NumberStepper(
                    label = "分钟",
                    value = minutes,
                    modifier = Modifier.weight(1f),
                    onDecrease = { minutes = (minutes - 5).coerceAtLeast(0) },
                    onIncrease = { minutes = (minutes + 5).coerceAtMost(55) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickChip("15 分钟", Modifier.weight(1f)) {
                    hours = 0
                    minutes = 15
                }
                QuickChip("30 分钟", Modifier.weight(1f)) {
                    hours = 0
                    minutes = 30
                }
                QuickChip("1 小时", Modifier.weight(1f)) {
                    hours = 1
                    minutes = 0
                }
                QuickChip("2 小时", Modifier.weight(1f)) {
                    hours = 2
                    minutes = 0
                }
            }
        }
        }

        PrimaryButton(
            onClick = {
                onSave(
                    dates,
                    totalMinutes,
                    if (trackTime) effectiveStartMinute else null,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 8.dp)
                .height(48.dp),
            enabled = dates.isNotEmpty() && totalMinutes > 0,
            text = if (multiDay && dayCount > 1) {
                "保存补录 · 共 $dayCount 天"
            } else {
                "保存补录"
            },
        )
    }
}

@Composable
private fun BookSummaryCard(book: BookInfoBookUi) {
    val progress = if (book.totalChapterNum > 0) {
        (book.durChapterIndex * 100 / book.totalChapterNum).coerceIn(0, 100)
    } else {
        0
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverImage(
                name = book.name,
                author = book.author,
                path = book.coverPath,
                bookUrl = book.bookUrl,
                sourceOrigin = book.origin,
                modifier = Modifier
                    .width(42.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    text = book.name,
                    style = LegadoTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                AppText(
                    text = "by ${book.author.ifBlank { "佚名" }}",
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                AppText(
                    text = if (book.totalChapterNum > 0) {
                        "已读 $progress% · 共 ${book.totalChapterNum} 章"
                    } else {
                        "已读 $progress% · 暂无章节"
                    },
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    AppText(
        text = text,
        style = LegadoTheme.typography.titleSmallEmphasized,
        modifier = modifier,
    )
}

@Composable
private fun DateStepperRow(
    label: String,
    date: LocalDate,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPick: (LocalDate) -> Unit,
    minDate: LocalDate = LocalDate.of(1900, 1, 1),
    maxDate: LocalDate = LocalDate.now(),
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppText(
            text = label,
            style = LegadoTheme.typography.bodyMedium,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp),
        )
        StepButton(
            icon = "chevron-back-outline",
            contentDescription = "$label 前一天",
            onClick = onPrevious,
        )
        MochiDateField(
            date = MochiDate.fromLocalDate(date),
            onDateChange = { onPick(it.toLocalDate()) },
            modifier = Modifier.weight(1f),
            min = MochiDate.fromLocalDate(minDate),
            max = MochiDate.fromLocalDate(maxDate),
            format = { it.toLocalDate().toString() },
        )
        StepButton(
            icon = "chevron-forward-outline",
            contentDescription = "$label 后一天",
            enabled = canGoNext,
            onClick = onNext,
        )
    }
}

@Composable
private fun StepButton(
    icon: String,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MochiIonicon(
            name = icon,
            contentDescription = contentDescription,
            style = MochiIconStyle.Outline,
            tint = if (enabled) {
                LegadoTheme.colorScheme.onSurface
            } else {
                LegadoTheme.colorScheme.onSurface.copy(alpha = 0.25f)
            },
            size = 18.dp,
        )
    }
}

@Composable
private fun NumberStepper(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(LegadoTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppText(
            text = label,
            style = LegadoTheme.typography.labelSmall,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(
                icon = "remove-outline",
                contentDescription = "$label 减少",
                onClick = onDecrease,
            )
            AnimatedTextLine(
                text = value.toString().padStart(2, '0'),
                style = LegadoTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            StepButton(
                icon = "add-outline",
                contentDescription = "$label 增加",
                onClick = onIncrease,
            )
        }
    }
}

@Composable
private fun QuickChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LegadoTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = text,
            style = LegadoTheme.typography.labelLarge,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun parseDate(value: String): LocalDate? =
    runCatching { LocalDate.parse(value) }.getOrNull()

private fun parseMinuteOfDay(value: String): Int {
    val hour = value.substringBefore(':').toIntOrNull()?.coerceIn(0, 23) ?: 0
    val minute = value.substringAfter(':', "0").toIntOrNull()?.coerceIn(0, 59) ?: 0
    return hour * 60 + minute
}

private fun formatMinuteOfDay(value: Int): String {
    val normalized = ((value % (24 * 60)) + (24 * 60)) % (24 * 60)
    return "%02d:%02d".format(normalized / 60, normalized % 60)
}
