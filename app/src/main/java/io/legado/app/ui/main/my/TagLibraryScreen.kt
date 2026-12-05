package io.legado.app.ui.main.my

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.data.repository.ReusableTagRepository
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.button.series.MediumOutlinedButton
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.shape.MochiCapsule
import ui.feice.mochi.theme.MochiTheme

/**
 * 「我的 → 标签管理」二级页面：维护书籍信息编辑页可复用的标签。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun TagLibraryScreen(onBack: () -> Unit) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val tags by remember { ReusableTagRepository.observeTags() }
        .collectAsState(initial = ReusableTagRepository.tags())
    var input by remember { mutableStateOf("") }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.tag_library),
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBack)
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        // 输入行 + 添加按钮改成 LazyColumn 的 stickyHeader：标签多到要滚动时两者保持吸顶。
        // 内容仍从屏幕顶部开始滚（顶栏高度放进 contentPadding），Mochi 顶栏的渐进式模糊
        // 才有内容可采样。
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + 12.dp,
                bottom = paddingValues.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            stickyHeader(key = "tag_input_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 吸顶行必须铺页面底色，否则滚过去的标签会从输入框后面透出来。
                        .background(LegadoTheme.colorScheme.background)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                val addTag = {
                    val trimmed = input.trim()
                    if (trimmed.isNotEmpty()) {
                        ReusableTagRepository.add(trimmed)
                        input = ""
                    }
                }
                if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                    MochiTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = stringResource(R.string.tag),
                        singleLine = true,
                        maxLines = 1,
                        clearButton = true,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    MochiButton(
                        onClick = addTag,
                        style = MochiButtonStyle.Filled,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        minHeight = 48.dp,
                    ) {
                        AppIcon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.add),
                            tint = LegadoTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    AppTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = stringResource(R.string.tag),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    MediumOutlinedButton(
                        onClick = addTag,
                        icon = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add),
                    )
                }
                }
            }

            item(key = "tag_list") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tags.isEmpty()) {
                EmptyMessage(
                    message = stringResource(R.string.tag_library_empty),
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tags.forEach { tag ->
                        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                            ScrollFriendlyTagChip(
                                label = tag,
                                onRemove = { ReusableTagRepository.remove(tag) },
                                removeDescription = "${stringResource(R.string.remove)} $tag",
                            )
                        } else {
                            NormalCard(
                                cornerRadius = 12.dp,
                                containerColor = LegadoTheme.colorScheme.surfaceContainer,
                                contentColor = LegadoTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(2.dp),
                                onClick = { ReusableTagRepository.remove(tag) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppText(
                                        text = tag,
                                        style = LegadoTheme.typography.labelLargeEmphasized,
                                        color = LegadoTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AppIcon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = LegadoTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                AppText(
                    text = stringResource(R.string.tag_library_tip),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
                }
            }
        }
    }
}

/**
 * 标签管理页专用芯片：外观对齐 [MochiRemovableChip]，但不走 MochiButton。
 * MochiButton 会在 Main 阶段 consume 整段手势（按下去那一整下都归按钮），
 * 手指落在芯片上往上拖时 Formation 形变先抢响应，页面就滚不动了。
 * 这里用普通 clickable 只处理点击，拖动留给外层 verticalScroll。
 */
@Composable
private fun ScrollFriendlyTagChip(
    label: String,
    onRemove: () -> Unit,
    removeDescription: String,
) {
    val cs = MochiTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val container by animateColorAsState(
        if (pressed) cs.surfaceContainerHigh else cs.surfaceContainer,
        label = "tagChipContainer",
    )
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(MochiCapsule)
            .background(container)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onRemove,
            )
            .semantics { contentDescription = removeDescription }
            .padding(start = 14.dp, end = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppText(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = LegadoTheme.typography.labelLarge,
                color = cs.onSurface,
            )
            AppIcon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = cs.onSurface.copy(alpha = 0.6f),
            )
        }
    }
}
