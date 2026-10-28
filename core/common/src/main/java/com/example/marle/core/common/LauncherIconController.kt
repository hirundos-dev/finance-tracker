package com.example.marle.core.common

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object LauncherIconController {

    fun apply(context: Context, state: LauncherIconState) {
        val packageManager = context.packageManager

        // Целевой ярлык включаем ПЕРВЫМ и только затем гасим остальные: apply()
        // вызывается лишь на ON_STOP, поэтому убийство процесса посреди цикла
        // (например, после DISABLE(Default), но до ENABLE(Sad)) оставило бы
        // приложение вообще без MAIN/LAUNCHER-алиаса — запустить его, чтобы
        // починить, было бы нечем.
        setEnabled(packageManager, context, state, enabled = true)
        LauncherIconState.entries.forEach { candidate ->
            if (candidate != state) {
                setEnabled(packageManager, context, candidate, enabled = false)
            }
        }
    }

    private fun setEnabled(
        packageManager: PackageManager,
        context: Context,
        state: LauncherIconState,
        enabled: Boolean
    ) {
        val component = ComponentName(context.packageName, "${context.packageName}.${state.componentName}")
        packageManager.setComponentEnabledSetting(
            component,
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            },
            PackageManager.DONT_KILL_APP
        )
    }
}
