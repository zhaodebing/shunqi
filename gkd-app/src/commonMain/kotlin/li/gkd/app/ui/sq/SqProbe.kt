/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.ui.sq

/** 平台侧的小探针：悬浮窗状态与 ADB 命令拼装。 */
expect object SqProbe {
    /** (说明, 命令) 列表，命令按当前包名生成。 */
    fun adbCommands(): List<Pair<String, String>>

    fun overlayGranted(): Boolean

    /** 跳系统「显示在其他应用上层」设置 */
    fun openOverlaySettings()
}
