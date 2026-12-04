/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.ui.sq

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import li.gkd.app.META
import li.gkd.app.platform.openExternalUri
import li.gkd.app.resources.Res
import li.gkd.app.resources.reward_alipay
import li.gkd.app.resources.reward_wechat
import li.gkd.app.ui.MainViewModel
import li.gkd.app.util.ToastUtils
import li.gkd.app.util.copyText
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** 公众号 / 工具页地址，来自旧版关于页 */
private const val OFFICIAL_ACCOUNT = "趣味暖心"
private const val TOOLS_URL = "https://v.v8l.cn/s/x5ft8Ed"
private const val UPSTREAM_URL = "https://github.com/gkd-kit/gkd"

@Composable
fun SqAboutPage() {
    val navigator = MainViewModel.requireCurrent().navigator
    var showReward by remember { mutableStateOf(false) }

    SqScreen(title = "关于", onBack = navigator::pop) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = "瞬启",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "版本 ${META.versionName}",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "把开屏广告跳过去，然后什么都不做。",
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(22.dp))

            SqSurfaceCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showReward = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "请我喝杯咖啡",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "微信 / 支付宝，随意就好",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "赞赏",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            SqSurfaceCard {
                SqRow(
                    title = "公众号「$OFFICIAL_ACCOUNT」",
                    subtitle = "新版本与小工具先发在这里",
                    value = "复制",
                    valueColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        copyText(OFFICIAL_ACCOUNT)
                        ToastUtils.show("已复制公众号名称，去微信搜索即可")
                    },
                )
                SqDivider()
                SqRow(
                    title = "更多小工具",
                    subtitle = "网盘地址，浏览器打开",
                    onClick = { openExternalUri(TOOLS_URL) },
                )
            }

            Spacer(Modifier.height(10.dp))
            SqSurfaceCard {
                SqRow(
                    title = "瞬启源码",
                    subtitle = "按 GPL-3.0 随发布提供",
                    onClick = {
                        ToastUtils.show("源码随发布包提供，仓库地址可在公众号获取")
                    },
                )
                SqDivider()
                SqRow(
                    title = "上游源码",
                    subtitle = "GKD · GPL-3.0",
                    onClick = { openExternalUri(UPSTREAM_URL) },
                )
                SqDivider()
                SqRow(
                    title = "与 GKD 深度融合创作",
                    subtitle = "基于其规则引擎二次开发",
                    onClick = {
                        openExternalUri("https://www.gnu.org/licenses/gpl-3.0.html")
                    },
                )
            }

            Spacer(Modifier.height(16.dp))
            SqHint(
                "所有规则在本地匹配执行，应用不联网上报、不收集任何使用数据。",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showReward) {
        RewardDialog(onDismiss = { showReward = false })
    }
}

@Composable
private fun RewardDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "请我喝杯咖啡",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "赞赏随意，心意到了就好",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RewardQr(Res.drawable.reward_wechat, "微信", "wechat")
                RewardQr(Res.drawable.reward_alipay, "支付宝", "alipay")
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "长按图片可保存",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "关闭",
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onDismiss() }
                        .padding(horizontal = 28.dp, vertical = 10.dp),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RewardQr(drawable: DrawableResource, label: String, kind: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(drawable),
            contentDescription = label,
            modifier =
                Modifier
                    .size(132.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            if (saveRewardImage(kind)) {
                                ToastUtils.show("已保存到相册 · Pictures/瞬启")
                            } else {
                                ToastUtils.show("保存失败，请截图保存")
                            }
                        },
                    ),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
