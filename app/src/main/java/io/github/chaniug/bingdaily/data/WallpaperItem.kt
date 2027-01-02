package io.github.chaniug.bingdaily.data

/**
 * 一级图源。设计约束：
 * - BING（每日必应壁纸）始终保持一个完整分类，不做任何细分；
 * - 细节分类只用于 NASA / UNSPLASH 等其他图源。
 */
enum class SourceId(val prefValue: String) {
    BING("bing"),
    NASA("nasa"),
    UNSPLASH("unsplash");

    companion object {
        fun fromPref(value: String?): SourceId =
            entries.firstOrNull { it.prefValue == value } ?: BING
    }
}

/** 统一壁纸条目：所有图源共用同一套预览、下载、缓存与署名模型 */
data class WallpaperItem(
    val source: SourceId,
    val key: String,
    val date: String,
    val title: String,
    val copyright: String = "",
    val copyrightLink: String = "",
    val category: String = WallpaperCategories.ALL,
    val previewUrl: String,
    val downloadUrls: List<String>,
    /** 取色专用小图（~20KB，让主题取色在首帧后几百毫秒内完成）；null 时用 previewUrl */
    val tintUrl: String? = null,
) {
    companion object {
        fun fromBing(image: BingImage): WallpaperItem = WallpaperItem(
            source = SourceId.BING,
            key = "${SourceId.BING.prefValue}:${image.key}",
            date = image.startDate,
            title = image.title,
            copyright = image.copyright,
            copyrightLink = image.copyrightLink,
            category = WallpaperCategories.ALL,
            previewUrl = image.portraitUrl,
            downloadUrls = BingUrls.candidates(image.urlbase),
            // Bing 官方 1080x1920 竖版仅 ~330KB 且与展示图完全一致，直接用它取色；
            // 小尺寸缩略图（_480x800）为横版裁切，色板会偏移到暖色岩壁，反而失真
            tintUrl = null,
        )
    }
}

/**
 * 细节分类。
 * - 必应返回空列表，表示「完整分类、不细分」；
 * - NASA / Unsplash 返回各自的分类选项，第一项恒为 ALL（全部）。
 */
object WallpaperCategories {
    const val ALL = "all"

    const val NASA_NEBULA = "nebula"
    const val NASA_PLANET = "planet"
    const val NASA_METEOR = "meteor"
    const val NASA_LAUNCH = "launch"
    const val NASA_EARTH = "earth"
    const val NASA_OTHER = "other"

    const val UNSPLASH_LANDSCAPE = "landscape"
    const val UNSPLASH_FOREST = "forest"
    const val UNSPLASH_COSMOS = "cosmos"
    const val UNSPLASH_CITY = "city"
    const val UNSPLASH_WILDLIFE = "wildlife"
    const val UNSPLASH_OCEAN = "ocean"

    fun categoriesFor(source: SourceId): List<String> = when (source) {
        SourceId.BING -> emptyList()
        SourceId.NASA -> listOf(
            ALL, NASA_NEBULA, NASA_PLANET, NASA_METEOR, NASA_LAUNCH, NASA_EARTH, NASA_OTHER,
        )
        SourceId.UNSPLASH -> listOf(
            ALL, UNSPLASH_LANDSCAPE, UNSPLASH_FOREST, UNSPLASH_COSMOS,
            UNSPLASH_CITY, UNSPLASH_WILDLIFE, UNSPLASH_OCEAN,
        )
    }

    /** 从 NASA APOD 标题与简介纯本地推断细节分类，零网络、零 Key、可单元测试 */
    fun classifyNasa(title: String, explanation: String = ""): String {
        val text = "$title $explanation".lowercase()
        val zh = "$title $explanation"
        return when {
            containsAny(text, "meteor", "comet", "geminid", "perseid", "fireball", "shower") ||
                containsAny(zh, "流星", "彗星", "双子座", "英仙座") -> NASA_METEOR

            containsAny(text, "launch", "rocket", "astronaut", "spacecraft", "space station",
                "falcon", "shuttle", "capsule", "starship", "crew") ||
                containsAny(zh, "火箭", "发射", "空间站", "宇航员", "飞船") -> NASA_LAUNCH

            containsAny(text, "nebula", "galaxy", "star cluster", "supernova", "deep field",
                "cosmic", "milky way", "black hole") ||
                containsAny(zh, "星云", "星系", "星团", "银河", "黑洞") -> NASA_NEBULA

            containsAny(text, "mars", "moon", "lunar", "jupiter", "saturn", "venus", "uranus",
                "neptune", "planet", "asteroid", "europa", "titan", "pluto") ||
                containsAny(zh, "火星", "月球", "木星", "土星", "金星", "天王星", "海王星", "行星", "小行星") -> NASA_PLANET

            containsAny(text, "aurora", "earth", "volcano", "mountain", "ocean", "storm",
                "hurricane", "city lights", "cloud", "glacier", "desert") ||
                containsAny(zh, "极光", "地球", "火山", "山脉", "海洋", "风暴", "飓风", "冰川") -> NASA_EARTH

            else -> NASA_OTHER
        }
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
