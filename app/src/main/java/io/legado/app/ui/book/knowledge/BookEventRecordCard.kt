package io.legado.app.ui.book.knowledge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.text.AnimatedTextLine

/**
 * 剧情事件记录卡片：独立事件列表页与书籍详情页共用同一套四行排版。
 * 顺序固定为：章节标题 → 角色名 → 事件时间 → 事件内容（最多两行省略）。
 */
@Composable
internal fun BookEventRecordCard(
    chapterTitle: String,
    characterName: String,
    eventTimeText: String,
    content: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            // 内边距较原来的 12dp 增加 15%，让密集的事件记录留出呼吸空间。
            modifier = Modifier.padding(13.8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 第一行：章节标题
            AnimatedTextLine(
                text = chapterTitle.ifBlank { stringResource(R.string.event_detail) },
                style = LegadoTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // 第二行：角色名
            if (characterName.isNotBlank()) {
                AnimatedTextLine(
                    text = characterName,
                    style = LegadoTheme.typography.labelMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    color = LegadoTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // 第三行：事件时间
            if (eventTimeText.isNotBlank()) {
                AnimatedTextLine(
                    text = eventTimeText,
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // 之后：事件内容，最多两行，超出省略
            AnimatedTextLine(
                text = content.ifBlank { stringResource(R.string.event_content) },
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}