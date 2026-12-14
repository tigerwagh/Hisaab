package com.girish.hisaab.core.oem

import android.content.ComponentName
import android.content.Intent
import android.os.Build
import androidx.annotation.StringRes
import com.girish.hisaab.R

/** The extra background step some phone brands need. The only file that names brands (ADR-006). */
data class OemStep(@param:StringRes val instruction: Int, val screens: List<Intent>)

object OemBackgroundSettings {
    /** Null when this brand needs nothing beyond the normal battery setting. */
    fun stepFor(manufacturer: String = Build.MANUFACTURER): OemStep? = when (manufacturer.lowercase()) {
        "samsung" -> OemStep(
            R.string.oem_samsung,
            screens("com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity"),
        )

        "xiaomi", "redmi", "poco" -> OemStep(
            R.string.oem_xiaomi,
            screens("com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        )

        "oppo", "realme", "oneplus" -> OemStep(
            R.string.oem_oppo,
            screens(
                "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
                "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
                "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
            ),
        )

        "vivo", "iqoo" -> OemStep(
            R.string.oem_vivo,
            screens(
                "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
                "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
            ),
        )

        "honor", "huawei" -> OemStep(
            R.string.oem_huawei,
            screens(
                "com.hihonor.systemmanager" to
                    "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
                "com.huawei.systemmanager" to
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
        )

        "asus" -> OemStep(
            R.string.oem_asus,
            screens("com.asus.mobilemanager" to "com.asus.mobilemanager.autostart.AutoStartActivity"),
        )

        else -> null
    }

    private fun screens(vararg components: Pair<String, String>): List<Intent> =
        components.map { (pkg, activity) -> Intent().setComponent(ComponentName(pkg, activity)) }
}
