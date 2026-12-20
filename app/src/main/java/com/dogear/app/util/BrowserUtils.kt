package com.dogear.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.dogear.app.data.model.BrowserPreference

object BrowserUtils {
    fun openUrl(
        context: Context,
        rawUrl: String,
        preference: BrowserPreference,
        toolbarColor: Color = Color(0xFF21281B)
    ) {
        val url = UrlUtils.normalizeUrl(rawUrl)
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return

        if (preference == BrowserPreference.CUSTOM_TABS) {
            val launched = runCatching {
                val colorParams = CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(toolbarColor.toArgb())
                    .build()
                val customTabsIntent = CustomTabsIntent.Builder()
                    .setShowTitle(true)
                    .setDefaultColorSchemeParams(colorParams)
                    .build()
                customTabsIntent.launchUrl(context, uri)
            }.isSuccess
            if (launched) return
        }

        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyToClipboard(context: Context, text: String, label: String = "Bookmark URL") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, text: String, title: String = "Share bookmark") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
