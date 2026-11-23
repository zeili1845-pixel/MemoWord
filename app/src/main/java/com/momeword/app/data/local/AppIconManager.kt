package com.momeword.app.data.local

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.momeword.app.domain.model.AppIconStyle

/**
 * Switches Android launcher icon cleanly via Manifest <activity-alias> components
 * (works natively on Android 9 through Android 17).
 */
class AppIconManager(private val context: Context) {

    fun applyIcon(target: AppIconStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable target first so the app always has an active launcher entry during transition
        val targetComponent = ComponentName(pkg, target.aliasClassName)
        runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        AppIconStyle.entries.filter { it != target }.forEach { other ->
            val comp = ComponentName(pkg, other.aliasClassName)
            runCatching {
                pm.setComponentEnabledSetting(
                    comp,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
