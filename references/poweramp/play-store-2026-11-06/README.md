# Poweramp — Play Store listing screenshots (2026-11-06)

Design reference only. Not a Songlass asset, not licensed for redistribution.

## What this is

The 18 screenshots shown on the public Play Store listing for **Poweramp Music Player**
(`com.maxmpz.audioplayer`, Max MPZ), saved for the Songlass interface study so the visual
reference survives outside the throwaway `build/tmp` download.

- Source page: <https://play.google.com/store/apps/details?id=com.maxmpz.audioplayer&hl=en>
- Retrieved: 2026-11-06, from the listing HTML served to a desktop browser (`hl=en`).
- Method: the public listing HTML was saved, the gallery image URLs were extracted, and each
  gallery image was fetched at 2x (`=w1052-h592`); the files are stored exactly as delivered (PNG).
- Gallery order: preserved as `gallery_index` 0–17, one file per listing position.
- Sizes: the listing mixes aspect ratios, so the delivered images are 296×592, 370×592 or 947×592.

## Ownership

These are third-party promotional screenshots owned by the Poweramp developer (Max MPZ).
They are kept for personal design research. No licence to ship, redistribute, or derive
application assets is implied. Do not bundle them in Songlass, do not copy third-party code or
artwork from them, and do not include them in public release material.

## Files

| Path | Contents |
|---|---|
| `screenshots/play-store-01.png` … `-18.png` | Listing gallery, in listing order |
| `manifest.json` | Per-file gallery index, source URL, pixel size, byte size and SHA-256 |
| `SHA256SUMS` | `sha256sum -c`-compatible checksums |

```bash
cd references/poweramp/play-store-2026-11-06
sha256sum -c SHA256SUMS
```

## Repository status

This checkout carries the public, cleaned Songlass history, which does not track reference
media. The folder is therefore local and untracked: do not commit it to this history.

The private reference archive and the much richer Poweramp device study (92 curated captures at
1280×2856 with UI XML dumps) live in the tag `reference-liquidglass-2026-10-26` under
`references/poweramp/study-2026-10-20/`; the full capture set, logs and XML are also on the
laptop at `/home/chara/Work/poweramp-ui-study-2026-10-20/`. If these references should be
versioned again, do it in the private repository, as the archive README there describes.
