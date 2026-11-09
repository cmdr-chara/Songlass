package dev.cmdrchara.songlass.core.backup

import dev.cmdrchara.songlass.core.settings.AppSettings

/**
 * The network/privacy preferences a restore can silently flip. They stay in the backup
 * allowlist (restoring them is the documented purpose of the feature), but the confirmation
 * has to name the ones whose effective behaviour actually changes.
 */
enum class PrivacySetting(val key: String, val defaultEnabled: Boolean) {
    AmllLyrics(AppSettings.AMLL_KEY, true),
    LrclibLyrics(AppSettings.LRCLIB_KEY, true),
    OnlineArtwork(AppSettings.ONLINE_ARTWORK_KEY, true),
    OnlineArtworkWifiOnly(AppSettings.ONLINE_ARTWORK_WIFI_KEY, true),
}

/** One [PrivacySetting] whose effective value differs between the current store and the restore. */
data class PrivacyChange(
    val setting: PrivacySetting,
    /** Effective value before the restore. */
    val currentEnabled: Boolean,
    /** Effective value the restored data would be read as. */
    val restoredEnabled: Boolean,
)

/**
 * Computes the privacy changes a restore would make. Both sides apply the same fallback the
 * settings loader uses for a missing or malformed value, so replacing a key with the value it
 * already effectively had is not reported. A backup that omits a key still changes behaviour
 * when the key is removed and the feature falls back to its default.
 */
internal object BackupPrivacy {
    fun changes(entries: Map<String, String>, currentValue: (String) -> String?): List<PrivacyChange> =
        PrivacySetting.entries.mapNotNull { setting ->
            val before = currentValue(setting.key)?.toBooleanStrictOrNull() ?: setting.defaultEnabled
            val after = entries[setting.key]?.toBooleanStrictOrNull() ?: setting.defaultEnabled
            if (before == after) null else PrivacyChange(setting, before, after)
        }
}
