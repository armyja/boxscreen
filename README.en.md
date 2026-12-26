# BoxScreen

**Language:** **English** · [中文](README.md)

[Product Homepage](https://armyja.github.io/boxscreen/) · [Latest Release (v1.0.27)](https://github.com/armyja/boxscreen/releases/latest) · [MIT License](LICENSE)

BoxScreen turns an Android phone into a **mouse-first Android TV box / desktop** on an external display—built for watching video, gaming, and light office work. The phone screen stays as a compact controller while your selected apps run independently on the external monitor.

> **Current public release: v1.0.27** (26 releases, 337+ total GitHub Release downloads). The external quick panel supports viewing and clearing notifications, customizing quick toggles, long-pressing toggles to jump to system settings, and drag-to-reorder; the split-screen divider intercepts mouse input only within its own bounds.

A BoxScreen app shortcut is included in the quick toggles so you can open BoxScreen directly on the external display. Toggle items and column count can also be managed from the phone's settings. See the [v1.0.27 release notes](docs/releases/RELEASE_NOTES_v1.0.27.md) and the [documentation index](docs/README.md) (Chinese).

## Architecture Overview

![BoxScreen dual-display architecture diagram](docs/guides/images/overview-dual-screen.svg)

Full gesture diagrams and user documentation are available in the [Chinese User Guide](docs/guides/USER_GUIDE_zh-CN.md) (including 5 SVG diagrams) and inside the app under **Settings → Help**.

## Key Features

- **Native virtual display matching**: Reads the external display's current resolution and refresh rate at runtime and creates a matching `DisplayManager` virtual display—no hardcoded display parameters or IDs.
- **On-demand app launcher**: Launch installed apps onto the external screen; creates the virtual display on first launch and reuses it afterward.
- **One-tap landscape / portrait toggle**: Rotate virtual display output between landscape and portrait orientations with proportional cursor remapping.
- **Per-orientation DPI control**: Adjust virtual display DPI from **140 to 600** (step 10), saved separately for landscape and portrait. Quick bar and panel controls scale along with DPI.
- **Optional primary-screen DPI sync**: Per-app toggle to match primary display DPI for apps that misrender text across mismatched densities.
- **Game controller passthrough**: Connected `GAMEPAD` / `JOYSTICK` devices are unbound from the primary display and routed to the virtual display app (requires Shizuku permission and a focusable window).
- **Per-app mouse vs. touch input mode**: Choose touch mode (default: right-click = Back, middle-click = Menu) or native mouse mode (passed through to the app).
- **Hover quick bar & pull-down panel**: Move the cursor to the top edge (~100 ms) to reveal the quick bar with recent tasks, split-screen pair icon, drag-to-split, drag-to-restart, drag-to-close, volume/DPI sliders, orientation/input switches, notification panel, and screenshot capture to `Pictures/Screenshots`.
- **Split-screen & background pair preservation**: Run two apps side-by-side with a hover-only divider (drag to resize, click to swap, long-press for minimize/maximize/close without killing processes). Opening another app keeps the current pair in the background for one-click restore; dragging the combined pair icon up dissolves the pair without closing apps, and dragging down closes both.
- **Auto mouse forwarding & phone black-out**: When a mouse is attached, launching an app forwards the cursor to the external display and dims the phone screen to black; tap the phone to wake it back up.
- **Auto intermediate buffering for large displays**: Above 2.5 MP (e.g. 2560×1440), BoxScreen automatically enables intermediate buffering to reduce duplicate frames on the external screen (portrait buffering requires Android 16+).
- **App management & theming**: Search, favorites, optional system apps, compatible icon packs, adaptive phone layout, built-in update checker, and release notes viewer. Choose Smartisan, Frosted Glass, or Clear Glass for the home screen, settings, external status bar, quick panel, and screenshot previews. Light and dark modes are independent of the theme.

## How BoxScreen Differs

- **vs. Screen-streaming tools (Moonlight/Sunshine combos)**: Streaming encodes and decodes video frames. BoxScreen renders directly to a `DisplayManager` virtual display with zero encoding overhead plus built-in cursor routing and a quick panel.
- **vs. Touchpad-first desktop modes (e.g. `android-display-extend`)**: Designed for **real mouse first**—custom pointer, right-click Back / middle-click Menu, and desktop-style quick controls rather than turning the phone into a trackpad.
- **vs. Screen mirroring (AirDroid Cast, etc.)**: Mirroring keeps apps running on the phone display. BoxScreen runs apps independently on the external display while keeping the phone as a controller.
- **vs. `scrcpy` launchers**: `scrcpy` requires a PC. BoxScreen runs standalone as a **single APK + Shizuku** with no computer required.

## Requirements

- **Tested devices**:
  - OnePlus 16 (`PYB110`, Android 17, build `PYB110_17.0.0.157(CN01)`)
  - OnePlus 8 (`IN2010`, custom Android 16 / API 36, build `BP4A.251205.006`)
- An external monitor connected via video-out.
- **Shizuku** running on the phone with permission granted to BoxScreen.
- External mouse is optional (app launching and virtual display work without one).
- **Build environment**: JDK 17+, Android SDK Platform 36, Android Build Tools, and the bundled Gradle Wrapper.

## Quick Start

1. Start Shizuku on your phone and connect an external display.
2. Install and open BoxScreen, then grant Shizuku permission when prompted.
3. Tap an app in the launcher list to create/reuse the virtual display and launch it on the external monitor.
4. With a mouse attached, cursor forwarding activates automatically and the phone dims to black (tap the phone to restore).
5. To use two apps side-by-side, click **Split Screen** in the external quick panel and pick a second app.

## Download & Install

Download the latest signed APK from [GitHub Releases](https://github.com/armyja/boxscreen/releases/latest). `v1.0.27` is signed with the project release key and upgrades in place over previous official releases (debug builds have a different signature and must be uninstalled first).

## Build from Source

```sh
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

For signed release builds (`./gradlew assembleRelease`), configure `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` in `~/.gradle/boxscreen-release.properties` (not checked into the repo).

For end-to-end on-device testing with an external display, see the [Testing Guide](docs/testing/TESTING_GUIDE_zh-CN.md) (Chinese).

## Compatibility Notes

BoxScreen uses Android's public virtual display APIs and Shizuku host services. Split-screen containers select the platform-appropriate implementation (`TaskCreationParams` on OnePlus 16; `createRootTask` on the listed OnePlus 8 Android 16 build). Other Android devices and unlisted builds are not guaranteed to work. Some apps may refuse to launch on a secondary display or enforce fixed orientations/window sizes.

## License

[MIT License](LICENSE)
