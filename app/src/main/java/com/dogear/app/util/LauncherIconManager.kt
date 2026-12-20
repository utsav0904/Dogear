package com.dogear.app.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.dogear.app.data.model.AppIconOption

object LauncherIconManager {
    private val allAliases = listOf(
        AppIconOption.CREAM_DOG to "com.dogear.app.MainActivityCreamDog",
        AppIconOption.OLIVE_FOLD to "com.dogear.app.MainActivityOliveFold",
        AppIconOption.NIGHT_SAGE to "com.dogear.app.MainActivityNightSage",
        AppIconOption.WARM_AMBER to "com.dogear.app.MainActivityWarmAmber",
        AppIconOption.SLATE_MIST to "com.dogear.app.MainActivitySlateMist"
    )

    fun applyIcon(context: Context, selected: AppIconOption) {
        val pm = context.packageManager
        val pkg = context.packageName
        allAliases.forEach { (option, className) ->
            val component = ComponentName(pkg, className)
            val newState = if (option == selected) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) != newState) {
                pm.setComponentEnabledSetting(
                    component,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
