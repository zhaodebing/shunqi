/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 路由表：只有两层——首页 + 二级功能页，没有调试入口。
 */
package li.gkd.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import li.gkd.db.ActionLog

@Serializable
sealed interface AppRoute : NavKey

@Serializable data object HomeRoute : AppRoute

@Serializable data object SubsRoute : AppRoute

@Serializable data object LocalRulesRoute : AppRoute

@Serializable data object AdbRoute : AppRoute

@Serializable data object ForgeRoute : AppRoute

@Serializable data object IdentifyRoute : AppRoute

@Serializable data object RecordsRoute : AppRoute

@Serializable data object DisabledRoute : AppRoute

@Serializable data object CrashRoute : AppRoute

@Serializable data object SettingsRoute : AppRoute

@Serializable data object AboutRoute : AppRoute

@Serializable data object KeepAliveRoute : AppRoute

@Serializable data object WorkModeRoute : AppRoute

@Serializable data object PrivilegeServiceRoute : AppRoute

@Serializable data object ActionToastRoute : AppRoute

/** 订阅 → 应用列表 */
@Serializable data class SubsAppListRoute(val subsItemId: Long) : AppRoute

/** 订阅 → 应用 → 规则组 */
@Serializable
data class SubsAppGroupListRoute(
    val subsItemId: Long,
    val appId: String,
    val focusGroupKey: Int? = null,
) : AppRoute

/** 订阅 → 全局规则组 */
@Serializable
data class SubsGlobalGroupListRoute(
    val subsItemId: Long,
    val focusGroupKey: Int? = null,
) : AppRoute

@Serializable
data class SubsGlobalGroupExcludeRoute(val subsItemId: Long, val groupKey: Int) : AppRoute

/** 订阅 → 分类 */
@Serializable
data class SubsCategoryRoute(val subsItemId: Long) : AppRoute

@Serializable
data class SubsCategoryGroupRoute(val subsId: Long, val categoryKey: Int?) : AppRoute

/** 单个应用的全部规则（订阅与本地共用） */
@Serializable
data class AppConfigRoute(
    val appId: String,
    val focusLog: ActionLog? = null,
) : AppRoute

@Serializable
data class UpsertRuleGroupRoute(
    val subsId: Long,
    val groupKey: Int? = null,
    val appId: String? = null,
    val forward: Boolean = false,
) : AppRoute

@Serializable
data class CategoryEditorRoute(val subsId: Long, val categoryKey: Int? = null) : AppRoute

@Serializable
data class RuleExcludeEditorRoute(
    val subsId: Long,
    val groupKey: Int,
    val appId: String? = null,
) : AppRoute
