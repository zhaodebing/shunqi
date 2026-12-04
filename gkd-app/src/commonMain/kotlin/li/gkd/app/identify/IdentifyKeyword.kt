/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 关键词表：内置词在 LegacyCore（跳过/跳過/略過/skip/skipad）里，
 * 这里只存用户在「瞬启识别」页自己加的词，匹配时做完全相等比较。
 */
package li.gkd.app.identify

import kotlinx.serialization.Serializable

@Serializable
data class IdentifyKeyword(
    val text: String,
    val enabled: Boolean = true,
    val order: Int = 0,
)

object IdentifyKeywords {
    fun activeTexts(list: List<IdentifyKeyword>): List<String> =
        list.filter { it.enabled && it.text.isNotBlank() }.sortedBy { it.order }.map { it.text }

    fun merged(custom: List<IdentifyKeyword>?): List<IdentifyKeyword> = custom.orEmpty()
}
