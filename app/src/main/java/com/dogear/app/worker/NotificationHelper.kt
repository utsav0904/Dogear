package com.dogear.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dogear.app.MainActivity
import com.dogear.app.R

object NotificationHelper {
    const val CHANNEL_REMINDERS = "dogear_reminders"
    const val CHANNEL_EXPIRATIONS = "dogear_expirations"
    const val EXTRA_BOOKMARK_ID = "extra_bookmark_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
            }
            val expirationChannel = NotificationChannel(
                CHANNEL_EXPIRATIONS,
                context.getString(R.string.notification_channel_expirations),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notification_channel_expirations_desc)
            }
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(expirationChannel)
        }
    }

    fun showReminderNotification(
        context: Context,
        bookmarkId: Long,
        title: String,
        domain: String
    ) {
        createChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_BOOKMARK_ID, bookmarkId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            bookmarkId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_dogear)
            .setContentTitle(title)
            .setContentText("Reminder · $domain")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(bookmarkId.toInt() + 10_000, notification)
        }
    }

    fun showExpiredNotification(context: Context, bookmarkId: Long, title: String) {
        createChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_EXPIRATIONS)
            .setSmallIcon(R.drawable.ic_notification_dogear)
            .setContentTitle("Bookmark expired")
            .setContentText("Removed \"$title\" automatically")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(bookmarkId.toInt() + 20_000, notification)
        }
    }
}
