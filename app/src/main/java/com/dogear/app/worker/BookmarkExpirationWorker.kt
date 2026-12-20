package com.dogear.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dogear.app.data.local.dao.BookmarkDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class BookmarkExpirationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val bookmarkDao: BookmarkDao
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val bookmarkId = inputData.getLong(KEY_BOOKMARK_ID, -1L)
        val fallbackTitle = inputData.getString(KEY_TITLE).orEmpty()

        if (bookmarkId > 0L) {
            val existing = bookmarkDao.getById(bookmarkId)
            if (existing != null) {
                bookmarkDao.deleteById(bookmarkId)
                NotificationHelper.showExpiredNotification(
                    applicationContext,
                    bookmarkId,
                    existing.title.ifBlank { fallbackTitle }
                )
            }
        }
        bookmarkDao.deleteExpired(System.currentTimeMillis())
        return Result.success()
    }

    companion object {
        const val KEY_BOOKMARK_ID = "bookmark_id"
        const val KEY_TITLE = "bookmark_title"
    }
}
