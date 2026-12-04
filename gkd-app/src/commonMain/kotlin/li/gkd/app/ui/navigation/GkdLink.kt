package li.gkd.app.ui.navigation

import java.net.URI

/** 只保留必要的深链接：回到首页 / 打开特权服务页。 */
sealed interface GkdLink {
    data class Home(val tab: Int?) : GkdLink

    data class Page(val route: AppRoute) : GkdLink

    data object WeChatScanner : GkdLink

    companion object {
        fun parse(value: String): GkdLink? =
            runCatching {
                    val uri = URI(value)
                    if (!uri.scheme.equals("gkd", ignoreCase = true)) return@runCatching null
                    when (uri.host) {
                        "page" ->
                            when (uri.path.orEmpty()) {
                                "", "/home" -> Home(null)
                                "/3", "/4" -> Page(PrivilegeServiceRoute)
                                "/subs" -> Page(SubsRoute)
                                "/adb" -> Page(AdbRoute)
                                else -> null
                            }

                        "invoke" -> if (uri.path == "/1") WeChatScanner else null
                        else -> null
                    }
                }
                .getOrNull()
    }
}
