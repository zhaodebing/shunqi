/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 订阅规则：列表 / 添加链接 / 更新 / 启停 / 删除。
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import li.gkd.app.subscription.SubscriptionRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.component.GkIcon
import li.gkd.app.ui.component.GkIconButton
import li.gkd.app.ui.component.GkIcons
import li.gkd.app.ui.navigation.SubsAppListRoute
import li.gkd.app.ui.text.formatTimeAgo
import li.gkd.app.util.ToastUtils
import li.gkd.db.Db
import li.gkd.db.SubscriptionIds
import li.gkd.db.SubsItem

@Composable
fun SqSubsPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val scope = rememberCoroutineScope()
    val items by Db.subsItemDao.query().collectAsStateWithLifecycle(initialValue = emptyList())
    val snapshot by SubscriptionRepository.snapshotFlow.collectAsStateWithLifecycle()
    val subscriptions = snapshot.value?.subscriptions.orEmpty()
    val remoteItems = items.filter { !SubscriptionIds.isLocal(it.id) }

    var addDialog by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    SqScreen(
        title = "订阅规则",
        onBack = navigator::pop,
        actions = {
            if (busy) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            } else {
                TextButton(
                    enabled = remoteItems.isNotEmpty(),
                    onClick = {
                        busy = true
                        scope.launch {
                            val result = SubscriptionRepository.refresh()
                            busy = false
                            result.message()?.let(ToastUtils::show)
                        }
                    },
                ) { Text("更新") }
                GkIconButton(GkIcons.Add, onClick = { addDialog = true })
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding =
                androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 28.dp,
                ),
        ) {
            if (remoteItems.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "还没有订阅",
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SqHint("粘贴一条订阅链接，规则会自动拉取并在本地匹配。")
                        TextButton(onClick = { addDialog = true }) { Text("添加订阅链接") }
                    }
                }
            }
            items(remoteItems, key = { it.id }) { item ->
                Spacer(Modifier.height(10.dp))
                val subscription = subscriptions[item.id]
                var menuOpen by remember { mutableStateOf(false) }
                SqSurfaceCard {
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { navigator.navigate(SubsAppListRoute(item.id)) }
                            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = subscription?.name ?: "载入中…",
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = buildString {
                                    val ruleCount =
                                        subscription?.let { s ->
                                            s.globalGroups.size + s.apps.sumOf { it.groups.size }
                                        }
                                    if (ruleCount != null) append("$ruleCount 条规则 · ")
                                    append("更新于 ")
                                    append(formatTimeAgo(item.mtime))
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = item.enable,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    SubscriptionRepository.requestEnabled(item.id, enabled)
                                }
                            },
                        )
                        Box {
                            GkIconButton(
                                GkIcons.MoreVert,
                                onClick = { menuOpen = true },
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("立即更新") },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            SubscriptionRepository.refresh(item.id).message()
                                                ?.let(ToastUtils::show)
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("删除订阅") },
                                    onClick = {
                                        menuOpen = false
                                        scope.launch {
                                            SubscriptionRepository.delete(item.id).message()
                                                ?.let(ToastUtils::show)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (addDialog) {
        AddSubsDialog(
            onDismiss = { addDialog = false },
            onConfirm = { url, done ->
                scope.launch {
                    busy = true
                    val result = SubscriptionRepository.addOrModifyRemote(url)
                    busy = false
                    result.message()?.let(ToastUtils::show)
                    if (result is li.gkd.app.subscription.SubscriptionResult.Success) {
                        addDialog = false
                    }
                    done()
                }
            },
        )
    }
}

@Composable
private fun AddSubsDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, () -> Unit) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加订阅") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("订阅链接") },
                    placeholder = { Text("https://…/gkd.json5") },
                )
                Text(
                    text = "订阅由第三方规则作者维护，导入前请自行确认来源。",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() && !submitting,
                onClick = {
                    submitting = true
                    onConfirm(text.trim()) { submitting = false }
                },
            ) { Text(if (submitting) "导入中…" else "导入") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
