# LauncherDX

**Driving Xperience**

LauncherDX is a personal Android launcher, built as a fork of [Lawnchair](https://github.com/LawnchairLauncher/lawnchair) with a few extra features layered on top. It is not affiliated with or endorsed by the Lawnchair project.

## What's different from Lawnchair

- **Driving Mode** - a fullscreen, car-friendly dashboard that activates automatically when your phone connects to your car's Bluetooth, with a customizable grid of shortcuts, a speedometer, and an optional "Stay awake" setting to keep the screen on while it's showing.
- **Home screen lock** - lock your layout from the long-press menu to stop accidental drags, deletes, or taps. Locking is instant; unlocking requires confirming your device's screen lock (biometric, PIN, pattern, or password) first, so it can't be undone by accident either.
- **Hide LauncherDX activities from Recents** - an opt-in setting to keep this launcher's own screens (including a stray entry that could otherwise resurface after "Clear all") out of the system Recents/Overview list.
- **Paged app drawer** - an alternative "Drawer style" that lays the app drawer out as swipeable grid pages instead of one continuously scrolling list, mirroring how the home screen itself pages between screens (including its own background image with matching parallax).
- **Edit home screen** - drag pages to reorder them, set the default page or delete a page.
- **Match icon background** - old-style (non-adaptive) icons get a background picked from the icon's own colour instead of a plain circle.
- **App drawer options** - adjustable scrollbar thickness, a choice of opening animation (slide up or fade in) and a soft fade at the top of the list.
- **Save log and Relaunch launcher** - both in About, for when something goes wrong.
- **No sleep gesture and no device admin** - both were removed.
- Fixes, including widgets disappearing from the home screen until a restart, and others picked from upstream Lawnchair.

Everything else - Material You theming, icon packs, search, grid customization, and so on - comes from Lawnchair itself. See the [upstream Lawnchair README](https://github.com/LawnchairLauncher/lawnchair#readme) for the full feature set this is built on.

## Download

Signed release builds are published under [Releases](https://github.com/adegn73/launcherdx/releases). There are two versions:

| File | App ID | What it is |
|---|---|---|
| `LauncherDX-<version>.apk` | `dev.adegn73.launcherdx` | The full launcher |
| `LauncherDX-Simple-<version>.apk` | `dev.adegn73.launcherdx.simple` | **LauncherDX Simple**, with no notification access and no accessibility access |

LauncherDX Simple leaves out notification dots and counts, Now Playing in At a Glance, and the recent apps gesture. It still asks for all files access.

The APKs are self-signed. Each version installs as its own app, alongside the other one, Lawnchair or any other launcher you have installed. Both work with [Obtainium](https://github.com/ImranR98/Obtainium) for update checks; filter on the file name so it picks the version you want.

## Building

This project uses the same Gradle-based build as Lawnchair. The LauncherDX variant is the `launcherdx` product flavor combined with the `lawnWithQuickstep` flavors, e.g.:

```
./gradlew :assembleLawnWithQuickstepLauncherdxRelease
./gradlew :assembleLawnWithQuickstepLauncherdxsimpleRelease
```

A release build needs its own `keystore.properties` at the repository root (see Lawnchair's own build scripts for the expected format); without one, it falls back to debug signing.

## License

Licensed under the Apache License, Version 2.0, same as the Lawnchair and AOSP Launcher3 code it's built on. See [LICENSE.txt](LICENSE.txt).
