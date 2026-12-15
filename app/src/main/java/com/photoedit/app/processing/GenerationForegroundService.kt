package com.photoedit.app.processing

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.photoedit.app.MainActivity

/**
 * Keeps a user-started cloud image request active while the display is off.
 * The partial wake lock is released on stop and has a 30-minute safety timeout.
 */
class GenerationForegroundService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val manager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PhotoEdit:ImageGeneration").apply {
            setReferenceCounted(false)
            acquire(30 * 60 * 1000L)
        }
        runningInstance = this
        startForeground(NOTIFICATION_ID, buildNotification(this))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val count = intent?.getIntExtra(EXTRA_ACTIVE_COUNT, 1)?.coerceAtLeast(1) ?: 1
        refreshWakeLock()
        startForeground(NOTIFICATION_ID, buildNotification(this, count))
        return START_NOT_STICKY
    }
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (runningInstance === this) runningInstance = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        super.onDestroy()
    }

    private fun refreshWakeLock() {
        wakeLock?.acquire(30 * 60 * 1000L)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "图片生成", NotificationManager.IMPORTANCE_LOW).apply {
                description = "PhotoEdit 在屏幕关闭时继续等待云端图片生成"
                setShowBadge(false)
            }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "photoedit_image_generation"
        private const val NOTIFICATION_ID = 4201
        private const val EXTRA_ACTIVE_COUNT = "active_count"
        @Volatile private var runningInstance: GenerationForegroundService? = null

        private fun buildNotification(context: Context, activeCount: Int = 1): Notification {
            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = if (activeCount > 1) "PhotoEdit 图片生成中（$activeCount 个任务）" else "PhotoEdit 图片生成中"
            val text = if (activeCount > 1) {
                "正在同时等待 $activeCount 个云端图片任务；完成后回到应用预览，不会自动保存到相册"
            } else {
                "正在等待云端结果；完成后回到应用预览，不会自动保存到相册"
            }
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_menu_gallery)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setContentIntent(openApp)
                    .setCategory(Notification.CATEGORY_PROGRESS)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
                    .setSmallIcon(android.R.drawable.ic_menu_gallery)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setContentIntent(openApp)
                    .setOngoing(true)
                    .build()
            }
        }

        fun start(context: Context, activeCount: Int = 1) {
            val intent = Intent(context, GenerationForegroundService::class.java)
                .putExtra(EXTRA_ACTIVE_COUNT, activeCount.coerceAtLeast(1))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun updateCount(activeCount: Int) {
            runningInstance?.let { service ->
                service.startForeground(NOTIFICATION_ID, buildNotification(service, activeCount.coerceAtLeast(1)))
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GenerationForegroundService::class.java))
        }
    }
}
