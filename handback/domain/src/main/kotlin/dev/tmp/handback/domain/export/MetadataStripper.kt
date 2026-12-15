package dev.tmp.handback.domain.export

import java.io.ByteArrayOutputStream

/**
 * Removes metadata segments from encoded images. Applied to every stored and exported photo in addition to
 * re-encoding, so EXIF (including GPS), XMP, IPTC and comments can't survive by accident.
 * JPEG: keeps APP0 (JFIF), APP2 (ICC colour profile) and APP14 (Adobe colour transform); drops APP1, APP3–APP13,
 * APP15 and COM. PNG: keeps critical chunks and colour chunks; drops eXIf, tEXt, zTXt, iTXt, tIME and others.
 */
object MetadataStripper {

    class Malformed(msg: String) : Exception(msg)

    fun strip(bytes: ByteArray): ByteArray = when {
        isJpeg(bytes) -> stripJpeg(bytes)
        isPng(bytes) -> stripPng(bytes)
        else -> throw Malformed("unknown format")
    }

    fun isJpeg(b: ByteArray) = b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()
    fun isPng(b: ByteArray) = b.size > 8 && b.copyOfRange(0, 8).contentEquals(PNG_SIG)

    private val PNG_SIG = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    private val KEEP_APP = setOf(0xE0, 0xE2, 0xEE)

    private fun stripJpeg(b: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(b.size)
        out.write(0xFF); out.write(0xD8)
        var i = 2
        while (i < b.size) {
            if (b[i] != 0xFF.toByte()) throw Malformed("expected marker at $i")
            var marker = b[i + 1].toInt() and 0xFF
            // Fill bytes.
            while (marker == 0xFF) { i++; if (i + 1 >= b.size) throw Malformed("truncated"); marker = b[i + 1].toInt() and 0xFF }
            if (marker == 0xD9) { out.write(0xFF); out.write(0xD9); return out.toByteArray() }
            if (marker in 0xD0..0xD7 || marker == 0x01) { out.write(0xFF); out.write(marker); i += 2; continue }
            if (i + 3 >= b.size) throw Malformed("truncated segment")
            val len = ((b[i + 2].toInt() and 0xFF) shl 8) or (b[i + 3].toInt() and 0xFF)
            if (len < 2 || i + 2 + len > b.size) throw Malformed("bad segment length")
            val segEnd = i + 2 + len
            if (marker == 0xDA) {
                // Start of scan: copy header and all remaining entropy-coded data (including later markers) as is.
                out.write(b, i, b.size - i)
                return out.toByteArray()
            }
            val drop = (marker in 0xE0..0xEF && marker !in KEEP_APP) || marker == 0xFE ||
                (marker == 0xE0 && !startsWith(b, i + 4, "JFIF") && !startsWith(b, i + 4, "JFXX"))
            if (!drop) out.write(b, i, segEnd - i)
            i = segEnd
        }
        throw Malformed("no scan data")
    }

    private fun startsWith(b: ByteArray, at: Int, s: String) = at + s.length <= b.size && s.indices.all { b[at + it] == s[it].code.toByte() }

    private val KEEP_PNG = setOf("IHDR", "PLTE", "IDAT", "IEND", "tRNS", "gAMA", "cHRM", "sRGB", "iCCP", "sBIT", "pHYs")

    private fun stripPng(b: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(b.size)
        out.write(PNG_SIG)
        var i = 8
        while (i + 12 <= b.size) {
            val len = ((b[i].toInt() and 0xFF) shl 24) or ((b[i + 1].toInt() and 0xFF) shl 16) or ((b[i + 2].toInt() and 0xFF) shl 8) or (b[i + 3].toInt() and 0xFF)
            if (len < 0 || i + 12 + len > b.size) throw Malformed("bad chunk")
            val type = String(b, i + 4, 4, Charsets.US_ASCII)
            if (type in KEEP_PNG) out.write(b, i, 12 + len)
            i += 12 + len
            if (type == "IEND") return out.toByteArray()
        }
        throw Malformed("no IEND")
    }
}
