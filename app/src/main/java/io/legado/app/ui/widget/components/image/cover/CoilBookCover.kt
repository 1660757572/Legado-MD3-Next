package io.legado.app.ui.widget.components.image.cover

import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withSave
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import io.legado.app.core.ui.morph.BookCoverMorphAnchors
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import org.koin.compose.koinInject
import java.util.concurrent.ConcurrentHashMap
import io.legado.app.model.BookCover as BookCoverModel
import io.legado.app.ui.widget.components.icon.AppIcon
import kotlin.math.roundToInt

private const val SharedCoverRadiusCacheMaxSize = 256
private const val CoverAspectRatioCacheMaxSize = 256

/** 用户在换封面页选的“默认封面”，与空地址一样表示这本书没有真实封面。 */
internal const val DefaultCoverPath = "use_default_cover"
private val sharedCoverRadiusCache = mutableStateMapOf<String, Dp>()

/**
 * 封面地址 → 已成功加载过的宽高比。调用方（搜索/详情页自适应高度）用它做
 * `remember` 初始值：列表项滚出视口销毁再回来时不必先回弹到 5:7 等图重载。
 *
 * 故意用普通 Map 而不是 [mutableStateMapOf]：这里只在 remember 初始化时读一次，
 * 更新一律通过 onImageAspectRatio 回调驱动，不需要缓存本身触发重组；
 * 用快照 Map 反而会让任一封面加载成功都失效所有正在读它的组合。
 */
private val coverAspectRatioCache = ConcurrentHashMap<String, Float>()

/** 已记忆的封面宽高比；无真实封面地址（null/默认占位）时恒为 null，回落 5:7。 */
internal fun cachedCoverAspectRatio(path: String?): Float? = path?.let { coverAspectRatioCache[it] }

private fun cacheCoverAspectRatio(path: String, aspectRatio: Float) {
    coverAspectRatioCache[path] = aspectRatio
    if (coverAspectRatioCache.size > CoverAspectRatioCacheMaxSize) {
        coverAspectRatioCache.keys.firstOrNull { it != path }?.let(coverAspectRatioCache::remove)
    }
}

/**
 * 这本书是否有真实封面地址可加载。
 *
 * 与 [usesDefaultBookCover] 的区别：这里只看地址本身，不读 Compose 配置，
 * 因此预热这类非组合场景也能复用同一判定。
 */
internal fun isDefaultCoverPath(path: String?): Boolean =
    path.isNullOrBlank() || path == DefaultCoverPath

/**
 * 封面在源页面的圆角缓存读取入口：封面离开源页面（Visible→Visible 定格）时写入，
 * 阅读端 sharedBounds 的起始圆角由它提供，保证转场两端圆角衔接连续。
 */
internal fun sharedCoverSourceRadius(sharedCoverKey: String?): Dp? =
    sharedCoverKey?.let { sharedCoverRadiusCache[it] }

/**
 * 给不是封面的共享元素（如「开始阅读」按钮）登记源圆角。
 *
 * 阅读页的 [AnimatedCornerShape] 只能从封面缓存里读起始圆角；按钮本身不经过
 * [BookCoverImage]，如果不在这里登记，按钮展开时圆角会直接从屏幕圆角开始。
 */
@Composable
internal fun rememberSharedCoverSourceRadius(sharedCoverKey: String?, radius: Dp) {
    LaunchedEffect(sharedCoverKey, radius) {
        val key = sharedCoverKey ?: return@LaunchedEffect
        sharedCoverRadiusCache[key] = radius
        if (sharedCoverRadiusCache.size > SharedCoverRadiusCacheMaxSize) {
            sharedCoverRadiusCache.keys
                .firstOrNull { it != key }
                ?.let(sharedCoverRadiusCache::remove)
        }
    }
}

