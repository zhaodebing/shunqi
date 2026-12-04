/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * ADB 授权：先看状态，再照着做，命令一键复制。不做任何"自动 root"的假承诺。
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import li.gkd.app.platform.writeClipboardText
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.component.GkIcon
import li.gkd.app.ui.component.GkIcons
import li.gkd.app.ui.home.DashboardPrivilegeStatus
import li.gkd.app.ui.home.dashboardPlatformState
import li.gkd.app.ui.navigation.PrivilegeServiceRoute
import li.gkd.app.ui.navigation.WorkModeRoute
import li.gkd.app.ui.platform.RefreshPermissions
import li.gkd.app.ui.platform.openA11ySettings
import li.gkd.app.util.ToastUtils
import androidx.compose.ui.unit.dp as dpUnit

@Composable
fun SqAdbPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    RefreshPermissions()
    val platform = dashboardPlatformState()
    val store by SettingsRepository.settings.collectAsStateWithLifecycle()
    val overlay = SqProbe.overlayGranted()
    val commands = SqProbe.adbCommands()
    val connected = platform.privilegeStatus == DashboardPrivilegeStatus.Connected

    SqScreen(title = "ADB 授权", onBack = navigator::pop) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            // 应用内配对：priv-kit 的 PrivilegeScaffold 自带「无线调试配对」流程
            SqSurfaceCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "应用内配对（推荐）",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "开发者选项里打开「无线调试」，进入「使用配对码配对设备」，把弹出的六位配对码填进来即可，不需要电脑。",
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { navigator.navigate(PrivilegeServiceRoute) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (connected) "已连接，查看特权服务" else "开始配对 / 连接") }
                }
            }

            SqSurfaceCard {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SqStatusLine("无障碍服务", if (platform.a11yEnabled) "已开启" else "未开启") {
                        openA11ySettings()
                    }
                    SqDivider()
                    SqStatusLine(
                        "修改安全设置",
                        if (platform.writeSecureSettings) "已授权" else "未授权",
                    ) { navigator.navigate(PrivilegeServiceRoute) }
                    SqDivider()
                    SqStatusLine(
                        "悬浮窗",
                        if (overlay) "已允许" else "未允许",
                        if (overlay) null else ({ SqProbe.openOverlaySettings() }),
                    )
                    SqDivider()
                    SqStatusLine(
                        "特权服务（ADB）",
                        when (platform.privilegeStatus) {
                            DashboardPrivilegeStatus.Connected -> "已连接"
                            DashboardPrivilegeStatus.DisconnectedDesired -> "已断开"
                            DashboardPrivilegeStatus.Disconnected -> "未连接"
                        },
                        { navigator.navigate(PrivilegeServiceRoute) },
                    )
                }
            }

            SqSection("怎么授权")
            SqSurfaceCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepLine(1, "打开开发者选项：设置 → 关于手机 → 连点「版本号」7 次。")
                    StepLine(2, "进入开发者选项，打开「USB 调试」；没有电脑时用「无线调试」。")
                    StepLine(3, "数据线连电脑，在电脑终端输入 adb devices 确认设备已连上。")
                    StepLine(4, "复制下面的命令，在电脑终端逐条粘贴执行。")
                    StepLine(5, "回到本页，状态会变绿；无障碍服务也可直接在系统设置里打开。")
                }
            }

            SqHint("上面是应用内无线调试配对。也可以用电脑 ADB 或 Shizuku 启动一次特权服务，效果一样。")

            SqSection("命令")
            commands.forEach { (title, command) ->
                Spacer(Modifier.height(10.dp))
                SqSurfaceCard {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = title,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            TextButton(
                                onClick = {
                                    writeClipboardText(command)
                                    ToastUtils.show("已复制")
                                },
                            ) {
                                GkIcon(
                                    imageVector = GkIcons.ContentCopy,
                                    modifier = Modifier.height(15.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.height(0.dp))
                            }
                        }
                        Text(
                            text = command,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { navigator.navigate(WorkModeRoute) }) {
                Text("打开工作模式设置")
            }
            SqHint(
                if (connected) "特权服务已连接，大多数权限已经可用，不需要重复执行上面的命令。"
                else "当前工作模式：" + (if (store.useA11y) "无障碍" else "自动化（ADB）"),
            )
        }
    }
}

@Composable
private fun SqStatusLine(title: String, value: String, onClick: (() -> Unit)?) {
    SqRow(
        title = title,
        value = value,
        onClick = onClick,
        showArrow = onClick != null,
        reserveArrow = onClick == null,
    )
}

@Composable
private fun StepLine(index: Int, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = index.toString(),
            modifier = Modifier.padding(end = 10.dp, top = 1.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
