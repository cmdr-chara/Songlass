package dev.cmdrchara.songlass.core.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImageBoundsTest {
    @Test fun pngDimensionsAreReadFromTheHeaderOnly() {
        val image = png(width = 1200, height = 800)
        assertEquals(ImageDimensions(1200, 800), ImageBounds.dimensions(image))
        assertTrue(ImageBounds.isWithinDecodeLimits(image))
    }

    @Test fun jpegDimensionsAreReadFromTheFrameHeader() {
        val image = jpeg(width = 600, height = 600)
        assertEquals(ImageDimensions(600, 600), ImageBounds.dimensions(image))
        assertTrue(ImageBounds.isWithinDecodeLimits(image))
    }

    @Test fun gifDimensionsAreReadFromTheHeader() {
        val image = gif(width = 300, height = 200)
        assertEquals(ImageDimensions(300, 200), ImageBounds.dimensions(image))
        assertTrue(ImageBounds.isWithinDecodeLimits(image))
    }

    @Test fun webpDimensionsAreReadForAllThreeLayouts() {
        assertEquals(ImageDimensions(1024, 768), ImageBounds.dimensions(webpVp8x(1024, 768)))
        assertEquals(ImageDimensions(600, 400), ImageBounds.dimensions(webpVp8l(600, 400)))
        assertEquals(ImageDimensions(640, 480), ImageBounds.dimensions(webpVp8(640, 480)))
    }

    @Test fun oversizedImagesAreRejectedBeforeDecoding() {
        val tooWide = png(width = 20_000, height = 100)
        assertFalse(ImageBounds.isWithinDecodeLimits(tooWide))
        val tooManyPixels = png(width = 8192, height = 8192)
        assertFalse(ImageBounds.isWithinDecodeLimits(tooManyPixels))
        assertTrue(ImageBounds.isWithinDecodeLimits(png(width = 4000, height = 3000)))
    }

    @Test fun unknownOrTruncatedImagesAreRejected() {
        assertNull(ImageBounds.dimensions(byteArrayOf(1, 2, 3)))
        assertNull(ImageBounds.dimensions(ByteArray(0)))
        assertNull(ImageBounds.dimensions(png(width = 10, height = 10).copyOf(20)))
        assertFalse(ImageBounds.isWithinDecodeLimits("GIF89a".toByteArray()))
        assertFalse(ImageBounds.isWithinDecodeLimits(ByteArray(64) { 0xFF.toByte() }))
    }

    @Test fun jpegWithoutAFrameHeaderIsRejected() {
        val withoutFrame = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x02)
        assertNull(ImageBounds.dimensions(withoutFrame))
    }

    private fun png(width: Int, height: Int): ByteArray {
        val header = ByteArray(33)
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        signature.copyInto(header, 0)
        writeIntBigEndian(header, 8, 13)
        "IHDR".toByteArray(Charsets.US_ASCII).copyInto(header, 12)
        writeIntBigEndian(header, 16, width)
        writeIntBigEndian(header, 20, height)
        header[24] = 8 // bit depth
        header[25] = 6 // colour type
        writeIntBigEndian(header, 29, 0) // CRC placeholder
        return header
    }

    private fun jpeg(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(2 + 4 + 4 + 15 + 2)
        var index = 0
        bytes[index++] = 0xFF.toByte()
        bytes[index++] = 0xD8.toByte()
        // APP0 segment with a payload that must be skipped.
        bytes[index++] = 0xFF.toByte()
        bytes[index++] = 0xE0.toByte()
        bytes[index++] = 0x00
        bytes[index++] = 0x04
        bytes[index++] = 0x00
        bytes[index++] = 0x00
        // SOF0 frame header.
        bytes[index++] = 0xFF.toByte()
        bytes[index++] = 0xC0.toByte()
        bytes[index++] = 0x00
        bytes[index++] = 0x0B
        bytes[index++] = 0x08
        bytes[index++] = (height shr 8).toByte()
        bytes[index++] = height.toByte()
        bytes[index++] = (width shr 8).toByte()
        bytes[index++] = width.toByte()
        bytes[index++] = 0x03
        bytes[index++] = 0x01
        bytes[index++] = 0x11
        bytes[index++] = 0x00
        return bytes
    }

    private fun gif(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(16)
        "GIF89a".toByteArray(Charsets.US_ASCII).copyInto(bytes, 0)
        bytes[6] = width.toByte()
        bytes[7] = (width shr 8).toByte()
        bytes[8] = height.toByte()
        bytes[9] = (height shr 8).toByte()
        return bytes
    }

    private fun webpVp8x(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(33)
        webpHeader(bytes, "VP8X", 10)
        bytes[20] = 0
        writeIntLittleEndian24(bytes, 24, width - 1)
        writeIntLittleEndian24(bytes, 27, height - 1)
        return bytes
    }

    private fun webpVp8l(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(29)
        webpHeader(bytes, "VP8L", 6)
        bytes[20] = 0x2F.toByte()
        val w = width - 1
        val h = height - 1
        bytes[21] = (w and 0xFF).toByte()
        bytes[22] = (((w shr 8) and 0x3F) or ((h and 0x03) shl 6)).toByte()
        bytes[23] = ((h shr 2) and 0xFF).toByte()
        bytes[24] = ((h shr 10) and 0x0F).toByte()
        return bytes
    }

    private fun webpVp8(width: Int, height: Int): ByteArray {
        val bytes = ByteArray(33)
        webpHeader(bytes, "VP8 ", 14)
        bytes[23] = 0x9D.toByte()
        bytes[24] = 0x01
        bytes[25] = 0x2A
        bytes[26] = (width and 0xFF).toByte()
        bytes[27] = ((width shr 8) and 0x3F).toByte()
        bytes[28] = (height and 0xFF).toByte()
        bytes[29] = ((height shr 8) and 0x3F).toByte()
        return bytes
    }

    private fun webpHeader(bytes: ByteArray, fourCc: String, chunkSize: Int) {
        "RIFF".toByteArray(Charsets.US_ASCII).copyInto(bytes, 0)
        writeIntLittleEndian(bytes, 4, bytes.size - 8)
        "WEBP".toByteArray(Charsets.US_ASCII).copyInto(bytes, 8)
        fourCc.toByteArray(Charsets.US_ASCII).copyInto(bytes, 12)
        writeIntLittleEndian(bytes, 16, chunkSize)
    }

    private fun writeIntBigEndian(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value ushr 24).toByte()
        bytes[offset + 1] = (value ushr 16).toByte()
        bytes[offset + 2] = (value ushr 8).toByte()
        bytes[offset + 3] = value.toByte()
    }

    private fun writeIntLittleEndian(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = value.toByte()
        bytes[offset + 1] = (value ushr 8).toByte()
        bytes[offset + 2] = (value ushr 16).toByte()
        bytes[offset + 3] = (value ushr 24).toByte()
    }

    private fun writeIntLittleEndian24(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = value.toByte()
        bytes[offset + 1] = (value ushr 8).toByte()
        bytes[offset + 2] = (value ushr 16).toByte()
    }
}
