package io.github.chaniug.bingdaily.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** 各图源共用的轻量 HTTP 客户端与多候选下载器 */
object ImageHttp {
    const val USER_AGENT = "BingDaily-Android/1.0 (personal wallpaper client)"

    fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun get(client: OkHttpClient, url: String): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code} for $url")
            }
            val body = resp.body ?: throw IOException("Empty response body")
            return body.bytes()
        }
    }

    /** 依次尝试候选 URL，首个非空响应即返回；usedFallback 标明是否用到备用地址 */
    fun downloadFirstAvailable(
        client: OkHttpClient,
        urls: List<String>,
    ): DownloadedBytes {
        var lastError: Exception? = null
        urls.forEachIndexed { index, url ->
            try {
                val bytes = get(client, url)
                if (bytes.isNotEmpty()) {
                    return DownloadedBytes(bytes = bytes, url = url, usedFallback = index > 0)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw IOException("All image candidates failed", lastError)
    }

    /**
     * 通过 Range 请求只取图片头部（最多 256KB）并解析像素尺寸，用于在不下载整图的前提下
     * 过滤低分辨率条目；服务器不支持 Range 或解析失败时返回 null。
     */
    fun probeDimensions(client: OkHttpClient, url: String): ImageSizeProbe.Dimensions? = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Range", "bytes=0-262143")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body ?: return null
            ImageSizeProbe.parse(body.bytes())
        }
    } catch (_: Exception) {
        null
    }
}
