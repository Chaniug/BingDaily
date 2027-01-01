package io.github.chaniug.bingdaily.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.IOException

data class DownloadedBytes(
    val bytes: ByteArray,
    val url: String,
    val usedFallback: Boolean,
)

class BingRepository(
    private val client: OkHttpClient = defaultClient(),
    private val host: String = BingUrls.DEFAULT_HOST,
) {
    companion object {
        fun defaultClient(): OkHttpClient = ImageHttp.defaultClient()
    }

    /** 拉取最近最多 16 天的 Bing 精选（分页 idx=0 与 idx=8 各 8 条，合并去重） */
    suspend fun fetchRecent(maxItems: Int = 16): List<BingImage> = withContext(Dispatchers.IO) {
        val merged = LinkedHashMap<String, BingImage>()
        val pageSizes = listOf(0 to 8, 8 to 8)
        for ((idx, count) in pageSizes) {
            val remaining = maxItems - merged.size
            if (remaining <= 0) break
            val pageCount = minOf(count, remaining)
            if (pageCount <= 0) continue
            try {
                val list = getJson(BingUrls.archiveUrl(idx = idx, count = pageCount, host = host))
                for (item in list) {
                    merged.putIfAbsent(item.key, item)
                }
            } catch (e: IOException) {
                // 第一页失败视为整体网络不可用；第二页失败时已有 8 天可用，容忍部分成功
                if (merged.isEmpty()) throw e
            }
        }
        if (merged.isEmpty()) throw IOException("Bing archive returned no images")
        merged.values.toList()
    }

    /** 下载指定图片：优先官方原生竖版，失败或空字节时自动回退 UHD 原图 */
    suspend fun download(urlbase: String): DownloadedBytes = withContext(Dispatchers.IO) {
        downloadFromUrls(BingUrls.candidates(urlbase, host))
    }

    internal fun downloadFromUrls(urls: List<String>): DownloadedBytes =
        ImageHttp.downloadFirstAvailable(client, urls)

    private fun getJson(url: String): List<BingImage> {
        return BingParser.parse(String(ImageHttp.get(client, url), Charsets.UTF_8))
    }
}
