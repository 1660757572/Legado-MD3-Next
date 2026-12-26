package io.legado.app.ui.book.read.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.book.info.BookInfoCharacterList
import io.legado.app.ui.book.info.BookInfoEventList
import io.legado.app.ui.book.info.BookInfoKnowledgeList
import io.legado.app.ui.book.info.BookInfoRelationList
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.tabRow.CardTabRow
import io.legado.app.ui.widget.components.text.AppText
import org.koin.compose.viewmodel.koinViewModel

/**
 * 阅读菜单的「知识」页：与书籍详情页同一套四段列表（人物 / 关系网 / 知识列表 / 事件列表），
 * 共用详情页的列表组件，数据由 [ReaderBookKnowledgeViewModel] 按当前书加载。
 *
 * 列表左右内边距由外层 sheet 提供（16dp），这里传 0，让卡片与上方分段选择器同宽对齐；
 * 点条目直接进对应详情页，缺省回调时退回书籍详情页。
 */
@Composable
fun ReaderBookKnowledgePage(
    bookUrl: String?,
    onOpenBookInfo: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCharacter: ((String) -> Unit)? = null,
    onOpenRelation: ((String) -> Unit)? = null,
    onOpenKnowledge: ((String) -> Unit)? = null,
    onOpenEventList: (() -> Unit)? = null,
    viewModel: ReaderBookKnowledgeViewModel = koinViewModel(),
) {
    LaunchedEffect(bookUrl) { viewModel.load(bookUrl) }
    val state by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        CardTabRow(
            tabTitles = listOf(
                stringResource(R.string.book_characters),
                stringResource(R.string.character_network),
                stringResource(R.string.world_knowledge),
                stringResource(R.string.plot_events),
            ),
            selectedTabIndex = tab,
            onTabSelected = { tab = it },
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = stringResource(R.string.loading),
                    style = LegadoTheme.typography.bodySmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (tab) {
                0 -> BookInfoCharacterList(
                    characters = state.characters,
                    onCharacterClick = { characterId ->
                        if (onOpenCharacter != null) {
                            onOpenCharacter.invoke(characterId)
                        } else {
                            onOpenBookInfo()
                        }
                    },
                    horizontalPadding = 0.dp,
                )

                1 -> BookInfoRelationList(
                    relations = state.relations,
                    onRelationClick = { relationId ->
                        if (onOpenRelation != null) {
                            onOpenRelation.invoke(relationId)
                        } else {
                            onOpenBookInfo()
                        }
                    },
                    horizontalPadding = 0.dp,
                )

                2 -> BookInfoKnowledgeList(
                    entries = state.knowledgeEntries,
                    onKnowledgeClick = { entryId ->
                        if (onOpenKnowledge != null) {
                            onOpenKnowledge.invoke(entryId)
                        } else {
                            onOpenBookInfo()
                        }
                    },
                    horizontalPadding = 0.dp,
                )

                else -> BookInfoEventList(
                    events = state.events,
                    onEventsClick = {
                        if (onOpenEventList != null) {
                            onOpenEventList.invoke()
                        } else {
                            onOpenBookInfo()
                        }
                    },
                    horizontalPadding = 0.dp,
                )
            }
        }
    }
}
