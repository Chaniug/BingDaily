package io.github.chaniug.bingdaily.data

import java.io.ByteArrayInputStream
import java.io.DataInputStream

/**
 * 纯函数图片尺寸探测器：仅凭文件头部字节解析 JPEG / PNG / WebP 的像素宽高，
 * 配合 HTTP Range 请求可在不下载整图的情况下过滤低清图源。
 */
object ImageSizeProbe {

    data class Dimensions(val width: Int, val height: Int) {
        val minEdge: Int get() = minOf(width, height)
    }

    /** 从图片文件头部字节解析尺寸；格式不支持或数据不足时返回 null（JPEG 头最小仅需 12 字节） */
    fun parse(head: ByteArray): Dimensions? {
        if (head.size < 12) return null
        return when {
            isPng(head) -> if (head.size >= 24) parsePng(head) else null
            isJpeg(head) -> parseJpeg(head)
            isWebp(head) -> if (head.size >= 30) parseWebp(head) else null
            else -> null
        }
    }

    private fun isPng(b: ByteArray): Boolean =
        b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte()

    private fun isJpeg(b: ByteArray): Boolean = b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte()

    private fun isWebp(b: ByteArray): Boolean =
        b[0] == 'R'.code.toByte() && b[1] == 'I'.code.toByte() && b[2] == 'F'.code.toByte() && b[3] == 'F'.code.toByte() &&
            b[8] == 'W'.code.toByte() && b[9] == 'E'.code.toByte() && b[10] == 'B'.code.toByte() && b[11] == 'P'.code.toByte()

    private fun parsePng(b: ByteArray): Dimensions? {
        // 固定布局：8 字节签名 + 4 字节长度 + "IHDR" + 4 宽 + 4 高
        if (b.size < 24) return null
        val w = readInt32BE(b, 16)
        val h = readInt32BE(b, 20)
        return validOrNull(w, h)
    }

    /** SOF0/1/2/3/5/6/7/9/10/11/14 帧头都携带像素尺寸（渐进式 JPEG 为 SOF2） */
    private fun parseJpeg(b: ByteArray): Dimensions? {
        val input = DataInputStream(ByteArrayInputStream(b))
        if (input.readUnsignedShort() != 0xFFD8) return null
        while (true) {
            val marker = input.readUnsignedShort()
            if (marker == 0xFFFF) continue // 填充字节
            if (marker == 0xFFD8 || (marker in 0xFFD0..0xFFD7) || (marker in 0xFF01..0xFFBF)) continue // 无长度段
            val segLen = input.readUnsignedShort()
            if (segLen < 2) return null
            when (marker) {
                0xFFC0, 0xFFC1, 0xFFC2, 0xFFC3,
                0xFFC5, 0xFFC6, 0xFFC7,
                0xFFC9, 0xFFCA, 0xFFCB,
                0xFFCD, 0xFFCE, 0xFFCF,
                -> {
                    if (segLen < 7) return null
                    input.skipBytes(1) // 精度
                    val h = input.readUnsignedShort()
                    val w = input.readUnsignedShort()
                    return validOrNull(w, h)
                }
                0xFFDA -> return null // 扫描数据开始，头部已结束仍未找到 SOF
                else -> input.skipBytes(segLen - 2)
            }
        }
    }

    private fun parseWebp(b: ByteArray): Dimensions? {
        if (b.size < 30) return null
        val fourcc = String(b, 12, 4, Charsets.US_ASCII)
        return when (fourcc) {
            "VP8X" -> {
                val w = 1 + readInt24LE(b, 24)
                val h = 1 + readInt24LE(b, 27)
                validOrNull(w, h)
            }
            "VP8 " -> {
                // 简化版：仅处理无特殊性三位起始 0x9D 0x01 0x2A 的关键帧
                if (b[23] == 0x9D.toByte() && b[24] == 0x01.toByte() && b[25] == 0x2A.toByte()) {
                    val w = readInt16LE(b, 26) and 0x3FFF
                    val h = readInt16LE(b, 28) and 0x3FFF
                    validOrNull(w, h)
                } else null
            }
            else -> null
        }
    }

    private fun readInt32BE(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 24) or ((b[off + 1].toInt() and 0xFF) shl 16) or
            ((b[off + 2].toInt() and 0xFF) shl 8) or (b[off + 3].toInt() and 0xFF)

    private fun readInt24LE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8) or ((b[off + 2].toInt() and 0xFF) shl 16)

    private fun readInt16LE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)

    private fun validOrNull(w: Int, h: Int): Dimensions? =
        if (w in 1..60000 && h in 1..60000) Dimensions(w, h) else null
}
