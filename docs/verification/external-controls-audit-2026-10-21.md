# External controls and queue identity — AUDIT2, 2026-10-21

## Scope and evidence status

Integrated after remote `98fce0059b167d8e5a16a30cb1797629271e075f` (the isolated writer began at local `c78bbe002cf67b9f02bd8d5af6da2a57f58bfaf2`). This bounded audit covers
queue slot identity across replacement, Media3 transport ownership, headset gestures and
the media-library service's readiness/lifecycle boundary. It does not change decoder DSP,
visual styles, source files, dependencies or stored user preferences.

## Executed integration evidence

- Required gate plus design-system host tests and debug APK: **724 core tests / 90 suites
  + 36 design-system tests / 4 suites**, zero failures, errors or skipped tests; lint
  **0 errors / 17 warnings**; shared iOS Arm64 and Android debug compilation passed.
- **21/21 JVM integration probes** compile the actual AppGraph and SampleLibrary against
  the integrated core. They preserve all 19 previous checks and add coalesced cold-start
  readers with cancellation, plus complete empty/filtered libraries with no extra scans.
- Media3 API/dispatch behavior checked against the **resolved 1.11.1 binaries**, the same
  version selected by `gradle/libs.versions.toml`; no dependency upgrade.
- Android `ExternalControlsProbe` compiles. It uses actual Media3 session/controller and
  headset/browse adapters, but **has not executed**: the documented AVD is stopped after
  its System UI/system/Songlass ANRs. No Bluetooth, Auto, headset or audible result is claimed.
- Final log: `evidence/env/audit2-transport-gate3.log`; frozen test XML/lint:
  `evidence/env/audit2-transport-724/`. These are session evidence, not packaged app assets.
- Actual AppGraph evidence: `evidence/appgraph-jvm-2026-10-21/audit2-transport-724-fixture/`;
  core SHA-256 `5532f16a6a65a13802cbc51e6b66c6451f95c8bcbef9989ef5b3e0b7ec3ff1c8`.
  One preceding harness compilation correctly rejected its nullable fixture folder;
  the fixture now explicitly requires that known folder. No production/assertion relaxation.

## Confirmed defects and contracts

### Queue row identity survives replacement

Previously, `PlaybackQueue.of` restarted slot IDs at zero and `clearQueue` discarded the
allocator. A composed row/menu callback referring to old slot 1 could select, remove or
move unrelated slot 1 after another album was selected. Selecting the same file twice
also conflated distinct occurrences.

The queue factory now accepts the controller's next unused ID. Every replacement path
(`playTracks`, `shuffleTracks`, a bookmark outside the queue) and every empty/clear path
preserves this allocator. Insertions already consume it. Shuffle, reordering, metadata
refresh and safe reindexing retain existing slot IDs. IDs describe occurrences during
the controller's lifetime; they are not MediaStore IDs or persisted file identities.

A missing slot is a no-op for skip, removal and accessible movement. In particular it
does not cancel reconnect intent, stop an already empty player, change a checkpoint or
seek another occurrence. Native advance synchronization still runs first so a stale
UI action cannot conceal a physically completed handover.

### Repeat and shuffle belong to core

Inherited `ForwardingSimpleBasePlayer` setters previously mutated only the active
ExoPlayer. Core queue mode, its prepared next slot and the other decoder then disagreed.

The forwarder maps repeat/shuffle setters to `PlaybackController`, and its reported
state reads the same core values. The service observes mode changes from the app too,
including changes while paused that generate no native player event. The controller's
direct repeat setter and shuffle setter reconcile prefetch synchronously; a native join
between the command and a dispatched Flow collector therefore uses the selected mode.
Repeat one still loops through core's occurrence/marker/advance machinery, and manual
Next still advances. The existing retained-advance and prefetch deduplication contracts
are preserved.

### Unsupported decoder mutations are not exposed

The underlying Media3 playlist represents active/prepared decoders, not Songlass's
collection plus temporary additions. Inherited move/remove/replace methods could mutate
that native list without updating core. A previously no-op Add also reported success.

| Media3 operation | Contract after this change |
| --- | --- |
| Next, previous, Play, Pause, Stop, current-position seek | Existing core transport route retained |
| Repeat, shuffle | Core setters; reported state follows core |
| Single library item selection, including an album or query resolved by the callback | `COMMAND_SET_MEDIA_ITEM` retained; `onSetMediaItems` remains the resolver |
| Playback resumption | Retained through the same single-selection capability |
| Bulk playlist replacement/add/move/remove/clear | `COMMAND_CHANGE_MEDIA_ITEMS` not advertised; mutation handlers cannot delegate to a decoder |
| Seek to an index in the native decoder timeline | Not advertised or executed as a core queue selection |
| Playlist metadata and playback-speed/pitch mutation | Not advertised; no unsupported one-decoder-only state change |

The existing library callback resolves a valid browser selection before the forwarder
acknowledges it. An unresolved selection now fails its future instead of reporting a
successful no-op. Arbitrary remote bulk queue editing remains unsupported. This does not
remove Songlass's own queue editor or saved-playlist editing.

### Empty-queue headset Play and lifecycle

Previously, the custom one/two/three-click handler consumed Play even when core had no
current entry. Its eventual toggle stopped an empty player instead of allowing
MediaSession's playback-resumption callback. Its delayed Handler callback also survived
`PlaybackService.onDestroy`, retaining the process-owned controller and potentially
executing after the service was released.

The handler now leaves a Play/toggle event with an empty queue to MediaSession. While a
queue exists, one/two/three presses retain their toggle/next/previous meaning. Another
explicit media key or newer UI transport intent cancels the pending gesture. A monotonic
controller intent revision rejects a delayed tap after Pause or collection replacement;
playback ticks and native joins do not masquerade as manual intent. Clearing the queue before resolution
does not resurrect it. Service destruction releases the handler and rejects even a
previously dequeued callback. The 400 ms gesture window is unchanged.

