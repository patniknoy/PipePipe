# Changelog

Changes in this unofficial fork. Versions are written as `<original PipePipe version>-zoom.<fork build>`.
Each new version needs its own section here: the build copies it into the GitHub release.

⚠️ **Disclaimer: this mod was made with AI (Claude).** It is not guaranteed to work, may contain bugs, and may stop working at any time. Use it at your own risk and back up your data first.

## 5.7.1-zoom.2

Based on the original PipePipe 5.7.1. Tested on a virtual phone (Android 14), not yet on a real one.

- **Fixed:** in the normal portrait view, most pinches did nothing, because Android ignores fingers that are less than about 27 mm apart. Small and up-down pinches now work too.
- **Fixed:** pinching with one finger next to the video, on the page, now zooms. Before, it could open fullscreen instead.

## 5.7.1-zoom.1

Based on the original PipePipe 5.7.1.

- **New:** pinch to zoom works in the normal portrait view, not only in fullscreen. Drag to move around, double-tap to reset.
- **Changed:** while zoomed in, swiping up for fullscreen and down to minimise is paused until you reset the zoom.
- **Changed:** in portrait, a two-finger swipe down no longer closes the player while "Pinch to zoom" is on in the gesture settings.
- **Changed:** the app is named "PipePipe Portrait Zoom" and has its own app ID, so it installs next to the original.
- **Known limit:** the in-app update check still looks for new versions of the original PipePipe, not of this fork.
