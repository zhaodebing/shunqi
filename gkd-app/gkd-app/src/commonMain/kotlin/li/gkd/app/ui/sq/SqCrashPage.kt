/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 临时排查用：把本地记录的崩溃堆栈显示出来，可以一键复制。
 */
package li.gkd.app.ui.sq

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import li.gkd.app.crash.CrashData
import li.gkd.app.crash.FileCrashStorage
import li.gkd.app.ui.MainViewModel
import li.gkd.app.util.copyText
import li.gkd.app.ui.text.formatTimeAgo

@Composable
fun SqCrashPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    var records by remember { mutableStateOf<List<CrashData>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        records = withContext(Dispatchers.IO) { runCatching { FileCrashStorage.load() }.getOrDefault(emptyList()) }
        loaded = true
    }

    SqScreen(title = "崩溃记录", onBack = navigator::pop) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        ) {
            if (loaded && records.isEmpty()) {
                item { SqHint("没有记录。", modifier = Modifier.padding(top = 40.dp)) }
            }
            items(records, key = { it.id }) { record ->
                Spacer(Modifier.height(10.dp))
                SqSurfaceCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                text = "${record.name} · ${formatTimeAgo(record.mtime)}",
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            TextButton(
                                onClick = { copyText("${record.message}\n\n${record.stackTrace}") },
                            ) { Text("复制") }
                        }
                        Text(
                            text = record.message ?: "(no message)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = record.stackTrace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
