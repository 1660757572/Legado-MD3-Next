package io.legado.app.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.repository.BookWidgetRepository
import io.legado.app.help.coil.CoverFileCache
import io.legado.app.help.glide.ImageLoader
import io.legado.app.ui.main.MainIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.roundToInt

/** 两个桌面组件共用同一套异步查询、刷新和跳转逻辑。 */
abstract class BaseBookWidgetProvider : AppWidgetProvider() {

    @get:LayoutRes
    protected abstract val layoutId: Int

    /** 构建失败时也要用一套一定能被桌面宿主 inflate 的纯系统控件布局，避免出现“载入小组件时出现问题”。 */
    @get:LayoutRes
    protected open val fallbackLayoutId: Int
        get() = layoutId

    internal abstract suspend fun buildViews(context: Context, appWidgetId: Int): RemoteViews

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { appWidgetId ->
                    val views = runCatching { buildViews(context, appWidgetId) }.getOrNull()
                        ?: RemoteViews(context.packageName, fallbackLayoutId)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        refresh(context)
    }

    protected fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, javaClass)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            ids.forEach { appWidgetId ->
                val views = runCatching { buildViews(context, appWidgetId) }.getOrNull()
                    ?: RemoteViews(context.packageName, fallbackLayoutId)
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    protected fun openBookIntent(
        context: Context,
        book: Book,
        requestCode: Int,
    ): PendingIntent {
        val intent = MainIntent.createReadBookIntent(context, book.bookUrl)
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** 书架侧排点击进入详情页，而不是直接打开阅读界面。 */
    protected fun openBookDetailIntent(
        context: Context,
        book: Book,
        requestCode: Int,
    ): PendingIntent {
        val intent = MainIntent.createBookInfoIntent(
            context = context,
            name = book.name,
            author = book.author,
            bookUrl = book.bookUrl,
            origin = book.origin,
            coverPath = book.getDisplayCover(),
        )
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    protected suspend fun loadCover(context: Context, book: Book): Bitmap? {
        return runCatching {
            val cached = CoverFileCache.readByBookUrl(book.bookUrl)
            val model = cached?.absolutePath ?: book.getDisplayCover()
            ImageLoader.loadBitmap(context, model)
                .centerCrop()
                .submit(288, 384)
                .get(10, TimeUnit.SECONDS)
        }.getOrNull()
    }
}

/** 「书架侧排」：书架里的书按最近阅读顺序竖排成书脊。 */
class ShelfSpineWidgetProvider : BaseBookWidgetProvider() {

    override val layoutId: Int = R.layout.widget_shelf

    private val spineIds = intArrayOf(
        R.id.widget_spine_0,
        R.id.widget_spine_1,
        R.id.widget_spine_2,
        R.id.widget_spine_3,
        R.id.widget_spine_4,
        R.id.widget_spine_5,
        R.id.widget_spine_6,
        R.id.widget_spine_7,
        R.id.widget_spine_8, R.id.widget_spine_9,
    )

    private val spineImageIds = intArrayOf(
        R.id.widget_spine_img_0,
        R.id.widget_spine_img_1,
        R.id.widget_spine_img_2,
        R.id.widget_spine_img_3,
        R.id.widget_spine_img_4,
        R.id.widget_spine_img_5,
        R.id.widget_spine_img_6,
        R.id.widget_spine_img_7,
        R.id.widget_spine_img_8, R.id.widget_spine_img_9,
    )

    private val spineTextIds = intArrayOf(
        R.id.widget_spine_text_0,
        R.id.widget_spine_text_1,
        R.id.widget_spine_text_2,
        R.id.widget_spine_text_3,
        R.id.widget_spine_text_4,
        R.id.widget_spine_text_5,
        R.id.widget_spine_text_6,
        R.id.widget_spine_text_7,
        R.id.widget_spine_text_8, R.id.widget_spine_text_9,
    )

    override suspend fun buildViews(context: Context, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val books = BookWidgetRepository.getShelfBooks(spineIds.size)
        val covers = coroutineScope {
            books.map { book ->
                async { loadSpineCover(context, book) }
            }.awaitAll()
        }
        views.setViewVisibility(
            R.id.widget_shelf_empty,
            if (books.isEmpty()) View.VISIBLE else View.GONE,
        )
        spineIds.forEachIndexed { index, viewId ->
            val book = books.getOrNull(index)
            if (book == null) {
                views.setViewVisibility(viewId, View.GONE)
                return@forEachIndexed
            }
            views.setViewVisibility(viewId, View.VISIBLE)
            views.setTextViewText(spineTextIds[index], verticalTitle(book.name))
            val cover = covers.getOrNull(index)
            if (cover != null) {
                views.setViewVisibility(spineImageIds[index], View.VISIBLE)
                views.setImageViewBitmap(spineImageIds[index], cover)
            } else {
                views.setViewVisibility(spineImageIds[index], View.GONE)
            }
            views.setOnClickPendingIntent(
                viewId,
                openBookDetailIntent(context, book, appWidgetId * 16 + index),
            )
        }
        return views
    }

    private suspend fun loadSpineCover(context: Context, book: Book): Bitmap? {
        val cached = CoverFileCache.readByBookUrl(book.bookUrl)
        val model = cached?.absolutePath ?: book.getDisplayCover()
        if (model.isNullOrBlank()) return null
        return runCatching {
            val raw = ImageLoader.loadBitmap(context, model)
                .centerCrop()
                .submit(48, 150)
                .get(3, TimeUnit.SECONDS)
            blurSpineBitmap(raw)
        }.getOrNull()
    }

    private fun verticalTitle(name: String): String {
        val clean = name.filterNot(Char::isWhitespace).ifEmpty { "?" }
        return clean.take(6).toList().joinToString("\n")
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ShelfSpineWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                ids.forEach { id ->
                    val views = runCatching {
                        buildWidget(context.applicationContext, id)
                    }.getOrNull() ?: return@forEach
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private suspend fun buildWidget(context: Context, appWidgetId: Int): RemoteViews {
            val provider = ShelfSpineWidgetProvider()
            return provider.buildViews(context, appWidgetId)
        }
    }
}

/** 「最近阅读」：最近一本书 + 阅读进度 + 跟随封面强调色的继续阅读胶囊。 */
class RecentReadingWidgetProvider : BaseBookWidgetProvider() {

    override val layoutId: Int = R.layout.widget_recent

    override suspend fun buildViews(context: Context, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val night = context.isNightMode()
        applyRecentWidgetTheme(views, night)
        updateRecentActionStyle(views, DEFAULT_WIDGET_ACCENT)
        val book = BookWidgetRepository.getRecentBook()
        if (book == null) {
            views.setViewVisibility(R.id.widget_recent_action, View.GONE)
            views.setViewVisibility(R.id.widget_recent_time, View.GONE)
            views.setTextViewText(R.id.widget_recent_title, context.getString(R.string.widget_no_recent))
            views.setTextViewText(
                R.id.widget_recent_author,
                context.getString(R.string.widget_open_a_book),
            )
            views.setImageViewResource(R.id.widget_recent_cover, R.drawable.image_cover_default)
            return views
        }
        views.setViewVisibility(R.id.widget_recent_action, View.VISIBLE)
        views.setViewVisibility(R.id.widget_recent_time, View.VISIBLE)
        views.setTextViewText(R.id.widget_recent_title, book.name)
        views.setTextViewText(R.id.widget_recent_author, book.author)
        views.setTextViewText(
            R.id.widget_recent_time,
            context.getString(R.string.widget_read_progress, book.readProgressPercent()),
        )
        val pending = openBookIntent(context, book, appWidgetId * 16 + 15)
        views.setOnClickPendingIntent(R.id.widget_recent_play, pending)
        views.setOnClickPendingIntent(R.id.widget_recent_card, pending)
        val cover = loadCover(context, book)
        if (cover != null) {
            views.setImageViewBitmap(R.id.widget_recent_cover, cover)
            updateRecentActionStyle(views, cover.widgetAccentColor())
        } else {
            views.setImageViewResource(R.id.widget_recent_cover, R.drawable.image_cover_default)
        }
        return views
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, RecentReadingWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                ids.forEach { id ->
                    val views = runCatching {
                        buildWidget(context.applicationContext, id)
                    }.getOrNull() ?: return@forEach
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private suspend fun buildWidget(context: Context, appWidgetId: Int): RemoteViews {
            val provider = RecentReadingWidgetProvider()
            return provider.buildViews(context, appWidgetId)
        }
    }
}

/** 「随机推荐」：五张封面横向扇形堆叠，每张卡内显示书名/作者，点击进入最上面那本。 */
abstract class RandomRecommendWidgetProviderBase : BaseBookWidgetProvider() {

    protected abstract val transparent: Boolean

    override val layoutId: Int = R.layout.widget_random

    // 主布局里只要有一个桌面宿主不支持的控件，updateAppWidget 就会直接报
    // “载入桌面窗口小部件时出现问题”。失败时退回纯 FrameLayout + TextView，
    // 至少能稳定显示占位内容，而不是系统错误页。
    override val fallbackLayoutId: Int = R.layout.widget_random_fallback

    private val frames = intArrayOf(
        R.id.widget_random_frame_0,
        R.id.widget_random_frame_1,
        R.id.widget_random_frame_2,
        R.id.widget_random_frame_3,
        R.id.widget_random_frame_4,
        R.id.widget_random_frame_5,
    )

    private val covers = intArrayOf(
        R.id.widget_random_cover_0,
        R.id.widget_random_cover_1,
        R.id.widget_random_cover_2,
        R.id.widget_random_cover_3,
        R.id.widget_random_cover_4,
        R.id.widget_random_cover_5,
    )

    private val titles = intArrayOf(
        R.id.widget_random_title_0,
        R.id.widget_random_title_1,
        R.id.widget_random_title_2,
        R.id.widget_random_title_3,
        R.id.widget_random_title_4,
        R.id.widget_random_title_5,
    )

    private val authors = intArrayOf(
        R.id.widget_random_author_0,
        R.id.widget_random_author_1,
        R.id.widget_random_author_2,
        R.id.widget_random_author_3,
        R.id.widget_random_author_4,
        R.id.widget_random_author_5,
    )

    override suspend fun buildViews(context: Context, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val night = context.isNightMode()
        applyRandomWidgetTheme(views, night, transparent)
        val books = BookWidgetRepository.getRandomRecommendations(covers.size)
        val bitmaps = coroutineScope {
            books.map { book -> async { loadCover(context, book) } }.awaitAll()
        }
        frames.forEachIndexed { index, frameId ->
            val book = books.getOrNull(index)
            views.setViewVisibility(
                frameId,
                if (book != null) View.VISIBLE else View.GONE,
            )
            if (book != null) {
                val bitmap = bitmaps.getOrNull(index)
                if (bitmap != null) {
                    views.setImageViewBitmap(covers[index], bitmap)
                } else {
                    views.setImageViewResource(covers[index], R.drawable.image_cover_default)
                }
                views.setTextViewText(titles[index], book.name)
                views.setTextViewText(authors[index], book.author)
                // 每张卡各自可点：根布局曾经统一挂最上面那本的 PendingIntent，
                // 结果点最左侧露出的卡也只会打开最右边那本。
                views.setOnClickPendingIntent(
                    frameId,
                    openBookDetailIntent(context, book, appWidgetId * 16 + index),
                )
            }
        }
        if (books.isEmpty()) {
            views.setViewVisibility(R.id.widget_random_hint, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_random_hint,
                context.getString(R.string.widget_random_empty),
            )
            return views
        }
        views.setViewVisibility(R.id.widget_random_hint, View.GONE)
        return views
    }
}

class RandomRecommendWidgetProvider : RandomRecommendWidgetProviderBase() {
    override val transparent: Boolean = false

    companion object {
        fun refreshAll(context: Context) =
            refreshProvider(context, RandomRecommendWidgetProvider::class.java)
    }
}

class RandomRecommendTransparentWidgetProvider : RandomRecommendWidgetProviderBase() {
    override val transparent: Boolean = true

    companion object {
        fun refreshAll(context: Context) =
            refreshProvider(context, RandomRecommendTransparentWidgetProvider::class.java)
    }
}

private fun <T : BaseBookWidgetProvider> refreshProvider(
    context: Context,
    providerClass: Class<T>,
) {
    val manager = AppWidgetManager.getInstance(context)
    val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
    if (ids.isEmpty()) return
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        ids.forEach { id ->
            val provider = providerClass.getDeclaredConstructor().newInstance()
            val views = runCatching {
                provider.buildViews(context.applicationContext, id)
            }.getOrNull() ?: return@forEach
            manager.updateAppWidget(id, views)
        }
    }
}

private fun Context.isNightMode(): Boolean =
    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
        Configuration.UI_MODE_NIGHT_YES

private fun applyRecentWidgetTheme(views: RemoteViews, night: Boolean) {
    views.setInt(
        R.id.widget_recent_card,
        "setBackgroundResource",
        if (night) R.drawable.widget_recent_card_dark else R.drawable.widget_recent_card,
    )
    val primary = if (night) 0xFFF2EFE8.toInt() else 0xFF1E211F.toInt()
    val secondary = if (night) 0xFFBDB6AA.toInt() else 0xFF69655D.toInt()
    val tertiary = if (night) 0xFF9A9488.toInt() else 0xFF7A756B.toInt()
    views.setTextColor(R.id.widget_recent_label, secondary)
    views.setTextColor(R.id.widget_recent_title, primary)
    views.setTextColor(R.id.widget_recent_author, secondary)
    views.setTextColor(R.id.widget_recent_time, tertiary)
}

private fun applyRandomWidgetTheme(views: RemoteViews, night: Boolean, transparent: Boolean) {
    views.setInt(
        R.id.widget_random_card,
        "setBackgroundResource",
        when {
            transparent -> android.R.color.transparent
            night -> R.drawable.widget_recent_card_dark
            else -> R.drawable.widget_recent_card
        },
    )
    // 每张卡片都是白底封面，文字固定用深色，深色模式下也不反转。
    val primary = 0xFF1E211F.toInt()
    val secondary = 0xFF69655D.toInt()
    val titleIds = intArrayOf(
        R.id.widget_random_title_0,
        R.id.widget_random_title_1,
        R.id.widget_random_title_2,
        R.id.widget_random_title_3,
        R.id.widget_random_title_4,
        R.id.widget_random_title_5,
    )
    val authorIds = intArrayOf(
        R.id.widget_random_author_0,
        R.id.widget_random_author_1,
        R.id.widget_random_author_2,
        R.id.widget_random_author_3,
        R.id.widget_random_author_4,
        R.id.widget_random_author_5,
    )
    titleIds.forEach { views.setTextColor(it, primary) }
    authorIds.forEach { views.setTextColor(it, secondary) }
    views.setTextColor(R.id.widget_random_hint, if (night) 0xFFBDB6AA.toInt() else 0xFF7A756B.toInt())
}

/** 应用回到前台时刷新两个组件，保证阅读进度和最近一本是最新的。 */
object BookWidgets {
    /** 两次自动刷新之间的最小间隔：组件内容分钟级变化，没必要每次 onResume 都重算。 */
    private const val WIDGET_REFRESH_MIN_INTERVAL_MS = 60_000L

    private var lastRefreshAt = 0L

    /**
     * 组件刷新要读数据库、解码封面、对书脊封面做模糊，四个组件叠起来并不便宜。
     * 原先由 MainActivity.onResume 直接同步调用，冷启动那一次正好压在开屏揭开动画上。
     * 现在延迟到首屏稳定后在 IO 线程做，并且 60s 内只做一次。
     */
    fun refreshAllOffMain(context: Context, scope: CoroutineScope) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastRefreshAt < WIDGET_REFRESH_MIN_INTERVAL_MS) return
        lastRefreshAt = now
        scope.launch {
            delay(1_200)
            withContext(Dispatchers.IO) { runCatching { refreshAll(context) } }
        }
    }

    fun refreshAll(context: Context) {
        ShelfSpineWidgetProvider.refreshAll(context)
        RecentReadingWidgetProvider.refreshAll(context)
        RandomRecommendWidgetProvider.refreshAll(context)
        RandomRecommendTransparentWidgetProvider.refreshAll(context)
    }
}

private const val DEFAULT_WIDGET_ACCENT = 0xFF6558A6.toInt()

/** RemoteViews 不能安全地对 shape 背景动态着色，胶囊底色用小位图绘制，避免退化成矩形。 */
private fun updateRecentActionStyle(views: RemoteViews, accentColor: Int) {
    val capsule = Bitmap.createBitmap(339, 102, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
    Canvas(capsule).drawRoundRect(RectF(0f, 0f, 339f, 102f), 51f, 51f, paint)
    val contentColor = if (ColorUtils.calculateLuminance(accentColor) > 0.42) {
        0xFF1E211F.toInt()
    } else {
        Color.WHITE
    }
    views.setImageViewBitmap(R.id.widget_recent_action_bg, capsule)
    views.setTextColor(R.id.widget_recent_action_text, contentColor)
    views.setInt(R.id.widget_recent_action_icon, "setColorFilter", contentColor)
}

private fun Bitmap.widgetAccentColor(): Int {
    val palette = Palette.from(this).generate()
    return palette.vibrantSwatch?.rgb
        ?: palette.mutedSwatch?.rgb
        ?: palette.dominantSwatch?.rgb
        ?: DEFAULT_WIDGET_ACCENT
}

/** 最近阅读组件显示整本书的阅读进度，而不是今日时长。 */
private fun Book.readProgressPercent(): Int {
    if (totalChapterNum <= 0) return 0
    return (((durChapterIndex + 1) * 100) / totalChapterNum).coerceIn(0, 100)
}

/**
 * 书脊封面模糊：85% 强度按书脊短边换算出半径，连续三次盒式模糊近似高斯。
 * 48×150 的位图很小，直接像素处理即可，不依赖 RenderScript / RenderEffect。
 */
private fun blurSpineBitmap(source: Bitmap): Bitmap {
    val width = source.width
    val height = source.height
    if (width <= 0 || height <= 0) return source
    val software = if (source.config == Bitmap.Config.ARGB_8888) {
        source
    } else {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return source
    }
    val radius = (min(width, height) * 0.85f / 8f)
        .roundToInt()
        .coerceIn(1, 8)
    var pixels = IntArray(width * height)
    software.getPixels(pixels, 0, width, 0, 0, width, height)
    repeat(3) {
        pixels = boxBlur(pixels, width, height, radius)
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
    }
}

private fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
    val temp = IntArray(width * height)
    val result = IntArray(width * height)
    for (y in 0 until height) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val x = i.coerceIn(0, width - 1)
            val color = pixels[y * width + x]
            a += Color.alpha(color)
            r += Color.red(color)
            g += Color.green(color)
            b += Color.blue(color)
        }
        val count = radius * 2 + 1
        for (x in 0 until width) {
            temp[y * width + x] = Color.argb(
                a / count,
                r / count,
                g / count,
                b / count,
            )
            val removeX = (x - radius).coerceIn(0, width - 1)
            val addX = (x + radius + 1).coerceIn(0, width - 1)
            val remove = pixels[y * width + removeX]
            val add = pixels[y * width + addX]
            a += Color.alpha(add) - Color.alpha(remove)
            r += Color.red(add) - Color.red(remove)
            g += Color.green(add) - Color.green(remove)
            b += Color.blue(add) - Color.blue(remove)
        }
    }
    for (x in 0 until width) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val y = i.coerceIn(0, height - 1)
            val color = temp[y * width + x]
            a += Color.alpha(color)
            r += Color.red(color)
            g += Color.green(color)
            b += Color.blue(color)
        }
        val count = radius * 2 + 1
        for (y in 0 until height) {
            result[y * width + x] = Color.argb(
                a / count,
                r / count,
                g / count,
                b / count,
            )
            val removeY = (y - radius).coerceIn(0, height - 1)
            val addY = (y + radius + 1).coerceIn(0, height - 1)
            val remove = temp[removeY * width + x]
            val add = temp[addY * width + x]
            a += Color.alpha(add) - Color.alpha(remove)
            r += Color.red(add) - Color.red(remove)
            g += Color.green(add) - Color.green(remove)
            b += Color.blue(add) - Color.blue(remove)
        }
    }
    return result
}