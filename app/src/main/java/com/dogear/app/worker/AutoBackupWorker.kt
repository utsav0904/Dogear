package com.dogear.app.worker

import android.content.Context
import android.net.Uri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.data.repository.DogearRepository
import com.dogear.app.util.LocalAutoBackupHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Periodically exports all bookmarks, collections, tags, notes, and schedules
 * into the user-selected local SAF folder every ~6 hours.
 */
@HiltWorker
class AutoBackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: DogearRepository,
    private val settingsRepository: SettingsRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = settingsRepository.settingsFlow.first()
        val rawUri = settings.autoBackupFolderUri
        if (!settings.autoBackupEnabled || rawUri.isNullOrBlank()) {
            return Result.success()
        }

        val treeUri = runCatching { Uri.parse(rawUri) }.getOrNull() ?: return Result.failure()
        val jsonText = runCatching { repository.exportBackupJson(settings) }.getOrElse {
            return if (runAttemptCount < 2) Result.retry() else Result.failure()
        }

        val writeResult = LocalAutoBackupHelper.writeBackupToTreeUri(
            context = applicationContext,
            treeUri = treeUri,
            jsonText = jsonText
        )

        return writeResult.fold(
            onSuccess = {
                settingsRepository.setLastBackupAt(System.currentTimeMillis())
                Result.success()
            },
            onFailure = { error ->
                if (error is SecurityException) {
                    Result.failure()
                } else if (runAttemptCount < 2) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        )
    }
}
