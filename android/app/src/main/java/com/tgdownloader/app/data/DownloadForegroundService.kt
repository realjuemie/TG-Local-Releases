package com.tgdownloader.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tgdownloader.app.MainActivity
import com.tgdownloader.app.R
import com.tgdownloader.app.security.AppLockManager
import java.util.concurrent.ConcurrentHashMap

/** Aggregates and throttles all user-visible foreground download progress. */
class DownloadForegroundService : Service() {
    private data class Operation(
        val title: String,
        val downloadedBytes: Long = 0,
        val totalBytes: Long = 0,
    )

    private val operations = linkedMapOf<String, Operation>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastRenderAt = 0L
    private var renderScheduled = false
    private val delayedRender = Runnable {
        renderScheduled = false
        renderOrStop()
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
        runningInstance = this
    }

    override fun onDestroy() {
        if (runningInstance === this) runningInstance = null
        mainHandler.removeCallbacks(delayedRender)
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        acceptIntent(intent)
        // A sticky restart would display stale progress. True process-death
        // recovery will be handled by the future persistent download queue.
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @RequiresApi(35)
    override fun onTimeout(startId: Int, fgsType: Int) {
        // Stop the actual operations, not just their notification rows.
        val timedOut = operations.toMap()
        DownloadActionBus.dispatch("timeout")
        operations.clear()
        timedOut.forEach { (id, operation) ->
            notifyResult(
                context = this,
                operationId = id,
                title = "后台下载已暂停",
                text = "${operation.title}：系统限制了后台同步时长，请打开应用继续",
                success = false,
            )
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

    private fun acceptIntent(intent: Intent?) {
        val operationId = intent?.getStringExtra(EXTRA_OPERATION_ID)
        when (intent?.action) {
            ACTION_START -> if (!operationId.isNullOrBlank()) {
                if (pendingStops.remove(operationId)) {
                    requestRender(force = true)
                    return
                }
                operations[operationId] = Operation(
                    title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                        .ifBlank { "正在下载" },
                )
                requestRender(force = true)
            }
            ACTION_PROGRESS -> if (!operationId.isNullOrBlank()) {
                if (operationId in pendingStops) return
                val previous = operations[operationId] ?: Operation("正在下载")
                operations[operationId] = previous.copy(
                    title = intent.getStringExtra(EXTRA_TITLE)
                        ?.takeIf(String::isNotBlank)
                        ?: previous.title,
                    downloadedBytes = intent.getLongExtra(EXTRA_DOWNLOADED, 0)
                        .coerceAtLeast(0),
                    totalBytes = intent.getLongExtra(EXTRA_TOTAL, 0)
                        .coerceAtLeast(0),
                )
                requestRender(force = false)
            }
            ACTION_STOP -> if (!operationId.isNullOrBlank()) {
                if (operations.remove(operationId) != null) {
                }
                requestRender(force = true)
            }
            else -> renderOrStop()
        }
    }

    private fun acceptProgress(
        operationId: String,
        title: String,
        downloadedBytes: Long,
        totalBytes: Long,
    ) {
        mainHandler.post {
            acceptIntent(
                Intent().apply {
                    action = ACTION_PROGRESS
                    putExtra(EXTRA_OPERATION_ID, operationId)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_DOWNLOADED, downloadedBytes)
                    putExtra(EXTRA_TOTAL, totalBytes)
                },
            )
        }
    }

    private fun acceptStop(operationId: String) {
        mainHandler.post {
            acceptIntent(
                Intent().apply {
                    action = ACTION_STOP
                    putExtra(EXTRA_OPERATION_ID, operationId)
                },
            )
        }
    }

    private fun requestRender(force: Boolean) {
        if (operations.isEmpty()) {
            mainHandler.removeCallbacks(delayedRender)
            renderScheduled = false
            renderOrStop()
            return
        }
        val now = SystemClock.elapsedRealtime()
        val remaining = NOTIFICATION_RENDER_INTERVAL_MILLIS - (now - lastRenderAt)
        if (force || remaining <= 0L) {
            mainHandler.removeCallbacks(delayedRender)
            renderScheduled = false
            renderOrStop()
        } else if (!renderScheduled) {
            renderScheduled = true
            mainHandler.postDelayed(delayedRender, remaining)
        }
    }

    private fun renderOrStop() {
        if (operations.isEmpty()) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        showNotification()
        lastRenderAt = SystemClock.elapsedRealtime()
    }

    private fun showNotification() {
        val current = operations.values.last()
        val count = operations.size
        val hasUnknownTotal = operations.values.any { it.totalBytes <= 0L }
        val downloaded = operations.values.sumOf { operation ->
            operation.downloadedBytes.coerceAtMost(
                operation.totalBytes.takeIf { it > 0 } ?: operation.downloadedBytes,
            )
        }
        val total = operations.values.sumOf { it.totalBytes.coerceAtLeast(0L) }
        val hideNames = AppLockManager.readPreferences(this).hideNotificationNames
        val progress = if (!hasUnknownTotal && total > 0L) {
            ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
        } else 0
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setContentTitle(
                if (count > 1) "TG Local 正在下载（$count 个任务）"
                else "TG Local 正在下载",
            )
            .setContentText(
                if (hideNames) "$count 个任务正在后台下载"
                else if (count > 1) "${current.title} · 其他 ${count - 1} 个任务"
                else current.title,
            )
            .setContentIntent(appPendingIntent(this, requestCode = 0))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setGroup(NOTIFICATION_GROUP)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, progress, hasUnknownTotal || total <= 0L)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(0, "全部暂停", controlPendingIntent(this, "pause_all"))
            .addAction(0, "取消下载", controlPendingIntent(this, "cancel_all"))
            .build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else 0,
        )
    }

