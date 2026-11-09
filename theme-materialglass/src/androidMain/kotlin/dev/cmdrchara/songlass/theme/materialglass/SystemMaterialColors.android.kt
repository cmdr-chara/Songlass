package dev.cmdrchara.songlass.theme.materialglass

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource

/** Android 14+ exposes complete roles, including OEM theme and contrast adjustments. */
@Composable
internal actual fun platformMaterialColors(dark: Boolean): SystemMaterialColors? {
    if (Build.VERSION.SDK_INT >= 34) {
        return SystemMaterialColors(
            background = colorResource(if (dark) android.R.color.system_surface_dark else android.R.color.system_surface_light),
            container = colorResource(if (dark) android.R.color.system_surface_container_dark else android.R.color.system_surface_container_light),
            containerLow = colorResource(if (dark) android.R.color.system_surface_container_low_dark else android.R.color.system_surface_container_low_light),
            containerHigh = colorResource(if (dark) android.R.color.system_surface_container_high_dark else android.R.color.system_surface_container_high_light),
            containerHighest = colorResource(if (dark) android.R.color.system_surface_container_highest_dark else android.R.color.system_surface_container_highest_light),
            surfaceBright = colorResource(if (dark) android.R.color.system_surface_bright_dark else android.R.color.system_surface_bright_light),
            containerLowest = colorResource(if (dark) android.R.color.system_surface_container_lowest_dark else android.R.color.system_surface_container_lowest_light),
            outlineVariant = colorResource(if (dark) android.R.color.system_outline_variant_dark else android.R.color.system_outline_variant_light),
            primary = colorResource(if (dark) android.R.color.system_primary_dark else android.R.color.system_primary_light),
            onPrimary = colorResource(if (dark) android.R.color.system_on_primary_dark else android.R.color.system_on_primary_light),
            primaryContainer = colorResource(if (dark) android.R.color.system_primary_container_dark else android.R.color.system_primary_container_light),
            onPrimaryContainer = colorResource(if (dark) android.R.color.system_on_primary_container_dark else android.R.color.system_on_primary_container_light),
            secondary = colorResource(if (dark) android.R.color.system_secondary_dark else android.R.color.system_secondary_light),
            secondaryContainer = colorResource(if (dark) android.R.color.system_secondary_container_dark else android.R.color.system_secondary_container_light),
            onSecondaryContainer = colorResource(if (dark) android.R.color.system_on_secondary_container_dark else android.R.color.system_on_secondary_container_light),
            tertiaryContainer = colorResource(if (dark) android.R.color.system_tertiary_container_dark else android.R.color.system_tertiary_container_light),
            onTertiaryContainer = colorResource(if (dark) android.R.color.system_on_tertiary_container_dark else android.R.color.system_on_tertiary_container_light),
            // Android 17 Settings badges use the fixed roles, so the colour survives light/dark.
            primaryBadge = TonalBadge(
                container = colorResource(if (dark) android.R.color.system_primary_fixed_dim else android.R.color.system_primary_fixed),
                content = colorResource(android.R.color.system_on_primary_fixed),
            ),
            secondaryBadge = TonalBadge(
                container = colorResource(if (dark) android.R.color.system_secondary_fixed_dim else android.R.color.system_secondary_fixed),
                content = colorResource(android.R.color.system_on_secondary_fixed),
            ),
            tertiaryBadge = TonalBadge(
                container = colorResource(if (dark) android.R.color.system_tertiary_fixed_dim else android.R.color.system_tertiary_fixed),
                content = colorResource(android.R.color.system_on_tertiary_fixed),
            ),
            label = colorResource(if (dark) android.R.color.system_on_surface_dark else android.R.color.system_on_surface_light),
            secondaryLabel = colorResource(if (dark) android.R.color.system_on_surface_variant_dark else android.R.color.system_on_surface_variant_light),
        )
    }
    // Android 13: use the public system tonal palettes (tone = 100 - suffix / 10).
    return SystemMaterialColors(
        background = colorResource(if (dark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_10),
        container = colorResource(if (dark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50),
        containerLow = colorResource(if (dark) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_10),
        containerHigh = colorResource(if (dark) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_100),
        containerHighest = colorResource(if (dark) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_100),
        surfaceBright = colorResource(if (dark) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_10),
        containerLowest = colorResource(if (dark) android.R.color.system_neutral1_1000 else android.R.color.system_neutral1_0),
        outlineVariant = colorResource(if (dark) android.R.color.system_neutral2_700 else android.R.color.system_neutral2_200),
        primary = colorResource(if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600),
        onPrimary = colorResource(if (dark) android.R.color.system_accent1_800 else android.R.color.system_accent1_0),
        primaryContainer = colorResource(if (dark) android.R.color.system_accent1_700 else android.R.color.system_accent1_100),
        onPrimaryContainer = colorResource(if (dark) android.R.color.system_accent1_100 else android.R.color.system_accent1_900),
        secondary = colorResource(if (dark) android.R.color.system_accent2_200 else android.R.color.system_accent2_600),
        secondaryContainer = colorResource(if (dark) android.R.color.system_accent2_700 else android.R.color.system_accent2_100),
        onSecondaryContainer = colorResource(if (dark) android.R.color.system_accent2_100 else android.R.color.system_accent2_900),
        tertiaryContainer = colorResource(if (dark) android.R.color.system_accent3_700 else android.R.color.system_accent3_100),
        onTertiaryContainer = colorResource(if (dark) android.R.color.system_accent3_100 else android.R.color.system_accent3_900),
        primaryBadge = TonalBadge(
            container = colorResource(if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_100),
            content = colorResource(android.R.color.system_accent1_900),
        ),
        secondaryBadge = TonalBadge(
            container = colorResource(if (dark) android.R.color.system_accent2_200 else android.R.color.system_accent2_100),
            content = colorResource(android.R.color.system_accent2_900),
        ),
        tertiaryBadge = TonalBadge(
            container = colorResource(if (dark) android.R.color.system_accent3_200 else android.R.color.system_accent3_100),
            content = colorResource(android.R.color.system_accent3_900),
        ),
        label = colorResource(if (dark) android.R.color.system_neutral1_100 else android.R.color.system_neutral1_900),
        secondaryLabel = colorResource(if (dark) android.R.color.system_neutral2_200 else android.R.color.system_neutral2_700),
    )
}
