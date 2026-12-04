package li.gkd.app.platform.service

import li.gkd.app.service.StatusService
import li.gkd.app.settings.SettingsRepository

/** 只剩常驻通知的启停，其余调试/监控类服务已移除。 */
object ServiceController {
    fun setStatusEnabled(enabled: Boolean) {
        if (enabled) StatusService.start() else StatusService.stop()
        SettingsRepository.updateSettings { it.copy(enableStatusService = enabled) }
    }
}