@Composable
internal fun usesDefaultBookCover(path: String?): Boolean {
    return LocalAppUiConfiguration.current.cover.useDefaultCover || isDefaultCoverPath(path)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BookCoverImage(
    name: String?,
    author: String?,
    path: String?,
    modifier: Modifier = Modifier,
    sourceOrigin: String? = null,
    memoryCacheKey: String? = null,
    // 本书 bookUrl（别名缓存键）与书架本地优先标志，透传给 buildCoverImageRequest。
    bookUrl: String? = null,
    preferCache: Boolean = false,
    ignoreUseDefaultCover: Boolean = false,
    showLoadingPlaceholder: Boolean = true,
    /** 加载完成时是否做交叉淡入。首屏预热命中缓存的封面关掉它，省掉一批并发动画。 */
    crossfadeOnLoad: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop,
    onLoadFinish: (() -> Unit)? = null,
    onSuccess: (() -> Unit)? = null,
    onError: (() -> Unit)? = null,
    sharedCoverKey: String? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    /**
     * 共享转场时是否画在 overlay 层。详情页背景必须为 false：封面落到背景后仍在正文下层，
     * 不能在第一帧盖住书名、作者等内容。
     */
    renderInOverlayDuringTransition: Boolean = true,
    requestBuilder: ImageRequest.Builder.() -> Unit = {},
    onImageAspectRatio: ((Float) -> Unit)? = null,
    /** 默认不画书脊；只有书架页打开这个开关。 */
    showSpine: Boolean = false,
    /**
     * 共享转场期间的裁剪圆角（单位 dp）。调用方把 `.clip(...)` 加在 sharedBounds 外面时，
     * overlay 里飞的那块封面是不带裁剪的，尺寸变化过程中会露出直角——这里补一份交给
     * `clipInOverlayDuringTransition`，圆角会随封面收缩进度一起变大。
     */
    sharedClipRadius: Dp? = null,
) {
    val context = LocalContext.current
    val isNight = LegadoTheme.isDark
    val coverSettings = LocalAppUiConfiguration.current.cover

    val useDefault = (!ignoreUseDefaultCover && coverSettings.useDefaultCover) ||
            path.isNullOrBlank() ||
            path == DefaultCoverPath
    val finalPath = if (useDefault) null else path
    val defaultCoverPaths =
        if (isNight) coverSettings.defaultCoverDark else coverSettings.defaultCover

    val randomPath = remember(name, author, path, isNight, defaultCoverPaths) {
        BookCoverModel.getRandomDefaultPath(
            seed = name ?: author ?: path ?: "",
            isNight = isNight
        )
    }

    val hasCustomDefault = !randomPath.isNullOrBlank()
    val customDefaultMemoryCacheKey =
        if (finalPath == null && sharedCoverKey != null) {
            "$sharedCoverKey:default:$randomPath"
        } else {
            randomPath
        }
    var isOnlineCoverLoaded by remember(finalPath) { mutableStateOf(false) }
    var onlineCoverLoadFailed by remember(finalPath) { mutableStateOf(false) }

    LaunchedEffect(finalPath) {
        if (finalPath == null) {
            isOnlineCoverLoaded = false
            onlineCoverLoadFailed = false
        }
    }

    val isUsingDefaultCover = finalPath == null || onlineCoverLoadFailed
    val showLoadingDefault = sharedCoverKey == null && !isOnlineCoverLoaded
    val showCustomDefault = hasCustomDefault &&
        !isOnlineCoverLoaded &&
        (isUsingDefaultCover || showLoadingDefault)
    val showDefaultIcon = !hasCustomDefault &&
        (
            isUsingDefaultCover ||
                (showLoadingPlaceholder && showLoadingDefault)
        )
    val coverDensity = LocalDensity.current
    val screenWidthPx = with(coverDensity) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }
    Box(
        modifier = modifier.then(
            with(sharedTransitionScope) {
                if (this != null && animatedVisibilityScope != null && sharedCoverKey != null) {
                    val transitionClipShape = sharedClipRadius?.let { radius ->
                        // 圆角跟着「已经缩了多少」走：起点是整块页面（square），
                        // 收到附件条那一格时正好是 48dp 圆形封面。
                        remember(radius, screenWidthPx, coverDensity) {
                            ShrinkingCoverShape(
                                fullWidthPx = screenWidthPx,
                                targetRadiusDp = radius.value,
                                densityValue = coverDensity.density,
                            )
                        }
                    }
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(sharedCoverKey),
                        animatedVisibilityScope = animatedVisibilityScope,
                        renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                        clipInOverlayDuringTransition = if (transitionClipShape != null) {
                            OverlayClip(transitionClipShape)
                        } else {
                            OverlayClip(RectangleShape)
                        },
                    )
                } else {
                    Modifier
                }
            }
        )
    ) {
        if (showCustomDefault) {
            AsyncImage(
                model = buildCoverImageRequest(
                    context = context,
                    data = randomPath,
                    sourceOrigin = null,
                    loadOnlyWifi = false,
                    crossfade = showLoadingPlaceholder,
                    memoryCacheKey = customDefaultMemoryCacheKey,
                ),
                contentDescription = null,
                imageLoader = koinInject(),
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showDefaultIcon) {
            AppIcon(
                Icons.Default.Book,
                contentDescription = null,
                tint = LegadoTheme.colorScheme.secondary,
                modifier = Modifier
                    .fillMaxSize(0.35f)
                    .align(Alignment.Center)
            )
        }

        if (finalPath != null) {
            AsyncImage(
                model = buildCoverImageRequest(
                    context = context,
                    data = finalPath,
                    sourceOrigin = sourceOrigin,
                    loadOnlyWifi = coverSettings.loadOnlyOnWifi,
                    crossfade = showLoadingPlaceholder && crossfadeOnLoad,
                    memoryCacheKey = coverMemoryCacheKey(
                        sharedCoverKey = sharedCoverKey,
                        explicitKey = memoryCacheKey,
                        path = finalPath,
                    ),
                    bookUrl = bookUrl,
                    preferCache = preferCache,
                    configure = requestBuilder,
                ),
                contentDescription = null,
                imageLoader = koinInject(),
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { state ->
                    val intrinsicSize = state.painter.intrinsicSize
                    val aspectRatio = intrinsicSize.width / intrinsicSize.height
                    if (aspectRatio.isFinite() && aspectRatio > 0f) {
                        // 只有真实封面按原图比例上报；默认封面/加载中/失败一律回落
                        // 调用方的 5:7。若默认封面也上报，它与真实封面并发加载时
                        // 后完成的一方会覆盖先到的正确比例。
                        finalPath?.let { cacheCoverAspectRatio(it, aspectRatio) }
                        onImageAspectRatio?.invoke(aspectRatio)
                    }
                    isOnlineCoverLoaded = true
                    onlineCoverLoadFailed = false
                    onSuccess?.invoke()
                    onLoadFinish?.invoke()
                },
                onError = {
                    isOnlineCoverLoaded = false
                    onlineCoverLoadFailed = true
                    onError?.invoke()
                    onLoadFinish?.invoke()
                }
            )
        } else {
            LaunchedEffect(Unit) {
                onLoadFinish?.invoke()
            }
        }

        if (showSpine && LocalAppUiConfiguration.current.bookshelfSpineEffect) {
            BookSpineOverlay(Modifier.fillMaxSize())
        }
    }
}

