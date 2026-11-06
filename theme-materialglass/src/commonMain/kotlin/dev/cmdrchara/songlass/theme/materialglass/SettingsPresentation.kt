package dev.cmdrchara.songlass.theme.materialglass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.SettingsValueText
import dev.cmdrchara.songlass.designsystem.SettingsVisualChoice
import dev.cmdrchara.songlass.designsystem.SettingsVisualChoiceKind
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme

/** A flat destination section: the shared screen supplies the 16 dp page inset. */
@Composable
internal fun MaterialSettingsDestinationGroup(modifier: Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInsideGroup provides true) {
        Column(modifier.fillMaxWidth()) { content() }
    }
}

@Composable
internal fun MaterialSettingsSectionTitle(title: String) {
    AppText(title, AppTheme.typography.subheadline.copy(fontWeight = FontWeight.SemiBold), color = currentPalette().primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() })
}

/** A flat destination row: colored category icon, title and optional value or description. */
@Composable
internal fun MaterialSettingsDestination(title: String, summary: String, icon: ImageVector, summaryIsValue: Boolean, onClick: () -> Unit) {
    val palette = currentPalette()
    val interaction = remember { MutableInteractionSource() }
    val grouped = LocalInsideGroup.current
    // A description stacks under the title (72 dp); a current value or no summary stays one line.
    val twoLine = !summaryIsValue && summary.isNotEmpty()
    Row(Modifier.fillMaxWidth()
        .clickable(interaction, MaterialRipple, role = Role.Button, onClick = onClick)
        .heightIn(min = if (twoLine) 72.dp else 56.dp)
        .padding(horizontal = if (grouped) 0.dp else 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        MaterialSettingsCategoryIcon(icon, Modifier)
        if (summaryIsValue) {
            // A current value trails its label on the same baseline, or stacks under it when the
            // two do not fit. The shared measurement keeps the title whole with long values and
            // large text instead of ellipsizing the preference name.
            SettingsValueText(
                title = title,
                value = summary,
                titleStyle = AppTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                valueStyle = AppTheme.typography.subheadline,
                modifier = Modifier.weight(1f),
                titleColor = palette.label,
                valueColor = palette.secondaryLabel,
                stackedValueStyle = AppTheme.typography.subheadline,
            )
        } else {
            // A description stays under the title as supporting copy.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppText(title, AppTheme.typography.body.copy(fontWeight = FontWeight.Medium), color = palette.label)
                if (summary.isNotEmpty()) AppText(summary, AppTheme.typography.subheadline, color = palette.secondaryLabel)
            }
        }
    }
}

/** A flat search result: title, path and current value, with no navigation chevron. */
@Composable
internal fun MaterialSettingsSearchResult(title: String, path: String, value: String?, onClick: () -> Unit, modifier: Modifier) {
    val palette = currentPalette()
    val interaction = remember { MutableInteractionSource() }
    Row(modifier.fillMaxWidth()
        .semantics(mergeDescendants = true) { }
        .clickable(interaction, MaterialRipple, role = Role.Button, onClick = onClick)
        .heightIn(min = 72.dp).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AppText(title, AppTheme.typography.body.copy(fontWeight = FontWeight.Medium), color = palette.label)
            AppText(path, AppTheme.typography.subheadline, color = palette.secondaryLabel)
            value?.let { AppText(it, AppTheme.typography.subheadline, color = palette.primary) }
        }
    }
}

/** Pixel Settings category icon: a saturated 40 dp circle with a white glyph in both themes. */
@Composable
internal fun MaterialSettingsCategoryIcon(icon: ImageVector, modifier: Modifier) {
    Box(modifier.size(40.dp).clip(CircleShape).background(categoryTint(icon)),
        contentAlignment = Alignment.Center) {
        AppIcon(icon, null, size = 22.dp, tint = Color.White)
    }
}

/** Category colors stay fixed so the list reads the same in light and dark, as in Pixel Settings. */
private object CategoryTint {
    val Blue = Color(0xFF1A73E8)   // appearance and general settings
    val Green = Color(0xFF188038)  // home and import
    val Orange = Color(0xFFC26401) // speaker and audio output
    val Purple = Color(0xFF7B1FA2) // equalizer
    val Teal = Color(0xFF00796B)   // queue, charts and timers
    val Red = Color(0xFFC5221F)    // library and scrobbling
    val Grey = Color(0xFF5F6368)   // information and everything else
}

private fun categoryTint(icon: ImageVector): Color = when (icon) {
    AppIcons.Settings, AppIcons.Palette, AppIcons.Contrast, AppIcons.AppTile -> CategoryTint.Blue
    AppIcons.Home, AppIcons.ImportFile, AppIcons.Folder -> CategoryTint.Green
    AppIcons.SpeakerLow, AppIcons.AudioOutput -> CategoryTint.Orange
    AppIcons.Equalizer -> CategoryTint.Purple
    AppIcons.Queue, AppIcons.ChartBars, AppIcons.Timer -> CategoryTint.Teal
    AppIcons.Library, AppIcons.MusicNote -> CategoryTint.Red
    else -> CategoryTint.Grey
}

@Composable
internal fun MaterialSettingsPreviewChoice(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, preview: @Composable () -> Unit) {
    val palette = currentPalette()
    val shape = RoundedCornerShape(MaterialShapes.ExtraLarge)
    val interaction = remember { MutableInteractionSource() }
    Column(modifier.clip(shape).background(if (selected) palette.containerHigh else palette.container)
        .semantics(mergeDescendants = true) { }
        .selectable(selected, interaction, MaterialRipple, role = Role.RadioButton, onClick = onClick)
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.clearAndSetSemantics { }) { preview() }
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppText(title, AppTheme.typography.subheadline, modifier = Modifier.weight(1f), color = palette.label)
            Box(Modifier.size(20.dp).border(2.dp, if (selected) palette.primary else palette.secondaryLabel, CircleShape), contentAlignment = Alignment.Center) {
                if (selected) Box(Modifier.size(10.dp).background(palette.primary, CircleShape))
            }
        }
    }
}

/** Appearance stays compact; launcher choices show their real icon beside the label. */
@Composable
internal fun MaterialSettingsVisualChoices(
    kind: SettingsVisualChoiceKind,
    title: String,
    choices: List<SettingsVisualChoice>,
    closeLabel: String,
    description: String?,
    modifier: Modifier,
) {
    key(kind) {
        MaterialSettingsChoiceOptions(
            title = title,
            labels = choices.map { it.title },
            selectedIndex = choices.indexOfFirst { it.selected },
            onSelect = { index -> choices[index].onClick() },
            closeLabel = closeLabel,
            modifier = modifier,
            inlineTitle = true,
            singleLineValue = true,
            description = description,
            leadingIcon = when (kind) {
                SettingsVisualChoiceKind.InterfaceStyle -> AppIcons.Palette
                SettingsVisualChoiceKind.Artwork -> AppIcons.Album
                SettingsVisualChoiceKind.AppIcon -> AppIcons.AppTile
            },
            emphasized = false,
            optionPreview = if (kind == SettingsVisualChoiceKind.AppIcon) { index -> choices[index].preview() } else null,
        )
    }
}
