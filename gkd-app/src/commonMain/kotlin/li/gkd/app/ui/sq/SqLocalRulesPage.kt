/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 本地规则：只有本机订阅（id = -2），新增 / 编辑 / 删除都走上游规则编辑器，
 * 但本地规则永远不联网、不覆盖。
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import li.gkd.app.subscription.SubscriptionRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.navigation.UpsertRuleGroupRoute
import li.gkd.db.SubscriptionIds

private data class LocalGroupRow(
    val key: Int,
    val name: String,
    val appId: String?,
    val appName: String?,
    val ruleCount: Int,
    val desc: String?,
)

@Composable
fun SqLocalRulesPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val snapshot by SubscriptionRepository.snapshotFlow.collectAsStateWithLifecycle()
    val local = snapshot.value?.subscriptions?.get(SubscriptionIds.LOCAL)
    val rows = buildList {
        local?.globalGroups?.forEach { group ->
            add(
                LocalGroupRow(
                    key = group.key,
                    name = group.name,
                    appId = null,
                    appName = null,
                    ruleCount = group.rules.size,
                    desc = group.desc,
                ),
            )
        }
        local?.apps?.forEach { app ->
            app.groups.forEach { group ->
                add(
                    LocalGroupRow(
                        key = group.key,
                        name = group.name,
                        appId = app.id,
                        appName = app.name ?: app.id,
                        ruleCount = group.rules.size,
                        desc = group.desc,
                    ),
                )
            }
        }
    }

    SqScreen(
        title = "本地规则",
        onBack = navigator::pop,
        actions = {
            TextButton(
                onClick = { navigator.navigate(UpsertRuleGroupRoute(subsId = SubscriptionIds.LOCAL)) },
            ) { Text("新建") }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        ) {
            if (rows.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("还没有本地规则", fontSize = 15.sp)
                        SqHint("本地规则只在这台手机上生效，适合给没有订阅的应用补一条。")
                        TextButton(
                            onClick = {
                                navigator.navigate(
                                    UpsertRuleGroupRoute(subsId = SubscriptionIds.LOCAL),
                                )
                            },
                        ) { Text("新建规则组") }
                    }
                }
            } else {
                item {
                    SqHint("点一条规则组可以编辑；长按系统返回键可退出编辑。")
                }
                items(rows, key = { "${it.appId}:${it.key}" }) { row ->
                    Spacer(Modifier.height(10.dp))
                    SqSurfaceCard {
                        Row(
                            Modifier.fillMaxWidth()
                                .androidxClick { navigator.navigate(
                                    UpsertRuleGroupRoute(
                                        subsId = SubscriptionIds.LOCAL,
                                        groupKey = row.key,
                                        appId = row.appId,
                                    ),
                                ) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = row.name,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = buildString {
                                        if (row.appName != null) {
                                            append(row.appName)
                                            append(" · ")
                                        }
                                        append("${row.ruleCount} 条规则")
                                        row.desc?.takeIf { it.isNotBlank() }?.let {
                                            append(" · ")
                                            append(it)
                                        }
                                    },
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.androidxClick(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
