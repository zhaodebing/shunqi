/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 首页：一张服务状态卡 + 五个核心入口，没有别的。
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import li.gkd.app.META
import li.gkd.app.model.findOption
import li.gkd.app.rule.ruleGroupState
import li.gkd.app.settings.AutomatorMode
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.subscription.SubscriptionRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.component.GkIcons
import li.gkd.app.ui.component.GkIconButton
import li.gkd.app.ui.home.DashboardPrivilegeStatus
import li.gkd.app.ui.home.dashboardPlatformState
import li.gkd.app.identify.AppStrategyMode
import li.gkd.app.identify.AppStrategyStore
import li.gkd.app.ui.navigation.AboutRoute
import li.gkd.app.ui.navigation.AdbRoute
import li.gkd.app.ui.navigation.ForgeRoute
import li.gkd.app.ui.navigation.DisabledRoute
import li.gkd.app.ui.navigation.IdentifyRoute
import li.gkd.app.ui.navigation.RecordsRoute
import li.gkd.app.ui.navigation.LocalRulesRoute
import li.gkd.app.ui.navigation.PrivilegeServiceRoute
import li.gkd.app.ui.navigation.SettingsRoute
import li.gkd.app.ui.navigation.WorkModeRoute
import li.gkd.app.ui.platform.RefreshPermissions
import li.gkd.app.ui.platform.switchAutomator
import li.gkd.db.SubscriptionIds
import org.jetbrains.compose.resources.stringResource

@Composable
fun SqHomePage() {
    val navigator = MainViewModel.requireCurrent().navigator
    RefreshPermissions()
    val platform = dashboardPlatformState()
    val store by SettingsRepository.settings.collectAsStateWithLifecycle()
    val actionCount by SettingsRepository.actionCount.collectAsStateWithLifecycle()
    val rules by ruleGroupState.collectAsStateWithLifecycle()
    val snapshot by SubscriptionRepository.snapshotFlow.collectAsStateWithLifecycle()
    val defaultMode = AppStrategyMode.of(store.defaultSkipMode)

    val subscriptions = snapshot.value?.subscriptions.orEmpty()
    val localRuleCount =
        subscriptions[SubscriptionIds.LOCAL].let { local ->
            if (local == null) 0 else local.globalGroups.size + local.apps.sumOf { it.groups.size }
        }
    val disabledCount by AppStrategyStore.disabledCount.collectAsStateWithLifecycle()

    val connected = platform.privilegeStatus == DashboardPrivilegeStatus.Connected
    val modeLabel = stringResource(AutomatorMode.entries.findOption(store.automatorMode).labelResource)

    SqScreen(
        title = "瞬启",
        titleSize = 24,
        actions = {
            val dark = store.enableDarkTheme
            GkIconButton(
                imageVector = if (dark == true) GkIcons.DarkMode else GkIcons.BrightnessAuto,
                onClick = {
                    val next =
                        when (dark) {
                            null -> true // 跟随 → 深色
                            true -> false // 深色 → 浅色
                            false -> null // 浅色 → 跟随
                        }
                    SettingsRepository.updateSettings { it.copy(enableDarkTheme = next) }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            // 服务状态卡
            SqSurfaceCard {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SqDot(
                                    if (platform.serviceEnabled)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    size = 9,
                                )
                                Spacer(Modifier.height(0.dp))
                                Text(
                                    text = if (platform.serviceEnabled) "运行中" else "已停止",
                                    modifier = Modifier.padding(start = 8.dp),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = stringResource(platform.subtitle(store)),
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = platform.serviceEnabled,
                            onCheckedChange = { enabled ->
                                when (val route = platform.authorizationRoute(enabled, store)) {
                                    PrivilegeServiceRoute -> navigator.navigate(route)
                                    null -> switchAutomator()
                                    else -> navigator.navigate(route)
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    SqDivider(startPadding = 0)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SqStat(
                            value = "跳过记录",
                            label = "点击查看",
                            centered = true,
                            modifier =
                                Modifier.weight(1f).clickable {
                                    navigator.navigate(RecordsRoute)
                                },
                        )
                        SqStat(
                            value = disabledCount.toString(),
                            label = "禁用应用",
                            centered = true,
                            modifier =
                                Modifier.weight(1f).clickable {
                                    navigator.navigate(DisabledRoute)
                                },
                        )
                        SqStat(
                            value = "守护状态",
                            label = if (store.guardPaused) "已暂停 · 点击恢复" else "守护中 · 点击暂停",
                            centered = true,
                            modifier =
                                Modifier.weight(1f).clickable {
                                    SettingsRepository.updateSettings {
                                        it.copy(guardPaused = !it.guardPaused)
                                    }
                                },
                        )
                    }
                }
                SqDivider()
                SqRow(
                    title = "工作模式",
                    value = modeLabel,
                    onClick = { navigator.navigate(WorkModeRoute) },
                )
            }

            if (!store.useA11y &&
                platform.privilegeStatus == DashboardPrivilegeStatus.DisconnectedDesired
            ) {
                SqHint("特权服务已断开，点上方状态卡重新连接，或改用无障碍模式。")
            }

            SqSection("规则")
            SqSurfaceCard {
                SqRow(
                    title = "瞬启识别",
                    subtitle = "关键词跳过与开关",
                    value = if (store.identifyEnabled) "已启用" else "已关闭",
                    leading = GkIcons.FlashOn,
                    valueColor = MaterialTheme.colorScheme.primary,
                    subtitleWeight = FontWeight.Medium,
                    onClick = { navigator.navigate(IdentifyRoute) },
                )
                SqDivider()
                SqRow(
                    title = "瞬启熔炉",
                    subtitle = "逐个应用挑模式",
                    value = "默认${defaultMode.label}",
                    leading = GkIcons.Category,
                    valueColor = MaterialTheme.colorScheme.primary,
                    subtitleWeight = FontWeight.Medium,
                    onClick = { navigator.navigate(ForgeRoute) },
                )
            }

            SqSection("连接")
            SqSurfaceCard {
                SqRow(
                    title = "ADB 授权",
                    subtitle = if (connected) "特权服务已连接" else "免 root 授权引导与命令",
                    value = when {
                        connected -> "已连接"
                        platform.privilegeAvailable -> "已授权"
                        else -> "未授权"
                    },
                    leading = GkIcons.Link,
                    valueColor =
                        if (connected || platform.privilegeAvailable) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    subtitleWeight = FontWeight.Medium,
                    onClick = { navigator.navigate(AdbRoute) },
                )
            }

            SqSection("其他")
            SqSurfaceCard {
                SqRow(
                    title = "保活与通知",
                    subtitle = "常驻通知、电池优化、自启动",
                    leading = GkIcons.Notifications,
                    subtitleWeight = FontWeight.Medium,
                    onClick = { navigator.navigate(SettingsRoute) },
                )
                SqDivider()
                SqRow(
                    title = "关于瞬启",
                    value = META.versionName,
                    leading = GkIcons.Info,
                    onClick = { navigator.navigate(AboutRoute) },
                )
            }
        }
    }
}
