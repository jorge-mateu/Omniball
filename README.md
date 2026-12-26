<p align="center"><img src=".github/icon.svg" width="96" height="96" alt=""></p>

<h1 align="center">Omniball</h1>

<p align="center">
  Back, home and screen refresh, one tap away on any screen.<br>
  A floating ball for Android e-ink readers, in pure black and white.
</p>

<p align="center"><b>English</b> · <a href="README.es.md">Español</a></p>

## Features

- **Made for e-ink**: pure black on white with bold outlines, no greys, no animations and no
  pressed states that would cost an extra repaint.
- **Stays where you drop it**: drag the ball anywhere; its position is kept across restarts.
- **A menu of icons**: tap the ball and the menu opens next to it, below a ball in the upper half
  of the screen and above one in the lower half. Tap outside to close it.
- **Double tap** the ball to go straight to the home screen.
- **Long press** the ball to hide it; open Omniball from the launcher to bring it back.
- **Three sizes**: open the app while the ball is showing to step through small, medium and large.
- **Starts with the device**, once the overlay permission is granted.

| Button         | What it does                                  |
|----------------|-----------------------------------------------|
| Arrow          | Back. The menu stays open, to press it again. |
| House          | Opens the home screen.                        |
| Circular arrow | Repaints the whole screen to clear ghosting.  |
| Brush          | Closes background apps to free memory.        |

The interface has no text, only icons. Button names for screen readers are in Spanish.

## Download

Get the APK from the [releases page](https://github.com/jorge-mateu/Omniball/releases)
(under **Assets**). Requires Android 7.0 (API 24) or later.

## Build

Written in Kotlin, without a Gradle build. Needs the Android SDK, a JDK and a Kotlin compiler: the
one bundled with a local Gradle is used, or set `KOTLIN_LIB`.

```
sh build.sh    # self-check, then build/Omniball.apk
```

`ANDROID_HOME`, `BUILD_TOOLS` and `PLATFORM` override the SDK path and versions
(defaults: `~/Android/Sdk`, `36.0.0`, `android-35`).

## Install

```
adb install -r build/Omniball.apk
adb shell appops set org.omniball SYSTEM_ALERT_WINDOW allow
adb shell am start -n org.omniball/.MainActivity
```

Without the second line, the app opens the "Display over other apps" screen the first time:
allow it there and open the app again.

On the EPD106 one more step is required: open **Inicio automático** (the vendor's autostart
manager) and switch on "Omniball". Without it the firmware drops the ball's service and
shows no error.

## Notes

- Tested on one device only: an EPD106 e-ink reader (Android 8.1). Other models may need changes.
- Back and screen refresh rely on the EPD106 firmware. On other devices those two buttons do nothing.
- On Android 14 and later the brush does nothing: apps can no longer close other apps' processes.
- It is a clean-room replacement for the reader's stock floating ball: it contains none of its
  code or icons. How it differs, and why, is in [NOTAS.md](NOTAS.md) (in Spanish).
- `build.sh` creates the signing key `debug.keystore` on its first run. Keep a copy somewhere safe:
  without it no update installs over a copy signed with that key.
- To report a vulnerability, see [SECURITY.md](SECURITY.md).

## License

[GPL-3.0](LICENSE). Copyright © 2026 Jorge Mateu.
