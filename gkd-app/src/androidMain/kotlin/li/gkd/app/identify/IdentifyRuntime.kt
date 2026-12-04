/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 识别调度，照搬「灵犀跳跃 9.00 / Svc.java」：
 *   - 探测点 0/30/70/…/10000ms（前 1 秒 11 次，之后变稀），窗口 9s（开屏类 12s）
 *   - 内容变化额外补探（≥80ms，最多 40 次），切回来只有内容变化时当作新窗口
 *   - 手指按着的时候不点；点完 350ms 复查，按钮还在就换深度点击/手势再来一次
 *   - 成功后这个应用停 8 秒，避免连续误触
 */
package li.gkd.app.identify

import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import li.gkd.app.META
import li.gkd.app.app
import li.gkd.app.matching.AndroidAutomationSession
import li.gkd.app.settings.SettingsRepository
import li.gkd.app.settings.SettingsStore

object IdentifyRuntime {
    private val SEQ =
        intArrayOf(
            0, 30, 70, 120, 180, 250, 330, 420, 520, 640, 780, 950,
            1200, 1500, 1900, 2400, 3000, 3800, 4800, 6000, 8000, 10000,
        )
    private const val WIN = 9000L
    private const val WIN_SPLASH = 12000L
    private const val CONTENT_GAP = 80L
    private const val MAX_CONTENT_PROBES = 40
    private const val KINDS = LegacyCore.KIND_TEXT or LegacyCore.KIND_ID

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var service: AndroidAutomationSession? = null
    private var pkg = ""
    private var cls = ""
    private var winStart = 0L
    private var token = 0
    private var contentProbes = 0
    private var lastActAt = 0L
    private var splashCls = false
    private var lastWindowId = -1
    private var lastScanCost = 0L
    private var fingerDown = false
    private var pausePkg = ""
    private var pauseUntil = 0L
    private var probeJob: Job? = null
    private var pending = false

    fun onServiceEvent(event: AccessibilityEvent?, session: AndroidAutomationSession) {
        // 这里跑在无障碍主线程上：任何异常都会让系统判服务故障，所以整体兜住
        try {
            handleEvent(event, session)
        } catch (_: Throwable) {
        }
    }

