package dev.cmdrchara.songlass.core.backup

import dev.cmdrchara.songlass.core.settings.AppSettings
import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupPrivacyTest {
    private val library = listOf(song("1"))

    private val allKeys = listOf(
        AppSettings.AMLL_KEY,
        AppSettings.LRCLIB_KEY,
        AppSettings.ONLINE_ARTWORK_KEY,
        AppSettings.ONLINE_ARTWORK_WIFI_KEY,
    )

    @Test
    fun privacySettingsAreTheKeysTheAppReads() {
        assertEquals(AppSettings.AMLL_KEY, PrivacySetting.AmllLyrics.key)
        assertEquals(AppSettings.LRCLIB_KEY, PrivacySetting.LrclibLyrics.key)
        assertEquals(AppSettings.ONLINE_ARTWORK_KEY, PrivacySetting.OnlineArtwork.key)
        assertEquals(AppSettings.ONLINE_ARTWORK_WIFI_KEY, PrivacySetting.OnlineArtworkWifiOnly.key)
    }

    @Test
    fun reportsEachFeatureTheRestoreWouldTurnOn() {
        val target = InMemoryKeyValueStore().apply {
            allKeys.forEach { putString(it, "false") }
        }
        val text = handBuilt(allKeys.map { it to "true" })
        val before = target.snapshot()

        val preview = DataBackup(target).preview(text, library)
        assertEquals(
            listOf(
                PrivacyChange(PrivacySetting.AmllLyrics, currentEnabled = false, restoredEnabled = true),
                PrivacyChange(PrivacySetting.LrclibLyrics, currentEnabled = false, restoredEnabled = true),
                PrivacyChange(PrivacySetting.OnlineArtwork, currentEnabled = false, restoredEnabled = true),
                PrivacyChange(PrivacySetting.OnlineArtworkWifiOnly, currentEnabled = false, restoredEnabled = true),
            ),
            preview.privacyRelevantChanges,
        )
        assertEquals(before, target.snapshot(), "preview must not write the destination")
    }

    @Test
    fun reportsTurningNetworkFeaturesOffToo() {
        val target = InMemoryKeyValueStore().apply {
            allKeys.forEach { putString(it, "true") }
        }
        val preview = DataBackup(target).preview(handBuilt(allKeys.map { it to "false" }), library)
        assertTrue(preview.privacyRelevantChanges.isNotEmpty())
        assertTrue(preview.privacyRelevantChanges.all { !it.restoredEnabled && it.currentEnabled })
    }

    @Test
    fun valuesThatKeepTheEffectiveBehaviourAreNotReported() {
        // The destination falls back to true when the key is absent, so writing true changes nothing.
        val backup = DataBackup(InMemoryKeyValueStore())
        assertTrue(backup.preview(handBuilt(listOf(AppSettings.AMLL_KEY to "true")), library).privacyRelevantChanges.isEmpty())

        // A malformed stored value falls back to the default, exactly like AppSettings reads it.
        val malformed = InMemoryKeyValueStore().apply { putString(AppSettings.AMLL_KEY, "definitely") }
        assertTrue(
            DataBackup(malformed).preview(handBuilt(listOf(AppSettings.AMLL_KEY to "true")), library)
                .privacyRelevantChanges.isEmpty(),
        )
    }

    @Test
    fun omittingAKeyRestoresItsNetworkDefault() {
        val target = InMemoryKeyValueStore().apply {
            putString(AppSettings.LRCLIB_KEY, "false")
            putString("favorites", "1")
        }
        val preview = DataBackup(target).preview(handBuilt(listOf("favorites" to "1")), library)
        assertEquals(
            listOf(PrivacyChange(PrivacySetting.LrclibLyrics, currentEnabled = false, restoredEnabled = true)),
            preview.privacyRelevantChanges,
        )
    }

    @Test
    fun nonBooleanPrivacyValuesKeepTheDefaultBehaviour() {
        // A non-boolean value is kept verbatim but read back as the default, like AppSettings
        // does, so it changes no network behaviour and needs no warning.
        val target = InMemoryKeyValueStore().apply { putString(AppSettings.AMLL_KEY, "true") }
        val preview = DataBackup(target).preview(handBuilt(listOf(AppSettings.AMLL_KEY to "on")), library)
        assertTrue(preview.privacyRelevantChanges.isEmpty())
        assertEquals("on", preview.entries[AppSettings.AMLL_KEY])
    }

    @Test
    fun reviewedPrivacyWarningsArePartOfTheRestoreDecision() {
        val target = InMemoryKeyValueStore().apply { putString(AppSettings.AMLL_KEY, "false") }
        val backup = DataBackup(target)
        val text = handBuilt(listOf(AppSettings.AMLL_KEY to "true"))
        val reviewed = backup.preview(text, library)
        assertEquals(
            listOf(PrivacyChange(PrivacySetting.AmllLyrics, currentEnabled = false, restoredEnabled = true)),
            reviewed.privacyRelevantChanges,
        )

        target.putString(AppSettings.AMLL_KEY, "true")
        val current = backup.preview(text, library)
        assertTrue(current.privacyRelevantChanges.isEmpty())
        assertFalse(reviewed.sameRestorePlanAs(current))
    }
}
