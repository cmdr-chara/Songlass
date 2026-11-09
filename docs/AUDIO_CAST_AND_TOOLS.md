# Audio output, Cast and music tools

This guide describes the Android implementation and its shared UI. Hardware-dependent features appear only where the platform exposes them. The verification scenarios below are a test plan; they do not assert that a physical USB DAC or Cast receiver has passed testing.

## Finding the controls

| Feature | Entry points |
| --- | --- |
| Audio output modes | **Settings → Sound → Audio output**, or the player's **Audio** tools sheet |
| Chromecast | **Settings → Sound → Chromecast**, the player's **Audio** tools, or **Audio output → Chromecast** |
| Spectrum and waveform | **Settings → Sound → Visualizations**, or the player's **Audio** tools |
| Parametric filters | **Equalizer → Parametric equalizer → Create editable profile** |
| Bulk tag editing | **Library → Edit tags in bulk**, or **Edit tags in bulk** in supported collection pages |

Settings search recognizes English and Italian terms independently of the displayed language: for example, `Hi-Res`, `USB esclusiva`, `bit-perfect`, `spettro`, `waveform`, and `rete locale`. Unavailable destinations are filtered out. The same routes use the app's Liquid Glass, Material Glass and Miuix presentation.

## Output modes

Changing mode preserves the selected track and position and leaves playback paused. Press **Play** explicitly after checking the output and listening level. Mode selection lasts for the current application session; a new process starts in Standard mode. Stored EQ, ReplayGain, effect and transition preferences remain available when returning to Standard.

| Mode | Application behavior | What the status establishes |
| --- | --- | --- |
| Standard | Uses the existing Media3 sink and enabled Songlass processing. | Android manages the output; this is not a bit-perfect claim. |
| Hi-Res | Bypasses Songlass DSP, ReplayGain, speed changes and fades. Uses unchanged supported PCM or a separate Media3 compatibility sink. | Reports the PCM submitted by this output path, not a measurement of the DAC. |
| USB bit-perfect | Requires an exact supported Android USB bit-perfect mixer profile. Application gain is unity and processing is bypassed; focus ducking pauses playback. | Separates an accepted mixer preference from an observed matching USB route. |

### Hi-Res precision and compatibility

The unchanged path supports mono/stereo, little-endian 16-, 24- and 32-bit integer PCM and 32-bit float. It preserves supported raw integer PCM32 without an intermediate float conversion. Formats needing channel mapping or encoder delay/padding handling use Media3's separate compatibility path in Hi-Res mode.

Known 16-bit lossless sources request 16-bit decoder output. Other compressed sources retain Media3's float negotiation. Float32 can represent normalized 24-bit integer samples exactly, but cannot preserve every 32-bit integer sample. Consequently, compressed 32-bit lossless playback through float is **not** claimed to retain all source precision. Android or the device may still process the stream downstream; the displayed PCM format is not proof of the hardware sample rate.

### Strict USB requirements and limits

Strict mode uses Android 14/API 34 or later preferred mixer attributes. The selected media route must be a single USB output advertising `MIXER_BEHAVIOR_BIT_PERFECT` with the exact encoding, sample rate and canonical mono/stereo channel mask. A merely connected DAC, a nearby sample rate, or a normal mixer profile does not qualify. See Android's [preferred mixer guidance](https://developer.android.com/media/platform/improve-audio-playback) and [platform implementation requirements](https://source.android.com/docs/core/audio/preferred-mixer-attr).

Songlass starts an empty native track to establish routing before submitting strict-mode samples. Unsupported profiles, channel remapping, encoder trimming, lost preferences, route changes and disconnection produce a visible failure instead of an application-selected fallback. For known raw PCM, FLAC and ALAC sources, a changed decoder precision/rate/channel count is also rejected.

“Preference accepted” and “USB route confirmed” are software observations. They do not verify the samples at the DAC, certify acoustic performance, or promise a universally exclusive USB connection. This implementation uses Android's audio stack; it does not include a universal USB host audio driver. A phone's firmware and DAC must expose the required support.

Implementation: [output policy](../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/player/AudioOutputPolicy.kt), [USB controller](../androidApp/src/main/kotlin/dev/cmdrchara/songlass/playback/UsbOutputController.kt), [PCM sink](../androidApp/src/main/kotlin/dev/cmdrchara/songlass/playback/DirectPcmAudioSink.kt), and [renderer](../androidApp/src/main/kotlin/dev/cmdrchara/songlass/playback/UsbPcmAudioRenderer.kt).

## Chromecast

Use a device with available Google Play services and a compatible Cast receiver on the same reachable Wi-Fi/Ethernet LAN. This implementation requires a usable local IPv4 address. Guest-network isolation, VPN routing or unsupported receiver formats can prevent playback. The chooser initializes Cast when requested; the receiver decodes the file itself, so local EQ, ReplayGain, effects, fades and visualizations do not process Cast audio.

The phone serves explicitly queued MediaStore audio through temporary, unguessable HTTP URLs. There is no library listing endpoint. Grants and readers are revoked when the session ends or local file rewriting requires them to close. These URLs are session credentials: do not publish them in logs or bug reports. Media delivery uses unencrypted HTTP bound to the selected Wi-Fi/Ethernet address. Anyone who can reach that address and possesses a live URL can request its file.

