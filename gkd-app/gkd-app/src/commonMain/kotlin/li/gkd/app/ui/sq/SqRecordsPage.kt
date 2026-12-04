/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 触发记录：规则命中与瞬启识别命中都在这里，按时间倒序。
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import li.gkd.app.subscription.RawSubscription
import li.gkd.app.subscription.SubscriptionRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.image.GkAppIcon
import li.gkd.app.ui.navigation.AppConfigRoute
import li.gkd.app.ui.text.formatTimeAgo
import li.gkd.db.ActionLog
import li.gkd.db.Db
import li.gkd.db.SubscriptionIds

@Composable
fun SqRecordsPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val logs by Db.actionLogDao.query().collectAsStateWithLifecycle(initialValue = emptyList())
    val catalog by AppInfoRepository.state.collectAsStateWithLifecycle()
    val snapshot by SubscriptionRepository.snapshotFlow.collectAsStateWithLifecycle()

    val apps = catalog.snapshot?.apps.orEmpty()
    val subscriptions = snapshot.value?.subscriptions.orEmpty()

    var confirmClear by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    SqScreen(
        title = "触发记录",
        onBack = navigator::pop,
        actions = {
            if (logs.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) { Text("删除") }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        ) {
            if (logs.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 90.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("还没有记录", fontSize = 15.sp)
                        SqHint("跳过成功一次就会出现在这里，规则和瞬启识别都算。")
                    }
                }
            } else {
                item { SqHint("最近 ${logs.size} 条，点一下可以看这个应用的规则") }
                items(logs, key = { it.id }) { log ->
                    RecordRow(
                        log = log,
                        appName = apps[log.appId]?.name ?: log.appId,
                        source = sourceOf(log, subscriptions),
                        onClick = { navigator.navigate(AppConfigRoute(log.appId)) },
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空触发记录？") },
            text = { Text("只删除这份列表，「已跳过」的总数不受影响。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        scope.launch { Db.actionLogDao.deleteAll() }
                    },
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun RecordRow(
    log: ActionLog,
    appName: String,
    source: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GkAppIcon(appId = log.appId, size = 32.dp)
        Column(
            Modifier.weight(1f).padding(start = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = appName,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = source,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = formatTimeAgo(log.ctime),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun sourceOf(log: ActionLog, subscriptions: Map<Long, RawSubscription>): String {
    if (log.subsId == SubscriptionIds.IDENTIFY) return "瞬启识别 · 关键词跳过"
    val subscription = subscriptions[log.subsId] ?: return "规则命中"
    val group =
        if (log.groupType == 0) {
            subscription.globalGroups.find { it.key == log.groupKey }?.name
        } else {
            subscription.apps
                .find { it.id == log.appId }
                ?.groups
                ?.find { it.key == log.groupKey }
                ?.name
        }
    return if (group != null) "${subscription.name} · $group" else subscription.name
}
