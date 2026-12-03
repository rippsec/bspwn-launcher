# bspwn launcher

A minimal, text-only Android home screen in the colours of the [bspwn](https://github.com/rippsec/bspwn) desktop.
Plain Java, no libraries, no background work of its own. Android 5.0 or newer.

- **Home:** clock, date, battery and weather, media controls and up to six pinned apps.
- **Weather:** tap it and type a city (no location permission). The city is sent to
  [Open-Meteo](https://open-meteo.com/) (data CC BY 4.0); the reading refreshes at most every 30 minutes, only while the home screen is shown.
- **Media controls:** title, progress bar (tap or drag to seek) and previous / play / next for whatever is playing; tap the title to open the player.
  Android requires **notification access** for this (tap the hint on the home screen). The service is empty and reads no notifications.
- **Sorting:** name A-Z or Z-A, newest installed, or most used (counts only launches made from this launcher).
- **Swipe left:** every app, alphabetical. Type to filter; the keyboard's Go key opens the first match.
- **Long-press:** pin or unpin an app.
- **Fast start:** the app list is cached on the phone and refreshed in the background.

## Build

Needs JDK 17+, `zip`, and an Android SDK with `platforms;android-35` and `build-tools;35.0.0`
(set `ANDROID_HOME` to its location; `JAVA_HOME` is used when set).

```sh
./build.sh            # build/launcher.apk
./build.sh install    # build and install over adb
```

The first build creates `signing.keystore`. Keep it: updates must be signed with the same key.

## Fonts

- Atkinson Hyperlegible Mono, SIL Open Font License (`assets/OFL.txt`).
- `assets/icons.ttf`: a few Material Design Icons (Apache License 2.0) taken from
  [Nerd Fonts](https://github.com/ryanoasis/nerd-fonts)' patched Hack (MIT License).

## License

GPL-2.0-only (`LICENSE`), copyright rippsec and contributors. The font keeps its own licence.
