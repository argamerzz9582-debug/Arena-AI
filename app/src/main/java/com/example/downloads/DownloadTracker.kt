package com.example.downloads

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Native download progress notifications.
 *
 * Moved out of `MainActivity` unchanged: one low-importance channel, one
 * notification per download, polling that backs off per state, change detection
 * before every `notify`, and terminal completion/failure alerts. The behaviour
 * was verified in 1.1.x and is intentionally untouched by the redesign.
 */
object DownloadTracker {

    private const val CHANNEL_ID = "downloads_channel"

    fun track(context: Context, dm: DownloadManager, downloadId: Long, fileName: String) {
        val query = DownloadManager.Query().setFilterById(downloadId)
        var lastDownloadedBytes = 0L
        var lastQueryTime = System.currentTimeMillis()

        // Battery: keep the previous state so identical frames are not redrawn.
        var lastProgress = -1
        var lastContentText = ""

        CoroutineScope(Dispatchers.IO).launch {
            var downloading = true
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Download progress and completion notifications"
                }
                notificationManager.createNotificationChannel(channel)
            }

            val notificationId = (downloadId % Int.MAX_VALUE).toInt()
            var currentDelay = 3000L

            while (downloading) {
                delay(currentDelay)
                val cursor = dm.query(query)
                if (cursor != null && cursor.moveToFirst()) {
                    val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val bytesDownloadedIndex =
                        cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val bytesTotalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

                    if (statusIndex != -1 && bytesDownloadedIndex != -1 && bytesTotalIndex != -1) {
                        val status = cursor.getInt(statusIndex)
                        val bytesDownloaded = cursor.getLong(bytesDownloadedIndex)
                        val bytesTotal = cursor.getLong(bytesTotalIndex)

                        val currentTime = System.currentTimeMillis()
                        val timeDeltaMs = currentTime - lastQueryTime

                        var speedText = ""
                        var timeLeftText = ""

                        if (timeDeltaMs > 0) {
                            val bytesDelta = bytesDownloaded - lastDownloadedBytes
                            val speed = (bytesDelta * 1000.0) / timeDeltaMs
                            speedText = formatSpeed(speed)
                            if (speed > 0 && bytesTotal > 0) {
                                val remainingBytes = bytesTotal - bytesDownloaded
                                timeLeftText = formatTimeRemaining((remainingBytes / speed).toLong())
                            }
                        }

                        lastDownloadedBytes = bytesDownloaded
                        lastQueryTime = currentTime

                        when (status) {
                            DownloadManager.STATUS_RUNNING -> {
                                currentDelay = 3000L
                                val progress = if (bytesTotal > 0) {
                                    (bytesDownloaded * 100 / bytesTotal).toInt()
                                } else {
                                    0
                                }

                                val contentText = buildString {
                                    if (bytesTotal > 0) {
                                        append("$progress% (${formatSize(bytesDownloaded)} / ${formatSize(bytesTotal)})")
                                    } else {
                                        append("Downloaded: ${formatSize(bytesDownloaded)}")
                                    }
                                    if (speedText.isNotEmpty()) append(" • $speedText")
                                    if (timeLeftText.isNotEmpty()) append(" • $timeLeftText remaining")
                                }

                                if (progress != lastProgress || contentText != lastContentText) {
                                    lastProgress = progress
                                    lastContentText = contentText

                                    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                                        .setSmallIcon(android.R.drawable.stat_sys_download)
                                        .setContentTitle(fileName)
                                        .setContentText(contentText)
                                        .setPriority(NotificationCompat.PRIORITY_LOW)
                                        .setOnlyAlertOnce(true)
                                        .setProgress(100, progress, bytesTotal <= 0)
                                        .setOngoing(true)

                                    notificationManager.notify(notificationId, builder.build())
                                }
                            }

                            DownloadManager.STATUS_SUCCESSFUL -> {
                                downloading = false
                                val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                                    .setContentTitle("Download completed")
                                    .setContentText(fileName)
                                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                                    .setProgress(0, 0, false)
                                    .setOngoing(false)
                                    .setAutoCancel(true)
                                notificationManager.notify(notificationId, builder.build())

                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context,
                                        "Download completed: $fileName",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }

                            DownloadManager.STATUS_FAILED -> {
                                downloading = false
                                val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                                    .setSmallIcon(android.R.drawable.stat_notify_error)
                                    .setContentTitle("Download failed")
                                    .setContentText(fileName)
                                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                                    .setProgress(0, 0, false)
                                    .setOngoing(false)
                                    .setAutoCancel(true)
                                notificationManager.notify(notificationId, builder.build())

                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context,
                                        "Download failed: $fileName",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }

                            DownloadManager.STATUS_PAUSED -> {
                                currentDelay = 6000L
                                val contentText = "Paused"
                                if (lastContentText != contentText) {
                                    lastContentText = contentText
                                    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                                        .setSmallIcon(android.R.drawable.stat_sys_download)
                                        .setContentTitle("Download paused")
                                        .setContentText(fileName)
                                        .setPriority(NotificationCompat.PRIORITY_LOW)
                                        .setOngoing(true)
                                    notificationManager.notify(notificationId, builder.build())
                                }
                            }

                            else -> currentDelay = 5000L
                        }
                    }
                } else {
                    downloading = false
                }
                cursor?.close()
            }
        }
    }

    internal fun formatSpeed(speedBytesPerSec: Double): String = when {
        speedBytesPerSec >= 1024 * 1024 ->
            String.format(Locale.US, "%.1f MB/s", speedBytesPerSec / (1024 * 1024))
        speedBytesPerSec >= 1024 ->
            String.format(Locale.US, "%.1f KB/s", speedBytesPerSec / 1024)
        else -> String.format(Locale.US, "%.0f B/s", speedBytesPerSec)
    }

    internal fun formatTimeRemaining(seconds: Long): String {
        if (seconds <= 0) return "0s"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return when {
            h > 0 -> String.format(Locale.US, "%dh %dm", h, m)
            m > 0 -> String.format(Locale.US, "%dm %ds", m, s)
            else -> String.format(Locale.US, "%ds", s)
        }
    }

    internal fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.2f KB", kb)
            else -> "$bytes B"
        }
    }
}