// 改成BookCover
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CoilBookCover(
    name: String?,
    author: String?,
    path: String?,
    radius: Dp = 4.dp,
    modifier: Modifier = Modifier.width(64.dp),
    /** 直接指定四角形状；为 null 时沿用 [radius]（兼容原有调用方）。 */
    customShape: Shape? = null,
    sourceOrigin: String? = null,
    // 本书 bookUrl + 书架本地优先标志，透传给 BookCoverImage
    bookUrl: String? = null,
    preferCache: Boolean = false,
    onLoadFinish: (() -> Unit)? = null,
    onError: (() -> Unit)? = null,
    ignoreUseDefaultCover: Boolean = false,
    showLoadingPlaceholder: Boolean = true,
    /** 加载完成时是否做交叉淡入；首屏预热命中缓存的封面关掉它。 */
    crossfadeOnLoad: Boolean = true,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
    /** 共享转场期间的裁剪圆角：按封面相对整屏的展开进度从该圆角收到直角。 */
    sharedClipRadius: Dp? = null,
    /** 共享转场时是否画在 overlay 层；目标为页面底层背景时必须关掉。 */
    renderInOverlayDuringTransition: Boolean = true,
    /** 是否画书脊光影；只有书架页开启。 */
    showSpine: Boolean = false,
    /**
     * 内容模糊半径，作用于封面图与占位文字这些**共享元素内部的子节点**。
     *
     * 之所以要传进来而不是让调用方在外面套 `Modifier.blur`：共享元素转场时，
     * overlay 只会搬运 sharedBounds 节点自己的内容，加在祖先上的模糊会被落下，
     * 表现就是"动画一开始模糊突然没了"。
     */
    contentBlur: Dp = 0.dp,
    /**
     * 盖在封面之上的叠加层（遮罩、点阵、锁标…），渲染在共享节点**内部**。
     *
     * 放成兄弟节点的话转场时不会被 overlay 带走，会出现"装饰停在原地、只有封面在飞"。
     */
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
    badgeText: String? = null,
    showBadgeDot: Boolean = false,
    leftBottomText: String? = null,
    onImageAspectRatio: ((Float) -> Unit)? = null,
) {
    val coverSettings = LocalAppUiConfiguration.current.cover
    // 封面侧的共享元素也要跟随「动画速率」档位，否则从首页/书架点进阅读时封面那半段
    // 不会跟着调档变快变慢（阅读页那一侧见 ReaderSharedBounds）。
    val sharedDurationScale = LocalAppUiConfiguration.current.appShell.navigationAnimationSpeed.durationScale
    val isNight = LegadoTheme.isDark

    val useDefault = (!ignoreUseDefaultCover && coverSettings.useDefaultCover) ||
            path.isNullOrBlank() ||
            path == DefaultCoverPath
    val finalPath = if (useDefault) null else path
    val defaultCoverPaths =
        if (isNight) coverSettings.defaultCoverDark else coverSettings.defaultCover

    val randomPath = remember(name, author, path, isNight, defaultCoverPaths) {
        BookCoverModel.getRandomDefaultPath(
            seed = name ?: author ?: path ?: "",
            isNight = isNight
        )
    }

    val hasCustomDefault = !randomPath.isNullOrBlank()
    var isOnlineCoverLoaded by remember(finalPath) { mutableStateOf(false) }
    var onlineCoverLoadFailed by remember(finalPath) { mutableStateOf(false) }

    LaunchedEffect(finalPath) {
        if (finalPath == null) {
            isOnlineCoverLoaded = false
            onlineCoverLoadFailed = false
        }
    }

    val coilDensity = LocalDensity.current
    val screenWidthPx = with(coilDensity) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }
    val effectiveShape = customShape ?: sharedClipRadius?.let { clipRadius ->
        remember(clipRadius, screenWidthPx, coilDensity) {
            ShrinkingCoverShape(
                fullWidthPx = screenWidthPx,
                targetRadiusDp = clipRadius.value,
                densityValue = coilDensity.density,
            )
        }
    } ?: rememberSharedCoverTransitionShape(
        sharedCoverKey = sharedCoverKey,
        radius = radius,
        animatedVisibilityScope = animatedVisibilityScope
    )
    val contentBlurModifier = if (contentBlur > 0.dp) {
        Modifier.blur(contentBlur, BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .aspectRatio(5f / 7f)
            .graphicsLayer {
                alpha = if (BookCoverMorphAnchors.isOriginCoverHidden(sharedCoverKey)) 0f else 1f
            }
            .onGloballyPositioned { coordinates ->
                if (sharedCoverKey != null) {
                    // 只交坐标引用：bounds 由 morph 开始时按需算，滑动期每帧零遍历零分配。
                    BookCoverMorphAnchors.report(
                        key = sharedCoverKey,
                        coordinates = coordinates,
                        cornerRadiusPx = with(coilDensity) { radius.toPx() },
                        bookName = name,
                        author = author,
                        coverPath = finalPath ?: path,
                        sourceOrigin = sourceOrigin,
                        bookUrl = bookUrl,
                        badgeText = badgeText,
                        showBadgeDot = showBadgeDot,
                        leftBottomText = leftBottomText,
                    )
                }
            }
            .then(
                with(sharedTransitionScope) {
                    if (this != null && animatedVisibilityScope != null && sharedCoverKey != null) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(sharedCoverKey),
                            animatedVisibilityScope = animatedVisibilityScope,
                            // 与阅读页的容器式转场统一：临界阻尼弹簧一次到位、不回弹，
                            // 封面用短淡入淡出遮住两端图片解码差异，视觉上是一块连续的板子，
                            // 而不是两张图交叉淡化。
                            boundsTransform = BoundsTransform { _, _ -> sharedCoverBoundsSpring(sharedDurationScale) },
                            enter = fadeIn(animationSpec = tween((110 * sharedDurationScale).roundToInt())),
                            exit = fadeOut(animationSpec = tween((220 * sharedDurationScale).roundToInt())),
                            resizeMode = ResizeMode.scaleToBounds(ContentScale.Crop),
                            clipInOverlayDuringTransition = OverlayClip(effectiveShape),
                            renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                        )
                    } else Modifier
                }
            )
            .then(
                if (coverSettings.showShadow) {
                    Modifier.shadow(4.dp, effectiveShape)
                } else Modifier
            )
            .background(
                if (!hasCustomDefault && !isOnlineCoverLoaded) {
                    LegadoTheme.colorScheme.surfaceContainerLow
                } else Color.Transparent,
                effectiveShape
            )
            .clip(effectiveShape)
    ) {
        BookCoverImage(
            name = name,
            author = author,
            path = path,
            modifier = Modifier
                .fillMaxSize()
                .then(contentBlurModifier),
            sourceOrigin = sourceOrigin,
            bookUrl = bookUrl,
            preferCache = preferCache,
            ignoreUseDefaultCover = ignoreUseDefaultCover,
            showLoadingPlaceholder = showLoadingPlaceholder,
            crossfadeOnLoad = crossfadeOnLoad,
            onImageAspectRatio = onImageAspectRatio,
            onSuccess = {
                isOnlineCoverLoaded = true
                onlineCoverLoadFailed = false
                onLoadFinish?.invoke()
            },
            onError = {
                isOnlineCoverLoaded = false
                onlineCoverLoadFailed = true
                onError?.invoke()
                onLoadFinish?.invoke()
            },
            sharedCoverKey = sharedCoverKey,
            renderInOverlayDuringTransition = renderInOverlayDuringTransition,
            showSpine = false,
        )

        if (
            finalPath == null ||
            onlineCoverLoadFailed ||
            (
                sharedCoverKey == null &&
                    showLoadingPlaceholder &&
                    !isOnlineCoverLoaded
                )
        ) {
            // 占位文字（默认封面上的书名/作者）也一起模糊：
            // 它露的是真实字符串，锁定态不能比正常态更清晰
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(contentBlurModifier)
            ) {
                CoverTextOverlay(
                    name = name,
                    author = author,
                    isNight = isNight
                )
            }
        }

        // 书脊光影只给书架页：调用方显式打开，并且受全局开关控制。
        if (showSpine && LocalAppUiConfiguration.current.bookshelfSpineEffect) {
            BookSpineOverlay(Modifier.fillMaxSize())
        }

        // 遮罩/点阵/锁标等叠加层渲染在共享节点内部，转场时会随封面一起移动
        overlayContent?.invoke(this)
    }
}


