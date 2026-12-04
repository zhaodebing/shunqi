/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 *
 * 本文件是「灵犀跳跃 9.00 / Core.java」的 Kotlin 移植（逻辑逐条对照，未做"优化"）：
 * 文字判定、控件 id 判定、广告容器空按钮、尺寸/列表/输入框/CTA 等防误触闸门，
 * 以及先 performAction、失败再手势的点击策略。
 */
package li.gkd.app.identify

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import li.gkd.app.app
import java.util.Locale

object LegacyCore {
    // ---- 常量（与旧包一致，不要随意改） ----
    private val KEY = arrayOf("跳过", "跳過", "略過", "skip", "skipad")

    private val IDS_SKIP =
        arrayOf(
            "tv_skip", "skip", "btn_skip", "skip_btn", "tv_skip_btn", "skad_skip", "iv_skip",
            "skipView", "ms_skipView", "skip_button", "skip_ad_button", "skip_parent_view",
            "welcome_ad_view_skip", "tobid_splash_skip_ll", "hiad_skip_text", "ad_skip_text",
            "ksad_splash_circle_skip_view", "ksad_splash_circle_skip_left_view",
            "splash_skip_text", "tv_operation_skip", "tobid_splash_skip_text",
            "anythink_myoffer_splash_skip", "tv_tiaoguo", "tv_main_splash_skip",
        )

    private val IDS_CLOSE = arrayOf("splash_ad_close")

    private val FULL_IDS =
        arrayOf(
            "com.byted.pangle:id/tt_splash_skip_btn",
            "com.byted.pangle:id/tt_splash_clickbar_skip",
            "com.huawei.hms.ads.uiengine:id/hiad_skip_text",
        )

    private val SUFFIX =
        arrayOf(
            "tt_splash_skip_btn", "tt_splash_skip_view", "tt_splash_clickbar_skip",
            "hiad_skip_text", "tv_close_time", "splash_skip", "skip_btn", "skip_view",
            "splash_skip_text", "ms_skipView", "tobid_splash_skip_ll", "tobid_splash_skip_text",
            "anythink_myoffer_splash_skip", "welcome_ad_view_skip", "adgain_splash_skip_ll",
            "splashAdvert_skipLayout", "ksad_skip_view_skip",
        )

    private val SPLASH_CLS =
        arrayOf(
            "splash", "welcome", "adver", "launch", "loading", "start", "mobiads", "bontai",
            "pangle", "bytedance", "gdt", "ksad", "mintegral", "sigmob", "topon", "tanx",
            "adnut", "openadsdk", "stub_standard", "mobrewardvideo", "adactivity", "taku",
            "tobid", "adgain", "anythink", "mimo", "beizi",
        )

    private val AD_HINT =
        arrayOf(
            "第三方应用", "摇一摇", "上滑查看", "点击跳转", "互动广告",
            "惊喜奖励", "落地页", "向上滑动", "点击即可进入",
        )

    private val PAGE_NEG =
        arrayOf(
            "历史记录", "搜索历史", "搜索结果", "跳过片", "阅读并同意", "选择兴趣",
            "相关搜索", "青少年模式", "青少年守护模式",
        )

    private val CTA =
        arrayOf(
            "查看", "详情", "了解", "下载", "安装", "立即", "领取", "免费", "打开", "进入",
            "跳转", "体验", "预约", "购买", "抢", "试玩", "咨询", "微信", "小程序", "不感兴趣", "反馈",
        )

    private val NEG = arrayOf("vip", "会员", "元", "块", "-", "¥", "￥", "折", "券")

    private val AD_ROOT_IDS =
        arrayOf(
            "ad_container", "splash_container", "splash_root", "ad_root",
            "splash_ad_view", "welcome_ad_view", "ad_view_layout", "splashLayout", "splash_layout",
            "ksad_splash_root_container", "pyAdLayout", "adsFl",
            "ksad_container", "advertising_container", "adcontainer",
        )

    private val NEVER = arrayOf("search", "setting", "detail", "webview", "login", "chat")

    private val SCROLLERS =
        arrayOf("ScrollView", "RecyclerView", "ListView", "GridView", "NestedScrollView")

