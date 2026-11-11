package dev.cmdrchara.songlass.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import dev.cmdrchara.songlass.core.lyrics.LyricsLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val CLIP_WIDTH = 540
private const val CLIP_HEIGHT = 960
private const val CLIP_FPS = 20
private const val CLIP_BITRATE = 2_400_000

@Composable
internal actual fun rememberLyricsClipExporter(onShareResult: (Boolean) -> Unit): LyricsClipExporter? {
    val context = LocalContext.current
    val latestResult by rememberUpdatedState(onShareResult)
    return remember(context) {
        object : LyricsClipExporter {
            override suspend fun render(request: LyricsClipRequest): PreparedLyricsClip? = withContext(Dispatchers.Default) {
                try {
                    val uri = encodeLyricsClip(context, request) ?: return@withContext null
                    object : PreparedLyricsClip {
                        override fun share() {
                            try {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_TITLE, request.title)
                                    clipData = ClipData.newUri(context.contentResolver, request.title, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(send, null))
                                latestResult(true)
                            } catch (_: Exception) {
                                latestResult(false)
                            }
                        }

                        override fun watch() {
                            try {
                                val view = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "video/mp4")
                                    clipData = ClipData.newUri(context.contentResolver, request.title, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(view, null))
                            } catch (_: Exception) {
                                latestResult(false)
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
}

private suspend fun encodeLyricsClip(context: Context, request: LyricsClipRequest): Uri? {
    val orderedIndices = request.selectedIndices.sorted().filter { it in request.lyrics.lines.indices }
    if (orderedIndices.isEmpty()) return null
    val chosenLines = orderedIndices.map { idx -> idx to request.lyrics.lines[idx] }
        .filter { (_, line) -> line.text.isNotBlank() }
    if (chosenLines.isEmpty()) return null

    val directory = File(context.cacheDir, "lyric-cards")
    check(directory.canonicalFile.parentFile == context.cacheDir.canonicalFile)
    check(directory.isDirectory || directory.mkdir())

    val firstStart = chosenLines.first().second.timeMs ?: 0L
    val lastIdx = chosenLines.last().first
    val nextAfterLast = request.lyrics.lines.drop(lastIdx + 1).firstOrNull { it.timeMs != null }?.timeMs
    val rawSpanMs = ((nextAfterLast ?: (firstStart + chosenLines.size * 2_600L)) - firstStart).coerceIn(6_000L, 12_000L)
    val totalFrames = ((rawSpanMs * CLIP_FPS) / 1000L).toInt().coerceIn(CLIP_FPS * 6, CLIP_FPS * 12)

    val tempFile = File.createTempFile("clip-", ".mp4.tmp", directory)
    check(tempFile.canonicalFile.parentFile == directory.canonicalFile)

    var codec: MediaCodec? = null
    var muxer: MediaMuxer? = null
    var muxerStarted = false

    val coverBitmap: Bitmap? = request.cover?.asAndroidBitmap()
    val bgArgb = request.colors.background.toArgb()
    val accentArgb = request.colors.accent.toArgb()
    val isLightBg = request.colors.background.luminance() > 0.45f
    val inkArgb = if (isLightBg) 0xFF16161A.toInt() else 0xFFFFFFFF.toInt()
    val mutedInkArgb = if (isLightBg) 0x6616161A else 0x6EFFFFFF
    val secondaryInkArgb = if (isLightBg) 0xAA16161A.toInt() else 0xB8FFFFFF.toInt()

    try {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, CLIP_WIDTH, CLIP_HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, CLIP_BITRATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, CLIP_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec = encoder
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val mediaMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        muxer = mediaMuxer
        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()

        fun drain(waitForEos: Boolean) {
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, if (waitForEos) 10_000L else 0L)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!waitForEos) break
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = mediaMuxer.addTrack(encoder.outputFormat)
                            mediaMuxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encoded = encoder.getOutputBuffer(outIndex)
                        if (encoded != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            mediaMuxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        val eos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        encoder.releaseOutputBuffer(outIndex, false)
                        if (eos) break
                    }
                }
            }
        }

        val frameBitmap = Bitmap.createBitmap(CLIP_WIDTH, CLIP_HEIGHT, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(CLIP_WIDTH * CLIP_HEIGHT)
        val bitmapCanvas = Canvas(frameBitmap)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkArgb
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryInkArgb
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val verseMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInkArgb
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val verseSungPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkArgb
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bgVocalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryInkArgb
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val totalChars = chosenLines.sumOf { it.second.text.length }
        val verseSize = when {
            totalChars < 70 -> 42f
            totalChars < 130 -> 35f
            else -> 29f
        }
        verseMutedPaint.textSize = verseSize
        verseSungPaint.textSize = verseSize
        bgVocalPaint.textSize = verseSize * 0.64f

        for (frame in 0 until totalFrames) {
            coroutineContext.ensureActive()
            val progress = frame.toFloat() / (totalFrames - 1).coerceAtLeast(1)
            val currentMs = firstStart + (progress * rawSpanMs).toLong()

            drawClipFrame(
                canvas = bitmapCanvas,
                request = request,
                chosenLines = chosenLines,
                currentMs = currentMs,
                clipEndMs = firstStart + rawSpanMs,
                phase = progress * 2f * PI.toFloat(),
                coverBitmap = coverBitmap,
                bgArgb = bgArgb,
                accentArgb = accentArgb,
                inkArgb = inkArgb,
                bgPaint = bgPaint,
                glowPaint = glowPaint,
                titlePaint = titlePaint,
                subPaint = subPaint,
                verseMutedPaint = verseMutedPaint,
                verseSungPaint = verseSungPaint,
                bgVocalPaint = bgVocalPaint,
            )

            frameBitmap.getPixels(pixels, 0, CLIP_WIDTH, 0, 0, CLIP_WIDTH, CLIP_HEIGHT)

            while (true) {
                coroutineContext.ensureActive()
                val inIndex = encoder.dequeueInputBuffer(10_000L)
                if (inIndex >= 0) {
                    val image = encoder.getInputImage(inIndex)
                    val ptsUs = frame * 1_000_000L / CLIP_FPS
                    if (image != null) {
                        fillYuvImage(image, pixels, CLIP_WIDTH, CLIP_HEIGHT)
                        image.close()
                        val capacity = encoder.getInputBuffer(inIndex)?.capacity() ?: (CLIP_WIDTH * CLIP_HEIGHT * 3 / 2)
                        encoder.queueInputBuffer(inIndex, 0, capacity, ptsUs, 0)
                    } else {
                        val buf = encoder.getInputBuffer(inIndex)!!
                        buf.clear()
                        val yuvSize = writeI420(buf, pixels, CLIP_WIDTH, CLIP_HEIGHT)
                        encoder.queueInputBuffer(inIndex, 0, yuvSize, ptsUs, 0)
                    }
                    break
                }
                drain(waitForEos = false)
            }
            drain(waitForEos = false)
        }

        while (true) {
            val eosIndex = encoder.dequeueInputBuffer(10_000L)
            if (eosIndex >= 0) {
                val endPtsUs = totalFrames * 1_000_000L / CLIP_FPS
                encoder.queueInputBuffer(eosIndex, 0, 0, endPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                break
            }
            drain(waitForEos = false)
        }
        drain(waitForEos = true)
        frameBitmap.recycle()

        if (muxerStarted) {
            mediaMuxer.stop()
            muxerStarted = false
        }
        mediaMuxer.release()
        muxer = null
        encoder.stop()
        encoder.release()
        codec = null

        val digest = MessageDigest.getInstance("SHA-256").let { md ->
            tempFile.inputStream().use { stream ->
                val buf = ByteArray(8192)
                while (true) {
                    val r = stream.read(buf)
                    if (r <= 0) break
                    md.update(buf, 0, r)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }
        val finalFile = File(directory, "clip-$digest.mp4")
        check(finalFile.canonicalFile.parentFile == directory.canonicalFile)
        if (finalFile.exists()) finalFile.delete()
        check(tempFile.renameTo(finalFile))
        finalFile.setLastModified(System.currentTimeMillis())

        val expiry = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        directory.listFiles()?.filter { candidate ->
            candidate != finalFile &&
                candidate.isFile &&
                (candidate.name.matches(Regex("[0-9a-f]{64}\\.png")) || candidate.name.matches(Regex("clip-[0-9a-f]{64}\\.mp4"))) &&
                candidate.canonicalFile.parentFile == directory.canonicalFile &&
                candidate.lastModified() < expiry
        }?.forEach { it.delete() }

        return FileProvider.getUriForFile(context, "${context.packageName}.lyriccards", finalFile)
    } catch (failure: Throwable) {
        tempFile.delete()
        throw failure
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching {
            if (muxerStarted) muxer?.stop()
            muxer?.release()
        }
    }
}

private fun fillYuvImage(image: Image, argb: IntArray, width: Int, height: Int) {
    val planes = image.planes
    val yBuf = planes[0].buffer
    val uBuf = planes[1].buffer
    val vBuf = planes[2].buffer
    val yRowStride = planes[0].rowStride
    val yPixStride = planes[0].pixelStride
    val uRowStride = planes[1].rowStride
    val uPixStride = planes[1].pixelStride
    val vRowStride = planes[2].rowStride
    val vPixStride = planes[2].pixelStride

    for (j in 0 until height) {
        val rowOffset = j * width
        val yRow = j * yRowStride
        val uvRow = (j shr 1) * uRowStride
        val vvRow = (j shr 1) * vRowStride
        val evenRow = (j and 1) == 0
        for (i in 0 until width) {
            val c = argb[rowOffset + i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(16, 235)
            yBuf.put(yRow + i * yPixStride, y.toByte())
            if (evenRow && (i and 1) == 0) {
                val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(16, 240)
                val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(16, 240)
                val chromaCol = i shr 1
                uBuf.put(uvRow + chromaCol * uPixStride, u.toByte())
                vBuf.put(vvRow + chromaCol * vPixStride, v.toByte())
            }
        }
    }
}

private fun writeI420(buf: java.nio.ByteBuffer, argb: IntArray, width: Int, height: Int): Int {
    val frameSize = width * height
    var yIdx = 0
    var uIdx = frameSize
    var vIdx = frameSize + frameSize / 4
    for (j in 0 until height) {
        val row = j * width
        val even = (j and 1) == 0
        for (i in 0 until width) {
            val c = argb[row + i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(16, 235)
            buf.put(yIdx++, y.toByte())
            if (even && (i and 1) == 0) {
                val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(16, 240)
                val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(16, 240)
                buf.put(uIdx++, u.toByte())
                buf.put(vIdx++, v.toByte())
            }
        }
    }
    val total = frameSize * 3 / 2
    buf.position(0)
    buf.limit(total)
    return total
}

private fun drawClipFrame(
    canvas: Canvas,
    request: LyricsClipRequest,
    chosenLines: List<Pair<Int, LyricsLine>>,
    currentMs: Long,
    clipEndMs: Long,
    phase: Float,
    coverBitmap: Bitmap?,
    bgArgb: Int,
    accentArgb: Int,
    inkArgb: Int,
    bgPaint: Paint,
    glowPaint: Paint,
    titlePaint: TextPaint,
    subPaint: TextPaint,
    verseMutedPaint: TextPaint,
    verseSungPaint: TextPaint,
    bgVocalPaint: TextPaint,
) {
    bgPaint.shader = null
    bgPaint.color = bgArgb
    canvas.drawRect(0f, 0f, CLIP_WIDTH.toFloat(), CLIP_HEIGHT.toFloat(), bgPaint)

    val gx = CLIP_WIDTH * (0.5f + 0.26f * cos(phase))
    val gy = CLIP_HEIGHT * (0.34f + 0.18f * sin(phase))
    val glowColor = (accentArgb and 0x00FFFFFF) or (0x48 shl 24)
    glowPaint.shader = RadialGradient(
        gx,
        gy,
        CLIP_WIDTH * 0.92f,
        intArrayOf(glowColor, 0x00000000),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, CLIP_WIDTH.toFloat(), CLIP_HEIGHT.toFloat(), glowPaint)

    val pad = 42f
    val coverSize = 72
    val coverRect = RectF(pad, 56f, pad + coverSize, 56f + coverSize)
    val clipPath = Path().apply { addRoundRect(coverRect, 16f, 16f, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(clipPath)
    if (coverBitmap != null) {
        val side = minOf(coverBitmap.width, coverBitmap.height)
        val src = Rect((coverBitmap.width - side) / 2, (coverBitmap.height - side) / 2, (coverBitmap.width + side) / 2, (coverBitmap.height + side) / 2)
        canvas.drawBitmap(coverBitmap, src, coverRect, null)
    } else {
        bgPaint.color = (accentArgb and 0x00FFFFFF) or (0x38 shl 24)
        canvas.drawRect(coverRect, bgPaint)
    }
    canvas.restore()

    titlePaint.color = inkArgb
    val metaX = pad + coverSize + 18f
    val metaMaxW = (CLIP_WIDTH - metaX - pad).toInt().coerceAtLeast(80)
    val shortTitle = TextUtils.ellipsize(request.title, titlePaint, metaMaxW.toFloat(), TextUtils.TruncateAt.END).toString()
    val shortArtist = TextUtils.ellipsize(request.artist, subPaint, metaMaxW.toFloat(), TextUtils.TruncateAt.END).toString()
    canvas.drawText(shortTitle, metaX, 86f, titlePaint)
    canvas.drawText(shortArtist, metaX, 114f, subPaint)

    val textWidth = (CLIP_WIDTH - pad * 2).toInt()
    val layouts = chosenLines.map { (lineIndex, line) ->
        val mainLayout = StaticLayout.Builder.obtain(line.text, 0, line.text.length, verseMutedPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.18f)
            .setIncludePad(false)
            .build()
        val bgLayout = line.backgroundText?.takeIf { it.isNotBlank() }?.let { bg ->
            val wrapped = if (bg.startsWith("(") && bg.endsWith(")")) bg else "($bg)"
            StaticLayout.Builder.obtain(wrapped, 0, wrapped.length, bgVocalPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.15f)
                .setIncludePad(false)
                .build()
        }
        Triple(lineIndex, line, mainLayout to bgLayout)
    }

    val totalHeight = layouts.sumOf { (_, _, pair) ->
        pair.first.height + (pair.second?.let { it.height + 8 } ?: 0)
    } + (layouts.size - 1).coerceAtLeast(0) * 24
    var y = 180f + ((CLIP_HEIGHT - 280f - totalHeight) * 0.5f).coerceAtLeast(0f)

    layouts.forEachIndexed { idx, (_, line, pair) ->
        val (mainLayout, bgLayout) = pair
        val lineStart = line.timeMs ?: (idx * 2_400L)
        val nextStart = layouts.getOrNull(idx + 1)?.second?.timeMs ?: clipEndMs
        val lineSpan = (nextStart - lineStart).coerceAtLeast(400L)
        val lineFraction = when {
            !request.lyrics.isSynced -> 1f
            currentMs <= lineStart -> 0f
            currentMs >= nextStart -> 1f
            line.words.isNotEmpty() -> {
                val totalChars = line.words.sumOf { (it.end - it.start).coerceAtLeast(1) }.toFloat()
                val done = line.words.sumOf { w -> ((w.end - w.start).coerceAtLeast(1) * w.progressAt(currentMs)).toDouble() }.toFloat()
                (done / totalChars).coerceIn(0f, 1f)
            }
            else -> ((currentMs - lineStart).toFloat() / lineSpan.toFloat()).coerceIn(0f, 1f)
        }

        canvas.save()
        canvas.translate(pad, y)
        mainLayout.draw(canvas)

        if (lineFraction > 0.005f) {
            val sungLayout = StaticLayout.Builder.obtain(line.text, 0, line.text.length, verseSungPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.18f)
                .setIncludePad(false)
                .build()
            if (lineFraction >= 0.995f) {
                sungLayout.draw(canvas)
            } else {
                val sweepX = textWidth * lineFraction
                verseSungPaint.shader = LinearGradient(
                    (sweepX - 28f).coerceAtLeast(0f),
                    0f,
                    (sweepX + 28f).coerceAtMost(textWidth.toFloat()),
                    0f,
                    intArrayOf(verseSungPaint.color, 0x00FFFFFF and verseSungPaint.color),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
                sungLayout.draw(canvas)
                verseSungPaint.shader = null
            }
        }
        canvas.restore()
        y += mainLayout.height

        if (bgLayout != null) {
            y += 8f
            canvas.save()
            canvas.translate(pad, y)
            bgVocalPaint.alpha = if (lineFraction > 0.1f) 210 else 95
            bgLayout.draw(canvas)
            canvas.restore()
            y += bgLayout.height
        }
        y += 24f
    }

    titlePaint.color = accentArgb
    canvas.drawText("Songlass", pad, CLIP_HEIGHT - 52f, titlePaint)
    val creditWidth = subPaint.measureText(request.creditLabel)
    canvas.drawText(request.creditLabel, CLIP_WIDTH - pad - creditWidth, CLIP_HEIGHT - 52f, subPaint)
}
