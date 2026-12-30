package io.legado.app.ui.widget.components.image.cover

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Update
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.core.ui.morph.BookCoverMorphAnchors
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.book.RatingStarColor
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.progressIndicator.AppLinearProgressIndicator
import ui.feice.mochi.icons.MochiIconStyle
import ui.feice.mochi.icons.MochiIonicon

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BookshelfCover(
    name: String?,
    author: String?,
    path: String?,
    /**
     * 封面圆角，透传给 [CoilBookCover]。圆角与裁切都在封面组件内部完成，
     * 外层再裁一次不生效，沉浸网格必须从这里把 0dp 传下去。
     */
    radius: Dp = 4.dp,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier.fillMaxWidth(),
    isUpdating: Boolean = false,
    badgeText: String? = null,
    showBadgeDot: Boolean = false,
    /** 右上角角标前面画「弃读」图标（Mochi 引擎用 MochiIonicon("close")）。 */
    showDropBadge: Boolean = false,
    /** 有评分时显示在封面上的评分角标（数字 + 星星），与未读/弃读角标错开角落。 */
    ratingText: String? = null,
    ratingAlignment: Alignment? = null,
    leftBottomText: String? = null,
    badgeAlignment: Alignment = Alignment.TopEnd,
    typeAlignment: Alignment = Alignment.BottomStart,
    sourceOrigin: String? = null,
    // 本书 bookUrl，供封面别名缓存键；书架组件默认本地优先
    // （preferCache=true）：有缓存（含别名命中）直接显示，不跑书源规则脚本、不联网。
    bookUrl: String? = null,
    onLoadFinish: (() -> Unit)? = null,
    showLoadingPlaceholder: Boolean = true,
    /** 加载完成时是否做交叉淡入；首页首屏封面预热命中缓存后关掉它，减少并发动画。 */
    crossfadeOnLoad: Boolean = true,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
    /** 共享转场期间的起始裁剪圆角；用于封面 → 详情背景等需要圆角连续变化的目标。 */
    sharedClipRadius: Dp? = null,
    /** 内容模糊：透传给封面组件，作用点在共享元素节点内部，转场时才不会被落下 */
    contentBlur: Dp = 0.dp,
    /** 书脊光影仅在书架页开启。 */
    showSpine: Boolean = false,
    /** 盖在封面上的叠加层（遮罩/点阵/锁标），必须渲染在共享节点内部 */
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    Box(modifier = modifier) {
        CoilBookCover(
            name = name,
            author = author,
            path = path,
            radius = radius,
            modifier = coverModifier,
            sourceOrigin = sourceOrigin,
            bookUrl = bookUrl,
            preferCache = true,
            onLoadFinish = onLoadFinish,
            showLoadingPlaceholder = showLoadingPlaceholder,
            crossfadeOnLoad = crossfadeOnLoad,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            sharedCoverKey = sharedCoverKey,
            sharedClipRadius = sharedClipRadius,
            contentBlur = contentBlur,
            showSpine = showSpine,
            overlayContent = overlayContent,
            badgeText = badgeText,
            showBadgeDot = showBadgeDot,
            leftBottomText = leftBottomText,
        )

        // 使用 animatedVisibilityScope 的 animateEnterExit 为叠加层添加同步动画
        val overlayModifier = Modifier.then(
            if (animatedVisibilityScope != null) {
                with(animatedVisibilityScope) {
                    Modifier.animateEnterExit(
                        enter = fadeIn(),
                        exit = fadeOut()
                    )
                }
            } else Modifier
        )

        if (!badgeText.isNullOrEmpty()) {
            TextCard(
                text = badgeText,
                icon = if (showBadgeDot) Icons.Default.Update else null,
                // 弃读角标用图标集里的 close（Mochi 引擎优先），和新章节更新角标同一种小卡片。
                iconSlot = if (showDropBadge) {
                    { tint ->
                        if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                            MochiIonicon(
                                name = "close",
                                tint = tint,
                                size = 12.dp,
                                style = MochiIconStyle.Filled,
                                optical = false,
                            )
                        } else {
                            AppIcon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                } else null,
                iconSize = 12.dp,
                modifier = Modifier
                    .align(badgeAlignment)
                    .padding(2.dp)
                    .then(overlayModifier)
                    .graphicsLayer {
                        alpha =
                            if (BookCoverMorphAnchors.isOriginCoverHidden(sharedCoverKey)) 0f else 1f
                    },
                cornerRadius = 4.dp,
                horizontalPadding = 4.dp,
                verticalPadding = 2.dp
            )
        }

        if (!ratingText.isNullOrEmpty()) {
            val effectiveRatingAlignment = ratingAlignment ?: when (badgeAlignment) {
                Alignment.TopEnd -> Alignment.TopStart
                Alignment.TopStart -> Alignment.TopEnd
                // 角标在底部时评分固定到顶部另一侧，避开底部的分类/阅读状态标签。
                Alignment.BottomEnd -> Alignment.TopStart
                Alignment.BottomStart -> Alignment.TopEnd
                else -> Alignment.TopStart
            }
            TextCard(
                text = ratingText,
                trailingIconSlot = { _ ->
                    if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                        MochiIonicon(
                            name = "star",
                            contentDescription = null,
                            style = MochiIconStyle.Filled,
                            tint = RatingStarColor,
                            size = 12.dp,
                            optical = false,
                        )
                    } else {
                        AppIcon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = RatingStarColor,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                },
                modifier = Modifier
                    .align(effectiveRatingAlignment)
                    .padding(2.dp)
                    .then(overlayModifier)
                    .graphicsLayer {
                        alpha =
                            if (BookCoverMorphAnchors.isOriginCoverHidden(sharedCoverKey)) 0f else 1f
                    },
                cornerRadius = 4.dp,
                horizontalPadding = 4.dp,
                verticalPadding = 2.dp,
                spacing = 2.dp,
            )
        }

        if (!leftBottomText.isNullOrEmpty()) {
            TextCard(
                text = leftBottomText,
                backgroundColor = LegadoTheme.colorScheme.cardContainer,
                contentColor = LegadoTheme.colorScheme.onCardContainer,
                modifier = Modifier
                    .align(typeAlignment)
                    .padding(2.dp)
                    .then(overlayModifier)
                    .graphicsLayer {
                        alpha =
                            if (BookCoverMorphAnchors.isOriginCoverHidden(sharedCoverKey)) 0f else 1f
                    },
                cornerRadius = 4.dp,
                horizontalPadding = 4.dp,
                verticalPadding = 2.dp
            )
        }

        if (isUpdating) {
            AppLinearProgressIndicator(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .height(3.dp)
                    .then(overlayModifier)
                    .graphicsLayer {
                        alpha =
                            if (BookCoverMorphAnchors.isOriginCoverHidden(sharedCoverKey)) 0f else 1f
                    }
            )
        }
    }
}