    private val HEAD_WORDS = arrayOf("点击", "點擊", "快速", "广告", "廣告", "立即", "直接", "一键", "一鍵")
    private val HEAD_RE = Regex("[s秒|>》：:]*")
    private val TAIL_RE = Regex("[s秒后广告|>》】\\]()（）:：,，.。·]*")

    /** 用户自定义关键词（设置里那张表），只做完全相等匹配 */
    @Volatile var userKeywords: Array<String> = emptyArray()

    /** 包名 -> 该应用专属的跳过控件 id（assets/appids.txt，跟旧包同一份表） */
    private val appIds = HashMap<String, Array<String>>()

    fun loadAppIds() {
        if (appIds.isNotEmpty()) return
        try {
            val reader = app.assets.open("appids.txt").bufferedReader()
            try {
                while (true) {
                    val line = reader.readLine() ?: break
                    val tab = line.indexOf('\t')
                    if (tab <= 0) continue
                    val ids = line.substring(tab + 1).split(",").filter { it.isNotEmpty() }
                    if (ids.isNotEmpty()) appIds[line.substring(0, tab)] = ids.toTypedArray()
                }
            } finally {
                reader.close()
            }
        } catch (_: Throwable) {
        }
    }

    const val KIND_ID = 2
    const val KIND_TEXT = 3

    // ---------------------------------------------------------------- 文字判定

    /** 去空白、去数字、去首尾标点、转小写；"跳过 5s" -> "跳过s" */
    fun norm(s: String?): String {
        if (s == null) return ""
        val t = s.trim().lowercase(Locale.ROOT)
        val sb = StringBuilder(t.length)
        for (c in t) {
            if (c.isWhitespace() || c in '0'..'9' || c == '\u00a0' || c == '\u3000') continue
            sb.append(c)
        }
        val p = "|<>()（）[]【】{}:：·•,，.。!！~—_、/\\\"'"
        var a = 0
        var b = sb.length
        while (a < b && p.indexOf(sb[a]) >= 0) a++
        while (b > a && p.indexOf(sb[b - 1]) >= 0) b--
        return sb.substring(a, b)
    }

    private fun headOk(r: String): Boolean {
        if (r.isEmpty()) return true
        if (HEAD_WORDS.any { it == r }) return true
        return HEAD_RE.matches(r)
    }

    private fun tailOk(r: String): Boolean {
        if (r.isEmpty()) return true
        if (r == "广告" || r == "廣告" || r == "进入" || r == "进入首页") return true
        return TAIL_RE.matches(r)
    }

    /** 是不是"跳过"按钮的文字（旧包原文逻辑） */
    fun hit(s: String): Boolean {
        if (s.isEmpty() || s.length > 10) return false
        for (k in KEY) {
            if (s == k) return true
            if (s.startsWith(k) && tailOk(s.substring(k.length))) return true
            if (s.endsWith(k) && headOk(s.substring(0, s.length - k.length))) return true
        }
        for (k in userKeywords) {
            if (k.isNotEmpty() && s == k.trim().lowercase(Locale.ROOT)) return true
        }
        return false
    }

    fun neg(s: String): Boolean = NEG.any { s.startsWith(it) }

    fun cta(s: String?): Boolean {
        if (s.isNullOrEmpty()) return false
        val t = s.lowercase(Locale.ROOT)
        return CTA.any { t.contains(it) }
    }

    fun nodeText(n: AccessibilityNodeInfo): String =
        try {
            var t = n.text
            if (t == null || t.isEmpty()) t = n.contentDescription
            t?.toString()?.trim().orEmpty()
        } catch (_: Throwable) {
            ""
        }

    // ---------------------------------------------------------------- 节点判定

    fun rect(n: AccessibilityNodeInfo): Rect? =
        try {
            Rect().also { n.getBoundsInScreen(it) }
        } catch (_: Throwable) {
            null
        }

    fun small(n: AccessibilityNodeInfo, w: Int, h: Int): Boolean {
        val r = rect(n) ?: return false
        if (r.isEmpty) return false
        return r.width() <= w * 0.85f &&
            r.height() <= h * 0.32f &&
            r.width().toLong() * r.height() <= w.toLong() * h * 0.38f
    }