### Browse readiness uses a successful scan

`withTree` previously used `library.tracks.isEmpty()` as its cold-start test. A successfully
scanned empty library, or a library filtered to zero tracks, therefore rescanned on every
browse/search request. Conversely, retained tracks after a failed scan could be treated
as a valid browsing/playback source.

The service now waits for restore reload to finish and joins an already running scan,
or awaits a shared process-owned cold-start scan when no complete scan exists. Cancelling
the initiating browser future cannot cancel the scan awaited by another browser. The
process-owned owner also coalesces callers queued before the scan starts. Explicit refresh
requests stay separate: SourceChanged must queue a fresh scan after an obsolete in-flight
scan, as the retained integration probes verify. The service then requires current access
plus successful completed readiness, outside restore. Empty and
filtered successful results are valid. Failed/revoked snapshots are rejected. Future
cancellation cancels its coroutine, and service cancellation completes/cancels pending
futures even if their coroutine had not started yet.

## Focused regression coverage

`ExternalControlsTest` contains eleven queued-dispatcher tests:

1. Old skip/remove/move callbacks after queue replacement preserve the new queue,
   paused position, timeline, native generation and user-command count.
2. Slot identity remains distinct across ordinary replacement, clear, empty selection,
   temporary insertion, removing the final row, shuffle replacement and bookmark fallback.
3. Replacing a queue with the same files still creates distinct occurrences.
4. Removing a stale row after clear does not issue another Stop.
5. Direct repeat selection changes prefetch before collection, including repeat-one
   rearming, normal Next and repeat-all wrap/disable.
6. A repeat command first reconciles an already completed but not yet delivered native join.
7. Shuffle/unshuffle changes prefetch without seeking, restarting or resuming a paused track.
8. Explicit browser start position (including zero) overrides a saved resume position for
   the accepted selection, including shuffle, without a late seek into an outgoing decoder.
9. An unspecified browser position preserves the existing resume preference.
10. A rejected/unavailable browser selection never seeks the outgoing track.
11. Manual transport revisions distinguish a newer user intent from ticks, native joins
    and stale row callbacks.

Existing queue, marker, delayed-advance, repeat, shuffle, temporary-addition and availability
tests must remain enabled in the integration gate. No existing assertion was weakened.

## Resolved Media3 compatibility check

`javap` inspection of the resolved `media3-common-1.11.1` and `media3-session-1.11.1`
`classes.jar` files verified the protected override signatures and these dispatch facts:

- `MediaSessionStub` sends single `setMediaItem` through command **31** and
  `onSetMediaItemsOnHandler`; bulk `setMediaItems` uses command **20**.
- `MediaSessionImpl.handleMediaControllerPlayRequestInternal` permits resumption when
  command 31 **or** command 20 is available.
- `MediaUtils.setMediaItemsWithStartIndexAndPosition` falls back to `setMediaItem` when
  command 20 is unavailable.
- `ForwardingSimpleBasePlayer` otherwise delegates repeat, shuffle, move, replace and
  remove to the underlying player, establishing the original ownership defect.
- `BasePlayer.seekToDefaultPosition(index)` uses command 10; current-entry default seek
  uses command 4, so filtering index selection preserves the current-track action.

## Debug probe and outstanding execution

After installing the integrated debug APK:

```sh
adb shell am broadcast \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  --ez externalControls true
adb logcat -d -s SonglassExternal BrowseProbe
```

`ExternalControlsProbe` creates an isolated ExoPlayer metadata timeline, a fake audio
transport, a real Media3 session/controller, and independent in-memory AppGraphs. It
does not prepare an audio file, touch the user's graph, scan MediaStore, mutate preferences
or claim audible playback. It checks actual command availability, decoder mutation
rejection, mode notifications, command-31 selection and resumption dispatch. It also
checks real headset-handler behavior with a deterministic scheduler, and real AppGraph
readiness for empty, filtered, concurrent, failed and revoked scans. The final success
log is emitted only after these assertions finish within the bounded timeout.

The required core/lint/iOS gate, design-system tests and debug build have passed after
integration. Native probe execution, Android Auto/client compatibility and actual headset/
Bluetooth key routing remain open. A successful APK build does not close those statuses.

## Findings closed during integration and independent re-review

The first integrated 723-test run failed the new repeat/native-join test. The native decoder
had consumed prepared B before Flow delivery; selecting Repeat One then requested B again,
but the cached prepared-entry equality suppressed rearming. The accepted-advance boundary
now invalidates the consumed prefetch before publishing any queue/state observer. The same
assertion passes unchanged; the first failure XML/log remains in session evidence. A later
manual-intent regression test raises the complete core total to 724.

The service also previously returned `mediaSession.player.currentMediaItem` immediately
after selecting a resumption request. Media3's cached state can still be empty/old until
`onEvents` at the end of the main-loop turn. The response now serializes the accepted,
available core track using the existing media-item conversion. The debug probe asserts
that the response contains the selected track while the bridge is still empty; this
Android assertion is compiled, not executed in this environment.

Browser pagination now calculates offsets in Long before bounding them to the list, so
large page/page-size values cannot wrap to a negative subList offset. This defensive
source correction does not imply a separately executed remote-client test.

An independent source review identified the resumption-cache, shared-scan cancellation
and delayed-headset intent cases before publication. Remaining native checks include
rapid mode/seek commands at handover, service destruction, cold resumption, concurrent
browser cancellation, restore while browsing, empty/filtered libraries, large page indices,
real headset single/double/triple presses and external clients' command capability handling.
