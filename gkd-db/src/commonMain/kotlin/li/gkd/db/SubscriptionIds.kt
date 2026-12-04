package li.gkd.db

object SubscriptionIds {
    const val LOCAL = -2L
    const val LOCAL_HTTP = -1L

    /** 瞬启识别（非订阅、非规则）的命中记录来源 */
    const val IDENTIFY = -3L

    fun isLocal(id: Long): Boolean = id == LOCAL || id == LOCAL_HTTP

    fun isRemote(id: Long): Boolean = id >= 0
}
