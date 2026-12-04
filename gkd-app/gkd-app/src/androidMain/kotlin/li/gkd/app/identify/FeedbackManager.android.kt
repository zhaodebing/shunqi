/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.identify

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import li.gkd.app.META
import li.gkd.app.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import li.gkd.app.app.applicationScope
import li.gkd.app.settings.SettingsRepository
import li.gkd.db.ActionLog
import li.gkd.db.Db
import li.gkd.db.SubscriptionIds
import li.gkd.app.util.AndroidToastUtils

actual object FeedbackManager {
    private const val VIBRATE_MILLIS = 18L

    /** 同一应用 800ms 内只出一次声：两个引擎都跳成功、或连着点两下，都只震动一次 */
    private var lastAppId: String? = null
    private var lastAt = 0L

    actual fun onSkip(feedback: SkipFeedback) {
        val now = System.currentTimeMillis()
        if (feedback.appId == lastAppId && now - lastAt < 800) return
        lastAppId = feedback.appId
        lastAt = now
        if (feedback.source == SkipSource.IDENTIFY) recordIdentifyHit(feedback)
        // 计数先加，横幅里 ${3} 显示的是这次的值
        SettingsRepository.incrementActionCount()
        val count = SettingsRepository.actionCount.value
        if (SettingsRepository.settings.value.vibrateOnSkip && feedback.appId != META.appId) {
            vibrate()
        }
        AndroidToastUtils.showSkip(
            label = feedback.label,
            groupName = feedback.groupName ?: labelOf(feedback.source),
            count = count,
        )
    }

    /** 识别命中没有规则可记，用 subs_id = -3 写一条记录，和历史命中合并成同一个统计口径 */
    private fun recordIdentifyHit(feedback: SkipFeedback) {
        val now = System.currentTimeMillis()
        applicationScope().launch(Dispatchers.IO) {
            try {
                Db.actionLogDao.insert(
                    ActionLog(
                        ctime = now,
                        appId = feedback.appId,
                        activityId = null,
                        subsId = SubscriptionIds.IDENTIFY,
                        subsVersion = 0,
                        groupKey = 0,
                        groupType = 0,
                        ruleIndex = 0,
                        ruleKey = null,
                    ),
                )
            } catch (_: Throwable) {
                // 记录失败不影响跳过本身
            }
        }
    }

    private fun labelOf(source: SkipSource): String =
        when (source) {
            SkipSource.IDENTIFY -> "瞬启识别"
            SkipSource.RULE -> "规则"
        }

    private fun vibrate() {
        val vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION") app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        if (vibrator == null || !vibrator.hasVibrator()) return
        runCatching {
            vibrator.vibrate(
                VibrationEffect.createOneShot(VIBRATE_MILLIS, 255),
            )
        }
    }
}
