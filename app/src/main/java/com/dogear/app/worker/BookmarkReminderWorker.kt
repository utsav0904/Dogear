package com.dogear.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dogear.app.data.local.dao.BookmarkDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class BookmarkReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val bookmarkDao: BookmarkDao
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val bookmarkId = inputData.getLong(KEY_BOOKMARK_ID, -1L)
        if (bookmarkId <= 0L) return Result.success()

        val bookmark = bookmarkDao.getById(bookmarkId) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { bookmark.title }
        val domain = inputData.getString(KEY_DOMAIN).orEmpty().ifBlank { bookmark.domain }

        NotificationHelper.showReminderNotification(applicationContext, bookmarkId, title, domain)
        bookmarkDao.updateReminder(bookmarkId, null)
        return Result.success()
    }

    companion object {
        const val KEY_BOOKMARK_ID = "bookmark_id"
        const val KEY_TITLE = "bookmark_title"
        const val KEY_DOMAIN = "bookmark_domain"
    }
}
