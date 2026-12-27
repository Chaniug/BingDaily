package io.github.chaniug.bingdaily.wallpaper

import kotlin.math.roundToInt

data class CropSpec(
    val srcX: Int,
    val srcY: Int,
    val srcW: Int,
    val srcH: Int,
    val outW: Int,
    val outH: Int,
)

object CropCalculator {
    /**
     * 计算 Center-Crop 源矩形与输出尺寸，使输出与目标屏幕像素完全一致（不拉伸、不留黑边）。
     * @param verticalBias 0f=靠上（保留上方），0.5f=居中，1f=靠下（保留下方）。仅在需要上下裁切时生效。
     */
    fun compute(
        srcW: Int,
        srcH: Int,
        targetW: Int,
        targetH: Int,
        verticalBias: Float = 0.5f,
    ): CropSpec {
        require(srcW > 0 && srcH > 0) { "Source dimensions must be positive" }
        require(targetW > 0 && targetH > 0) { "Target dimensions must be positive" }

        val srcRatio = srcW.toDouble() / srcH.toDouble()
        val targetRatio = targetW.toDouble() / targetH.toDouble()

        val cropW: Int
        val cropH: Int
        val srcX: Int
        val srcY: Int

        if (srcRatio > targetRatio + 1e-6) {
            // 源图偏宽：左右对称裁切
            cropH = srcH
            cropW = (srcH * targetRatio).roundToInt().coerceIn(1, srcW)
            srcX = (srcW - cropW) / 2
            srcY = 0
        } else if (srcRatio < targetRatio - 1e-6) {
            // 源图偏高瘦：按 verticalBias 裁切上下
            cropW = srcW
            cropH = (srcW / targetRatio).roundToInt().coerceIn(1, srcH)
            srcX = 0
            srcY = ((srcH - cropH) * verticalBias.coerceIn(0f, 1f)).roundToInt()
        } else {
            // 比例一致：不裁切
            cropW = srcW
            cropH = srcH
            srcX = 0
            srcY = 0
        }

        return CropSpec(
            srcX = srcX,
            srcY = srcY,
            srcW = cropW,
            srcH = cropH,
            outW = targetW,
            outH = targetH,
        )
    }
}
