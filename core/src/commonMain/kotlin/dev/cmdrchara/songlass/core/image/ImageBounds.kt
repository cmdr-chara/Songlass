package dev.cmdrchara.songlass.core.image

/** Pixel dimensions read from an encoded image header, without decoding any pixels. */
data class ImageDimensions(val width: Int, val height: Int)

/**
 * Reads image dimensions from PNG, JPEG, GIF and WebP headers and rejects covers whose decoded
 * bitmap would be unreasonably large.
 *
 * A byte cap alone does not bound the decoder: a small, highly compressible PNG can describe an
 * enormous canvas and make `decodeToImageBitmap`/`BitmapFactory` allocate until the process is out
 * of memory. Callers use this before decoding bytes that came from a network service or a file.
 */
object ImageBounds {
    /** Wider than any legitimate cover, low enough that one decode cannot exhaust a phone heap. */
    const val MAX_DIMENSION = 8192
    const val MAX_PIXELS = 24_000_000

    fun dimensions(bytes: ByteArray): ImageDimensions? = when {
        isPng(bytes) -> pngDimensions(bytes)
        isGif(bytes) -> gifDimensions(bytes)
        isJpeg(bytes) -> jpegDimensions(bytes)
        isWebp(bytes) -> webpDimensions(bytes)
        else -> null
    }

    /**
     * True only for a recognised image whose width, height and pixel count are all within limits.
     * Unknown or malformed headers are rejected: a cover that cannot be bounded is not decoded.
     */
    fun isWithinDecodeLimits(
        bytes: ByteArray,
        maxDimension: Int = MAX_DIMENSION,
        maxPixels: Long = MAX_PIXELS.toLong(),
    ): Boolean {
        val size = dimensions(bytes) ?: return false
        if (size.width <= 0 || size.height <= 0) return false
        if (size.width > maxDimension || size.height > maxDimension) return false
        return size.width.toLong() * size.height.toLong() <= maxPixels
    }

    private fun isPng(bytes: ByteArray): Boolean =
        bytes.size >= 24 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()

    private fun pngDimensions(bytes: ByteArray): ImageDimensions? {
        // Signature (8) + chunk length (4) + "IHDR" (4) + width (4) + height (4).
        if (bytes.size < 24) return null
        if (bytes[12] != 'I'.code.toByte() || bytes[13] != 'H'.code.toByte() ||
            bytes[14] != 'D'.code.toByte() || bytes[15] != 'R'.code.toByte()
        ) return null
        return ImageDimensions(readIntBigEndian(bytes, 16), readIntBigEndian(bytes, 20))
    }

    private fun isGif(bytes: ByteArray): Boolean =
        bytes.size >= 10 &&
            bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() &&
            bytes[3] == '8'.code.toByte() && (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
            bytes[5] == 'a'.code.toByte()

    private fun gifDimensions(bytes: ByteArray): ImageDimensions? {
        val width = (bytes[6].toInt() and 0xFF) or ((bytes[7].toInt() and 0xFF) shl 8)
        val height = (bytes[8].toInt() and 0xFF) or ((bytes[9].toInt() and 0xFF) shl 8)
        return ImageDimensions(width, height)
    }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()

    private fun jpegDimensions(bytes: ByteArray): ImageDimensions? {
        var index = 2
        while (index + 3 < bytes.size) {
            if (bytes[index] != 0xFF.toByte()) {
                index++
                continue
            }
            var marker = bytes[index + 1].toInt() and 0xFF
            while (marker == 0xFF && index + 2 < bytes.size) {
                index++
                marker = bytes[index + 1].toInt() and 0xFF
            }
            index += 2
            when {
                marker == 0x01 || marker in 0xD0..0xD7 -> Unit // no payload
                marker == 0xD9 || marker == 0xDA -> return null // end of image / start of scan
                else -> {
                    if (index + 1 >= bytes.size) return null
                    val length = ((bytes[index].toInt() and 0xFF) shl 8) or (bytes[index + 1].toInt() and 0xFF)
                    if (length < 2) return null
                    // SOF0..SOF15 except DHT (C4), JPG (C8) and DAC (CC) carry frame dimensions.
                    if (marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC) {
                        if (index + 6 >= bytes.size) return null
                        val height = ((bytes[index + 3].toInt() and 0xFF) shl 8) or (bytes[index + 4].toInt() and 0xFF)
                        val width = ((bytes[index + 5].toInt() and 0xFF) shl 8) or (bytes[index + 6].toInt() and 0xFF)
                        return ImageDimensions(width, height)
                    }
                    index += length
                }
            }
        }
        return null
    }

    private fun isWebp(bytes: ByteArray): Boolean =
        bytes.size >= 16 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()

    private fun webpDimensions(bytes: ByteArray): ImageDimensions? {
        // FourCC tags are ASCII by definition; decode without the JVM-only US_ASCII charset.
        fun fourCc(offset: Int) = bytes.decodeToString(offset, offset + 4)
        return when (fourCc(12)) {
            "VP8X" -> {
                // VP8X: 4 flags/reserved bytes, then 24-bit little-endian (canvas - 1) each.
                if (bytes.size < 30) return null
                val width = readIntLittleEndian24(bytes, 24) + 1L
                val height = readIntLittleEndian24(bytes, 27) + 1L
                if (width > Int.MAX_VALUE || height > Int.MAX_VALUE) null
                else ImageDimensions(width.toInt(), height.toInt())
            }
            "VP8L" -> {
                // VP8L: signature byte 0x2F, then 14-bit width-1 and 14-bit height-1.
                if (bytes.size < 25) return null
                if (bytes[20] != 0x2F.toByte()) return null
                val b0 = bytes[21].toInt() and 0xFF
                val b1 = bytes[22].toInt() and 0xFF
                val b2 = bytes[23].toInt() and 0xFF
                val b3 = bytes[24].toInt() and 0xFF
                val width = 1 + (((b1 and 0x3F) shl 8) or b0)
                val height = 1 + (((b3 and 0x0F) shl 10) or (b2 shl 2) or ((b1 and 0xC0) shr 6))
                ImageDimensions(width, height)
            }
            "VP8 " -> {
                // VP8 lossy: 3-byte frame tag, then the 9D 01 2A start code before 14-bit dimensions.
                if (bytes.size < 30) return null
                if (bytes[23] != 0x9D.toByte() || bytes[24] != 0x01.toByte() || bytes[25] != 0x2A.toByte()) return null
                val width = ((bytes[26].toInt() and 0xFF) or ((bytes[27].toInt() and 0xFF) shl 8)) and 0x3FFF
                val height = ((bytes[28].toInt() and 0xFF) or ((bytes[29].toInt() and 0xFF) shl 8)) and 0x3FFF
                ImageDimensions(width, height)
            }
            else -> null
        }
    }

    private fun readIntBigEndian(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun readIntLittleEndian24(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16)
}
