/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 禁用应用：名单里的应用，瞬启识别和规则引擎都不生效。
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.image.GkAppIcon

@Composable
fun SqDisabledPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val scope = rememberCoroutineScope()
    val catalog by AppInfoRepository.state.collectAsStateWithLifecycle()
    val modes by AppStrategyStore.modes.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val apps =
        catalog.snapshot?.visibleApps.orEmpty().filter { app ->
            query.isBlank() ||
                app.name.contains(query, ignoreCase = true) ||
                app.id.contains(query, ignoreCase = true)
        }
    val disabledCount = modes.count { it.value == AppStrategyMode.DISABLED }

    SqScreen(title = "禁用应用", onBack = navigator::pop) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        ) {
            item {
                SqSurfaceCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "打开开关后，这个应用不再跳广告",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "识别和规则都不生效，适合支付、游戏这类不能被误点的应用。已禁用 $disabledCount 个。",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
            items(apps, key = { it.id }) { app ->
                val disabled = modes[app.id] == AppStrategyMode.DISABLED
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                if (disabled) {
                                    AppStrategyStore.clear(app.id)
                                } else {
                                    AppStrategyStore.setMode(app.id, AppStrategyMode.DISABLED)
                                }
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
                            text = if (disabled) "不跳广告" else "正常跳过",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = disabled,
                        onCheckedChange = {
                            scope.launch {
                                if (disabled) {
                                    AppStrategyStore.clear(app.id)
                                } else {
                                    AppStrategyStore.setMode(app.id, AppStrategyMode.DISABLED)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
