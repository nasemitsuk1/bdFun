package com.aritxonly.bdfun.ui

private val loginHosts = listOf(
    "https://passport.bilibili.com/", "https://api.bilibili.com/", "https://www.bilibili.com/",
)
private val accountKeys = setOf("SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5", "sid")

/** 仅重置站点登录态。设备标识、其他站点和应用自己的会话仓库都不受影响。 */
internal suspend fun preparePassportSession(
    read: (String) -> String,
    expire: suspend (String, String) -> Unit,
): Boolean {
    fun keys(url: String) = read(url).splitToSequence(';')
        .map { it.substringBefore('=').trim() }.filter { it in accountKeys }.toSet()
    val shared = loginHosts.flatMap(::keys).toSet()
    val expired = "=; Max-Age=0; Path=/; Secure; HttpOnly"
    for (name in shared) expire(loginHosts.first(), "$name$expired; Domain=bilibili.com")
    // 兼容仅对单个子域生效的 host-only Cookie。
    for (url in loginHosts) {
        for (name in keys(url)) expire(url, "$name$expired")
    }
    return loginHosts.none { "SESSDATA" in keys(it) }
}
