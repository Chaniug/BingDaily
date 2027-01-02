package io.github.chaniug.bingdaily.ui

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import kotlin.math.roundToInt

/**
 * 从当前展示的壁纸图片提取的原始取色结果（不含深浅色模式），
 * 深浅色映射在 Compose 层按需即时完成（[toColorScheme]）。
 */
data class WallpaperColors(
    val accent: Color,   // 主强调色（Vibrant 优先）
    val muted: Color,    // 次强调色（Muted）
    val dominant: Color, // 主导色（用于背景/卡片轻染氛围）
)

/** 内存缓存：同一张图只取一次色（key 为 WallpaperItem.key） */
object WallpaperPaletteCache {
    private val cache = LinkedHashMap<String, WallpaperColors>()

    fun get(key: String): WallpaperColors? = cache[key]

    fun put(key: String, colors: WallpaperColors) {
        cache[key] = colors
        while (cache.size > 24) {
            cache.remove(cache.keys.first())
        }
    }
}

/** 用 Coil 加载小尺寸位图（硬件位图关闭才能读像素）并经 Palette 提取色板 */
suspend fun extractWallpaperColors(
    imageLoader: ImageLoader,
    requestFactory: (ImageRequest.Builder.() -> Unit) -> ImageRequest,
    url: String,
): WallpaperColors? = runCatching {
    val request = requestFactory {
        data(url)
        size(256)
        allowHardware(false)
    }
    val result = imageLoader.execute(request)
    val bitmap = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        ?: return@runCatching null
    extractFromBitmap(bitmap)
}.getOrNull()

fun extractFromBitmap(bitmap: Bitmap): WallpaperColors? {
    val palette = Palette.from(bitmap).maximumColorCount(24).generate()
    val dominant = palette.dominantSwatch
    if (dominant == null && palette.vibrantSwatch == null && palette.mutedSwatch == null) return null
    val accentSwatch = palette.vibrantSwatch
        ?: palette.lightVibrantSwatch
        ?: palette.darkVibrantSwatch
        ?: palette.mutedSwatch
        ?: dominant
        ?: return null
    val mutedSwatch = palette.mutedSwatch
        ?: palette.darkMutedSwatch
        ?: palette.lightMutedSwatch
        ?: dominant
        ?: accentSwatch
    val domSwatch = dominant ?: accentSwatch
    return WallpaperColors(
        accent = Color(accentSwatch.rgb),
        muted = Color(mutedSwatch.rgb),
        dominant = Color(domSwatch.rgb),
    )
}

// ---------- 颜色工具 ----------

private fun Color.darkened(f: Float): Color = Color(
    red = (red * f).coerceIn(0f, 1f),
    green = (green * f).coerceIn(0f, 1f),
    blue = (blue * f).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.lightened(f: Float): Color = Color(
    red = red + (1f - red) * f,
    green = green + (1f - green) * f,
    blue = blue + (1f - blue) * f,
    alpha = alpha,
)

private fun Color.mixedWith(other: Color, ratio: Float): Color = Color(
    red = red + (other.red - red) * ratio,
    green = green + (other.green - green) * ratio,
    blue = blue + (other.blue - blue) * ratio,
    alpha = alpha,
)

private fun Color.textOn(): Color = if (luminance() > 0.5f) Color(0xFF101418) else Color(0xFFFAFBFD)

/**
 * 把取色结果应用到 Material 3 配色上：
 * - 强调色系（primary/secondaryContainer）明显跟随壁纸；
 * - 背景与卡片由强调色直接生成（浅色 = 主色混白 87%，深色 = 主色混深黑 90%），色相即壁纸色相；
 * - 文字色按对比度自动取黑/白。
 */
fun WallpaperColors.applyTo(base: ColorScheme, darkTheme: Boolean): ColorScheme {
    val lum = accent.luminance()
    val primary = if (darkTheme) {
        if (lum < 0.32f) accent.lightened(0.38f) else accent
    } else {
        if (lum > 0.55f) accent.darkened(0.72f) else accent
    }
    val onPrimary = primary.textOn()

    val containerBase = muted
    val primaryContainer = if (darkTheme) containerBase.darkened(0.52f) else containerBase.lightened(0.74f)
    val onPrimaryContainer = if (darkTheme) containerBase.lightened(0.72f).textOn() else containerBase.darkened(0.52f).textOn()

    val secondaryContainer = if (darkTheme) containerBase.darkened(0.62f) else containerBase.lightened(0.80f)
    val onSecondaryContainer = if (darkTheme) containerBase.lightened(0.66f).textOn() else containerBase.darkened(0.45f).textOn()

    val surfaceTint = primary
    // 背景由壁纸主色直接生成：浅色 = 主色混 87% 白，深色 = 主色混 90% 深蓝黑
    val deepDark = Color(0xFF0A0D14)
    val surface = if (darkTheme) accent.mixedWith(deepDark, 0.90f) else accent.mixedWith(Color.White, 0.87f)
    val surfaceLow = if (darkTheme) accent.mixedWith(deepDark, 0.86f) else accent.mixedWith(Color.White, 0.82f)
    val surfaceContainer = if (darkTheme) accent.mixedWith(deepDark, 0.84f) else accent.mixedWith(Color.White, 0.79f)
    val surfaceHigh = if (darkTheme) accent.mixedWith(deepDark, 0.80f) else accent.mixedWith(Color.White, 0.74f)
    val onSurface = if (darkTheme) Color(0xFFE3E7EF) else Color(0xFF161A22)

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        surfaceTint = surfaceTint,
        surface = surface,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceHigh,
        background = surface,
        onBackground = onSurface,
        onSurface = onSurface,
    )
}

/** Compose 便捷入口：按当前深浅色应用取色 */
@Composable
fun WallpaperColors?.applyToCurrentTheme(base: ColorScheme): ColorScheme =
    this?.applyTo(base, isSystemInDarkTheme()) ?: base
