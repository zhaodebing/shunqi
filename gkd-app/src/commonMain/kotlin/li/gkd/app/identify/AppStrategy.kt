/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 应用级策略：决定这条窗口事件交给谁。
 */
package li.gkd.app.identify

import kotlinx.coroutines.flow.StateFlow

enum class AppStrategyMode(val value: Int, val label: String) {
    IDENTIFY_FIRST(0, "瞬启优先"),
    IDENTIFY_ONLY(1, "仅瞬启"),
    RULE_ONLY(2, "仅规则"),
    BOTH(3, "双引擎叠加"),

    /** 禁用应用：识别与规则一律不生效（只存在策略表里，不出现在熔炉的选项里） */
    DISABLED(4, "禁用");

    companion object {
        /** 界面只提供这三种；IDENTIFY_FIRST 仅为兼容旧记录保留 */
        val UI_MODES: List<AppStrategyMode> = listOf(IDENTIFY_ONLY, RULE_ONLY, BOTH)

        /**
         * 读取持久化的模式。
         * 旧版本存过 IDENTIFY_FIRST(0)（"先识别、规则兜底"），新方案没有这个选项，
         * 读出来统一按「仅瞬启」处理，不做数据库迁移，也不会崩。
         */
        fun of(value: Int): AppStrategyMode =
            when (value) {
                IDENTIFY_ONLY.value -> IDENTIFY_ONLY
                RULE_ONLY.value -> RULE_ONLY
                BOTH.value -> BOTH
                DISABLED.value -> DISABLED
                else -> IDENTIFY_ONLY
            }
    }
}

/** 一次窗口事件要跑哪些引擎。 */
data class SkipPlan(
    val identify: Boolean,
    val rules: Boolean,
)

object SkipRouter {
    /** 首页暂停时，两个引擎都不参与（无障碍服务本身照常运行） */
    fun paused(): Boolean = li.gkd.app.settings.SettingsRepository.settings.value.guardPaused

    fun effectivePlan(mode: AppStrategyMode): SkipPlan =
        if (paused()) SkipPlan(identify = false, rules = false) else plan(mode)

    fun plan(mode: AppStrategyMode): SkipPlan =
        when (mode) {
            AppStrategyMode.IDENTIFY_FIRST -> SkipPlan(identify = true, rules = true)
            AppStrategyMode.IDENTIFY_ONLY -> SkipPlan(identify = true, rules = false)
            AppStrategyMode.RULE_ONLY -> SkipPlan(identify = false, rules = true)
            AppStrategyMode.BOTH -> SkipPlan(identify = true, rules = true)
            AppStrategyMode.DISABLED -> SkipPlan(identify = false, rules = false)
        }
}

/** 策略存储：Room 表 `app_strategy`（v20），android 侧实现。 */
expect object AppStrategyStore {
    val modes: StateFlow<Map<String, AppStrategyMode>>

    val ruleOnlyCount: StateFlow<Int>

    /** 禁用名单里有多少个应用 */
    val disabledCount: StateFlow<Int>

    fun initialize()

    fun modeOf(packageName: String): AppStrategyMode

    fun defaultMode(): AppStrategyMode

    suspend fun setMode(packageName: String, mode: AppStrategyMode)

    suspend fun clear(packageName: String)
}

/**
 * 跨引擎去重：同一个控件的签名在 800ms 内只允许被点一次。
 * 识别引擎点击前 claim，规则引擎执行前询问；规则点成功也 claim。
 */
object SkipDedup {
    const val COOLDOWN_MS = 800L

    private var lastSignature: String? = null
    private var lastAt: Long = 0L

    /** 规则刚跳成功：同一应用 1.2 秒内不再让别的规则接着点（豆瓣那种一次开屏点 4 下的问题） */
    private const val RULE_QUIET_MS = 1200L
    private var ruleSkipAt = 0L
    private var ruleSkipPkg: String? = null

    /** 坐标按 16px 网格取整：同一个按钮在不同时刻量到的 bounds 抖动不会变成另一个签名 */
    private const val GRID = 16

    fun signature(
        packageName: String?,
        viewId: String?,
        text: CharSequence?,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ): String {
        val centerX = (left + right) / 2 / GRID * GRID
        val centerY = (top + bottom) / 2 / GRID * GRID
        return buildString {
            append(packageName.orEmpty())
            append('|')
            append(viewId.orEmpty())
            append('|')
            append(text?.toString().orEmpty())
            append('|')
            append(centerX)
            append(',')
            append(centerY)
        }
    }

    @Synchronized
    fun claim(signature: String, now: Long = System.currentTimeMillis()): Boolean {
        if (recent(signature, now)) return false
        lastSignature = signature
        lastAt = now
        return true
    }

    @Synchronized
    fun recentlyClaimed(signature: String, now: Long = System.currentTimeMillis()): Boolean =
        recent(signature, now)

    /** 点了但没生效：把占位还回去，别挡住规则引擎兜底 */
    @Synchronized
    fun markRuleSkip(packageName: String) {
        ruleSkipPkg = packageName
        ruleSkipAt = System.currentTimeMillis()
    }

    @Synchronized
    fun rulesQuiet(packageName: String): Boolean =
        ruleSkipPkg == packageName &&
            System.currentTimeMillis() - ruleSkipAt < RULE_QUIET_MS

    @Synchronized
    fun release(signature: String) {
        if (lastSignature == signature) lastSignature = null
    }

    private fun recent(signature: String, now: Long): Boolean =
        signature == lastSignature && now - lastAt in 0..COOLDOWN_MS
}
