package io.github.chaniug.bingdaily.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONArray
import java.io.IOException

object NasaApodParser {
    /** 去掉 NASA 返回的 HTML 标签，得到可安全展示的纯文本署名/说明 */
    fun stripHtml(raw: String): String = raw
        .replace(Regex("(?is)<br\\s*/?>"), " ")
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&#8217;", "'")
        .replace("&quot;", "\"")
        .replace(Regex("\\s+"), " ")
        .trim()

    fun firstLink(raw: String): String =
        Regex("""href=["']([^"']+)["']""").find(raw)?.groupValues?.get(1).orEmpty()

    private val IMAGE_EXT = Regex("(?i)\\.(jpg|jpeg|png|webp)(\\?.*)?$")

    /** 解析 APOD 新接口 JSON 数组，仅保留图片条目 */
    fun parse(body: String): List<WallpaperItem> {
        val arr = JSONArray(body)
        val result = ArrayList<WallpaperItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (!"image".equals(obj.optString("media_type"), ignoreCase = true)) continue
            val date = obj.optString("date", "").trim()
            val hdurl = obj.optString("hdurl", "").trim()
            val url = obj.optString("url", "").trim()
            val imageUrl = hdurl.ifEmpty { url.takeIf { IMAGE_EXT.containsMatchIn(it) }.orEmpty() }
            if (date.isEmpty() || imageUrl.isEmpty()) continue

            val title = stripHtml(obj.optString("title", ""))
            val explanation = stripHtml(obj.optString("explanation", ""))
            val creditRaw = obj.optString("copyright", "").ifBlank { obj.optString("credit", "") }
            val credit = stripHtml(creditRaw).ifBlank { "NASA / APOD" }
            val link = firstLink(creditRaw).ifBlank { obj.optString("permalink", "") }

            result.add(
                WallpaperItem(
                    source = SourceId.NASA,
                    key = "${SourceId.NASA.prefValue}:$date",
                    date = date,
                    title = title.ifEmpty { "NASA APOD · $date" },
                    copyright = "$credit · NASA APOD",
                    copyrightLink = link,
                    category = WallpaperCategories.classifyNasa(title, explanation),
                    previewUrl = imageUrl,
                    downloadUrls = listOf(imageUrl),
                )
            )
        }
        return result
    }
}

/** NASA 天文每日一图（免 Key、国内可直连，旧 api.nasa.gov 已退役） */
class NasaApodRepository(
    private val client: OkHttpClient = ImageHttp.defaultClient(),
    private val baseUrl: String = "https://science.nasa.gov/wp-json/wp/v2/apod-basic",
    /** 探测到的图片最短边低于该值视为低清源图（上墙需放大 2 倍以上会明显发糊），直接从图库剔除 */
    private val minEdge: Int = 1080,
) {
    suspend fun fetchRecent(limit: Int = 8): List<WallpaperItem> = withContext(Dispatchers.IO) {
        val count = limit.coerceIn(1, 20)
        val url = "$baseUrl?per_page=$count"
        val body = String(ImageHttp.get(client, url), Charsets.UTF_8)
        val list = NasaApodParser.parse(body)
        if (list.isEmpty()) throw IOException("NASA APOD returned no images")
        filterLowResolution(list).ifEmpty { list }
    }

    /**
     * APOD 的 hdurl 为原始档案图，分辨率参差（实测既有 5600px 高清，也有 864px 老图）。
     * 用 Range 请求只拉图片头部探测尺寸，剔除最短边不足 [minEdge] 的条目；
     * 探测失败（网络异常/Range 不支持/格式未知）时保守保留，避免误伤导致图库为空。
     */
    private suspend fun filterLowResolution(items: List<WallpaperItem>): List<WallpaperItem> =
        coroutineScope {
            items.map { item ->
                async {
                    val dims = ImageHttp.probeDimensions(client, item.downloadUrls.first())
                    if (dims == null || dims.minEdge >= minEdge) item else null
                }
            }.awaitAll().filterNotNull()
        }

    suspend fun download(item: WallpaperItem): DownloadedBytes = withContext(Dispatchers.IO) {
        ImageHttp.downloadFirstAvailable(client, item.downloadUrls)
    }
}
