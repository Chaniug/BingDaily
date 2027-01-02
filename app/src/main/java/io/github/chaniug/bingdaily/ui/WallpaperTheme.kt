package io.github.chaniug.bingdaily.ui

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
 * 把取色结果映射成【完整】的 Material 3 配色：所有字段均由壁纸色派生，
 * 不继承任何 OEM 主题残留——否则 onSurfaceVariant / outline / tertiary 等未覆盖字段
 * 会带着 OEM 粉色系混进新配色，设置页就会显得杂乱。
 * 文字色固定使用中性深/浅色保证对比度，强调色跟随壁纸主色。
 */
fun WallpaperColors.applyTo(base: ColorScheme, darkTheme: Boolean): ColorScheme {
    val lum = accent.luminance()
    val primary = if (darkTheme) {
        if (lum < 0.32f) accent.lightened(0.38f) else accent
    } else {
        if (lum > 0.55f) accent.darkened(0.72f) else accent
    }
    val onPrimary = primary.textOn()
    val primaryContainer = if (darkTheme) accent.darkened(0.52f) else accent.lightened(0.76f)
    val onPrimaryContainer = if (darkTheme) accent.lightened(0.76f).textOn() else accent.darkened(0.54f).textOn()

    val secondary = if (darkTheme) accent.lightened(0.10f) else accent.darkened(0.16f)
    val onSecondary = secondary.textOn()
    val secondaryContainer = if (darkTheme) accent.darkened(0.62f) else accent.lightened(0.80f)
    val onSecondaryContainer = if (darkTheme) accent.lightened(0.68f).textOn() else accent.darkened(0.48f).textOn()

    val tertiary = if (darkTheme) muted.lightened(0.12f) else muted.darkened(0.20f)
    val onTertiary = tertiary.textOn()
    val tertiaryContainer = if (darkTheme) muted.darkened(0.58f) else muted.lightened(0.72f)
    val onTertiaryContainer = if (darkTheme) muted.lightened(0.70f).textOn() else muted.darkened(0.50f).textOn()

    val deepDark = Color(0xFF0A0D14)
    val surface = if (darkTheme) accent.mixedWith(deepDark, 0.90f) else accent.mixedWith(Color.White, 0.90f)
    val surfaceLowest = if (darkTheme) accent.mixedWith(deepDark, 0.94f) else Color.White
    val surfaceLow = if (darkTheme) accent.mixedWith(deepDark, 0.86f) else accent.mixedWith(Color.White, 0.84f)
    val surfaceContainer = if (darkTheme) accent.mixedWith(deepDark, 0.83f) else accent.mixedWith(Color.White, 0.80f)
    val surfaceHigh = if (darkTheme) accent.mixedWith(deepDark, 0.78f) else accent.mixedWith(Color.White, 0.75f)
    val surfaceHighest = if (darkTheme) accent.mixedWith(deepDark, 0.72f) else accent.mixedWith(Color.White, 0.68f)
    val surfaceVariant = if (darkTheme) accent.mixedWith(deepDark, 0.80f) else accent.mixedWith(Color.White, 0.78f)
    val surfaceBright = if (darkTheme) accent.mixedWith(deepDark, 0.72f) else accent.mixedWith(Color.White, 0.93f)
    val surfaceDim = if (darkTheme) accent.mixedWith(deepDark, 0.94f) else accent.mixedWith(Color(0xFFD8DCE3), 0.25f)

    val onSurface = if (darkTheme) Color(0xFFE3E7EF) else Color(0xFF151A22)
    // 副标题/说明文字：壁纸色调的深/浅灰，跟随氛围且保证对比
    val onSurfaceVariant = if (darkTheme) {
        accent.lightened(0.58f).mixedWith(Color(0xFF9AA3B2), 0.35f)
    } else {
        accent.darkened(0.55f).mixedWith(Color(0xFF4A5260), 0.35f)
    }
    val outline = if (darkTheme) {
        accent.lightened(0.42f).mixedWith(Color(0xFF8A93A2), 0.4f)
    } else {
        accent.darkened(0.42f).mixedWith(Color(0xFF737D8C), 0.4f)
    }
    val outlineVariant = if (darkTheme) accent.mixedWith(deepDark, 0.76f) else accent.mixedWith(Color.White, 0.72f)

    val inverseSurface = if (darkTheme) accent.mixedWith(Color.White, 0.90f) else accent.mixedWith(deepDark, 0.92f)
    val inverseOnSurface = if (darkTheme) Color(0xFF151A22) else Color(0xFFF1F3F8)
    val inversePrimary = if (darkTheme) {
        if (lum > 0.55f) accent.darkened(0.72f) else accent
    } else {
        if (lum < 0.32f) accent.lightened(0.38f) else accent
    }

    return if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = surface,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            surfaceBright = surfaceBright,
            surfaceDim = surfaceDim,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = surface,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            inversePrimary = inversePrimary,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            surfaceBright = surfaceBright,
            surfaceDim = surfaceDim,
        )
    }
}

/** Compose 便捷入口：按当前深浅色应用取色 */
@Composable
fun WallpaperColors?.applyToCurrentTheme(base: ColorScheme): ColorScheme =
    this?.applyTo(base, isSystemInDarkTheme()) ?: base