/**
 * 封面左侧书脊：先压一条窄高光，再过渡到暗槽，最后用一条极细的暗线把
 * 书脊和封面正文分开。整体宽度按封面比例收缩，小封面也不会变成一条粗边。
 */
@Composable
private fun BookSpineOverlay(modifier: Modifier = Modifier) {
    val isDark = LegadoTheme.isDark
    Canvas(modifier) {
        val spineWidth = size.width * 0.075f
        val edge = 1.dp.toPx()
        val highlight = if (isDark) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.62f)
        val groove = if (isDark) Color.Black.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.12f)
        val softLight = Color.White.copy(alpha = if (isDark) 0.10f else 0.20f)

        drawRect(
            brush = Brush.horizontalGradient(
                0f to highlight,
                0.28f to softLight,
                0.62f to groove,
                0.86f to softLight,
                1f to Color.Transparent,
                startX = 0f,
                endX = spineWidth,
            ),
            size = Size(spineWidth, size.height),
        )
        drawRect(
            color = groove,
            topLeft = Offset(spineWidth, 0f),
            size = Size(edge, size.height),
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = if (isDark) 0.18f else 0.08f),
                    Color.Transparent,
                ),
                startX = spineWidth,
                endX = spineWidth + size.width * 0.022f,
            ),
            topLeft = Offset(spineWidth, 0f),
            size = Size(size.width * 0.022f, size.height),
        )
    }
}


