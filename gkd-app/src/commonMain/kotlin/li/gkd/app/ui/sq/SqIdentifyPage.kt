/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 瞬启识别：开关 + 关键词表（可增删改）。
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import li.gkd.app.identify.IdentifyKeyword
import li.gkd.app.identify.IdentifyKeywords
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.ui.MainViewModel
import li.gkd.app.ui.component.GkIconButton
import li.gkd.app.ui.component.GkIcons

@Composable
fun SqIdentifyPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    val settings by SettingsRepository.settings.collectAsStateWithLifecycle()
    val keywords = IdentifyKeywords.merged(settings.identifyKeywords)
    val custom = settings.identifyKeywords != null

    var editing by remember { mutableStateOf<Int?>(null) }
    var adding by remember { mutableStateOf(false) }

    fun persist(list: List<IdentifyKeyword>) {
        val normalized = list.mapIndexed { index, item -> item.copy(order = index) }
        SettingsRepository.updateSettings { it.copy(identifyKeywords = normalized) }
    }

    SqScreen(title = "瞬启识别", onBack = navigator::pop) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        ) {
            item {
                SqSurfaceCard {
                    SqSwitchRow(
                        title = "启用瞬启识别",
                        subtitle = "进应用后 8 秒内持续找「跳过」按钮",
                        checked = settings.identifyEnabled,
                        onCheckedChange = { value ->
                            SettingsRepository.updateSettings { it.copy(identifyEnabled = value) }
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                SqSurfaceCard {
                    SqSwitchRow(
                        title = "跳过时震动",
                        subtitle = "识别和规则命中都震一下",
                        checked = settings.vibrateOnSkip,
                        onCheckedChange = { value ->
                            SettingsRepository.updateSettings { it.copy(vibrateOnSkip = value) }
                        },
                    )
                    SqDivider()
                    SqSwitchRow(
                        title = "跳过提示",
                        subtitle = "屏幕下方弹一条小横幅",
                        checked = settings.toastWhenClick,
                        onCheckedChange = { value ->
                            SettingsRepository.updateSettings { it.copy(toastWhenClick = value) }
                        },
                    )
                }
                Spacer(Modifier.height(14.dp))
                SqHint(
                    "只认叶子节点、且文本要等于关键词或在前后多两个字以内（跳过广告 / 点击跳过）；" +
                        "正文里出现「跳过」不会点。只处理全屏窗口，对话框不碰。",
                )
                SqSection("自定义关键词（${keywords.count { it.enabled }} 条启用）")
            }
            itemsIndexed(keywords, key = { index, item -> "$index-${item.text}" }) { index, item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { editing = index }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.text,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!item.enabled) {
                            Text(
                                text = "已停用",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = item.enabled,
                        onCheckedChange = { value ->
                            persist(keywords.toMutableList().also { it[index] = item.copy(enabled = value) })
                        },
                    )
                    GkIconButton(
                        GkIcons.Delete,
                        onClick = {
                            persist(keywords.toMutableList().also { it.removeAt(index) })
                        },
                    )
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { adding = true }) { Text("添加关键词") }
                    Spacer(Modifier.weight(1f))
                    if (custom) {
                        TextButton(
                            onClick = {
                                SettingsRepository.updateSettings { it.copy(identifyKeywords = null) }
                            },
                        ) { Text("恢复默认") }
                    }
                }
                SqHint(
                    "内置 5 条：跳过 / 跳過 / 略過 / skip / skipad。" +
                        "`跳过 5s`、`5s|跳过`、`点击跳过`、`跳过广告` 靠首尾白名单认出来，不用单列。" +
                        "下面是自定义关键词，必须完全相等才认。",
                )
            }
        }
    }

    if (adding) {
        KeywordDialog(
            title = "添加关键词",
            initial = "",
            onDismiss = { adding = false },
            onConfirm = { text ->
                adding = false
                persist(keywords + IdentifyKeyword(text.trim(), order = keywords.size))
            },
        )
    }

    val editIndex = editing
    if (editIndex != null && editIndex in keywords.indices) {
        val current = keywords[editIndex]
        KeywordDialog(
            title = "编辑关键词",
            initial = current.text,
            onDismiss = { editing = null },
            onConfirm = { text ->
                editing = null
                persist(
                    keywords.toMutableList().also { it[editIndex] = current.copy(text = text.trim()) },
                )
            },
        )
    }
}

@Composable
private fun KeywordDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("关键词") },
                )
                Text(
                    text = "建议 2–6 个字，太短容易误点正文。",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onConfirm(text) },
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
