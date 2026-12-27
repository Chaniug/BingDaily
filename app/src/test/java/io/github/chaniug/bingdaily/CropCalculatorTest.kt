package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.wallpaper.CropCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CropCalculatorTest {

    @Test
    fun wideOfficialPortraitIsCroppedOnLeftAndRightForTallPhoneScreen() {
        // 1080x1920 (16:9) -> 1080x2400 (20:9) 细长手机屏：应左右对称裁切、上下完整保留
        val spec = CropCalculator.compute(srcW = 1080, srcH = 1920, targetW = 1080, targetH = 2400)
        assertEquals(1920, spec.srcH)
        assertEquals(864, spec.srcW)
        assertEquals(108, spec.srcX)
        assertEquals(0, spec.srcY)
        assertEquals(1080, spec.outW)
        assertEquals(2400, spec.outH)
    }

    @Test
    fun sameRatioKeepsWholeImage() {
        val spec = CropCalculator.compute(srcW = 1080, srcH = 1920, targetW = 540, targetH = 960)
        assertEquals(0, spec.srcX)
        assertEquals(0, spec.srcY)
        assertEquals(1080, spec.srcW)
        assertEquals(1920, spec.srcH)
    }

    @Test
    fun verticalBiasControlsTopBottomCropForSquareScreen() {
        val top = CropCalculator.compute(srcW = 1080, srcH = 1920, targetW = 1000, targetH = 1000, verticalBias = 0f)
        val center = CropCalculator.compute(srcW = 1080, srcH = 1920, targetW = 1000, targetH = 1000, verticalBias = 0.5f)
        val bottom = CropCalculator.compute(srcW = 1080, srcH = 1920, targetW = 1000, targetH = 1000, verticalBias = 1f)

        assertEquals(0, top.srcY)
        assertEquals(420, center.srcY)
        assertEquals(840, bottom.srcY)
        assertEquals(1920, bottom.srcY + bottom.srcH)
    }

    @Test
    fun uhdLandscapeFallbackCropsCenterToPortraitWithoutStretching() {
        val spec = CropCalculator.compute(srcW = 3840, srcH = 2160, targetW = 1080, targetH = 2400)
        assertEquals(2160, spec.srcH)
        assertTrue(abs(spec.srcW / spec.srcH.toDouble() - 1080.0 / 2400.0) < 0.01)
        assertTrue(spec.srcX >= 0)
        assertTrue(spec.srcX + spec.srcW <= 3840)
        assertEquals(1080, spec.outW)
        assertEquals(2400, spec.outH)
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroTargetSizeRejected() {
        CropCalculator.compute(srcW = 100, srcH = 100, targetW = 0, targetH = 100)
    }
}