    private fun handleEvent(event: AccessibilityEvent?, session: AndroidAutomationSession) {
        if (event == null) return
        // 伴生/特权无障碍服务也会收到同一批事件：只让主服务跑识别，避免同一屏扫两遍、点两下
        if (session is li.gkd.app.service.A11yService &&
            li.gkd.app.service.A11yService.instance !== session
        ) {
            return
        }
        val settings = SettingsRepository.settings.value
        if (!settings.identifyEnabled) return
        service = session
        LegacyCore.userKeywords =
            IdentifyKeywords.activeTexts(IdentifyKeywords.merged(settings.identifyKeywords))
                .toTypedArray()
        val now = System.currentTimeMillis()

        when (event.eventType) {
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_START -> {
                fingerDown = true
                token++
                scope.launch {
                    delay(750)
                    fingerDown = false
                }
                return
            }
            AccessibilityEvent.TYPE_TOUCH_INTERACTION_END -> {
                fingerDown = false
                return
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                val p = event.packageName?.toString().orEmpty()
                if (p != pkg) {
                    // 热启动：只有内容变化、没有新的窗口事件
                    if (p.isNotEmpty() && p != META.appId && now - winStart > 800) {
                        newWindow(p, activeClass(), now, event.windowId)
                    }
                    return
                }
                if (now - winStart >= windowMs() || now - lastActAt <= CONTENT_GAP) return
                if (contentProbes >= MAX_CONTENT_PROBES) return
                lastActAt = now
                contentProbes++
                val t = token
                scope.launch {
                    delay(40)
                    if (t == token) probe()
                }
                return
            }
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val p = event.packageName?.toString().orEmpty()
                if (p.isEmpty() || p == META.appId) return
                // 输入法/状态栏/系统弹层盖在当前页面上：忽略，别打断正在跑的探测
                if (!activeIsAppWindow(session)) return
                if (PackageGuard.blocked(p)) {
                    // 切到桌面/系统界面 = 这一轮结束，顺手清掉"刚跳过"的暂停记账，
                    // 否则短时间内反复打开同一个应用，第二次就不干活了
                    token++
                    pkg = ""
                    cls = ""
                    pausePkg = ""
                    pauseUntil = 0
                    return
                }
                val c = event.className?.toString().orEmpty()
                val windowChanged = event.windowId > 0 && event.windowId != lastWindowId
                // 清后台再打开、以及同一个 Activity 里后弹出的广告页，
                // 包名和类名都可能没变 —— 靠 windowId 和"距上一轮太久"来识别成新窗口
                if (p != pkg || c != cls || windowChanged || now - winStart > 4000) {
                    newWindow(p, c, now, event.windowId)
                }
                return
            }
            else -> return
        }
    }

    private fun windowMs(): Long = if (splashCls) WIN_SPLASH else WIN

    /** 旧包 activeIsAppWindow()：当前活动窗口必须是普通应用窗口 */
    private fun activeIsAppWindow(session: AndroidAutomationSession): Boolean =
        try {
            val active = session.windowInfos.firstOrNull { it.isActive } ?: return true
            active.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION
        } catch (_: Throwable) {
            true
        }

    private fun activeClass(): String {
        val c = currentClass ?: return cls
        return c
    }

    private var currentClass: String? = null

    private fun newWindow(packageName: String, className: String, now: Long, windowId: Int = -1) {
        if (LegacyCore.neverSplash(className)) return
        pkg = packageName
        cls = className
        currentClass = className
        winStart = now
        lastWindowId = windowId
        contentProbes = 0
        splashCls = LegacyCore.splashClass(className)
        // 新的一屏：上一次跳过的冷却不再适用于这一屏（否则清后台重开会"第一次不跳"）
        pausePkg = ""
        pauseUntil = 0
        token++
        val t = token
        probeJob?.cancel()
        probeJob =
            scope.launch {
                var elapsed = 0L
                for (point in SEQ) {
                    val wait = point - elapsed
                    if (wait > 0) delay(wait)
                    elapsed = point.toLong()
                    if (t != token) return@launch
                    if (System.currentTimeMillis() - winStart > windowMs()) return@launch
                    probe()
                }
            }
    }

    private fun probe() {
        if (fingerDown || pending) return
        // 上一枪太慢就跳过这个探测点，别把密集探测点堆成队列
        if (lastScanCost > 60 && System.currentTimeMillis() - lastActAt < lastScanCost) return
        if (pkg.isEmpty() || PackageGuard.blocked(pkg)) return
        val s = service ?: return
        val now = System.currentTimeMillis()
        if (pausePkg == pkg && now < pauseUntil) return
        val settings = SettingsRepository.settings.value
        if (SkipRouter.effectivePlan(AppStrategyStore.modeOf(pkg)).identify.not() || !settings.identifyEnabled) {
            return
        }
        val root = s.windowNodeInfo ?: return
        val metrics = app.resources.displayMetrics
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        lastActAt = now
        val scanStartedAt = System.currentTimeMillis()
        val res =
            try {
                LegacyCore.scan(
                    pkg = pkg,
                    root = root,
                    w = w,
                    h = h,
                    allowClose = false,
                    allowedKinds = KINDS,
                    strictMiddle = !splashCls,
                    splashWindow = splashCls,
                )
            } catch (_: Throwable) {
                return
            }
        lastScanCost = System.currentTimeMillis() - scanStartedAt
        if (res.badPage) return
        val cand = res.cands.firstOrNull() ?: return
        fire(s, cand, w, h, pkg)
    }

    private fun fire(
        s: AndroidAutomationSession,
        cand: LegacyCore.Cand,
        w: Int,
        h: Int,
        packageName: String,
    ) {
        pending = true
        scope.launch {
            try {
                // 1. performAction（不经过触摸层）
                var ok = false
                try {
                    ok = LegacyCore.click(cand.node, w, h)
                } catch (_: Throwable) {}
                if (!ok) {
                    // 2. 手势：点节点中心
                    ok = tapCenter(s, cand.node, h)
                }
                if (!ok) {
                    // 3. 深度点击
                    ok = LegacyCore.clickDeep(cand.node, w, h)
                }
                if (!ok) return@launch

                delay(180)
                if (gone(s, cand)) {
                    FeedbackManager.onSkip(
                        SkipFeedback(
                            source = SkipSource.IDENTIFY,
                            appId = packageName,
                            label = cand.why,
                            groupName = "瞬启识别",
                        ),
                    )
                    pausePkg = packageName
                    pauseUntil = System.currentTimeMillis() + 8000
                    token++
                } else {
                    // 复查没消失：再来一次手势
                    tapCenter(s, cand.node, h)
                    delay(220)
                    if (gone(s, cand)) {
                        FeedbackManager.onSkip(
                            SkipFeedback(
                                source = SkipSource.IDENTIFY,
                                appId = packageName,
                                label = cand.why,
                                groupName = "瞬启识别",
                            ),
                        )
                        pausePkg = packageName
                        pauseUntil = System.currentTimeMillis() + 8000
                        token++
                    }
                }
            } finally {
                pending = false
            }
        }
    }

    private fun tapCenter(s: AndroidAutomationSession, node: AccessibilityNodeInfo, h: Int): Boolean {
        val r = LegacyCore.rect(node) ?: return false
        if (r.isEmpty) return false
        val x = (r.left + r.right) / 2
        var y = (r.top + r.bottom) / 2
        y = y.coerceIn(1, h - 2)
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture =
            android.accessibilityservice.GestureDescription.Builder()
                .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 40))
                .build()
        return try {
            val svc = (s as? android.accessibilityservice.AccessibilityService) ?: return false
            svc.dispatchGesture(gesture, null, null)
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** 与旧包 targetGone 一致：优先按 viewId 查，其次按文字查 */
    private fun gone(s: AndroidAutomationSession, cand: LegacyCore.Cand): Boolean {
        val root = s.windowNodeInfo ?: return true
        val vid =
            try {
                cand.node.viewIdResourceName
            } catch (_: Throwable) {
                null
            }
        if (!vid.isNullOrEmpty()) {
            return try {
                root.findAccessibilityNodeInfosByViewId(vid).isNullOrEmpty()
            } catch (_: Throwable) {
                true
            }
        }
        val text = LegacyCore.nodeText(cand.node)
        if (text.isNotEmpty()) {
            return try {
                val list = root.findAccessibilityNodeInfosByText(text)
                list.isNullOrEmpty() ||
                    list.none { LegacyCore.nodeText(it) == text && it.isVisibleToUser }
            } catch (_: Throwable) {
                true
            }
        }
        return true
    }
}
