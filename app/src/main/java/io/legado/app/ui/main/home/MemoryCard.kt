package io.legado.app.ui.main.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.ui.theme.AppSerifFontFamily
import io.legado.app.ui.theme.adaptiveHorizontalPadding

/**
 * 首页「回忆」：每次启动随机展示一条笔记。
 *
 * 版式参考「灵光一刻」——星号 + 标题、大号衬线引文、右侧进入书籍详情的圆形按钮、
 * 底部来源。容器本身不画背景（不透明度 0），直接落在首页底图上。
 */
@Composable
fun MemoryCard(
    memory: HomeMemoryUi,
    onOpenBookInfo: () -> Unit,
    modifier: Modifier = Modifier,
    applyAdaptiveHorizontalPadding: Boolean = true,
    horizontalPadding: Dp? = null,
    /** 引文粗细可调；字体固定用随包内置的思源宋体。 */
    contentFontWeight: FontWeight = FontWeight.Normal,
) {
    val content = memory.content
    val openDescription = stringResource(R.string.a11y_memory_open_book, memory.bookName)

    Column(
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
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.home_memory_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            // 换句时做一次「字体变换」：旧句缩小淡出，新句从略小、字距更开的位置
            // 放大收拢回来，再叠原来的打字机推进。
            AnimatedContent(
                targetState = content,
                // 固定两行高度：打字机逐字出现、句子长短不同都不会推动下面的组件。
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp),
                transitionSpec = {
                    (
                        fadeIn(tween(durationMillis = 460)) +
                            scaleIn(tween(durationMillis = 460), initialScale = 0.93f)
                        ) togetherWith (
                        fadeOut(tween(durationMillis = 200)) +
                            scaleOut(tween(durationMillis = 200), targetScale = 1.03f)
                        )
                },
                contentAlignment = Alignment.BottomStart,
                label = "MemoryQuoteFont",
            ) { targetContent ->
                // 打字机：按字推进，整体 0.8s 左右收完，短句更快。
                // 同一句只在进程内第一次出现时打字；从其他页面切回首页、组合被重建时直接给全文，
                // 避免每次回来都重播一遍，页面也就不会因为动画重新起跑而顿一下。
                val alreadyTyped = remember(targetContent) {
                    MemoryQuotePlayback.hasTyped(targetContent)
                }
                val typed = remember(targetContent) {
                    Animatable(if (alreadyTyped) targetContent.length.toFloat() else 0f)
                }
                LaunchedEffect(targetContent) {
                    if (alreadyTyped) {
                        typed.snapTo(targetContent.length.toFloat())
                        return@LaunchedEffect
                    }
                    typed.snapTo(0f)
                    typed.animateTo(
                        targetValue = targetContent.length.toFloat(),
                        animationSpec = tween(
                            durationMillis = (targetContent.length * 14).coerceIn(180, 800),
                            easing = LinearEasing,
                        ),
                    )
                    MemoryQuotePlayback.markTyped(targetContent)
                }
                Text(
                    text = targetContent.take(typed.value.toInt()),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AppSerifFontFamily,
                        fontWeight = contentFontWeight,
                        fontSize = 18.9.sp,
                        lineHeight = 28.8.sp,
                        letterSpacing = 0.4.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.12f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = CircleShape,
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.home_memory_open),
                        onClick = onOpenBookInfo,
                    )
                    .semantics { contentDescription = openDescription },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = stringResource(
                R.string.home_memory_source,
                memory.bookName,
                memory.bookAuthor,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 进程内记住哪些回忆句子已经打过字。
 *
 * 首页在切页、进详情再返回时会重建组合，`remember` 会丢；用进程级集合兜住，
 * 只要内容没换就直接显示全文，不重播打字机动画。按出现顺序保留最近几条，避免无限增长。
 */
private object MemoryQuotePlayback {
    private const val MAX_ENTRIES = 16
    private val played = ArrayDeque<String>()

    fun hasTyped(content: String): Boolean = played.contains(content)

    fun markTyped(content: String) {
        if (played.contains(content)) return
        played.addLast(content)
        while (played.size > MAX_ENTRIES) {
            played.removeFirst()
        }
    }
}