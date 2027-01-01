package io.github.chaniug.bingdaily.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

/** 缓存访问接口，便于纯 JVM 单元测试替换 */
interface CacheStore {
    fun fileForKey(key: String): File
    fun findOtherCachedFile(excludeKey: String): File?
}

class DefaultCacheStore(private val context: Context) : CacheStore {
    override fun fileForKey(key: String): File = WallpaperCache.fileForKey(context, key)
    override fun findOtherCachedFile(excludeKey: String): File? =
        WallpaperCache.findOtherCachedFile(context, excludeKey)
}

object WallpaperCache {
    private const val CACHE_DIR_NAME = "bing_cache"
    private const val MAX_CACHED_FILES = 40

    fun keyHash(key: String): String {
        val md = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }.take(20)
    }

    fun cacheDir(context: Context): File =
        File(context.filesDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

    fun fileForKey(context: Context, key: String): File =
        File(cacheDir(context), keyHash(key) + ".jpg")

    fun saveOriginal(context: Context, key: String, bytes: ByteArray): File {
        val file = fileForKey(context, key)
        if (!file.exists() || file.length() == 0L) {
            FileOutputStream(file).use { it.write(bytes) }
        }
        prune(context)
        return file
    }

    fun findOtherCachedFile(context: Context, excludeKey: String): File? {
        val excludeHash = keyHash(excludeKey)
        val files = cacheDir(context)
            .listFiles { f -> f.isFile && f.extension.equals("jpg", ignoreCase = true) && f.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        val different = files.firstOrNull { !it.name.startsWith(excludeHash) }
        return different ?: files.firstOrNull()
    }

    private fun prune(context: Context) {
        val files = cacheDir(context).listFiles()
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        files.drop(MAX_CACHED_FILES).forEach { it.delete() }
    }
}

interface WallpaperApplyEngine {
    suspend fun applyFromBytes(key: String, rawBytes: ByteArray, settings: AppSettings): File
    suspend fun applyFromFile(imageFile: File, target: WallpaperTarget, verticalBias: Float)
}

class WallpaperApplier(private val context: Context) : WallpaperApplyEngine {

    override suspend fun applyFromBytes(
        key: String,
        rawBytes: ByteArray,
        settings: AppSettings,
        saveToCache: Boolean = true,
    ): File = withContext(Dispatchers.IO) {
        val sourceFile = if (saveToCache) {
            WallpaperCache.saveOriginal(context, key, rawBytes)
        } else {
            val tmp = File(context.cacheDir, "apply_src_${System.currentTimeMillis()}.jpg")
            FileOutputStream(tmp).use { it.write(rawBytes) }
            tmp
        }
        try {
            applyFromFile(sourceFile, settings.target, settings.verticalBias)
            sourceFile
        } finally {
            if (!saveToCache) sourceFile.delete()
        }
    }

    override suspend fun applyFromFile(
        imageFile: File,
        target: WallpaperTarget,
        verticalBias: Float,
    ): Unit = withContext(Dispatchers.IO) {
        val bounds = readScreenBounds()
        val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath)
            ?: throw IllegalStateException("Cannot decode cached wallpaper image")

        val spec = CropCalculator.compute(
            srcW = bitmap.width,
            srcH = bitmap.height,
            targetW = bounds[0],
            targetH = bounds[1],
            verticalBias = verticalBias,
        )

        val cropped = Bitmap.createBitmap(
            bitmap,
            spec.srcX,
            spec.srcY,
            spec.srcW,
            spec.srcH,
        )
        val scaled = if (spec.srcW == spec.outW && spec.srcH == spec.outH) {
            cropped
        } else {
            Bitmap.createScaledBitmap(cropped, spec.outW, spec.outH, true).also {
                if (it != cropped) cropped.recycle()
            }
        }
        if (scaled != bitmap) bitmap.recycle()

        val outFile = File(context.cacheDir, "wallpaper_apply_${System.currentTimeMillis()}.jpg")
        try {
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 95, out)
                out.flush()
            }
            scaled.recycle()

            val wm = WallpaperManager.getInstance(context)
            val flags = when (target) {
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                WallpaperTarget.SYSTEM -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
            }
            FileInputStream(outFile).use { input ->
                wm.setStream(input, null, true, flags)
            }
        } finally {
            outFile.delete()
        }
    }

    private fun readScreenBounds(): IntArray {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            val wm = context.getSystemService(android.view.WindowManager::class.java)
            if (wm != null) {
                val rect = wm.maximumWindowMetrics.bounds
                if (rect.width() > 0 && rect.height() > 0) {
                    return intArrayOf(rect.width(), rect.height())
                }
            }
        }
        return readLegacyRealSize()
    }

    @Suppress("DEPRECATION")
    private fun readLegacyRealSize(): IntArray {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display: Display = dm.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        display.getRealMetrics(metrics)
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        return if (w > 0 && h > 0) {
            intArrayOf(w, h)
        } else {
            val fallback = context.resources.displayMetrics
            intArrayOf(fallback.widthPixels, fallback.heightPixels)
        }
    }
}
