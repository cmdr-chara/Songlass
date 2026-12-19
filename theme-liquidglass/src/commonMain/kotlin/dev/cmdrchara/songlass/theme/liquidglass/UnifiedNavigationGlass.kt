package dev.cmdrchara.songlass.theme.liquidglass

import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.blur.Backdrop

internal const val NavigationBackdropBlurDp = 12f

/** Paints the page and the accent-ink plane as one backdrop so the pill lens refracts both. */
internal class NavigationScene(private val planes: List<Backdrop>) : Backdrop {
    override val isCoordinatesDependent get() = planes.any { it.isCoordinatesDependent }
    override val offsetResidualX get() = planes.firstOrNull()?.offsetResidualX ?: 0f
    override val offsetResidualY get() = planes.firstOrNull()?.offsetResidualY ?: 0f

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ) {
        val destination = this
        planes.forEach { plane ->
            with(plane) { destination.drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
        }
    }
}
