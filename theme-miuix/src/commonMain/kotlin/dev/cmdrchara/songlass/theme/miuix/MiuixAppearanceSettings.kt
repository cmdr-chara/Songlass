package dev.cmdrchara.songlass.theme.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.cmdrchara.songlass.designsystem.SettingsValueText
import dev.cmdrchara.songlass.designsystem.SettingsVisualChoice
import dev.cmdrchara.songlass.designsystem.SettingsVisualChoiceKind
import dev.cmdrchara.songlass.designsystem.foundation.AppIcon
import dev.cmdrchara.songlass.designsystem.foundation.AppText
import dev.cmdrchara.songlass.designsystem.icons.AppIcons
import dev.cmdrchara.songlass.designsystem.theme.AppTheme
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet

/** Preference rows share a single neutral outline; no miniature interface or artwork previews. */
@Composable
internal fun MiuixSettingsVisualChoices(
    kind: SettingsVisualChoiceKind,
    title: String,
    choices: List<SettingsVisualChoice>,
    closeLabel: String,
    description: String?,
    lastInGroup: Boolean,
    modifier: Modifier,
) {
    val icon = when (kind) {
        SettingsVisualChoiceKind.InterfaceStyle -> AppIcons.Palette
        SettingsVisualChoiceKind.Artwork -> AppIcons.Album
        SettingsVisualChoiceKind.ArtistPage -> AppIcons.Person
        SettingsVisualChoiceKind.AppIcon -> AppIcons.AppTile
    }
    val showPreview = kind == SettingsVisualChoiceKind.AppIcon || kind == SettingsVisualChoiceKind.ArtistPage
    AppearancePreference(
        title = title,
        labels = choices.map { it.title },
        selectedIndex = choices.indexOfFirst { it.selected },
        onSelect = { index -> choices[index].onClick() },
        closeLabel = closeLabel,
        icon = icon,
        firstInGroup = kind == SettingsVisualChoiceKind.InterfaceStyle,
        lastInGroup = lastInGroup,
        description = description,
        modifier = modifier,
        optionPreview = if (showPreview) { index -> choices[index].preview() } else null,
    )
}

@Composable
internal fun MiuixSettingsAppearanceModeOptions(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    closeLabel: String,
    modifier: Modifier,
) = AppearancePreference(title, labels, selectedIndex, onSelect, closeLabel, AppIcons.Contrast,
    firstInGroup = false, lastInGroup = false, description = null, modifier = modifier)

@Composable
internal fun AppearancePreference(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    closeLabel: String,
    icon: ImageVector?,
    firstInGroup: Boolean,
    lastInGroup: Boolean,
    description: String?,
    modifier: Modifier,
    contentInset: Dp = 16.dp,
    optionPreview: (@Composable (Int) -> Unit)? = null,
) {
    if (labels.isEmpty()) return
    var expanded by remember(title) { mutableStateOf(false) }
    val colors = AppTheme.colors
    // Preference rows match the rest of the settings list: 16 sp medium title, subheadline value in
    // the secondary colour, and a neutral icon tile instead of an accent that depended on the row's
    // position in the group.
    val titleStyle = AppTheme.typography.body.copy(fontWeight = FontWeight.Medium)
    val valueStyle = AppTheme.typography.subheadline
    val value = labels.getOrNull(selectedIndex).orEmpty()
    val shape = RoundedCornerShape(
        topStart = if (firstInGroup) 16.dp else 0.dp,
        topEnd = if (firstInGroup) 16.dp else 0.dp,
        bottomStart = if (lastInGroup) 16.dp else 0.dp,
        bottomEnd = if (lastInGroup) 16.dp else 0.dp,
    )
    Card(modifier.fillMaxWidth().clip(shape), cornerRadius = 0.dp, insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = colors.secondaryBackground)) {
            BasicComponent(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics(mergeDescendants = true) { role = Role.Button },
                insideMargin = PaddingValues(horizontal = contentInset, vertical = 12.dp),
                startAction = icon?.let { leading -> {
                    Box(Modifier.padding(end = 8.dp).size(30.dp).clip(RoundedCornerShape(8.dp))
                        .background(colors.fill),
                        contentAlignment = Alignment.Center) {
                        AppIcon(leading, null, size = 20.dp, tint = colors.secondaryLabel)
                    }
                } },
                endActions = {
                    MiuixSettingsChevron(Modifier.padding(start = 4.dp))
                },
                onClick = { expanded = true },
            ) {
                SettingsValueText(title, value, titleStyle, valueStyle,
                    titleColor = colors.label, valueColor = colors.secondaryLabel)
            }
    }
    OverlayBottomSheet(
        show = expanded,
        title = null,
        onDismissRequest = { expanded = false },
        endAction = { MiuixSheetHeading(title, closeLabel) { expanded = false } },
    ) {
        val scroll = rememberScrollState()
        LaunchedEffect(expanded) { if (expanded) scroll.scrollTo(0) }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().heightIn(max = 480.dp)
            .verticalScroll(scroll).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            description?.takeIf(String::isNotBlank)?.let {
                AppText(it, AppTheme.typography.subheadline, color = colors.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 16.dp))
            }
            Card(Modifier.fillMaxWidth(), cornerRadius = 24.dp, insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = colors.secondaryBackground)) {
                labels.forEachIndexed { index, label ->
                    val checked = index == selectedIndex
                    BasicComponent(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
                            .background(if (checked) colors.accent.copy(alpha = 0.07f) else colors.secondaryBackground)
                            .semantics(mergeDescendants = true) { role = Role.RadioButton; selected = checked },
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        startAction = optionPreview?.let { preview -> {
                            Box(Modifier.padding(end = 14.dp).size(36.dp).clearAndSetSemantics { }) { preview(index) }
                        } },
                        endActions = {
                            Box(Modifier.padding(start = 16.dp).clearAndSetSemantics { }) {
                                RadioButton(selected = checked, onClick = null)
                            }
                        },
                        onClick = {
                            if (expanded) {
                                onSelect(index)
                                expanded = false
                            }
                        },
                    ) {
                        AppText(label, AppTheme.typography.body.copy(fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal),
                            color = if (checked) colors.accent else colors.label)
                    }
                }
            }
        }
    }
}