/**
 * 共享封面的圆角在转场
 * 期间随转场进度插值，避免两端圆角不一致时跳变。脱敏封面复用同一实现。
 *
 * 圆角值只能在**绘制期**读（[Shape.createOutline]）。以前这里直接返回插值出来的 `Dp`，
 * 于是转场那几百毫秒里每一张参与共享的封面都在逐帧重组（`remember(transitionRadius)`
 * 的形状也跟着逐帧重建）——打开/退出阅读界面时书架网格整片卡顿的直接来源。
 * 与 `ReaderSharedBounds` 的 `AnimatedCornerShape` 是同一策略。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun rememberSharedCoverTransitionShape(
    sharedCoverKey: String?,
    radius: Dp,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): Shape {
    if (sharedCoverKey == null || animatedVisibilityScope == null) {
        return remember(radius) { RoundedCornerShape(radius) }
    }

    val transition = animatedVisibilityScope.transition
    val startRadius = sharedCoverRadiusCache[sharedCoverKey] ?: radius
    val animatedRadius = transition.animateFloat(
        label = "book-cover-corner-radius"
    ) { state ->
        if (state == EnterExitState.Visible) radius.value else startRadius.value
    }

    LaunchedEffect(
        sharedCoverKey,
        radius,
        transition.currentState,
        transition.targetState
    ) {
        if (
            transition.currentState == EnterExitState.Visible &&
            transition.targetState == EnterExitState.Visible
        ) {
            sharedCoverRadiusCache[sharedCoverKey] = radius
            if (sharedCoverRadiusCache.size > SharedCoverRadiusCacheMaxSize) {
                sharedCoverRadiusCache.keys
                    .firstOrNull { it != sharedCoverKey }
                    ?.let(sharedCoverRadiusCache::remove)
            }
        }
    }

    return remember(animatedRadius, radius) { SharedCoverTransitionShape(animatedRadius) }
}

/**
 * 与 ReaderSharedBounds 同一条临界阻尼弹簧：封面展开/收拢一次到位，不出现回弹。
 *
 * [durationScale] 为「动画速率」档位倍率：临界阻尼弹簧的响应时间 ∝ 1/√stiffness，
 * 所以刚度按 1/倍率² 缩放，倍率 1f 时仍是原来的 380。
 */
