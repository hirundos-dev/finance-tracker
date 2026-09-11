package com.example.financetrackercompose.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object LauncherIconController {

    fun apply(context: Context, state: LauncherIconState) {
        val packageManager = context.packageManager
        LauncherIconState.entries.forEach { candidate ->
            val component = ComponentName(context.packageName, "${context.packageName}.${candidate.componentName}")
            packageManager.setComponentEnabledSetting(
                component,
                if (candidate == state) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP
            )
        }
    }
}