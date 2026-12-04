/*
 * 瞬启 —— 基于 gkd-kit/gkd 修改 (GPL-3.0-only)
 */
package li.gkd.app.ui.sq

/** 把赞赏码存到相册。kind = "wechat" / "alipay" */
expect fun saveRewardImage(kind: String): Boolean