private fun sharedCoverBoundsSpring(durationScale: Float) =
    // 300 与阅读页容器（ReaderSharedBounds 的 readerBoundsSpring）和朗读胶囊形变
    // （ReadAloudMorphState.settleSpec）保持一致：三处刚度不同会让封面先到、容器后到，
    // 收起附件条时看起来就是「封面已经落位、面板还在动」的那一下卡顿。
    spring<Rect>(dampingRatio = 1f, stiffness = 300f / (durationScale * durationScale))

/**
 * 共享封面在 overlay 里飞行时的裁剪：圆角按「当前宽度相对整屏收了多少」插值。
 *
 * 附件条那种「把整页缩成一枚圆形封面」的转场，两端圆角差很大（页面≈方角、封面=24dp 圆形）；
 * 固定圆角会让封面在退回附件条的路上一直保持直角，最后一下才跳成圆。这里用宽度比例做进度，
 * 圆角随收缩连续变大，收尾正好等于目标圆角。
 */
private class ShrinkingCoverShape(
    private val fullWidthPx: Float,
    private val targetRadiusDp: Float,
    private val densityValue: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val progress = if (fullWidthPx <= 0f) {
            1f
        } else {
            (1f - size.width / fullWidthPx).coerceIn(0f, 1f)
        }
        // 起步是一块方角页面，收满时是目标圆角（附件条为 48dp 圆形封面）。
        val radiusPx = targetRadiusDp * densityValue * progress
        val maxRadiusPx = minOf(size.width, size.height) / 2f
        val clamped = radiusPx.coerceIn(0f, maxRadiusPx)
        return Outline.Rounded(
            RoundRect(0f, 0f, size.width, size.height, clamped, clamped)
        )
    }
}

