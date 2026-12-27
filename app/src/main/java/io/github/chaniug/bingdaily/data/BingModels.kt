package io.github.chaniug.bingdaily.data

data class BingImage(
    val startDate: String,
    val urlbase: String,
    val title: String,
    val copyright: String,
    val copyrightLink: String,
    val hsh: String,
) {
    /** 稳定的唯一键，用于判重与本地缓存文件名 */
    val key: String get() = urlbase

    /** 官方原生竖版图片 URL（1080x1920，专门竖构图） */
    val portraitUrl: String get() = BingUrls.portraitUrl(urlbase)

    /** 4K 横版原图 URL，作为竖版缺失时的兜底 */
    val fallbackUrl: String get() = BingUrls.fallbackWideUrl(urlbase)
}

object BingUrls {
    const val DEFAULT_HOST: String = "https://cn.bing.com"

    fun archiveUrl(idx: Int = 0, count: Int = 8, host: String = DEFAULT_HOST): String {
        require(idx >= 0) { "idx must be >= 0" }
        require(count in 1..8) { "Bing API returns at most 8 items per page" }
        return "$host/HPImageArchive.aspx?format=js&idx=$idx&n=$count&mkt=zh-CN&setlang=zh-Hans"
    }

    fun portraitUrl(urlbase: String, host: String = DEFAULT_HOST): String =
        "$host$urlbase" + "_1080x1920.jpg"

    fun fallbackWideUrl(urlbase: String, host: String = DEFAULT_HOST): String =
        "$host$urlbase" + "_UHD.jpg"

    /** 依次尝试的候选 URL：优先官方原生竖版，缺失时回退 UHD 横图本地裁切 */
    fun candidates(urlbase: String, host: String = DEFAULT_HOST): List<String> = listOf(
        portraitUrl(urlbase, host),
        fallbackWideUrl(urlbase, host),
    )
}
