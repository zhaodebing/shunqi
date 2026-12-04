/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import li.gkd.app.model.findOption
import li.gkd.app.settings.AutomatorMode
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.home.dashboardPlatformState
import li.gkd.app.ui.navigation.KeepAliveRoute
import li.gkd.app.ui.navigation.WorkModeRoute
import li.gkd.app.ui.platform.LocalUiHost
import li.gkd.app.ui.platform.RefreshPermissions
import li.gkd.app.ui.platform.ignoresBatteryOptimizations
import li.gkd.app.ui.platform.setStatusServiceEnabled
import org.jetbrains.compose.resources.stringResource

@Composable
fun SqSettingsPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val host = LocalUiHost.current
    RefreshPermissions()
    val platform = dashboardPlatformState()
    val store by SettingsRepository.settings.collectAsStateWithLifecycle()
    val battery = ignoresBatteryOptimizations()

    SqScreen(title = "保活与通知", onBack = navigator::pop) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Spacer(Modifier.height(6.dp))
            SqSurfaceCard {
                SqSwitchRow(
                    title = "常驻通知",
                    subtitle = "在通知栏显示运行状态，减少被系统回收",
                    checked = platform.statusRunning && store.enableStatusService,
                    onCheckedChange = { host.setStatusServiceEnabled(it) },
                )
            }

            SqSection("跳过提示")
            val template =
                when {
                    store.actionToast.isBlank() || store.actionToast == "GKD" -> "已跳过 \${3} 次"
                    else -> store.actionToast
                }
            var editing by remember { mutableStateOf(false) }
            SqSurfaceCard {
                SqSwitchRow(
                    title = "命中提示",
                    subtitle = "跳过时在屏幕下方弹一条",
                    checked = store.toastWhenClick,
                    onCheckedChange = { value ->
                        SettingsRepository.updateSettings { it.copy(toastWhenClick = value) }
                    },
                )
                SqDivider()
                SqRow(
                    title = "提示文案",
                    subtitle = "横幅上显示的文字",
                    value = template,
                    onClick = { editing = true },
                )
            }

            SqSection("保活")
            SqSurfaceCard {
                SqRow(
                    title = "电池优化白名单",
                    subtitle = "允许后台不被系统限制",
                    value = when (battery) {
                        true -> "已允许"
                        false -> "未允许"
                        null -> "检测中"
                    },
                    onClick = { navigator.navigate(KeepAliveRoute) },
                )
                SqDivider()
                SqRow(
                    title = "自启动与省电策略",
                    subtitle = "按机型跳转到对应设置",
                    onClick = { navigator.navigate(KeepAliveRoute) },
                )
            }

            SqSection("连接")
            SqSurfaceCard {
                SqRow(
                    title = "工作模式",
                    value = stringResource(
                        AutomatorMode.entries.findOption(store.automatorMode).labelResource,
                    ),
                    onClick = { navigator.navigate(WorkModeRoute) },
                )
            }

            Spacer(Modifier.height(16.dp))

            if (editing) {
                ToastTextDialog(
                    initial = template,
                    onDismiss = { editing = false },
                    onSave = { text ->
                        editing = false
                        SettingsRepository.updateSettings { it.copy(actionToast = text) }
                    },
                )
            }
        }
    }
}


@Composable
private fun ToastTextDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("提示文案") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                )
                TextButton(onClick = { text = "已跳过 \${3} 次" }) { Text("恢复默认") }
            }
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { onSave(text.trim()) }) {
                Text("保存")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
