package dev.cmdrchara.songlass.core.settings

import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import kotlin.test.*

class PersonalAppearanceSettingsTest {
    @Test fun fontAndFullscreenPersistAndResetWithTheirOwnPages() {
        val store = InMemoryKeyValueStore()
        val settings = AppSettings(store)
        val font = "a".repeat(64)
        assertNull(settings.state.value.customFont)
        assertFalse(settings.state.value.fullscreenPlayer)
        settings.setCustomFont(font)
        settings.setFullscreenPlayer(true)
        val restored = AppSettings(store)
        assertEquals(font, restored.state.value.customFont)
        assertTrue(restored.state.value.fullscreenPlayer)
        restored.resetToDefaults(SettingsArea.Appearance)
        assertNull(restored.state.value.customFont)
        assertTrue(restored.state.value.fullscreenPlayer)
        restored.resetToDefaults(SettingsArea.Player)
        assertFalse(restored.state.value.fullscreenPlayer)
    }

    @Test fun malformedOrExternalFontReferencesCannotBecomePrivatePaths() {
        val store = InMemoryKeyValueStore()
        store.putString(AppSettings.CUSTOM_FONT_KEY, "../../other-file")
        val settings = AppSettings(store)
        assertNull(settings.state.value.customFont)
        assertFailsWith<IllegalArgumentException> { settings.setCustomFont("../../other-file") }
        assertNull(settings.state.value.customFont)
    }
}
