package com.dogear.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.preferences.SettingsRepository
import com.dogear.app.ui.navigation.DogearApp
import com.dogear.app.ui.theme.DogearTheme
import com.dogear.app.worker.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var deepLinkBookmarkId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkBookmarkId = extractBookmarkId(intent)

        setContent {
            val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            DogearTheme(settings = settings) {
                DogearApp(
                    deepLinkBookmarkId = deepLinkBookmarkId,
                    onDeepLinkConsumed = { deepLinkBookmarkId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractBookmarkId(intent)?.let { deepLinkBookmarkId = it }
    }

    private fun extractBookmarkId(intent: Intent?): Long? {
        val id = intent?.getLongExtra(NotificationHelper.EXTRA_BOOKMARK_ID, -1L) ?: -1L
        return if (id > 0L) id else null
    }
}
