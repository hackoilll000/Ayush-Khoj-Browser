package com.example.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.R

/**
 * Registers Android 8–15+ notification channels for downloads, media playback, and privacy alerts.
 */
object BrowserNotificationChannels {
    const val CHANNEL_DOWNLOADS = "ayush_khoj_downloads"
    const val CHANNEL_MEDIA = "ayush_khoj_media"
    const val CHANNEL_PRIVACY = "ayush_khoj_privacy"

    fun registerAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_DOWNLOADS,
                context.getString(R.string.channel_downloads_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_downloads_desc)
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_MEDIA,
                context.getString(R.string.channel_media_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_media_desc)
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_PRIVACY,
                context.getString(R.string.channel_privacy_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_privacy_desc)
            }
        )
        manager.createNotificationChannels(channels)
    }
}