    fun isInput(n: AccessibilityNodeInfo): Boolean {
        var p: AccessibilityNodeInfo? = n
        var i = 0
        while (i < 3 && p != null) {
            try {
                val c = p.className
                if (c != null && c.toString().endsWith("EditText")) return true
                p = p.parent
            } catch (_: Throwable) {
                return false
            }
            i++
        }
        return false
    }

    fun inList(n: AccessibilityNodeInfo): Boolean {
        var p: AccessibilityNodeInfo? = n
        var i = 0
        while (i < 12 && p != null) {
            try {
                val c = p.className
                if (c != null) {
                    val s = c.toString()
                    if (SCROLLERS.any { s.endsWith(it) }) return true
                }
                p = p.parent
            } catch (_: Throwable) {
                return false
            }
            i++
        }
        return false
    }

    /** 滚动列表中间的文字（信息流里的"跳过"）不算 */
    fun blockedByList(n: AccessibilityNodeInfo, h: Int): Boolean {
        if (!inList(n)) return false
        val r = rect(n) ?: return true
        if (r.isEmpty) return true
        val c = (r.top + r.bottom) / 2f
        return c >= h * 0.16f && c <= h * 0.84f
    }

    fun neverSplash(cls: String?): Boolean {
        if (cls == null) return false
        var s = cls.lowercase(Locale.ROOT)
        val dot = s.lastIndexOf('.')
        if (dot >= 0) s = s.substring(dot + 1)
        return NEVER.any { s.contains(it) }
    }

    fun splashClass(cls: String?): Boolean {
        if (cls == null) return false
        val s = cls.lowercase(Locale.ROOT)
        if (s.contains("launcher")) return false
        return SPLASH_CLS.any { s.contains(it) }
    }

    // ---------------------------------------------------------------- 扫描

    class Cand(
        val node: AccessibilityNodeInfo,
        val kind: Int,
        val key: String,
        val why: String,
        val containerVid: String? = null,
    )

    class Result {
        val cands = ArrayList<Cand>(2)
        var adHint = false
        var badPage = false
        var containerVid: String? = null
    }