The server supports byte-range requests. Each seek reloads the receiver queue at the requested position with fresh occurrence IDs, rejecting delayed completion/error notifications from before the seek; this may briefly rebuffer. Receiver format support is narrower than local playback, and virtual CUE segments are rejected because serving their underlying file would play the whole source. Songlass does not transcode unsupported Cast files. Disconnecting restores eligible local playback in pause; it never intentionally resumes music through the phone speaker. A new session does not silently reuse expired file URLs.

Implementation: [session manager](../androidApp/src/main/kotlin/dev/cmdrchara/songlass/cast/SonglassCastManager.kt), [player adapter](../androidApp/src/main/kotlin/dev/cmdrchara/songlass/cast/CastAudioPlayer.kt), and [local server](../androidApp/src/main/kotlin/dev/cmdrchara/songlass/cast/LocalCastServer.kt). Platform references: [Media3 Cast](https://developer.android.com/media/media3/cast/create-castplayer) and [Cast media support](https://developers.google.com/cast/docs/media).

## Visualizations and parametric EQ

Spectrum and Waveform analyze Songlass's actual decoded PCM after its effects. They do not access the microphone, and silence is not replaced by synthetic activity. Sampling runs only while the visualization page is active, the application lifecycle is resumed, and playback advances. Leaving the page, backgrounding or pausing stops sampling. Direct-output modes and Cast do not expose this processing tap.

The parametric editor adds five filter types alongside peak and shelves:

| Filter | Purpose |
| --- | --- |
| Low-pass | Attenuates frequencies above its cutoff. |
| High-pass | Attenuates frequencies below its cutoff. |
| Band-pass | Keeps a band around its center frequency; this implementation uses a constant 0 dB peak. |
| Notch | Rejects a narrow band around its center frequency. |
| All-pass | Changes phase while preserving the ideal magnitude response. |

Frequency and Q control these filters; a boost/cut gain control is not applied to them. The response plot cannot show an all-pass phase change. Profiles remain subject to the output mode's processing bypass. Formula reference: [W3C Audio EQ Cookbook](https://www.w3.org/TR/audio-eq-cookbook/); implementation: [EqFilter](../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/equalizer/EqFilter.kt).

## Bulk tag editing

Select up to **100 distinct real files**, read their tags, enable only the fields to change, and review the exact per-file differences before saving. The seven supported fields are **title, artist, album, album artist, track number, disc number and date**. Each enabled value applies to every selected file. An empty enabled value removes that tag where validation permits it; unchecked fields retain each file's value. Track/disc numbers are shared values, not an automatic numbering sequence. CUE tracks are excluded.

Each file uses the existing verified tag-write transaction. A batch is not atomic: successful earlier files remain saved if a later file fails. Results distinguish unchanged, saved, unreadable, source-changed, permission-denied, failed and unattempted files. **Stop after this file** lets the current transaction finish before stopping. Android may ask for write consent; denying it does not authorize a retry.

The process owns the batch, so navigation and rotation can retain its progress. Process restart never silently resumes pending writes. An unresolved recovery journal stops later writes; follow the existing tag recovery UI before editing again. Cast readers are closed before file rewriting.

Implementation: [bulk patch fields](../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/tags/BulkTagPatch.kt) and [batch coordinator](../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/tags/BulkTagEditor.kt).

## Physical-device verification plan

Record the phone/Android build, DAC or receiver model, source format, observed status and actual result. Use fixtures that may be shared.

1. **USB:** compare supported and unsupported exact profiles; try 16/24/32-bit sources and multiple rates. Verify paused preparation, explicit Play, seek, format changes, unplug during playback and during a focus/call pause, and competing audio. Use a digital capture/bit comparison to substantiate sample-integrity claims; a DAC rate display alone is insufficient.
2. **Hi-Res:** inspect reported client PCM for raw integer files and lossless codecs. Switch modes with EQ, ReplayGain, fades and altered speed configured; verify paused handoff, preserved position and restored Standard preferences.
3. **Cast:** test real discovery, current/next transitions, repeated files, seek/range requests, receiver errors, screen-off playback, LAN address changes, disconnect, tag editing and library-access revocation. Confirm old session URLs stop serving and local playback remains paused.
4. **Visualization/EQ:** use silence and known tones, change filters, pause, navigate away and background the app. Confirm the visual signal follows audio and stops with its page lifecycle.
5. **Bulk writes:** use copies of supported fixtures with mixed original tags. Exercise unchanged fields, empty values, permission denial, an externally changed file, stop, partial success and recovery. Inspect saved tags independently.
6. **UI:** check all three styles, light/dark appearance, 200% text, insets, touch targets and accessible labels. Attach comparable native before/after screenshots as required by [CONTRIBUTING.md](../CONTRIBUTING.md). [Apple HIG getting started](https://developer.apple.com/design/human-interface-guidelines/getting-started) is a design reference, not evidence of Apple-platform implementation or validation.

Report host tests, Android builds, emulator observations, physical-device results and Apple-platform checks separately in the patch's review evidence.

## Contribution disclosure

**AI assistance: Yes.** AI assistance was used to prepare the feature code, tests, UI changes and this documentation. The work was reviewed against repository behavior and official platform APIs; executed checks and remaining limits must accompany the patch review. Generated output is not itself validation. New integration code was authored for Songlass; third-party source implementations were not copied. Existing libraries retain their licenses and notices. See [CONTRIBUTING.md](../CONTRIBUTING.md) and [LICENSING.md](../LICENSING.md).
