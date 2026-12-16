package dev.tmp.handback.domain

import dev.tmp.handback.domain.export.MetadataStripper
import dev.tmp.handback.domain.export.PdfWriter
import dev.tmp.handback.domain.export.Raster
import dev.tmp.handback.domain.export.SafeCopy
import dev.tmp.handback.domain.model.NRect
import dev.tmp.handback.domain.model.PrivacyEdit
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Privacy fixture: an export containing a "face" covered by an opaque patch plus seeded location metadata.
 * The PDF is inspected with poppler (pdfimages, pdftoppm, pdfinfo), not just looked at.
 */
class PrivacyExportTest {

    private val faceRect = NRect(0.40, 0.30, 0.60, 0.62)
    private val gpsMarker = "GPSLatitude=52.520008;GPSLongitude=13.404954"

    /** Synthetic room photo: grey walls with a distinctive green "face" region and noise. */
    private fun sourcePhoto(): Raster {
        val r = Raster(1200, 900)
        for (y in 0 until 900) for (x in 0 until 1200) {
            val g = 120 + ((x * 7 + y * 3) % 40)
            r[x, y] = (g shl 16) or (g shl 8) or g
        }
        val b = r.bounds(faceRect)
        for (y in b[1] until b[3]) for (x in b[0] until b[2]) r[x, y] = (40 shl 16) or ((180 + (x + y) % 60) shl 8) or (90 + x % 20)
        return r
    }

    private fun isFaceLike(p: Int): Boolean {
        val r = (p shr 16) and 0xFF; val g = (p shr 8) and 0xFF; val b = p and 0xFF
        return g > r + 60 && g > b + 30
    }

    private fun tool(name: String): String? = listOf("/usr/bin/$name", "/usr/local/bin/$name").firstOrNull { File(it).canExecute() }

    private fun run(vararg cmd: String): String {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val out = p.inputStream.readBytes().decodeToString()
        assertTrue(p.waitFor(60, TimeUnit.SECONDS) && p.exitValue() == 0, "${cmd.joinToString(" ")} failed: $out")
        return out
    }

    @Test
    fun `opaque patch is flattened and cannot be recovered from the PDF`() {
        val src = sourcePhoto()
        val safe = SafeCopy.make(src, PrivacyEdit(masks = listOf(faceRect)), 600)
        assertTrue(safe.pixels.none(::isFaceLike), "safe copy still contains face pixels")
        assertTrue(src.pixels.any(::isFaceLike), "source must be untouched")

        val page = Raster(1240, 1754)
        page.blit(safe, 100, 200)
        val out = File(fixtureOut(), "privacy").apply { deleteRecursively(); mkdirs() }
        val pdf = File(out, "checklist.pdf")
        pdf.writeBytes(PdfWriter.toBytes(listOf(PdfWriter.Page(page)), "Hall handback", "en-US"))

        val bytes = pdf.readBytes().decodeToString(throwOnInvalidSequence = false)
        assertFalse(bytes.contains("GPS")); assertFalse(bytes.contains("52.52")); assertFalse(bytes.contains("Exif"))
        assertFalse(bytes.contains("/Annots")); assertFalse(bytes.contains("/OCProperties")); assertFalse(bytes.contains("/Font"))

        val pdfimages = tool("pdfimages"); val pdftoppm = tool("pdftoppm"); val pdfinfo = tool("pdfinfo")
        if (pdfimages == null || pdftoppm == null) { println("SKIP external validation: poppler missing"); return }
        val list = run(pdfimages, "-list", pdf.path)
        val imageRows = list.lines().drop(2).filter { it.isNotBlank() }
        assertEquals(1, imageRows.size, "exactly one image object per page:\n$list")
        run(pdfimages, "-png", pdf.path, File(out, "img").path)
        run(pdftoppm, "-r", "72", "-png", pdf.path, File(out, "page").path)
        val extracted = out.listFiles()!!.filter { it.name.endsWith(".png") }
        assertTrue(extracted.size >= 2)
        for (f in extracted) {
            val img: BufferedImage = ImageIO.read(f)
            var faceLike = 0
            for (y in 0 until img.height) for (x in 0 until img.width) if (isFaceLike(img.getRGB(x, y))) faceLike++
            assertEquals(0, faceLike, "face-like pixels recovered from ${f.name}")
        }
        // The patched area of the embedded page image is the solid patch colour.
        val embedded = ImageIO.read(extracted.first { it.name.startsWith("img") })
        val cx = 100 + (safe.width * 0.5).toInt(); val cy = 200 + (safe.height * 0.46).toInt()
        assertEquals(Raster.PATCH and 0xFFFFFF, embedded.getRGB(cx, cy) and 0xFFFFFF)
        if (pdfinfo != null) {
            val info = run(pdfinfo, pdf.path)
            assertTrue(info.contains("Producer:") && info.contains("Placeback"))
            assertFalse(info.contains("CreationDate") || info.contains("Author"))
        }
    }