    fun scan(
        pkg: String,
        root: AccessibilityNodeInfo?,
        w: Int,
        h: Int,
        allowClose: Boolean,
        allowedKinds: Int,
        strictMiddle: Boolean,
        splashWindow: Boolean,
    ): Result {
        val res = Result()
        if (root == null) return res
        loadAppIds()
        val adRoots = ArrayList<AccessibilityNodeInfo>(2)
        val wantText = allowedKinds and KIND_TEXT != 0

        // 第一趟：只读文字
        val q = ArrayDeque<AccessibilityNodeInfo>()
        q.addLast(root)
        var seen = 0
        while (q.isNotEmpty() && seen < 250) {
            val n = q.removeFirst()
            seen++
            val text = nodeText(n)
            if (adRoots.size < 2 && seen <= 45) {
                try {
                    val vid = n.viewIdResourceName
                    if (isAdRoot(vid)) adRoots.add(n)
                } catch (_: Throwable) {}
            }
            if (text.isNotEmpty()) {
                if (!res.adHint && AD_HINT.any { text.contains(it) }) res.adHint = true
                if (!res.badPage && PAGE_NEG.any { text.contains(it) }) res.badPage = true
                if (wantText && text.length <= 14) {
                    val nm = norm(text)
                    if (nm.isNotEmpty() && hit(nm) && !neg(nm)) {
                        try {
                            if (n.isVisibleToUser &&
                                !isInput(n) &&
                                !cta(text) &&
                                small(n, w, h) &&
                                !blockedByList(n, h)
                            ) {
                                var mid = false
                                if (strictMiddle) {
                                    val rr = rect(n)
                                    if (rr != null && !rr.isEmpty) {
                                        val f = ((rr.top + rr.bottom) / 2f) / h
                                        mid = f > 0.22f && f < 0.78f
                                    }
                                }
                                if (!mid) {
                                    res.cands.add(Cand(n, KIND_TEXT, "T:$text", "文字「$text」"))
                                    return res
                                }
                            }
                        } catch (_: Throwable) {}
                    }
                }
            }
            // 自绘开屏（酷安那种）：走到第 80 个节点还没有文字命中，就先试容器里的按钮，
            // 不必把整棵树扫完再回头找
            if (seen == 80 && adRoots.isNotEmpty() && res.cands.isEmpty()) {
                emptyButtonIn(adRoots[0], w, h)?.let {
                    res.cands.add(it)
                    return res
                }
            }
            try {
                val c = n.childCount
                for (i in 0 until c) n.getChild(i)?.let { q.addLast(it) }
            } catch (_: Throwable) {}
        }

        // 广告容器里的空按钮
        val wantId = allowedKinds and KIND_ID != 0
        if (wantId || res.adHint || adRoots.isNotEmpty()) {
            if (adRoots.isNotEmpty()) {
                res.containerVid =
                    try {
                        adRoots[0].viewIdResourceName
                    } catch (_: Throwable) {
                        null
                    }
            }
            emptyButtonIn(adRoots[0], w, h)?.let { res.cands.add(it) }
            if (res.cands.isNotEmpty()) return res
        }

        if (!wantId) return res
        if (!splashWindow && !res.adHint && adRoots.isEmpty()) return res

        // 第二趟：控件 id
        val q2 = ArrayDeque<AccessibilityNodeInfo>()
        q2.addLast(root)
        var seen2 = 0
        var bestId: Cand? = null
        while (q2.isNotEmpty() && seen2 < 250) {
            val n = q2.removeFirst()
            seen2++
            try {
                if (n.isVisibleToUser && !isInput(n) && small(n, w, h) && !blockedByList(n, h)) {
                    val text = nodeText(n)
                    if (!cta(text) && bestId == null) {
                        val vid = try {
                            n.viewIdResourceName
                        } catch (_: Throwable) {
                            null
                        }
                        val name = idMatch(vid, appIds[pkg], allowClose)
                        if (name != null) bestId = Cand(n, KIND_ID, "I:$name", "控件「$name」")
                    }
                }
            } catch (_: Throwable) {}
            try {
                val c = n.childCount
                for (i in 0 until c) n.getChild(i)?.let { q2.addLast(it) }
            } catch (_: Throwable) {}
        }
        bestId?.let { res.cands.add(it) }
        return res
    }

    private fun idMatch(vid: String?, pkgIds: Array<String>?, allowClose: Boolean): String? {
        if (vid == null) return null
        val slash = vid.lastIndexOf('/')
        val name = if (slash >= 0) vid.substring(slash + 1) else vid
        if (pkgIds != null && pkgIds.any { it == name }) return name
        if (IDS_SKIP.any { it == name }) return name
        if (allowClose && IDS_CLOSE.any { it == name }) return name
        if (SUFFIX.any { it.equals(name, ignoreCase = true) }) return name
        if (FULL_IDS.any { it == vid }) return name
        return null
    }

    private fun isAdRoot(vid: String?): Boolean {
        if (vid == null) return false
        val slash = vid.lastIndexOf('/')
        val name = (if (slash >= 0) vid.substring(slash + 1) else vid).lowercase(Locale.ROOT)
        return AD_ROOT_IDS.any { name.contains(it.lowercase(Locale.ROOT)) }
    }

    private fun skipTextChild(n: AccessibilityNodeInfo): String? {
        try {
            val c = n.childCount
            for (i in 0 until c.coerceAtMost(8)) {
                val ch = n.getChild(i) ?: continue
                val t = nodeText(ch)
                if (t.isEmpty() || t.length > 14) continue
                val nm = norm(t)
                if (nm.isNotEmpty() && hit(nm) && !neg(nm) && !cta(t)) return t
            }
        } catch (_: Throwable) {}
        return null
    }

