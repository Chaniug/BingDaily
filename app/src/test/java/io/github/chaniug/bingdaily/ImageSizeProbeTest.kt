package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.data.ImageSizeProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageSizeProbeTest {

    private fun jpegSof(marker: Int, width: Int, height: Int): ByteArray {
        // SOI + SOFn 段：FFD8 | FFCx len(=17) 精度 高(2) 宽(2) 分量数(1) | EOI
        // 注意段标记是两字节 0xFF + marker，之前漏写 0xFF 前缀导致解析器读出 C000
        val seg = byteArrayOf(
            0xFF.toByte(), marker.toByte(), 0x00, 17,
            8, // 精度
            (height shr 8).toByte(), (height and 0xFF).toByte(),
            (width shr 8).toByte(), (width and 0xFF).toByte(),
            3, // 分量数
            0, 0x22, 0, 0, 0x22, 0, 0, 0x22, 0,
        )
        return byteArrayOf(0xFF.toByte(), 0xD8.toByte()) + seg + byteArrayOf(0xFF.toByte(), 0xD9.toByte())
    }

    @Test
    fun parsesBaselineJpeg() {
        val dims = ImageSizeProbe.parse(jpegSof(0xFFC0, 3000, 2058))
        assertEquals(3000, dims!!.width)
        assertEquals(2058, dims.height)
        assertEquals(2058, dims.minEdge)
    }

    @Test
    fun parsesProgressiveJpeg() {
        val dims = ImageSizeProbe.parse(jpegSof(0xFFC2, 864, 1282))
        assertEquals(864, dims!!.width)
        assertEquals(1282, dims.height)
    }

    @Test
    fun parsesJpegWithLeadingAppSegments() {
        // 真实 JPEG 布局：SOI + APP1(EXIF，长度 16 = 2 自身 + 14 内容) + SOF2 + ...
        val app1 = byteArrayOf(
            0xFF.toByte(), 0xE1.toByte(), 0x00, 16,
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14,
        )
        val sof = jpegSof(0xFFC2, 1440, 3168)
        val stream = byteArrayOf(0xFF.toByte(), 0xD8.toByte()) + app1 + sof.copyOfRange(2, sof.size)
        val dims = ImageSizeProbe.parse(stream)
        assertEquals(1440, dims!!.width)
        assertEquals(3168, dims.height)
    }

    @Test
    fun parsesPngIhdr() {
        val b = ByteArray(29)
        b[0] = 0x89.toByte(); b[1] = 'P'.code.toByte(); b[2] = 'N'.code.toByte(); b[3] = 'G'.code.toByte()
        fun put32(off: Int, v: Int) {
            b[off] = (v shr 24).toByte(); b[off + 1] = (v shr 16).toByte(); b[off + 2] = (v shr 8).toByte(); b[off + 3] = v.toByte()
        }
        put32(8, 13) // IHDR 数据长度
        b[12] = 'I'.code.toByte(); b[13] = 'H'.code.toByte(); b[14] = 'D'.code.toByte(); b[15] = 'R'.code.toByte()
        put32(16, 1920)
        put32(20, 1543)
        val dims = ImageSizeProbe.parse(b)
        assertEquals(1920, dims!!.width)
        assertEquals(1543, dims.height)
    }

    @Test
    fun rejectsTruncatedOrUnknownBytes() {
        assertNull(ImageSizeProbe.parse(byteArrayOf(0x00, 0x01, 0x02)))
        assertNull(ImageSizeProbe.parse(ByteArray(64))) // 全零：非任何已知签名
        assertNull(ImageSizeProbe.parse(jpegSof(0xFFC0, 0, 0))) // 非法尺寸
    }
}
