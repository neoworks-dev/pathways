package dev.neoworks.pathways.core.data.download

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import dev.neoworks.pathways.core.data.R
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId

/** The notifications of region downloads: ongoing progress while a worker runs, and the outcome afterwards. */
internal class DownloadNotifications(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun foregroundInfo(id: RegionId, regionName: String, state: DownloadState?, cancel: PendingIntent): ForegroundInfo {
        val notification = progressNotification(regionName, state, cancel)
        val notificationId = progressNotificationId(id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        }
        return ForegroundInfo(notificationId, notification)
    }

    /** Tells the user how a download ended, as they may have left the app long ago. */
    @SuppressLint("MissingPermission") // Checked through areNotificationsEnabled().
    fun showOutcome(id: RegionId, regionName: String, failure: DownloadFailure?) {
        if (!manager.areNotificationsEnabled()) return
        ensureChannel()
        val text = when (failure) {
            null -> context.getString(R.string.download_done, regionName)
            DownloadFailure.NotEnoughStorage -> context.getString(R.string.download_failed_storage, regionName)
            else -> context.getString(R.string.download_failed, regionName)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(if (failure == null) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error)
            .setContentTitle(text)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        manager.notify(outcomeNotificationId(id), notification)
    }

    private fun progressNotification(regionName: String, state: DownloadState?, cancel: PendingIntent): Notification {
        ensureChannel()
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(context.getString(R.string.download_title, regionName))
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, context.getString(R.string.download_cancel), cancel)
        when (state) {
            is DownloadState.Downloading ->
                builder
                    .setProgress(PROGRESS_MAX, (state.fraction * PROGRESS_MAX).toInt(), false)
                    .setContentText(context.getString(R.string.download_percent, (state.fraction * PERCENT).toInt()))
            DownloadState.Installing ->
                builder
                    .setProgress(0, 0, true)
                    .setContentText(context.getString(R.string.download_installing))
            else ->
                builder
                    .setProgress(0, 0, true)
                    .setContentText(context.getString(R.string.download_waiting))
        }
        return builder.build()
    }

    private fun openAppIntent(): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.download_channel_name), NotificationManager.IMPORTANCE_LOW)
        manager.createNotificationChannel(channel)
    }

    // Distinct ids so the outcome survives the progress notification being removed when the worker ends.
    private fun progressNotificationId(id: RegionId): Int = id.value.hashCode() and ID_MASK

    private fun outcomeNotificationId(id: RegionId): Int = progressNotificationId(id) xor OUTCOME_ID_FLAG

    private companion object {
        const val CHANNEL_ID = "region_downloads"
        const val PROGRESS_MAX = 1000
        const val PERCENT = 100
        const val ID_MASK = 0x3FFFFFFF
        const val OUTCOME_ID_FLAG = 0x40000000
    }
}
