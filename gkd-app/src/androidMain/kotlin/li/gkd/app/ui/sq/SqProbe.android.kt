/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.ui.sq

import android.provider.Settings
import li.gkd.app.app

actual object SqProbe {
    private const val A11Y_COMPONENT =
        "com.google.android.accessibility.selecttospeak.SelectToSpeakService"

    actual fun adbCommands(): List<Pair<String, String>> {
        val pkg = app.packageName
        return listOf(
            "① 授予「修改安全设置」" to
                "adb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS",
            "② 授予「悬浮窗」" to
                "adb shell appops set $pkg SYSTEM_ALERT_WINDOW allow",
            "③ 让应用后台不被杀" to
                "adb shell dumpsys deviceidle whitelist +$pkg",
            "④ 直接启用无障碍服务" to
                "adb shell settings put secure enabled_accessibility_services $pkg/$A11Y_COMPONENT",
        )
    }

    actual fun overlayGranted(): Boolean = Settings.canDrawOverlays(app)

    actual fun openOverlaySettings() {
        try {
            app.startActivity(
                android.content.Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${app.packageName}"),
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Throwable) {
        }
    }
}
