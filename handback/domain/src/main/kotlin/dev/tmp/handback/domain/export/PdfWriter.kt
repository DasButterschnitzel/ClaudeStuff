package dev.tmp.handback.domain.export

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.Deflater

/**
 * Minimal deterministic PDF 1.4 writer. Each page is exactly one opaque RGB image covering the page:
 * text was already shaped and drawn into the pixels by the platform renderer. The file therefore contains
 * no fonts, no vector annotations, no hidden layers and no metadata beyond title, language and producer.
 */
object PdfWriter {

    data class Page(val raster: Raster, val widthPt: Double = 595.28, val heightPt: Double = 841.89)

    fun write(out: OutputStream, pages: List<Page>, title: String, lang: String) =
        write(out, pages.size, { pages[it] }, title, lang)

    /** Streaming variant: pages are produced one at a time, so only one page of pixels is in memory. */
    fun write(out: OutputStream, pageCount: Int, page: (Int) -> Page, title: String, lang: String) {
        require(pageCount > 0) { "no pages" }
        val w = CountingOut(out)
        val offsets = ArrayList<Long>()
        fun obj(n: Int, body: () -> Unit) {
            while (offsets.size < n) offsets += 0L
            offsets[n - 1] = w.count
            w.ascii("$n 0 obj\n"); body(); w.ascii("\nendobj\n")
        }
        w.ascii("%PDF-1.4\n%âãÏÓ\n".let { s -> String(s.toByteArray(Charsets.ISO_8859_1), Charsets.ISO_8859_1) })
        val n = pageCount
        // Object numbering: 1 catalog, 2 pages, 3 info, then 3 objects per page (page, content, image).
        val kids = (0 until n).joinToString(" ") { "${4 + it * 3} 0 R" }
        obj(1) { w.ascii("<< /Type /Catalog /Pages 2 0 R /Lang ${pdfText(lang)} >>") }
        obj(2) { w.ascii("<< /Type /Pages /Kids [$kids] /Count $n >>") }
        obj(3) { w.ascii("<< /Title ${pdfText(title)} /Producer (Placeback) >>") }
        for (i in 0 until n) {
            val p = page(i)
            val pageNo = 4 + i * 3
            val wPt = fmt(p.widthPt); val hPt = fmt(p.heightPt)
            obj(pageNo) {
                w.ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $wPt $hPt] /Resources << /XObject << /Im0 ${pageNo + 2} 0 R >> >> /Contents ${pageNo + 1} 0 R >>")
            }
            val content = "q $wPt 0 0 $hPt 0 0 cm /Im0 Do Q".toByteArray(Charsets.US_ASCII)
            obj(pageNo + 1) {
                w.ascii("<< /Length ${content.size} >>\nstream\n"); w.write(content); w.ascii("\nendstream")
            }
            val data = deflate(rgb(p.raster))
            obj(pageNo + 2) {
                w.ascii("<< /Type /XObject /Subtype /Image /Width ${p.raster.width} /Height ${p.raster.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length ${data.size} >>\nstream\n")
                w.write(data); w.ascii("\nendstream")
            }
        }
        val xref = w.count
        w.ascii("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        for (o in offsets) w.ascii("%010d 00000 n \n".format(o))
        w.ascii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R /Info 3 0 R >>\nstartxref\n$xref\n%%EOF\n")
        w.flush()
    }

    fun toBytes(pages: List<Page>, title: String, lang: String): ByteArray =
        ByteArrayOutputStream().also { write(it, pages, title, lang) }.toByteArray()

    private fun fmt(d: Double) = "%.2f".format(java.util.Locale.ROOT, d)

    /** PDF text string: ASCII literal when safe, otherwise UTF-16BE hex with BOM. */
    fun pdfText(s: String): String {
        val clean = s.filter { it.code >= 0x20 && it.code != 0x7f }.take(200)
        return if (clean.all { it.code < 0x7f && it != '(' && it != ')' && it != '\\' }) "($clean)"
        else "<FEFF" + clean.toByteArray(Charsets.UTF_16BE).joinToString("") { "%02X".format(it) } + ">"
    }

    private fun rgb(r: Raster): ByteArray {
        val out = ByteArray(r.width * r.height * 3)
        var j = 0
        for (p in r.pixels) { out[j++] = (p shr 16).toByte(); out[j++] = (p shr 8).toByte(); out[j++] = p.toByte() }
        return out
    }

    private fun deflate(b: ByteArray): ByteArray {
        val d = Deflater(Deflater.BEST_COMPRESSION)
        d.setInput(b); d.finish()
        val bos = ByteArrayOutputStream(b.size / 4 + 64)
        val buf = ByteArray(64 * 1024)
        while (!d.finished()) { val k = d.deflate(buf); bos.write(buf, 0, k) }
        d.end()
        return bos.toByteArray()
    }

    private class CountingOut(private val o: OutputStream) {
        var count = 0L
        fun write(b: ByteArray) { o.write(b); count += b.size }
        fun ascii(s: String) = write(s.toByteArray(Charsets.ISO_8859_1))
        fun flush() = o.flush()
    }
}
