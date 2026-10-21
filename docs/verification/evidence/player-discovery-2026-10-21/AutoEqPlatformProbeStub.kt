package dev.cmdrchara.songlass.ui

import dev.cmdrchara.songlass.core.equalizer.AutoEqRepository
import dev.cmdrchara.songlass.core.equalizer.Equalizer
import dev.cmdrchara.songlass.core.storage.KeyValueStore

/** Compile seam only: neither platform/resource callback is exercised. */
internal fun autoEqRepository(store: KeyValueStore, equalizer: Equalizer) = AutoEqRepository(
    readCatalog = { error("AutoEQ catalog loading is outside this state probe") },
    download = { error("Network is forbidden in this state probe") },
    store = store,
    savedCorrection = equalizer::catalogCorrection,
)
