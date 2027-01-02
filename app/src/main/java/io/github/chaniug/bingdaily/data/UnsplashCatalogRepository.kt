package io.github.chaniug.bingdaily.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.time.LocalDate

data class CatalogEntry(
    val id: String,
    val title: String,
    val category: String,
)

/**
 * 免 Key、国内直连高速（images.unsplash.com 解析至国内 CDN 节点）的精选摄影图集。
 * 图集经过逐张实测与人工分类，随日期确定性轮换；不依赖 Unsplash API Key。
 * 图片遵循 Unsplash License，可用于个人壁纸，署名与许可见 NOTICE。
 */
object UnsplashCatalog {
    const val PREVIEW_HOST = "https://images.unsplash.com"
    const val LICENSE_URL = "https://unsplash.com/license"

    val ENTRIES: List<CatalogEntry> = listOf(
        CatalogEntry("photo-1419242902214-272b3f66ee7a", "星河下的剪影", WallpaperCategories.UNSPLASH_COSMOS),
        CatalogEntry("photo-1426604966848-d7adac402bff", "优胜美地山谷晨光", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1441974231531-c6227db76b6e", "晨光穿透林间", WallpaperCategories.UNSPLASH_FOREST),
        CatalogEntry("photo-1444703686981-a3abbc4d4fe3", "银河与仰望者", WallpaperCategories.UNSPLASH_COSMOS),
        CatalogEntry("photo-1446776811953-b23d57bd21aa", "轨道上的地球与空间站", WallpaperCategories.UNSPLASH_COSMOS),
        CatalogEntry("photo-1447752875215-b2761acb3c5d", "林间木桥小径", WallpaperCategories.UNSPLASH_FOREST),
        CatalogEntry("photo-1451187580459-43490279c0fa", "夜色中的蓝色星球", WallpaperCategories.UNSPLASH_COSMOS),
        CatalogEntry("photo-1462331940025-496dfbfc7564", "深空星云与光晕", WallpaperCategories.UNSPLASH_COSMOS),
        CatalogEntry("photo-1464822759023-fed622ff2c3b", "雪山与高山湖泊", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1470071459604-3b5ec3a7fe05", "山地草原的日落", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1472396961693-142e6e269027", "山间鹿影", WallpaperCategories.UNSPLASH_WILDLIFE),
        CatalogEntry("photo-1474511320723-9a56873867b5", "雪地里的狐狸", WallpaperCategories.UNSPLASH_WILDLIFE),
        CatalogEntry("photo-1477959858617-67f85cf4f1df", "城市天际线俯瞰", WallpaperCategories.UNSPLASH_CITY),
        CatalogEntry("photo-1486406146926-c627a92ad1ab", "玻璃幕墙建筑几何", WallpaperCategories.UNSPLASH_CITY),
        CatalogEntry("photo-1493246507139-91e8fad9978e", "雪山与碧蓝湖水", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1500530855697-b586d89ba3ee", "通往群山的公路", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1500534314209-a25ddb2bd429", "晨雾中层叠山峦", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1506744038136-46273834b3fb", "优胜美地河谷与镜湖", WallpaperCategories.UNSPLASH_LANDSCAPE),
        CatalogEntry("photo-1507525428034-b723cf961d3e", "日落海滩与浪花", WallpaperCategories.UNSPLASH_OCEAN),
        CatalogEntry("photo-1511497584788-876760111969", "松林环抱的静湖", WallpaperCategories.UNSPLASH_FOREST),
        CatalogEntry("photo-1518837695005-2083093ee35b", "涌动的碧蓝海浪", WallpaperCategories.UNSPLASH_OCEAN),
        CatalogEntry("photo-1519501025264-65ba15a82390", "雨夜城市街景", WallpaperCategories.UNSPLASH_CITY),
        CatalogEntry("photo-1519681393784-d120267933ba", "雪山之上的银河", WallpaperCategories.UNSPLASH_COSMOS),
        CatalogEntry("photo-1534796636912-3b95b3ab5986", "满天繁星", WallpaperCategories.UNSPLASH_COSMOS),
    )

    /**
     * 预览小图：预览卡约 358×330dp，900 宽足够覆盖 2.5~3x 密度屏且加载快。
     * 下载大图：1.147 倍超采样（1440×3168 ≈ 1256×2760 × 1.147，比例与主流长屏一致），
     * CropCalculator 裁切后到目标分辨率是纯缩小，杜绝 1080 时代 16%~44% 的放大发糊。
     */
    fun previewUrl(id: String): String =
        "$PREVIEW_HOST/$id?w=900&h=980&fit=crop&q=80&fm=jpg"

    fun portraitUrl(id: String): String =
        "$PREVIEW_HOST/$id?w=1440&h=3168&fit=crop&q=88&fm=jpg"

    /** 按日期确定性轮换精选池，同一天结果稳定，跨天自然变化 */
    fun select(category: String = WallpaperCategories.ALL, limit: Int = 8, date: LocalDate = LocalDate.now()): List<WallpaperItem> {
        val pool = ENTRIES.filter { category == WallpaperCategories.ALL || it.category == category }
        if (pool.isEmpty()) return emptyList()
        val offset = Math.floorMod(date.toEpochDay().toInt(), pool.size)
        return (0 until minOf(limit, pool.size)).map { step ->
            val entry = pool[(offset + step) % pool.size]
            WallpaperItem(
                source = SourceId.UNSPLASH,
                key = "${SourceId.UNSPLASH.prefValue}:${entry.id}",
                date = date.toString(),
                title = entry.title,
                copyright = "Unsplash 精选摄影 · Unsplash License",
                copyrightLink = LICENSE_URL,
                category = entry.category,
                previewUrl = previewUrl(entry.id),
                downloadUrls = listOf(portraitUrl(entry.id), previewUrl(entry.id)),
                tintUrl = "$PREVIEW_HOST/${entry.id}?w=240&h=528&fit=crop&q=70&fm=jpg",
            )
        }
    }
}

class UnsplashCatalogRepository(
    private val client: OkHttpClient = ImageHttp.defaultClient(),
) {
    fun fetch(category: String = WallpaperCategories.ALL, limit: Int = 8): List<WallpaperItem> =
        UnsplashCatalog.select(category = category, limit = limit)

    suspend fun download(item: WallpaperItem): DownloadedBytes = withContext(Dispatchers.IO) {
        ImageHttp.downloadFirstAvailable(client, item.downloadUrls)
    }
}
