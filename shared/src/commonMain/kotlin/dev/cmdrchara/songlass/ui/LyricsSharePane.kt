package dev.cmdrchara.songlass.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.cmdrchara.songlass.core.lyrics.Lyrics
import dev.cmdrchara.songlass.core.lyrics.LyricsSharing
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.designsystem.ActionButton
import dev.cmdrchara.songlass.designsystem.AlbumArt
import dev.cmdrchara.songlass.designsystem.IconButton
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.foundation.rememberArtworkImage
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import dev.cmdrchara.songlass.shared.resources.*
import dev.cmdrchara.songlass.theme.liquidglass.LocalGlassLook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LyricsShareDialog(track: Track, lyrics: Lyrics, active: Int, onClose: () -> Unit) {
    var selected by remember(lyrics) { mutableStateOf(emptySet<Int>()) }
    var preview by remember { mutableStateOf(false) }
    var limited by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var renderingClip by remember { mutableStateOf(false) }
    var savedClip by remember { mutableStateOf<PreparedLyricsClip?>(null) }
    val scope = rememberCoroutineScope()
    val excerpt = remember(lyrics, selected) { LyricsSharing.excerpt(lyrics, selected) }
    val sharer = rememberLyricsCardSharer { success -> working = false; failed = !success }
    val clipExporter = rememberLyricsClipExporter { success -> failed = !success }
    LaunchedEffect(lyrics) {
        val first = active.takeIf { it in lyrics.lines.indices && lyrics.lines[it].text.isNotBlank() }
            ?: lyrics.lines.indexOfFirst { it.text.isNotBlank() }
        selected = LyricsSharing.toggle(lyrics, emptySet(), first)
    }
    val colors = AppTheme.colors
    val ink = if (colors.isDark) Color.White else Color(0xFF19191D)
    Dialog(
        onDismissRequest = {
            if (!working && !renderingClip) {
                when {
                    savedClip != null -> savedClip = null
                    preview -> preview = false
                    else -> onClose()
                }
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    stringResource(if (preview) Res.string.lyrics_card_preview else Res.string.lyrics_share_select),
                    AppTheme.typography.headline,
                    modifier = Modifier.weight(1f),
                )
                IconButton(AppIcons.Close, stringResource(Res.string.lyrics_share_close), { if (!working && !renderingClip) onClose() })
            }
            Spacer(Modifier.height(16.dp))
            if (preview) {
                val cover = rememberArtworkImage(track.artwork(), 256)
                val look = LocalGlassLook.current.lyricsCardStyle
                val textStyle = AppTheme.typography.body
                val measurer = rememberTextMeasurer()
                val label = stringResource(Res.string.lyrics_card_label)
                var image by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                var rendering by remember { mutableStateOf(true) }
                LaunchedEffect(excerpt, cover, colors, look, textStyle, label) {
                    image = null
                    rendering = true
                    try {
                        image = withContext(Dispatchers.Default) {
                            renderLyricsCard(track.title, track.artist.orEmpty(), excerpt, cover, colors, look, textStyle, measurer, label)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        image = null
                    } finally {
                        rendering = false
                    }
                }
                val bitmap = image
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = track.title + "\n" + excerpt.joinToString("\n"),
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AppText(
                            stringResource(if (rendering) Res.string.lyrics_card_rendering else Res.string.lyrics_card_fit),
                            AppTheme.typography.body,
                        )
                    }
                }
                if (renderingClip) {
                    AppText(
                        stringResource(Res.string.lyrics_video_rendering),
                        AppTheme.typography.footnote,
                        modifier = Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                if (failed) {
                    AppText(
                        stringResource(Res.string.lyrics_share_failed),
                        AppTheme.typography.footnote,
                        modifier = Modifier.padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                if (sharer == null && clipExporter == null) {
                    AppText(stringResource(Res.string.lyrics_share_unavailable), AppTheme.typography.footnote)
                }

                val readyClip = savedClip
                if (readyClip != null) {
                    LyricsClipReadyCard(
                        track = track,
                        onShare = readyClip::share,
                        onWatch = readyClip::watch,
                        onRetake = {
                            savedClip = null
                            preview = false
                        },
                        onDone = onClose,
                    )
                } else {
                    val editLabel = stringResource(Res.string.lyrics_share_edit)
                    val shareLabel = stringResource(Res.string.lyrics_share_image)
                    val shareVideoLabel = stringResource(Res.string.lyrics_share_video)
                    val canShare = bitmap != null && sharer != null && !working && !renderingClip
                    val canExportClip = clipExporter != null && selected.isNotEmpty() && !working && !renderingClip
                    val density = LocalDensity.current
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val headlineStyle = AppTheme.typography.headline
                            val bodyStyle = AppTheme.typography.body.copy(fontWeight = FontWeight.Medium)
                            fun labelWidth(text: String) = maxOf(
                                measurer.measure(text, headlineStyle, softWrap = false).size.width,
                                measurer.measure(text, bodyStyle, softWrap = false).size.width,
                            )
                            val padding = with(density) { 40.dp.roundToPx() }
                            val shareIcon = with(density) { 28.dp.roundToPx() }
                            val gap = with(density) { 8.dp.roundToPx() }
                            val half = (constraints.maxWidth - gap) / 2
                            val stack = canShare && (labelWidth(editLabel) + padding > half || labelWidth(shareLabel) + padding + shareIcon > half)
                            val editAction: @Composable (Modifier) -> Unit = { actionModifier ->
                                ActionButton(editLabel, { if (!working && !renderingClip) preview = false }, actionModifier)
                            }
                            val shareAction: @Composable (Modifier) -> Unit = { actionModifier ->
                                if (!working && !renderingClip && bitmap != null && sharer != null) {
                                    ActionButton(
                                        shareLabel,
                                        { working = true; failed = false; sharer(bitmap, track.title) },
                                        actionModifier,
                                        icon = AppIcons.Share,
                                    )
                                }
                            }
                            if (stack) {
                                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    editAction(Modifier.fillMaxWidth())
                                    shareAction(Modifier.fillMaxWidth())
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    editAction(Modifier.weight(1f))
                                    if (canShare) shareAction(Modifier.weight(1f))
                                }
                            }
                        }
                        if (clipExporter != null) {
                            val artistDisplayName = artistName(track.artist)
                            ActionButton(
                                text = shareVideoLabel,
                                onClick = {
                                    if (!canExportClip) return@ActionButton
                                    renderingClip = true
                                    failed = false
                                    scope.launch {
                                        try {
                                            val clip = clipExporter.render(
                                                LyricsClipRequest(
                                                    title = track.title,
                                                    artist = artistDisplayName,
                                                    lyrics = lyrics,
                                                    selectedIndices = selected,
                                                    cover = cover,
                                                    colors = colors,
                                                    creditLabel = label,
                                                ),
                                            )
                                            if (clip != null) savedClip = clip else failed = true
                                        } finally {
                                            renderingClip = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                icon = AppIcons.Play,
                                enabled = canExportClip,
                            )
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(track.artwork(), Modifier.size(52.dp), cornerRadius = 12.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        AppText(track.title, AppTheme.typography.headline, color = ink, maxLines = 1)
                        AppText(artistName(track.artist), AppTheme.typography.subheadline, color = colors.secondaryLabel, maxLines = 1)
                    }
                }
                AppText(stringResource(Res.string.lyrics_share_hint, LyricsSharing.MAX_LINES, LyricsSharing.MAX_CHARACTERS), AppTheme.typography.footnote)
                if (limited) AppText(
                    stringResource(Res.string.lyrics_share_limit),
                    AppTheme.typography.footnote,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    itemsIndexed(lyrics.lines) { index, line ->
                        if (line.text.isNotBlank()) {
                            val checked = index in selected
                            val corner = LocalGlassLook.current.lyricsPresentation.selectionCorner.dp
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clip(RoundedCornerShape(corner))
                                    .background(if (checked) ink.copy(alpha = .12f) else Color.Transparent)
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = {
                                            val next = LyricsSharing.toggle(lyrics, selected, index)
                                            limited = next == selected && index !in selected
                                            selected = next
                                        },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    AppText(
                                        line.text,
                                        AppTheme.typography.title2.copy(lineHeight = 33.sp),
                                        color = ink.copy(alpha = if (checked) 1f else .64f),
                                    )
                                    line.backgroundText?.takeIf { it.isNotBlank() }?.let { bg ->
                                        AppText(
                                            if (bg.startsWith("(") && bg.endsWith(")")) bg else "($bg)",
                                            AppTheme.typography.subheadline,
                                            color = ink.copy(alpha = if (checked) 0.72f else 0.44f),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(16.dp))
                                Box(
                                    Modifier.size(24.dp).border(
                                        1.dp,
                                        if (checked) colors.accent else colors.tertiaryLabel,
                                        CircleShape,
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) AppIcon(AppIcons.Checkmark, null, size = 16.dp, tint = colors.accent)
                                }
                            }
                        }
                    }
                }
                if (excerpt.isNotEmpty()) {
                    ActionButton(
                        stringResource(Res.string.lyrics_share_preview_count, excerpt.size),
                        { savedClip = null; preview = true; failed = false },
                        Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsClipReadyCard(
    track: Track,
    onShare: () -> Unit,
    onWatch: () -> Unit,
    onRetake: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = AppTheme.colors
    val look = LocalGlassLook.current
    val shape = RoundedCornerShape(look.corner(24.dp))
    Column(
        modifier = look.controlSurface(Modifier.fillMaxWidth(), shape, colors.secondaryBackground, prominent = false)
            .border(0.75.dp, colors.separator, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AlbumArt(track.artwork(), Modifier.size(48.dp), cornerRadius = 10.dp)
            Column(Modifier.weight(1f)) {
                AppText(track.title, AppTheme.typography.headline, color = colors.label, maxLines = 1)
                AppText(artistName(track.artist), AppTheme.typography.subheadline, color = colors.secondaryLabel, maxLines = 1)
            }
        }
        AppText(
            stringResource(Res.string.lyrics_video_ready),
            AppTheme.typography.title3.copy(fontWeight = FontWeight.Bold),
            color = colors.label,
            modifier = Modifier.semantics { heading() },
        )
        AppText(
            stringResource(Res.string.lyrics_video_ready_hint),
            AppTheme.typography.footnote,
            color = colors.secondaryLabel,
        )
        ActionButton(stringResource(Res.string.lyrics_share_video), onShare, Modifier.fillMaxWidth(), icon = AppIcons.Share)
        ActionButton(stringResource(Res.string.lyrics_video_watch), onWatch, Modifier.fillMaxWidth(), icon = AppIcons.Play)
        val retakeLabel = stringResource(Res.string.lyrics_video_retake)
        val doneLabel = stringResource(Res.string.lyrics_video_done)
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val btnStyle = AppTheme.typography.headline
            val padPx = with(density) { 40.dp.roundToPx() }
            val iconPx = with(density) { 28.dp.roundToPx() }
            val gapPx = with(density) { 8.dp.roundToPx() }
            val half = (constraints.maxWidth - gapPx) / 2
            val retakeW = measurer.measure(retakeLabel, btnStyle, softWrap = false).size.width + padPx
            val doneW = measurer.measure(doneLabel, btnStyle, softWrap = false).size.width + padPx + iconPx
            if (density.fontScale > 1.3f || maxWidth < 280.dp || retakeW > half || doneW > half) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(retakeLabel, onRetake, Modifier.fillMaxWidth())
                    ActionButton(doneLabel, onDone, Modifier.fillMaxWidth(), icon = AppIcons.Checkmark)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(retakeLabel, onRetake, Modifier.weight(1f))
                    ActionButton(doneLabel, onDone, Modifier.weight(1f), icon = AppIcons.Checkmark)
                }
            }
        }
    }
}
