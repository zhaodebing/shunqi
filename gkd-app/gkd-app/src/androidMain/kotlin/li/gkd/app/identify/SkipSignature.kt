/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 规则引擎侧的去重签名：同一控件 800ms 内只点一次。
 */
package li.gkd.app.identify

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

fun signatureOf(node: AccessibilityNodeInfo): String {
    val rect = Rect()
    node.getBoundsInScreen(rect)
    return SkipDedup.signature(
        packageName = node.packageName?.toString(),
        viewId = node.viewIdResourceName,
        text = node.text ?: node.contentDescription,
        left = rect.left,
        top = rect.top,
        right = rect.right,
        bottom = rect.bottom,
    )
}
