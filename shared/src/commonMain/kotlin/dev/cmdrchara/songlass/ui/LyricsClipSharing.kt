package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import dev.cmdrchara.songlass.core.lyrics.Lyrics
import dev.cmdrchara.songlass.designsystem.theme.AppColors

@Immutable
internal data class LyricsClipRequest(
    val title: String,
    val artist: String,
    val lyrics: Lyrics,
    val selectedIndices: Set<Int>,
    val cover: ImageBitmap?,
    val colors: AppColors,
    val creditLabel: String,
)

internal interface PreparedLyricsClip {
    fun share()
    fun watch()
}

internal interface LyricsClipExporter {
    suspend fun render(request: LyricsClipRequest): PreparedLyricsClip?
}

@Composable
internal expect fun rememberLyricsClipExporter(onShareResult: (Boolean) -> Unit): LyricsClipExporter?
