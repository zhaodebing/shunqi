/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 统一反馈路径：识别命中与规则命中都只从这里出声。
 * 引擎代码不允许直接调用震动 / 横幅 / 计数。
 */
package li.gkd.app.identify

enum class SkipSource {
    /** 瞬启识别（关键词） */
    IDENTIFY,

    /** GKD 规则引擎 */
    RULE,
}

data class SkipFeedback(
    val source: SkipSource,
    val appId: String,
    /** 关键词或规则名，用于横幅文案的 ${1} */
    val label: String,
    /** 规则组名 / 识别来源名，用于 ${2} */
    val groupName: String? = null,
)

expect object FeedbackManager {
    /**
     * 跳过成功后的唯一出口：计数、震动、横幅。
     * 必须在任意线程可调用；内部派发到主线程，不做耗时操作。
     */
    fun onSkip(feedback: SkipFeedback)
}
