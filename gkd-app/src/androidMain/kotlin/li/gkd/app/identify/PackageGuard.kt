/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 包名拦截：照搬旧包 Svc.blocked() 的硬线，防止点到系统界面 / 桌面 / 输入法。
 */
package li.gkd.app.identify

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import li.gkd.app.META
import li.gkd.app.app

object PackageGuard {
    private val homePackages: Set<String> by lazy {
        try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            app.packageManager
                .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    private val launcherPackages: Set<String> by lazy {
        try {
            val intent =
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            app.packageManager
                .queryIntentActivities(intent, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    fun isHome(pkg: String): Boolean = pkg in homePackages

    /** 旧包 BAD_PKG：明确不想动的应用 */
    private val badPackages =
        setOf("com.tencent.mm", "com.tencent.tmgp.pubgmhd", "com.tencent.tmgp.sgame")

    fun blocked(pkg: String): Boolean {
        if (pkg.isEmpty() || pkg == META.appId) return true
        if (pkg in badPackages) return true
        if (isHome(pkg)) return true
        val ai: ApplicationInfo =
            try {
                app.packageManager.getApplicationInfo(pkg, 0)
            } catch (_: Throwable) {
                return false
            }

        val system = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        if (!system) return false

        // 系统组件（SystemUI / 输入法 / 安装器…）没有桌面图标
        if (pkg !in launcherPackages) return true
        // AOSP 那批系统工具整段排除；厂商自家的（小米商城等）放行
        if (pkg.startsWith("com.android.") ||
            pkg.startsWith("com.google.android.") ||
            pkg.startsWith("android.")
        ) {
            return true
        }
        return false
    }
}
