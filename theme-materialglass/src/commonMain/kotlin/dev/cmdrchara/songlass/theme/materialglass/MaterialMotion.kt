package dev.cmdrchara.songlass.theme.materialglass

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** Material 3 Expressive spring tokens: spatial specs may bounce; effects never overshoot. */
internal object MaterialMotion {
    const val FastSpatialDamping = 0.6f
    const val FastSpatialStiffness = 800f

    const val SpatialDamping = 0.8f
    const val SpatialStiffness = 380f

    const val SlowSpatialDamping = 0.8f
    const val SlowSpatialStiffness = 200f

    const val PressDamping = 0.6f
    const val PressStiffness = 800f

    const val FastEffectsDamping = 1f
    const val FastEffectsStiffness = 3800f

    const val EffectsDamping = 1f
    const val EffectsStiffness = 1600f

    fun <T> fastSpatial(): SpringSpec<T> = spring(FastSpatialDamping, FastSpatialStiffness)
    fun <T> spatial(): SpringSpec<T> = spring(SpatialDamping, SpatialStiffness)
    fun <T> slowSpatial(): SpringSpec<T> = spring(SlowSpatialDamping, SlowSpatialStiffness)
    fun <T> press(): SpringSpec<T> = spring(PressDamping, PressStiffness)
    fun <T> fastEffects(): SpringSpec<T> = spring(FastEffectsDamping, FastEffectsStiffness)
    fun <T> effects(): SpringSpec<T> = spring(EffectsDamping, EffectsStiffness)
}
