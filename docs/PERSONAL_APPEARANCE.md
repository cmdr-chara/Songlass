# Personal appearance (Android)

Appearance → Custom font imports a local `.ttf` or `.otf` file up to 16 MB through the system document picker. Songlass validates the font before activating it and stores a private, content-addressed copy. Importing an invalid file leaves the previous font selected. The font applies to all three interfaces; Use theme font restores their original typography. Font files are not embedded in Songlass data exports: a restored identifier without its private file safely falls back to the theme font.

Playback → Fullscreen player hides the status and navigation bars while the player is open. Swipe from an edge to reveal them temporarily. Leaving the player or opening a menu restores the bars. This preference is off by default.

A–B loop is available from the current track’s menu instead of occupying a permanent player row. Mark A, advance playback, then return to the menu to mark B. The controller retains the existing minimum interval and track-identity guards. Ratings and online cover lookup are in the secondary More page; the player rating indicator still opens ratings directly.

Font import and immersive window control currently target Android. The iOS UI does not advertise unavailable controls.
