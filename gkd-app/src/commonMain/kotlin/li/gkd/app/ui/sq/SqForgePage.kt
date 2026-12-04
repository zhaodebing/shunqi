/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 瞬启熔炉：订阅规则入口 + 全局默认模式 + 逐个应用选模式。
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import li.gkd.app.app.AppInfoRepository
import li.gkd.app.identify.AppStrategyMode
import li.gkd.app.identify.AppStrategyStore
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.subscription.SubscriptionRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.component.GkIcon
import li.gkd.app.ui.component.GkIcons
import li.gkd.app.ui.image.GkAppIcon
import li.gkd.app.ui.navigation.LocalRulesRoute
import li.gkd.app.ui.navigation.SubsRoute
import li.gkd.db.Db
import li.gkd.db.SubscriptionIds

@Composable
fun SqForgePage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val scope = rememberCoroutineScope()
    val catalog by AppInfoRepository.state.collectAsStateWithLifecycle()
    val modes by AppStrategyStore.modes.collectAsStateWithLifecycle()
    val settings by SettingsRepository.settings.collectAsStateWithLifecycle()
    val snapshot by SubscriptionRepository.snapshotFlow.collectAsStateWithLifecycle()
    val hits by
        Db.actionLogDao.countGroupedByApp().collectAsStateWithLifecycle(initialValue = emptyList())

    var query by remember { mutableStateOf("") }
    var editingDefault by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<String?>(null) }

    val defaultMode = AppStrategyMode.of(settings.defaultSkipMode)
    val subCount = snapshot.value?.subscriptions?.keys?.count { !SubscriptionIds.isLocal(it) } ?: 0
    val localRuleCount =
        snapshot.value?.subscriptions?.get(SubscriptionIds.LOCAL).let { local ->
            if (local == null) 0 else local.globalGroups.size + local.apps.sumOf { it.groups.size }
        }
    val hitMap = remember(hits) { hits.associate { it.appId to it.count } }
    val apps =
        catalog.snapshot?.visibleApps.orEmpty().filter { app ->
            query.isBlank() ||
                app.name.contains(query, ignoreCase = true) ||
                app.id.contains(query, ignoreCase = true)
        }

    // 按策略分组：设置过的应用排前面，越"特殊"越靠上，方便找「仅规则 / 双引擎」
    val sections: List<Pair<String, List<li.gkd.app.model.AppInfo>>> = run {
        val explicit = apps.filter { modes.containsKey(it.id) }
        val follow = apps.filter { !modes.containsKey(it.id) }
        val order =
            listOf(
                AppStrategyMode.RULE_ONLY to "仅规则",
                AppStrategyMode.BOTH to "双引擎叠加",
                AppStrategyMode.IDENTIFY_ONLY to "仅瞬启",
                AppStrategyMode.DISABLED to "禁用",
            )
        buildList {
            order.forEach { (mode, label) ->
                val group = explicit.filter { modes[it.id] == mode }
                if (group.isNotEmpty()) add(label to group)
            }
            if (follow.isNotEmpty()) add("跟随默认（${defaultMode.label}）" to follow)
        }
    }

    SqScreen(title = "瞬启熔炉", onBack = navigator::pop) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        ) {
            item {
                SqSurfaceCard {
                    SqRow(
                        title = "全局默认模式",
                        subtitle = "没有单独设置的应用都用这个",
                        value = defaultMode.label,
                        onClick = { editingDefault = true },
                    )
                    SqHint(
                        text = "跳不过的应用，请在下方应用内开启仅规则或双引擎叠加",
                        modifier =
                            Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 0.dp,
                                bottom = 10.dp,
                            ),
                    )
                }
                Spacer(Modifier.height(12.dp))
                SqSurfaceCard {
                    SqRow(
                        title = "订阅规则",
                        subtitle = "导入订阅链接，自动更新",
                        value = if (subCount > 0) "$subCount 个订阅" else "未添加",
                        onClick = { navigator.navigate(SubsRoute) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                SqSurfaceCard {
                    SqRow(
                        title = "本地规则",
                        subtitle = "自己写的规则，存在本机",
                        value = if (localRuleCount > 0) "$localRuleCount 条" else "空",
                        onClick = { navigator.navigate(LocalRulesRoute) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("搜索应用") },
                )
                Spacer(Modifier.height(4.dp))
            }
            sections.forEach { (label, groupApps) ->
                item(key = "header-$label") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 18.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier
                                .padding(end = 8.dp)
                                .size(6.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = " · ${groupApps.size}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(groupApps, key = { "$label-${it.id}" }) { app ->
                val explicit = modes[app.id]
                val mode = explicit ?: defaultMode
                val disabled = explicit == AppStrategyMode.DISABLED
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (disabled) {
                                li.gkd.app.util.ToastUtils.show(
                                    "「${app.name.ifBlank { app.id }}」在禁用应用中，需先从禁用名单移除",
                                )
                            } else {
                                editingApp = app.id
                            }
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GkAppIcon(appId = app.id, size = 34.dp)
                    Column(
                        Modifier.weight(1f).padding(start = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = app.name.ifBlank { app.id },
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = buildString {
                                if (disabled) {
                                    append("已禁用 · 需从禁用应用移除")
                                } else {
                                    append(mode.label)
                                    if (explicit == null) append("（默认）")
                                    val count = hitMap[app.id] ?: 0
                                    if (count > 0) append(" · 已跳过 $count 次")
                                }
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    GkIcon(
                        imageVector = GkIcons.KeyboardArrowRight,
                        modifier = Modifier.padding(horizontal = 4.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        contentDescription = null,
                    )
                }
                }
            }
        }
    }

    if (editingDefault) {
        ModeDialog(
            title = "全局默认模式",
            current = defaultMode,
            allowReset = false,
            onDismiss = { editingDefault = false },
            onPick = { mode ->
                editingDefault = false
                SettingsRepository.updateSettings { it.copy(defaultSkipMode = mode.value) }
            },
            onReset = {},
        )
    }

    val editingPackage = editingApp
    if (editingPackage != null) {
        val appName = catalog.snapshot?.apps?.get(editingPackage)?.name ?: editingPackage
        ModeDialog(
            title = appName,
            current = modes[editingPackage] ?: defaultMode,
            allowReset = modes.containsKey(editingPackage),
            onDismiss = { editingApp = null },
            onPick = { mode ->
                editingApp = null
                scope.launch { AppStrategyStore.setMode(editingPackage, mode) }
            },
            onReset = {
                editingApp = null
                scope.launch { AppStrategyStore.clear(editingPackage) }
            },
        )
    }
}

@Composable
private fun ModeDialog(
    title: String,
    current: AppStrategyMode,
    allowReset: Boolean,
    onDismiss: () -> Unit,
    onPick: (AppStrategyMode) -> Unit,
    onReset: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                AppStrategyMode.UI_MODES.forEach { mode ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(mode) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == current, onClick = { onPick(mode) })
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(text = mode.label, fontSize = 15.sp)
                            Text(
                                text = modeDescription(mode),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (allowReset) {
                TextButton(onClick = onReset) { Text("恢复默认") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun modeDescription(mode: AppStrategyMode): String =
    when (mode) {
        AppStrategyMode.IDENTIFY_ONLY -> "只走瞬启识别，不跑规则"
        AppStrategyMode.RULE_ONLY -> "只走订阅/本地规则"
        AppStrategyMode.BOTH -> "两条引擎同时在跑，任一命中即跳过"
        AppStrategyMode.IDENTIFY_FIRST -> "先瞬启识别，规则同时兜底"
        AppStrategyMode.DISABLED -> "不跳广告"
    }
