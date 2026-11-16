package com.auralis.music.service

import android.app.Notification
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import com.auralis.music.AuralisApplication
import androidx.media3.exoplayer.scheduler.Scheduler
import androidx.media3.exoplayer.workmanager.WorkManagerScheduler

import com.auralis.music.R

class AuralisDownloadService : DownloadService(
    1,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    "AuralisDownloadChannel",
    R.string.download_channel_name,
    R.string.download_channel_description
) {

    override fun getDownloadManager(): DownloadManager {
        return (application as AuralisApplication).downloadManager
    }

    override fun getScheduler(): Scheduler? {
        return WorkManagerScheduler(this, "AuralisDownloadServiceWork")
    }

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        // We will need a DownloadNotificationHelper for custom notification
        // For now, construct a simple notification
        return android.app.Notification.Builder(this, "AuralisDownloadChannel")
            .setContentTitle("Downloading Music")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .build()
    }
}
