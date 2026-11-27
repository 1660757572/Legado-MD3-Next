package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.theme.LegadoTheme
import java.io.File

/**
 * 点击书签角标打开的图片池管理 sheet。
 *
 * 图片池里的每一张都会参与书签角标轮换；新添加的书签按书签自身稳定随机取一张，
 * 因此不会每次重组都跳图，也不会所有书签长成同一张。
 */
@Composable
fun BookmarkBadgeSheet(
    show: Boolean,
    images: List<String>,
    onDismissRequest: () -> Unit,
    onAddImage: () -> Unit,
    onRemoveImage: (String) -> Unit,
) {
    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = "书签角标",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppText(
                text = "添加多张图片后，每次新增书签会随机显示其中一张。",
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAddImage,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                AppText(
                    text = "添加角标图片",
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            if (images.isEmpty()) {
                AppText(
                    text = "还没有自定义图片，当前使用默认黄色书签。",
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                images.forEach { path ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "书签角标图片",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(width = 40.dp, height = 80.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        AppText(
                            text = File(path).name,
                            modifier = Modifier.weight(1f),
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        IconButton(onClick = { onRemoveImage(path) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除这张角标图片",
                            )
                        }
                    }
                }
            }
        }
    }
}
