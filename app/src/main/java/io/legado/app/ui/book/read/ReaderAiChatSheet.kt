package io.legado.app.ui.book.read

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.legado.app.ui.ai.chat.AiChatBookResultUi
import io.legado.app.ui.ai.chat.AiChatRouteScreen
import io.legado.app.ui.ai.chat.AiReadingContext
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MochiSheetLayout

/** 阅读页打开 AI 对话的参数；[initialDraft] 用于划词「问 AI」时预填选中文本。 */
data class ReaderAiChatRequest(
    val bookUrl: String?,
    val bookName: String?,
    val bookAuthor: String?,
    val chapterIndex: Int?,
    val chapterTitle: String?,
    val initialDraft: String? = null,
)

/**
 * 阅读页的 AI 对话以 sheet 呈现：不再离开阅读界面跳到独立 AI 页面。
 * 走 [AppModalBottomSheet] 的 Mochi 原生路径，与其他 sheet 一致：
 * 手机竖屏贴底，大屏横屏取右侧 36%，大屏竖屏取右侧 50%。
 */
@Composable
fun ReaderAiChatSheet(
    request: ReaderAiChatRequest,
    onDismiss: () -> Unit,
    onOpenBookInfo: (name: String, author: String, bookUrl: String) -> Unit,
) {
    AppModalBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        contentPaddingEnabled = false,
        mochiLayout = MochiSheetLayout.FullScreen,
        // sheet 宿主默认会替内容吃掉导航栏 inset，AI 页自己也要按 inset 排布底部输入区，
        // 两层叠加后导航栏那一条就变成 sheet 底色（白块）盖在输入区下面。
        // 这里把宿主 inset 归零，底部安全区完全交给 AiChatRouteScreen 自己消费。
        contentWindowInsets = { WindowInsets(0.dp) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            AiChatRouteScreen(
                readingContext = request.bookUrl?.let { bookUrl ->
                    AiReadingContext(
                        bookUrl = bookUrl,
                        bookName = request.bookName.orEmpty(),
                        bookAuthor = request.bookAuthor.orEmpty(),
                        chapterIndex = request.chapterIndex,
                        chapterTitle = request.chapterTitle.orEmpty(),
                    )
                },
                initialDraft = request.initialDraft,
                startNewConversationOnOpen = true,
                onBackClick = onDismiss,
                onOpenBookInfo = { book: AiChatBookResultUi ->
                    onDismiss()
                    onOpenBookInfo(book.name, book.author, book.bookUrl)
                },
            )
        }
    }
}