    companion object {
        private const val CHANNEL_ID = "tg_local_downloads_v2"
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_GROUP = "tg_local_download_results"
        private const val NOTIFICATION_RENDER_INTERVAL_MILLIS = 650L
        private const val ACTION_START = "com.tgdownloader.app.download.START"
        private const val ACTION_PROGRESS = "com.tgdownloader.app.download.PROGRESS"
        private const val ACTION_STOP = "com.tgdownloader.app.download.STOP"
        private const val EXTRA_OPERATION_ID = "operation_id"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_DOWNLOADED = "downloaded"
        private const val EXTRA_TOTAL = "total"

        @Volatile
        private var runningInstance: DownloadForegroundService? = null
        private val pendingStops = ConcurrentHashMap.newKeySet<String>()

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "下载任务",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "显示 Telegram 媒体和应用更新的后台下载进度与结果"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                },
            )
        }

        fun start(context: Context, operationId: String, title: String) {
            context.getSystemService(NotificationManager::class.java).cancel(PAUSED_NOTIFICATION_ID)
            pendingStops.remove(operationId)
            ContextCompat.startForegroundService(
                context,
                Intent(context, DownloadForegroundService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_OPERATION_ID, operationId)
                    putExtra(EXTRA_TITLE, title)
                },
            )
        }

        fun update(
            context: Context,
            operationId: String,
            title: String,
            downloadedBytes: Long,
            totalBytes: Long,
        ) {
            if (operationId in pendingStops) return
            runningInstance?.let { service ->
                service.acceptProgress(operationId, title, downloadedBytes, totalBytes)
                return
            }
            ContextCompat.startForegroundService(
                context,
                Intent(context, DownloadForegroundService::class.java).apply {
                    action = ACTION_PROGRESS
                    putExtra(EXTRA_OPERATION_ID, operationId)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_DOWNLOADED, downloadedBytes)
                    putExtra(EXTRA_TOTAL, totalBytes)
                },
            )
        }

        fun stop(context: Context, operationId: String) {
            pendingStops += operationId
            Handler(Looper.getMainLooper()).postDelayed(
                { pendingStops.remove(operationId) },
                PENDING_STOP_TTL_MILLIS,
            )
            val service = runningInstance
            if (service != null) {
                service.acceptStop(operationId)
            } else {
                // Handles START/STOP races without illegally starting a
                // background service just to deliver the stop command.
                // The pending marker suppresses a START intent that is already
                // queued but whose service instance has not been created yet.
            }
            // Starting a background service merely to stop it is rejected on
            // modern Android. No instance means no live foreground row to clear.
        }

        fun completed(
            context: Context,
            operationId: String,
            title: String,
            detail: String = "已保存到媒体库",
        ) {
            stop(context, operationId)
            notifyResult(context, operationId, title, detail, success = true)
        }

        fun failed(context: Context, operationId: String, title: String, detail: String) {
            stop(context, operationId)
            notifyResult(context, operationId, title, detail, success = false)
        }

        private fun notifyResult(
            context: Context,
            operationId: String,
            title: String,
            text: String,
            success: Boolean,
        ) {
            ensureNotificationChannel(context)
            val notificationId = 2_000 + (operationId.hashCode() and 0x3fffffff)
            val hideNames = AppLockManager.readPreferences(context).hideNotificationNames
            val target = appPendingIntent(context, notificationId,
                if (success) "open_completed" else "open_failed", operationId)
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_download)
                .setContentTitle(if (hideNames) { if (success) "下载已完成" else "下载需要处理" } else title)
                .setContentText(if (hideNames) "打开 TG Local 查看详情" else text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(if (hideNames) "打开 TG Local 查看详情" else text))
                .setContentIntent(target)
                .addAction(
                    0,
                    if (success) "查看媒体" else "查看任务",
                    target,
                )
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(
                    if (success) NotificationCompat.CATEGORY_STATUS
                    else NotificationCompat.CATEGORY_ERROR,
                )
                .setGroup(NOTIFICATION_GROUP)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .build()
            runCatching {
                context.getSystemService(NotificationManager::class.java)
                    .notify(notificationId, notification)
            }
        }

        private fun appPendingIntent(context: Context, requestCode: Int,
            command: String? = null, taskId: String? = null): PendingIntent =
            PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    command?.let { putExtra("download_command", it) }
                    taskId?.let { putExtra("download_task_id", it) }
                    DownloadActionBus.signNotificationIntent(context, this)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        private fun controlPendingIntent(context: Context, command: String): PendingIntent =
            PendingIntent.getBroadcast(context, command.hashCode(),
                Intent(context, DownloadActionReceiver::class.java).putExtra("command", command),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun showPaused(context: Context) {
            ensureNotificationChannel(context)
            val resume = appPendingIntent(context, PAUSED_NOTIFICATION_ID, "resume_all")
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_download)
                .setContentTitle("下载队列已暂停")
                .setContentText("已保留下载进度，点击继续")
                .setContentIntent(resume).addAction(0, "继续下载", resume)
                .setAutoCancel(true).setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
            runCatching { context.getSystemService(NotificationManager::class.java)
                .notify(PAUSED_NOTIFICATION_ID, notification) }
        }

        private const val PAUSED_NOTIFICATION_ID = 1002

        private const val PENDING_STOP_TTL_MILLIS = 10_000L
    }
}
