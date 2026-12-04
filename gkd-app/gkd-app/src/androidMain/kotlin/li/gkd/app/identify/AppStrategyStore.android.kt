/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.identify

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import li.gkd.app.app.applicationScope
import li.gkd.app.settings.SettingsRepository
import li.gkd.db.AppStrategy
import li.gkd.db.Db

actual object AppStrategyStore {
    private val modesValue = MutableStateFlow<Map<String, AppStrategyMode>>(emptyMap())

    actual val modes: StateFlow<Map<String, AppStrategyMode>> = modesValue

    /** 首页用：多少个应用被设为「仅规则」 */
    actual val ruleOnlyCount: StateFlow<Int> =
        modes
            .map { map -> map.values.count { it == AppStrategyMode.RULE_ONLY } }
            .stateIn(applicationScope(), SharingStarted.Eagerly, 0)

    actual val disabledCount: StateFlow<Int> =
        modes
            .map { map -> map.values.count { it == AppStrategyMode.DISABLED } }
            .stateIn(applicationScope(), SharingStarted.Eagerly, 0)

    actual fun initialize() {
        applicationScope().launch {
            try {
                Db.appStrategyDao.observeAll().collect { rows ->
                    modesValue.value =
                        rows.associate { row -> row.packageName to AppStrategyMode.of(row.mode) }
                }
            } catch (_: Throwable) {
                // 数据库还没准备好/迁移失败时不要把这个异常抛到主线程
            }
        }
    }

    actual fun modeOf(packageName: String): AppStrategyMode =
        modesValue.value[packageName]
            ?: AppStrategyMode.of(SettingsRepository.settings.value.defaultSkipMode)

    actual fun defaultMode(): AppStrategyMode =
        AppStrategyMode.of(SettingsRepository.settings.value.defaultSkipMode)

    actual suspend fun setMode(packageName: String, mode: AppStrategyMode) {
        Db.appStrategyDao.upsert(
            AppStrategy(
                packageName = packageName,
                mode = mode.value,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    actual suspend fun clear(packageName: String) {
        Db.appStrategyDao.delete(packageName)
    }
}