    /** 广告容器里那个"没文字、可点击、很小的 View"（酷安这类自绘跳过键） */
    fun emptyButtonIn(adRoot: AccessibilityNodeInfo?, w: Int, h: Int): Cand? {
        if (adRoot == null) return null
        val cvid =
            try {
                adRoot.viewIdResourceName
            } catch (_: Throwable) {
                null
            }
        val q = ArrayDeque<AccessibilityNodeInfo>()
        q.addLast(adRoot)
        var seen = 0
        var best: Cand? = null
        var bestRank = 99
        var textHit: Cand? = null
        while (q.isNotEmpty() && seen < 120) {
            val n = q.removeFirst()
            seen++
            try {
                // ① 容器里带"跳过"字样的节点
                if (textHit == null && n.isVisibleToUser) {
                    val t = nodeText(n)
                    if (t.isNotEmpty() && t.length <= 14) {
                        val nm = norm(t)
                        if (nm.isNotEmpty() && hit(nm) && !neg(nm) && !cta(t) && small(n, w, h)) {
                            textHit = Cand(n, KIND_ID, "AT:$t", "文字「$t」", cvid)
                        }
                    }
                }
                // ② 可点击、子节点里带"跳过"字样（穿山甲那种"4s | 跳过"药丸）
                if (n.isClickable && n.isVisibleToUser && bestRank > 0) {
                    val st = skipTextChild(n)
                    if (st != null) {
                        val rp = rect(n)
                        if (rp != null && !rp.isEmpty &&
                            rp.width() <= w * 0.5f && rp.height() <= h * 0.15f
                        ) {
                            bestRank = 0
                            best = Cand(n, KIND_ID, "AC:$st", "文字「$st」", cvid)
                        }
                    }
                }
                // ③ 空按钮
                if (n.isClickable && n.childCount == 0 && n.isVisibleToUser && nodeText(n).isEmpty()) {
                    val r = rect(n)
                    if (r != null && r.width() > 0 && r.height() > 0 &&
                        r.width() < 220 && r.height() < 220 && r.width() <= w * 0.25f
                    ) {
                        var rank = 2
                        try {
                            val p = n.parent
                            if (p != null) {
                                var idx = -1
                                for (i in 0 until p.childCount) {
                                    val c = p.getChild(i)
                                    if (c != null && c == n) {
                                        idx = i
                                        break
                                    }
                                }
                                if (idx > 0) {
                                    val prev = p.getChild(idx - 1)
                                    val cn = prev?.className
                                    if (cn != null && cn.toString().endsWith("TextView")) rank = 0
                                }
                            }
                        } catch (_: Throwable) {}
                        if (rank < bestRank) {
                            bestRank = rank
                            best = Cand(n, KIND_ID, "A:$seen", "广告容器里的按钮", cvid)
                        }
                    }
                }
            } catch (_: Throwable) {}
            try {
                val c = n.childCount
                for (i in 0 until c) n.getChild(i)?.let { q.addLast(it) }
            } catch (_: Throwable) {}
        }
        return textHit ?: best
    }

    // ---------------------------------------------------------------- 点击

    /** 先 performAction（不经过触摸层），从自己往上找 6 层可点且不比原节点大 6 倍的 */
    fun click(n: AccessibilityNodeInfo, w: Int, h: Int): Boolean {
        var p: AccessibilityNodeInfo? = n
        val base = rect(n)
        var i = 0
        while (i < 6 && p != null) {
            try {
                if (p.isClickable && p.isEnabled && small(p, w, h)) {
                    val r = rect(p)
                    val tooBig =
                        base != null && r != null && !base.isEmpty &&
                            r.width().toLong() * r.height() >
                                6L * base.width() * base.height()
                    if (!tooBig && p.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                }
                p = p.parent
            } catch (_: Throwable) {
                return false
            }
            i++
        }
        return false
    }

    /** 深度点击：按钮压在状态栏里时放宽，往上 10 层找可点的（面积 ≤ 25% 屏） */
    fun clickDeep(n: AccessibilityNodeInfo, w: Int, h: Int): Boolean {
        var p: AccessibilityNodeInfo? = n
        var i = 0
        while (i < 10 && p != null) {
            try {
                if (p.isClickable && p.isEnabled) {
                    val r = rect(p)
                    if (r != null && r.width() > 0 && r.width() <= w * 0.9f &&
                        r.width().toLong() * r.height() <= w.toLong() * h * 0.25f
                    ) {
                        if (p.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                    }
                }
                p = p.parent
            } catch (_: Throwable) {
                return false
            }
            i++
        }
        return false
    }
}
