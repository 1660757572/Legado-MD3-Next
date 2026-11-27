package io.legado.app.help

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Icon
import android.os.Build
import io.legado.app.R
import io.legado.app.constant.NotificationId
import io.legado.app.data.entities.Book
import io.legado.app.ui.main.MainIntent

/**
 * 阅读实时活动：把整本书的阅读进度做成 Android 16 的 promoted ongoing 通知。
 *
 * 进入阅读页就更新，退到桌面仍然常驻；离开阅读页时取消。没有通知权限时
 * `notify` 会抛 SecurityException，这里吞掉并记录，不能因为实验室开关把阅读页带崩。
 */
object ReadingLiveActivity {

    private const val CHANNEL_ID = "channel_reading_live"
    private const val NOTIFICATION_ID = NotificationId.ReadingLiveActivity
    private const val CONTINUE_REQUEST = 1201
    private const val ALOUD_REQUEST = 1202

    fun show(
        context: Context,
        book: Book,
        cover: Bitmap?,
        compactProgress: Boolean,
    ) {
        runCatching {
            ensureChannel(context)
            val total = book.totalChapterNum.coerceAtLeast(1)
            val progress = ((book.durChapterIndex + 1) * 100f / total)
                .coerceIn(0f, 100f)
            val progressLabel = context.getString(
                R.string.reading_live_activity_progress,
                progress.toInt(),
            )
            val roundCover = cover?.let { bitmap ->
                runCatching { circularBitmap(bitmap) }.getOrNull()
            }
            val builder = Notification.Builder(context, CHANNEL_ID)
                // 收起态左侧显示的是 smallIcon：有封面时换成圆形封面，没有封面再回退应用图标。
                .setSmallIcon(
                    roundCover?.let { Icon.createWithBitmap(it) }
                        ?: Icon.createWithResource(context, R.drawable.ic_web_service_noti)
                )
                .setContentTitle(book.name)
                .setContentText(if (compactProgress) progressLabel else "")
                .setSubText(book.author)
                .setContentIntent(openBook(context, book, readAloud = false))
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setShowWhen(false)
                .addAction(action(context, R.drawable.ic_book_has,
                    context.getString(R.string.reading_live_activity_continue),
                    openBook(context, book, readAloud = false)))
                .addAction(action(context, R.drawable.ic_read_aloud,
                    context.getString(R.string.reading_live_activity_read_aloud),
                    openBook(context, book, readAloud = true)))
            roundCover?.let { builder.setLargeIcon(it) }
            val promoted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                runCatching {
                    builder.setStyle(
                        Notification.ProgressStyle()
                            .setProgressPoints(
                                listOf(
                                    Notification.ProgressStyle.Point(0),
                                    Notification.ProgressStyle.Point(100),
                                )
                            )
                            .setProgress(progress.toInt())
                    )
                    builder.setRequestPromotedOngoing(true)
                }.isSuccess
            } else {
                false
            }
            if (!promoted) {
                builder.setProgress(100, progress.toInt(), false)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.notify(NOTIFICATION_ID, builder.build())
        }.onFailure {
            io.legado.app.constant.AppLog.put("发送阅读实时活动失败", it)
        }
    }

    fun cancel(context: Context) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.cancel(NOTIFICATION_ID)
        }
    }

    /** 居中裁成正方形后绘制成圆形，作为通知小图标/大图标。 */
    private fun circularBitmap(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height).coerceAtLeast(1)
        val cropped = Bitmap.createBitmap(
            source,
            (source.width - side) / 2,
            (source.height - side) / 2,
            side,
            side,
        )
        val output = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = side / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        if (cropped !== source) cropped.recycle()
        return output
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reading_live_activity_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun openBook(context: Context, book: Book, readAloud: Boolean): PendingIntent {
        val intent = MainIntent.createReadBookIntent(
            context,
            bookUrl = book.bookUrl,
            readAloud = readAloud,
            inBookshelf = true,
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            if (readAloud) ALOUD_REQUEST else CONTINUE_REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun action(
        context: Context,
        iconRes: Int,
        title: String,
        intent: PendingIntent,
    ): Notification.Action = Notification.Action.Builder(
        Icon.createWithResource(context, iconRes),
        title,
        intent,
    ).build()
}
