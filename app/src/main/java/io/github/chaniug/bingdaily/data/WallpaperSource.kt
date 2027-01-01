package io.github.chaniug.bingdaily.data

/** 统一图源接口：必应作为完整分类，NASA / Unsplash 支持细节分类筛选 */
interface WallpaperSource {
    suspend fun fetchPool(settings: AppSettings, limit: Int): List<WallpaperItem>
    suspend fun download(item: WallpaperItem): DownloadedBytes
}

class SourceRouter(
    private val bingRepo: BingRepository = BingRepository(),
    private val nasaRepo: NasaApodRepository = NasaApodRepository(),
    private val unsplashRepo: UnsplashCatalogRepository = UnsplashCatalogRepository(),
) : WallpaperSource {

    override suspend fun fetchPool(settings: AppSettings, limit: Int): List<WallpaperItem> =
        when (settings.selectedSource) {
            // 每日必应壁纸保持完整分类：沿用近 16 天图库，不参与任何细节分类拆分
            SourceId.BING -> bingRepo.fetchRecent(16).map { WallpaperItem.fromBing(it) }

            SourceId.NASA -> {
                val all = nasaRepo.fetchRecent(20)
                val category = settings.categoryFor(SourceId.NASA)
                val filtered = if (category == WallpaperCategories.ALL) {
                    all
                } else {
                    all.filter { it.category == category }.ifEmpty { all }
                }
                filtered.take(limit)
            }

            SourceId.UNSPLASH -> unsplashRepo.fetch(
                category = settings.categoryFor(SourceId.UNSPLASH),
                limit = limit,
            )
        }

    override suspend fun download(item: WallpaperItem): DownloadedBytes =
        when (item.source) {
            SourceId.BING -> bingRepo.download(item.key.removePrefix("${SourceId.BING.prefValue}:"))
            SourceId.NASA -> nasaRepo.download(item)
            SourceId.UNSPLASH -> unsplashRepo.download(item)
        }
}