    /** Builds a real JPEG and injects an APP1 EXIF segment with seeded GPS text, plus a COM segment. */
    private fun jpegWithGps(): ByteArray {
        val img = BufferedImage(64, 48, BufferedImage.TYPE_INT_RGB)
        for (y in 0 until 48) for (x in 0 until 64) img.setRGB(x, y, (x * 4 shl 16) or (y * 5 shl 8))
        val bos = ByteArrayOutputStream(); ImageIO.write(img, "jpg", bos)
        val plain = bos.toByteArray()
        val payload = ("Exif\u0000\u0000" + gpsMarker).toByteArray(Charsets.ISO_8859_1)
        val app1 = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), ((payload.size + 2) shr 8).toByte(), (payload.size + 2).toByte()) + payload
        val comText = "Shot at the venue by A. Person".toByteArray()
        val com = byteArrayOf(0xFF.toByte(), 0xFE.toByte(), ((comText.size + 2) shr 8).toByte(), (comText.size + 2).toByte()) + comText
        return plain.copyOfRange(0, 2) + app1 + com + plain.copyOfRange(2, plain.size)
    }

    @Test
    fun `jpeg metadata including GPS and comments is stripped and the image still decodes`() {
        val dirty = jpegWithGps()
        assertTrue(dirty.decodeToString(throwOnInvalidSequence = false).contains("GPSLatitude"))
        val clean = MetadataStripper.strip(dirty)
        val s = clean.decodeToString(throwOnInvalidSequence = false)
        assertFalse(s.contains("GPS")); assertFalse(s.contains("Exif")); assertFalse(s.contains("A. Person"))
        val decoded = ImageIO.read(clean.inputStream())
        assertEquals(64, decoded.width); assertEquals(48, decoded.height)
    }

    @Test
    fun `png text and exif chunks are stripped`() {
        val img = BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB)
        val bos = ByteArrayOutputStream(); ImageIO.write(img, "png", bos)
        val png = bos.toByteArray()
        // Insert a tEXt chunk after IHDR (8 sig + 25 IHDR chunk).
        val data = "Comment\u0000$gpsMarker".toByteArray(Charsets.ISO_8859_1)
        val type = "tEXt".toByteArray()
        val crc = java.util.zip.CRC32().apply { update(type); update(data) }.value
        val chunk = ByteArrayOutputStream().apply {
            write(java.nio.ByteBuffer.allocate(4).putInt(data.size).array()); write(type); write(data)
            write(java.nio.ByteBuffer.allocate(4).putInt(crc.toInt()).array())
        }.toByteArray()
        val dirty = png.copyOfRange(0, 33) + chunk + png.copyOfRange(33, png.size)
        val clean = MetadataStripper.strip(dirty)
        assertFalse(clean.decodeToString(throwOnInvalidSequence = false).contains("GPS"))
        assertEquals(8, ImageIO.read(clean.inputStream()).width)
    }

    @Test
    fun `mask is applied before crop so a crop cannot shift it off target`() {
        val src = sourcePhoto()
        val crop = NRect(0.3, 0.2, 0.8, 0.9)
        val safe = SafeCopy.make(src, PrivacyEdit(masks = listOf(faceRect), crop = crop), 2000)
        assertTrue(safe.pixels.none(::isFaceLike))
        assertEquals(src.bounds(crop).let { it[2] - it[0] }, safe.width)
    }
}