/** 圆角半径延迟到绘制期才读的 [Shape]，避免动画值进组合导致每帧重组。 */
private class SharedCoverTransitionShape(
    private val animatedRadius: State<Float>,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = RoundedCornerShape(animatedRadius.value.dp)
        .createOutline(size, layoutDirection, density)
}

/**
 * Determine if text is primarily Latin-script.
 * Returns true if more than 30% of characters are Latin letters.
 */
private fun isLatinBasedText(text: String?): Boolean {
    if (text.isNullOrBlank()) return false
    val latinRatio = text.count { it in 'A'..'Z' || it in 'a'..'z' }.toFloat() / text.length
    return latinRatio > 0.3f
}

@Composable
private fun CoverTextOverlay(
    name: String?,
    author: String?,
    isNight: Boolean
) {
    val coverSettings = LocalAppUiConfiguration.current.cover
    val showName = if (isNight) coverSettings.showNameDark else coverSettings.showName
    val showAuthor =
        (if (isNight) coverSettings.showAuthorDark else coverSettings.showAuthor) && showName

    if (!showName && !showAuthor) return

    val secondaryColor = MaterialTheme.colorScheme.secondary.toArgb()
    val textColor = if (coverSettings.useDefaultColor) {
        secondaryColor
    } else {
        if (isNight) coverSettings.textColorDark else coverSettings.textColor
    }
    val shadowColor =
        if (isNight) coverSettings.shadowColorDark else coverSettings.shadowColor
    val configIsHorizontal = coverSettings.infoOrientation == "1"
    // If text contains Latin letters, force horizontal layout
    val isHorizontal = configIsHorizontal || isLatinBasedText(name)

    // Paints, StaticLayout and per-character positions are built in the cache block so they are
    // rebuilt only when the size or the settings above change, not on every draw pass.
    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val viewWidth = size.width
                val viewHeight = size.height
                if (viewWidth <= 0f || viewHeight <= 0f) {
                    return@drawWithCache onDrawBehind { }
                }

                val namePaint = if (showName && !name.isNullOrBlank()) {
                    Paint().apply {
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.DEFAULT_BOLD
                        textSize = viewWidth / 8f
                        color = textColor
                        if (coverSettings.showShadow) {
                            setShadowLayer(4f, 2f, 2f, shadowColor)
                        }
                    }
                } else null

                val nameMaxWidth = (viewWidth * 0.8f).toInt().coerceAtLeast(1)
                val nameTextPaint = if (namePaint != null && isHorizontal) {
                    TextPaint(namePaint).apply { textAlign = Paint.Align.LEFT }
                } else null
                val nameLayout = if (nameTextPaint != null && name != null) {
                    StaticLayout.Builder
                        .obtain(name, 0, name.length, nameTextPaint, nameMaxWidth)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .setMaxLines(3)
                        .setEllipsize(TextUtils.TruncateAt.END)
                        .build()
                } else null
                val nameLayoutX = (viewWidth - nameMaxWidth) / 2f
                val nameLayoutY = viewHeight * 0.08f

                val nameStrokePaint =
                    if (namePaint != null && !isHorizontal && coverSettings.showStroke) {
                        Paint(namePaint).apply {
                            color = Color.White.toArgb()
                            style = Paint.Style.STROKE
                            strokeWidth = namePaint.textSize / 10
                            clearShadowLayer()
                        }
                    } else null
                val nameCharDraws = if (namePaint != null && name != null && !isHorizontal) {
                    val charHeight = namePaint.fontMetrics.let { it.bottom - it.top }
                    var startX = viewWidth * 0.16f
                    var startY = viewHeight * 0.16f
                    name.map { char ->
                        val draw = Triple(char.toString(), startX, startY)
                        startY += charHeight
                        if (startY > viewHeight * 0.8f) {
                            startX += namePaint.textSize * 1.2f
                            startY = viewHeight * 0.2f
                        }
                        draw
                    }
                } else emptyList()

                val authorPaint = if (showAuthor && !author.isNullOrBlank()) {
                    Paint().apply {
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                        textSize = viewWidth / 12f
                        color = textColor
                        if (coverSettings.showShadow) {
                            setShadowLayer(4f, 1f, 1f, shadowColor)
                        }
                    }
                } else null

                val authorText = if (authorPaint != null && author != null && isHorizontal) {
                    TextUtils.ellipsize(
                        author,
                        TextPaint(authorPaint),
                        viewWidth * 0.9f,
                        TextUtils.TruncateAt.END
                    ).toString()
                } else null
                val authorStrokePaint =
                    if (authorPaint != null && isHorizontal && coverSettings.showStroke) {
                        Paint(authorPaint).apply {
                            color = Color.White.toArgb()
                            style = Paint.Style.STROKE
                            strokeWidth = authorPaint.textSize / 10
                            clearShadowLayer()
                        }
                    } else null
                val authorCharDraws = if (authorPaint != null && author != null && !isHorizontal) {
                    val charHeight = authorPaint.fontMetrics.let { it.bottom - it.top }
                    val startX = viewWidth * 0.84f
                    var startY = (viewHeight * 0.16f - (author.length * charHeight))
                        .coerceAtLeast(viewHeight * 0.2f)
                    author.map { char ->
                        val draw = Triple(char.toString(), startX, startY)
                        startY += charHeight
                        draw
                    }
                } else emptyList()

                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        val nativeCanvas = canvas.nativeCanvas

                        if (nameLayout != null && nameTextPaint != null) {
                            nativeCanvas.withSave {
                                translate(nameLayoutX, nameLayoutY)
                                if (coverSettings.showStroke) {
                                    nameTextPaint.style = Paint.Style.STROKE
                                    nameTextPaint.strokeWidth = nameTextPaint.textSize / 12
                                    val originalColor = nameTextPaint.color
                                    nameTextPaint.color = Color.White.toArgb()
                                    nameTextPaint.clearShadowLayer()
                                    nameLayout.draw(this)
                                    nameTextPaint.style = Paint.Style.FILL
                                    nameTextPaint.color = originalColor
                                    if (coverSettings.showShadow) {
                                        nameTextPaint.setShadowLayer(4f, 2f, 2f, shadowColor)
                                    }
                                }
                                nameLayout.draw(this)
                            }
                        } else if (namePaint != null) {
                            nameCharDraws.forEach { (text, x, y) ->
                                if (nameStrokePaint != null) {
                                    nativeCanvas.drawText(text, x, y, nameStrokePaint)
                                }
                                nativeCanvas.drawText(text, x, y, namePaint)
                            }
                        }

                        if (authorPaint != null) {
                            if (authorText != null) {
                                if (authorStrokePaint != null) {
                                    nativeCanvas.drawText(
                                        authorText,
                                        viewWidth / 2,
                                        viewHeight * 0.75f,
                                        authorStrokePaint
                                    )
                                }
                                nativeCanvas.drawText(
                                    authorText,
                                    viewWidth / 2,
                                    viewHeight * 0.75f,
                                    authorPaint
                                )
                            } else {
                                authorCharDraws.forEach { (text, x, y) ->
                                    nativeCanvas.drawText(text, x, y, authorPaint)
                                }
                            }
                        }
                    }
                }
            }
    )
}
