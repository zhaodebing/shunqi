/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 只保留核心功能页面的路由注册表。
 */
package li.gkd.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.PrivilegeServicePage
import li.gkd.app.ui.settings.KeepAlivePage
import li.gkd.app.ui.settings.WorkModePage
import li.gkd.app.ui.sq.SqAboutPage
import li.gkd.app.ui.sq.SqAdbPage
import li.gkd.app.ui.sq.SqCrashPage
import li.gkd.app.ui.sq.SqDisabledPage
import li.gkd.app.ui.sq.SqForgePage
import li.gkd.app.ui.sq.SqIdentifyPage
import li.gkd.app.ui.sq.SqRecordsPage
import li.gkd.app.ui.sq.SqHomePage
import li.gkd.app.ui.sq.SqLocalRulesPage
import li.gkd.app.ui.sq.SqSettingsPage
import li.gkd.app.ui.sq.SqSubsPage
import li.gkd.app.ui.subscription.AppConfigPage
import li.gkd.app.ui.subscription.CategoryEditorPage
import li.gkd.app.ui.subscription.RuleExcludeEditorPage
import li.gkd.app.ui.subscription.SubsAppGroupListPage
import li.gkd.app.ui.subscription.SubsAppListPage
import li.gkd.app.ui.subscription.SubsCategoryGroupPage
import li.gkd.app.ui.subscription.SubsCategoryPage
import li.gkd.app.ui.subscription.SubsGlobalGroupExcludePage
import li.gkd.app.ui.subscription.SubsGlobalGroupListPage
import li.gkd.app.ui.subscription.UpsertRuleGroupPage

@Composable
fun GkAppNavigation() {
    val mainVm = MainViewModel.requireCurrent()
    GkNavigation(mainVm.navigator.backStack, mainVm.navigator::pop) { entry ->
        val route = entry.route
        NavEntry(entry, contentKey = entry.id) {
            when (route) {
                HomeRoute -> SqHomePage()
                SubsRoute -> SqSubsPage()
                LocalRulesRoute -> SqLocalRulesPage()
                AdbRoute -> SqAdbPage()
                ForgeRoute -> SqForgePage()
                IdentifyRoute -> SqIdentifyPage()
                RecordsRoute -> SqRecordsPage()
                DisabledRoute -> SqDisabledPage()
                CrashRoute -> SqCrashPage()
                SettingsRoute -> SqSettingsPage()
                AboutRoute -> SqAboutPage()
                KeepAliveRoute -> KeepAlivePage()
                WorkModeRoute -> WorkModePage()
                PrivilegeServiceRoute -> PrivilegeServicePage()
                is SubsAppListRoute -> SubsAppListPage(route)
                is SubsAppGroupListRoute -> SubsAppGroupListPage(route)
                is SubsGlobalGroupListRoute -> SubsGlobalGroupListPage(route)
                is SubsGlobalGroupExcludeRoute -> SubsGlobalGroupExcludePage(route)
                is SubsCategoryRoute -> SubsCategoryPage(route)
                is SubsCategoryGroupRoute -> SubsCategoryGroupPage(route)
                is AppConfigRoute -> AppConfigPage(route)
                is UpsertRuleGroupRoute -> UpsertRuleGroupPage(route)
                is CategoryEditorRoute -> CategoryEditorPage(route)
                is RuleExcludeEditorRoute -> RuleExcludeEditorPage(route)
                ActionToastRoute -> li.gkd.app.ui.home.ActionToastPage()
            }
        }
    }
}
