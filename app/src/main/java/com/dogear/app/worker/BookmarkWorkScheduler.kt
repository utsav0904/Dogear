package com.dogear.app.worker

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkWorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager by lazy { WorkManager.getInstance(context) }

    fun scheduleReminder(bookmarkId: Long, title: String, domain: String, triggerAtMillis: Long) {
        val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<BookmarkReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    BookmarkReminderWorker.KEY_BOOKMARK_ID to bookmarkId,
                    BookmarkReminderWorker.KEY_TITLE to title,
                    BookmarkReminderWorker.KEY_DOMAIN to domain
                )
            )
            .addTag(reminderTag(bookmarkId))
            .build()

        workManager.enqueueUniqueWork(
            reminderTag(bookmarkId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelReminder(bookmarkId: Long) {
        workManager.cancelUniqueWork(reminderTag(bookmarkId))
    }

    fun scheduleExpiration(bookmarkId: Long, title: String, expireAtMillis: Long) {
        val delay = (expireAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<BookmarkExpirationWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    BookmarkExpirationWorker.KEY_BOOKMARK_ID to bookmarkId,
                    BookmarkExpirationWorker.KEY_TITLE to title
                )
            )
            .addTag(expirationTag(bookmarkId))
            .build()

        workManager.enqueueUniqueWork(
            expirationTag(bookmarkId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelExpiration(bookmarkId: Long) {
        workManager.cancelUniqueWork(expirationTag(bookmarkId))
    }

    private fun reminderTag(id: Long) = "bookmark_reminder_$id"
    private fun expirationTag(id: Long) = "bookmark_expiration_$id"
}
